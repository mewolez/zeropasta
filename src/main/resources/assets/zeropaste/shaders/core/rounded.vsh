#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;
layout(location = 3) in vec2 UV1;        // box size in GUI pixels
layout(location = 4) in vec2 RadiusXY;   // topLeft, topRight
layout(location = 5) in vec2 RadiusZW;   // bottomRight, bottomLeft
layout(location = 6) in vec2 ExtraData1; // x = edge smoothness

layout(location = 0) out vec2 FragCoord;
layout(location = 1) out vec4 FragColor;
layout(location = 2) out vec2 Size;
layout(location = 3) out vec4 Radius;
layout(location = 4) out float Smoothness;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    FragCoord = UV0;
    FragColor = Color;
    Size = UV1;
    Radius = vec4(RadiusXY, RadiusZW);
    Smoothness = ExtraData1.x;
}
