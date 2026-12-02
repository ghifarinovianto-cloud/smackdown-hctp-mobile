package com.smackdown.hctp.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Helper pembuatan UI bertema (hitam, merah, emas). */
final class UiKit {
    private UiKit() {}

    static final int BLACK = 0xFF0B0B0D, PANEL = 0xFF17171C, RED = 0xFFC8102E,
            GOLD = 0xFFD4AF37, WHITE = 0xFFFFFFFF, GREY = 0xFFB5B5BC, OK = 0xFF4CAF50;

    static final ExecutorService IO = Executors.newSingleThreadExecutor();

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    static Button button(Context c, String label) {
        Button b = new Button(c);
        b.setText(label);
        b.setTextColor(WHITE);
        b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setLetterSpacing(0.06f);
        b.setMinHeight(dp(c, 52));
        b.setBackgroundResource(R.drawable.bg_menu_button);
        b.setStateListAnimator(null);
        return b;
    }

    static LinearLayout.LayoutParams lp(Context c, int topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(c, topDp);
        return p;
    }

    static TextView section(Context c, String title) {
        TextView t = text(c, title, 13, GOLD, true);
        t.setLetterSpacing(0.12f);
        t.setPadding(0, dp(c, 22), 0, dp(c, 6));
        return t;
    }

    static TextView infoBox(Context c, String s) {
        TextView t = text(c, s, 13, GREY, false);
        t.setBackgroundResource(R.drawable.bg_panel);
        t.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
        return t;
    }

    /** Membuat halaman dengan header + area scroll; mengembalikan container isi. */
    static LinearLayout page(Activity a, String title) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BLACK);
        root.setPadding(dp(a, 20), dp(a, 12), dp(a, 20), dp(a, 12));

        TextView h = text(a, title, 22, WHITE, true);
        h.setLetterSpacing(0.1f);
        h.setGravity(Gravity.START);
        h.setPadding(0, dp(a, 8), 0, dp(a, 4));
        root.addView(h);
        View bar = new View(a);
        bar.setBackgroundColor(RED);
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 3)));

        ScrollView sv = new ScrollView(a);
        sv.setFillViewport(false);
        LinearLayout content = new LinearLayout(a);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(a, 24));
        sv.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        a.setContentView(root);
        applyInsets(root);
        return content;
    }

    /** Tambahkan padding sebesar system bars (aplikasi target SDK 35 = edge-to-edge). */
    @SuppressWarnings("deprecation")
    static void applyInsets(final View v) {
        final int l0 = v.getPaddingLeft(), t0 = v.getPaddingTop(), r0 = v.getPaddingRight(), b0 = v.getPaddingBottom();
        v.setOnApplyWindowInsetsListener((view, insets) -> {
            int l, t, r, b;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                l = i.left; t = i.top; r = i.right; b = i.bottom;
            } else {
                l = insets.getSystemWindowInsetLeft();
                t = insets.getSystemWindowInsetTop();
                r = insets.getSystemWindowInsetRight();
                b = insets.getSystemWindowInsetBottom();
            }
            view.setPadding(l0 + l, t0 + t, r0 + r, b0 + b);
            return insets;
        });
        v.requestApplyInsets();
    }

    static void go(Activity a, Class<?> target) {
        a.startActivity(new Intent(a, target));
        a.overridePendingTransition(R.anim.slide_in_right, R.anim.fade_out);
    }

    static void message(Activity a, String title, String msg) {
        new AlertDialog.Builder(a).setTitle(title).setMessage(msg)
                .setPositiveButton("OK", null).show();
    }

    static void confirm(Activity a, String title, String msg, String yes, Runnable onYes) {
        new AlertDialog.Builder(a).setTitle(title).setMessage(msg)
                .setPositiveButton(yes, (d, w) -> onYes.run())
                .setNegativeButton("Batal", null).show();
    }

    static boolean alive(Activity a) {
        return !a.isFinishing() && !a.isDestroyed();
    }
}
