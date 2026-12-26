package com.lavasmp;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public class ShopGUI {
    public static final String SHOP_TITLE = FormatUtil.color("&6&lLavaSMP Shop");
    public static final String SHARDSHOP_TITLE = FormatUtil.color("&e&lLavaSMP Shard Shop");
    public static final String SETTINGS_TITLE = FormatUtil.color("&b&lLavaSMP Settings");
    public static final String WARPS_TITLE = FormatUtil.color("&a&lLavaSMP Warps");

    private final LavaSMP plugin;

    public ShopGUI(LavaSMP plugin) {
        this.plugin = plugin;
    }

    public void openShop(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, FormatUtil.component(SHOP_TITLE));
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("shop");
        if (sec != null) {
            int slot = 0;
            for (String key : sec.getKeys(false)) {
                if (slot >= 45) break;
                Material mat = Material.matchMaterial(key);
                if (mat == null) continue;
                String name = sec.getString(key + ".name", FormatUtil.prettyMaterial(key));
                double buy = sec.getDouble(key + ".buy", 0);
                double sell = sec.getDouble(key + ".sell", 0);
                int amount = Math.max(1, sec.getInt(key + ".amount", 1));

                ItemStack item = new ItemStack(mat, Math.min(amount, mat.getMaxStackSize()));
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    meta.displayName(FormatUtil.component("&f" + name + " &7x" + amount));
                    List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
                    if (buy > 0) lore.add(FormatUtil.component("&aLeft-Click to Buy: &f$" + FormatUtil.money(buy * amount)));
                    if (sell > 0) lore.add(FormatUtil.component("&cRight-Click to Sell: &f$" + FormatUtil.money(sell * amount)));
                    meta.lore(lore);
                    item.setItemMeta(meta);
                }
                inv.setItem(slot++, item);
            }
        }
        player.openInventory(inv);
    }

    public void openShardShop(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, FormatUtil.component(SHARDSHOP_TITLE));
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("shardshop");
        if (sec != null) {
            int slot = 10;
            for (String key : sec.getKeys(false)) {
                if (slot >= 26) break;
                Material mat = Material.matchMaterial(sec.getString(key + ".material", "TRIPWIRE_HOOK"));
                if (mat == null) continue;
                String name = sec.getString(key + ".name", key);
                int cost = sec.getInt(key + ".cost", 10);
                int amount = Math.max(1, sec.getInt(key + ".amount", 1));
                ItemStack item = new ItemStack(mat, Math.min(amount, mat.getMaxStackSize()));
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    meta.displayName(FormatUtil.component(name));
                    meta.lore(List.of(
                            FormatUtil.component("&eCost: &f" + cost + " ★ Shards"),
                            FormatUtil.component("&7Click to purchase!")
                    ));
                    item.setItemMeta(meta);
                }
                inv.setItem(slot++, item);
            }
        }
        player.openInventory(inv);
    }

    public void openSettings(Player player) {
        PlayerData data = plugin.getDataManager().getPlayer(player.getUniqueId(), player.getName());
        Inventory inv = Bukkit.createInventory(null, 27, FormatUtil.component(SETTINGS_TITLE));

        inv.setItem(11, toggleItem(Material.PAPER, "&6Sidebar Scoreboard", data.isScoreboardEnabled()));
        inv.setItem(13, toggleItem(Material.GOLDEN_CARROT, "&eNight Vision", data.isNightVision()));
        inv.setItem(15, toggleItem(Material.PHANTOM_MEMBRANE, "&bPhantom Spawning", data.isPhantomsEnabled()));

        player.openInventory(inv);
    }

    public void openWarps(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, FormatUtil.component(WARPS_TITLE));
        int slot = 0;
        for (Map.Entry<String, Location> e : plugin.getDataManager().getWarps().entrySet()) {
            if (slot >= 27) break;
            ItemStack item = new ItemStack(Material.ENDER_PEARL);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.displayName(FormatUtil.component("&a" + e.getKey()));
                meta.lore(List.of(FormatUtil.component("&7Click to teleport!")));
                item.setItemMeta(meta);
            }
            inv.setItem(slot++, item);
        }
        player.openInventory(inv);
    }

    private ItemStack toggleItem(Material mat, String name, boolean enabled) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(FormatUtil.component(name));
            meta.lore(List.of(
                    FormatUtil.component("&7Status: " + (enabled ? "&aENABLED" : "&cDISABLED")),
                    FormatUtil.component("&eClick to toggle")
            ));
            item.setItemMeta(meta);
        }
        return item;
    }

    public void handleShopClick(Player player, ItemStack clicked, boolean rightClick) {
        if (clicked == null || clicked.getType().isAir()) return;
        String key = clicked.getType().name();
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("shop." + key);
        if (sec == null) return;

        PlayerData data = plugin.getDataManager().getPlayer(player.getUniqueId(), player.getName());
        int amount = Math.max(1, sec.getInt("amount", 1));
        double buy = sec.getDouble("buy", 0);
        double sell = sec.getDouble("sell", 0);

        if (!rightClick) {
            if (buy <= 0) {
                player.sendMessage(FormatUtil.color("&cThis item cannot be bought."));
                return;
            }
            double total = buy * amount;
            if (!data.takeBalance(total)) {
                player.sendMessage(FormatUtil.color("&cNot enough money! Need &f$" + FormatUtil.money(total) + "&c."));
                return;
            }
            ItemStack give = new ItemStack(clicked.getType(), amount);
            player.getInventory().addItem(give).values().forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
            player.sendMessage(FormatUtil.color("&aBought &f" + amount + "x " + FormatUtil.prettyMaterial(key) + " &afor &f$" + FormatUtil.money(total) + "&a."));
            plugin.getDataManager().savePlayers();
        } else {
            if (sell <= 0) {
                player.sendMessage(FormatUtil.color("&cThis item cannot be sold."));
                return;
            }
            if (!player.getInventory().contains(clicked.getType(), amount)) {
                player.sendMessage(FormatUtil.color("&cYou need at least &f" + amount + "x " + FormatUtil.prettyMaterial(key) + " &cto sell."));
                return;
            }
            removeItems(player, clicked.getType(), amount);
            double total = sell * amount;
            data.addBalance(total);
            player.sendMessage(FormatUtil.color("&aSold &f" + amount + "x " + FormatUtil.prettyMaterial(key) + " &afor &f$" + FormatUtil.money(total) + "&a."));
            plugin.getDataManager().savePlayers();
        }
    }

    public void handleShardShopClick(Player player, ItemStack clicked) {
        if (clicked == null || clicked.getType().isAir()) return;
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("shardshop");
        if (sec == null) return;
        PlayerData data = plugin.getDataManager().getPlayer(player.getUniqueId(), player.getName());

        for (String key : sec.getKeys(false)) {
            Material mat = Material.matchMaterial(sec.getString(key + ".material", ""));
            if (mat != clicked.getType()) continue;
            int cost = sec.getInt(key + ".cost", 10);
            int amount = Math.max(1, sec.getInt(key + ".amount", 1));
            String type = sec.getString(key + ".type", "ITEM");

            if (!data.takeShards(cost)) {
                player.sendMessage(FormatUtil.color("&cNot enough shards! Need &e" + cost + " ★&c."));
                return;
            }
            ItemStack reward = "KEY".equalsIgnoreCase(type)
                    ? plugin.getKeyallManager().createCommonKey(amount)
                    : new ItemStack(mat, amount);
            player.getInventory().addItem(reward).values().forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
            player.sendMessage(FormatUtil.color("&aPurchased &f" + sec.getString(key + ".name", key) + " &afor &e" + cost + " ★&a!"));
            plugin.getDataManager().savePlayers();
            return;
        }
    }

    public void handleSettingsClick(Player player, int slot) {
        PlayerData data = plugin.getDataManager().getPlayer(player.getUniqueId(), player.getName());
        if (slot == 11) {
            data.setScoreboardEnabled(!data.isScoreboardEnabled());
            plugin.getScoreboardManager().update(player);
        } else if (slot == 13) {
            boolean next = !data.isNightVision();
            data.setNightVision(next);
            if (next) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
            } else {
                player.removePotionEffect(PotionEffectType.NIGHT_VISION);
            }
        } else if (slot == 15) {
            data.setPhantomsEnabled(!data.isPhantomsEnabled());
        } else {
            return;
        }
        plugin.getDataManager().savePlayers();
        openSettings(player);
    }

    public void handleWarpsClick(Player player, ItemStack clicked) {
        if (clicked == null || clicked.getType() != Material.ENDER_PEARL || !clicked.hasItemMeta()) return;
        String name = org.bukkit.ChatColor.stripColor(
                net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                        .serialize(clicked.getItemMeta().displayName()));
        Location loc = plugin.getDataManager().getWarp(name);
        if (loc != null) {
            player.closeInventory();
            player.teleport(loc);
            player.sendMessage(FormatUtil.color("&aWarped to &f" + name + "&a!"));
        }
    }

    public int sellInventory(Player player, boolean all) {
        PlayerData data = plugin.getDataManager().getPlayer(player.getUniqueId(), player.getName());
        double earned = 0;
        int itemsSold = 0;

        if (!all) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand.getType().isAir()) return 0;
            double sellPrice = plugin.getConfig().getDouble("shop." + hand.getType().name() + ".sell", 0);
            if (sellPrice <= 0) return -1;
            int qty = hand.getAmount();
            earned = sellPrice * qty;
            itemsSold = qty;
            player.getInventory().setItemInMainHand(null);
        } else {
            ItemStack[] contents = player.getInventory().getContents();
            for (int i = 0; i < contents.length; i++) {
                ItemStack it = contents[i];
                if (it == null || it.getType().isAir()) continue;
                if (plugin.getKeyallManager().isCommonKey(it)) continue;
                double sellPrice = plugin.getConfig().getDouble("shop." + it.getType().name() + ".sell", 0);
                if (sellPrice <= 0) continue;
                earned += sellPrice * it.getAmount();
                itemsSold += it.getAmount();
                contents[i] = null;
            }
            player.getInventory().setContents(contents);
        }

        if (earned > 0) {
            data.addBalance(earned);
            plugin.getDataManager().savePlayers();
            player.sendMessage(FormatUtil.color("&aSold &f" + itemsSold + " &aitems for &f$" + FormatUtil.money(earned) + "&a!"));
        }
        return itemsSold;
    }

    private void removeItems(Player player, Material mat, int amount) {
        int remaining = amount;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack it = contents[i];
            if (it == null || it.getType() != mat) continue;
            if (it.getAmount() <= remaining) {
                remaining -= it.getAmount();
                contents[i] = null;
            } else {
                it.setAmount(it.getAmount() - remaining);
                remaining = 0;
            }
        }
        player.getInventory().setContents(contents);
    }
}
