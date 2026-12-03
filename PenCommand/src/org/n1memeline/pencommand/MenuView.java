package org.n1memeline.pencommand;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Radial pen command menu: five tools on an arc around a hub. */
class MenuView extends View {
    static final int MEMO = 0, SELECT = 1, CLIP = 2, WRITE = 3, WINDOW = 4;
    private static final int[] ICONS = {Ui.I_MEMO, Ui.I_SELECT, Ui.I_CLIP, Ui.I_WRITE, Ui.I_WINDOW};
    private static final int[] LABELS = {R.string.action_memo, R.string.smart_select,
            R.string.image_clip, R.string.screen_write, R.string.pen_window};

    private final Ctl mSvc;
    private final Paint mP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] mX = new float[5], mY = new float[5];
    private float mCx, mCy, mR, mBtn, mHub;
    private int mHot = -1;
    private float mAnim = 0f;

    MenuView(Ctl svc) {
        super(svc);
        mSvc = svc;
        mP.setTextSize(Ui.dp(svc, 17));
        post(new Runnable() {
            @Override
            public void run() {
                mAnim = Math.min(1f, mAnim + 0.2f);
                invalidate();
                if (mAnim < 1f) postOnAnimation(this);
            }
        });
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        mCx = w / 2f;
        mCy = h * 0.58f;
        mR = Ui.dp(getContext(), 128);
        mBtn = Ui.dp(getContext(), 34);
        mHub = Ui.dp(getContext(), 52);
        for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(180 + 45 * i); // left .. up .. right
            mX[i] = mCx + (float) Math.cos(a) * mR;
            mY[i] = mCy + (float) Math.sin(a) * mR;
        }
    }

    private int hit(float x, float y) {
        for (int i = 0; i < 5; i++)
            if (Math.hypot(x - mX[i], y - mY[i]) < mBtn * 1.35f) return i;
        return -1;
    }

    @Override
    public boolean onHoverEvent(MotionEvent e) {
        int h = e.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT ? -1 : hit(e.getX(), e.getY());
        if (h != mHot) {
            mHot = h;
            invalidate();
        }
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            mHot = hit(e.getX(), e.getY());
            invalidate();
        } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            int h = hit(e.getX(), e.getY());
            if (h >= 0) mSvc.menuAction(h);
            else mSvc.closeMenu();
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        float k = 1 - (1 - mAnim) * (1 - mAnim); // ease out
        c.save();
        c.scale(0.7f + 0.3f * k, 0.7f + 0.3f * k, mCx, mCy);
        mP.setAlpha(255);
        // backdrop: half-ring band
        float outer = mR + mBtn * 1.45f;
        mP.setStyle(Paint.Style.FILL);
        mP.setColor(0xe8181c20);
        c.drawArc(new RectF(mCx - outer, mCy - outer, mCx + outer, mCy + outer), 160, 220, true, mP);
        // hub
        mP.setColor(0xff0e1012);
        c.drawCircle(mCx, mCy, mHub, mP);
        mP.setStyle(Paint.Style.STROKE);
        mP.setStrokeWidth(Ui.dp(getContext(), 2));
        mP.setColor(Ui.ACCENT);
        c.drawCircle(mCx, mCy, mHub, mP);
        Ui.icon(c, Ui.I_PEN, mCx - mHub * 0.45f, mCy - mHub * 0.45f, mHub * 0.9f, Ui.ACCENT);
        for (int i = 0; i < 5; i++) {
            boolean hot = i == mHot;
            mP.setStyle(Paint.Style.FILL);
            mP.setColor(hot ? Ui.ACCENT : 0xff2a3036);
            c.drawCircle(mX[i], mY[i], mBtn, mP);
            mP.setStyle(Paint.Style.STROKE);
            mP.setColor(hot ? 0xffffffff : Ui.ACCENT);
            c.drawCircle(mX[i], mY[i], mBtn, mP);
            float s = mBtn * 1.15f;
            Ui.icon(c, ICONS[i], mX[i] - s / 2, mY[i] - s / 2, s, hot ? 0xff0e1012 : 0xffffffff);
            // label just outside the band, along the ray
            String l = getContext().getString(LABELS[i]);
            double a = Math.toRadians(180 + 45 * i);
            float lx = mCx + (float) Math.cos(a) * (outer + Ui.dp(getContext(), 14));
            float ly = mCy + (float) Math.sin(a) * (outer + Ui.dp(getContext(), 14));
            mP.setStyle(Paint.Style.FILL);
            float tw = mP.measureText(l);
            float tx = Math.cos(a) < -0.3 ? lx - tw : Math.cos(a) > 0.3 ? lx : lx - tw / 2;
            float ty = ly + mP.getTextSize() / 3;
            mP.setColor(0xc0000000);
            c.drawRoundRect(tx - 10, ty - mP.getTextSize(), tx + tw + 10, ty + mP.getTextSize() * 0.4f, 10, 10, mP);
            mP.setColor(hot ? Ui.ACCENT : 0xffffffff);
            c.drawText(l, tx, ty, mP);
        }
        c.restore();
    }
}
