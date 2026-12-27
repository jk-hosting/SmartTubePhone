package com.jk.smarttubephone.ui.widget;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

/**
 * Holds its content at up to a maximum width (tablets), so text columns and cards don't stretch
 * across the whole screen. Place it with a gravity to centre or align it.
 */
public class MaxWidthFrame extends FrameLayout {
    private final int mMaxWidth;

    public MaxWidthFrame(Context context, int maxWidthPx) {
        super(context);
        mMaxWidth = maxWidthPx;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = View.MeasureSpec.getSize(widthMeasureSpec);
        if (mMaxWidth > 0 && width > mMaxWidth) {
            widthMeasureSpec = View.MeasureSpec.makeMeasureSpec(mMaxWidth, View.MeasureSpec.EXACTLY);
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
}
