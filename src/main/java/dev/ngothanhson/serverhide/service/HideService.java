package dev.ngothanhson.serverhide.service;

import dev.ngothanhson.serverhide.ServerHidePlugin;
import dev.ngothanhson.serverhide.model.HiddenSession;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.RayTraceResult;

public final class HideService {

    private static final String TEAM_NAME = "serverhide_hidden";
    private static final char[] OBFUSCATION_POOL = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789".toCharArray();
    private static final String OBFUSCATED_DISPLAY_TAG = "serverhide_display_obfuscated";
    private static final String REVEAL_DISPLAY_TAG = "serverhide_display_reveal";

    private final ServerHidePlugin plugin;
    private final MessageService messages;
    private final Map<UUID, HiddenSession> sessions = new ConcurrentHashMap<>();
    private final java.util.Set<UUID> hiddenPlayers = ConcurrentHashMap.newKeySet();
    private final java.util.Set<UUID> revealEnabledAdmins = ConcurrentHashMap.newKeySet();

    public HideService(ServerHidePlugin plugin, MessageService messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    public void initialize() {
        ensureTeam();
        cleanupAllDisplays();
        clearHiddenTeamEntries();
        hiddenPlayers.clear();
        revealEnabledAdmins.clear();
        sessions.clear();
    }

    public void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            clearVisualsNow(player);
            scheduleGlobal(() -> removeFromHiddenTeam(player.getScoreboardEntryName()));
        }
        cleanupAllDisplays();
        hiddenPlayers.clear();
        revealEnabledAdmins.clear();
        sessions.clear();
    }

    public boolean isHidden(Player player) {
        return hiddenPlayers.contains(player.getUniqueId());
    }

    public boolean isHidden(UUID playerId) {
        return hiddenPlayers.contains(playerId);
    }

    public boolean isRevealEnabled(Player player) {
        return revealEnabledAdmins.contains(player.getUniqueId()) && player.hasPermission("hide.admin");
    }

    public void setRevealEnabled(Player admin, boolean enabled) {
        if (enabled) {
            revealEnabledAdmins.add(admin.getUniqueId());
        } else {
            revealEnabledAdmins.remove(admin.getUniqueId());
        }
        refreshViewerVisibility(admin);
    }

    public void toggle(Player player) {
        if (isHidden(player)) {
            disableHide(player, true);
        } else {
            enableHide(player, true);
        }
    }

    public void handleJoin(Player player) {
        if (isHidden(player)) {
            restorePlayer(player);
        }

        if (!player.hasPermission("hide.admin")) {
            revealEnabledAdmins.remove(player.getUniqueId());
        }

        player.getScheduler().runDelayed(plugin, task -> refreshViewerVisibility(player), null, 5L);
    }

    public void handleQuit(Player player) {
        revealEnabledAdmins.remove(player.getUniqueId());
        stopFollowTask(player.getUniqueId());
        removeDisplaysNow(player.getUniqueId());
    }

    public void handleDeath(Player player) {
        stopFollowTask(player.getUniqueId());
        removeDisplaysNow(player.getUniqueId());
    }

    public void handleRespawn(Player player) {
        if (!isHidden(player)) {
            return;
        }
        player.getScheduler().runDelayed(plugin, task -> restorePlayer(player), null, 2L);
    }

    public Player findLookedAtPlayer(Player viewer, double maxDistance) {
        RayTraceResult result = viewer.getWorld().rayTraceEntities(
                viewer.getEyeLocation(),
                viewer.getEyeLocation().getDirection(),
                maxDistance,
                0.2,
                entity -> entity instanceof Player
        );

        if (result == null || !(result.getHitEntity() instanceof Player target)) {
            return null;
        }
        return target;
    }

    public void revealTarget(Player admin, Player target) {
        if (isHidden(target)) {
            messages.send(admin, "reveal-name", Map.of("player", target.getName()));
            return;
        }
        messages.send(admin, "target-not-hidden");
    }

    private void restorePlayer(Player player) {
        scheduleGlobal(() -> addToHiddenTeam(player.getScoreboardEntryName()));
        player.getScheduler().run(plugin, task -> startFollowTask(player), null);
    }

    private void enableHide(Player player, boolean notify) {
        hiddenPlayers.add(player.getUniqueId());
        scheduleGlobal(() -> addToHiddenTeam(player.getScoreboardEntryName()));
        player.getScheduler().run(plugin, task -> {
            startFollowTask(player);
            if (notify) {
                messages.send(player, "hidden-on");
            }
        }, null);
    }

    private void disableHide(Player player, boolean notify) {
        hiddenPlayers.remove(player.getUniqueId());
        stopFollowTask(player.getUniqueId());
        scheduleGlobal(() -> removeFromHiddenTeam(player.getScoreboardEntryName()));
        player.getScheduler().run(plugin, task -> {
            removeDisplaysNow(player.getUniqueId());
            if (notify) {
                messages.send(player, "hidden-off");
            }
        }, null);
    }

    private Component buildObfuscatedComponent(Player player) {
        return Component.text(nextObfuscatedText(player.getName().length()), NamedTextColor.WHITE);
    }

    private String nextObfuscatedText(int length) {
        int safeLength = Math.max(1, length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        StringBuilder builder = new StringBuilder(safeLength);
        for (int i = 0; i < safeLength; i++) {
            builder.append(OBFUSCATION_POOL[random.nextInt(OBFUSCATION_POOL.length)]);
        }
        return builder.toString();
    }

    private Component buildRevealComponent(Player player) {
        return Component.text(player.getName(), NamedTextColor.WHITE);
    }

    private void startFollowTask(Player player) {
        stopFollowTask(player.getUniqueId());

        HiddenSession session = sessions.computeIfAbsent(player.getUniqueId(), ignored -> new HiddenSession());
        long period = Math.max(1L, plugin.getConfig().getLong("follow-period-ticks", 2L));

        ScheduledTask task = player.getScheduler().runAtFixedRate(plugin, scheduledTask -> {
            if (!player.isOnline() || !isHidden(player)) {
                scheduledTask.cancel();
                removeDisplaysNow(player.getUniqueId());
                return;
            }

            UUID oldObfuscatedId = session.getObfuscatedDisplayId();
            UUID oldRevealId = session.getRevealDisplayId();

            TextDisplay obfuscatedDisplay = getOrCreateObfuscatedDisplay(player, session);
            TextDisplay revealDisplay = getOrCreateRevealDisplay(player, session);
            if (obfuscatedDisplay == null || revealDisplay == null) {
                return;
            }

            updateDisplay(player, session, obfuscatedDisplay, buildObfuscatedComponent(player));
            updateDisplay(player, session, revealDisplay, buildRevealComponent(player));

            if (!java.util.Objects.equals(oldObfuscatedId, session.getObfuscatedDisplayId())
                    || !java.util.Objects.equals(oldRevealId, session.getRevealDisplayId())) {
                refreshVisibilityForAllViewers(session);
            }
        }, () -> {
            HiddenSession current = sessions.get(player.getUniqueId());
            if (current != null) {
                current.setFollowTask(null);
            }
        }, 1L, period);

        session.setFollowTask(task);
    }

    private void stopFollowTask(UUID playerId) {
        HiddenSession session = sessions.get(playerId);
        if (session == null) {
            return;
        }
        if (session.getFollowTask() != null) {
            session.getFollowTask().cancel();
            session.setFollowTask(null);
        }
    }

    private TextDisplay getOrCreateObfuscatedDisplay(Player player, HiddenSession session) {
        return getOrCreateDisplay(player, session.getObfuscatedDisplayId(), OBFUSCATED_DISPLAY_TAG,
                buildObfuscatedComponent(player), session::setObfuscatedDisplayId);
    }

    private TextDisplay getOrCreateRevealDisplay(Player player, HiddenSession session) {
        return getOrCreateDisplay(player, session.getRevealDisplayId(), REVEAL_DISPLAY_TAG,
                buildRevealComponent(player), session::setRevealDisplayId);
    }

    private TextDisplay getOrCreateDisplay(
            Player player,
            UUID displayId,
            String scoreboardTag,
            Component initialText,
            java.util.function.Consumer<UUID> idConsumer
    ) {
        Entity existing = displayId == null ? null : Bukkit.getEntity(displayId);
        if (existing instanceof TextDisplay textDisplay && textDisplay.isValid()) {
            if (textDisplay.getWorld().equals(player.getWorld())) {
                return textDisplay;
            }
            textDisplay.remove();
        }

        Location location = getDisplayLocation(player);
        AtomicReference<TextDisplay> created = new AtomicReference<>();
        player.getWorld().spawn(location, TextDisplay.class, display -> {
            display.setPersistent(false);
            display.setGravity(false);
            display.setInvulnerable(true);
            display.setShadowed(true);
            display.setSeeThrough(false);
            display.setDefaultBackground(false);
            display.setBillboard(Display.Billboard.CENTER);
            display.setInterpolationDuration(1);
            display.setTeleportDuration(1);
            display.addScoreboardTag(scoreboardTag);
            display.text(initialText);
            created.set(display);
        });

        TextDisplay display = created.get();
        if (display != null) {
            idConsumer.accept(display.getUniqueId());
        }
        return display;
    }

    private void updateDisplay(Player player, HiddenSession session, TextDisplay display, Component text) {
        display.text(text);
        display.teleportAsync(getDisplayLocation(player));
    }

    private Location getDisplayLocation(Player player) {
        double offset = plugin.getConfig().getDouble("nameplate-offset", 0.35D);
        double sneakAdjust = player.isSneaking() ? -0.2D : 0.0D;
        return player.getLocation().clone().add(0.0D, player.getHeight() + offset + sneakAdjust, 0.0D);
    }

    private void removeDisplaysNow(UUID playerId) {
        HiddenSession session = sessions.get(playerId);
        if (session == null) {
            return;
        }

        removeDisplayEntity(session.getObfuscatedDisplayId());
        removeDisplayEntity(session.getRevealDisplayId());
        session.setObfuscatedDisplayId(null);
        session.setRevealDisplayId(null);
    }

    private void removeDisplayEntity(UUID displayId) {
        if (displayId == null) {
            return;
        }
        Entity entity = Bukkit.getEntity(displayId);
        if (entity != null && entity.isValid()) {
            entity.remove();
        }
    }

    private void clearVisualsNow(Player player) {
        stopFollowTask(player.getUniqueId());
        removeDisplaysNow(player.getUniqueId());
    }

    private void refreshViewerVisibility(Player viewer) {
        if (!viewer.isOnline()) {
            return;
        }

        viewer.getScheduler().run(plugin, task -> {
            for (UUID hiddenId : hiddenPlayers) {
                HiddenSession session = sessions.get(hiddenId);
                if (session != null) {
                    applyVisibility(viewer, session);
                }
            }
        }, null);
    }

    private void refreshVisibilityForAllViewers(HiddenSession session) {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.isOnline()) {
                continue;
            }
            viewer.getScheduler().run(plugin, task -> applyVisibility(viewer, session), null);
        }
    }

    private void applyVisibility(Player viewer, HiddenSession session) {
        Entity obfuscatedEntity = session.getObfuscatedDisplayId() == null ? null : Bukkit.getEntity(session.getObfuscatedDisplayId());
        Entity revealEntity = session.getRevealDisplayId() == null ? null : Bukkit.getEntity(session.getRevealDisplayId());

        if (!(obfuscatedEntity instanceof TextDisplay) || !(revealEntity instanceof TextDisplay)) {
            return;
        }

        boolean reveal = isRevealEnabled(viewer);
        if (reveal) {
            viewer.hideEntity(plugin, obfuscatedEntity);
            viewer.showEntity(plugin, revealEntity);
            return;
        }

        viewer.showEntity(plugin, obfuscatedEntity);
        viewer.hideEntity(plugin, revealEntity);
    }

    private void ensureTeam() {
        scheduleGlobal(() -> {
            Team team = getMainTeam();
            if (team == null) {
                dispatchConsoleCommand("team add " + TEAM_NAME);
            }
            dispatchConsoleCommand("team modify " + TEAM_NAME + " nametagVisibility never");
        });
    }

    private void addToHiddenTeam(String entry) {
        Team team = getMainTeam();
        if (team == null) {
            dispatchConsoleCommand("team add " + TEAM_NAME);
            dispatchConsoleCommand("team modify " + TEAM_NAME + " nametagVisibility never");
            team = getMainTeam();
        }

        if (team == null || !team.hasEntry(entry)) {
            dispatchConsoleCommand("team join " + TEAM_NAME + " " + entry);
        }
    }

    private void removeFromHiddenTeam(String entry) {
        Team team = getMainTeam();
        if (team != null && team.hasEntry(entry)) {
            dispatchConsoleCommand("team leave " + entry);
        }
    }

    private void clearHiddenTeamEntries() {
        scheduleGlobal(() -> {
            Team team = getMainTeam();
            if (team == null || team.getEntries().isEmpty()) {
                return;
            }
            dispatchConsoleCommand("team empty " + TEAM_NAME);
        });
    }

    private Team getMainTeam() {
        Scoreboard scoreboard = Bukkit.getScoreboardManager() == null ? null : Bukkit.getScoreboardManager().getMainScoreboard();
        return scoreboard == null ? null : scoreboard.getTeam(TEAM_NAME);
    }

    private void dispatchConsoleCommand(String command) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }

    private void cleanupAllDisplays() {
        scheduleGlobal(() -> {
            for (World world : Bukkit.getWorlds()) {
                for (TextDisplay display : world.getEntitiesByClass(TextDisplay.class)) {
                    if (display.getScoreboardTags().contains(OBFUSCATED_DISPLAY_TAG)
                            || display.getScoreboardTags().contains(REVEAL_DISPLAY_TAG)) {
                        display.remove();
                    }
                }
            }
        });
    }

    private void scheduleGlobal(Runnable runnable) {
        Bukkit.getGlobalRegionScheduler().run(plugin, task -> runnable.run());
    }
}
