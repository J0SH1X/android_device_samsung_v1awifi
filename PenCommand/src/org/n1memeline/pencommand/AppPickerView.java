package org.n1memeline.pencommand;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** Pen window, step 2: pick the app to open in the drawn rectangle. */
@SuppressLint("ViewConstructor")
class AppPickerView extends FrameLayout {
    private final Ctl mSvc;
    private final Rect mBounds;
    private final Paint mP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] mLoc = new int[2];

    AppPickerView(Ctl svc, Rect bounds) {
        super(svc);
        mSvc = svc;
        mBounds = bounds;
        setWillNotDraw(false);
        setBackgroundColor(0x60000000);
        mP.setStyle(Paint.Style.STROKE);
        mP.setStrokeWidth(Ui.dp(svc, 3));
        mP.setColor(Ui.ACCENT);

        PackageManager pm = svc.getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        apps.removeIf(r -> r.activityInfo.packageName.equals(svc.getPackageName()));
        apps.sort((a, b) -> a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));

        int cell = Ui.dp(svc, 92);
        int cols = Math.max(3, Math.min(6, (bounds.width() - Ui.dp(svc, 32)) / cell));
        GridLayout grid = new GridLayout(svc);
        grid.setColumnCount(cols);
        for (ResolveInfo r : apps) {
            LinearLayout item = new LinearLayout(svc);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            int p = Ui.dp(svc, 6);
            item.setPadding(p, p, p, p);
            ImageView iv = new ImageView(svc);
            iv.setImageDrawable(r.loadIcon(pm));
            int is = Ui.dp(svc, 48);
            item.addView(iv, new LinearLayout.LayoutParams(is, is));
            TextView tv = Ui.label(svc, r.loadLabel(pm).toString(), 12, 0xffffffff);
            tv.setGravity(Gravity.CENTER);
            tv.setMaxLines(2);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            item.addView(tv, new LinearLayout.LayoutParams(cell - 2 * p, LinearLayout.LayoutParams.WRAP_CONTENT));
            item.setOnClickListener(v -> svc.launchInWindow(new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(r.activityInfo.packageName, r.activityInfo.name), mBounds));
            grid.addView(item, new GridLayout.LayoutParams());
        }
        ScrollView sv = new ScrollView(svc);
        sv.addView(grid);
        LinearLayout card = new LinearLayout(svc);
        card.setOrientation(LinearLayout.VERTICAL);
        int pd = Ui.dp(svc, 12);
        card.setPadding(pd, pd, pd, pd);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xf0202428);
        bg.setCornerRadius(Ui.dp(svc, 18));
        card.setBackground(bg);
        TextView title = Ui.label(svc, svc.getString(R.string.open_in_window), 18, Ui.ACCENT);
        title.setPadding(pd / 2, 0, 0, pd / 2);
        card.addView(title);
        card.addView(sv, new LinearLayout.LayoutParams(cols * cell, Math.min(
                Ui.dp(svc, 420), Math.max(Ui.dp(svc, 240), bounds.height() - Ui.dp(svc, 60)))));
        card.setOnTouchListener((v, e) -> true);
        addView(card, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER));
    }

    @Override
    protected void onDraw(Canvas c) {
        getLocationOnScreen(mLoc);
        Rect r = new Rect(mBounds);
        r.offset(-mLoc[0], -mLoc[1]);
        c.drawRect(r, mP);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) mSvc.closeTool();
        return true;
    }
}
