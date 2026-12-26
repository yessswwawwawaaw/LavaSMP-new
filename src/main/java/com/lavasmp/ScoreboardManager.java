package com.lavasmp;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.ArrayList;
import java.util.List;

public class ScoreboardManager {
    private final LavaSMP plugin;

    public ScoreboardManager(LavaSMP plugin) {
        this.plugin = plugin;
    }

    public void update(Player player) {
        PlayerData data = plugin.getDataManager().getPlayer(player.getUniqueId(), player.getName());
        if (!data.isScoreboardEnabled()) {
            Scoreboard main = Bukkit.getScoreboardManager().getMainScoreboard();
            if (player.getScoreboard() != main) {
                player.setScoreboard(main);
            }
            return;
        }

        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective obj = board.registerNewObjective("lavasmp", Criteria.DUMMY, FormatUtil.component("&6&lLavaSMP"));
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        String region = plugin.getConfig().getString("server-region", "NA West");
        long keyall = plugin.getKeyallManager().getSecondsRemaining();

        List<String> lines = new ArrayList<>();
        lines.add(FormatUtil.color("&7&m------------------"));
        lines.add(FormatUtil.color("&a$ &fMoney: &a$" + FormatUtil.money(data.getBalance())));
        lines.add(FormatUtil.color("&e★ &fShards: &e" + FormatUtil.money(data.getShards())));
        lines.add(FormatUtil.color("&c⚔ &fKills: &c" + data.getKills()));
        lines.add(FormatUtil.color("&4☠ &fDeaths: &4" + data.getDeaths()));
        lines.add(FormatUtil.color("&6⏳ &fKeyall: &6" + FormatUtil.countdown(keyall)));
        lines.add(FormatUtil.color("&b⌚ &fPlaytime: &b" + FormatUtil.playtime(data.getPlaytimeSeconds())));
        lines.add(FormatUtil.color("&7 "));
        lines.add(FormatUtil.color("&7Region: &f" + region));
        lines.add(FormatUtil.color("&7&m------------------&r"));

        int score = lines.size();
        for (String line : lines) {
            obj.getScore(line).setScore(score--);
        }

        player.setScoreboard(board);
    }

    public void updateAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            update(p);
        }
    }
}
