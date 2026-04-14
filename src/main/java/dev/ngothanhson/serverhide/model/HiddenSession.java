package dev.ngothanhson.serverhide.model;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.UUID;

public final class HiddenSession {

    private UUID obfuscatedDisplayId;
    private UUID revealDisplayId;
    private ScheduledTask followTask;

    public UUID getObfuscatedDisplayId() {
        return obfuscatedDisplayId;
    }

    public void setObfuscatedDisplayId(UUID obfuscatedDisplayId) {
        this.obfuscatedDisplayId = obfuscatedDisplayId;
    }

    public UUID getRevealDisplayId() {
        return revealDisplayId;
    }

    public void setRevealDisplayId(UUID revealDisplayId) {
        this.revealDisplayId = revealDisplayId;
    }

    public ScheduledTask getFollowTask() {
        return followTask;
    }

    public void setFollowTask(ScheduledTask followTask) {
        this.followTask = followTask;
    }
}
