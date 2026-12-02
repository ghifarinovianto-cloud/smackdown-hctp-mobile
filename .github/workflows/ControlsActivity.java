package com.smackdown.hctp.mobile;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.LinkedHashSet;
import java.util.Set;

/** Editor + penguji gamepad virtual (landscape layar penuh). */
public class ControlsActivity extends BaseActivity {

    private VirtualGamepadView pad;
    private TextView readout;
    private Button modeBtn;
    private final Set<String> down = new LinkedHashSet<>();
    private float lx, ly, rx, ry;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            getWindow().getAttributes().layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(UiKit.BLACK);

        pad = new VirtualGamepadView(this);
        root.addView(pad, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setGravity(Gravity.CENTER_HORIZONTAL);
        top.setPadding(UiKit.dp(this, 8), UiKit.dp(this, 6), UiKit.dp(this, 8), UiKit.dp(this, 6));
        top.setBackgroundColor(0xAA000000);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        modeBtn = small("MODE: EDIT", v -> toggleMode());
        bar.addView(modeBtn);
        bar.addView(small("UKURAN −", v -> pad.adjustSelectedScale(-0.1f)));
        bar.addView(small("UKURAN +", v -> pad.adjustSelectedScale(0.1f)));
        bar.addView(small("OPASITAS", v -> {
            int p = pad.getAlphaPercent() + 15;
            pad.setAlphaPercent(p > 100 ? 25 : p);
            readout.setText("Opasitas: " + pad.getAlphaPercent() + "%");
        }));
        bar.addView(small("RESET", v -> UiKit.confirm(this, "Reset layout?",
                "Posisi, ukuran, dan opasitas semua tombol dikembalikan ke bawaan.", "RESET", () -> pad.resetLayout())));
        bar.addView(small("SELESAI", v -> finish()));
        top.addView(bar);

        readout = new TextView(this);
        readout.setTextColor(UiKit.GOLD);
        readout.setTextSize(12);
        readout.setTypeface(Typeface.MONOSPACE);
        readout.setText(pad.selectionDescription());
        top.addView(readout);

        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        root.addView(top, tp);
        setContentView(root);

        pad.setSelectionListener(d -> { if (pad.isEditMode()) readout.setText(d); });
        pad.setListener(new VirtualGamepadView.Listener() {
            @Override public void onButton(String name, boolean isDown) {
                if (isDown) down.add(name); else down.remove(name);
                showTest();
            }
            @Override public void onStick(boolean left, float x, float y) {
                if (left) { lx = x; ly = y; } else { rx = x; ry = y; }
                showTest();
            }
        });
        pad.setEditMode(true);
    }

    private Button small(String t, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t);
        b.setTextSize(11);
        b.setTextColor(Color.WHITE);
        b.setBackgroundResource(R.drawable.bg_menu_button);
        b.setStateListAnimator(null);
        b.setMinHeight(UiKit.dp(this, 36));
        b.setMinimumHeight(UiKit.dp(this, 36));
        b.setPadding(UiKit.dp(this, 10), 0, UiKit.dp(this, 10), 0);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, UiKit.dp(this, 36));
        p.setMargins(UiKit.dp(this, 3), 0, UiKit.dp(this, 3), 0);
        b.setLayoutParams(p);
        return b;
    }

    private void toggleMode() {
        boolean edit = !pad.isEditMode();
        pad.setEditMode(edit);
        modeBtn.setText(edit ? "MODE: EDIT" : "MODE: UJI");
        if (edit) readout.setText(pad.selectionDescription());
        else { down.clear(); showTest(); }
    }

    private void showTest() {
        runOnUiThread(() -> readout.setText(String.format(java.util.Locale.US,
                "UJI  tombol: %s  |  L(%.2f,%.2f)  R(%.2f,%.2f)",
                down.isEmpty() ? "-" : down.toString(), lx, ly, rx, ry)));
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                  | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                  | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }
}
