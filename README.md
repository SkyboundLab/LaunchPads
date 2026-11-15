# LaunchPads

Linked launch pads for Paper 1.20 and newer. Step on a pad and you fly along an arc to the pad it links to, frozen for the trip, and land on the destination pad.

## Commands

`/lp`, admin only:

| Command | What it does |
|---|---|
| `wand` | Give yourself the linking wand, a blaze rod |
| `create <id>` | Make a pad on the block you stand on |
| `set <id>` | Move a pad to where you stand |
| `remove <id>` | Remove a pad and its links |
| `link <from> <to> [two-way]` | Link two pads, one-way by default |
| `unlink <from> [to]` | Remove one side of a link |
| `toggle <id>` | Enable or disable a pad |
| `tp <id>` | Teleport to a pad |
| `list` | Every pad and its links |
| `info <id>` | One pad in detail |
| `reload` | Reload `config.yml` and `pads.yml` |

`/lp link a b` links a to b only. Add `two-way` for the return link. With the wand, left-click to select a pad, right-click another pad to link to it, sneak right-click to remove it.

You cannot move, interact, take damage or run commands during a flight. After landing you must step off before the pad fires again, so a two-way pair never bounces you back.

Riding a pad needs only `launchpad.use`, which everyone has. Pads are saved in `plugins/LaunchPads/pads.yml`. Speed, arc height, cooldown, particles, sounds and the wand item are in `plugins/LaunchPads/config.yml`.
