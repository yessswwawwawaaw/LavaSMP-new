package com.lavasmp;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class Commands implements CommandExecutor {
    private final LavaSMP plugin;

    public Commands(LavaSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();

        // Admin command allowed from console
        if (cmd.equals("lavagive")) {
            if (!sender.hasPermission("lavasmp.admin")) {
                sender.sendMessage(FormatUtil.color("&cNo permission."));
                return true;
            }
            if (args.length < 3) {
                sender.sendMessage(FormatUtil.color("&cUsage: /lavagive <player> <money|shards|key> <amount>"));
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(FormatUtil.color("&cPlayer must be online."));
                return true;
            }
            double amt;
            try {
                amt = Double.parseDouble(args[2]);
            } catch (NumberFormatException e) {
                sender.sendMessage(FormatUtil.color("&cInvalid amount."));
                return true;
            }
            if (amt <= 0) {
                sender.sendMessage(FormatUtil.color("&cAmount must be positive."));
                return true;
            }
            PlayerData td = plugin.getDataManager().getPlayer(target.getUniqueId(), target.getName());
            switch (args[1].toLowerCase()) {
                case "money" -> {
                    td.addBalance(amt);
                    sender.sendMessage(FormatUtil.color("&aGave &f$" + FormatUtil.money(amt) + " &ato &f" + target.getName() + "&a."));
                    target.sendMessage(FormatUtil.color("&6LavaSMP &8» &aYou received &f$" + FormatUtil.money(amt) + "&a!"));
                }
                case "shards" -> {
                    int s = (int) Math.round(amt);
                    td.addShards(s);
                    sender.sendMessage(FormatUtil.color("&aGave &e" + s + " ★ Shards &ato &f" + target.getName() + "&a."));
                    target.sendMessage(FormatUtil.color("&6LavaSMP &8» &eYou received &f" + s + " ★ Shards&e!"));
                }
                case "key", "keys" -> {
                    int k = Math.max(1, (int) Math.round(amt));
                    target.getInventory().addItem(plugin.getKeyallManager().createCommonKey(k)).values()
                            .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));
                    sender.sendMessage(FormatUtil.color("&aGave &6" + k + "x Common Crate Key &ato &f" + target.getName() + "&a."));
                    target.sendMessage(FormatUtil.color("&6LavaSMP &8» &aYou received &6" + k + "x Common Crate Key&a!"));
                }
                default -> sender.sendMessage(FormatUtil.color("&cType must be money, shards, or key."));
            }
            plugin.getDataManager().savePlayers();
            return true;
        }

        if (!(sender instanceof Player p)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        PlayerData data = plugin.getDataManager().getPlayer(p.getUniqueId(), p.getName());

        switch (cmd) {
            case "scoreboard" -> {
                data.setScoreboardEnabled(!data.isScoreboardEnabled());
                plugin.getScoreboardManager().update(p);
                plugin.getDataManager().savePlayers();
                p.sendMessage(FormatUtil.color("&6Scoreboard " + (data.isScoreboardEnabled() ? "&aENABLED" : "&cDISABLED")));
            }
            case "bal" -> {
                if (args.length == 0) {
                    p.sendMessage(FormatUtil.color("&a$ Balance: &f$" + FormatUtil.money(data.getBalance())
                            + " &8| &e★ Shards: &f" + data.getShards()));
                } else {
                    OfflinePlayer op = Bukkit.getOfflinePlayer(args[0]);
                    PlayerData od = plugin.getDataManager().getExistingPlayer(op.getUniqueId());
                    if (od == null) {
                        p.sendMessage(FormatUtil.color("&cNo data found for &f" + args[0] + "&c."));
                    } else {
                        p.sendMessage(FormatUtil.color("&f" + od.getName() + "&a's Balance: &f$" + FormatUtil.money(od.getBalance())
                                + " &8| &e★ Shards: &f" + od.getShards()));
                    }
                }
            }
            case "baltop" -> {
                List<PlayerData> top = plugin.getDataManager().getAllPlayers().stream()
                        .sorted(Comparator.comparingDouble(PlayerData::getBalance).reversed())
                        .limit(10)
                        .collect(Collectors.toList());
                p.sendMessage(FormatUtil.color("&6&lLavaSMP Top Balances"));
                int rank = 1;
                for (PlayerData d : top) {
                    p.sendMessage(FormatUtil.color("&e" + rank++ + ". &f" + d.getName() + " &8- &a$" + FormatUtil.money(d.getBalance())));
                }
            }
            case "pay" -> {
                if (args.length < 2) {
                    p.sendMessage(FormatUtil.color("&cUsage: /pay <player> <amount>"));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null || target.getUniqueId().equals(p.getUniqueId())) {
                    p.sendMessage(FormatUtil.color("&cInvalid or offline player."));
                    return true;
                }
                double amount;
                try {
                    amount = Double.parseDouble(args[1]);
                } catch (NumberFormatException e) {
                    p.sendMessage(FormatUtil.color("&cInvalid amount."));
                    return true;
                }
                if (amount <= 0 || !data.takeBalance(amount)) {
                    p.sendMessage(FormatUtil.color("&cInsufficient funds or invalid amount."));
                    return true;
                }
                plugin.getDataManager().getPlayer(target.getUniqueId(), target.getName()).addBalance(amount);
                plugin.getDataManager().savePlayers();
                p.sendMessage(FormatUtil.color("&aPaid &f$" + FormatUtil.money(amount) + " &ato &f" + target.getName() + "&a."));
                target.sendMessage(FormatUtil.color("&aReceived &f$" + FormatUtil.money(amount) + " &afrom &f" + p.getName() + "&a."));
            }
            case "shop" -> plugin.getShopGUI().openShop(p);
            case "shardshop" -> plugin.getShopGUI().openShardShop(p);
            case "sell" -> {
                boolean all = args.length > 0 && args[0].equalsIgnoreCase("all");
                int sold = plugin.getShopGUI().sellInventory(p, all);
                if (sold <= 0) {
                    p.sendMessage(FormatUtil.color("&cNo sellable items found" + (all ? " in inventory." : " in your main hand.")));
                }
            }
            case "ah" -> plugin.getAuctionManager().openAH(p);
            case "ahsell" -> {
                if (args.length < 1) {
                    p.sendMessage(FormatUtil.color("&cUsage: /ahsell <price>"));
                    return true;
                }
                try {
                    plugin.getAuctionManager().listHand(p, Double.parseDouble(args[0]));
                } catch (NumberFormatException e) {
                    p.sendMessage(FormatUtil.color("&cInvalid price."));
                }
            }
            case "orders" -> {
                if (args.length >= 4 && args[0].equalsIgnoreCase("create")) {
                    Material mat = Material.matchMaterial(args[1].toUpperCase());
                    try {
                        int amt = Integer.parseInt(args[2]);
                        double price = Double.parseDouble(args[3]);
                        plugin.getOrderManager().createOrder(p, mat, amt, price);
                    } catch (NumberFormatException e) {
                        p.sendMessage(FormatUtil.color("&cUsage: /orders create <material> <amount> <priceEach>"));
                    }
                } else {
                    plugin.getOrderManager().openOrders(p);
                }
            }
            case "rtp" -> plugin.getTeleportManager().startRtp(p);
            case "sethome" -> {
                String name = args.length > 0 ? args[0].toLowerCase() : "home";
                int maxHomes = plugin.getConfig().getInt("max-homes", 5);
                if (!data.getHomes().containsKey(name) && data.getHomes().size() >= maxHomes && !p.hasPermission("lavasmp.admin")) {
                    p.sendMessage(FormatUtil.color("&cYou have reached the max of &f" + maxHomes + " &chomes."));
                    return true;
                }
                data.getHomes().put(name, p.getLocation().clone());
                plugin.getDataManager().savePlayers();
                p.sendMessage(FormatUtil.color("&aSet home &f" + name + "&a!"));
            }
            case "home" -> {
                String name = args.length > 0 ? args[0].toLowerCase() : "home";
                Location loc = data.getHomes().get(name);
                if (loc == null || loc.getWorld() == null) {
                    p.sendMessage(FormatUtil.color("&cHome &f" + name + " &cnot found. Homes: &f"
                            + String.join(", ", data.getHomes().keySet())));
                    return true;
                }
                p.teleport(loc);
                p.sendMessage(FormatUtil.color("&aTeleported to home &f" + name + "&a!"));
            }
            case "delhome" -> {
                String name = args.length > 0 ? args[0].toLowerCase() : "home";
                if (data.getHomes().remove(name) != null) {
                    plugin.getDataManager().savePlayers();
                    p.sendMessage(FormatUtil.color("&eDeleted home &f" + name + "&e."));
                } else {
                    p.sendMessage(FormatUtil.color("&cHome &f" + name + " &cnot found."));
                }
            }
            case "tpa", "tpahere" -> {
                if (args.length < 1) {
                    p.sendMessage(FormatUtil.color("&cUsage: /" + cmd + " <player>"));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null) {
                    p.sendMessage(FormatUtil.color("&cPlayer not found or offline."));
                    return true;
                }
                plugin.getTeleportManager().sendTpa(p, target, cmd.equals("tpahere"));
            }
            case "tpaccept" -> plugin.getTeleportManager().acceptTpa(p);
            case "tpadeny" -> plugin.getTeleportManager().denyTpa(p);
            case "spawn" -> {
                Location spawn = plugin.getDataManager().getSpawn();
                if (spawn == null) {
                    p.sendMessage(FormatUtil.color("&cSpawn is not set."));
                    return true;
                }
                p.teleport(spawn);
                p.sendMessage(FormatUtil.color("&aTeleported to spawn!"));
            }
            case "setspawn" -> {
                if (!p.hasPermission("lavasmp.admin")) {
                    p.sendMessage(FormatUtil.color("&cNo permission."));
                    return true;
                }
                plugin.getDataManager().setSpawn(p.getLocation());
                p.sendMessage(FormatUtil.color("&aSpawn location updated!"));
            }
            case "setwarp" -> {
                if (!p.hasPermission("lavasmp.admin")) {
                    p.sendMessage(FormatUtil.color("&cNo permission."));
                    return true;
                }
                if (args.length < 1) {
                    p.sendMessage(FormatUtil.color("&cUsage: /setwarp <name>"));
                    return true;
                }
                plugin.getDataManager().setWarp(args[0], p.getLocation());
                p.sendMessage(FormatUtil.color("&aWarp &f" + args[0] + " &aset!"));
            }
            case "warp" -> {
                if (args.length == 0) {
                    plugin.getShopGUI().openWarps(p);
                } else {
                    Location loc = plugin.getDataManager().getWarp(args[0]);
                    if (loc == null) {
                        p.sendMessage(FormatUtil.color("&cWarp &f" + args[0] + " &cnot found."));
                    } else {
                        p.teleport(loc);
                        p.sendMessage(FormatUtil.color("&aWarped to &f" + args[0] + "&a!"));
                    }
                }
            }
            case "afk" -> {
                Location afk = plugin.getDataManager().getWarp("afk");
                if (afk != null) {
                    p.teleport(afk);
                    p.sendMessage(FormatUtil.color("&eTeleported to AFK area."));
                } else {
                    p.sendMessage(FormatUtil.color("&eYou are now marked as AFK. &7(Admins can /setwarp afk)"));
                }
            }
            case "team" -> plugin.getTeamManager().handleCommand(p, args);
            case "nv" -> {
                boolean next = !data.isNightVision();
                data.setNightVision(next);
                if (next) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
                } else {
                    p.removePotionEffect(PotionEffectType.NIGHT_VISION);
                }
                plugin.getDataManager().savePlayers();
                p.sendMessage(FormatUtil.color("&eNight Vision " + (next ? "&aENABLED" : "&cDISABLED")));
            }
            case "phantom" -> {
                boolean next = !data.isPhantomsEnabled();
                data.setPhantomsEnabled(next);
                plugin.getDataManager().savePlayers();
                p.sendMessage(FormatUtil.color("&bPhantom spawning " + (next ? "&aENABLED" : "&cDISABLED")));
            }
            case "settings" -> plugin.getShopGUI().openSettings(p);
            case "stats" -> {
                PlayerData targetData = data;
                if (args.length > 0) {
                    OfflinePlayer op = Bukkit.getOfflinePlayer(args[0]);
                    PlayerData found = plugin.getDataManager().getExistingPlayer(op.getUniqueId());
                    if (found == null) {
                        p.sendMessage(FormatUtil.color("&cNo stats found for &f" + args[0] + "&c."));
                        return true;
                    }
                    targetData = found;
                }
                p.sendMessage(FormatUtil.color("&6&l" + targetData.getName() + " Stats"));
                p.sendMessage(FormatUtil.color("&a$ Money: &f$" + FormatUtil.money(targetData.getBalance())));
                p.sendMessage(FormatUtil.color("&e★ Shards: &f" + targetData.getShards()));
                p.sendMessage(FormatUtil.color("&c⚔ Kills: &f" + targetData.getKills() + " &8| &4☠ Deaths: &f" + targetData.getDeaths()));
                p.sendMessage(FormatUtil.color("&b⌚ Playtime: &f" + FormatUtil.playtime(targetData.getPlaytimeSeconds())));
            }
            case "pearl" -> plugin.getPearlStasisManager().handleCommand(p, args);
            default -> {
                return false;
            }
        }
        return true;
    }
}
