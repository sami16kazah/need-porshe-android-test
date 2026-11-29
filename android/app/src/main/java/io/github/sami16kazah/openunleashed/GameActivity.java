package io.github.sami16kazah.openunleashed;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.ViewGroup;

import org.libsdl.app.SDLActivity;

/**
 * Runs the Open-Unleashed engine (libmain.so) through SDL2. Menus are driven by touch (SDL turns taps
 * into mouse clicks); while a race runs, {@link DrivePad} lays touch controls over the picture.
 */
public class GameActivity extends SDLActivity {
    private DrivePad pad;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean nativeReady;

    /** True while a race runs and is not paused (set by the engine every frame). */
    private static native boolean nativeRacing();

    @Override
    protected String[] getLibraries() {
        return new String[] { "SDL2", "main" };
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (mBrokenLibraries || mLayout == null) return;
        nativeReady = true;
        pad = new DrivePad(this);
        mLayout.addView(pad, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ui.post(poll);
    }

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            boolean racing = false;
            try {
                racing = nativeRacing();
            } catch (UnsatisfiedLinkError e) {
                // engine built without the hook: keep the pad up
                racing = true;
            }
            pad.setRacing(racing);
            ui.postDelayed(this, 200);
        }
    };

    @Override
    protected void onDestroy() {
        ui.removeCallbacks(poll);
        super.onDestroy();
    }

    /** Back: the pause menu in a race (P), Escape in the menus. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (nativeReady && event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            int key = pad != null && pad.isRacing() ? KeyEvent.KEYCODE_P : KeyEvent.KEYCODE_ESCAPE;
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                onNativeKeyDown(key);
            } else if (event.getAction() == KeyEvent.ACTION_UP) {
                onNativeKeyUp(key);
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    static void keyDown(int code) { onNativeKeyDown(code); }
    static void keyUp(int code) { onNativeKeyUp(code); }
}
