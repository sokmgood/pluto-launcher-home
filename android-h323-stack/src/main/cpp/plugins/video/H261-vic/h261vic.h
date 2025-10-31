//
// Created by PLUTO on 2025-04-06.
//

#ifndef ANDROID_H323_STACK_H261VIC_H
#define ANDROID_H323_STACK_H261VIC_H

#include "codec/opalplugin.h"


extern "C" {
    unsigned Opal_StaticCodec_VIC_H261_GetAPIVersion();
    struct PluginCodec_Definition *Opal_StaticCodec_VIC_H261_GetCodecs(unsigned int *count, unsigned int version);
};

#endif //ANDROID_H323_STACK_H261VIC_H
