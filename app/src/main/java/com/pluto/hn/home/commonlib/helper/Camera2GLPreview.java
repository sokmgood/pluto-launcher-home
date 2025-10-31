/*
 * Copyright (c) 2022 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * PLUTO. CO, LTD. is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * PLUTO. CO, LTD.의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */

package com.pluto.hn.home.commonlib.helper;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.util.Log;

import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * The type Camera 2 gl preview.
 */
public class Camera2GLPreview extends GLSurfaceView {

    private static final String TAG = Camera2GLPreview.class.getSimpleName();
    private final CamaraGLRenderer glRenderer;
    private int frameWidth;
    private int frameHeight;

    /**
     * The interface On gl preview listener.
     */
    public interface OnGLPreviewListener {
        /**
         * On frame not delivered.
         *
         * @param preview the preview
         */
        void onFrameNotDelivered(Camera2GLPreview preview);
    }

    private  OnGLPreviewListener onGLPreviewListener;

    /**
     * Sets on gl preview listener.
     *
     * @param listener the listener
     */
    public void setOnGLPreviewListener(OnGLPreviewListener listener) {
        onGLPreviewListener = listener;
    }

    /**
     * Instantiates a new Camera 2 gl preview.
     *
     * @param context the context
     */
    public Camera2GLPreview(Context context) {
        this(context, null);
    }

    /**
     * Instantiates a new Camera 2 gl preview.
     *
     * @param context      the context
     * @param attributeSet the attribute set
     */
    public Camera2GLPreview(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        glRenderer = new CamaraGLRenderer(this);
        setEGLContextClientVersion(2);
        setRenderer(glRenderer);
        setRenderMode ( GLSurfaceView.RENDERMODE_WHEN_DIRTY );
        frameWidth = 1600; // default
        frameHeight = 1200; // default
    }

    /**
     * Gets surface texture.
     *
     * @return the surface texture
     */
    @Nullable
    public SurfaceTexture getSurfaceTexture() {
        return glRenderer.surfaceTexture;
    }

    /**
     * Sets frame size.
     *
     * @param width  the width
     * @param height the height
     */
    public void setFrameSize(int width, int height) {
        frameWidth = width;
        frameHeight = height;
        if(glRenderer.surfaceTexture != null) {
            glRenderer.surfaceTexture.setDefaultBufferSize(frameWidth, frameHeight);
        }
    }

    @Override
    public void onResume() {
        glRenderer.setOnResume();
        super.onResume();
    }

    @Override
    public void onPause() {
        glRenderer.setOnPause();
        super.onPause();
    }

    @Override
    protected void onDetachedFromWindow() {
        glRenderer.setOnDetached();
        super.onDetachedFromWindow();
    }

    /**
     * Frame not delivered event.
     */
    public void frameNotDeliveredEvent() {
        if(onGLPreviewListener != null) {
            onGLPreviewListener.onFrameNotDelivered(this);
        }
    }

    /**
     * The type Camara gl renderer.
     */
    public static class CamaraGLRenderer implements Renderer,
            SurfaceTexture.OnFrameAvailableListener {

        private static final String TAG = CamaraGLRenderer.class.getSimpleName();

        private int[] hTex;
        private final FloatBuffer vertex;
        private final FloatBuffer texCoordinate;
        private int program;
        private SurfaceTexture surfaceTexture;
        private boolean mGLInit = false;
        private boolean updateSurfaceTexture = false;
        private boolean renderPaused;

        private final Handler frameExpireHandler = new Handler(Looper.getMainLooper());
        private final Runnable frameAvailExpire = new Runnable() {
            @Override
            public void run() {
                Log.e(TAG, "Video Frames not supplied");
                if(previewReference.get() != null)
                    previewReference.get().frameNotDeliveredEvent();
                // jyahn : something wrong with the framework!!!
                // we need to trigger onFrameAvailable manually (a few times)
                onFrameAvailable(surfaceTexture);
            }
        };

        private final WeakReference<Camera2GLPreview> previewReference;

        /**
         * Instantiates a new Camara gl renderer.
         *
         * @param view the view
         */
        public CamaraGLRenderer(Camera2GLPreview view) {
            previewReference = new WeakReference<>(view);
            float[] vtmp = { 1.0f, -1.0f, -1.0f, -1.0f, 1.0f, 1.0f, -1.0f, 1.0f };
            float[] ttmp = { 1.0f, 1.0f, 0.0f, 1.0f, 1.0f, 0.0f, 0.0f, 0.0f };
            vertex = ByteBuffer.allocateDirect(8 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            vertex.put ( vtmp );
            vertex.position(0);
            texCoordinate = ByteBuffer.allocateDirect(8*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            texCoordinate.put ( ttmp );
            texCoordinate.position(0);
        }

        /**
         * Sets on resume.
         */
        public void setOnResume() {
            Log.e(TAG, "======================= RESUMED ==================");
            renderPaused = false;
        }

        /**
         * Sets on pause.
         */
        public void setOnPause() {
            renderPaused = true;
            Log.e(TAG, "======================= PAUSED ==================");
            frameExpireHandler.removeCallbacksAndMessages(null);
        }

        /**
         * Sets on detached.
         */
        public void setOnDetached() {
            renderPaused = true;
            frameExpireHandler.removeCallbacksAndMessages(null);
        }

        @Override
        public void onFrameAvailable(SurfaceTexture surfaceTexture) {
            //Log.d(TAG, "------------- onFrameAvailable ["+renderPaused+"] -------------");
            if(!renderPaused) {
                updateSurfaceTexture = true;
                previewReference.get().requestRender();
                frameExpireHandler.removeCallbacksAndMessages(null);
                frameExpireHandler.postDelayed(frameAvailExpire, 300);
            }
        }

        @Override
        public void onSurfaceCreated(GL10 gl10, EGLConfig eglConfig) {
            initTex();
            //Log.d(TAG, "------------- surfaceCreated -------------");
            surfaceTexture = new SurfaceTexture( hTex[0] );
            if(previewReference.get().frameWidth > 0 && previewReference.get().frameHeight > 0) {
                surfaceTexture.setDefaultBufferSize(previewReference.get().frameWidth,
                        previewReference.get().frameHeight);
            }
            surfaceTexture.setOnFrameAvailableListener(this);

            GLES20.glClearColor(1.0f, 1.0f, 1.0f, 1.0f);
            String vss_default = "" +
                    "attribute vec2 vPosition;\n" +
                    "attribute vec2 vTexCoord;\n" +
                    "varying vec2 texCoord;\n" +
                    "void main() {\n" +
                    "  texCoord = vTexCoord;\n" +
                    "  gl_Position = vec4 ( vPosition.x, vPosition.y, 0.0, 1.0 );\n" +
                    "}";
            String fss_default = "" +
                    "#extension GL_OES_EGL_image_external : require\n" +
                    "precision mediump float;\n" +
                    "uniform samplerExternalOES sTexture;\n" +
                    "varying vec2 texCoord;\n" +
                    "void main() {\n" +
                    "  gl_FragColor = texture2D(sTexture,texCoord);\n" +
                    "}";
            program = loadShader (vss_default, fss_default);
            mGLInit = true;
        }

        @Override
        public void onSurfaceChanged(GL10 gl10, int width, int height) {
            GLES20.glViewport(0, 0, width, height);
            Log.d(TAG, "surface changed = " + width + "," + height);
        }


        @Override
        public void onDrawFrame(GL10 gl10) {
            if ( !mGLInit ) return;
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);

            synchronized(this) {
                if ( updateSurfaceTexture ) {
                    surfaceTexture.updateTexImage();
                    updateSurfaceTexture = false;
                }
            }

            GLES20.glUseProgram(program);

            int position = GLES20.glGetAttribLocation(program, "vPosition");
            int coordination = GLES20.glGetAttribLocation ( program, "vTexCoord" );

            GLES20.glVertexAttribPointer(position, 2, GLES20.GL_FLOAT, false, 4*2, vertex);
            GLES20.glVertexAttribPointer(coordination, 2, GLES20.GL_FLOAT, false, 4*2, texCoordinate );
            GLES20.glEnableVertexAttribArray(position);
            GLES20.glEnableVertexAttribArray(coordination);

            GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, hTex[0]);
            GLES20.glUniform1i(GLES20.glGetUniformLocation ( program, "sTexture" ), 0);

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
            GLES20.glFlush();
        }

        /**
         * We create a texture object, bind it to the GL_TEXTURE_EXTERNAL_OES target, and set the
         * texture parameters
         */
        private void initTex() {
            hTex = new int[1];
            GLES20.glGenTextures ( 1, hTex, 0 );
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, hTex[0]);
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST);
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST);
        }


        /**
         * It takes two strings, one for the vertex shader and one for the fragment shader, and returns
         * an integer that represents the shader program
         *
         * @param vss Vertex Shader Source
         * @param fss fragment shader source
         * @return The program ID.
         */
        private static int loadShader ( String vss, String fss ) {
            int vshader = GLES20.glCreateShader(GLES20.GL_VERTEX_SHADER);
            GLES20.glShaderSource(vshader, vss);
            GLES20.glCompileShader(vshader);
            int[] compiled = new int[1];
            GLES20.glGetShaderiv(vshader, GLES20.GL_COMPILE_STATUS, compiled, 0);
            if (compiled[0] == 0) {
                Log.e("Shader", "Could not compile vshader");
                Log.v("Shader", "Could not compile vshader:"+GLES20.glGetShaderInfoLog(vshader));
                GLES20.glDeleteShader(vshader);
                vshader = 0;
            }

            int fshader = GLES20.glCreateShader(GLES20.GL_FRAGMENT_SHADER);
            GLES20.glShaderSource(fshader, fss);
            GLES20.glCompileShader(fshader);
            GLES20.glGetShaderiv(fshader, GLES20.GL_COMPILE_STATUS, compiled, 0);
            if (compiled[0] == 0) {
                Log.e("Shader", "Could not compile fshader");
                Log.v("Shader", "Could not compile fshader:"+GLES20.glGetShaderInfoLog(fshader));
                GLES20.glDeleteShader(fshader);
                fshader = 0;
            }

            int program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, vshader);
            GLES20.glAttachShader(program, fshader);
            GLES20.glLinkProgram(program);

            return program;
        }
    }

}
