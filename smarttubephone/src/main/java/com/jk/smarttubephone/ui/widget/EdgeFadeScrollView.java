package com.jk.smarttubephone.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.widget.HorizontalScrollView;

/**
 * Horizontal scroller that fades its content into a solid background colour at an edge, only
 * while there's more to scroll that way. Drawn over the children, so it never changes the layout.
 */
public class EdgeFadeScrollView extends HorizontalScrollView {
    private final Paint mPaint = new Paint();
    private final int mColor;
    private final int mFadeWidth;

    public EdgeFadeScrollView(Context context, int backgroundColor, int fadeWidthPx) {
        super(context);
        mColor = backgroundColor;
        mFadeWidth = fadeWidthPx;
        setHorizontalScrollBarEnabled(false);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);

        int height = getHeight();
        int left = getScrollX(); // the canvas is in content coordinates here
        int right = left + getWidth();
        int clear = mColor & 0x00FFFFFF;

        if (canScrollHorizontally(-1)) {
            mPaint.setShader(new LinearGradient(left, 0, left + mFadeWidth, 0, mColor, clear, Shader.TileMode.CLAMP));
            canvas.drawRect(left, 0, left + mFadeWidth, height, mPaint);
        }

        if (canScrollHorizontally(1)) {
            mPaint.setShader(new LinearGradient(right - mFadeWidth, 0, right, 0, clear, mColor, Shader.TileMode.CLAMP));
            canvas.drawRect(right - mFadeWidth, 0, right, height, mPaint);
        }
    }
}
