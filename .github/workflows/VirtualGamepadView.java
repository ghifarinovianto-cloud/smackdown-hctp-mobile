package com.smackdown.hctp.mobile;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Gamepad virtual PS2: D-Pad, stik analog kiri/kanan, X/O/Square/Triangle, L1/L2/R1/R2,
 * START/SELECT. Mendukung multi-touch, mode EDIT (geser + ubah ukuran + opasitas) dan
 * mode UJI (mengirim event ke {@link Listener}). Layout disimpan per-kontrol di Prefs.
 *
 * Catatan: view ini menghasilkan event input yang nyata, tetapi pada v1.0 tidak ada engine
 * emulator tertanam yang menerimanya. Ia dipakai untuk mendesain layout dan menguji sentuhan.
 */
public class VirtualGamepadView extends View {

    public interface Listener {
        void onButton(String name, boolean down);
        void onStick(boolean left, float x, float y);
    }

    public interface SelectionListener {
        void onSelectionChanged(String description);
    }

    private static final int T_DPAD = 0, T_STICK = 1, T_BTN = 2;
    private static final int UP = 1, DOWN = 2, LEFT = 4, RIGHT = 8;
    private static final int SYM_NONE = 0, SYM_TRI = 1, SYM_CIR = 2, SYM_CRO = 3, SYM_SQU = 4;

    private static final class Ctl {
        final String id, label;
        final int type, sym;
        final float dx, dy, ds;      // default x, y (fraksi layar) dan ukuran (fraksi sisi terpendek)
        final int color;
        float x, y, scale = 1f;
        boolean pressed;
        float ax, ay;
        int dir;
        int pointerId = -1;

        Ctl(String id, String label, int type, int sym, int color, float x, float y, float s) {
            this.id = id; this.label = label; this.type = type; this.sym = sym; this.color = color;
            this.dx = x; this.dy = y; this.ds = s; this.x = x; this.y = y;
        }
    }

    private final List<Ctl> ctls = new ArrayList<>();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private boolean editMode = true;
    private Ctl selected;
    private float grabX, grabY;
    private int alphaPct = 70;
    private Listener listener;
    private SelectionListener selListener;

    public VirtualGamepadView(Context c) { super(c); init(); }
    public VirtualGamepadView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        line.setStyle(Paint.Style.STROKE);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setTypeface(Typeface.DEFAULT_BOLD);
        txt.setColor(0xFFFFFFFF);

        add(new Ctl("L2", "L2", T_BTN, SYM_NONE, 0xFFFFFFFF, 0.06f, 0.12f, 0.12f));
        add(new Ctl("L1", "L1", T_BTN, SYM_NONE, 0xFFFFFFFF, 0.06f, 0.28f, 0.12f));
        add(new Ctl("R2", "R2", T_BTN, SYM_NONE, 0xFFFFFFFF, 0.94f, 0.12f, 0.12f));
        add(new Ctl("R1", "R1", T_BTN, SYM_NONE, 0xFFFFFFFF, 0.94f, 0.28f, 0.12f));
        add(new Ctl("DPAD", "D-Pad", T_DPAD, SYM_NONE, 0xFFFFFFFF, 0.15f, 0.55f, 0.34f));
        add(new Ctl("LSTICK", "Analog Kiri", T_STICK, SYM_NONE, 0xFFFFFFFF, 0.30f, 0.80f, 0.30f));
        add(new Ctl("RSTICK", "Analog Kanan", T_STICK, SYM_NONE, 0xFFFFFFFF, 0.70f, 0.80f, 0.30f));
        add(new Ctl("TRIANGLE", "Triangle", T_BTN, SYM_TRI, 0xFF2EB67D, 0.85f, 0.35f, 0.15f));
        add(new Ctl("SQUARE", "Square", T_BTN, SYM_SQU, 0xFFD87BB8, 0.786f, 0.49f, 0.15f));
        add(new Ctl("CIRCLE", "O (Circle)", T_BTN, SYM_CIR, 0xFFE0344B, 0.914f, 0.49f, 0.15f));
        add(new Ctl("CROSS", "X (Cross)", T_BTN, SYM_CRO, 0xFF4F86F7, 0.85f, 0.63f, 0.15f));
        add(new Ctl("SELECT", "SELECT", T_BTN, SYM_NONE, 0xFFFFFFFF, 0.42f, 0.90f, 0.09f));
        add(new Ctl("START", "START", T_BTN, SYM_NONE, 0xFFFFFFFF, 0.58f, 0.90f, 0.09f));

        alphaPct = Prefs.getInt(getContext(), "ctl_alpha", 70);
        for (Ctl c : ctls) {
            c.x = Prefs.getFloat(getContext(), "ctl_" + c.id + "_x", c.dx);
            c.y = Prefs.getFloat(getContext(), "ctl_" + c.id + "_y", c.dy);
            c.scale = Prefs.getFloat(getContext(), "ctl_" + c.id + "_s", 1f);
        }
    }

    private void add(Ctl c) { ctls.add(c); }

    // ---------------- API publik
    public void setListener(Listener l) { listener = l; }
    public void setSelectionListener(SelectionListener l) { selListener = l; }
    public boolean isEditMode() { return editMode; }

    public void setEditMode(boolean edit) {
        editMode = edit;
        releaseAll();
        notifySelection();
        invalidate();
    }

    public int getAlphaPercent() { return alphaPct; }

    public void setAlphaPercent(int pct) {
        alphaPct = Math.max(20, Math.min(100, pct));
        Prefs.putInt(getContext(), "ctl_alpha", alphaPct);
        invalidate();
    }

    public void adjustSelectedScale(float delta) {
        if (selected == null) return;
        selected.scale = Math.max(0.5f, Math.min(2.0f, selected.scale + delta));
        persist(selected);
        notifySelection();
        invalidate();
    }

    public void resetLayout() {
        for (Ctl c : ctls) {
            c.x = c.dx; c.y = c.dy; c.scale = 1f;
            Prefs.remove(getContext(), "ctl_" + c.id + "_x");
            Prefs.remove(getContext(), "ctl_" + c.id + "_y");
            Prefs.remove(getContext(), "ctl_" + c.id + "_s");
        }
        alphaPct = 70;
        Prefs.putInt(getContext(), "ctl_alpha", alphaPct);
        notifySelection();
        invalidate();
    }

    public String selectionDescription() {
        return selected == null ? "Sentuh sebuah kontrol untuk memilih"
                : String.format(Locale.US, "Terpilih: %s • ukuran %d%%", selected.label, Math.round(selected.scale * 100));
    }

    private void notifySelection() {
        if (selListener != null) selListener.onSelectionChanged(selectionDescription());
    }

    private void persist(Ctl c) {
        Prefs.putFloat(getContext(), "ctl_" + c.id + "_x", c.x);
        Prefs.putFloat(getContext(), "ctl_" + c.id + "_y", c.y);
        Prefs.putFloat(getContext(), "ctl_" + c.id + "_s", c.scale);
    }

    // ---------------- Geometri
    private float radius(Ctl c) { return c.ds * c.scale * Math.min(getWidth(), getHeight()) / 2f; }
    private float cx(Ctl c) { return c.x * getWidth(); }
    private float cy(Ctl c) { return c.y * getHeight(); }

    private Ctl hit(float px, float py) {
        for (int i = ctls.size() - 1; i >= 0; i--) {
            Ctl c = ctls.get(i);
            float r = radius(c) * (c.type == T_STICK ? 1.25f : 1.1f);
            float dx = px - cx(c), dy = py - cy(c);
            if (dx * dx + dy * dy <= r * r) return c;
        }
        return null;
    }

    // ---------------- Gambar
    @Override
    protected void onDraw(Canvas cv) {
        cv.drawColor(0xFF101014);
        int a = Math.round(alphaPct * 2.55f);
        for (Ctl c : ctls) {
            float r = radius(c), x = cx(c), y = cy(c);
            line.setStrokeWidth(Math.max(2f, r * 0.05f));
            switch (c.type) {
                case T_DPAD: drawDpad(cv, c, x, y, r, a); break;
                case T_STICK: drawStick(cv, c, x, y, r, a); break;
                default: drawButton(cv, c, x, y, r, a); break;
            }
            if (editMode && c == selected) {
                line.setColor(0xFFD4AF37);
                line.setAlpha(255);
                line.setStrokeWidth(5f);
                line.setPathEffect(new DashPathEffect(new float[]{18f, 12f}, 0f));
                cv.drawCircle(x, y, r * 1.15f, line);
                line.setPathEffect(null);
            }
        }
    }

    private void drawDpad(Canvas cv, Ctl c, float x, float y, float r, int a) {
        float t = r * 0.66f;
        fill.setColor(0xFF2A2A31); fill.setAlpha(a);
        cv.drawRoundRect(x - r, y - t / 2, x + r, y + t / 2, t / 3, t / 3, fill);
        cv.drawRoundRect(x - t / 2, y - r, x + t / 2, y + r, t / 3, t / 3, fill);
        line.setColor(0xFFD4AF37); line.setAlpha(a);
        cv.drawRoundRect(x - r, y - t / 2, x + r, y + t / 2, t / 3, t / 3, line);
        cv.drawRoundRect(x - t / 2, y - r, x + t / 2, y + r, t / 3, t / 3, line);
        arrow(cv, x, y, 0, -1, r, (c.dir & UP) != 0, a);
        arrow(cv, x, y, 0, 1, r, (c.dir & DOWN) != 0, a);
        arrow(cv, x, y, -1, 0, r, (c.dir & LEFT) != 0, a);
        arrow(cv, x, y, 1, 0, r, (c.dir & RIGHT) != 0, a);
    }

    private void arrow(Canvas cv, float x, float y, float dx, float dy, float r, boolean on, int a) {
        float hw = r * 0.16f;
        float tx = x + dx * r * 0.82f, ty = y + dy * r * 0.82f;
        float bx = x + dx * r * 0.45f, by = y + dy * r * 0.45f;
        path.reset();
        path.moveTo(tx, ty);
        path.lineTo(bx - dy * hw, by + dx * hw);
        path.lineTo(bx + dy * hw, by - dx * hw);
        path.close();
        fill.setColor(on ? 0xFFE0142F : 0xFFFFFFFF);
        fill.setAlpha(on ? 255 : a);
        cv.drawPath(path, fill);
    }

    private void drawStick(Canvas cv, Ctl c, float x, float y, float r, int a) {
        fill.setColor(0xFF1F1F25); fill.setAlpha(a);
        cv.drawCircle(x, y, r, fill);
        line.setColor(0xFFD4AF37); line.setAlpha(a);
        cv.drawCircle(x, y, r, line);
        fill.setColor(c.pointerId != -1 ? 0xFFE0142F : 0xFF8E0B20);
        fill.setAlpha(Math.min(255, a + 40));
        cv.drawCircle(x + c.ax * r * 0.5f, y + c.ay * r * 0.5f, r * 0.45f, fill);
        txt.setTextSize(r * 0.28f);
        txt.setAlpha(a);
        cv.drawText(c.id.equals("LSTICK") ? "L" : "R", x + c.ax * r * 0.5f, y + c.ay * r * 0.5f + r * 0.1f, txt);
        txt.setAlpha(255);
    }

    private void drawButton(Canvas cv, Ctl c, float x, float y, float r, int a) {
        fill.setColor(c.pressed ? c.color : 0xFF1F1F25);
        fill.setAlpha(c.pressed ? 220 : a);
        cv.drawCircle(x, y, r, fill);
        line.setColor(c.sym == SYM_NONE ? 0xFFD4AF37 : c.color);
        line.setAlpha(Math.max(a, 120));
        cv.drawCircle(x, y, r, line);

        if (c.sym == SYM_NONE) {
            txt.setTextSize(r * (c.label.length() > 3 ? 0.36f : 0.6f));
            txt.setAlpha(Math.max(a, 160));
            cv.drawText(c.label, x, y + txt.getTextSize() * 0.35f, txt);
            txt.setAlpha(255);
            return;
        }
        line.setColor(c.pressed ? 0xFFFFFFFF : c.color);
        line.setAlpha(255);
        line.setStrokeWidth(r * 0.14f);
        float s = r * 0.45f;
        switch (c.sym) {
            case SYM_TRI:
                path.reset();
                path.moveTo(x, y - s);
                path.lineTo(x - s * 0.9f, y + s * 0.6f);
                path.lineTo(x + s * 0.9f, y + s * 0.6f);
                path.close();
                cv.drawPath(path, line);
                break;
            case SYM_CIR: cv.drawCircle(x, y, s * 0.95f, line); break;
            case SYM_CRO:
                cv.drawLine(x - s, y - s, x + s, y + s, line);
                cv.drawLine(x - s, y + s, x + s, y - s, line);
                break;
            default: cv.drawRect(x - s * 0.9f, y - s * 0.9f, x + s * 0.9f, y + s * 0.9f, line); break;
        }
    }

    // ---------------- Sentuhan
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        return editMode ? touchEdit(e) : touchPlay(e);
    }

    private boolean touchEdit(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                selected = hit(x, y);
                if (selected != null) { grabX = x - cx(selected); grabY = y - cy(selected); }
                notifySelection();
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (selected != null && getWidth() > 0 && getHeight() > 0) {
                    selected.x = Math.max(0.03f, Math.min(0.97f, (x - grabX) / getWidth()));
                    selected.y = Math.max(0.05f, Math.min(0.95f, (y - grabY) / getHeight()));
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (selected != null) persist(selected);
                return true;
            default:
                return true;
        }
    }

    private boolean touchPlay(MotionEvent e) {
        int idx = e.getActionIndex();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                Ctl c = hit(e.getX(idx), e.getY(idx));
                if (c != null && c.pointerId == -1) {
                    c.pointerId = e.getPointerId(idx);
                    apply(c, e.getX(idx), e.getY(idx));
                }
                break;
            }
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < e.getPointerCount(); i++) {
                    Ctl c = byPointer(e.getPointerId(i));
                    if (c != null) apply(c, e.getX(i), e.getY(i));
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                Ctl c = byPointer(e.getPointerId(idx));
                if (c != null) release(c);
                break;
            }
            case MotionEvent.ACTION_CANCEL:
                releaseAll();
                break;
            default: break;
        }
        invalidate();
        return true;
    }

    private Ctl byPointer(int pid) {
        for (Ctl c : ctls) if (c.pointerId == pid) return c;
        return null;
    }

    private void apply(Ctl c, float px, float py) {
        float r = radius(c);
        float nx = (px - cx(c)) / r, ny = (py - cy(c)) / r;
        switch (c.type) {
            case T_BTN:
                if (!c.pressed) { c.pressed = true; fireButton(c.id, true); }
                break;
            case T_STICK: {
                float len = (float) Math.hypot(nx, ny);
                if (len > 1f) { nx /= len; ny /= len; }
                c.ax = nx; c.ay = ny;
                if (listener != null) listener.onStick(c.id.equals("LSTICK"), nx, ny);
                break;
            }
            default: {
                int d = 0;
                if (Math.hypot(nx, ny) > 0.2) {
                    if (ny < -0.38f) d |= UP;
                    if (ny > 0.38f) d |= DOWN;
                    if (nx < -0.38f) d |= LEFT;
                    if (nx > 0.38f) d |= RIGHT;
                }
                setDir(c, d);
            }
        }
    }

    private void setDir(Ctl c, int d) {
        int changed = c.dir ^ d;
        c.dir = d;
        if ((changed & UP) != 0) fireButton("UP", (d & UP) != 0);
        if ((changed & DOWN) != 0) fireButton("DOWN", (d & DOWN) != 0);
        if ((changed & LEFT) != 0) fireButton("LEFT", (d & LEFT) != 0);
        if ((changed & RIGHT) != 0) fireButton("RIGHT", (d & RIGHT) != 0);
    }

    private void release(Ctl c) {
        c.pointerId = -1;
        if (c.type == T_BTN) {
            if (c.pressed) { c.pressed = false; fireButton(c.id, false); }
        } else if (c.type == T_STICK) {
            c.ax = 0; c.ay = 0;
            if (listener != null) listener.onStick(c.id.equals("LSTICK"), 0f, 0f);
        } else {
            setDir(c, 0);
        }
    }

    private void releaseAll() { for (Ctl c : ctls) release(c); invalidate(); }

    private void fireButton(String n, boolean down) { if (listener != null) listener.onButton(n, down); }
}
