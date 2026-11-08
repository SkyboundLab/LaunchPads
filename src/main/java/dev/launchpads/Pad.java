package dev.launchpads;

import org.bukkit.Location;
import org.bukkit.World;

/** A launch pad: a saved block location, plus the pad it launches to (null = no link). */
public class Pad {

    private final String id;
    private String worldName;
    private int x;
    private int y;
    private int z;
    private String destination; // pad id, or null
    private boolean enabled = true;

    public Pad(String id, String worldName, int x, int y, int z) {
        this.id = id;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public String getId() {
        return id;
    }

    public String getWorldName() {
        return worldName;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void moveTo(String worldName, int x, int y, int z) {
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public boolean isAt(String worldName, int x, int y, int z) {
        return this.worldName.equals(worldName) && this.x == x && this.y == y && this.z == z;
    }

    /** The world this pad is in, or null if that world is not loaded. */
    public World getWorld() {
        return org.bukkit.Bukkit.getWorld(worldName);
    }

    /** Where a player stands when on this pad (centre of the block, on top of it). */
    public Location getStandLocation() {
        World world = getWorld();
        if (world == null) {
            return null;
        }
        return new Location(world, x + 0.5, y + 1.0, z + 0.5);
    }

    public String describe() {
        return id + " @ " + worldName + " " + x + ", " + y + ", " + z;
    }
}
