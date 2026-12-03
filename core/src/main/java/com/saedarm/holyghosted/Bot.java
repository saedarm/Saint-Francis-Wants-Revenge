package com.saedarm.holyghosted;

import java.util.Random;

/** Plays the protagonist by filling in the same Input a human does. skill 0..1 = how often it reads danger correctly. */
public class Bot {
    final float skill;
    final boolean throwsVases;
    final Random rng;
    float useCd, readT; boolean reads = true;

    public Bot(float skill, boolean throwsVases, long seed) { this.skill = skill; this.throwsVases = throwsVases; this.rng = new Random(seed); }

    public void think(House h, House.Input in) {
        in.clear();
        House.Player p = h.p; House.Francis f = h.f;
        useCd -= House.DT;
        if (p.transitDoor >= 0) return;
        if (p.hidden >= 0) {
            // come out once he's busy elsewhere or after a few seconds
            if (p.hideT > 3 + rng.nextFloat() * 3 && (f.floor != p.floor || Math.abs(f.x - p.x) > 600)) in.presses |= House.Input.USE;
            return;
        }
        if ((readT -= House.DT) <= 0) { readT = 0.4f; reads = rng.nextFloat() < skill; }
        float dist = h.distToFrancis();
        float dx = f.x - p.x;
        boolean sameFloor = f.floor == p.floor;

        // books: duck
        for (House.Book b : h.books) {
            if (b.floor == p.floor && Math.signum(p.x - b.x) == Math.signum(b.vx) && Math.abs(p.x - b.x) < 160 && reads) { in.duck = true; return; }
        }
        // dive: jump
        if (sameFloor && (f.state == House.FState.WINDUP || f.state == House.FState.LUNGE) && dist < 260 && reads) in.presses |= House.Input.JUMP;

        boolean dangerous = sameFloor && h.francisDangerous();
        boolean down = sameFloor && (f.state == House.FState.STUNNED || f.state == House.FState.FACEPLANT);

        // holding a vase and he's in range: face him and throw
        if (p.holding && throwsVases && sameFloor && dist < 430 && dist > 70 && f.state != House.FState.DOOR) {
            if (Math.signum(dx) == p.facing) { in.presses |= House.Input.THROW; return; }
            in.moveX = Math.signum(dx); return;
        }
        if (dangerous && dist < 120) {
            // too close: vault over him
            if (p.grounded() && reads) in.presses |= House.Input.JUMP;
            in.moveX = Math.signum(dx);
            if (p.screamCd <= 0) in.presses |= House.Input.SCREAM;
            return;
        }
        if (dangerous && dist < 420) {
            float away = -Math.signum(dx);
            boolean cornered = (away < 0 && p.x < 260) || (away > 0 && p.x > House.W - 260);
            int d = h.nearDoor(p.floor, p.x, 45);
            if (d >= 0 && useCd <= 0) { in.presses |= House.Input.USE; useCd = 1.5f; return; }
            if (!p.holding && rng.nextFloat() < 0.002f) { int w = h.nearWardrobe(p.floor, p.x, 50); if (w >= 0) { in.presses |= House.Input.USE; return; } }
            in.moveX = cornered ? -away : away;
            if (dist < 220 && p.screamCd <= 0) in.presses |= House.Input.SCREAM;
            return;
        }
        // calm (or he's down): go get a vase, else drift toward a door away from him
        if (!p.holding) {
            House.Pedestal best = null; float bd = Float.MAX_VALUE;
            for (House.Pedestal pd : h.pedestals) if (pd.vase && pd.floor == p.floor && Math.abs(pd.x - p.x) < bd) { bd = Math.abs(pd.x - p.x); best = pd; }
            if (best != null) { in.moveX = Math.signum(best.x - p.x); return; }
            int nd = -1; float nb = Float.MAX_VALUE;
            for (int i = 0; i < h.doors.size(); i++) { House.Door d = h.doors.get(i); if (d.floor == p.floor && Math.abs(d.x - p.x) < nb) { nb = Math.abs(d.x - p.x); nd = i; } }
            if (nd >= 0) { in.moveX = Math.signum(h.doors.get(nd).x - p.x); if (nb < 30 && useCd <= 0) { in.presses |= House.Input.USE; useCd = 1.5f; } }
            return;
        }
        // holding: if he's down, walk up to throwing range; otherwise wait for him to come
        if (down && dist > 300) in.moveX = Math.signum(dx);
        else if (!sameFloor) in.moveX = 0;
    }
}
