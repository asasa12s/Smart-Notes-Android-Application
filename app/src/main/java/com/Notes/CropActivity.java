package com.Notes;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class CropActivity extends AppCompatActivity {

    private CropView cropView;
    private Bitmap workingBitmap;
    private float rotationAngle = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            workingBitmap = CropImageHelper.getBitmap();
            if (workingBitmap == null) {
                Toast.makeText(this, "No image to crop", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            workingBitmap = workingBitmap.copy(Bitmap.Config.ARGB_8888, true);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error loading image", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setBackgroundColor(Color.parseColor("#1A1A1A"));

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setBackgroundColor(Color.parseColor("#FF9800"));
        toolbar.setPadding(24, 48, 24, 24);
        toolbar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Crop Image");
        tvTitle.setTextSize(20);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        toolbar.addView(tvTitle);

        Button btnClose = new Button(this);
        btnClose.setText("✕");
        btnClose.setTextSize(18);
        btnClose.setTextColor(Color.WHITE);
        btnClose.setBackgroundColor(Color.TRANSPARENT);
        btnClose.setOnClickListener(v -> finish());
        toolbar.addView(btnClose);

        mainLayout.addView(toolbar);

        cropView = new CropView(this);
        cropView.setBitmap(workingBitmap);
        cropView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0, 1));

        mainLayout.addView(cropView);

        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setBackgroundColor(Color.parseColor("#2C2C2C"));
        bottomBar.setPadding(16, 12, 16, 12);
        bottomBar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        Button btnRotate = new Button(this);
        btnRotate.setText("↻ Rotate");
        btnRotate.setTextSize(14);
        btnRotate.setTextColor(Color.WHITE);
        btnRotate.setBackgroundColor(Color.parseColor("#4CAF50"));
        btnRotate.setPadding(20, 10, 20, 10);
        btnRotate.setOnClickListener(v -> rotateImage());
        bottomBar.addView(btnRotate, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Button btnCancel = new Button(this);
        btnCancel.setText("Cancel");
        btnCancel.setTextSize(14);
        btnCancel.setTextColor(Color.WHITE);
        btnCancel.setBackgroundColor(Color.parseColor("#D32F2F"));
        btnCancel.setPadding(20, 10, 20, 10);
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        cancelParams.setMargins(8, 0, 8, 0);
        btnCancel.setLayoutParams(cancelParams);
        btnCancel.setOnClickListener(v -> finish());
        bottomBar.addView(btnCancel);

        Button btnCrop = new Button(this);
        btnCrop.setText("✓ Crop");
        btnCrop.setTextSize(14);
        btnCrop.setTextColor(Color.WHITE);
        btnCrop.setBackgroundColor(Color.parseColor("#FF9800"));
        btnCrop.setPadding(20, 10, 20, 10);
        btnCrop.setOnClickListener(v -> performCrop());
        bottomBar.addView(btnCrop, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        mainLayout.addView(bottomBar);

        setContentView(mainLayout);
    }

    private void rotateImage() {
        if (workingBitmap == null) return;

        Matrix matrix = new Matrix();
        rotationAngle += 90;
        matrix.postRotate(90);

        workingBitmap = Bitmap.createBitmap(workingBitmap, 0, 0,
                workingBitmap.getWidth(), workingBitmap.getHeight(), matrix, true);

        cropView.setBitmap(workingBitmap);
        cropView.invalidate();
    }

    private void performCrop() {
        if (workingBitmap == null) {
            Toast.makeText(this, "No image to crop", Toast.LENGTH_SHORT).show();
            return;
        }

        Rect cropRect = cropView.getCropRect();
        if (cropRect == null || cropRect.width() < 3 || cropRect.height() < 3) {
            Toast.makeText(this, "Please select a valid crop area", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            int left = cropRect.left;
            int top = cropRect.top;
            int right = cropRect.right;
            int bottom = cropRect.bottom;

            left = Math.max(0, left);
            top = Math.max(0, top);
            right = Math.min(workingBitmap.getWidth(), right);
            bottom = Math.min(workingBitmap.getHeight(), bottom);

            if (right <= left || bottom <= top) {
                Toast.makeText(this, "Crop area is outside image", Toast.LENGTH_SHORT).show();
                return;
            }

            Bitmap croppedBitmap = Bitmap.createBitmap(
                    workingBitmap,
                    left,
                    top,
                    right - left,
                    bottom - top
            );

            CropImageHelper.setBitmap(croppedBitmap);

            Intent resultIntent = new Intent();
            setResult(RESULT_OK, resultIntent);
            finish();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Crop failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    // ============ FIXED CROP VIEW CLASS ============
    private class CropView extends View {

        private Bitmap bitmap;
        private Rect cropRect;
        private boolean isDragging = false;
        private int dragMode = -1; // 0=TL, 1=TR, 2=BL, 3=BR, 4=MOVE

        // Store the initial touch position and crop rect state
        private float startTouchX, startTouchY;
        private int startLeft, startTop, startRight, startBottom;

        private Paint borderPaint = new Paint();
        private Paint overlayPaint = new Paint();
        private Paint handlePaint = new Paint();

        private float scale = 1f;
        private float offsetX = 0f;
        private float offsetY = 0f;

        public CropView(android.content.Context context) {
            super(context);
            init();
        }

        private void init() {
            borderPaint.setColor(Color.WHITE);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(4);

            overlayPaint.setColor(Color.BLACK);
            overlayPaint.setAlpha(150);

            handlePaint.setColor(Color.WHITE);
            handlePaint.setStyle(Paint.Style.FILL);

            cropRect = new Rect(0, 0, 100, 100);
        }

        public void setBitmap(Bitmap bitmap) {
            this.bitmap = bitmap;
            if (bitmap != null) {
                int w = bitmap.getWidth();
                int h = bitmap.getHeight();
                int marginW = w / 8;
                int marginH = h / 8;
                cropRect = new Rect(marginW, marginH, w - marginW, h - marginH);
            }
            invalidate();
        }

        public Rect getCropRect() {
            if (cropRect == null) return null;
            return new Rect(cropRect);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            if (bitmap == null || cropRect == null) {
                canvas.drawColor(Color.BLACK);
                return;
            }

            int viewWidth = getWidth();
            int viewHeight = getHeight();

            float scaleX = (float) viewWidth / bitmap.getWidth();
            float scaleY = (float) viewHeight / bitmap.getHeight();
            scale = Math.min(scaleX, scaleY);

            float imgWidth = bitmap.getWidth() * scale;
            float imgHeight = bitmap.getHeight() * scale;
            offsetX = (viewWidth - imgWidth) / 2;
            offsetY = (viewHeight - imgHeight) / 2;

            int saveCount = canvas.save();

            canvas.drawColor(Color.BLACK);

            Matrix matrix = new Matrix();
            matrix.postScale(scale, scale);
            matrix.postTranslate(offsetX, offsetY);
            canvas.drawBitmap(bitmap, matrix, null);

            float cropLeft = offsetX + cropRect.left * scale;
            float cropTop = offsetY + cropRect.top * scale;
            float cropRight = offsetX + cropRect.right * scale;
            float cropBottom = offsetY + cropRect.bottom * scale;

            // Draw overlay outside crop
            canvas.drawRect(0, 0, viewWidth, cropTop, overlayPaint);
            canvas.drawRect(0, cropBottom, viewWidth, viewHeight, overlayPaint);
            canvas.drawRect(0, cropTop, cropLeft, cropBottom, overlayPaint);
            canvas.drawRect(cropRight, cropTop, viewWidth, cropBottom, overlayPaint);

            // Draw crop border
            canvas.drawRect(cropLeft, cropTop, cropRight, cropBottom, borderPaint);

            // Draw handles
            int handleSize = 50;
            float halfHandle = handleSize / 2;

            canvas.drawCircle(cropLeft, cropTop, halfHandle, handlePaint);
            canvas.drawCircle(cropRight, cropTop, halfHandle, handlePaint);
            canvas.drawCircle(cropLeft, cropBottom, halfHandle, handlePaint);
            canvas.drawCircle(cropRight, cropBottom, halfHandle, handlePaint);

            canvas.restoreToCount(saveCount);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (bitmap == null || cropRect == null) return false;

            float x = event.getX();
            float y = event.getY();

            // Convert screen coordinates to bitmap coordinates
            float bitmapX = (x - offsetX) / scale;
            float bitmapY = (y - offsetY) / scale;

            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    // Calculate crop rectangle in screen coordinates
                    float cropLeft = offsetX + cropRect.left * scale;
                    float cropTop = offsetY + cropRect.top * scale;
                    float cropRight = offsetX + cropRect.right * scale;
                    float cropBottom = offsetY + cropRect.bottom * scale;

                    float handleSize = 60;

                    // Check which handle was touched (in screen coordinates)
                    if (isNear(x, y, cropLeft, cropTop, handleSize)) {
                        dragMode = 0; // Top-Left
                        isDragging = true;
                        startTouchX = bitmapX;
                        startTouchY = bitmapY;
                        startLeft = cropRect.left;
                        startTop = cropRect.top;
                        startRight = cropRect.right;
                        startBottom = cropRect.bottom;
                        return true;
                    } else if (isNear(x, y, cropRight, cropTop, handleSize)) {
                        dragMode = 1; // Top-Right
                        isDragging = true;
                        startTouchX = bitmapX;
                        startTouchY = bitmapY;
                        startLeft = cropRect.left;
                        startTop = cropRect.top;
                        startRight = cropRect.right;
                        startBottom = cropRect.bottom;
                        return true;
                    } else if (isNear(x, y, cropLeft, cropBottom, handleSize)) {
                        dragMode = 2; // Bottom-Left
                        isDragging = true;
                        startTouchX = bitmapX;
                        startTouchY = bitmapY;
                        startLeft = cropRect.left;
                        startTop = cropRect.top;
                        startRight = cropRect.right;
                        startBottom = cropRect.bottom;
                        return true;
                    } else if (isNear(x, y, cropRight, cropBottom, handleSize)) {
                        dragMode = 3; // Bottom-Right
                        isDragging = true;
                        startTouchX = bitmapX;
                        startTouchY = bitmapY;
                        startLeft = cropRect.left;
                        startTop = cropRect.top;
                        startRight = cropRect.right;
                        startBottom = cropRect.bottom;
                        return true;
                    } else if (x >= cropLeft && x <= cropRight && y >= cropTop && y <= cropBottom) {
                        dragMode = 4; // Move entire rectangle
                        isDragging = true;
                        startTouchX = bitmapX;
                        startTouchY = bitmapY;
                        startLeft = cropRect.left;
                        startTop = cropRect.top;
                        startRight = cropRect.right;
                        startBottom = cropRect.bottom;
                        return true;
                    }
                    break;

                case MotionEvent.ACTION_MOVE:
                    if (isDragging) {
                        float dx = bitmapX - startTouchX;
                        float dy = bitmapY - startTouchY;

                        int newLeft = startLeft;
                        int newTop = startTop;
                        int newRight = startRight;
                        int newBottom = startBottom;

                        switch (dragMode) {
                            case 0: // Top-Left corner
                                newLeft = startLeft + (int) dx;
                                newTop = startTop + (int) dy;
                                // Ensure minimum size and don't flip
                                if (newRight - newLeft < 20) newLeft = newRight - 20;
                                if (newBottom - newTop < 20) newTop = newBottom - 20;
                                break;

                            case 1: // Top-Right corner
                                newRight = startRight + (int) dx;
                                newTop = startTop + (int) dy;
                                if (newRight - newLeft < 20) newRight = newLeft + 20;
                                if (newBottom - newTop < 20) newTop = newBottom - 20;
                                break;

                            case 2: // Bottom-Left corner
                                newLeft = startLeft + (int) dx;
                                newBottom = startBottom + (int) dy;
                                if (newRight - newLeft < 20) newLeft = newRight - 20;
                                if (newBottom - newTop < 20) newBottom = newTop + 20;
                                break;

                            case 3: // Bottom-Right corner
                                newRight = startRight + (int) dx;
                                newBottom = startBottom + (int) dy;
                                if (newRight - newLeft < 20) newRight = newLeft + 20;
                                if (newBottom - newTop < 20) newBottom = newTop + 20;
                                break;

                            case 4: // Move entire rectangle
                                int width = startRight - startLeft;
                                int height = startBottom - startTop;
                                newLeft = startLeft + (int) dx;
                                newTop = startTop + (int) dy;
                                newRight = newLeft + width;
                                newBottom = newTop + height;
                                break;
                        }

                        // Apply the new rectangle
                        cropRect.set(newLeft, newTop, newRight, newBottom);
                        invalidate();
                    }
                    break;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    isDragging = false;
                    dragMode = -1;
                    break;
            }

            return true;
        }

        private boolean isNear(float x, float y, float cx, float cy, float radius) {
            return Math.abs(x - cx) < radius && Math.abs(y - cy) < radius;
        }
    }
}