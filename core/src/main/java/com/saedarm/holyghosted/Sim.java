package com.saedarm.holyghosted;

/** Headless balance run: ./gradlew core:sim -Pruns=200 */
public class Sim {
    public static void main(String[] args) {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 200;
        for (int n = 1; n <= Night.STORY_NIGHTS; n++) {
            run(Night.story(n).title + ", good bot", Night.story(n), runs, 0.9f, true);
            run(Night.story(n).title + ", sloppy bot", Night.story(n), runs, 0.5f, true);
        }
        run("NIGHT 1, only throws the holy vase", Night.story(1), runs, 0.9f, false);
        endless(runs);
    }

    static void run(String label, Night night, int runs, float skill, boolean throwsVases) {
        int wins = 0, losses = 0, timeouts = 0; double winTime = 0, thrown = 0, caught = 0;
        House.Input in = new House.Input();
        for (int r = 0; r < runs; r++) {
            House h = new House(night, 1000 + r);
            Bot bot = new Bot(skill, throwsVases, r);
            int ticks = 0, max = 60 * 60 * 8;
            while ((h.state == House.State.PLAY || h.state == House.State.INTRO) && ticks++ < max) { bot.think(h, in); h.step(in); }
            if (h.state == House.State.WON) { wins++; winTime += h.time; }
            else if (h.state == House.State.LOST) losses++;
            else timeouts++;
            thrown += h.thrown; caught += h.caughtCount;
        }
        System.out.printf("%-48s win %3.0f%%  lose %3.0f%%  timeout %3.0f%%  avg win %5.1fs  vases %4.1f  caught %3.1f%n",
                label, 100.0 * wins / runs, 100.0 * losses / runs, 100.0 * timeouts / runs, wins > 0 ? winTime / wins : 0, thrown / runs, caught / runs);
    }

    static void endless(int runs) {
        double rounds = 0; int best = 0;
        House.Input in = new House.Input();
        for (int r = 0; r < runs / 4; r++) {
            int round = 1, lives = House.LIVES;
            while (true) {
                House h = new House(Night.endless(round), 5000 + r * 100 + round, lives);
                Bot bot = new Bot(0.9f, true, r);
                int ticks = 0;
                while ((h.state == House.State.PLAY || h.state == House.State.INTRO) && ticks++ < 60 * 60 * 8) { bot.think(h, in); h.step(in); }
                if (h.state != House.State.WON) break;
                lives = Math.min(5, h.p.lives + (round % 2 == 0 ? 1 : 0));
                round++;
                if (round > 40) break;
            }
            rounds += round - 1; best = Math.max(best, round - 1);
        }
        System.out.printf("ENDLESS, good bot: avg rounds cleared %.1f, best %d%n", rounds / (runs / 4), best);
    }
}
