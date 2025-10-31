package com.pluto.h323.stack.media;

import android.content.Context;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.Size;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import java.nio.ByteBuffer;
import java.util.Locale;

public class LocalVideoReader {

    private static final String TAG = "VideoReader";

    private static final int DEFAULT_VIDEO_WIDTH = 320;
    private static final int DEFAULT_VIDEO_HEIGHT = 240;
    private static final int DEFAULT_VIDEO_FPS = 30;
    private static final int CALL_BACK_BUFFERS_COUNT = 3;

    private CameraTexturePreview cameraPreviewView;
    private ByteBuffer videoBuffer;
    private ByteBuffer cameraCallbackBuffer;
    private final Object videoLock = new Object();
    private int videoBufSize;
    private int frameCounter;
    private boolean videoSurfaceAvailable;
    private boolean started;
    private int videoWidth;
    private int videoHeight;
    private int videoFps;

    private int outputWidth = 352;
    private int outputHeight = 288;

    public interface CameraPreviewListener {
        void onSurfaceAvailable(LocalVideoReader reader);
        void onPreviewStarted(LocalVideoReader reader);
        void onPreviewFrame(LocalVideoReader reader, byte[] data);
        void onPreviewStopped(LocalVideoReader reader);
    }
    private CameraPreviewListener cameraPreviewListener;
    public void setCameraPreviewListener(CameraPreviewListener listener) {
        cameraPreviewListener = listener;
    }

    public interface VideoReaderCallback {
        boolean onOpen(int width, int height);
        boolean onClose();
        boolean onStart();
        boolean onStop();
        boolean isRunning();
        int onGetCameraWidth();
        int onGetCameraHeight();
        int onGetMaxFrameLength();
        int onGetFrameData(ByteBuffer buffer);
    }

    public static byte[] cropNV21Frame(byte[] frameData, int originalWidth, int originalHeight,
                                       @NonNull Rect cropRect) {
        int cropX = cropRect.left, cropY = cropRect.top, cropWidth = cropRect.width(), cropHeight = cropRect.height();
        if (cropX < 0 || cropY < 0 || cropWidth <= 0 || cropHeight <= 0 ||
                cropX + cropWidth > originalWidth || cropY + cropHeight > originalHeight ||
                frameData.length != originalWidth * originalHeight * 3 / 2) {
            throw new IllegalArgumentException("Invalid cropping parameters or frame data.");
        }

        int ySize = originalWidth * originalHeight;
        int croppedYSize = cropWidth * cropHeight;
        byte[] croppedFrame = new byte[croppedYSize * 3 / 2];

        // Crop Y plane
        for (int i = 0; i < cropHeight; i++) {
            System.arraycopy(frameData, (cropY + i) * originalWidth + cropX,
                    croppedFrame, i * cropWidth, cropWidth);
        }

        // Crop VU plane (NV21 has V then U interleaved)
        for (int i = 0; i < cropHeight / 2; i++) {
            System.arraycopy(frameData, ySize + (cropY / 2 + i) * originalWidth,
                    croppedFrame, croppedYSize + i * cropWidth, cropWidth);
        }

        return croppedFrame;
    }

    public static byte[] cropNV21(byte[] img, int imgWidth, int imgHeight, @NonNull Rect cropRect) {

        if(imgWidth == cropRect.width() && imgHeight == cropRect.height()) {
            return img;
        }

        // 1.5 mean 1.0 for Y and 0.25 each for U and V
        int croppedImgSize = (int)Math.floor(cropRect.width() * cropRect.height() * 1.5);
        byte[] croppedImg = new byte[croppedImgSize];

        // Start points of UV plane
        int imgYPlaneSize = imgWidth * imgHeight;
        int croppedImgYPlaneSize = cropRect.width() * cropRect.height(); // 352x288=101376
        int imgPos = 0;
        int croppedImgPos = 0;
        // Y plane copy
        for (int w = 0; w < cropRect.height(); w++) {
            imgPos = (cropRect.top + w) * imgWidth + cropRect.left;
            croppedImgPos = w * cropRect.width();
            System.arraycopy(img, imgPos, croppedImg, croppedImgPos, cropRect.width());
        }

        // UV plane copy
        // U and V are reduced by 2 * 2, so each row is the same size as Y
        // and is half U and half V data, and there are Y_rows/2 of UV_rows
        for (int w = 0; w < (int)Math.floor(cropRect.height() / 2.0); w++) {
            imgPos = imgYPlaneSize + (cropRect.top / 2 + w) * imgWidth + cropRect.left;
            croppedImgPos = croppedImgYPlaneSize + (w * cropRect.width());
            System.arraycopy(img, imgPos, croppedImg, croppedImgPos, cropRect.width()); // 1179648
        }

        return croppedImg;
    }

    public static byte[] halveYUV420(byte[] data, int srcWidth, int srcHeight) {
        byte[] yuv = new byte[srcWidth/2 * srcHeight/2 * 3 / 2];
        // halve yuma
        int i = 0;
        for (int y = 0; y < srcHeight; y+=2) {
            for (int x = 0; x < srcWidth; x+=2) {
                yuv[i] = data[y * srcWidth + x];
                i++;
            }
        }
        // halve U and V color components
        for (int y = 0; y < srcHeight / 2; y+=2) {
            for (int x = 0; x < srcWidth; x += 4) {
                yuv[i] = data[(srcWidth * srcHeight) + (y * srcWidth) + x];
                i++;
                yuv[i] = data[(srcWidth * srcHeight) + (y * srcWidth) + (x + 1)];
                i++;
            }
        }
        return yuv;
    }

    private final VideoReaderCallback mNativeCallback = new VideoReaderCallback() {
        @Override
        public boolean onOpen(int width, int height) {
            Log.d(TAG, "native video on open callback " + width + "x" + height);
            outputWidth = width;
            outputHeight = height;
            if(cameraPreviewView != null) {
                CameraProducer producer = cameraPreviewView.getCamera();
                if (videoSurfaceAvailable && producer != null) {
                    startCameraInternal(producer);
                    return started;
                }
                return true;
            }
            return false;
        }

        @Override
        public boolean onClose() {
            //Log.d(TAG, "native on close callback");
            // ignore this callback
            return true;
        }

        @Override
        public boolean onStart() {
            //Log.d(TAG, "native on start callback " + width + "x" + height);
            // ignore this callback
            return isCameraRunning();
        }

        @Override
        public boolean onStop() {
            //Log.d(TAG, "native on stop callback");
            // ignore this callback
            return true;
        }

        @Override
        public boolean isRunning() {
            return isCameraRunning();
        }

        @Override
        public int onGetCameraWidth() {
            return videoWidth;
        }

        @Override
        public int onGetCameraHeight() {
            return videoHeight;
        }

        @Override
        public int onGetMaxFrameLength() { // in byte
            //Log.d(TAG, "native on get max frame length callback");
            return ((videoWidth * videoHeight * 3) >> 1); //YUV420 plain
        }

        @Override
        public int onGetFrameData(ByteBuffer buffer) {
            //Log.d(TAG, "native on onGetFrameData data callback");
            synchronized (videoLock) {
                videoBuffer.rewind();
                if(buffer.capacity() == (outputWidth * outputHeight * 3 / 2)) {
                    buffer.rewind();
                    int startX = (videoWidth - outputWidth) / 2;
                    int startY = (videoHeight - outputHeight) / 2;
                    byte [] croppedImage = cropNV21(videoBuffer.array(), videoWidth, videoHeight,
                            new Rect(startX, startY, startX+outputWidth, startY+outputHeight));
                    //Log.d(TAG, "video frame cropped : " + croppedImage.length);
                    buffer.put(croppedImage);
                }
                return buffer.capacity();
            }
        }
    };

    private native void setOnVideoReaderCallback(VideoReaderCallback callback);

    @SuppressWarnings("deprecation")
    private final Camera.PreviewCallback previewCallback = new Camera.PreviewCallback() {

        public void onPreviewFrame(byte[] _data, Camera _camera) {
            //Log.v(TAG, "video frame is available " + started);
            if(started){
                if(videoBuffer != null && _data != null){
                    frameCounter++;
                    synchronized (videoLock) {
                        //Log.v(TAG, "video frame is available " + frameCounter);
                        videoBuffer.rewind();
                        videoBuffer.put(_data);
                    }
                    // camera preview frame is available
                    if(cameraPreviewListener != null) {
                        cameraPreviewListener.onPreviewFrame(LocalVideoReader.this, _data);
                    }
                }
                if (cameraPreviewView != null) {
                    cameraPreviewView.getCamera()
                            .addCallbackBuffer(_data == null ? cameraCallbackBuffer.array() : _data);
                }
            }
        }
    };

    private final CameraTexturePreview.OnTextureChangedListener textureChangedListener
            = new CameraTexturePreview.OnTextureChangedListener() {

        @Override
        public void onAvailable(CameraTexturePreview preview, int width, int height) {
            videoSurfaceAvailable = true;
            if(cameraPreviewListener != null) {
                cameraPreviewListener.onSurfaceAvailable(LocalVideoReader.this);
            }
//            try{
//                CameraProducer producer = preview.getCamera();
//                if(producer != null) {
//                    //startCameraInternal(producer);
//                }
//            }
//            catch (Exception exception) {
//                Log.e(TAG, exception.toString());
//            }
        }

        @Override
        public void onSizeChanged(CameraTexturePreview preview, int width, int height) {
            videoSurfaceAvailable = true;
            try{
                CameraProducer producer = preview.getCamera();
                if(producer != null) {
                    // start the video if not started
                    startCameraInternal(producer);
                }
            }
            catch (Exception exception) {
                Log.e(TAG, exception.toString());
            }
        }

        @Override
        public void onDestroyed(CameraTexturePreview preview) {
            videoSurfaceAvailable = false;
            try{
                CameraProducer producer = preview.getCamera();
                if(producer != null) {
                    producer.releaseCamera();
                }
            }
            catch (Exception exception) {
                Log.e(TAG, exception.toString());
            }
            Log.d(TAG, "Camera Texture Preview Destroyed");
        }
    };

    public LocalVideoReader(int width, int height) {
        videoWidth = width;
        videoHeight = height;
    }

    public void registerCallbackNow() {
        Log.d(TAG, "registering video reader callback");
        //setOnVideoReaderCallback(mNativeCallback);
        try {
            Log.d(TAG, "registering video reader callback");
            setOnVideoReaderCallback(mNativeCallback);
            Log.d(TAG, "✅ callback registered to native");
        } catch (Throwable t) {
            Log.e(TAG, "❌ Failed to register video reader callback", t);
        }
    }

    public boolean isCameraRunning() {
        return (cameraPreviewView != null
                && cameraPreviewView.getCamera() != null);
    }

    public int getVideoWidth() {
        //Log.d(TAG, "getting video width = " + videoWidth);
        return videoWidth;
    }

    public int getVideoHeight() {
        //Log.d(TAG, "getting video height = " + videoHeight);
        return videoHeight;
    }

    public int getPreviewFormat() {
        if(cameraPreviewView != null
                && cameraPreviewView.getCamera() != null) {
            Camera camera = cameraPreviewView.cameraProducer.getCamera();
            Camera.Parameters parameters = camera.getParameters();
            return parameters.getPreviewFormat();
        }
        return ImageFormat.NV21;
    }

    public int getOutputWidth() {
        //Log.d(TAG, "getting output width = " + outputWidth);
        return outputWidth;
    }

    public int getOutputHeight() {
        //Log.d(TAG, "getting output height = " + outputHeight);
        return outputHeight;
    }

    private void startCameraInternal(CameraProducer cameraProducer) {
        try{
            Camera.Parameters parameters = cameraProducer.getParameters();
            final Size prevSize = cameraProducer.getCameraBestPreviewSize(outputWidth, outputHeight);
            parameters.setPreviewSize(prevSize.getWidth(), prevSize.getHeight());
            parameters.setPictureSize(prevSize.getWidth(), prevSize.getHeight());
            cameraProducer.setParameters(parameters);

            if((videoWidth != prevSize.getWidth() || videoHeight != prevSize.getHeight())){
                videoWidth = prevSize.getWidth();
                videoHeight = prevSize.getHeight();
            }
            // allocate buffer
            videoBufSize = (videoWidth * videoHeight * 3) >> 1;
            videoBuffer = ByteBuffer.allocateDirect(videoBufSize);
            Log.d(TAG, String.format(Locale.getDefault(),
                    "setPreviewSize [%d x %d] / videoFrame = %dkB",
                    videoWidth, videoHeight, videoBufSize/1024));

            // Callback Buffers
            cameraCallbackBuffer = ByteBuffer.allocate(videoBufSize);
            for(int i=0; i<CALL_BACK_BUFFERS_COUNT; i++){
                cameraProducer.addCallbackBuffer(new byte[videoBufSize]);
            }

            try{
                cameraProducer.startPreview();
                Log.d(TAG, "Camera Preview Started.....");
                started = true;
                if(cameraPreviewListener != null) {
                    cameraPreviewListener.onPreviewStarted(this);
                }
            }
            catch (Exception e) {
                Log.e(TAG, e.toString());
                started = false;
            }

        } catch(Exception e){
            Log.e(TAG, e.toString());
        }
    }

    public boolean startPreview() {
        if(cameraPreviewView != null && videoSurfaceAvailable) {
            startCameraInternal(cameraPreviewView.getCamera());
            return true;
        }
        Log.e(TAG, "video surface is not available yet");
        return false;
    }

    public View createPreviewWithCallback(Context context, Camera.PreviewCallback callback) {
        if(cameraPreviewView == null && context != null) {
            cameraPreviewView = new CameraTexturePreview(context,
                    videoWidth, videoHeight, videoFps, callback, textureChangedListener);
        }
        if (cameraPreviewView != null) {
            cameraPreviewView.setVisibility(View.VISIBLE);
            cameraPreviewView.bringToFront();
        }
        return cameraPreviewView;
    }

    public View createPreview(Context context){
        if(cameraPreviewView == null && context != null) {
            cameraPreviewView = new CameraTexturePreview(context,
                    videoWidth, videoHeight, videoFps, previewCallback, textureChangedListener);
        }
        if (cameraPreviewView != null) {
            cameraPreviewView.setVisibility(View.VISIBLE);
            cameraPreviewView.bringToFront();
        }
        return cameraPreviewView;
    }

    public void destroyPreview() {
        /*
        if(cameraPreviewView != null) {
            try {
                CameraProducer camera = cameraPreviewView.getCamera();
                if (camera != null) {
                    camera.stopPreview();
                    Log.d(TAG, "Camera stopped and released.");
                } else {
                    Log.w(TAG, "Camera is null. Cannot stop preview.");
                }
            } catch (IllegalStateException e) {
                Log.e(TAG, "stopPreview: IllegalStateException", e);
            } catch (Exception e) {
                Log.e(TAG, "stopPreview: unexpected error", e);
            }

            cameraPreviewView.setVisibility(View.INVISIBLE);
            cameraPreviewView = null;
            started = false;
            Log.d(TAG, "Camera Preview Destroyed.....");
        }
        if(cameraPreviewListener != null) {
            cameraPreviewListener.onPreviewStopped(this);
        }
        */
        // 메인스레드 보장 (필드 추가 없이)
        if (Looper.myLooper() != Looper.getMainLooper()) {
            new Handler(Looper.getMainLooper()).post(this::destroyPreview);
            return;
        }

        // 스냅샷(동시성/널 안전)
        final CameraTexturePreview view = cameraPreviewView;

        if (view == null) {
            Log.w(TAG, "destroyPreview(): cameraPreviewView is null (already destroyed?)");
            // 리스너는 한 번 더 알려줘도 무해하도록 try-catch
            if (cameraPreviewListener != null) {
                try { cameraPreviewListener.onPreviewStopped(this); } catch (Throwable t) { Log.e(TAG, "onPreviewStopped error", t); }
            }
            return;
        }

        try {
            CameraProducer camera = view.getCamera();
            if (camera != null) {
                try {
                    camera.stopPreview();
                } catch (IllegalStateException e) {
                    Log.e(TAG, "stopPreview: IllegalStateException", e);
                } catch (Exception e) {
                    Log.e(TAG, "stopPreview: unexpected error", e);
                }
                Log.d(TAG, "Camera stopped.");
            } else {
                Log.w(TAG, "Camera is null. Cannot stop preview.");
            }
        } catch (Throwable t) {
            Log.e(TAG, "getCamera()/stop error", t);
        }

        // 뷰 가시성/분리는 예외 격리
        try {
            view.setVisibility(View.GONE);
            if (view.getParent() instanceof ViewGroup) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
        } catch (Throwable t) {
            Log.e(TAG, "detach view error", t);
        }

        cameraPreviewView = null;
        started = false;
        Log.d(TAG, "Camera Preview Destroyed.");

        if (cameraPreviewListener != null) {
            try { cameraPreviewListener.onPreviewStopped(this); } catch (Throwable t) { Log.e(TAG, "onPreviewStopped error", t); }
        }





    }


    public static class CameraTexturePreview extends TextureView implements TextureView.SurfaceTextureListener {

        public interface OnTextureChangedListener {
            void onAvailable(CameraTexturePreview preview, int width, int height);
            void onSizeChanged(CameraTexturePreview preview,int width, int height);
            void onDestroyed(CameraTexturePreview preview);
        }

        private CameraProducer cameraProducer;
        private OnTextureChangedListener onTextureChangedListener;
        int cameraWidth;
        int cameraHeight;
        int cameraFps;
        Camera.PreviewCallback previewCallback;

        public CameraProducer getCamera(){
            return cameraProducer;
        }

        private Size getPreviewSize() {
            final Size prevSize = cameraProducer.getCameraBestPreviewSize(1920, 1080);
            if((cameraWidth != prevSize.getWidth() || cameraHeight != prevSize.getHeight())){
                cameraWidth = prevSize.getWidth();
                cameraHeight = prevSize.getHeight();
            }
            return new Size(cameraWidth, cameraHeight);
        }

        public CameraTexturePreview(Context context)  {
            super(context);
        }

        public CameraTexturePreview(Context context, int width, int height, int fps, Camera.PreviewCallback previewCallback, OnTextureChangedListener listener) {
            this(context);
            this.cameraWidth = width;
            this.cameraHeight = height;
            this.cameraFps = fps;
            this.previewCallback = previewCallback;
            this.onTextureChangedListener = listener;
            setSurfaceTextureListener(this);
        }


        @Override
        public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surfaceTexture, int width, int height) {
            Log.d(TAG,"########## CameraTexturePreview onSurfaceTextureAvailable() ##########");
            try {
                cameraProducer = CameraProducer.openCamera(cameraFps,
                        cameraWidth, cameraHeight, surfaceTexture, previewCallback);
                if(onTextureChangedListener != null) {
                    onTextureChangedListener.onAvailable(this, width, height);
                }
            } catch (Exception exception) {
                Log.e(TAG, exception.toString());
            }
        }

        @Override
        public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture surfaceTexture, int width, int height) {
            Log.d(TAG,"########## ProxyCameraTexturePreview onSurfaceTextureSizeChanged() ##########");
            if(onTextureChangedListener != null) {
                onTextureChangedListener.onSizeChanged(this, width, height);
            }
        }

        @Override
        public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surfaceTexture) {
            Log.d(TAG,"########## ProxyCameraTexturePreview onSurfaceTextureDestroyed() ##########");
            setSurfaceTextureListener(null);
            if(onTextureChangedListener != null) {
                onTextureChangedListener.onDestroyed(this);
            }
            return false;
        }

        @Override
        public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surfaceTexture) {

        }
    }
}
