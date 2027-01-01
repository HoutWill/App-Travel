#include <GLES3/gl3.h>
#include <android/log.h>
#include <jni.h>

#include <mln/style/layers/custom_layer_host.hpp>
#include <mln/style/layers/custom_layer_init_parameters.hpp>
#include <mln/style/layers/custom_layer_render_parameters.hpp>

#include <algorithm>
#include <atomic>
#include <cmath>
#include <cstdint>
#include <cstring>
#include <memory>
#include <mutex>
#include <vector>

#define LOG_TAG "TovNaTerrainGL"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

constexpr double kPi = 3.14159265358979323846;
constexpr double kEarthCircumference = 40075016.68557849;

inline double mercX01(double lngDeg) {
    return (lngDeg + 180.0) / 360.0;
}

inline double mercY01(double latDeg) {
    double lat = std::clamp(latDeg, -85.05112878, 85.05112878);
    double rad = lat * (kPi / 180.0);
    return (1.0 - std::log(std::tan(rad) + 1.0 / std::cos(rad)) / kPi) * 0.5;
}

inline float smoothstep(float e0, float e1, float x) {
    float t = std::clamp((x - e0) / (e1 - e0), 0.0f, 1.0f);
    return t * t * (3.0f - 2.0f * t);
}

inline void mulMat4Double(const double a[16], const double b[16], float out[16]) {
    for (int col = 0; col < 4; ++col) {
        for (int row = 0; row < 4; ++row) {
            double sum = 0.0;
            for (int k = 0; k < 4; ++k) {
                sum += a[k * 4 + row] * b[col * 4 + k];
            }
            out[col * 4 + row] = static_cast<float>(sum);
        }
    }
}

constexpr const char* kTerrainVertSrc = R"GLSL(#version 300 es
precision highp float;

layout(location = 0) in vec2 aPosXY;
layout(location = 1) in float aElevM;
layout(location = 2) in vec2 aUV;
layout(location = 3) in float aEdge;
layout(location = 4) in vec2 aSlopeXY;

uniform mat4 uMvp;
uniform float uExaggeration;
uniform vec2 uCamLocalXY;

out vec2 vUV;
out float vEdge;
out vec2 vSlopeXY;
out float vElevM;
out float vDistM;

void main() {
    float zM = aElevM * uExaggeration;
    gl_Position = uMvp * vec4(aPosXY.x, aPosXY.y, zM, 1.0);
    vUV = aUV;
    vEdge = aEdge;
    vSlopeXY = aSlopeXY;
    vElevM = aElevM;
    vDistM = length(aPosXY - uCamLocalXY);
}
)GLSL";

constexpr const char* kTerrainFragSrc = R"GLSL(#version 300 es
precision highp float;

in vec2 vUV;
in float vEdge;
in vec2 vSlopeXY;
in float vElevM;
in float vDistM;

uniform sampler2D uTex;
uniform float uExaggeration;
uniform float uLightMix;
uniform vec3 uSunDir;
uniform vec3 uFogColor;
uniform float uFogEnabled;
uniform float uIsDark;
uniform float uOpacity;

out vec4 fragColor;

void main() {
    if (vEdge <= 0.005) discard;
    vec3 base = texture(uTex, vUV).rgb;

    // Live slope normal scaled accurately by uExaggeration
    vec3 n = normalize(vec3(-vSlopeXY.x * uExaggeration, -vSlopeXY.y * uExaggeration, 1.0));
    float ndl = max(dot(n, normalize(uSunDir)), 0.0);
    float ambient = mix(0.56, 0.72, clamp(n.z * 0.5 + 0.5, 0.0, 1.0));
    float shade = mix(1.0, ambient + 0.58 * ndl, uLightMix);

    // Subtle elevation warmth & crisp dark-theme adaptation
    vec3 col = base * shade;
    col = mix(col, col * vec3(0.56, 0.66, 0.78), uIsDark);

    // Subtle elevation rim on high cliffs so plateau edge reads like Google Earth 3D
    float ridgeBoost = smoothstep(180.0, 420.0, vElevM) * 0.06 * (1.0 - uIsDark);
    col += vec3(ridgeBoost * 0.9, ridgeBoost * 1.0, ridgeBoost * 0.8);

    // Horizon distance fog matching MapLibre sky/atmosphere
    if (uFogEnabled > 0.5) {
        float fogT = smoothstep(9000.0, 34000.0, vDistM);
        col = mix(col, uFogColor, fogT * 0.58);
    }

    float alpha = smoothstep(0.0, 0.85, vEdge) * uOpacity;
    fragColor = vec4(clamp(col, 0.0, 1.0), alpha);
}
)GLSL";

constexpr const char* kOsmVertSrc = R"GLSL(#version 300 es
precision highp float;

layout(location = 0) in vec2 aPosXY;
layout(location = 1) in float aElevM;
layout(location = 2) in float aKind;
layout(location = 3) in float aEdge;

uniform mat4 uMvp;
uniform float uExaggeration;
uniform float uLiftM;

out float vKind;
out float vEdge;

void main() {
    float zM = aElevM * uExaggeration + uLiftM + aKind * 1.5;
    gl_Position = uMvp * vec4(aPosXY.x, aPosXY.y, zM, 1.0);
    vKind = aKind;
    vEdge = aEdge;
}
)GLSL";

constexpr const char* kOsmFragSrc = R"GLSL(#version 300 es
precision highp float;

in float vKind;
in float vEdge;
uniform float uOpacity;
out vec4 fragColor;

void main() {
    if (vEdge <= 0.02) discard;
    vec3 col;
    if (vKind < 0.5) {
        col = vec3(0.22, 0.78, 0.96); // real OSM streams & rivers
    } else if (vKind < 1.5) {
        col = vec3(0.98, 0.56, 0.24); // real OSM hiking trails (Coral)
    } else {
        col = vec3(0.99, 0.95, 0.78); // real OSM roads
    }
    fragColor = vec4(col, vEdge * uOpacity * 0.92);
}
)GLSL";

GLuint compileShader(GLenum type, const char* src) {
    GLuint s = glCreateShader(type);
    glShaderSource(s, 1, &src, nullptr);
    glCompileShader(s);
    GLint ok = 0;
    glGetShaderiv(s, GL_COMPILE_STATUS, &ok);
    if (!ok) {
        char log[1024];
        glGetShaderInfoLog(s, sizeof(log), nullptr, log);
        LOGE("Terrain shader compile failed: %s", log);
        glDeleteShader(s);
        return 0;
    }
    return s;
}

GLuint linkProgram(const char* vsSrc, const char* fsSrc) {
    GLuint vs = compileShader(GL_VERTEX_SHADER, vsSrc);
    GLuint fs = compileShader(GL_FRAGMENT_SHADER, fsSrc);
    if (!vs || !fs) {
        if (vs) glDeleteShader(vs);
        if (fs) glDeleteShader(fs);
        return 0;
    }
    GLuint p = glCreateProgram();
    glAttachShader(p, vs);
    glAttachShader(p, fs);
    glLinkProgram(p);
    glDeleteShader(vs);
    glDeleteShader(fs);
    GLint ok = 0;
    glGetProgramiv(p, GL_LINK_STATUS, &ok);
    if (!ok) {
        char log[1024];
        glGetProgramInfoLog(p, sizeof(log), nullptr, log);
        LOGE("Terrain program link failed: %s", log);
        glDeleteProgram(p);
        return 0;
    }
    return p;
}

struct TerrainUploadPayload {
    double centerLat = 0.0;
    double centerLng = 0.0;
    double originMercX01 = 0.0;
    double originMercY01 = 0.0;
    double cosOriginLat = 1.0;

    std::vector<float> meshVerts;     // 8 floats/vert: x, y, elev, u, v, edge, sx, sy
    std::vector<uint16_t> meshIndices;
    std::vector<float> osmVerts;      // 5 floats/vert: x, y, elev, kind, edge

    int satW = 0, satH = 0;
    std::vector<uint8_t> satRgba;
    int topoW = 0, topoH = 0;
    std::vector<uint8_t> topoRgba;
};

struct TerrainSharedState {
    std::mutex mu;
    std::shared_ptr<TerrainUploadPayload> pending;
    uint64_t version = 0;

    std::atomic<bool> visible{true};
    std::atomic<bool> useSatellite{true};
    std::atomic<bool> showOsm{true};
    std::atomic<float> exaggeration{2.4f};
    std::atomic<float> opacity{1.0f};
    std::atomic<bool> showAtmosphere{true};
    std::atomic<bool> darkMode{false};
};

class TerrainMeshLayerHost final : public mln::style::CustomLayerHost {
public:
    explicit TerrainMeshLayerHost(std::shared_ptr<TerrainSharedState> shared)
        : shared_(std::move(shared)) {}

    ~TerrainMeshLayerHost() override = default;

    void initialize(const mln::style::CustomLayerInitParameters&) override {
        terrainProg_ = linkProgram(kTerrainVertSrc, kTerrainFragSrc);
        osmProg_ = linkProgram(kOsmVertSrc, kOsmFragSrc);

        if (terrainProg_) {
            uTMvp_ = glGetUniformLocation(terrainProg_, "uMvp");
            uTExag_ = glGetUniformLocation(terrainProg_, "uExaggeration");
            uTCamXY_ = glGetUniformLocation(terrainProg_, "uCamLocalXY");
            uTTex_ = glGetUniformLocation(terrainProg_, "uTex");
            uTLightMix_ = glGetUniformLocation(terrainProg_, "uLightMix");
            uTSunDir_ = glGetUniformLocation(terrainProg_, "uSunDir");
            uTFogColor_ = glGetUniformLocation(terrainProg_, "uFogColor");
            uTFogEnabled_ = glGetUniformLocation(terrainProg_, "uFogEnabled");
            uTIsDark_ = glGetUniformLocation(terrainProg_, "uIsDark");
            uTOpacity_ = glGetUniformLocation(terrainProg_, "uOpacity");
        }
        if (osmProg_) {
            uOMvp_ = glGetUniformLocation(osmProg_, "uMvp");
            uOExag_ = glGetUniformLocation(osmProg_, "uExaggeration");
            uOLiftM_ = glGetUniformLocation(osmProg_, "uLiftM");
            uOOpacity_ = glGetUniformLocation(osmProg_, "uOpacity");
        }

        glGenVertexArrays(1, &meshVao_);
        glGenBuffers(1, &meshVbo_);
        glGenBuffers(1, &meshEbo_);
        glGenVertexArrays(1, &osmVao_);
        glGenBuffers(1, &osmVbo_);
        uploadedVersion_ = 0;
        LOGI("Initialized TerrainMeshLayerHost (tProg=%u, oProg=%u)", terrainProg_, osmProg_);
    }

    void render(const mln::style::CustomLayerRenderParameters& params) override {
        if (!shared_->visible.load(std::memory_order_relaxed)) return;
        if (params.zoom < 7.5) return;
        if (!terrainProg_) return;

        uploadIfNeeded();
        if (meshIdxCount_ == 0 || !activeMeta_) return;

        const double worldSize = 512.0 * std::pow(2.0, params.zoom);
        const double originWX = activeMeta_->originMercX01 * worldSize;
        const double originWY = activeMeta_->originMercY01 * worldSize;
        const double ppm = worldSize / (kEarthCircumference * activeMeta_->cosOriginLat);

        const double model[16] = {
            ppm,      0.0,      0.0, 0.0,
            0.0,     -ppm,      0.0, 0.0,
            0.0,      0.0,      ppm, 0.0,
            originWX, originWY, 0.0, 1.0,
        };
        float mvp[16];
        mulMat4Double(params.nearClippedProjectionMatrix.data(), model, mvp);

        const float exag = shared_->exaggeration.load(std::memory_order_relaxed);
        const bool useSat = shared_->useSatellite.load(std::memory_order_relaxed);
        const bool showOsm = shared_->showOsm.load(std::memory_order_relaxed);
        const float opacity = shared_->opacity.load(std::memory_order_relaxed);
        const bool fogOn = shared_->showAtmosphere.load(std::memory_order_relaxed);
        const bool isDark = shared_->darkMode.load(std::memory_order_relaxed);

        const double camMX = mercX01(params.longitude);
        const double camMY = mercY01(params.latitude);
        const float camEastM = static_cast<float>((camMX - activeMeta_->originMercX01) * kEarthCircumference * activeMeta_->cosOriginLat);
        const float camNorthM = static_cast<float>((activeMeta_->originMercY01 - camMY) * kEarthCircumference * activeMeta_->cosOriginLat);

        glEnable(GL_DEPTH_TEST);
        glDepthFunc(GL_LEQUAL);
        glDepthMask(GL_TRUE);
        glDisable(GL_CULL_FACE);
        glDisable(GL_STENCIL_TEST);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // 1. Real displaced 3D mountain terrain with satellite/topo drape
        glUseProgram(terrainProg_);
        glUniformMatrix4fv(uTMvp_, 1, GL_FALSE, mvp);
        glUniform1f(uTExag_, exag);
        glUniform2f(uTCamXY_, camEastM, camNorthM);
        glUniform1f(uTLightMix_, useSat ? 0.58f : 0.24f);
        glUniform3f(uTSunDir_, -0.58f, -0.58f, 0.56f);
        if (isDark) {
            glUniform3f(uTFogColor_, 0.035f, 0.067f, 0.110f);
            glUniform1f(uTIsDark_, 1.0f);
        } else {
            glUniform3f(uTFogColor_, 0.847f, 0.894f, 0.855f);
            glUniform1f(uTIsDark_, 0.0f);
        }
        glUniform1f(uTFogEnabled_, fogOn ? 1.0f : 0.0f);
        glUniform1f(uTOpacity_, opacity);

        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, useSat ? satTex_ : topoTex_);
        glUniform1i(uTTex_, 0);

        glBindVertexArray(meshVao_);
        glDrawElements(GL_TRIANGLES, static_cast<GLsizei>(meshIdxCount_), GL_UNSIGNED_SHORT, nullptr);
        glBindVertexArray(0);

        // 2. Real OSM roads, hiking trails & streams draped directly on the 3D mountain slopes
        if (showOsm && osmProg_ && osmVertCount_ > 0) {
            glUseProgram(osmProg_);
            glUniformMatrix4fv(uOMvp_, 1, GL_FALSE, mvp);
            glUniform1f(uOExag_, exag);
            // Scale tiny vertical anti-z-fighting lift gracefully across zoom levels
            const float liftM = static_cast<float>(std::clamp(18.0 * std::pow(2.0, 12.5 - params.zoom), 4.0, 35.0));
            glUniform1f(uOLiftM_, liftM);
            glUniform1f(uOOpacity_, opacity);
            glLineWidth(3.0f);

            glBindVertexArray(osmVao_);
            glDrawArrays(GL_LINES, 0, static_cast<GLsizei>(osmVertCount_));
            glBindVertexArray(0);
        }

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
        glUseProgram(0);
    }

    void contextLost() override {
        terrainProg_ = osmProg_ = 0;
        meshVao_ = meshVbo_ = meshEbo_ = 0;
        osmVao_ = osmVbo_ = 0;
        satTex_ = topoTex_ = 0;
        uploadedVersion_ = 0;
    }

    void deinitialize() override {
        if (meshVao_) glDeleteVertexArrays(1, &meshVao_);
        if (osmVao_) glDeleteVertexArrays(1, &osmVao_);
        if (meshVbo_) glDeleteBuffers(1, &meshVbo_);
        if (meshEbo_) glDeleteBuffers(1, &meshEbo_);
        if (osmVbo_) glDeleteBuffers(1, &osmVbo_);
        if (satTex_) glDeleteTextures(1, &satTex_);
        if (topoTex_) glDeleteTextures(1, &topoTex_);
        if (terrainProg_) glDeleteProgram(terrainProg_);
        if (osmProg_) glDeleteProgram(osmProg_);
        meshVao_ = osmVao_ = meshVbo_ = meshEbo_ = osmVbo_ = satTex_ = topoTex_ = terrainProg_ = osmProg_ = 0;
        uploadedVersion_ = 0;
    }

private:
    GLuint uploadRgbaTexture(int w, int h, const std::vector<uint8_t>& rgba, GLuint existingId) {
        if (w <= 0 || h <= 0 || rgba.size() < static_cast<size_t>(w) * h * 4) return existingId;
        GLuint id = existingId;
        if (!id) glGenTextures(1, &id);
        glBindTexture(GL_TEXTURE_2D, id);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, rgba.data());
        glGenerateMipmap(GL_TEXTURE_2D);
        return id;
    }

    void uploadIfNeeded() {
        std::shared_ptr<TerrainUploadPayload> next;
        uint64_t nextVer = 0;
        {
            std::lock_guard<std::mutex> lock(shared_->mu);
            if (shared_->version != uploadedVersion_ && shared_->pending) {
                next = shared_->pending;
                nextVer = shared_->version;
            }
        }
        if (!next) return;

        // Upload mesh VAO
        glBindVertexArray(meshVao_);
        glBindBuffer(GL_ARRAY_BUFFER, meshVbo_);
        glBufferData(GL_ARRAY_BUFFER,
                     static_cast<GLsizeiptr>(next->meshVerts.size() * sizeof(float)),
                     next->meshVerts.data(),
                     GL_STATIC_DRAW);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, meshEbo_);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER,
                     static_cast<GLsizeiptr>(next->meshIndices.size() * sizeof(uint16_t)),
                     next->meshIndices.data(),
                     GL_STATIC_DRAW);
        constexpr GLsizei kStride = 8 * sizeof(float);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, kStride, reinterpret_cast<void*>(0));
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1, 1, GL_FLOAT, GL_FALSE, kStride, reinterpret_cast<void*>(2 * sizeof(float)));
        glEnableVertexAttribArray(2);
        glVertexAttribPointer(2, 2, GL_FLOAT, GL_FALSE, kStride, reinterpret_cast<void*>(3 * sizeof(float)));
        glEnableVertexAttribArray(3);
        glVertexAttribPointer(3, 1, GL_FLOAT, GL_FALSE, kStride, reinterpret_cast<void*>(5 * sizeof(float)));
        glEnableVertexAttribArray(4);
        glVertexAttribPointer(4, 2, GL_FLOAT, GL_FALSE, kStride, reinterpret_cast<void*>(6 * sizeof(float)));
        glBindVertexArray(0);

        // Upload OSM lines VAO
        glBindVertexArray(osmVao_);
        glBindBuffer(GL_ARRAY_BUFFER, osmVbo_);
        glBufferData(GL_ARRAY_BUFFER,
                     static_cast<GLsizeiptr>(next->osmVerts.size() * sizeof(float)),
                     next->osmVerts.data(),
                     GL_STATIC_DRAW);
        constexpr GLsizei kOStride = 5 * sizeof(float);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, kOStride, reinterpret_cast<void*>(0));
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1, 1, GL_FLOAT, GL_FALSE, kOStride, reinterpret_cast<void*>(2 * sizeof(float)));
        glEnableVertexAttribArray(2);
        glVertexAttribPointer(2, 1, GL_FLOAT, GL_FALSE, kOStride, reinterpret_cast<void*>(3 * sizeof(float)));
        glEnableVertexAttribArray(3);
        glVertexAttribPointer(3, 1, GL_FLOAT, GL_FALSE, kOStride, reinterpret_cast<void*>(4 * sizeof(float)));
        glBindVertexArray(0);

        satTex_ = uploadRgbaTexture(next->satW, next->satH, next->satRgba, satTex_);
        topoTex_ = uploadRgbaTexture(next->topoW, next->topoH, next->topoRgba, topoTex_);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);

        meshIdxCount_ = static_cast<uint32_t>(next->meshIndices.size());
        osmVertCount_ = static_cast<uint32_t>(next->osmVerts.size() / 5);
        activeMeta_ = next;
        uploadedVersion_ = nextVer;
        LOGI("Uploaded terrain mesh v%llu (%u tris, %u osm verts, sat %dx%d)",
             static_cast<unsigned long long>(nextVer), meshIdxCount_ / 3, osmVertCount_, next->satW, next->satH);
    }

    std::shared_ptr<TerrainSharedState> shared_;
    std::shared_ptr<TerrainUploadPayload> activeMeta_;
    uint64_t uploadedVersion_ = 0;
    uint32_t meshIdxCount_ = 0;
    uint32_t osmVertCount_ = 0;

    GLuint terrainProg_ = 0, osmProg_ = 0;
    GLuint meshVao_ = 0, meshVbo_ = 0, meshEbo_ = 0;
    GLuint osmVao_ = 0, osmVbo_ = 0;
    GLuint satTex_ = 0, topoTex_ = 0;

    GLint uTMvp_ = -1, uTExag_ = -1, uTCamXY_ = -1, uTTex_ = -1, uTLightMix_ = -1;
    GLint uTSunDir_ = -1, uTFogColor_ = -1, uTFogEnabled_ = -1, uTIsDark_ = -1, uTOpacity_ = -1;
    GLint uOMvp_ = -1, uOExag_ = -1, uOLiftM_ = -1, uOOpacity_ = -1;
};

struct TerrainHandle {
    std::shared_ptr<TerrainSharedState> shared;
};

} // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_example_travelapp_feature_featuredmap_TerrainMeshCustomLayer_nativeCreateHandle(
    JNIEnv*,
    jclass) {
    auto* handle = new TerrainHandle{std::make_shared<TerrainSharedState>()};
    return reinterpret_cast<jlong>(handle);
}

JNIEXPORT jlong JNICALL
Java_com_example_travelapp_feature_featuredmap_TerrainMeshCustomLayer_nativeCreateHost(
    JNIEnv*,
    jclass,
    jlong handlePtr) {
    auto* handle = reinterpret_cast<TerrainHandle*>(handlePtr);
    if (!handle) return 0L;
    auto* host = new TerrainMeshLayerHost(handle->shared);
    return reinterpret_cast<jlong>(host);
}

JNIEXPORT void JNICALL
Java_com_example_travelapp_feature_featuredmap_TerrainMeshCustomLayer_nativeDestroyHandle(
    JNIEnv*,
    jclass,
    jlong handlePtr) {
    delete reinterpret_cast<TerrainHandle*>(handlePtr);
}

JNIEXPORT jboolean JNICALL
Java_com_example_travelapp_feature_featuredmap_TerrainMeshCustomLayer_nativeUploadTerrain(
    JNIEnv* env,
    jclass,
    jlong handlePtr,
    jdouble centerLat,
    jdouble centerLng,
    jfloatArray meshVertsArr,
    jshortArray meshIndicesArr,
    jfloatArray osmVertsArr,
    jint satW,
    jint satH,
    jbyteArray satRgbaArr,
    jint topoW,
    jint topoH,
    jbyteArray topoRgbaArr) {
    auto* handle = reinterpret_cast<TerrainHandle*>(handlePtr);
    if (!handle || !meshVertsArr || !meshIndicesArr) return JNI_FALSE;

    auto payload = std::make_shared<TerrainUploadPayload>();
    payload->centerLat = centerLat;
    payload->centerLng = centerLng;
    payload->originMercX01 = mercX01(centerLng);
    payload->originMercY01 = mercY01(centerLat);
    payload->cosOriginLat = std::cos(centerLat * (kPi / 180.0));

    const jsize mvLen = env->GetArrayLength(meshVertsArr);
    payload->meshVerts.resize(static_cast<size_t>(mvLen));
    env->GetFloatArrayRegion(meshVertsArr, 0, mvLen, payload->meshVerts.data());

    const jsize miLen = env->GetArrayLength(meshIndicesArr);
    payload->meshIndices.resize(static_cast<size_t>(miLen));
    env->GetShortArrayRegion(meshIndicesArr, 0, miLen, reinterpret_cast<jshort*>(payload->meshIndices.data()));

    if (osmVertsArr) {
        const jsize ovLen = env->GetArrayLength(osmVertsArr);
        if (ovLen > 0) {
            payload->osmVerts.resize(static_cast<size_t>(ovLen));
            env->GetFloatArrayRegion(osmVertsArr, 0, ovLen, payload->osmVerts.data());
        }
    }

    if (satRgbaArr && satW > 0 && satH > 0) {
        const jsize len = env->GetArrayLength(satRgbaArr);
        payload->satW = satW;
        payload->satH = satH;
        payload->satRgba.resize(static_cast<size_t>(len));
        env->GetByteArrayRegion(satRgbaArr, 0, len, reinterpret_cast<jbyte*>(payload->satRgba.data()));
    }

    if (topoRgbaArr && topoW > 0 && topoH > 0) {
        const jsize len = env->GetArrayLength(topoRgbaArr);
        payload->topoW = topoW;
        payload->topoH = topoH;
        payload->topoRgba.resize(static_cast<size_t>(len));
        env->GetByteArrayRegion(topoRgbaArr, 0, len, reinterpret_cast<jbyte*>(payload->topoRgba.data()));
    }

    {
        std::lock_guard<std::mutex> lock(handle->shared->mu);
        handle->shared->pending = std::move(payload);
        handle->shared->version++;
    }
    LOGI("Staged terrain payload (%d verts, %d indices)", mvLen / 8, miLen);
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_example_travelapp_feature_featuredmap_TerrainMeshCustomLayer_nativeSetParams(
    JNIEnv*,
    jclass,
    jlong handlePtr,
    jboolean visible,
    jboolean useSatellite,
    jboolean showOsm,
    jfloat exaggeration,
    jfloat opacity,
    jboolean showAtmosphere,
    jboolean darkMode) {
    auto* handle = reinterpret_cast<TerrainHandle*>(handlePtr);
    if (!handle) return;
    handle->shared->visible.store(visible == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->useSatellite.store(useSatellite == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->showOsm.store(showOsm == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->exaggeration.store(exaggeration, std::memory_order_relaxed);
    handle->shared->opacity.store(opacity, std::memory_order_relaxed);
    handle->shared->showAtmosphere.store(showAtmosphere == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->darkMode.store(darkMode == JNI_TRUE, std::memory_order_relaxed);
}

} // extern "C"
