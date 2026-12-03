# Holy Ghosted

![St Francis chasing you through the house](docs/chase.png)

A Scooby-Doo style chase game in libGDX (desktop). You play the guy from the photo, his real face on a cartoon body, running around a three-floor haunted house. St Francis, a friar in a brown robe with a halo, chases you the whole time yelling "DIDDLE DIDDLE, I WANT TO DIDDLE YOU!" You run, scream, jump over him, duck his flying hymnals, hide in wardrobes, and throw flower vases at his head. One vase in the house holds the Holy Ghost. Hit him with that vase and you win.

## How a game works

- You start on the ground floor. St Francis starts in the attic and comes looking for you after a short intro.
- There are 18 vases on pedestals (6 per floor). Walk over one to pick it up. You carry one at a time.
- Throw a vase at St Francis. A normal vase stuns him for a few seconds, but every bonk makes him a little faster.
- One vase is holy. When you pick it up it glows and hums. Hit him with it and he goes down in a beam of light. That's the win.
- If you throw the holy vase and miss, the Holy Ghost flees into a random vase somewhere else in the house.
- If he touches you, you lose a life and wriggle free out of a door on another floor. Three lives.
- Empty pedestals refill with a normal vase after 15 seconds.

## Rules

| Thing | What it does |
|---|---|
| Doors | Each door leads to a door on another floor. The plate above it says which floor (GROUND / UPSTAIRS / ATTIC). Same door every game in a given seed. |
| Following | If he sees you go through a door, he follows through the same door, Scooby-Doo style. |
| Wardrobes | Hide inside. If he saw you get in (on your floor, within 450 px), he walks straight over and opens it. If not, he searches wardrobes at random. You can only stay in 10 seconds before you need air. |
| His grab | Touching you on the ground catches you. Jumping clears him, so you can vault over him when cornered. |
| His dive | When he gets close he crouches (a red "!" appears) and dives along the floor. Jump to clear it. If he misses, he faceplants and lies there for about a second. |
| Hymnals | From mid range he throws a hymnal at head height. Duck (you crawl) or jump high to dodge. A hit dazes you and slows you down for a second. |
| Scream | Shift. A 1.1-second sprint burst. 5-second cooldown (bar top left). |
| His speed | 232 px/s at the start, +12 per bonk, max 320. You run at 270 and scream at 450. |

## Controls

| Key | Action |
|---|---|
| A / D or arrows | Run |
| Space | Jump |
| S / Down | Duck (crawl) |
| W / Up | Use a door, or hide in / leave a wardrobe |
| J, E, F or Left Ctrl | Throw the vase you're holding |
| Shift or K | Scream (speed burst) |
| Esc | Pause |

The minimap bottom right shows all three floors: you (green), him (red), doors (brown), wardrobes (dark), and vases (coloured dots). A red arrow on the screen edge means he's on your floor but off screen.

## Running it

- **Windows:** double-click `Play Holy Ghosted.bat`. The first run builds the jar (needs Java 17+; it also finds Android Studio's bundled Java).
- **Terminal:** `./gradlew lwjgl3:run`
- **Jar:** `./gradlew lwjgl3:dist`, then `java -jar lwjgl3/build/libs/HolyGhosted.jar`

Debug flags (work with the jar, the .bat, or `lwjgl3:run --args="..."`):

| Flag | What it does |
|---|---|
| `--solo` | Skip the title screen and start a game |
| `--autoplay` | A bot plays for you |
| `--seed <n>` | Fixed house layout and holy vase |
| `--fast <n>` | Run the game n times faster |
| `--shot <file.png> <seconds>` | Save a screenshot after that many seconds, then quit |

## Using a different face

The protagonist's head is `assets/sprites/face.png`, cut from the source photo by `tools/make_face.py`:

```
python tools/make_face.py path/to/photo.jpg 148 170 72 116
```

The four numbers are the centre x, centre y, half-width and half-height of the head oval, in the photo's pixels. It brightens the crop a bit and gives it a soft oval edge. Any photo works.

## Project layout

```
core/      all game code
lwjgl3/    desktop launcher + fat jar build
assets/    sfx/ music/ fonts/ sprites/face.png
tools/     make_sfx.py (every sound and both music loops), make_face.py (photo head)
```

| File | What's in it |
|---|---|
| `House.java` | All the rules. Plain Java, no libGDX, 60 Hz fixed tick. House layout, player, St Francis's AI, vases, hymnals, catching. |
| `Bot.java` | Plays the protagonist through the same Input struct a human uses. Used by `--autoplay`, the title screen demo, and the sim. |
| `Sim.java` | Headless balance run. |
| `HolyGhosted.java` | Screens (title, play, pause, settings, end), input, camera, events to sound/particles/text, HUD. |
| `Draw.java` | Every shape-drawn thing: the house, doors, wardrobes, vases, St Francis's poses, the body, the Holy Ghost. |
| `Sfx.java` | Loads the wavs, plays them with distance falloff and pan, switches menu/chase music. |
| `Save.java` | Sound, music, fullscreen, wins, best time. |

## How events reach the screen

`House.step()` never plays sound or draws. When something happens it appends an `Event` (type, a number, floor, x). `HolyGhosted.handleEvents()` reads those after each tick and turns them into sounds, shards and petals, floating text ("BONK!", "HYMNAL TO THE FACE"), banners, speech bubbles, screen shake and freeze frames.

## Sounds

All sounds and both music loops are synthesized by `tools/make_sfx.py` (numpy + scipy). St Francis's line is a wobbly gibberish voice with the words shown in a speech bubble. To use a real recording, save it as `assets/sfx/francis.wav` (same for `scream.wav` or any other file) and rebuild.

## Tuning constants

All at the top of `House.java`: run/scream/duck speeds, jump strength, how high you need to be to clear him (`CLEAR_HEIGHT`), his speed and speed per bonk, dive range and speed, hymnal range and cooldown, stun length, how far away he can see you hide (`SEE_DIST`), hiding limit, vase throw speed, vase respawn time, lives.

## Last balance run

`./gradlew core:sim -Pruns=200`

| Bot | Win | Lose | Timeout (5 min) | Avg win time | Vases / game | Caught / game |
|---|---|---|---|---|---|---|
| Good (skill 0.9) | 84% | 15% | 2% | 54 s | 15.9 | 1.0 |
| Sloppy (skill 0.5) | 87% | 12% | 2% | 66 s | 17.5 | 0.9 |
| Never throws | 0% | 100% | 0% | – | 0 | 3.0 |

A player who only runs always gets caught eventually. Bots read danger perfectly when they do read it, so a human will lose more than this.

## Not in this version

- Online multiplayer (no Fly server)
- Android build
- Real voice lines (drop-in wavs work, see Sounds)
- Stairs; doors are the only way between floors
