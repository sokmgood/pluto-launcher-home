//
// Created by PLUTO on 2025-03-10.
//

#ifndef ANDROID_H323_STACK_PLUTOENDPOINT_H
#define ANDROID_H323_STACK_PLUTOENDPOINT_H

#include <h323.h>
#include "AudioProduceChannel.h"
#include "AudioConsumeChannel.h"
#include "VideoInputDevice.h"
#include "VideoOutputDevice.h"

class PlutoEndPoint;

/* main process */
class SimpleH323Process : public PProcess
{
    PCLASSINFO(SimpleH323Process, PProcess)
public:
    SimpleH323Process();
    ~SimpleH323Process();
    virtual void Main();

private:
    std::streambuf* old_cout_buf;
    std::ostream android_log_stream;
};

class PlutoEndPoint: public H323EndPoint
{
PCLASSINFO(PlutoEndPoint, H323EndPoint)

public:

    PlutoEndPoint(PString gkAddr, PString gkId, WORD port, PString userAlias);
    ~PlutoEndPoint() override;

    bool Init(void);
    void SetAudioParam(int samplingRate, int channels, int bitPerSample);

    PBoolean OnIncomingCall(H323Connection & connection,           ///< Connection that was established
                                      const H323SignalPDU & setupPDU,        ///< Received setup PDU
                                      H323SignalPDU & alertingPDU,           ///< Alerting PDU to send
                                      H323Connection::CallEndReason & reason) override; ///< reason for call refusal, if returned false

    PBoolean OnOutgoingCall(H323Connection & conn,
                                const H323SignalPDU & connectPDU)  override;

    void OnConnectionEstablished(H323Connection &connection,
                                         const PString &token) override;
    void OnConnectionCleared(H323Connection &connection,
                                     const PString &token) override;
    PBoolean OpenAudioChannel(H323Connection &connection,
                          bool isEncoding, unsigned bufferSize,
                                  H323AudioCodec &codec) override;
#ifdef H323_VIDEO
    /**Open a channel for use by an video codec.
       The H323VideoCodec class will use this function to open the channel to
       read/write image data.

       The default behaviour calls the equivalent function on the endpoint.
      */
    PBoolean OpenVideoChannel(
            H323Connection & connection,
            PBoolean isEncoding,       ///< Direction of data flow
            H323VideoCodec & codec ///< codec doing the opening
    );
#endif

    /**Call back for remote enpoint has sent user input as a string.

       The default behaviour does nothing.
      */
    void OnUserInputString(
            H323Connection & connection,  ///< Connection for the input
            const PString & value         ///< String value of indication
    ) override;

    //    void CleanUpConnections() override;
    H323Connection::AnswerCallResponse OnAnswerCall(
            H323Connection &connection,
            const PString &caller,
            const H323SignalPDU & signalPDU,
            H323SignalPDU &) override;

    bool OnStartLogicalChannel(H323Connection & connection,
                                       H323Channel & channel) override;


    std::string TryMakeCall(const PString &localId, const PString &remoteId, const PString &remoteAddress, int port);
    void HangUpCall(const PString& callToken);
    void AcceptCall(const PString& callToken);

protected:
    PString mGkAddress;
    PString mGkId;
    WORD    mPort;
    PString mUserAlias;
    /////////// Audio param //////////////////
    int mSamplingRate;
    int mChannels;
    int mBitPerSample;
    /////////////////////////////////////////

    H323ListenerTCP *mListener;
    PString mCallToken;
    H323PluginCodecManager *mCodecManager;

    H323Connection *mOutgoingConnection;
    H323Connection *mIncomingConnection;

    H323Connection *mLogicalConnection;
    H323Channel *mLogicalChannel;

    AudioProduceChannel *mAudioProducer;
    AudioConsumeChannel *mAudioConsumer;

    VideoInputDevice_AndroidPort *mVideoInput;
    VideoOutputDevice_AndroidPort *mVideoOutput;

};

#endif //ANDROID_H323_STACK_PLUTOENDPOINT_H
