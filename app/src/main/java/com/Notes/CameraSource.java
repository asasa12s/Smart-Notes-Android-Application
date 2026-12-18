package com.Notes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.Camera;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.FrameLayout;

import java.io.IOException;

public class CameraSource implements SurfaceHolder.Callback {

    private Camera camera;
    private SurfaceView surfaceView;
    private SurfaceHolder holder;
    private boolean isCameraStarted = false;
    private Context context;
    private OnImageCapturedListener listener;

    // Listener interface for capture callback
    public interface OnImageCapturedListener {
        void onImageCaptured(Bitmap bitmap);
    }

    public CameraSource(Context context, FrameLayout previewContainer) {
        this.context = context;
        surfaceView = new SurfaceView(context);
        previewContainer.addView(surfaceView);
        holder = surfaceView.getHolder();
        holder.addCallback(this);
    }

    public void setOnImageCapturedListener(OnImageCapturedListener listener) {
        this.listener = listener;
    }

    public void startCamera() {
        if (!isCameraStarted) {
            try {
                camera = Camera.open();
                if (camera != null) {
                    camera.setPreviewDisplay(holder);
                    camera.startPreview();
                    isCameraStarted = true;
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public void stopCamera() {
        if (camera != null && isCameraStarted) {
            camera.stopPreview();
            isCameraStarted = false;
        }
    }

    public void releaseCamera() {
        if (camera != null) {
            camera.release();
            camera = null;
            isCameraStarted = false;
        }
    }

    public void captureImage() {
        if (camera != null) {
            camera.takePicture(null, null, new Camera.PictureCallback() {
                @Override
                public void onPictureTaken(byte[] data, Camera camera) {
                    Bitmap bitmap = BitmapFactory.decodeByteArray(data, 0, data.length);
                    if (listener != null) {
                        listener.onImageCaptured(bitmap);
                    }
                    // Restart preview after capture
                    camera.startPreview();
                }
            });
        }
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        startCamera();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        // Handle orientation changes if needed
        if (camera != null) {
            Camera.Parameters params = camera.getParameters();
            // Optionally set preview size or other parameters
            camera.setParameters(params);
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        releaseCamera();
    }
}