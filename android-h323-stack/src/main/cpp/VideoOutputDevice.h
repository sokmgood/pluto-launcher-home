//
// Created by pluto on 2025-03-10.
//

#ifndef ANDROID_H323_STACK_VIDEOOUTPUTDEVICE_H
#define ANDROID_H323_STACK_VIDEOOUTPUTDEVICE_H

#include <ptlib.h>
#include <h323.h>
#include <ptclib/pwavfile.h>
#include <ptclib/delaychan.h>
#include "AudioResampler.h"


/**This class defines a NULL video output device.
   This will do precisely nothing with the output.
 */
class VideoOutputDevice_AndroidPort : public PVideoOutputDevice
{
    PCLASSINFO(VideoOutputDevice_AndroidPort, PVideoOutputDevice);

public:
    /** Create a new video output device.
     */
    VideoOutputDevice_AndroidPort();

    /**Get a list of all of the drivers available.
      */
    static PStringArray GetOutputDeviceNames();

    PStringArray GetDeviceNames() const override;

    /**Open the device given the device name.
      */
    PBoolean Open(
            const PString & deviceName,   /// Device name to open
            PBoolean startImmediate    /// Immediately start device
    ) override;

    /**Start the video device I/O.
      */
    PBoolean Start() override;

    /**Stop the video device I/O capture.
      */
    PBoolean Stop() override;

    /**Close the device.
      */
    PBoolean Close() override;

    /**Determine if the device is currently open.
      */
    PBoolean IsOpen() override;

    /**Get the maximum frame size in bytes.

       Note a particular device may be able to provide variable length
       frames (eg motion JPEG) so will be the maximum size of all frames.
      */
    PINDEX GetMaxFrameBytes() override;

    /**Set a section of the output frame buffer.
      */
    PBoolean SetFrameData(
            unsigned x,
            unsigned y,
            unsigned width,
            unsigned height,
            const BYTE * data,
            PBoolean endFrame
    ) override;

    /**Indicate frame may be displayed.
      */
    virtual PBoolean EndFrame();

    /**Decide whether to disable Decode
      */
    PBoolean DisableDecode() override;

private:
    PBoolean isOpened;
    int frameWidth;
    int frameHeight;
    int frameBytes;

};


#endif //ANDROID_H323_STACK_VIDEOOUTPUTDEVICE_H
