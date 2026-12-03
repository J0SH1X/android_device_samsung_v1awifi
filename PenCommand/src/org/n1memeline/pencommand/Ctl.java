package org.n1memeline.pencommand;

import android.app.ActivityOptions;
import android.app.WindowConfiguration;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.WindowManagerGlobal;
import android.widget.Toast;
import android.window.ScreenCaptureInternal;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Pen Command controller, living in the persistent app process. It is a
 * Context for a TYPE_SCREENSHOT window context, so every overlay view built
 * with it can be added through {@link #mWm}.
 */
public class Ctl extends ContextWrapper {
    private static final String TAG = "PenCommand";
    private static Ctl sInstance;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final WindowManager mWm;
    private MenuView mMenu;
    private View mTool; // full-screen tool overlay (select / editor / picker / result)
    private final ArrayList<View> mMemos = new ArrayList<>();
    private boolean mCapturing;

    static Ctl get(Context c) {
        if (sInstance == null) sInstance = new Ctl(c.getApplicationContext());
        return sInstance;
    }

    private Ctl(Context app) {
        super(app.createWindowContext(
                app.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY),
                WindowManager.LayoutParams.TYPE_SCREENSHOT, null));
        mWm = getSystemService(WindowManager.class);
    }

    void command(String cmd) {
        switch (cmd) {
            case "button":
                if (mMenu != null) closeMenu();
                else if (mTool != null) closeTool(); // tools have no Back key
                else if (!mCapturing) openMenu();
                break;
            case "out":
                if (mMenu == null && mTool == null && !mCapturing) openMenu();
                break;
            case "in":
                closeMenu();
                break;
            case "double":
                closeMenu();
                newMemo();
                break;
        }
    }

    // ---- overlay plumbing ----

    private WindowManager.LayoutParams params(int w, int h, int flags) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(w, h,
                WindowManager.LayoutParams.TYPE_SCREENSHOT,
                flags | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        lp.setFitInsetsTypes(0);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.setTitle(TAG);
        return lp;
    }

    private WindowManager.LayoutParams fullParams() {
        return params(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
    }

    private void remove(View v) {
        try {
            mWm.removeViewImmediate(v);
        } catch (Exception ignored) {
        }
    }

    void openMenu() {
        mMenu = new MenuView(this);
        mWm.addView(mMenu, fullParams());
    }

    void closeMenu() {
        if (mMenu == null) return;
        remove(mMenu);
        mMenu = null;
    }

    void showTool(View v) {
        closeTool();
        mTool = v;
        mWm.addView(v, fullParams());
    }

    void closeTool() {
        if (mTool == null) return;
        remove(mTool);
        mTool = null;
    }

    // ---- menu actions ----

    void menuAction(int which) {
        closeMenu();
        switch (which) {
            case MenuView.MEMO:
                newMemo();
                break;
            case MenuView.SELECT:
                capture(b -> showTool(new SelectView(this, b, SelectView.RECT)));
                break;
            case MenuView.CLIP:
                capture(b -> showTool(new SelectView(this, b, SelectView.LASSO)));
                break;
            case MenuView.WRITE:
                capture(b -> showTool(new EditorView(this, b)));
                break;
            case MenuView.WINDOW:
                showTool(new SelectView(this, null, SelectView.WINDOW));
                break;
        }
    }

    void newMemo() {
        MemoView m = new MemoView(this);
        WindowManager.LayoutParams lp = params(WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
        Rect b = mWm.getCurrentWindowMetrics().getBounds();
        int off = mMemos.size() * Ui.dp(this, 32);
        lp.x = (b.width() - m.cardWidth()) / 2 + off;
        lp.y = (b.height() - m.cardHeight()) / 3 + off;
        m.attach(mWm, lp);
        mMemos.add(m);
        mWm.addView(m, lp);
    }

    void closeMemo(View m) {
        remove(m);
        mMemos.remove(m);
    }

    // ---- screen capture (same path as SystemUI's ImageCaptureImpl) ----

    private void capture(Consumer<Bitmap> cb) {
        mCapturing = true;
        // menu was removed synchronously; let SurfaceFlinger drop it from the next frame
        mHandler.postDelayed(() -> new Thread(() -> {
            Bitmap b = null;
            try {
                ScreenCaptureInternal.SynchronousScreenCaptureListener l =
                        ScreenCaptureInternal.createSyncCaptureListener();
                WindowManagerGlobal.getWindowManagerService().captureDisplay(Display.DEFAULT_DISPLAY, null, l);
                ScreenCaptureInternal.ScreenshotHardwareBuffer hb = l.getBuffer();
                if (hb != null) {
                    Bitmap hw = hb.asBitmap();
                    b = hw.copy(Bitmap.Config.ARGB_8888, true);
                    hb.getHardwareBuffer().close();
                }
            } catch (Exception e) {
                Log.e(TAG, "captureDisplay", e);
            }
            Bitmap res = b;
            mHandler.post(() -> {
                mCapturing = false;
                if (res == null) toast(getString(R.string.shot_failed));
                else cb.accept(res);
            });
        }, TAG + "-capture").start(), 50);
    }

    // ---- results: save / share / copy / launch ----

    void toast(String s) {
        Toast.makeText(getApplicationContext(), s, Toast.LENGTH_SHORT).show();
    }

    Uri save(Bitmap b, String prefix) {
        String name = prefix + "_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png";
        ContentValues v = new ContentValues();
        v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
        v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PenCommand");
        v.put(MediaStore.Images.Media.IS_PENDING, 1);
        ContentResolver cr = getContentResolver();
        Uri uri = cr.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
        if (uri == null) {
            toast(getString(R.string.save_failed));
            return null;
        }
        try (OutputStream os = cr.openOutputStream(uri)) {
            b.compress(Bitmap.CompressFormat.PNG, 100, os);
        } catch (Exception e) {
            cr.delete(uri, null, null);
            toast(getString(R.string.save_failed));
            return null;
        }
        v.clear();
        v.put(MediaStore.Images.Media.IS_PENDING, 0);
        cr.update(uri, v, null, null);
        return uri;
    }

    void saveToast(Bitmap b, String prefix) {
        if (save(b, prefix) != null) toast(getString(R.string.saved));
    }

    void share(Bitmap b, String prefix) {
        Uri uri = save(b, prefix);
        if (uri == null) return;
        Intent send = new Intent(Intent.ACTION_SEND).setType("image/png")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri(null, uri));
        Intent ch = Intent.createChooser(send, getString(R.string.share))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        closeTool();
        startActivity(ch);
    }

    void copy(Bitmap b, String prefix) {
        Uri uri = save(b, prefix);
        if (uri == null) return;
        getSystemService(ClipboardManager.class).setPrimaryClip(
                ClipData.newUri(getContentResolver(), getString(R.string.app_name), uri));
        toast(getString(R.string.copied));
    }

    void launchInWindow(Intent launch, Rect bounds) {
        closeTool();
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        ActivityOptions o = ActivityOptions.makeBasic().setLaunchBounds(bounds);
        o.setLaunchWindowingMode(WindowConfiguration.WINDOWING_MODE_FREEFORM);
        try {
            startActivity(launch, o.toBundle());
        } catch (Exception e) {
            Log.e(TAG, "launchInWindow", e);
            toast(e.getMessage());
        }
    }
}
