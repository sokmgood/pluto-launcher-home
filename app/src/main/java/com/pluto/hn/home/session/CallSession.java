/*
 * Copyright (c) 2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */


package com.pluto.hn.home.session;

import android.app.Activity;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.CallHistoryHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.model.CallStatus;
import com.pluto.hn.home.service.CallStackService;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public abstract class CallSession implements ICallSession {

    protected static final String TAG = CallSession.class.getSimpleName();
    private static final int WHAT_RINGING_EXPIRED = 3000;

    public static final int INVALID_SUB_ID = -1;
    public static final int DIALING_TIMEOUT = 30000;
    public static final int RINGING_TIMEOUT = 30000;
    public static final String ADDRESS_DELIMITER = "&";

    public static String parsePeerNumber(Context context, final String peerNumber) {

        String temp = peerNumber;
        if(peerNumber.length() > 4 ) {
            try {
                if(peerNumber.startsWith("sip:")) {
                    temp = temp.substring(4);
                }

                if(peerNumber.contains("@")) {
                    temp = temp.substring(0, temp.indexOf("@"));
                }

                if(temp.contains("&")) {
                    int building = Integer.parseInt(temp.substring(0, temp.indexOf(ADDRESS_DELIMITER)));
                    int unit = Integer.parseInt(temp.substring(temp.indexOf(ADDRESS_DELIMITER) + 1));
                    Log.d(TAG, "building = " + building + ", unit = " + unit);
                    temp = building + context.getString(R.string.dong) + unit + context.getString(R.string.ho);
                }
            }
            catch(Exception e) {
                e.printStackTrace();
            }

        }

        return temp;
    }


    public static String parseBuildingFromSipUri(Context context, final String sipUri) {

        String temp = sipUri;
        if(sipUri.length() > 4 ) {
            try {
                if(sipUri.startsWith("sip:")) {
                    temp = temp.substring(4);
                }

                if(sipUri.contains("@")) {
                    temp = temp.substring(0, temp.indexOf("@"));
                }

                if(temp.contains("-")) {
                    // check if this is the number
                    int building = Integer.parseInt(temp.substring(0, temp.indexOf("&")));
                    return String.valueOf(building);
                }
            }
            catch(Exception e) {
                e.printStackTrace();
            }

        }

        return temp;
    }

    public static String parseUnitFromSipUri(Context context, final String sipUri) {

        String temp = sipUri;
        if(sipUri.length() > 4 ) {
            try {
                if(sipUri.startsWith("sip:")) {
                    temp = temp.substring(4);
                }

                if(sipUri.contains("@")) {
                    temp = temp.substring(0, temp.indexOf("@"));
                }

                if(temp.contains(ADDRESS_DELIMITER)) {
                    // check if this is the number
                    int unit = Integer.parseInt(temp.substring(temp.indexOf(ADDRESS_DELIMITER) + 1));
                    return String.valueOf(unit);
                }
            }
            catch(Exception e) {
                e.printStackTrace();
            }

        }

        return temp;
    }


    protected Activity mActivity;
    protected String mCallType; // "door", "pstn", "voip"
    protected long mSessionId;

    protected boolean mIsIncoming;
    protected String mPeerDisplayName;
    protected String mPeerNumber;
    protected String mPeerDevice;
    protected Date mStartedTime;
    protected Date mConnectedTime;
    protected Date mEndTime;
    protected boolean mIsMissed;
    protected boolean mIsRejected;
    protected boolean mIsPaused;
    protected int mBellVolume;
    protected int mCallVolume;
    protected CallStatus mStatus;
    protected long mHistoryId;
    protected String mRecordingPath;
    private final Object mSyncLock = new Object();

    private final List<OnCallStatusChangedEvent> mRegisteredStatusChangedListeners = new ArrayList<>();
    private final List<OnDestroyedEvent> mRegisteredDestroyedEventListeners = new ArrayList<>();
    protected List<OnAboutToHangupEvent> mRegisteredAboutToHangupListeners = new ArrayList<>();
    protected int mCallHistoryStage;
    protected Handler mCallExpireTimer = new Handler(Looper.getMainLooper());
    protected boolean mAudioMicMute;
    protected int mSubPhoneSubId;
    protected boolean mFrontCamera;
    protected int mInCallTimeout = 180000;
    protected Handler mHangupHandler = new Handler(Looper.getMainLooper());

    private final Runnable HangupTimerTask = new Runnable() {
        @Override
        public void run() {
            if (mStatus != CallStatus.TERMINATING) {
                Log.d(TAG, "[CallSession] terminate the call by timer");
                hangupCall();
            }
        }
    };



    private CallSession hInstance;

    public interface OnAboutToHangupEvent {
        void onAboutToHangup(CallSession session, String phrase);
    }

    public interface OnCallStatusChangedEvent {
        void onStatusChanged(CallSession session, CallStatus status);
    }

    public interface OnDestroyedEvent {
        void onDestroyed(CallSession session);
    }

    protected CallSession(Activity activity, String callType, String peerDevice, String peerNumber, boolean incoming, boolean isSubDevice) {

        this.hInstance = this;
        this.mActivity = activity;
        this.mPeerDevice = peerDevice;
        this.mPeerNumber = peerNumber;
        this.mIsIncoming = incoming;
        this.mCallType = callType;
        this.mStartedTime = Calendar.getInstance().getTime();
        this.mIsMissed = incoming; // if this is incoming, must be true
        this.mIsPaused = false;
        this.mBellVolume = 5;
        this.mCallVolume = 5;
        this.mAudioMicMute = false;
        this.mSubPhoneSubId = INVALID_SUB_ID;
        this.mFrontCamera = true;
        this.mRecordingPath = "";

        Random generator = new Random();
        this.mSessionId = generator.nextInt();

        if(incoming) {
            this.mStatus = CallStatus.INCOMING;
            scheduleHangupTimer(RINGING_TIMEOUT);
        }
        else {
            this.mStatus = CallStatus.DIALING;
            if(mCallType.equals("voip"))
                scheduleHangupTimer(DIALING_TIMEOUT);
            else
                scheduleHangupTimer(RINGING_TIMEOUT);
        }

        getSavedBellVolume();
        getSavedCallVolume();
        saveHistory();
    }

    @Override
    public String toString() {
        String information;
        information = "CallSession: -----------------------\n";
        information += " CallType: " + this.mCallType + "\n";
        information += " Session ID: " + this.mSessionId + "\n";
        information += " Peer Device Name: " + this.mPeerDevice.toString() + "\n";
        information += " Peer Number: " + this.mPeerNumber + "\n";
        information += " Is Incoming: " + this.mIsIncoming + "\n";
        information += " Call STATUS: " + this.mStatus.toString() + "\n";
        information += " Started Time: " + this.mStartedTime.toString() + "\n";
        if(this.mConnectedTime != null) {
            information += " Connected Time: " + this.mConnectedTime.toString() + "\n";
        }
        information += " Is Paused: " + this.mIsPaused + "\n";

        return information;
    }

    /**
     * change paused status
     * if the status changes return true, otherwise returning false.
     * @param paused paused status
     * @return if the status changes return true, otherwise returning false.
     */
    public boolean setPaused(boolean paused) {
        if(mIsPaused != paused) {
            if (mStatus != CallStatus.TERMINATING) {
                this.mIsPaused = paused;
                return true;
            }
        }

        return false;
    }

    /**
     * Start the auto hangup timer
     * @param delay milli second
     */
    public void scheduleHangupTimer(int delay) {
        mCallExpireTimer.removeCallbacks(HangupTimerTask);
        mCallExpireTimer.postDelayed(HangupTimerTask, delay); // 3 minutes
    }

    /**
     * Setting peer's display name
     * @param name display name
     */
    public void setPeerDisplayName(String name) {
        mPeerDisplayName = name;
    }

    /**
     * Getting peer's display name
     * @return display name
     */
    public String getPeerDisplayName() {
        return mPeerDisplayName;
    }
    public void setInCallTimeout(int timeout) {
        mInCallTimeout = timeout;
    }

    public void cancelHangupTimer() {
        mCallExpireTimer.removeCallbacks(HangupTimerTask);
    }

    public void setCallStatus(CallStatus status) {
        this.mStatus = status;
        switch(status) {
            case RINGING: // Incoming call
                scheduleHangupTimer(RINGING_TIMEOUT);
                break;
            case CONNECTED:
                mIsMissed = false;
                mConnectedTime = Calendar.getInstance().getTime();
                if(mInCallTimeout > 0) {
                    scheduleHangupTimer(mInCallTimeout);
                }
                saveHistory();
                break;
            case TERMINATING:
                cancelHangupTimer();
                if(!mIsPaused) {
                    CallStackService.stopRinging();
                }
                mEndTime = Calendar.getInstance().getTime();
                saveHistory();
                sendCallLog();
                break;
        }
        try {
            for (OnCallStatusChangedEvent listener : mRegisteredStatusChangedListeners) {
                Log.e(TAG, "Call Session's status has been changed -> " + mStatus);
                listener.onStatusChanged(this, mStatus);
            }
        }
        catch(Exception e) {
            //sometimes "ConcurrentModificationException"
            e.printStackTrace();
        }
    }

    public void addDestroyEventListener(OnDestroyedEvent listener) {
        synchronized (mSyncLock) {
            mRegisteredDestroyedEventListeners.add(listener);
        }
    }

    public void removeDestroyEventListener(OnDestroyedEvent listener) {
        synchronized (mSyncLock) {
            mRegisteredDestroyedEventListeners.remove(listener);
        }
    }

    public void addCallStatusChangedEvent(OnCallStatusChangedEvent listener) {
        synchronized (mSyncLock) {
            mRegisteredStatusChangedListeners.add(listener);
        }
    }

    public void removeCallStatusChangedEvent(OnCallStatusChangedEvent listener) {
        synchronized (mSyncLock) {
            mRegisteredStatusChangedListeners.remove(listener);
        }
    }

    public void addOnAboutToHangupListener(OnAboutToHangupEvent listener) {
        synchronized (mSyncLock) {
            mRegisteredAboutToHangupListeners.add(listener);
        }
    }

    public void removeOnAboutToHangupListener(OnAboutToHangupEvent listener) {
        synchronized (mSyncLock) {
            mRegisteredAboutToHangupListeners.remove(listener);
        }
    }

    public long getSessionId() {
        return mSessionId;
    }

    public Date getStartedTime() {
        return mStartedTime;
    }

    public Date getCallConnectedTime() {
        return mConnectedTime;
    }

    public Date getCallEndTime() {
        return mEndTime;
    }

    public long getDuration() {
        if(mConnectedTime != null && mEndTime != null) {
            return (mEndTime.getTime() - mConnectedTime.getTime());
        }
        return 0;
    }

    public long getInCallDuration() {
        if(mConnectedTime != null) {
            Date current = Calendar.getInstance().getTime();
            return (current.getTime() - mConnectedTime.getTime());
        }
        return 0;
    }

    public boolean isIncoming() {
        return mIsIncoming;
    }

    public boolean isMissed() {
        return mIsMissed;
    }

    public String getPeerDevice() {
        return this.mPeerDevice;
    }

    public String getPeerNumber() {
        return this.mPeerNumber;
    }

    public CallStatus getCallStatus() {
        return this.mStatus;
    }

    public int getSavedBellVolume() {
         mBellVolume = (int) SettingsHelper.get(SettingsHelper.ADMIN__RING_VOLUME, 5);
        return mBellVolume;
    }

    public void saveCallVolume() {
        SettingsHelper.set(SettingsHelper.ADMIN__CALL_VOLUME, mCallVolume);
    }

    public int getSavedCallVolume() {
        mCallVolume = (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_VOLUME, 5);
        return mCallVolume;
    }

    /**
     *
     */
    public void setMicMute(boolean enable) {
        if(mAudioMicMute != enable) {
            // TODO: Implement Device Manager
            //DeviceManager.setMicrophoneMuteForDoor(enable);
            mAudioMicMute = enable;
        }
    }

    public boolean isMicMute() {
        return mAudioMicMute;
    }

    /**
     *
     */
    protected void saveHistory() {
        // no call history saving.
    }

    // #jy00000168 CallLog를 단지서버에 송신하도록 수정.
    protected void sendCallLog() {
//        if(XcpEngine.canCommunicate()) {
//            String startedTime = PtDateTime.dateToString(mStartedTime, "yyyyMMddhhmmss");
//            String endTime = PtDateTime.dateToString(mEndTime, "yyyyMMddhhmmss");
//            String connectedTime = mConnectedTime==null ? "00000000000000" : PtDateTime.dateToString(mConnectedTime, "yyyyMMddhhmmss");
//            QrIpMessage.sendCallLogEvent(mIsIncoming,
//                    mPeerDevice,
//                    parsePeerNumber(),
//                    startedTime,
//                    connectedTime,
//                    endTime,
//                    mCallVolume,
//                    (int)getDuration());
//
//        }
    }

    protected void setSubPhoneSubId(int id) {
        this.mSubPhoneSubId = id;
    }

    public int getSubPhoneSubId() {
        return this.mSubPhoneSubId;
    }

    public void doorOpen() {
        // TODO: Implement Device Manager
        //DeviceManager.setDoorOpen();
    }

    public static void playSoundForDoorOpen() {
        Locale currentLocale = Locale.getDefault();
        if (currentLocale.toString().equals("ko_KR")) {
            String assetFilename = "voice/event/door_opened_ko.wav";
            try {
                AssetFileDescriptor afd = null;
                afd = LauncherApp.getInstance().getAssets().openFd(assetFilename);
                MediaPlayer player = new MediaPlayer();
                //player.setAudioStreamType(AudioManager.STREAM_SYSTEM);
                player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
                player.setOnCompletionListener(mediaPlayer -> {
                    if(mediaPlayer != null) {
                        mediaPlayer.release();
                    }
                });
                afd.close();
                player.setOnPreparedListener(mp -> {
                    //AudioManager audio = (AudioManager)  S00_app.getContext().getSystemService(Context.AUDIO_SERVICE);
                    //float volume = (float)OliviaPref.getInstance().get(OliviaPref.USER__SYSTEM_SOUND_VOLUME, OliviaPref.DEFAULT_SYSTEM_SOUND_VOLUME) / (float)audio.getStreamMaxVolume(AudioManager.STREAM_SYSTEM);
                    player.setVolume(0.5f, 0.5f); // use current volume
                    player.setLooping(false);
                    player.start();
                });
                player.prepare();

            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    public void setRecordingPath(String path) {
        mRecordingPath = path;
    }

    public String getRecordingPath() {
        return mRecordingPath;
    }


    @Override
    protected void finalize() throws Throwable {
        Log.e(TAG, "----------- session finalized");
        super.finalize();
    }
}
