package dev.launchpads;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Pad triggering, the wand, and the transit freeze.
 *
 * Freeze: while a player is in transit, movement, teleports, interaction,
 * breaking/placing, damage, pickups, drops, inventory use, hotbar switching,
 * flight toggling, hunger loss and commands are all cancelled. Our own
 * per-tick teleports are exempt via TransitManager.isSelfTeleport.
 */
public class PadListener implements Listener {

    private final LaunchPads plugin;
    /** Wand selection per admin: the pad (or block) they left-clicked. */
    private final Map<UUID, Selection> selections = new HashMap<>();

    public PadListener(LaunchPads plugin) {
        this.plugin = plugin;
    }

    // ---- Pad triggering ----
    // NOTE: a PlayerMoveEvent handler does NOT receive PlayerTeleportEvent
    // (each event class has its own HandlerList), so teleports onto a pad
    // need their own handler — the bot tests proved teleports never reached
    // the move handler. Both funnel into tryTrigger.

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) {
            return;
        }
        // Only care when the player changes block.
        if (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) {
            return;
        }
        tryTrigger(player, to);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleportOntoPad(PlayerTeleportEvent event) {
        Location to = event.getTo();
        if (to == null) {
            return;
        }
        if (plugin.isDebug()) {
            Location from = event.getFrom();
            plugin.getLogger().info("MOVE-DEBUG teleport " + event.getPlayer().getName() + " "
                    + from.getBlockX() + "," + from.getBlockY() + "," + from.getBlockZ()
                    + " -> " + to.getBlockX() + "," + to.getBlockY() + "," + to.getBlockZ()
                    + " cause=" + event.getCause());
        }
        tryTrigger(event.getPlayer(), to);
    }

    private void tryTrigger(Player player, Location to) {
        if (plugin.getTransit().isTransiting(player)) {
            return; // our own teleports drive movement during transit
        }
        Pad pad = padUnder(player, to);
        if (pad == null) {
            // Stepped off every pad (including the one just landed on).
            plugin.getTransit().clearLandedPad(player);
            return;
        }
        // Must step off the pad just landed on before it can fire again —
        // this is what stops two-way pads (A <-> B) bouncing you straight back.
        String landed = plugin.getTransit().getLandedPad(player);
        if (pad.getId().equalsIgnoreCase(landed)) {
            return;
        }
        if (!plugin.getTransit().offCooldown(player)) {
            return;
        }
        if (!pad.isEnabled() || pad.getDestination() == null) {
            return;
        }
        if (player.getGameMode() == GameMode.SPECTATOR || player.isInsideVehicle()) {
            return;
        }
        if (!player.hasPermission("launchpad.use")) {
            return;
        }
        Pad dest = plugin.getPads().get(pad.getDestination());
        if (dest == null || !dest.isEnabled()) {
            return;
        }
        if (plugin.isDebug()) {
            plugin.getLogger().info("Pad trigger: " + player.getName() + " stepped on " + pad.getId() + " -> " + dest.getId());
        }
        plugin.getTransit().start(player, pad, dest);
    }

    /** Pad at the player's feet, or the block they are standing on. */
    private Pad padUnder(Player player, Location loc) {
        String world = loc.getWorld().getName();
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        Pad pad = plugin.getPads().at(world, x, y, z);
        if (pad == null) {
            pad = plugin.getPads().at(world, x, y - 1, z);
        }
        return pad;
    }

    // ---- Wand ----
    // Left-click a pad: select it. Right-click a pad: link the selected pad to it.
    // Right-click with no selection: select that pad. Sneak + right-click: remove the pad.

    @EventHandler(priority = EventPriority.HIGH)
    public void onWandUse(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!plugin.isWand(event.getItem())) {
            return;
        }
        if (!player.hasPermission("launchpad.admin")) {
            return;
        }
        event.setCancelled(true);
        Block block = event.getClickedBlock();

        if (event.getAction() == Action.LEFT_CLICK_AIR) {
            selections.remove(player.getUniqueId());
            player.sendMessage("§eLaunchPad selection cleared.");
            return;
        }
        if (block == null) {
            return;
        }
        String world = block.getWorld().getName();
        int x = block.getX();
        int y = block.getY();
        int z = block.getZ();
        Pad clicked = plugin.getPads().at(world, x, y, z);

        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            if (clicked == null) {
                player.sendMessage("§cNo LaunchPad at " + world + " " + x + ", " + y + ", " + z
                        + ". Create one with §f/lp create <id>§c while standing on the block.");
                return;
            }
            selections.put(player.getUniqueId(), new Selection(clicked.getId()));
            player.sendMessage("§aSelected pad §f" + clicked.getId() + "§a. Right-click another pad to link it.");
            return;
        }

        if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (player.isSneaking()) {
                if (clicked == null) {
                    player.sendMessage("§cNo LaunchPad here to remove.");
                    return;
                }
                plugin.getPads().remove(clicked.getId());
                player.sendMessage("§eRemoved pad §f" + clicked.getId() + "§e (links to it were cleared).");
                return;
            }
            if (clicked == null) {
                player.sendMessage("§cNo LaunchPad at this block. Left-click a pad first to select it.");
                return;
            }
            Selection sel = selections.get(player.getUniqueId());
            if (sel == null) {
                selections.put(player.getUniqueId(), new Selection(clicked.getId()));
                player.sendMessage("§aSelected pad §f" + clicked.getId() + "§a. Right-click another pad to link it.");
                return;
            }
            Pad source = plugin.getPads().get(sel.padId);
            if (source == null) {
                selections.remove(player.getUniqueId());
                player.sendMessage("§cThe selected pad no longer exists. Select another pad.");
                return;
            }
            if (source.getId().equalsIgnoreCase(clicked.getId())) {
                player.sendMessage("§cA pad cannot link to itself.");
                return;
            }
            plugin.getPads().link(source.getId(), clicked.getId());
            selections.remove(player.getUniqueId());
            player.sendMessage("§aLinked §f" + source.getId() + " §a→ §f" + clicked.getId()
                    + "§a (one-way). Use §f/lp link " + source.getId() + " " + clicked.getId()
                    + " two-way§a for a return trip, or §f/lp unlink " + source.getId() + "§a to kill this side.");
        }
    }

    // ---- Freeze during transit ----

    private boolean frozen(Player player) {
        return plugin.getTransit().isTransiting(player) && !plugin.getTransit().isSelfTeleport(player);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMoveFrozen(PlayerMoveEvent event) {
        // Teleports are handled by onTeleportFrozen: Paper's move-cancellation
        // snaps the player back with an UNKNOWN-cause teleport, and cancelling
        // that snap-back would let the player's own movement stick.
        if (event instanceof PlayerTeleportEvent) {
            return;
        }
        if (frozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleportFrozen(PlayerTeleportEvent event) {
        PlayerTeleportEvent.TeleportCause cause = event.getCause();
        // Never block our own transit teleports, and never block Paper's
        // UNKNOWN-cause snap-back that enforces a cancelled move — blocking
        // either breaks the freeze (the player drifts off the arc).
        if (cause == PlayerTeleportEvent.TeleportCause.PLUGIN
                || cause == PlayerTeleportEvent.TeleportCause.UNKNOWN) {
            return;
        }
        if (frozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractFrozen(PlayerInteractEvent event) {
        // The wand itself is handled above; everything else is frozen.
        if (frozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractEntityFrozen(PlayerInteractEntityEvent event) {
        if (frozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreakFrozen(BlockBreakEvent event) {
        if (frozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlaceFrozen(BlockPlaceEvent event) {
        if (frozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamageFrozen(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player && frozen((Player) event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDropFrozen(PlayerDropItemEvent event) {
        if (frozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickupFrozen(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player && frozen((Player) event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryFrozen(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player && frozen((Player) event.getWhoClicked())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHeldFrozen(PlayerItemHeldEvent event) {
        if (frozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFlightFrozen(PlayerToggleFlightEvent event) {
        if (frozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFoodFrozen(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player && frozen((Player) event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommandFrozen(PlayerCommandPreprocessEvent event) {
        if (plugin.getConfig().getBoolean("freeze.block-commands", true) && frozen(event.getPlayer())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§cYou can't do that while travelling between LaunchPads.");
        }
    }

    // ---- Cleanup on leave / death ----

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getTransit().cancel(event.getPlayer());
        selections.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onKick(PlayerKickEvent event) {
        plugin.getTransit().cancel(event.getPlayer());
        selections.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.getTransit().cancel(event.getEntity());
    }

    private static class Selection {
        final String padId;

        Selection(String padId) {
            this.padId = padId;
        }
    }
}
