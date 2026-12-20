#version 300 es
precision highp float;

in vec2 vTexCoord;
out vec4 fragColor;

uniform sampler2D uTexture;
uniform vec2 uResolution;
uniform float uTime;
uniform float uIntensity;
uniform vec4 uParamsA;   // x: contrast, y: saturation, z: glow/blur, w: splitTone/glitch
uniform vec4 uParamsB;   // x: vignette, y: grain, z: chromaticShift, w: exposure
uniform vec3 uTint;
uniform int uMode;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    vec2 uv = vTexCoord;
    vec4 src = texture(uTexture, uv);
    vec3 col = src.rgb * uParamsB.w;

    int algo = uMode % 6;
    if (algo == 0) {
        float px = 5.0 / max(uResolution.x, 1.0);
        vec3 acc = vec3(0.0);
        for (int i = -3; i <= 3; i++) {
            vec3 s = texture(uTexture, clamp(uv + vec2(float(i) * px, 0.0), 0.0, 1.0)).rgb;
            acc += s * max(luma(s) - 0.6, 0.0);
        }
        col += acc * 0.25 * uParamsA.z * uTint;
    } else if (algo == 1) {
        float shift = (uParamsB.z + sin(uTime * 12.0 + uv.y * 20.0) * uParamsA.w * 4.0) / max(uResolution.x, 1.0);
        float r = texture(uTexture, clamp(uv + vec2(shift, 0.0), 0.0, 1.0)).r;
        float b = texture(uTexture, clamp(uv - vec2(shift, 0.0), 0.0, 1.0)).b;
        col = vec3(r, col.g, b);
    } else if (algo == 2) {
        float lum = luma(col);
        col = mix(col, mix(vec3(0.05, 0.26, 0.34), uTint, lum), uParamsA.w);
    } else if (algo == 3) {
        float scan = sin(uv.y * uResolution.y * 1.5) * 0.04;
        col = mix(vec3(0.06, 0.06, 0.07), col, 1.0 - uParamsA.w * 0.35) - scan;
    } else if (algo == 4) {
        vec2 px = vec2(4.0) / max(uResolution, vec2(1.0));
        vec3 blur = (
            texture(uTexture, clamp(uv + vec2(px.x, 0.0), 0.0, 1.0)).rgb +
            texture(uTexture, clamp(uv - vec2(px.x, 0.0), 0.0, 1.0)).rgb +
            texture(uTexture, clamp(uv + vec2(0.0, px.y), 0.0, 1.0)).rgb +
            texture(uTexture, clamp(uv - vec2(0.0, px.y), 0.0, 1.0)).rgb
        ) * 0.25;
        col = mix(col, blur + uTint * 0.08, uParamsA.z);
    } else {
        col = smoothstep(0.04, 0.96, col) * mix(vec3(1.0), uTint, 0.22);
    }

    col = clamp((col - 0.5) * uParamsA.x + 0.5, 0.0, 1.0);
    col = mix(vec3(luma(col)), col, uParamsA.y);

    vec2 d = uv - 0.5;
    col *= clamp(1.0 - dot(d, d) * uParamsB.x * 1.8, 0.15, 1.0);

    if (uParamsB.y > 0.001) {
        col += (hash12(uv * uResolution + fract(uTime * 19.0) * 100.0) - 0.5) * uParamsB.y;
    }

    fragColor = vec4(mix(src.rgb, clamp(col, 0.0, 1.0), clamp(uIntensity, 0.0, 1.0)), src.a);
}
