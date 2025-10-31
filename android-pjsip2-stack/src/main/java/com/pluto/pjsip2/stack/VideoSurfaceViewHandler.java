package com.pluto.pjsip2.stack;

import android.graphics.SurfaceTexture;
import android.util.Log;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.TextureView;

import androidx.annotation.NonNull;

import org.pjsip.pjsua2.VideoWindow;
import org.pjsip.pjsua2.VideoWindowHandle;
import org.pjsip.pjsua2.WindowHandle;

public class VideoSurfaceViewHandler implements TextureView.SurfaceTextureListener {
    private static final String TAG = VideoSurfaceViewHandler.class.getSimpleName();

    private final TextureView textureView;
    private Surface surface;
    private VideoWindow videoWindow = null;
    private VideoWindowHandle videoWindowHandle = null;
    private boolean active = false;
    private int frameUpdateCount = 0;

    public interface OnVideoFrameListener {
        void onVideoFrame(TextureView textureView, int frameCount);
    }
    public OnVideoFrameListener videoFrameListener = null;
    public void setOnVideoFrameListener(OnVideoFrameListener listener) {
        videoFrameListener = listener;
    }


    public VideoSurfaceViewHandler(TextureView textureView) {
        this.textureView = textureView;
        this.textureView.setSurfaceTextureListener(this);
    }

    public void setVideoWindow(VideoWindow vw) {
        videoWindow = vw;
        active = true;
        setSurfaceHolder(surface);
    }

    public void resetVideoWindow() {
        active = false;
        videoWindow = null;
    }

    private void setSurfaceHolder(Surface surface) {
        if (!active) return;

        try {
            if(videoWindowHandle == null)
                videoWindowHandle = new VideoWindowHandle();
            videoWindowHandle.getHandle().setWindow(surface);
            videoWindow.setWindow(videoWindowHandle);
        } catch (Exception e) {
            Log.e(TAG, "Error setting video window", e);
        }
    }

    public VideoWindowHandle getVideoWindowHandle() {
        if (videoWindowHandle == null) {
            videoWindowHandle = new VideoWindowHandle();
        }
        return videoWindowHandle;
    }

    @Override
    public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surfaceTexture, int width, int height) {
        surface = new Surface(surfaceTexture);
        if (!active) return;
        setSurfaceHolder(surface);
    }

    @Override
    public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture surfaceTexture, int width, int height) {

    }

    @Override
    public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surfaceTexture) {
        return false;
    }

    @Override
    public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surfaceTexture) {
        frameUpdateCount++;
        if(videoFrameListener != null) {
            videoFrameListener.onVideoFrame(textureView, frameUpdateCount);
        }
    }
}
