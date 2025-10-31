package com.pluto.h323.stack.media;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.util.Log;

import androidx.annotation.RequiresPermission;
import androidx.core.app.ActivityCompat;

import java.nio.ByteBuffer;
import java.util.LinkedList;
import java.util.Queue;

public class LocalAudioReader {

    private static final String TAG = LocalAudioReader.class.getSimpleName();

    private static final int PTIME = 10; // presentation time
    private static final int SAMPLE_RATE = 48000; // 8K sample rate
    private static final int CHANNELS = 1; // mono
    private static final int BIT_PER_SAMPLE = 16; // 16 bit
    private static final boolean USE_THREADED_AUDIO_RECORDER = false;

    private final AudioManager mAudioManager;
    private final Queue<ByteBuffer> mAudioFrameQueue = new LinkedList<>();
    private final Object queueLock = new Object();

    private AudioRecord mAudioRecord;
    private Thread mRecorderThread;
    private int mFrameSizeInBytes;
    private boolean mPrepared;
    private boolean mStarted;
    private boolean mFirstRead = false;
    private long mNativePtr;


    public interface AudioEncoderCallback {
        void onStart();
        int onRead(ByteBuffer buf);
        void onStop();
    }

    public static ByteBuffer clone(ByteBuffer original) {
        ByteBuffer clone = ByteBuffer.allocate(original.capacity());
        original.rewind();//copy from the beginning
        clone.put(original);
        original.rewind();
        clone.flip();
        return clone;
    }

    // you must create callback method in the class scope not in a local scope
    // otherwise, native callback method will not find this method.
    // ignore the suggestion. (Convert field to local variable)
    private final AudioEncoderCallback mNativeCallback = new AudioEncoderCallback() {
        @RequiresPermission(Manifest.permission.RECORD_AUDIO)
        @Override
        public void onStart() {
            start();
        }

        @Override
        public int onRead(ByteBuffer buf) {
            return onBufferRead(buf);
        }

        @Override
        public void onStop() {
            stop();
        }
    };

    private native void setAudioEncoderCallback(AudioEncoderCallback callback);

    public LocalAudioReader(Context context, long nativePtr) {
        mNativePtr = nativePtr;
        mAudioManager = (AudioManager)context.getSystemService(Context.AUDIO_SERVICE);;
        if (ActivityCompat.checkSelfPermission(context,
                Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
        }

        setAudioEncoderCallback(mNativeCallback);
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    private void prepare() {
        if(mStarted && !mPrepared) {
            mFrameSizeInBytes = ((SAMPLE_RATE * PTIME * CHANNELS) / 1000) << (BIT_PER_SAMPLE / 8);
            int channels = (CHANNELS == 1 ? AudioFormat.CHANNEL_IN_MONO : AudioFormat.CHANNEL_IN_STEREO);

            mAudioRecord = new AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, SAMPLE_RATE,
                    channels, AudioFormat.ENCODING_PCM_16BIT, mFrameSizeInBytes);

            if (mAudioRecord.getState() == AudioRecord.STATE_INITIALIZED) {
                mPrepared = true;
                Log.v(TAG, "Audio Recorder BufferSize=" + mFrameSizeInBytes);
            } else {
                Log.e(TAG, "prepare(" + mAudioRecord.getState() + ") failed");
                mPrepared = false;
            }
        }
    }

    public int getSampleRate() {
        return SAMPLE_RATE;
    }

    public int getChannels() {
        return CHANNELS;
    }

    public int getBitPerSample() {
        return BIT_PER_SAMPLE;
    }


    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    public void start() {
        mStarted = true;
        mAudioManager.setMode(AudioManager.MODE_IN_COMMUNICATION); // do not use MODE_IN_CALL
        if (!mPrepared) {
            prepare();
        }
    }

    private void logAudioBuffer(ByteBuffer audioBuffer, int printLen) {
        if(printLen > 0) {
            StringBuilder sb = new StringBuilder();
            sb.append("[audio recording] read: ");
            for(int i = 0; i < printLen; i++) {
                sb.append(String.format("%02X", audioBuffer.get(i))).append(" ");
            }
            Log.d(TAG, sb.toString());
        }
    }

    private int onBufferRead(ByteBuffer audioBuffer) {
        if(USE_THREADED_AUDIO_RECORDER) {
            if(!mFirstRead) {
                int limit = audioBuffer.capacity();
                if(limit != mFrameSizeInBytes) {
                    synchronized (queueLock) {
                        mAudioFrameQueue.clear();
                        mFrameSizeInBytes = limit;
                    }
                    mRecorderThread = new Thread(mRunnableRecorder, "AudioRecorderThread");
                    mRecorderThread.start();
                }
                mFirstRead = true;
                return 0;
            } else {
                synchronized (queueLock) {
                    if (!mAudioFrameQueue.isEmpty()) {
                        audioBuffer.rewind();
                        audioBuffer.put(mAudioFrameQueue.remove());
                        return mFrameSizeInBytes;
                    }
                }
            }
        } else {
            if (!mFirstRead) {
                mAudioRecord.startRecording();
                Log.d(TAG, "----------------------- Audio Recorder recording ------------------------");
                mFirstRead = true;
            }
            int limit = audioBuffer.capacity();
            if (limit > 0) {
                ByteBuffer audioFrame = ByteBuffer.allocateDirect(audioBuffer.capacity());
                int bytesRead = mAudioRecord.read(audioFrame, limit, AudioRecord.READ_BLOCKING);
                if (limit == bytesRead) {
                    audioFrame.rewind();
                    audioBuffer.rewind();
                    audioBuffer.put(audioFrame);
                    //logAudioBuffer(audioBuffer, 8);
                    return bytesRead;
                }
                Log.e(TAG, "[audio recording] read size mismatch " + limit + " != " + bytesRead);
            } else {
                Log.e(TAG, "[audio recording] something's wrong.. asking for zero size audio frame");
            }
        }
        return 0;
    }

    public void stop() {
        mStarted = false;
        mFirstRead = false;
        if(USE_THREADED_AUDIO_RECORDER) {
            if (mRecorderThread != null) {
                try {
                    mRecorderThread.join(1000);
                } catch (InterruptedException e) {
                    Log.e(TAG, "stop() InterruptedException");
                }
            }

            mAudioFrameQueue.clear();
        }
        release();
    }

    private synchronized void release() {
        if (mAudioRecord != null) {
            try {
                // in initialized state
                mAudioRecord.stop();
            } catch (IllegalStateException ignore) {}
            mAudioRecord.release();
            mAudioRecord = null;
            Log.d(TAG, "----------------------- Audio Recorder released ------------------------");
        }
        mPrepared = false;
        mAudioManager.setMode(AudioManager.MODE_NORMAL);
    }


    private final Runnable mRunnableRecorder = new Runnable() {
        public void run() {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO);
            int nRead;
            mAudioRecord.startRecording();
            Log.d(TAG, "----------------------- Audio Recorder starting ------------------------");
            while (mStarted) {
                if (mAudioRecord == null) {
                    break;
                }
                ByteBuffer audioFrame = ByteBuffer.allocateDirect(mFrameSizeInBytes);
                if ((nRead = mAudioRecord.read(audioFrame, mFrameSizeInBytes)) > 0) {
                    if (nRead == mFrameSizeInBytes) {
                        synchronized (queueLock) {
                            mAudioFrameQueue.add(audioFrame);
                        }
                    } else {
                        Log.e(TAG, "audio recorder read size mismatch " + nRead + " != " + mFrameSizeInBytes);;
                    }
                } else {
                    Log.e(TAG, "audio recorder read failed");
                }
            }
            release();
        }
    };
}
