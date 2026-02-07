package com.himanshu.arengine

class EngineLib {
    companion object{
        init {
            System.loadLibrary("arengine")
        }
    }
    external fun checkArEngine():String
    external fun setSurface(surface: android.view.Surface)
    external fun processFrame(
        pixelBuffer: java.nio.ByteBuffer,
        width: Int,
        height: Int,
        stride: Int
    )


}