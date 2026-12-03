package com.saedarm.holyghosted;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** Settings and progress, stored with libGDX Preferences. */
public class Save {
    final Preferences prefs = Gdx.app.getPreferences("stfrancisrevenge");
    public float sound = prefs.getFloat("sound", 1f), music = prefs.getFloat("music", 0.6f);
    public boolean fullscreen = prefs.getBoolean("fullscreen", false);
    public int nightsUnlocked = prefs.getInteger("nightsUnlocked", 1);
    public boolean beatStory = prefs.getBoolean("beatStory", false);
    public int endlessBest = prefs.getInteger("endlessBest", 0);
    public float[] bestTimes = new float[Night.STORY_NIGHTS + 1];

    public Save() { for (int i = 1; i <= Night.STORY_NIGHTS; i++) bestTimes[i] = prefs.getFloat("best" + i, 0); }

    public void flush() {
        prefs.putFloat("sound", sound).putFloat("music", music).putBoolean("fullscreen", fullscreen)
                .putInteger("nightsUnlocked", nightsUnlocked).putBoolean("beatStory", beatStory).putInteger("endlessBest", endlessBest);
        for (int i = 1; i <= Night.STORY_NIGHTS; i++) prefs.putFloat("best" + i, bestTimes[i]);
        prefs.flush();
    }
}
