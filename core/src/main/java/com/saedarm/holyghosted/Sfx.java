package com.saedarm.holyghosted;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import java.util.HashMap;
import java.util.Map;

/** Loads every wav in sfx/, plays with distance falloff + pan, throttles repeats, survives no audio device. */
public class Sfx {
    static final String[] NAMES = {"step", "jump", "land", "duck", "throw", "shatter", "bonk", "dizzy", "pickup", "holy", "glow",
            "door", "slam", "wardrobe", "book", "smack", "faceplant", "thunder", "caught", "scream", "francis", "francis_grunt", "win", "lose", "click",
            "knock", "candle_out", "bell", "bell_warn", "barrel", "barrel_smash", "swing", "clang", "whip", "mash", "clue", "charge", "locked",
            "title_smash", "engine", "rain", "rip", "gasp", "moat", "escape", "stinger",
            "bark_bonk", "bark_faceplant", "bark_lasso", "bark_rage", "bark_escape", "hero_hello", "hero_unmask",
            "yell0", "yell1", "yell2", "yell3", "yell4", "yell5", "yell6", "yell7", "yell8", "yell9", "yell10", "yell11", "yell12", "yell13"};
    final Map<String, Sound> sounds = new HashMap<>();
    final Map<String, Long> last = new HashMap<>();
    Music menu, chase, current;
    float musicTarget;
    public float sfxVol = 1, musicVol = 0.6f;

    public Sfx() {
        try {
            for (String n : NAMES) sounds.put(n, Gdx.audio.newSound(Gdx.files.internal("sfx/" + n + ".wav")));
            menu = Gdx.audio.newMusic(Gdx.files.internal("music/menu.wav"));
            chase = Gdx.audio.newMusic(Gdx.files.internal("music/chase.wav"));
            menu.setLooping(true); chase.setLooping(true);
        } catch (Throwable t) {
            Gdx.app.log("sfx", "audio unavailable: " + t.getMessage());
        }
    }

    public void play(String name) { play(name, 1, 0); }

    public void play(String name, float vol, float pan) {
        Sound s = sounds.get(name);
        if (s == null || sfxVol <= 0 || vol <= 0.01f) return;
        long now = System.currentTimeMillis();
        Long l = last.get(name);
        if (l != null && now - l < 40) return;
        last.put(name, now);
        try { s.play(Math.min(1, vol) * sfxVol, 1, Math.max(-1, Math.min(1, pan))); } catch (Throwable ignored) { }
    }

    /** World-positioned: quieter when far away or on another floor. */
    public void at(String name, float vol, int floor, float x, int listenerFloor, float listenerX) {
        float d = Math.abs(x - listenerX) + Math.abs(floor - listenerFloor) * 500;
        float fall = Math.max(0.12f, 1 - d / 1800f);
        play(name, vol * fall, (x - listenerX) / 900f);
    }

    public void music(boolean chaseMode) {
        Music want = chaseMode ? chase : menu;
        if (want == null) return;
        if (current != want) {
            if (current != null) current.stop();
            current = want;
            try { current.setVolume(musicVol); current.play(); } catch (Throwable ignored) { }
        }
        current.setVolume(musicVol);
    }

    public long loop(String name, float vol) {
        Sound s = sounds.get(name);
        if (s == null || sfxVol <= 0) return -1;
        try { return s.loop(vol * sfxVol); } catch (Throwable t) { return -1; }
    }

    public void stop(String name) { Sound s = sounds.get(name); if (s != null) try { s.stop(); } catch (Throwable ignored) { } }

    public void stopMusic() { if (current != null) current.stop(); current = null; }
}
