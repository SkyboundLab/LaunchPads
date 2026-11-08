# LaunchPads 1.0.0

Linked launch pads for Paper **1.20 and up** (built against the Paper 1.20.4 API,
Java 17 bytecode, so it runs on 1.20 through 26.3).

Step on a pad and you travel to the pad it links to along a smooth arc —
not a teleport, not a velocity fling. You are frozen for the whole flight:
no movement, no interaction, no breaking/placing, no damage/knockback,
no item drops/pickups, no commands. You land exactly on the destination pad.

## Install

Drop `LaunchPads-1.0.0.jar` in `plugins/` and restart (a new jar needs a
restart, not `/reload`). Requires Paper 1.20+, Java 17+.

## Setup (admin, `launchpad.admin`)

Pads are saved locations — any block can be a pad, nothing about the block
itself changes. Pads persist in `plugins/LaunchPads/pads.yml`.

**Commands** (`/launchpad`, alias `/lp`):

```
/lp wand                          get the linking wand (blaze rod)
/lp create <id>                   create a pad on the block you stand on
/lp set <id>                      move a pad to where you stand
/lp remove <id>                   remove a pad (links to it are cleared)
/lp link <from> <to> [two-way]    link pads (default one-way)
/lp unlink <from> [to]            kill a link — one side, or the whole link
/lp toggle <id>                   enable/disable a pad
/lp tp <id>                       teleport to a pad
/lp list                          list all pads and their links
/lp info <id>                     details for one pad
/lp reload                        reload config.yml and pads.yml
```

**One-way vs two-way:** `/lp link a b` links a → b only (no return).
`/lp link a b two-way` links both directions. `/lp unlink b` kills just the
b → a side — that is how you "kill the side" to make a two-way pair one-way.
`/lp unlink a b` kills only the a → b side.

**Wand:** left-click a pad to select it, right-click another pad to link the
selected pad to it (one-way). Right-click with no selection selects that pad.
Sneak + right-click a pad removes it.

**Example:**

```
/lp create lobby
/lp create arena
/lp link lobby arena two-way
```

Walk onto `lobby` and you arc over to `arena`; walk onto `arena` and you
come back. `/lp unlink arena` leaves `lobby` → `arena` one-way.

## How the transit works

- Path: an eased arc (smootherstep) from pad to pad, peak height scales with
  distance. Duration scales with distance (speed in `config.yml`), clamped
  to 1–5 seconds. Cross-world links work: the flight rises in the source
  world, switches worlds at the top of the arc, and descends in the
  destination world.
- Freeze: movement, teleports, interaction, breaking/placing, damage,
  pickups, drops, inventory, hotbar, flight and commands are cancelled
  while flying (plus temporary invulnerability as a backstop).
- No bounce-back: after landing you must step off the destination pad
  before it can fire again, plus a short cooldown — so a two-way pair
  never ping-pongs you.

## Config (`plugins/LaunchPads/config.yml`)

| Key | Default | What it does |
|---|---|---|
| `speed-blocks-per-second` | 10.0 | Flight speed; duration = distance / speed |
| `min-duration-seconds` / `max-duration-seconds` | 1.0 / 5.0 | Clamps on flight time |
| `arc-height-factor` / `arc-height-min` / `arc-height-max` | 0.3 / 2.0 / 15.0 | Arc height = distance × factor, clamped |
| `cooldown-seconds` | 1.0 | Seconds after landing before a pad can fire again |
| `particles.enabled` / `particles.type` / `particles.count` | true / CLOUD / 4 | Trail particles during flight |
| `sounds.enabled` / `sounds.launch` / `sounds.land` | true / firework sounds | Launch/landing sounds |
| `wand-item` | BLAZE_ROD | The wand item |
| `freeze.block-commands` | true | Block commands while flying |
| `debug` | false | Logs every pad trigger and transit start/finish |

## Permissions

- `launchpad.admin` (default: op) — all `/lp` commands and the wand.
- `launchpad.use` (default: true) — stepping on a pad launches you.

## Building from source

`mvn package` (needs the Paper 1.20.4 API from repo.papermc.io). In this
sandbox Maven's downloads get reset by the egress relay, so `build.sh`
compiles with `javac` against API jars fetched with `curl` into
`~/workspace/.deps/paper-1.20.4/` instead — same result, same jar.

## Verified

- Compiles clean against the Paper 1.20.4 API, Java 17 bytecode.
- Loads with zero errors on Paper **26.3-244** (`/lp list`, `/lp help`
  confirmed working there).
- Live-tested on Paper **1.21.8** with a real bot player: **12/12 checks
  passed** — two-way link, smooth arc (peak 4.4 blocks above the straight
  line on a 15-block hop), gradual path (no single jump), no bounce-back,
  freeze holds while holding forward+jump (zero sideways drift, commands
  blocked mid-flight), killing one side leaves the other working, wand given.
- Two real bugs caught by that test and fixed: (1) a `PlayerMoveEvent`
  handler never receives teleports (separate `PlayerTeleportEvent`
  handler added); (2) landing re-triggered the destination pad and
  ping-ponged two-way pairs (landing guard is now set before the final
  teleport).

Not yet verified with a real player on 26.3 (no 26.3-capable bot here;
mineflayer tops out at 26.1). Worth one live check on your server: create
two pads, link them two-way, and walk on.
