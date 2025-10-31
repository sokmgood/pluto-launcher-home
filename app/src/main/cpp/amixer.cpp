//
// Created by PLUTO on 11/23/2024.
//
#include <sound/asound.h>
#include <tinyalsa/asoundlib.h>
#include <csignal>
#include <cstdlib>
#include <cstdint>
#include <cstring>
#include <android/Log.h>

#include "common.h"
#include <jni.h>

#define SND_CARD_ID     0
#define ALC_CAPTURE_TARGET_VOLUME           2
#define ALC_CAPTURE_MAX_PGA                 3
#define ALC_CAPTURE_MIN_PGA                 4
#define ALC_CAPTURE_FUNCTION                5
#define ALC_CAPTURE_NG_THRESHOLD            10
#define MONO_MUX                            34
#define CAPTURE_MUTE                        15
#define LEFT_CHANNEL_CAPTURE_VOLUME         16
#define RIGHT_CHANNEL_CAPTURE_VOLUME        17
#define OUTPUT_1_PLAYBACK_VOLUME            23
#define OUTPUT_2_PLAYBACK_VOLUME            24

static int mixer_get_value(struct mixer *mixer, int id)
{
    struct mixer_ctl *ctl;
    size_t i, num_ctl_values;

    ctl = mixer_get_ctl(mixer, id);
    if (!ctl) {
        LOGE("Invalid mixer control\n");
        return 0;
    }
    num_ctl_values = mixer_ctl_get_num_values(ctl);
    if(num_ctl_values > 0) {
        return mixer_ctl_get_value(ctl, 0);
    }

    return 0;
}

static int mixer_get_value_by_index(struct mixer *mixer, int id, int index)
{
    struct mixer_ctl *ctl;
    size_t i, num_ctl_values;

    ctl = mixer_get_ctl(mixer, id);
    if (!ctl) {
        LOGE("Invalid mixer control\n");
        return 0;
    }
    num_ctl_values = mixer_ctl_get_num_values(ctl);
    if(num_ctl_values > index) {
        return mixer_ctl_get_value(ctl, index);
    }

    return 0;
}

static bool mixer_set_value(struct mixer *mixer, int id, int value)
{
    struct mixer_ctl *ctl;
    size_t i, num_ctl_values;

    ctl = mixer_get_ctl(mixer, id);
    if (!ctl) {
        LOGE("Invalid mixer control\n");
        return false;
    }
    num_ctl_values = mixer_ctl_get_num_values(ctl);

    for (i = 0; i < num_ctl_values; i++) {
        if (mixer_ctl_set_value(ctl, i, value)) { // set to max
            LOGE("Error: invalid value - id:%d\n", id);
            return false;
        }
    }

    return true;
}

static bool mixer_set_2_values(struct mixer *mixer, int id, int value1, int value2)
{
    struct mixer_ctl *ctl;
    size_t i, num_ctl_values;

    ctl = mixer_get_ctl(mixer, id);
    if (!ctl) {
        LOGE("Invalid mixer control\n");
        return false;
    }
    num_ctl_values = mixer_ctl_get_num_values(ctl);

    for (i = 0; i < num_ctl_values; i++) {
        int val = (i==0) ? value1 : value2;
        if (mixer_ctl_set_value(ctl, i, val)) { // set to max
            LOGE("Error: invalid value - id:%d\n", id);
            return false;
        }
    }

    return true;
}

static bool mixer_set_value_by_index(struct mixer *mixer, int id, int index, int value)
{
    struct mixer_ctl *ctl;
    size_t i, num_ctl_values;

    ctl = mixer_get_ctl(mixer, id);
    if (!ctl) {
        LOGE("Invalid mixer control\n");
        return false;
    }
    num_ctl_values = mixer_ctl_get_num_values(ctl);
    if(num_ctl_values > index) {
        if (mixer_ctl_set_value(ctl, index, value)) {
            LOGE("Error: invalid value - id:%d\n", id);
            return false;
        }
    } else {
        LOGE("Error: invalid number of values");
        return false;
    }

    return true;
}

static void audio_dev_set_default_mixer_volume()
{
    struct mixer *mixer;
    mixer = mixer_open(SND_CARD_ID);
    if (!mixer) {
        LOGE("Failed to open mixer\n");
        return;
    }
    mixer_set_value(mixer, ALC_CAPTURE_MAX_PGA, 6); /* 0 ~ 6 */
    mixer_set_value(mixer, ALC_CAPTURE_MIN_PGA, 2); /* 0 ~ 6 */
    mixer_set_value(mixer, ALC_CAPTURE_FUNCTION, 1);
    mixer_set_value(mixer, LEFT_CHANNEL_CAPTURE_VOLUME, 8); /* 0 ~ 6 */
    mixer_set_value(mixer, RIGHT_CHANNEL_CAPTURE_VOLUME, 8); /* 0 ~ 6 */
    mixer_set_value(mixer, ALC_CAPTURE_NG_THRESHOLD, 12);
    mixer_set_value(mixer, MONO_MUX, 1); //MONO:LEFT
    mixer_close(mixer);
}

static void audio_dev_set_h323_mixer_volume()
{
    struct mixer *mixer;
    mixer = mixer_open(SND_CARD_ID);
    if (!mixer) {
        LOGE("Failed to open mixer\n");
        return;
    }
    mixer_set_value(mixer, ALC_CAPTURE_MAX_PGA, 3); /* 0 ~ 6 */
    mixer_set_value(mixer, ALC_CAPTURE_MIN_PGA, 2); /* 0 ~ 6 */
    mixer_set_value(mixer, ALC_CAPTURE_FUNCTION, 1);
    mixer_set_value(mixer, LEFT_CHANNEL_CAPTURE_VOLUME, 7); /* 0 ~ 6 */
    mixer_set_value(mixer, RIGHT_CHANNEL_CAPTURE_VOLUME, 7); /* 0 ~ 6 */
    mixer_set_value(mixer, ALC_CAPTURE_NG_THRESHOLD, 12);
    mixer_set_value(mixer, OUTPUT_1_PLAYBACK_VOLUME, 18); //MONO:LEFT
    mixer_set_value(mixer, OUTPUT_2_PLAYBACK_VOLUME, 18); //MONO:LEFT
    mixer_set_value(mixer, MONO_MUX, 1); //MONO:LEFT
    mixer_close(mixer);
}


static void audio_dev_set_mic_mute(bool mute)
{
    struct mixer *mixer;
    mixer = mixer_open(SND_CARD_ID);
    if (!mixer) {
        LOGE("Failed to open mixer\n");
        return;
    }
    mixer_set_value(mixer, CAPTURE_MUTE, mute ? 1:0);
    mixer_close(mixer);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_AudioService_setAudioDefaultMixerVolume(JNIEnv *env, jclass clazz) {
    audio_dev_set_default_mixer_volume();
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_AudioService_setMicMute(JNIEnv *env, jclass clazz, jboolean mute) {
    audio_dev_set_mic_mute(mute);
}
extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_AudioService_setAudioH323MixerVolume(JNIEnv *env, jclass clazz) {
    audio_dev_set_h323_mixer_volume();
}