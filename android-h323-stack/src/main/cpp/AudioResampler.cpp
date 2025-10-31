//
// Created by pluto on 2025-03-30.
//

#include <stddef.h>
#include <stdint.h>
#include "AudioResampler.h"
#include "ptlib.h"

#define MAX_QUALITY 10

AudioResampler::AudioResampler(uint32_t in_freq, uint32_t out_freq, uint32_t frame_duration,
                               uint32_t in_channels, uint32_t out_channels)
: opened(false),
  inFreq(in_freq),
  outFreq(out_freq),
  frameDuration(frame_duration),
  inChannels(in_channels),
  outChannels(out_channels),
  bitsPerSample(sizeof(spx_int16_t)),
  inSize(0),
  outSize(0),
  tmpBuffer(nullptr)
{
    int ret = 0;
    resamplerState = speex_resampler_init(inChannels, inFreq, outFreq, MAX_QUALITY, &ret);
    if(resamplerState == nullptr) {
        ALOGE("audio channel [resampler] speex_resampler_init() returned %d", ret);
        return;
    }

    inSize = ((inFreq * frameDuration) / 1000) << (inChannels == 2 ? 1 : 0);
    outSize = ((outFreq * frameDuration) / 1000) << (outChannels == 2 ? 1 : 0);

    if (inChannels != outChannels) {
        sizeInSamples = ((std::max(inFreq, outFreq) * frameDuration) / 1000) << (std::max(inChannels, outChannels) == 2 ? 1 : 0);
        if (!(tmpBuffer = realloc(tmpBuffer, sizeInSamples * bitsPerSample))) {
            sizeInSamples = 0;
        }
    }
    ALOGD("audio channel [resampler] AudioResampler created inSize = %d, outSize = %d", inSize, outSize);
}

AudioResampler::~AudioResampler()
{
    if(tmpBuffer) {
        free(tmpBuffer);
        tmpBuffer = nullptr;
    }

    Close();
    ALOGD("audio channel [resampler] AudioResampler destroyed");
}

size_t AudioResampler::Resample(const void* in_data,
                size_t in_size_in_sample,
                void* out_data, size_t out_size_in_sample)
{
    int err = RESAMPLER_ERR_SUCCESS;
    auto _out_size_in_sample = (spx_uint32_t)out_size_in_sample;
    if (!resamplerState || !out_data) {
        ALOGE("audio channel [resampler] Invalid parameter");
        return 0;
    }

    if (in_size_in_sample != inSize) {
        ALOGE("audio channel [resampler] Input data has wrong size %d != %d", in_size_in_sample, inSize);
        return 0;
    }

    if (out_size_in_sample < outSize) {
        ALOGE("audio channel [resampler] Output data is too short (%d < %d)", out_size_in_sample, outSize);
        return 0;
    }

    if (inChannels == outChannels) {
        err = speex_resampler_process_int(resamplerState, 0,
                                          (const spx_int16_t *)in_data, (spx_uint32_t *)&in_size_in_sample,
                                          (spx_int16_t *)out_data, &_out_size_in_sample);
    }
    else {
        spx_uint32_t i, j;
        if (!tmpBuffer) {
            ALOGE("audio channel [resampler] Invalid buffer");
            return 0;
        }

        // in_channels = 1, out_channels = 2
        if (inChannels == 1) {
            err = speex_resampler_process_int(resamplerState, 0,
                                              (const spx_int16_t *)in_data,
                                              (spx_uint32_t *)&in_size_in_sample,
                                              (spx_int16_t *)tmpBuffer,
                                              &_out_size_in_sample);
            if (err == RESAMPLER_ERR_SUCCESS) {
                auto* pout_data = (spx_int16_t*)(out_data);
                _out_size_in_sample = (spx_uint32_t)outSize; // jyahn added
                for (i = 0, j = 0; i < _out_size_in_sample; ++i, j += 2) {
                    pout_data[j] = pout_data[j + 1] = *(((const spx_int16_t*)tmpBuffer) + i);
                }
            }
        }
        else {
            // in_channels = 2, out_channels = 1
            spx_uint32_t _out_size2_in_sample = (_out_size_in_sample << 1);
            err = speex_resampler_process_int(resamplerState, 0,
                                              (const spx_int16_t *)in_data, (spx_uint32_t *)&in_size_in_sample,
                                              (spx_int16_t *)tmpBuffer, &_out_size2_in_sample);
            if (err == RESAMPLER_ERR_SUCCESS) {
                auto* pout_data = (spx_int16_t*)(out_data);
                _out_size_in_sample = (spx_uint32_t)outSize;
                for (i = 0, j = 0; j < _out_size2_in_sample; ++i, j += 2) {
                    pout_data[i] = *(((const spx_int16_t*)tmpBuffer) + j);
                }
            }
        }
    }

    if (err != RESAMPLER_ERR_SUCCESS) {
        ALOGE("audio channel [resampler] speex_resampler_process_int() failed with error code %d", err);
        return 0;
    }
    return (size_t)_out_size_in_sample;
}

void AudioResampler::Close()
{
    if (resamplerState) {
        speex_resampler_destroy(resamplerState);
        resamplerState = nullptr;
        ALOGD("audio channel [resampler] speex audio resampler destroyed");
    }
}

