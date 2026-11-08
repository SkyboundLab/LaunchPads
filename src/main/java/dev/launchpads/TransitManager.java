package dev.launchpads;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

/**
 * Runs the smooth transit: the player is teleported along an eased arc from
 * the source pad to the destination pad, one small step per tick, and is
 * frozen (see PadListener) for the whole flight.
 */
public class TransitManager {

    private final LaunchPads plugin;
    private final Map<UUID, Transit> active = new HashMap<>();
    /** Players currently being teleported by us — their move/teleport events must not be cancelled. */
    private final Set<UUID> selfTeleport = new HashSet<>();
    /** Pad a player just landed on: they must step off it before it can trigger again. */
    private final Map<UUID, String> landedPad = new HashMap<>();
    /** Earliest time (millis) a player may trigger a pad again. */
    private final Map<UUID, Long> cooldownUntil = new HashMap<>();

    private Particle particle = Particle.CLOUD;
    private int particleCount = 4;
    private boolean particlesEnabled = true;
    private boolean soundsEnabled = true;
    private Sound launchSound;
    private Sound landSound;

    public TransitManager(LaunchPads plugin) {
        this.plugin = plugin;
        reloadSettings();
        new BukkitRunnable() {
            @Override
            public void run() {
                tickAll();
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    public void reloadSettings() {
        particlesEnabled = plugin.getConfig().getBoolean("particles.enabled", true);
        particleCount = plugin.getConfig().getInt("particles.count", 4);
        try {
            particle = Particle.valueOf(plugin.getConfig().getString("particles.type", "CLOUD"));
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Unknown particle in config: " + plugin.getConfig().getString("particles.type") + " — using CLOUD.");
            particle = Particle.CLOUD;
        }
        soundsEnabled = plugin.getConfig().getBoolean("sounds.enabled", true);
        launchSound = parseSound(plugin.getConfig().getString("sounds.launch"));
        landSound = parseSound(plugin.getConfig().getString("sounds.land"));
    }

    private Sound parseSound(String name) {
        if (name == null) {
            return null;
        }
        try {
            return Sound.valueOf(name);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Unknown sound in config: " + name + " — no sound will play for it.");
            return null;
        }
    }

    public boolean isTransiting(Player player) {
        return active.containsKey(player.getUniqueId());
    }

    public boolean isSelfTeleport(Player player) {
        return selfTeleport.contains(player.getUniqueId());
    }

    /** True if the player may trigger pads right now (not on cooldown). */
    public boolean offCooldown(Player player) {
        Long until = cooldownUntil.get(player.getUniqueId());
        return until == null || System.currentTimeMillis() >= until;
    }

    /** Pad the player just landed on and has not stepped off yet, or null. */
    public String getLandedPad(Player player) {
        return landedPad.get(player.getUniqueId());
    }

    public void clearLandedPad(Player player) {
        landedPad.remove(player.getUniqueId());
    }

    /** Starts a transit. Returns false if it cannot start (already flying, missing world, ...). */
    public boolean start(Player player, Pad from, Pad to) {
        if (isTransiting(player) || from == null || to == null) {
            return false;
        }
        Location start = from.getStandLocation();
        Location end = to.getStandLocation();
        if (start == null || end == null) {
            return false; // destination world not loaded
        }
        World fromWorld = start.getWorld();
        World toWorld = end.getWorld();

        double dx = end.getX() - start.getX();
        double dy = end.getY() - start.getY();
        double dz = end.getZ() - start.getZ();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        double speed = plugin.getConfig().getDouble("speed-blocks-per-second", 10.0);
        if (speed <= 0) {
            speed = 10.0;
        }
        double seconds = distance / speed;
        seconds = Math.max(plugin.getConfig().getDouble("min-duration-seconds", 1.0), seconds);
        seconds = Math.min(plugin.getConfig().getDouble("max-duration-seconds", 5.0), seconds);
        int totalTicks = Math.max(10, (int) Math.round(seconds * 20.0));

        double arcHeight = distance * plugin.getConfig().getDouble("arc-height-factor", 0.3);
        arcHeight = Math.max(plugin.getConfig().getDouble("arc-height-min", 2.0), arcHeight);
        arcHeight = Math.min(plugin.getConfig().getDouble("arc-height-max", 15.0), arcHeight);

        // Face the destination for the whole flight.
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = horiz < 0.001 ? player.getLocation().getYaw()
                : (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = horiz < 0.001 ? 0f
                : (float) -Math.toDegrees(Math.atan2(dy, horiz));

        Transit transit = new Transit(player, from, to, start, end, fromWorld, toWorld,
                totalTicks, arcHeight, yaw, pitch);
        active.put(player.getUniqueId(), transit);
        if (plugin.isDebug()) {
            plugin.getLogger().info("Transit start: " + player.getName() + " " + from.getId()
                    + " -> " + to.getId() + " (" + totalTicks + " ticks, arc " + String.format("%.1f", arcHeight) + ")");
        }

        transit.wasInvulnerable = player.isInvulnerable();
        player.setInvulnerable(true);
        player.setFallDistance(0f);
        player.setVelocity(new Vector(0, 0, 0));
        if (soundsEnabled && launchSound != null) {
            player.playSound(start, launchSound, 1f, 1f);
        }
        return true;
    }

    private void tickAll() {
        if (active.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Transit>> it = active.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Transit> entry = it.next();
            Transit transit = entry.getValue();
            Player player = transit.player;
            if (player == null || !player.isOnline()) {
                it.remove();
                continue;
            }
            transit.tick++;
            double t = Math.min(1.0, (double) transit.tick / transit.totalTicks);
            double eased = smootherstep(t);

            double x = lerp(transit.start.getX(), transit.end.getX(), eased);
            double z = lerp(transit.start.getZ(), transit.end.getZ(), eased);
            double y = lerp(transit.start.getY(), transit.end.getY(), eased)
                    + Math.sin(Math.PI * eased) * transit.arcHeight;
            World world = (transit.crossWorld && t >= 0.5) ? transit.toWorld : transit.fromWorld;

            Location loc = new Location(world, x, y, z, transit.yaw, transit.pitch);
            player.setFallDistance(0f);
            selfTeleport.add(player.getUniqueId());
            try {
                player.teleport(loc, PlayerTeleportEvent.TeleportCause.PLUGIN);
            } finally {
                selfTeleport.remove(player.getUniqueId());
            }
            if (particlesEnabled) {
                world.spawnParticle(particle, loc, particleCount, 0.15, 0.15, 0.15, 0.01);
            }

            if (t >= 1.0) {
                it.remove();
                if (plugin.isDebug()) {
                    plugin.getLogger().info("Transit finish: " + player.getName() + " arrived at " + transit.to.getId());
                }
                finish(player, transit);
            }
        }
    }

    private void finish(Player player, Transit transit) {
        // Set the landing guard BEFORE the final teleport below: that
        // teleport fires a PlayerTeleportEvent, and without the guard it
        // would re-trigger the destination pad and bounce the player
        // straight back (two-way ping-pong — the bot test caught this).
        landedPad.put(player.getUniqueId(), transit.to.getId());
        long cooldownMs = (long) (plugin.getConfig().getDouble("cooldown-seconds", 1.0) * 1000.0);
        cooldownUntil.put(player.getUniqueId(), System.currentTimeMillis() + cooldownMs);
        player.setInvulnerable(transit.wasInvulnerable);
        Location end = transit.to.getStandLocation();
        if (end != null) {
            end.setYaw(transit.yaw);
            end.setPitch(0f);
            player.setFallDistance(0f);
            player.setVelocity(new Vector(0, 0, 0));
            selfTeleport.add(player.getUniqueId());
            try {
                player.teleport(end, PlayerTeleportEvent.TeleportCause.PLUGIN);
            } finally {
                selfTeleport.remove(player.getUniqueId());
            }
            if (soundsEnabled && landSound != null) {
                player.playSound(end, landSound, 1f, 1f);
            }
        }
    }

    /** Cancels a transit in progress (quit, death, plugin disable). Teleports to the destination if known. */
    public void cancel(Player player) {
        Transit transit = active.remove(player.getUniqueId());
        if (transit == null) {
            return;
        }
        player.setInvulnerable(transit.wasInvulnerable);
        player.setVelocity(new Vector(0, 0, 0));
        player.setFallDistance(0f);
    }

    public void cancelAll() {
        for (Transit transit : new HashSet<>(active.values())) {
            Player player = transit.player;
            if (player != null && player.isOnline()) {
                Location end = transit.to.getStandLocation();
                if (end != null) {
                    player.teleport(end, PlayerTeleportEvent.TeleportCause.PLUGIN);
                }
                cancel(player);
            }
        }
        active.clear();
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Smoothstep easing: slow start, fast middle, slow stop — no jerky launch or landing. */
    private static double smootherstep(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static class Transit {
        final Player player;
        final Pad from;
        final Pad to;
        final Location start;
        final Location end;
        final World fromWorld;
        final World toWorld;
        final boolean crossWorld;
        final int totalTicks;
        final double arcHeight;
        final float yaw;
        final float pitch;
        int tick = 0;
        boolean wasInvulnerable = false;

        Transit(Player player, Pad from, Pad to, Location start, Location end,
                World fromWorld, World toWorld, int totalTicks, double arcHeight, float yaw, float pitch) {
            this.player = player;
            this.from = from;
            this.to = to;
            this.start = start;
            this.end = end;
            this.fromWorld = fromWorld;
            this.toWorld = toWorld;
            this.crossWorld = !fromWorld.equals(toWorld);
            this.totalTicks = totalTicks;
            this.arcHeight = arcHeight;
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }
}
