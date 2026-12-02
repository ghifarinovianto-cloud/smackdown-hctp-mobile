package com.smackdown.hctp.mobile;

import android.app.Activity;

/** Activity dasar: menambahkan animasi transisi saat kembali. */
public abstract class BaseActivity extends Activity {
    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.fade_in, R.anim.slide_out_right);
    }
}
