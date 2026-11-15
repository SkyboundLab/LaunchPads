# LaunchPads

Launch pads for Paper 1.20 and newer. Step on a pad and you fly along an arc to the pad it links to. You stay frozen for the whole trip and land on the destination pad.

## Install

Put `LaunchPads-1.0.0.jar` in `plugins/` and restart the server. Do not use `/reload` for a new jar. The plugin needs Paper 1.20 or newer and Java 17 or newer.

## Set up pads

Pads are saved block locations in `plugins/LaunchPads/pads.yml`. Any block can be a pad.

```
/lp wand                          give yourself the linking wand, a blaze rod
/lp create <id>                   make a pad on the block you stand on
/lp set <id>                      move a pad to where you stand
/lp remove <id>                   remove a pad and clear the links to it
/lp link <from> <to> [two-way]    link two pads, one-way by default
/lp unlink <from> [to]            remove one side of a link
/lp toggle <id>                   enable or disable a pad
/lp tp <id>                       teleport to a pad
/lp list                          list every pad and its links
/lp info <id>                     show one pad in detail
/lp reload                        reload config.yml and pads.yml
```

`/lp link a b` links a to b only. Add `two-way` to get the return link as well. `/lp unlink b` removes only the b to a side.

With the wand, left-click a pad to select it, then right-click another pad to link the selected one to it. Right-click with nothing selected to select that pad. Sneak and right-click a pad to remove it.

Example:

```
/lp create lobby
/lp create arena
/lp link lobby arena two-way
```

## During a flight

You cannot move, interact, break or place blocks, take damage, pick up or drop items, or run commands. After landing you must step off the pad before it can fire again, so a two-way pair never sends you straight back.

## Permissions

- `launchpad.admin` (op by default): use `/lp` and the wand.
- `launchpad.use` (everyone by default): ride the pads.

## Config

`plugins/LaunchPads/config.yml` holds `speed-blocks-per-second` (10.0), `min-duration-seconds` and `max-duration-seconds` (1.0 and 5.0), `arc-height-factor`, `arc-height-min` and `arc-height-max` (0.3, 2.0, 15.0), `cooldown-seconds` (1.0), `particles`, `sounds`, `wand-item`, `freeze.block-commands` and `debug`.

## Build

Run `mvn package`. It needs the Paper 1.20.4 API from `repo.papermc.io`.
