package com.jk.smarttubephone.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import com.jk.smarttubephone.ui.Ui;

/** Thin watched-progress line drawn at the bottom of a thumbnail. */
public class ProgressLine extends View {
    private final Paint mTrack = new Paint();
    private final Paint mFill = new Paint();
    private float mFraction;

    public ProgressLine(Context context) {
        super(context);
        mTrack.setColor(0x66FFFFFF);
        mFill.setColor(Ui.ACCENT);
    }

    /** @param percent 0..100, anything <= 0 hides the line */
    public void setPercent(float percent) {
        float fraction = percent <= 0 ? 0 : Math.min(1f, Math.max(0.03f, percent / 100f));
        if (fraction != mFraction) {
            mFraction = fraction;
            setVisibility(fraction > 0 ? VISIBLE : GONE);
            invalidate();
        }
        if (fraction == 0) {
            setVisibility(GONE);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        canvas.drawRect(0, 0, w, h, mTrack);
        canvas.drawRect(0, 0, w * mFraction, h, mFill);
    }
}
