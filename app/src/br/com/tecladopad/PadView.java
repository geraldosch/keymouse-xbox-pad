package br.com.tecladopad;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.View;
import java.util.List;

/** Desenho do controle. Parado: tocar escolhe o botão para configurar. Jogando: tocar aperta o botão. */
final class PadView extends View {
    interface OnPick { void pick(int target); }

    static final int BG = 0xFF14171C, PANEL = 0xFF222831, LINE = 0xFF3A424E, TEXT = 0xFFE8EBEF, MUTED = 0xFF9AA4B1, ACCENT = 0xFFFFB224;

    private final Engine engine;
    private final OnPick onPick;
    private Mapping mapping;
    private boolean playing;
    private final Pad.State shown = new Pad.State();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF[] box = new RectF[Pad.COUNT];
    private final float dp;
    private float lcx, lcy, rcx, rcy, stickR;
    private final SparseArray<Finger> fingers = new SparseArray<>();

    private static final class Finger { int target = -1, stick; float x0, y0; long at; boolean moved; }

    PadView(Context c, Engine e, Mapping m, OnPick pick) {
        super(c);
        engine = e;
        mapping = m;
        onPick = pick;
        dp = getResources().getDisplayMetrics().density;
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        for (int i = 0; i < box.length; i++) box[i] = new RectF();
        setContentDescription("Desenho do controle");
    }

    void setMapping(Mapping m) { mapping = m; invalidate(); }

    void setPlaying(boolean b) { playing = b; fingers.clear(); invalidate(); }

    void show(Pad.State s) {
        System.arraycopy(s.on, 0, shown.on, 0, Pad.COUNT);
        shown.lx = s.lx; shown.ly = s.ly; shown.rx = s.rx; shown.ry = s.ry;
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        float u = Math.min(w / 100f, h / 46f), ox = w / 2f, bh = 6.6f * u;
        float top = h / 2f - 22 * u;
        // a largura usa a tela toda; a altura fica centrada
        float half = Math.min(w / 2f - 1.5f * u, 62 * u);
        set(Pad.LT, ox - half, top, 15 * u, bh);
        set(Pad.LB, ox - half + 16.5f * u, top, 15 * u, bh);
        set(Pad.RB, ox + half - 31.5f * u, top, 15 * u, bh);
        set(Pad.RT, ox + half - 15 * u, top, 15 * u, bh);
        set(Pad.VIEW, ox - 16.5f * u, top, 10 * u, bh);
        set(Pad.GUIDE, ox - 5 * u, top, 10 * u, bh);
        set(Pad.MENU, ox + 6.5f * u, top, 10 * u, bh);

        stickR = 13.5f * u;
        float mid = top + 27 * u;
        lcx = ox - half + 14.5f * u; lcy = mid;
        rcx = ox + 14 * u; rcy = mid + 2 * u;
        stick(Pad.LUP, Pad.LS, lcx, lcy, u);
        stick(Pad.RUP, Pad.RS, rcx, rcy, u);

        float f = 5.2f * u, fx = ox + half - 14.5f * u, gap = 9.2f * u;
        circle(Pad.Y, fx, mid - gap, f);
        circle(Pad.A, fx, mid + gap, f);
        circle(Pad.X, fx - gap, mid, f);
        circle(Pad.B, fx + gap, mid, f);

        float d = 8 * u, dx = ox - 15 * u, dy = mid + 2 * u;
        set(Pad.DU, dx - d / 2, dy - d * 1.5f, d, d);
        set(Pad.DD, dx - d / 2, dy + d / 2, d, d);
        set(Pad.DL, dx - d * 1.5f, dy - d / 2, d, d);
        set(Pad.DR, dx + d / 2, dy - d / 2, d, d);
    }

    private void set(int t, float x, float y, float w, float h) { box[t].set(x, y, x + w, y + h); }
    private void circle(int t, float x, float y, float r) { box[t].set(x - r, y - r, x + r, y + r); }

    private void stick(int up, int click, float x, float y, float u) {
        float c = 5.6f * u, o = stickR - c;
        circle(click, x, y, c);
        box[up].set(x - c, y - stickR, x + c, y - c);
        box[up + 1].set(x - c, y + c, x + c, y + stickR);
        box[up + 2].set(x - stickR, y - c, x - c, y + c);
        box[up + 3].set(x + c, y - c, x + stickR, y + c);
    }

    @Override protected void onDraw(Canvas c) {
        drawStick(c, lcx, lcy, shown.lx, shown.ly, Pad.LUP, Pad.LS, false);
        drawStick(c, rcx, rcy, shown.rx, shown.ry, Pad.RUP, Pad.RS, true);
        for (int t = 0; t <= Pad.DR; t++) {
            if (t == Pad.LS || t == Pad.RS) continue;
            RectF b = box[t];
            boolean on = shown.on[t], round = t <= Pad.Y;
            float r = round ? b.width() / 2 : 2.2f * b.height() / 8;
            fill(c, b, r, on);
            String name = t == Pad.DU ? "▲" : t == Pad.DD ? "▼" : t == Pad.DL ? "◀" : t == Pad.DR ? "▶" : Pad.NAME[t];
            label(c, b, name, Keys.brief(mapping.inputs(t)), on, 1f);
        }
    }

    private void fill(Canvas c, RectF b, float r, boolean on) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(on ? ACCENT : PANEL);
        c.drawRoundRect(b, r, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp);
        p.setColor(on ? ACCENT : LINE);
        c.drawRoundRect(b, r, r, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void drawStick(Canvas c, float x, float y, float vx, float vy, int up, int click, boolean mouse) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF1A1F26);
        c.drawCircle(x, y, stickR, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp);
        p.setColor(LINE);
        c.drawCircle(x, y, stickR, p);
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 4; i++) {
            List<Integer> in = mapping.inputs(up + i);
            String s = in.isEmpty() ? (mouse ? (i == 0 ? "mouse" : "·") : "—") : Keys.brief(in);
            text(c, s, box[up + i].centerX(), box[up + i].centerY(), 13, shown.on[up + i] ? ACCENT : in.isEmpty() ? MUTED : TEXT,
                    box[up + i].width() - 2 * dp);
        }
        RectF k = new RectF(box[click]);
        k.offset(vx * stickR * .45f, vy * stickR * .45f);
        boolean on = shown.on[click];
        fill(c, k, k.width() / 2, on);
        if (!on && (vx != 0 || vy != 0)) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * dp);
            p.setColor(ACCENT);
            c.drawCircle(k.centerX(), k.centerY(), k.width() / 2, p);
            p.setStyle(Paint.Style.FILL);
        }
        label(c, k, Pad.NAME[click], Keys.brief(mapping.inputs(click)), on, .95f);
    }

    /** Letra do botão em cima, tecla embaixo. */
    private void label(Canvas c, RectF b, String name, String key, boolean on, float k) {
        float gap = Math.min(b.height() * .21f, 9.5f * dp);
        text(c, name, b.centerX(), b.centerY() - gap, 12 * k, on ? BG : MUTED, b.width() * .85f);
        text(c, key, b.centerX(), b.centerY() + gap, 13.5f * k, on ? BG : TEXT, b.width() * .9f);
    }

    private void text(Canvas c, String s, float x, float y, float size, int color, float max) {
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(color);
        p.setTextSize(size * dp);
        float w = p.measureText(s);
        if (w > max) p.setTextSize(size * dp * max / w);
        c.drawText(s, x, y - (p.ascent() + p.descent()) / 2, p);
    }

    private int hit(float x, float y) {
        int best = -1;
        float bd = 14 * dp;
        for (int t = 0; t < Pad.DRAWN; t++) {
            RectF b = box[t];
            float ex = Math.max(Math.max(b.left - x, x - b.right), 0), ey = Math.max(Math.max(b.top - y, y - b.bottom), 0);
            float dist = (float) Math.hypot(ex, ey);
            if (dist < bd) { bd = dist; best = t; }
        }
        return best;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked(), i = e.getActionIndex();
        if (!playing) {
            if (a == MotionEvent.ACTION_UP) {
                int t = hit(e.getX(), e.getY());
                if (t >= 0) { performClick(); onPick.pick(t); }
            }
            return true;
        }
        long now = SystemClock.uptimeMillis();
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            Finger f = new Finger();
            f.x0 = e.getX(i); f.y0 = e.getY(i); f.at = now;
            if (Math.hypot(f.x0 - lcx, f.y0 - lcy) < stickR * 1.15f) f.stick = 1;
            else if (Math.hypot(f.x0 - rcx, f.y0 - rcy) < stickR * 1.15f) f.stick = 2;
            else if ((f.target = hit(f.x0, f.y0)) >= 0) engine.touch(f.target, true, now);
            fingers.put(e.getPointerId(i), f);
        } else if (a == MotionEvent.ACTION_MOVE) {
            for (int n = 0; n < e.getPointerCount(); n++) {
                Finger f = fingers.get(e.getPointerId(n));
                if (f == null || f.stick == 0) continue;
                float x = (e.getX(n) - f.x0) / (stickR * .8f), y = (e.getY(n) - f.y0) / (stickR * .8f);
                float m = (float) Math.hypot(x, y);
                if (m > .15f) f.moved = true;
                if (m > 1) { x /= m; y /= m; }
                if (f.moved) engine.touchStick(f.stick == 1, x, y);
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP) {
            lift(e.getPointerId(i), now);
        } else if (a == MotionEvent.ACTION_CANCEL) {
            while (fingers.size() > 0) lift(fingers.keyAt(0), now + 10000);
        }
        return true;
    }

    private void lift(int id, long now) {
        Finger f = fingers.get(id);
        fingers.remove(id);
        if (f == null) return;
        if (f.target >= 0) engine.touch(f.target, false, now);
        if (f.stick > 0) {
            engine.touchStick(f.stick == 1, 0, 0);
            if (!f.moved && now - f.at < 250) engine.tap(f.stick == 1 ? Pad.LS : Pad.RS, now);
        }
    }

    @Override public boolean performClick() { return super.performClick(); }
}
