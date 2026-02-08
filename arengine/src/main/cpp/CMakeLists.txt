cmake_minimum_required(VERSION 3.22.1)
project("arengine")

add_library(${CMAKE_PROJECT_NAME} SHARED arengine.cpp Renderer.cpp)

target_link_libraries(
        ${CMAKE_PROJECT_NAME}
        android
        log
        EGL
        GLESv3
)