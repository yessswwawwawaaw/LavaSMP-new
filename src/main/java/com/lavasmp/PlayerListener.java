package com.lavasmp;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class PlayerListener implements Listener {
    private final LavaSMP plugin;

    public PlayerListener(LavaSMP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        PlayerData data = plugin.getDataManager().getPlayer(p.getUniqueId(), p.getName());
        if (data.isNightVision()) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
        }
        plugin.getScoreboardManager().update(p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getDataManager().savePlayers();
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        PlayerData vd = plugin.getDataManager().getPlayer(victim.getUniqueId(), victim.getName());
        vd.addDeath();

        Player killer = victim.getKiller();
        if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
            PlayerData kd = plugin.getDataManager().getPlayer(killer.getUniqueId(), killer.getName());
            kd.addKill();
            kd.addShards(1);
            killer.sendMessage(FormatUtil.color("&6LavaSMP &8» &e+1 ★ Shard &ffor killing &c" + victim.getName() + "&f!"));
        }
        plugin.getDataManager().savePlayers();
    }

    @EventHandler
    public void onPhantomTarget(EntityTargetLivingEntityEvent event) {
        if (event.getEntity() instanceof Phantom && event.getTarget() instanceof Player p) {
            PlayerData data = plugin.getDataManager().getExistingPlayer(p.getUniqueId());
            if (data != null && !data.isPhantomsEnabled()) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        Player p = event.getPlayer();
        PlayerData data = plugin.getDataManager().getExistingPlayer(p.getUniqueId());
        if (data != null && data.isTeamChat() && data.getTeamName() != null) {
            TeamManager.Team team = plugin.getTeamManager().getTeamByPlayer(p.getUniqueId());
            if (team != null) {
                event.setCancelled(true);
                String msg = PlainTextComponentSerializer.plainText().serialize(event.message());
                plugin.getServer().getScheduler().runTask(plugin, () ->
                        plugin.getTeamManager().broadcast(team, "&b[Team] &f" + p.getName() + ": &7" + msg));
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = PlainTextComponentSerializer.plainText().serialize(event.getView().title());
        String plainShop = org.bukkit.ChatColor.stripColor(ShopGUI.SHOP_TITLE);
        String plainShard = org.bukkit.ChatColor.stripColor(ShopGUI.SHARDSHOP_TITLE);
        String plainSettings = org.bukkit.ChatColor.stripColor(ShopGUI.SETTINGS_TITLE);
        String plainWarps = org.bukkit.ChatColor.stripColor(ShopGUI.WARPS_TITLE);
        String plainAH = org.bukkit.ChatColor.stripColor(AuctionManager.AH_TITLE);
        String plainOrders = org.bukkit.ChatColor.stripColor(OrderManager.ORDERS_TITLE);

        if (title.equals(plainShop)) {
            event.setCancelled(true);
            if (event.getClickedInventory() == event.getView().getTopInventory()) {
                plugin.getShopGUI().handleShopClick(player, event.getCurrentItem(), event.isRightClick());
            }
        } else if (title.equals(plainShard)) {
            event.setCancelled(true);
            if (event.getClickedInventory() == event.getView().getTopInventory()) {
                plugin.getShopGUI().handleShardShopClick(player, event.getCurrentItem());
            }
        } else if (title.equals(plainSettings)) {
            event.setCancelled(true);
            if (event.getClickedInventory() == event.getView().getTopInventory()) {
                plugin.getShopGUI().handleSettingsClick(player, event.getSlot());
            }
        } else if (title.equals(plainWarps)) {
            event.setCancelled(true);
            if (event.getClickedInventory() == event.getView().getTopInventory()) {
                plugin.getShopGUI().handleWarpsClick(player, event.getCurrentItem());
            }
        } else if (title.equals(plainAH)) {
            event.setCancelled(true);
            if (event.getClickedInventory() == event.getView().getTopInventory()) {
                plugin.getAuctionManager().handleClick(player, event.getSlot());
            }
        } else if (title.equals(plainOrders)) {
            event.setCancelled(true);
            if (event.getClickedInventory() == event.getView().getTopInventory()) {
                plugin.getOrderManager().handleClick(player, event.getSlot());
            }
        }
    }
}
