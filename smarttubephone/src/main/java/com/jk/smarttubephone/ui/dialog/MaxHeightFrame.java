package com.jk.smarttubephone.ui.dialog;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

/** Wraps its content up to a maximum height, or takes a fixed height when one is set. */
class MaxHeightFrame extends FrameLayout {
    private int mMaxHeight = -1;
    private int mFixedHeight = -1;

    MaxHeightFrame(Context context) {
        super(context);
    }

    void setMaxHeight(int maxHeight) {
        if (mMaxHeight != maxHeight) {
            mMaxHeight = maxHeight;
            requestLayout();
        }
    }

    void setFixedHeight(int fixedHeight) {
        if (mFixedHeight != fixedHeight) {
            mFixedHeight = fixedHeight;
            requestLayout();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (mFixedHeight > 0) {
            heightMeasureSpec = View.MeasureSpec.makeMeasureSpec(mFixedHeight, View.MeasureSpec.EXACTLY);
        } else if (mMaxHeight > 0) {
            heightMeasureSpec = View.MeasureSpec.makeMeasureSpec(mMaxHeight, View.MeasureSpec.AT_MOST);
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
}
