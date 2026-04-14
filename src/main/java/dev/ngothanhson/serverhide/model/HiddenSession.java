package dev.ngothanhson.serverhide.model;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.UUID;
import org.bukkit.Location;

public final class HiddenSession {

    private UUID obfuscatedDisplayId;
    private UUID revealDisplayId;
    private ScheduledTask followTask;
    private Location lastDisplayLocation;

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

    public Location getLastDisplayLocation() {
        return lastDisplayLocation == null ? null : lastDisplayLocation.clone();
    }

    public void setLastDisplayLocation(Location lastDisplayLocation) {
        this.lastDisplayLocation = lastDisplayLocation == null ? null : lastDisplayLocation.clone();
    }
}
