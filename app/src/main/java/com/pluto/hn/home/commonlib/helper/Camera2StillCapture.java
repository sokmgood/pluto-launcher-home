package com.pluto.hn.home.commonlib.helper;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.ImageFormat;
import android.hardware.camera2.*;
import android.hardware.camera2.params.OutputConfiguration;
import android.hardware.camera2.params.SessionConfiguration;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.util.Range;
import android.util.Size;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Previewless Still Capture (Main thread only)
 *
 * - 화면 프리뷰 없이 YUV ImageReader로 파이프라인을 드레인
 * - 빠른 캡처: 첫 프레임 + 짧은 3A(최대 600ms) 후 즉시 스틸
 * - 완료 콜백은 Camera/Session onClosed 이후에만 호출
 */
public final class Camera2StillCapture {
    private static final String TAG = "Camera2StillCapture";

    // -------- 튜닝 포인트 --------
    private static final boolean FAST_MODE = true;                  // true: 3A 짧게만 주고 즉시 캡처
    private static final boolean STOP_REPEATING_FOR_STILL = false;  // true: 스틸 전 stopRepeating()
    private static final long OVERALL_TIMEOUT_MS = 10_000;
    private static final long PREVIEW_START_TIMEOUT_MS = 120;       // 첫 프레임 상한
    private static final long RUN3A_TIMEOUT_MS = 600;               // FAST에서 3A 상한
    private static final long FORCE_SESSION_CLOSE_MS = 800;         // onClosed 지연 시 강제 마무리 임계
    // --------------------------------

    public interface Callback {
        void onSuccess(File file);
        void onError(Exception e);
    }

    public static void captureOne(
            @NonNull Context ctx,
            int cameraIndex,
            int reqWidth, int reqHeight,
            @NonNull File outFile,
            int jpegQuality /*60~100*/,
            @NonNull Callback cb
    ) {
        new Camera2StillCapture(
                ctx.getApplicationContext(),
                cameraIndex,
                Math.max(0, reqWidth),
                Math.max(0, reqHeight),
                outFile,
                (byte) Math.max(60, Math.min(100, jpegQuality)),
                cb
        ).start();
    }

    // ---- instance ----
    private final Context app;
    private final int cameraIndex;
    private final int reqW, reqH;
    private final File outFile;
    private final byte jpegQuality;
    private final Callback cb;

    // 메인 루퍼만 사용 (HandlerThread 없음)
    private final Handler handler = new Handler(Looper.getMainLooper());

    private CameraManager cm;
    private String cameraId;
    private CameraDevice camera;
    private CameraCaptureSession session;

    // 프리뷰 없이 파이프라인을 드레인하기 위한 소비자들
    private ImageReader irPrev;  // YUV preview drain
    private ImageReader irJpeg;  // JPEG still

    private Size jpegSize;
    private Size previewSize;

    private final AtomicBoolean done = new AtomicBoolean(false);
    private final Runnable overallTimeout = () -> fail(new RuntimeException("overall timeout " + OVERALL_TIMEOUT_MS + "ms"));

    // 완료/반납 제어
    private volatile boolean sessionClosed = false, cameraClosed = false, delivering = false;
    private Exception pendingErr = null;
    private int  deliverCheckSeq = 0;
    private long closeRequestedAtMs = 0L;
    private final Runnable deliverRecheck = new Runnable() { @Override public void run() { maybeDeliverCallback(); } };

    private Camera2StillCapture(Context app, int cameraIndex, int reqW, int reqH, File outFile, byte jpegQuality, Callback cb) {
        this.app = app;
        this.cameraIndex = cameraIndex;
        this.reqW = reqW; this.reqH = reqH;
        this.outFile = outFile;
        this.jpegQuality = jpegQuality;
        this.cb = cb;
    }

    // ---- flow ----
    private void start() {
        try {
            if (ContextCompat.checkSelfPermission(app, Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                fail(new SecurityException("CAMERA permission missing"));
                return;
            }
            cm = (CameraManager) app.getSystemService(Context.CAMERA_SERVICE);
            String[] ids = cm.getCameraIdList();
            if (ids.length == 0) { fail(new RuntimeException("No camera")); return; }
            cameraId = ids[Math.max(0, Math.min(cameraIndex, ids.length - 1))];

            CameraCharacteristics cc = cm.getCameraCharacteristics(cameraId);
            StreamConfigurationMap map = cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (map == null) { fail(new RuntimeException("No stream config map")); return; }

            // JPEG/Preview 사이즈 선택
            Size[] jpegSizes = map.getOutputSizes(ImageFormat.JPEG);
            if (jpegSizes == null || jpegSizes.length == 0) { fail(new RuntimeException("No JPEG sizes")); return; }
            jpegSize = pickJpegSizeFast(jpegSizes, reqW, reqH);

            Size[] prevSizes = map.getOutputSizes(ImageFormat.YUV_420_888);
            if (prevSizes == null || prevSizes.length == 0) { fail(new RuntimeException("No preview(YUV) sizes")); return; }
            previewSize = pickPreviewSize(prevSizes, jpegSize);

            Log.i(TAG, "Sizes: JPEG=" + w(jpegSize) + "x" + h(jpegSize)
                    + " / PREVIEW(YUV)=" + w(previewSize) + "x" + h(previewSize));

            // JPEG 리더: 큐 최소화
            irJpeg = ImageReader.newInstance(w(jpegSize), h(jpegSize), ImageFormat.JPEG, /*maxImages*/1);
            irJpeg.setOnImageAvailableListener(reader -> {
                Image img = reader.acquireLatestImage();
                if (img == null) return;
                try {
                    ByteBuffer buf = img.getPlanes()[0].getBuffer();
                    byte[] data = new byte[buf.remaining()];
                    buf.get(data);
                    // 메인에서 파일 I/O (요청: 백그라운드 미사용)
                    try (FileOutputStream fos = new FileOutputStream(outFile)) {
                        fos.write(data);
                    }
                    Log.i(TAG, "Saved: " + outFile.getAbsolutePath() + " (" + data.length + " bytes)");
                    success();
                } catch (Exception e) {
                    fail(e);
                } finally {
                    try { img.close(); } catch (Exception ignored) {}
                }
            }, handler);

            // 프리뷰 드레인용 YUV 리더: 프레임 즉시 폐기
            irPrev = ImageReader.newInstance(w(previewSize), h(previewSize), ImageFormat.YUV_420_888, /*maxImages*/2);
            irPrev.setOnImageAvailableListener(reader -> {
                Image im = null;
                try { im = reader.acquireNextImage(); } catch (Exception ignored) {}
                if (im != null) try { im.close(); } catch (Exception ignored) {}
            }, handler);

            // 카메라 열기
            cm.openCamera(cameraId, new CameraDevice.StateCallback() {
                @Override public void onOpened(@NonNull CameraDevice c) {
                    camera = c;
                    createSession();
                }
                @Override public void onDisconnected(@NonNull CameraDevice c) { fail(new RuntimeException("onDisconnected")); }
                @Override public void onError(@NonNull CameraDevice c, int error) {
                    fail(new RuntimeException("Camera error=" + error));
                }
                @Override public void onClosed(@NonNull CameraDevice c) {
                    Log.i(TAG, "CameraDevice.onClosed()");
                    cameraClosed = true;
                    maybeDeliverCallback();
                }
            }, handler);

            handler.postDelayed(overallTimeout, OVERALL_TIMEOUT_MS);
        } catch (Exception e) {
            fail(e);
        }
    }

    private void createSession() {
        try {
            CameraCaptureSession.StateCallback scb = new CameraCaptureSession.StateCallback() {
                @Override public void onConfigured(@NonNull CameraCaptureSession s) {
                    session = s;
                    startPreviewFast();
                }
                @Override public void onConfigureFailed(@NonNull CameraCaptureSession s) {
                    fail(new RuntimeException("Session configure failed"));
                }
                @Override public void onClosed(@NonNull CameraCaptureSession s) {
                    Log.i(TAG, "Session.onClosed()");
                    sessionClosed = true;
                    maybeDeliverCallback();
                }
            };

            if (Build.VERSION.SDK_INT >= 28) {
                List<OutputConfiguration> outs = Arrays.asList(
                        new OutputConfiguration(irPrev.getSurface()),
                        new OutputConfiguration(irJpeg.getSurface())
                );
                SessionConfiguration cfg = new SessionConfiguration(
                        SessionConfiguration.SESSION_REGULAR, outs,
                        ContextCompat.getMainExecutor(app), scb
                );
                camera.createCaptureSession(cfg);
            } else {
                camera.createCaptureSession(
                        Arrays.asList(irPrev.getSurface(), irJpeg.getSurface()),
                        scb, handler
                );
            }
        } catch (CameraAccessException e) {
            fail(e);
        }
    }

    /** 프리뷰(드레인) 시작 → 첫 프레임 또는 짧은 타임아웃 → (FAST) 짧은 3A → 스틸 */
    private void startPreviewFast() {
        try {
            final CaptureRequest.Builder preview = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            preview.addTarget(irPrev.getSurface());
            applyQualityToggles(preview);
            preview.set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO);
            preview.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            preview.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
            preview.set(CaptureRequest.CONTROL_AWB_MODE, CameraMetadata.CONTROL_AWB_MODE_AUTO);
            preview.set(CaptureRequest.CONTROL_AE_ANTIBANDING_MODE, CameraMetadata.CONTROL_AE_ANTIBANDING_MODE_AUTO);
            try { preview.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new Range<>(24, 30)); } catch (Exception ignored) {}

            final CountDownLatch previewStarted = new CountDownLatch(1);
            session.setRepeatingRequest(preview.build(), new CameraCaptureSession.CaptureCallback() {
                @Override public void onCaptureCompleted(@NonNull CameraCaptureSession s, @NonNull CaptureRequest r, @NonNull TotalCaptureResult res) {
                    if (previewStarted.getCount() > 0) previewStarted.countDown();
                }
            }, handler);

            // 첫 프레임 기다림(아주 짧게)
            previewStarted.await(PREVIEW_START_TIMEOUT_MS, TimeUnit.MILLISECONDS);

            if (FAST_MODE) {
                fastCaptureWithShort3A();
            } else {
                run3AThenCapture();
            }
        } catch (Exception e) {
            fail(e);
        }
    }

    /** FAST: 3A 트리거를 최대 RUN3A_TIMEOUT_MS만 주고 즉시 스틸 */
    private void fastCaptureWithShort3A() {
        try {
            final CountDownLatch latch = new CountDownLatch(1);
            final CaptureRequest.Builder trigger = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            trigger.addTarget(irPrev.getSurface());
            trigger.set(CaptureRequest.CONTROL_AF_TRIGGER, CameraMetadata.CONTROL_AF_TRIGGER_START);
            trigger.set(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER, CameraMetadata.CONTROL_AE_PRECAPTURE_TRIGGER_START);

            session.capture(trigger.build(), new CameraCaptureSession.CaptureCallback() {
                long start = System.currentTimeMillis();
                @Override public void onCaptureProgressed(@NonNull CameraCaptureSession s, @NonNull CaptureRequest r, @NonNull CaptureResult res) {
                    if (is3AConverged(res)) latch.countDown();
                }
                @Override public void onCaptureCompleted(@NonNull CameraCaptureSession s, @NonNull CaptureRequest r, @NonNull TotalCaptureResult res) {
                    if (is3AConverged(res) || (System.currentTimeMillis() - start) > RUN3A_TIMEOUT_MS) {
                        latch.countDown();
                    }
                }
            }, handler);

            latch.await(RUN3A_TIMEOUT_MS, TimeUnit.MILLISECONDS);
            shootStill();
        } catch (Exception e) {
            // 트리거가 실패해도 찍는다.
            shootStill();
        }
    }

    /** 안정 경로: 3A 수렴을 더 기다린 다음 스틸 */
    private void run3AThenCapture() {
        try {
            final CountDownLatch latch = new CountDownLatch(1);
            final CaptureRequest.Builder trigger = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            trigger.addTarget(irPrev.getSurface());
            trigger.set(CaptureRequest.CONTROL_AF_TRIGGER, CameraMetadata.CONTROL_AF_TRIGGER_START);
            trigger.set(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER, CameraMetadata.CONTROL_AE_PRECAPTURE_TRIGGER_START);

            session.capture(trigger.build(), new CameraCaptureSession.CaptureCallback() {
                @Override public void onCaptureProgressed(@NonNull CameraCaptureSession s, @NonNull CaptureRequest r, @NonNull CaptureResult res) {
                    if (is3AConverged(res)) latch.countDown();
                }
                @Override public void onCaptureCompleted(@NonNull CameraCaptureSession s, @NonNull CaptureRequest r, @NonNull TotalCaptureResult res) {
                    if (is3AConverged(res)) latch.countDown();
                }
            }, handler);

            latch.await(1500, TimeUnit.MILLISECONDS);
            shootStill();
        } catch (Exception e) {
            fail(e);
        }
    }

    private boolean is3AConverged(CaptureResult res) {
        Integer af = res.get(CaptureResult.CONTROL_AF_STATE);
        Integer ae = res.get(CaptureResult.CONTROL_AE_STATE);
        Integer awb= res.get(CaptureResult.CONTROL_AWB_STATE);
        boolean afOk = (af != null) && (af == CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED
                || af == CaptureResult.CONTROL_AF_STATE_PASSIVE_FOCUSED);
        boolean aeOk = (ae != null) && (ae == CaptureResult.CONTROL_AE_STATE_CONVERGED
                || ae == CaptureResult.CONTROL_AE_STATE_FLASH_REQUIRED);
        boolean awbOk= (awb!= null) && (awb== CaptureResult.CONTROL_AWB_STATE_CONVERGED);
        return afOk && aeOk && awbOk;
    }

    /** 스틸 촬영 */
    private void shootStill() {
        try {
            if (STOP_REPEATING_FOR_STILL) {
                try { session.stopRepeating(); } catch (Exception ignored) {}
            }

            final CaptureRequest.Builder still = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            still.addTarget(irJpeg.getSurface());
            still.set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO);
            still.set(CaptureRequest.CONTROL_CAPTURE_INTENT, CameraMetadata.CONTROL_CAPTURE_INTENT_STILL_CAPTURE);
            still.set(CaptureRequest.JPEG_QUALITY, jpegQuality);
            try { still.set(CaptureRequest.JPEG_THUMBNAIL_SIZE, new Size(0, 0)); } catch (Exception ignored) {}

            applyQualityToggles(still);
            still.set(CaptureRequest.CONTROL_AF_MODE, CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            still.set(CaptureRequest.CONTROL_AE_MODE, CameraMetadata.CONTROL_AE_MODE_ON);
            still.set(CaptureRequest.CONTROL_AWB_MODE, CameraMetadata.CONTROL_AWB_MODE_AUTO);
            still.set(CaptureRequest.CONTROL_AE_ANTIBANDING_MODE, CameraMetadata.CONTROL_AE_ANTIBANDING_MODE_AUTO);

            Integer jpegOri = computeJpegOrientation(cameraId);
            if (jpegOri != null) still.set(CaptureRequest.JPEG_ORIENTATION, jpegOri);

            session.capture(still.build(), new CameraCaptureSession.CaptureCallback() {
                @Override public void onCaptureFailed(@NonNull CameraCaptureSession s, @NonNull CaptureRequest r, @NonNull CaptureFailure f) {
                    fail(new RuntimeException("Still capture failed: reason=" + f.getReason()));
                }
            }, handler);
        } catch (Exception e) {
            fail(e);
        }
    }

    // ---- 완료/반납까지 기다린 뒤 콜백 ----
    private void success() {
        if (!done.compareAndSet(false, true)) return;
        handler.removeCallbacks(overallTimeout);
        pendingErr = null;
        beginCloseAndMaybeDeliver();
    }

    private void fail(Exception e) {
        if (!done.compareAndSet(false, true)) return;
        handler.removeCallbacks(overallTimeout);
        Log.e(TAG, "fail: " + e.getMessage(), e);
        pendingErr = e;
        beginCloseAndMaybeDeliver();
    }

    private void beginCloseAndMaybeDeliver() {
        closeRequestedAtMs = SystemClock.elapsedRealtime();
        Log.i(TAG, "beginClose: stopping/aborting/closing. session=" + session + " camera=" + camera);
        try { if (session != null) { session.stopRepeating(); Log.i(TAG, "beginClose: stopRepeating ok"); } } catch (Exception e) { Log.w(TAG, "beginClose: stopRepeating ex", e); }
        try { if (session != null) { session.abortCaptures(); Log.i(TAG, "beginClose: abortCaptures ok"); } } catch (Exception e) { Log.w(TAG, "beginClose: abortCaptures ex", e); }
        try { if (session != null) { session.close();        Log.i(TAG, "beginClose: session.close() called"); } } catch (Exception e) { Log.w(TAG, "beginClose: session.close ex", e); }

        // 일부 기기용 회피: 세션 close 후 약간 텀을 두고 카메라 close
        handler.postDelayed(() -> {
            try { if (camera != null) { camera.close(); Log.i(TAG, "beginClose: camera.close() called"); } } catch (Exception e) { Log.w(TAG, "beginClose: camera.close ex", e); }
            maybeDeliverCallback();
        }, 50);

        // 재확인 예약
        handler.removeCallbacks(deliverRecheck);
        handler.postDelayed(deliverRecheck, 200);
    }

    private void maybeDeliverCallback() {
        final int seq = ++deliverCheckSeq;
        final long now = SystemClock.elapsedRealtime();
        final long tSinceClose = (closeRequestedAtMs == 0L) ? -1L : (now - closeRequestedAtMs);

        Log.i(TAG, String.format(
                "maybeDeliverCallback[%d] ENTER t+%dms delivering=%b sessionClosed=%b cameraClosed=%b session=%s camera=%s pendingErr=%s thread=%s",
                seq, tSinceClose, delivering, sessionClosed, cameraClosed,
                String.valueOf(session), String.valueOf(camera),
                String.valueOf(pendingErr),
                Thread.currentThread().getName()
        ));

        if (delivering) {
            Log.w(TAG, String.format("maybeDeliverCallback[%d] already delivering=true → return", seq));
            return;
        }

        // 세션 onClosed 지연 시 강제 종료 루트
        if (!(sessionClosed && cameraClosed)) {
            if (cameraClosed && !sessionClosed && tSinceClose >= FORCE_SESSION_CLOSE_MS) {
                Log.w(TAG, String.format("maybeDeliverCallback[%d] FORCE session close after %dms. Releasing outputs...", seq, tSinceClose));
                try { if (irJpeg != null) { irJpeg.close(); Log.i(TAG, "force: irJpeg.close()"); irJpeg = null; } } catch (Exception e) { Log.w(TAG, "force: irJpeg.close ex", e); }
                try { if (irPrev != null) { irPrev.close(); Log.i(TAG, "force: irPrev.close()"); irPrev = null; } } catch (Exception e) { Log.w(TAG, "force: irPrev.close ex", e); }
                sessionClosed = true; // 강제 마크
            } else {
                Log.w(TAG, String.format(
                        "maybeDeliverCallback[%d] waiting... (sessionClosed=%b, cameraClosed=%b). recheck in 200ms",
                        seq, sessionClosed, cameraClosed));
                handler.removeCallbacks(deliverRecheck);
                handler.postDelayed(deliverRecheck, 200);
                return;
            }
        }

        // 여기 오면 둘 다 닫힌 상태(또는 강제 마무리 완료)
        delivering = true;

        // 남은 리소스 안전 해제
        try { if (irJpeg != null) { Log.i(TAG, String.format("maybeDeliverCallback[%d] releasing irJpeg=%s", seq, irJpeg)); irJpeg.close(); irJpeg = null; }
        } catch (Exception ex) { Log.e(TAG, String.format("maybeDeliverCallback[%d] irJpeg.close ex", seq), ex); }
        try { if (irPrev != null) { Log.i(TAG, String.format("maybeDeliverCallback[%d] releasing irPrev=%s", seq, irPrev)); irPrev.close(); irPrev = null; }
        } catch (Exception ex) { Log.e(TAG, String.format("maybeDeliverCallback[%d] irPrev.close ex", seq), ex); }

        session = null; camera = null;

        Log.i(TAG, String.format("maybeDeliverCallback[%d] DELIVER callback (pendingErr=%s)", seq, String.valueOf(pendingErr)));
        try {
            if (pendingErr == null) {
                cb.onSuccess(outFile);
                Log.i(TAG, String.format("maybeDeliverCallback[%d] onSuccess delivered ✅", seq));
            } else {
                cb.onError(pendingErr);
                Log.i(TAG, String.format("maybeDeliverCallback[%d] onError delivered ✅ (%s)", seq, pendingErr));
            }
        } catch (Exception cbEx) {
            Log.e(TAG, String.format("maybeDeliverCallback[%d] callback threw ❌", seq), cbEx);
        }
        Log.i(TAG, String.format("maybeDeliverCallback[%d] EXIT", seq));
    }

    // ---- helpers ----

    private static int w(Size s) { return s.getWidth(); }
    private static int h(Size s) { return s.getHeight(); }

    /** 빠른 인코딩/쓰기 위해: 4:3 중 요청값 근처(또는 중간 해상도) 우선 */
    private static Size pickJpegSizeFast(Size[] sizes, int reqW, int reqH) {
        if (reqW > 0 && reqH > 0) {
            Size req = new Size(reqW, reqH);
            return Arrays.stream(sizes)
                    .filter(s -> Math.abs((s.getWidth()/(float)s.getHeight()) - (4f/3f)) < 0.06f)
                    .min(Comparator.comparingInt(s ->
                            Math.abs(s.getWidth() - req.getWidth()) + Math.abs(s.getHeight() - req.getHeight())))
                    .orElse(sizes[0]);
        }
        Size[] copy = Arrays.copyOf(sizes, sizes.length);
        Arrays.sort(copy, Comparator.comparingInt(s -> s.getWidth()*s.getHeight()));
        return copy[copy.length/2]; // median-ish
    }

    /** 프리뷰(YUV)는 JPEG 비율 근사 + 과하지 않은 크기 */
    private static Size pickPreviewSize(Size[] sizes, Size jpeg) {
        final float target = jpeg.getWidth() / (float) jpeg.getHeight();
        return Arrays.stream(sizes)
                .filter(s -> Math.abs((s.getWidth() / (float)s.getHeight()) - target) < 0.06f)
                .min(Comparator.comparingInt(s -> Math.abs((s.getWidth()*s.getHeight()) - (jpeg.getWidth()*jpeg.getHeight()/4))))
                .orElse(sizes[0]);
    }

    private void applyQualityToggles(CaptureRequest.Builder b) {
        try { b.set(CaptureRequest.NOISE_REDUCTION_MODE, CameraMetadata.NOISE_REDUCTION_MODE_HIGH_QUALITY); } catch (Exception ignored) {}
        try { b.set(CaptureRequest.EDGE_MODE, CameraMetadata.EDGE_MODE_HIGH_QUALITY); } catch (Exception ignored) {}
        try { b.set(CaptureRequest.COLOR_CORRECTION_MODE, CameraMetadata.COLOR_CORRECTION_MODE_HIGH_QUALITY); } catch (Exception ignored) {}
        try { b.set(CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE, CameraMetadata.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY); } catch (Exception ignored) {}
        try { b.set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON); } catch (Exception ignored) {}
        try { b.set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_OFF); } catch (Exception ignored) {}
        try { b.set(CaptureRequest.FLASH_MODE, CameraMetadata.FLASH_MODE_OFF); } catch (Exception ignored) {}
    }

    private Integer computeJpegOrientation(String cameraId) {
        try {
            CameraCharacteristics c = cm.getCameraCharacteristics(cameraId);
            Integer sensor = c.get(CameraCharacteristics.SENSOR_ORIENTATION);
            Integer facing = c.get(CameraCharacteristics.LENS_FACING);
            int deviceRotation = 0;
            try {
                WindowManager wm = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
                switch (wm.getDefaultDisplay().getRotation()) {
                    case 1: deviceRotation = 90;  break;
                    case 2: deviceRotation = 180; break;
                    case 3: deviceRotation = 270; break;
                    default: deviceRotation = 0;
                }
            } catch (Exception ignored) {}
            if (sensor == null || facing == null) return 0;
            if (facing == CameraCharacteristics.LENS_FACING_FRONT) {
                return (sensor + deviceRotation) % 360;
            } else {
                return (sensor - deviceRotation + 360) % 360;
            }
        } catch (Exception e) {
            return 0;
        }
    }
}
