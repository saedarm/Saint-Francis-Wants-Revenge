package com.saedarm.holyghosted.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.saedarm.holyghosted.HolyGhosted;

/** Desktop launcher. Flags: --solo --skip-intro --night <n> --endless <round> --scene intro|unmask --autoplay --shot <file.png> <s> --fast <n> --seed <n> */
public class Launcher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration cfg = new Lwjgl3ApplicationConfiguration();
        cfg.setTitle("St Francis' Revenge");
        cfg.setWindowedMode(1280, 720);
        cfg.useVsync(true);
        cfg.setForegroundFPS(120);
        cfg.setBackBufferConfig(8, 8, 8, 8, 16, 0, 4);
        new Lwjgl3Application(new HolyGhosted(args), cfg);
    }
}
