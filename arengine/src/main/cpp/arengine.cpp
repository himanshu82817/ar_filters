#include <jni.h>
#include <string>
#include <android/log.h>
#include <android/native_window_jni.h>
#include <android/native_window.h>
#include <cstring>


ANativeWindow* nativeWindow = nullptr;

extern "C" JNIEXPORT jstring JNICALL
Java_com_himanshu_arengine_EngineLib_checkArEngine  ( JNIEnv* env,jobject  ){
    return env->NewStringUTF("Hello from AR Engine");
}

static int count = 0;
extern "C" JNIEXPORT void JNICALL
Java_com_himanshu_arengine_EngineLib_processFrame(
        JNIEnv* env,
        jobject thiz,
        jobject pixelBuffer,
        jint width,
        jint height,
        jint stride) {

    if (!nativeWindow) return;

    // 1. Get Input Pixels (Read-only usually, but we can modify in place)
    uint8_t *srcPixels = (uint8_t *) env->GetDirectBufferAddress(pixelBuffer);

    // --- FILTER LOGIC (Modify srcPixels directly) ---
    // Example: Remove Blue Channel (make it yellow-ish)
    // Note: This loop is slow; normally you'd use OpenMP or NEON intrinsics here.
    // RGBA = 4 bytes. We skip 4 bytes at a time.
    for (int i = 0; i < height * stride; i += 4) {
        srcPixels[i + 2] = 0; // Set Blue (index 2) to 0
    }
    // ------------------------------------------------

    // 2. Prepare Output Buffer (The Screen)
    ANativeWindow_Buffer windowBuffer;

    // Lock the window so we can write to it
    // IMPORTANT: Assuming SurfaceView is same size as Camera Frame for simplicity
    if (ANativeWindow_lock(nativeWindow, &windowBuffer, nullptr) >= 0) {

        // 3. Copy Pixels: Input Buffer -> Screen Buffer
        // We have to copy row by row because the 'stride' (padding) might differ

        uint8_t *dstPixels = (uint8_t *) windowBuffer.bits;
        int dstStride = windowBuffer.stride * 4; // stride is in pixels, convert to bytes

        for (int h = 0; h < height; ++h) {
            // Copy one row
            memcpy(
                    dstPixels + (h * dstStride), // Destination row
                    srcPixels + (h * stride),    // Source row
                    width * 4                    // Width in bytes (RGBA)
            );
        }

        // 4. Unlock and Post (Displays the frame)
        ANativeWindow_unlockAndPost(nativeWindow);
    }
}
    extern "C" JNIEXPORT void JNICALL
    Java_com_himanshu_arengine_EngineLib_setSurface(
        JNIEnv *env,
        jobject thiz,
        jobject surface) {

        // Release previous window if it exists
        if (nativeWindow) {
            ANativeWindow_release(nativeWindow);
            ANativeWindow_setBuffersGeometry(nativeWindow, 1640, 480, WINDOW_FORMAT_RGBA_8888);
        }

        // Convert Java Surface -> C++ ANativeWindow
        nativeWindow = ANativeWindow_fromSurface(env, surface);

    }
