package io.github.hsdhdxhhx.simpletpa;

import org.bukkit.scheduler.BukkitTask;

import java.util.UUID;

public final class TpaRequest {
    private final UUID requesterId;
    private final String requesterName;
    private final UUID targetId;
    private final String targetName;
    private final TpaType type;
    private BukkitTask expiryTask;

    public TpaRequest(UUID requesterId, String requesterName, UUID targetId, String targetName, TpaType type) {
        this.requesterId = requesterId;
        this.requesterName = requesterName;
        this.targetId = targetId;
        this.targetName = targetName;
        this.type = type;
    }

    public UUID getRequesterId() {
        return requesterId;
    }

    public String getRequesterName() {
        return requesterName;
    }

    public UUID getTargetId() {
        return targetId;
    }

    public String getTargetName() {
        return targetName;
    }

    public TpaType getType() {
        return type;
    }

    public void setExpiryTask(BukkitTask expiryTask) {
        this.expiryTask = expiryTask;
    }

    public void cancelExpiryTask() {
        if (expiryTask != null && !expiryTask.isCancelled()) {
            expiryTask.cancel();
        }
    }
}
