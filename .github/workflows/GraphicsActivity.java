package com.smackdown.hctp.mobile;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class GraphicsActivity extends BaseActivity {
    private static final int REQ_SAVE_INI = 1;
    private LinearLayout box;
    private TextView preview;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        box = UiKit.page(this, "GRAPHICS");
        build();
    }

    private void build() {
        box.removeAllViews();

        box.addView(UiKit.infoBox(this, GraphicsSettings.RECOMMENDATION), UiKit.lp(this, 14));

        Button rec = UiKit.button(this, "TERAPKAN REKOMENDASI HELIO G85");
        rec.setOnClickListener(v -> UiKit.confirm(this, "Terapkan rekomendasi?",
                "Semua nilai grafis akan diganti dengan rekomendasi untuk Helio G85.", "TERAPKAN", () -> {
                    GraphicsSettings.applyRecommended(this);
                    build();
                }));
        box.addView(rec, UiKit.lp(this, 12));

        box.addView(UiKit.section(this, "PENGATURAN"));
        choice("Resolution", GraphicsSettings.keyRes(), GraphicsSettings.RESOLUTION);
        choice("Rendering", GraphicsSettings.keyRenderer(), GraphicsSettings.RENDERER);
        choice("Texture Filtering", GraphicsSettings.keyFilter(), GraphicsSettings.FILTER);
        choice("Frame Rate", GraphicsSettings.keyFps(), GraphicsSettings.FRAMERATE);
        choice("Aspect Ratio", GraphicsSettings.keyAspect(), GraphicsSettings.ASPECT);

        Switch vs = new Switch(this);
        vs.setText("VSync");
        vs.setTextColor(UiKit.WHITE);
        vs.setTextSize(15);
        vs.setChecked(GraphicsSettings.get(this, GraphicsSettings.keyVsync()) == 1);
        vs.setOnCheckedChangeListener((cb, on) -> {
            GraphicsSettings.set(this, GraphicsSettings.keyVsync(), on ? 1 : 0);
            updatePreview();
        });
        vs.setPadding(0, UiKit.dp(this, 14), 0, UiKit.dp(this, 6));
        box.addView(vs);

        choice("Performance Mode", GraphicsSettings.keyPerf(), GraphicsSettings.PERF);

        box.addView(UiKit.section(this, "EKSPOR KE EMULATOR"));
        box.addView(UiKit.infoBox(this,
                "Aplikasi ini tidak dapat mengubah konfigurasi emulator lain secara otomatis (dibatasi Android). "
              + "Salin atau simpan potongan konfigurasi di bawah, lalu cocokkan nilainya di pengaturan emulator. "
              + "Nama kunci dapat berbeda antar versi emulator."));
        preview = UiKit.text(this, "", 11, UiKit.GOLD, false);
        preview.setTypeface(Typeface.MONOSPACE);
        preview.setBackgroundResource(R.drawable.bg_panel);
        int p = UiKit.dp(this, 12);
        preview.setPadding(p, p, p, p);
        preview.setTextIsSelectable(true);
        box.addView(preview, UiKit.lp(this, 8));
        updatePreview();

        Button copy = UiKit.button(this, "SALIN KE CLIPBOARD");
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("hctp-gfx", GraphicsSettings.toIni(this)));
            Toast.makeText(this, "Disalin", Toast.LENGTH_SHORT).show();
        });
        box.addView(copy, UiKit.lp(this, 10));

        Button save = UiKit.button(this, "SIMPAN SEBAGAI FILE .ini");
        save.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TITLE, "hctp_graphics_snippet.ini");
            startActivityForResult(i, REQ_SAVE_INI);
        });
        box.addView(save, UiKit.lp(this, 8));

        Button back = UiKit.button(this, "KEMBALI");
        back.setOnClickListener(v -> finish());
        box.addView(back, UiKit.lp(this, 24));
    }

    private void choice(String label, final String key, final String[] names) {
        box.addView(UiKit.text(this, label, 13, UiKit.GREY, false), UiKit.lp(this, 12));
        final Button btn = UiKit.button(this, names[GraphicsSettings.get(this, key)]);
        btn.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle(label).setItems(names, (d, w) -> {
            GraphicsSettings.set(this, key, w);
            btn.setText(names[w]);
            updatePreview();
        }).show());
        box.addView(btn, UiKit.lp(this, 4));
    }

    private void updatePreview() {
        if (preview != null) preview.setText(GraphicsSettings.toIni(this));
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_SAVE_INI || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try (OutputStream os = getContentResolver().openOutputStream(uri, "wt")) {
            if (os == null) throw new IllegalStateException("stream null");
            os.write(GraphicsSettings.toIni(this).getBytes(StandardCharsets.UTF_8));
            Toast.makeText(this, "Tersimpan", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            UiKit.message(this, "Gagal menyimpan", String.valueOf(e.getMessage()));
        }
    }
}
