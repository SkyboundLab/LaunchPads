package dev.launchpads;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/** Loads, saves and looks up pads in pads.yml. */
public class PadManager {

    private final LaunchPads plugin;
    private final File file;
    private final Map<String, Pad> pads = new LinkedHashMap<>(); // key = lowercase id

    public PadManager(LaunchPads plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "pads.yml");
    }

    public void load() {
        pads.clear();
        if (!file.exists()) {
            return;
        }
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = cfg.getConfigurationSection("pads");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection p = section.getConfigurationSection(id);
            if (p == null) {
                continue;
            }
            String world = p.getString("world");
            if (world == null || !p.isInt("x") || !p.isInt("y") || !p.isInt("z")) {
                plugin.getLogger().warning("Skipping pad '" + id + "' in pads.yml: missing world/x/y/z.");
                continue;
            }
            Pad pad = new Pad(id, world, p.getInt("x"), p.getInt("y"), p.getInt("z"));
            String dest = p.getString("destination");
            if (dest != null && !dest.isEmpty()) {
                pad.setDestination(dest);
            }
            pad.setEnabled(p.getBoolean("enabled", true));
            pads.put(id.toLowerCase(Locale.ROOT), pad);
        }
        plugin.getLogger().info("Loaded " + pads.size() + " launch pad(s).");
    }

    public void save() {
        FileConfiguration cfg = new YamlConfiguration();
        for (Pad pad : pads.values()) {
            String path = "pads." + pad.getId() + ".";
            cfg.set(path + "world", pad.getWorldName());
            cfg.set(path + "x", pad.getX());
            cfg.set(path + "y", pad.getY());
            cfg.set(path + "z", pad.getZ());
            cfg.set(path + "destination", pad.getDestination());
            cfg.set(path + "enabled", pad.isEnabled());
        }
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save pads.yml: " + e.getMessage());
        }
    }

    public Pad get(String id) {
        if (id == null) {
            return null;
        }
        return pads.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<Pad> all() {
        return pads.values();
    }

    public boolean exists(String id) {
        return get(id) != null;
    }

    /** Pad at this exact block, or null. */
    public Pad at(String worldName, int x, int y, int z) {
        for (Pad pad : pads.values()) {
            if (pad.isAt(worldName, x, y, z)) {
                return pad;
            }
        }
        return null;
    }

    public Pad create(String id, String worldName, int x, int y, int z) {
        Pad pad = new Pad(id, worldName, x, y, z);
        pads.put(id.toLowerCase(Locale.ROOT), pad);
        save();
        return pad;
    }

    /** Removes the pad and clears any links pointing at it. Returns false if it did not exist. */
    public boolean remove(String id) {
        Pad pad = get(id);
        if (pad == null) {
            return false;
        }
        pads.remove(id.toLowerCase(Locale.ROOT));
        for (Pad other : pads.values()) {
            if (id.equalsIgnoreCase(other.getDestination())) {
                other.setDestination(null);
            }
        }
        save();
        return true;
    }

    /** Links from -> to (one direction). Returns false if either pad is missing. */
    public boolean link(String fromId, String toId) {
        Pad from = get(fromId);
        Pad to = get(toId);
        if (from == null || to == null) {
            return false;
        }
        from.setDestination(to.getId());
        save();
        return true;
    }

    /** Clears from's destination. Returns false if the pad is missing. */
    public boolean unlink(String fromId) {
        Pad from = get(fromId);
        if (from == null) {
            return false;
        }
        from.setDestination(null);
        save();
        return true;
    }

    /** True when a and b link to each other. */
    public boolean isTwoWay(Pad a, Pad b) {
        return a != null && b != null
                && b.getId().equalsIgnoreCase(a.getDestination())
                && a.getId().equalsIgnoreCase(b.getDestination());
    }

    /** Next free auto id (pad-1, pad-2, ...). */
    public String nextAutoId() {
        int n = 1;
        while (exists("pad-" + n)) {
            n++;
        }
        return "pad-" + n;
    }

    public List<String> ids() {
        List<String> ids = new ArrayList<>();
        for (Pad pad : pads.values()) {
            ids.add(pad.getId());
        }
        return ids;
    }
}
