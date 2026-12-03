package org.n1memeline.pencommand;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.PowerManager;
import android.os.Process;
import android.os.SystemClock;
import android.os.UserHandle;
import android.util.Slog;
import android.view.KeyEvent;
import android.view.WindowManager;

import com.android.internal.os.DeviceKeyHandler;
import com.android.internal.util.ScreenshotHelper;

import java.io.File;
import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;

/**
 * Runs inside system_server (lineage config_deviceKeyHandlerClasses).
 *
 * Side button (BTN_STYLUS -> KEYCODE_STYLUS_BUTTON_PRIMARY via Generic.kl; it
 * only reports while the pen hovers): click = pen menu, double click = action
 * memo, long press = system screenshot. Consumed here, before the policy hands
 * stylus keys to SystemUI.
 *
 * Pen silo switch (gpio-keys SW_PEN_INSERTED): the framework ignores this
 * switch, so a reader thread watches that evdev node: pulled out = menu,
 * put back = close.
 */
public class KeyHandler implements DeviceKeyHandler {
    private static final String TAG = "PenCommandKeys";
    private static final String PKG = "org.n1memeline.pencommand";
    static final String ACTION = PKG + ".COMMAND";

    private static final int LONG_MS = 600;
    private static final int DOUBLE_MS = 350;
    private static final int EV_SW = 0x05;
    private static final int SW_PEN_INSERTED = 0x0f;

    private final Context mContext;
    private final Handler mHandler;
    private final PowerManager mPm;
    private boolean mLongFired;
    private long mLastUp;

    private final Runnable mLong;
    private final Runnable mSingle;

    public KeyHandler(Context context) {
        mContext = context;
        HandlerThread t = new HandlerThread(TAG);
        t.start();
        mHandler = new Handler(t.getLooper());
        mPm = context.getSystemService(PowerManager.class);
        mLong = () -> {
            mLongFired = true;
            new ScreenshotHelper(mContext).takeScreenshot(WindowManager.TAKE_SCREENSHOT_FULLSCREEN,
                    WindowManager.ScreenshotSource.SCREENSHOT_KEY_OTHER, mHandler, null);
        };
        mSingle = () -> send("button");
        startSwitchReader();
    }

    @Override
    public KeyEvent handleKeyEvent(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_STYLUS_BUTTON_PRIMARY) return event;
        if (!mPm.isInteractive()) return event; // let the policy decide about waking
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount() == 0) {
                mLongFired = false;
                mHandler.postDelayed(mLong, LONG_MS);
            }
        } else if (event.getAction() == KeyEvent.ACTION_UP) {
            mHandler.removeCallbacks(mLong);
            long now = event.getEventTime();
            if (mLongFired) {
                mLastUp = 0;
            } else if (mHandler.hasCallbacks(mSingle) && now - mLastUp < DOUBLE_MS) {
                mHandler.removeCallbacks(mSingle);
                mLastUp = 0;
                send("double");
            } else {
                mLastUp = now;
                mHandler.postDelayed(mSingle, DOUBLE_MS);
            }
        }
        return null;
    }

    private void send(String cmd) {
        Intent i = new Intent(ACTION).setPackage(PKG).putExtra("cmd", cmd)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        mContext.sendBroadcastAsUser(i, UserHandle.CURRENT);
    }

    // ---- pen silo switch ----

    private static String findSwitchNode() {
        File[] nodes = new File("/sys/class/input").listFiles();
        if (nodes == null) return null;
        for (File n : nodes) {
            if (!n.getName().startsWith("event")) continue;
            try {
                // bitmap printed as space-separated longs, most significant first
                String[] w = new String(Files.readAllBytes(
                        new File(n, "device/capabilities/sw").toPath())).trim().split("\\s+");
                long low = Long.parseUnsignedLong(w[w.length - 1], 16);
                if ((low & (1L << SW_PEN_INSERTED)) != 0) return "/dev/input/" + n.getName();
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private void startSwitchReader() {
        Thread t = new Thread(() -> {
            String node = findSwitchNode();
            if (node == null) {
                Slog.w(TAG, "no SW_PEN_INSERTED input device");
                return;
            }
            // struct input_event: timeval (2 x long) + u16 type + u16 code + s32 value
            int size = Process.is64Bit() ? 24 : 16;
            byte[] buf = new byte[size * 16];
            ByteBuffer bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);
            while (true) {
                try (FileInputStream in = new FileInputStream(node)) {
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        for (int off = 0; off + size <= n; off += size) {
                            int type = bb.getShort(off + size - 8) & 0xffff;
                            int code = bb.getShort(off + size - 6) & 0xffff;
                            int value = bb.getInt(off + size - 4);
                            if (type == EV_SW && code == SW_PEN_INSERTED && mPm.isInteractive())
                                send(value != 0 ? "in" : "out");
                        }
                    }
                } catch (Exception e) {
                    Slog.w(TAG, "switch reader: " + e);
                }
                SystemClock.sleep(5000);
            }
        }, TAG + "-switch");
        t.setDaemon(true);
        t.start();
    }
}
