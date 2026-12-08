package io.github.hsdhdxhhx.simpletpa;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class TpaManager {
    private static final String PERMISSION_BYPASS_WARMUP = "simpletpa.bypass.warmup";
    private static final String PERMISSION_BYPASS_COOLDOWN = "simpletpa.bypass.cooldown";

    private final SimpleTPAPlugin plugin;
    private final Map<UUID, LinkedHashMap<UUID, TpaRequest>> pendingByTarget = new HashMap<>();
    private final Map<UUID, PendingTeleport> activeWarmups = new HashMap<>();
    private final Map<UUID, Long> cooldownExpiryMillis = new HashMap<>();
    private final Set<UUID> toggledOff = new HashSet<>();

    public TpaManager(SimpleTPAPlugin plugin) {
        this.plugin = plugin;
    }

    public void sendRequest(Player requester, Player target, TpaType type) {
        if (requester.getUniqueId().equals(target.getUniqueId())) {
            plugin.sendMessage(requester, "cannot-target-self");
            return;
        }

        if (toggledOff.contains(target.getUniqueId())) {
            plugin.sendMessage(requester, "target-toggled-off",
                    Placeholder.unparsed("player", target.getName()));
            return;
        }

        if (!requester.hasPermission(PERMISSION_BYPASS_COOLDOWN)) {
            long remainingSeconds = getRemainingCooldownSeconds(requester.getUniqueId());
            if (remainingSeconds > 0) {
                plugin.sendMessage(requester, "cooldown-active",
                        Placeholder.unparsed("seconds", String.valueOf(remainingSeconds)));
                return;
            }
        }

        LinkedHashMap<UUID, TpaRequest> targetRequests =
                pendingByTarget.computeIfAbsent(target.getUniqueId(), id -> new LinkedHashMap<>());

        if (targetRequests.containsKey(requester.getUniqueId())) {
            plugin.sendMessage(requester, "already-pending",
                    Placeholder.unparsed("player", target.getName()));
            return;
        }

        TpaRequest request = new TpaRequest(
                requester.getUniqueId(),
                requester.getName(),
                target.getUniqueId(),
                target.getName(),
                type
        );
        targetRequests.put(requester.getUniqueId(), request);

        int timeoutSeconds = plugin.getRequestTimeoutSeconds();
        if (timeoutSeconds > 0) {
            BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> expireRequest(request), timeoutSeconds * 20L);
            request.setExpiryTask(task);
        }

        if (type == TpaType.TPA) {
            plugin.sendMessage(requester, "tpa-sent",
                    Placeholder.unparsed("player", target.getName()),
                    Placeholder.unparsed("seconds", String.valueOf(timeoutSeconds)));
            plugin.sendMessage(target, "tpa-received",
                    Placeholder.unparsed("player", requester.getName()));
        } else {
            plugin.sendMessage(requester, "tpahere-sent",
                    Placeholder.unparsed("player", target.getName()),
                    Placeholder.unparsed("seconds", String.valueOf(timeoutSeconds)));
            plugin.sendMessage(target, "tpahere-received",
                    Placeholder.unparsed("player", requester.getName()));
        }
    }

    public void acceptRequest(Player target, String requesterNameArg) {
        TpaRequest request = popRequest(target, requesterNameArg);
        if (request == null) {
            return;
        }

        Player requester = Bukkit.getPlayer(request.getRequesterId());
        if (requester == null || !requester.isOnline()) {
            plugin.sendMessage(target, "player-not-found",
                    Placeholder.unparsed("player", request.getRequesterName()));
            return;
        }

        plugin.sendMessage(target, "request-accepted-target",
                Placeholder.unparsed("player", requester.getName()));
        plugin.sendMessage(requester, "request-accepted-sender",
                Placeholder.unparsed("player", target.getName()));

        Player traveler = request.getType() == TpaType.TPA ? requester : target;
        Player destination = request.getType() == TpaType.TPA ? target : requester;

        startTeleport(traveler, destination, requester.getUniqueId());
    }

    public void denyRequest(Player target, String requesterNameArg) {
        TpaRequest request = popRequest(target, requesterNameArg);
        if (request == null) {
            return;
        }

        plugin.sendMessage(target, "request-denied-target",
                Placeholder.unparsed("player", request.getRequesterName()));

        Player requester = Bukkit.getPlayer(request.getRequesterId());
        if (requester != null && requester.isOnline()) {
            plugin.sendMessage(requester, "request-denied-sender",
                    Placeholder.unparsed("player", target.getName()));
        }
    }

    public void toggleRequests(Player player) {
        UUID playerId = player.getUniqueId();
        if (toggledOff.remove(playerId)) {
            plugin.sendMessage(player, "toggle-enabled");
        } else {
            toggledOff.add(playerId);
            plugin.sendMessage(player, "toggle-disabled");
        }
    }

    public boolean hasActiveWarmup(UUID playerId) {
        return activeWarmups.containsKey(playerId);
    }

    public void cancelWarmup(UUID travelerId, String reasonKey) {
        PendingTeleport pending = activeWarmups.remove(travelerId);
        if (pending == null) {
            return;
        }
        pending.cancel();
        Player traveler = Bukkit.getPlayer(travelerId);
        if (traveler != null && traveler.isOnline()) {
            plugin.sendMessage(traveler, reasonKey);
        }
    }

    public void handleQuit(Player player) {
        UUID playerId = player.getUniqueId();

        PendingTeleport ownWarmup = activeWarmups.remove(playerId);
        if (ownWarmup != null) {
            ownWarmup.cancel();
        }

        Iterator<Map.Entry<UUID, PendingTeleport>> warmupIt = activeWarmups.entrySet().iterator();
        while (warmupIt.hasNext()) {
            PendingTeleport pending = warmupIt.next().getValue();
            if (pending.getDestinationId().equals(playerId)) {
                warmupIt.remove();
                pending.cancel();
                Player traveler = Bukkit.getPlayer(pending.getTravelerId());
                if (traveler != null && traveler.isOnline()) {
                    plugin.sendMessage(traveler, "warmup-cancelled-offline");
                }
            }
        }

        LinkedHashMap<UUID, TpaRequest> incoming = pendingByTarget.remove(playerId);
        if (incoming != null) {
            for (TpaRequest request : incoming.values()) {
                request.cancelExpiryTask();
            }
        }

        Iterator<Map.Entry<UUID, LinkedHashMap<UUID, TpaRequest>>> targetIt = pendingByTarget.entrySet().iterator();
        while (targetIt.hasNext()) {
            LinkedHashMap<UUID, TpaRequest> requests = targetIt.next().getValue();
            TpaRequest removed = requests.remove(playerId);
            if (removed != null) {
                removed.cancelExpiryTask();
            }
            if (requests.isEmpty()) {
                targetIt.remove();
            }
        }
    }

    public List<String> getPendingRequesterNames(UUID targetId) {
        LinkedHashMap<UUID, TpaRequest> requests = pendingByTarget.get(targetId);
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }
        List<String> names = new ArrayList<>(requests.size());
        for (TpaRequest request : requests.values()) {
            names.add(request.getRequesterName());
        }
        return names;
    }

    public void shutdown() {
        for (LinkedHashMap<UUID, TpaRequest> requests : pendingByTarget.values()) {
            for (TpaRequest request : requests.values()) {
                request.cancelExpiryTask();
            }
        }
        pendingByTarget.clear();

        for (PendingTeleport pending : activeWarmups.values()) {
            pending.cancel();
        }
        activeWarmups.clear();
        cooldownExpiryMillis.clear();
        toggledOff.clear();
    }

    private void startTeleport(Player traveler, Player destination, UUID requesterId) {
        PendingTeleport existing = activeWarmups.remove(traveler.getUniqueId());
        if (existing != null) {
            existing.cancel();
        }

        int warmupSeconds = plugin.getWarmupSeconds();
        if (warmupSeconds <= 0 || traveler.hasPermission(PERMISSION_BYPASS_WARMUP)) {
            executeTeleport(traveler, destination, requesterId);
            return;
        }

        plugin.sendMessage(traveler, "warmup-started",
                Placeholder.unparsed("seconds", String.valueOf(warmupSeconds)));

        UUID travelerId = traveler.getUniqueId();
        UUID destinationId = destination.getUniqueId();

        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            PendingTeleport finished = activeWarmups.remove(travelerId);
            if (finished == null) {
                return;
            }
            Player currentTraveler = Bukkit.getPlayer(travelerId);
            Player currentDestination = Bukkit.getPlayer(destinationId);
            if (currentTraveler == null || !currentTraveler.isOnline()) {
                return;
            }
            if (currentDestination == null || !currentDestination.isOnline()) {
                plugin.sendMessage(currentTraveler, "warmup-cancelled-offline");
                return;
            }
            executeTeleport(currentTraveler, currentDestination, requesterId);
        }, warmupSeconds * 20L);

        activeWarmups.put(travelerId, new PendingTeleport(travelerId, destinationId, requesterId, task));
    }

    private void executeTeleport(Player traveler, Player destination, UUID requesterId) {
        traveler.teleportAsync(destination.getLocation()).thenAccept(success -> {
            if (Boolean.TRUE.equals(success) && traveler.isOnline()) {
                plugin.sendMessage(traveler, "teleport-complete",
                        Placeholder.unparsed("player", destination.getName()));
            }
        });

        int cooldownSeconds = plugin.getCooldownSeconds();
        if (cooldownSeconds > 0) {
            cooldownExpiryMillis.put(requesterId, System.currentTimeMillis() + (cooldownSeconds * 1000L));
        }
    }

    private TpaRequest popRequest(Player target, String requesterNameArg) {
        LinkedHashMap<UUID, TpaRequest> requests = pendingByTarget.get(target.getUniqueId());
        if (requests == null || requests.isEmpty()) {
            plugin.sendMessage(target, "no-pending-requests");
            return null;
        }

        TpaRequest matched = null;
        if (requesterNameArg == null || requesterNameArg.isEmpty()) {
            for (TpaRequest req : requests.values()) {
                matched = req;
            }
        } else {
            for (TpaRequest req : requests.values()) {
                if (req.getRequesterName().equalsIgnoreCase(requesterNameArg)) {
                    matched = req;
                    break;
                }
            }
            if (matched == null) {
                plugin.sendMessage(target, "no-pending-from-player",
                        Placeholder.unparsed("player", requesterNameArg));
                return null;
            }
        }

        requests.remove(matched.getRequesterId());
        if (requests.isEmpty()) {
            pendingByTarget.remove(target.getUniqueId());
        }
        matched.cancelExpiryTask();
        return matched;
    }

    private void expireRequest(TpaRequest request) {
        LinkedHashMap<UUID, TpaRequest> requests = pendingByTarget.get(request.getTargetId());
        if (requests == null) {
            return;
        }
        TpaRequest current = requests.get(request.getRequesterId());
        if (current != request) {
            return;
        }

        requests.remove(request.getRequesterId());
        if (requests.isEmpty()) {
            pendingByTarget.remove(request.getTargetId());
        }

        Player requester = Bukkit.getPlayer(request.getRequesterId());
        if (requester != null && requester.isOnline()) {
            plugin.sendMessage(requester, "request-expired-sender",
                    Placeholder.unparsed("player", request.getTargetName()));
        }

        Player target = Bukkit.getPlayer(request.getTargetId());
        if (target != null && target.isOnline()) {
            plugin.sendMessage(target, "request-expired-target",
                    Placeholder.unparsed("player", request.getRequesterName()));
        }
    }

    private long getRemainingCooldownSeconds(UUID playerId) {
        Long expiry = cooldownExpiryMillis.get(playerId);
        if (expiry == null) {
            return 0;
        }
        long remainingMillis = expiry - System.currentTimeMillis();
        if (remainingMillis <= 0) {
            cooldownExpiryMillis.remove(playerId);
            return 0;
        }
        return (remainingMillis + 999L) / 1000L;
    }
}
