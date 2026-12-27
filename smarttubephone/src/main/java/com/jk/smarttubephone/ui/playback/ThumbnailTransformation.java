package com.jk.smarttubephone.ui.playback;

import android.graphics.Bitmap;

import androidx.annotation.NonNull;

import com.bumptech.glide.load.engine.bitmap_recycle.BitmapPool;
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation;

import java.nio.ByteBuffer;
import java.security.MessageDigest;

/** Cuts one frame out of a storyboard sprite sheet. */
class ThumbnailTransformation extends BitmapTransformation {
    private final int mWidth;
    private final int mHeight;
    private final int mRows;
    private final int mCols;
    private final int mX;
    private final int mY;

    ThumbnailTransformation(long positionMs, int width, int height, int rowCount, int colCount, int durationEachMs) {
        mWidth = width;
        mHeight = height;
        mRows = Math.max(1, rowCount);
        mCols = Math.max(1, colCount);
        int thumbPos = durationEachMs > 0 ? (int) (positionMs / durationEachMs) : 0;
        mY = Math.min(thumbPos / mCols, mRows - 1);
        mX = thumbPos % mCols;
    }

    @Override
    protected Bitmap transform(@NonNull BitmapPool pool, @NonNull Bitmap sheet, int outWidth, int outHeight) {
        int width = mWidth == 0 ? sheet.getWidth() / mCols : mWidth;
        int height = mHeight == 0 ? sheet.getHeight() / mRows : mHeight;
        int x = Math.min(mX * width, Math.max(0, sheet.getWidth() - width));
        int y = Math.min(mY * height, Math.max(0, sheet.getHeight() - height));
        width = Math.min(width, sheet.getWidth());
        height = Math.min(height, sheet.getHeight());
        return Bitmap.createBitmap(sheet, x, y, width, height);
    }

    @Override
    public void updateDiskCacheKey(@NonNull MessageDigest messageDigest) {
        messageDigest.update(ByteBuffer.allocate(16).putInt(mX).putInt(mY).putInt(mWidth).putInt(mHeight).array());
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof ThumbnailTransformation)) {
            return false;
        }
        ThumbnailTransformation other = (ThumbnailTransformation) obj;
        return other.mX == mX && other.mY == mY && other.mWidth == mWidth && other.mHeight == mHeight;
    }

    @Override
    public int hashCode() {
        return ((mX * 31 + mY) * 31 + mWidth) * 31 + mHeight;
    }
}
