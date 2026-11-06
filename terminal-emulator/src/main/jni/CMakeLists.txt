# Vendored build for termux/termux-app terminal-emulator native code (Apache-2.0).
# Converted from Android.mk for cipher-mobile: NDK GNU make cannot handle
# project paths containing spaces; CMake/Ninja resolves the same sources.
cmake_minimum_required(VERSION 3.22.1)
project(termux LANGUAGES C)

add_library(termux SHARED termux.c)

target_compile_options(termux PRIVATE
    -std=c11
    -Wall
    -Wextra
    -Werror
    -Os
    -fno-stack-protector
)
target_link_options(termux PRIVATE -Wl,--gc-sections)
