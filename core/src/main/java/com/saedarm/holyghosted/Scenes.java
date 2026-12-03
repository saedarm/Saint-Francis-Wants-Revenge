package com.saedarm.holyghosted;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import java.util.Arrays;

/** The two cutscenes: the stormy-night intro and the Scooby-Doo unmask. Scripted on a timer. */
class Scenes {
    final HolyGhosted g;
    float t;
    final boolean[] cue = new boolean[64];
    House cut, uh;
    final Matrix4 m = new Matrix4(), ident = new Matrix4();
    final float[] head = new float[4];

    Scenes(HolyGhosted g) { this.g = g; }

    boolean once(int i, float at) { if (t >= at && !cue[i]) { cue[i] = true; return true; } return false; }

    boolean anyKey() { return Gdx.input.isKeyJustPressed(Keys.ANY_KEY) || Gdx.input.justTouched(); }

    static float clamp01(float v) { return MathUtils.clamp(v, 0, 1); }

    // ===================== INTRO =====================
    void startIntro() {
        t = 0; Arrays.fill(cue, false);
        cut = new House(Night.story(1), 4242);
        for (House.Clue c : cut.clues) c.taken = true;
        cut.f.floor = 0; cut.f.x = -9999; cut.f.state = House.FState.CHASE;
        cut.p.floor = 0;
        g.parts.clear(); g.floaters.clear(); g.flash = 0; g.shake = 0; g.ghostMode = 0; g.lightningT = 999;
        Draw.candleLit = 1;
    }

    /** Returns true when the intro is over (or skipped). */
    boolean intro(float dt) {
        t += dt;
        g.lightningT = 999;
        g.tickFx(dt, false);
        if (t > 0.6f && anyKey()) { Draw.candleLit = 1; g.sfx.stop("rain"); g.sfx.stop("engine"); return true; }
        float W = g.uiVp.getWorldWidth(), H = g.uiVp.getWorldHeight();
        if (once(0, 0)) { g.sfx.play("engine", 0.9f, 0); g.sfx.loop("rain", 0.5f); }
        if (once(1, 1.3f)) { g.flash = 0.7f; g.sfx.play("thunder", 0.6f, 0); }

        if (t < 5.5f) sceneExterior(W, H);
        else if (t < 9.2f) sceneDoor(W, H);
        else if (t < 14.2f) sceneHall(W, H, dt);
        else if (t < 17.2f) sceneCloseUp(true, W, H);
        else if (t < 19.3f) sceneCloseUp(false, W, H);
        else sceneTitle(W, H);
        return t > 24.4f;
    }

    void sceneExterior(float W, float H) {
        float carX = t < 2.5f ? MathUtils.lerp(-220, 360, 1 - (1 - clamp01(t / 2.5f)) * (1 - clamp01(t / 2.5f))) : 360;
        float doorX = W * 0.52f + 190;
        g.uiVp.apply();
        begin(g.uiCam.combined);
        Draw.exterior(g.sr, W, H, g.time, g.flash, carX, t >= 2.5f);
        g.sr.end();
        if (t > 3.0f) {
            float k = clamp01((t - 3.2f) / 2.1f);
            House.Player hero = cut.p;
            hero.x = 0; hero.facing = 1; hero.jumpY = 0; hero.runT = k < 1 ? t : 0;
            drawHeroScaled(MathUtils.lerp(carX + 110, doorX, k), 96, 0.45f, false);
        }
        begin(g.uiCam.combined);
        Draw.rain(g.sr, 0, 0, W, H, g.time);
        g.sr.end();
        caption("Your car just died. The only light for miles is up the hill.", 0.6f, 5.2f, W);
    }

    void sceneDoor(float W, float H) {
        g.uiVp.apply();
        float open = t < 7.4f ? 0 : clamp01((t - 7.4f) / 0.9f);
        begin(g.uiCam.combined);
        g.sr.setColor(0.13f, 0.12f, 0.15f, 1); g.sr.rect(0, 0, W, H);
        g.sr.setColor(0.1f, 0.09f, 0.12f, 1);
        for (int r = 0; r < 18; r++) for (float x = (r % 2) * 40; x < W; x += 80) g.sr.rect(x, r * 40, 76, 36);
        g.sr.setColor(0.08f, 0.06f, 0.06f, 1); g.sr.rect(0, 0, W, 40);
        Draw.bigDoor(g.sr, W / 2, 40, open);
        float fl = 1 + MathUtils.sin(g.time * 11) * 0.1f;
        g.sr.setColor(1f, 0.75f, 0.35f, 0.12f); g.sr.circle(W / 2 - 300, 470, 90 * fl, 24);
        g.sr.setColor(0.2f, 0.2f, 0.22f, 1); g.sr.rect(W / 2 - 312, 420, 24, 40);
        g.sr.setColor(1f, 0.8f, 0.4f, 1); g.sr.rect(W / 2 - 306, 428, 12, 24);
        g.sr.end();
        House.Player hero = cut.p;
        float walk = clamp01((t - 8.3f) / 0.7f);
        hero.x = 0; hero.facing = 1; hero.runT = walk > 0 && walk < 1 ? t : 0;
        drawHeroScaled(MathUtils.lerp(W / 2 - 290, W / 2, walk), 40, 1f, false);
        begin(g.uiCam.combined);
        Draw.rain(g.sr, 0, 0, W * 0.25f, H, g.time); Draw.rain(g.sr, W * 0.75f, 0, W * 0.25f, H, g.time);
        float fade = clamp01((t - 8.6f) / 0.5f);
        if (fade > 0) { g.sr.setColor(0, 0, 0, fade); g.sr.rect(0, 0, W, H); }
        g.sr.end();
        if (once(2, 5.9f)) g.sfx.play("knock", 1, 0);
        if (once(3, 7.4f)) g.sfx.play("door", 1, 0);
        if (once(13, 6.6f)) g.sfx.play("hero_hello", 1, 0);
        if (t > 5.9f && t < 7.3f) {
            float j = MathUtils.sin(g.time * 50) * 3;
            text(g.f46, "KNOCK  KNOCK  KNOCK", W / 2 + j, H - 60, new Color(1f, 0.9f, 0.6f, 1));
        }
        if (t > 6.6f && t < 7.9f) uiBubble("Hello? My car died...", W / 2 - 290, 290, g.f26, Color.WHITE, new Color(0.1f, 0.1f, 0.3f, 1));
    }

    void sceneHall(float W, float H, float dt) {
        if (once(4, 9.2f)) { g.sfx.stop("rain"); g.sfx.play("door", 0.6f, 0); }
        House.Player hero = cut.p;
        float k = clamp01((t - 9.2f) / 2.3f);
        hero.x = MathUtils.lerp(380, 700, k); hero.runT = k < 1 ? t : 0; hero.facing = t > 13.6f ? -1 : 1;
        if (once(5, 11.3f)) { Draw.candleLit = 0; g.sfx.play("candle_out", 1, 0); for (int i = 0; i < 6; i++) g.dust(Draw.decoStart(0) + 175 + MathUtils.random(-6, 6), 180, 2); }
        if (once(6, 12.2f)) { g.flash = 1; g.sfx.play("thunder", 1, 0); g.shake = 4; }
        if (once(7, 12.9f)) { g.flash = 1; g.sfx.play("stinger", 1, 0); g.shake = 6; }
        float fx = t < 12.9f ? hero.x - 260 : hero.x - 110;
        cut.f.facing = 1; cut.f.state = House.FState.CHASE; cut.f.floor = 0;
        cut.f.x = t > 12.2f && g.flash > 0.2f ? fx : -9999;
        worldShot(MathUtils.lerp(560, 700, k), 300, 1);
        float dark = t > 11.3f ? 0.6f * (1 - g.flash) : 0;
        g.uiVp.apply();
        begin(g.uiCam.combined);
        if (dark > 0) { g.sr.setColor(0, 0, 0.02f, dark); g.sr.rect(0, 0, W, H); }
        g.sr.end();
        vignette(W, H);
        if (t > 12.2f && g.flash > 0.25f) titleText(W, H / 2 + 40, 0.85f, new Color(1, 1, 1, g.flash), 0);
        if (t > 9.6f && t < 11.2f) caption("...hello?", 9.6f, 11.2f, W);
    }

    void sceneCloseUp(boolean onFrancis, float W, float H) {
        House.Player hero = cut.p;
        hero.x = 700; hero.facing = -1; hero.runT = 0;
        cut.f.x = 590; cut.f.facing = 1; cut.f.state = House.FState.CHASE;
        Draw.candleLit = 0;
        if (onFrancis) {
            if (once(8, 14.3f)) { g.sfx.play("francis", 1, 0); g.shake = 6; }
            g.yellT = 1; g.screamBubbleT = 0; hero.screamT = 0;
            worldShot(cut.f.x + 4, 150, 0.4f);
            uiBubble("ST FRANCIS: " + HolyGhosted.YELL, W / 2, H - 70, g.f26, new Color(1f, 0.95f, 0.9f, 1), new Color(0.5f, 0.05f, 0.05f, 1));
        } else {
            if (once(9, 17.3f)) { g.sfx.play("scream", 1, 0); g.shake = 8; }
            g.yellT = 0; hero.screamT = 1;
            worldShot(hero.x, 145, 0.4f);
            uiBubble("AAAAAAAAHHHHHH!", W / 2, H - 70, g.f46, Color.WHITE, new Color(0.1f, 0.1f, 0.3f, 1));
        }
        vignette(W, H);
    }

    void sceneTitle(float W, float H) {
        if (once(10, 19.5f)) { g.sfx.play("title_smash", 1, 0); g.sfx.play("thunder", 0.8f, 0); g.shake = 22; g.flash = 1; }
        if (once(11, 20.6f)) g.flash = 0.8f;
        if (once(12, 21.8f)) { g.flash = 0.6f; g.sfx.play("thunder", 0.5f, 0); }
        g.uiVp.apply();
        begin(g.uiCam.combined);
        g.sr.setColor(0.03f + g.flash * 0.4f, 0.02f + g.flash * 0.4f, 0.06f + g.flash * 0.5f, 1); g.sr.rect(0, 0, W, H);
        if (g.flash > 0.4f) {
            g.sr.setColor(1, 1, 1, g.flash);
            float bx = W * 0.2f + (cue[12] ? W * 0.55f : 0);
            g.sr.rectLine(bx, H, bx - 40, H * 0.7f, 5); g.sr.rectLine(bx - 40, H * 0.7f, bx + 20, H * 0.55f, 5); g.sr.rectLine(bx + 20, H * 0.55f, bx - 30, H * 0.3f, 4);
        }
        Draw.rain(g.sr, 0, 0, W, H, g.time);
        g.sr.end();
        if (t >= 19.5f) {
            float s = 3 - 2 * clamp01((t - 19.5f) / 0.22f);
            float sx = MathUtils.random(-g.shake, g.shake), sy = MathUtils.random(-g.shake, g.shake);
            titleText(W, H / 2 + 110 + sy, 0.9f * s, new Color(1f, 0.85f, 0.3f, 1), sx);
        }
        if (t > 20.3f) text(g.f46, Night.story(1).title, W / 2, H / 2 - 30, new Color(1, 1, 1, clamp01((t - 20.3f) * 2)));
        if (t > 21.2f) text(g.f26, "Find 3 clues. Grab the glowing vase. Bless it at the altar. Hit him with it.", W / 2, H / 2 - 100, new Color(0.9f, 0.88f, 1f, clamp01((t - 21.2f) * 2)));
        if (t > 22.2f && (int) (g.time * 2) % 2 == 0) text(g.f18, "press any key", W / 2, 80, new Color(0.8f, 0.8f, 0.9f, 1));
    }

    // ===================== UNMASK =====================
    void startUnmask(House h) {
        t = 0; Arrays.fill(cue, false); uh = h;
        g.sfx.stopMusic(); g.lightningT = 999;
        uh.f.state = House.FState.KO;
    }

    void unmask(float dt) {
        t += dt;
        g.lightningT = 999;
        g.tickFx(dt, false);
        if (t > 1f && t < 11.4f && anyKey()) t = 11.4f;
        float W = g.uiVp.getWorldWidth(), H = g.uiVp.getWorldHeight();
        House.Player p = uh.p; House.Francis f = uh.f;
        p.floor = f.floor; p.hidden = -1; p.transitDoor = -1; p.jumpY = 0; p.holding = false; p.candles = 0; p.lassoed = false; p.chargeT = 0; p.invulnT = 0; p.ducking = false;
        float walk = clamp01(t / 1.6f);
        p.x = MathUtils.lerp(f.x - 280, f.x - 90, walk); p.facing = 1; p.runT = walk < 1 ? t : 0;
        p.screamT = t > 4.4f && t < 6.4f ? 1 : 0;
        if (t >= 3.0f) { f.state = House.FState.STUNNED; f.facing = -1; f.t = 0.5f; }
        g.yellT = 0; g.screamBubbleT = 0;
        if (once(19, 1.8f)) g.sfx.play("hero_unmask", 1, 0);
        if (once(20, 3.0f)) g.sfx.play("francis_grunt", 1, 0);
        if (once(21, 4.3f)) { g.sfx.play("rip", 1, 0); g.shake = 10; g.burst(f.x, uh.floorY(f.floor) + 150, 14, new Color(0.9f, 0.72f, 0.56f, 1), 260, true); }
        if (once(22, 4.5f)) g.sfx.play("gasp", 1, 0);
        if (once(23, 4.7f)) { g.sfx.play("stinger", 1, 0); g.flash = 0.8f; }
        if (once(24, 6.6f)) g.sfx.play("moat", 1, 0);
        if (once(25, 12.2f)) g.sfx.music(false);

        float fy = uh.floorY(f.floor);
        float zoom = MathUtils.lerp(0.75f, 0.5f, clamp01(t / 4f));
        if (t < 11.4f || t < 12.4f) worldShot(f.x - 70, fy + 150, zoom, t >= 4.3f);
        if (t >= 4.3f && t < 8f) {
            float tt = t - 4.3f;
            float kx = Draw.headX + 260 * tt, ky = Math.max(fy + 22, Draw.headY + 520 * tt - 700 * tt * tt);
            g.sr.setProjectionMatrix(g.worldCam.combined);
            begin(g.worldCam.combined);
            Draw.friarHead(g.sr, kx, ky, -1, g.time, p.x, fy + 140, false, false, false, 1);
            g.sr.end();
        }
        vignette(W, H);
        if (t > 1.8f && t < 3.8f) uiBubble("Let's see who you REALLY are...", W / 2, H - 70, g.f26, Color.WHITE, new Color(0.1f, 0.1f, 0.3f, 1));
        if (t > 4.7f && t < 6.6f) {
            float s = 1 + 0.06f * MathUtils.sin(g.time * 14);
            g.f110.getData().setScale(0.9f * s);
            text(g.f110, "IT WAS MOAT!", W / 2, H - 60, new Color(1f, 0.85f, 0.3f, 1));
            g.f110.getData().setScale(1f);
        }
        if (t > 6.6f && t < 11.2f) uiBubble("MOAT: And I would've gotten away with it too, if it weren't for you and your meddling vases!", W / 2, H - 60, g.f26, new Color(1f, 0.95f, 0.9f, 1), new Color(0.15f, 0.1f, 0.3f, 1));

        if (t > 11.4f) {
            float fade = clamp01((t - 11.4f) / 0.8f);
            g.uiVp.apply();
            begin(g.uiCam.combined); g.sr.setColor(0.02f, 0.01f, 0.04f, fade); g.sr.rect(0, 0, W, H); g.sr.end();
            if (t > 12.2f) {
                float a = clamp01((t - 12.2f) * 1.5f);
                text(g.f110, "THE END", W / 2, H - 120, new Color(1f, 0.85f, 0.3f, a));
                text(g.f26, "St Francis was Moat all along.", W / 2, H - 290, new Color(1, 1, 1, a));
                text(g.f26, "Night 4 time: " + HolyGhosted.fmt(uh.time) + "     Bonks: " + uh.f.hits + "     Times caught: " + uh.caughtCount, W / 2, H - 340, new Color(0.9f, 0.88f, 1f, a));
                text(g.f18, "Endless mode is waiting on the title screen.", W / 2, H - 390, new Color(0.8f, 0.8f, 0.9f, a));
            }
            if (t > 13.2f) {
                if (g.button("ENDLESS MODE", W / 2 - 300, 140, 280, 56)) { g.sfx.play("click"); g.startEndless(1, House.LIVES); }
                if (g.button("TITLE", W / 2 + 20, 140, 280, 56) || Gdx.input.isKeyJustPressed(Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Keys.ENTER)) { g.sfx.play("click"); g.screen = HolyGhosted.Screen.TITLE; }
            }
        }
    }

    // ===================== helpers =====================
    void begin(Matrix4 proj) {
        Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        g.sr.setProjectionMatrix(proj); g.sr.begin(ShapeRenderer.ShapeType.Filled);
    }

    /** World view of a cutscene house at a given camera spot and zoom. */
    void worldShot(float cx, float cy, float zoom) { worldShot(cx, cy, zoom, false); }

    void worldShot(float cx, float cy, float zoom, boolean moat) {
        House h = cut != null && g.screen == HolyGhosted.Screen.INTRO ? cut : uh;
        g.worldVp.apply();
        g.worldCam.zoom = zoom;
        g.worldCam.position.set(cx + MathUtils.random(-g.shake, g.shake) * zoom, cy + MathUtils.random(-g.shake, g.shake) * zoom, 0);
        g.worldCam.update();
        float hw = g.worldVp.getWorldWidth() / 2 * zoom;
        g.drawWorld(h, cx - hw - 100, cx + hw + 100, false, moat);
        g.worldCam.zoom = 1;
    }

    void drawHeroScaled(float x, float y, float scale, boolean flip) {
        House.Player hero = cut.p;
        m.idt().translate(x, y, 0).scale(scale, scale, 1);
        g.sr.setTransformMatrix(m);
        begin(g.uiCam.combined);
        Draw.player(g.sr, hero, 0, g.time, false, head);
        g.sr.end();
        g.sr.setTransformMatrix(ident);
        g.batch.setProjectionMatrix(g.uiCam.combined);
        g.batch.setTransformMatrix(m);
        g.batch.begin(); g.batch.setColor(Color.WHITE);
        g.batch.draw(g.face, head[0] - head[2] / 2, head[1], head[2], head[3], 0, 0, g.face.getWidth(), g.face.getHeight(), hero.facing < 0 || flip, false);
        g.batch.end();
        g.batch.setTransformMatrix(ident);
    }

    void vignette(float W, float H) {
        g.uiVp.apply();
        g.batch.setProjectionMatrix(g.uiCam.combined);
        g.batch.begin(); g.batch.setColor(Color.WHITE); g.batch.draw(g.vignette, 0, 0, W, H); g.batch.end();
    }

    void titleText(float W, float y, float scale, Color c, float dx) {
        g.uiVp.apply();
        g.f110.getData().setScale(scale);
        g.batch.setProjectionMatrix(g.uiCam.combined); g.batch.begin();
        g.f110.setColor(c);
        g.f110.draw(g.batch, HolyGhosted.GAME_TITLE, dx - W, y, W * 3, Align.center, false);
        g.batch.end();
        g.f110.getData().setScale(1f);
    }

    void text(BitmapFont font, String s, float cx, float y, Color c) {
        g.uiVp.apply();
        g.batch.setProjectionMatrix(g.uiCam.combined); g.batch.begin();
        font.setColor(c); font.draw(g.batch, s, cx - 700, y, 1400, Align.center, false);
        g.batch.end();
    }

    void caption(String s, float from, float to, float W) {
        if (t < from || t > to) return;
        float a = Math.min(clamp01((t - from) * 3), clamp01((to - t) * 3));
        g.uiVp.apply();
        begin(g.uiCam.combined); g.sr.setColor(0, 0, 0, 0.6f * a); g.sr.rect(0, 18, W, 50); g.sr.end();
        text(g.f26, s, W / 2, 56, new Color(1, 1, 1, a));
    }

    /** Speech bubble in screen space, centred on cx, top edge at y, wrapped to 900px. */
    void uiBubble(String s, float cx, float y, BitmapFont font, Color bg, Color fg) {
        g.uiVp.apply();
        float maxW = 900;
        g.gl.setText(font, s, fg, maxW, Align.center, true);
        float w = Math.min(maxW, g.gl.width) + 40, ht = g.gl.height + 30;
        float x = cx - w / 2;
        begin(g.uiCam.combined);
        g.sr.setColor(0, 0, 0, 0.6f); g.sr.rect(x + 5, y - ht - 5, w, ht);
        g.sr.setColor(bg); g.sr.rect(x, y - ht, w, ht);
        g.sr.end();
        g.batch.setProjectionMatrix(g.uiCam.combined); g.batch.begin();
        font.setColor(fg);
        font.draw(g.batch, s, x + 20, y - 15, w - 40, Align.center, true);
        g.batch.end();
    }
}
