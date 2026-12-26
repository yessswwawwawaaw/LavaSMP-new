package com.lavasmp;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public class LavaSMP extends JavaPlugin {
    private DataManager dataManager;
    private KeyallManager keyallManager;
    private ScoreboardManager scoreboardManager;
    private TeamManager teamManager;
    private TeleportManager teleportManager;
    private PearlStasisManager pearlStasisManager;
    private ShopGUI shopGUI;
    private AuctionManager auctionManager;
    private OrderManager orderManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.teamManager = new TeamManager(this);
        this.auctionManager = new AuctionManager(this);
        this.orderManager = new OrderManager(this);
        this.dataManager = new DataManager(this);
        this.keyallManager = new KeyallManager(this);
        this.scoreboardManager = new ScoreboardManager(this);
        this.teleportManager = new TeleportManager(this);
        this.pearlStasisManager = new PearlStasisManager(this);
        this.shopGUI = new ShopGUI(this);

        this.dataManager.loadAll();

        Commands executor = new Commands(this);
        List<String> cmds = List.of(
                "scoreboard", "bal", "baltop", "pay", "shop", "sell", "shardshop",
                "ah", "ahsell", "orders",
                "rtp", "sethome", "home", "delhome", "tpa", "tpahere", "tpaccept", "tpadeny",
                "spawn", "warp", "afk",
                "team", "nv", "phantom", "settings", "stats", "pearl",
                "lavagive", "setspawn", "setwarp"
        );
        for (String name : cmds) {
            PluginCommand pc = getCommand(name);
            if (pc != null) pc.setExecutor(executor);
        }

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);

        // 1-second tick for playtime, keyall countdown, and sidebar scoreboard updates
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                dataManager.getPlayer(p.getUniqueId(), p.getName()).addPlaytimeSeconds(1);
            }
            keyallManager.tick();
            scoreboardManager.updateAll();
        }, 20L, 20L);

        // Periodic auto-save every 5 minutes
        Bukkit.getScheduler().runTaskTimer(this, () -> dataManager.saveAll(), 6000L, 6000L);

        getLogger().info("LavaSMP v" + getDescription().getVersion() + " enabled!");
    }

    @Override
    public void onDisable() {
        if (dataManager != null) {
            dataManager.saveAll();
        }
        getLogger().info("LavaSMP disabled and data saved.");
    }

    public DataManager getDataManager() { return dataManager; }
    public KeyallManager getKeyallManager() { return keyallManager; }
    public ScoreboardManager getScoreboardManager() { return scoreboardManager; }
    public TeamManager getTeamManager() { return teamManager; }
    public TeleportManager getTeleportManager() { return teleportManager; }
    public PearlStasisManager getPearlStasisManager() { return pearlStasisManager; }
    public ShopGUI getShopGUI() { return shopGUI; }
    public AuctionManager getAuctionManager() { return auctionManager; }
    public OrderManager getOrderManager() { return orderManager; }
}
