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
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.Deflater;

/** Screens, input, camera, lighting, and turning rule events into sound, particles and text. */
public class HolyGhosted extends ApplicationAdapter {
    enum Screen { TITLE, NIGHTS, INTRO, PLAY, PAUSED, SETTINGS, UNMASK }

    static final String GAME_TITLE = "ST FRANCIS' REVENGE";
    static final String YELL = "DIDDLE DIDDLE, I WANT TO DIDDLE YOU!";
    /** Must match YELLS in tools/make_voices.py (file yellN.wav). */
    static final String[] LINES = {
            YELL, "FEE, FI, FO, FUM, I SMELL A LAPSED CATHOLIC!", "REPENT! REPENT! ...FOR YOUR POSTURE!", "COME BACK! I HAVE PAMPHLETS!",
            "SAY THREE HAIL MARYS AND HOLD STILL!", "THE COLLECTION PLATE IS COMING FOR YOU!", "THOU SHALT NOT RUN IN MY HALLWAY!",
            "WHO ATE THE COMMUNION WAFERS?!", "YOUR SOUL IS OVERDUE!", "SIT DOWN! THIS HOMILY IS NINETY MINUTES!",
            "I CAN SMELL YOUR SINS FROM HERE!", "BLESS YOU! BLESS YOU! BLESS YOUUUU!", "PEACE BE WITH YOU! GET BACK HERE!", "KNEEL, SINNER! KNEEL!"};
    String yellText = YELL; int lastLine = -1; float speechUntil;
    static final String[] BONKS = {"BONK!", "SMASH!", "HAIL MARY!", "ON THE NOGGIN!", "CRACK!", "BLESS YOU!", "AMEN!"};

    final String[] args;
    boolean solo, autoplay, skipIntro; String shotFile; float shotAt = -1; int fast = 1; long seedArg = -1; int startNightArg = 1; int startRoundArg;
    String sceneArg;

    Screen screen = Screen.TITLE, settingsReturn = Screen.TITLE;
    Save save; Sfx sfx; Scenes scenes;
    SpriteBatch batch; ShapeRenderer sr;
    OrthographicCamera worldCam, uiCam; ExtendViewport worldVp, uiVp;
    BitmapFont f18, f26, f46, f110;
    Texture face, moatFace, vignette, lightDot;
    FrameBuffer lightFbo;
    final GlyphLayout gl = new GlyphLayout();
    final Matrix4 screenProj = new Matrix4();

    House h; House demo; Bot autoBot, demoBot;
    boolean endless; int storyNight = 1, round = 1;
    final House.Input in = new House.Input();
    int pending;
    float acc, time, freezeT, shake, flash, redFlash, lightningT = 6, thunderDelay = -1;
    float yellT, screamBubbleT, stepT, fStepT, bannerT, hintT, introCardT, bellSwing;
    boolean escapeFired;
    String banner = ""; Color bannerColor = new Color(Color.WHITE);
    boolean savedResult;
    final Vector2 camPos = new Vector2();
    final float[] headOut = new float[4];
    int ghostMode; float gx, gy, gt;

    static class Part { float x, y, vx, vy, life, max, size, grav; Color c = new Color(); boolean square; }
    static class Floater { String text; float x, y, life; Color c = new Color(); BitmapFont font; }
    final List<Part> parts = new ArrayList<>();
    final List<Floater> floaters = new ArrayList<>();

    static class Btn { String label; float x, y, w, h; boolean hover, enabled = true; }
    final List<Btn> btns = new ArrayList<>();
    final Vector3 mouse = new Vector3();

    public HolyGhosted(String[] args) {
        this.args = args;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--solo" -> solo = true;
                case "--autoplay" -> autoplay = true;
                case "--skip-intro" -> skipIntro = true;
                case "--night" -> startNightArg = Integer.parseInt(args[++i]);
                case "--endless" -> startRoundArg = Integer.parseInt(args[++i]);
                case "--scene" -> sceneArg = args[++i];
                case "--shot" -> { shotFile = args[++i]; shotAt = Float.parseFloat(args[++i]); }
                case "--fast" -> fast = Integer.parseInt(args[++i]);
                case "--seed" -> seedArg = Long.parseLong(args[++i]);
                default -> { }
            }
        }
    }

    @Override public void create() {
        save = new Save(); sfx = new Sfx(); scenes = new Scenes(this);
        sfx.sfxVol = save.sound; sfx.musicVol = save.music;
        batch = new SpriteBatch(); sr = new ShapeRenderer();
        worldCam = new OrthographicCamera(); uiCam = new OrthographicCamera();
        worldVp = new ExtendViewport(1280, 720, worldCam); uiVp = new ExtendViewport(1280, 720, uiCam);
        FreeTypeFontGenerator gen = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Poppins-Bold.ttf"));
        f18 = font(gen, 18, 0); f26 = font(gen, 26, 2); f46 = font(gen, 46, 3); f110 = font(gen, 110, 5);
        gen.dispose();
        face = tex("sprites/face.png"); moatFace = tex("sprites/moat.png");
        vignette = radial(256, 0.55f, 0.92f, true);
        lightDot = radial(128, 0, 1, false);
        if (save.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        newDemo();
        if (sceneArg != null) {
            if (sceneArg.equals("intro")) { screen = Screen.INTRO; scenes.startIntro(); }
            else if (sceneArg.equals("unmask")) { startNight(4); h.f.state = House.FState.KO; h.state = House.State.WON; screen = Screen.UNMASK; scenes.startUnmask(h); }
        } else if (startRoundArg > 0) startEndless(startRoundArg, House.LIVES);
        else if (solo) { if (startNightArg == 1 && !skipIntro) { screen = Screen.INTRO; scenes.startIntro(); } else startNight(startNightArg); }
    }

    Texture tex(String path) {
        Texture t = new Texture(Gdx.files.internal(path), true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return t;
    }

    BitmapFont font(FreeTypeFontGenerator gen, int size, int border) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size; p.borderWidth = border; p.borderColor = new Color(0.05f, 0.02f, 0.08f, 1);
        p.minFilter = Texture.TextureFilter.Linear; p.magFilter = Texture.TextureFilter.Linear;
        BitmapFont f = gen.generateFont(p); f.setUseIntegerPositions(false);
        return f;
    }

    /** vignette: dark edges. light: white centre fading out. */
    Texture radial(int n, float inner, float maxA, boolean vig) {
        Pixmap pm = new Pixmap(n, n, Pixmap.Format.RGBA8888);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            float dx = (x - n / 2f) / (n / 2f), dy = (y - n / 2f) / (n / 2f);
            if (vig) {
                float d = (float) Math.sqrt(dx * dx * 0.8f + dy * dy * 1.1f);
                float a = MathUtils.clamp((d - inner) / 0.75f, 0, 1);
                pm.setColor(0.02f, 0, 0.04f, a * a * maxA);
            } else {
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                float a = MathUtils.clamp(1 - d, 0, 1);
                pm.setColor(1, 1, 1, a * a);
            }
            pm.drawPixel(x, y);
        }
        Texture t = new Texture(pm); t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); pm.dispose();
        return t;
    }

    void newDemo() { demo = new House(Night.story(MathUtils.random(1, 4)), MathUtils.random(1, 1_000_000)); demoBot = new Bot(0.95f, true, MathUtils.random(1000)); }

    long seed() { return seedArg >= 0 ? seedArg : MathUtils.random(1, 1_000_000); }

    void startNight(int n) {
        endless = false; storyNight = n;
        begin(new House(Night.story(n), seed()));
    }

    void startEndless(int r, int lives) {
        endless = true; round = r;
        begin(new House(Night.endless(r), seed(), lives));
    }

    void begin(House house) {
        h = house;
        autoBot = autoplay ? new Bot(0.9f, true, 3) : null;
        parts.clear(); floaters.clear(); ghostMode = 0; savedResult = false; escapeFired = false;
        acc = 0; freezeT = 0; shake = 0; redFlash = 0; yellT = 0; screamBubbleT = 0; hintT = h.night.number == 1 && !endless ? 16 : 0;
        introCardT = 3.2f; lastLine = -1; speechUntil = 0;
        camPos.set(h.p.x, h.floorY(h.p.floor) + 170);
        bannerT = 0;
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
            case NIGHTS -> nights(dt);
            case INTRO -> { sfx.stopMusic(); if (scenes.intro(dt)) { sfx.stop("rain"); startNight(1); } }
            case PLAY -> play(dt);
            case PAUSED -> { drawGame(h, true, 0); paused(); }
            case SETTINGS -> { if (settingsReturn == Screen.PAUSED) drawGame(h, true, 0); else drawGame(demo, false, 0); settings(); }
            case UNMASK -> scenes.unmask(dt);
        }
        flushButtons();

        if (shotFile != null && time >= shotAt) {
            Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.absolute(shotFile), pm, Deflater.DEFAULT_COMPRESSION, true);
            pm.dispose(); shotFile = null; Gdx.app.exit();
        }
    }

    // ----------------------- menus -----------------------
    void demoTick(float dt) {
        sfx.music(false);
        acc += dt;
        House.Input din = new House.Input();
        while (acc >= House.DT) {
            demoBot.think(demo, din); demo.step(din); acc -= House.DT;
            if (demo.state == House.State.WON && demo.stateT > 3 || demo.state == House.State.LOST && demo.stateT > 2) newDemo();
        }
        tickFx(dt, false);
        drawGame(demo, false, dt);
    }

    void title(float dt) {
        demoTick(dt);
        float cx = uiVp.getWorldWidth() / 2;
        ui(() -> { sr.setColor(0, 0, 0, 0.6f); sr.rect(cx - 460, 110, 920, 530); });
        batch.setProjectionMatrix(uiCam.combined); batch.begin();
        f110.getData().setScale(0.78f);
        f110.setColor(1f, 0.85f, 0.3f, 1);
        f110.draw(batch, GAME_TITLE, cx - 460, 610, 920, Align.center, false);
        f110.getData().setScale(1f);
        f26.setColor(0.85f, 0.8f, 0.95f, 1);
        f26.draw(batch, "A screaming friar. Four haunted nights. One holy vase.", cx - 460, 490, 920, Align.center, false);
        f18.setColor(0.7f, 0.9f, 0.7f, 1);
        String prog = "Nights unlocked: " + save.nightsUnlocked + "/4" + (save.beatStory ? "  (story beaten)" : "") + "     Endless best: " + save.endlessBest + " rounds";
        f18.draw(batch, prog, cx - 460, 448, 920, Align.center, false);
        batch.end();
        if (button("STORY", cx - 140, 350, 280, 56) || Gdx.input.isKeyJustPressed(Keys.ENTER)) { sfx.play("click"); screen = Screen.NIGHTS; }
        if (button("ENDLESS", cx - 140, 282, 280, 56)) { sfx.play("click"); startEndless(1, House.LIVES); }
        if (button("SETTINGS", cx - 140, 214, 280, 50)) { sfx.play("click"); settingsReturn = Screen.TITLE; screen = Screen.SETTINGS; }
        if (button("QUIT", cx - 140, 150, 280, 50) || Gdx.input.isKeyJustPressed(Keys.ESCAPE)) Gdx.app.exit();
    }

    void nights(float dt) {
        demoTick(dt);
        float cx = uiVp.getWorldWidth() / 2;
        ui(() -> { sr.setColor(0, 0, 0, 0.7f); sr.rect(cx - 420, 90, 840, 560); });
        text(f46, "STORY", cx, 620, Color.WHITE);
        for (int n = 1; n <= Night.STORY_NIGHTS; n++) {
            Night nt = Night.story(n);
            boolean open = n <= save.nightsUnlocked;
            float y = 520 - (n - 1) * 72;
            String best = save.bestTimes[n] > 0 ? "   best " + fmt(save.bestTimes[n]) : "";
            if (button(open ? nt.title + best : "NIGHT " + n + ": LOCKED", cx - 360, y, 720, 56, open)) {
                sfx.play("click");
                if (n == 1) { screen = Screen.INTRO; scenes.startIntro(); } else startNight(n);
            }
        }
        if (button("BACK", cx - 140, 120, 280, 50) || Gdx.input.isKeyJustPressed(Keys.ESCAPE)) { sfx.play("click"); screen = Screen.TITLE; }
        if (Gdx.input.isKeyJustPressed(Keys.ENTER)) { screen = Screen.INTRO; scenes.startIntro(); }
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
        if (h.state == House.State.WON && !endless && storyNight == Night.STORY_NIGHTS && h.stateT > 3.5f) {
            markWin(); screen = Screen.UNMASK; scenes.startUnmask(h); return;
        }
        if (h.state == House.State.WON && endless && h.stateT > 4.5f) {
            int lives = Math.min(5, h.p.lives + (round % 2 == 0 ? 1 : 0));
            save.endlessBest = Math.max(save.endlessBest, round); save.flush();
            startEndless(round + 1, lives);
            showBanner("ROUND " + round + (lives > h.p.lives ? "   +1 LIFE" : ""), new Color(1f, 0.85f, 0.3f, 1), 2.5f);
            return;
        }
        endOverlay();
    }

    void latchKeys() {
        if (Gdx.input.isKeyJustPressed(Keys.SPACE)) pending |= House.Input.JUMP;
        if (Gdx.input.isKeyJustPressed(Keys.J) || Gdx.input.isKeyJustPressed(Keys.E) || Gdx.input.isKeyJustPressed(Keys.CONTROL_LEFT)) pending |= House.Input.THROW;
        if (Gdx.input.isKeyJustPressed(Keys.F) || Gdx.input.isKeyJustPressed(Keys.L)) pending |= House.Input.SWING;
        if (Gdx.input.isKeyJustPressed(Keys.W) || Gdx.input.isKeyJustPressed(Keys.UP)) pending |= House.Input.USE;
        if (Gdx.input.isKeyJustPressed(Keys.SHIFT_LEFT) || Gdx.input.isKeyJustPressed(Keys.SHIFT_RIGHT) || Gdx.input.isKeyJustPressed(Keys.K)) pending |= House.Input.SCREAM;
    }

    void readInput() {
        in.clear();
        if (Gdx.input.isKeyPressed(Keys.A) || Gdx.input.isKeyPressed(Keys.LEFT)) in.moveX -= 1;
        if (Gdx.input.isKeyPressed(Keys.D) || Gdx.input.isKeyPressed(Keys.RIGHT)) in.moveX += 1;
        in.duck = Gdx.input.isKeyPressed(Keys.S) || Gdx.input.isKeyPressed(Keys.DOWN);
    }

    void markWin() {
        if (savedResult || autoBot != null) { savedResult = true; return; }
        savedResult = true;
        if (!endless) {
            if (save.bestTimes[storyNight] <= 0 || h.time < save.bestTimes[storyNight]) save.bestTimes[storyNight] = h.time;
            save.nightsUnlocked = Math.max(save.nightsUnlocked, Math.min(Night.STORY_NIGHTS, storyNight + 1));
            if (storyNight == Night.STORY_NIGHTS) save.beatStory = true;
            save.flush();
        }
    }

    void endOverlay() {
        boolean won = h.state == House.State.WON, lost = h.state == House.State.LOST;
        if (!(won && h.stateT > 4.5f || lost && h.stateT > 2.2f)) return;
        if (!savedResult) { sfx.play(won ? "win" : "lose"); }
        if (won) markWin(); else if (!savedResult) { savedResult = true; if (endless && autoBot == null) { save.endlessBest = Math.max(save.endlessBest, round - 1); save.flush(); } }
        float cx = uiVp.getWorldWidth() / 2;
        ui(() -> { sr.setColor(0, 0, 0, 0.72f); sr.rect(cx - 400, 160, 800, 440); });
        batch.setProjectionMatrix(uiCam.combined); batch.begin();
        String head, stats;
        if (won) {
            head = "NIGHT " + storyNight + " CLEARED";
            stats = "Time: " + fmt(h.time) + "    Best: " + fmt(save.bestTimes[storyNight]) + "\nBonks: " + h.f.hits + "    Times caught: " + h.caughtCount
                    + "\n\nHe got away... " + Night.story(storyNight + 1).title + " is unlocked.";
        } else if (endless) {
            head = "ENDLESS OVER";
            stats = "Rounds cleared: " + (round - 1) + "    Best: " + save.endlessBest + "\nBonks this round: " + h.f.hits;
        } else {
            head = "ST FRANCIS GOT YOU";
            stats = h.night.title + "\nLasted " + fmt(h.time) + "    Bonks: " + h.f.hits + "    Clues found: " + h.cluesFound + "/3";
        }
        f46.setColor(won ? new Color(1f, 0.85f, 0.3f, 1) : new Color(1f, 0.35f, 0.3f, 1));
        f46.draw(batch, head, cx - 400, 560, 800, Align.center, true);
        f26.setColor(Color.WHITE);
        f26.draw(batch, stats, cx - 380, 470, 760, Align.center, true);
        batch.end();
        String again = won ? "NEXT NIGHT" : endless ? "PLAY AGAIN" : "RETRY NIGHT";
        if (button(again, cx - 300, 190, 280, 56) || Gdx.input.isKeyJustPressed(Keys.ENTER)) {
            sfx.play("click");
            if (won) startNight(storyNight + 1); else if (endless) startEndless(1, House.LIVES); else startNight(storyNight);
        }
        if (button("TITLE", cx + 20, 190, 280, 56) || Gdx.input.isKeyJustPressed(Keys.ESCAPE)) { sfx.play("click"); screen = Screen.TITLE; }
    }

    void paused() {
        sfx.music(false);
        float cx = uiVp.getWorldWidth() / 2;
        ui(() -> { sr.setColor(0, 0, 0, 0.65f); sr.rect(0, 0, uiVp.getWorldWidth(), uiVp.getWorldHeight()); });
        text(f46, "PAUSED", cx, 580, Color.WHITE);
        text(f18, "A/D move   SPACE jump (mash when lassoed)   S duck   W door / wardrobe / altar", cx, 500, new Color(0.85f, 0.8f, 0.95f, 1));
        text(f18, "J or E throw vase   F swing candelabra   SHIFT scream   ESC pause", cx, 472, new Color(0.85f, 0.8f, 0.95f, 1));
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
    String[] names(House h) { return Draw.floorNames(h.night.theme); }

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
                    if (MathUtils.randomBoolean(0.5f)) say("bark_bonk", "MY HALO!", true);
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
                    ghostMode = 2; gt = 0; gx = p.x; gy = h.floorY(p.floor) + 80;
                    if (bannerT < 1) showBanner("THE HOLY GHOST FLED TO ANOTHER VASE (" + names(h)[e.floor] + ")", new Color(0.9f, 0.9f, 1f, 1), 3f);
                }
                case House.E_WRONG_HOLY -> showBanner("IT HAS TO BE BLESSED AT THE ALTAR FIRST!", new Color(1f, 0.6f, 0.4f, 1), 3f);
                case House.E_PICKUP -> {
                    sfx.play("pickup", 0.7f, 0);
                    if (e.a == 1) { sfx.play("glow", 0.9f, 0); showBanner("GOT IT! NOW BLESS IT AT THE ALTAR (" + names(h)[h.altarFloor] + ")", new Color(1f, 0.95f, 0.6f, 1), 3.2f); }
                }
                case House.E_CLUE -> {
                    sfx.play("clue", 0.9f, 0); sparkle(e.x, wy + 90, 14);
                    House.Pedestal hp = h.holyPedestal();
                    String msg = switch (e.a) {
                        case 1 -> "CLUE 1/3: \"The Holy Ghost sleeps on the " + (hp == null ? "?" : names(h)[hp.floor]) + " floor.\"";
                        case 2 -> "CLUE 2/3: \"Look for the " + (hp == null ? "?" : Draw.VASE_NAMES[hp.color]) + " vase.\"";
                        default -> "CLUE 3/3: THE HOLY GHOST WAKES UP!";
                    };
                    showBanner(msg, new Color(1f, 0.92f, 0.65f, 1), 4f);
                }
                case House.E_REVEAL -> { sfx.play("holy", 0.6f, 0); flash = 0.6f; }
                case House.E_LOCKED -> { sfx.play("locked", 0.8f, 0); floater("It won't budge... find the clues", e.x, wy + 230, new Color(0.9f, 0.85f, 1f, 1), f26); }
                case House.E_CHARGE_START -> { sfx.play("charge", 0.9f, 0); floater("Blessing...", e.x, wy + 250, new Color(1f, 0.95f, 0.6f, 1), f26); }
                case House.E_CHARGE_CANCEL -> { sfx.stop("charge"); floater("interrupted!", e.x, wy + 250, Color.WHITE, f18); }
                case House.E_CHARGED -> {
                    sfx.play("holy", 0.8f, 0); flash = 0.5f; sparkle(e.x, wy + 140, 20);
                    showBanner("BLESSED! HIT HIM WITH IT!   (he's furious now)", new Color(1f, 0.95f, 0.6f, 1), 3f);
                    say("bark_rage", "PUT THAT VASE DOWN, MY SON!", true);
                }
                case House.E_CANDLE_GET -> { sfx.play("pickup", 0.8f, 0); floater("CANDELABRA! (F to swing)", e.x, wy + 240, new Color(1f, 0.8f, 0.4f, 1), f26); }
                case House.E_SWING -> sfx.play("swing", 0.9f, 0);
                case House.E_CANDLE_HIT -> {
                    sfxAt("clang", 1, e.floor, e.x); sfxAt("dizzy", 0.7f, e.floor, e.x);
                    burst(e.x, wy + 150, 14, new Color(1f, 0.7f, 0.2f, 1), 300, false);
                    floater("CLANG!", e.x, wy + 230, new Color(1f, 0.8f, 0.3f, 1), f46); shake = 9; freezeT = 0.06f; yellT = 0;
                }
                case House.E_CANDLE_BREAK -> { sfx.play("barrel_smash", 0.6f, 0); burst(e.x + p.facing * 40, wy + 90, 10, new Color(0.8f, 0.65f, 0.22f, 1), 200, true); floater("candelabra broke", e.x, wy + 200, Color.WHITE, f18); }
                case House.E_LASSO_WIND -> { sfxAt("francis_grunt", 0.8f, e.floor, e.x); floater("ROSARY!", e.x, wy + 240, new Color(1f, 0.4f, 0.35f, 1), f26); }
                case House.E_LASSO_HIT -> { sfx.play("whip", 1, 0); shake = 6; screamBubbleT = 0; say("bark_lasso", "THE ROSARY HAS YOU NOW!", true); }
                case House.E_LASSO_FREE -> { sfx.play("whip", 0.6f, 0); floater("BROKE FREE!", e.x, wy + 220, new Color(0.5f, 1f, 0.6f, 1), f26); }
                case House.E_LASSO_MISS -> { }
                case House.E_MASH -> sfx.play("mash", 0.6f, 0);
                case House.E_BARREL_SPAWN -> sfxAt("barrel", 0.8f, e.floor, e.x);
                case House.E_BARREL_HIT_P -> { sfx.play("barrel_smash", 1, 0); sfx.play("smack", 0.7f, 0); floater("BARRELED", e.x, wy + 230, new Color(1f, 0.6f, 0.4f, 1), f26); burst(e.x, wy + 30, 12, new Color(0.38f, 0.22f, 0.1f, 1), 260, true); shake = 8; }
                case House.E_BARREL_HIT_F -> { sfxAt("barrel_smash", 1, e.floor, e.x); floater("STRIKE!", e.x, wy + 230, new Color(1f, 0.9f, 0.3f, 1), f46); burst(e.x, wy + 30, 12, new Color(0.38f, 0.22f, 0.1f, 1), 260, true); yellT = 0; }
                case House.E_BARREL_SMASH -> { sfxAt("barrel_smash", 0.7f, e.floor, e.x); burst(e.x, wy + 30, 10, new Color(0.38f, 0.22f, 0.1f, 1), 220, true); burst(e.x, wy + 30, 8, new Color(0.5f, 0.05f, 0.15f, 1), 160, false); }
                case House.E_BELL_WARN -> { sfx.play("bell_warn", 0.8f, 0); showBanner("THE BELLS ARE ABOUT TO RING! DUCK ON THE TOP FLOORS", new Color(1f, 0.85f, 0.4f, 1), 2.4f); }
                case House.E_BELL -> {
                    sfx.play("bell", 1, 0); shake = 14; bellSwing = 1;
                    if ((e.a & 1) != 0) floater("DONNNG", p.x, h.floorY(p.floor) + 240, new Color(1f, 0.85f, 0.3f, 1), f46);
                    if ((e.a & 2) != 0) floater("DONNNG", f.x, h.floorY(f.floor) + 240, new Color(1f, 0.85f, 0.3f, 1), f46);
                }
                case House.E_DOOR -> { sfxAt("door", 0.9f, e.floor, e.x); if (e.a == 1) sfxAt("slam", 0.8f, e.floor, e.x); }
                case House.E_ARRIVE -> { sfxAt(e.a == 1 ? "slam" : "door", 0.6f, e.floor, e.x); if (e.a == 1 && p.floor == e.floor) floater("HE FOLLOWED YOU", e.x, wy + 240, new Color(1f, 0.4f, 0.35f, 1), f26); }
                case House.E_HIDE -> {
                    sfxAt("wardrobe", 1, e.floor, e.x); screamBubbleT = 0;
                    if (e.a == 1) floater("HE SAW YOU", f.x, h.floorY(f.floor) + 240, new Color(1f, 0.4f, 0.35f, 1), f26);
                }
                case House.E_UNHIDE -> sfxAt("wardrobe", 0.8f, e.floor, e.x);
                case House.E_CHECK -> { sfxAt("wardrobe", 1, e.floor, e.x); if (e.a == 0) floater("empty...", e.x, wy + 240, new Color(0.8f, 0.8f, 0.9f, 1), f18); }
                case House.E_YELL -> randomYell();
                case House.E_WINDUP -> { sfxAt("francis_grunt", 1, e.floor, e.x); floater("!", f.x, wy + 230, new Color(1f, 0.3f, 0.3f, 1), f46); }
                case House.E_FACEPLANT -> { sfxAt("faceplant", 1, e.floor, e.x); dust(e.x + f.facing * 60, wy, 14); floater("FACEPLANT", e.x, wy + 120, new Color(1f, 0.7f, 0.4f, 1), f26); shake = Math.max(shake, 5); say("bark_faceplant", "OOF. ...AMEN.", true); }
                case House.E_BOOK -> sfxAt("book", 0.9f, e.floor, e.x);
                case House.E_BOOK_HIT -> { sfx.play("smack", 1, 0); floater("HYMNAL TO THE FACE", e.x, wy + 230, new Color(1f, 0.6f, 0.5f, 1), f26); shake = 6; screamBubbleT = 0; }
                case House.E_CAUGHT -> {
                    sfx.play("caught", 1, 0); sfx.stop("charge"); shake = 14; redFlash = 1; freezeT = 0.25f;
                    showBanner(e.a > 0 ? "CAUGHT!  " + e.a + (e.a == 1 ? " LIFE LEFT" : " LIVES LEFT") : "CAUGHT!", new Color(1f, 0.35f, 0.3f, 1), 2f);
                }
                case House.E_RESPAWN -> { floater("you wriggled free!", e.x, wy + 240, Color.WHITE, f26); dust(e.x, wy, 10); }
                case House.E_SCREAM -> { sfx.play("scream", 1, 0); screamBubbleT = House.SCREAM_TIME; }
                case House.E_AIR -> floater("NEED AIR!", e.x, wy + 240, Color.WHITE, f26);
                case House.E_RECOVER -> sfxAt("francis_grunt", 0.6f, e.floor, e.x);
                case House.E_VASE_BACK -> sparkle(e.x, wy + 90, 6);
                case House.E_LOSE -> say("yell0", YELL, true);
                case House.E_WIN -> { if (endless) showBanner("ROUND " + round + " CLEARED", new Color(1f, 0.85f, 0.3f, 1), 3.5f); }
                default -> { }
            }
        }
    }

    void sfxAt(String n, float v, int floor, float x) { sfx.at(n, v, floor, x, h.p.floor, h.p.x); }

    /** St Francis says something: plays the voice file and shows the bubble. force = interrupt whatever he was saying. */
    void say(String sound, String text, boolean force) {
        if (!force && time < speechUntil) return;
        if (force) for (int i = 0; i < LINES.length; i++) sfx.stop("yell" + i);
        sfxAt(sound, 1, h.f.floor, h.f.x);
        yellText = text; yellT = 0.9f + text.length() * 0.075f; speechUntil = time + yellT;
    }

    void randomYell() {
        int i = lastLine < 0 ? 0 : MathUtils.random(LINES.length - 1);
        if (i == lastLine) i = (i + 1) % LINES.length;
        lastLine = i;
        say("yell" + i, LINES[i], false);
    }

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
        bannerT -= dt; yellT -= dt; screamBubbleT -= dt; hintT -= dt; gt += dt; introCardT -= dt;
        bellSwing *= (float) Math.exp(-dt * 0.8f);
        House cur = screen == Screen.PLAY ? h : demo;
        boolean storm = cur == null || cur.night.theme != Night.BASEMENT;
        lightningT -= dt;
        if (lightningT <= 0) { if (storm) { flash = 1; thunderDelay = 0.35f; } lightningT = MathUtils.random(8f, 20f); }
        if (thunderDelay > 0 && (thunderDelay -= dt) <= 0 && sounds) sfx.play("thunder", 0.7f, 0);
        if (!sounds || h == null || screen != Screen.PLAY) return;
        House.Player p = h.p;
        if (p.hidden < 0 && p.transitDoor < 0 && p.grounded() && p.runT > 0 && (stepT -= dt) <= 0) {
            stepT = p.screamT > 0 ? 0.16f : 0.28f; sfx.play("step", 0.5f, 0);
        }
        if (h.f.state == House.FState.CHASE && (fStepT -= dt) <= 0) { fStepT = 0.3f; sfxAt("step", 0.6f, h.f.floor, h.f.x); }
        if (h.state == House.State.WON && !endless && storyNight < Night.STORY_NIGHTS && h.stateT > 2.2f && !escapeFired) {
            escapeFired = true; sfxAt("escape", 1, h.f.floor, h.f.x); say("bark_escape", "THIS ISN'T OVER! I'LL BE AT THE EIGHT O'CLOCK MASS!", true);
        }
    }

    // ======================= drawing =======================
    void drawGame(House h, boolean hud, float dt) {
        House.Player p = h.p; House.Francis f = h.f;
        float tx = p.x, ty = h.floorY(p.floor) + 170;
        if (p.transitDoor >= 0) { House.Door d = h.doors.get(p.transitDoor); tx = d.x; ty = h.floorY(d.floor) + 170; }
        float k = 1 - (float) Math.exp(-dt * 7);
        camPos.x += (tx - camPos.x) * k; camPos.y += (ty - camPos.y) * (1 - (float) Math.exp(-dt * 5));
        if (dt == 0) camPos.set(tx, ty);
        worldVp.apply();
        worldCam.zoom = 1;
        float hw = worldVp.getWorldWidth() / 2;
        float maxY = h.floorY(h.floors - 1) + 180;
        float cx = MathUtils.clamp(camPos.x, Math.min(hw - 120, h.W / 2), Math.max(h.W - hw + 120, h.W / 2)), cy = MathUtils.clamp(camPos.y, 300, Math.max(300, maxY));
        worldCam.position.set(cx + MathUtils.random(-shake, shake), cy + MathUtils.random(-shake, shake), 0);
        worldCam.update();
        drawWorld(h, cx - hw - 100, cx + hw + 100, true, null);
        uiVp.apply();
        batch.setProjectionMatrix(uiCam.combined);
        batch.begin(); batch.setColor(1, 1, 1, 1);
        batch.draw(vignette, 0, 0, uiVp.getWorldWidth(), uiVp.getWorldHeight());
        batch.end();
        if (redFlash > 0) ui(() -> { sr.setColor(0.8f, 0, 0, redFlash * 0.4f); sr.rect(0, 0, uiVp.getWorldWidth(), uiVp.getWorldHeight()); });
        if (hud) hud(h);
    }

    /** Draws the house and everyone in it with the current worldCam. moatHead: draw Moat's face on St Francis. */
    void drawWorld(House h, float x0, float x1, boolean bubbles, Boolean moatHead) {
        House.Player p = h.p; House.Francis f = h.f;
        float lookX = p.x, lookY = h.floorY(p.floor) + 140;
        int th = h.night.theme;
        Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.setProjectionMatrix(worldCam.combined);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        Draw.house(sr, h, x0, x1, flash, time, lookX, lookY, MathUtils.sin(time * 3) * bellSwing);
        float charge = p.chargeT > 0 ? 1 - p.chargeT / House.CHARGE_TIME : p.heldCharged ? 0.3f : 0;
        if (vis(h.altarX, x0, x1)) Draw.altar(sr, h.altarX, h.floorY(h.altarFloor), time, charge);
        for (House.Door d : h.doors) if (vis(d.x, x0, x1)) Draw.door(sr, d, h.floorY(d.floor), th);
        for (int i = 0; i < h.wardrobes.size(); i++) {
            House.Wardrobe w = h.wardrobes.get(i);
            if (vis(w.x, x0, x1)) Draw.wardrobe(sr, w, h.floorY(w.floor), p.hidden == i, time, f.floor == w.floor ? Math.signum(f.x - w.x) * 1.2f : 0, th);
        }
        for (House.Pedestal pd : h.pedestals) if (vis(pd.x, x0, x1)) Draw.pedestal(sr, pd, h.floorY(pd.floor), time, h.revealed);
        for (House.Stand st : h.stands) if (vis(st.x, x0, x1)) Draw.stand(sr, st, h.floorY(st.floor), time);
        for (House.Clue c : h.clues) if (!c.taken && vis(c.x, x0, x1)) Draw.clue(sr, c, h.floorY(c.floor), time);
        for (House.Book b : h.books) Draw.book(sr, b, h.floorY(b.floor), time);
        for (House.Barrel b : h.barrels) Draw.barrel(sr, b, h.floorY(b.floor));
        boolean yelling = yellT > 0;
        float fy = h.floorY(f.floor);
        House.Francis drawF = f;
        float escapeY = 0;
        if (h.state == House.State.WON && (endless || storyNight < Night.STORY_NIGHTS) && f.t > 2.2f && moatHead == null) {
            // blasted up through the ceiling
            drawF = new House.Francis(); drawF.x = f.x; drawF.facing = f.facing; drawF.state = House.FState.STUNNED; drawF.t = 0;
            escapeY = (f.t - 2.2f) * (f.t - 2.2f) * 900;
        }
        boolean rage = p.heldCharged || p.chargeT > 0;
        if (f.state != House.FState.DOOR || f.t < 0.2f) {
            if (drawF != f) Draw.francis(sr, drawF, fy + escapeY, time, lookX, lookY, yelling, false, false);
            else Draw.francis(sr, f, fy, time, lookX, lookY, yelling, moatHead != null && moatHead, rage);
        }
        for (House.Rope r : h.ropes) { Draw.ropeLoop(sr, r.x, h.floorY(r.floor) + House.ROPE_Y, time); Draw.rosaryLine(sr, Draw.handX, Draw.handY, r.x, h.floorY(r.floor) + House.ROPE_Y); }
        if (p.lassoed) Draw.rosaryLine(sr, Draw.handX, Draw.handY, p.x, h.floorY(p.floor) + p.jumpY + 75);
        float fhx = Draw.headX, fhy = Draw.headY;
        boolean drawP = p.hidden < 0 && p.transitDoor < 0 && !(p.invulnT > 0 && (int) (time * 14) % 2 == 0);
        boolean scared = f.floor == p.floor && Math.abs(f.x - p.x) < 380 && h.francisDangerous();
        if (drawP) Draw.player(sr, p, h.floorY(p.floor), time, scared, headOut);
        sr.end();

        batch.setProjectionMatrix(worldCam.combined);
        batch.begin();
        batch.setColor(Color.WHITE);
        if (drawP) {
            float w = headOut[2], ht = headOut[3];
            batch.draw(face, headOut[0] - w / 2, headOut[1], w, ht, 0, 0, face.getWidth(), face.getHeight(), p.facing < 0, false);
        }
        if (moatHead != null && moatHead) batch.draw(moatFace, fhx - 30, fhy - 40, 60, 88, 0, 0, moatFace.getWidth(), moatFace.getHeight(), f.facing < 0, false);
        f18.setColor(0.9f, 0.8f, 0.5f, 1);
        String[] nm = names(h);
        for (House.Door d : h.doors) if (vis(d.x, x0, x1))
            f18.draw(batch, nm[h.doors.get(d.partner).floor], d.x - 54, h.floorY(d.floor) + 251, 108, Align.center, false);
        batch.end();

        Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        if (drawP && p.candles > 0) Draw.heldCandelabra(sr, p, h.floorY(p.floor), time);
        if (drawP && p.holding) {
            float vx, vy;
            if (p.chargeT > 0) { vx = p.x; vy = h.floorY(p.floor) + 196; }
            else { vx = p.ducking ? p.x + p.facing * 50 : p.x + p.facing * 38; vy = h.floorY(p.floor) + p.jumpY + (p.ducking ? 10 : 100); }
            Draw.vase(sr, vx, vy, p.heldColor, time * 2, time, p.heldHoly, p.heldCharged);
        }
        if (drawP && p.dazeT > 0) Draw.stars(sr, p.x, h.floorY(p.floor) + p.jumpY + 190, time, 4);
        for (House.Vase v : h.vases) Draw.vase(sr, v.x, h.floorY(v.floor) + v.y - 20, v.color, v.spin, time, v.holy, v.charged);
        for (Part pt : parts) {
            sr.setColor(pt.c.r, pt.c.g, pt.c.b, pt.c.a * MathUtils.clamp(pt.life / pt.max * 1.5f, 0, 1));
            if (pt.square) sr.rect(pt.x, pt.y, pt.size, pt.size); else sr.circle(pt.x, pt.y, pt.size, 8);
        }
        drawGhost(h);
        sr.end();

        if (h.night.dark) lightMap(h, drawP);

        if (!bubbles) return;
        Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        float by = fy + escapeY + (f.state == House.FState.FACEPLANT || f.state == House.FState.LUNGE ? 80 : 200);
        boolean showYell = yelling && (f.state != House.FState.DOOR) && (f.state != House.FState.KO || escapeY > 0);
        boolean showScream = screamBubbleT > 0 && drawP;
        boolean showMash = p.lassoed;
        sr.begin(ShapeRenderer.ShapeType.Filled);
        if (showYell) bubble(h, f.x, by, yellText, f26, new Color(1f, 0.95f, 0.9f, 1));
        if (showScream) bubble(h, p.x, h.floorY(p.floor) + p.jumpY + 200, "AAAAAAHHHH!", f26, Color.WHITE);
        sr.end();
        batch.begin();
        if (showYell) bubbleText(h, f.x, by, yellText, f26, new Color(0.5f, 0.05f, 0.05f, 1));
        if (showScream) bubbleText(h, p.x, h.floorY(p.floor) + p.jumpY + 200, "AAAAAAHHHH!", f26, new Color(0.1f, 0.1f, 0.3f, 1));
        if (showMash) { f46.setColor(1f, 0.9f, 0.3f, 0.6f + 0.4f * MathUtils.sin(time * 20)); f46.draw(batch, "MASH SPACE!", p.x - 200, h.floorY(p.floor) + 300, 400, Align.center, false); }
        for (Floater fl : floaters) {
            fl.font.setColor(fl.c.r, fl.c.g, fl.c.b, MathUtils.clamp(fl.life, 0, 1));
            fl.font.draw(batch, fl.text, fl.x - 300, fl.y, 600, Align.center, false);
        }
        batch.end();
    }

    /** Monastery basement: render lights into a buffer, then multiply it over the scene. */
    void lightMap(House h, boolean drawP) {
        int w = Gdx.graphics.getBackBufferWidth(), ht = Gdx.graphics.getBackBufferHeight();
        if (w <= 0 || ht <= 0) return;
        if (lightFbo == null || lightFbo.getWidth() != w || lightFbo.getHeight() != ht) {
            if (lightFbo != null) lightFbo.dispose();
            lightFbo = new FrameBuffer(Pixmap.Format.RGBA8888, w, ht, false);
        }
        lightFbo.begin();
        Gdx.gl.glViewport(0, 0, w, ht);
        Gdx.gl.glClearColor(0.012f, 0.01f, 0.025f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.setProjectionMatrix(worldCam.combined);
        batch.begin();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        House.Player p = h.p;
        if (p.hidden < 0) light(p.x, h.floorY(p.floor) + p.jumpY + 100, p.candles > 0 ? 480 : 280, 1f, 0.9f, 0.75f, 1);
        for (int fl = 0; fl < h.floors; fl++) for (float wx = Draw.decoStart(fl); wx < h.W - 100; wx += Draw.DECO_STEP) {
            float fk = 0.85f + 0.15f * MathUtils.sin(time * 13 + wx);
            light(wx + 175, h.floorY(fl) + 170, 150 * fk, 1f, 0.55f, 0.25f, 0.5f);
            light(wx + 525, h.floorY(fl) + 170, 150 * fk, 1f, 0.55f, 0.25f, 0.5f);
        }
        light(h.altarX, h.floorY(h.altarFloor) + 120, 300, 1f, 0.85f, 0.5f, 0.9f);
        for (House.Clue c : h.clues) if (!c.taken) light(c.x, h.floorY(c.floor) + 85, 170, 1f, 0.95f, 0.6f, 0.9f);
        for (House.Stand st : h.stands) if (st.has) light(st.x, h.floorY(st.floor) + 110, 200, 1f, 0.7f, 0.35f, 0.8f);
        House.Pedestal hp = h.holyPedestal();
        if (h.revealed && hp != null) light(hp.x, h.floorY(hp.floor) + 120, 320, 1f, 0.95f, 0.7f, 1);
        House.Francis f = h.f;
        if (f.state != House.FState.DOOR) light(f.x, h.floorY(f.floor) + 175, 150, 1f, 0.85f, 0.3f, 0.7f);
        if (ghostMode != 0) light(gx, gy + 40, 380, 1f, 1f, 0.85f, 1);
        if (f.state == House.FState.KO) light(f.x, h.floorY(f.floor) + 150, 500, 1f, 0.95f, 0.7f, 1);
        for (House.Vase v : h.vases) if (v.holy) light(v.x, h.floorY(v.floor) + v.y, 220, 1f, 0.95f, 0.6f, 1);
        if (flash > 0) { batch.setColor(1, 1, 1, flash * 0.5f); batch.draw(lightDot, worldCam.position.x - 3000, worldCam.position.y - 3000, 6000, 6000); }
        batch.end();
        lightFbo.end();
        Gdx.gl.glViewport(0, 0, w, ht);
        screenProj.setToOrtho2D(0, 0, w, ht);
        batch.setProjectionMatrix(screenProj);
        batch.begin();
        batch.setBlendFunction(GL20.GL_DST_COLOR, GL20.GL_ZERO);
        batch.setColor(Color.WHITE);
        batch.draw(lightFbo.getColorBufferTexture(), 0, 0, w, ht, 0, 0, w, ht, false, true);
        batch.end();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        worldVp.apply();
        batch.setProjectionMatrix(worldCam.combined);
    }

    void light(float x, float y, float r, float cr, float cg, float cb, float a) {
        batch.setColor(cr, cg, cb, a);
        batch.draw(lightDot, x - r, y - r, r * 2, r * 2);
    }

    void drawGhost(House h) {
        if (ghostMode == 0) return;
        if (ghostMode == 1) {
            float fx = h.f.x, fy = h.floorY(h.f.floor);
            float r = Math.max(40, 140 - gt * 30);
            float tx = fx + MathUtils.cos(gt * 3) * r, ty = fy + 120 + MathUtils.sin(gt * 3) * 30 + Math.min(gt, 3) * 20;
            gx += (tx - gx) * 0.08f; gy += (ty - gy) * 0.08f;
            Draw.ghost(sr, gx, gy, time, Math.min(1, gt * 2), 1.1f);
            if (MathUtils.randomBoolean(0.3f)) sparkle(gx, gy + 30, 1);
        } else {
            gy += 380 * Gdx.graphics.getDeltaTime(); gx += MathUtils.sin(gt * 8) * 3;
            Draw.ghost(sr, gx, gy, time, Math.max(0, 1 - gt / 1.6f), 0.8f);
            if (gt > 1.6f) ghostMode = 0;
        }
    }

    void bubble(House h, float x, float y, String s, BitmapFont font, Color c) {
        gl.setText(font, s);
        float w = gl.width + 30, ht = gl.height + 24;
        float bx = MathUtils.clamp(x - w / 2, 10, h.W - w - 10);
        sr.setColor(0, 0, 0, 0.6f); sr.rect(bx + 4, y - 4, w, ht);
        sr.setColor(c); sr.rect(bx, y, w, ht);
        sr.triangle(x - 10, y + 2, x + 10, y + 2, x - 4, y - 22);
    }

    void bubbleText(House h, float x, float y, String s, BitmapFont font, Color c) {
        gl.setText(font, s);
        float w = gl.width + 30, ht = gl.height + 24;
        float bx = MathUtils.clamp(x - w / 2, 10, h.W - w - 10);
        font.setColor(c);
        font.draw(batch, s, bx + 15, y + ht - 12);
    }

    String objective(House h) {
        House.Player p = h.p;
        String[] nm = names(h);
        if (p.holding && p.heldCharged) return "Hit St Francis with the blessed vase!";
        if (p.holding && p.heldHoly) return "Take it to the altar (" + nm[h.altarFloor] + ") and press W";
        if (h.revealed) { House.Pedestal hp = h.holyPedestal(); return "Grab the glowing vase" + (hp != null ? " (" + nm[hp.floor] + ")" : ""); }
        return "Find the clues: " + h.cluesFound + "/3";
    }

    void hud(House h) {
        if (screen == Screen.TITLE || screen == Screen.NIGHTS) return;
        House.Player p = h.p; House.Francis f = h.f;
        float W = uiVp.getWorldWidth(), H = uiVp.getWorldHeight();
        String[] nm = names(h);
        float rowH = h.floors > 3 ? 22 : 32;
        float mw = 300, mh = rowH * h.floors, mx = W - mw - 16, my = 16;
        ui(() -> {
            sr.setColor(0, 0, 0, 0.55f); sr.rect(mx - 6, my - 6, mw + 12, mh + 12);
            for (int fl = 0; fl < h.floors; fl++) {
                float ry = my + fl * rowH;
                sr.setColor(0.25f, 0.15f, 0.28f, 0.9f); sr.rect(mx, ry, mw, rowH - 6);
                sr.setColor(0.35f, 0.22f, 0.12f, 1); sr.rect(mx, ry, mw, 3);
            }
            for (House.Door d : h.doors) { sr.setColor(0.55f, 0.35f, 0.18f, 1); sr.rect(mx + d.x / h.W * mw - 2, my + d.floor * rowH + 3, 4, rowH - 14); }
            for (House.Wardrobe w : h.wardrobes) { sr.setColor(0.12f, 0.07f, 0.05f, 1); sr.rect(mx + w.x / h.W * mw - 3, my + w.floor * rowH + 3, 6, rowH - 10); }
            for (House.Pedestal pd : h.pedestals) if (pd.vase) {
                boolean holy = pd.holy && h.revealed;
                sr.setColor(holy ? new Color(1f, 0.95f, 0.5f, 0.6f + 0.4f * MathUtils.sin(time * 8)) : Draw.VASE[pd.color]);
                sr.circle(mx + pd.x / h.W * mw, my + pd.floor * rowH + 8, holy ? 5 : 2.5f, 8);
            }
            for (House.Clue c : h.clues) if (!c.taken) { sr.setColor(1f, 0.9f, 0.5f, 1); sr.rect(mx + c.x / h.W * mw - 3, my + c.floor * rowH + 6, 6, 8); }
            sr.setColor(1, 1, 1, 1); float ax = mx + h.altarX / h.W * mw, ay = my + h.altarFloor * rowH + 4; sr.rect(ax - 1, ay, 2, rowH - 12); sr.rect(ax - 4, ay + rowH - 18, 8, 2);
            float fpx = f.state == House.FState.DOOR ? -1 : mx + f.x / h.W * mw;
            if (fpx > 0) { sr.setColor(1f, 0.25f, 0.2f, 1); sr.circle(fpx, my + f.floor * rowH + rowH / 2 - 2, 5, 10); }
            if (p.transitDoor < 0) { sr.setColor(0.4f, 1f, 0.5f, 1); sr.circle(mx + p.x / h.W * mw, my + p.floor * rowH + rowH / 2 - 2, 5, 10); }
            float ready = MathUtils.clamp(1 - p.screamCd / House.SCREAM_CD, 0, 1);
            sr.setColor(0, 0, 0, 0.55f); sr.rect(16, H - 108, 200, 16);
            sr.setColor(ready >= 1 ? new Color(1f, 0.85f, 0.3f, 1) : new Color(0.6f, 0.55f, 0.4f, 1)); sr.rect(18, H - 106, 196 * ready, 12);
            float slotX = 16;
            if (p.holding) { sr.setColor(0, 0, 0, 0.55f); sr.rect(slotX, H - 196, 70, 78); Draw.vase(sr, slotX + 35, H - 190, p.heldColor, 0, time, p.heldHoly, p.heldCharged); slotX += 80; }
            if (p.candles > 0) { sr.setColor(0, 0, 0, 0.55f); sr.rect(slotX, H - 196, 70, 78); Draw.candelabra(sr, slotX + 35, H - 186, time, true); }
            if (p.hidden >= 0) { float air = 1 - p.hideT / House.HIDE_MAX; sr.setColor(0, 0, 0, 0.55f); sr.rect(W / 2 - 150, 90, 300, 16); sr.setColor(0.5f, 0.8f, 1f, 1); sr.rect(W / 2 - 148, 92, 296 * air, 12); }
            if (p.lassoed) { sr.setColor(0, 0, 0, 0.6f); sr.rect(W / 2 - 160, 180, 320, 22); sr.setColor(1f, 0.85f, 0.3f, 1); sr.rect(W / 2 - 157, 183, 314 * Math.min(1, p.mash / (float) House.MASH_NEED), 16); }
            if (p.chargeT > 0) { sr.setColor(0, 0, 0, 0.6f); sr.rect(W / 2 - 160, 180, 320, 22); sr.setColor(1f, 0.95f, 0.6f, 1); sr.rect(W / 2 - 157, 183, 314 * (1 - p.chargeT / House.CHARGE_TIME), 16); }
            sr.setColor(0, 0, 0, 0.5f); sr.rect(W / 2 - 330, H - 52, 660, 40);
            if (f.floor == p.floor && f.state != House.FState.DOOR && f.state != House.FState.KO) {
                float sx = (f.x - worldCam.position.x) + W / 2;
                if (sx < 0 || sx > W) { float arx = sx < 0 ? 24 : W - 24, dir = sx < 0 ? -1 : 1, ary = H / 2; sr.setColor(1f, 0.25f, 0.2f, 0.6f + 0.4f * MathUtils.sin(time * 10)); sr.triangle(arx + dir * 14, ary, arx - dir * 10, ary + 16, arx - dir * 10, ary - 16); }
            }
        });
        batch.setProjectionMatrix(uiCam.combined); batch.begin();
        for (int i = 0; i < Math.max(House.LIVES, p.lives); i++) {
            batch.setColor(1, 1, 1, i < p.lives ? 1 : 0.2f);
            batch.draw(face, 16 + i * 40, H - 70, 34, 50);
        }
        batch.setColor(Color.WHITE);
        f18.setColor(Color.WHITE);
        f18.draw(batch, p.screamCd <= 0 ? "SCREAM READY (SHIFT)" : "catching your breath...", 222, H - 92);
        if (p.candles > 0) f18.draw(batch, "x" + p.candles, (p.holding ? 96 : 16) + 52, H - 120);
        f26.setColor(1f, 0.92f, 0.65f, 1);
        f26.draw(batch, objective(h), W / 2 - 330, H - 20, 660, Align.center, false);
        f26.setColor(Color.WHITE);
        f26.draw(batch, fmt(h.time), W - 216, H - 20, 200, Align.right, false);
        f18.setColor(1f, 0.85f, 0.3f, 1);
        f18.draw(batch, (endless ? "ROUND " + round + "   " : "NIGHT " + storyNight + "   ") + "Bonks: " + f.hits, W - 416, H - 64, 400, Align.right, false);
        f18.setColor(0.85f, 0.8f, 0.95f, 1);
        f18.draw(batch, "you: " + nm[p.floor] + "    him: " + (f.state == House.FState.DOOR ? "in a doorway" : nm[f.floor]) + (p.hidden >= 0 ? (f.sawHide >= 0 ? "  (he saw you)" : "  (searching)") : ""),
                W - 516, my + mh + 26, 500, Align.right, false);
        if (h.night.bells && h.bellT < House.BELL_WARN && h.state == House.State.PLAY) { f26.setColor(1f, 0.85f, 0.4f, 1); f26.draw(batch, "BELLS IN " + (int) Math.ceil(h.bellT) + "... hold S on the top floors", 0, 240, W, Align.center, false); }
        if (p.hidden >= 0) { f18.setColor(Color.WHITE); f18.draw(batch, "Hiding. Press W to come out.", 0, 135, W, Align.center, false); }
        if (p.chargeT > 0) { f18.setColor(Color.WHITE); f18.draw(batch, "Blessing the vase... don't move", 0, 225, W, Align.center, false); }
        if (hintT > 0 && h.state != House.State.WON) {
            f18.setColor(0.9f, 0.9f, 1f, Math.min(1, hintT));
            f18.draw(batch, "A/D run   SPACE jump   S duck   W door / wardrobe / altar\nJ throw vase   F swing candelabra   SHIFT scream\nFind 3 clues, grab the glowing vase, bless it at the altar, hit him with it.", 20, 96, W - 360, Align.center, true);
        }
        if (introCardT > 0 && h.state == House.State.INTRO) {
            float a = Math.min(1, introCardT * 2);
            f46.setColor(1f, 0.85f, 0.3f, a);
            f46.draw(batch, h.night.title, 0, H / 2 + 120, W, Align.center, false);
            f26.setColor(0.95f, 0.92f, 1f, a);
            f26.draw(batch, h.night.intro, W / 2 - 500, H / 2 + 50, 1000, Align.center, true);
        } else if (bannerT > 0) {
            f46.getData().setScale(banner.length() > 34 ? 0.7f : 1f);
            f46.setColor(bannerColor.r, bannerColor.g, bannerColor.b, MathUtils.clamp(bannerT * 2, 0, 1));
            f46.draw(batch, banner, W / 2 - 600, H - 120, 1200, Align.center, true);
            f46.getData().setScale(1f);
        }
        batch.end();
    }

    // ======================= tiny immediate-mode UI =======================
    boolean button(String label, float x, float y, float w, float h) { return button(label, x, y, w, h, true); }

    boolean button(String label, float x, float y, float w, float h, boolean enabled) {
        Btn b = new Btn(); b.label = label; b.x = x; b.y = y; b.w = w; b.h = h; b.enabled = enabled;
        b.hover = enabled && mouse.x >= x && mouse.x <= x + w && mouse.y >= y && mouse.y <= y + h;
        btns.add(b);
        return b.hover && Gdx.input.justTouched();
    }

    void flushButtons() {
        if (btns.isEmpty()) return;
        uiVp.apply();
        ui(() -> {
            for (Btn b : btns) {
                sr.setColor(0, 0, 0, 0.5f); sr.rect(b.x + 4, b.y - 4, b.w, b.h);
                if (!b.enabled) sr.setColor(0.2f, 0.18f, 0.22f, 1);
                else sr.setColor(b.hover ? new Color(0.95f, 0.75f, 0.25f, 1) : new Color(0.35f, 0.18f, 0.4f, 1));
                sr.rect(b.x, b.y, b.w, b.h);
                sr.setColor(b.hover ? new Color(1f, 0.9f, 0.5f, 1) : new Color(0.5f, 0.3f, 0.55f, 1)); sr.rect(b.x, b.y + b.h - 4, b.w, 4);
            }
        });
        batch.setProjectionMatrix(uiCam.combined); batch.begin();
        for (Btn b : btns) {
            BitmapFont font = b.h >= 44 ? f26 : f18;
            font.setColor(!b.enabled ? new Color(0.5f, 0.5f, 0.55f, 1) : b.hover ? new Color(0.15f, 0.05f, 0.1f, 1) : Color.WHITE);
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
        font.setColor(c); font.draw(batch, s, cx - 600, y, 1200, Align.center, false);
        batch.end();
    }

    static boolean vis(float x, float x0, float x1) { return x > x0 - 150 && x < x1 + 150; }

    static String fmt(float t) { int s = (int) t; return String.format("%d:%02d", s / 60, s % 60); }

    @Override public void dispose() {
        save.flush();
        batch.dispose(); sr.dispose(); face.dispose(); moatFace.dispose(); vignette.dispose(); lightDot.dispose();
        if (lightFbo != null) lightFbo.dispose();
        f18.dispose(); f26.dispose(); f46.dispose(); f110.dispose();
    }
}
