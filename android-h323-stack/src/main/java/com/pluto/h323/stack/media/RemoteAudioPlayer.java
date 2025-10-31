package com.pluto.h323.stack.media;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.util.Log;

import java.nio.ByteBuffer;
import java.util.LinkedList;
import java.util.Queue;

public class RemoteAudioPlayer {

    private static final String TAG = RemoteAudioPlayer.class.getSimpleName();

    public interface AudioDecoderCallback {
        void onStart();
        void onWrite(ByteBuffer buf);
        void onStop();
    }
    private static final boolean USE_QUEUED_BUFFER = false;
    private static final int AUDIO_STREAM_TYPE = AudioManager.STREAM_VOICE_CALL;

    private native void setAudioDecoderCallback(long nativePtr, AudioDecoderCallback callback);

    private final Queue<ByteBuffer> mAudioFrameQueue= new LinkedList<>(); // jitter buffer
    private final Object queueLock = new Object();
    private int mAudioTrackBufferSize;
    private final AudioManager mAudioManager;
    private AudioTrack mAudioTrack;
    private Thread mPlayerThread;
    private long mNativePtr;

    private static final int PTIME = 20; // presentation time
    private static final int SAMPLE_RATE = 48000; // 8K sample rate
    private static final int CHANNELS = 1; // mono
    private static final int BIT_PER_SAMPLE = 16; // 16 bit

    private boolean mPrepared = false;
    private boolean mStarted = false;
    private boolean bPlaying = false;


    // you must create callback method in the class scope not in a local scope
    // otherwise, native callback method will not find this method.
    // ignore the suggestion. (Convert field to local variable)
    private final AudioDecoderCallback mNativeCallback = new AudioDecoderCallback() {
        @Override
        public void onStart() {
            start();
        }

        @Override
        public void onWrite(ByteBuffer buf) {
            synchronized (queueLock) {
                onBufferWrite(buf);
            }
        }

        @Override
        public void onStop() {
            stop();
        }
    };

    public RemoteAudioPlayer(Context context, long nativePtr) {
        mNativePtr = nativePtr;
        mAudioManager = (AudioManager)context.getSystemService(Context.AUDIO_SERVICE);
        setAudioDecoderCallback(mNativePtr, mNativeCallback);
    }

    public int getSampleRate() {
        return AudioTrack.getNativeOutputSampleRate(AUDIO_STREAM_TYPE);
    }

    public int getChannels() {
        return CHANNELS;
    }

    public int getBitPerSample() {
        return BIT_PER_SAMPLE;
    }

    public void setVolume(int volume) {
        //TODO: implement this later
    }

    private void prepare() {
        int SamplingRate = getSampleRate();
        Log.v(TAG, "Native Sampling Rate for AudioTrack ="+ SamplingRate);
        mAudioTrackBufferSize = ((SAMPLE_RATE * PTIME * CHANNELS)/1000)  << (BIT_PER_SAMPLE / 8);
        int channel  = (CHANNELS == 1 ? AudioFormat.CHANNEL_OUT_MONO : AudioFormat.CHANNEL_OUT_STEREO);
        // NEW API
        mAudioTrack = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(channel)
                        .build())
                .setBufferSizeInBytes(mAudioTrackBufferSize) // Specify your buffer size
                .build();

        if(mAudioTrack.getState() == AudioTrack.STATE_INITIALIZED){
            Log.v(TAG, "Consumer BufferSize="+mAudioTrackBufferSize+", TrueSampleRate="+mAudioTrack.getSampleRate());
            mPrepared = true;
        }
        else{
            Log.e(TAG, "prepare() failed");
            mPrepared = false;
        }

    }

    public void start() {
        // necessary for the SW AEC to run!!
        mAudioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);
        if(!mPrepared)
            prepare();
        mStarted = true;
        bPlaying = false;
        mAudioFrameQueue.clear();
        if(USE_QUEUED_BUFFER) {
            mPlayerThread = new Thread(mRunnablePlayer, "AudioPlayerThread");
            mPlayerThread.start();
        }
    }

    public void stop() {
        mStarted = false;
        if(mPlayerThread != null) {
            try {
                mPlayerThread.join(1000);
            } catch (InterruptedException e) {
                Log.e(TAG, "stop() InterruptedException");
            }
        }
        mAudioFrameQueue.clear();
        mPrepared = false;
        release();
    }

    private synchronized void release(){
        if(mAudioTrack != null){
            if(mPrepared){
                mAudioTrack.stop();
            }
            mAudioTrack.release();
            mAudioTrack = null;
            Log.d(TAG, "----------------------- Audio Track released ------------------------");
        }
        mPrepared = false;
    }

    private String logByteArray( byte [] bytes) {
        StringBuilder builder = new StringBuilder();
        for(int i=0; i<10; i++) {
            builder.append(String.format("%02x", bytes[i]));
            builder.append(" ");
        }
        return builder.toString();
    }

    private void onBufferWrite(ByteBuffer nativeBuf) {

        if (mStarted && mAudioTrack != null) {
            if(USE_QUEUED_BUFFER) {
                mAudioFrameQueue.add(nativeBuf);
            } else {
                int iSizeInBytes = nativeBuf.capacity();
                final byte[] aAudioBytes = new byte[iSizeInBytes];
                nativeBuf.get(aAudioBytes, 0, iSizeInBytes);
                //Log.d(TAG, "write " + logByteArray(aAudioBytes));
                int writtenBytes = mAudioTrack.write(aAudioBytes, 0, iSizeInBytes, AudioTrack.WRITE_NON_BLOCKING);
                if (writtenBytes != iSizeInBytes) {
                    Log.e(TAG, "failed to write " + iSizeInBytes + " bytes to audio track");
                }
                if (!bPlaying) {
                    mAudioTrack.play();
                    bPlaying = true;
                }
            }
        }
    }

    private static final boolean ELAPSED_TIME_CHECK = false;
    private final Runnable mRunnablePlayer = new Runnable(){
        @Override
        public void run() {
            Log.v(TAG, "===== Audio Player Thread (Start) =====");
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO);
            boolean bPlaying = false;
            int nWritten = 0;
            final byte[] aAudioBytes = new byte[mAudioTrackBufferSize];
            ByteBuffer nativeBuf;

            synchronized (queueLock) {
                mAudioFrameQueue.clear();
            }

            long startMillis = System.currentTimeMillis();

            while(mStarted) {
                if(mAudioTrack == null){
                    break;
                }

                int iSizeInBytes;

                 synchronized (queueLock) {
                    if (mAudioFrameQueue.isEmpty()) {
                        Log.e(TAG, "buffer queue is empty");
                        try { Thread.sleep(5); } catch (InterruptedException ignored) { }
                        continue;
                    } else {
                        nativeBuf = mAudioFrameQueue.poll();
                        iSizeInBytes = Math.min(nativeBuf.capacity(), mAudioTrackBufferSize);
                        nativeBuf.get(aAudioBytes, 0, iSizeInBytes);
                    }
                }
                nWritten += iSizeInBytes;
                //Log.d(TAG, "write " + lSizeInBytes + " bytes to audio track (total: " + nWritten + ")");
                mAudioTrack.write(aAudioBytes, 0, iSizeInBytes, AudioTrack.WRITE_NON_BLOCKING);

                if (!bPlaying) {
                    mAudioTrack.play();
                    bPlaying = true;
                }

                // always 20ms delay for 320 bytes
                try { Thread.sleep(20); } catch (InterruptedException ignored) { }

                if (ELAPSED_TIME_CHECK) {
                    long elapsedMillis2 = System.currentTimeMillis() - startMillis;
                    Log.d(TAG, "audio playing " + iSizeInBytes + " bytes & elapsed time: " + elapsedMillis2 + " ms");
                    startMillis = System.currentTimeMillis();
                }
            }
            release();
            Log.v(TAG, "===== Audio Player Thread (Stop) =====");
        }
    };
}
