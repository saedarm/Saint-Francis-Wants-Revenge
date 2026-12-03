package com.saedarm.holyghosted;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/** Every shape-drawn thing in the game. World units: x along the hallway, y up from the ground floor. */
public final class Draw {
    private Draw() { }

    public static final Color[] VASE = {
            new Color(0.25f, 0.45f, 0.85f, 1), new Color(0.85f, 0.3f, 0.3f, 1), new Color(0.3f, 0.7f, 0.5f, 1),
            new Color(0.85f, 0.7f, 0.25f, 1), new Color(0.7f, 0.4f, 0.8f, 1), new Color(0.9f, 0.9f, 0.92f, 1)};
    public static final Color[] PETAL = {
            new Color(1f, 0.4f, 0.6f, 1), new Color(1f, 0.85f, 0.3f, 1), new Color(0.95f, 0.95f, 1f, 1),
            new Color(0.8f, 0.3f, 0.9f, 1), new Color(1f, 0.55f, 0.25f, 1), new Color(0.5f, 0.7f, 1f, 1)};
    static final float SKIN_R = 0.55f, SKIN_G = 0.38f, SKIN_B = 0.28f;

    // ---------------- house ----------------
    public static void house(ShapeRenderer sr, House h, float x0, float x1, float flash, float time, float lookX, float lookY) {
        float W = House.W, FH = House.FLOOR_H;
        // outside: night sky + ground + stone walls
        sr.setColor(0.05f, 0.04f, 0.1f, 1); sr.rect(x0 - 50, -400, x1 - x0 + 100, FH * House.FLOORS + 1200);
        if (flash > 0) { sr.setColor(0.6f, 0.6f, 0.8f, flash * 0.6f); sr.rect(x0 - 50, -400, x1 - x0 + 100, FH * House.FLOORS + 1200); }
        sr.setColor(0.12f, 0.09f, 0.07f, 1); sr.rect(x0 - 50, -400, x1 - x0 + 100, 376);
        for (int fl = 0; fl < House.FLOORS; fl++) {
            float y = fl * FH;
            float a = Math.max(0, x0), b = Math.min(W, x1);
            sr.setColor(0.2f, 0.11f, 0.23f, 1); sr.rect(a, y, b - a, FH);
            // stripes
            sr.setColor(0.25f, 0.14f, 0.29f, 1);
            for (float sx = (float) Math.floor(a / 50) * 50; sx < b; sx += 50) sr.rect(sx, y + 70, 16, FH - 70);
            // crown moulding
            sr.setColor(0.14f, 0.08f, 0.07f, 1); sr.rect(a, y + FH - 30, b - a, 10);
            // wainscot
            sr.setColor(0.17f, 0.09f, 0.07f, 1); sr.rect(a, y, b - a, 70);
            sr.setColor(0.27f, 0.15f, 0.09f, 1); sr.rect(a, y + 66, b - a, 6);
            for (float sx = (float) Math.floor(a / 120) * 120; sx < b; sx += 120) { sr.setColor(0.13f, 0.07f, 0.05f, 1); sr.rect(sx + 10, y + 10, 100, 48); sr.setColor(0.19f, 0.1f, 0.07f, 1); sr.rect(sx + 14, y + 14, 92, 40); }
            // windows, paintings, sconces on a fixed rhythm (props are drawn on top)
            for (float wx = 300 + (fl * 170) % 400; wx < W - 100; wx += 700) {
                if (wx < x0 - 200 || wx > x1 + 200) continue;
                window(sr, wx, y + 120, flash, time);
                painting(sr, wx + 350, y + 110, fl, lookX, lookY);
                sconce(sr, wx + 175, y + 150, time);
            }
            // floor slab (also the ceiling of the floor below)
            sr.setColor(0.3f, 0.17f, 0.08f, 1); sr.rect(a, y - 24, b - a, 24);
            sr.setColor(0.22f, 0.12f, 0.06f, 1);
            for (float sx = (float) Math.floor(a / 90) * 90; sx < b; sx += 90) sr.rect(sx, y - 24, 3, 24);
            sr.setColor(0.4f, 0.24f, 0.12f, 1); sr.rect(a, y - 3, b - a, 3);
            // cobwebs in the corners
            sr.setColor(0.8f, 0.8f, 0.85f, 0.25f);
            sr.triangle(0, y + FH, 70, y + FH, 0, y + FH - 70);
            sr.triangle(W, y + FH, W - 70, y + FH, W, y + FH - 70);
        }
        // roof
        float top = FH * House.FLOORS;
        sr.setColor(0.15f, 0.1f, 0.12f, 1); sr.rect(Math.max(-60, x0), top - 24, Math.min(W + 60, x1) - Math.max(-60, x0), 30);
        sr.setColor(0.1f, 0.07f, 0.09f, 1); sr.triangle(-80, top + 6, W / 2, top + 260, W + 80, top + 6);
        // stone end walls
        sr.setColor(0.22f, 0.21f, 0.24f, 1); sr.rect(-60, -24, 60, top); sr.rect(W, -24, 60, top);
        sr.setColor(0.17f, 0.16f, 0.19f, 1);
        for (float yy = -24; yy < top; yy += 40) { sr.rect(-60, yy, 60, 3); sr.rect(W, yy, 60, 3); }
    }

    static void window(ShapeRenderer sr, float x, float y, float flash, float time) {
        sr.setColor(0.12f, 0.07f, 0.05f, 1); sr.rect(x - 42, y - 6, 84, 122);
        float l = 0.12f + flash * 0.8f;
        sr.setColor(l * 0.6f, l * 0.6f, l + 0.15f, 1); sr.rect(x - 36, y, 72, 110);
        sr.setColor(0.9f, 0.9f, 0.75f, 0.9f); sr.circle(x + 16, y + 82, 9, 14);
        sr.setColor(l * 0.6f, l * 0.6f, l + 0.15f, 1); sr.circle(x + 20, y + 85, 8, 14);
        sr.setColor(0.12f, 0.07f, 0.05f, 1); sr.rect(x - 3, y, 6, 110); sr.rect(x - 36, y + 52, 72, 6);
        // curtains
        sr.setColor(0.45f, 0.05f, 0.1f, 1);
        float sway = MathUtils.sin(time * 1.3f + x) * 3;
        sr.triangle(x - 48, y + 120, x - 18 + sway, y + 120, x - 48, y - 10);
        sr.triangle(x + 48, y + 120, x + 18 + sway, y + 120, x + 48, y - 10);
    }

    static void painting(ShapeRenderer sr, float x, float y, int seed, float lookX, float lookY) {
        sr.setColor(0.55f, 0.42f, 0.15f, 1); sr.rect(x - 44, y - 6, 88, 116);
        sr.setColor(0.13f, 0.1f, 0.08f, 1); sr.rect(x - 36, y + 2, 72, 100);
        // a stern ancestor silhouette
        sr.setColor(0.22f, 0.17f, 0.12f, 1);
        sr.circle(x, y + 62, 18, 16); sr.rect(x - 26, y + 2, 52, 42);
        // eyes that follow you
        float ex = MathUtils.clamp((lookX - x) / 300f, -1, 1) * 2.2f, ey = MathUtils.clamp((lookY - (y + 64)) / 300f, -1, 1) * 2f;
        sr.setColor(0.95f, 0.9f, 0.75f, 1); sr.circle(x - 7, y + 64, 4, 10); sr.circle(x + 7, y + 64, 4, 10);
        sr.setColor(0, 0, 0, 1); sr.circle(x - 7 + ex, y + 64 + ey, 2, 8); sr.circle(x + 7 + ex, y + 64 + ey, 2, 8);
    }

    static void sconce(ShapeRenderer sr, float x, float y, float time) {
        sr.setColor(0.55f, 0.42f, 0.15f, 1); sr.rect(x - 10, y - 4, 20, 6); sr.rect(x - 3, y - 20, 6, 18);
        sr.setColor(0.92f, 0.9f, 0.8f, 1); sr.rect(x - 4, y + 2, 8, 22);
        float fl = 1 + MathUtils.sin(time * 17 + x) * 0.15f + MathUtils.sin(time * 9 + x * 2) * 0.1f;
        sr.setColor(1f, 0.75f, 0.3f, 0.12f); sr.circle(x, y + 30, 40 * fl, 20);
        sr.setColor(1f, 0.6f, 0.15f, 1); sr.ellipse(x - 4 * fl, y + 24, 8 * fl, 13 * fl);
        sr.setColor(1f, 0.95f, 0.6f, 1); sr.ellipse(x - 2, y + 25, 4, 7 * fl);
    }

    // ---------------- props ----------------
    public static void door(ShapeRenderer sr, House.Door d, float y) {
        float x = d.x;
        sr.setColor(0.1f, 0.06f, 0.04f, 1); sr.rect(x - 42, y, 84, 186);
        if (d.openT > 0) {
            sr.setColor(0.01f, 0.01f, 0.02f, 1); sr.rect(x - 36, y, 72, 178);
            sr.setColor(0.36f, 0.2f, 0.1f, 1); sr.rect(x + 30, y, 10, 178); // door swung against the jamb
            return;
        }
        sr.setColor(0.38f, 0.22f, 0.11f, 1); sr.rect(x - 36, y, 72, 178);
        sr.setColor(0.3f, 0.17f, 0.08f, 1);
        sr.rect(x - 28, y + 100, 56, 66); sr.rect(x - 28, y + 12, 56, 78);
        sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.circle(x + 24, y + 92, 4, 10);
        // destination plate
        sr.setColor(0.55f, 0.42f, 0.15f, 1); sr.rect(x - 52, y + 188, 104, 26);
        sr.setColor(0.12f, 0.08f, 0.06f, 1); sr.rect(x - 49, y + 191, 98, 20);
    }

    public static void wardrobe(ShapeRenderer sr, House.Wardrobe w, float y, boolean occupied, float time, float peekDir) {
        float x = w.x;
        sr.setColor(0.12f, 0.07f, 0.05f, 1); sr.rect(x - 54, y, 108, 216);
        sr.setColor(0.2f, 0.12f, 0.07f, 1); sr.rect(x - 60, y + 210, 120, 14);
        sr.triangle(x - 40, y + 224, x + 40, y + 224, x, y + 246);
        if (w.openT > 0) {
            sr.setColor(0.02f, 0.02f, 0.03f, 1); sr.rect(x - 48, y + 6, 96, 200);
            sr.setColor(0.3f, 0.18f, 0.09f, 1); sr.rect(x - 70, y + 6, 22, 200); sr.rect(x + 48, y + 6, 22, 200);
            // coat hangers
            sr.setColor(0.6f, 0.6f, 0.65f, 1); sr.rect(x - 30, y + 180, 60, 3);
            return;
        }
        sr.setColor(0.3f, 0.18f, 0.09f, 1); sr.rect(x - 48, y + 6, 46, 200); sr.rect(x + 2, y + 6, 46, 200);
        sr.setColor(0.24f, 0.14f, 0.07f, 1);
        sr.rect(x - 42, y + 110, 34, 86); sr.rect(x - 42, y + 16, 34, 84); sr.rect(x + 8, y + 110, 34, 86); sr.rect(x + 8, y + 16, 34, 84);
        sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.circle(x - 6, y + 108, 3, 8); sr.circle(x + 6, y + 108, 3, 8);
        if (occupied) {
            // eyes peeking through the crack
            sr.setColor(0.02f, 0.02f, 0.02f, 1); sr.rect(x - 3, y + 120, 6, 40);
            boolean blink = (time % 3f) < 0.12f;
            if (!blink) {
                sr.setColor(1, 1, 1, 1); sr.circle(x - 1, y + 146, 2.6f, 8); sr.circle(x + 1, y + 137, 2.6f, 8);
                sr.setColor(0, 0, 0, 1); sr.circle(x - 1 + peekDir, y + 146, 1.3f, 6); sr.circle(x + 1 + peekDir, y + 137, 1.3f, 6);
            }
        }
    }

    public static void pedestal(ShapeRenderer sr, House.Pedestal pd, float y, float time) {
        float x = pd.x;
        sr.setColor(0.7f, 0.68f, 0.66f, 1); sr.rect(x - 16, y, 32, 8); sr.rect(x - 9, y + 8, 18, 52); sr.rect(x - 18, y + 58, 36, 8);
        sr.setColor(0.55f, 0.53f, 0.52f, 1); sr.rect(x - 4, y + 10, 3, 46); sr.rect(x + 3, y + 10, 3, 46);
        if (pd.vase) vase(sr, x, y + 66, pd.color, 0, time, false);
    }

    /** Vase with flowers; (x,y) is the bottom centre. */
    public static void vase(ShapeRenderer sr, float x, float y, int color, float spin, float time, boolean glow) {
        if (glow) {
            float g = 0.5f + 0.5f * MathUtils.sin(time * 6);
            sr.setColor(1f, 0.9f, 0.4f, 0.12f + 0.12f * g); sr.circle(x, y + 22, 40 + 8 * g, 24);
            sr.setColor(1f, 0.95f, 0.6f, 0.15f + 0.1f * g); sr.circle(x, y + 22, 26, 20);
        }
        Color c = VASE[color % VASE.length];
        float wob = MathUtils.sin(spin) * 3;
        // stems
        sr.setColor(0.2f, 0.55f, 0.2f, 1);
        sr.rect(x - 7 + wob, y + 30, 2, 18); sr.rect(x - 1, y + 30, 2, 24); sr.rect(x + 5 - wob, y + 30, 2, 16);
        Color p = PETAL[color % PETAL.length];
        sr.setColor(p); sr.circle(x - 6 + wob, y + 50, 5, 10); sr.circle(x, y + 56, 6, 10); sr.circle(x + 6 - wob, y + 47, 5, 10);
        sr.setColor(1, 0.95f, 0.5f, 1); sr.circle(x, y + 56, 2, 6);
        // pot
        sr.setColor(c.r * 0.7f, c.g * 0.7f, c.b * 0.7f, 1); sr.circle(x, y + 13, 14, 16);
        sr.setColor(c); sr.circle(x - 1, y + 14, 12.5f, 16);
        sr.rect(x - 5, y + 22, 10, 10); sr.rect(x - 8, y + 30, 16, 4);
        sr.setColor(1, 1, 1, 0.35f); sr.ellipse(x - 8, y + 12, 4, 9);
    }

    public static void book(ShapeRenderer sr, House.Book b, float y, float time) {
        float wob = MathUtils.sin(time * 30) * 4;
        sr.setColor(0.45f, 0.08f, 0.08f, 1); sr.rect(b.x - 12, y + House.BOOK_Y - 8 + wob * 0.3f, 24, 16);
        sr.setColor(0.95f, 0.92f, 0.8f, 1); sr.rect(b.x - 10, y + House.BOOK_Y - 6, 20, 2);
        sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.rect(b.x - 1.5f, y + House.BOOK_Y - 5, 3, 10); sr.rect(b.x - 5, y + House.BOOK_Y + 1, 10, 3);
    }

    // ---------------- St Francis ----------------
    public static void francis(ShapeRenderer sr, House.Francis f, float y, float time, float lookX, float lookY, boolean yelling) {
        float x = f.x; int s = f.facing;
        switch (f.state) {
            case LUNGE, FACEPLANT -> { francisFlat(sr, f, y, time, f.state == House.FState.FACEPLANT); return; }
            case KO -> { francisKO(sr, f, y, time); return; }
            case DOOR -> { if (f.t > 0.2f) return; }
            default -> { }
        }
        boolean windup = f.state == House.FState.WINDUP, stunned = f.state == House.FState.STUNNED;
        float bob = f.state == House.FState.CHASE ? Math.abs(MathUtils.sin(f.walkT * 12)) * 5 : 0;
        float crouch = windup ? 18 : 0;
        float lean = stunned ? MathUtils.sin(time * 5) * 6 : 0;
        float by = y + bob - crouch;
        // sandals and feet
        float step = f.state == House.FState.CHASE ? MathUtils.sin(f.walkT * 12) * 12 : 0;
        sr.setColor(0.25f, 0.15f, 0.08f, 1); sr.rect(x - 18 + step, y, 18, 6); sr.rect(x + 2 - step, y, 18, 6);
        sr.setColor(0.9f, 0.72f, 0.56f, 1); sr.rect(x - 14 + step, y + 5, 10, 6); sr.rect(x + 6 - step, y + 5, 10, 6);
        // robe
        sr.setColor(0.4f, 0.25f, 0.13f, 1);
        sr.triangle(x - 40 + lean, by + 8, x + 40 + lean, by + 8, x + lean, by + 120);
        sr.rect(x - 28 + lean, by + 8, 56, 118);
        sr.setColor(0.33f, 0.2f, 0.1f, 1); sr.rect(x - 2 + lean, by + 12, 4, 100);
        // rope belt + cord with knots
        sr.setColor(0.9f, 0.85f, 0.7f, 1); sr.rect(x - 29 + lean, by + 76, 58, 5);
        sr.rect(x - 14 * s + lean, by + 30, 3, 48);
        sr.circle(x - 13 * s + lean, by + 60, 3, 8); sr.circle(x - 13 * s + lean, by + 44, 3, 8); sr.circle(x - 13 * s + lean, by + 30, 3, 8);
        // hood
        sr.setColor(0.33f, 0.2f, 0.1f, 1); sr.circle(x - 6 * s + lean, by + 128, 26, 18);
        // arms reaching for you
        float reach = windup ? 10 : 36 + MathUtils.sin(time * 9) * 8;
        float armY = by + (windup ? 90 : 104);
        sr.setColor(0.4f, 0.25f, 0.13f, 1);
        sr.rect(x + lean + (s > 0 ? 0 : -reach - 10), armY, reach + 10, 16);
        sr.rect(x + lean + (s > 0 ? 0 : -reach - 4), armY - 14, reach + 4, 14);
        sr.setColor(0.9f, 0.72f, 0.56f, 1);
        sr.circle(x + lean + s * (reach + 12), armY + 8, 8, 10); sr.circle(x + lean + s * (reach + 6), armY - 7, 7, 10);
        // rosary
        sr.setColor(0.75f, 0.72f, 0.65f, 1);
        for (int i = 0; i < 7; i++) sr.circle(x + lean + MathUtils.sin(i * 0.7f) * 12, by + 118 - i * 5, 2, 6);
        sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.rect(x + lean - 1, by + 76, 2, 10); sr.rect(x + lean - 4, by + 82, 8, 2);
        // head: tonsure, face, beard
        float hx = x + lean + s * 4, hy = by + 148;
        sr.setColor(0.35f, 0.22f, 0.12f, 1); sr.circle(hx, hy - 2, 23, 20);
        sr.setColor(0.9f, 0.72f, 0.56f, 1); sr.circle(hx, hy + 2, 21, 20);
        sr.setColor(0.97f, 0.82f, 0.66f, 1); sr.circle(hx - 4, hy + 12, 8, 12); // bald shine
        sr.setColor(0.6f, 0.58f, 0.55f, 1);
        sr.triangle(hx - 18, hy - 6, hx + 18, hy - 6, hx + s * 4, hy - 34);
        // eyes
        float ex = MathUtils.clamp((lookX - hx) / 200f, -1, 1) * 2.5f, ey = MathUtils.clamp((lookY - hy) / 200f, -1, 1) * 2f;
        if (stunned) {
            sr.setColor(0, 0, 0, 1);
            for (int i = 0; i < 6; i++) { float a = time * 12 + i; sr.circle(hx - 7 + MathUtils.cos(a) * i * 0.8f, hy + 4 + MathUtils.sin(a) * i * 0.8f, 1.2f, 6); sr.circle(hx + 9 + MathUtils.cos(a) * i * 0.8f, hy + 4 + MathUtils.sin(a) * i * 0.8f, 1.2f, 6); }
        } else {
            sr.setColor(1, 1, 1, 1); sr.circle(hx - 7 + s * 2, hy + 4, 6.5f, 12); sr.circle(hx + 9 + s * 2, hy + 4, 5.5f, 12);
            sr.setColor(0.6f, 0.1f, 0.1f, 1); sr.circle(hx - 7 + s * 2 + ex, hy + 4 + ey, 3, 8); sr.circle(hx + 9 + s * 2 + ex, hy + 4 + ey, 2.6f, 8);
            sr.setColor(0, 0, 0, 1); sr.circle(hx - 7 + s * 2 + ex, hy + 4 + ey, 1.4f, 6); sr.circle(hx + 9 + s * 2 + ex, hy + 4 + ey, 1.2f, 6);
            // crazy eyebrows
            sr.setColor(0.35f, 0.22f, 0.12f, 1);
            sr.rect(hx - 14 + s * 2, hy + 12 + (windup ? -2 : 3), 12, 3); sr.rect(hx + 3 + s * 2, hy + 11 + (windup ? -2 : 4), 12, 3);
        }
        // mouth
        if (yelling || windup) { sr.setColor(0.35f, 0.05f, 0.05f, 1); sr.ellipse(hx - 7 + s * 3, hy - 16, 14, 12 + MathUtils.sin(time * 25) * 3); sr.setColor(1, 1, 1, 1); sr.rect(hx - 5 + s * 3, hy - 6, 10, 2); }
        else { sr.setColor(0.35f, 0.05f, 0.05f, 1); sr.rect(hx - 5 + s * 3, hy - 10, 10, 3); }
        // halo (a ring of little glowing dots)
        halo(sr, hx, hy + 32, 20, 6, time, 1);
        if (stunned) stars(sr, hx, hy + 30, time, 4);
    }

    static void francisFlat(ShapeRenderer sr, House.Francis f, float y, float time, boolean planted) {
        float x = f.x; int s = f.facing;
        float by = y + (planted ? 0 : 26);
        sr.setColor(0.4f, 0.25f, 0.13f, 1); sr.rect(x - 62, by + 4, 110, 36);
        sr.triangle(x - s * 62, by + 4, x - s * 62, by + 40, x - s * 90, by + 22);
        sr.setColor(0.9f, 0.85f, 0.7f, 1); sr.rect(x - 4, by + 4, 5, 36);
        sr.setColor(0.25f, 0.15f, 0.08f, 1); sr.rect(x - s * 92 - 4, by + (planted ? 26 : 10), 10, 18); // sandals up
        // arms stretched forward
        sr.setColor(0.4f, 0.25f, 0.13f, 1); sr.rect(x + (s > 0 ? 40 : -88), by + 28, 48, 12);
        sr.setColor(0.9f, 0.72f, 0.56f, 1); sr.circle(x + s * 92, by + 34, 8, 10);
        // head
        float hx = x + s * 58, hy = by + 22;
        sr.setColor(0.35f, 0.22f, 0.12f, 1); sr.circle(hx, hy, 20, 18);
        sr.setColor(0.9f, 0.72f, 0.56f, 1); sr.circle(hx + s * 3, hy, 18, 18);
        sr.setColor(0.6f, 0.58f, 0.55f, 1); sr.triangle(hx, hy - 12, hx + s * 26, hy - 8, hx + s * 10, hy - 22);
        if (planted) { stars(sr, hx, hy + 28, time, 3); sr.setColor(0.95f, 0.9f, 0.8f, 0.5f); sr.circle(hx + s * 22, y + 4, 10, 10); }
        halo(sr, hx - s * 14, hy + 16, 16, 5, time, planted ? 0.6f : 1);
    }

    static void francisKO(ShapeRenderer sr, House.Francis f, float y, float time) {
        float x = f.x;
        // beam of light from above
        float a = Math.min(1, f.t / 0.6f);
        sr.setColor(1f, 0.95f, 0.6f, 0.18f * a); sr.rect(x - 70, y, 140, 2000);
        sr.setColor(1f, 0.97f, 0.75f, 0.22f * a); sr.rect(x - 35, y, 70, 2000);
        // lying on his back
        sr.setColor(0.4f, 0.25f, 0.13f, 1); sr.rect(x - 60, y + 4, 110, 34);
        sr.setColor(0.25f, 0.15f, 0.08f, 1); sr.rect(x + 50, y + 30, 10, 16); sr.rect(x + 50, y + 4, 10, 14);
        sr.setColor(0.9f, 0.85f, 0.7f, 1); sr.rect(x - 4, y + 4, 5, 34);
        float hx = x - 70, hy = y + 24;
        sr.setColor(0.9f, 0.72f, 0.56f, 1); sr.circle(hx, hy, 19, 18);
        sr.setColor(0.6f, 0.58f, 0.55f, 1); sr.triangle(hx - 4, hy - 16, hx + 14, hy - 10, hx + 4, hy - 30);
        // X eyes
        sr.setColor(0, 0, 0, 1);
        for (int e = -1; e <= 1; e += 2) { sr.rectLine(hx - 4 + e * 7 - 3, hy + 4 - 3, hx - 4 + e * 7 + 3, hy + 4 + 3, 2); sr.rectLine(hx - 4 + e * 7 - 3, hy + 4 + 3, hx - 4 + e * 7 + 3, hy + 4 - 3, 2); }
        // halo slid off
        halo(sr, hx - 30, y + 6, 16, 5, time, 1);
    }

    public static void halo(ShapeRenderer sr, float x, float y, float rx, float ry, float time, float alpha) {
        for (int i = 0; i < 18; i++) {
            float a = i / 18f * MathUtils.PI2 + time * 1.5f;
            float g = 0.7f + 0.3f * MathUtils.sin(time * 8 + i);
            sr.setColor(1f, 0.85f * g, 0.25f, alpha); sr.circle(x + MathUtils.cos(a) * rx, y + MathUtils.sin(a) * ry, 2.3f, 6);
        }
    }

    public static void stars(ShapeRenderer sr, float x, float y, float time, int n) {
        for (int i = 0; i < n; i++) {
            float a = time * 6 + i * MathUtils.PI2 / n;
            float sx = x + MathUtils.cos(a) * 26, sy = y + MathUtils.sin(a) * 8;
            sr.setColor(1f, 0.9f, 0.2f, 1);
            sr.triangle(sx - 5, sy, sx + 5, sy, sx, sy + 8); sr.triangle(sx - 5, sy + 5, sx + 5, sy + 5, sx, sy - 3);
        }
    }

    // ---------------- the protagonist (body only; the photo head is drawn by the batch) ----------------
    /** Returns where the head goes: {cx, bottomY, width, height}. */
    public static float[] player(ShapeRenderer sr, House.Player p, float y, float time, boolean scared, float[] out) {
        float x = p.x; int s = p.facing; float by = y + p.jumpY;
        boolean air = !p.grounded();
        float run = p.runT > 0 ? p.runT : 0;
        float swing = MathUtils.sin(run * (p.screamT > 0 ? 26 : 16));
        if (p.ducking) {
            // crawling on hands and knees, head low and forward
            sr.setColor(0.2f, 0.25f, 0.42f, 1); sr.rect(x - s * 34 - 8, by, 30, 14); sr.rect(x - s * 10 - 8, by, 16, 18);
            sr.setColor(0.55f, 0.57f, 0.6f, 1); sr.rect(x - 30, by + 12, 60, 26);
            sr.setColor(SKIN_R, SKIN_G, SKIN_B, 1); sr.rect(x + s * 18 - 4, by, 8, 16); sr.rect(x + s * 26 - 4, by, 8, 14);
            out[0] = x + s * 34; out[1] = by + 6; out[2] = 44; out[3] = 64;
            return out;
        }
        // legs
        sr.setColor(0.2f, 0.25f, 0.42f, 1);
        if (air) { sr.rect(x - 14, by + 18, 12, 26); sr.rect(x + 2, by + 24, 12, 22); }
        else { sr.rect(x - 13 + swing * 10, by + 4, 12, 40); sr.rect(x + 1 - swing * 10, by + 4, 12, 40); }
        sr.setColor(0.95f, 0.95f, 0.95f, 1);
        if (air) { sr.rect(x - 16, by + 14, 16, 7); sr.rect(x, by + 20, 16, 7); }
        else { sr.rect(x - 15 + swing * 10, by, 16, 7); sr.rect(x - 1 - swing * 10, by, 16, 7); }
        // grey tee with the chest pocket from the photo
        sr.setColor(0.5f, 0.52f, 0.55f, 1); sr.rect(x - 23, by + 40, 46, 56);
        sr.setColor(0.45f, 0.47f, 0.5f, 1); sr.rect(x + s * 6 - 6, by + 72, 12, 10);
        // arms: flailing straight up when scared, Scooby style
        sr.setColor(SKIN_R, SKIN_G, SKIN_B, 1);
        if (p.holding) {
            sr.rect(x + s * 36 - 5, by + 74, 10, 30); sr.rect(x + s * 26 - 5, by + 74, 14, 10); // arm out holding the vase up
            sr.rect(x - s * 22 - 5, by + 50, 10, 34);
        } else if (scared || p.screamT > 0) {
            float fl = MathUtils.sin(time * 30) * 8;
            sr.rect(x - 30, by + 80 + fl, 9, 40); sr.rect(x + 21, by + 80 - fl, 9, 40);
        } else {
            sr.rect(x - 30, by + 50 - swing * 4, 9, 38); sr.rect(x + 21, by + 50 + swing * 4, 9, 38);
        }
        sr.setColor(0.5f, 0.52f, 0.55f, 1); sr.rect(x - 30, by + 82, 14, 14); sr.rect(x + 16, by + 82, 14, 14); // sleeves
        float jit = scared ? MathUtils.sin(time * 60) * 2 : 0;
        out[0] = x + jit; out[1] = by + 88; out[2] = 66; out[3] = 96;
        return out;
    }

    /** The Holy Ghost: a glowing bedsheet ghost with a halo. */
    public static void ghost(ShapeRenderer sr, float x, float y, float time, float alpha, float scale) {
        sr.setColor(1f, 0.95f, 0.6f, 0.15f * alpha); sr.circle(x, y + 30 * scale, 70 * scale, 24);
        sr.setColor(1f, 1f, 1f, 0.95f * alpha);
        sr.circle(x, y + 40 * scale, 28 * scale, 20);
        sr.rect(x - 28 * scale, y, 56 * scale, 40 * scale);
        for (int i = 0; i < 4; i++) { float wx = x - 21 * scale + i * 14 * scale; sr.circle(wx, y + MathUtils.sin(time * 10 + i) * 3 * scale, 7 * scale, 10); }
        sr.setColor(0.1f, 0.1f, 0.2f, alpha); sr.ellipse(x - 13 * scale, y + 40 * scale, 8 * scale, 12 * scale); sr.ellipse(x + 5 * scale, y + 40 * scale, 8 * scale, 12 * scale);
        sr.ellipse(x - 5 * scale, y + 22 * scale, 10 * scale, 8 * scale);
        halo(sr, x, y + 76 * scale, 22 * scale, 6 * scale, time, alpha);
        // little dove wings
        sr.setColor(1, 1, 1, 0.9f * alpha);
        float flap = MathUtils.sin(time * 14) * 10 * scale;
        sr.triangle(x - 26 * scale, y + 34 * scale, x - 60 * scale, y + 50 * scale + flap, x - 30 * scale, y + 18 * scale);
        sr.triangle(x + 26 * scale, y + 34 * scale, x + 60 * scale, y + 50 * scale + flap, x + 30 * scale, y + 18 * scale);
    }
}
