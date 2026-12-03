package org.n1memeline.pencommand;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;

/**
 * Drawing surface over a base image (or plain paper). Strokes live on their own
 * layer so the eraser only removes ink; crops are non-destructive ops, so
 * undo/redo covers everything.
 */
class DrawCanvas extends View {
    static final int PEN = 0, ERASER = 1, CROP = 2;

    private static class Op {
        Path path;
        int color;
        float width;
        boolean erase;
        RectF crop; // non-null: crop op (base coordinates)
    }

    private final Bitmap mBase;
    private final int mPaper;
    private final Bitmap mLayer;
    private final Canvas mLayerC;
    private final ArrayList<Op> mOps = new ArrayList<>(), mRedo = new ArrayList<>();
    private Op mCur;
    private final Matrix mM = new Matrix(), mInv = new Matrix();
    private final Paint mInk = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mDash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float mCx0, mCy0, mCx1, mCy1;
    private boolean mCropping;
    int tool = PEN;
    int color = 0xffe53935;
    float penWidth, eraserWidth;
    Runnable onChange;

    /** base == null: paper of {@code w}x{@code h} in colour {@code paper}. */
    DrawCanvas(Context c, Bitmap base, int w, int h, int paper) {
        super(c);
        mBase = base;
        mPaper = paper;
        mLayer = Bitmap.createBitmap(base != null ? base.getWidth() : w, base != null ? base.getHeight() : h,
                Bitmap.Config.ARGB_8888);
        mLayerC = new Canvas(mLayer);
        mInk.setStyle(Paint.Style.STROKE);
        mInk.setStrokeCap(Paint.Cap.ROUND);
        mInk.setStrokeJoin(Paint.Join.ROUND);
        mDash.setStyle(Paint.Style.STROKE);
        mDash.setColor(0xffffffff);
        mDash.setStrokeWidth(Ui.dp(c, 2));
        mDash.setPathEffect(new DashPathEffect(new float[]{Ui.dp(c, 8), Ui.dp(c, 5)}, 0));
        mDash.setShadowLayer(3, 0, 0, 0xff000000);
        penWidth = Ui.dp(c, 2.5f);
        eraserWidth = Ui.dp(c, 24);
    }

    private RectF crop() {
        RectF r = new RectF(0, 0, mLayer.getWidth(), mLayer.getHeight());
        for (Op o : mOps) if (o.crop != null) r = new RectF(o.crop);
        return r;
    }

    private void fit() {
        RectF src = crop();
        float s = Math.min(getWidth() / src.width(), getHeight() / src.height());
        if (mBase == null) s = Math.min(s, 1f);
        float dx = (getWidth() - src.width() * s) / 2, dy = (getHeight() - src.height() * s) / 2;
        mM.reset();
        mM.postTranslate(-src.left, -src.top);
        mM.postScale(s, s);
        mM.postTranslate(dx, dy);
        mM.invert(mInv);
    }

    private void paint(Canvas c, Op o) {
        mInk.setStrokeWidth(o.width);
        mInk.setColor(o.color);
        mInk.setXfermode(o.erase ? new PorterDuffXfermode(PorterDuff.Mode.CLEAR) : null);
        c.drawPath(o.path, mInk);
        mInk.setXfermode(null);
    }

    private void rebuild() {
        mLayer.eraseColor(0);
        for (Op o : mOps) if (o.crop == null) paint(mLayerC, o);
        invalidate();
        if (onChange != null) onChange.run();
    }

    @Override
    protected void onDraw(Canvas c) {
        fit();
        c.save();
        RectF vis = crop();
        c.concat(mM);
        c.clipRect(vis);
        if (mBase != null) c.drawBitmap(mBase, 0, 0, null);
        else c.drawColor(mPaper);
        c.drawBitmap(mLayer, 0, 0, null);
        c.restore();
        if (mCropping) {
            RectF r = new RectF(Math.min(mCx0, mCx1), Math.min(mCy0, mCy1), Math.max(mCx0, mCx1), Math.max(mCy0, mCy1));
            c.save();
            c.clipOutRect(r);
            c.drawColor(0x90000000);
            c.restore();
            c.drawRect(r, mDash);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float[] pt = {e.getX(), e.getY()};
        if (tool == CROP) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    mCx0 = mCx1 = pt[0];
                    mCy0 = mCy1 = pt[1];
                    mCropping = true;
                    break;
                case MotionEvent.ACTION_MOVE:
                    mCx1 = pt[0];
                    mCy1 = pt[1];
                    break;
                case MotionEvent.ACTION_UP:
                    mCropping = false;
                    RectF r = new RectF(Math.min(mCx0, mCx1), Math.min(mCy0, mCy1), Math.max(mCx0, mCx1), Math.max(mCy0, mCy1));
                    if (r.width() > Ui.dp(getContext(), 24) && r.height() > Ui.dp(getContext(), 24)) {
                        mInv.mapRect(r);
                        if (r.intersect(crop())) {
                            Op o = new Op();
                            o.crop = r;
                            mOps.add(o);
                            mRedo.clear();
                            rebuild();
                        }
                    }
                    break;
            }
            invalidate();
            return true;
        }
        mInv.mapPoints(pt);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mCur = new Op();
                mCur.path = new Path();
                mCur.path.moveTo(pt[0], pt[1]);
                mCur.path.lineTo(pt[0] + 0.1f, pt[1]);
                mCur.erase = tool == ERASER;
                mCur.color = color;
                mCur.width = (tool == ERASER ? eraserWidth : penWidth) / scale();
                break;
            case MotionEvent.ACTION_MOVE:
                if (mCur == null) break;
                for (int i = 0; i < e.getHistorySize(); i++) {
                    float[] h = {e.getHistoricalX(i), e.getHistoricalY(i)};
                    mInv.mapPoints(h);
                    mCur.path.lineTo(h[0], h[1]);
                }
                mCur.path.lineTo(pt[0], pt[1]);
                break;
            case MotionEvent.ACTION_UP:
                if (mCur == null) break;
                mOps.add(mCur);
                mRedo.clear();
                mCur = null;
                rebuild();
                return true;
            case MotionEvent.ACTION_CANCEL:
                mCur = null;
                rebuild();
                return true;
        }
        if (mCur != null) {
            // live preview: opaque ink / clear is idempotent, so just repaint the stroke
            paint(mLayerC, mCur);
            invalidate();
        }
        return true;
    }

    private float scale() {
        float[] v = {1, 0};
        mM.mapVectors(v);
        return (float) Math.hypot(v[0], v[1]);
    }

    boolean canUndo() { return !mOps.isEmpty(); }

    boolean canRedo() { return !mRedo.isEmpty(); }

    void undo() {
        if (mOps.isEmpty()) return;
        mRedo.add(mOps.remove(mOps.size() - 1));
        rebuild();
    }

    void redo() {
        if (mRedo.isEmpty()) return;
        mOps.add(mRedo.remove(mRedo.size() - 1));
        rebuild();
    }

    void clear() {
        mOps.removeIf(o -> o.crop == null);
        mRedo.clear();
        rebuild();
    }

    /** Flattened result (crop applied). */
    Bitmap render() {
        RectF r = crop();
        Bitmap out = Bitmap.createBitmap(Math.max(1, Math.round(r.width())), Math.max(1, Math.round(r.height())),
                Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.translate(-r.left, -r.top);
        if (mBase != null) c.drawBitmap(mBase, 0, 0, null);
        else c.drawColor(mPaper);
        c.drawBitmap(mLayer, 0, 0, null);
        return out;
    }
}
