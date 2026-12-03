package com.saedarm.holyghosted;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** Settings and best time, stored with libGDX Preferences. */
public class Save {
    final Preferences prefs = Gdx.app.getPreferences("holyghosted");
    public float sound = prefs.getFloat("sound", 1f), music = prefs.getFloat("music", 0.6f);
    public boolean fullscreen = prefs.getBoolean("fullscreen", false);
    public float bestTime = prefs.getFloat("bestTime", 0);
    public int wins = prefs.getInteger("wins", 0);

    public void flush() {
        prefs.putFloat("sound", sound).putFloat("music", music).putBoolean("fullscreen", fullscreen)
                .putFloat("bestTime", bestTime).putInteger("wins", wins).flush();
    }
}
