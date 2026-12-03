package org.n1memeline.pencommand;

import android.annotation.SuppressLint;
import android.graphics.drawable.GradientDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;

/** Floating action memo: a small sticky note to scribble on; drag it by its bar. */
@SuppressLint("ViewConstructor")
class MemoView extends LinearLayout {
    private static final int PAPER = 0xfffff3a8;
    private final DrawCanvas mCanvas;
    private final Ui.IconButton mPen, mEraser, mSwatch, mUndo;
    private final int mW, mH;
    private int mColor = 0;
    private WindowManager mWm;
    private WindowManager.LayoutParams mLp;
    private float mDx, mDy;

    @SuppressLint("ClickableViewAccessibility")
    MemoView(Ctl svc) {
        super(svc);
        setOrientation(VERTICAL);
        mW = Ui.dp(svc, 380);
        mH = Ui.dp(svc, 440);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xffe8d77a);
        bg.setCornerRadius(Ui.dp(svc, 12));
        setBackground(bg);
        setElevation(Ui.dp(svc, 12));
        int pd = Ui.dp(svc, 4);
        setPadding(pd, pd, pd, pd);

        mCanvas = new DrawCanvas(svc, null, mW - 2 * pd, mH, PAPER);
        mCanvas.color = Ui.COLORS[mColor];
        mPen = btn(svc, Ui.I_PEN, () -> tool(DrawCanvas.PEN));
        mSwatch = btn(svc, Ui.I_PEN, () -> {
            mColor = (mColor + 1) % (Ui.COLORS.length - 1); // no white on paper
            mCanvas.color = Ui.COLORS[mColor];
            tool(DrawCanvas.PEN);
        });
        mEraser = btn(svc, Ui.I_ERASER, () -> tool(DrawCanvas.ERASER));
        mUndo = btn(svc, Ui.I_UNDO, mCanvas::undo);
        LinearLayout bar = new LinearLayout(svc);
        bar.addView(mPen);
        bar.addView(mSwatch);
        bar.addView(mEraser);
        bar.addView(mUndo);
        bar.addView(btn(svc, Ui.I_CLEAR, mCanvas::clear));
        View grip = Ui.spacer(svc);
        grip.setLayoutParams(new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
        grip.setOnTouchListener((v, e) -> drag(e));
        bar.setOnTouchListener((v, e) -> drag(e));
        bar.addView(grip);
        bar.addView(btn(svc, Ui.I_SAVE, () -> svc.saveToast(mCanvas.render(), "Memo")));
        bar.addView(btn(svc, Ui.I_SHARE, () -> svc.share(mCanvas.render(), "Memo")));
        bar.addView(btn(svc, Ui.I_CLOSE, () -> svc.closeMemo(this)));
        addView(bar, new LayoutParams(mW - 2 * pd, LayoutParams.WRAP_CONTENT));
        addView(mCanvas, new LayoutParams(mW - 2 * pd, mH));
        mCanvas.onChange = this::refresh;
        tool(DrawCanvas.PEN);
    }

    private static Ui.IconButton btn(Ctl svc, int id, Runnable r) {
        Ui.IconButton b = new Ui.IconButton(svc, id, r);
        b.tint = 0xff3a3320;
        int s = Ui.dp(svc, 44);
        b.setLayoutParams(new LayoutParams(s, s));
        return b;
    }

    int cardWidth() { return mW; }

    int cardHeight() { return mH + Ui.dp(getContext(), 52); }

    void attach(WindowManager wm, WindowManager.LayoutParams lp) {
        mWm = wm;
        mLp = lp;
    }

    private boolean drag(MotionEvent e) {
        if (mWm == null) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mDx = e.getRawX() - mLp.x;
                mDy = e.getRawY() - mLp.y;
                return true;
            case MotionEvent.ACTION_MOVE:
                mLp.x = Math.round(e.getRawX() - mDx);
                mLp.y = Math.round(e.getRawY() - mDy);
                mWm.updateViewLayout(this, mLp);
                return true;
        }
        return true;
    }

    private void tool(int t) {
        mCanvas.tool = t;
        refresh();
    }

    private void refresh() {
        mPen.selected = mCanvas.tool == DrawCanvas.PEN;
        mEraser.selected = mCanvas.tool == DrawCanvas.ERASER;
        mSwatch.swatch = Ui.COLORS[mColor];
        mUndo.setAlpha(mCanvas.canUndo() ? 1f : 0.35f);
        mPen.invalidate();
        mEraser.invalidate();
        mSwatch.invalidate();
    }
}
