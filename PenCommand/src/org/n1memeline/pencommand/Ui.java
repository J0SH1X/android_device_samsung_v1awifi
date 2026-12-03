package org.n1memeline.pencommand;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small shared UI helpers: dp, vector icons, toolbar buttons. */
final class Ui {
    static final int ACCENT = 0xff26c6da;
    static final int BAR = 0xf0202428;

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    // icon ids
    static final int I_MEMO = 0, I_SELECT = 1, I_CLIP = 2, I_WRITE = 3, I_WINDOW = 4, I_PEN = 5,
            I_ERASER = 6, I_CROP = 7, I_UNDO = 8, I_REDO = 9, I_SAVE = 10, I_SHARE = 11, I_COPY = 12,
            I_CLOSE = 13, I_CLEAR = 14, I_EDIT = 15, I_DONE = 16;

    /** Draw icon {@code id} into a 24x24 box at (x,y) scaled to {@code size}. */
    static void icon(Canvas c, int id, float x, float y, float size, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.8f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        Paint dash = new Paint(p);
        dash.setPathEffect(new DashPathEffect(new float[]{2.2f, 1.8f}, 0));
        c.save();
        c.translate(x, y);
        c.scale(size / 24f, size / 24f);
        Path q = new Path();
        switch (id) {
            case I_MEMO:
                c.drawRoundRect(3, 3, 19, 19, 2, 2, p);
                q.moveTo(6, 12);
                q.cubicTo(8, 6, 9, 16, 11, 10);
                q.cubicTo(12, 7, 14, 15, 16, 9);
                c.drawPath(q, p);
                pen(c, p, 14, 14, 22, 22);
                break;
            case I_SELECT:
                c.drawRect(5, 7, 19, 19, dash);
                c.drawLine(4, 2, 4, 8, p);
                c.drawLine(1, 5, 7, 5, p);
                break;
            case I_CLIP:
                q.addOval(new RectF(3, 3, 21, 15), Path.Direction.CW);
                c.drawPath(q, dash);
                c.drawCircle(9, 19.5f, 2.3f, p);
                c.drawCircle(15, 19.5f, 2.3f, p);
                c.drawLine(10.5f, 17.8f, 16, 10, p);
                c.drawLine(13.5f, 17.8f, 8, 10, p);
                break;
            case I_WRITE:
                c.drawLine(2, 7, 2, 2, p); c.drawLine(2, 2, 7, 2, p);
                c.drawLine(17, 2, 22, 2, p); c.drawLine(22, 2, 22, 7, p);
                c.drawLine(2, 17, 2, 22, p); c.drawLine(2, 22, 7, 22, p);
                c.drawLine(22, 17, 22, 22, p); c.drawLine(22, 22, 17, 22, p);
                pen(c, p, 7, 17, 17, 7);
                break;
            case I_WINDOW:
                c.drawRect(3, 4, 21, 20, dash);
                c.drawLine(3, 8, 21, 8, p);
                c.drawLine(17, 5.5f, 19, 5.5f, p);
                break;
            case I_PEN:
            case I_EDIT:
                pen(c, p, 4, 20, 20, 4);
                break;
            case I_ERASER:
                q.moveTo(9, 20); q.lineTo(3, 14); q.lineTo(13, 4); q.lineTo(21, 12); q.lineTo(13, 20); q.close();
                c.drawPath(q, p);
                c.drawLine(8, 9, 16, 17, p);
                c.drawLine(9, 20, 21, 20, p);
                break;
            case I_CROP:
                c.drawLine(6, 2, 6, 18, p); c.drawLine(6, 18, 22, 18, p);
                c.drawLine(2, 6, 18, 6, p); c.drawLine(18, 6, 18, 22, p);
                break;
            case I_UNDO:
            case I_REDO:
                if (id == I_REDO) { c.scale(-1, 1, 12, 12); }
                q.moveTo(9, 6); q.lineTo(4, 10); q.lineTo(9, 14);
                c.drawPath(q, p);
                q.reset(); q.moveTo(4, 10); q.lineTo(14, 10); q.cubicTo(22, 10, 22, 20, 14, 20); q.lineTo(8, 20);
                c.drawPath(q, p);
                break;
            case I_SAVE:
                c.drawLine(12, 3, 12, 15, p);
                c.drawLine(7, 10, 12, 15, p); c.drawLine(17, 10, 12, 15, p);
                c.drawLine(4, 16, 4, 20, p); c.drawLine(4, 20, 20, 20, p); c.drawLine(20, 20, 20, 16, p);
                break;
            case I_SHARE:
                c.drawCircle(18, 5, 2.5f, p); c.drawCircle(6, 12, 2.5f, p); c.drawCircle(18, 19, 2.5f, p);
                c.drawLine(8.2f, 10.8f, 15.8f, 6.2f, p); c.drawLine(8.2f, 13.2f, 15.8f, 17.8f, p);
                break;
            case I_COPY:
                c.drawRoundRect(8, 8, 20, 20, 1.5f, 1.5f, p);
                q.moveTo(16, 8); q.lineTo(16, 4); q.lineTo(4, 4); q.lineTo(4, 16); q.lineTo(8, 16);
                c.drawPath(q, p);
                break;
            case I_CLOSE:
                c.drawLine(5, 5, 19, 19, p); c.drawLine(19, 5, 5, 19, p);
                break;
            case I_CLEAR:
                c.drawLine(4, 6, 20, 6, p);
                c.drawLine(9, 6, 9, 3, p);c.drawLine(9, 3, 15, 3, p); c.drawLine(15, 3, 15, 6, p);
                q.moveTo(6, 6); q.lineTo(7, 21); q.lineTo(17, 21); q.lineTo(18, 6);
                c.drawPath(q, p);
                break;
            case I_DONE:
                q.moveTo(4, 13); q.lineTo(9, 18); q.lineTo(20, 6);
                c.drawPath(q, p);
                break;
        }
        c.restore();
    }

    private static void pen(Canvas c, Paint p, float x0, float y0, float x1, float y1) {
        // stylus from tip (x0,y0) to end (x1,y1), drawn as a slim body
        float dx = x1 - x0, dy = y1 - y0, l = (float) Math.hypot(dx, dy);
        float nx = -dy / l * 2f, ny = dx / l * 2f, tx = dx / l * 4f, ty = dy / l * 4f;
        Path q = new Path();
        q.moveTo(x0, y0);
        q.lineTo(x0 + tx + nx, y0 + ty + ny);
        q.lineTo(x1 + nx, y1 + ny);
        q.lineTo(x1 - nx, y1 - ny);
        q.lineTo(x0 + tx - nx, y0 + ty - ny);
        q.close();
        c.drawPath(q, p);
    }

    /** Square icon button, optionally "selected" (accent ring). */
    static class IconButton extends View {
        final int id;
        boolean selected;
        int tint = Color.WHITE;
        Integer swatch; // colour swatch instead of icon

        IconButton(Context c, int id, Runnable click) {
            super(c);
            this.id = id;
            setOnClickListener(v -> click.run());
            int s = dp(c, 52);
            setLayoutParams(new LinearLayout.LayoutParams(s, s));
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f - dp(getContext(), 4);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            if (selected) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(getContext(), 2));
                p.setColor(ACCENT);
                c.drawCircle(w / 2, h / 2, r, p);
            }
            if (swatch != null) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(swatch);
                c.drawCircle(w / 2, h / 2, r * 0.55f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(getContext(), 1));
                p.setColor(0x80ffffff);
                c.drawCircle(w / 2, h / 2, r * 0.55f, p);
                return;
            }
            float s = r * 1.15f;
            icon(c, id, w / 2 - s / 2, h / 2 - s / 2, s, selected ? ACCENT : tint);
        }
    }

    static LinearLayout bar(Context c, int bg) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        int pd = dp(c, 6);
        l.setPadding(pd, pd / 2, pd, pd / 2);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(c, 14));
        l.setBackground(d);
        return l;
    }

    static View spacer(Context c) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1));
        return v;
    }

    static TextView label(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    static final int[] COLORS = {0xff111111, 0xff1e88e5, 0xffe53935, 0xff43a047, 0xffffb300, 0xffffffff};
}
