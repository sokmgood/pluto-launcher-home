//
// Created by pluto on 2025-03-10.
//

#ifndef ANDROID_H323_STACK_AUDIOCONSUMECHANNEL_H
#define ANDROID_H323_STACK_AUDIOCONSUMECHANNEL_H

#include <ptlib.h>
#include <h323.h>
#include <ptclib/pwavfile.h>
#include <ptclib/delaychan.h>
#include "AudioResampler.h"

class AudioConsumeChannel : public PIndirectChannel {
PCLASSINFO(AudioConsumeChannel, PIndirectChannel);
    H323Connection &myConnection;
    PAdaptiveDelay writeDelay;
    PAdaptiveDelay readDelay;
    bool isOpen;
    bool mute;
public:
    AudioConsumeChannel(H323Connection & connection, int sampleRate, int channels, int bitsPerSample);
    ~AudioConsumeChannel();
    virtual BOOL Close();
    virtual BOOL IsOpen() const { return isOpen; };
    virtual BOOL Read(void *buf, PINDEX len);
    virtual BOOL Write(const void *buf, PINDEX len);

    BOOL isMute();
    void setMute(bool mute);
private:
    int uniqueId;
    int outSampleRate;
    int outChannels;
    int outBitsPerSample;
    bool stopFlag;

    AudioResampler *audioResampler;
    void* resampleBuffer;
    size_t resampleBufferSize;

    int inputBufSize;
    void* inputBuffer;
    int accumulatedSize;

};


#endif //ANDROID_H323_STACK_AUDIOCONSUMECHANNEL_H
