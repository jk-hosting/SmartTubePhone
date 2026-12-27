package com.jk.smarttubephone.cast;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Paired TVs and this phone's remote id, kept in the app's preferences. */
final class CastStore {
    private static final String PREFS = "smarttube_phone";
    private static final String KEY_SCREENS = "cast_screens";
    private static final String KEY_LAST = "cast_last_screen";
    private static final String KEY_DEVICE_ID = "cast_device_id";
    private static final String KEY_DIAL = "cast_dial_screens";

    private final SharedPreferences mPrefs;

    CastStore(Context context) {
        mPrefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Paired TVs, the last one used first. */
    List<LoungeClient.Screen> getScreens() {
        List<LoungeClient.Screen> result = new ArrayList<>();
        try {
            JSONArray items = new JSONArray(mPrefs.getString(KEY_SCREENS, "[]"));
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.getJSONObject(i);
                result.add(new LoungeClient.Screen(item.getString("id"), item.optString("name", "TV"),
                        item.optString("token", null), item.optLong("expiration", 0)));
            }
        } catch (JSONException e) {
            // start over
        }

        String last = mPrefs.getString(KEY_LAST, null);
        for (int i = 0; i < result.size(); i++) {
            if (result.get(i).id.equals(last)) {
                result.add(0, result.remove(i));
                break;
            }
        }
        return result;
    }

    /** Adds the TV, or updates it when it's already paired (new name or token). */
    void save(LoungeClient.Screen screen) {
        List<LoungeClient.Screen> screens = getScreens();
        boolean replaced = false;
        for (int i = 0; i < screens.size(); i++) {
            if (screens.get(i).id.equals(screen.id)) {
                screens.set(i, screen);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            screens.add(screen);
        }
        write(screens);
    }

    void remove(String screenId) {
        List<LoungeClient.Screen> screens = getScreens();
        for (int i = 0; i < screens.size(); i++) {
            if (screens.get(i).id.equals(screenId)) {
                screens.remove(i);
                break;
            }
        }
        write(screens);
    }

    void setLast(String screenId) {
        mPrefs.edit().putString(KEY_LAST, screenId).apply();
    }

    /** The linked TV behind a TV found on Wi-Fi (by its DIAL id), or null when it was never linked. */
    String getDialScreenId(String dialId) {
        try {
            JSONObject map = new JSONObject(mPrefs.getString(KEY_DIAL, "{}"));
            return map.has(dialId) ? map.getString(dialId) : null;
        } catch (JSONException e) {
            return null;
        }
    }

    void setDialScreenId(String dialId, String screenId) {
        JSONObject map;
        try {
            map = new JSONObject(mPrefs.getString(KEY_DIAL, "{}"));
        } catch (JSONException e) {
            map = new JSONObject();
        }
        try {
            map.put(dialId, screenId);
        } catch (JSONException e) {
            return;
        }
        mPrefs.edit().putString(KEY_DIAL, map.toString()).apply();
    }

    /** Stays the same for this install, so the TV always sees the same remote. */
    String getDeviceId() {
        String id = mPrefs.getString(KEY_DEVICE_ID, null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            mPrefs.edit().putString(KEY_DEVICE_ID, id).apply();
        }
        return id;
    }

    private void write(List<LoungeClient.Screen> screens) {
        JSONArray items = new JSONArray();
        try {
            for (LoungeClient.Screen screen : screens) {
                JSONObject item = new JSONObject();
                item.put("id", screen.id);
                item.put("name", screen.name);
                item.put("token", screen.token);
                item.put("expiration", screen.expiration);
                items.put(item);
            }
        } catch (JSONException e) {
            return;
        }
        mPrefs.edit().putString(KEY_SCREENS, items.toString()).apply();
    }
}
