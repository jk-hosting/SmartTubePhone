package com.jk.smarttubephone.ui.widget;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.drawable.ColorDrawable;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.jk.smarttubephone.ui.Ui;

import android.graphics.drawable.Drawable;

/**
 * Thumbnail loading. Cards on a phone are much wider than TV cards, so YouTube's small
 * thumbnails are swapped for the 1280px one when the url allows it, falling back to the original.
 */
public final class Images {
    private Images() {
    }

    public static boolean canLoad(Context context) {
        Activity activity = findActivity(context);
        return activity == null || !(activity.isDestroyed() || activity.isFinishing());
    }

    public static void load(ImageView view, String url, boolean hiRes) {
        if (!canLoad(view.getContext())) {
            return;
        }

        if (url == null) {
            Glide.with(view).clear(view);
            view.setImageDrawable(new ColorDrawable(Ui.CARD_HI));
            return;
        }

        String better = hiRes ? upgrade(url) : url;

        RequestBuilder<Drawable> request = Glide.with(view)
                .load(better)
                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                .placeholder(new ColorDrawable(Ui.CARD_HI))
                .transition(DrawableTransitionOptions.withCrossFade(150))
                .centerCrop();

        if (!better.equals(url)) {
            request = request.error(Glide.with(view).load(url).centerCrop());
        }

        request.into(view);
    }

    public static void loadCircle(ImageView view, String url) {
        if (!canLoad(view.getContext())) {
            return;
        }

        if (url == null) {
            Glide.with(view).clear(view);
            view.setImageDrawable(Ui.circle(Ui.CARD_HI));
            return;
        }

        Glide.with(view)
                .load(url)
                .placeholder(Ui.circle(Ui.CARD_HI))
                .circleCrop()
                .into(view);
    }

    public static void clear(ImageView view) {
        if (canLoad(view.getContext())) {
            Glide.with(view).clear(view);
        }
    }

    /**
     * hqdefault/mqdefault/sddefault -> hq720 (YouTube serves it for nearly every video).
     */
    public static String upgrade(String url) {
        if (url == null || !url.contains("ytimg.com/vi")) {
            return url;
        }

        String[] small = {"/hqdefault.", "/mqdefault.", "/sddefault.", "/default."};
        for (String name : small) {
            int idx = url.indexOf(name);
            if (idx != -1) {
                int extStart = idx + name.length();
                int extEnd = extStart;
                while (extEnd < url.length() && Character.isLetter(url.charAt(extEnd))) {
                    extEnd++;
                }
                String ext = url.substring(extStart, extEnd);
                String prefix = url.substring(0, idx);
                // webp thumbnails live under /vi_webp/, jpg under /vi/
                return prefix + "/hq720." + ext;
            }
        }

        return url;
    }

    private static Activity findActivity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) {
                return (Activity) context;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }
}
