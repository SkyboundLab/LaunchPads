package dev.launchpads;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

/**
 * /launchpad (alias /lp) — admin setup. All subcommands need launchpad.admin.
 *
 *   /lp wand                          give yourself the linking wand
 *   /lp create <id>                   create a pad on the block you stand on
 *   /lp set <id>                      move a pad to the block you stand on
 *   /lp remove <id>                   remove a pad (links to it are cleared)
 *   /lp link <from> <to> [two-way]    link from -> to (add "two-way" for a return link)
 *   /lp unlink <from> [to]            kill from's link (or just the from -> to side)
 *   /lp toggle <id>                   enable/disable a pad
 *   /lp tp <id>                       teleport to a pad
 *   /lp list                          list all pads and their links
 *   /lp info <id>                     details for one pad
 *   /lp reload                        reload config.yml and pads.yml
 */
public class LaunchPadCommand implements CommandExecutor, TabCompleter {

    private final LaunchPads plugin;

    public LaunchPadCommand(LaunchPads plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "wand":
                return wand(sender);
            case "create":
                return create(sender, args);
            case "set":
                return set(sender, args);
            case "remove":
                return remove(sender, args);
            case "link":
                return link(sender, args);
            case "unlink":
                return unlink(sender, args);
            case "toggle":
                return toggle(sender, args);
            case "tp":
                return tp(sender, args);
            case "list":
                return list(sender);
            case "info":
                return info(sender, args);
            case "reload":
                return reload(sender);
            default:
                sender.sendMessage("§cUnknown subcommand. §f/" + label + " help");
                return true;
        }
    }

    private boolean needPlayer(CommandSender sender) {
        if (sender instanceof Player) {
            return true;
        }
        sender.sendMessage("§cOnly players can use this subcommand.");
        return false;
    }

    private boolean wand(CommandSender sender) {
        if (!needPlayer(sender)) {
            return true;
        }
        Player player = (Player) sender;
        player.getInventory().addItem(plugin.makeWand());
        player.sendMessage("§aLaunchPad wand given. §fLeft-click a pad to select it, right-click another pad to link to it. Sneak + right-click a pad to remove it.");
        return true;
    }

    private boolean create(CommandSender sender, String[] args) {
        if (!needPlayer(sender) || args.length < 2) {
            sender.sendMessage("§cUsage: /launchpad create <id>  (stand on the block for the pad)");
            return true;
        }
        Player player = (Player) sender;
        String id = args[1];
        if (!id.matches("[A-Za-z0-9_-]+")) {
            sender.sendMessage("§cPad ids may only contain letters, numbers, - and _.");
            return true;
        }
        if (plugin.getPads().exists(id)) {
            sender.sendMessage("§cA pad called '" + id + "' already exists. Use /lp set " + id + " to move it.");
            return true;
        }
        Location loc = player.getLocation();
        Pad pad = plugin.getPads().create(id, loc.getWorld().getName(),
                loc.getBlockX(), loc.getBlockY() - 1, loc.getBlockZ());
        sender.sendMessage("§aCreated pad §f" + pad.getId() + "§a at §f" + pad.describe()
                + "§a. Link it with §f/lp link " + id + " <destination>§a.");
        return true;
    }

    private boolean set(CommandSender sender, String[] args) {
        if (!needPlayer(sender) || args.length < 2) {
            sender.sendMessage("§cUsage: /launchpad set <id>");
            return true;
        }
        Player player = (Player) sender;
        Pad pad = plugin.getPads().get(args[1]);
        if (pad == null) {
            sender.sendMessage("§cNo pad called '" + args[1] + "'.");
            return true;
        }
        Location loc = player.getLocation();
        pad.moveTo(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY() - 1, loc.getBlockZ());
        plugin.getPads().save();
        sender.sendMessage("§aMoved pad §f" + pad.getId() + "§a to §f" + pad.describe() + "§a.");
        return true;
    }

    private boolean remove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /launchpad remove <id>");
            return true;
        }
        if (plugin.getPads().remove(args[1])) {
            sender.sendMessage("§eRemoved pad §f" + args[1] + "§e (links to it were cleared).");
        } else {
            sender.sendMessage("§cNo pad called '" + args[1] + "'.");
        }
        return true;
    }

    private boolean link(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /launchpad link <from> <to> [two-way]");
            return true;
        }
        Pad from = plugin.getPads().get(args[1]);
        Pad to = plugin.getPads().get(args[2]);
        if (from == null) {
            sender.sendMessage("§cNo pad called '" + args[1] + "'.");
            return true;
        }
        if (to == null) {
            sender.sendMessage("§cNo pad called '" + args[2] + "'.");
            return true;
        }
        if (from.getId().equalsIgnoreCase(to.getId())) {
            sender.sendMessage("§cA pad cannot link to itself.");
            return true;
        }
        boolean twoWay = args.length >= 4
                && (args[3].equalsIgnoreCase("two-way") || args[3].equalsIgnoreCase("both")
                || args[3].equalsIgnoreCase("2way"));
        plugin.getPads().link(from.getId(), to.getId());
        if (twoWay) {
            plugin.getPads().link(to.getId(), from.getId());
            sender.sendMessage("§aLinked §f" + from.getId() + " §a<-> §f" + to.getId() + "§a (two-way).");
        } else {
            sender.sendMessage("§aLinked §f" + from.getId() + " §a→ §f" + to.getId()
                    + "§a (one-way, no return). Add §ftwo-way§a to link the return too.");
        }
        return true;
    }

    private boolean unlink(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /launchpad unlink <from> [to]");
            return true;
        }
        Pad from = plugin.getPads().get(args[1]);
        if (from == null) {
            sender.sendMessage("§cNo pad called '" + args[1] + "'.");
            return true;
        }
        if (args.length >= 3) {
            // Kill just the from -> to side.
            Pad to = plugin.getPads().get(args[2]);
            if (to == null) {
                sender.sendMessage("§cNo pad called '" + args[2] + "'.");
                return true;
            }
            if (!to.getId().equalsIgnoreCase(from.getDestination())) {
                sender.sendMessage("§c" + from.getId() + " does not link to " + to.getId() + ".");
                return true;
            }
            plugin.getPads().unlink(from.getId());
            sender.sendMessage("§eKilled the link §f" + from.getId() + " §e→ §f" + to.getId() + "§e."
                    + (to.getDestination() != null && to.getDestination().equalsIgnoreCase(from.getId())
                    ? " The return link " + to.getId() + " → " + from.getId() + " still exists."
                    : ""));
            return true;
        }
        if (from.getDestination() == null) {
            sender.sendMessage("§c" + from.getId() + " has no link to kill.");
            return true;
        }
        String dest = from.getDestination();
        plugin.getPads().unlink(from.getId());
        sender.sendMessage("§eUnlinked §f" + from.getId() + "§e (was → §f" + dest + "§e).");
        return true;
    }

    private boolean toggle(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /launchpad toggle <id>");
            return true;
        }
        Pad pad = plugin.getPads().get(args[1]);
        if (pad == null) {
            sender.sendMessage("§cNo pad called '" + args[1] + "'.");
            return true;
        }
        pad.setEnabled(!pad.isEnabled());
        plugin.getPads().save();
        sender.sendMessage("§aPad §f" + pad.getId() + "§a is now " + (pad.isEnabled() ? "§aenabled" : "§cdisabled") + "§a.");
        return true;
    }

    private boolean tp(CommandSender sender, String[] args) {
        if (!needPlayer(sender) || args.length < 2) {
            sender.sendMessage("§cUsage: /launchpad tp <id>");
            return true;
        }
        Player player = (Player) sender;
        Pad pad = plugin.getPads().get(args[1]);
        if (pad == null) {
            sender.sendMessage("§cNo pad called '" + args[1] + "'.");
            return true;
        }
        Location loc = pad.getStandLocation();
        if (loc == null) {
            sender.sendMessage("§cThat pad's world is not loaded.");
            return true;
        }
        player.teleport(loc);
        sender.sendMessage("§aTeleported to pad §f" + pad.getId() + "§a.");
        return true;
    }

    private boolean list(CommandSender sender) {
        if (plugin.getPads().all().isEmpty()) {
            sender.sendMessage("§eNo LaunchPads yet. Create one with §f/lp create <id>§e.");
            return true;
        }
        sender.sendMessage("§6— LaunchPads (" + plugin.getPads().all().size() + ") —");
        for (Pad pad : plugin.getPads().all()) {
            String dest = pad.getDestination();
            String link;
            if (dest == null) {
                link = "§7no link";
            } else {
                Pad destPad = plugin.getPads().get(dest);
                boolean twoWay = destPad != null && plugin.getPads().isTwoWay(pad, destPad);
                link = twoWay ? "§a<-> §f" + dest : "§a→ §f" + dest;
            }
            sender.sendMessage("§f" + pad.getId() + " §7" + pad.getWorldName() + " "
                    + pad.getX() + ", " + pad.getY() + ", " + pad.getZ()
                    + (pad.isEnabled() ? "" : " §c[disabled]") + " §7" + link);
        }
        return true;
    }

    private boolean info(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /launchpad info <id>");
            return true;
        }
        Pad pad = plugin.getPads().get(args[1]);
        if (pad == null) {
            sender.sendMessage("§cNo pad called '" + args[1] + "'.");
            return true;
        }
        sender.sendMessage("§6— Pad " + pad.getId() + " —");
        sender.sendMessage("§7Location: §f" + pad.describe());
        sender.sendMessage("§7Enabled: §f" + (pad.isEnabled() ? "yes" : "no"));
        String dest = pad.getDestination();
        if (dest == null) {
            sender.sendMessage("§7Links to: §f— (no link, stepping on it does nothing)");
        } else {
            Pad destPad = plugin.getPads().get(dest);
            boolean twoWay = destPad != null && plugin.getPads().isTwoWay(pad, destPad);
            sender.sendMessage("§7Links to: §f" + dest + (twoWay ? " §a(two-way)" : " §7(one-way)"));
        }
        List<String> inbound = new ArrayList<>();
        for (Pad other : plugin.getPads().all()) {
            if (pad.getId().equalsIgnoreCase(other.getDestination())) {
                inbound.add(other.getId());
            }
        }
        sender.sendMessage("§7Linked from: §f" + (inbound.isEmpty() ? "—" : String.join(", ", inbound)));
        return true;
    }

    private boolean reload(CommandSender sender) {
        plugin.reloadConfig();
        plugin.getTransit().reloadSettings();
        plugin.getPads().load();
        sender.sendMessage("§aLaunchPads reloaded (config + pads).");
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6— LaunchPads —");
        sender.sendMessage("§f/lp wand §7— get the linking wand");
        sender.sendMessage("§f/lp create <id> §7— create a pad on the block you stand on");
        sender.sendMessage("§f/lp set <id> §7— move a pad to where you stand");
        sender.sendMessage("§f/lp remove <id> §7— remove a pad");
        sender.sendMessage("§f/lp link <from> <to> [two-way] §7— link pads (default one-way)");
        sender.sendMessage("§f/lp unlink <from> [to] §7— kill a link (one side, or the whole link)");
        sender.sendMessage("§f/lp toggle <id> §7— enable/disable a pad");
        sender.sendMessage("§f/lp tp <id> §7— teleport to a pad");
        sender.sendMessage("§f/lp list §7— list all pads");
        sender.sendMessage("§f/lp info <id> §7— details for one pad");
        sender.sendMessage("§f/lp reload §7— reload config + pads");
        sender.sendMessage("§7Wand: left-click a pad to select it, right-click another pad to link to it, sneak + right-click to remove a pad.");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(Arrays.asList("wand", "create", "set", "remove", "link", "unlink",
                    "toggle", "tp", "list", "info", "reload", "help"), args[0]);
        }
        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("set") || sub.equals("remove") || sub.equals("unlink")
                    || sub.equals("toggle") || sub.equals("tp") || sub.equals("info")
                    || sub.equals("link")) {
                return filter(plugin.getPads().ids(), args[1]);
            }
        }
        if (args.length == 3) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("link") || sub.equals("unlink")) {
                return filter(plugin.getPads().ids(), args[2]);
            }
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("link")) {
            return filter(Collections.singletonList("two-way"), args[3]);
        }
        return Collections.emptyList();
    }

    private List<String> filter(List<String> options, String prefix) {
        List<String> out = new ArrayList<>();
        String lower = prefix.toLowerCase(Locale.ROOT);
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) {
                out.add(option);
            }
        }
        return out;
    }
}
