package com.lavasmp;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class KeyallManager {
    private final LavaSMP plugin;
    private final NamespacedKey keyTag;
    private long secondsRemaining;

    public KeyallManager(LavaSMP plugin) {
        this.plugin = plugin;
        this.keyTag = new NamespacedKey(plugin, "common_crate_key");
        this.secondsRemaining = Math.max(60, plugin.getConfig().getLong("keyall-interval-seconds", 3600));
    }

    public long getSecondsRemaining() {
        return secondsRemaining;
    }

    public void tick() {
        secondsRemaining--;
        if (secondsRemaining <= 0) {
            distributeKeyall();
            secondsRemaining = Math.max(60, plugin.getConfig().getLong("keyall-interval-seconds", 3600));
        }
    }

    public void distributeKeyall() {
        ItemStack key = createCommonKey(1);
        int count = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.getInventory().addItem(key.clone()).values().forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
            count++;
        }
        Bukkit.broadcast(FormatUtil.component("&6&lLavaSMP &8» &eKeyall! &fEveryone online (" + count + ") received a &6Common Crate Key&f!"));
    }

    public ItemStack createCommonKey(int amount) {
        ItemStack item = new ItemStack(Material.TRIPWIRE_HOOK, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(FormatUtil.component("&6&lCommon Crate Key"));
            meta.lore(List.of(
                    FormatUtil.component("&7Official &6LavaSMP &7Keyall Reward"),
                    FormatUtil.component("&eUse at crates or trade with players!")
            ));
            meta.getPersistentDataContainer().set(keyTag, PersistentDataType.STRING, "COMMON");
            item.setItemMeta(meta);
        }
        return item;
    }

    public boolean isCommonKey(ItemStack item) {
        if (item == null || item.getType() != Material.TRIPWIRE_HOOK || !item.hasItemMeta()) return false;
        return "COMMON".equals(item.getItemMeta().getPersistentDataContainer().get(keyTag, PersistentDataType.STRING));
    }
}
