//
// Created by pluto 2025-03-30.
//

#ifndef ANDROID_H323_STACK_AUDIORESAMPLER_H
#define ANDROID_H323_STACK_AUDIORESAMPLER_H

#include <speex/speex.h>
#include <speex/speex_resampler.h>

class AudioResampler {
public:
    AudioResampler(uint32_t in_freq, uint32_t out_freq, uint32_t frame_duration,
                   uint32_t in_channels, uint32_t out_channels);
    virtual ~AudioResampler();
    size_t Resample(const void* in_data,
                    size_t in_size_in_sample,
                    void* out_data, size_t out_size_in_sample);

    void Close();

private:
    bool opened;
    uint32_t inFreq;
    uint32_t outFreq;
    uint32_t frameDuration;
    uint32_t inChannels;
    uint32_t outChannels;
    uint32_t bitsPerSample;
    size_t inSize;
    size_t outSize;

    SpeexResamplerState *resamplerState;

    void* tmpBuffer;
    size_t sizeInSamples;
};


#endif //ANDROID_H323_STACK_AUDIORESAMPLER_H
