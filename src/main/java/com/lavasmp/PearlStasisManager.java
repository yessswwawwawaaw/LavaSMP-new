package com.lavasmp;

import org.bukkit.Location;
import org.bukkit.entity.Player;

public class PearlStasisManager {
    private final LavaSMP plugin;

    public PearlStasisManager(LavaSMP plugin) {
        this.plugin = plugin;
    }

    public void handleCommand(Player player, String[] args) {
        PlayerData data = plugin.getDataManager().getPlayer(player.getUniqueId(), player.getName());
        String sub = args.length == 0 ? "status" : args[0].toLowerCase();

        switch (sub) {
            case "save" -> {
                data.setPearlLocation(player.getLocation().clone());
                plugin.getDataManager().savePlayers();
                Location loc = data.getPearlLocation();
                player.sendMessage(FormatUtil.color("&dPearl Stasis &8» &aSaved location at &f"
                        + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()
                        + " &7(" + loc.getWorld().getName() + ")&a."));
            }
            case "pull" -> {
                Location loc = data.getPearlLocation();
                if (loc == null || loc.getWorld() == null) {
                    player.sendMessage(FormatUtil.color("&dPearl Stasis &8» &cNo saved pearl location! Use &f/pearl save"));
                    return;
                }
                player.teleport(loc);
                player.sendMessage(FormatUtil.color("&dPearl Stasis &8» &aPulled to your saved stasis location!"));
            }
            case "clear" -> {
                data.setPearlLocation(null);
                plugin.getDataManager().savePlayers();
                player.sendMessage(FormatUtil.color("&dPearl Stasis &8» &eCleared your saved stasis location."));
            }
            default -> {
                Location loc = data.getPearlLocation();
                if (loc == null || loc.getWorld() == null) {
                    player.sendMessage(FormatUtil.color("&dPearl Stasis &8» &7Status: &cNone saved. &7Use /pearl <save|pull|clear|status>"));
                } else {
                    player.sendMessage(FormatUtil.color("&dPearl Stasis &8» &7Saved: &f"
                            + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()
                            + " &7(" + loc.getWorld().getName() + ")"));
                }
            }
        }
    }
}
