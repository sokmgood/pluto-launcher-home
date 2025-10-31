//
// Created by on 2025-03-10.
//

#include "AudioProduceChannel.h"
#include "android_h323_stack.h"

static int incrementingNum = 0;
#if CALL_WITH_EKIGA
#define PTIME 20
#else
#define PTIME 10
#endif
#define AUDIO_READ_PACKET_DEBUG 0

// ***********************************************************************

AudioProduceChannel::AudioProduceChannel(H323Connection & aConnection,
                                         int sampleRate, int channels, int bitsPerSample):
        myConnection(aConnection),
        isOpen(true),
        mute(false), /* start with mute */
        uniqueId(++incrementingNum),
        inSampleRate(sampleRate),
        inChannels(channels),
        inBitsPerSample(bitsPerSample),
        readStarts(false),
        audioResampler(nullptr),
        resampleBuffer(nullptr)
{
    // TODO: Fix me (use some kind of calculation
    audioBufferSize = 160;
    audioBuffer = malloc(audioBufferSize);

    if(inSampleRate != 8000 || inChannels != 1 ) {
        audioResampler = new AudioResampler(inSampleRate,
                                            8000, PTIME,
                                            inChannels, 1);
        resampleBufferSize = (8000 * PTIME * 1) / 1000 * 4; // big buffer
        resampleBuffer = malloc(resampleBufferSize); //TODO: Fix Me
    }

    audioBufferSize = ((inSampleRate * PTIME) / 1000 << (inChannels == 2 ? 1 : 0)) * (inBitsPerSample / 8);
    audioBuffer = malloc(audioBufferSize);
    ALOGD("AudioProduceChannel [producer]  buffer size = %d / %d", audioBufferSize, resampleBufferSize);
    H323_java_callback_audio_recorder_start();
    ALOGD("AudioProduceChannel [producer] created %d", uniqueId) ;
}


// ***********************************************************************

AudioProduceChannel::~AudioProduceChannel()
{
    PTRACE(6, "AudioProduceChannel [producer] deleting audio resampler  " << uniqueId);
    if(audioResampler != nullptr) {
        audioResampler->Close();
        delete audioResampler;
        audioResampler = nullptr;
    }
    PTRACE(6, "AudioProduceChannel [producer] deleting reasample buffer " << uniqueId);
    if(resampleBuffer != nullptr) {
        free(resampleBuffer);
        resampleBuffer = nullptr;
    }

    PTRACE(6, "AudioProduceChannel [producer] deleting audio buffer " << uniqueId);
    if(audioBuffer != nullptr) {
        free(audioBuffer);
        audioBuffer = nullptr;
    }

    PTRACE(1, "AudioProduceChannel [producer] destroyed ");
}


// ***********************************************************************

BOOL AudioProduceChannel::Close()
{
    if(isOpen) {
        isOpen = false;
        H323_java_callback_audio_recorder_stop();
        PTRACE(6, "Audio channel [producer] closed " << uniqueId);
    }
    return true;
}


// ***********************************************************************

BOOL AudioProduceChannel::IsOpen() const
{
    return isOpen;
}


// ***********************************************************************

BOOL AudioProduceChannel::Write(const void *buf, PINDEX len)
{
    PTRACE(6, "Audio channel [producer] Write(): " << len << " bytes - this should not happen");
    lastWriteCount = len;
    writeDelay.Delay(len / 2 / 8);
    return isOpen;
}


BOOL AudioProduceChannel::isMute()
{
    return mute;
}

void AudioProduceChannel::setMute(bool enable)
{
    this->mute = enable;
}

void AudioProduceChannel::bufferSizeChanged(size_t size)
{
    if(audioBufferSize != size) {
        // Re allocate buffer and re-create resmapler for new audio buffer size
        if(audioResampler != nullptr) {
            audioResampler->Close();
            delete audioResampler;
        }
        if(resampleBuffer != nullptr) {
            free(resampleBuffer);
        }

        if(audioBuffer != nullptr) {
            free(audioBuffer);
        }

        audioBufferSize = size;
        audioBuffer = malloc(audioBufferSize);

        int frame_duration = (int)audioBufferSize  * 1000 / (inBitsPerSample / 8) / 8000 ; //16bits

        if(inSampleRate != 8000 || inChannels != 1 ) {
            audioResampler = new AudioResampler(inSampleRate,
                                                8000, frame_duration,
                                                inChannels, 1);
            resampleBufferSize = (8000 * frame_duration * 1) / 1000 * 4; // big buffer
            resampleBuffer = malloc(resampleBufferSize);
        }

        PTRACE(6, "AudioProduceChannel [producer]  buffer size changed = " << audioBufferSize);
    }
}

// ***********************************************************************
BOOL AudioProduceChannel::Read(void *buf, PINDEX len)
{
    if (isOpen && myConnection.IsEstablished()) {
        if(readStarts) {
            H323_java_callback_audio_recorder_start();
            readStarts = false;
            memset(buf, 0, len);
        } else {

            int ret = H323_java_callback_audio_recorder_read(audioBuffer, audioBufferSize);
            if(!mute) {
                if (audioResampler != nullptr) {
                    size_t out_size_in_samples = resampleBufferSize / sizeof(spx_int16_t);
                    size_t in_size_in_samples = ret / sizeof(spx_int16_t);
                    size_t out_size = audioResampler->Resample(audioBuffer, in_size_in_samples,
                                                               resampleBuffer,
                                                               out_size_in_samples);
                    size_t size_in_byte = out_size * sizeof(spx_int16_t);
                    if (len >= size_in_byte) {
                        memcpy(buf, resampleBuffer, size_in_byte);
                    } else {
                        ALOGE("AudioProduceChannel::read(mute:%d) buffer overflow len=%d, size_in_byte=%d", mute, len, size_in_byte);
                        bufferSizeChanged(len);
                        memset(buf, 0, len);
                    }
                } else {
                    memcpy(buf, audioBuffer, ret);
                }
            } else {
                /* mute state */
                memset(buf, 0, len);
            }
#if AUDIO_READ_PACKET_DEBUG /* audio read debug */
            {
                char* ptr = (char*)buf;
                ALOGD("AudioProduceChannel::read(%d, mute:%d) %02x %02x %02x %02x %02x %02x %02x %02x %02x %02x",
                      len, mute, ptr[0], ptr[1], ptr[2], ptr[3], ptr[4], ptr[5], ptr[6], ptr[7], ptr[8], ptr[9]);
            }
#endif
            lastReadCount = len;
            readDelay.Delay(len / 2 / 8);
            return isOpen; // you must return to be able to read more data
        }
    } else {
        memset(buf, 0, len);
        //PTRACE(1, "Audio channel [producer] Read(): Connection not yet established - OK");
    }
    lastReadCount = len;
    readDelay.Delay(len / 2 / 8);
    return isOpen;
}


// ***********************************************************************

