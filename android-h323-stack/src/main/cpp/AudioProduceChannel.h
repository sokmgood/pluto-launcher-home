//
// Created by pluto on 2025-03-10.
//

#ifndef ANDROID_H323_STACK_AUDIOPRODUCECHANNEL_H
#define ANDROID_H323_STACK_AUDIOPRODUCECHANNEL_H

#include <ptlib.h>
#include <h323.h>
#include <ptclib/pwavfile.h>
#include <ptclib/delaychan.h>
#include "AudioResampler.h"

class AudioProduceChannel : public PIndirectChannel {
    PCLASSINFO(AudioProduceChannel, PIndirectChannel);
    H323Connection &myConnection;

    PAdaptiveDelay writeDelay;
    PAdaptiveDelay readDelay;
    bool isOpen;
    bool mute;
public:
    AudioProduceChannel(H323Connection & aConnection, int sampleRate, int channels, int bitsPerSample);
    ~AudioProduceChannel();
    virtual BOOL Close();
    virtual BOOL IsOpen() const;
    virtual BOOL Read(void *buf, PINDEX len);
    virtual BOOL Write(const void *buf, PINDEX len);

    BOOL isMute();
    void setMute(bool mute);
private:
    int uniqueId;
    int inSampleRate;
    int inChannels;
    int inBitsPerSample;

    bool readStarts;

    void* audioBuffer;
    size_t audioBufferSize;

    AudioResampler *audioResampler;
    void* resampleBuffer;
    size_t resampleBufferSize;

    void bufferSizeChanged(size_t size);
};


#endif //ANDROID_H323_STACK_AUDIOPRODUCECHANNEL_H
