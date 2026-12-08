package io.github.hsdhdxhhx.simpletpa;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class TeleportListener implements Listener {
    private final TpaManager tpaManager;

    public TeleportListener(TpaManager tpaManager) {
        this.tpaManager = tpaManager;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!tpaManager.hasActiveWarmup(player.getUniqueId())) {
            return;
        }

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) {
            return;
        }

        boolean movedBlock = from.getBlockX() != to.getBlockX()
                || from.getBlockY() != to.getBlockY()
                || from.getBlockZ() != to.getBlockZ()
                || (from.getWorld() != null && !from.getWorld().equals(to.getWorld()));

        if (movedBlock) {
            tpaManager.cancelWarmup(player.getUniqueId(), "warmup-cancelled-move");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (event.getFinalDamage() <= 0) {
            return;
        }
        if (tpaManager.hasActiveWarmup(player.getUniqueId())) {
            tpaManager.cancelWarmup(player.getUniqueId(), "warmup-cancelled-damage");
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        tpaManager.handleQuit(event.getPlayer());
    }
}
