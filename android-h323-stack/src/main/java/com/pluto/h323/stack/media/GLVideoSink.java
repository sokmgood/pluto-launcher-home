package com.pluto.h323.stack.media;

import android.content.Context;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.PixelFormat;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.util.AttributeSet;
import android.util.Log;
import android.view.SurfaceHolder;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class GLVideoSink extends GLSurfaceView implements GLSurfaceView.Renderer {

    public static final int COLOR_FMT_NV12 = ImageFormat.YUV_420_888;  // YUV420sp
    public static final int COLOR_FMT_NV21 = ImageFormat.NV21;
    private final static String TAG = GLVideoSink.class.getSimpleName();
    private final static boolean enableLog = true;
    private static final int FLOAT_SIZE_BYTES = 4;
    private static final int SHORT_SIZE_BYTES = 2;
    private static final int TRIANGLE_VERTICES_DATA_STRIDE_BYTES = 5 * FLOAT_SIZE_BYTES;
    private static final int TRIANGLE_VERTICES_DATA_POS_OFFSET = 0;
    private static final int TRIANGLE_VERTICES_DATA_UV_OFFSET = 3;
    private static final float[] TRIANFLE_VERTICES_DATA = {
            1, -1, 0, 1, 1,
            1, 1, 0, 1, 0,
            -1, 1, 0, 0, 0,
            -1, -1, 0, 0, 1
    };
    private static final short[] INDICES_DATA = {
            0, 1, 2,
            2, 3, 0};

    private final FloatBuffer mTriangleVertices;
    private ShortBuffer mIndices;

    private static final String VERTEX_SHADER_SOURCE =
            "attribute vec4 aPosition;\n" +
            "attribute vec2 aTextureCoord;\n" +
            "varying vec2 vTextureCoord;\n" +
            "void main() {\n" +
            "  gl_Position = aPosition;\n" +
            "  vTextureCoord = aTextureCoord;\n" +
            "}\n";

    private static final String FRAGMENT_SHADER_SOURCE =
            "precision highp float; \n" +
            "varying vec2 vTextureCoord; \n" +
            "uniform sampler2D SamplerY; \n" +
            "uniform sampler2D SamplerU; \n" +
            "uniform sampler2D SamplerV; \n" +
            "const mat3 yuv2rgb = mat3(1, 0, 1.2802,1, -0.214821, -0.380589,1, 2.127982, 0); \n" +
            "void main() {    \n" +
            "    vec3 yuv = vec3(1.1643 * (texture2D(SamplerY, vTextureCoord).r - 0.0625)," +
            "                    texture2D(SamplerU, vTextureCoord).r - 0.5," +
            "                    texture2D(SamplerV, vTextureCoord).r - 0.5);\n" +
            "    vec3 rgb = yuv * yuv2rgb;    \n" +
            "    gl_FragColor = vec4(rgb, 1.0); \n" +
            "} ";

        private static final String FRAGMENT_SHADER_SOURCE_A =
            "precision highp float;\n" +
            "varying vec2 textureCoordinate;\n" +
            " \n" +
            "uniform sampler2D inputImageTexture;\n" +
            "uniform float step;\n" +
            " \n" +
            "void main()\n" +
            "{\n" +
            "     vec2 secondCoord = textureCoordinate;\n" +
            "     float correction = secondCoord.x - 2.0 * step * floor(secondCoord.x / (2.0 * step));\n" +
            "     correction = clamp((correction - (step/2.0))/ (step/2.0), 0.0, 1.0);\n" +
            "     secondCoord.x = secondCoord.x - (correction * step);\n" +
            "     vec4 yuv = texture2D(inputImageTexture, secondCoord);\n" +
            "     yuv.r = (1.0 - correction) * yuv.r + correction * yuv.g;\n" +
            "     yuv.g = yuv.b - 0.5;\n" +
            "     yuv.b = yuv.a - 0.5;\n" +
            "     gl_FragColor.r = clamp(yuv.r + 1.403 * yuv.b, 0.0, 1.0);\n" +
            "     gl_FragColor.g = clamp(yuv.r - 0.344 * yuv.g - 0.714 * yuv.b, 0.0, 1.0);\n" +
            "     gl_FragColor.b = clamp(yuv.r + 1.770 * yuv.g, 0.0, 1.0);\n" +
            "     gl_FragColor.a = 1.0;\n" +
            "}";

    public interface OnSurfaceRenderChanged {
        void onSurfaceCreated(GLVideoSink surface, int width, int height);
        void onSurfaceChanged(GLVideoSink surface, int width, int height);
        void onSurfaceDestroyed(GLVideoSink surface);
        void onSurfaceRendered(GLVideoSink surface, int renderCount);
    }
    private OnSurfaceRenderChanged eventListener;
    public void setOnSurfaceRenderChangedListener(OnSurfaceRenderChanged listener) {
        eventListener = listener;
    }

    private int mColorFormat = COLOR_FMT_NV12;
    private int mProgram;
    private int muSamplerYHandle;
    private int muSamplerUHandle;
    private int muSamplerVHandle;
    private final Object syncLock = new Object();
    private final int[] mTextureY = new int[1];
    private final int[] mTextureU = new int[1];
    private final int[] mTextureV = new int[1];

    private boolean mSurfaceCreated;
    private boolean mSurfaceDestroyed;
    private int mBufferWidthY, mBufferHeightY,  mBufferWidthUV, mBufferHeightUV;
    private ByteBuffer mBuffer, mNv21Buffer;
    private int mBufferPositionU, mBufferPositionV;
    private int frameCount;

    private void log(String content) {
        if(enableLog) {
            String tagStr = getTag() == null ? TAG : TAG + "/" + getTag().toString();
            Log.d(TAG, content);
        }
    }

    public static void NV21toYUV420Planar(final byte[] input,
                                          final byte[] output, final int width, final int height) {
        final int frameSize = width * height;
        final int qFrameSize = frameSize / 4;
        System.arraycopy(input, 0, output, 0, frameSize); // Y
        for (int i = 0; i < qFrameSize; i++) {
            output[frameSize + i] = input[frameSize + i * 2]; // Cb (U)
            output[frameSize + i + qFrameSize] = input[frameSize + i * 2 + 1]; // Cr (V)
        }
    }

    public GLVideoSink(Context context, AttributeSet attrs) {
        super(context, attrs);
        setTag(TAG);
        setEGLContextClientVersion(2);
        setEGLConfigChooser(8, 8, 8, 8, 24, 0);
        setRenderer(this);
        getHolder().setFormat(PixelFormat.TRANSLUCENT);
        //getHolder().setType(SurfaceHolder.SURFACE_TYPE_GPU);
        setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
        mTriangleVertices = ByteBuffer.allocateDirect(TRIANFLE_VERTICES_DATA.length
                * FLOAT_SIZE_BYTES).order(ByteOrder.nativeOrder()).asFloatBuffer();
        mTriangleVertices.put(TRIANFLE_VERTICES_DATA).position(0);

        mIndices = ByteBuffer.allocateDirect(INDICES_DATA.length
                * SHORT_SIZE_BYTES).order(ByteOrder.nativeOrder()).asShortBuffer();
        mIndices.put(INDICES_DATA).position(0);
        setColorFormat(COLOR_FMT_NV12); //default
        // necessary!!!
        setBackground(null);
        setBackgroundColor(Color.TRANSPARENT);
        Log.d(TAG, "GLVideoSink Created");
    }

    public GLVideoSink(Context context) {
        this(context, null);
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_DITHER);
        GLES20.glDisable(GLES20.GL_STENCIL_TEST);
        GLES20.glDisable(GL10.GL_DITHER);

        //String extensions = GLES20.glGetString(GL10.GL_EXTENSIONS);
        //NgnLog.d(TAG, "OpenGL extensions=" +extensions);

        // Ignore the passed-in GL10 interface, and use the GLES20
        // class's static methods instead.
        mProgram = createProgram();
        if (mProgram == 0) {
            Log.e(TAG, "error to create shader");
            return;
        }
        int maPositionHandle = GLES20.glGetAttribLocation(mProgram, "aPosition");
        checkGlError("glGetAttribLocation aPosition");
        if (maPositionHandle == -1) {
            throw new RuntimeException("Could not get attrib location for aPosition");
        }
        int maTextureHandle = GLES20.glGetAttribLocation(mProgram, "aTextureCoord");
        checkGlError("glGetAttribLocation aTextureCoord");
        if (maTextureHandle == -1) {
            throw new RuntimeException("Could not get attrib location for aTextureCoord");
        }

        muSamplerYHandle = GLES20.glGetUniformLocation(mProgram, "SamplerY");
        if (muSamplerYHandle == -1) {
            throw new RuntimeException("Could not get uniform location for SamplerY");
        }
        muSamplerUHandle = GLES20.glGetUniformLocation(mProgram, "SamplerU");
        if (muSamplerUHandle == -1) {
            throw new RuntimeException("Could not get uniform location for SamplerU");
        }
        muSamplerVHandle = GLES20.glGetUniformLocation(mProgram, "SamplerV");
        if (muSamplerVHandle == -1) {
            throw new RuntimeException("Could not get uniform location for SamplerV");
        }

        mTriangleVertices.position(TRIANGLE_VERTICES_DATA_POS_OFFSET);
        GLES20.glVertexAttribPointer(maPositionHandle, 3, GLES20.GL_FLOAT, false, TRIANGLE_VERTICES_DATA_STRIDE_BYTES, mTriangleVertices);
        checkGlError("glVertexAttribPointer maPosition");

        mTriangleVertices.position(TRIANGLE_VERTICES_DATA_UV_OFFSET);
        GLES20.glEnableVertexAttribArray(maPositionHandle);
        checkGlError("glEnableVertexAttribArray maPositionHandle");
        GLES20.glVertexAttribPointer(maTextureHandle, 2, GLES20.GL_FLOAT,
                false, TRIANGLE_VERTICES_DATA_STRIDE_BYTES, mTriangleVertices);
        checkGlError("glVertexAttribPointer maTextureHandle");
        GLES20.glEnableVertexAttribArray(maTextureHandle);
        checkGlError("glEnableVertexAttribArray maTextureHandle");

        GLES20.glGenTextures(1, mTextureY, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTextureY[0]);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);

        GLES20.glGenTextures(1, mTextureU, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTextureU[0]);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);

        GLES20.glGenTextures(1, mTextureV, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTextureV[0]);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);

        mSurfaceCreated = true;
        mSurfaceDestroyed  = false;

        if(eventListener != null) {
            eventListener.onSurfaceCreated(this, getWidth(), getHeight());
        }

        log("surface created");
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        if(eventListener != null) {
            eventListener.onSurfaceChanged(this, width, height);
        }
        GLES20.glUseProgram(mProgram);
        checkGlError("glUseProgram");
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        try {
            synchronized (syncLock) {
                //log("draw frame now!!!!");
//                if (this.mColorFormat == COLOR_FMT_NV21) {
//                    NV21toYUV420Planar(this.mNv21Buffer.array(), mBuffer.array(),
//                            this.mBufferWidthY, this.mBufferHeightY);
//                }
                if (mBuffer == null) return;
                /////////////////////////////////////////////////////////////////////////////////
                // you don't want to change this to some other buffer..(must be decoded buffer)
                // do not add or modify anything to the Buffer... (It will kill the application)
                // don't use rewind(), clear() or anything EVER!!!!
                /////////////////////////////////////////////////////////////////////////////////
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTextureY[0]);
                GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0,
                        GLES20.GL_LUMINANCE, mBufferWidthY, mBufferHeightY, 0,
                        GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, mBuffer.position(0));
                GLES20.glUniform1i(muSamplerYHandle, 0);

                GLES20.glActiveTexture(GLES20.GL_TEXTURE1);
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTextureU[0]);
                GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0,
                        GLES20.GL_LUMINANCE, mBufferWidthUV, mBufferHeightUV, 0,
                        GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, mBuffer.position(mBufferPositionU));
                GLES20.glUniform1i(muSamplerUHandle, 1);

                GLES20.glActiveTexture(GLES20.GL_TEXTURE2);
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTextureV[0]);
                GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0,
                        GLES20.GL_LUMINANCE, mBufferWidthUV, mBufferHeightUV, 0,
                        GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, mBuffer.position(mBufferPositionV));
                GLES20.glUniform1i(muSamplerVHandle, 2);

                GLES20.glDrawElements(GLES20.GL_TRIANGLES, INDICES_DATA.length, GLES20.GL_UNSIGNED_SHORT, mIndices);
            }

            ++frameCount;
            if(frameCount % 30 == 0) {
                if(eventListener != null) {
                    eventListener.onSurfaceRendered(this, frameCount);
                }
            }
        }
        catch( Exception excp) {
            // Buffer bad position error...detection..
            Log.e(TAG, "onDrawFrame: " + excp.getMessage());
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        synchronized (syncLock) {
            mSurfaceCreated = false;
            mSurfaceDestroyed = true;
            mBuffer = null;
        }
        log("Surface destroyed.....");
        if(eventListener != null) {
            eventListener.onSurfaceDestroyed(this);
        }
        super.surfaceDestroyed(holder);
    }

    private int loadShader(int shaderType, String source) {
        int shader = GLES20.glCreateShader(shaderType);
        if (shader != 0) {
            GLES20.glShaderSource(shader, source);
            GLES20.glCompileShader(shader);
            int[] compiled = new int[1];
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0);
            if (compiled[0] == 0) {
                log("Could not compile shader " + shaderType + ":");
                log(GLES20.glGetShaderInfoLog(shader));
                GLES20.glDeleteShader(shader);
                shader = 0;
            }
        }
        return shader;
    }

    private int createProgram() {
        int vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER_SOURCE);
        if (vertexShader == 0) {
            return 0;
        }

        int pixelShader = loadShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER_SOURCE);
        if (pixelShader == 0) {
            return 0;
        }

        int program = GLES20.glCreateProgram();
        if (program != 0) {
            GLES20.glAttachShader(program, vertexShader);
            checkGlError("glAttachShader");
            GLES20.glAttachShader(program, pixelShader);
            checkGlError("glAttachShader");
            GLES20.glLinkProgram(program);
            int[] linkStatus = new int[1];
            GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0);
            if (linkStatus[0] != GLES20.GL_TRUE) {
                Log.e(TAG, "Could not link program: ");
                Log.e(TAG, GLES20.glGetProgramInfoLog(program));
                GLES20.glDeleteProgram(program);
                program = 0;
            }
        }
        return program;
    }

    private void checkGlError(String op) {
        int error;
        while ((error = GLES20.glGetError()) != GLES20.GL_NO_ERROR) {
            Log.e(TAG, op + ": glError " + error);
            //throw new RuntimeException(op + ": glError " + error);
        }
    }

    public int getColorFormat() {
        return this.mColorFormat;
    }
    public void setColorFormat(int format) {
        if (format == COLOR_FMT_NV12 || format == COLOR_FMT_NV21) {
            this.mColorFormat = format;
            if (this.mColorFormat == COLOR_FMT_NV12) {
                this.mBufferPositionU = this.mBufferWidthY * this.mBufferHeightY;
                this.mBufferPositionV = this.mBufferPositionU + this.mBufferWidthUV * this.mBufferHeightUV;
            } else { /* COLOR_FMT_NV21 */
                this.mBufferPositionV = this.mBufferWidthY * this.mBufferHeightY;
                this.mBufferPositionU = this.mBufferPositionV + this.mBufferWidthUV * this.mBufferHeightUV;
            }
            log("set color format " + this.mColorFormat);
        }
    }

    public void setFrameSize(int bufferWidth, int bufferHeight) {
        mBufferWidthY = bufferWidth;
        mBufferHeightY = bufferHeight;
        mBufferWidthUV = (mBufferWidthY >> 1);
        mBufferHeightUV = (mBufferHeightY >> 1);
        int mSizeofBuffer = (bufferWidth * bufferHeight * 3) >> 1;
        mBuffer = ByteBuffer.allocateDirect(mSizeofBuffer);
        mNv21Buffer = ByteBuffer.allocateDirect(mSizeofBuffer);
        log("set frame size " + mBufferWidthY + "x" + mBufferHeightY + "=" + mSizeofBuffer);
    }

    public void setRenderRequest(ByteBuffer buffer){
        if(buffer != null) {
            buffer.rewind();
            synchronized (syncLock) {
                if(mSurfaceDestroyed) {
                    Log.e(TAG,  "GLSurface is already destroyed");
                    return;
                }
//                if (this.mColorFormat == COLOR_FMT_NV21) {
//                    this.mNv21Buffer.rewind();
//                    this.mNv21Buffer.put(buffer).rewind();
//                }
//                else {
                    this.mBuffer.rewind();
                    this.mBuffer.put(buffer).rewind();
//                }
            }
            //log("requesting render now!!");
            requestRender();
        }
    }

    public ByteBuffer getBuffer() {
        return mBuffer;
    }

    public boolean isReady(){
        return (mSurfaceCreated && !mSurfaceDestroyed);
    }

    public boolean isDestroyed(){
        return mSurfaceDestroyed;
    }

    public void stopSurfaceRender() {
        mSurfaceDestroyed = true;
    }

}
