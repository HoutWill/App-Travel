cmake_minimum_required(VERSION 3.22.1)
project(tovna_bridges LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

find_package(MapLibreAndroid REQUIRED CONFIG)

add_library(tovna_bridges SHARED
    sloped_bridge_layer.cpp
    terrain_mesh_layer.cpp
)

target_link_libraries(tovna_bridges
    PRIVATE
        MapLibreAndroid::maplibre
        GLESv3
        EGL
        log
        android
)

target_link_options(tovna_bridges
    PRIVATE
        "-Wl,-z,max-page-size=16384"
)
