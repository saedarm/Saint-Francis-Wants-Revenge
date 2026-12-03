package com.saedarm.holyghosted;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * All the rules for Holy Ghosted. Plain Java, no libGDX, fixed 60 Hz tick.
 * Side view: three floors stacked, each a long hallway. x is an entity's centre,
 * y is height above its own floor. It never draws or plays sound; it appends Events.
 */
public class House {
    // ---- feel ----
    public static final float DT = 1 / 60f;
    public static final int FLOORS = 3;
    public static final float W = 3600, FLOOR_H = 300;
    public static final float P_SPEED = 270, P_SCREAM_SPEED = 450, P_DUCK_SPEED = 110, P_DAZED_SPEED = 90;
    public static final float GRAV = 1700, JUMP_V = 640;
    public static final float CLEAR_HEIGHT = 58;      // jumpY above this clears his grab and his dive
    public static final float SCREAM_TIME = 1.1f, SCREAM_CD = 5f;
    public static final float HIDE_MAX = 10f;         // you have to come out for air
    public static final float P_DOOR_TIME = 0.35f, F_DOOR_TIME = 0.55f;
    public static final float F_SPEED = 232, F_SPEED_PER_HIT = 12, F_SPEED_MAX = 320;
    public static final float SEE_DIST = 450;         // hide closer than this and he saw you do it
    public static final float LUNGE_RANGE = 190, LUNGE_SPEED = 700, LUNGE_TIME = 0.38f, WINDUP = 0.38f, FACEPLANT = 1.15f;
    public static final float BOOK_MIN = 300, BOOK_MAX = 900, BOOK_SPEED = 560, BOOK_Y = 95, BOOK_CD = 3.6f;
    public static final float STUN = 2.7f, DAZE = 0.9f, CHECK_TIME = 1.1f;
    public static final float VASE_VX = 700, VASE_VY = 170, VASE_Y = 110, VASE_RESPAWN = 15f;
    public static final int LIVES = 3;
    public static final float INTRO = 2.5f;

    // ---- events ----
    public static final int E_JUMP = 1, E_LAND = 2, E_THROW = 3, E_SHATTER = 4, E_BONK = 5, E_HOLY_HIT = 6,
            E_HOLY_ESCAPE = 7, E_PICKUP = 8, E_DOOR = 9, E_HIDE = 10, E_UNHIDE = 11, E_CHECK = 12, E_YELL = 13,
            E_WINDUP = 14, E_FACEPLANT = 15, E_BOOK = 16, E_BOOK_HIT = 17, E_CAUGHT = 18, E_RESPAWN = 19,
            E_SCREAM = 20, E_WIN = 21, E_LOSE = 22, E_RECOVER = 23, E_VASE_BACK = 24, E_ARRIVE = 25, E_AIR = 26;

    public static class Event {
        public int type, a, floor; public float x;
        Event(int type, int a, int floor, float x) { this.type = type; this.a = a; this.floor = floor; this.x = x; }
    }

    public static class Input {
        public static final int JUMP = 1, THROW = 2, USE = 4, SCREAM = 8;
        public float moveX; public boolean duck; public int presses;
        public void clear() { moveX = 0; duck = false; presses = 0; }
    }

    public static class Door { public int floor, partner; public float x; public float openT; }
    public static class Wardrobe { public int floor; public float x; public float openT; }
    public static class Pedestal { public int floor; public float x; public boolean vase, holy; public float respawn; public int color; }
    public static class Vase { public int floor; public float x, y, vx, vy; public boolean holy, alive = true; public int color; public float spin; }
    public static class Book { public int floor; public float x, vx, dist; public boolean alive = true; }

    public static class Player {
        public int floor; public float x, jumpY, vy; public int facing = 1;
        public boolean ducking, holding, heldHoly; public int heldColor;
        public int hidden = -1; public float hideT;
        public int transitDoor = -1; public float transitT;
        public float screamT, screamCd, dazeT, invulnT, runT;
        public int lives = LIVES;
        public boolean grounded() { return jumpY <= 0; }
    }

    public enum FState { INTRO, CHASE, WINDUP, LUNGE, FACEPLANT, THROW, STUNNED, DOOR, CHECK, KO }

    public static class Francis {
        public int floor; public float x; public int facing = -1;
        public FState state = FState.INTRO; public float t;
        public int hits; public float speed = F_SPEED;
        public float lungeCd = 2, bookCd = 3, yellCd = 1;
        public int transitDoor = -1, checkTarget = -1, sawHide = -1;
        public boolean knows = true; public float walkT;
    }

    public enum State { INTRO, PLAY, WON, LOST }

    public final Random rng;
    public final List<Door> doors = new ArrayList<>();
    public final List<Wardrobe> wardrobes = new ArrayList<>();
    public final List<Pedestal> pedestals = new ArrayList<>();
    public final List<Vase> vases = new ArrayList<>();
    public final List<Book> books = new ArrayList<>();
    public final List<Event> events = new ArrayList<>();
    public final Player p = new Player();
    public final Francis f = new Francis();
    public State state = State.INTRO;
    public float time, stateT;
    public int thrown, missesHoly, caughtCount;
    int lastPlayerDoor = -1; float lastPlayerDoorT = 99;
    final List<Integer> searchOrder = new ArrayList<>();

    public House(long seed) {
        rng = new Random(seed);
        build();
        p.floor = 0; p.x = 220;
        f.floor = FLOORS - 1; f.x = W - 260;
        f.state = FState.INTRO;
        events.add(new Event(E_YELL, 0, f.floor, f.x));
    }

    // ---------- layout ----------
    void build() {
        int slots = 24; float slotW = W / (slots + 1);
        int[][] doorIdx = new int[FLOORS][];
        for (int fl = 0; fl < FLOORS; fl++) {
            // 4 doors, 3 wardrobes, 6 pedestals spread over 24 slots
            List<Integer> free = new ArrayList<>();
            for (int s = 1; s < slots; s++) free.add(s);
            java.util.Collections.shuffle(free, rng);
            List<Integer> pick = new ArrayList<>(free.subList(0, 13));
            // keep slots at least 2 apart where possible
            pick.sort(Integer::compareTo);
            for (int i = 1; i < pick.size(); i++) if (pick.get(i) <= pick.get(i - 1)) pick.set(i, pick.get(i - 1) + 1);
            List<Integer> kinds = new ArrayList<>();
            for (int i = 0; i < 4; i++) kinds.add(0);
            for (int i = 0; i < 3; i++) kinds.add(1);
            for (int i = 0; i < 6; i++) kinds.add(2);
            java.util.Collections.shuffle(kinds, rng);
            doorIdx[fl] = new int[4]; int di = 0;
            for (int i = 0; i < pick.size(); i++) {
                float x = Math.min(W - 120, slotW * pick.get(i) + rng.nextFloat() * 30 - 15);
                switch (kinds.get(i)) {
                    case 0 -> { Door d = new Door(); d.floor = fl; d.x = x; doorIdx[fl][di++] = doors.size(); doors.add(d); }
                    case 1 -> { Wardrobe w = new Wardrobe(); w.floor = fl; w.x = x; wardrobes.add(w); }
                    default -> { Pedestal pd = new Pedestal(); pd.floor = fl; pd.x = x; pd.vase = true; pd.color = rng.nextInt(6); pedestals.add(pd); }
                }
            }
        }
        // pair doors so every pair of floors is linked at least once
        int[] used = new int[FLOORS];
        int[][] pairs = {{0, 1}, {1, 2}, {0, 2}, {0, 1}, {1, 2}, {0, 2}};
        for (int[] pr : pairs) {
            int a = doorIdx[pr[0]][used[pr[0]]++], b = doorIdx[pr[1]][used[pr[1]]++];
            doors.get(a).partner = b; doors.get(b).partner = a;
        }
        pedestals.get(rng.nextInt(pedestals.size())).holy = true;
    }

    // ---------- tick ----------
    public void step(Input in) {
        events.clear();
        float dt = DT;
        stateT += dt;
        if (state == State.WON || state == State.LOST) { tickFrancisOnly(dt); return; }
        time += state == State.PLAY ? dt : 0;
        if (state == State.INTRO && stateT > INTRO) { state = State.PLAY; stateT = 0; f.state = FState.CHASE; }
        lastPlayerDoorT += dt;
        tickPlayer(in, dt);
        tickFrancis(dt);
        tickVases(dt);
        tickBooks(dt);
        for (Pedestal pd : pedestals) if (!pd.vase && (pd.respawn -= dt) <= 0) { pd.vase = true; pd.color = rng.nextInt(6); events.add(new Event(E_VASE_BACK, 0, pd.floor, pd.x)); }
        for (Door d : doors) d.openT = Math.max(0, d.openT - dt);
        for (Wardrobe w : wardrobes) w.openT = Math.max(0, w.openT - dt);
        if (state == State.PLAY) checkCatch();
    }

    void tickFrancisOnly(float dt) {
        if (f.state == FState.KO) f.t += dt;
        for (Vase v : vases) v.alive = false;
        books.clear();
    }

    void tickPlayer(Input in, float dt) {
        Player p = this.p;
        p.screamCd -= dt; p.screamT -= dt; p.dazeT -= dt; p.invulnT -= dt;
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
        p.ducking = in.duck && ground;
        float speed = p.dazeT > 0 ? P_DAZED_SPEED : p.ducking ? P_DUCK_SPEED : p.screamT > 0 ? P_SCREAM_SPEED : P_SPEED;
        float mx = Math.max(-1, Math.min(1, in.moveX));
        if (Math.abs(mx) > 0.1f) { p.facing = mx > 0 ? 1 : -1; p.runT += dt; } else p.runT = 0;
        p.x = Math.max(40, Math.min(W - 40, p.x + mx * speed * dt));

        if ((in.presses & Input.SCREAM) != 0 && p.screamCd <= 0) {
            p.screamT = SCREAM_TIME; p.screamCd = SCREAM_CD;
            events.add(new Event(E_SCREAM, 0, p.floor, p.x));
        }
        if ((in.presses & Input.JUMP) != 0 && ground && p.dazeT <= 0) {
            p.vy = JUMP_V; p.jumpY = 0.01f;
            events.add(new Event(E_JUMP, 0, p.floor, p.x));
        }
        if (!ground) {
            p.vy -= GRAV * dt; p.jumpY += p.vy * dt;
            if (p.jumpY <= 0) { p.jumpY = 0; p.vy = 0; events.add(new Event(E_LAND, 0, p.floor, p.x)); }
        }
        if ((in.presses & Input.THROW) != 0 && p.holding) {
            Vase v = new Vase();
            v.floor = p.floor; v.x = p.x + p.facing * 20; v.y = p.jumpY + (p.ducking ? 60 : VASE_Y);
            v.vx = p.facing * VASE_VX; v.vy = VASE_VY; v.holy = p.heldHoly; v.color = p.heldColor;
            vases.add(v);
            p.holding = false; p.heldHoly = false; thrown++;
            events.add(new Event(E_THROW, v.holy ? 1 : 0, p.floor, p.x));
        }
        if ((in.presses & Input.USE) != 0 && p.grounded()) {
            int d = nearDoor(p.floor, p.x, 42), w = nearWardrobe(p.floor, p.x, 52);
            if (d >= 0 && (w < 0 || Math.abs(doors.get(d).x - p.x) <= Math.abs(wardrobes.get(w).x - p.x))) {
                p.transitDoor = d; p.transitT = P_DOOR_TIME; doors.get(d).openT = 0.4f;
                lastPlayerDoor = d; lastPlayerDoorT = 0;
                events.add(new Event(E_DOOR, 0, p.floor, doors.get(d).x));
            } else if (w >= 0) {
                hide(w);
            }
        }
        // pick up
        if (!p.holding && p.grounded()) {
            for (Pedestal pd : pedestals) {
                if (pd.vase && pd.floor == p.floor && Math.abs(pd.x - p.x) < 34) {
                    pd.vase = false; pd.respawn = VASE_RESPAWN;
                    p.holding = true; p.heldHoly = pd.holy; p.heldColor = pd.color; pd.holy = false;
                    events.add(new Event(E_PICKUP, p.heldHoly ? 1 : 0, p.floor, p.x));
                    break;
                }
            }
        }
    }

    void hide(int w) {
        p.hidden = w; p.hideT = 0; wardrobes.get(w).openT = 0.3f;
        p.x = wardrobes.get(w).x; p.screamT = 0;
        boolean seen = f.floor == p.floor && Math.abs(f.x - p.x) < SEE_DIST && seesAndAble();
        f.sawHide = seen ? w : -1;
        f.knows = false;
        searchOrder.clear();
        for (int i = 0; i < wardrobes.size(); i++) searchOrder.add(i);
        java.util.Collections.shuffle(searchOrder, rng);
        // he tends to check his own floor first
        searchOrder.sort((a, b) -> Integer.compare(wardrobes.get(a).floor == f.floor ? 0 : 1, wardrobes.get(b).floor == f.floor ? 0 : 1));
        if (seen) { searchOrder.remove((Integer) w); searchOrder.add(0, w); }
        events.add(new Event(E_HIDE, seen ? 1 : 0, p.floor, p.x));
    }

    void unhide() {
        Wardrobe w = wardrobes.get(p.hidden);
        w.openT = 0.3f; p.hidden = -1;
        f.knows = true; f.sawHide = -1;
        if (f.state == FState.CHECK) { f.state = FState.CHASE; f.t = 0; }
        events.add(new Event(E_UNHIDE, 0, p.floor, w.x));
    }

    boolean seesAndAble() {
        return f.state == FState.CHASE || f.state == FState.WINDUP || f.state == FState.THROW || f.state == FState.LUNGE;
    }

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

    // ---------- St Francis ----------
    void tickFrancis(float dt) {
        Francis f = this.f;
        f.t += dt; f.lungeCd -= dt; f.bookCd -= dt; f.yellCd -= dt;
        switch (f.state) {
            case INTRO -> { }
            case KO -> { }
            case STUNNED, FACEPLANT -> {
                float len = f.state == FState.STUNNED ? STUN : FACEPLANT;
                if (f.t >= len) { f.state = FState.CHASE; f.t = 0; events.add(new Event(E_RECOVER, 0, f.floor, f.x)); }
            }
            case DOOR -> {
                if (f.t >= F_DOOR_TIME) {
                    Door d = doors.get(doors.get(f.transitDoor).partner);
                    f.floor = d.floor; f.x = d.x; d.openT = 0.4f; f.transitDoor = -1;
                    f.state = FState.CHASE; f.t = 0;
                    events.add(new Event(E_ARRIVE, 1, f.floor, f.x));
                }
            }
            case WINDUP -> {
                if (f.t >= WINDUP) { f.state = FState.LUNGE; f.t = 0; }
            }
            case LUNGE -> {
                f.x = Math.max(40, Math.min(W - 40, f.x + f.facing * LUNGE_SPEED * dt));
                if (f.t >= LUNGE_TIME) {
                    f.state = FState.FACEPLANT; f.t = 0; f.lungeCd = 3f + rng.nextFloat() * 1.5f;
                    events.add(new Event(E_FACEPLANT, 0, f.floor, f.x));
                }
            }
            case THROW -> {
                if (f.t >= 0.3f) {
                    Book b = new Book(); b.floor = f.floor; b.x = f.x + f.facing * 30; b.vx = f.facing * BOOK_SPEED;
                    books.add(b); f.bookCd = BOOK_CD + rng.nextFloat();
                    events.add(new Event(E_BOOK, 0, f.floor, f.x));
                    f.state = FState.CHASE; f.t = 0;
                }
            }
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
            // he saw you duck through a door: he follows through the same one
            Door d = doors.get(p.transitDoor);
            if (d.floor == f.floor) { walkTo(d.x, dt); if (Math.abs(f.x - d.x) < 20) enterDoor(p.transitDoor); }
            return;
        }
        if (p.floor != f.floor) {
            int d = doorToward(p.floor);
            if (d >= 0) { walkTo(doors.get(d).x, dt); if (Math.abs(f.x - doors.get(d).x) < 20) enterDoor(d); }
            return;
        }
        float dx = p.x - f.x, dist = Math.abs(dx);
        f.facing = dx >= 0 ? 1 : -1;
        if (f.yellCd <= 0 && dist < 900) { f.yellCd = 4.5f + rng.nextFloat() * 3; events.add(new Event(E_YELL, 0, f.floor, f.x)); }
        if (dist < LUNGE_RANGE && dist > 60 && f.lungeCd <= 0) { f.state = FState.WINDUP; f.t = 0; events.add(new Event(E_WINDUP, 0, f.floor, f.x)); return; }
        if (dist > BOOK_MIN && dist < BOOK_MAX && f.bookCd <= 0) { f.state = FState.THROW; f.t = 0; return; }
        walkTo(p.x, dt);
    }

    void search(float dt) {
        Francis f = this.f;
        if (searchOrder.isEmpty()) for (int i = 0; i < wardrobes.size(); i++) searchOrder.add(i);
        int w = f.sawHide >= 0 ? f.sawHide : searchOrder.get(0);
        Wardrobe wd = wardrobes.get(w);
        if (wd.floor != f.floor) {
            int d = doorToward(wd.floor);
            if (d >= 0) { walkTo(doors.get(d).x, dt); if (Math.abs(f.x - doors.get(d).x) < 20) enterDoor(d); }
            return;
        }
        walkTo(wd.x, dt);
        if (Math.abs(f.x - wd.x) < 16) { f.state = FState.CHECK; f.t = 0; f.checkTarget = w; }
    }

    void walkTo(float tx, float dt) {
        float dx = tx - f.x;
        if (Math.abs(dx) < 2) return;
        f.facing = dx > 0 ? 1 : -1;
        float step = Math.min(Math.abs(dx), f.speed * dt);
        f.x += f.facing * step; f.walkT += dt;
    }

    void enterDoor(int d) {
        f.state = FState.DOOR; f.t = 0; f.transitDoor = d; doors.get(d).openT = 0.5f;
        events.add(new Event(E_DOOR, 1, f.floor, doors.get(d).x));
    }

    /** Nearest door on Francis's floor that heads toward targetFloor (all floors are directly linked). */
    int doorToward(int targetFloor) {
        // Scooby rule: if you just went through a door on his floor that leads where you are, he takes that one
        if (lastPlayerDoor >= 0 && lastPlayerDoorT < 4) {
            Door d = doors.get(lastPlayerDoor);
            if (d.floor == f.floor && doors.get(d.partner).floor == targetFloor) return lastPlayerDoor;
        }
        int best = -1; float bd = Float.MAX_VALUE;
        for (int i = 0; i < doors.size(); i++) {
            Door d = doors.get(i);
            if (d.floor != f.floor || doors.get(d.partner).floor != targetFloor) continue;
            float dd = Math.abs(d.x - f.x);
            if (dd < bd) { bd = dd; best = i; }
        }
        return best;
    }

    // ---------- projectiles ----------
    void tickVases(float dt) {
        for (Vase v : vases) {
            if (!v.alive) continue;
            v.vy -= GRAV * 0.55f * dt; v.x += v.vx * dt; v.y += v.vy * dt; v.spin += dt * 12;
            if (f.floor == v.floor && hitsFrancis(v)) {
                v.alive = false;
                if (v.holy) {
                    f.state = FState.KO; f.t = 0; state = State.WON; stateT = 0;
                    events.add(new Event(E_HOLY_HIT, 0, f.floor, f.x));
                    events.add(new Event(E_WIN, 0, f.floor, f.x));
                } else {
                    f.hits++; f.speed = Math.min(F_SPEED_MAX, F_SPEED + f.hits * F_SPEED_PER_HIT);
                    f.state = FState.STUNNED; f.t = 0;
                    events.add(new Event(E_BONK, f.hits, f.floor, f.x));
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
        if (f.state == FState.DOOR || f.state == FState.KO || f.state == FState.INTRO) return false;
        boolean lying = f.state == FState.FACEPLANT || f.state == FState.LUNGE;
        float hw = lying ? 70 : 34, top = lying ? 55 : 165;
        return Math.abs(v.x - f.x) < hw + 10 && v.y < top && v.y > -10;
    }

    void holyEscapes(int floor, float x) {
        missesHoly++;
        List<Pedestal> with = new ArrayList<>();
        for (Pedestal pd : pedestals) if (pd.vase) with.add(pd);
        Pedestal pd;
        if (with.isEmpty()) { pd = pedestals.get(rng.nextInt(pedestals.size())); pd.vase = true; pd.color = rng.nextInt(6); }
        else pd = with.get(rng.nextInt(with.size()));
        pd.holy = true;
        events.add(new Event(E_HOLY_ESCAPE, 0, floor, x));
    }

    void tickBooks(float dt) {
        for (Book b : books) {
            b.x += b.vx * dt; b.dist += Math.abs(b.vx) * dt;
            if (b.x < 0 || b.x > W || b.dist > 1300) { b.alive = false; continue; }
            if (b.floor == p.floor && p.hidden < 0 && p.transitDoor < 0 && Math.abs(b.x - p.x) < 24) {
                float bottom = p.jumpY, top = p.jumpY + (p.ducking ? 70 : 150);
                if (BOOK_Y + 10 > bottom && BOOK_Y - 10 < top && p.invulnT <= 0) {
                    b.alive = false; p.dazeT = DAZE; p.screamT = 0;
                    events.add(new Event(E_BOOK_HIT, 0, p.floor, p.x));
                }
            }
        }
        books.removeIf(b -> !b.alive);
    }

    // ---------- catching ----------
    void checkCatch() {
        if (p.hidden >= 0 || p.transitDoor >= 0 || p.invulnT > 0 || f.floor != p.floor) return;
        if (f.state != FState.CHASE && f.state != FState.LUNGE && f.state != FState.WINDUP && f.state != FState.THROW) return;
        float reach = f.state == FState.LUNGE ? 60 : 40;
        if (Math.abs(f.x - p.x) < reach && p.jumpY < CLEAR_HEIGHT) caught();
    }

    void caught() {
        caughtCount++;
        p.lives--;
        if (p.heldHoly) { p.heldHoly = false; holyEscapes(p.floor, p.x); }
        p.holding = false;
        events.add(new Event(E_CAUGHT, p.lives, p.floor, p.x));
        if (p.lives <= 0) {
            state = State.LOST; stateT = 0; f.state = FState.CHASE;
            events.add(new Event(E_LOSE, 0, p.floor, p.x));
            return;
        }
        // you wriggle free and pop out of a door on another floor
        List<Integer> far = new ArrayList<>();
        for (int i = 0; i < doors.size(); i++) if (doors.get(i).floor != f.floor) far.add(i);
        Door d = doors.get(far.get(rng.nextInt(far.size())));
        p.floor = d.floor; p.x = d.x; p.jumpY = 0; p.vy = 0; p.dazeT = 0; p.ducking = false;
        p.invulnT = 2.2f; d.openT = 0.4f;
        f.state = FState.STUNNED; f.t = STUN - 1.4f; f.knows = true;
        events.add(new Event(E_RESPAWN, 0, p.floor, p.x));
    }

    // ---------- helpers for the bot and screen ----------
    public float distToFrancis() { return f.floor == p.floor ? Math.abs(f.x - p.x) : 99999; }
    public boolean francisDangerous() { return f.state == FState.CHASE || f.state == FState.WINDUP || f.state == FState.LUNGE || f.state == FState.THROW; }
    public float floorY(int floor) { return floor * FLOOR_H; }
}
