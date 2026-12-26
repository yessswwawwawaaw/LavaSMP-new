package com.lavasmp;

import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerData {
    private final UUID uuid;
    private String name;
    private double balance;
    private int shards;
    private int kills;
    private int deaths;
    private long playtimeSeconds;
    private boolean scoreboardEnabled = true;
    private boolean nightVision = false;
    private boolean phantomsEnabled = true;
    private boolean teamChat = false;
    private String teamName = null;
    private final Map<String, Location> homes = new HashMap<>();
    private Location pearlLocation = null;

    public PlayerData(UUID uuid, String name, double startingBalance) {
        this.uuid = uuid;
        this.name = name;
        this.balance = startingBalance;
    }

    public UUID getUuid() { return uuid; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = Math.max(0, balance); }
    public void addBalance(double amount) { setBalance(this.balance + amount); }
    public boolean takeBalance(double amount) {
        if (amount < 0 || this.balance < amount) return false;
        this.balance -= amount;
        return true;
    }

    public int getShards() { return shards; }
    public void setShards(int shards) { this.shards = Math.max(0, shards); }
    public void addShards(int amount) { setShards(this.shards + amount); }
    public boolean takeShards(int amount) {
        if (amount < 0 || this.shards < amount) return false;
        this.shards -= amount;
        return true;
    }

    public int getKills() { return kills; }
    public void setKills(int kills) { this.kills = Math.max(0, kills); }
    public void addKill() { this.kills++; }

    public int getDeaths() { return deaths; }
    public void setDeaths(int deaths) { this.deaths = Math.max(0, deaths); }
    public void addDeath() { this.deaths++; }

    public long getPlaytimeSeconds() { return playtimeSeconds; }
    public void setPlaytimeSeconds(long playtimeSeconds) { this.playtimeSeconds = Math.max(0, playtimeSeconds); }
    public void addPlaytimeSeconds(long delta) { this.playtimeSeconds += Math.max(0, delta); }

    public boolean isScoreboardEnabled() { return scoreboardEnabled; }
    public void setScoreboardEnabled(boolean scoreboardEnabled) { this.scoreboardEnabled = scoreboardEnabled; }

    public boolean isNightVision() { return nightVision; }
    public void setNightVision(boolean nightVision) { this.nightVision = nightVision; }

    public boolean isPhantomsEnabled() { return phantomsEnabled; }
    public void setPhantomsEnabled(boolean phantomsEnabled) { this.phantomsEnabled = phantomsEnabled; }

    public boolean isTeamChat() { return teamChat; }
    public void setTeamChat(boolean teamChat) { this.teamChat = teamChat; }

    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }

    public Map<String, Location> getHomes() { return homes; }

    public Location getPearlLocation() { return pearlLocation; }
    public void setPearlLocation(Location pearlLocation) { this.pearlLocation = pearlLocation; }
}
