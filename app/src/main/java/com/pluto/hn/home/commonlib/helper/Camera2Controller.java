package com.pluto.hn.home.commonlib.helper;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CameraMetadata;
import android.hardware.camera2.CaptureFailure;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.ExtensionSessionConfiguration;
import android.hardware.camera2.params.OutputConfiguration;
import android.hardware.camera2.params.SessionConfiguration;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.AudioManager;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import android.util.Size;
import android.view.Surface;
import android.view.TextureView;

import androidx.annotation.NonNull;
import androidx.core.util.Preconditions;

import com.pluto.hn.home.commonlib.utils.SystemInfo;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

public class Camera2Controller {

    private static final String TAG = Camera2Controller.class.getSimpleName();

    private final int RECORDER_IDLE = 0;
    private final int RECORDER_PREPARED = 1;
    private final int RECORDER_RECORDING = 2;
    private final int RECORDER_DONE = 3;
    private final int ENCODE_BITRATE = 1024000;

    private CameraDevice myCamera;
    private CameraManager cameraManager;
    private AudioManager audioManager;
    private String cameraId;
    private Size previewSize;
    private CameraCaptureSession cameraSession;
    private CaptureRequest.Builder captureRequestBuilder;
    private ImageReader imageReader;
    private HandlerThread backgroundHandlerThread;
    private Handler backgroundHandler;
    private List<OutputConfiguration> outputConfigurationList;

    private boolean enableRecording;
    private boolean enableAudioRecord = true;
    private MediaRecorder mediaRecorder;
    private int recorderState = RECORDER_IDLE;
    private int recordingDuration;

    private TextureView primaryVideoSink;
    private Camera2GLPreview secondaryVideoSink;

    //TODO: change default value
    private long exposureTime = 50;
    private long startingTime;
    private int frames;
    private float fps;

    public interface Camera2CallBackListener {
        void onCameraOpened(Camera2Controller controller);
        void onCameraClosed(Camera2Controller controller, int error);
        void onPreviewStarted(Camera2Controller controller);
        void onPreviewStopped(Camera2Controller controller);
    }
    private Camera2CallBackListener callBackListener;
    public void setOnCallBackListener(Camera2CallBackListener listener) {
        callBackListener = listener;
    }

    public interface CaptureResultListener {
        void onCaptureFinished(Camera2Controller controller, boolean result);
    }
    private CaptureResultListener captureResultListener;

    public static class HandlerExecutor implements Executor {
        private final Handler mHandler;
        @SuppressLint("RestrictedApi")
        public HandlerExecutor(@NonNull Handler handler) {
            mHandler = Preconditions.checkNotNull(handler);
        }
        @Override
        public void execute(Runnable command) {
            if (!mHandler.post(command)) {
                throw new RejectedExecutionException(mHandler + " is shutting down");
            }
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////
    private final CameraDevice.StateCallback cameraStateCallback
            = new CameraDevice.StateCallback() {
        @Override
        public void onOpened(@NonNull CameraDevice cameraDevice) {
            myCamera = cameraDevice;
            try {
                startPreviewInternal();
                if(callBackListener != null) {
                    callBackListener.onCameraOpened(Camera2Controller.this);
                }
            }
            catch(NullPointerException e) {
                e.printStackTrace();
            }
        }

        @Override
        public void onDisconnected(@NonNull CameraDevice cameraDevice) {
            myCamera.close();
            if(callBackListener != null) {
                callBackListener.onCameraClosed(Camera2Controller.this, 0);
            }
        }

        @Override
        public void onError(@NonNull CameraDevice cameraDevice, int i) {
            myCamera.close();
            if(callBackListener != null) {
                callBackListener.onCameraClosed(Camera2Controller.this, i);
            }
        }
    };

    ////////////////////////////////////////////////////////////////////////////////////////////////
    private final ImageReader.OnImageAvailableListener onImageAvailableListener
            = new ImageReader.OnImageAvailableListener() {
        @Override
        public void onImageAvailable(ImageReader imageReader) {
            Image image = imageReader.acquireLatestImage();
            if (image != null) {
                // YUV 데이터 추출
                ByteBuffer yBuffer = image.getPlanes()[0].getBuffer();
                ByteBuffer uBuffer = image.getPlanes()[1].getBuffer();
                ByteBuffer vBuffer = image.getPlanes()[2].getBuffer();

                // YUV 데이터 활용
                // ...
                Log.d(TAG, "YUV image is available now...");

                image.close();
            }
        }
    };
    ////////////////////////////////////////////////////////////////////////////////////////////////
    private final CameraCaptureSession.CaptureCallback pictureTakingCallback
            = new CameraCaptureSession.CaptureCallback() {
        @Override
        public void onCaptureCompleted(@NonNull CameraCaptureSession session,
                                       @NonNull CaptureRequest request,
                                       @NonNull TotalCaptureResult result) {
            //Toast.makeText(LauncherApp.getInstance(), "taking picture completed", Toast.LENGTH_SHORT).show();
            super.onCaptureCompleted(session, request, result);
            if(captureResultListener != null) {
                captureResultListener.onCaptureFinished(Camera2Controller.this, true);
            }
            startPreviewInternal();
        }

        @Override
        public void onCaptureFailed(@NonNull CameraCaptureSession session,
                                    @NonNull CaptureRequest request,
                                    @NonNull CaptureFailure failure) {
            //Toast.makeText(LauncherApp.getInstance(), "taking picture failed", Toast.LENGTH_SHORT).show();
            super.onCaptureFailed(session, request, failure);
            if(captureResultListener != null) {
                captureResultListener.onCaptureFinished(Camera2Controller.this, false);
            }
            startPreviewInternal();
        }
    };
    ////////////////////////////////////////////////////////////////////////////////////////////////
    private final CameraCaptureSession.CaptureCallback previewCallback
            = new CameraCaptureSession.CaptureCallback() {
        @Override
        public void onCaptureCompleted(@NonNull CameraCaptureSession session,
                                       @NonNull CaptureRequest request,
                                       @NonNull TotalCaptureResult result) {
            super.onCaptureCompleted(session, request, result);
            frames++;
            //Log.d(TAG, "displayed frames = " + frames);
            if(startingTime == 0) {
                startingTime = System.currentTimeMillis();
                if(callBackListener != null) {
                    callBackListener.onPreviewStarted(Camera2Controller.this);
                }
            }
        }

        @Override
        public void onCaptureFailed(@NonNull CameraCaptureSession session,
                                    @NonNull CaptureRequest request,
                                    @NonNull CaptureFailure failure) {
            super.onCaptureFailed(session, request, failure);
        }
    };


    private final static boolean PREFER_MAX_SIZE = false;
    public Size getCameraBestPreviewSize(CameraCharacteristics characteristics, int width, int height) {
        StreamConfigurationMap map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        if(map != null) {
            Size[] sizesForStream = map.getOutputSizes(SurfaceTexture.class);
            if(PREFER_MAX_SIZE) {
                Size maxSize = new Size(width, height);
                int maxScore = 0;
                for (Size size : sizesForStream) {
                    final int score = Math.abs(size.getWidth() + width) + Math.abs(size.getHeight() + height);
                    Log.d(TAG, "found the best size yet: [" + size.getWidth() + "x" + size.getHeight() + "] vs [" + width + "x" + height + "]");
                    if (maxScore < score) {
                        maxScore = score;
                        maxSize = size;
                    }
                }
                return maxSize;
            } else {
                // find the closest size!!!
                Size minSize = new Size(width, height);
                int minScore = Integer.MAX_VALUE;
                for (Size size : sizesForStream) {
                    final int score = Math.abs(size.getWidth() - width) + Math.abs(size.getHeight() - height);
                    Log.d(TAG, "found the best size yet: [" + size.getWidth() + "x" + size.getHeight() + "] vs [" + width + "x" + height + "]");
                    if (minScore > score) {
                        minScore = score;
                        minSize = size;
                    }
                }
                return minSize;
            }
        }

        return null;
    }


    public static Camera2Controller createInstance(Context context, int cameraIndex, int width, int height,
                                            String recordingPath, int recordingDuration, boolean hasAudio) throws CameraAccessException {
        return new Camera2Controller(context, cameraIndex, width, height, recordingPath, recordingDuration, hasAudio);
    }

    public static Camera2Controller createInstance(Context context, int cameraIndex, int width, int height, boolean hasAudio) throws CameraAccessException {
        return new Camera2Controller(context, cameraIndex, width, height, "", 0, hasAudio);
    }
    ////////////////////////////////////////////////////////////////////////////////////////////////
    protected Camera2Controller(Context context, int cameraIndex, int width, int height,
                                String recordingPath, int recordingDuration, boolean audioRec) throws CameraAccessException  {
        cameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
        if (cameraManager == null) {
            Log.e(TAG, "cannot find camera manager");
            return;
        }
        int userValue = (int)SettingsHelper.get(SettingsHelper.ADMIN__CAMERA_WHITE_BALANCE, 50);
        exposureTime = SettingsHelper.calculateExposureTime(userValue);
        audioManager = (AudioManager)context.getSystemService(Context.AUDIO_SERVICE);
        try {
            cameraId = "not found";
            int index = 0;
            String[] cameraIds = cameraManager.getCameraIdList();
            for (String id : cameraIds) {
                Log.d(TAG, "found camera id -> " + id);
                if (index == cameraIndex) {
                    cameraId = id;
                    break;
                }
                index++;
            }
            if(cameraId.compareTo("not found") != 0) {
                Log.d(TAG, index + "/" + cameraIds.length + ". try to get camera id(" + cameraId + ") characteristic ");
                CameraCharacteristics characteristics;
                characteristics = cameraManager.getCameraCharacteristics(cameraId);
                previewSize = getCameraBestPreviewSize(characteristics, width, height);
                Log.d(TAG, index + ". camera id = " + cameraId + ", output size = "
                        + previewSize.getWidth() + "x" + previewSize.getHeight());
                Integer isFacing = characteristics.get(CameraCharacteristics.LENS_FACING);
                Log.d(TAG, index + ". camera id = " + cameraId + ", is facing = " + isFacing);

//                imageReader = ImageReader.newInstance(previewSize.getWidth(), previewSize.getHeight(),
//                        ImageFormat.YUV_420_888, 4);
//                imageReader.setOnImageAvailableListener(onImageAvailableListener, backgroundHandler);

                if(!recordingPath.isEmpty() && recordingDuration > 0) {
                    if (!SystemInfo.isEmulator()) {
                        // too slow ????? on Mac os
                        enableRecording = prepareRecording(context, recordingPath, recordingDuration, audioRec);
                    } else {
                        enableRecording = false;
                    }
                }
            } else {
                Log.e(TAG, "camera not found => " + cameraIndex);
                enableRecording = false;
                cameraId = null;
            }
        } catch (CameraAccessException e) {
            e.printStackTrace();
            throw e;
        }

        startBackgroundThread();
    }

    private boolean prepareRecording(Context context, String path, int duration, boolean audioRec) {
        try {
            if(recorderState == RECORDER_IDLE) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    mediaRecorder = new MediaRecorder(context);
                } else {
                    mediaRecorder = new MediaRecorder();
                }
                try {
                    enableAudioRecord = audioRec;
                    if(enableAudioRecord) {
                        mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
                    }
                    mediaRecorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
                    mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                    ///////////////// call belows after setOutputFormat //////////////////
                    if(enableAudioRecord) {
                        mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                        mediaRecorder.setAudioSamplingRate(16000);
                        mediaRecorder.setAudioChannels(2);
                    }
                    mediaRecorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264); //MPEG_4_SP not working
                    mediaRecorder.setVideoSize(previewSize.getWidth(), previewSize.getHeight());
                    mediaRecorder.setVideoEncodingProfileLevel(H264MediaCodec.getDefaultEncoderProfile(),
                            H264MediaCodec.getDefaultEncoderLevel());
                    mediaRecorder.setVideoEncodingProfileLevel(H264MediaCodec.ProfilesTypes.OMX_VIDEO_AVCProfileBaseline.getValue(),
                            H264MediaCodec.LevelTypes.OMX_VIDEO_AVCLevel41.getValue());
                    mediaRecorder.setVideoFrameRate(30);
                    mediaRecorder.setVideoEncodingBitRate(ENCODE_BITRATE);
                    mediaRecorder.setOutputFile(path);
                    this.recordingDuration = duration;
                    mediaRecorder.prepare();
                    recorderState = RECORDER_PREPARED;
                } catch (Exception e) {
                    e.printStackTrace();
                    mediaRecorder.release();
                    recorderState = RECORDER_IDLE;
                }
            }
        }
        catch(IllegalArgumentException e) {
            e.printStackTrace();
        }
        return (recorderState == RECORDER_PREPARED);
    }

    private boolean isInvalid() {
        if (cameraManager == null) {
            Log.e(TAG, "camera manager not created");
            return true;
        }
        if (cameraId == null) {
            Log.e(TAG, "camera id not found");
            return true;
        }
        if (previewSize == null) {
            Log.e(TAG, "preview size is not set");
            return true;
        }
        return false;
    }

    private void textureViewRotation() {
        if(SystemInfo.isEmulator()) {
            int viewWidth = primaryVideoSink.getWidth();
            int viewHeight = primaryVideoSink.getHeight();
            Matrix matrix = new Matrix();
            matrix.reset();
            int px = viewWidth / 2;
            int py = viewHeight / 2;
            matrix.postRotate(270, px, py);
            float ratio = (float) viewHeight / viewWidth;
            matrix.postScale(1 / ratio, ratio, px, py);
            primaryVideoSink.setTransform(matrix);
        }
    }

    @SuppressLint("MissingPermission")
    public void startPreview(final TextureView videoSink) {
        if (isInvalid()) return;
        try {
            primaryVideoSink = videoSink;
            textureViewRotation();
            SurfaceTexture texture = primaryVideoSink.getSurfaceTexture();
            if(texture == null) {
                Log.e(TAG, "cannot get texture instance");
                return;
            }
            cameraManager.openCamera(cameraId, cameraStateCallback, backgroundHandler);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    public void takePicture(CaptureResultListener listener) {
        //TODO: check this method
        if (isInvalid()) return;
        try {
            captureResultListener = listener;
            CaptureRequest.Builder builder =
                    myCamera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            if(imageReader != null)
                captureRequestBuilder.addTarget(imageReader.getSurface());
            cameraSession.capture(builder.build(), pictureTakingCallback, null);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }


    public void stopPreview() {
        if (isInvalid()) return;
        if(secondaryVideoSink != null) {
            secondaryVideoSink.onPause();
        }
        //fpsChecker.removeCallbacksAndMessages(null);
        stopRecording();
        try {
            cameraSession.stopRepeating();
            cameraSession.close();
            Log.d(TAG, "camera session closed");
        } catch (Exception ignored) {}
        try {
            myCamera.close();
            Log.d(TAG, "camera closed");
        } catch (Exception ignored) {}
        stopBackgroundThread();

    }

    private void stopCameraSession() {
        if(secondaryVideoSink != null) {
            secondaryVideoSink.onPause();
        }
        //fpsChecker.removeCallbacksAndMessages(null);
        stopRecording();
        try {
            cameraSession.stopRepeating();
            cameraSession.close();
            Log.d(TAG, "camera session closed");
        } catch (Exception ignored) {}
    }

    public boolean isRecordingReady() {
        return (recorderState == RECORDER_PREPARED);
    }

    public boolean isRecording() {
        return (recorderState == RECORDER_RECORDING);
    }

    public synchronized void startRecording() {
        if(enableRecording) {
            startRecordingInternal();
        }
    }

    public CameraManager getCameraManager() {
        return cameraManager;
    }

    public synchronized void stopRecording() {
        if(mediaRecorder != null) {
            try {
                mediaRecorder.stop();
                mediaRecorder.reset();
            }
            catch(RuntimeException ignored) {}
            mediaRecorder.release();
            mediaRecorder = null;
            recorderState = RECORDER_DONE;
            //CallStackService.setAudioManagerNormalMode();
            Log.d(TAG, "camera session recording stopped");
        }
    }

    public synchronized void pauseRecording() {
        if(mediaRecorder != null &&
                (recorderState == RECORDER_RECORDING)) {
            try {
                recorderState = RECORDER_PREPARED;
                mediaRecorder.pause();
                Log.d(TAG, "camera session recording paused");
            } catch (IllegalStateException e) {
                e.printStackTrace();
                mediaRecorder.release();
                mediaRecorder = null;
                recorderState = RECORDER_IDLE;
            }
        }
    }

    public synchronized void resumeRecording() {
        if(mediaRecorder != null &&
                (recorderState == RECORDER_PREPARED)) {
            try {
                mediaRecorder.resume();
                recorderState = RECORDER_RECORDING;
            } catch (IllegalStateException e) {
                e.printStackTrace();
                mediaRecorder.release();
                mediaRecorder = null;
                recorderState = RECORDER_IDLE;
            }
        }
    }

    private void startRecordingInternal() {
        if(mediaRecorder != null &&
                (recorderState == RECORDER_PREPARED)) {
            try {
                mediaRecorder.start();
                recorderState = RECORDER_RECORDING;
                Log.d(TAG, "camera session recording started");

            } catch(IllegalStateException e) {
                e.printStackTrace();
                mediaRecorder.release();
                mediaRecorder = null;
                recorderState = RECORDER_IDLE;
            }
        }
    }

    public float getFps() {
        return fps;
    }

    public int getPreviewWidth() {
        if(previewSize == null) return 0;
        return previewSize.getWidth();
    }

    public int getPreviewHeight() {
        if(previewSize == null) return 0;
        return previewSize.getHeight();
    }

    public void setSecondaryVideoSink(Camera2GLPreview videoSink) {
        secondaryVideoSink = videoSink;
    }

    private void startPreviewInternal() throws NullPointerException {
        if (isInvalid()) return;
        if (primaryVideoSink == null) {
            Log.e(TAG, "video sink is not set");
            throw new NullPointerException("TextureView is not ready");
        }
        SurfaceTexture primaryTexture = primaryVideoSink.getSurfaceTexture();
        Surface secondarySurface = null;
        if(primaryTexture == null) {
            throw new NullPointerException("cannot get SurfaceTexture from TextureView yet");
        }
        primaryTexture.setDefaultBufferSize(previewSize.getWidth(), previewSize.getHeight());
        Surface primarySurface = new Surface(primaryTexture);
        try {
            captureRequestBuilder = myCamera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            captureRequestBuilder.addTarget(primarySurface);
            captureRequestBuilder.set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_OFF);
            captureRequestBuilder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
            // AE MODE OFF에서만 사용이 가능하다. nano seconds
            captureRequestBuilder.set(
                    CaptureRequest.SENSOR_EXPOSURE_TIME, // 각 픽셀이 빛에 노출되는 시간을 설정
                    exposureTime /* 30일때 너무 밝음 */
            );

            //captureRequestBuilder.set(CaptureRequest.SENSOR_EXPOSURE_TIME, );
            if (imageReader != null)
                captureRequestBuilder.addTarget(imageReader.getSurface());
            if (secondaryVideoSink != null) {
                secondaryVideoSink.setFrameSize(previewSize.getWidth(), previewSize.getHeight());
                SurfaceTexture secondaryTexture = secondaryVideoSink.getSurfaceTexture();
                if (secondaryTexture != null) {
                    secondarySurface = new Surface(secondaryTexture);
                    captureRequestBuilder.addTarget(secondarySurface);
                }
            }
            if (recorderState == RECORDER_PREPARED) {
                captureRequestBuilder.addTarget(mediaRecorder.getSurface());
            }
            //captureRequestBuilder.set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO);
        } catch (ArithmeticException e) {
            Log.e(TAG, "exposure time is too large",e);
        } catch (CameraAccessException e) {
            Log.e(TAG, "cannot create capture request",e);
        }

        try {
            List<Surface> surfaceList = new ArrayList<>();
            surfaceList.add(primarySurface);
            if(secondarySurface != null) {
                surfaceList.add(secondarySurface);
            }
            if(recorderState == RECORDER_PREPARED) {
                surfaceList.add(mediaRecorder.getSurface());
            }
            if(imageReader != null)
                surfaceList.add(imageReader.getSurface());

            outputConfigurationList  = new ArrayList<>();
            for(Surface surface : surfaceList) {
                outputConfigurationList.add(new OutputConfiguration(surface));
            }
            SessionConfiguration sessionConfiguration = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                sessionConfiguration = new SessionConfiguration(
                        SessionConfiguration.SESSION_REGULAR,
                        outputConfigurationList,
                        new HandlerExecutor(backgroundHandler), new CameraCaptureSession.StateCallback() {
                    @Override
                    public void onConfigured(@NonNull CameraCaptureSession cameraCaptureSession) {
                        cameraSession = cameraCaptureSession;
                        updatePreviewInternal();
                    }

                    @Override
                    public void onConfigureFailed(@NonNull CameraCaptureSession cameraCaptureSession) {

                    }
                });
                myCamera.createCaptureSession(sessionConfiguration);
            }
        } catch (CameraAccessException | RejectedExecutionException e) {
            e.printStackTrace();
        }
    }

    private void updatePreviewInternal() {
        try {
            cameraSession.setRepeatingRequest(captureRequestBuilder.build(),
                    previewCallback, backgroundHandler);
            startRecordingInternal();
        }catch(CameraAccessException | IllegalStateException e) {
            e.printStackTrace();
        }
    }

    private final Runnable restartCameraSession = () -> {
        stopCameraSession();
        startPreviewInternal();
    };

    public void changeExposureTime(long exposureTime) {
        if(this.exposureTime != exposureTime) {
            this.exposureTime = exposureTime;
            backgroundHandler.removeCallbacks(restartCameraSession);
            backgroundHandler.postDelayed(restartCameraSession, 300);
        }
    }

    private void startBackgroundThread() {
        backgroundHandlerThread = new HandlerThread("Camera2PreviewThread");
        backgroundHandlerThread.start();
        backgroundHandler = new Handler(
                backgroundHandlerThread.getLooper());
    }

    private void stopBackgroundThread() {
        backgroundHandlerThread.quitSafely();
        try {
            backgroundHandlerThread.join();
            if(callBackListener != null) {
                callBackListener.onPreviewStopped(Camera2Controller.this);
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        //CallStackService.disableTvOut();
    }
}
