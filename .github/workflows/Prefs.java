package com.smackdown.hctp.mobile;

import android.content.Context;
import android.content.SharedPreferences;

/** Penyimpanan preferensi sederhana (SharedPreferences). */
final class Prefs {
    static final String ISO_URI = "iso_uri";
    static final String ISO_NAME = "iso_name";
    static final String ISO_SIZE = "iso_size";
    static final String CARD_URI = "card_uri";
    static final String CARD_NAME = "card_name";
    static final String EMU_PKG = "emu_pkg";
    static final String LAST_PLAYED = "last_played";
    static final String COVER_PATH = "cover_path";

    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("hctp_prefs", Context.MODE_PRIVATE);
    }

    static String getString(Context c, String k) { return sp(c).getString(k, null); }

    static void putString(Context c, String k, String v) {
        SharedPreferences.Editor e = sp(c).edit();
        if (v == null) e.remove(k); else e.putString(k, v);
        e.apply();
    }

    static int getInt(Context c, String k, int def) { return sp(c).getInt(k, def); }
    static void putInt(Context c, String k, int v) { sp(c).edit().putInt(k, v).apply(); }

    static long getLong(Context c, String k, long def) { return sp(c).getLong(k, def); }
    static void putLong(Context c, String k, long v) { sp(c).edit().putLong(k, v).apply(); }

    static float getFloat(Context c, String k, float def) { return sp(c).getFloat(k, def); }
    static void putFloat(Context c, String k, float v) { sp(c).edit().putFloat(k, v).apply(); }

    static void remove(Context c, String k) { sp(c).edit().remove(k).apply(); }
}
