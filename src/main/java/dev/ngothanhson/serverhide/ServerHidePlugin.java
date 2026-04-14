package dev.ngothanhson.serverhide;

import dev.ngothanhson.serverhide.command.ServerHideCommand;
import dev.ngothanhson.serverhide.listener.ServerHideListener;
import dev.ngothanhson.serverhide.service.HideService;
import dev.ngothanhson.serverhide.service.MessageService;
import java.util.Objects;
import org.bukkit.plugin.java.JavaPlugin;

public final class ServerHidePlugin extends JavaPlugin {

    private MessageService messageService;
    private HideService hideService;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.messageService = new MessageService(this);
        this.hideService = new HideService(this, this.messageService);

        hideService.initialize();

        ServerHideCommand command = new ServerHideCommand(this, hideService, messageService);
        Objects.requireNonNull(getCommand("hide"), "Command /hide is not defined in plugin.yml")
                .setExecutor(command);
        Objects.requireNonNull(getCommand("hide"), "Command /hide is not defined in plugin.yml")
                .setTabCompleter(command);

        getServer().getPluginManager().registerEvents(new ServerHideListener(hideService), this);
        getLogger().info("ServerHide enabled.");
    }

    @Override
    public void onDisable() {
        if (hideService != null) {
            hideService.shutdown();
        }
        getLogger().info("ServerHide disabled.");
    }

    public MessageService getMessageService() {
        return messageService;
    }

    public HideService getHideService() {
        return hideService;
    }
}
