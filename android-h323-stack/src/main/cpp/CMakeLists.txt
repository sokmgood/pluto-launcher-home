
# For more information about using CMake with Android Studio, read the
# documentation: https://d.android.com/studio/projects/add-native-code.html.
# For more examples on how to use CMake, see https://github.com/android/ndk-samples.

# Sets the minimum CMake version required for this project.
cmake_minimum_required(VERSION 3.22.1)

# Declares the project name. The project name can be accessed via ${ PROJECT_NAME},
# Since this is the top level CMakeLists.txt, the project name is also accessible
# with ${CMAKE_PROJECT_NAME} (both CMake variables are in-sync within the top level
# build script scope).
project("android_h323_stack")

include_directories(
        include/
        include/openh323
        plugins/
        plugins/video/common
        plugins/video/
)


set(CMAKE_CXX_FLAGS "-Wno-inconsistent-missing-override")

#link_directories(../jniLibs/${CMAKE_ANDROID_ARCH_ABI})
# Creates and names a library, sets it as either STATIC
# or SHARED, and provides the relative paths to its source code.
# You can define multiple libraries, and CMake builds them for you.
# Gradle automatically packages shared libraries with your APK.
#
# In this top level CMakeLists.txt, ${CMAKE_PROJECT_NAME} is used to define
# the target library name; in the sub-module's CMakeLists.txt, ${PROJECT_NAME}
# is preferred for the same purpose.
#
# In order to load a library into your app from Java/Kotlin, you must call
# System.loadLibrary() and pass the name of the library defined here;
# for GameActivity/NativeActivity derived applications, the same library name must be
# used in the AndroidManifest.xml file.
add_library(${CMAKE_PROJECT_NAME} SHARED
        # List C/C++ source files with relative paths to this CMakeLists.txt.
        codec/g711.cpp
        android_h323_stack.cpp
        PlutoEndPoint.cpp
        PlutoEndPointJNI.cpp
        AudioResampler.cpp
        AudioProduceChannel.cpp
        AudioConsumeChannel.cpp
        VideoOutputDevice.cpp
        VideoInputDevice.cpp
        #Plugins
        plugins/video/common/trace.cxx
        plugins/video/H261-vic/h261vic.cxx
        plugins/video/H261-vic/vic/encoder-h261.cxx
        plugins/video/H261-vic/vic/transmitter.cxx
        plugins/video/H261-vic/vic/vid_coder.cxx
        plugins/video/H261-vic/vic/p64encoder.cxx
        plugins/video/H261-vic/vic/p64.cxx
        plugins/video/H261-vic/vic/dct.cxx
        plugins/video/H261-vic/vic/huffcode.c
        plugins/video/H261-vic/vic/bv.c
)

# Specifies libraries CMake should link to your target library. You
# can link libraries from various origins, such as libraries defined in this
# build script, prebuilt third-party libraries, or Android system libraries.
target_link_libraries(${CMAKE_PROJECT_NAME}
        # List libraries link to the target library
        ${CMAKE_SOURCE_DIR}/libs/${CMAKE_ANDROID_ARCH_ABI}/libspeexdsp.a
        ${CMAKE_SOURCE_DIR}/libs/${CMAKE_ANDROID_ARCH_ABI}/libopenh323.a
        ${CMAKE_SOURCE_DIR}/libs/${CMAKE_ANDROID_ARCH_ABI}/libpt_s.a
        android
        log
)
