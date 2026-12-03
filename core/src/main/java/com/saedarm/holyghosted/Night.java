package com.saedarm.holyghosted;

/** One level's setup: size, what's in it, and which of St Francis's tricks are on. */
public final class Night {
    public static final int HOUSE = 0, CHURCH = 1, BASEMENT = 2, TOWER = 3;
    public static final int STORY_NIGHTS = 4;

    public int number, theme, floors, doors, wardrobes, pedestals, candelabras;
    public float width, fSpeed, bookCd = House.BOOK_CD;
    public boolean books = true, lasso, barrels, dark, bells, endless;
    public String title, intro;

    public static Night story(int n) {
        Night x = new Night(); x.number = n;
        switch (n) {
            case 1 -> { x.theme = HOUSE; x.title = "NIGHT 1: THE HOUSE"; x.intro = "Find the 3 clues. Bless the holy vase at the altar. Hit him with it.";
                x.floors = 3; x.width = 3600; x.doors = 4; x.wardrobes = 3; x.pedestals = 6; x.candelabras = 2; x.fSpeed = 212; x.bookCd = 5f; }
            case 2 -> { x.theme = CHURCH; x.title = "NIGHT 2: THE CHURCH"; x.intro = "He brought his rosary. Duck the lasso, or mash SPACE to break free.";
                x.floors = 3; x.width = 3600; x.doors = 4; x.wardrobes = 3; x.pedestals = 6; x.candelabras = 2; x.fSpeed = 238; x.lasso = true; }
            case 3 -> { x.theme = BASEMENT; x.title = "NIGHT 3: THE MONASTERY BASEMENT"; x.intro = "It's pitch dark and the wine barrels are rolling. Jump them. Candelabras light the way.";
                x.floors = 3; x.width = 3200; x.doors = 4; x.wardrobes = 3; x.pedestals = 5; x.candelabras = 3; x.fSpeed = 246; x.lasso = true; x.barrels = true; x.dark = true; }
            default -> { x.number = 4; x.theme = TOWER; x.title = "NIGHT 4: THE BELL TOWER"; x.intro = "Five floors up. When the bells ring, duck and cover your ears, or get rung.";
                x.floors = 5; x.width = 2100; x.doors = 4; x.wardrobes = 2; x.pedestals = 3; x.candelabras = 2; x.fSpeed = 256; x.lasso = true; x.bells = true; }
        }
        return x;
    }

    /** Endless: themes cycle, he gets faster every round, and his tricks switch on as you go. */
    public static Night endless(int round) {
        Night x = story(((round - 1) % 4) + 1);
        x.endless = true; x.number = round;
        x.title = "ROUND " + round;
        x.intro = round == 1 ? "How many rounds can you survive?" : "He's faster now.";
        x.fSpeed = Math.min(310, 226 + (round - 1) * 12); x.bookCd = House.BOOK_CD;
        x.lasso = round >= 2;
        x.barrels = x.theme == BASEMENT || round >= 6;
        return x;
    }
}
