#include <GLES3/gl3.h>
#include <android/log.h>
#include <jni.h>

#include <mln/style/layers/custom_layer_host.hpp>
#include <mln/style/layers/custom_layer_init_parameters.hpp>
#include <mln/style/layers/custom_layer_render_parameters.hpp>

#include <algorithm>
#include <array>
#include <atomic>
#include <cmath>
#include <cstdint>
#include <cstring>
#include <memory>
#include <mutex>
#include <vector>

#define LOG_TAG "TovNaBridgeGL"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

constexpr double kPi = 3.14159265358979323846;
constexpr double kEarthCircumference = 40075016.68557849;

constexpr const char* kBridgeVertSrc = R"GLSL(#version 300 es
precision highp float;

layout(location = 0) in vec2 aPosXY;
layout(location = 1) in vec2 aZFixLift;
layout(location = 2) in vec3 aNormal;
layout(location = 3) in vec3 aColor;

uniform mat4 uMvp;
uniform float uHeightScale;
uniform vec2 uCamLocalXY;

out vec3 vNormal;
out vec3 vColor;
out float vDistM;
out float vHeightM;

void main() {
    float zM = aZFixLift.x + aZFixLift.y * uHeightScale;
    gl_Position = uMvp * vec4(aPosXY.x, aPosXY.y, zM, 1.0);
    vNormal = aNormal;
    vColor = aColor;
    vDistM = length(aPosXY - uCamLocalXY);
    vHeightM = zM;
}
)GLSL";

constexpr const char* kBridgeFragSrc = R"GLSL(#version 300 es
precision mediump float;

in vec3 vNormal;
in vec3 vColor;
in float vDistM;
in float vHeightM;

uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uAmbientSky;
uniform vec3 uAmbientGround;
uniform vec3 uFogColor;
uniform float uFogEnabled;
uniform float uIsDark;

out vec4 fragColor;

void main() {
    vec3 n = normalize(vNormal);
    float ndl = max(dot(n, normalize(uSunDir)), 0.0);
    float hemi = clamp(n.z * 0.5 + 0.5, 0.0, 1.0);
    vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi);

    // Subtle specular sheen only on sun-catching concrete rims (keeps matte asphalt rich dark charcoal!)
    vec3 viewDir = normalize(vec3(0.25, -0.45, 0.85));
    vec3 halfVec = normalize(normalize(uSunDir) + viewDir);
    float spec = pow(max(dot(n, halfVec), 0.0), 22.0) * (uIsDark > 0.5 ? 0.03 : 0.05);

    // Ambient occlusion grounding near road level (0..1.6m)
    float ao = mix(0.86, 1.0, clamp(vHeightM / 1.6, 0.0, 1.0));

    // Dark theme pulls bright concrete tones down gracefully to match night palette
    vec3 baseCol = mix(vColor, vColor * vec3(0.50, 0.58, 0.68), uIsDark);
    vec3 lit = baseCol * (ambient + uSunColor * ndl * 0.48) * ao + uSunColor * spec * ndl;

    // Atmospheric distance depth fog matching MapLibre horizon haze
    if (uFogEnabled > 0.5) {
        float fogT = smoothstep(550.0, 2600.0, vDistM);
        lit = mix(lit, uFogColor, fogT * 0.62);
    }

    fragColor = vec4(clamp(lit, 0.0, 1.0), 1.0);
}
)GLSL";

constexpr const char* kShadowVertSrc = R"GLSL(#version 300 es
precision highp float;

layout(location = 0) in vec2 aPosXY;
layout(location = 1) in float aZLift;
layout(location = 2) in float aAlpha;

uniform mat4 uMvp;
uniform float uHeightScale;
uniform vec2 uShadowOffsetRatio;

out float vAlpha;

void main() {
    float h = aZLift * uHeightScale;
    vec2 shifted = aPosXY + uShadowOffsetRatio * h;
    gl_Position = uMvp * vec4(shifted.x, shifted.y, 0.08, 1.0);
    vAlpha = aAlpha;
}
)GLSL";

constexpr const char* kShadowFragSrc = R"GLSL(#version 300 es
precision mediump float;

in float vAlpha;
uniform vec3 uShadowColor;
uniform float uShadowMult;
out vec4 fragColor;

void main() {
    if (vAlpha <= 0.01) discard;
    fragColor = vec4(uShadowColor, vAlpha * uShadowMult);
}
)GLSL";

GLuint compileShader(GLenum type, const char* src) {
    GLuint shader = glCreateShader(type);
    glShaderSource(shader, 1, &src, nullptr);
    glCompileShader(shader);
    GLint ok = 0;
    glGetShaderiv(shader, GL_COMPILE_STATUS, &ok);
    if (!ok) {
        char log[1024];
        glGetShaderInfoLog(shader, sizeof(log), nullptr, log);
        LOGE("Shader compile failed: %s", log);
        glDeleteShader(shader);
        return 0;
    }
    return shader;
}

GLuint linkProgram(const char* vertSrc, const char* fragSrc) {
    GLuint vs = compileShader(GL_VERTEX_SHADER, vertSrc);
    GLuint fs = compileShader(GL_FRAGMENT_SHADER, fragSrc);
    if (!vs || !fs) {
        if (vs) glDeleteShader(vs);
        if (fs) glDeleteShader(fs);
        return 0;
    }
    GLuint prog = glCreateProgram();
    glAttachShader(prog, vs);
    glAttachShader(prog, fs);
    glLinkProgram(prog);
    glDeleteShader(vs);
    glDeleteShader(fs);
    GLint ok = 0;
    glGetProgramiv(prog, GL_LINK_STATUS, &ok);
    if (!ok) {
        char log[1024];
        glGetProgramInfoLog(prog, sizeof(log), nullptr, log);
        LOGE("Program link failed: %s", log);
        glDeleteProgram(prog);
        return 0;
    }
    return prog;
}

inline double mercX01(double lngDeg) {
    return (lngDeg + 180.0) / 360.0;
}

inline double mercY01(double latDeg) {
    double lat = std::clamp(latDeg, -85.05112878, 85.05112878);
    double rad = lat * (kPi / 180.0);
    return (1.0 - std::log(std::tan(rad) + 1.0 / std::cos(rad)) / kPi) * 0.5;
}

inline void mulMat4Double(const double a[16], const double b[16], float out[16]) {
    // Column-major: out = a * b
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

struct BridgeMeshData {
    double originLng = 0.0;
    double originLat = 0.0;
    double originMercX01 = 0.0;
    double originMercY01 = 0.0;
    double cosOriginLat = 1.0;
    std::vector<float> verts;
    std::vector<uint32_t> indices;
    std::vector<float> sVerts;
    std::vector<uint32_t> sIndices;
    uint32_t idxCount = 0;
    uint32_t sIdxCount = 0;
};

struct BridgeSharedState {
    std::mutex mu;
    std::shared_ptr<BridgeMeshData> pendingMesh;
    uint64_t meshVersion = 0;

    std::atomic<bool> visible{true};
    std::atomic<float> heightScale{1.0f};
    std::atomic<bool> showShadows{true};
    std::atomic<bool> showAtmosphere{true};
    std::atomic<bool> darkMode{false};
};

class SlopedBridgeLayerHost final : public mln::style::CustomLayerHost {
public:
    explicit SlopedBridgeLayerHost(std::shared_ptr<BridgeSharedState> shared)
        : shared_(std::move(shared)) {}

    ~SlopedBridgeLayerHost() override = default;

    void initialize(const mln::style::CustomLayerInitParameters&) override {
        bridgeProg_ = linkProgram(kBridgeVertSrc, kBridgeFragSrc);
        shadowProg_ = linkProgram(kShadowVertSrc, kShadowFragSrc);
        if (bridgeProg_) {
            uBridgeMvp_ = glGetUniformLocation(bridgeProg_, "uMvp");
            uBridgeHeightScale_ = glGetUniformLocation(bridgeProg_, "uHeightScale");
            uBridgeCamXY_ = glGetUniformLocation(bridgeProg_, "uCamLocalXY");
            uSunDir_ = glGetUniformLocation(bridgeProg_, "uSunDir");
            uSunColor_ = glGetUniformLocation(bridgeProg_, "uSunColor");
            uAmbientSky_ = glGetUniformLocation(bridgeProg_, "uAmbientSky");
            uAmbientGround_ = glGetUniformLocation(bridgeProg_, "uAmbientGround");
            uFogColor_ = glGetUniformLocation(bridgeProg_, "uFogColor");
            uFogEnabled_ = glGetUniformLocation(bridgeProg_, "uFogEnabled");
            uIsDark_ = glGetUniformLocation(bridgeProg_, "uIsDark");
        }
        if (shadowProg_) {
            uShadowMvp_ = glGetUniformLocation(shadowProg_, "uMvp");
            uShadowHeightScale_ = glGetUniformLocation(shadowProg_, "uHeightScale");
            uShadowOffsetRatio_ = glGetUniformLocation(shadowProg_, "uShadowOffsetRatio");
            uShadowColor_ = glGetUniformLocation(shadowProg_, "uShadowColor");
            uShadowMult_ = glGetUniformLocation(shadowProg_, "uShadowMult");
        }
        glGenBuffers(1, &vbo_);
        glGenBuffers(1, &ebo_);
        glGenBuffers(1, &sVbo_);
        glGenBuffers(1, &sEbo_);
        glGenVertexArrays(1, &vao_);
        glGenVertexArrays(1, &sVao_);
        uploadedVersion_ = 0;
        LOGI("Initialized SlopedBridgeLayerHost (prog=%u, shadow=%u)", bridgeProg_, shadowProg_);
    }

    void render(const mln::style::CustomLayerRenderParameters& params) override {
        if (!shared_->visible.load(std::memory_order_relaxed)) return;
        if (params.zoom < 12.0) return;
        if (!bridgeProg_ || !shadowProg_) return;

        uploadPendingMeshIfNeeded();
        if (idxCount_ == 0 || !activeMeta_) return;

        const double worldSize = 512.0 * std::pow(2.0, params.zoom);
        const double originWX = activeMeta_->originMercX01 * worldSize;
        const double originWY = activeMeta_->originMercY01 * worldSize;
        const double ppm = worldSize / (kEarthCircumference * activeMeta_->cosOriginLat);

        // Local ENU meters -> MapLibre world pixels (Mercator Y points South!)
        const double model[16] = {
            ppm,   0.0,   0.0, 0.0,
            0.0,  -ppm,   0.0, 0.0,
            0.0,   0.0,   ppm, 0.0,
            originWX, originWY, 0.0, 1.0,
        };
        float mvp[16];
        mulMat4Double(params.nearClippedProjectionMatrix.data(), model, mvp);

        const float heightScale = shared_->heightScale.load(std::memory_order_relaxed);
        const bool showShadows = shared_->showShadows.load(std::memory_order_relaxed);
        const bool showAtmosphere = shared_->showAtmosphere.load(std::memory_order_relaxed);
        const bool isDark = shared_->darkMode.load(std::memory_order_relaxed);

        const double camMX = mercX01(params.longitude);
        const double camMY = mercY01(params.latitude);
        const float camEastM = static_cast<float>((camMX - activeMeta_->originMercX01) * kEarthCircumference * activeMeta_->cosOriginLat);
        const float camNorthM = static_cast<float>((activeMeta_->originMercY01 - camMY) * kEarthCircumference * activeMeta_->cosOriginLat);

        glEnable(GL_DEPTH_TEST);
        glDepthFunc(GL_LEQUAL);
        glDisable(GL_CULL_FACE);
        glDisable(GL_STENCIL_TEST);

        // 1) Cast shadow pass (soft transparent NE shadow shifted proportionally to elevated height!)
        if (showShadows && sIdxCount_ > 0) {
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glDepthMask(GL_FALSE);

            glUseProgram(shadowProg_);
            glUniformMatrix4fv(uShadowMvp_, 1, GL_FALSE, mvp);
            glUniform1f(uShadowHeightScale_, heightScale);
            // SW 225 deg sun -> clear, readable Google/Apple Maps NE cast shadow (+east, +north)
            glUniform2f(uShadowOffsetRatio_, 1.65f, 1.45f);
            if (isDark) {
                glUniform3f(uShadowColor_, 0.01f, 0.03f, 0.06f);
                glUniform1f(uShadowMult_, 1.55f);
            } else {
                glUniform3f(uShadowColor_, 0.16f, 0.24f, 0.34f);
                glUniform1f(uShadowMult_, 1.15f);
            }

            glBindVertexArray(sVao_);
            glDrawElements(GL_TRIANGLES, static_cast<GLsizei>(sIdxCount_), GL_UNSIGNED_INT, nullptr);
            glBindVertexArray(0);
        }

        // 2) Solid sunlit sloped bridge deck, parapets, fascia, soffit & piers
        glDisable(GL_BLEND);
        glDepthMask(GL_TRUE);

        glUseProgram(bridgeProg_);
        glUniformMatrix4fv(uBridgeMvp_, 1, GL_FALSE, mvp);
        glUniform1f(uBridgeHeightScale_, heightScale);
        glUniform2f(uBridgeCamXY_, camEastM, camNorthM);
        // SW 225 deg, ~34 deg elevation sun vector in ENU meters
        glUniform3f(uSunDir_, -0.58f, -0.58f, 0.56f);
        if (isDark) {
            glUniform3f(uSunColor_, 0.72f, 0.84f, 1.0f);
            glUniform3f(uAmbientSky_, 0.38f, 0.48f, 0.60f);
            glUniform3f(uAmbientGround_, 0.22f, 0.26f, 0.32f);
            glUniform3f(uFogColor_, 0.031f, 0.063f, 0.102f); // #08101A
            glUniform1f(uIsDark_, 1.0f);
        } else {
            glUniform3f(uSunColor_, 1.0f, 0.955f, 0.88f); // warm SW afternoon sun
            glUniform3f(uAmbientSky_, 0.68f, 0.72f, 0.76f);
            glUniform3f(uAmbientGround_, 0.46f, 0.48f, 0.50f);
            glUniform3f(uFogColor_, 0.847f, 0.894f, 0.855f); // #D8E4DA
            glUniform1f(uIsDark_, 0.0f);
        }
        glUniform1f(uFogEnabled_, showAtmosphere ? 1.0f : 0.0f);

        glBindVertexArray(vao_);
        glDrawElements(GL_TRIANGLES, static_cast<GLsizei>(idxCount_), GL_UNSIGNED_INT, nullptr);
        glBindVertexArray(0);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
        glUseProgram(0);
    }

    void contextLost() override {
        bridgeProg_ = 0;
        shadowProg_ = 0;
        vbo_ = ebo_ = sVbo_ = sEbo_ = 0;
        vao_ = sVao_ = 0;
        uploadedVersion_ = 0;
    }

    void deinitialize() override {
        if (vao_) glDeleteVertexArrays(1, &vao_);
        if (sVao_) glDeleteVertexArrays(1, &sVao_);
        if (vbo_) glDeleteBuffers(1, &vbo_);
        if (ebo_) glDeleteBuffers(1, &ebo_);
        if (sVbo_) glDeleteBuffers(1, &sVbo_);
        if (sEbo_) glDeleteBuffers(1, &sEbo_);
        if (bridgeProg_) glDeleteProgram(bridgeProg_);
        if (shadowProg_) glDeleteProgram(shadowProg_);
        vao_ = sVao_ = vbo_ = ebo_ = sVbo_ = sEbo_ = bridgeProg_ = shadowProg_ = 0;
        uploadedVersion_ = 0;
    }

private:
    void uploadPendingMeshIfNeeded() {
        std::shared_ptr<BridgeMeshData> next;
        uint64_t nextVer = 0;
        {
            std::lock_guard<std::mutex> lock(shared_->mu);
            if (shared_->meshVersion != uploadedVersion_ && shared_->pendingMesh) {
                next = shared_->pendingMesh;
                nextVer = shared_->meshVersion;
            }
        }
        if (!next) return;

        // Upload main bridge VAO
        glBindVertexArray(vao_);
        glBindBuffer(GL_ARRAY_BUFFER, vbo_);
        glBufferData(GL_ARRAY_BUFFER,
                     static_cast<GLsizeiptr>(next->verts.size() * sizeof(float)),
                     next->verts.data(),
                     GL_STATIC_DRAW);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ebo_);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER,
                     static_cast<GLsizeiptr>(next->indices.size() * sizeof(uint32_t)),
                     next->indices.data(),
                     GL_STATIC_DRAW);
        constexpr GLsizei kStride = 10 * sizeof(float);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, kStride, reinterpret_cast<void*>(0));
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1, 2, GL_FLOAT, GL_FALSE, kStride, reinterpret_cast<void*>(2 * sizeof(float)));
        glEnableVertexAttribArray(2);
        glVertexAttribPointer(2, 3, GL_FLOAT, GL_FALSE, kStride, reinterpret_cast<void*>(4 * sizeof(float)));
        glEnableVertexAttribArray(3);
        glVertexAttribPointer(3, 3, GL_FLOAT, GL_FALSE, kStride, reinterpret_cast<void*>(7 * sizeof(float)));
        glBindVertexArray(0);

        // Upload cast shadow VAO
        glBindVertexArray(sVao_);
        glBindBuffer(GL_ARRAY_BUFFER, sVbo_);
        glBufferData(GL_ARRAY_BUFFER,
                     static_cast<GLsizeiptr>(next->sVerts.size() * sizeof(float)),
                     next->sVerts.data(),
                     GL_STATIC_DRAW);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, sEbo_);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER,
                     static_cast<GLsizeiptr>(next->sIndices.size() * sizeof(uint32_t)),
                     next->sIndices.data(),
                     GL_STATIC_DRAW);
        constexpr GLsizei kSStride = 4 * sizeof(float);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, kSStride, reinterpret_cast<void*>(0));
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1, 1, GL_FLOAT, GL_FALSE, kSStride, reinterpret_cast<void*>(2 * sizeof(float)));
        glEnableVertexAttribArray(2);
        glVertexAttribPointer(2, 1, GL_FLOAT, GL_FALSE, kSStride, reinterpret_cast<void*>(3 * sizeof(float)));
        glBindVertexArray(0);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);

        idxCount_ = next->idxCount;
        sIdxCount_ = next->sIdxCount;
        activeMeta_ = std::move(next);
        uploadedVersion_ = nextVer;
        LOGI("Uploaded bridge mesh v%llu (%u tris, %u shadow tris)",
             static_cast<unsigned long long>(nextVer), idxCount_ / 3, sIdxCount_ / 3);
    }

    std::shared_ptr<BridgeSharedState> shared_;
    std::shared_ptr<BridgeMeshData> activeMeta_;
    uint64_t uploadedVersion_ = 0;
    uint32_t idxCount_ = 0;
    uint32_t sIdxCount_ = 0;

    GLuint bridgeProg_ = 0;
    GLuint shadowProg_ = 0;
    GLuint vao_ = 0, sVao_ = 0;
    GLuint vbo_ = 0, ebo_ = 0, sVbo_ = 0, sEbo_ = 0;

    GLint uBridgeMvp_ = -1, uBridgeHeightScale_ = -1, uBridgeCamXY_ = -1;
    GLint uSunDir_ = -1, uSunColor_ = -1, uAmbientSky_ = -1, uAmbientGround_ = -1;
    GLint uFogColor_ = -1, uFogEnabled_ = -1, uIsDark_ = -1;

    GLint uShadowMvp_ = -1, uShadowHeightScale_ = -1, uShadowOffsetRatio_ = -1;
    GLint uShadowColor_ = -1, uShadowMult_ = -1;
};

struct BridgeHandle {
    std::shared_ptr<BridgeSharedState> shared;
};

} // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_example_travelapp_feature_featuredmap_SlopedBridgeCustomLayer_nativeCreateHandle(
    JNIEnv*,
    jclass) {
    auto* handle = new BridgeHandle{std::make_shared<BridgeSharedState>()};
    return reinterpret_cast<jlong>(handle);
}

JNIEXPORT jlong JNICALL
Java_com_example_travelapp_feature_featuredmap_SlopedBridgeCustomLayer_nativeCreateHost(
    JNIEnv*,
    jclass,
    jlong handlePtr) {
    auto* handle = reinterpret_cast<BridgeHandle*>(handlePtr);
    if (!handle) return 0L;
    auto* host = new SlopedBridgeLayerHost(handle->shared);
    return reinterpret_cast<jlong>(host);
}

JNIEXPORT void JNICALL
Java_com_example_travelapp_feature_featuredmap_SlopedBridgeCustomLayer_nativeDestroyHandle(
    JNIEnv*,
    jclass,
    jlong handlePtr) {
    delete reinterpret_cast<BridgeHandle*>(handlePtr);
}

JNIEXPORT jboolean JNICALL
Java_com_example_travelapp_feature_featuredmap_SlopedBridgeCustomLayer_nativeUploadMesh(
    JNIEnv* env,
    jclass,
    jlong handlePtr,
    jbyteArray bytes) {
    auto* handle = reinterpret_cast<BridgeHandle*>(handlePtr);
    if (!handle || !bytes) return JNI_FALSE;

    const jsize len = env->GetArrayLength(bytes);
    if (len < 40) return JNI_FALSE;

    std::vector<uint8_t> buf(static_cast<size_t>(len));
    env->GetByteArrayRegion(bytes, 0, len, reinterpret_cast<jbyte*>(buf.data()));

    if (std::memcmp(buf.data(), "TNB3", 4) != 0) {
        LOGE("Invalid TNB3 magic");
        return JNI_FALSE;
    }

    size_t off = 4;
    auto readU32 = [&](uint32_t& out) {
        std::memcpy(&out, buf.data() + off, 4);
        off += 4;
    };
    auto readF64 = [&](double& out) {
        std::memcpy(&out, buf.data() + off, 8);
        off += 8;
    };

    uint32_t version = 0, vertCount = 0, idxCount = 0, sVertCount = 0, sIdxCount = 0;
    double originLng = 0.0, originLat = 0.0;
    readU32(version);
    readF64(originLng);
    readF64(originLat);
    readU32(vertCount);
    readU32(idxCount);
    readU32(sVertCount);
    readU32(sIdxCount);

    const size_t vertsBytes = static_cast<size_t>(vertCount) * 10 * sizeof(float);
    const size_t idxBytes = static_cast<size_t>(idxCount) * sizeof(uint32_t);
    const size_t sVertsBytes = static_cast<size_t>(sVertCount) * 4 * sizeof(float);
    const size_t sIdxBytes = static_cast<size_t>(sIdxCount) * sizeof(uint32_t);
    if (off + vertsBytes + idxBytes + sVertsBytes + sIdxBytes > buf.size()) {
        LOGE("Truncated TNB3 mesh payload");
        return JNI_FALSE;
    }

    auto mesh = std::make_shared<BridgeMeshData>();
    mesh->originLng = originLng;
    mesh->originLat = originLat;
    mesh->originMercX01 = mercX01(originLng);
    mesh->originMercY01 = mercY01(originLat);
    mesh->cosOriginLat = std::cos(originLat * (kPi / 180.0));
    mesh->idxCount = idxCount;
    mesh->sIdxCount = sIdxCount;

    mesh->verts.resize(static_cast<size_t>(vertCount) * 10);
    std::memcpy(mesh->verts.data(), buf.data() + off, vertsBytes);
    off += vertsBytes;

    mesh->indices.resize(idxCount);
    std::memcpy(mesh->indices.data(), buf.data() + off, idxBytes);
    off += idxBytes;

    mesh->sVerts.resize(static_cast<size_t>(sVertCount) * 4);
    std::memcpy(mesh->sVerts.data(), buf.data() + off, sVertsBytes);
    off += sVertsBytes;

    mesh->sIndices.resize(sIdxCount);
    std::memcpy(mesh->sIndices.data(), buf.data() + off, sIdxBytes);

    {
        std::lock_guard<std::mutex> lock(handle->shared->mu);
        handle->shared->pendingMesh = std::move(mesh);
        handle->shared->meshVersion++;
    }
    LOGI("Staged TNB3 mesh v%u (%u verts, %u tris, %u shadow tris)", version, vertCount, idxCount / 3, sIdxCount / 3);
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_example_travelapp_feature_featuredmap_SlopedBridgeCustomLayer_nativeSetParams(
    JNIEnv*,
    jclass,
    jlong handlePtr,
    jboolean visible,
    jfloat heightScale,
    jboolean showShadows,
    jboolean showAtmosphere,
    jboolean darkMode) {
    auto* handle = reinterpret_cast<BridgeHandle*>(handlePtr);
    if (!handle) return;
    handle->shared->visible.store(visible == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->heightScale.store(heightScale, std::memory_order_relaxed);
    handle->shared->showShadows.store(showShadows == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->showAtmosphere.store(showAtmosphere == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->darkMode.store(darkMode == JNI_TRUE, std::memory_order_relaxed);
}

} // extern "C"
