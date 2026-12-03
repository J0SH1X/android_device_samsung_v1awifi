package org.n1memeline.pencommand;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

/**
 * Full-screen selection over a frozen screenshot.
 * RECT = smart select, LASSO = image clip, WINDOW = draw a pen window (no screenshot).
 */
class SelectView extends View {
    static final int RECT = 0, LASSO = 1, WINDOW = 2;

    private final Ctl mSvc;
    private final Bitmap mShot;
    private final int mMode;
    private final Paint mP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mDash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPath = new Path();
    private float mX0, mY0, mX1, mY1;
    private boolean mActive;
    private final int[] mLoc = new int[2];

    SelectView(Ctl svc, Bitmap shot, int mode) {
        super(svc);
        mSvc = svc;
        mShot = shot;
        mMode = mode;
        mDash.setStyle(Paint.Style.STROKE);
        mDash.setStrokeWidth(Ui.dp(svc, 2.5f));
        mDash.setColor(mode == WINDOW ? Ui.ACCENT : 0xffffffff);
        if (mode != WINDOW) mDash.setPathEffect(new DashPathEffect(new float[]{Ui.dp(svc, 8), Ui.dp(svc, 5)}, 0));
        mDash.setShadowLayer(3, 0, 0, 0xff000000);
        mP.setTextSize(Ui.dp(svc, 20));
    }

    private RectF rect() {
        return new RectF(Math.min(mX0, mX1), Math.min(mY0, mY1), Math.max(mX0, mX1), Math.max(mY0, mY1));
    }

    @Override
    protected void onDraw(Canvas c) {
        getLocationOnScreen(mLoc);
        if (mShot != null) c.drawBitmap(mShot, -mLoc[0], -mLoc[1], null);
        c.drawColor(mMode == WINDOW ? 0x40000000 : 0x99000000);
        if (mActive) {
            Path sel = new Path();
            if (mMode == LASSO) sel.set(mPath);
            else sel.addRect(rect(), Path.Direction.CW);
            if (mShot != null) {
                c.save();
                c.clipPath(sel);
                c.drawBitmap(mShot, -mLoc[0], -mLoc[1], null);
                c.restore();
            }
            c.drawPath(sel, mDash);
        }
        String hint = mMode == RECT
                ? getContext().getString(R.string.hint_rect)
                : mMode == LASSO
                ? getContext().getString(R.string.hint_lasso)
                : getContext().getString(R.string.hint_window);
        float tw = mP.measureText(hint);
        float x = (getWidth() - tw) / 2, y = Ui.dp(getContext(), 64);
        mP.setStyle(Paint.Style.FILL);
        mP.setColor(0xd0000000);
        float pd = Ui.dp(getContext(), 14);
        c.drawRoundRect(x - pd, y - mP.getTextSize() - pd / 2, x + tw + pd, y + pd, pd, pd, mP);
        mP.setColor(0xffffffff);
        c.drawText(hint, x, y, mP);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mX0 = mX1 = x;
                mY0 = mY1 = y;
                mPath.reset();
                mPath.moveTo(x, y);
                mActive = true;
                break;
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < e.getHistorySize(); i++)
                    mPath.lineTo(e.getHistoricalX(i), e.getHistoricalY(i));
                mPath.lineTo(x, y);
                mX1 = x;
                mY1 = y;
                break;
            case MotionEvent.ACTION_UP:
                mPath.close();
                finish();
                return true;
            case MotionEvent.ACTION_CANCEL:
                mSvc.closeTool();
                return true;
        }
        invalidate();
        return true;
    }

    private void finish() {
        int min = Ui.dp(getContext(), 24);
        RectF b = new RectF();
        if (mMode == LASSO) mPath.computeBounds(b, true);
        else b = rect();
        if (b.width() < min || b.height() < min) {
            mSvc.closeTool();
            return;
        }
        int ox = mLoc[0], oy = mLoc[1];
        if (mMode == WINDOW) {
            Rect r = new Rect();
            b.offset(ox, oy);
            b.round(r);
            mSvc.showTool(new AppPickerView(mSvc, r));
            return;
        }
        // crop out of the screenshot (screen coordinates)
        Rect r = new Rect();
        b.round(r);
        r.offset(ox, oy);
        if (!r.intersect(0, 0, mShot.getWidth(), mShot.getHeight())) {
            mSvc.closeTool();
            return;
        }
        Bitmap out;
        if (mMode == RECT) {
            out = Bitmap.createBitmap(mShot, r.left, r.top, r.width(), r.height());
        } else {
            out = Bitmap.createBitmap(r.width(), r.height(), Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(out);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new BitmapShader(mShot, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            c.translate(-r.left, -r.top);
            Path sp = new Path(mPath);
            sp.offset(ox, oy);
            c.drawPath(sp, p);
        }
        mSvc.showTool(new ResultView(mSvc, out, mMode == RECT ? "SmartSelect" : "ImageClip"));
    }
}
