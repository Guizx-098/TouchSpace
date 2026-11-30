cmake_minimum_required(VERSION 3.22.1)
project(touchprobe)

add_library(touchprobe SHARED touchprobe.cpp)
target_compile_features(touchprobe PRIVATE cxx_std_17)
target_compile_options(touchprobe PRIVATE -Wall -Wextra)
