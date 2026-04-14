package dev.ngothanhson.serverhide.command;

import dev.ngothanhson.serverhide.ServerHidePlugin;
import dev.ngothanhson.serverhide.service.HideService;
import dev.ngothanhson.serverhide.service.MessageService;
import java.util.Collections;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class ServerHideCommand implements CommandExecutor, TabCompleter {

    private final ServerHidePlugin plugin;
    private final HideService hideService;
    private final MessageService messages;

    public ServerHideCommand(ServerHidePlugin plugin, HideService hideService, MessageService messages) {
        this.plugin = plugin;
        this.hideService = hideService;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "player-only");
            return true;
        }

        if (args.length == 0) {
            if (!player.hasPermission("hide.use")) {
                messages.send(player, "no-permission");
                return true;
            }
            hideService.toggle(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("check")) {
            if (!player.hasPermission("hide.admin")) {
                messages.send(player, "no-permission");
                return true;
            }

            double distance = plugin.getConfig().getDouble("max-check-distance", 12.0D);
            Player target = hideService.findLookedAtPlayer(player, distance);
            if (target == null) {
                messages.send(player, "not-looking-player");
                return true;
            }

            hideService.revealTarget(player, target);
            return true;
        }

        if (args[0].equalsIgnoreCase("reveal")) {
            if (!player.hasPermission("hide.admin")) {
                messages.send(player, "no-permission");
                return true;
            }

            if (args.length < 2) {
                messages.send(player, "reveal-usage");
                return true;
            }

            if (args[1].equalsIgnoreCase("true")) {
                hideService.setRevealEnabled(player, true);
                messages.send(player, "reveal-on");
                return true;
            }

            if (args[1].equalsIgnoreCase("false")) {
                hideService.setRevealEnabled(player, false);
                messages.send(player, "reveal-off");
                return true;
            }

            messages.send(player, "reveal-usage");
            return true;
        }

        if (!player.hasPermission("hide.use")) {
            messages.send(player, "no-permission");
            return true;
        }

        hideService.toggle(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("hide.admin")) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            return List.of("check", "reveal");
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("reveal")) {
            return List.of("true", "false");
        }

        return Collections.emptyList();
    }
}
