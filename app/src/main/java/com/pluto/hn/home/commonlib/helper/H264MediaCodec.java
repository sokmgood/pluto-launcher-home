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

import android.graphics.Rect;
import android.media.MediaCodec;
import android.media.MediaFormat;
import android.os.SystemClock;
import android.util.Log;
import android.view.Surface;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.nio.ByteBuffer;


public abstract class H264MediaCodec {

    private enum OmxCustomIndex
    {
        VideoEncodeCustomParamStoreMetaDataInBuffers,
        VideoEncodeCustomParamPrependSPSPPSToIDRFrames,
        VideoEncodeCustomParamEnableAndroidNativeBuffers,
        VideoEncodeCustomParamExtendedVideo,
        VideoEncodeCustomParamExtendedVideoSuperFrame,
        VideoEncodeCustomParamExtendedVideoSVCSkip,
        VideoEncodeCustomParamExtendedVideoVBR,
        VideoEncodeCustomParamStoreANWBufferInMetadata,
        VideoEncodeCustomParamExtendedVideoPSkip,
    }


    private static final String TAG = "H264";
    private static final String ENC_TAG = "H264 ENC";
    private static final String DEC_TAG = "H264 DEC";
    private static final boolean THREADED_DECODE_OUTPUT = false;

    protected boolean isEncoding;
    protected boolean isReady;
    protected boolean hasSequenceParameterSet;
    protected boolean hasPictureParameterSet;
    protected boolean hasIDRpicture;
    protected int decodedFrameCount;
    protected int encodedFrameCount;
    protected int pts;
    protected int width;
    protected static final boolean VERBOSE_DECODER = false;
    protected static final boolean VERBOSE_ENCODER = false;

    public enum ProfilesTypes {
        OMX_VIDEO_AVCProfileBaseline(0x01, "Baseline profile"),
        OMX_VIDEO_AVCProfileMain(0x02, "Main profile"),
        OMX_VIDEO_AVCProfileExtended(0x04, "Extended profile"),
        OMX_VIDEO_AVCProfileHigh(0x08, "High profile"),
        OMX_VIDEO_AVCProfileHigh10(0x10, "High 10 profile"),
        OMX_VIDEO_AVCProfileHigh422(0x20, "High 4:2:2 profile"),
        OMX_VIDEO_AVCProfileHigh444(0x40, "High 4:4:4 profile"),
        OMX_VIDEO_AVCProfileMax(0x7FFFFFFF, "Profile Max");

        private String name;
        private int value;

        ProfilesTypes(int value, String name) {
            this.value = value;
            this.name = name;
        }

        public int getValue() {
            return this.value;
        }
        public String getName() { return this.name; }

        public boolean matches(int v) {
            return (this.value == v);
        }

        public static ProfilesTypes valueOf(int index) {
            switch(index) {
                case 0x01: return OMX_VIDEO_AVCProfileBaseline;
                case 0x02: return OMX_VIDEO_AVCProfileMain;
                case 0x04: return OMX_VIDEO_AVCProfileExtended;
                case 0x08: return OMX_VIDEO_AVCProfileHigh;
                case 0x10: return OMX_VIDEO_AVCProfileHigh10;
                case 0x20: return OMX_VIDEO_AVCProfileHigh422;
                case 0x40: return OMX_VIDEO_AVCProfileHigh444;
            }

            return OMX_VIDEO_AVCProfileBaseline; //default;
        }

        public static ProfilesTypes nameOf(String name) {
            switch(name) {
                case "Baseline profile": return OMX_VIDEO_AVCProfileBaseline;
                case "Main profile": return OMX_VIDEO_AVCProfileMain;
                case "Extended profile": return OMX_VIDEO_AVCProfileExtended;
                case "High profile": return OMX_VIDEO_AVCProfileHigh;
                case "High 10 profile": return OMX_VIDEO_AVCProfileHigh10;
                case "High 4:2:2 profile": return OMX_VIDEO_AVCProfileHigh422;
                case "High 4:4:4 profile": return OMX_VIDEO_AVCProfileHigh444;
            }

            return OMX_VIDEO_AVCProfileBaseline; //default;
        }
    };

    /**
     * AVC level types, each level indicates support for various frame sizes,
     * bit rates, decoder frame rates.  No need
     */
    public enum LevelTypes {
        OMX_VIDEO_AVCLevel1(0x01, "AVC Level 1"),
        OMX_VIDEO_AVCLevel1b(0x02, "AVC Level 1b"),
        OMX_VIDEO_AVCLevel11(0x04, "AVC Level 1.1"),
        OMX_VIDEO_AVCLevel12(0x08, "AVC Level 1.2"),
        OMX_VIDEO_AVCLevel13(0x10, "AVC Level 1.3"),
        OMX_VIDEO_AVCLevel2(0x20, "AVC Level 2"),
        OMX_VIDEO_AVCLevel21(0x40, "AVC Level 2.1"),
        OMX_VIDEO_AVCLevel22(0x80, "AVC Level 2.2"),
        OMX_VIDEO_AVCLevel3(0x100, "AVC Level 3"),
        OMX_VIDEO_AVCLevel31(0x200, "AVC Level 3.1"),
        OMX_VIDEO_AVCLevel32(0x400, "AVC Level 3.2"),
        OMX_VIDEO_AVCLevel4(0x800,  "AVC Level 4"),
        OMX_VIDEO_AVCLevel41(0x1000, "AVC Level 4.1"),
        OMX_VIDEO_AVCLevel42(0x2000, "AVC Level 4.2"),
        OMX_VIDEO_AVCLevel5(0x4000, "AVC Level 5"),
        OMX_VIDEO_AVCLevel51(0x8000, "AVC Level 5.1"),
        OMX_VIDEO_AVCLevel52(0x10000, "AVC Level 5.2"),
        OMX_VIDEO_AVCLevelMax(0x7FFFFFFF, "AVC Level Max");

        private String name;
        private int value;

        LevelTypes(int value, String name) {
            this.value = value;
            this.name = name;
        }

        public int getValue() {
            return this.value;
        }
        public String getName() { return this.name; }

        public boolean matches(int v) {
            return (this.value == v);
        }

        public static LevelTypes valueOf(int index) {
            switch(index) {
                case 0x01: return OMX_VIDEO_AVCLevel1;
                case 0x02: return OMX_VIDEO_AVCLevel1b;
                case 0x04: return OMX_VIDEO_AVCLevel11;
                case 0x08: return OMX_VIDEO_AVCLevel12;
                case 0x10: return OMX_VIDEO_AVCLevel13;
                case 0x20: return OMX_VIDEO_AVCLevel2;
                case 0x40: return OMX_VIDEO_AVCLevel21;
                case 0x80: return OMX_VIDEO_AVCLevel22;
                case 0x100: return OMX_VIDEO_AVCLevel3;
                case 0x200: return OMX_VIDEO_AVCLevel31;
                case 0x400: return OMX_VIDEO_AVCLevel32;
                case 0x800: return OMX_VIDEO_AVCLevel4;
                case 0x1000: return OMX_VIDEO_AVCLevel41;
                case 0x2000: return OMX_VIDEO_AVCLevel42;
                case 0x4000: return OMX_VIDEO_AVCLevel5;
                case 0x8000: return OMX_VIDEO_AVCLevel51;
                case 0x10000: return OMX_VIDEO_AVCLevel52;
            }

            return OMX_VIDEO_AVCLevel1; //default;
        }

        public static LevelTypes nameOf(String name) {
            switch(name) {
                case "AVC Level 1": return OMX_VIDEO_AVCLevel1;
                case "AVC Level 1b": return OMX_VIDEO_AVCLevel1b;
                case "AVC Level 1.1": return OMX_VIDEO_AVCLevel11;
                case "AVC Level 1.2": return OMX_VIDEO_AVCLevel12;
                case "AVC Level 1.3": return OMX_VIDEO_AVCLevel13;
                case "AVC Level 2": return OMX_VIDEO_AVCLevel2;
                case "AVC Level 2.1": return OMX_VIDEO_AVCLevel21;
                case "AVC Level 2.2": return OMX_VIDEO_AVCLevel22;
                case "AVC Level 3": return OMX_VIDEO_AVCLevel3;
                case "AVC Level 3.1": return OMX_VIDEO_AVCLevel31;
                case "AVC Level 3.2": return OMX_VIDEO_AVCLevel32;
                case "AVC Level 4": return OMX_VIDEO_AVCLevel4;
                case "AVC Level 4.1": return OMX_VIDEO_AVCLevel41;
                case "AVC Level 4.2": return OMX_VIDEO_AVCLevel42;
                case "AVC Level 5": return OMX_VIDEO_AVCLevel5;
                case "AVC Level 5.1": return OMX_VIDEO_AVCLevel51;
                case "AVC Level 5.2": return OMX_VIDEO_AVCLevel52;
            }

            return OMX_VIDEO_AVCLevel1; //default;
        }

    };

    public enum RTP_H264NalTypes {
        RTP_H264_NALU_TYPE_NONE(0, "NALU_TYPE_SLICE"),
        RTP_H264_NALU_TYPE_SLICE(1, "NALU_TYPE_SLICE"),
        RTP_H264_NALU_TYPE_DPA(2, "NALU_TYPE_DPA"),
        RTP_H264_NALU_TYPE_DPB(3, "NALU_TYPE_DPB"),
        RTP_H264_NALU_TYPE_DPC(4, "NALU_TYPE_DPC"),
        RTP_H264_NALU_TYPE_IDR(5, "NALU_TYPE_IDR"),
        RTP_H264_NALU_TYPE_SEI(6, "NALU_TYPE_SEI"),
        RTP_H264_NALU_TYPE_SPS(7, "NALU_TYPE_SPS"),
        RTP_H264_NALU_TYPE_PPS(8, "NALU_TYPE_PPS"),
        RTP_H264_NALU_TYPE_PD(9, "NALU_TYPE_PD"),
        RTP_H264_NALU_TYPE_EOSEQ(10, "NALU_TYPE_EOSEQ"),
        RTP_H264_NALU_TYPE_EOSTREAM(11, "NALU_TYPE_EOSTREAM"),
        RTP_H264_NALU_TYPE_FILL(12, "NALU_TYPE_FILL"),
        RTP_H264_SNAL_13(13, "SNAL_13"),
        RTP_H264_SNAL_14(14, "SNAL_14"),
        RTP_H264_SNAL_15(15, "SNAL_15"),
        RTP_H264_SNAL_16(16, "SNAL_16"),
        RTP_H264_SNAL_17(17, "SNAL_17"),
        RTP_H264_SNAL_18(18, "SNAL_18"),
        RTP_H264_SNAL_19(19, "SNAL_19"),
        RTP_H264_SNAL_20(20, "SNAL_20"),
        RTP_H264_SNAL_21(21, "SNAL_21"),
        RTP_H264_SNAL_22(22, "SNAL_22"),
        RTP_H264_SNAL_23(23, "SNAL_23"),
        RTP_H264_STAP_A(24, "STAP_A"),
        RTP_H264_STAP_B(25, "STAP_B"),
        RTP_H264_MTAP16(26, "MTAP16"),
        RTP_H264_MTAP24(27, "MTAP24"),
        RTP_H264_FU_A(28, "FU_A"),
        RTP_H264_FU_B(29, "FU_B");

        private String name;
        private int value;

        RTP_H264NalTypes(int value, String name) {
            this.value = value;
            this.name = name;
        }

        public int getValue() {
            return this.value;
        }

        public boolean matches(int v) {
            return (this.value == v);
        }

        public static RTP_H264NalTypes valueOf(int index) {
            switch(index) {
                case 1: return RTP_H264_NALU_TYPE_SLICE;
                case 2: return RTP_H264_NALU_TYPE_DPA;
                case 3: return RTP_H264_NALU_TYPE_DPB;
                case 4: return RTP_H264_NALU_TYPE_DPC;
                case 5: return RTP_H264_NALU_TYPE_IDR;
                case 6: return RTP_H264_NALU_TYPE_SEI;
                case 7: return RTP_H264_NALU_TYPE_SPS;
                case 8: return RTP_H264_NALU_TYPE_PPS;
                case 9: return RTP_H264_NALU_TYPE_PD;
                case 10: return RTP_H264_NALU_TYPE_EOSEQ;
                case 11: return RTP_H264_NALU_TYPE_EOSTREAM;
                case 12: return RTP_H264_NALU_TYPE_FILL;
                case 13: return RTP_H264_SNAL_13;
                case 14: return RTP_H264_SNAL_14;
                case 15: return RTP_H264_SNAL_15;
                case 16: return RTP_H264_SNAL_16;
                case 17: return RTP_H264_SNAL_17;
                case 18: return RTP_H264_SNAL_18;
                case 19: return RTP_H264_SNAL_19;
                case 20: return RTP_H264_SNAL_20;
                case 21: return RTP_H264_SNAL_21;
                case 22: return RTP_H264_SNAL_22;
                case 23: return RTP_H264_SNAL_23;
                case 24: return RTP_H264_STAP_A;
                case 25: return RTP_H264_STAP_B;
                case 26: return RTP_H264_MTAP16;
                case 27: return RTP_H264_MTAP24;
                case 28: return RTP_H264_FU_A;
                case 29: return RTP_H264_FU_B;
            }
            return RTP_H264_NALU_TYPE_NONE;
        }

    };

    // for 32bit / 30Fps
    public static int getProperBitrate(int width, int height) {
        if(width <= 352 && height <= 288) {
            return 512000;
        }
        else if(width <= 640 && height <= 480) {
            return 1024000;
        }
        else if(width <= 720 && height <= 480) {
            return 1536000; // 1.5MB
        }
        else if(width <= 1280 && height <= 720) {
            return 2560000; //2.5MB
        }
        else {
            return 4096000; // 4MB
        }
    }

    private static void LogEnc(String logMessage) {
        if(VERBOSE_ENCODER) {
            Log.d(ENC_TAG, logMessage);
        }
    }

    private static void LogDec(String logMessage) {
        if(VERBOSE_DECODER) {
            Log.d(DEC_TAG, logMessage);
        }
    }

    public H264MediaCodec(boolean isEncoding) {
        super();
        this.isEncoding = isEncoding;
        this.hasSequenceParameterSet = false;
        this.hasPictureParameterSet = false;
        this.hasIDRpicture = false;
        this.pts = 0;
        this.decodedFrameCount = 0;
        this.encodedFrameCount = 0;
        this.isReady = false;
    }

    public static final Boolean USE_MAINLINE_PROFILE = true;

    public static int getDefaultEncoderProfile() {
        if(USE_MAINLINE_PROFILE) {
            return ProfilesTypes.OMX_VIDEO_AVCProfileMain.getValue();
        }
        else {
            return ProfilesTypes.OMX_VIDEO_AVCProfileBaseline.getValue();
        }
    }

    public static int getDefaultEncoderLevel() {
        if(USE_MAINLINE_PROFILE) {
            return LevelTypes.OMX_VIDEO_AVCLevel13.getValue();
        }
        else {
            return LevelTypes.OMX_VIDEO_AVCLevel11.getValue();
        }
    }
}
