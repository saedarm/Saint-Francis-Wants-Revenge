# St Francis' Revenge

![St Francis lassoing you in the church](docs/chase.png)

A Scooby-Doo style chase game in libGDX (desktop). You play the guy from the photo, his real face on a cartoon body. Your car breaks down on a stormy night, you knock on the only door for miles, and St Francis, a friar in a brown robe with a halo, chases you through four haunted nights yelling "DIDDLE DIDDLE, I WANT TO DIDDLE YOU!" (and a dozen other things a deranged friar might yell) You run, scream, jump over him, duck his hymnals and his rosary lasso, hide in wardrobes, throw flower vases at his head, and swing candelabras. One vase holds the Holy Ghost. Find it, bless it at the altar, and hit him with it. After the last night you pull off his mask, and it was Moat all along.

## Modes

- **Story:** four nights, unlocked one at a time. Night 1 starts with the intro cutscene (any key skips it). Night 4 ends with the unmask.
- **Endless:** rounds keep coming, cycling through the four places. He gets faster every round and his tricks switch on as you go. You get +1 life every second round (max 5). Your best round count is saved.

## The nights

| Night | Place | What's new |
|---|---|---|
| 1 | The House | Grab, dive, hymnals. 3 floors. |
| 2 | The Church | Rosary lasso. Confession booths instead of wardrobes, pews, stained glass. |
| 3 | The Monastery Basement | Pitch dark: you only see by candlelight, his halo glows so you can spot him coming. Wine barrels roll down the halls. |
| 4 | The Bell Tower | Five floors. Every ~20 seconds the bells ring and daze anyone on the top two floors who isn't ducking. Ends with the unmask. |

## How a night works

1. **Find 3 clues.** Glowing scrolls float around the floors. Clue 1 tells you which floor the Holy Ghost is on, clue 2 tells you the vase color, clue 3 wakes it up.
2. **Grab the glowing vase.** Once awake it sits in a beam of light (also a star on the minimap). Before that, that one vase "won't budge", which is itself a hint if you find it early.
3. **Bless it at the altar.** Each night has one altar. Stand at it holding the holy vase and press W. It takes 1.6 seconds and you can't move, so pick your moment. Once it's blessed, he gets furious (red glow, faster).
4. **Hit him with it.** A blessed vase hit knocks him out in a beam of light. Nights 1–3 he gets blasted through the ceiling and escapes. Night 4 is the unmask.

If you hit him with the holy vase before it's blessed, it just bonks him and the Holy Ghost flees to another vase. If you miss, same thing. If he catches you while you're holding it, same thing.

## Rules

| Thing | What it does |
|---|---|
| Vases | 3–6 per floor on pedestals. A normal vase stuns him for 2.7 s. Every bonk makes him slightly faster (+5 px/s). Empty pedestals refill after 15 s. |
| Candelabra | On stands around each night. Pick one up and you get 3 swings (F). A swing knocks him back and stuns him for 1.6 s, breaks you out of the lasso, and smashes hymnals and barrels in front of you. It also lights up the dark basement. Stands refill after 25 s. You can carry a candelabra and a vase at the same time. |
| Rosary lasso (Night 2+) | From mid range he spins his rosary ("ROSARY!") and throws it. Duck or jump high to dodge. If it catches you, he reels you in. Mash SPACE 12 times to break free, or swing a candelabra. If he reels you all the way in, you're caught. |
| His grab | Touching you on the ground catches you. Jumping clears him, so you can vault over him when cornered. |
| His dive | A red "!" means he's about to dive along the floor. Jump it. If he misses he faceplants. |
| Hymnals | Thrown at head height. Duck or jump high. A hit dazes you for a second. |
| Barrels (Night 3) | Roll in from either end. Jump them. They also stun him if they hit him. |
| Bells (Night 4) | A warning shows 2.5 s before. Hold S (duck) on the top two floors or get dazed for 2 s. He gets dazed too. |
| Doors | Each leads to another floor; the plate above says which. If he sees you go through, he follows through the same door. |
| Wardrobes / confession booths | Hide inside (max 10 s). If he saw you get in, he opens that one. If not, he checks them at random. |
| Scream | SHIFT. 1.1 s sprint burst, 5 s cooldown. |
| Lives | 3 per night. Caught = lose a life and pop out of a door on another floor. |

## Controls

| Key | Action |
|---|---|
| A / D or arrows | Run |
| Space | Jump (mash when lassoed) |
| S / Down | Duck (crawl) |
| W / Up | Door, wardrobe, or bless at the altar |
| J, E or Left Ctrl | Throw the vase |
| F or L | Swing the candelabra |
| Shift or K | Scream |
| Esc | Pause |

The bar at the top always says what to do next. The minimap shows every floor: you (green), him (red), doors (brown), wardrobes (dark), vases (colored dots), clues (yellow), altar (white cross), holy vase (glowing star).

## Cutscenes

![The intro](docs/intro.png)
![The unmask](docs/unmask.png)

- **Intro (about 23 s):** car dies in the rain → knock knock knock on the door → it creaks open by itself → walk in, a candle blows out → lightning flashes show St Francis right behind you, and "ST FRANCIS' REVENGE" flashes on screen with each strike → close-up of him yelling, close-up of you screaming → the title smashes in. Any key skips.
- **Unmask (after Night 4):** you walk up to him, "Let's see who you REALLY are...", rip the mask off, "IT WAS MOAT!", and he says the line about getting away with it if it weren't for you and your meddling vases. Then THE END.

## Running it

- **Windows:** double-click `Play St Francis Revenge.bat`. The first run builds the jar (needs Java 17+; it also finds Android Studio's bundled Java).
- **Terminal:** `./gradlew lwjgl3:run`
- **Jar:** `./gradlew lwjgl3:dist`, then `java -jar lwjgl3/build/libs/StFrancisRevenge.jar`

Debug flags (work with the jar, the .bat, or `lwjgl3:run --args="..."`):

| Flag | What it does |
|---|---|
| `--solo` | Skip the title and start a game (Night 1 plays the intro first) |
| `--night <n>` | With `--solo`, start on night n |
| `--skip-intro` | With `--solo`, skip the intro |
| `--endless <round>` | Start endless at that round |
| `--scene intro` / `--scene unmask` | Play just that cutscene |
| `--autoplay` | A bot plays for you |
| `--seed <n>` | Fixed layout and holy vase |
| `--fast <n>` | Run the game n times faster |
| `--shot <file.png> <seconds>` | Save a screenshot after that many seconds, then quit |

## Faces

The hero's head is `assets/sprites/face.png` and Moat's is `assets/sprites/moat.png`, both cut from photos by `tools/make_face.py`:

```
python tools/make_face.py hero.jpg 148 170 72 116
python tools/make_face.py moat.jpg 228 205 104 162 1.0 assets/sprites/moat.png
```

The numbers are the centre x, centre y, half-width and half-height of the head oval in the photo's pixels, then optional brightness (default 1.45, for a dark photo) and output file.

## Project layout

```
core/      all game code
lwjgl3/    desktop launcher + fat jar build
assets/    sfx/ music/ fonts/ sprites/face.png sprites/moat.png
tools/     make_sfx.py (sound effects + music), make_voices.py (spoken lines), make_face.py (photo heads)
```

| File | What's in it |
|---|---|
| `House.java` | All the rules. Plain Java, no libGDX, 60 Hz fixed tick. Layout, player, St Francis's AI and attacks, clues, altar, candelabras, lasso, barrels, bells, catching. |
| `Night.java` | Each night's setup (size, floors, props, speed, which tricks are on) and the endless round scaling. |
| `Bot.java` | Plays the hero through the same Input struct a human uses. Used by `--autoplay`, the title-screen demo, and the sim. |
| `Sim.java` | Headless balance run. |
| `HolyGhosted.java` | Screens (title, night select, play, pause, settings, end), input, camera, the dark-basement light map, events to sound/particles/text, HUD. |
| `Scenes.java` | The intro and unmask cutscenes, scripted on a timer. |
| `Draw.java` | Every shape-drawn thing: the four themes, doors, wardrobes, booths, vases, altar, candelabras, barrels, bells, St Francis's poses, the body, the Holy Ghost, the outside of the house and the car. |
| `Sfx.java` | Loads the wavs, plays them with distance falloff and pan, loops, switches menu/chase music. |
| `Save.java` | Sound, music, fullscreen, nights unlocked, best times, endless best. |

## How events reach the screen

`House.step()` never plays sound or draws. When something happens it appends an `Event` (type, a number, floor, x). `HolyGhosted.handleEvents()` reads those after each tick and turns them into sounds, shards, petals, floating text ("BONK!", "CLANG!", "HYMNAL TO THE FACE", "BARRELED"), banners (clues, the altar, the bells), speech bubbles, screen shake and freeze frames.

## Sounds and voices

All sound effects and both music loops are synthesized by `tools/make_sfx.py` (numpy + scipy).

The spoken lines come from `tools/make_voices.py`. It runs each line through espeak-ng, then adds a quavery vibrato, a bit of shouty distortion and a stone-church echo for St Francis. You need espeak-ng installed to regenerate them (`apt install espeak-ng`, `brew install espeak-ng`, or the Windows installer). The WAVs are already in `assets/sfx`, so you only need it if you change a line.

St Francis yells a random line from this list while he chases you (one every 6–9 seconds, never the same one twice in a row). The speech bubble shows the matching text.

| File | Line |
|---|---|
| yell0 | Diddle diddle, I want to diddle you! |
| yell1 | Fee, fi, fo, fum, I smell a lapsed Catholic! |
| yell2 | Repent! Repent! ...For your posture! |
| yell3 | Come back! I have pamphlets! |
| yell4 | Say three Hail Marys and hold still! |
| yell5 | The collection plate is coming for you! |
| yell6 | Thou shalt not run in my hallway! |
| yell7 | Who ate the communion wafers?! |
| yell8 | Your soul is overdue! |
| yell9 | Sit down! This homily is ninety minutes! |
| yell10 | I can smell your sins from here! |
| yell11 | Bless you! Bless you! Bless youuuu! |
| yell12 | Peace be with you! Get back here! |
| yell13 | Kneel, sinner! Kneel! |

He also has lines for specific moments:

| File | When | Line |
|---|---|---|
| bark_bonk | Half the time a vase hits him | My halo! |
| bark_faceplant | He misses a dive | Oof. ...Amen. |
| bark_lasso | His rosary catches you | The rosary has you now! |
| bark_rage | You bless the holy vase | Put that vase down, my son! |
| bark_escape | Nights 1–3, he gets blasted through the ceiling | This isn't over! I'll be at the eight o'clock mass! |

Moat (`moat.wav`) and the hero (`hero_hello.wav`, `hero_unmask.wav`) are voiced in the cutscenes too.

To add a line: add it to `YELLS` in `tools/make_voices.py` and to `LINES` in `HolyGhosted.java` (same order), add `yellN` to the names list in `Sfx.java`, and rerun the script. To use your own recording instead, save a WAV over the file with the same name.

## Tuning constants

At the top of `House.java`: speeds, jump, how high clears him, his speed per bonk, dive, hymnal, lasso range/speed/cooldown, mash count, candelabra range/knockback/stun/charges, barrel speed, bell period, altar charge time, stun lengths, hiding limit, vase throw and respawn, lives. Per-night speed and props are in `Night.java`.

## Last balance run

`./gradlew core:sim -Pruns=200` (bots read danger perfectly when they do read it, so a human will lose more than this)

| Night | Good bot win | Sloppy bot win | Avg win time | Caught / game |
|---|---|---|---|---|
| 1 The House | 81% | 84% | 53 s | 1.1 |
| 2 The Church | 87% | 86% | 55 s | 0.9 |
| 3 The Basement | 82% | 83% | 48 s | 1.0 |
| 4 The Bell Tower | 74% | 73% | 40 s | 1.3 |

Endless, good bot: 3.4 rounds on average, best 19.

## Not in this version

- Online multiplayer
- Android build
- Stairs; doors are the only way between floors
