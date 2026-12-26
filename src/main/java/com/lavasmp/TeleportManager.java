package com.lavasmp;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class TeleportManager {
    private static class TpaRequest {
        final UUID sender;
        final boolean here;
        final long expiresAt;

        TpaRequest(UUID sender, boolean here, long expiresAt) {
            this.sender = sender;
            this.here = here;
            this.expiresAt = expiresAt;
        }
    }

    private final LavaSMP plugin;
    private final Random random = new Random();
    private final Map<UUID, Long> rtpCooldowns = new HashMap<>();
    private final Map<UUID, TpaRequest> tpaRequests = new HashMap<>();
    private final Set<UUID> activeRtpWarmup = new HashSet<>();

    public TeleportManager(LavaSMP plugin) {
        this.plugin = plugin;
    }

    public void startRtp(Player player) {
        UUID id = player.getUniqueId();
        long cdSec = plugin.getConfig().getLong("rtp-cooldown-seconds", 0);
        if (cdSec > 0) {
            long until = rtpCooldowns.getOrDefault(id, 0L);
            if (System.currentTimeMillis() < until) {
                long left = (until - System.currentTimeMillis()) / 1000L + 1;
                player.sendMessage(FormatUtil.color("&cRTP is on cooldown for &f" + left + "s&c."));
                return;
            }
        }
        if (activeRtpWarmup.contains(id)) {
            player.sendMessage(FormatUtil.color("&cYou already have an RTP in progress!"));
            return;
        }

        int warmup = Math.max(0, plugin.getConfig().getInt("rtp-warmup-seconds", 5));
        Location start = player.getLocation().clone();

        if (warmup == 0) {
            executeRtp(player);
            return;
        }

        activeRtpWarmup.add(id);
        player.sendMessage(FormatUtil.color("&6LavaSMP &8» &eTeleporting in &f" + warmup + "s&e... Don't move!"));

        new BukkitRunnable() {
            int remaining = warmup;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    activeRtpWarmup.remove(id);
                    cancel();
                    return;
                }
                if (player.getLocation().getWorld() != start.getWorld() || player.getLocation().distanceSquared(start) > 1.5) {
                    activeRtpWarmup.remove(id);
                    player.sendMessage(FormatUtil.color("&cRTP cancelled because you moved."));
                    cancel();
                    return;
                }
                remaining--;
                if (remaining <= 0) {
                    activeRtpWarmup.remove(id);
                    executeRtp(player);
                    cancel();
                } else if (remaining <= 3) {
                    player.sendMessage(FormatUtil.color("&eTeleporting in &f" + remaining + "s&e..."));
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void executeRtp(Player player) {
        World world = Bukkit.getWorlds().get(0);
        int radius = Math.max(100, plugin.getConfig().getInt("rtp-radius", 5000));
        Location dest = null;
        for (int attempt = 0; attempt < 25; attempt++) {
            int x = random.nextInt(radius * 2) - radius;
            int z = random.nextInt(radius * 2) - radius;
            Block highest = world.getHighestBlockAt(x, z);
            Material type = highest.getType();
            if (type == Material.WATER || type == Material.LAVA || type == Material.CACTUS || type == Material.MAGMA_BLOCK || type.isAir()) {
                continue;
            }
            dest = new Location(world, x + 0.5, highest.getY() + 1.0, z + 0.5, player.getLocation().getYaw(), player.getLocation().getPitch());
            break;
        }
        if (dest == null) {
            player.sendMessage(FormatUtil.color("&cCould not find a safe RTP location. Try again!"));
            return;
        }
        player.teleport(dest);
        player.sendMessage(FormatUtil.color("&aRandomly teleported to &f" + dest.getBlockX() + ", " + dest.getBlockY() + ", " + dest.getBlockZ() + "&a!"));
        long cdSec = plugin.getConfig().getLong("rtp-cooldown-seconds", 0);
        if (cdSec > 0) {
            rtpCooldowns.put(player.getUniqueId(), System.currentTimeMillis() + cdSec * 1000L);
        }
    }

    public void sendTpa(Player sender, Player target, boolean here) {
        if (sender.getUniqueId().equals(target.getUniqueId())) {
            sender.sendMessage(FormatUtil.color("&cYou cannot send a TPA request to yourself."));
            return;
        }
        tpaRequests.put(target.getUniqueId(), new TpaRequest(sender.getUniqueId(), here, System.currentTimeMillis() + 60_000L));
        sender.sendMessage(FormatUtil.color("&aSent teleport request to &f" + target.getName() + "&a."));
        String desc = here ? "wants you to teleport to them" : "wants to teleport to you";
        target.sendMessage(FormatUtil.color("&6LavaSMP &8» &e" + sender.getName() + " &f" + desc + ". Use &a/tpaccept &for &c/tpadeny&f."));
    }

    public void acceptTpa(Player target) {
        TpaRequest req = tpaRequests.remove(target.getUniqueId());
        if (req == null || System.currentTimeMillis() > req.expiresAt) {
            target.sendMessage(FormatUtil.color("&cYou have no pending teleport requests."));
            return;
        }
        Player sender = Bukkit.getPlayer(req.sender);
        if (sender == null) {
            target.sendMessage(FormatUtil.color("&cThat player is no longer online."));
            return;
        }
        if (req.here) {
            target.teleport(sender.getLocation());
            target.sendMessage(FormatUtil.color("&aTeleported to &f" + sender.getName() + "&a."));
            sender.sendMessage(FormatUtil.color("&a" + target.getName() + " accepted your TPA here request."));
        } else {
            sender.teleport(target.getLocation());
            sender.sendMessage(FormatUtil.color("&aTeleported to &f" + target.getName() + "&a."));
            target.sendMessage(FormatUtil.color("&aAccepted teleport request from &f" + sender.getName() + "&a."));
        }
    }

    public void denyTpa(Player target) {
        TpaRequest req = tpaRequests.remove(target.getUniqueId());
        if (req == null || System.currentTimeMillis() > req.expiresAt) {
            target.sendMessage(FormatUtil.color("&cYou have no pending teleport requests."));
            return;
        }
        Player sender = Bukkit.getPlayer(req.sender);
        target.sendMessage(FormatUtil.color("&eDenied teleport request."));
        if (sender != null) sender.sendMessage(FormatUtil.color("&c" + target.getName() + " denied your teleport request."));
    }
}
