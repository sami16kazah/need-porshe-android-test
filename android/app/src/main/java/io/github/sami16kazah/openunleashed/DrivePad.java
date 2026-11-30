package io.github.sami16kazah.openunleashed;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.SparseIntArray;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

/**
 * Touch driving controls, drawn over the race. The engine says which set it wants (the phase):
 * {@link #DRIVING} the driving controls, {@link #CONTINUE} one CONTINUE button (Space: the finished
 * race's pages, its replay, leaving the race), nothing otherwise. Each control sends the engine's default keyboard key
 * (nfs-input's bindings): a finger may slide from one control to the next (left to right, brake to
 * gas) and every finger counts on its own, so steering, gas and the handbrake work together.
 * Touches outside the controls are left to the game.
 */
public class DrivePad extends View {
    private static final int HOLD = 0, TOGGLE_HIDE = 1;
    /** the engine's phases (android_entry::phase) */
    static final int NONE = 0, DRIVING = 1, CONTINUE = 2, TAPS = 3;

    private static final class Btn {
        final String label;
        final int key;       // Android key code sent to SDL, or -1
        final int kind;
        final RectF r = new RectF();
        int down;            // fingers on it
        Btn(String label, int key, int kind) { this.label = label; this.key = key; this.kind = kind; }
    }

    private final Btn left = new Btn("◀", KeyEvent.KEYCODE_DPAD_LEFT, HOLD);
    private final Btn right = new Btn("▶", KeyEvent.KEYCODE_DPAD_RIGHT, HOLD);
    private final Btn gas = new Btn("GAS", KeyEvent.KEYCODE_DPAD_UP, HOLD);
    private final Btn brake = new Btn("BRAKE", KeyEvent.KEYCODE_DPAD_DOWN, HOLD);
    private final Btn hand = new Btn("HAND", KeyEvent.KEYCODE_SPACE, HOLD);
    private final Btn gearUp = new Btn("GEAR+", KeyEvent.KEYCODE_A, HOLD);
    private final Btn gearDown = new Btn("GEAR-", KeyEvent.KEYCODE_Z, HOLD);
    private final Btn cam = new Btn("CAM", KeyEvent.KEYCODE_C, HOLD);
    private final Btn look = new Btn("LOOK", KeyEvent.KEYCODE_B, HOLD);
    private final Btn reset = new Btn("RESET", KeyEvent.KEYCODE_R, HOLD);
    private final Btn horn = new Btn("HORN", KeyEvent.KEYCODE_H, HOLD);
    private final Btn lights = new Btn("LIGHTS", KeyEvent.KEYCODE_L, HOLD);
    private final Btn pause = new Btn("PAUSE", KeyEvent.KEYCODE_P, HOLD);
    private final Btn hide = new Btn("PAD", -1, TOGGLE_HIDE);
    private final Btn cont = new Btn("CONTINUE", KeyEvent.KEYCODE_SPACE, HOLD);
    private final Btn[] all = {left, right, gas, brake, hand, gearUp, gearDown, cam, look, reset, horn, lights, pause, hide, cont};

    private final SparseIntArray owner = new SparseIntArray();   // pointer id -> button index
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private final SharedPreferences prefs;
    private int phase = NONE;
    private boolean hidden;

    public DrivePad(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        prefs = c.getSharedPreferences("pad", Context.MODE_PRIVATE);
        hidden = prefs.getBoolean("hidden", false);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(2 * dp);
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
        setVisibility(GONE);
    }

    int phase() { return phase; }

    void setPhase(int p) {
        if (p == phase) return;
        releaseAll();
        phase = p;
        setVisibility(p == DRIVING || p == CONTINUE ? VISIBLE : GONE);
        invalidate();
    }

    /** whether a control is live in the current phase */
    private boolean shown(Btn b) {
        if (phase == CONTINUE) return b == cont;
        if (phase != DRIVING || b == cont) return false;
        return !hidden || b == hide;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        float m = 18 * dp, g = 10 * dp;
        float s = Math.min(h * 0.30f, 118 * dp);       // big pads
        float sh = s * 0.55f;                          // row above them
        float bottom = h - m, top = bottom - s;
        // left thumb: steering
        left.r.set(m, top, m + s, bottom);
        right.r.set(m + s + g, top, m + 2 * s + g, bottom);
        // right thumb: brake | gas, handbrake over the brake, gears over the gas
        gas.r.set(w - m - s, top - sh - g, w - m, bottom);
        brake.r.set(w - m - 2 * s - g, top, w - m - s - g, bottom);
        hand.r.set(brake.r.left, top - g - sh, brake.r.right, top - g);
        float gy = top - sh - g - g - sh * 0.8f;
        gearUp.r.set(w - m - s, gy, w - m, gy + sh * 0.8f);
        gearDown.r.set(brake.r.left, gy, brake.r.right, gy + sh * 0.8f);
        // small buttons along the top edge
        float bw = 66 * dp, bh = 40 * dp, y = 10 * dp, x = m;
        for (Btn b : new Btn[] {cam, look, reset, horn}) {
            b.r.set(x, y, x + bw, y + bh);
            x += bw + g;
        }
        x = w - m - bw;
        for (Btn b : new Btn[] {hide, pause, lights}) {
            b.r.set(x, y, x + bw, y + bh);
            x -= bw + g;
        }
        // the finished race: one big button where the gas pedal was
        cont.r.set(w - m - 2 * s - g, bottom - s * 0.8f, w - m, bottom);
    }

    @Override
    protected void onDraw(Canvas c) {
        for (Btn b : all) {
            if (!shown(b)) continue;
            boolean on = b.down > 0;
            fill.setColor(on ? Color.argb(150, 255, 210, 80) : Color.argb(70, 20, 20, 20));
            edge.setColor(on ? Color.argb(230, 255, 230, 140) : Color.argb(150, 255, 255, 255));
            float rad = 12 * dp;
            c.drawRoundRect(b.r, rad, rad, fill);
            c.drawRoundRect(b.r, rad, rad, edge);
            String label = b == hide ? (hidden ? "PAD +" : "PAD -") : b.label;
            text.setTextSize(Math.min(b.r.height() * 0.32f, 20 * dp));
            text.setColor(Color.argb(on ? 255 : 200, 255, 255, 255));
            c.drawText(label, b.r.centerX(), b.r.centerY() - (text.ascent() + text.descent()) / 2, text);
        }
    }

    private int hit(float x, float y) {
        for (int i = 0; i < all.length; i++) {
            if (!shown(all[i])) continue;
            if (all[i].r.contains(x, y)) return i;
        }
        return -1;
    }

    private void press(int i) {
        Btn b = all[i];
        if (b.down++ == 0) {
            if (b.kind == TOGGLE_HIDE) {
                hidden = !hidden;
                prefs.edit().putBoolean("hidden", hidden).apply();
                if (hidden) releaseAllBut(i);
            } else {
                GameActivity.keyDown(b.key);
            }
        }
    }

    private void release(int i) {
        Btn b = all[i];
        if (b.down > 0 && --b.down == 0 && b.kind == HOLD) GameActivity.keyUp(b.key);
    }

    private void releaseAllBut(int keep) {
        for (int j = owner.size() - 1; j >= 0; j--) {
            int i = owner.valueAt(j);
            if (i != keep && i >= 0) {
                release(i);
                owner.removeAt(j);
            }
        }
    }

    private void releaseAll() {
        for (int j = 0; j < owner.size(); j++) if (owner.valueAt(j) >= 0) release(owner.valueAt(j));
        owner.clear();
        for (Btn b : all) b.down = 0;
        invalidate();
    }

    @Override
    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (!focus) releaseAll();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int act = e.getActionMasked();
        switch (act) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int idx = e.getActionIndex();
                int i = hit(e.getX(idx), e.getY(idx));
                // a first finger outside every control goes to the game
                if (act == MotionEvent.ACTION_DOWN && i < 0) return false;
                owner.put(e.getPointerId(idx), i);
                if (i >= 0) press(i);
                break;
            }
            case MotionEvent.ACTION_MOVE:
                for (int p = 0; p < e.getPointerCount(); p++) {
                    int id = e.getPointerId(p);
                    int was = owner.get(id, -2);
                    if (was == -2 || (was >= 0 && all[was].kind == TOGGLE_HIDE)) continue;
                    int now = hit(e.getX(p), e.getY(p));
                    if (now >= 0 && all[now].kind == TOGGLE_HIDE) now = -1;
                    // slide between controls; a finger leaving them all keeps its last one
                    if (now >= 0 && now != was) {
                        if (was >= 0) release(was);
                        press(now);
                        owner.put(id, now);
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                int idx = e.getActionIndex();
                int id = e.getPointerId(idx);
                int i = owner.get(id, -1);
                if (i >= 0) release(i);
                owner.delete(id);
                break;
            }
            case MotionEvent.ACTION_CANCEL:
                releaseAll();
                return true;
            default:
                return true;
        }
        invalidate();
        return true;
    }
}
