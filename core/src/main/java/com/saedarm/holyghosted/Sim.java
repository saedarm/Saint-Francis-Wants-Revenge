package com.saedarm.holyghosted;

/** Headless balance run: ./gradlew core:sim -Pruns=200 */
public class Sim {
    public static void main(String[] args) {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 200;
        run("good bot (skill 0.9)", runs, 0.9f, true);
        run("sloppy bot (skill 0.5)", runs, 0.5f, true);
        run("never throws (skill 0.9)", runs, 0.9f, false);
    }

    static void run(String label, int runs, float skill, boolean throwsVases) {
        int wins = 0, losses = 0, timeouts = 0; double winTime = 0, thrown = 0, caught = 0, holyMiss = 0;
        House.Input in = new House.Input();
        for (int r = 0; r < runs; r++) {
            House h = new House(1000 + r);
            Bot bot = new Bot(skill, throwsVases, r);
            int ticks = 0, max = 60 * 60 * 5;
            while ((h.state == House.State.PLAY || h.state == House.State.INTRO) && ticks++ < max) { bot.think(h, in); h.step(in); }
            if (h.state == House.State.WON) { wins++; winTime += h.time; }
            else if (h.state == House.State.LOST) losses++;
            else timeouts++;
            thrown += h.thrown; caught += h.caughtCount; holyMiss += h.missesHoly;
        }
        System.out.printf("%-26s win %3.0f%%  lose %3.0f%%  timeout %3.0f%%  avg win time %5.1fs  vases/game %4.1f  caught/game %3.1f  holy misses/game %3.1f%n",
                label, 100.0 * wins / runs, 100.0 * losses / runs, 100.0 * timeouts / runs, wins > 0 ? winTime / wins : 0, thrown / runs, caught / runs, holyMiss / runs);
    }
}
