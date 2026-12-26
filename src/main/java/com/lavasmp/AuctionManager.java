package com.lavasmp;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AuctionManager {
    public static final String AH_TITLE = FormatUtil.color("&6&lLavaSMP Auction House");

    public static class Listing {
        public final String id;
        public final UUID seller;
        public final String sellerName;
        public final ItemStack item;
        public final double price;

        public Listing(String id, UUID seller, String sellerName, ItemStack item, double price) {
            this.id = id;
            this.seller = seller;
            this.sellerName = sellerName;
            this.item = item.clone();
            this.price = price;
        }
    }

    private final LavaSMP plugin;
    private final List<Listing> listings = new ArrayList<>();

    public AuctionManager(LavaSMP plugin) {
        this.plugin = plugin;
    }

    public List<Listing> getListings() {
        return listings;
    }

    public void openAH(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, FormatUtil.component(AH_TITLE));
        int slot = 0;
        for (Listing l : listings) {
            if (slot >= 54) break;
            ItemStack display = l.item.clone();
            ItemMeta meta = display.getItemMeta();
            if (meta != null) {
                List<net.kyori.adventure.text.Component> lore = meta.hasLore() && meta.lore() != null
                        ? new ArrayList<>(meta.lore()) : new ArrayList<>();
                lore.add(FormatUtil.component("&7Seller: &f" + l.sellerName));
                lore.add(FormatUtil.component("&aPrice: &f$" + FormatUtil.money(l.price)));
                lore.add(FormatUtil.component("&eClick to buy" + (l.seller.equals(player.getUniqueId()) ? " / cancel" : "")));
                meta.lore(lore);
                display.setItemMeta(meta);
            }
            inv.setItem(slot++, display);
        }
        player.openInventory(inv);
    }

    public void listHand(Player player, double price) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            player.sendMessage(FormatUtil.color("&cHold an item in your main hand to sell on /ah."));
            return;
        }
        if (price <= 0) {
            player.sendMessage(FormatUtil.color("&cPrice must be greater than 0."));
            return;
        }
        String id = UUID.randomUUID().toString().substring(0, 8);
        listings.add(new Listing(id, player.getUniqueId(), player.getName(), hand.clone(), price));
        player.getInventory().setItemInMainHand(null);
        plugin.getDataManager().saveAuctions();
        player.sendMessage(FormatUtil.color("&aListed &f" + hand.getAmount() + "x " + FormatUtil.prettyMaterial(hand.getType().name())
                + " &aon Auction House for &f$" + FormatUtil.money(price) + "&a!"));
    }

    public void handleClick(Player buyer, int slot) {
        if (slot < 0 || slot >= listings.size()) return;
        Listing l = listings.get(slot);

        if (l.seller.equals(buyer.getUniqueId())) {
            listings.remove(slot);
            buyer.getInventory().addItem(l.item.clone()).values()
                    .forEach(left -> buyer.getWorld().dropItemNaturally(buyer.getLocation(), left));
            plugin.getDataManager().saveAuctions();
            buyer.sendMessage(FormatUtil.color("&eCancelled your auction listing."));
            openAH(buyer);
            return;
        }

        PlayerData buyerData = plugin.getDataManager().getPlayer(buyer.getUniqueId(), buyer.getName());
        if (!buyerData.takeBalance(l.price)) {
            buyer.sendMessage(FormatUtil.color("&cNot enough money! Need &f$" + FormatUtil.money(l.price) + "&c."));
            return;
        }
        PlayerData sellerData = plugin.getDataManager().getPlayer(l.seller, l.sellerName);
        sellerData.addBalance(l.price);
        listings.remove(slot);

        buyer.getInventory().addItem(l.item.clone()).values()
                .forEach(left -> buyer.getWorld().dropItemNaturally(buyer.getLocation(), left));
        plugin.getDataManager().saveAuctions();
        plugin.getDataManager().savePlayers();

        buyer.sendMessage(FormatUtil.color("&aBought item from &f" + l.sellerName + " &afor &f$" + FormatUtil.money(l.price) + "&a!"));
        Player onlineSeller = Bukkit.getPlayer(l.seller);
        if (onlineSeller != null) {
            onlineSeller.sendMessage(FormatUtil.color("&6AH &8» &a" + buyer.getName() + " bought your listing for &f$" + FormatUtil.money(l.price) + "&a!"));
        }
        openAH(buyer);
    }
}
