package com.saedarm.holyghosted;

import java.util.Random;

/** Plays the hero by filling in the same Input a human does. skill 0..1 = how often it reads danger correctly. */
public class Bot {
    final float skill;
    final boolean throwsVases;
    final Random rng;
    float useCd, readT;
    boolean reads = true;
    int tick;

    public Bot(float skill, boolean throwsVases, long seed) { this.skill = skill; this.throwsVases = throwsVases; this.rng = new Random(seed); }

    public void think(House h, House.Input in) {
        in.clear();
        tick++;
        House.Player p = h.p; House.Francis f = h.f;
        useCd -= House.DT;
        if ((readT -= House.DT) <= 0) { readT = 0.4f; reads = rng.nextFloat() < skill; }
        if (p.transitDoor >= 0) return;
        if (p.hidden >= 0) {
            if (p.hideT > 3 + rng.nextFloat() * 3 && (f.floor != p.floor || Math.abs(f.x - p.x) > 600)) in.presses |= House.Input.USE;
            return;
        }
        float dist = h.distToFrancis();
        float dx = f.x - p.x;
        boolean sameFloor = f.floor == p.floor;
        boolean dangerous = sameFloor && h.francisDangerous();

        if (p.lassoed) {
            if (p.candles > 0) { in.presses |= House.Input.SWING; return; }
            if (tick % 3 == 0 && rng.nextFloat() < 0.4f + skill * 0.6f) in.presses |= House.Input.JUMP;
            return;
        }
        if (p.chargeT > 0) {
            if (dangerous && dist < 140 && reads) in.moveX = -Math.signum(dx);
            return;
        }
        // bells: duck on the top floors when they're about to ring
        if (h.night.bells && p.floor >= h.floors - 2 && h.bellT < 1.2f && reads) { in.duck = true; return; }
        // projectiles: duck books and ropes, jump barrels
        for (House.Book b : h.books)
            if (b.floor == p.floor && Math.signum(p.x - b.x) == Math.signum(b.vx) && Math.abs(p.x - b.x) < 160 && reads) { in.duck = true; return; }
        for (House.Rope r : h.ropes)
            if (r.floor == p.floor && Math.signum(p.x - r.x) == Math.signum(r.vx) && Math.abs(p.x - r.x) < 200 && reads) { in.duck = true; return; }
        for (House.Barrel b : h.barrels)
            if (b.floor == p.floor && Math.signum(p.x - b.x) == Math.signum(b.vx) && Math.abs(p.x - b.x) < 110 && reads && p.grounded()) in.presses |= House.Input.JUMP;
        if (sameFloor && (f.state == House.FState.WINDUP || f.state == House.FState.LUNGE) && dist < 260 && reads) in.presses |= House.Input.JUMP;

        // blessed vase: go find him and throw
        if (p.holding && p.heldCharged) {
            if (sameFloor && dist < 430 && dist > 60 && f.state != House.FState.DOOR) {
                if (Math.signum(dx) == p.facing) in.presses |= House.Input.THROW; else in.moveX = Math.signum(dx);
                return;
            }
            if (dangerous && dist < 60 && p.grounded()) in.presses |= House.Input.JUMP;
            goTo(h, f.floor, f.x, in);
            return;
        }
        // normal vase and he's in range
        if (p.holding && !p.heldHoly && throwsVases && sameFloor && dist < 430 && dist > 70 && f.state != House.FState.DOOR) {
            if (Math.signum(dx) == p.facing) { in.presses |= House.Input.THROW; return; }
            in.moveX = Math.signum(dx); return;
        }
        if (dangerous && dist < 120) {
            if (p.candles > 0 && Math.signum(dx) == p.facing) { in.presses |= House.Input.SWING; return; }
            if (p.grounded() && reads) in.presses |= House.Input.JUMP;
            in.moveX = Math.signum(dx);
            if (p.screamCd <= 0) in.presses |= House.Input.SCREAM;
            return;
        }
        if (dangerous && dist < 380) {
            float away = -Math.signum(dx);
            boolean cornered = (away < 0 && p.x < 260) || (away > 0 && p.x > h.W - 260);
            int d = h.nearDoor(p.floor, p.x, 45);
            if (d >= 0 && useCd <= 0) { in.presses |= House.Input.USE; useCd = 1.5f; return; }
            in.moveX = cornered ? -away : away;
            if (dist < 220 && p.screamCd <= 0) in.presses |= House.Input.SCREAM;
            return;
        }
        // calm: work through the objective
        if (p.holding && p.heldHoly) {
            if (goTo(h, h.altarFloor, h.altarX, in) && useCd <= 0) { in.moveX = 0; in.presses |= House.Input.USE; useCd = 0.5f; }
            return;
        }
        if (h.revealed) {
            House.Pedestal hp = h.holyPedestal();
            if (hp != null) {
                if (p.holding) { in.presses |= House.Input.THROW; return; } // dump the plain vase to free a hand
                goTo(h, hp.floor, hp.x, in);
                return;
            }
        }
        if (p.candles == 0) for (House.Stand st : h.stands)
            if (st.has && st.floor == p.floor && Math.abs(st.x - p.x) < 500) { in.moveX = Math.signum(st.x - p.x); return; }
        House.Clue best = null; float bd = Float.MAX_VALUE;
        for (House.Clue c : h.clues) {
            if (c.taken) continue;
            float d = Math.abs(c.x - p.x) + (c.floor == p.floor ? 0 : 2500);
            if (d < bd) { bd = d; best = c; }
        }
        if (!p.holding) {
            House.Pedestal near = null; float nd = 500;
            for (House.Pedestal pd : h.pedestals) if (pd.vase && !(pd.holy && !h.revealed) && pd.floor == p.floor && Math.abs(pd.x - p.x) < nd) { nd = Math.abs(pd.x - p.x); near = pd; }
            if (near != null) { in.moveX = Math.signum(near.x - p.x); return; }
        }
        if (best != null) { goTo(h, best.floor, best.x, in); return; }
        if (!p.holding) {
            for (House.Pedestal pd : h.pedestals) if (pd.vase && !pd.holy) { goTo(h, pd.floor, pd.x, in); return; }
        }
    }

    /** Walk toward (floor, x), using doors as needed. Returns true once standing there. */
    boolean goTo(House h, int floor, float x, House.Input in) {
        House.Player p = h.p;
        if (p.floor != floor) {
            int d = h.doorToward(p.floor, p.x, floor);
            if (d < 0) return false;
            float dx = h.doors.get(d).x - p.x;
            if (Math.abs(dx) < 25) { if (useCd <= 0) { in.presses |= House.Input.USE; useCd = 1.2f; } }
            else in.moveX = Math.signum(dx);
            return false;
        }
        float dx = x - p.x;
        if (Math.abs(dx) < 18) return true;
        in.moveX = Math.signum(dx);
        return false;
    }
}
