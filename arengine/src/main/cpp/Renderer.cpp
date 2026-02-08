#include "Renderer.h"
#include <android/log.h>

#define LOG_TAG "Renderer"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Simple Pass-through Vertex Shader
// It accepts a Transform Matrix (uMVPMatrix) to handle the rotation!
const char* VERTEX_SHADER = R"(#version 300 es
layout(location = 0) in vec4 vPosition;
layout(location = 1) in vec2 vTexCoord;
uniform mat4 uMVPMatrix;
out vec2 fTexCoord;
void main() {
    gl_Position = vPosition;
    // Apply the transformation matrix to the texture coordinates
    fTexCoord = (uMVPMatrix * vec4(vTexCoord, 0.0, 1.0)).xy;
})";

// Fragment Shader for External Texture (OES)
// This is required for Camera streams (YUV -> RGB happens here automatically)
const char* FRAGMENT_SHADER = R"(#version 300 es
#extension GL_OES_EGL_image_external_essl3 : require
precision mediump float;
uniform samplerExternalOES sTexture;
in vec2 fTexCoord;
out vec4 outColor;
void main() {
    outColor = texture(sTexture, fTexCoord);
})";

Renderer::Renderer() : mWindow(nullptr), mDisplay(EGL_NO_DISPLAY), mSurface(EGL_NO_SURFACE), mContext(EGL_NO_CONTEXT) {}

Renderer::~Renderer() {
    // Cleanup code (omitted for brevity)
}

bool Renderer::init(ANativeWindow* window) {
    mWindow = window;
    if (!initEGL()) return false;

    // ... (existing EGL init code) ...

    // ADD THIS: Query the window size directly from EGL
    EGLint w, h;
    eglQuerySurface(mDisplay, mSurface, EGL_WIDTH, &w);
    eglQuerySurface(mDisplay, mSurface, EGL_HEIGHT, &h);

    // Force Viewport immediately
    glViewport(0, 0, w, h);

    return true;
}

bool Renderer::initEGL() {
    mDisplay = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (mDisplay == EGL_NO_DISPLAY) return false;

    eglInitialize(mDisplay, nullptr, nullptr);

    // Configure EGL for 8-bit RGBA
    const EGLint attribs[] = {
            EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT,
            EGL_SURFACE_TYPE, EGL_WINDOW_BIT,
            EGL_BLUE_SIZE, 8,
            EGL_GREEN_SIZE, 8,
            EGL_RED_SIZE, 8,
            EGL_NONE
    };
    EGLConfig config;
    EGLint numConfigs;
    eglChooseConfig(mDisplay, attribs, &config, 1, &numConfigs);

    // Create Context
    const EGLint contextAttribs[] = { EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE };
    mContext = eglCreateContext(mDisplay, config, EGL_NO_CONTEXT, contextAttribs);

    // Create Surface (Connects EGL to the Android Window)
    mSurface = eglCreateWindowSurface(mDisplay, config, mWindow, nullptr);

    if (eglMakeCurrent(mDisplay, mSurface, mSurface, mContext) == EGL_FALSE) {
        LOGE("eglMakeCurrent failed");
        return false;
    }

    // Now that GL is active, we can compile shaders
    initShaders();
    return true;
}

void Renderer::initShaders() {
    // 1. Compile Vertex Shader
    GLuint vShader = glCreateShader(GL_VERTEX_SHADER);
    glShaderSource(vShader, 1, &VERTEX_SHADER, nullptr);
    glCompileShader(vShader);

    // 2. Compile Fragment Shader
    GLuint fShader = glCreateShader(GL_FRAGMENT_SHADER);
    glShaderSource(fShader, 1, &FRAGMENT_SHADER, nullptr);
    glCompileShader(fShader);

    // 3. Link Program
    mShaderProgram = glCreateProgram();
    glAttachShader(mShaderProgram, vShader);
    glAttachShader(mShaderProgram, fShader);
    glLinkProgram(mShaderProgram);
    glUseProgram(mShaderProgram);

    // 4. Get Uniform Locations
    mMatrixHandle = glGetUniformLocation(mShaderProgram, "uMVPMatrix");
    // (We will set up buffers in the draw call for simplicity for now)
}

GLuint Renderer::createExternalTexture() {
    GLuint texId;
    glGenTextures(1, &texId);
    glBindTexture(GL_TEXTURE_EXTERNAL_OES, texId);

    // Set parameters
    glTexParameteri(GL_TEXTURE_EXTERNAL_OES, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_EXTERNAL_OES, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_EXTERNAL_OES, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_EXTERNAL_OES, GL_TEXTURE_MAG_FILTER, GL_LINEAR);

    // IMPORTANT: Save this ID to the class member so draw() can use it!
    mTextureId = texId;  // <--- ADD THIS LINE

    return texId;
}

void Renderer::resize(int w, int h) {
    glViewport(0, 0, w, h);
}
const float VERTICES[] = {
        // X, Y, Z, U, V
        -1.0f, -1.0f, 0.0f, 0.0f, 0.0f,  // Bottom Left
        1.0f, -1.0f, 0.0f, 1.0f, 0.0f,  // Bottom Right
        -1.0f,  1.0f, 0.0f, 0.0f, 1.0f,  // Top Left
        1.0f,  1.0f, 0.0f, 1.0f, 1.0f,  // Top Right
};
void Renderer::draw(float* transformMatrix) {
    // 1. Clear the screen (optional if we cover everything, but good practice)
    glClearColor(1.0f, 0.0f, 0.0f, 1.0f);
    glClear(GL_COLOR_BUFFER_BIT);

    // 2. Use our shader program
    glUseProgram(mShaderProgram);

    // 3. Bind the Camera Texture
    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_EXTERNAL_OES, mTextureId);
    // Note: In more complex engines, we'd pass the sampler uniform ID here,
    // but default location 0 usually works for single textures.

    // 4. Pass the Transform Matrix (Rotation/Scaling from Android)
    glUniformMatrix4fv(mMatrixHandle, 1, GL_FALSE, transformMatrix);

    // 5. Configure Vertex Attributes (Position & Texture Coords)
    // We are using a simple array for now (no VBOs/VAOs for simplicity in this step)

    // Position (First 3 floats)
    glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 5 * sizeof(float), VERTICES);
    glEnableVertexAttribArray(0);

    // Texture Coords (Last 2 floats)
    glVertexAttribPointer(1, 2, GL_FLOAT, GL_FALSE, 5 * sizeof(float), &VERTICES[3]);
    glEnableVertexAttribArray(1);

    // 6. Draw the Triangle Strip (4 vertices = 2 triangles = 1 Quad)
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);

    // 7. Disable attributes (cleanup)
    glDisableVertexAttribArray(0);
    glDisableVertexAttribArray(1);

    // 8. Swap Buffers (Display the frame on the screen!)
    eglSwapBuffers(mDisplay, mSurface);
}