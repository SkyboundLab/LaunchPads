# LaunchPads

Linked launch pads for Paper 1.20+. Step on a pad to launch through the air along an arc to its linked destination.

## Commands

All commands require admin access. Use `/lp`.

| Command | Description |
|---|---|
| `wand` | Give yourself the linking wand (blaze rod). |
| `create <id>` | Create a pad where you're standing. |
| `set <id>` | Move a pad to your current position. |
| `remove <id>` | Remove a pad and its links. |
| `link <from> <to> [two-way]` | Link two pads. One-way by default. |
| `unlink <from> [to]` | Remove a link. |
| `toggle <id>` | Enable or disable a pad. |
| `tp <id>` | Teleport to a pad. |
| `list` | List all pads and their links. |
| `info <id>` | Show pad details. |
| `reload` | Reload `config.yml` and `pads.yml`. |

## Linking pads

Use `/lp link a b` to link pad A to pad B. Add `two-way` to create a return link.

You can also use the linking wand:
- Left-click a pad to select it.
- Right-click another pad to link them.
- Sneak + right-click to remove a link.

## Travel

During flight, players are frozen and cannot move, interact, take damage, or use commands.

After landing, players must step off the pad before it can launch them again, preventing unwanted bouncing between two-way links.

## Permissions & Configuration

- `launchpad.use` – Allows players to use launch pads. Everyone has this permission by default.
- Settings are stored in `plugins/LaunchPads/config.yml`.
