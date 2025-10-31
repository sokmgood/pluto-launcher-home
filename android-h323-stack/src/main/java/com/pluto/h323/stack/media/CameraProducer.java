
package com.pluto.h323.stack.media;

import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.hardware.Camera.PreviewCallback;
import android.util.Log;
import android.util.Size;
import android.view.SurfaceHolder;

import java.util.List;

public class CameraProducer {
	private static final String TAG = CameraProducer.class.getCanonicalName();
	private static boolean useFrontFacingCamera;
	private Camera cameraInstance;

	// Default values
	private int fps = 10;
	private int width = 352;
	private int height = 288;
	private SurfaceHolder holder = null;
	private SurfaceTexture surfaceTexture = null;
	private PreviewCallback callback = null;

	private boolean previewStarted = false;

	@SuppressWarnings("deprecated")
	public Camera getCamera(){
		return cameraInstance;
	}

	@SuppressWarnings("deprecated")
	public static CameraProducer openCamera(int _fps, int _width, int _height,
									SurfaceTexture _surfaceTexture,
									PreviewCallback _callback){
		CameraProducer producer = new CameraProducer();
		producer.cameraInstance = Camera.open(0);
		if(producer.cameraInstance == null) {
			Log.e(TAG, "critical error: failed to open camera...");
		}
		producer.fps = _fps;
		producer.width = _width;
		producer.height = _height;
		producer.surfaceTexture = _surfaceTexture;
		producer.callback = _callback;
		producer.openCameraInternal();
		return producer;
	}


	public static CameraProducer openCamera(int _fps, int _width, int _height,
									SurfaceHolder _holder, PreviewCallback _callback){

		CameraProducer producer = new CameraProducer();
		producer.cameraInstance = Camera.open(0);
		if(producer.cameraInstance == null) {
			Log.e(TAG, "critical error: failed to open camera...");
		}
		producer.fps = _fps;
		producer.width = _width;
		producer.height = _height;
		producer.holder = _holder;
		producer.callback = _callback;
		producer.openCameraInternal();
		return producer;
	}

	private void openCameraInternal()
	{
		try {
			Camera.Parameters parameters = cameraInstance.getParameters();
			cameraInstance.setParameters(parameters);
			try{
				final Size prevSize = getCameraBestPreviewSize(1024, 768);
				Log.d(TAG, "set picture size ["  + prevSize.getWidth() + "x" + prevSize.getHeight() + "]");
				parameters.setPreviewSize(prevSize.getWidth(), prevSize.getHeight());
				parameters.setPictureSize(prevSize.getWidth(), prevSize.getHeight());
				cameraInstance.setParameters(parameters);
			} catch(RuntimeException ignored){}
			if(surfaceTexture != null)
				cameraInstance.setPreviewTexture(surfaceTexture);
			else if(holder != null)
				cameraInstance.setPreviewDisplay(holder);

			if(callback != null) {
				cameraInstance.setPreviewCallbackWithBuffer(callback);
				//cameraInstance.setPreviewCallback(callback);
			}
		}
		catch(Exception e){
			releaseCamera();
			Log.e(TAG, "Critical error : " + e.getMessage());
		}
	}

	public boolean isPreviewing() {
		if(cameraInstance != null) {
			return previewStarted;
		}
		return false;
	}

	public void setParameters(Camera.Parameters parameters) {
		if(cameraInstance != null) {
			cameraInstance.setParameters(parameters);
		}
	}

	public Camera.Parameters getParameters() {
		if(cameraInstance != null) {
			return cameraInstance.getParameters();
		}
		return null;
	}


	private final static int MAX_PREVIEW_WIDTH = 1024;
	private final static int MAX_PREVIEW_HEIGHT = 768;
	private final static boolean PREFER_MAX_SIZE = true;
	public Size getCameraBestPreviewSize(int width, int height) {
		if(cameraInstance != null) {
			final List<Camera.Size> prevSizes = cameraInstance.getParameters().getSupportedPreviewSizes();
			if(PREFER_MAX_SIZE) {
				Size maxSize = new Size(width, height);
				int maxScore = 0;
				for (Camera.Size size : prevSizes) {
					if(MAX_PREVIEW_WIDTH >= size.width && MAX_PREVIEW_HEIGHT >= size.height) {
						final int score = Math.abs(size.width + width) + Math.abs(size.height + height);
						if (maxScore < score) {
							maxScore = score;
							maxSize = new Size(size.width, size.height);
						}
					}
				}
				return maxSize;
			} else {
				// find the closest size!!!
				Size minSize = new Size(width, height);
				int minScore = Integer.MAX_VALUE;
				for (Camera.Size size : prevSizes) {
					if(MAX_PREVIEW_WIDTH >= size.width && MAX_PREVIEW_HEIGHT >= size.height) {
						final int score = Math.abs(size.width - width) + Math.abs(size.height - height);
						if (minScore > score) {
							minScore = score;
							minSize = new Size(size.width, size.height);
						}
					}
				}
				return minSize;
			}
		}

		return null;
	}

	public void releaseCamera(){
		if(cameraInstance != null){
			Log.d(TAG, "Video Producer [releaseCamera()] releasing camera..");
			deInitializeCallbacks();
			try {
				cameraInstance.stopPreview();
				cameraInstance.unlock();
			} catch(RuntimeException e) {
				Log.e(TAG, "Critical error : " + e.getMessage());
			} finally {
				cameraInstance.release();
			}
			if(holder != null) {
				holder.getSurface().release();
			}
			//Log.d(TAG, "Video Producer [releaseCamera()] camera released..");
		}
	}

	public void setDisplayOrientation(int degrees){
		if(cameraInstance != null ){
			try {
				cameraInstance.setDisplayOrientation(degrees);
			} catch (Exception e) {
				Log.e(TAG, "Critical error : " + e.getMessage());
			}
		}
	}
	
	public void addCallbackBuffer(byte[] buffer) {
		try {
			if(cameraInstance != null) {
				cameraInstance.addCallbackBuffer(buffer);
			}
		} catch (Exception e) {
			Log.e(TAG, "Critical error : " + e.getMessage());
		}
	}

	public void takePicture(Camera.ShutterCallback shutter,
							Camera.PictureCallback raw,
							Camera.PictureCallback jpeg) {
		try {
			if(cameraInstance != null) {
				cameraInstance.takePicture(shutter, raw, jpeg);
			}
		} catch (Exception e) {
			Log.e(TAG, "Critical error : " + e.getMessage());
		}
	}

	public void startPreview() {
		try {
			if(cameraInstance != null) {
				cameraInstance.startPreview();
				previewStarted = true;
			}
		} catch (Exception e) {
			Log.e(TAG, "Critical error : " + e.getMessage());
		}
	}

	public void stopPreview() {
		try {
			if(cameraInstance != null) {
				cameraInstance.stopPreview();
				cameraInstance.release();
				cameraInstance = null;
				previewStarted = false;
			}
		} catch (Exception e) {
			Log.e(TAG, "Critical error : " + e.getMessage());
		}
	}

	public void initializeCallbacks(PreviewCallback callback){
		if(cameraInstance != null){
			try {
				cameraInstance.setPreviewCallbackWithBuffer(callback);
			} catch (Exception e) {
				Log.e(TAG, "Critical error : " + e.getMessage());
			}
		}
	}

	private void deInitializeCallbacks(){
		if(cameraInstance!= null){
			try {
				cameraInstance.setPreviewCallbackWithBuffer(null);
			} catch (Exception e) {
				Log.e(TAG, "Critical error : " + e.getMessage());
			}
		}
	}
}
