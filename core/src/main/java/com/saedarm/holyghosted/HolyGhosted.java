package com.saedarm.holyghosted;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.Deflater;

/** Screens, input, camera, and turning rule events into sound, particles and text. */
public class HolyGhosted extends ApplicationAdapter {
    enum Screen { TITLE, PLAY, PAUSED, SETTINGS }

    static final String YELL = "DIDDLE DIDDLE, I WANT TO DIDDLE YOU!";
    static final String[] FLOOR_NAMES = {"GROUND", "UPSTAIRS", "ATTIC"};
    static final String[] BONKS = {"BONK!", "SMASH!", "HAIL MARY!", "ON THE NOGGIN!", "CRACK!", "BLESS YOU!", "AMEN!"};

    final String[] args;
    boolean solo, autoplay; String shotFile; float shotAt = -1; int fast = 1; long seedArg = -1;

    Screen screen = Screen.TITLE, settingsReturn = Screen.TITLE;
    Save save; Sfx sfx;
    SpriteBatch batch; ShapeRenderer sr;
    OrthographicCamera worldCam, uiCam; ExtendViewport worldVp, uiVp;
    BitmapFont f18, f26, f46, f110;
    Texture face, vignette;
    final GlyphLayout gl = new GlyphLayout();

    House h; House demo; Bot autoBot, demoBot;
    final House.Input in = new House.Input();
    int pending;
    float acc, time, freezeT, shake, flash, redFlash, lightningT = 6, thunderDelay = -1;
    float yellT, screamBubbleT, stepT, fStepT, bannerT, hintT;
    String banner = ""; Color bannerColor = new Color(Color.WHITE);
    boolean savedResult;
    final Vector2 camPos = new Vector2();
    final float[] headOut = new float[4];

    // ghost animation: 0 none, 1 rising to smite him, 2 fleeing to another vase
    int ghostMode; float gx, gy, gt;

    static class Part { float x, y, vx, vy, life, max, size, grav; Color c = new Color(); boolean square; }
    static class Floater { String text; float x, y, life; Color c = new Color(); BitmapFont font; }
    final List<Part> parts = new ArrayList<>();
    final List<Floater> floaters = new ArrayList<>();

    static class Btn { String label; float x, y, w, h; boolean hover; }
    final List<Btn> btns = new ArrayList<>();
    final Vector3 mouse = new Vector3();

    public HolyGhosted(String[] args) {
        this.args = args;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--solo" -> solo = true;
                case "--autoplay" -> autoplay = true;
                case "--shot" -> { shotFile = args[++i]; shotAt = Float.parseFloat(args[++i]); }
                case "--fast" -> fast = Integer.parseInt(args[++i]);
                case "--seed" -> seedArg = Long.parseLong(args[++i]);
                default -> { }
            }
        }
    }

    @Override public void create() {
        save = new Save(); sfx = new Sfx();
        sfx.sfxVol = save.sound; sfx.musicVol = save.music;
        batch = new SpriteBatch(); sr = new ShapeRenderer();
        worldCam = new OrthographicCamera(); uiCam = new OrthographicCamera();
        worldVp = new ExtendViewport(1280, 720, worldCam); uiVp = new ExtendViewport(1280, 720, uiCam);
        FreeTypeFontGenerator gen = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Poppins-Bold.ttf"));
        f18 = font(gen, 18, 0); f26 = font(gen, 26, 2); f46 = font(gen, 46, 3); f110 = font(gen, 110, 5);
        gen.dispose();
        face = new Texture(Gdx.files.internal("sprites/face.png"), true);
        face.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        vignette = makeVignette();
        if (save.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        newDemo();
        if (solo) startGame();
    }

    BitmapFont font(FreeTypeFontGenerator gen, int size, int border) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size; p.borderWidth = border; p.borderColor = new Color(0.05f, 0.02f, 0.08f, 1);
        p.minFilter = Texture.TextureFilter.Linear; p.magFilter = Texture.TextureFilter.Linear;
        BitmapFont f = gen.generateFont(p); f.setUseIntegerPositions(false);
        return f;
    }

    Texture makeVignette() {
        int n = 256; Pixmap pm = new Pixmap(n, n, Pixmap.Format.RGBA8888);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            float dx = (x - n / 2f) / (n / 2f), dy = (y - n / 2f) / (n / 2f);
            float d = (float) Math.sqrt(dx * dx * 0.8f + dy * dy * 1.1f);
            float a = MathUtils.clamp((d - 0.55f) / 0.75f, 0, 1);
            pm.setColor(0.02f, 0, 0.04f, a * a * 0.92f); pm.drawPixel(x, y);
        }
        Texture t = new Texture(pm); t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); pm.dispose();
        return t;
    }

    void newDemo() { demo = new House(MathUtils.random(1, 1_000_000)); demoBot = new Bot(0.95f, true, MathUtils.random(1000)); }

    void startGame() {
        h = new House(seedArg >= 0 ? seedArg : MathUtils.random(1, 1_000_000));
        autoBot = autoplay ? new Bot(0.9f, true, 3) : null;
        parts.clear(); floaters.clear(); ghostMode = 0; savedResult = false;
        acc = 0; freezeT = 0; shake = 0; redFlash = 0; yellT = 0; screamBubbleT = 0; hintT = 14;
        camPos.set(h.p.x, h.floorY(h.p.floor) + 170);
        showBanner("ST FRANCIS IS IN THE HOUSE", new Color(1f, 0.85f, 0.3f, 1), 2.5f);
        screen = Screen.PLAY;
    }

    @Override public void resize(int w, int hgt) { worldVp.update(w, hgt); uiVp.update(w, hgt, true); }

    // ======================= frame =======================
    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.1f);
        time += dt;
        Gdx.gl.glClearColor(0.02f, 0.01f, 0.03f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        btns.clear();
        uiVp.apply(); mouse.set(Gdx.input.getX(), Gdx.input.getY(), 0); uiCam.unproject(mouse);

        switch (screen) {
            case TITLE -> title(dt);
            case PLAY -> play(dt);
            case PAUSED -> { drawGame(h, true, dt); paused(); }
            case SETTINGS -> { if (settingsReturn == Screen.PAUSED) drawGame(h, true, 0); else drawGame(demo, false, 0); settings(); }
        }
        flushButtons();

        if (shotFile != null && time >= shotAt) {
            Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.absolute(shotFile), pm, Deflater.DEFAULT_COMPRESSION, true);
            pm.dispose(); shotFile = null; Gdx.app.exit();
        }
    }

    // ----------------------- title -----------------------
    void title(float dt) {
        sfx.music(false);
        acc += dt;
        House.Input din = new House.Input();
        while (acc >= House.DT) {
            demoBot.think(demo, din); demo.step(din); acc -= House.DT;
            if (demo.state == House.State.WON && demo.stateT > 3 || demo.state == House.State.LOST && demo.stateT > 2) newDemo();
        }
        tickFx(dt, false);
        drawGame(demo, false, dt);
        ui(() -> {
            sr.setColor(0, 0, 0, 0.55f); sr.rect(uiVp.getWorldWidth() / 2 - 420, 160, 840, 470);
        });
        float cx = uiVp.getWorldWidth() / 2;
        batch.setProjectionMatrix(uiCam.combined); batch.begin();
        f110.setColor(1f, 0.85f, 0.3f, 1);
        f110.draw(batch, "HOLY GHOSTED", cx - 400, 600, 800, Align.center, false);
        f26.setColor(0.85f, 0.8f, 0.95f, 1);
        f26.draw(batch, "A haunted house. A screaming friar. One holy vase.", cx - 400, 450, 800, Align.center, false);
        if (save.wins > 0) { f18.setColor(0.7f, 0.9f, 0.7f, 1); f18.draw(batch, "Wins: " + save.wins + "   Best time: " + fmt(save.bestTime), cx - 400, 410, 800, Align.center, false); }
        batch.end();
        if (button("PLAY", cx - 140, 320, 280, 56) || Gdx.input.isKeyJustPressed(Keys.ENTER)) { sfx.play("click"); startGame(); }
        if (button("SETTINGS", cx - 140, 250, 280, 50)) { sfx.play("click"); settingsReturn = Screen.TITLE; screen = Screen.SETTINGS; }
        if (button("QUIT", cx - 140, 186, 280, 50) || Gdx.input.isKeyJustPressed(Keys.ESCAPE)) Gdx.app.exit();
    }

    // ----------------------- play -----------------------
    void play(float dt) {
        sfx.music(h.state != House.State.LOST);
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE) && h.state != House.State.WON && h.state != House.State.LOST) { sfx.play("click"); screen = Screen.PAUSED; return; }
        latchKeys();
        if (freezeT > 0) freezeT -= dt;
        else {
            acc += dt * fast;
            while (acc >= House.DT) {
                if (autoBot != null) autoBot.think(h, in);
                else readInput();
                in.presses |= pending; pending = 0;
                h.step(in);
                handleEvents(h);
                acc -= House.DT;
                if (freezeT > 0) { acc = 0; break; }
            }
        }
        tickFx(dt, true);
        drawGame(h, true, dt);
        endOverlay();
    }

    void latchKeys() {
        if (Gdx.input.isKeyJustPressed(Keys.SPACE)) pending |= House.Input.JUMP;
        if (Gdx.input.isKeyJustPressed(Keys.J) || Gdx.input.isKeyJustPressed(Keys.E) || Gdx.input.isKeyJustPressed(Keys.F)
                || Gdx.input.isKeyJustPressed(Keys.CONTROL_LEFT)) pending |= House.Input.THROW;
        if (Gdx.input.isKeyJustPressed(Keys.W) || Gdx.input.isKeyJustPressed(Keys.UP)) pending |= House.Input.USE;
        if (Gdx.input.isKeyJustPressed(Keys.SHIFT_LEFT) || Gdx.input.isKeyJustPressed(Keys.SHIFT_RIGHT) || Gdx.input.isKeyJustPressed(Keys.K)) pending |= House.Input.SCREAM;
    }

    void readInput() {
        in.clear();
        if (Gdx.input.isKeyPressed(Keys.A) || Gdx.input.isKeyPressed(Keys.LEFT)) in.moveX -= 1;
        if (Gdx.input.isKeyPressed(Keys.D) || Gdx.input.isKeyPressed(Keys.RIGHT)) in.moveX += 1;
        in.duck = Gdx.input.isKeyPressed(Keys.S) || Gdx.input.isKeyPressed(Keys.DOWN);
    }

    void endOverlay() {
        boolean won = h.state == House.State.WON, lost = h.state == House.State.LOST;
        if (!(won && h.stateT > 3.5f || lost && h.stateT > 2.2f)) return;
        if (!savedResult) {
            savedResult = true;
            if (won && autoBot == null) { save.wins++; if (save.bestTime <= 0 || h.time < save.bestTime) save.bestTime = h.time; save.flush(); }
            sfx.play(won ? "win" : "lose");
        }
        float cx = uiVp.getWorldWidth() / 2;
        ui(() -> { sr.setColor(0, 0, 0, 0.7f); sr.rect(cx - 380, 170, 760, 420); });
        batch.setProjectionMatrix(uiCam.combined); batch.begin();
        f46.setColor(won ? new Color(1f, 0.85f, 0.3f, 1) : new Color(1f, 0.35f, 0.3f, 1));
        f46.draw(batch, won ? "ST FRANCIS HAS BEEN\nHOLY GHOSTED" : "ST FRANCIS GOT YOU", cx - 380, 560, 760, Align.center, true);
        f26.setColor(Color.WHITE);
        String stats = (won ? "Time: " + fmt(h.time) + (save.bestTime > 0 ? "    Best: " + fmt(save.bestTime) : "") + "\n" : "Lasted " + fmt(h.time) + "\n")
                + "Vases thrown: " + h.thrown + "    Bonks: " + h.f.hits + "    Times caught: " + h.caughtCount;
        f26.draw(batch, stats, cx - 380, won ? 420 : 470, 760, Align.center, true);
        batch.end();
        if (button("PLAY AGAIN", cx - 290, 200, 270, 56) || Gdx.input.isKeyJustPressed(Keys.ENTER)) { sfx.play("click"); startGame(); }
        if (button("TITLE", cx + 20, 200, 270, 56) || Gdx.input.isKeyJustPressed(Keys.ESCAPE)) { sfx.play("click"); screen = Screen.TITLE; }
    }

    void paused() {
        sfx.music(false);
        float cx = uiVp.getWorldWidth() / 2;
        ui(() -> { sr.setColor(0, 0, 0, 0.65f); sr.rect(0, 0, uiVp.getWorldWidth(), uiVp.getWorldHeight()); });
        text(f46, "PAUSED", cx, 560, Color.WHITE);
        text(f18, "A/D move   SPACE jump   S duck   W door / wardrobe   J or E throw   SHIFT scream", cx, 470, new Color(0.85f, 0.8f, 0.95f, 1));
        if (button("RESUME", cx - 140, 360, 280, 56) || Gdx.input.isKeyJustPressed(Keys.ESCAPE)) { sfx.play("click"); screen = Screen.PLAY; }
        if (button("SETTINGS", cx - 140, 290, 280, 50)) { sfx.play("click"); settingsReturn = Screen.PAUSED; screen = Screen.SETTINGS; }
        if (button("QUIT TO TITLE", cx - 140, 226, 280, 50)) { sfx.play("click"); screen = Screen.TITLE; }
    }

    void settings() {
        float cx = uiVp.getWorldWidth() / 2;
        ui(() -> { sr.setColor(0, 0, 0, 0.75f); sr.rect(cx - 330, 150, 660, 460); });
        text(f46, "SETTINGS", cx, 580, Color.WHITE);
        text(f26, "Sound  " + Math.round(save.sound * 100) + "%", cx - 60, 485, Color.WHITE);
        if (button("-", cx + 90, 455, 50, 44)) { save.sound = Math.max(0, save.sound - 0.1f); sfx.sfxVol = save.sound; sfx.play("pickup"); }
        if (button("+", cx + 150, 455, 50, 44)) { save.sound = Math.min(1, save.sound + 0.1f); sfx.sfxVol = save.sound; sfx.play("pickup"); }
        text(f26, "Music  " + Math.round(save.music * 100) + "%", cx - 60, 415, Color.WHITE);
        if (button("-", cx + 90, 385, 50, 44)) { save.music = Math.max(0, save.music - 0.1f); sfx.musicVol = save.music; }
        if (button("+", cx + 150, 385, 50, 44)) { save.music = Math.min(1, save.music + 0.1f); sfx.musicVol = save.music; }
        if (button(save.fullscreen ? "FULLSCREEN: ON" : "FULLSCREEN: OFF", cx - 160, 300, 320, 50)) {
            save.fullscreen = !save.fullscreen;
            if (save.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode()); else Gdx.graphics.setWindowedMode(1280, 720);
        }
        if (button("BACK", cx - 140, 190, 280, 50) || Gdx.input.isKeyJustPressed(Keys.ESCAPE)) { save.flush(); sfx.play("click"); screen = settingsReturn; }
    }

    // ======================= events → feedback =======================
    void handleEvents(House h) {
        House.Player p = h.p; House.Francis f = h.f;
        for (House.Event e : h.events) {
            float wy = h.floorY(e.floor);
            switch (e.type) {
                case House.E_JUMP -> sfx.play("jump", 0.6f, 0);
                case House.E_LAND -> { sfx.play("land", 0.5f, 0); dust(e.x, wy, 6); }
                case House.E_THROW -> sfx.play("throw", 0.8f, 0);
                case House.E_SHATTER -> {
                    sfxAt("shatter", 1, e.floor, e.x);
                    burst(e.x, wy + 10, 16, Draw.VASE[e.a % 6], 300, true);
                    burst(e.x, wy + 20, 10, Draw.PETAL[e.a % 6], 200, false);
                }
                case House.E_BONK -> {
                    sfxAt("bonk", 1, e.floor, e.x); sfxAt("shatter", 0.9f, e.floor, e.x); sfxAt("dizzy", 0.8f, e.floor, e.x);
                    burst(e.x, wy + 140, 18, Draw.VASE[MathUtils.random(5)], 340, true);
                    burst(e.x, wy + 150, 12, Draw.PETAL[MathUtils.random(5)], 240, false);
                    floater(BONKS[MathUtils.random(BONKS.length - 1)], e.x, wy + 220, new Color(1f, 0.9f, 0.3f, 1), f46);
                    shake = 10; freezeT = 0.07f; yellT = 0;
                }
                case House.E_HOLY_HIT -> {
                    sfxAt("shatter", 1, e.floor, e.x); sfx.play("holy", 1, 0); sfx.play("thunder", 0.8f, 0);
                    burst(e.x, wy + 140, 30, new Color(1f, 0.95f, 0.6f, 1), 420, false);
                    shake = 16; freezeT = 0.35f; flash = 1; yellT = 0;
                    ghostMode = 1; gt = 0; gx = e.x; gy = wy + 140;
                    showBanner("THE HOLY GHOST!", new Color(1f, 0.95f, 0.6f, 1), 3f);
                }
                case House.E_HOLY_ESCAPE -> {
                    sfx.play("glow", 1, 0);
                    ghostMode = 2; gt = 0; gx = e.x; gy = wy + 80;
                    showBanner("MISSED! THE HOLY GHOST FLED TO ANOTHER VASE", new Color(0.9f, 0.9f, 1f, 1), 2.6f);
                }
                case House.E_PICKUP -> {
                    sfx.play("pickup", 0.7f, 0);
                    if (e.a == 1) { sfx.play("glow", 0.9f, 0); floater("...this one is humming", e.x, wy + 230, new Color(1f, 0.95f, 0.6f, 1), f26); }
                }
                case House.E_DOOR -> {
                    sfxAt("door", 0.9f, e.floor, e.x);
                    if (e.a == 1) sfxAt("slam", 0.8f, e.floor, e.x);
                }
                case House.E_ARRIVE -> { sfxAt(e.a == 1 ? "slam" : "door", 0.6f, e.floor, e.x); if (e.a == 1 && p.floor == e.floor) floater("HE FOLLOWED YOU", e.x, wy + 240, new Color(1f, 0.4f, 0.35f, 1), f26); }
                case House.E_HIDE -> {
                    sfxAt("wardrobe", 1, e.floor, e.x); screamBubbleT = 0;
                    if (e.a == 1) floater("HE SAW YOU", f.x, h.floorY(f.floor) + 240, new Color(1f, 0.4f, 0.35f, 1), f26);
                }
                case House.E_UNHIDE -> sfxAt("wardrobe", 0.8f, e.floor, e.x);
                case House.E_CHECK -> {
                    sfxAt("wardrobe", 1, e.floor, e.x);
                    if (e.a == 0) floater("empty...", e.x, wy + 240, new Color(0.8f, 0.8f, 0.9f, 1), f18);
                }
                case House.E_YELL -> { sfxAt("francis", 1, e.floor, e.x); yellT = 2.4f; }
                case House.E_WINDUP -> { sfxAt("francis_grunt", 1, e.floor, e.x); floater("!", f.x, wy + 230, new Color(1f, 0.3f, 0.3f, 1), f46); }
                case House.E_FACEPLANT -> { sfxAt("faceplant", 1, e.floor, e.x); dust(e.x + f.facing * 60, wy, 14); floater("FACEPLANT", e.x, wy + 120, new Color(1f, 0.7f, 0.4f, 1), f26); shake = Math.max(shake, 5); yellT = 0; }
                case House.E_BOOK -> sfxAt("book", 0.9f, e.floor, e.x);
                case House.E_BOOK_HIT -> { sfx.play("smack", 1, 0); floater("HYMNAL TO THE FACE", e.x, wy + 230, new Color(1f, 0.6f, 0.5f, 1), f26); shake = 6; screamBubbleT = 0; }
                case House.E_CAUGHT -> {
                    sfx.play("caught", 1, 0); shake = 14; redFlash = 1; freezeT = 0.25f;
                    showBanner(e.a > 0 ? "CAUGHT!  " + e.a + (e.a == 1 ? " LIFE LEFT" : " LIVES LEFT") : "CAUGHT!", new Color(1f, 0.35f, 0.3f, 1), 2f);
                }
                case House.E_RESPAWN -> { floater("you wriggled free!", e.x, wy + 240, Color.WHITE, f26); dust(e.x, wy, 10); }
                case House.E_SCREAM -> { sfx.play("scream", 1, 0); screamBubbleT = House.SCREAM_TIME; }
                case House.E_AIR -> floater("NEED AIR!", e.x, wy + 240, Color.WHITE, f26);
                case House.E_RECOVER -> sfxAt("francis_grunt", 0.6f, e.floor, e.x);
                case House.E_VASE_BACK -> sparkle(e.x, wy + 90, 6);
                case House.E_LOSE -> { yellT = 3; sfxAt("francis", 1, f.floor, f.x); }
                default -> { }
            }
        }
    }

    void sfxAt(String n, float v, int floor, float x) { sfx.at(n, v, floor, x, h.p.floor, h.p.x); }

    void showBanner(String s, Color c, float t) { banner = s; bannerColor.set(c); bannerT = t; }

    void floater(String s, float x, float y, Color c, BitmapFont font) {
        Floater fl = new Floater(); fl.text = s; fl.x = x; fl.y = y; fl.life = 1.4f; fl.c.set(c); fl.font = font; floaters.add(fl);
    }

    void burst(float x, float y, int n, Color c, float spd, boolean square) {
        for (int i = 0; i < n; i++) {
            Part p = new Part(); p.x = x; p.y = y;
            float a = MathUtils.random(MathUtils.PI2), s = MathUtils.random(0.3f, 1f) * spd;
            p.vx = MathUtils.cos(a) * s; p.vy = Math.abs(MathUtils.sin(a)) * s + 80; p.grav = 900;
            p.max = p.life = MathUtils.random(0.6f, 1.2f); p.size = square ? MathUtils.random(3f, 7f) : MathUtils.random(3f, 5f);
            p.c.set(c); p.square = square; parts.add(p);
        }
    }

    void dust(float x, float y, int n) {
        for (int i = 0; i < n; i++) {
            Part p = new Part(); p.x = x + MathUtils.random(-20, 20); p.y = y + 4;
            p.vx = MathUtils.random(-80, 80); p.vy = MathUtils.random(10, 60); p.grav = -20;
            p.max = p.life = MathUtils.random(0.4f, 0.8f); p.size = MathUtils.random(5f, 10f); p.c.set(0.6f, 0.55f, 0.5f, 0.6f); parts.add(p);
        }
    }

    void sparkle(float x, float y, int n) {
        for (int i = 0; i < n; i++) {
            Part p = new Part(); p.x = x + MathUtils.random(-15, 15); p.y = y + MathUtils.random(-10, 20);
            p.vy = MathUtils.random(20, 60); p.max = p.life = 0.8f; p.size = 2.5f; p.c.set(1f, 0.95f, 0.7f, 1); parts.add(p);
        }
    }

    void tickFx(float dt, boolean sounds) {
        for (Part p : parts) { p.life -= dt; p.vy -= p.grav * dt; p.x += p.vx * dt; p.y += p.vy * dt; }
        parts.removeIf(p -> p.life <= 0);
        for (Floater f : floaters) { f.life -= dt; f.y += 40 * dt; }
        floaters.removeIf(f -> f.life <= 0);
        shake = Math.max(0, shake - dt * 30); flash = Math.max(0, flash - dt * 2.5f); redFlash = Math.max(0, redFlash - dt * 1.8f);
        bannerT -= dt; yellT -= dt; screamBubbleT -= dt; hintT -= dt; gt += dt;
        lightningT -= dt;
        if (lightningT <= 0) { flash = 1; lightningT = MathUtils.random(8f, 20f); thunderDelay = 0.35f; }
        if (thunderDelay > 0 && (thunderDelay -= dt) <= 0 && sounds) sfx.play("thunder", 0.7f, 0);
        if (!sounds || h == null || screen != Screen.PLAY) return;
        House.Player p = h.p;
        if (p.hidden < 0 && p.transitDoor < 0 && p.grounded() && p.runT > 0 && (stepT -= dt) <= 0) {
            stepT = p.screamT > 0 ? 0.16f : 0.28f; sfx.play("step", 0.5f, 0);
        }
        if (h.f.state == House.FState.CHASE && (fStepT -= dt) <= 0) { fStepT = 0.3f; sfxAt("step", 0.6f, h.f.floor, h.f.x); }
    }

    // ======================= drawing =======================
    void drawGame(House h, boolean hud, float dt) {
        House.Player p = h.p; House.Francis f = h.f;
        // camera
        float tx = p.x, ty = h.floorY(p.floor) + 170;
        if (p.transitDoor >= 0) { House.Door d = h.doors.get(p.transitDoor); tx = d.x; ty = h.floorY(d.floor) + 170; }
        float k = 1 - (float) Math.exp(-dt * 7);
        camPos.x += (tx - camPos.x) * k; camPos.y += (ty - camPos.y) * (1 - (float) Math.exp(-dt * 5));
        if (dt == 0) camPos.set(tx, ty);
        float hw = worldVp.getWorldWidth() / 2;
        float cx = MathUtils.clamp(camPos.x, hw - 120, House.W - hw + 120), cy = MathUtils.clamp(camPos.y, 300, 780);
        worldVp.apply();
        worldCam.position.set(cx + MathUtils.random(-shake, shake), cy + MathUtils.random(-shake, shake), 0);
        worldCam.update();
        float x0 = cx - hw - 100, x1 = cx + hw + 100;
        float lookX = p.x, lookY = h.floorY(p.floor) + 140;

        Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.setProjectionMatrix(worldCam.combined);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        Draw.house(sr, h, x0, x1, flash, time, lookX, lookY);
        for (House.Door d : h.doors) if (vis(d.x, x0, x1)) Draw.door(sr, d, h.floorY(d.floor));
        for (int i = 0; i < h.wardrobes.size(); i++) {
            House.Wardrobe w = h.wardrobes.get(i);
            if (vis(w.x, x0, x1)) Draw.wardrobe(sr, w, h.floorY(w.floor), p.hidden == i, time, f.floor == w.floor ? Math.signum(f.x - w.x) * 1.2f : 0);
        }
        for (House.Pedestal pd : h.pedestals) if (vis(pd.x, x0, x1)) Draw.pedestal(sr, pd, h.floorY(pd.floor), time);
        for (House.Book b : h.books) Draw.book(sr, b, h.floorY(b.floor), time);
        boolean yelling = yellT > 0;
        if (f.state != House.FState.DOOR || f.t < 0.2f) Draw.francis(sr, f, h.floorY(f.floor), time, lookX, lookY, yelling);
        boolean drawP = p.hidden < 0 && p.transitDoor < 0 && !(p.invulnT > 0 && (int) (time * 14) % 2 == 0);
        boolean scared = f.floor == p.floor && Math.abs(f.x - p.x) < 380 && h.francisDangerous();
        if (drawP) Draw.player(sr, p, h.floorY(p.floor), time, scared, headOut);
        sr.end();

        batch.setProjectionMatrix(worldCam.combined);
        batch.begin();
        if (drawP) {
            float w = headOut[2], ht = headOut[3];
            batch.draw(face, headOut[0] - w / 2, headOut[1], w, ht, 0, 0, face.getWidth(), face.getHeight(), p.facing < 0, false);
        }
        f18.setColor(0.9f, 0.8f, 0.5f, 1);
        for (House.Door d : h.doors) if (vis(d.x, x0, x1) && d.openT <= 0)
            f18.draw(batch, FLOOR_NAMES[h.doors.get(d.partner).floor], d.x - 50, h.floorY(d.floor) + 210, 100, Align.center, false);
        batch.end();

        Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        if (drawP && p.holding) {
            float vx = p.ducking ? p.x + p.facing * 50 : p.x + p.facing * 38, vy = h.floorY(p.floor) + p.jumpY + (p.ducking ? 10 : 100);
            Draw.vase(sr, vx, vy, p.heldColor, time * 2, time, p.heldHoly);
        }
        if (drawP && p.dazeT > 0) Draw.stars(sr, p.x, h.floorY(p.floor) + p.jumpY + 190, time, 4);
        for (House.Vase v : h.vases) Draw.vase(sr, v.x, h.floorY(v.floor) + v.y - 20, v.color, v.spin, time, v.holy);
        for (Part pt : parts) {
            sr.setColor(pt.c.r, pt.c.g, pt.c.b, pt.c.a * MathUtils.clamp(pt.life / pt.max * 1.5f, 0, 1));
            if (pt.square) sr.rect(pt.x, pt.y, pt.size, pt.size); else sr.circle(pt.x, pt.y, pt.size, 8);
        }
        drawGhost(h);
        // speech bubbles
        float fy = h.floorY(f.floor);
        if (yelling && f.state != House.FState.DOOR && f.state != House.FState.KO) bubble(f.x, fy + (f.state == House.FState.FACEPLANT || f.state == House.FState.LUNGE ? 80 : 200), YELL, f26, new Color(1f, 0.95f, 0.9f, 1));
        if (screamBubbleT > 0 && drawP) bubble(p.x, h.floorY(p.floor) + p.jumpY + 200, "AAAAAAHHHH!", f26, new Color(1f, 1f, 1f, 1));
        sr.end();

        batch.begin();
        if (yelling && f.state != House.FState.DOOR && f.state != House.FState.KO) bubbleText(f.x, fy + (f.state == House.FState.FACEPLANT || f.state == House.FState.LUNGE ? 80 : 200), YELL, f26, new Color(0.5f, 0.05f, 0.05f, 1));
        if (screamBubbleT > 0 && drawP) bubbleText(p.x, h.floorY(p.floor) + p.jumpY + 200, "AAAAAAHHHH!", f26, new Color(0.1f, 0.1f, 0.3f, 1));
        for (Floater fl : floaters) {
            fl.font.setColor(fl.c.r, fl.c.g, fl.c.b, MathUtils.clamp(fl.life, 0, 1));
            fl.font.draw(batch, fl.text, fl.x - 300, fl.y, 600, Align.center, false);
        }
        batch.end();

        // screen-space: vignette, flashes, HUD
        uiVp.apply();
        batch.setProjectionMatrix(uiCam.combined);
        batch.begin();
        batch.setColor(1, 1, 1, 1);
        batch.draw(vignette, 0, 0, uiVp.getWorldWidth(), uiVp.getWorldHeight());
        batch.end();
        if (redFlash > 0 || flash > 0.3f) ui(() -> {
            if (redFlash > 0) { sr.setColor(0.8f, 0, 0, redFlash * 0.4f); sr.rect(0, 0, uiVp.getWorldWidth(), uiVp.getWorldHeight()); }
        });
        if (hud) hud(h);
    }

    void drawGhost(House h) {
        if (ghostMode == 0) return;
        if (ghostMode == 1) {
            // pops out of the shards, circles St Francis, then hovers over him in the beam
            float fx = h.f.x, fy = h.floorY(h.f.floor);
            float r = Math.max(40, 140 - gt * 30);
            float tx = fx + MathUtils.cos(gt * 3) * r, ty = fy + 120 + MathUtils.sin(gt * 3) * 30 + Math.min(gt, 3) * 20;
            gx += (tx - gx) * 0.08f; gy += (ty - gy) * 0.08f;
            Draw.ghost(sr, gx, gy, time, Math.min(1, gt * 2), 1.1f);
            if (MathUtils.randomBoolean(0.3f)) sparkle(gx, gy + 30, 1);
        } else {
            // flees off the top of the screen
            gy += 380 * Gdx.graphics.getDeltaTime(); gx += MathUtils.sin(gt * 8) * 3;
            Draw.ghost(sr, gx, gy, time, Math.max(0, 1 - gt / 1.6f), 0.8f);
            if (gt > 1.6f) ghostMode = 0;
        }
    }

    void bubble(float x, float y, String s, BitmapFont font, Color c) {
        gl.setText(font, s);
        float w = gl.width + 30, ht = gl.height + 24;
        float bx = MathUtils.clamp(x - w / 2, 10, House.W - w - 10);
        sr.setColor(0, 0, 0, 0.6f); sr.rect(bx + 4, y - 4, w, ht);
        sr.setColor(c); sr.rect(bx, y, w, ht);
        sr.triangle(x - 10, y + 2, x + 10, y + 2, x - 4, y - 22);
    }

    void bubbleText(float x, float y, String s, BitmapFont font, Color c) {
        gl.setText(font, s);
        float w = gl.width + 30, ht = gl.height + 24;
        float bx = MathUtils.clamp(x - w / 2, 10, House.W - w - 10);
        Color old = font.getColor().cpy();
        // these fonts have a dark border; draw the bubble text without it by tinting
        font.setColor(c);
        font.draw(batch, s, bx + 15, y + ht - 12);
        font.setColor(old);
    }

    void hud(House h) {
        if (screen == Screen.TITLE) return;
        House.Player p = h.p; House.Francis f = h.f;
        float W = uiVp.getWorldWidth(), H = uiVp.getWorldHeight();
        // minimap
        float mw = 300, mh = 96, mx = W - mw - 16, my = 16;
        ui(() -> {
            sr.setColor(0, 0, 0, 0.55f); sr.rect(mx - 6, my - 6, mw + 12, mh + 12);
            for (int fl = 0; fl < House.FLOORS; fl++) {
                float ry = my + fl * 32;
                sr.setColor(0.25f, 0.15f, 0.28f, 0.9f); sr.rect(mx, ry, mw, 26);
                sr.setColor(0.35f, 0.22f, 0.12f, 1); sr.rect(mx, ry, mw, 3);
            }
            for (House.Door d : h.doors) { sr.setColor(0.55f, 0.35f, 0.18f, 1); sr.rect(mx + d.x / House.W * mw - 2, my + d.floor * 32 + 3, 4, 14); }
            for (House.Wardrobe w : h.wardrobes) { sr.setColor(0.12f, 0.07f, 0.05f, 1); sr.rect(mx + w.x / House.W * mw - 3, my + w.floor * 32 + 3, 6, 18); }
            for (House.Pedestal pd : h.pedestals) if (pd.vase) { sr.setColor(Draw.VASE[pd.color]); sr.circle(mx + pd.x / House.W * mw, my + pd.floor * 32 + 8, 2.5f, 6); }
            float fpx = f.state == House.FState.DOOR ? -1 : mx + f.x / House.W * mw;
            if (fpx > 0) { sr.setColor(1f, 0.25f, 0.2f, 1); sr.circle(fpx, my + f.floor * 32 + 14, 5, 10); }
            if (p.transitDoor < 0) { sr.setColor(0.4f, 1f, 0.5f, 1); sr.circle(mx + p.x / House.W * mw, my + p.floor * 32 + 14, 5, 10); }
            // scream meter
            float ready = MathUtils.clamp(1 - p.screamCd / House.SCREAM_CD, 0, 1);
            sr.setColor(0, 0, 0, 0.55f); sr.rect(16, H - 108, 200, 16);
            sr.setColor(ready >= 1 ? new Color(1f, 0.85f, 0.3f, 1) : new Color(0.6f, 0.55f, 0.4f, 1)); sr.rect(18, H - 106, 196 * ready, 12);
            if (p.holding) {
                sr.setColor(0, 0, 0, 0.55f); sr.rect(16, H - 190, 70, 72);
                Draw.vase(sr, 51, H - 186, p.heldColor, 0, time, p.heldHoly);
            }
            if (p.hidden >= 0) { float air = 1 - p.hideT / House.HIDE_MAX; sr.setColor(0, 0, 0, 0.55f); sr.rect(W / 2 - 150, 90, 300, 16); sr.setColor(0.5f, 0.8f, 1f, 1); sr.rect(W / 2 - 148, 92, 296 * air, 12); }
            // off-screen pointer when he's on your floor
            if (f.floor == p.floor && f.state != House.FState.DOOR && f.state != House.FState.KO) {
                float sx = (f.x - worldCam.position.x) + W / 2;
                if (sx < 0 || sx > W) { float ax = sx < 0 ? 24 : W - 24, dir = sx < 0 ? -1 : 1, ay = H / 2; sr.setColor(1f, 0.25f, 0.2f, 0.6f + 0.4f * MathUtils.sin(time * 10)); sr.triangle(ax + dir * 14, ay, ax - dir * 10, ay + 16, ax - dir * 10, ay - 16); }
            }
        });
        batch.setProjectionMatrix(uiCam.combined); batch.begin();
        for (int i = 0; i < House.LIVES; i++) {
            batch.setColor(1, 1, 1, i < p.lives ? 1 : 0.2f);
            batch.draw(face, 16 + i * 40, H - 70, 34, 50);
        }
        batch.setColor(Color.WHITE);
        f18.setColor(Color.WHITE);
        f18.draw(batch, p.screamCd <= 0 ? "SCREAM READY (SHIFT)" : "catching your breath...", 222, H - 92);
        f26.setColor(Color.WHITE);
        f26.draw(batch, fmt(h.time), W - 216, H - 20, 200, Align.right, false);
        f18.setColor(1f, 0.85f, 0.3f, 1);
        f18.draw(batch, "Bonks on St Francis: " + f.hits, W - 316, H - 64, 300, Align.right, false);
        f18.setColor(0.85f, 0.8f, 0.95f, 1);
        f18.draw(batch, "you: " + FLOOR_NAMES[p.floor] + "    him: " + (f.state == House.FState.DOOR ? "in a doorway" : FLOOR_NAMES[f.floor]) + (p.hidden >= 0 ? (f.sawHide >= 0 ? "  (he saw you)" : "  (searching)") : ""),
                W - 516, 140, 500, Align.right, false);
        if (p.hidden >= 0) text(f18, "Hiding. Press W to come out.", W / 2, 135, Color.WHITE);
        if (hintT > 0 && h.state != House.State.WON) {
            f18.setColor(0.9f, 0.9f, 1f, Math.min(1, hintT));
            f18.draw(batch, "A/D run   SPACE jump   S duck   W door/wardrobe   J throw vase   SHIFT scream\nOne vase holds the Holy Ghost. Hit him with it to win.", W / 2 - 500, 70, 1000, Align.center, false);
        }
        if (bannerT > 0) {
            f46.setColor(bannerColor.r, bannerColor.g, bannerColor.b, MathUtils.clamp(bannerT * 2, 0, 1));
            f46.draw(batch, banner, 0, H - 140, W, Align.center, true);
        }
        batch.end();
    }

    // ======================= tiny immediate-mode UI =======================
    boolean button(String label, float x, float y, float w, float h) {
        Btn b = new Btn(); b.label = label; b.x = x; b.y = y; b.w = w; b.h = h;
        b.hover = mouse.x >= x && mouse.x <= x + w && mouse.y >= y && mouse.y <= y + h;
        btns.add(b);
        return b.hover && Gdx.input.justTouched();
    }

    void flushButtons() {
        if (btns.isEmpty()) return;
        uiVp.apply();
        ui(() -> {
            for (Btn b : btns) {
                sr.setColor(0, 0, 0, 0.5f); sr.rect(b.x + 4, b.y - 4, b.w, b.h);
                sr.setColor(b.hover ? new Color(0.95f, 0.75f, 0.25f, 1) : new Color(0.35f, 0.18f, 0.4f, 1)); sr.rect(b.x, b.y, b.w, b.h);
                sr.setColor(b.hover ? new Color(1f, 0.9f, 0.5f, 1) : new Color(0.5f, 0.3f, 0.55f, 1)); sr.rect(b.x, b.y + b.h - 4, b.w, 4);
            }
        });
        batch.setProjectionMatrix(uiCam.combined); batch.begin();
        for (Btn b : btns) {
            BitmapFont font = b.h >= 44 ? f26 : f18;
            font.setColor(b.hover ? new Color(0.15f, 0.05f, 0.1f, 1) : Color.WHITE);
            gl.setText(font, b.label);
            font.draw(batch, b.label, b.x, b.y + b.h / 2 + gl.height / 2, b.w, Align.center, false);
        }
        batch.end();
    }

    void ui(Runnable r) {
        Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.setProjectionMatrix(uiCam.combined); sr.begin(ShapeRenderer.ShapeType.Filled); r.run(); sr.end();
    }

    void text(BitmapFont font, String s, float cx, float y, Color c) {
        batch.setProjectionMatrix(uiCam.combined); batch.begin();
        font.setColor(c); font.draw(batch, s, cx - 500, y, 1000, Align.center, false);
        batch.end();
    }

    static boolean vis(float x, float x0, float x1) { return x > x0 - 150 && x < x1 + 150; }

    static String fmt(float t) { int s = (int) t; return String.format("%d:%02d", s / 60, s % 60); }

    @Override public void dispose() {
        save.flush();
        batch.dispose(); sr.dispose(); face.dispose(); vignette.dispose();
        f18.dispose(); f26.dispose(); f46.dispose(); f110.dispose();
    }
}
