package com.lavasmp;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class DataManager {
    private final LavaSMP plugin;
    private final File playersFile;
    private final File warpsFile;
    private final File teamsFile;
    private final File ahFile;
    private final File ordersFile;

    private final Map<UUID, PlayerData> players = new HashMap<>();
    private final Map<String, Location> warps = new LinkedHashMap<>();
    private Location spawnLocation;

    public DataManager(LavaSMP plugin) {
        this.plugin = plugin;
        File dir = plugin.getDataFolder();
        if (!dir.exists()) dir.mkdirs();
        this.playersFile = new File(dir, "players.yml");
        this.warpsFile = new File(dir, "warps.yml");
        this.teamsFile = new File(dir, "teams.yml");
        this.ahFile = new File(dir, "auctions.yml");
        this.ordersFile = new File(dir, "orders.yml");
    }

    public PlayerData getPlayer(UUID uuid, String name) {
        PlayerData data = players.get(uuid);
        if (data == null) {
            double start = plugin.getConfig().getDouble("starting-balance", 1000.0);
            data = new PlayerData(uuid, name != null ? name : "Unknown", start);
            players.put(uuid, data);
        } else if (name != null && !name.isEmpty()) {
            data.setName(name);
        }
        return data;
    }

    public PlayerData getExistingPlayer(UUID uuid) {
        return players.get(uuid);
    }

    public Collection<PlayerData> getAllPlayers() {
        return players.values();
    }

    public Map<String, Location> getWarps() {
        return warps;
    }

    public Location getSpawn() {
        if (spawnLocation != null) return spawnLocation.clone();
        World w = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
        return w != null ? w.getSpawnLocation() : null;
    }

    public void setSpawn(Location loc) {
        this.spawnLocation = loc.clone();
        saveWarps();
    }

    public void setWarp(String name, Location loc) {
        warps.put(name.toLowerCase(), loc.clone());
        saveWarps();
    }

    public Location getWarp(String name) {
        Location loc = warps.get(name.toLowerCase());
        return loc != null ? loc.clone() : null;
    }

    public void loadAll() {
        loadPlayers();
        loadWarps();
        loadTeams();
        loadAuctions();
        loadOrders();
    }

    public void saveAll() {
        savePlayers();
        saveWarps();
        saveTeams();
        saveAuctions();
        saveOrders();
    }

    private void loadPlayers() {
        if (!playersFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(playersFile);
        for (String key : cfg.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                ConfigurationSection sec = cfg.getConfigurationSection(key);
                if (sec == null) continue;
                PlayerData d = new PlayerData(uuid, sec.getString("name", "Unknown"), 0);
                d.setBalance(sec.getDouble("balance", 0));
                d.setShards(sec.getInt("shards", 0));
                d.setKills(sec.getInt("kills", 0));
                d.setDeaths(sec.getInt("deaths", 0));
                d.setPlaytimeSeconds(sec.getLong("playtime", 0));
                d.setScoreboardEnabled(sec.getBoolean("scoreboard", true));
                d.setNightVision(sec.getBoolean("nv", false));
                d.setPhantomsEnabled(sec.getBoolean("phantoms", true));
                d.setTeamName(sec.getString("team", null));
                ConfigurationSection homesSec = sec.getConfigurationSection("homes");
                if (homesSec != null) {
                    for (String hName : homesSec.getKeys(false)) {
                        Location loc = readLocation(homesSec.getConfigurationSection(hName));
                        if (loc != null) d.getHomes().put(hName.toLowerCase(), loc);
                    }
                }
                ConfigurationSection pearlSec = sec.getConfigurationSection("pearl");
                if (pearlSec != null) {
                    d.setPearlLocation(readLocation(pearlSec));
                }
                players.put(uuid, d);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public void savePlayers() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (PlayerData d : players.values()) {
            String path = d.getUuid().toString();
            cfg.set(path + ".name", d.getName());
            cfg.set(path + ".balance", d.getBalance());
            cfg.set(path + ".shards", d.getShards());
            cfg.set(path + ".kills", d.getKills());
            cfg.set(path + ".deaths", d.getDeaths());
            cfg.set(path + ".playtime", d.getPlaytimeSeconds());
            cfg.set(path + ".scoreboard", d.isScoreboardEnabled());
            cfg.set(path + ".nv", d.isNightVision());
            cfg.set(path + ".phantoms", d.isPhantomsEnabled());
            cfg.set(path + ".team", d.getTeamName());
            for (Map.Entry<String, Location> e : d.getHomes().entrySet()) {
                writeLocation(cfg, path + ".homes." + e.getKey(), e.getValue());
            }
            if (d.getPearlLocation() != null) {
                writeLocation(cfg, path + ".pearl", d.getPearlLocation());
            }
        }
        saveYaml(cfg, playersFile);
    }

    private void loadWarps() {
        if (!warpsFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(warpsFile);
        if (cfg.isConfigurationSection("spawn")) {
            spawnLocation = readLocation(cfg.getConfigurationSection("spawn"));
        }
        ConfigurationSection wSec = cfg.getConfigurationSection("warps");
        if (wSec != null) {
            for (String k : wSec.getKeys(false)) {
                Location loc = readLocation(wSec.getConfigurationSection(k));
                if (loc != null) warps.put(k.toLowerCase(), loc);
            }
        }
    }

    public void saveWarps() {
        YamlConfiguration cfg = new YamlConfiguration();
        if (spawnLocation != null) writeLocation(cfg, "spawn", spawnLocation);
        for (Map.Entry<String, Location> e : warps.entrySet()) {
            writeLocation(cfg, "warps." + e.getKey(), e.getValue());
        }
        saveYaml(cfg, warpsFile);
    }

    private void loadTeams() {
        if (!teamsFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(teamsFile);
        Map<String, TeamManager.Team> map = plugin.getTeamManager().getTeams();
        map.clear();
        for (String name : cfg.getKeys(false)) {
            ConfigurationSection sec = cfg.getConfigurationSection(name);
            if (sec == null) continue;
            String ownerRaw = sec.getString("owner");
            if (ownerRaw == null) continue;
            try {
                UUID owner = UUID.fromString(ownerRaw);
                TeamManager.Team team = new TeamManager.Team(name, owner);
                for (String m : sec.getStringList("members")) {
                    team.members.add(UUID.fromString(m));
                }
                map.put(name.toLowerCase(), team);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public void saveTeams() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (TeamManager.Team team : plugin.getTeamManager().getTeams().values()) {
            String path = team.name;
            cfg.set(path + ".owner", team.owner.toString());
            List<String> members = new ArrayList<>();
            for (UUID u : team.members) members.add(u.toString());
            cfg.set(path + ".members", members);
        }
        saveYaml(cfg, teamsFile);
    }

    private void loadAuctions() {
        if (!ahFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(ahFile);
        List<AuctionManager.Listing> list = plugin.getAuctionManager().getListings();
        list.clear();
        for (String id : cfg.getKeys(false)) {
            ConfigurationSection sec = cfg.getConfigurationSection(id);
            if (sec == null) continue;
            try {
                UUID seller = UUID.fromString(sec.getString("seller", ""));
                String sellerName = sec.getString("sellerName", "Unknown");
                double price = sec.getDouble("price", 0);
                ItemStack item = sec.getItemStack("item");
                if (item != null && price > 0) {
                    list.add(new AuctionManager.Listing(id, seller, sellerName, item, price));
                }
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public void saveAuctions() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (AuctionManager.Listing l : plugin.getAuctionManager().getListings()) {
            cfg.set(l.id + ".seller", l.seller.toString());
            cfg.set(l.id + ".sellerName", l.sellerName);
            cfg.set(l.id + ".price", l.price);
            cfg.set(l.id + ".item", l.item);
        }
        saveYaml(cfg, ahFile);
    }

    private void loadOrders() {
        if (!ordersFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(ordersFile);
        List<OrderManager.Order> list = plugin.getOrderManager().getOrders();
        list.clear();
        for (String id : cfg.getKeys(false)) {
            ConfigurationSection sec = cfg.getConfigurationSection(id);
            if (sec == null) continue;
            try {
                UUID buyer = UUID.fromString(sec.getString("buyer", ""));
                String buyerName = sec.getString("buyerName", "Unknown");
                Material mat = Material.matchMaterial(sec.getString("material", ""));
                int amount = sec.getInt("amount", 0);
                double priceEach = sec.getDouble("priceEach", 0);
                if (mat != null && amount > 0 && priceEach > 0) {
                    list.add(new OrderManager.Order(id, buyer, buyerName, mat, amount, priceEach));
                }
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public void saveOrders() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (OrderManager.Order o : plugin.getOrderManager().getOrders()) {
            cfg.set(o.id + ".buyer", o.buyer.toString());
            cfg.set(o.id + ".buyerName", o.buyerName);
            cfg.set(o.id + ".material", o.material.name());
            cfg.set(o.id + ".amount", o.remainingAmount);
            cfg.set(o.id + ".priceEach", o.priceEach);
        }
        saveYaml(cfg, ordersFile);
    }

    private void writeLocation(YamlConfiguration cfg, String path, Location loc) {
        if (loc == null || loc.getWorld() == null) return;
        cfg.set(path + ".world", loc.getWorld().getName());
        cfg.set(path + ".x", loc.getX());
        cfg.set(path + ".y", loc.getY());
        cfg.set(path + ".z", loc.getZ());
        cfg.set(path + ".yaw", loc.getYaw());
        cfg.set(path + ".pitch", loc.getPitch());
    }

    private Location readLocation(ConfigurationSection sec) {
        if (sec == null) return null;
        String wName = sec.getString("world");
        if (wName == null) return null;
        World w = Bukkit.getWorld(wName);
        if (w == null) return null;
        return new Location(w,
                sec.getDouble("x"),
                sec.getDouble("y"),
                sec.getDouble("z"),
                (float) sec.getDouble("yaw"),
                (float) sec.getDouble("pitch"));
    }

    private void saveYaml(YamlConfiguration cfg, File file) {
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save " + file.getName() + ": " + e.getMessage());
        }
    }
}
