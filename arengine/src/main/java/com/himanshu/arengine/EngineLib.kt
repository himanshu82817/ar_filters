package com.himanshu.arengine

import android.view.Surface
import java.nio.ByteBuffer

class EngineLib {
    companion object{
        init {
            System.loadLibrary("arengine")
        }
    }
    external fun nativeInit(surface: Surface)

    // Ask C++ for a new OpenGL Texture ID
    external fun nativeGetTextureId(): Int

    // Notify C++ of screen resize
    external fun nativeResize(width: Int, height: Int)

    // Draw the frame using the transformation matrix
    external fun nativeDraw(transformMatrix: FloatArray)

    external fun processFrame(
        buffer: ByteBuffer,
        width: Int,
        height: Int,
        stride: Int,
        rotation: Int
    )


}