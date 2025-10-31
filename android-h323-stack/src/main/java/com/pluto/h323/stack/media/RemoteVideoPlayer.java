package com.pluto.h323.stack.media;

import android.content.Context;
import android.util.Log;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

public class RemoteVideoPlayer {
    private static final String TAG = RemoteVideoPlayer.class.getSimpleName();

    private final List<GLVideoSink> videoSinks = new ArrayList<>();
    private final Object mPreviewLock = new Object();
    private int frameWidth;
    private int frameHeight;
    private GLVideoSink videoSink;

    public interface VideoPlayerListener {
        void onVideoPlayerOpened(int width, int height);
        void onVideoPlayerClosed();
        void onVideoPlayerStarted();
        void onVideoPlayerStopped();
    }
    private VideoPlayerListener videoPlayerListener;
    public void setVideoPlayerListener(VideoPlayerListener listener) {
        videoPlayerListener = listener;
    }

    public interface VideoPlayerCallback {
        boolean onOpen(int width, int height);
        boolean onClose();
        boolean onStart();
        boolean onStop();
        int onSetFrameData(ByteBuffer frame);
    };

    private final VideoPlayerCallback playerCallback = new VideoPlayerCallback() {
        @Override
        public boolean onOpen(int width, int height) {
            Log.d(TAG, "video player opened");
            synchronized (mPreviewLock) {
                frameWidth = width;
                frameHeight = height;
                for (GLVideoSink glSurface : videoSinks) {
                    glSurface.setFrameSize(frameWidth, frameHeight);
                }
            }
            if(videoPlayerListener != null) {
                videoPlayerListener.onVideoPlayerOpened(frameWidth, frameHeight);
            }
            return true;
        }

        @Override
        public boolean onClose() {
            Log.d(TAG, "video player closed");
            if(videoPlayerListener != null) {
                videoPlayerListener.onVideoPlayerClosed();
            }
            return true;
        }

        @Override
        public boolean onStart() {
            Log.d(TAG, "video player started");
            if(videoPlayerListener != null) {
                videoPlayerListener.onVideoPlayerStarted();
            }
            return true;
        }

        @Override
        public boolean onStop() {
            Log.d(TAG, "video player stopped");
            if(videoPlayerListener != null) {
                videoPlayerListener.onVideoPlayerStopped();
            }
            return true;
        }

        @Override
        public int onSetFrameData(ByteBuffer videoFrame) {
            videoFrame.rewind();
            synchronized (mPreviewLock) {
                for (GLVideoSink glSurface : videoSinks) {
                    if (glSurface.isReady() && glSurface.getBuffer() != null) {
                        glSurface.setRenderRequest(videoFrame);
                    }
                }
            }
            return 1;
        }
    };

    private native void setOnVideoPlayerCallback(VideoPlayerCallback callback);


    public void registerCallbackNow() {
        setOnVideoPlayerCallback(playerCallback);
    }

    public GLVideoSink startPreview(Context context) {
        if(videoSink == null) {
            videoSink = new GLVideoSink(context);
            videoSinks.add(videoSink);
        }
        return videoSink;
    }

    public boolean isPreviewStarted() {
        return videoSink != null;
    }

    public void stopPreview() {
        synchronized (mPreviewLock) {
            videoSinks.clear();
            videoSink = null;
        }
        if(videoPlayerListener != null) {
            videoPlayerListener.onVideoPlayerClosed();
        }
    }

    public void addVideoSink(GLVideoSink videoSink) {
        synchronized (mPreviewLock) {
            if(videoSink != null && !videoSinks.contains(videoSink)) {
                videoSinks.add(videoSink);
            }
        }
    }

    public void removeVideoSink(GLVideoSink videoSink) {
        synchronized (mPreviewLock) {
            videoSinks.remove(videoSink);
        }
    }

    public void onVideoFrameAvailable(int width, int height, ByteBuffer videoFrame) {
        if(videoFrame != null) {
            videoFrame.rewind();
            synchronized (mPreviewLock) {
                for (GLVideoSink glSurface : videoSinks) {
                    if (glSurface.isReady() && glSurface.getBuffer() != null) {
                        glSurface.setRenderRequest(videoFrame);
                    } else {
                        glSurface.setFrameSize(width, height);
                    }
                }
            }
        }
    }
}
