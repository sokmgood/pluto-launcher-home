//
// Created by PLUTO on 2025-03-10.
//

#include "AudioConsumeChannel.h"
#include "PlutoEndPoint.h"
#include "android_h323_stack.h"
#include <jni.h>

static int incrementingNum = 0;

#if CALL_WITH_EKIGA
#define PTIME 20
#else
#define PTIME 10
#endif
AudioConsumeChannel::AudioConsumeChannel(H323Connection & connection,
                                         int sampleRate, int channels, int bitsPerSample)
    : myConnection(connection)
    ,uniqueId(++incrementingNum)
    ,outSampleRate(sampleRate)
    ,outChannels(channels)
    ,outBitsPerSample(bitsPerSample)
    ,isOpen(true)
    ,mute(false) /* starts with mute state */
    ,stopFlag(false)
    ,audioResampler(nullptr)
    ,resampleBuffer(nullptr)
    ,accumulatedSize(0)
{
    PTRACE(1, "Audio channel [consumer]  Created: " << uniqueId);

    if(outSampleRate != 8000 || outChannels != 1 ) {
        audioResampler = new AudioResampler(8000,
                                            outSampleRate, PTIME,
                                            1, outChannels);
        resampleBufferSize = ((outSampleRate * PTIME / 1000) << (outChannels == 2 ? 1:0)) * (outBitsPerSample / 8);
        resampleBuffer = malloc(resampleBufferSize); //TODO: Fix Me
    }

    inputBufSize = (8000 * PTIME / 1000) << 1; // 320 ???
    inputBuffer = malloc(inputBufSize);
    H323_java_callback_audio_player_start();
}


// ***********************************************************************

AudioConsumeChannel::~AudioConsumeChannel()
{
    PTRACE(6,"Audio channel [consumer] destroying audio resampler " << uniqueId);
    if(audioResampler != nullptr) {
        audioResampler->Close();
        delete audioResampler;
        audioResampler = nullptr;
    }
    PTRACE(6, "Audio channel [consumer] destroying resample buffer " << uniqueId);
    if(resampleBuffer) {
        free(resampleBuffer);
        resampleBuffer = nullptr;
    }

    PTRACE(6,"Audio channel [consumer] destroying input buffer " << uniqueId);
    if(inputBuffer) {
        free(inputBuffer);
        inputBuffer = nullptr;
    }
    PTRACE(1,"Audio channel [consumer] destroyed");
}


// ***********************************************************************

BOOL AudioConsumeChannel::Close()
{
    stopFlag = true;
    if(isOpen) {
        isOpen = false;
        PTRACE(6, "Audio channel [consumer] closed ");
        H323_java_callback_audio_player_stop();
    }
    return true;
}


// ***********************************************************************

BOOL AudioConsumeChannel::Write(const void *buf, PINDEX len)
{
    if(isOpen && myConnection.IsEstablished() && len > 0) {
        PlutoEndPoint* endpoint = reinterpret_cast<PlutoEndPoint*>(&myConnection.GetEndPoint());
        accumulatedSize += len;
        if(inputBufSize >= accumulatedSize) { // safety check
            memcpy((char *) inputBuffer + accumulatedSize - len, buf, len);
            if (inputBufSize <= accumulatedSize) {
                if (audioResampler != nullptr) {
                    //char* ptr = (char*)buf;
                    //ALOGD("AudioConsumeChannel::write %02x %02x %02x %02x %02x %02x %02x %02x %02x %02x",
                    // ptr[0], ptr[1], ptr[2], ptr[3], ptr[4], ptr[5], ptr[6], ptr[7], ptr[8], ptr[9]);
                    size_t in_size_in_samples = accumulatedSize / sizeof(spx_int16_t);
                    size_t out_size_in_samples = resampleBufferSize / sizeof(spx_int16_t);
                    size_t out_size = audioResampler->Resample(inputBuffer, in_size_in_samples,
                                                               resampleBuffer,
                                                               out_size_in_samples);
                    size_t size_in_byte = out_size * sizeof(spx_int16_t);
                    //ALOGD("Audio channel [consumer] %d resample write = %d samples -> %d bytes", accumulatedSize, out_size,
                    //      size_in_byte);
                    if(mute) {
                        memset(resampleBuffer, 0, size_in_byte);
                    }
                    H323_java_callback_audio_player_write(resampleBuffer, size_in_byte);
                } else {
                    if(mute) {
                        memset(inputBuffer, 0, accumulatedSize);
                    }
                    H323_java_callback_audio_player_write(inputBuffer, accumulatedSize);
                }
                accumulatedSize = 0;
            }
        }
        else {
            // needs to clear buffer
            accumulatedSize = 0;
        }
    }
    lastWriteCount = len;
    writeDelay.Delay(len / 2 / 8);
    return isOpen;
}


BOOL AudioConsumeChannel::isMute()
{
    return mute;
}

void AudioConsumeChannel::setMute(bool enable)
{
    this->mute = enable;
}


// ***********************************************************************

BOOL AudioConsumeChannel::Read(void *buf, PINDEX len)
{
    PTRACE(6, "Audio channel [consumer] read request (Not happening)");
    memset(buf, 0, len);
    lastReadCount = len;
    readDelay.Delay(len/2/8);
    return isOpen;
}

