#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};

layout(location = 0) in vec2 FragCoord;
layout(location = 1) in vec4 FragColor;
layout(location = 2) in vec2 Size;
layout(location = 3) in vec4 Radius;
layout(location = 4) in float Smoothness;

layout(location = 0) out vec4 fragColor;

// Signed distance to a rounded box, p centered on the box.
// r: x=topLeft y=topRight z=bottomRight w=bottomLeft
float sdRoundBox(vec2 p, vec2 b, vec4 r) {
    r.xy = (p.x > 0.0) ? r.yz : r.xw;
    r.x  = (p.y > 0.0) ? r.y  : r.x;
    vec2 q = abs(p) - b + r.x;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r.x;
}

void main() {
    vec2 pos = FragCoord * Size;
    vec2 center = Size * 0.5;
    float d = sdRoundBox(center - pos, center - 1.0, Radius);
    float alpha = 1.0 - smoothstep(1.0 - Smoothness, 1.0, d);
    vec4 color = ColorModulator * vec4(FragColor.rgb, FragColor.a * alpha);
    if (color.a <= 0.0) discard;
    fragColor = color;
}
