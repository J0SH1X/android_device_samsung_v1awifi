package org.n1memeline.pencommand;

import android.graphics.Bitmap;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/** Screen write: annotate a screenshot (pen, eraser, crop, undo/redo), then save/share. */
class EditorView extends LinearLayout {
    private final DrawCanvas mCanvas;
    private final Ui.IconButton mPen, mEraser, mCrop, mUndo, mRedo, mSwatch;
    private int mColor = 1;

    EditorView(Ctl svc, Bitmap shot) {
        super(svc);
        setOrientation(VERTICAL);
        setBackgroundColor(0xff101214);
        mCanvas = new DrawCanvas(svc, shot, 0, 0, 0);
        mCanvas.color = Ui.COLORS[mColor];
        mPen = new Ui.IconButton(svc, Ui.I_PEN, () -> tool(DrawCanvas.PEN));
        mSwatch = new Ui.IconButton(svc, Ui.I_PEN, () -> {
            mColor = (mColor + 1) % Ui.COLORS.length;
            mCanvas.color = Ui.COLORS[mColor];
            tool(DrawCanvas.PEN);
        });
        mEraser = new Ui.IconButton(svc, Ui.I_ERASER, () -> tool(DrawCanvas.ERASER));
        mCrop = new Ui.IconButton(svc, Ui.I_CROP, () -> tool(mCanvas.tool == DrawCanvas.CROP ? DrawCanvas.PEN : DrawCanvas.CROP));
        mUndo = new Ui.IconButton(svc, Ui.I_UNDO, mCanvas::undo);
        mRedo = new Ui.IconButton(svc, Ui.I_REDO, mCanvas::redo);
        LinearLayout bar = Ui.bar(svc, Ui.BAR);
        for (android.view.View v : new android.view.View[]{mPen, mSwatch, mEraser, mCrop, mUndo, mRedo}) bar.addView(v);
        bar.addView(Ui.spacer(svc));
        bar.addView(new Ui.IconButton(svc, Ui.I_SAVE, () -> { svc.saveToast(mCanvas.render(), "ScreenWrite"); svc.closeTool(); }));
        bar.addView(new Ui.IconButton(svc, Ui.I_SHARE, () -> svc.share(mCanvas.render(), "ScreenWrite")));
        bar.addView(new Ui.IconButton(svc, Ui.I_CLOSE, svc::closeTool));
        int m = Ui.dp(svc, 8);
        LayoutParams blp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        blp.setMargins(m, m + Ui.dp(svc, 24), m, m);
        addView(bar, blp);
        addView(mCanvas, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        mCanvas.onChange = this::refresh;
        tool(DrawCanvas.PEN);
    }

    private void tool(int t) {
        mCanvas.tool = t;
        refresh();
    }

    private void refresh() {
        mPen.selected = mCanvas.tool == DrawCanvas.PEN;
        mEraser.selected = mCanvas.tool == DrawCanvas.ERASER;
        mCrop.selected = mCanvas.tool == DrawCanvas.CROP;
        mSwatch.swatch = Ui.COLORS[mColor];
        mUndo.setAlpha(mCanvas.canUndo() ? 1f : 0.35f);
        mRedo.setAlpha(mCanvas.canRedo() ? 1f : 0.35f);
        for (Ui.IconButton b : new Ui.IconButton[]{mPen, mEraser, mCrop, mSwatch}) b.invalidate();
    }
}
