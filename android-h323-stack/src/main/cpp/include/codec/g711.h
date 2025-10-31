//
// Created by pluto on 2025-03-22.
//

#ifndef ANDROID_H323_STACK_G711_H
#define ANDROID_H323_STACK_G711_H


#include <cstddef>

extern "C" {

size_t audio_codec_g711a_encode(const void *in_data, size_t in_size, void **out_data,
                                size_t *out_max_size);
size_t audio_codec_g711a_decode(const void *in_data, size_t in_size, void **out_data,
                                size_t *out_max_size);
size_t audio_codec_g711u_encode(const void *in_data, size_t in_size, void **out_data,
                                size_t *out_max_size);
size_t audio_codec_g711u_decode(const void *in_data, size_t in_size, void **out_data,
                                size_t *out_max_size);
}

#endif //ANDROID_H323_STACK_G711_H
