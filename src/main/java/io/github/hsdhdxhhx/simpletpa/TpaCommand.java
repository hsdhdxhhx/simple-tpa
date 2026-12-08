package io.github.hsdhdxhhx.simpletpa;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class TpaCommand implements CommandExecutor, TabCompleter {
    private final SimpleTPAPlugin plugin;
    private final TpaManager tpaManager;

    public TpaCommand(SimpleTPAPlugin plugin, TpaManager tpaManager) {
        this.plugin = plugin;
        this.tpaManager = tpaManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);

        if (name.equals("simpletpa")) {
            return handleAdminCommand(sender, args);
        }

        if (!(sender instanceof Player player)) {
            plugin.sendMessage(sender, "player-only");
            return true;
        }

        switch (name) {
            case "tpa" -> {
                if (!player.hasPermission("simpletpa.tpa")) {
                    plugin.sendMessage(player, "no-permission");
                    return true;
                }
                if (args.length < 1) {
                    plugin.sendMessage(player, "usage-tpa");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null) {
                    plugin.sendMessage(player, "player-not-found",
                            Placeholder.unparsed("player", args[0]));
                    return true;
                }
                tpaManager.sendRequest(player, target, TpaType.TPA);
                return true;
            }
            case "tpahere" -> {
                if (!player.hasPermission("simpletpa.tpahere")) {
                    plugin.sendMessage(player, "no-permission");
                    return true;
                }
                if (args.length < 1) {
                    plugin.sendMessage(player, "usage-tpahere");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null) {
                    plugin.sendMessage(player, "player-not-found",
                            Placeholder.unparsed("player", args[0]));
                    return true;
                }
                tpaManager.sendRequest(player, target, TpaType.TPA_HERE);
                return true;
            }
            case "tpaccept" -> {
                if (!player.hasPermission("simpletpa.accept")) {
                    plugin.sendMessage(player, "no-permission");
                    return true;
                }
                String requesterName = args.length >= 1 ? args[0] : null;
                tpaManager.acceptRequest(player, requesterName);
                return true;
            }
            case "tpdeny" -> {
                if (!player.hasPermission("simpletpa.deny")) {
                    plugin.sendMessage(player, "no-permission");
                    return true;
                }
                String requesterName = args.length >= 1 ? args[0] : null;
                tpaManager.denyRequest(player, requesterName);
                return true;
            }
            case "tpatoggle" -> {
                if (!player.hasPermission("simpletpa.toggle")) {
                    plugin.sendMessage(player, "no-permission");
                    return true;
                }
                tpaManager.toggleRequests(player);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private boolean handleAdminCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("simpletpa.admin")) {
            plugin.sendMessage(sender, "no-permission");
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reloadPluginConfig();
            plugin.sendMessage(sender, "reloaded");
            return true;
        }
        plugin.sendMessage(sender, "usage-simpletpa");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return Collections.emptyList();
        }

        String name = command.getName().toLowerCase(Locale.ROOT);
        String prefix = args[0].toLowerCase(Locale.ROOT);

        if (name.equals("simpletpa")) {
            if (sender.hasPermission("simpletpa.admin") && "reload".startsWith(prefix)) {
                return List.of("reload");
            }
            return Collections.emptyList();
        }

        if (!(sender instanceof Player player)) {
            return Collections.emptyList();
        }

        switch (name) {
            case "tpa", "tpahere" -> {
                return filterOnlinePlayers(player, prefix);
            }
            case "tpaccept", "tpdeny" -> {
                Set<String> candidates = new LinkedHashSet<>();
                for (String pendingName : tpaManager.getPendingRequesterNames(player.getUniqueId())) {
                    if (pendingName.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                        candidates.add(pendingName);
                    }
                }
                if (candidates.isEmpty()) {
                    candidates.addAll(filterOnlinePlayers(player, prefix));
                }
                return new ArrayList<>(candidates);
            }
            default -> {
                return Collections.emptyList();
            }
        }
    }

    private List<String> filterOnlinePlayers(Player exclude, String prefix) {
        List<String> matches = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getUniqueId().equals(exclude.getUniqueId())) {
                continue;
            }
            if (!exclude.canSee(online)) {
                continue;
            }
            if (online.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                matches.add(online.getName());
            }
        }
        Collections.sort(matches, String.CASE_INSENSITIVE_ORDER);
        return matches;
    }
}
