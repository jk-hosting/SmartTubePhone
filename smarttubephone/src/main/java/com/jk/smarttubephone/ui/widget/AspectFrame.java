package com.jk.smarttubephone.ui.widget;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

/**
 * FrameLayout whose height follows its width: height = width / ratio.
 */
public class AspectFrame extends FrameLayout {
    private float mRatio;

    public AspectFrame(Context context, float widthToHeight) {
        super(context);
        mRatio = widthToHeight;
    }

    public void setRatio(float widthToHeight) {
        if (mRatio != widthToHeight) {
            mRatio = widthToHeight;
            requestLayout();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = View.MeasureSpec.getSize(widthMeasureSpec);
        if (mRatio > 0 && width > 0) {
            int height = Math.round(width / mRatio);
            super.onMeasure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        } else {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }
}
