package dev.launchpads;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * LaunchPads 1.0.0 — Paper 1.20 and up.
 *
 * Step on a pad and you travel along a smooth arc to the pad it links to,
 * frozen for the whole transit. Admins set pads up with /launchpad (alias /lp)
 * and/or the wand (/lp wand). Links are one-way by default; link both
 * directions for a two-way pair, and unlink one side to kill the return.
 */
public class LaunchPads extends JavaPlugin {

    private PadManager pads;
    private TransitManager transit;
    private NamespacedKey wandKey;
    private Material wandMaterial = Material.BLAZE_ROD;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        try {
            wandMaterial = Material.valueOf(getConfig().getString("wand-item", "BLAZE_ROD"));
        } catch (IllegalArgumentException e) {
            getLogger().warning("Unknown wand-item in config: " + getConfig().getString("wand-item") + " — using BLAZE_ROD.");
            wandMaterial = Material.BLAZE_ROD;
        }
        wandKey = new NamespacedKey(this, "wand");
        pads = new PadManager(this);
        pads.load();
        transit = new TransitManager(this);
        getServer().getPluginManager().registerEvents(new PadListener(this), this);
        LaunchPadCommand cmd = new LaunchPadCommand(this);
        getCommand("launchpad").setExecutor(cmd);
        getCommand("launchpad").setTabCompleter(cmd);
        getLogger().info("LaunchPads enabled: " + pads.all().size() + " pad(s) loaded.");
    }

    @Override
    public void onDisable() {
        if (transit != null) {
            transit.cancelAll();
        }
        if (pads != null) {
            pads.save();
        }
    }

    public PadManager getPads() {
        return pads;
    }

    public TransitManager getTransit() {
        return transit;
    }

    public boolean isDebug() {
        return getConfig().getBoolean("debug", false);
    }

    /** The wand item (blaze rod by default, tagged so any blaze rod is not a wand). */
    public ItemStack makeWand() {
        ItemStack wand = new ItemStack(wandMaterial);
        ItemMeta meta = wand.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§6LaunchPad Wand");
            meta.setLore(java.util.Arrays.asList(
                    "§7Left-click a pad to select it.",
                    "§7Right-click another pad to link to it.",
                    "§7Sneak + right-click a pad to remove it."));
            meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte) 1);
            wand.setItemMeta(meta);
        }
        return wand;
    }

    public boolean isWand(ItemStack item) {
        if (item == null || item.getType() != wandMaterial || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE);
    }
}
