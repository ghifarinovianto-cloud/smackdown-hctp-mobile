package com.smackdown.hctp.mobile;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.DateFormat;
import java.util.Date;

/** Menu utama. */
public class MainActivity extends Activity {

    private TextView status;
    private ImageView cover;
    private boolean animated;

    private static final int[] BUTTONS = {R.id.btn_play_now, R.id.btn_new_game, R.id.btn_continue,
            R.id.btn_load_save, R.id.btn_settings, R.id.btn_controls, R.id.btn_info, R.id.btn_exit};

    private enum Mode { PLAY, NEW, CONTINUE }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        UiKit.applyInsets(findViewById(R.id.root));
        status = findViewById(R.id.status);
        cover = findViewById(R.id.cover_image);

        findViewById(R.id.btn_play_now).setOnClickListener(v -> start(Mode.PLAY));
        findViewById(R.id.btn_new_game).setOnClickListener(v -> start(Mode.NEW));
        findViewById(R.id.btn_continue).setOnClickListener(v -> start(Mode.CONTINUE));
        findViewById(R.id.btn_load_save).setOnClickListener(v -> UiKit.go(this, SaveDataActivity.class));
        findViewById(R.id.btn_settings).setOnClickListener(v -> UiKit.go(this, SettingsActivity.class));
        findViewById(R.id.btn_controls).setOnClickListener(v -> UiKit.go(this, ControlsActivity.class));
        findViewById(R.id.btn_info).setOnClickListener(v -> UiKit.go(this, InfoActivity.class));
        findViewById(R.id.btn_exit).setOnClickListener(v -> finishAffinity());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        loadCover();
        if (!animated) {
            animated = true;
            for (int i = 0; i < BUTTONS.length; i++) {
                View v = findViewById(BUTTONS[i]);
                v.setAlpha(0f);
                v.setTranslationX(UiKit.dp(this, 40));
                v.animate().alpha(1f).translationX(0f).setStartDelay(60L * i).setDuration(280).start();
            }
        }
    }

    private void refreshStatus() {
        String isoName = Prefs.getString(this, Prefs.ISO_NAME);
        String pkg = Prefs.getString(this, Prefs.EMU_PKG);
        String card = Prefs.getString(this, Prefs.CARD_NAME);
        StringBuilder sb = new StringBuilder();
        sb.append("ISO: ").append(isoName != null ? isoName : "belum dipilih").append('\n');
        sb.append("Emulator: ");
        if (pkg == null) sb.append("belum dipilih");
        else sb.append(EmulatorLauncher.isInstalled(this, pkg) ? EmulatorLauncher.labelOf(this, pkg) : pkg + " (tidak terpasang)");
        sb.append('\n').append("Memory card: ").append(card != null ? card : "belum dipilih");
        status.setText(sb.toString());
    }

    private void loadCover() {
        String path = Prefs.getString(this, Prefs.COVER_PATH);
        if (path == null || !new File(path).exists()) { cover.setImageDrawable(null); return; }
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, o);
        int target = UiKit.dp(this, 360);
        int sample = 1;
        while (o.outWidth / (sample * 2) >= target) sample *= 2;
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;
        Bitmap bmp = BitmapFactory.decodeFile(path, o);
        if (bmp != null) cover.setImageBitmap(bmp);
    }

    private void start(Mode mode) {
        final String iso = Prefs.getString(this, Prefs.ISO_URI);
        final String pkg = Prefs.getString(this, Prefs.EMU_PKG);

        if (mode == Mode.CONTINUE && Prefs.getLong(this, Prefs.LAST_PLAYED, 0) == 0) {
            UiKit.message(this, "CONTINUE", "Belum ada sesi bermain yang tercatat oleh aplikasi ini. Gunakan PLAY NOW atau NEW GAME.");
            return;
        }
        if (iso == null) {
            UiKit.confirm(this, "File ISO belum dipilih", "Pilih file ISO SmackDown! Here Comes the Pain milik Anda terlebih dahulu.",
                    "PILIH ISO", () -> UiKit.go(this, GameLibraryActivity.class));
            return;
        }
        if (pkg == null || !EmulatorLauncher.isInstalled(this, pkg)) {
            UiKit.confirm(this, "Emulator belum siap",
                    "Aplikasi ini memerlukan emulator PS2 terpasang (mis. ARMSX2, open-source). Pilih emulator di pengaturan.",
                    "PENGATURAN", () -> UiKit.go(this, GameLibraryActivity.class));
            return;
        }

        final Uri isoUri = Uri.parse(iso);
        final String cardUri = Prefs.getString(this, Prefs.CARD_URI);
        Toast.makeText(this, "Memeriksa ISO…", Toast.LENGTH_SHORT).show();
        UiKit.IO.execute(() -> {
            IsoManager.IsoInfo info = IsoManager.inspect(this, isoUri);
            String backupNote = "";
            if (mode == Mode.NEW && cardUri != null && info.readable) {
                try {
                    MemoryCardManager.backup(this, Uri.parse(cardUri), "before-newgame_");
                    backupNote = "\nMemory card dicadangkan otomatis sebelum NEW GAME.";
                } catch (Exception e) {
                    backupNote = "\n(Backup memory card otomatis gagal: " + e.getMessage() + ")";
                }
            }
            final String note = backupNote;
            runOnUiThread(() -> {
                if (!UiKit.alive(this)) return;
                if (!info.readable) {
                    UiKit.message(this, "ISO tidak dapat dibaca", info.message + "\nPilih ulang file ISO di Settings.");
                    return;
                }
                if (!info.iso9660) {
                    UiKit.confirm(this, "Peringatan format ISO", info.message + "\n\nTetap kirim ke emulator?",
                            "TETAP LANJUT", () -> doLaunch(isoUri, pkg, mode, note));
                    return;
                }
                doLaunch(isoUri, pkg, mode, note);
            });
        });
    }

    private void doLaunch(Uri iso, String pkg, Mode mode, String note) {
        EmulatorLauncher.Result r = EmulatorLauncher.launch(this, iso, pkg);
        if (r.outcome == EmulatorLauncher.Outcome.FAILED) {
            UiKit.message(this, "Gagal", r.message);
            return;
        }
        Prefs.putLong(this, Prefs.LAST_PLAYED, System.currentTimeMillis());
        String hint = mode == Mode.NEW ? "\nDi dalam game pilih NEW/mulai baru. Jangan menimpa slot save lama."
                : mode == Mode.CONTINUE ? "\nDi dalam game pilih LOAD untuk melanjutkan dari memory card." : "";
        Toast.makeText(this, r.message + hint + note, Toast.LENGTH_LONG).show();
    }

    @SuppressWarnings("unused")
    private String lastPlayedText() {
        long t = Prefs.getLong(this, Prefs.LAST_PLAYED, 0);
        return t == 0 ? "-" : DateFormat.getDateTimeInstance().format(new Date(t));
    }
}
