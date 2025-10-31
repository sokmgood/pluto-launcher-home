//
// Created by PLUTO 2025-03-10.
//
#include <ptlib.h>
#include "PlutoEndPoint.h"
#include "AudioProduceChannel.h"
#include "AudioConsumeChannel.h"

#include "android_h323_stack.h"
#include "ptlib/syslog.h"
#include "H261-vic/h261vic.h"

#include <iostream>
#include <string>
#include <streambuf>
#include <android/log.h>
#include <mutex> // For thread safety


#define DEFAULT_TRACE_LEVEL 0

class AndroidLogStreamBuf : public std::streambuf {
public:
    AndroidLogStreamBuf(int priority, const char* tag)
            : priority_(priority), tag_(tag) {
        setp(buffer_, buffer_ + buffer_size - 1); // Set put pointer
    }

protected:
    int overflow(int c) override {
        if (c == traits_type::eof()) {
            sync();
            return 0; // Indicate success
        }

        if (pptr() == epptr()) {
            sync();
        }

        if (pptr() < epptr()) {
            *pptr() = static_cast<char>(c);
            pbump(1);
            return 0;
        }

        return traits_type::eof(); // Indicate failure
    }

    int sync() override {
        if (pbase() != pptr()) {
            std::lock_guard<std::mutex> lock(mutex_); // Thread safety

            std::string log_message(pbase(), pptr() - pbase());
            __android_log_print(priority_, tag_, "%s", log_message.c_str());

            setp(buffer_, buffer_ + buffer_size - 1); // Reset put pointer
        }
        return 0; // Indicate success
    }

private:
    int priority_;
    const char* tag_;
    static constexpr size_t buffer_size = 1024;
    char buffer_[buffer_size]{};
    std::mutex mutex_; // For thread safety
};


static SimpleH323Process *h323ProcessInstance = nullptr;

SimpleH323Process::SimpleH323Process()
    : PProcess("Pluto",
               "H323-Android-Port",
               0,
               1,
               PProcess::ReleaseCode,
               1,
               true),
      android_log_stream(new AndroidLogStreamBuf(ANDROID_LOG_INFO, "PTLIB"))
{
    LOGD("Simple H323 Process Created");
    h323ProcessInstance = this;
}

SimpleH323Process::~SimpleH323Process()
{
    LOGD("SimpleH323Process Destroyed");
}

void SimpleH323Process::Main()
{
    android_log_stream  << "SimpleH323Process Started - Stream testing";
#if PTRACING
    PTrace::SetStream(&android_log_stream);
    PTrace::Initialise(DEFAULT_TRACE_LEVEL, nullptr,
                       PTrace::DateAndTime | PTrace::TraceLevel | PTrace::FileAndLine);
#endif
}


void start_h323_process()
{
    if(h323ProcessInstance == nullptr) {
        const char* args = "android-h323";
        h323ProcessInstance = new SimpleH323Process();
        h323ProcessInstance->PreInitialise(1, (char**)&args, nullptr);
        h323ProcessInstance->InternalMain();
    }
}

// ***********************************************************************

PlutoEndPoint::PlutoEndPoint(PString gkAddr, PString gkId, WORD port, PString userAlias)
:   mGkAddress(gkAddr),
    mGkId(gkId),
    mPort(port),
    mUserAlias(userAlias),
    mSamplingRate(8000),
    mChannels(1),
    mBitPerSample(16),
    mListener(nullptr),
    mCallToken(""),
    mCodecManager(new H323PluginCodecManager()),
    mOutgoingConnection(nullptr), /* auto deletion */
    mIncomingConnection(nullptr), /* auto deletion */
    mLogicalConnection(nullptr),
    mLogicalChannel(nullptr),
    mAudioProducer(nullptr), /* auto deletion */
    mAudioConsumer(nullptr), /* auto deletion */
    mVideoInput(nullptr),
    mVideoOutput(nullptr)
{
    localLanguages.AppendString("ko-kr");
    localLanguages.AppendString("en-us");
    PTRACE(1, "-- PlutoEndPoint Created --");
}

// ***********************************************************************

PlutoEndPoint::~PlutoEndPoint()
{
    delete mLogicalConnection;
    delete mListener;
    delete mCodecManager;
    PTRACE(1, "-- PlutoEndPoint Destroyed --");
}

// ***********************************************************************

void PlutoEndPoint::OnConnectionEstablished(H323Connection & connection,
                                         const PString & token)
{
    if(mCallToken == token) {
        PTRACE(1, "Connection established, token is " << mCallToken);
        H323_java_callback_on_connection_established(mCallToken);
#if (CALL_WITH_EKIGA==1)
        H323_java_callback_user_input_string("VOICE_ON");
#endif
    } else {
        PTRACE(1, "must be a false call alert..ignore this !! token is " << token);
    }
}


// ***********************************************************************

void PlutoEndPoint::OnConnectionCleared(H323Connection &connection,
                                     const PString &token)
{
    PTRACE(1, "on Connection cleared, token is " << token);
//    if(mAudioConsumer) {
//        mAudioConsumer->Close();
//    }
//    if(mAudioProducer) {
//        mAudioProducer->Close();
//    }
    if(mOutgoingConnection != nullptr
        && mOutgoingConnection->GetCallToken() == token) {
        mOutgoingConnection = nullptr;
    }
    if(mIncomingConnection != nullptr
        && mIncomingConnection->GetCallToken() == token) {
        mIncomingConnection = nullptr;
    }
//    if(mLogicalConnection != nullptr) {
//        delete mOutgoingConnection;
//        mLogicalConnection = nullptr;
//    }
    H323_java_callback_on_connection_cleared(token);
    // clear call token
    mCallToken = "";
    PTRACE(1, "PlutoEndPoint::OnConnectionCleared: done");
}


// ***********************************************************************

H323Connection::AnswerCallResponse PlutoEndPoint::OnAnswerCall(
        H323Connection & connection,
        const PString & caller,
        const H323SignalPDU &,
        H323SignalPDU &)
{
    PTRACE(1, "Accepting connection from " << caller);
    return H323Connection::AnswerCallAlertWithMedia;
}


// ***********************************************************************

bool PlutoEndPoint::Init()
{
    // Set user name
    if (!mUserAlias.IsEmpty()) {
        SetLocalUserName(mUserAlias);
    }

    // Set stack options explicitly
    DisableFastStart(false);
    DisableH245Tunneling(false);
    DisableH245inSetup(false);

    // Register H261 Codec definitions
    mCodecManager->RegisterStaticCodec("H261-VIC",
                                       Opal_StaticCodec_VIC_H261_GetAPIVersion,
                                       Opal_StaticCodec_VIC_H261_GetCodecs);
    capabilities.AddAllCapabilities(0, 0, "H.261-CIF{sw}");
    capabilities.AddAllCapabilities(0, 0, "H.261-QCIF{sw}");
    H323Capability::CapabilityFrameSize MaxVideoFrame = H323Capability::cifMPI;
    SetVideoFrameSize(MaxVideoFrame);

    // Codecs
    // Default G.711 64K/sec -> sample rate of 8000 per frame (20ms)

    SetCapability(0, 0, new H323_G711Capability(H323_G711Capability::muLaw) );
    SetCapability(0, 1, new H323_G711Capability(H323_G711Capability::ALaw) );
    capabilities.AddAllCapabilities(0, 2, "SpeexIETFNarrow-8k");

    H323Capability *gsmCap = H323Capability::Create("GSM-06.10{sw}");
    if (gsmCap != nullptr)
    {
        SetCapability(0, 3, gsmCap);
        gsmCap->SetTxFramesInPacket(4); // For GSM 06.10, 1 frame ~ 20 milliseconds
    }

    // Set codec managerH323PluginCodecManager::PluginListType pluginList = mCodecManager->GetPluginList();
    SetAudioJitterDelay(20, 120); // no jitter ????

#ifdef H323_AEC
    SetAECEnabled(false);
    PTRACE(1, "H323 AEC Disabled");
#endif
    AddAllUserInputCapabilities(0, 1);

    PTRACE(1, "Creating H323 Listener");
    PIPSocket::Address addr = INADDR_ANY;
    mListener = new H323ListenerTCP(*this, addr,
                                                    mPort);
    PTRACE(1, "Start H323 Listener");
    if (!StartListener(mListener))
    {
        PTRACE(4, "Unable to start H323 Listener at port " << mPort);
        delete mListener;
        return false;
    }

    PTRACE(1, "Local username: " << GetLocalUserName());
    PTRACE(1, "Silence compression is " << (GetSilenceDetectionMode() == H323AudioCodec::NoSilenceDetection ? "Disabled" : "Enabled"));
    PTRACE(1, "FastConnect is " << (IsFastStartDisabled() ? "Disabled" : "Enabled"));
    PTRACE(1, "H245Tunnelling is " << (IsH245TunnelingDisabled() ? "Disabled" : "Enabled"));
    PTRACE(1, "H245QoS is " << (IsH245QoSDisabled() ? "Disabled" : "Enabled"));
    PTRACE(1, "Jitter buffer: " << GetMinAudioJitterDelay() << " - " << GetMaxAudioJitterDelay());

    return true;
}


void PlutoEndPoint::SetAudioParam(int samplingRate, int channels, int bitPerSample)
{
    mSamplingRate = samplingRate;
    mChannels = channels;
    mBitPerSample = bitPerSample;
}

/**Call back for incoming call.
   This function is called from the OnReceivedSignalSetup() function
   before it sends the Alerting PDU. It gives an opportunity for an
   application to alter the reply before transmission to the other
   endpoint.

   If FALSE is returned the connection is aborted and a Release Complete
   PDU is sent.

   The default behaviour simply returns TRUE.
 */
PBoolean PlutoEndPoint::OnIncomingCall(H323Connection & conn,           ///< Connection that was established
                            const H323SignalPDU & setupPDU,        ///< Received setup PDU
                            H323SignalPDU & alertingPDU,           ///< Alerting PDU to send
                            H323Connection::CallEndReason & reason) ///< reason for call refusal, if returned false
{
    mCallToken = conn.GetCallToken();
    mIncomingConnection = new H323Connection(conn);
    PTRACE(1, "incoming call detected " << mCallToken);
    H323_java_callback_on_incoming_call(mCallToken);
    return true;
}
/**Called when an outgoing call connects
   If FALSE is returned the connection is aborted and a Release Complete
   PDU is sent.

   The default behaviour simply returns TRUE.
  */
PBoolean PlutoEndPoint::OnOutgoingCall(H323Connection & conn,
                            const H323SignalPDU & connectPDU)
{
    mCallToken = conn.GetCallToken();
    PTRACE(1, "outgoing call detected " << mCallToken);
    return true;
}
// ***********************************************************************

bool PlutoEndPoint::OpenAudioChannel(H323Connection &connection,
                                     bool isEncoding,
                                  unsigned bufferSize,
                                  H323AudioCodec &codec)
{
    PString token = connection.GetCallToken();
    if(token == mCallToken) {
        bool result;
        codec.SetSilenceDetectionMode(H323AudioCodec::NoSilenceDetection);
        if (isEncoding) {    // send audio direction
            mAudioProducer = new AudioProduceChannel(connection,
                                                          mSamplingRate,
                                                          mChannels,
                                                          mBitPerSample);
            result = codec.AttachChannel(mAudioProducer, true);
#if (CALL_WITH_EKIGA==0)
            mAudioProducer->setMute(true);
#endif

        } else {    // receive audio direction
            RTP_Session *session = connection.GetSession(codec.GetRTPSessionID());
            if(session != nullptr) {
                session->SetJitterBufferSize(0, 0);
            }
            mAudioConsumer = new AudioConsumeChannel(connection,
                                                          mSamplingRate,
                                                          mChannels,
                                                          mBitPerSample);
            result = codec.AttachChannel(mAudioConsumer, true);
#if (CALL_WITH_EKIGA==0)
            mAudioConsumer->setMute(true);
#endif
        }
        PTRACE(1, "open audio channel request [" << codec.GetMediaFormat() << " / "  << (isEncoding ? "encoding" : "decoding"));
        return result;
    } else {
        PTRACE(1, "must be a false call alert..ignore this !! token is " << token);
    }
    return false;
}

#ifdef H323_VIDEO
PBoolean PlutoEndPoint::OpenVideoChannel(H323Connection & connection, PBoolean isEncoding, H323VideoCodec & codec)
{


    PVideoDevice * device;
    if(isEncoding) {
        device = mVideoInput = new VideoInputDevice_AndroidPort();
    } else {
        device = mVideoOutput = new VideoOutputDevice_AndroidPort();
    }
    // codec needs a list of possible formats, otherwise the frame size isn't negotiated properly
    if (isEncoding) {
#if PTLIB_VER >= 2110
        PVideoInputDevice::Capabilities videoCaps;
      if (((PVideoInputDevice *)device)->GetDeviceCapabilities(deviceName, deviceDriver, &videoCaps)) {
          codec.SetSupportedFormats(videoCaps.framesizes);
      } else
#endif // PTLIB_VER
        {
            // set fixed list of resolutions for PTLib < 2.11 and for drivers that don't provide a a list
            PVideoInputDevice::Capabilities caps;
            PVideoFrameInfo cap;
            cap.SetColourFormat(DEFAULT_COLOR_FORMAT);
            cap.SetFrameRate(30);
            // sizes must be from largest to smallest
            cap.SetFrameSize(1920, 1080);
            caps.framesizes.push_back(cap);
            cap.SetFrameSize(640, 480);
            caps.framesizes.push_back(cap);
            cap.SetFrameSize(176, 144);
            caps.framesizes.push_back(cap);
            cap.SetFrameSize(352, 288);
            caps.framesizes.push_back(cap);
            cap.SetFrameSize(176, 144);
            caps.framesizes.push_back(cap);
            codec.SetSupportedFormats(caps.framesizes);
        }
    }

    if (!device->SetFrameSize(codec.GetWidth(), codec.GetHeight()) ||
        !device->SetFrameRate(codec.GetFrameRate()) ||
        !device->SetColourFormatConverter(DEFAULT_COLOR_FORMAT)) {
        PTRACE(1, "Failed to configure the video device \"" << device->GetDeviceName() << '"');
        return FALSE;
    }

    if (!device->Open(device->GetDeviceName(), TRUE)) {
        PTRACE(1, "Failed to open the video device \"" << device->GetDeviceName() << '"');
        return FALSE;
    }

    auto * channel = new PVideoChannel;

    if (isEncoding) {
        channel->AttachVideoReader((PVideoInputDevice *) device);
        PTRACE(1, "attaching video input device");
    }
    else {
        channel->AttachVideoPlayer((PVideoOutputDevice *) device);
        PTRACE(1, "attaching video output device");
    }

    return codec.AttachChannel(channel,TRUE);
}
#endif

void PlutoEndPoint::OnUserInputString(H323Connection & connection, const PString & value)
{
    PTRACE(1, "user input string: " << value);
    if(value == "VOICE_ON" || value == "OPENDOOR") { // customized "answer" command
        if(value == "VOICE_ON") {
            if(mAudioProducer) {
                mAudioProducer->setMute(false);
            }
            if(mAudioConsumer) {
                mAudioConsumer->setMute(false);
            }
        }
        H323_java_callback_user_input_string(value);
    }
}


bool PlutoEndPoint::OnStartLogicalChannel(H323Connection & connection,
                                       H323Channel & channel)
{
    const PString& token = connection.GetCallToken();
    if(token == mCallToken) {
        PString dir;
        switch (channel.GetDirection()) {
            case H323Channel::IsTransmitter :
                dir = "sending";
                break;
            case H323Channel::IsReceiver :
                dir = "receiving";
                break;
            default :
                break;
        }

        mLogicalConnection = new H323Connection(connection);
        H323_java_callback_on_logical_channel_started();
        PTRACE(1, "Started logical channel ["<< dir << "]");
        return true;
    } else {
        PTRACE(1, "must be a false call alert..ignore this !! token is " << token);
    }
    return false;
}


std::string PlutoEndPoint::TryMakeCall(const PString &localId,
                             const PString &remoteId,
                             const PString &remoteAddress,
                             int port)
{
    mCallToken = PString();
    //TODO: don't know what to do yet!!!!
    PString remoteParty(/*"h323:" + remoteId + "@" +*/ remoteAddress + ":" + PString(port));
    PTRACE(1, "Trying to make a call to "<< remoteParty);
    PStringList addresses;
    ResolveCallParty(remoteParty, addresses);

    PStringList Addresses;
    if (!ResolveCallParty(remoteParty, Addresses)) {
        return NULL;
    }
    mOutgoingConnection = MakeCall(remoteParty,
                                   nullptr,
                                   mCallToken, // this won't do anything.
                                   nullptr,
                                   false);
    if(mOutgoingConnection != nullptr)
        return mOutgoingConnection->GetCallToken();
    return "failed";
}

void PlutoEndPoint::HangUpCall(const PString& callToken)
{
    if(mOutgoingConnection != nullptr
        && mOutgoingConnection->GetCallToken() == callToken) {
        PTRACE(1, "hangup  outgoing call: ");
        // 연결되지 않은 콜을 취소하면 Thread가 Terminate되지 않는 경우가 발생하며 App이 죽음.
        PSyncPoint sync;
        mOutgoingConnection->ClearCallSynchronous(&sync, H323Connection::EndedByCallerAbort);
        // auto destroyed by h323 layer
    }

    if(mIncomingConnection != nullptr
       && mIncomingConnection->GetCallToken() == callToken) {
        PTRACE(1, "hangup incoming call");
        mIncomingConnection->ClearCall();
        // auto destroyed by h323 layer
    }

//    if(mLogicalConnection != nullptr
//       && mLogicalConnection->GetCallToken() == callToken) {
//        PTRACE(1, "Clearing logical channel");
//        //mLogicalConnection->ClearCall();
//    }
}

void PlutoEndPoint::AcceptCall(const PString& callToken)
{
    if(mIncomingConnection != nullptr
        && mIncomingConnection->GetCallToken() == callToken) {
        PTRACE(1, "[answer call] accept incoming call");
        mIncomingConnection->AnsweringCall(H323Connection::AnswerCallNow);
        //mIncomingConnection->SendUserInput("PlutoEndPoint::AnswerCallNow");
    } else {
        PTRACE(1, "[answer call] wrong connection or wrong token" << callToken);
    }
}

