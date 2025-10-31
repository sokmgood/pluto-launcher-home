//
// Created by pluto on 2025-04-02.
//
#include "VideoInputDevice.h"
#include "android_h323_stack.h"
#include "ptclib/random.h"
#include <ptlib/vconvert.h>

#define USE_FAKE_VIDEO      0
#define MAX_FRAME_RATE      30
#define MIN_FRAME_RATE      15

VideoInputDevice_AndroidPort::VideoInputDevice_AndroidPort()
{
    //SetColourFormat("YUV420");
    m_internalColourFormat = eYUV420P;
    channelNumber = 0;
    m_grabCount = 0;
    frameRate = MAX_FRAME_RATE;
    //SetFrameRate(frameRate);

    cameraWidth = 0;
    cameraHeight = 0;
    cameraBuffer = nullptr;
}

VideoInputDevice_AndroidPort::~VideoInputDevice_AndroidPort()
{
    if(cameraBuffer) {
        free(cameraBuffer);
        cameraBuffer = nullptr;
    }
}


PBoolean VideoInputDevice_AndroidPort::Open(const PString & devName, PBoolean /*startImmediate*/)
{
    H323_java_callback_video_recorder_open(
            frameWidth,
            frameHeight);

    bool isRunning =  H323_java_callback_video_recorder_is_running();
    if(isRunning) {
        cameraWidth = H323_java_callback_video_recorder_get_width();
        cameraHeight = H323_java_callback_video_recorder_get_height();
        PTRACE(1, "VideoInputDevice::Open camera running : " << cameraWidth << "x" << cameraHeight);
    }

    return isRunning;
}


PBoolean VideoInputDevice_AndroidPort::IsOpen()
{
    return PTrue;
}


PBoolean VideoInputDevice_AndroidPort::Close()
{
    return H323_java_callback_video_recorder_close();
}


PBoolean VideoInputDevice_AndroidPort::Start()
{
    H323_java_callback_video_recorder_start();
    bool isRunning =  H323_java_callback_video_recorder_is_running();
    if(isRunning) {
        cameraWidth = H323_java_callback_video_recorder_get_width();
        cameraHeight = H323_java_callback_video_recorder_get_height();
    }
    PTRACE(1, "VideoInputDevice::Start camera running : " << isRunning << cameraWidth << "x" << cameraHeight);
    return isRunning;
}


PBoolean VideoInputDevice_AndroidPort::Stop()
{
    if(cameraBuffer) {
        free(cameraBuffer);
        cameraBuffer = nullptr;
    }
    return H323_java_callback_video_recorder_stop();
}


PBoolean VideoInputDevice_AndroidPort::IsCapturing()
{
    return IsOpen();
}


PStringArray VideoInputDevice_AndroidPort::GetInputDeviceNames()
{
    return PStringArray("AndroidCamera");
}


PBoolean VideoInputDevice_AndroidPort::SetVideoFormat(VideoFormat newFormat)
{
    return PVideoDevice::SetVideoFormat(newFormat);
}


int VideoInputDevice_AndroidPort::GetNumChannels()
{
    return 1;
}


PBoolean VideoInputDevice_AndroidPort::SetChannel(int newChannel)
{
    return (newChannel == 0 ? PVideoDevice::SetChannel(0) : PFalse);
}


PBoolean VideoInputDevice_AndroidPort::SetColourFormat(const PString & newFormat)
{
    if ((newFormat *= "YUV420P") || (newFormat *= "YUV420"))
        m_internalColourFormat = eYUV420P;
    else
        return PFalse;

    if (!PVideoDevice::SetColourFormat(newFormat))
        return PFalse;

    return SetFrameSize(frameWidth, frameHeight);
}


PBoolean VideoInputDevice_AndroidPort::SetFrameRate(unsigned rate)
{
    frameRate = rate;
    if (frameRate < MIN_FRAME_RATE)
        frameRate = MIN_FRAME_RATE;
    else if (frameRate > MAX_FRAME_RATE)
        frameRate = MAX_FRAME_RATE;
    PTRACE(1, "VideoInputDevice:SetFrameRate: "  << frameRate);
    return PVideoDevice::SetFrameRate(frameRate);
}


unsigned VideoInputDevice_AndroidPort::GetFrameRate() const
{
    //TODO: get frame rate from android camera.
    //PTRACE(1, "VideoInputDevice:GetFrameRate: "  << frameRate);
    return frameRate;
}


PBoolean VideoInputDevice_AndroidPort::GetFrameSizeLimits(unsigned & minWidth,
                                                         unsigned & minHeight,
                                                         unsigned & maxWidth,
                                                         unsigned & maxHeight)
{
    bool cameraRunning = H323_java_callback_video_recorder_is_running();
    int width = H323_java_callback_video_recorder_get_width();
    int height = H323_java_callback_video_recorder_get_height();
    PTRACE(1, "VideoInputDevice::GetFrameSizeLimits R: "<< cameraRunning << " W: " << width << " H: " << height);;
    minWidth  = 176;
    minHeight = 144;
    maxWidth  = 1920; // TODO: make API for it
    maxHeight = 1080; // TODO: make API for it
    return PTrue;
}


PBoolean VideoInputDevice_AndroidPort::SetFrameSize(unsigned width, unsigned height)
{
    if (!PVideoDevice::SetFrameSize(width, height))
        return PFalse;
    PTRACE(1, "VideoInputDevice:SetFrameSize: "  << width << "x:" << height);
    m_videoFrameSize = CalculateFrameBytes(frameWidth, frameHeight, colourFormat);
    m_scanLineWidth = (frameHeight == 0) ? 0 : m_videoFrameSize/frameHeight;
    return m_videoFrameSize > 0;
}


PINDEX VideoInputDevice_AndroidPort::GetMaxFrameBytes()
{
    PTRACE(1, "VideoInputDevice:GetMaxFrameBytes: "  << m_videoFrameSize);
    H323_java_callback_video_recorder_get_max_frame_length();
    //return GetMaxFrameBytesConverted(m_videoFrameSize);
    return m_videoFrameSize;
}


PBoolean VideoInputDevice_AndroidPort::GetFrameData(BYTE * buffer, PINDEX * bytesReturned)
{
    if(buffer) {
        GetFrameDataNoDelay(buffer, bytesReturned);
        m_Pacing.Delay(1000 / GetFrameRate());
        return true;
    }
    return false;
}


PBoolean VideoInputDevice_AndroidPort::GetFrameDataNoDelay(BYTE *destFrame, PINDEX * bytesReturned)
{
//    int bufferLen = cameraWidth * cameraHeight * 3 / 2; //YUV420P
//    if(cameraBuffer == nullptr) {
//        cameraBuffer = malloc(bufferLen);
//    }
    int ret = H323_java_callback_video_recorder_get_frame_data((const void *) destFrame,
                                                               m_videoFrameSize);
    //PTRACE(1, "VideoInputDevice:GetFrameData: "  << ret);
    if (bytesReturned != nullptr)
        *bytesReturned = ret;

    return PTrue;
}

