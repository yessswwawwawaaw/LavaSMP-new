package com.lavasmp;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class OrderManager {
    public static final String ORDERS_TITLE = FormatUtil.color("&d&lLavaSMP Buy Orders");

    public static class Order {
        public final String id;
        public final UUID buyer;
        public final String buyerName;
        public final Material material;
        public int remainingAmount;
        public final double priceEach;

        public Order(String id, UUID buyer, String buyerName, Material material, int remainingAmount, double priceEach) {
            this.id = id;
            this.buyer = buyer;
            this.buyerName = buyerName;
            this.material = material;
            this.remainingAmount = remainingAmount;
            this.priceEach = priceEach;
        }
    }

    private final LavaSMP plugin;
    private final List<Order> orders = new ArrayList<>();

    public OrderManager(LavaSMP plugin) {
        this.plugin = plugin;
    }

    public List<Order> getOrders() {
        return orders;
    }

    public void openOrders(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, FormatUtil.component(ORDERS_TITLE));
        int slot = 0;
        for (Order o : orders) {
            if (slot >= 54) break;
            ItemStack item = new ItemStack(o.material, Math.min(o.remainingAmount, o.material.getMaxStackSize()));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.displayName(FormatUtil.component("&d" + FormatUtil.prettyMaterial(o.material.name())));
                meta.lore(List.of(
                        FormatUtil.component("&7Buyer: &f" + o.buyerName),
                        FormatUtil.component("&7Remaining: &f" + o.remainingAmount),
                        FormatUtil.component("&aPays: &f$" + FormatUtil.money(o.priceEach) + " &7each"),
                        FormatUtil.component(o.buyer.equals(player.getUniqueId())
                                ? "&eClick to cancel & refund"
                                : "&eClick to deliver matching items")
                ));
                item.setItemMeta(meta);
            }
            inv.setItem(slot++, item);
        }
        player.openInventory(inv);
    }

    public void createOrder(Player buyer, Material mat, int amount, double priceEach) {
        if (mat == null || mat.isAir() || !mat.isItem()) {
            buyer.sendMessage(FormatUtil.color("&cInvalid item material."));
            return;
        }
        if (amount <= 0 || amount > 2304 || priceEach <= 0) {
            buyer.sendMessage(FormatUtil.color("&cInvalid amount (1-2304) or price."));
            return;
        }
        double total = amount * priceEach;
        PlayerData data = plugin.getDataManager().getPlayer(buyer.getUniqueId(), buyer.getName());
        if (!data.takeBalance(total)) {
            buyer.sendMessage(FormatUtil.color("&cNot enough money! Escrowing this order costs &f$" + FormatUtil.money(total) + "&c."));
            return;
        }
        String id = UUID.randomUUID().toString().substring(0, 8);
        orders.add(new Order(id, buyer.getUniqueId(), buyer.getName(), mat, amount, priceEach));
        plugin.getDataManager().saveOrders();
        plugin.getDataManager().savePlayers();
        buyer.sendMessage(FormatUtil.color("&aCreated buy order for &f" + amount + "x " + FormatUtil.prettyMaterial(mat.name())
                + " &aat &f$" + FormatUtil.money(priceEach) + " each &7(Escrowed $" + FormatUtil.money(total) + ")&a."));
    }

    public void handleClick(Player player, int slot) {
        if (slot < 0 || slot >= orders.size()) return;
        Order o = orders.get(slot);

        if (o.buyer.equals(player.getUniqueId())) {
            double refund = o.remainingAmount * o.priceEach;
            PlayerData data = plugin.getDataManager().getPlayer(player.getUniqueId(), player.getName());
            data.addBalance(refund);
            orders.remove(slot);
            plugin.getDataManager().saveOrders();
            plugin.getDataManager().savePlayers();
            player.sendMessage(FormatUtil.color("&eCancelled order and refunded &f$" + FormatUtil.money(refund) + "&e."));
            openOrders(player);
            return;
        }

        int deliverable = 0;
        for (ItemStack it : player.getInventory().getContents()) {
            if (it != null && it.getType() == o.material && !plugin.getKeyallManager().isCommonKey(it)) {
                deliverable += it.getAmount();
            }
        }
        if (deliverable <= 0) {
            player.sendMessage(FormatUtil.color("&cYou have no &f" + FormatUtil.prettyMaterial(o.material.name()) + " &cto deliver."));
            return;
        }

        int send = Math.min(deliverable, o.remainingAmount);
        int leftToRemove = send;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && leftToRemove > 0; i++) {
            ItemStack it = contents[i];
            if (it == null || it.getType() != o.material || plugin.getKeyallManager().isCommonKey(it)) continue;
            if (it.getAmount() <= leftToRemove) {
                leftToRemove -= it.getAmount();
                contents[i] = null;
            } else {
                it.setAmount(it.getAmount() - leftToRemove);
                leftToRemove = 0;
            }
        }
        player.getInventory().setContents(contents);

        double pay = send * o.priceEach;
        plugin.getDataManager().getPlayer(player.getUniqueId(), player.getName()).addBalance(pay);

        Player buyerOnline = Bukkit.getPlayer(o.buyer);
        if (buyerOnline != null) {
            buyerOnline.getInventory().addItem(new ItemStack(o.material, send)).values()
                    .forEach(left -> buyerOnline.getWorld().dropItemNaturally(buyerOnline.getLocation(), left));
            buyerOnline.sendMessage(FormatUtil.color("&dOrders &8» &a" + player.getName() + " delivered &f" + send + "x " + FormatUtil.prettyMaterial(o.material.name()) + "&a!"));
        }

        o.remainingAmount -= send;
        if (o.remainingAmount <= 0) orders.remove(slot);

        plugin.getDataManager().saveOrders();
        plugin.getDataManager().savePlayers();
        player.sendMessage(FormatUtil.color("&aDelivered &f" + send + "x " + FormatUtil.prettyMaterial(o.material.name())
                + " &aand earned &f$" + FormatUtil.money(pay) + "&a!"));
        openOrders(player);
    }
}
