package com.liskovsoft.smartyoutubetv2.common.utils;

import android.content.Context;

/**
 * SmartTube Phone: drop-in for SharedModules' {@link com.liskovsoft.sharedutils.helpers.MessageHelpers}
 * with an on/off switch for every pop-up message (phone app: Settings → Phone → Pop-up messages).<br/>
 * The classes in common import this one instead of the SharedModules class, nothing else changes.
 * The switch is on unless the app turns it off, so the TV app behaves as before.
 */
public final class MessageHelpers {
    private static volatile boolean sEnabled = true;

    private MessageHelpers() {
    }

    public static void setEnabled(boolean enabled) {
        sEnabled = enabled;
    }

    public static boolean isEnabled() {
        return sEnabled;
    }

    public static void showMessage(Context ctx, String TAG, Throwable ex) {
        if (sEnabled) {
            com.liskovsoft.sharedutils.helpers.MessageHelpers.showMessage(ctx, TAG, ex);
        }
    }

    public static void showMessage(Context ctx, String template, Object... params) {
        if (sEnabled) {
            com.liskovsoft.sharedutils.helpers.MessageHelpers.showMessage(ctx, template, params);
        }
    }

    public static void showMessage(Context ctx, String msg) {
        if (sEnabled) {
            com.liskovsoft.sharedutils.helpers.MessageHelpers.showMessage(ctx, msg);
        }
    }

    public static void showMessage(Context ctx, String msg, boolean isLong) {
        if (sEnabled) {
            com.liskovsoft.sharedutils.helpers.MessageHelpers.showMessage(ctx, msg, isLong);
        }
    }

    public static void showMessage(Context ctx, int resId) {
        if (sEnabled) {
            com.liskovsoft.sharedutils.helpers.MessageHelpers.showMessage(ctx, resId);
        }
    }

    public static void showMessage(Context ctx, int resId, Object... formatArgs) {
        if (sEnabled) {
            com.liskovsoft.sharedutils.helpers.MessageHelpers.showMessage(ctx, resId, formatArgs);
        }
    }

    public static void showLongMessage(Context ctx, int resId) {
        if (sEnabled) {
            com.liskovsoft.sharedutils.helpers.MessageHelpers.showLongMessage(ctx, resId);
        }
    }

    public static void showLongMessage(Context ctx, String msg) {
        if (sEnabled) {
            com.liskovsoft.sharedutils.helpers.MessageHelpers.showLongMessage(ctx, msg);
        }
    }

    public static void showLongMessage(Context ctx, String template, Object... params) {
        if (sEnabled) {
            com.liskovsoft.sharedutils.helpers.MessageHelpers.showLongMessage(ctx, template, params);
        }
    }

    /** Callers rely on the pause, so it's kept with the message off. */
    public static void showLongMessageEndPause(Context context, int resId) {
        if (sEnabled) {
            com.liskovsoft.sharedutils.helpers.MessageHelpers.showLongMessageEndPause(context, resId);
            return;
        }

        try {
            Thread.sleep(5_000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    public static void cancelToasts() {
        com.liskovsoft.sharedutils.helpers.MessageHelpers.cancelToasts();
    }
}
