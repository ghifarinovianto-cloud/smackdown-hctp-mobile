package com.smackdown.hctp.mobile;

import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

public class SettingsActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout c = UiKit.page(this, "SETTINGS");

        c.addView(UiKit.infoBox(this,
                "Pilih file ISO, emulator, dan cover di 'Game & Emulator'. Atur kualitas di 'Graphics'. "
              + "Kelola memory card di 'Memory Card & Save Data'."), UiKit.lp(this, 16));

        Button game = UiKit.button(this, "GAME & EMULATOR");
        game.setOnClickListener(v -> UiKit.go(this, GameLibraryActivity.class));
        c.addView(game, UiKit.lp(this, 16));

        Button gfx = UiKit.button(this, "GRAPHICS");
        gfx.setOnClickListener(v -> UiKit.go(this, GraphicsActivity.class));
        c.addView(gfx, UiKit.lp(this, 10));

        Button save = UiKit.button(this, "MEMORY CARD & SAVE DATA");
        save.setOnClickListener(v -> UiKit.go(this, SaveDataActivity.class));
        c.addView(save, UiKit.lp(this, 10));

        Button ctl = UiKit.button(this, "CONTROLS");
        ctl.setOnClickListener(v -> UiKit.go(this, ControlsActivity.class));
        c.addView(ctl, UiKit.lp(this, 10));

        Button back = UiKit.button(this, "KEMBALI");
        back.setOnClickListener(v -> finish());
        c.addView(back, UiKit.lp(this, 24));
    }
}
