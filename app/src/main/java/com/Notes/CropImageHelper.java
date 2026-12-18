package com.Notes;

import android.graphics.Bitmap;

public class CropImageHelper {
    private static Bitmap tempBitmap;

    public static void setBitmap(Bitmap bitmap) {
        tempBitmap = bitmap;
    }

    public static Bitmap getBitmap() {
        return tempBitmap;
    }

    public static void clear() {
        if (tempBitmap != null) {
            tempBitmap.recycle();
            tempBitmap = null;
        }
    }
}