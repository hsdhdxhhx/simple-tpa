package io.github.hsdhdxhhx.simpletpa;

import org.bukkit.scheduler.BukkitTask;

import java.util.UUID;

public final class PendingTeleport {
    private final UUID travelerId;
    private final UUID destinationId;
    private final UUID requesterId;
    private final BukkitTask task;

    public PendingTeleport(UUID travelerId, UUID destinationId, UUID requesterId, BukkitTask task) {
        this.travelerId = travelerId;
        this.destinationId = destinationId;
        this.requesterId = requesterId;
        this.task = task;
    }

    public UUID getTravelerId() {
        return travelerId;
    }

    public UUID getDestinationId() {
        return destinationId;
    }

    public UUID getRequesterId() {
        return requesterId;
    }

    public void cancel() {
        if (task != null && !task.isCancelled()) {
            task.cancel();
        }
    }
}
