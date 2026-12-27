package com.jk.smarttubephone.ui.base;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.AbsListView;
import android.widget.ScrollView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Keeps a screen's content clear of the mini player.
 * <p>
 * Phones held upright: the card spans the screen, so the content ends above it. Tablets and phones
 * held sideways: the card is compact, in the corner, so the content runs on to the bottom of the
 * screen and its lists get extra room at the end instead, to scroll their last items out from
 * under the card. Ending the whole content above the card left an empty band across the screen
 * beside it.
 */
final class MiniPlayerSpace implements ViewTreeObserver.OnGlobalLayoutListener {
    /** A list's own bottom padding and clipping, before the card's room was added. */
    private static final class Base {
        final int bottom;
        final boolean clip;

        Base(int bottom, boolean clip) {
            this.bottom = bottom;
            this.clip = clip;
        }
    }

    private final ViewGroup mContent;
    private final Map<View, Base> mLifted = new WeakHashMap<>();
    private int mSpace;
    private boolean mSpansWidth = true;

    MiniPlayerSpace(ViewGroup content) {
        mContent = content;
        // Screens swap their lists (sections, search results...): new ones need the room too
        content.getViewTreeObserver().addOnGlobalLayoutListener(this);
    }

    void set(int space, boolean spansWidth) {
        mSpace = space;
        mSpansWidth = spansWidth;
        apply();
    }

    @Override
    public void onGlobalLayout() {
        apply();
    }

    private void apply() {
        int listSpace = mSpansWidth ? 0 : mSpace;
        int contentSpace = mSpace;

        if (listSpace > 0) {
            // No list to scroll out from under the card (a web page...): end above it as on a phone
            if (lift(mContent, listSpace) > 0) {
                contentSpace = 0;
            }
        } else if (!mLifted.isEmpty()) {
            lift(mContent, 0); // back to the lists' own padding
            mLifted.clear();
        }

        if (mContent.getPaddingBottom() != contentSpace) {
            mContent.setPadding(0, 0, 0, contentSpace);
        }
    }

    /** Adds {@code space} to the end of every vertical list in {@code view}. Returns the number of lists shown. */
    private int lift(View view, int space) {
        if (isVerticalList(view)) {
            ViewGroup list = (ViewGroup) view;
            Base base = mLifted.get(list);
            if (base == null) {
                base = new Base(list.getPaddingBottom(), list.getClipToPadding());
                mLifted.put(list, base);
            }
            int bottom = base.bottom + space;
            if (list.getPaddingBottom() != bottom) {
                list.setPadding(list.getPaddingLeft(), list.getPaddingTop(), list.getPaddingRight(), bottom);
            }
            // The items scroll on under the card, not cut off above it
            boolean clip = space > 0 ? false : base.clip;
            if (list.getClipToPadding() != clip) {
                list.setClipToPadding(clip);
            }
            return list.isShown() ? 1 : 0;
        }

        int count = 0;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                count += lift(group.getChildAt(i), space);
            }
        }
        return count;
    }

    private static boolean isVerticalList(View view) {
        if (view instanceof ScrollView || view instanceof AbsListView) {
            return true;
        }
        if (view instanceof RecyclerView) {
            RecyclerView.LayoutManager layout = ((RecyclerView) view).getLayoutManager();
            return layout != null && layout.canScrollVertically(); // not the rows that scroll sideways
        }
        return false;
    }
}
