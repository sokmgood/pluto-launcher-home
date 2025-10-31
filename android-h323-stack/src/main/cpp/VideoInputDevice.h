//
// Created by pluto on 2025-03-10.
//

#ifndef ANDROID_H323_STACK_VIDEOINPUTDEVICE_H
#define ANDROID_H323_STACK_VIDEOINPUTDEVICE_H

#include <ptlib.h>
#include <h323.h>
#include <ptclib/pwavfile.h>
#include <ptclib/delaychan.h>
#include "AudioResampler.h"

class VideoInputDevice_AndroidPort : public PVideoInputDevice
{
    PCLASSINFO(VideoInputDevice_AndroidPort, PVideoInputDevice);

public:
    /** Create a new (fake) video input device.
     */
    VideoInputDevice_AndroidPort();

    ~VideoInputDevice_AndroidPort();

    /**Open the device given the device name.
      */
    PBoolean Open(
            const PString & deviceName,   /// Device name to open
            PBoolean startImmediate = PTrue    /// Immediately start device
    ) override;

    /**Determine of the device is currently open.
      */
    PBoolean IsOpen() override ;

    /**Close the device.
      */
    PBoolean Close() override;

    /**Start the video device I/O.
      */
    PBoolean Start() override;

    /**Stop the video device I/O capture.
      */
    PBoolean Stop() override;

    /**Determine if the video device I/O capture is in progress.
      */
    PBoolean IsCapturing() override;

    /**Get a list of all of the drivers available.
      */
    static PStringArray GetInputDeviceNames();

    PStringArray GetDeviceNames() const override
    { return GetInputDeviceNames(); }

    /**Retrieve a list of Device Capabilities
      */
    static bool GetDeviceCapabilities(
            const PString & /*deviceName*/, ///< Name of device
            Capabilities * /*caps*/         ///< List of supported capabilities
    ) { return false; }

    /**Get the maximum frame size in bytes.

       Note a particular device may be able to provide variable length
       frames (eg motion JPEG) so will be the maximum size of all frames.
      */
    PINDEX GetMaxFrameBytes() override;

    /**Grab a frame.

       There will be a delay in returning, as specified by frame rate.
      */
    PBoolean GetFrameData(
            BYTE * buffer,                 /// Buffer to receive frame
            PINDEX * bytesReturned         /// Optional bytes returned.
    ) override;

    /**Grab a frame.

       Do not delay according to the current frame rate.
      */
    PBoolean GetFrameDataNoDelay(
            BYTE * buffer,                 /// Buffer to receive frame
            PINDEX * bytesReturned         /// Optional bytes returned.
    ) override;

    /**Set the video format to be used.

       Default behaviour sets the value of the videoFormat variable and then
       returns the IsOpen() status.
    */
    PBoolean SetVideoFormat(
            VideoFormat videoFormat   /// New video format
    ) override;

    /**Get the number of video channels available on the device.

       Default behaviour returns 1.
    */
    int GetNumChannels() override ;

    /**Set the video channel to be used on the device.

       Default behaviour sets the value of the channelNumber variable and then
       returns the IsOpen() status.
    */
    PBoolean SetChannel(
            int channelNumber  /// New channel number for device.
    ) override;

    /**Set the colour format to be used.

       Default behaviour sets the value of the colourFormat variable and then
       returns the IsOpen() status.
    */
    PBoolean SetColourFormat(
            const PString & colourFormat   // New colour format for device.
    ) override;


    unsigned GetFrameRate() const override;

    /**Set the video frame rate to be used on the device.

       Default behaviour sets the value of the frameRate variable and then
       return the IsOpen() status.
    */
    PBoolean SetFrameRate(
            unsigned rate  /// Frames per second
    ) override;

    /**Get the minimum & maximum size of a frame on the device.

       Default behaviour returns the value 1 to UINT_MAX for both and returns
       PFalse.
    */
    PBoolean GetFrameSizeLimits(
            unsigned & minWidth,   /// Variable to receive minimum width
            unsigned & minHeight,  /// Variable to receive minimum height
            unsigned & maxWidth,   /// Variable to receive maximum width
            unsigned & maxHeight   /// Variable to receive maximum height
    ) override ;

    /**Set the frame size to be used.

       Default behaviour sets the frameWidth and frameHeight variables and
       returns the IsOpen() status.
    */
    PBoolean SetFrameSize(
            unsigned width,   /// New width of frame
            unsigned height   /// New height of frame
    ) override;

    static void ClearMapping() { return ; }


protected:
    enum {
        eRGB32,
        eRGB24,
        eYUV420P,
        eYUV422
    } m_internalColourFormat;

    unsigned       m_grabCount;
    PINDEX         m_videoFrameSize;
    PINDEX         m_scanLineWidth;
    PAdaptiveDelay m_Pacing;


    unsigned   cameraWidth;
    unsigned   cameraHeight;
    void*      cameraBuffer;

    PString textLine[PVideoFont::MAX_L_HEIGHT];
};


#endif //ANDROID_H323_STACK_VIDEOINPUTDEVICE_H
