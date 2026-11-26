#version 150

// Dream plane sweep.
//
// The world position of every pixel is reconstructed from the depth buffer and the inverse
// projection, then compared with a vertical plane anchored in the world. The plane starts behind the
// player and sweeps along the direction the player faced at the start; the side it has passed is the
// new layer. The world underneath is always reality, so the dream side is painted here with the
// dream palette. At the end the simulation fades and the engine's real dream palette takes over.
//
// The line is the plane's intersection with the world: it follows the terrain where there is depth,
// and it crosses a sky shell where there is none, so it is visible whichever way the player looks.
// It is composited into the level frame before the GUI and never drawn by the GUI. The line and the
// hollow data squares are entirely procedural: one pass, one depth sample, no extra draw calls.
//
// The expensive work is behind uniform and spatial branches: the dream palette is only converted on
// the dream side, and the line/particle math only runs within a narrow screen band of the line.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;

uniform mat4 InvProjMat;
uniform mat4 ProjMat;          // used by the shared blit vertex shader
uniform vec2 OutSize;          // output size in pixels, set by the post pass
uniform vec3 CameraPos;
uniform vec3 CameraRight;
uniform vec3 CameraUp;
uniform vec3 CameraForward;
uniform vec3 PlanePoint;
uniform vec3 PlaneNormal;
uniform float DreamSide;       // -1: dream behind the plane, +1: dream ahead of it
uniform float Simulation;      // 1 during the sweep, fades over the final cross-fade
uniform float Glow;            // line and data-square intensity, fades with Simulation
uniform float PaletteSwap;
uniform float SkyDistance;     // radius used to place the sky pixels on a world-space shell
uniform float Clock;

in vec2 texCoord;

out vec4 fragColor;

const vec3 PINK = vec3(0.92, 0.55, 0.72);
const vec3 WATER = vec3(0.36, 0.62, 0.74);
const vec3 LINE_COLD = vec3(0.72, 0.90, 1.00);
const vec3 LINE_WARM = vec3(1.00, 0.82, 0.95);
const vec3 DATA_COLD = vec3(0.35, 0.95, 1.00);
const vec3 DATA_WARM = vec3(1.00, 0.45, 0.75);

const float LINE_ALPHA = 0.5;
const float DATA_CELL = 14.0;
const float DATA_STREAM = 8.0;

vec3 rgb2hsv(vec3 c) {
    vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
    vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
    vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
    float d = q.x - min(q.w, q.y);
    float e = 1.0e-10;
    return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
}

vec3 hsv2rgb(vec3 c) {
    vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
    return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
}

// The same idea as DreamBlockTint: land the hue on the palette, lift the saturation floor and push
// the brightness, then blend a little of the palette colour back in so grey material still reads as
// dream.
vec3 dreamify(vec3 color) {
    vec3 hsv = rgb2hsv(color);
    hsv.x = mix(0.9167, 0.5417, PaletteSwap);
    hsv.y = clamp(max(hsv.y, 0.52) * 0.88, 0.0, 1.0);
    hsv.z = clamp(hsv.z * 1.22, 0.0, 1.0);
    vec3 tinted = hsv2rgb(hsv);
    vec3 haze = mix(PINK, WATER, PaletteSwap);
    return mix(tinted, haze, 0.18);
}

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

void main() {
    vec4 source = texture(DiffuseSampler, texCoord);
    vec3 color = source.rgb;

    vec2 ndc = texCoord * 2.0 - 1.0;
    float depth = texture(DepthSampler, texCoord).r;

    // World position of the surface this pixel shows.
    vec4 clip = vec4(ndc, depth * 2.0 - 1.0, 1.0);
    vec4 view = InvProjMat * clip;
    view /= abs(view.w) < 1.0e-6 ? 1.0e-6 : view.w;
    vec3 surface = CameraPos + CameraRight * view.x + CameraUp * view.y
            + CameraForward * (-view.z);

    // The sky has no surface, so it is placed on a shell at SkyDistance. This keeps the plane
    // crossing the sky instead of freezing on the horizon; by the end of the sweep the shell is
    // fully on the new side.
    vec4 farClip = vec4(ndc, 1.0, 1.0);
    vec4 farView = InvProjMat * farClip;
    farView /= abs(farView.w) < 1.0e-6 ? 1.0e-6 : farView.w;
    vec3 ray = normalize(CameraRight * farView.x + CameraUp * farView.y
            + CameraForward * (-farView.z));
    float sky = smoothstep(0.9995, 1.0, depth);
    vec3 worldPos = mix(surface, CameraPos + ray * SkyDistance, sky);

    float side = dot(worldPos - PlanePoint, PlaneNormal);
    float dream = step(0.0, side * DreamSide);
    float amount = dream * Simulation;
    if (amount > 0.002) {
        color = mix(color, dreamify(color), amount * 0.90);
    }

    // Distance to the line in pixels. fwidth keeps the line equally thin on terrain and on the sky.
    float derivative = max(fwidth(side), 1.0e-5);
    float pixels = clamp(abs(side) / derivative, 0.0, 1.0e6);
    float line = 1.0 - smoothstep(0.0, 2.0, pixels);
    float halo = 1.0 - smoothstep(0.0, 14.0, pixels);
    if (Glow > 0.001 && pixels < 16.0) {
        vec3 lineColor = mix(LINE_COLD, LINE_WARM, 0.55);
        float shimmer = 0.82 + 0.18 * sin(dot(ndc, vec2(37.0, 53.0)) + Clock * 2.4);
        color += lineColor * (line * 1.25 + halo * 0.32) * Glow * shimmer * LINE_ALPHA;
    }

    // Hollow squares streaming around the line: a cyber data trail confined to a narrow screen
    // band, so pixels away from the line pay only the two tests above.
    if (Glow > 0.001 && pixels < 48.0) {
        float band = 1.0 - smoothstep(4.0, 48.0, pixels);
        if (band > 0.01) {
            vec2 grid = (texCoord * OutSize) / DATA_CELL;
            grid.y -= Clock * DATA_STREAM;
            vec2 cell = floor(grid);
            vec2 local = fract(grid);
            float seed = hash21(cell);
            if (seed > 0.62) {
                vec2 offset = abs(local - 0.5);
                float radius = max(offset.x, offset.y);
                float ring = step(radius, 0.46) - step(radius, 0.34);
                float dotCore = step(radius, 0.09);
                float flicker = 0.55 + 0.45 * sin(Clock * 7.0 + seed * 41.0);
                vec3 dataColor = mix(DATA_COLD, DATA_WARM, step(0.5, fract(seed * 13.0)));
                color += dataColor * (ring + dotCore * 0.7) * band * Glow * flicker * 0.55;
            }
        }
    }

    // The world target is replaced as a whole, so the pass writes a full alpha and the following
    // blit overwrites the frame instead of blending the original world back through it.
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
