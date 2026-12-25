#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

// How strong each part is, from 0 to 1. Calm switches off everything that moves or flickers.
layout(std140) uniform CyberConfig {
    float Slow;
    float Glitch;
    float Calm;
    float Rage;
    float Hide;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float random(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

float brightness(vec3 c) {
    return dot(c, vec3(0.30, 0.59, 0.11));
}

void main() {
    float seconds = GameTime * 1200.0;
    float moving = 1.0 - Calm;
    vec2 uv = texCoord;
    vec2 middle = uv - 0.5;
    float edge = length(middle * vec2(InSize.x / InSize.y, 1.0)); // 0 in the middle, about 1 in the corners

    // Glitch: short bursts in which strips of the screen jump sideways
    float beat = floor(seconds * 8.0);
    float bursts = step(1.0 - 0.10 - 0.45 * Glitch * Glitch, random(vec2(floor(seconds * 2.3), 3.0)));
    float power = Glitch * moving * bursts;
    float strip = floor(uv.y * (10.0 + 26.0 * random(vec2(beat, 1.0))));
    float jump = (random(vec2(strip, beat)) - 0.5) * step(0.62, random(vec2(beat, strip + 7.0)));
    uv.x += jump * 0.16 * power;
    uv.x += sin(uv.y * 40.0 + seconds * 9.0) * 0.0012 * Glitch * moving; // a constant faint wobble

    // Colours drift apart towards the edges
    float split = Slow * (0.0025 + 0.020 * edge * edge) * (1.0 - 0.6 * Calm) + power * 0.010 + Glitch * moving * 0.0016;
    vec2 away = middle * split;
    vec3 colour = vec3(0.0);
    float pull = Slow * 0.055 * smoothstep(0.22, 0.95, edge) * (1.0 - 0.7 * Calm); // streaks rushing out from the middle
    for (int i = 0; i < 7; i++) {
        vec2 at = uv - middle * pull * (float(i) / 6.0);
        colour += vec3(texture(InSampler, at + away).r, texture(InSampler, at).g, texture(InSampler, at - away).b);
    }
    colour /= 7.0;

    // Slowed time: cold greens, deeper shadows, glowing edges
    float light = brightness(colour);
    vec3 cold = mix(vec3(light), colour, 0.45) * vec3(0.72, 1.12, 1.02);
    cold = mix(cold, cold * cold * (3.0 - 2.0 * cold), 0.5);
    colour = mix(colour, cold, 0.75 * Slow);
    colour += vec3(0.02, 0.34, 0.27) * Slow * smoothstep(0.62, 1.10, edge) * 0.55;

    // A slipping mind: washed out, red at the edges, with noise in the bursts
    light = brightness(colour);
    colour = mix(colour, vec3(light), 0.38 * Glitch);
    colour = mix(colour, vec3(0.62, 0.02, 0.10) * (0.35 + light), Glitch * smoothstep(0.45, 1.05, edge) * 0.75);
    float speck = random(floor(texCoord * InSize / 3.0) + beat);
    colour += (speck - 0.5) * 0.22 * power;
    colour = mix(colour, colour.brg, step(0.90, random(vec2(strip, beat + 4.0))) * power);

    // Berserk: hard contrast, only reds left, and dark red closing in from the edges with every heartbeat
    light = brightness(colour);
    float beat2 = moving * pow(max(0.0, sin(seconds * 7.0)), 6.0);
    vec3 hot = vec3(light * 1.25, light * 0.55, light * 0.50);
    hot = mix(hot, hot * hot * (3.0 - 2.0 * hot), 0.7);
    colour = mix(colour, hot, Rage * (0.34 + 0.34 * smoothstep(0.15, 0.9, edge)));
    colour = mix(colour, vec3(0.42, 0.0, 0.02), Rage * smoothstep(0.55 - 0.05 * beat2, 1.25, edge) * 0.7);

    // Optical Camo: pale and cold, as if you look through glass, with a thin bright rim
    light = brightness(colour);
    colour = mix(colour, vec3(light) * vec3(0.84, 1.0, 1.10), 0.55 * Hide);
    colour += vec3(0.05, 0.19, 0.27) * Hide * smoothstep(0.60, 1.15, edge) * (0.75 + 0.25 * sin(texCoord.y * InSize.y * 0.8));

    fragColor = vec4(clamp(colour, 0.0, 1.0), 1.0);
}
