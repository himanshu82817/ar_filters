#ifndef ARENGINE_RENDERER_H
#define ARENGINE_RENDERER_H

#include <EGL/egl.h>
#include <GLES3/gl3.h>
#include <GLES2/gl2ext.h>
#include <android/native_window.h>

class Renderer {
public:
    Renderer();
    virtual ~Renderer();

    // 1. Initialize EGL on the given Window (SurfaceView)
    bool init(ANativeWindow* window);

    // 2. Create the OpenGL Texture that CameraX will write to
    // Returns the Texture ID
    GLuint createExternalTexture();

    // 3. Draw the frame
    // transformMatrix: 4x4 matrix from SurfaceTexture (handles rotation!)
    void draw(float* transformMatrix);

    // 4. Handle screen resizing
    void resize(int width, int height);

private:
    ANativeWindow* mWindow;
    EGLDisplay mDisplay;
    EGLSurface mSurface;
    EGLContext mContext;

    GLuint mTextureId;
    GLuint mShaderProgram;

    // Shader Handles
    GLint mPositionHandle;
    GLint mTexCoordHandle;
    GLint mMatrixHandle; // For the transform matrix

    bool initEGL();
    void initShaders();
};

#endif //ARENGINE_RENDERER_H