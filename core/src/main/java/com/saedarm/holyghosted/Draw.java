package com.saedarm.holyghosted;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/** Every shape-drawn thing in the game. World units: x along the hallway, y up from the bottom floor. */
public final class Draw {
    private Draw() { }

    public static final Color[] VASE = {
            new Color(0.25f, 0.45f, 0.85f, 1), new Color(0.85f, 0.3f, 0.3f, 1), new Color(0.3f, 0.7f, 0.5f, 1),
            new Color(0.85f, 0.7f, 0.25f, 1), new Color(0.7f, 0.4f, 0.8f, 1), new Color(0.9f, 0.9f, 0.92f, 1)};
    public static final String[] VASE_NAMES = {"BLUE", "RED", "GREEN", "GOLD", "PURPLE", "WHITE"};
    public static final Color[] PETAL = {
            new Color(1f, 0.4f, 0.6f, 1), new Color(1f, 0.85f, 0.3f, 1), new Color(0.95f, 0.95f, 1f, 1),
            new Color(0.8f, 0.3f, 0.9f, 1), new Color(1f, 0.55f, 0.25f, 1), new Color(0.5f, 0.7f, 1f, 1)};
    static final float SKIN_R = 0.55f, SKIN_G = 0.38f, SKIN_B = 0.28f;
    /** Where the last francis() call put his head, so the batch can draw a face there. */
    public static float headX, headY;
    /** 1 = wall candles lit, 0 = blown out (intro). */
    public static float candleLit = 1;

    public static String[] floorNames(int theme) {
        return switch (theme) {
            case Night.CHURCH -> new String[]{"NAVE", "BALCONY", "LOFT"};
            case Night.BASEMENT -> new String[]{"CRYPT", "CELLAR", "PANTRY"};
            case Night.TOWER -> new String[]{"BASE", "STAIRS", "CLOCK", "LOOKOUT", "BELFRY"};
            default -> new String[]{"GROUND", "UPSTAIRS", "ATTIC"};
        };
    }

    /** x positions of the wall decorations on a floor (windows / torches), shared with the light map. */
    public static float decoStart(int fl) { return 300 + (fl * 170) % 400; }
    public static final float DECO_STEP = 700;

    // ---------------- house ----------------
    public static void house(ShapeRenderer sr, House h, float x0, float x1, float flash, float time, float lookX, float lookY, float bellSwing) {
        float W = h.W, FH = House.FLOOR_H; int th = h.night.theme;
        float top = FH * h.floors;
        sr.setColor(0.05f, 0.04f, 0.1f, 1); sr.rect(x0 - 50, -400, x1 - x0 + 100, top + 1200);
        if (flash > 0 && th != Night.BASEMENT) { sr.setColor(0.6f, 0.6f, 0.8f, flash * 0.6f); sr.rect(x0 - 50, -400, x1 - x0 + 100, top + 1200); }
        sr.setColor(0.12f, 0.09f, 0.07f, 1); sr.rect(x0 - 50, -400, x1 - x0 + 100, 376);
        float a = Math.max(0, x0), b = Math.min(W, x1);
        for (int fl = 0; fl < h.floors; fl++) {
            float y = fl * FH;
            switch (th) {
                case Night.CHURCH -> churchWall(sr, a, b, y);
                case Night.BASEMENT -> basementWall(sr, a, b, y);
                case Night.TOWER -> towerWall(sr, a, b, y);
                default -> houseWall(sr, a, b, y);
            }
            for (float wx = decoStart(fl); wx < W - 100; wx += DECO_STEP) {
                if (wx < x0 - 400 || wx > x1 + 400) continue;
                switch (th) {
                    case Night.CHURCH -> { stainedGlass(sr, wx, y + 100, flash, time); pew(sr, wx + 350, y); sconce(sr, wx + 175, y + 150, time, candleLit); sconce(sr, wx + 525, y + 150, time, candleLit); }
                    case Night.BASEMENT -> { wineRack(sr, wx + 350, y); torch(sr, wx + 175, y + 150, time); torch(sr, wx + 525, y + 150, time); barrelStack(sr, wx, y); }
                    case Night.TOWER -> { if (fl < h.floors - 1) { slitWindow(sr, wx, y + 120, flash); rope(sr, wx + 350, y, time); } sconce(sr, wx + 175, y + 150, time, candleLit); }
                    default -> { window(sr, wx, y + 120, flash, time); painting(sr, wx + 350, y + 110, lookX, lookY); sconce(sr, wx + 175, y + 150, time, candleLit); }
                }
            }
            sr.setColor(0.3f, 0.17f, 0.08f, 1); sr.rect(a, y - 24, b - a, 24);
            sr.setColor(0.22f, 0.12f, 0.06f, 1);
            for (float sx = (float) Math.floor(a / 90) * 90; sx < b; sx += 90) sr.rect(sx, y - 24, 3, 24);
            sr.setColor(0.4f, 0.24f, 0.12f, 1); sr.rect(a, y - 3, b - a, 3);
            if (th == Night.CHURCH && fl == 0) { sr.setColor(0.55f, 0.08f, 0.1f, 1); sr.rect(a, y - 3, b - a, 6); }
            sr.setColor(0.8f, 0.8f, 0.85f, th == Night.BASEMENT ? 0.35f : 0.22f);
            sr.triangle(0, y + FH, 70, y + FH, 0, y + FH - 70);
            sr.triangle(W, y + FH, W - 70, y + FH, W, y + FH - 70);
        }
        if (th == Night.TOWER) bells(sr, h, top - FH, bellSwing);
        sr.setColor(0.15f, 0.1f, 0.12f, 1); sr.rect(Math.max(-60, x0), top - 24, Math.min(W + 60, x1) - Math.max(-60, x0), 30);
        sr.setColor(0.1f, 0.07f, 0.09f, 1);
        if (th == Night.TOWER) sr.triangle(-80, top + 6, W / 2, top + 520, W + 80, top + 6);
        else if (th == Night.CHURCH) { sr.triangle(-80, top + 6, W / 2, top + 300, W + 80, top + 6); sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.rect(W / 2 - 6, top + 290, 12, 90); sr.rect(W / 2 - 30, top + 350, 60, 12); }
        else if (th == Night.BASEMENT) { sr.setColor(0.12f, 0.09f, 0.07f, 1); sr.rect(Math.max(-60, x0), top + 6, Math.min(W + 60, x1) - Math.max(-60, x0), 400); }
        else sr.triangle(-80, top + 6, W / 2, top + 260, W + 80, top + 6);
        sr.setColor(0.22f, 0.21f, 0.24f, 1); sr.rect(-60, -24, 60, top); sr.rect(W, -24, 60, top);
        sr.setColor(0.17f, 0.16f, 0.19f, 1);
        for (float yy = -24; yy < top; yy += 40) { sr.rect(-60, yy, 60, 3); sr.rect(W, yy, 60, 3); }
    }

    static void houseWall(ShapeRenderer sr, float a, float b, float y) {
        float FH = House.FLOOR_H;
        sr.setColor(0.2f, 0.11f, 0.23f, 1); sr.rect(a, y, b - a, FH);
        sr.setColor(0.25f, 0.14f, 0.29f, 1);
        for (float sx = (float) Math.floor(a / 50) * 50; sx < b; sx += 50) sr.rect(sx, y + 70, 16, FH - 70);
        sr.setColor(0.14f, 0.08f, 0.07f, 1); sr.rect(a, y + FH - 30, b - a, 10);
        sr.setColor(0.17f, 0.09f, 0.07f, 1); sr.rect(a, y, b - a, 70);
        sr.setColor(0.27f, 0.15f, 0.09f, 1); sr.rect(a, y + 66, b - a, 6);
        for (float sx = (float) Math.floor(a / 120) * 120; sx < b; sx += 120) { sr.setColor(0.13f, 0.07f, 0.05f, 1); sr.rect(sx + 10, y + 10, 100, 48); sr.setColor(0.19f, 0.1f, 0.07f, 1); sr.rect(sx + 14, y + 14, 92, 40); }
    }

    static void churchWall(ShapeRenderer sr, float a, float b, float y) {
        float FH = House.FLOOR_H;
        sr.setColor(0.27f, 0.27f, 0.33f, 1); sr.rect(a, y, b - a, FH);
        sr.setColor(0.22f, 0.22f, 0.28f, 1);
        for (int row = 0; row < 10; row++) {
            float ry = y + row * 30; sr.rect(a, ry, b - a, 2);
            float off = row % 2 == 0 ? 0 : 35;
            for (float sx = (float) Math.floor(a / 70) * 70 + off; sx < b; sx += 70) sr.rect(sx, ry, 2, 30);
        }
        for (float sx = (float) Math.floor(a / 350) * 350 + 175; sx < b; sx += 350) {
            sr.setColor(0.34f, 0.34f, 0.4f, 1); sr.rect(sx - 16, y, 32, FH - 24);
            sr.setColor(0.4f, 0.4f, 0.46f, 1); sr.rect(sx - 22, y + FH - 44, 44, 16); sr.rect(sx - 22, y, 44, 12);
        }
    }

    static void basementWall(ShapeRenderer sr, float a, float b, float y) {
        float FH = House.FLOOR_H;
        sr.setColor(0.24f, 0.12f, 0.09f, 1); sr.rect(a, y, b - a, FH);
        sr.setColor(0.17f, 0.08f, 0.06f, 1);
        for (int row = 0; row < 15; row++) {
            float ry = y + row * 20; sr.rect(a, ry, b - a, 2);
            float off = row % 2 == 0 ? 0 : 22;
            for (float sx = (float) Math.floor(a / 44) * 44 + off; sx < b; sx += 44) sr.rect(sx, ry, 2, 20);
        }
        for (float sx = (float) Math.floor(a / 520) * 520 + 260; sx < b; sx += 520) {
            sr.setColor(0.08f, 0.04f, 0.04f, 1); sr.rect(sx - 80, y, 160, 170); sr.circle(sx, y + 170, 80, 24);
            sr.setColor(0.3f, 0.16f, 0.11f, 1); sr.rect(sx - 92, y, 12, 170); sr.rect(sx + 80, y, 12, 170);
        }
    }

    static void towerWall(ShapeRenderer sr, float a, float b, float y) {
        float FH = House.FLOOR_H;
        sr.setColor(0.31f, 0.28f, 0.25f, 1); sr.rect(a, y, b - a, FH);
        sr.setColor(0.25f, 0.22f, 0.2f, 1);
        for (int row = 0; row < 8; row++) {
            float ry = y + row * 38; sr.rect(a, ry, b - a, 3);
            float off = row % 2 == 0 ? 0 : 45;
            for (float sx = (float) Math.floor(a / 90) * 90 + off; sx < b; sx += 90) sr.rect(sx, ry, 3, 38);
        }
        sr.setColor(0.28f, 0.17f, 0.09f, 1);
        sr.rect(a, y + FH - 50, b - a, 14);
        for (float sx = (float) Math.floor(a / 400) * 400; sx < b; sx += 400) sr.rectLine(sx, y + FH - 44, sx + 140, y + FH - 150, 10);
    }

    static void window(ShapeRenderer sr, float x, float y, float flash, float time) {
        sr.setColor(0.12f, 0.07f, 0.05f, 1); sr.rect(x - 42, y - 6, 84, 122);
        float l = 0.12f + flash * 0.8f;
        sr.setColor(l * 0.6f, l * 0.6f, l + 0.15f, 1); sr.rect(x - 36, y, 72, 110);
        sr.setColor(0.9f, 0.9f, 0.75f, 0.9f); sr.circle(x + 16, y + 82, 9, 14);
        sr.setColor(l * 0.6f, l * 0.6f, l + 0.15f, 1); sr.circle(x + 20, y + 85, 8, 14);
        sr.setColor(0.12f, 0.07f, 0.05f, 1); sr.rect(x - 3, y, 6, 110); sr.rect(x - 36, y + 52, 72, 6);
        sr.setColor(0.45f, 0.05f, 0.1f, 1);
        float sway = MathUtils.sin(time * 1.3f + x) * 3;
        sr.triangle(x - 48, y + 120, x - 18 + sway, y + 120, x - 48, y - 10);
        sr.triangle(x + 48, y + 120, x + 18 + sway, y + 120, x + 48, y - 10);
    }

    static void stainedGlass(ShapeRenderer sr, float x, float y, float flash, float time) {
        sr.setColor(0.18f, 0.18f, 0.22f, 1); sr.rect(x - 44, y - 6, 88, 136); sr.circle(x, y + 130, 44, 24);
        Color[] panes = {new Color(0.7f, 0.15f, 0.2f, 1), new Color(0.2f, 0.35f, 0.75f, 1), new Color(0.85f, 0.7f, 0.2f, 1), new Color(0.25f, 0.6f, 0.35f, 1)};
        float l = 0.55f + flash * 0.6f + 0.05f * MathUtils.sin(time * 2 + x);
        int k = 0;
        for (int r = 0; r < 4; r++) for (int c = 0; c < 2; c++) {
            Color p = panes[(k++ + (int) (x / 100)) % 4];
            sr.setColor(Math.min(1, p.r * l), Math.min(1, p.g * l), Math.min(1, p.b * l), 1);
            sr.rect(x - 36 + c * 37, y + r * 33, 35, 31);
        }
        Color p = panes[(int) (x / 100) % 4];
        sr.setColor(Math.min(1, p.r * l), Math.min(1, p.g * l), Math.min(1, p.b * l), 1); sr.circle(x, y + 134, 34, 20);
        sr.setColor(0.18f, 0.18f, 0.22f, 1); sr.rect(x - 2, y + 100, 4, 64); sr.rect(x - 20, y + 140, 40, 4);
    }

    static void pew(ShapeRenderer sr, float x, float y) {
        sr.setColor(0.25f, 0.14f, 0.07f, 1); sr.rect(x - 90, y, 180, 8); sr.rect(x - 90, y + 30, 180, 10); sr.rect(x - 90, y + 40, 8, 40); sr.rect(x + 82, y, 8, 80);
        sr.setColor(0.33f, 0.19f, 0.09f, 1); sr.rect(x - 90, y + 60, 180, 16); sr.rect(x - 86, y, 8, 30);
    }

    static void wineRack(ShapeRenderer sr, float x, float y) {
        sr.setColor(0.2f, 0.1f, 0.05f, 1); sr.rect(x - 70, y, 140, 160);
        for (int r = 0; r < 5; r++) for (int c = 0; c < 4; c++) {
            sr.setColor(0.1f, 0.04f, 0.03f, 1); sr.circle(x - 52 + c * 35, y + 18 + r * 30, 12, 10);
            sr.setColor(0.25f, 0.06f, 0.12f, 1); sr.circle(x - 52 + c * 35, y + 18 + r * 30, 8, 10);
        }
    }

    static void barrelStack(ShapeRenderer sr, float x, float y) {
        for (int i = 0; i < 3; i++) {
            float bx = x - 40 + i * 40, by = y + 22;
            sr.setColor(0.35f, 0.2f, 0.09f, 1); sr.circle(bx, by, 21, 16);
            sr.setColor(0.45f, 0.45f, 0.48f, 1); sr.circle(bx, by, 14, 14);
            sr.setColor(0.35f, 0.2f, 0.09f, 1); sr.circle(bx, by, 11, 14);
        }
        sr.setColor(0.35f, 0.2f, 0.09f, 1); sr.circle(x - 20, y + 60, 21, 16); sr.circle(x + 20, y + 60, 21, 16);
    }

    static void slitWindow(ShapeRenderer sr, float x, float y, float flash) {
        sr.setColor(0.2f, 0.18f, 0.16f, 1); sr.rect(x - 22, y - 4, 44, 110); sr.circle(x, y + 106, 22, 16);
        float l = 0.1f + flash * 0.8f;
        sr.setColor(l * 0.6f, l * 0.6f, l + 0.15f, 1); sr.rect(x - 14, y, 28, 104); sr.circle(x, y + 104, 14, 14);
    }

    static void rope(ShapeRenderer sr, float x, float y, float time) {
        float sway = MathUtils.sin(time * 1.5f + x) * 6;
        sr.setColor(0.6f, 0.5f, 0.3f, 1); sr.rectLine(x, y + House.FLOOR_H - 24, x + sway, y + 40, 4);
        sr.setColor(0.7f, 0.2f, 0.2f, 1); sr.rect(x + sway - 5, y + 40, 10, 24);
    }

    static void bells(ShapeRenderer sr, House h, float y, float swing) {
        for (int i = 0; i < 3; i++) {
            float bx = h.W * (0.25f + i * 0.25f), by = y + 170;
            float ox = swing * (i % 2 == 0 ? 1 : -1) * 22;
            sr.setColor(0.28f, 0.17f, 0.09f, 1); sr.rect(bx - 90, by + 70, 180, 14);
            sr.setColor(0.55f, 0.42f, 0.15f, 1);
            sr.triangle(bx - 60 + ox, by - 20, bx + 60 + ox, by - 20, bx + ox, by + 70);
            sr.rect(bx - 40 + ox * 0.8f, by - 10, 80, 60); sr.circle(bx + ox * 0.9f, by + 50, 40, 20);
            sr.setColor(0.75f, 0.6f, 0.25f, 1); sr.rect(bx - 62 + ox, by - 24, 124, 8);
            sr.setColor(0.3f, 0.22f, 0.1f, 1); sr.circle(bx + ox * 1.3f, by - 30, 10, 12);
        }
    }

    static void painting(ShapeRenderer sr, float x, float y, float lookX, float lookY) {
        sr.setColor(0.55f, 0.42f, 0.15f, 1); sr.rect(x - 44, y - 6, 88, 116);
        sr.setColor(0.13f, 0.1f, 0.08f, 1); sr.rect(x - 36, y + 2, 72, 100);
        sr.setColor(0.22f, 0.17f, 0.12f, 1);
        sr.circle(x, y + 62, 18, 16); sr.rect(x - 26, y + 2, 52, 42);
        float ex = MathUtils.clamp((lookX - x) / 300f, -1, 1) * 2.2f, ey = MathUtils.clamp((lookY - (y + 64)) / 300f, -1, 1) * 2f;
        sr.setColor(0.95f, 0.9f, 0.75f, 1); sr.circle(x - 7, y + 64, 4, 10); sr.circle(x + 7, y + 64, 4, 10);
        sr.setColor(0, 0, 0, 1); sr.circle(x - 7 + ex, y + 64 + ey, 2, 8); sr.circle(x + 7 + ex, y + 64 + ey, 2, 8);
    }

    /** Wall candle. lit 0 = blown out. */
    public static void sconce(ShapeRenderer sr, float x, float y, float time, float lit) {
        sr.setColor(0.55f, 0.42f, 0.15f, 1); sr.rect(x - 10, y - 4, 20, 6); sr.rect(x - 3, y - 20, 6, 18);
        sr.setColor(0.92f, 0.9f, 0.8f, 1); sr.rect(x - 4, y + 2, 8, 22);
        if (lit <= 0) return;
        float fl = (1 + MathUtils.sin(time * 17 + x) * 0.15f + MathUtils.sin(time * 9 + x * 2) * 0.1f) * lit;
        sr.setColor(1f, 0.75f, 0.3f, 0.12f); sr.circle(x, y + 30, 40 * fl, 20);
        sr.setColor(1f, 0.6f, 0.15f, 1); sr.ellipse(x - 4 * fl, y + 24, 8 * fl, 13 * fl);
        sr.setColor(1f, 0.95f, 0.6f, 1); sr.ellipse(x - 2 * fl, y + 25, 4 * fl, 7 * fl);
    }

    static void torch(ShapeRenderer sr, float x, float y, float time) {
        sr.setColor(0.3f, 0.18f, 0.08f, 1); sr.rect(x - 4, y - 30, 8, 40);
        sr.setColor(0.35f, 0.35f, 0.38f, 1); sr.rect(x - 9, y + 4, 18, 8);
        float fl = 1 + MathUtils.sin(time * 15 + x) * 0.2f;
        sr.setColor(1f, 0.5f, 0.1f, 0.9f); sr.triangle(x - 10 * fl, y + 12, x + 10 * fl, y + 12, x + MathUtils.sin(time * 8 + x) * 4, y + 44 * fl);
        sr.setColor(1f, 0.85f, 0.4f, 1); sr.triangle(x - 5, y + 12, x + 5, y + 12, x, y + 30 * fl);
    }

    // ---------------- props ----------------
    public static void door(ShapeRenderer sr, House.Door d, float y, int theme) {
        float x = d.x;
        boolean arch = theme == Night.CHURCH || theme == Night.TOWER;
        sr.setColor(0.1f, 0.06f, 0.04f, 1); sr.rect(x - 42, y, 84, 186);
        if (arch) sr.circle(x, y + 186, 42, 20);
        if (d.openT > 0) {
            sr.setColor(0.01f, 0.01f, 0.02f, 1); sr.rect(x - 36, y, 72, 178); if (arch) sr.circle(x, y + 178, 36, 20);
            sr.setColor(0.36f, 0.2f, 0.1f, 1); sr.rect(x + 30, y, 10, 178);
        } else {
            sr.setColor(0.38f, 0.22f, 0.11f, 1); sr.rect(x - 36, y, 72, 178);
            if (arch) sr.circle(x, y + 178, 36, 20);
            sr.setColor(0.3f, 0.17f, 0.08f, 1);
            sr.rect(x - 28, y + 100, 56, 66); sr.rect(x - 28, y + 12, 56, 78);
            if (theme == Night.BASEMENT) { sr.setColor(0.3f, 0.3f, 0.33f, 1); sr.rect(x - 36, y + 40, 72, 6); sr.rect(x - 36, y + 130, 72, 6); }
            sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.circle(x + 24, y + 92, 4, 10);
        }
        sr.setColor(0.55f, 0.42f, 0.15f, 1); sr.rect(x - 56, y + 230, 112, 26);
        sr.setColor(0.12f, 0.08f, 0.06f, 1); sr.rect(x - 53, y + 233, 106, 20);
    }

    public static void wardrobe(ShapeRenderer sr, House.Wardrobe w, float y, boolean occupied, float time, float peekDir, int theme) {
        float x = w.x;
        boolean booth = theme == Night.CHURCH;
        sr.setColor(booth ? 0.2f : 0.12f, booth ? 0.11f : 0.07f, 0.05f, 1); sr.rect(x - 54, y, 108, 216);
        sr.setColor(0.2f, 0.12f, 0.07f, 1); sr.rect(x - 60, y + 210, 120, 14);
        if (booth) { sr.circle(x, y + 224, 30, 16); sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.rect(x - 2, y + 238, 4, 30); sr.rect(x - 10, y + 254, 20, 4); }
        else sr.triangle(x - 40, y + 224, x + 40, y + 224, x, y + 246);
        if (w.openT > 0) {
            sr.setColor(0.02f, 0.02f, 0.03f, 1); sr.rect(x - 48, y + 6, 96, 200);
            sr.setColor(0.3f, 0.18f, 0.09f, 1); sr.rect(x - 70, y + 6, 22, 200); sr.rect(x + 48, y + 6, 22, 200);
            sr.setColor(0.6f, 0.6f, 0.65f, 1); sr.rect(x - 30, y + 180, 60, 3);
            return;
        }
        if (booth) {
            sr.setColor(0.5f, 0.06f, 0.1f, 1); sr.rect(x - 48, y + 6, 96, 200);
            sr.setColor(0.4f, 0.04f, 0.08f, 1); for (int i = 0; i < 6; i++) sr.rect(x - 44 + i * 16, y + 6, 4, 200);
            sr.setColor(0.25f, 0.15f, 0.07f, 1); sr.rect(x - 20, y + 140, 40, 40);
            sr.setColor(0.1f, 0.05f, 0.03f, 1); for (int i = 0; i < 4; i++) { sr.rect(x - 18 + i * 10, y + 142, 3, 36); sr.rect(x - 18, y + 144 + i * 10, 36, 3); }
        } else {
            sr.setColor(0.3f, 0.18f, 0.09f, 1); sr.rect(x - 48, y + 6, 46, 200); sr.rect(x + 2, y + 6, 46, 200);
            sr.setColor(0.24f, 0.14f, 0.07f, 1);
            sr.rect(x - 42, y + 110, 34, 86); sr.rect(x - 42, y + 16, 34, 84); sr.rect(x + 8, y + 110, 34, 86); sr.rect(x + 8, y + 16, 34, 84);
            sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.circle(x - 6, y + 108, 3, 8); sr.circle(x + 6, y + 108, 3, 8);
        }
        if (occupied) {
            sr.setColor(0.02f, 0.02f, 0.02f, 1); sr.rect(x - 3, y + 120, 6, 40);
            boolean blink = (time % 3f) < 0.12f;
            if (!blink) {
                sr.setColor(1, 1, 1, 1); sr.circle(x - 1, y + 146, 2.6f, 8); sr.circle(x + 1, y + 137, 2.6f, 8);
                sr.setColor(0, 0, 0, 1); sr.circle(x - 1 + peekDir, y + 146, 1.3f, 6); sr.circle(x + 1 + peekDir, y + 137, 1.3f, 6);
            }
        }
    }

    public static void pedestal(ShapeRenderer sr, House.Pedestal pd, float y, float time, boolean revealed) {
        float x = pd.x;
        if (pd.holy && revealed && pd.vase) {
            float g = 0.5f + 0.5f * MathUtils.sin(time * 4);
            sr.setColor(1f, 0.95f, 0.6f, 0.12f + 0.08f * g); sr.rect(x - 40, y, 80, 600);
            sr.setColor(1f, 0.97f, 0.75f, 0.15f); sr.rect(x - 18, y, 36, 600);
        }
        sr.setColor(0.7f, 0.68f, 0.66f, 1); sr.rect(x - 16, y, 32, 8); sr.rect(x - 9, y + 8, 18, 52); sr.rect(x - 18, y + 58, 36, 8);
        sr.setColor(0.55f, 0.53f, 0.52f, 1); sr.rect(x - 4, y + 10, 3, 46); sr.rect(x + 3, y + 10, 3, 46);
        if (pd.vase) vase(sr, x, y + 66, pd.color, 0, time, pd.holy && revealed, false);
    }

    /** Vase with flowers; (x,y) is the bottom centre. glow = holy, blessed = extra bright with a halo. */
    public static void vase(ShapeRenderer sr, float x, float y, int color, float spin, float time, boolean glow, boolean blessed) {
        if (glow) {
            float g = 0.5f + 0.5f * MathUtils.sin(time * (blessed ? 10 : 6));
            float big = blessed ? 1.6f : 1f;
            sr.setColor(1f, 0.9f, 0.4f, Math.min(1, (0.12f + 0.12f * g) * (blessed ? 1.5f : 1))); sr.circle(x, y + 22, (40 + 8 * g) * big, 24);
            sr.setColor(1f, 0.95f, 0.6f, 0.15f + 0.1f * g); sr.circle(x, y + 22, 26 * big, 20);
            if (blessed) halo(sr, x, y + 66, 16, 5, time, 1);
        }
        Color c = VASE[color % VASE.length];
        float wob = MathUtils.sin(spin) * 3;
        sr.setColor(0.2f, 0.55f, 0.2f, 1);
        sr.rect(x - 7 + wob, y + 30, 2, 18); sr.rect(x - 1, y + 30, 2, 24); sr.rect(x + 5 - wob, y + 30, 2, 16);
        Color p = PETAL[color % PETAL.length];
        sr.setColor(p); sr.circle(x - 6 + wob, y + 50, 5, 10); sr.circle(x, y + 56, 6, 10); sr.circle(x + 6 - wob, y + 47, 5, 10);
        sr.setColor(1, 0.95f, 0.5f, 1); sr.circle(x, y + 56, 2, 6);
        sr.setColor(c.r * 0.7f, c.g * 0.7f, c.b * 0.7f, 1); sr.circle(x, y + 13, 14, 16);
        sr.setColor(c); sr.circle(x - 1, y + 14, 12.5f, 16);
        sr.rect(x - 5, y + 22, 10, 10); sr.rect(x - 8, y + 30, 16, 4);
        sr.setColor(1, 1, 1, 0.35f); sr.ellipse(x - 8, y + 12, 4, 9);
    }

    public static void altar(ShapeRenderer sr, float x, float y, float time, float charge) {
        if (charge > 0) {
            sr.setColor(1f, 0.95f, 0.6f, 0.25f * charge); sr.rect(x - 60, y, 120, 700);
            sr.setColor(1f, 0.97f, 0.8f, 0.3f * charge); sr.rect(x - 25, y, 50, 700);
        }
        sr.setColor(0.35f, 0.22f, 0.12f, 1); sr.rect(x - 60, y, 120, 70);
        sr.setColor(0.95f, 0.95f, 0.92f, 1); sr.rect(x - 64, y + 56, 128, 18); sr.rect(x - 40, y + 20, 80, 40);
        sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.rect(x - 6, y + 32, 12, 18); sr.rect(x - 12, y + 40, 24, 5);
        sr.rect(x - 4, y + 74, 8, 70); sr.rect(x - 22, y + 118, 44, 8);
        for (int s = -1; s <= 1; s += 2) {
            sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.rect(x + s * 46 - 3, y + 74, 6, 30);
            sr.setColor(0.95f, 0.93f, 0.85f, 1); sr.rect(x + s * 46 - 4, y + 100, 8, 18);
            float fl = 1 + MathUtils.sin(time * 14 + s) * 0.15f;
            sr.setColor(1f, 0.75f, 0.3f, 0.15f); sr.circle(x + s * 46, y + 128, 26 * fl, 16);
            sr.setColor(1f, 0.6f, 0.15f, 1); sr.ellipse(x + s * 46 - 3 * fl, y + 118, 6 * fl, 11 * fl);
        }
    }

    public static void candelabra(ShapeRenderer sr, float x, float y, float time, boolean lit) {
        sr.setColor(0.8f, 0.65f, 0.22f, 1);
        sr.rect(x - 10, y, 20, 5); sr.rect(x - 2, y + 4, 4, 34); sr.rect(x - 20, y + 30, 40, 4);
        sr.rect(x - 20, y + 30, 4, 12); sr.rect(x + 16, y + 30, 4, 12); sr.rect(x - 2, y + 36, 4, 10);
        sr.setColor(0.95f, 0.93f, 0.85f, 1);
        sr.rect(x - 21, y + 42, 6, 12); sr.rect(x + 15, y + 42, 6, 12); sr.rect(x - 3, y + 46, 6, 14);
        if (!lit) return;
        for (float cx : new float[]{x - 18, x + 18, x}) {
            float top = cx == x ? y + 60 : y + 54;
            float fl = 1 + MathUtils.sin(time * 16 + cx) * 0.2f;
            sr.setColor(1f, 0.75f, 0.3f, 0.15f); sr.circle(cx, top + 6, 14 * fl, 12);
            sr.setColor(1f, 0.6f, 0.15f, 1); sr.ellipse(cx - 2.5f * fl, top, 5 * fl, 9 * fl);
        }
    }

    public static void stand(ShapeRenderer sr, House.Stand st, float y, float time) {
        float x = st.x;
        sr.setColor(0.25f, 0.15f, 0.08f, 1); sr.rect(x - 22, y, 6, 50); sr.rect(x + 16, y, 6, 50); sr.rect(x - 26, y + 48, 52, 8);
        if (st.has) candelabra(sr, x, y + 56, time, true);
    }

    public static void clue(ShapeRenderer sr, House.Clue c, float y, float time) {
        float by = y + 70 + MathUtils.sin(time * 3 + c.x) * 8;
        sr.setColor(1f, 0.95f, 0.6f, 0.12f + 0.06f * MathUtils.sin(time * 5)); sr.circle(c.x, by + 14, 34, 20);
        sr.setColor(0.92f, 0.85f, 0.65f, 1); sr.rect(c.x - 14, by, 28, 30);
        sr.setColor(0.75f, 0.65f, 0.45f, 1); sr.circle(c.x - 14, by + 15, 5, 8); sr.circle(c.x + 14, by + 15, 5, 8);
        sr.setColor(0.4f, 0.3f, 0.2f, 1); for (int i = 0; i < 4; i++) sr.rect(c.x - 9, by + 6 + i * 6, 18 - (i % 2) * 6, 2);
        sr.setColor(0.7f, 0.1f, 0.1f, 1); sr.circle(c.x, by + 2, 4, 8);
    }

    public static void book(ShapeRenderer sr, House.Book b, float y, float time) {
        float wob = MathUtils.sin(time * 30) * 4;
        sr.setColor(0.45f, 0.08f, 0.08f, 1); sr.rect(b.x - 12, y + House.BOOK_Y - 8 + wob * 0.3f, 24, 16);
        sr.setColor(0.95f, 0.92f, 0.8f, 1); sr.rect(b.x - 10, y + House.BOOK_Y - 6, 20, 2);
        sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.rect(b.x - 1.5f, y + House.BOOK_Y - 5, 3, 10); sr.rect(b.x - 5, y + House.BOOK_Y + 1, 10, 3);
    }

    public static void barrel(ShapeRenderer sr, House.Barrel b, float y) {
        float cx = b.x, cy = y + 23;
        sr.setColor(0.38f, 0.22f, 0.1f, 1); sr.circle(cx, cy, 23, 18);
        sr.setColor(0.3f, 0.17f, 0.07f, 1);
        for (int i = 0; i < 4; i++) { float a = -b.rot + i * MathUtils.PI / 4; sr.rectLine(cx - MathUtils.cos(a) * 21, cy - MathUtils.sin(a) * 21, cx + MathUtils.cos(a) * 21, cy + MathUtils.sin(a) * 21, 2); }
        sr.setColor(0.5f, 0.5f, 0.55f, 1); sr.circle(cx, cy, 8, 10);
        sr.setColor(0.38f, 0.22f, 0.1f, 1); sr.circle(cx, cy, 5, 8);
    }

    /** Rosary: a line of beads from his hand to your waist. */
    public static void rosaryLine(ShapeRenderer sr, float x0, float y0, float x1, float y1) {
        int n = (int) (Math.abs(x1 - x0) / 14) + 2;
        for (int i = 0; i <= n; i++) {
            float k = i / (float) n;
            float sag = MathUtils.sin(k * MathUtils.PI) * -10;
            sr.setColor(0.8f, 0.78f, 0.7f, 1); sr.circle(MathUtils.lerp(x0, x1, k), MathUtils.lerp(y0, y1, k) + sag, 2.6f, 6);
        }
    }

    public static void ropeLoop(ShapeRenderer sr, float x, float y, float time) {
        for (int i = 0; i < 12; i++) {
            float a = i / 12f * MathUtils.PI2 + time * 14;
            sr.setColor(0.8f, 0.78f, 0.7f, 1); sr.circle(x + MathUtils.cos(a) * 16, y + MathUtils.sin(a) * 10, 2.6f, 6);
        }
        sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.rect(x - 2, y - 18, 4, 10); sr.rect(x - 5, y - 13, 10, 3);
    }

    // ---------------- St Francis ----------------
    public static void francis(ShapeRenderer sr, House.Francis f, float y, float time, float lookX, float lookY, boolean yelling, boolean headless, boolean rage) {
        float x = f.x; int s = f.facing;
        switch (f.state) {
            case LUNGE, FACEPLANT -> { francisFlat(sr, f, y, time, f.state == House.FState.FACEPLANT); return; }
            case KO -> { francisKO(sr, f, y, time); return; }
            case DOOR -> { if (f.t > 0.2f) return; }
            default -> { }
        }
        boolean windup = f.state == House.FState.WINDUP, stunned = f.state == House.FState.STUNNED;
        boolean lassoing = f.state == House.FState.LASSO_WIND || f.state == House.FState.LASSO_THROW || f.state == House.FState.REEL;
        float bob = f.state == House.FState.CHASE ? Math.abs(MathUtils.sin(f.walkT * 12)) * 5 : 0;
        float crouch = windup ? 18 : 0;
        float lean = stunned ? MathUtils.sin(time * 5) * 6 : f.state == House.FState.REEL ? -s * 8 : 0;
        float by = y + bob - crouch;
        if (rage) { sr.setColor(1f, 0.2f, 0.1f, 0.15f + 0.08f * MathUtils.sin(time * 12)); sr.circle(x, by + 90, 110, 24); }
        float step = f.state == House.FState.CHASE ? MathUtils.sin(f.walkT * 12) * 12 : 0;
        sr.setColor(0.25f, 0.15f, 0.08f, 1); sr.rect(x - 18 + step, y, 18, 6); sr.rect(x + 2 - step, y, 18, 6);
        sr.setColor(0.9f, 0.72f, 0.56f, 1); sr.rect(x - 14 + step, y + 5, 10, 6); sr.rect(x + 6 - step, y + 5, 10, 6);
        sr.setColor(0.4f, 0.25f, 0.13f, 1);
        sr.triangle(x - 40 + lean, by + 8, x + 40 + lean, by + 8, x + lean, by + 120);
        sr.rect(x - 28 + lean, by + 8, 56, 118);
        sr.setColor(0.33f, 0.2f, 0.1f, 1); sr.rect(x - 2 + lean, by + 12, 4, 100);
        sr.setColor(0.9f, 0.85f, 0.7f, 1); sr.rect(x - 29 + lean, by + 76, 58, 5);
        sr.rect(x - 14 * s + lean, by + 30, 3, 48);
        sr.circle(x - 13 * s + lean, by + 60, 3, 8); sr.circle(x - 13 * s + lean, by + 44, 3, 8); sr.circle(x - 13 * s + lean, by + 30, 3, 8);
        sr.setColor(0.33f, 0.2f, 0.1f, 1); sr.circle(x - 6 * s + lean, by + 128, 26, 18);
        float reach = windup ? 10 : lassoing ? 30 : 36 + MathUtils.sin(time * 9) * 8;
        float armY = by + (windup ? 90 : lassoing ? 118 : 104);
        sr.setColor(0.4f, 0.25f, 0.13f, 1);
        sr.rect(x + lean + (s > 0 ? 0 : -reach - 10), armY, reach + 10, 16);
        sr.rect(x + lean + (s > 0 ? 0 : -reach - 4), armY - 14, reach + 4, 14);
        sr.setColor(0.9f, 0.72f, 0.56f, 1);
        sr.circle(x + lean + s * (reach + 12), armY + 8, 8, 10); sr.circle(x + lean + s * (reach + 6), armY - 7, 7, 10);
        handX = x + lean + s * (reach + 12); handY = armY + 8;
        if (f.state == House.FState.LASSO_WIND) ropeLoop(sr, handX, armY + 40, time);
        sr.setColor(0.75f, 0.72f, 0.65f, 1);
        if (!lassoing) for (int i = 0; i < 7; i++) sr.circle(x + lean + MathUtils.sin(i * 0.7f) * 12, by + 118 - i * 5, 2, 6);
        sr.setColor(0.85f, 0.7f, 0.25f, 1); sr.rect(x + lean - 1, by + 76, 2, 10); sr.rect(x + lean - 4, by + 82, 8, 2);
        float hx = x + lean + s * 4, hy = by + 148;
        headX = hx; headY = hy;
        if (headless) return;
        friarHead(sr, hx, hy, s, time, lookX, lookY, yelling || windup, windup || rage, stunned, 1);
    }

    public static float handX, handY;

    /** The friar head (also the mask that comes off in the unmask scene). k = scale. */
    public static void friarHead(ShapeRenderer sr, float hx, float hy, int s, float time, float lookX, float lookY, boolean mouthOpen, boolean angry, boolean stunned, float k) {
        sr.setColor(0.35f, 0.22f, 0.12f, 1); sr.circle(hx, hy - 2 * k, 23 * k, 20);
        sr.setColor(0.9f, 0.72f, 0.56f, 1); sr.circle(hx, hy + 2 * k, 21 * k, 20);
        sr.setColor(0.97f, 0.82f, 0.66f, 1); sr.circle(hx - 4 * k, hy + 12 * k, 8 * k, 12);
        sr.setColor(0.6f, 0.58f, 0.55f, 1);
        sr.triangle(hx - 18 * k, hy - 6 * k, hx + 18 * k, hy - 6 * k, hx + s * 4 * k, hy - 34 * k);
        float ex = MathUtils.clamp((lookX - hx) / 200f, -1, 1) * 2.5f * k, ey = MathUtils.clamp((lookY - hy) / 200f, -1, 1) * 2f * k;
        if (stunned) {
            sr.setColor(0, 0, 0, 1);
            for (int i = 0; i < 6; i++) { float a = time * 12 + i; sr.circle(hx + (-7 + MathUtils.cos(a) * i * 0.8f) * k, hy + (4 + MathUtils.sin(a) * i * 0.8f) * k, 1.2f * k, 6); sr.circle(hx + (9 + MathUtils.cos(a) * i * 0.8f) * k, hy + (4 + MathUtils.sin(a) * i * 0.8f) * k, 1.2f * k, 6); }
        } else {
            sr.setColor(1, 1, 1, 1); sr.circle(hx + (-7 + s * 2) * k, hy + 4 * k, 6.5f * k, 12); sr.circle(hx + (9 + s * 2) * k, hy + 4 * k, 5.5f * k, 12);
            sr.setColor(0.6f, 0.1f, 0.1f, 1); sr.circle(hx + (-7 + s * 2) * k + ex, hy + 4 * k + ey, 3 * k, 8); sr.circle(hx + (9 + s * 2) * k + ex, hy + 4 * k + ey, 2.6f * k, 8);
            sr.setColor(0, 0, 0, 1); sr.circle(hx + (-7 + s * 2) * k + ex, hy + 4 * k + ey, 1.4f * k, 6); sr.circle(hx + (9 + s * 2) * k + ex, hy + 4 * k + ey, 1.2f * k, 6);
            sr.setColor(0.35f, 0.22f, 0.12f, 1);
            sr.rect(hx + (-14 + s * 2) * k, hy + (12 + (angry ? -2 : 3)) * k, 12 * k, 3 * k); sr.rect(hx + (3 + s * 2) * k, hy + (11 + (angry ? -2 : 4)) * k, 12 * k, 3 * k);
        }
        if (mouthOpen) { sr.setColor(0.35f, 0.05f, 0.05f, 1); sr.ellipse(hx + (-7 + s * 3) * k, hy - 16 * k, 14 * k, (12 + MathUtils.sin(time * 25) * 3) * k); sr.setColor(1, 1, 1, 1); sr.rect(hx + (-5 + s * 3) * k, hy - 6 * k, 10 * k, 2 * k); }
        else { sr.setColor(0.35f, 0.05f, 0.05f, 1); sr.rect(hx + (-5 + s * 3) * k, hy - 10 * k, 10 * k, 3 * k); }
        halo(sr, hx, hy + 32 * k, 20 * k, 6 * k, time, 1);
        if (stunned) stars(sr, hx, hy + 30 * k, time, 4);
    }

    static void francisFlat(ShapeRenderer sr, House.Francis f, float y, float time, boolean planted) {
        float x = f.x; int s = f.facing;
        float by = y + (planted ? 0 : 26);
        sr.setColor(0.4f, 0.25f, 0.13f, 1); sr.rect(x - 62, by + 4, 110, 36);
        sr.triangle(x - s * 62, by + 4, x - s * 62, by + 40, x - s * 90, by + 22);
        sr.setColor(0.9f, 0.85f, 0.7f, 1); sr.rect(x - 4, by + 4, 5, 36);
        sr.setColor(0.25f, 0.15f, 0.08f, 1); sr.rect(x - s * 92 - 4, by + (planted ? 26 : 10), 10, 18);
        sr.setColor(0.4f, 0.25f, 0.13f, 1); sr.rect(x + (s > 0 ? 40 : -88), by + 28, 48, 12);
        sr.setColor(0.9f, 0.72f, 0.56f, 1); sr.circle(x + s * 92, by + 34, 8, 10);
        float hx = x + s * 58, hy = by + 22;
        sr.setColor(0.35f, 0.22f, 0.12f, 1); sr.circle(hx, hy, 20, 18);
        sr.setColor(0.9f, 0.72f, 0.56f, 1); sr.circle(hx + s * 3, hy, 18, 18);
        sr.setColor(0.6f, 0.58f, 0.55f, 1); sr.triangle(hx, hy - 12, hx + s * 26, hy - 8, hx + s * 10, hy - 22);
        if (planted) { stars(sr, hx, hy + 28, time, 3); sr.setColor(0.95f, 0.9f, 0.8f, 0.5f); sr.circle(hx + s * 22, y + 4, 10, 10); }
        halo(sr, hx - s * 14, hy + 16, 16, 5, time, planted ? 0.6f : 1);
        headX = hx; headY = hy;
    }

    static void francisKO(ShapeRenderer sr, House.Francis f, float y, float time) {
        float x = f.x;
        float a = Math.min(1, f.t / 0.6f);
        sr.setColor(1f, 0.95f, 0.6f, 0.18f * a); sr.rect(x - 70, y, 140, 2000);
        sr.setColor(1f, 0.97f, 0.75f, 0.22f * a); sr.rect(x - 35, y, 70, 2000);
        sr.setColor(0.4f, 0.25f, 0.13f, 1); sr.rect(x - 60, y + 4, 110, 34);
        sr.setColor(0.25f, 0.15f, 0.08f, 1); sr.rect(x + 50, y + 30, 10, 16); sr.rect(x + 50, y + 4, 10, 14);
        sr.setColor(0.9f, 0.85f, 0.7f, 1); sr.rect(x - 4, y + 4, 5, 34);
        float hx = x - 70, hy = y + 24;
        sr.setColor(0.9f, 0.72f, 0.56f, 1); sr.circle(hx, hy, 19, 18);
        sr.setColor(0.6f, 0.58f, 0.55f, 1); sr.triangle(hx - 4, hy - 16, hx + 14, hy - 10, hx + 4, hy - 30);
        sr.setColor(0, 0, 0, 1);
        for (int e = -1; e <= 1; e += 2) { sr.rectLine(hx - 4 + e * 7 - 3, hy + 4 - 3, hx - 4 + e * 7 + 3, hy + 4 + 3, 2); sr.rectLine(hx - 4 + e * 7 - 3, hy + 4 + 3, hx - 4 + e * 7 + 3, hy + 4 - 3, 2); }
        halo(sr, hx - 30, y + 6, 16, 5, time, 1);
        headX = hx; headY = hy;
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

    // ---------------- the hero (body only; the photo head is drawn by the batch) ----------------
    /** Fills out = {cx, bottomY, width, height} for the head. */
    public static float[] player(ShapeRenderer sr, House.Player p, float y, float time, boolean scared, float[] out) {
        float x = p.x; int s = p.facing; float by = y + p.jumpY;
        boolean air = !p.grounded();
        float run = p.runT > 0 ? p.runT : 0;
        float swing = MathUtils.sin(run * (p.screamT > 0 ? 26 : 16));
        if (p.ducking) {
            sr.setColor(0.2f, 0.25f, 0.42f, 1); sr.rect(x - s * 34 - 8, by, 30, 14); sr.rect(x - s * 10 - 8, by, 16, 18);
            sr.setColor(0.55f, 0.57f, 0.6f, 1); sr.rect(x - 30, by + 12, 60, 26);
            sr.setColor(SKIN_R, SKIN_G, SKIN_B, 1); sr.rect(x + s * 18 - 4, by, 8, 16); sr.rect(x + s * 26 - 4, by, 8, 14);
            out[0] = x + s * 34; out[1] = by + 6; out[2] = 44; out[3] = 64;
            return out;
        }
        sr.setColor(0.2f, 0.25f, 0.42f, 1);
        if (air) { sr.rect(x - 14, by + 18, 12, 26); sr.rect(x + 2, by + 24, 12, 22); }
        else if (p.lassoed) { sr.rect(x - 16, by + 4, 12, 40); sr.rect(x + 4, by + 4, 12, 40); }
        else { sr.rect(x - 13 + swing * 10, by + 4, 12, 40); sr.rect(x + 1 - swing * 10, by + 4, 12, 40); }
        sr.setColor(0.95f, 0.95f, 0.95f, 1);
        if (air) { sr.rect(x - 16, by + 14, 16, 7); sr.rect(x, by + 20, 16, 7); }
        else { sr.rect(x - 15 + swing * 10, by, 16, 7); sr.rect(x - 1 - swing * 10, by, 16, 7); }
        sr.setColor(0.5f, 0.52f, 0.55f, 1); sr.rect(x - 23, by + 40, 46, 56);
        sr.setColor(0.45f, 0.47f, 0.5f, 1); sr.rect(x + s * 6 - 6, by + 72, 12, 10);
        sr.setColor(SKIN_R, SKIN_G, SKIN_B, 1);
        if (p.chargeT > 0) {
            sr.rect(x - 14, by + 90, 9, 40); sr.rect(x + 5, by + 90, 9, 40);
        } else if (p.holding) {
            sr.rect(x + s * 36 - 5, by + 74, 10, 30); sr.rect(x + s * 26 - 5, by + 74, 14, 10);
            sr.rect(x - s * 22 - 5, by + 50, 10, 34);
        } else if (scared || p.screamT > 0 || p.lassoed) {
            float fl = MathUtils.sin(time * 30) * 8;
            sr.rect(x - 30, by + 80 + fl, 9, 40); sr.rect(x + 21, by + 80 - fl, 9, 40);
        } else {
            sr.rect(x - 30, by + 50 - swing * 4, 9, 38); sr.rect(x + 21, by + 50 + swing * 4, 9, 38);
        }
        sr.setColor(0.5f, 0.52f, 0.55f, 1); sr.rect(x - 30, by + 82, 14, 14); sr.rect(x + 16, by + 82, 14, 14);
        float jit = scared || p.lassoed ? MathUtils.sin(time * 60) * 2 : 0;
        out[0] = x + jit; out[1] = by + 88; out[2] = 66; out[3] = 96;
        return out;
    }

    /** Candelabra in the off hand, or mid-swing in front with a swoosh. */
    public static void heldCandelabra(ShapeRenderer sr, House.Player p, float y, float time) {
        float by = y + p.jumpY; int s = p.facing;
        if (p.swingT > 0) {
            float k = 1 - p.swingT / 0.3f;
            float ang = MathUtils.lerp(110, -30, k);
            float cx = p.x + s * 20 + s * MathUtils.cosDeg(ang) * 60, cy = by + 80 + MathUtils.sinDeg(ang) * 60;
            sr.setColor(1, 1, 1, 0.35f * (1 - k));
            sr.triangle(p.x + s * 20, by + 80, p.x + s * 20 + s * MathUtils.cosDeg(110) * 90, by + 80 + MathUtils.sinDeg(110) * 90, cx + s * 30, cy);
            candelabra(sr, cx - 2, cy - 30, time, true);
            return;
        }
        if (p.ducking) return;
        candelabra(sr, p.x - s * 34, by + 52, time, true);
    }

    /** The Holy Ghost: a glowing bedsheet ghost with a halo and little dove wings. */
    public static void ghost(ShapeRenderer sr, float x, float y, float time, float alpha, float scale) {
        sr.setColor(1f, 0.95f, 0.6f, 0.15f * alpha); sr.circle(x, y + 30 * scale, 70 * scale, 24);
        sr.setColor(1f, 1f, 1f, 0.95f * alpha);
        sr.circle(x, y + 40 * scale, 28 * scale, 20);
        sr.rect(x - 28 * scale, y, 56 * scale, 40 * scale);
        for (int i = 0; i < 4; i++) { float wx = x - 21 * scale + i * 14 * scale; sr.circle(wx, y + MathUtils.sin(time * 10 + i) * 3 * scale, 7 * scale, 10); }
        sr.setColor(0.1f, 0.1f, 0.2f, alpha); sr.ellipse(x - 13 * scale, y + 40 * scale, 8 * scale, 12 * scale); sr.ellipse(x + 5 * scale, y + 40 * scale, 8 * scale, 12 * scale);
        sr.ellipse(x - 5 * scale, y + 22 * scale, 10 * scale, 8 * scale);
        halo(sr, x, y + 76 * scale, 22 * scale, 6 * scale, time, alpha);
        sr.setColor(1, 1, 1, 0.9f * alpha);
        float flap = MathUtils.sin(time * 14) * 10 * scale;
        sr.triangle(x - 26 * scale, y + 34 * scale, x - 60 * scale, y + 50 * scale + flap, x - 30 * scale, y + 18 * scale);
        sr.triangle(x + 26 * scale, y + 34 * scale, x + 60 * scale, y + 50 * scale + flap, x + 30 * scale, y + 18 * scale);
    }

    // ---------------- intro exterior ----------------
    public static void exterior(ShapeRenderer sr, float W, float H, float time, float flash, float carX, boolean stopped) {
        for (int i = 0; i < 12; i++) { float k = i / 12f; sr.setColor(Math.min(1, 0.03f + 0.04f * k + flash * 0.5f), Math.min(1, 0.02f + 0.03f * k + flash * 0.5f), Math.min(1, 0.08f + 0.06f * k + flash * 0.6f), 1); sr.rect(0, H - (i + 1) * H / 12f, W, H / 12f + 1); }
        sr.setColor(0.95f, 0.95f, 0.85f, 1); sr.circle(W * 0.82f, H * 0.8f, 40, 30);
        sr.setColor(0.08f, 0.06f, 0.14f, 0.85f); sr.ellipse(W * 0.72f + MathUtils.sin(time * 0.3f) * 30, H * 0.76f, 220, 50);
        sr.setColor(0.06f, 0.05f, 0.08f, 1); sr.ellipse(-W * 0.2f, 40, W * 1.4f, 300);
        float hx = W * 0.52f, hy = 190;
        sr.setColor(0.04f, 0.03f, 0.06f, 1);
        sr.rect(hx, hy, 380, 260); sr.triangle(hx - 30, hy + 260, hx + 410, hy + 260, hx + 190, hy + 400);
        sr.rect(hx + 300, hy + 200, 70, 300); sr.triangle(hx + 285, hy + 500, hx + 385, hy + 500, hx + 335, hy + 600);
        sr.rect(hx + 60, hy + 300, 26, 80);
        for (int i = 0; i < 4; i++) {
            boolean lit = i != 2 || MathUtils.sin(time * 9) > 0.2f;
            sr.setColor(lit ? 0.95f : 0.2f, lit ? 0.75f : 0.15f, lit ? 0.3f : 0.1f, 1);
            sr.rect(hx + 30 + i * 85, hy + 150, 36, 50);
        }
        sr.setColor(0.95f, 0.75f, 0.3f, 1); sr.rect(hx + 322, hy + 420, 24, 34);
        sr.setColor(0.2f, 0.12f, 0.06f, 1); sr.rect(hx + 165, hy, 50, 90);
        sr.setColor(0.03f, 0.02f, 0.04f, 1);
        float tx = W * 0.2f;
        sr.rectLine(tx, 120, tx + 10, 420, 18); sr.rectLine(tx + 6, 330, tx - 80, 420, 8); sr.rectLine(tx + 8, 380, tx + 90, 460, 7); sr.rectLine(tx - 50, 400, tx - 90, 380, 4);
        sr.setColor(0.09f, 0.08f, 0.1f, 1); sr.rect(0, 60, W, 70);
        sr.setColor(0.6f, 0.55f, 0.3f, 0.5f); for (float x = 0; x < W; x += 120) sr.rect(x, 94, 60, 4);
        sr.setColor(0.02f, 0.02f, 0.03f, 1); for (float x = 0; x < W; x += 28) { if (x > hx + 140 && x < hx + 240) continue; sr.rect(x, 130, 5, 60); sr.triangle(x - 4, 190, x + 9, 190, x + 2.5f, 202); }
        sr.rect(0, 160, hx + 140, 4); sr.rect(hx + 240, 160, W, 4);
        car(sr, carX, 80, time, stopped);
    }

    public static void car(ShapeRenderer sr, float x, float y, float time, boolean stopped) {
        float bounce = stopped ? 0 : MathUtils.sin(time * 30) * 1.5f;
        if (!stopped) { sr.setColor(1f, 0.95f, 0.7f, 0.12f); sr.triangle(x + 150, y + 40, x + 520, y + 110, x + 520, y - 20); }
        sr.setColor(0.45f, 0.1f, 0.1f, 1); sr.rect(x, y + 18 + bounce, 160, 38);
        sr.rect(x + 30, y + 54 + bounce, 86, 30);
        sr.setColor(0.6f, 0.75f, 0.85f, 1); sr.rect(x + 38, y + 58 + bounce, 32, 22); sr.rect(x + 76, y + 58 + bounce, 32, 22);
        sr.setColor(1f, 0.95f, 0.6f, 1); sr.rect(x + 152, y + 36 + bounce, 8, 10);
        sr.setColor(0.8f, 0.1f, 0.1f, 1); sr.rect(x, y + 36 + bounce, 6, 10);
        float rot = stopped ? 0 : time * 20;
        for (float wx : new float[]{x + 34, x + 126}) {
            sr.setColor(0.05f, 0.05f, 0.05f, 1); sr.circle(wx, y + 16, 17, 16);
            sr.setColor(0.6f, 0.6f, 0.62f, 1); sr.circle(wx, y + 16, 7, 10);
            sr.setColor(0.2f, 0.2f, 0.2f, 1); sr.rectLine(wx, y + 16, wx + MathUtils.cos(rot) * 7, y + 16 + MathUtils.sin(rot) * 7, 2);
        }
        if (stopped) {
            for (int i = 0; i < 5; i++) {
                float k = ((time * 0.7f + i * 0.2f) % 1f);
                sr.setColor(0.6f, 0.6f, 0.62f, 0.5f * (1 - k)); sr.circle(x + 150 + k * 30, y + 60 + k * 120, 10 + k * 26, 14);
            }
        }
    }

    public static void rain(ShapeRenderer sr, float x0, float y0, float W, float H, float time) {
        sr.setColor(0.6f, 0.65f, 0.8f, 0.35f);
        for (int i = 0; i < 160; i++) {
            float rx = x0 + ((i * 97.3f + time * 300) % W), ry = y0 + H - ((i * 53.7f + time * 1400) % H);
            sr.rectLine(rx, ry, rx - 6, ry - 22, 1.5f);
        }
    }

    public static void bigDoor(ShapeRenderer sr, float cx, float y, float open) {
        sr.setColor(0.06f, 0.04f, 0.04f, 1); sr.rect(cx - 170, y, 340, 500); sr.circle(cx, y + 500, 170, 30);
        sr.setColor(0.01f, 0.01f, 0.02f, 1); sr.rect(cx - 150, y, 300, 480); sr.circle(cx, y + 480, 150, 30);
        float w = 150 * (1 - open);
        sr.setColor(0.36f, 0.2f, 0.1f, 1); sr.rect(cx - 150, y, w, 480); sr.rect(cx + 150 - w, y, w, 480);
        sr.setColor(0.28f, 0.15f, 0.07f, 1);
        if (w > 30) { sr.rect(cx - 130, y + 40, w - 40, 160); sr.rect(cx - 130, y + 240, w - 40, 200); sr.rect(cx + 170 - w, y + 40, w - 40, 160); sr.rect(cx + 170 - w, y + 240, w - 40, 200); }
        sr.setColor(0.85f, 0.7f, 0.25f, 1); if (w > 20) { sr.circle(cx - 150 + w - 16, y + 230, 9, 12); sr.circle(cx + 150 - w + 16, y + 230, 9, 12); }
    }
}
