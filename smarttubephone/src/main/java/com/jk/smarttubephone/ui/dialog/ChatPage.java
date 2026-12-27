package com.jk.smarttubephone.ui.dialog;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.jk.smarttubephone.ui.widget.ChatListView;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.ChatReceiver;

/** Live chat as a full page in the sheet. */
class ChatPage extends AppDialogFragment.Page {
    private final ChatReceiver mReceiver;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private ChatListView mList;

    ChatPage(ChatReceiver receiver, CharSequence title) {
        mReceiver = receiver;
        this.title = title;
        tall = true;
    }

    @Override
    View create(Context context) {
        FrameLayout root = new FrameLayout(context);
        mList = new ChatListView(context, false);
        root.addView(mList, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (mReceiver != null) {
            mReceiver.setCallback(chatItem -> mHandler.post(() -> {
                if (mList != null) {
                    mList.add(chatItem);
                }
            }));
        }

        return root;
    }

    @Override
    void destroy() {
        mHandler.removeCallbacksAndMessages(null);
        if (mReceiver != null) {
            mReceiver.setCallback(null);
        }
        mList = null;
    }
}
