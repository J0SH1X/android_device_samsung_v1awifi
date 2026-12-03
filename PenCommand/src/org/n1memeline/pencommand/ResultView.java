package org.n1memeline.pencommand;

import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

/** Preview of a clipped/selected area with save, share, copy, edit. */
class ResultView extends FrameLayout {
    private final Ctl mSvc;

    ResultView(Ctl svc, Bitmap b, String prefix) {
        super(svc);
        mSvc = svc;
        setBackgroundColor(0xa0000000);
        LinearLayout card = new LinearLayout(svc);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int pd = Ui.dp(svc, 16);
        card.setPadding(pd, pd, pd, pd);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xf0202428);
        bg.setCornerRadius(Ui.dp(svc, 20));
        card.setBackground(bg);

        ImageView iv = new ImageView(svc);
        iv.setImageBitmap(b);
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        // transparent clips show on a checker-ish mid grey
        iv.setBackgroundColor(0xff3a3f45);
        int maxW = svc.getResources().getDisplayMetrics().widthPixels * 2 / 3;
        int maxH = svc.getResources().getDisplayMetrics().heightPixels * 2 / 3;
        iv.setMaxWidth(maxW);
        iv.setMaxHeight(maxH);
        card.addView(iv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout bar = new LinearLayout(svc);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(0, pd / 2, 0, 0);
        bar.addView(new Ui.IconButton(svc, Ui.I_SAVE, () -> { svc.saveToast(b, prefix); svc.closeTool(); }));
        bar.addView(new Ui.IconButton(svc, Ui.I_SHARE, () -> svc.share(b, prefix)));
        bar.addView(new Ui.IconButton(svc, Ui.I_COPY, () -> { svc.copy(b, prefix); svc.closeTool(); }));
        bar.addView(new Ui.IconButton(svc, Ui.I_EDIT, () -> svc.showTool(new EditorView(svc, b))));
        bar.addView(new Ui.IconButton(svc, Ui.I_CLOSE, svc::closeTool));
        card.addView(bar);

        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        addView(card, lp);
        card.setOnTouchListener((v, e) -> true);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) mSvc.closeTool();
        return true;
    }
}
