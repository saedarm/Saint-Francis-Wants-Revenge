package com.saedarm.holyghosted;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * All the rules for St Francis' Revenge. Plain Java, no libGDX, fixed 60 Hz tick.
 * Side view: floors stacked, each a long hallway. x is an entity's centre,
 * y is height above its own floor. It never draws or plays sound; it appends Events.
 */
public class House {
    // ---- feel ----
    public static final float DT = 1 / 60f;
    public static final float FLOOR_H = 300;
    public static final float P_SPEED = 270, P_SCREAM_SPEED = 450, P_DUCK_SPEED = 110, P_DAZED_SPEED = 90;
    public static final float GRAV = 1700, JUMP_V = 640;
    public static final float CLEAR_HEIGHT = 58;      // jumpY above this clears his grab and his dive
    public static final float SCREAM_TIME = 1.1f, SCREAM_CD = 5f;
    public static final float HIDE_MAX = 10f;
    public static final float P_DOOR_TIME = 0.35f, F_DOOR_TIME = 0.55f;
    public static final float F_SPEED_PER_HIT = 5, F_SPEED_MAX = 320, RAGE_BONUS = 35;
    public static final float SEE_DIST = 450;
    public static final float LUNGE_RANGE = 190, LUNGE_SPEED = 700, LUNGE_TIME = 0.38f, WINDUP = 0.38f, FACEPLANT = 1.15f;
    public static final float BOOK_MIN = 300, BOOK_MAX = 900, BOOK_SPEED = 560, BOOK_Y = 95, BOOK_CD = 3.6f;
    public static final float STUN = 2.7f, DAZE = 0.9f, CHECK_TIME = 1.1f;
    public static final float VASE_VX = 700, VASE_VY = 170, VASE_Y = 110, VASE_RESPAWN = 15f;
    public static final float CHARGE_TIME = 1.6f;
    public static final float LASSO_MIN = 240, LASSO_MAX = 600, LASSO_SPEED = 760, LASSO_RANGE = 650, ROPE_Y = 105, REEL_SPEED = 150, LASSO_CD = 7.5f, LASSO_WIND = 0.45f;
    public static final int MASH_NEED = 12;
    public static final int CANDLE_CHARGES = 3;
    public static final float CANDLE_RANGE = 115, CANDLE_KNOCK = 170, CANDLE_STUN = 1.6f, CANDLE_RESPAWN = 25;
    public static final float BARREL_SPEED = 330, BARREL_H = 44;
    public static final float BELL_PERIOD = 20, BELL_WARN = 2.5f, BELL_DAZE = 2f;
    public static final int LIVES = 3;
    public static final float INTRO = 2.5f;

    // ---- events ----
    public static final int E_JUMP = 1, E_LAND = 2, E_THROW = 3, E_SHATTER = 4, E_BONK = 5, E_HOLY_HIT = 6,
            E_HOLY_ESCAPE = 7, E_PICKUP = 8, E_DOOR = 9, E_HIDE = 10, E_UNHIDE = 11, E_CHECK = 12, E_YELL = 13,
            E_WINDUP = 14, E_FACEPLANT = 15, E_BOOK = 16, E_BOOK_HIT = 17, E_CAUGHT = 18, E_RESPAWN = 19,
            E_SCREAM = 20, E_WIN = 21, E_LOSE = 22, E_RECOVER = 23, E_VASE_BACK = 24, E_ARRIVE = 25, E_AIR = 26,
            E_CLUE = 27, E_REVEAL = 28, E_LOCKED = 29, E_CHARGE_START = 30, E_CHARGED = 31, E_CHARGE_CANCEL = 32,
            E_WRONG_HOLY = 33, E_CANDLE_GET = 34, E_SWING = 35, E_CANDLE_HIT = 36, E_CANDLE_BREAK = 37,
            E_LASSO_WIND = 38, E_LASSO_HIT = 39, E_LASSO_FREE = 40, E_LASSO_MISS = 41, E_MASH = 42,
            E_BARREL_SPAWN = 43, E_BARREL_HIT_P = 44, E_BARREL_HIT_F = 45, E_BARREL_SMASH = 46, E_BELL_WARN = 47, E_BELL = 48;

    public static class Event {
        public int type, a, floor; public float x;
        Event(int type, int a, int floor, float x) { this.type = type; this.a = a; this.floor = floor; this.x = x; }
    }

    public static class Input {
        public static final int JUMP = 1, THROW = 2, USE = 4, SCREAM = 8, SWING = 16;
        public float moveX; public boolean duck; public int presses;
        public void clear() { moveX = 0; duck = false; presses = 0; }
    }

    public static class Door { public int floor, partner; public float x; public float openT; }
    public static class Wardrobe { public int floor; public float x; public float openT; }
    public static class Pedestal { public int floor; public float x; public boolean vase, holy; public float respawn; public int color; }
    public static class Vase { public int floor; public float x, y, vx, vy; public boolean holy, charged, alive = true; public int color; public float spin; }
    public static class Book { public int floor; public float x, vx, dist; public boolean alive = true; }
    public static class Clue { public int floor; public float x; public boolean taken; }
    public static class Stand { public int floor; public float x; public boolean has = true; public float respawn; }
    public static class Rope { public int floor; public float x, startX, vx, dist; public boolean alive = true; }
    public static class Barrel { public int floor; public float x, vx, rot; public boolean alive = true; }

    public static class Player {
        public int floor; public float x, jumpY, vy; public int facing = 1;
        public boolean ducking, holding, heldHoly, heldCharged; public int heldColor;
        public int hidden = -1; public float hideT;
        public int transitDoor = -1; public float transitT;
        public float screamT, screamCd, dazeT, invulnT, runT, chargeT, swingT, lockedCd;
        public boolean lassoed; public int mash;
        public int candles;
        public int lives = LIVES;
        public boolean grounded() { return jumpY <= 0; }
    }

    public enum FState { INTRO, CHASE, WINDUP, LUNGE, FACEPLANT, THROW, STUNNED, DOOR, CHECK, KO, LASSO_WIND, LASSO_THROW, REEL }

    public static class Francis {
        public int floor; public float x; public int facing = -1;
        public FState state = FState.INTRO; public float t, stunLen = STUN;
        public int hits;
        public float lungeCd = 2, bookCd = 3, yellCd = 1, lassoCd = 4;
        public int transitDoor = -1, checkTarget = -1, sawHide = -1;
        public float walkT;
    }

    public enum State { INTRO, PLAY, WON, LOST }

    public final Night night;
    public final float W;
    public final int floors;
    public final Random rng;
    public final List<Door> doors = new ArrayList<>();
    public final List<Wardrobe> wardrobes = new ArrayList<>();
    public final List<Pedestal> pedestals = new ArrayList<>();
    public final List<Vase> vases = new ArrayList<>();
    public final List<Book> books = new ArrayList<>();
    public final List<Clue> clues = new ArrayList<>();
    public final List<Stand> stands = new ArrayList<>();
    public final List<Rope> ropes = new ArrayList<>();
    public final List<Barrel> barrels = new ArrayList<>();
    public final List<Event> events = new ArrayList<>();
    public final Player p = new Player();
    public final Francis f = new Francis();
    public int altarFloor; public float altarX;
    public int cluesFound; public boolean revealed;
    public State state = State.INTRO;
    public float time, stateT, barrelT = 5, bellT = BELL_PERIOD; boolean bellWarned;
    public int thrown, missesHoly, caughtCount;
    int lastPlayerDoor = -1; float lastPlayerDoorT = 99;
    final List<Integer> searchOrder = new ArrayList<>();

    public House(Night night, long seed) { this(night, seed, LIVES); }

    public House(Night night, long seed, int lives) {
        this.night = night; this.W = night.width; this.floors = night.floors;
        rng = new Random(seed);
        build();
        p.floor = 0; p.x = 220; p.lives = lives;
        f.floor = floors - 1; f.x = W - 260;
        events.add(new Event(E_YELL, 0, f.floor, f.x));
    }

    // ---------- layout ----------
    void build() {
        int slots = Math.max(12, (int) (W / 140));
        float slotW = W / (slots + 1);
        altarFloor = rng.nextInt(floors);
        int[] standsOn = new int[floors];
        for (int i = 0; i < night.candelabras; i++) standsOn[(rng.nextInt(floors) + i) % floors]++;
        List<List<Integer>> doorIdx = new ArrayList<>();
        for (int fl = 0; fl < floors; fl++) {
            List<Integer> kinds = new ArrayList<>();
            for (int i = 0; i < night.doors; i++) kinds.add(0);
            for (int i = 0; i < night.wardrobes; i++) kinds.add(1);
            for (int i = 0; i < night.pedestals; i++) kinds.add(2);
            if (fl == altarFloor) kinds.add(3);
            for (int i = 0; i < standsOn[fl]; i++) kinds.add(4);
            Collections.shuffle(kinds, rng);
            List<Integer> free = new ArrayList<>();
            for (int s = 1; s < slots; s++) free.add(s);
            Collections.shuffle(free, rng);
            List<Integer> pick = new ArrayList<>(free.subList(0, Math.min(kinds.size(), free.size())));
            Collections.sort(pick);
            List<Integer> mine = new ArrayList<>();
            for (int i = 0; i < pick.size(); i++) {
                float x = slotW * pick.get(i) + rng.nextFloat() * 24 - 12;
                switch (kinds.get(i)) {
                    case 0 -> { Door d = new Door(); d.floor = fl; d.x = x; mine.add(doors.size()); doors.add(d); }
                    case 1 -> { Wardrobe w = new Wardrobe(); w.floor = fl; w.x = x; wardrobes.add(w); }
                    case 2 -> { Pedestal pd = new Pedestal(); pd.floor = fl; pd.x = x; pd.vase = true; pd.color = rng.nextInt(6); pedestals.add(pd); }
                    case 3 -> altarX = x;
                    default -> { Stand st = new Stand(); st.floor = fl; st.x = x; stands.add(st); }
                }
            }
            doorIdx.add(mine);
        }
        pairDoors(doorIdx);
        Pedestal holy = pedestals.get(rng.nextInt(pedestals.size()));
        holy.holy = true; holy.vase = true;
        // three clues, spread across floors
        List<Integer> fls = new ArrayList<>();
        for (int i = 0; i < floors; i++) fls.add(i);
        Collections.shuffle(fls, rng);
        for (int i = 0; i < 3; i++) {
            Clue c = new Clue(); c.floor = fls.get(i % floors);
            for (int tries = 0; tries < 30; tries++) {
                c.x = 200 + rng.nextFloat() * (W - 400);
                if (clearOf(c.floor, c.x, 90)) break;
            }
            clues.add(c);
        }
    }

    boolean clearOf(int fl, float x, float r) {
        for (Door d : doors) if (d.floor == fl && Math.abs(d.x - x) < r) return false;
        for (Wardrobe w : wardrobes) if (w.floor == fl && Math.abs(w.x - x) < r) return false;
        if (fl == 0 && x < 400) return false;
        return true;
    }

    /** Chain neighbouring floors so everything is reachable, then pair the rest randomly across floors. */
    void pairDoors(List<List<Integer>> byFloor) {
        List<List<Integer>> left = new ArrayList<>();
        for (List<Integer> l : byFloor) { List<Integer> c = new ArrayList<>(l); Collections.shuffle(c, rng); left.add(c); }
        for (int fl = 0; fl < floors - 1; fl++) {
            if (left.get(fl).isEmpty() || left.get(fl + 1).isEmpty()) continue;
            link(left.get(fl).remove(0), left.get(fl + 1).remove(0));
        }
        List<Integer> rest = new ArrayList<>();
        for (List<Integer> l : left) rest.addAll(l);
        for (int tries = 0; tries < 300; tries++) {
            Collections.shuffle(rest, rng);
            boolean ok = true;
            for (int i = 0; i + 1 < rest.size(); i += 2) if (doors.get(rest.get(i)).floor == doors.get(rest.get(i + 1)).floor) { ok = false; break; }
            if (ok) break;
        }
        for (int i = 0; i + 1 < rest.size(); i += 2) link(rest.get(i), rest.get(i + 1));
        if (rest.size() % 2 == 1) { int last = rest.get(rest.size() - 1); doors.get(last).partner = doors.get(last).floor == 0 ? byFloor.get(1).get(0) : byFloor.get(0).get(0); }
    }

    void link(int a, int b) { doors.get(a).partner = b; doors.get(b).partner = a; }

    // ---------- tick ----------
    public void step(Input in) {
        events.clear();
        float dt = DT;
        stateT += dt;
        if (state == State.WON || state == State.LOST) { vases.clear(); books.clear(); ropes.clear(); barrels.clear(); if (f.state == FState.KO) f.t += dt; return; }
        if (state == State.PLAY) time += dt;
        if (state == State.INTRO && stateT > INTRO) { state = State.PLAY; stateT = 0; f.state = FState.CHASE; }
        lastPlayerDoorT += dt;
        tickPlayer(in, dt);
        tickFrancis(dt);
        tickVases(dt);
        tickBooks(dt);
        tickRopes(dt);
        if (night.barrels && state == State.PLAY) tickBarrels(dt);
        if (night.bells && state == State.PLAY) tickBells(dt);
        for (Pedestal pd : pedestals) if (!pd.vase && (pd.respawn -= dt) <= 0) { pd.vase = true; pd.color = rng.nextInt(6); events.add(new Event(E_VASE_BACK, 0, pd.floor, pd.x)); }
        for (Stand st : stands) if (!st.has && (st.respawn -= dt) <= 0) { st.has = true; events.add(new Event(E_VASE_BACK, 1, st.floor, st.x)); }
        for (Door d : doors) d.openT = Math.max(0, d.openT - dt);
        for (Wardrobe w : wardrobes) w.openT = Math.max(0, w.openT - dt);
        if (state == State.PLAY) checkCatch();
    }

    void tickPlayer(Input in, float dt) {
        Player p = this.p;
        p.screamCd -= dt; p.screamT -= dt; p.dazeT -= dt; p.invulnT -= dt; p.swingT -= dt; p.lockedCd -= dt;
        if (p.transitDoor >= 0) {
            p.transitT -= dt;
            if (p.transitT <= 0) {
                Door d = doors.get(doors.get(p.transitDoor).partner);
                p.floor = d.floor; p.x = d.x; d.openT = 0.4f; p.transitDoor = -1;
                events.add(new Event(E_ARRIVE, 0, p.floor, p.x));
            }
            return;
        }
        if (p.hidden >= 0) {
            p.hideT += dt;
            boolean out = (in.presses & Input.USE) != 0 || (in.presses & Input.JUMP) != 0;
            if (p.hideT > HIDE_MAX) { out = true; events.add(new Event(E_AIR, 0, p.floor, p.x)); }
            if (out) unhide();
            return;
        }
        boolean ground = p.grounded();
        float mx = Math.max(-1, Math.min(1, in.moveX));
        if (p.lassoed) {
            p.ducking = false;
            if ((in.presses & Input.JUMP) != 0) { p.mash++; events.add(new Event(E_MASH, p.mash, p.floor, p.x)); }
            float dir = Math.signum(f.x - p.x);
            p.facing = dir >= 0 ? 1 : -1;
            p.x = clampX(p.x + dir * REEL_SPEED * dt);
            if (p.mash >= MASH_NEED || f.state != FState.REEL) freeLasso();
        } else if (p.chargeT > 0) {
            p.ducking = false;
            if (Math.abs(mx) > 0.1f || (in.presses & Input.JUMP) != 0) { p.chargeT = 0; events.add(new Event(E_CHARGE_CANCEL, 0, p.floor, p.x)); }
            else if ((p.chargeT -= dt) <= 0) { p.chargeT = 0; p.heldCharged = true; events.add(new Event(E_CHARGED, 0, p.floor, p.x)); }
            return;
        } else {
            p.ducking = in.duck && ground;
            float speed = p.dazeT > 0 ? P_DAZED_SPEED : p.ducking ? P_DUCK_SPEED : p.screamT > 0 ? P_SCREAM_SPEED : P_SPEED;
            if (Math.abs(mx) > 0.1f) { p.facing = mx > 0 ? 1 : -1; p.runT += dt; } else p.runT = 0;
            p.x = clampX(p.x + mx * speed * dt);
            if ((in.presses & Input.SCREAM) != 0 && p.screamCd <= 0) {
                p.screamT = SCREAM_TIME; p.screamCd = SCREAM_CD;
                events.add(new Event(E_SCREAM, 0, p.floor, p.x));
            }
            if ((in.presses & Input.JUMP) != 0 && ground && p.dazeT <= 0) {
                p.vy = JUMP_V; p.jumpY = 0.01f;
                events.add(new Event(E_JUMP, 0, p.floor, p.x));
            }
        }
        if (!p.grounded()) {
            p.vy -= GRAV * dt; p.jumpY += p.vy * dt;
            if (p.jumpY <= 0) { p.jumpY = 0; p.vy = 0; events.add(new Event(E_LAND, 0, p.floor, p.x)); }
        }
        if ((in.presses & Input.THROW) != 0 && p.holding) throwVase();
        if ((in.presses & Input.SWING) != 0 && p.candles > 0 && p.swingT <= 0) swing();
        if (p.lassoed) return;
        if ((in.presses & Input.USE) != 0 && p.grounded()) use();
        pickups();
    }

    float clampX(float x) { return Math.max(40, Math.min(W - 40, x)); }

    void throwVase() {
        Vase v = new Vase();
        v.floor = p.floor; v.x = p.x + p.facing * 20; v.y = p.jumpY + (p.ducking ? 60 : VASE_Y);
        v.vx = p.facing * VASE_VX; v.vy = VASE_VY; v.holy = p.heldHoly; v.charged = p.heldCharged; v.color = p.heldColor;
        vases.add(v);
        p.holding = false; p.heldHoly = false; p.heldCharged = false; thrown++;
        events.add(new Event(E_THROW, v.holy ? 1 : 0, p.floor, p.x));
    }

    void swing() {
        p.swingT = 0.3f; p.candles--;
        events.add(new Event(E_SWING, 0, p.floor, p.x));
        if (p.lassoed) freeLasso();
        float rel = (f.x - p.x) * p.facing;
        if (f.floor == p.floor && hittable() && rel > -25 && rel < CANDLE_RANGE) {
            f.x = clampX(f.x + p.facing * CANDLE_KNOCK);
            f.hits++;
            stun(CANDLE_STUN);
            events.add(new Event(E_CANDLE_HIT, f.hits, f.floor, f.x));
        }
        for (Book b : books) if (b.floor == p.floor && inFront(b.x)) b.alive = false;
        for (Barrel b : barrels) if (b.floor == p.floor && inFront(b.x) && b.alive) { b.alive = false; events.add(new Event(E_BARREL_SMASH, 0, b.floor, b.x)); }
        for (Rope r : ropes) if (r.floor == p.floor && inFront(r.x)) r.alive = false;
        if (p.candles == 0) events.add(new Event(E_CANDLE_BREAK, 0, p.floor, p.x));
    }

    boolean inFront(float x) { float rel = (x - p.x) * p.facing; return rel > -25 && rel < CANDLE_RANGE; }

    void use() {
        if (p.holding && p.heldHoly && !p.heldCharged && p.floor == altarFloor && Math.abs(p.x - altarX) < 60) {
            p.chargeT = CHARGE_TIME; p.x = altarX;
            events.add(new Event(E_CHARGE_START, 0, p.floor, p.x));
            return;
        }
        int d = nearDoor(p.floor, p.x, 42), w = nearWardrobe(p.floor, p.x, 52);
        if (d >= 0 && (w < 0 || Math.abs(doors.get(d).x - p.x) <= Math.abs(wardrobes.get(w).x - p.x))) {
            p.transitDoor = d; p.transitT = P_DOOR_TIME; doors.get(d).openT = 0.4f;
            lastPlayerDoor = d; lastPlayerDoorT = 0;
            events.add(new Event(E_DOOR, 0, p.floor, doors.get(d).x));
        } else if (w >= 0) hide(w);
    }

    void pickups() {
        for (Clue c : clues) {
            if (!c.taken && c.floor == p.floor && Math.abs(c.x - p.x) < 40) {
                c.taken = true; cluesFound++;
                events.add(new Event(E_CLUE, cluesFound, p.floor, c.x));
                if (cluesFound >= 3 && !revealed) { revealed = true; Pedestal h = holyPedestal(); events.add(new Event(E_REVEAL, 0, h == null ? 0 : h.floor, h == null ? 0 : h.x)); }
            }
        }
        if (!p.grounded()) return;
        if (p.candles == 0) for (Stand st : stands) {
            if (st.has && st.floor == p.floor && Math.abs(st.x - p.x) < 34) {
                st.has = false; st.respawn = CANDLE_RESPAWN; p.candles = CANDLE_CHARGES;
                events.add(new Event(E_CANDLE_GET, 0, p.floor, p.x));
            }
        }
        if (p.holding) return;
        for (Pedestal pd : pedestals) {
            if (pd.vase && pd.floor == p.floor && Math.abs(pd.x - p.x) < 34) {
                if (pd.holy && !revealed) {
                    if (p.lockedCd <= 0) { p.lockedCd = 2.5f; events.add(new Event(E_LOCKED, 0, p.floor, pd.x)); }
                    continue;
                }
                pd.vase = false; pd.respawn = VASE_RESPAWN;
                p.holding = true; p.heldHoly = pd.holy; p.heldCharged = false; p.heldColor = pd.color; pd.holy = false;
                events.add(new Event(E_PICKUP, p.heldHoly ? 1 : 0, p.floor, p.x));
                break;
            }
        }
    }

    public Pedestal holyPedestal() { for (Pedestal pd : pedestals) if (pd.holy) return pd; return null; }

    void hide(int w) {
        p.hidden = w; p.hideT = 0; wardrobes.get(w).openT = 0.3f;
        p.x = wardrobes.get(w).x; p.screamT = 0;
        boolean seen = f.floor == p.floor && Math.abs(f.x - p.x) < SEE_DIST && seesAndAble();
        f.sawHide = seen ? w : -1;
        searchOrder.clear();
        for (int i = 0; i < wardrobes.size(); i++) searchOrder.add(i);
        Collections.shuffle(searchOrder, rng);
        searchOrder.sort((a, b) -> Integer.compare(wardrobes.get(a).floor == f.floor ? 0 : 1, wardrobes.get(b).floor == f.floor ? 0 : 1));
        if (seen) { searchOrder.remove((Integer) w); searchOrder.add(0, w); }
        events.add(new Event(E_HIDE, seen ? 1 : 0, p.floor, p.x));
    }

    void unhide() {
        Wardrobe w = wardrobes.get(p.hidden);
        w.openT = 0.3f; p.hidden = -1; f.sawHide = -1;
        if (f.state == FState.CHECK) { f.state = FState.CHASE; f.t = 0; }
        events.add(new Event(E_UNHIDE, 0, p.floor, w.x));
    }

    boolean seesAndAble() {
        return f.state == FState.CHASE || f.state == FState.WINDUP || f.state == FState.THROW || f.state == FState.LUNGE || f.state == FState.LASSO_WIND;
    }

    boolean hittable() { return f.state != FState.DOOR && f.state != FState.KO && f.state != FState.INTRO; }

    public int nearDoor(int floor, float x, float r) {
        int best = -1; float bd = r;
        for (int i = 0; i < doors.size(); i++) { Door d = doors.get(i); float dd = Math.abs(d.x - x); if (d.floor == floor && dd < bd) { bd = dd; best = i; } }
        return best;
    }

    public int nearWardrobe(int floor, float x, float r) {
        int best = -1; float bd = r;
        for (int i = 0; i < wardrobes.size(); i++) { Wardrobe w = wardrobes.get(i); float dd = Math.abs(w.x - x); if (w.floor == floor && dd < bd) { bd = dd; best = i; } }
        return best;
    }

    /** Nearest door on fromFloor that is the first step of a shortest route to targetFloor. -1 if none. */
    public int doorToward(int fromFloor, float x, int targetFloor) {
        int[] dist = new int[floors];
        java.util.Arrays.fill(dist, 999);
        dist[targetFloor] = 0;
        java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
        q.add(targetFloor);
        while (!q.isEmpty()) {
            int fl = q.poll();
            for (Door d : doors) if (d.floor == fl) { int o = doors.get(d.partner).floor; if (dist[o] > dist[fl] + 1) { dist[o] = dist[fl] + 1; q.add(o); } }
        }
        int best = -1; float bd = Float.MAX_VALUE;
        for (int i = 0; i < doors.size(); i++) {
            Door d = doors.get(i);
            if (d.floor != fromFloor) continue;
            int o = doors.get(d.partner).floor;
            if (dist[o] >= dist[fromFloor]) continue;
            float dd = Math.abs(d.x - x);
            if (dd < bd) { bd = dd; best = i; }
        }
        return best;
    }

    // ---------- St Francis ----------
    public float francisSpeed() {
        return Math.min(F_SPEED_MAX, night.fSpeed + f.hits * F_SPEED_PER_HIT) + (p.heldCharged || p.chargeT > 0 ? RAGE_BONUS : 0);
    }

    void stun(float len) {
        f.state = FState.STUNNED; f.t = 0; f.stunLen = len;
        ropes.clear();
        if (p.lassoed) freeLasso();
    }

    void freeLasso() {
        p.lassoed = false; p.mash = 0;
        f.lassoCd = LASSO_CD;
        if (f.state == FState.REEL) { f.state = FState.STUNNED; f.t = 0; f.stunLen = 0.35f; }
        events.add(new Event(E_LASSO_FREE, 0, p.floor, p.x));
    }

    void tickFrancis(float dt) {
        Francis f = this.f;
        f.t += dt; f.lungeCd -= dt; f.bookCd -= dt; f.yellCd -= dt; f.lassoCd -= dt;
        switch (f.state) {
            case INTRO, KO -> { }
            case STUNNED -> { if (f.t >= f.stunLen) { f.state = FState.CHASE; f.t = 0; events.add(new Event(E_RECOVER, 0, f.floor, f.x)); } }
            case FACEPLANT -> { if (f.t >= FACEPLANT) { f.state = FState.CHASE; f.t = 0; events.add(new Event(E_RECOVER, 0, f.floor, f.x)); } }
            case DOOR -> {
                if (f.t >= F_DOOR_TIME) {
                    Door d = doors.get(doors.get(f.transitDoor).partner);
                    f.floor = d.floor; f.x = d.x; d.openT = 0.4f; f.transitDoor = -1;
                    f.state = FState.CHASE; f.t = 0;
                    events.add(new Event(E_ARRIVE, 1, f.floor, f.x));
                }
            }
            case WINDUP -> { if (f.t >= WINDUP) { f.state = FState.LUNGE; f.t = 0; } }
            case LUNGE -> {
                f.x = clampX(f.x + f.facing * LUNGE_SPEED * dt);
                if (f.t >= LUNGE_TIME) {
                    f.state = FState.FACEPLANT; f.t = 0; f.lungeCd = 3f + rng.nextFloat() * 1.5f;
                    events.add(new Event(E_FACEPLANT, 0, f.floor, f.x));
                }
            }
            case THROW -> {
                if (f.t >= 0.3f) {
                    Book b = new Book(); b.floor = f.floor; b.x = f.x + f.facing * 30; b.vx = f.facing * BOOK_SPEED;
                    books.add(b); f.bookCd = night.bookCd + rng.nextFloat();
                    events.add(new Event(E_BOOK, 0, f.floor, f.x));
                    f.state = FState.CHASE; f.t = 0;
                }
            }
            case LASSO_WIND -> {
                if (f.t >= LASSO_WIND) {
                    Rope r = new Rope(); r.floor = f.floor; r.x = r.startX = f.x + f.facing * 30; r.vx = f.facing * LASSO_SPEED;
                    ropes.add(r); f.state = FState.LASSO_THROW; f.t = 0;
                }
            }
            case LASSO_THROW -> { if (ropes.isEmpty() && f.state == FState.LASSO_THROW) { f.state = FState.CHASE; f.t = 0; } }
            case REEL -> { if (!p.lassoed) { f.state = FState.CHASE; f.t = 0; } else f.facing = p.x > f.x ? 1 : -1; }
            case CHECK -> {
                if (f.t >= CHECK_TIME) {
                    int w = f.checkTarget;
                    wardrobes.get(w).openT = 0.5f;
                    boolean found = p.hidden == w;
                    events.add(new Event(E_CHECK, found ? 1 : 0, f.floor, f.x));
                    f.checkTarget = -1; f.state = FState.CHASE; f.t = 0;
                    if (found) { p.hidden = -1; caught(); }
                    else { searchOrder.remove((Integer) w); f.sawHide = -1; }
                }
            }
            case CHASE -> chase(dt);
        }
    }

    void chase(float dt) {
        Francis f = this.f;
        if (p.hidden >= 0) { search(dt); return; }
        if (p.transitDoor >= 0) {
            Door d = doors.get(p.transitDoor);
            if (d.floor == f.floor) { walkTo(d.x, dt); if (Math.abs(f.x - d.x) < 20) enterDoor(p.transitDoor); }
            return;
        }
        if (p.floor != f.floor) { goToFloor(p.floor, dt); return; }
        float dx = p.x - f.x, dist = Math.abs(dx);
        f.facing = dx >= 0 ? 1 : -1;
        if (f.yellCd <= 0 && dist < 900) { f.yellCd = 4.5f + rng.nextFloat() * 3; events.add(new Event(E_YELL, 0, f.floor, f.x)); }
        if (dist < LUNGE_RANGE && dist > 60 && f.lungeCd <= 0) { f.state = FState.WINDUP; f.t = 0; events.add(new Event(E_WINDUP, 0, f.floor, f.x)); return; }
        if (night.lasso && dist > LASSO_MIN && dist < LASSO_MAX && f.lassoCd <= 0) { f.state = FState.LASSO_WIND; f.t = 0; events.add(new Event(E_LASSO_WIND, 0, f.floor, f.x)); return; }
        if (night.books && dist > BOOK_MIN && dist < BOOK_MAX && f.bookCd <= 0) { f.state = FState.THROW; f.t = 0; return; }
        walkTo(p.x, dt);
    }

    void goToFloor(int target, float dt) {
        int d = -1;
        if (lastPlayerDoor >= 0 && lastPlayerDoorT < 4) {
            Door ld = doors.get(lastPlayerDoor);
            if (ld.floor == f.floor && doors.get(ld.partner).floor == target) d = lastPlayerDoor; // Scooby rule: same door you used
        }
        if (d < 0) d = doorToward(f.floor, f.x, target);
        if (d >= 0) { walkTo(doors.get(d).x, dt); if (Math.abs(f.x - doors.get(d).x) < 20) enterDoor(d); }
    }

    void search(float dt) {
        if (searchOrder.isEmpty()) for (int i = 0; i < wardrobes.size(); i++) searchOrder.add(i);
        int w = f.sawHide >= 0 ? f.sawHide : searchOrder.get(0);
        Wardrobe wd = wardrobes.get(w);
        if (wd.floor != f.floor) { goToFloor(wd.floor, dt); return; }
        walkTo(wd.x, dt);
        if (Math.abs(f.x - wd.x) < 16) { f.state = FState.CHECK; f.t = 0; f.checkTarget = w; }
    }

    void walkTo(float tx, float dt) {
        float dx = tx - f.x;
        if (Math.abs(dx) < 2) return;
        f.facing = dx > 0 ? 1 : -1;
        float step = Math.min(Math.abs(dx), francisSpeed() * DT);
        f.x += f.facing * step; f.walkT += DT;
    }

    void enterDoor(int d) {
        f.state = FState.DOOR; f.t = 0; f.transitDoor = d; doors.get(d).openT = 0.5f;
        events.add(new Event(E_DOOR, 1, f.floor, doors.get(d).x));
    }

    // ---------- projectiles & hazards ----------
    void tickVases(float dt) {
        for (Vase v : vases) {
            if (!v.alive) continue;
            v.vy -= GRAV * 0.55f * dt; v.x += v.vx * dt; v.y += v.vy * dt; v.spin += dt * 12;
            if (f.floor == v.floor && hitsFrancis(v)) {
                v.alive = false;
                if (v.holy && v.charged) {
                    f.state = FState.KO; f.t = 0; state = State.WON; stateT = 0;
                    p.lassoed = false;
                    events.add(new Event(E_HOLY_HIT, 0, f.floor, f.x));
                    events.add(new Event(E_WIN, 0, f.floor, f.x));
                } else {
                    f.hits++;
                    stun(STUN);
                    events.add(new Event(E_BONK, f.hits, f.floor, f.x));
                    if (v.holy) { events.add(new Event(E_WRONG_HOLY, 0, f.floor, f.x)); holyEscapes(v.floor, v.x); }
                }
                continue;
            }
            if (v.y <= 0 || v.x < 20 || v.x > W - 20) {
                v.alive = false;
                events.add(new Event(E_SHATTER, v.color, v.floor, v.x));
                if (v.holy) holyEscapes(v.floor, v.x);
            }
        }
        vases.removeIf(v -> !v.alive);
    }

    boolean hitsFrancis(Vase v) {
        if (!hittable()) return false;
        boolean lying = f.state == FState.FACEPLANT || f.state == FState.LUNGE;
        float hw = lying ? 70 : 34, top = lying ? 55 : 165;
        return Math.abs(v.x - f.x) < hw + 10 && v.y < top && v.y > -10;
    }

    void holyEscapes(int floor, float x) {
        missesHoly++;
        List<Pedestal> with = new ArrayList<>();
        for (Pedestal pd : pedestals) if (pd.vase && !(pd.floor == p.floor && Math.abs(pd.x - p.x) < 60)) with.add(pd);
        Pedestal pd;
        if (with.isEmpty()) { pd = pedestals.get(rng.nextInt(pedestals.size())); pd.vase = true; pd.color = rng.nextInt(6); }
        else pd = with.get(rng.nextInt(with.size()));
        pd.holy = true;
        events.add(new Event(E_HOLY_ESCAPE, 0, pd.floor, pd.x));
    }

    boolean bodyHit(float y, float half) {
        float bottom = p.jumpY, top = p.jumpY + (p.ducking ? 70 : 150);
        return y + half > bottom && y - half < top;
    }

    boolean playerExposed() { return p.hidden < 0 && p.transitDoor < 0 && p.invulnT <= 0; }

    void tickBooks(float dt) {
        for (Book b : books) {
            b.x += b.vx * dt; b.dist += Math.abs(b.vx) * dt;
            if (b.x < 0 || b.x > W || b.dist > 1300) { b.alive = false; continue; }
            if (b.floor == p.floor && playerExposed() && Math.abs(b.x - p.x) < 24 && bodyHit(BOOK_Y, 10)) {
                b.alive = false; p.dazeT = DAZE; p.screamT = 0; p.chargeT = 0;
                events.add(new Event(E_BOOK_HIT, 0, p.floor, p.x));
            }
        }
        books.removeIf(b -> !b.alive);
    }

    void tickRopes(float dt) {
        for (Rope r : ropes) {
            if (!r.alive) continue;
            r.x += r.vx * dt; r.dist += Math.abs(r.vx) * dt;
            if (r.dist > LASSO_RANGE || r.x < 0 || r.x > W) { r.alive = false; f.lassoCd = LASSO_CD * 0.7f; events.add(new Event(E_LASSO_MISS, 0, r.floor, r.x)); continue; }
            if (r.floor == p.floor && playerExposed() && Math.abs(r.x - p.x) < 26 && bodyHit(ROPE_Y, 12) && f.state == FState.LASSO_THROW) {
                r.alive = false;
                p.lassoed = true; p.mash = 0; p.chargeT = 0; p.screamT = 0;
                f.state = FState.REEL; f.t = 0; f.lassoCd = LASSO_CD;
                events.add(new Event(E_LASSO_HIT, 0, p.floor, p.x));
            }
        }
        ropes.removeIf(r -> !r.alive);
    }

    void tickBarrels(float dt) {
        if ((barrelT -= dt) <= 0) {
            barrelT = 4.5f + rng.nextFloat() * 3f;
            Barrel b = new Barrel();
            b.floor = rng.nextFloat() < 0.55f ? p.floor : rng.nextInt(floors);
            boolean fromLeft = rng.nextBoolean();
            b.x = fromLeft ? 30 : W - 30; b.vx = (fromLeft ? 1 : -1) * BARREL_SPEED * (0.85f + rng.nextFloat() * 0.3f);
            barrels.add(b);
            events.add(new Event(E_BARREL_SPAWN, 0, b.floor, b.x));
        }
        for (Barrel b : barrels) {
            if (!b.alive) continue;
            b.x += b.vx * dt; b.rot += b.vx * dt / 22f;
            if (b.x < 10 || b.x > W - 10) { b.alive = false; events.add(new Event(E_BARREL_SMASH, 0, b.floor, b.x)); continue; }
            if (b.floor == p.floor && playerExposed() && Math.abs(b.x - p.x) < 30 && p.jumpY < BARREL_H) {
                b.alive = false; p.dazeT = 1.0f; p.chargeT = 0; p.x = clampX(p.x + Math.signum(b.vx) * 70);
                events.add(new Event(E_BARREL_HIT_P, 0, p.floor, p.x));
                continue;
            }
            if (b.floor == f.floor && Math.abs(b.x - f.x) < 36 && hittable() && f.state != FState.STUNNED && f.state != FState.FACEPLANT) {
                b.alive = false; stun(1.4f);
                events.add(new Event(E_BARREL_HIT_F, 0, f.floor, f.x));
            }
        }
        barrels.removeIf(b -> !b.alive);
    }

    void tickBells(float dt) {
        bellT -= dt;
        if (!bellWarned && bellT <= BELL_WARN) { bellWarned = true; events.add(new Event(E_BELL_WARN, 0, floors - 1, W / 2)); }
        if (bellT <= 0) {
            bellT = BELL_PERIOD + rng.nextFloat() * 4; bellWarned = false;
            int top = floors - 2, hit = 0;
            if (p.floor >= top && p.hidden < 0 && p.transitDoor < 0 && !p.ducking) { p.dazeT = BELL_DAZE; p.chargeT = 0; hit |= 1; }
            if (f.floor >= top && hittable()) { stun(BELL_DAZE); hit |= 2; }
            events.add(new Event(E_BELL, hit, floors - 1, W / 2));
        }
    }

    // ---------- catching ----------
    void checkCatch() {
        if (p.hidden >= 0 || p.transitDoor >= 0 || p.invulnT > 0 || f.floor != p.floor) return;
        switch (f.state) {
            case CHASE, LUNGE, WINDUP, THROW, LASSO_WIND, LASSO_THROW, REEL -> { }
            default -> { return; }
        }
        float reach = f.state == FState.LUNGE ? 60 : 40;
        if (Math.abs(f.x - p.x) < reach && p.jumpY < CLEAR_HEIGHT) caught();
    }

    void caught() {
        caughtCount++;
        p.lives--;
        if (p.heldHoly) { p.heldHoly = false; holyEscapes(p.floor, p.x); }
        p.holding = false; p.heldCharged = false; p.lassoed = false; p.mash = 0; p.chargeT = 0;
        ropes.clear();
        events.add(new Event(E_CAUGHT, p.lives, p.floor, p.x));
        if (p.lives <= 0) {
            state = State.LOST; stateT = 0; f.state = FState.CHASE;
            events.add(new Event(E_LOSE, 0, p.floor, p.x));
            return;
        }
        List<Integer> far = new ArrayList<>();
        for (int i = 0; i < doors.size(); i++) if (doors.get(i).floor != f.floor) far.add(i);
        if (far.isEmpty()) for (int i = 0; i < doors.size(); i++) far.add(i);
        Door d = doors.get(far.get(rng.nextInt(far.size())));
        p.floor = d.floor; p.x = d.x; p.jumpY = 0; p.vy = 0; p.dazeT = 0; p.ducking = false;
        p.invulnT = 2.2f; d.openT = 0.4f;
        f.state = FState.STUNNED; f.t = 0; f.stunLen = 1.4f;
        events.add(new Event(E_RESPAWN, 0, p.floor, p.x));
    }

    // ---------- helpers for the bot and screen ----------
    public float distToFrancis() { return f.floor == p.floor ? Math.abs(f.x - p.x) : 99999; }
    public boolean francisDangerous() {
        return switch (f.state) { case CHASE, WINDUP, LUNGE, THROW, LASSO_WIND, LASSO_THROW, REEL -> true; default -> false; };
    }
    public float floorY(int floor) { return floor * FLOOR_H; }
}
