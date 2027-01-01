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

// 1) Displaced real DEM terrain mesh (matching active MapLibre fog/tint!)
constexpr const char* kTerrainVertSrc = R"GLSL(#version 300 es
precision highp float;

layout(location = 0) in vec2 aPosXY;
layout(location = 1) in float aElevM;
layout(location = 2) in vec2 aUV;
layout(location = 3) in float aEdge;
layout(location = 4) in vec2 aSlopeXY;

uniform highp mat4 uMvp;
uniform highp float uExaggeration;
uniform highp vec2 uCamLocalXY;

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
precision mediump float;

in vec2 vUV;
in float vEdge;
in vec2 vSlopeXY;
in float vElevM;
in float vDistM;

uniform sampler2D uTex;
uniform highp float uExaggeration;
uniform highp float uLightMix;
uniform highp vec3 uSunDir;
uniform highp vec3 uFogColor;
uniform highp vec3 uTintColor;
uniform highp float uFogEnabled;
uniform highp float uIsDark;
uniform highp float uOpacity;

out vec4 fragColor;

void main() {
    if (vEdge <= 0.005) discard;
    vec3 base = texture(uTex, vUV).rgb;

    vec3 n = normalize(vec3(-vSlopeXY.x * uExaggeration, -vSlopeXY.y * uExaggeration, 1.0));
    float ndl = max(dot(n, normalize(uSunDir)), 0.0);
    float ambient = mix(0.46, 0.72, clamp(n.z * 0.5 + 0.5, 0.0, 1.0));
    float shade = mix(1.0, ambient + 0.62 * ndl, uLightMix);

    vec3 col = base * shade * uTintColor;
    col = mix(col, col * vec3(0.56, 0.66, 0.78), uIsDark);

    // Subtle sunlit ridge highlight on high plateau cliffs
    float ridgeBoost = smoothstep(160.0, 420.0, vElevM) * 0.055 * (1.0 - uIsDark);
    col += vec3(ridgeBoost * 0.9, ridgeBoost * 1.0, ridgeBoost * 0.75);

    if (uFogEnabled > 0.5) {
        float fogT = smoothstep(10500.0, 38000.0, vDistM);
        col = mix(col, uFogColor, fogT * 0.52);
    }

    float alpha = smoothstep(0.0, 0.78, vEdge) * uOpacity;
    fragColor = vec4(clamp(col, 0.0, 1.0), alpha);
}
)GLSL";

// 2) TNV3 zoom-adaptive 3D road/casing/bridge/water/trail & junction-cleared lane-marking ribbons
constexpr const char* kRibbonVertSrc = R"GLSL(#version 300 es
precision highp float;

layout(location = 0) in vec2 aCenterXY;
layout(location = 1) in float aElevM;
layout(location = 2) in float aLiftM;
layout(location = 3) in vec2 aPerpXY;
layout(location = 4) in float aOffsetM;
layout(location = 5) in float aTag;
layout(location = 6) in vec3 aColor;
layout(location = 7) in float aDash;

uniform highp mat4 uMvp;
uniform highp float uExaggeration;
uniform highp float uLiftScale;
uniform highp float uMajorScale;
uniform highp float uMinorScale;
uniform highp float uTrailScale;
uniform highp vec2 uCamLocalXY;

out vec3 vColor;
out float vDash;
out float vTag;
out float vDistM;

void main() {
    float wScale = 1.0;
    if (aTag > 2.5) {
        wScale = uTrailScale;
    } else if (aTag > 1.5) {
        wScale = uMinorScale;
    } else if (aTag > 0.5) {
        wScale = uMajorScale;
    }
    vec2 posXY = aCenterXY + aPerpXY * (aOffsetM * wScale);
    float zM = aElevM * uExaggeration + aLiftM * uLiftScale;
    gl_Position = uMvp * vec4(posXY.x, posXY.y, zM, 1.0);
    vColor = aColor;
    vDash = aDash;
    vTag = aTag;
    vDistM = length(posXY - uCamLocalXY);
}
)GLSL";

constexpr const char* kRibbonFragSrc = R"GLSL(#version 300 es
precision mediump float;

in vec3 vColor;
in float vDash;
in float vTag;
in float vDistM;

uniform highp float uZoom;
uniform highp vec3 uFogColor;
uniform highp vec3 uTintColor;
uniform highp float uFogEnabled;
uniform highp float uIsDark;
uniform highp float uOpacity;

out vec4 fragColor;

void main() {
    float layerAlpha = 1.0;
    if (vTag < 0.5) {
        // Junction-cleared lane markings: hide below z=13.7 to prevent sub-pixel speckles!
        layerAlpha = smoothstep(13.7, 14.7, uZoom);
        if (layerAlpha <= 0.02) discard;
        if (vDash >= 0.0) {
            float p = mod(vDash, 11.5);
            if (p > 5.4) discard;
        }
    } else if (vTag > 2.5) {
        // Hiking trails / paths: smoothly fade in past z=11.6
        layerAlpha = smoothstep(11.6, 12.6, uZoom);
        if (layerAlpha <= 0.02) discard;
    } else if (vTag > 1.5) {
        // Local residential / village roads: smoothly fade in past z=11.3
        layerAlpha = smoothstep(11.3, 12.3, uZoom);
        if (layerAlpha <= 0.02) discard;
    }

    vec3 col = vColor * uTintColor;
    col = mix(col, col * vec3(0.55, 0.62, 0.72), uIsDark);
    if (uFogEnabled > 0.5) {
        float fogT = smoothstep(10500.0, 38000.0, vDistM);
        col = mix(col, uFogColor, fogT * 0.48);
    }
    fragColor = vec4(clamp(col, 0.0, 1.0), layerAlpha * uOpacity);
}
)GLSL";

// 3) 3D buildings & temples seated flush on real DEM elevation
constexpr const char* kBldVertSrc = R"GLSL(#version 300 es
precision highp float;

layout(location = 0) in vec2 aPosXY;
layout(location = 1) in float aBaseElevM;
layout(location = 2) in float aHeightM;
layout(location = 3) in vec3 aNormal;
layout(location = 4) in vec3 aColor;

uniform highp mat4 uMvp;
uniform highp float uExaggeration;
uniform highp vec2 uCamLocalXY;

out vec3 vNormal;
out vec3 vColor;
out float vDistM;
out float vH;

void main() {
    float zM = aBaseElevM * uExaggeration + aHeightM;
    gl_Position = uMvp * vec4(aPosXY.x, aPosXY.y, zM, 1.0);
    vNormal = aNormal;
    vColor = aColor;
    vDistM = length(aPosXY - uCamLocalXY);
    vH = aHeightM;
}
)GLSL";

constexpr const char* kBldFragSrc = R"GLSL(#version 300 es
precision mediump float;

in vec3 vNormal;
in vec3 vColor;
in float vDistM;
in float vH;

uniform highp vec3 uSunDir;
uniform highp vec3 uFogColor;
uniform highp vec3 uTintColor;
uniform highp float uFogEnabled;
uniform highp float uIsDark;
uniform highp float uOpacity;

out vec4 fragColor;

void main() {
    vec3 n = normalize(vNormal);
    float ndl = max(dot(n, normalize(uSunDir)), 0.0);
    float hemi = clamp(n.z * 0.5 + 0.5, 0.0, 1.0);
    float ao = mix(0.84, 1.0, clamp(vH / 3.5, 0.0, 1.0));
    vec3 base = vColor * uTintColor;
    base = mix(base, base * vec3(0.50, 0.58, 0.68), uIsDark);
    vec3 lit = base * (mix(0.46, 0.72, hemi) + 0.48 * ndl) * ao;
    if (uFogEnabled > 0.5) {
        float fogT = smoothstep(9000.0, 32000.0, vDistM);
        lit = mix(lit, uFogColor, fogT * 0.55);
    }
    fragColor = vec4(clamp(lit, 0.0, 1.0), uOpacity);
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
    double originMercX01 = 0.0;
    double originMercY01 = 0.0;
    double cosOriginLat = 1.0;

    std::vector<float> meshVerts;
    std::vector<uint16_t> meshIndices;

    int satW = 0, satH = 0;
    std::vector<uint8_t> satRgba;
    int topoW = 0, topoH = 0;
    std::vector<uint8_t> topoRgba;
};

struct VectorBinPayload {
    std::vector<float> ribVerts;      // 12 floats/vert
    std::vector<uint32_t> ribIndices;
    std::vector<float> bldVerts;      // 10 floats/vert
    uint32_t ribIdxCount = 0;
    uint32_t bldVertCount = 0;
};

struct TerrainSharedState {
    std::mutex mu;
    std::shared_ptr<TerrainUploadPayload> pendingTerrain;
    uint64_t terrainVersion = 0;

    std::shared_ptr<VectorBinPayload> pendingVector;
    uint64_t vectorVersion = 0;

    std::atomic<bool> visible{true};
    std::atomic<bool> useSatellite{true};
    std::atomic<bool> showRoads{true};
    std::atomic<float> exaggeration{3.6f};
    std::atomic<float> opacity{1.0f};
    std::atomic<bool> showAtmosphere{true};
    std::atomic<bool> darkMode{false};
    std::atomic<float> fogR{0.847f};
    std::atomic<float> fogG{0.894f};
    std::atomic<float> fogB{0.855f};
    std::atomic<float> tintR{1.0f};
    std::atomic<float> tintG{1.0f};
    std::atomic<float> tintB{1.0f};
};

class TerrainMeshLayerHost final : public mln::style::CustomLayerHost {
public:
    explicit TerrainMeshLayerHost(std::shared_ptr<TerrainSharedState> shared)
        : shared_(std::move(shared)) {}

    ~TerrainMeshLayerHost() override = default;

    void initialize(const mln::style::CustomLayerInitParameters&) override {
        terrainProg_ = linkProgram(kTerrainVertSrc, kTerrainFragSrc);
        ribbonProg_ = linkProgram(kRibbonVertSrc, kRibbonFragSrc);
        bldProg_ = linkProgram(kBldVertSrc, kBldFragSrc);

        if (terrainProg_) {
            uTMvp_ = glGetUniformLocation(terrainProg_, "uMvp");
            uTExag_ = glGetUniformLocation(terrainProg_, "uExaggeration");
            uTCamXY_ = glGetUniformLocation(terrainProg_, "uCamLocalXY");
            uTTex_ = glGetUniformLocation(terrainProg_, "uTex");
            uTLightMix_ = glGetUniformLocation(terrainProg_, "uLightMix");
            uTSunDir_ = glGetUniformLocation(terrainProg_, "uSunDir");
            uTFogColor_ = glGetUniformLocation(terrainProg_, "uFogColor");
            uTTintColor_ = glGetUniformLocation(terrainProg_, "uTintColor");
            uTFogEnabled_ = glGetUniformLocation(terrainProg_, "uFogEnabled");
            uTIsDark_ = glGetUniformLocation(terrainProg_, "uIsDark");
            uTOpacity_ = glGetUniformLocation(terrainProg_, "uOpacity");
        }
        if (ribbonProg_) {
            uRMvp_ = glGetUniformLocation(ribbonProg_, "uMvp");
            uRExag_ = glGetUniformLocation(ribbonProg_, "uExaggeration");
            uRLiftScale_ = glGetUniformLocation(ribbonProg_, "uLiftScale");
            uRMajorScale_ = glGetUniformLocation(ribbonProg_, "uMajorScale");
            uRMinorScale_ = glGetUniformLocation(ribbonProg_, "uMinorScale");
            uRTrailScale_ = glGetUniformLocation(ribbonProg_, "uTrailScale");
            uRZoom_ = glGetUniformLocation(ribbonProg_, "uZoom");
            uRCamXY_ = glGetUniformLocation(ribbonProg_, "uCamLocalXY");
            uRFogColor_ = glGetUniformLocation(ribbonProg_, "uFogColor");
            uRTintColor_ = glGetUniformLocation(ribbonProg_, "uTintColor");
            uRFogEnabled_ = glGetUniformLocation(ribbonProg_, "uFogEnabled");
            uRIsDark_ = glGetUniformLocation(ribbonProg_, "uIsDark");
            uROpacity_ = glGetUniformLocation(ribbonProg_, "uOpacity");
        }
        if (bldProg_) {
            uBMvp_ = glGetUniformLocation(bldProg_, "uMvp");
            uBExag_ = glGetUniformLocation(bldProg_, "uExaggeration");
            uBCamXY_ = glGetUniformLocation(bldProg_, "uCamLocalXY");
            uBSunDir_ = glGetUniformLocation(bldProg_, "uSunDir");
            uBFogColor_ = glGetUniformLocation(bldProg_, "uFogColor");
            uBTintColor_ = glGetUniformLocation(bldProg_, "uTintColor");
            uBFogEnabled_ = glGetUniformLocation(bldProg_, "uFogEnabled");
            uBIsDark_ = glGetUniformLocation(bldProg_, "uIsDark");
            uBOpacity_ = glGetUniformLocation(bldProg_, "uOpacity");
        }

        glGenVertexArrays(1, &meshVao_);
        glGenBuffers(1, &meshVbo_);
        glGenBuffers(1, &meshEbo_);
        glGenVertexArrays(1, &ribVao_);
        glGenBuffers(1, &ribVbo_);
        glGenBuffers(1, &ribEbo_);
        glGenVertexArrays(1, &bldVao_);
        glGenBuffers(1, &bldVbo_);
        uploadedTerrainVer_ = 0;
        uploadedVectorVer_ = 0;
        LOGI("Initialized TerrainMeshLayerHost (t=%u, r=%u, b=%u)", terrainProg_, ribbonProg_, bldProg_);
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
        const bool showRoads = shared_->showRoads.load(std::memory_order_relaxed);
        const float opacity = shared_->opacity.load(std::memory_order_relaxed);
        const bool fogOn = shared_->showAtmosphere.load(std::memory_order_relaxed);
        const bool isDark = shared_->darkMode.load(std::memory_order_relaxed);
        const float fogR = shared_->fogR.load(std::memory_order_relaxed);
        const float fogG = shared_->fogG.load(std::memory_order_relaxed);
        const float fogB = shared_->fogB.load(std::memory_order_relaxed);
        const float tintR = shared_->tintR.load(std::memory_order_relaxed);
        const float tintG = shared_->tintG.load(std::memory_order_relaxed);
        const float tintB = shared_->tintB.load(std::memory_order_relaxed);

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

        // 1. Real displaced 3D DEM terrain mesh
        glUseProgram(terrainProg_);
        glUniformMatrix4fv(uTMvp_, 1, GL_FALSE, mvp);
        glUniform1f(uTExag_, exag);
        glUniform2f(uTCamXY_, camEastM, camNorthM);
        glUniform1f(uTLightMix_, useSat ? 0.56f : 0.34f);
        glUniform3f(uTSunDir_, -0.58f, -0.58f, 0.56f);
        glUniform3f(uTFogColor_, fogR, fogG, fogB);
        glUniform3f(uTTintColor_, tintR, tintG, tintB);
        glUniform1f(uTFogEnabled_, fogOn ? 1.0f : 0.0f);
        glUniform1f(uTIsDark_, isDark ? 1.0f : 0.0f);
        glUniform1f(uTOpacity_, opacity);

        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, useSat ? satTex_ : topoTex_);
        glUniform1i(uTTex_, 0);

        glBindVertexArray(meshVao_);
        glDrawElements(GL_TRIANGLES, static_cast<GLsizei>(meshIdxCount_), GL_UNSIGNED_SHORT, nullptr);
        glBindVertexArray(0);

        // 2. TNV3 zoom-adaptive 3D road/casing/bridge/water/trail & junction-cleared lane markings
        if (showRoads && ribbonProg_ && ribIdxCount_ > 0) {
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glUseProgram(ribbonProg_);
            glUniformMatrix4fv(uRMvp_, 1, GL_FALSE, mvp);
            glUniform1f(uRExag_, exag);
            const float liftScale = static_cast<float>(std::clamp(std::pow(2.0, 14.3 - params.zoom) * 0.90, 0.75, 4.2));
            const float majorScale = static_cast<float>(std::clamp(std::pow(2.0, 14.4 - params.zoom) * 0.65, 1.0, 7.8));
            const float minorScale = static_cast<float>(std::clamp(std::pow(2.0, 14.3 - params.zoom) * 0.36, 1.0, 4.2));
            const float trailScale = static_cast<float>(std::clamp(std::pow(2.0, 14.2 - params.zoom) * 0.28, 1.0, 3.0));
            glUniform1f(uRLiftScale_, liftScale);
            glUniform1f(uRMajorScale_, majorScale);
            glUniform1f(uRMinorScale_, minorScale);
            glUniform1f(uRTrailScale_, trailScale);
            glUniform1f(uRZoom_, static_cast<float>(params.zoom));
            glUniform2f(uRCamXY_, camEastM, camNorthM);
            glUniform3f(uRFogColor_, fogR, fogG, fogB);
            glUniform3f(uRTintColor_, tintR, tintG, tintB);
            glUniform1f(uRFogEnabled_, fogOn ? 1.0f : 0.0f);
            glUniform1f(uRIsDark_, isDark ? 1.0f : 0.0f);
            glUniform1f(uROpacity_, opacity);

            glBindVertexArray(ribVao_);
            glDrawElements(GL_TRIANGLES, static_cast<GLsizei>(ribIdxCount_), GL_UNSIGNED_INT, nullptr);
            glBindVertexArray(0);
        }

        // 3. Real 3D temples & landmark village buildings seated flush on DEM elevation
        if (showRoads && bldProg_ && bldVertCount_ > 0 && params.zoom >= 11.4 && exag > 0.01f) {
            glDisable(GL_BLEND);
            glUseProgram(bldProg_);
            glUniformMatrix4fv(uBMvp_, 1, GL_FALSE, mvp);
            glUniform1f(uBExag_, exag);
            glUniform2f(uBCamXY_, camEastM, camNorthM);
            glUniform3f(uBSunDir_, -0.58f, -0.58f, 0.56f);
            glUniform3f(uBFogColor_, fogR, fogG, fogB);
            glUniform3f(uBTintColor_, tintR, tintG, tintB);
            glUniform1f(uBFogEnabled_, fogOn ? 1.0f : 0.0f);
            glUniform1f(uBIsDark_, isDark ? 1.0f : 0.0f);
            glUniform1f(uBOpacity_, opacity);

            glBindVertexArray(bldVao_);
            glDrawArrays(GL_TRIANGLES, 0, static_cast<GLsizei>(bldVertCount_));
            glBindVertexArray(0);
        }

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
        glUseProgram(0);
    }

    void contextLost() override {
        terrainProg_ = ribbonProg_ = bldProg_ = 0;
        meshVao_ = meshVbo_ = meshEbo_ = 0;
        ribVao_ = ribVbo_ = ribEbo_ = 0;
        bldVao_ = bldVbo_ = 0;
        satTex_ = topoTex_ = 0;
        uploadedTerrainVer_ = 0;
        uploadedVectorVer_ = 0;
    }

    void deinitialize() override {
        if (meshVao_) glDeleteVertexArrays(1, &meshVao_);
        if (ribVao_) glDeleteVertexArrays(1, &ribVao_);
        if (bldVao_) glDeleteVertexArrays(1, &bldVao_);
        if (meshVbo_) glDeleteBuffers(1, &meshVbo_);
        if (meshEbo_) glDeleteBuffers(1, &meshEbo_);
        if (ribVbo_) glDeleteBuffers(1, &ribVbo_);
        if (ribEbo_) glDeleteBuffers(1, &ribEbo_);
        if (bldVbo_) glDeleteBuffers(1, &bldVbo_);
        if (satTex_) glDeleteTextures(1, &satTex_);
        if (topoTex_) glDeleteTextures(1, &topoTex_);
        if (terrainProg_) glDeleteProgram(terrainProg_);
        if (ribbonProg_) glDeleteProgram(ribbonProg_);
        if (bldProg_) glDeleteProgram(bldProg_);
        meshVao_ = ribVao_ = bldVao_ = 0;
        meshVbo_ = meshEbo_ = ribVbo_ = ribEbo_ = bldVbo_ = 0;
        satTex_ = topoTex_ = terrainProg_ = ribbonProg_ = bldProg_ = 0;
        uploadedTerrainVer_ = 0;
        uploadedVectorVer_ = 0;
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
        std::shared_ptr<TerrainUploadPayload> nextT;
        uint64_t nextTVer = 0;
        std::shared_ptr<VectorBinPayload> nextV;
        uint64_t nextVVer = 0;
        {
            std::lock_guard<std::mutex> lock(shared_->mu);
            if (shared_->terrainVersion != uploadedTerrainVer_ && shared_->pendingTerrain) {
                nextT = shared_->pendingTerrain;
                nextTVer = shared_->terrainVersion;
            }
            if (shared_->vectorVersion != uploadedVectorVer_ && shared_->pendingVector) {
                nextV = shared_->pendingVector;
                nextVVer = shared_->vectorVersion;
            }
        }

        if (nextT) {
            glBindVertexArray(meshVao_);
            glBindBuffer(GL_ARRAY_BUFFER, meshVbo_);
            glBufferData(GL_ARRAY_BUFFER, static_cast<GLsizeiptr>(nextT->meshVerts.size() * sizeof(float)), nextT->meshVerts.data(), GL_STATIC_DRAW);
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, meshEbo_);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, static_cast<GLsizeiptr>(nextT->meshIndices.size() * sizeof(uint16_t)), nextT->meshIndices.data(), GL_STATIC_DRAW);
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

            satTex_ = uploadRgbaTexture(nextT->satW, nextT->satH, nextT->satRgba, satTex_);
            topoTex_ = uploadRgbaTexture(nextT->topoW, nextT->topoH, nextT->topoRgba, topoTex_);
            meshIdxCount_ = static_cast<uint32_t>(nextT->meshIndices.size());
            activeMeta_ = nextT;
            uploadedTerrainVer_ = nextTVer;
            LOGI("Uploaded terrain DEM v%llu (%u tris, sat %dx%d, topo %dx%d)",
                 static_cast<unsigned long long>(nextTVer), meshIdxCount_ / 3, nextT->satW, nextT->satH, nextT->topoW, nextT->topoH);
        }

        if (nextV) {
            glBindVertexArray(ribVao_);
            glBindBuffer(GL_ARRAY_BUFFER, ribVbo_);
            glBufferData(GL_ARRAY_BUFFER, static_cast<GLsizeiptr>(nextV->ribVerts.size() * sizeof(float)), nextV->ribVerts.data(), GL_STATIC_DRAW);
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ribEbo_);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, static_cast<GLsizeiptr>(nextV->ribIndices.size() * sizeof(uint32_t)), nextV->ribIndices.data(), GL_STATIC_DRAW);
            constexpr GLsizei kRStride = 12 * sizeof(float);
            glEnableVertexAttribArray(0);
            glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, kRStride, reinterpret_cast<void*>(0));
            glEnableVertexAttribArray(1);
            glVertexAttribPointer(1, 1, GL_FLOAT, GL_FALSE, kRStride, reinterpret_cast<void*>(2 * sizeof(float)));
            glEnableVertexAttribArray(2);
            glVertexAttribPointer(2, 1, GL_FLOAT, GL_FALSE, kRStride, reinterpret_cast<void*>(3 * sizeof(float)));
            glEnableVertexAttribArray(3);
            glVertexAttribPointer(3, 2, GL_FLOAT, GL_FALSE, kRStride, reinterpret_cast<void*>(4 * sizeof(float)));
            glEnableVertexAttribArray(4);
            glVertexAttribPointer(4, 1, GL_FLOAT, GL_FALSE, kRStride, reinterpret_cast<void*>(6 * sizeof(float)));
            glEnableVertexAttribArray(5);
            glVertexAttribPointer(5, 1, GL_FLOAT, GL_FALSE, kRStride, reinterpret_cast<void*>(7 * sizeof(float)));
            glEnableVertexAttribArray(6);
            glVertexAttribPointer(6, 3, GL_FLOAT, GL_FALSE, kRStride, reinterpret_cast<void*>(8 * sizeof(float)));
            glEnableVertexAttribArray(7);
            glVertexAttribPointer(7, 1, GL_FLOAT, GL_FALSE, kRStride, reinterpret_cast<void*>(11 * sizeof(float)));
            glBindVertexArray(0);

            glBindVertexArray(bldVao_);
            glBindBuffer(GL_ARRAY_BUFFER, bldVbo_);
            glBufferData(GL_ARRAY_BUFFER, static_cast<GLsizeiptr>(nextV->bldVerts.size() * sizeof(float)), nextV->bldVerts.data(), GL_STATIC_DRAW);
            constexpr GLsizei kBStride = 10 * sizeof(float);
            glEnableVertexAttribArray(0);
            glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, kBStride, reinterpret_cast<void*>(0));
            glEnableVertexAttribArray(1);
            glVertexAttribPointer(1, 1, GL_FLOAT, GL_FALSE, kBStride, reinterpret_cast<void*>(2 * sizeof(float)));
            glEnableVertexAttribArray(2);
            glVertexAttribPointer(2, 1, GL_FLOAT, GL_FALSE, kBStride, reinterpret_cast<void*>(3 * sizeof(float)));
            glEnableVertexAttribArray(3);
            glVertexAttribPointer(3, 3, GL_FLOAT, GL_FALSE, kBStride, reinterpret_cast<void*>(4 * sizeof(float)));
            glEnableVertexAttribArray(4);
            glVertexAttribPointer(4, 3, GL_FLOAT, GL_FALSE, kBStride, reinterpret_cast<void*>(7 * sizeof(float)));
            glBindVertexArray(0);

            ribIdxCount_ = nextV->ribIdxCount;
            bldVertCount_ = nextV->bldVertCount;
            uploadedVectorVer_ = nextVVer;
            LOGI("Uploaded TNV3 ribbons v%llu (%u ribbon tris, %u bld tris)",
                 static_cast<unsigned long long>(nextVVer), ribIdxCount_ / 3, bldVertCount_ / 3);
        }

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
    }

    std::shared_ptr<TerrainSharedState> shared_;
    std::shared_ptr<TerrainUploadPayload> activeMeta_;
    uint64_t uploadedTerrainVer_ = 0;
    uint64_t uploadedVectorVer_ = 0;
    uint32_t meshIdxCount_ = 0;
    uint32_t ribIdxCount_ = 0;
    uint32_t bldVertCount_ = 0;

    GLuint terrainProg_ = 0, ribbonProg_ = 0, bldProg_ = 0;
    GLuint meshVao_ = 0, meshVbo_ = 0, meshEbo_ = 0;
    GLuint ribVao_ = 0, ribVbo_ = 0, ribEbo_ = 0;
    GLuint bldVao_ = 0, bldVbo_ = 0;
    GLuint satTex_ = 0, topoTex_ = 0;

    GLint uTMvp_ = -1, uTExag_ = -1, uTCamXY_ = -1, uTTex_ = -1, uTLightMix_ = -1;
    GLint uTSunDir_ = -1, uTFogColor_ = -1, uTTintColor_ = -1, uTFogEnabled_ = -1, uTIsDark_ = -1, uTOpacity_ = -1;
    GLint uRMvp_ = -1, uRExag_ = -1, uRLiftScale_ = -1, uRMajorScale_ = -1, uRMinorScale_ = -1, uRTrailScale_ = -1;
    GLint uRZoom_ = -1, uRCamXY_ = -1, uRFogColor_ = -1, uRTintColor_ = -1, uRFogEnabled_ = -1, uRIsDark_ = -1, uROpacity_ = -1;
    GLint uBMvp_ = -1, uBExag_ = -1, uBCamXY_ = -1, uBSunDir_ = -1;
    GLint uBFogColor_ = -1, uBTintColor_ = -1, uBFogEnabled_ = -1, uBIsDark_ = -1, uBOpacity_ = -1;
};

struct TerrainHandle {
    std::shared_ptr<TerrainSharedState> shared;
};

} // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_example_travelapp_feature_featuredmap_TerrainMeshCustomLayer_nativeCreateHandle(JNIEnv*, jclass) {
    auto* handle = new TerrainHandle{std::make_shared<TerrainSharedState>()};
    return reinterpret_cast<jlong>(handle);
}

JNIEXPORT jlong JNICALL
Java_com_example_travelapp_feature_featuredmap_TerrainMeshCustomLayer_nativeCreateHost(JNIEnv*, jclass, jlong handlePtr) {
    auto* handle = reinterpret_cast<TerrainHandle*>(handlePtr);
    if (!handle) return 0L;
    auto* host = new TerrainMeshLayerHost(handle->shared);
    return reinterpret_cast<jlong>(host);
}

JNIEXPORT void JNICALL
Java_com_example_travelapp_feature_featuredmap_TerrainMeshCustomLayer_nativeDestroyHandle(JNIEnv*, jclass, jlong handlePtr) {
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
    jint satW,
    jint satH,
    jbyteArray satRgbaArr,
    jint topoW,
    jint topoH,
    jbyteArray topoRgbaArr) {
    auto* handle = reinterpret_cast<TerrainHandle*>(handlePtr);
    if (!handle || !meshVertsArr || !meshIndicesArr) return JNI_FALSE;

    auto payload = std::make_shared<TerrainUploadPayload>();
    payload->originMercX01 = mercX01(centerLng);
    payload->originMercY01 = mercY01(centerLat);
    payload->cosOriginLat = std::cos(centerLat * (kPi / 180.0));

    const jsize mvLen = env->GetArrayLength(meshVertsArr);
    payload->meshVerts.resize(static_cast<size_t>(mvLen));
    env->GetFloatArrayRegion(meshVertsArr, 0, mvLen, payload->meshVerts.data());

    const jsize miLen = env->GetArrayLength(meshIndicesArr);
    payload->meshIndices.resize(static_cast<size_t>(miLen));
    env->GetShortArrayRegion(meshIndicesArr, 0, miLen, reinterpret_cast<jshort*>(payload->meshIndices.data()));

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
        handle->shared->pendingTerrain = std::move(payload);
        handle->shared->terrainVersion++;
    }
    LOGI("Staged terrain DEM (%d verts, %d indices)", mvLen / 8, miLen);
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_example_travelapp_feature_featuredmap_TerrainMeshCustomLayer_nativeUploadVectorBin(
    JNIEnv* env,
    jclass,
    jlong handlePtr,
    jbyteArray bytes) {
    auto* handle = reinterpret_cast<TerrainHandle*>(handlePtr);
    if (!handle || !bytes) return JNI_FALSE;

    const jsize len = env->GetArrayLength(bytes);
    if (len < 32) return JNI_FALSE;

    std::vector<uint8_t> buf(static_cast<size_t>(len));
    env->GetByteArrayRegion(bytes, 0, len, reinterpret_cast<jbyte*>(buf.data()));

    if (std::memcmp(buf.data(), "TNV3", 4) != 0) {
        LOGE("Invalid TNV3 magic");
        return JNI_FALSE;
    }

    size_t off = 4 + 16;
    auto readU32 = [&](uint32_t& out) {
        std::memcpy(&out, buf.data() + off, 4);
        off += 4;
    };
    uint32_t ribVCount = 0, ribICount = 0, bldVCount = 0;
    readU32(ribVCount);
    readU32(ribICount);
    readU32(bldVCount);

    const size_t rvBytes = static_cast<size_t>(ribVCount) * 12 * sizeof(float);
    const size_t riBytes = static_cast<size_t>(ribICount) * sizeof(uint32_t);
    const size_t bvBytes = static_cast<size_t>(bldVCount) * 10 * sizeof(float);
    if (off + rvBytes + riBytes + bvBytes > buf.size()) {
        LOGE("Truncated TNV3 payload (%zu > %zu)", off + rvBytes + riBytes + bvBytes, buf.size());
        return JNI_FALSE;
    }

    auto v = std::make_shared<VectorBinPayload>();
    v->ribIdxCount = ribICount;
    v->bldVertCount = bldVCount;
    v->ribVerts.resize(static_cast<size_t>(ribVCount) * 12);
    std::memcpy(v->ribVerts.data(), buf.data() + off, rvBytes);
    off += rvBytes;

    v->ribIndices.resize(ribICount);
    std::memcpy(v->ribIndices.data(), buf.data() + off, riBytes);
    off += riBytes;

    v->bldVerts.resize(static_cast<size_t>(bldVCount) * 10);
    std::memcpy(v->bldVerts.data(), buf.data() + off, bvBytes);

    {
        std::lock_guard<std::mutex> lock(handle->shared->mu);
        handle->shared->pendingVector = std::move(v);
        handle->shared->vectorVersion++;
    }
    LOGI("Staged TNV3 (%u rib verts, %u rib tris, %u bld tris)", ribVCount, ribICount / 3, bldVCount / 3);
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_example_travelapp_feature_featuredmap_TerrainMeshCustomLayer_nativeSetParams(
    JNIEnv*,
    jclass,
    jlong handlePtr,
    jboolean visible,
    jboolean useSatellite,
    jboolean showRoads,
    jfloat exaggeration,
    jfloat opacity,
    jboolean showAtmosphere,
    jboolean darkMode,
    jfloat fogR,
    jfloat fogG,
    jfloat fogB,
    jfloat tintR,
    jfloat tintG,
    jfloat tintB) {
    auto* handle = reinterpret_cast<TerrainHandle*>(handlePtr);
    if (!handle) return;
    handle->shared->visible.store(visible == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->useSatellite.store(useSatellite == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->showRoads.store(showRoads == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->exaggeration.store(exaggeration, std::memory_order_relaxed);
    handle->shared->opacity.store(opacity, std::memory_order_relaxed);
    handle->shared->showAtmosphere.store(showAtmosphere == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->darkMode.store(darkMode == JNI_TRUE, std::memory_order_relaxed);
    handle->shared->fogR.store(fogR, std::memory_order_relaxed);
    handle->shared->fogG.store(fogG, std::memory_order_relaxed);
    handle->shared->fogB.store(fogB, std::memory_order_relaxed);
    handle->shared->tintR.store(tintR, std::memory_order_relaxed);
    handle->shared->tintG.store(tintG, std::memory_order_relaxed);
    handle->shared->tintB.store(tintB, std::memory_order_relaxed);
}

} // extern "C"
