cmake_minimum_required(VERSION 3.22.1)
project(lora_ai)

set(LLAMA_CPP_DIR "${CMAKE_SOURCE_DIR}/../../../../llama.cpp")

add_library(ggml_base SHARED IMPORTED)
set_target_properties(ggml_base PROPERTIES IMPORTED_LOCATION
    "${CMAKE_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libggml-base.so")

add_library(ggml SHARED IMPORTED)
set_target_properties(ggml PROPERTIES IMPORTED_LOCATION
    "${CMAKE_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libggml.so")

add_library(ggml_cpu SHARED IMPORTED)
set_target_properties(ggml_cpu PROPERTIES IMPORTED_LOCATION
    "${CMAKE_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libggml-cpu.so")

add_library(mtmd SHARED IMPORTED)
set_target_properties(mtmd PROPERTIES IMPORTED_LOCATION
    "${CMAKE_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libmtmd.so")

add_library(llama SHARED IMPORTED)
set_target_properties(llama PROPERTIES IMPORTED_LOCATION
    "${CMAKE_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libllama.so")

add_library(lora_ai SHARED llama_jni.cpp)

target_include_directories(lora_ai PRIVATE
    ${LLAMA_CPP_DIR}/include
    ${LLAMA_CPP_DIR}/ggml/include
    ${LLAMA_CPP_DIR}/ggml/src
    ${LLAMA_CPP_DIR}/common
    ${CMAKE_SOURCE_DIR})

target_link_libraries(lora_ai
    ggml_base ggml ggml_cpu mtmd llama android log)