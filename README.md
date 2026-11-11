# LaunchPads

Linked launch pads for Paper 1.20+. Step on a pad and you fly along an arc to the pad it links to, frozen for the whole trip, and land exactly on the destination pad.

## Install

Drop `LaunchPads-1.0.0.jar` in `plugins/` and restart (a new jar needs a restart, not `/reload`). Requires Paper 1.20+, Java 17+.

## Setup

Pads are saved block locations in `plugins/LaunchPads/pads.yml`. Any block can be a pad.

```
/lp wand                          get the linking wand (blaze rod)
/lp create <id>                   pad on the block you stand on
/lp set <id>                      move a pad to where you stand
/lp remove <id>                   remove a pad (links to it are cleared)
/lp link <from> <to> [two-way]    link pads (one-way by default)
/lp unlink <from> [to]            kill one side of a link
/lp toggle <id>                   enable/disable a pad
/lp tp <id>                       teleport to a pad
/lp list                          list all pads and their links
/lp info <id>                     details for one pad
/lp reload                        reload config.yml and pads.yml
```

`/lp link a b` links a to b only. Add `two-way` for the return link; `/lp unlink b` kills just the b to a side.

Wand: left-click a pad to select it, right-click another pad to link the selected pad to it (one-way). Right-click with no selection selects that pad. Sneak + right-click a pad removes it.

Example:

```
/lp create lobby
/lp create arena
/lp link lobby arena two-way
```

While flying you cannot move, interact, break or place blocks, take damage, pick up or drop items, or run commands. After landing you must step off the pad before it can fire again, so a two-way pair never bounces you straight back.

Permissions: `launchpad.admin` (default: op) for `/lp` and the wand, `launchpad.use` (default: true) for riding pads.

## Config

`plugins/LaunchPads/config.yml`: `speed-blocks-per-second` (10.0), `min-duration-seconds` / `max-duration-seconds` (1.0 / 5.0), `arc-height-factor` / `arc-height-min` / `arc-height-max` (0.3 / 2.0 / 15.0), `cooldown-seconds` (1.0), `particles`, `sounds`, `wand-item`, `freeze.block-commands`, `debug`.

## Build

`mvn package` (needs the Paper 1.20.4 API from repo.papermc.io).
