package com.pluto.hn.home.commonlib.helper;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.ImageFormat;
import android.hardware.camera2.*;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.Size;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicBoolean;

/** Ultra-short, API 21+ : open → capture one JPEG → close (Handler only) */
public final class QuickStillCapture {
    private static final String TAG = "QuickStill";

    public interface Callback { void onSuccess(File f); void onError(Exception e); }

    public static void captureOne(
            @NonNull Context ctx,
            int cameraIndex,
            @NonNull File outFile,
            int jpegQuality /*60~100*/,
            @NonNull Callback cb
    ) {
        new QuickStillCapture(ctx.getApplicationContext(), cameraIndex,
                (byte)Math.max(60, Math.min(100, jpegQuality)), outFile, cb).start();
    }

    // ---- instance ----
    private final Context app;
    private final int camIdx;
    private final byte jpegQ;
    private final File out;
    private final Callback cb;

    private final Handler main = new Handler(Looper.getMainLooper());

    private CameraManager cm;
    private String cameraId;
    private CameraDevice camera;
    private CameraCaptureSession session;
    private ImageReader irJpeg;
    private Size jpegSize;

    private final AtomicBoolean delivered = new AtomicBoolean(false);
    private volatile boolean wantError = false;
    private volatile Exception error;
    private volatile boolean sessionClosed = false, cameraClosed = false;

    private QuickStillCapture(Context app, int camIdx, byte jpegQ, File out, Callback cb) {
        this.app = app; this.camIdx = camIdx; this.jpegQ = jpegQ; this.out = out; this.cb = cb;
    }

    private void start() {
        try {
            if (ContextCompat.checkSelfPermission(app, Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                fail(new SecurityException("CAMERA permission missing")); return;
            }
            cm = (CameraManager) app.getSystemService(Context.CAMERA_SERVICE);
            String[] ids = cm.getCameraIdList();
            if (ids.length == 0) { fail(new RuntimeException("No camera")); return; }
            cameraId = ids[Math.max(0, Math.min(camIdx, ids.length - 1))];

            // Pick JPEG size: prefer 4:3 max, else max
            CameraCharacteristics cc = cm.getCameraCharacteristics(cameraId);
            StreamConfigurationMap map = cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (map == null) { fail(new RuntimeException("No stream config")); return; }
            Size[] jpegSizes = map.getOutputSizes(ImageFormat.JPEG);
            if (jpegSizes == null || jpegSizes.length == 0) { fail(new RuntimeException("No JPEG sizes")); return; }
            jpegSize = Arrays.stream(jpegSizes)
                    .filter(s -> Math.abs((s.getWidth()/(float)s.getHeight()) - (4f/3f)) < 0.06f)
                    .max(Comparator.comparingInt(s -> s.getWidth()*s.getHeight()))
                    .orElse(Arrays.stream(jpegSizes).max(Comparator.comparingInt(s -> s.getWidth()*s.getHeight())).get());
            Log.i(TAG, "JPEG="+jpegSize.getWidth()+"x"+jpegSize.getHeight());

            // JPEG reader (queue=1) — Handler 오버로드 사용
            irJpeg = ImageReader.newInstance(jpegSize.getWidth(), jpegSize.getHeight(), ImageFormat.JPEG, 1);
            irJpeg.setOnImageAvailableListener(reader -> {
                Image img = reader.acquireLatestImage();
                if (img == null) return;
                try (Image im = img; FileOutputStream fos = new FileOutputStream(out)) {
                    ByteBuffer buf = im.getPlanes()[0].getBuffer();
                    byte[] data = new byte[buf.remaining()];
                    buf.get(data);
                    fos.write(data);
                    Log.i(TAG, "Saved: "+out.getAbsolutePath()+" ("+data.length+"B)");
                    beginCloseAndMaybeDeliver(null);
                } catch (Exception e) {
                    beginCloseAndMaybeDeliver(e);
                }
            }, main);

            // openCamera — Handler 오버로드 사용
            cm.openCamera(cameraId, new CameraDevice.StateCallback() {
                @Override public void onOpened(@NonNull CameraDevice c) { camera = c; createSession(); }
                @Override public void onDisconnected(@NonNull CameraDevice c) { fail(new RuntimeException("onDisconnected")); }
                @Override public void onError(@NonNull CameraDevice c, int error) { fail(new RuntimeException("Camera error="+error)); }
                @Override public void onClosed(@NonNull CameraDevice c) { cameraClosed = true; maybeDeliver(); }
            }, main);

        } catch (Exception e) { fail(e); }
    }

    private void createSession() {
        try {
            CameraCaptureSession.StateCallback scb = new CameraCaptureSession.StateCallback() {
                @Override public void onConfigured(@NonNull CameraCaptureSession s) { session = s; shoot(); }
                @Override public void onConfigureFailed(@NonNull CameraCaptureSession s) { fail(new RuntimeException("Session configure failed")); }
                @Override public void onClosed(@NonNull CameraCaptureSession s) { sessionClosed = true; maybeDeliver(); }
            };
            // Handler 오버로드 (API 21+)
            session = null;
            camera.createCaptureSession(Arrays.asList(irJpeg.getSurface()), scb, main);
        } catch (Exception e) { fail(e); }
    }

    private void shoot() {
        try {
            CaptureRequest.Builder still = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            still.addTarget(irJpeg.getSurface());
            still.set(CaptureRequest.JPEG_QUALITY, jpegQ);
            still.set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO);
            still.set(CaptureRequest.CONTROL_AF_MODE, CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            still.set(CaptureRequest.CONTROL_AE_MODE, CameraMetadata.CONTROL_AE_MODE_ON);
            Integer orient = computeJpegOrientation();
            if (orient != null) still.set(CaptureRequest.JPEG_ORIENTATION, orient);

            // null 핸들러 → 세션 생성 시 전달한 same handler/executor 사용. 여기선 main으로 콜백됨.
            session.capture(still.build(), new CameraCaptureSession.CaptureCallback() {
                @Override public void onCaptureFailed(@NonNull CameraCaptureSession s, @NonNull CaptureRequest r, @NonNull CaptureFailure f) {
                    beginCloseAndMaybeDeliver(new RuntimeException("capture failed: "+f.getReason()));
                }
            }, null);
        } catch (Exception e) { beginCloseAndMaybeDeliver(e); }
    }

    private Integer computeJpegOrientation() {
        try {
            CameraCharacteristics c = cm.getCameraCharacteristics(cameraId);
            Integer sensor = c.get(CameraCharacteristics.SENSOR_ORIENTATION);
            Integer facing = c.get(CameraCharacteristics.LENS_FACING);
            int rot = 0;
            try {
                WindowManager wm = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
                int r = wm.getDefaultDisplay().getRotation();
                rot = (r==1?90:(r==2?180:(r==3?270:0)));
            } catch (Exception ignored) {}
            if (sensor==null || facing==null) return 0;
            return (facing==CameraCharacteristics.LENS_FACING_FRONT) ? (sensor + rot) % 360
                    : (sensor - rot + 360) % 360;
        } catch (Exception e) { return 0; }
    }

    private void beginCloseAndMaybeDeliver(Exception e) {
        if (e != null) { wantError = true; error = e; }
        try { if (session != null) { session.stopRepeating(); } } catch (Exception ignored) {}
        try { if (session != null) { session.abortCaptures(); } } catch (Exception ignored) {}
        try { if (session != null) { session.close(); } } catch (Exception ignored) {}
        // 일부 벤더 회피: 세션 close를 먼저, 카메라는 살짝 늦게 닫기
        main.postDelayed(() -> { try { if (camera != null) camera.close(); } catch (Exception ignored) {} maybeDeliver(); }, 50);
        // 최후 fallback: 1초 후에도 세션이 안 닫히면 강제 전달
        main.postDelayed(() -> { if (!sessionClosed) sessionClosed = true; maybeDeliver(); }, 1000);
    }

    private void maybeDeliver() {
        if (delivered.get()) return;
        if (!(sessionClosed && cameraClosed)) return;

        delivered.set(true);
        try { if (irJpeg != null) { irJpeg.close(); irJpeg = null; } } catch (Exception ignored) {}
        session = null; camera = null;

        try {
            if (!wantError) cb.onSuccess(out);
            else cb.onError(error != null ? error : new RuntimeException("unknown error"));
        } catch (Exception ignored) {}
    }

    private void fail(Exception e) {
        Log.e(TAG, "fail: "+e.getMessage(), e);
        beginCloseAndMaybeDeliver(e);
    }
}
