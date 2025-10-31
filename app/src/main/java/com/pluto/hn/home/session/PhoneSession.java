/*
 * Copyright (c) 2022-2024 PLUTO.CO,LTD. All rights reserved.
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

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import com.pluto.hn.home.BuildConfig;
import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.helper.CallHistoryHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.model.CallRequest;
import com.pluto.hn.home.commonlib.model.CallStatus;
import com.pluto.hn.home.commonlib.model.CallType;
import com.pluto.hn.home.commonlib.model.LocalDevice;
import com.pluto.hn.home.commonlib.model.RemoteDevice;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.service.CallStackService;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public abstract class PhoneSession implements IPhoneSession {

    protected static final String TAG = PhoneSession.class.getSimpleName();
    private static final int WHAT_RINGING_EXPIRED = 3000;

    public static final int INVALID_SUB_ID = -1;
    public static final int DIALING_TIMEOUT = 5000;
    public static final int RINGING_TIMEOUT = 30000;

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
                    int building = Integer.parseInt(temp.substring(0, temp.indexOf("&")));
                    int unit = Integer.parseInt(temp.substring(temp.indexOf("&") + 1));
                    Logger.d(TAG, "building = " + building + ", unit = " + unit);
                    temp = building + "동" + unit + "호";
                } else if(temp.contains(CallRequest.ADDRESS_DELIMITER)) {
                    int building = Integer.parseInt(temp.substring(0, temp.indexOf(CallRequest.ADDRESS_DELIMITER)));
                    int unit = Integer.parseInt(temp.substring(temp.indexOf(CallRequest.ADDRESS_DELIMITER) + 1));
                    Logger.d(TAG, "building = " + building + ", unit = " + unit);
                    temp = building + "동" + unit + "호";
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

                if(temp.contains("&")) {
                    // check if this is the number
                    int building = Integer.parseInt(temp.substring(0, temp.indexOf("&")));
                    return String.valueOf(building);
                } else if(temp.contains(CallRequest.ADDRESS_DELIMITER)) {
                    int building = Integer.parseInt(temp.substring(0, temp.indexOf(CallRequest.ADDRESS_DELIMITER)));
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

                if(temp.contains(CallRequest.ADDRESS_DELIMITER)) {
                    // check if this is the number
                    int unit = Integer.parseInt(temp.substring(temp.indexOf(CallRequest.ADDRESS_DELIMITER) + 1));
                    return String.valueOf(unit);
                } else if (temp.contains("&")) {
                    int unit = Integer.parseInt(temp.substring(temp.indexOf("&") + 1));
                    return String.valueOf(unit);
                }
            }
            catch(Exception e) {
                e.printStackTrace();
            }

        }

        return temp;
    }


    protected Context mContext;
    protected CallType mCallType; // "door", "pstn", "voip"
    protected long mSessionId;

    protected boolean mIsIncoming;
    protected String mPeerDisplayName;
    protected String mPeerNumber;
    protected RemoteDevice mPeerDevice;
    protected LocalDevice mLocalDevice;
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

    protected final List<OnCallStatusChangedEvent> mRegisteredStatusChangedListeners = new ArrayList<>();
    protected int mCallHistoryStage;

    protected Handler mCallExpireTimer = new Handler(Looper.getMainLooper());
    protected boolean mAudioMicMute;
    protected int mSubPhoneSubId;
    protected int mCameraIndex;
    protected int mInCallTimeout = 180000;
    protected Handler mHangupHandler = new Handler(Looper.getMainLooper());

    private final Runnable HangupTimerTask = new Runnable() {
        @Override
        public void run() {
            if (mStatus != CallStatus.TERMINATING) {
                hangupCall();
            }
            else {
                setCallStatus(CallStatus.TERMINATING);
            }
        }
    };

    public interface OnCallStatusChangedEvent {
        void onStatusChanged(PhoneSession session, CallStatus status);
        void onDoorOpenRequest(PhoneSession session, String phrase);
        void onTerminated(PhoneSession session);
    }

    protected PhoneSession(Context context, CallType callType, RemoteDevice peerDevice, String peerNumber, boolean incoming, LocalDevice localDevice) {
        this.mContext = context;
        this.mCallType = callType;
        this.mLocalDevice = localDevice;
        this.mPeerDevice = peerDevice;
        this.mPeerNumber = peerNumber;
        this.mIsIncoming = incoming;
        this.mStartedTime = Calendar.getInstance().getTime();
        this.mIsMissed = incoming; // if this is incoming, must be true
        this.mIsPaused = false;
        this.mBellVolume = 5;
        this.mCallVolume = 5;
        this.mAudioMicMute = false;
        this.mSubPhoneSubId = INVALID_SUB_ID;
        this.mCameraIndex = 0;
        this.mRecordingPath = "";
        this.mSessionId = ThreadLocalRandom.current().nextLong(Integer.MAX_VALUE);

        if(incoming) {
            this.mStatus = CallStatus.INCOMING;
            scheduleHangupTimer(RINGING_TIMEOUT);
        }
        else {
            this.mStatus = CallStatus.DIALING;
            if(mCallType == CallType.VOIP)
                scheduleHangupTimer(DIALING_TIMEOUT);
            else
                scheduleHangupTimer(RINGING_TIMEOUT);
        }

        getSavedBellVolume();
        getSavedCallVolume();
        saveHistory();
    }

    protected PhoneSession(Context context, CallType callType, RemoteDevice peerDevice, String peerNumber, long sessionId, boolean incoming, LocalDevice localDevice) {
        this.mContext = context;
        this.mCallType = callType;
        this.mLocalDevice = localDevice;
        this.mPeerDevice = peerDevice;
        this.mPeerNumber = peerNumber;
        this.mSessionId = sessionId;
        this.mIsIncoming = incoming;
        this.mStartedTime = Calendar.getInstance().getTime();
        this.mIsMissed = incoming;
        this.mIsPaused = false;
        this.mBellVolume = 5;
        this.mCallVolume = 5;
        this.mCameraIndex = 0;
        this.mAudioMicMute = false;
        this.mRecordingPath = "";

        if(incoming) {
            this.mStatus = CallStatus.INCOMING;
            scheduleHangupTimer(RINGING_TIMEOUT);
        }
        else {
            this.mStatus = CallStatus.DIALING;
            if(mCallType == CallType.VOIP)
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
        information += " My Device Name: " + this.mLocalDevice.toString() + "\n";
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

    public CallType getCallType() {
        return this.mCallType;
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

    protected void setCallStatus(CallStatus status) {
        switch(status) {
            case RINGING: // Incoming call
                scheduleHangupTimer(RINGING_TIMEOUT);
                break;
            case CONNECTED:
                setMissed(false);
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
                break;
        }


        try {
            if(status == CallStatus.TERMINATING && mStatus == CallStatus.TERMINATING) {
                // already terminated
                mCallExpireTimer.removeCallbacks(HangupTimerTask);
                for (OnCallStatusChangedEvent listener : mRegisteredStatusChangedListeners) {
                    Logger.e(TAG, "Call Session is Terminated");
                    listener.onTerminated(this);
                }
                // need to stop here!!!
                return;
            }
            else {
                /////////////////////////////////
                // change status before broadcasting....
                this.mStatus = status;
                /////////////////////////////////
                for (OnCallStatusChangedEvent listener : mRegisteredStatusChangedListeners) {
                    Logger.d(TAG, "Call Session's status has been changed -> " + status);
                    listener.onStatusChanged(this, status);
                }
            }
        }
        catch(Exception e) {
            //sometimes "ConcurrentModificationException"
            e.printStackTrace();
        }

        this.mStatus = status;

        if(this.mStatus == CallStatus.TERMINATING) {
            // Make sure (onTerminated() callback is called)
            scheduleHangupTimer(500);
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

    protected void sendTerminatedBroadcast() {
        for (OnCallStatusChangedEvent listener : mRegisteredStatusChangedListeners) {
            Logger.e(TAG, "Call Session is Terminated");
            listener.onTerminated(this);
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

    public void setMissed(boolean missed) {
        mIsMissed = missed;
    }

    public LocalDevice getMyDevice() {
        return this.mLocalDevice;
    }

    public void setMyDevice(LocalDevice device) {
        switch(device) {
            case WALLPAD:
            case SUBPHONE:
                this.mLocalDevice = device;
                break;
        }
    }

    public RemoteDevice getPeerDevice() {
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
        mCallVolume = (int) SettingsHelper.get(SettingsHelper.ADMIN__CALL_VOLUME, 5);
        return mCallVolume;
    }

    /**
     *
     */
    public void setMicMute(boolean enable) {
        if(mAudioMicMute != enable) {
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
        SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.KOREAN);
        String date;
        //
        // CallHistory can also be updated when status is duplicated.
        // So we have to block it not to update
        //
        if(mCallHistoryStage != mStatus.getValue()) {
            switch(mStatus) {
                default:
                    if(mHistoryId == 0) {
                        mHistoryId = CallHistoryHelper.insertItem(
                                mCallType.toString(), mLocalDevice.toString(), mPeerDevice.toString(),
                                mIsIncoming, mStartedTime.getTime(), TextUtils.isEmpty(mPeerNumber) ? "Unknown" : mPeerNumber);
                    }
                    mCallHistoryStage = mStatus.getValue();
                case CONNECTED:
                    if(mHistoryId >= 0) {
                        CallHistoryHelper.updateItem(
                                mHistoryId, mLocalDevice.toString(), mPeerDevice.toString(), mIsMissed, mIsRejected, 0, -1);
                        mCallHistoryStage = mStatus.getValue();
                    }
                    break;
                case TERMINATING:
                    long event_id = -1;
                    if(mHistoryId >= 0) {
                        CallHistoryHelper.updateItem(
                                mHistoryId, mLocalDevice.toString(), mPeerDevice.toString(), mIsMissed, mIsRejected, (int) getDuration(), event_id);
                    }
                    mCallHistoryStage = mStatus.getValue();
                    break;
            }
        }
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
                player.setOnCompletionListener(MediaPlayer::release);
                afd.close();
                player.setOnPreparedListener(mp -> {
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
        Logger.e(TAG, "----------- session finalized = " + mSessionId);
        super.finalize();
    }

}
