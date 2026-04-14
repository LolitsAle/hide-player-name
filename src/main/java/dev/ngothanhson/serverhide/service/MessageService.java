package dev.ngothanhson.serverhide.service;

import dev.ngothanhson.serverhide.ServerHidePlugin;
import dev.ngothanhson.serverhide.util.ComponentUtil;
import java.util.Collections;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

public final class MessageService {

    private final ServerHidePlugin plugin;

    public MessageService(ServerHidePlugin plugin) {
        this.plugin = plugin;
    }

    public void send(CommandSender sender, String key) {
        send(sender, key, Collections.emptyMap());
    }

    public void send(CommandSender sender, String key, Map<String, String> placeholders) {
        sender.sendMessage(get(key, placeholders));
    }

    public Component get(String key) {
        return get(key, Collections.emptyMap());
    }

    public Component get(String key, Map<String, String> placeholders) {
        FileConfiguration config = plugin.getConfig();
        String raw = config.getString("messages." + key, "#FF3300Missing message: " + key);
        return ComponentUtil.parseHexSegments(raw, placeholders);
    }
}
