#include <jni.h>
#include <android/native_window_jni.h>
#include "Renderer.h"
#include <android/log.h>

// Global Renderer Instance
// In a production app, you might wrap this in a Context class to handle multiple instances.
Renderer* gRenderer = nullptr;

extern "C" JNIEXPORT void JNICALL
Java_com_himanshu_arengine_EngineLib_nativeInit(JNIEnv* env, jobject, jobject surface) {
    if (gRenderer) {
        delete gRenderer;
    }
    gRenderer = new Renderer();

    // Convert the generic Surface to an ANativeWindow
    ANativeWindow* window = ANativeWindow_fromSurface(env, surface);

    // Initialize EGL and Shaders
    gRenderer->init(window);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_himanshu_arengine_EngineLib_nativeGetTextureId(JNIEnv*, jobject) {
    if (gRenderer) {
        // Ask the renderer to generate a Texture ID for us
        return gRenderer->createExternalTexture();
    }
    return 0;
}

extern "C" JNIEXPORT void JNICALL
Java_com_himanshu_arengine_EngineLib_nativeResize(JNIEnv*, jobject, jint width, jint height) {
    if (gRenderer) {
        gRenderer->resize(width, height);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_himanshu_arengine_EngineLib_nativeDraw(JNIEnv* env, jobject, jfloatArray transformMatrix) {
    if (gRenderer) {
        // Get the float array from Kotlin
        jfloat* matrix = env->GetFloatArrayElements(transformMatrix, nullptr);

        // Draw the frame!
        gRenderer->draw(matrix);

        // Release the array memory
        env->ReleaseFloatArrayElements(transformMatrix, matrix, JNI_ABORT);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_himanshu_arengine_EngineLib_processFrame(
        JNIEnv* env,
        jobject thiz,
        jobject pixelBuffer, // Now strictly the Y-Plane (Grayscale)
        jint width,
        jint height,
        jint stride,
        jint rotation) {

    uint8_t *srcPixels = (uint8_t *) env->GetDirectBufferAddress(pixelBuffer);
    if (!srcPixels) return;

    // --- FACE DETECTION LOGIC ---
    // Note: Most detection algos (Viola-Jones, LBP) work BETTER on Grayscale!
    // We just saved CPU time by not converting to RGB.

    int centerX = width / 2;
    int centerY = height / 2;

    // For Grayscale (Y-Plane), 1 pixel = 1 byte.
    int centerIdx = (centerY * stride) + centerX;

    uint8_t grayValue = srcPixels[centerIdx];

    // Log the brightness of the center pixel
    static int frameCount = 0;
    if (frameCount++ % 60 == 0) { // Log every ~2 seconds
        __android_log_print(ANDROID_LOG_DEBUG, "AR_ANALYSIS",
                            "Analyzing YUV Frame: %dx%d (Rot: %d) | Center Brightness: %d",
                            width, height, rotation, grayValue);
    }
}