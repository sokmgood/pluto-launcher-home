//
// Created by pluto on 2025-04-02.
//
#include "VideoOutputDevice.h"
#include "android_h323_stack.h"

#define DEBUG_LEVEL 5

VideoOutputDevice_AndroidPort::VideoOutputDevice_AndroidPort()
    : isOpened(false)
    , frameWidth(DEFAULT_VIDEO_WIDTH)
    , frameHeight(DEFAULT_VIDEO_HEIGHT)
{
    frameBytes = CalculateFrameBytes(
            DEFAULT_VIDEO_WIDTH,
            DEFAULT_VIDEO_HEIGHT,
            DEFAULT_COLOR_FORMAT);
    deviceName = "AndroidDisplay";
}

PStringArray VideoOutputDevice_AndroidPort::GetDeviceNames() const
{
    return GetOutputDeviceNames();
}

PBoolean VideoOutputDevice_AndroidPort::Open(const PString & deviceName,
                                             PBoolean startImmediate)
{
    PTRACE(DEBUG_LEVEL, "VideoOutputDevice_AndroidPort::Open:" << deviceName);
    isOpened = H323_java_callback_video_player_open(frameWidth, frameHeight);
    return isOpened;
}

PBoolean VideoOutputDevice_AndroidPort::Close()
{
    PTRACE(DEBUG_LEVEL, "VideoOutputDevice_AndroidPort::Close");
    isOpened = false;
    return H323_java_callback_video_player_close();
}

PBoolean VideoOutputDevice_AndroidPort::Start()
{
    PTRACE(DEBUG_LEVEL, "VideoOutputDevice_AndroidPort::Start");
    return H323_java_callback_video_player_start();
}

PBoolean VideoOutputDevice_AndroidPort::Stop()
{
    PTRACE(DEBUG_LEVEL, "VideoOutputDevice_AndroidPort::Stop");
    return H323_java_callback_video_player_stop();
}

PBoolean VideoOutputDevice_AndroidPort::IsOpen()
{
    PTRACE(DEBUG_LEVEL, "VideoOutputDevice_AndroidPort::IsOpen");
    return isOpened;
}


PStringArray VideoOutputDevice_AndroidPort::GetOutputDeviceNames()
{
    PTRACE(DEBUG_LEVEL, "VideoOutputDevice_AndroidPort::GetOutputDeviceNames");
    return PStringArray("AndroidDisplay");
}


PINDEX VideoOutputDevice_AndroidPort::GetMaxFrameBytes()
{
    PTRACE(DEBUG_LEVEL, "VideoOutputDevice_AndroidPort::GetMaxFrameBytes");
    return GetMaxFrameBytesConverted(frameBytes);
}


PBoolean VideoOutputDevice_AndroidPort::SetFrameData(unsigned x, unsigned y,
                                                     unsigned width, unsigned height,
                                                     const BYTE * data,
                                                     PBoolean endFrame)
{
    if(isOpened && (frameWidth != width || frameHeight != height)) {
       frameWidth = width;
       frameHeight = height;
       frameBytes = CalculateFrameBytes(frameWidth,frameHeight,DEFAULT_COLOR_FORMAT);
       isOpened = H323_java_callback_video_player_open(frameWidth, frameHeight);
    }
    PTRACE(DEBUG_LEVEL, "VideoOutputDevice_AndroidPort::SetFrameData x:" << x << " y:" << y << " width:" << width << " height:" << height << " frameBytes:" << frameBytes);
    H323_java_callback_video_recorder_set_frame_data(data, frameBytes);
    return PTrue;
}


PBoolean VideoOutputDevice_AndroidPort::EndFrame()
{
    return PTrue;
}


PBoolean VideoOutputDevice_AndroidPort::DisableDecode()
{
    return PTrue;
}