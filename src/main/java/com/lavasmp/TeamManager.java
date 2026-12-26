package com.lavasmp;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

public class TeamManager {
    public static class Team {
        public final String name;
        public final UUID owner;
        public final Set<UUID> members = new LinkedHashSet<>();

        public Team(String name, UUID owner) {
            this.name = name;
            this.owner = owner;
            this.members.add(owner);
        }
    }

    private final LavaSMP plugin;
    private final Map<String, Team> teams = new LinkedHashMap<>();
    private final Map<UUID, String> invites = new HashMap<>();

    public TeamManager(LavaSMP plugin) {
        this.plugin = plugin;
    }

    public Map<String, Team> getTeams() {
        return teams;
    }

    public Team getTeamByPlayer(UUID uuid) {
        PlayerData data = plugin.getDataManager().getExistingPlayer(uuid);
        if (data == null || data.getTeamName() == null) return null;
        return teams.get(data.getTeamName().toLowerCase());
    }

    public void handleCommand(Player player, String[] args) {
        if (args.length == 0) {
            player.sendMessage(FormatUtil.color("&6LavaSMP &8» &7Usage: &f/team <create|invite|join|leave|chat|info>"));
            return;
        }
        String sub = args[0].toLowerCase();
        PlayerData data = plugin.getDataManager().getPlayer(player.getUniqueId(), player.getName());

        switch (sub) {
            case "create" -> {
                if (args.length < 2) {
                    player.sendMessage(FormatUtil.color("&cUsage: /team create <name>"));
                    return;
                }
                if (data.getTeamName() != null) {
                    player.sendMessage(FormatUtil.color("&cYou are already in a team! Use /team leave first."));
                    return;
                }
                String name = args[1].replaceAll("[^a-zA-Z0-9_]", "");
                if (name.length() < 2 || name.length() > 16) {
                    player.sendMessage(FormatUtil.color("&cTeam name must be 2-16 alphanumeric characters."));
                    return;
                }
                if (teams.containsKey(name.toLowerCase())) {
                    player.sendMessage(FormatUtil.color("&cA team with that name already exists."));
                    return;
                }
                Team team = new Team(name, player.getUniqueId());
                teams.put(name.toLowerCase(), team);
                data.setTeamName(name);
                plugin.getDataManager().saveTeams();
                plugin.getDataManager().savePlayers();
                player.sendMessage(FormatUtil.color("&aCreated team &f" + name + "&a!"));
            }
            case "invite" -> {
                Team team = getTeamByPlayer(player.getUniqueId());
                if (team == null) {
                    player.sendMessage(FormatUtil.color("&cYou are not in a team."));
                    return;
                }
                if (args.length < 2) {
                    player.sendMessage(FormatUtil.color("&cUsage: /team invite <player>"));
                    return;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    player.sendMessage(FormatUtil.color("&cPlayer not found or offline."));
                    return;
                }
                invites.put(target.getUniqueId(), team.name);
                player.sendMessage(FormatUtil.color("&aInvited &f" + target.getName() + " &ato &f" + team.name + "&a."));
                target.sendMessage(FormatUtil.color("&6LavaSMP &8» &e" + player.getName() + " &finvited you to join team &6" + team.name + "&f! Use &a/team join " + team.name));
            }
            case "join" -> {
                if (data.getTeamName() != null) {
                    player.sendMessage(FormatUtil.color("&cYou are already in a team! Use /team leave first."));
                    return;
                }
                String invited = invites.get(player.getUniqueId());
                String requested = args.length >= 2 ? args[1] : invited;
                if (requested == null || invited == null || !invited.equalsIgnoreCase(requested)) {
                    player.sendMessage(FormatUtil.color("&cYou do not have an invite to that team."));
                    return;
                }
                Team team = teams.get(requested.toLowerCase());
                if (team == null) {
                    player.sendMessage(FormatUtil.color("&cThat team no longer exists."));
                    return;
                }
                team.members.add(player.getUniqueId());
                data.setTeamName(team.name);
                invites.remove(player.getUniqueId());
                plugin.getDataManager().saveTeams();
                plugin.getDataManager().savePlayers();
                broadcast(team, "&a" + player.getName() + " joined the team!");
            }
            case "leave" -> {
                Team team = getTeamByPlayer(player.getUniqueId());
                if (team == null) {
                    player.sendMessage(FormatUtil.color("&cYou are not in a team."));
                    return;
                }
                team.members.remove(player.getUniqueId());
                data.setTeamName(null);
                data.setTeamChat(false);
                if (team.members.isEmpty() || team.owner.equals(player.getUniqueId())) {
                    for (UUID m : new ArrayList<>(team.members)) {
                        PlayerData md = plugin.getDataManager().getExistingPlayer(m);
                        if (md != null) {
                            md.setTeamName(null);
                            md.setTeamChat(false);
                        }
                        Player mp = Bukkit.getPlayer(m);
                        if (mp != null) mp.sendMessage(FormatUtil.color("&cYour team &f" + team.name + " &cwas disbanded."));
                    }
                    teams.remove(team.name.toLowerCase());
                } else {
                    broadcast(team, "&e" + player.getName() + " left the team.");
                }
                plugin.getDataManager().saveTeams();
                plugin.getDataManager().savePlayers();
                player.sendMessage(FormatUtil.color("&eYou left your team."));
            }
            case "chat" -> {
                Team team = getTeamByPlayer(player.getUniqueId());
                if (team == null) {
                    player.sendMessage(FormatUtil.color("&cYou are not in a team."));
                    return;
                }
                if (args.length > 1) {
                    String msg = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                    broadcast(team, "&b[Team] &f" + player.getName() + ": &7" + msg);
                } else {
                    boolean next = !data.isTeamChat();
                    data.setTeamChat(next);
                    player.sendMessage(FormatUtil.color("&bTeam chat " + (next ? "&aENABLED" : "&cDISABLED")));
                }
            }
            case "info" -> {
                Team team = getTeamByPlayer(player.getUniqueId());
                if (team == null) {
                    player.sendMessage(FormatUtil.color("&cYou are not in a team."));
                    return;
                }
                StringBuilder members = new StringBuilder();
                for (UUID u : team.members) {
                    PlayerData md = plugin.getDataManager().getExistingPlayer(u);
                    String n = md != null ? md.getName() : u.toString();
                    if (!members.isEmpty()) members.append(", ");
                    members.append(n);
                }
                player.sendMessage(FormatUtil.color("&6Team: &f" + team.name));
                player.sendMessage(FormatUtil.color("&7Members (" + team.members.size() + "): &f" + members));
            }
            default -> player.sendMessage(FormatUtil.color("&6LavaSMP &8» &7Usage: &f/team <create|invite|join|leave|chat|info>"));
        }
    }

    public void broadcast(Team team, String message) {
        String colored = FormatUtil.color(message);
        for (UUID u : team.members) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) p.sendMessage(colored);
        }
    }
}
