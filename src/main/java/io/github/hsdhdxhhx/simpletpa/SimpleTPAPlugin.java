package io.github.hsdhdxhhx.simpletpa;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class SimpleTPAPlugin extends JavaPlugin {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private TpaManager tpaManager;
    private int requestTimeoutSeconds;
    private int warmupSeconds;
    private int cooldownSeconds;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();

        this.tpaManager = new TpaManager(this);

        TpaCommand commandHandler = new TpaCommand(this, tpaManager);
        registerCommand("tpa", commandHandler);
        registerCommand("tpahere", commandHandler);
        registerCommand("tpaccept", commandHandler);
        registerCommand("tpdeny", commandHandler);
        registerCommand("tpatoggle", commandHandler);
        registerCommand("simpletpa", commandHandler);

        getServer().getPluginManager().registerEvents(new TeleportListener(tpaManager), this);
    }

    @Override
    public void onDisable() {
        if (tpaManager != null) {
            tpaManager.shutdown();
        }
    }

    private void registerCommand(String name, TpaCommand handler) {
        PluginCommand command = getCommand(name);
        if (command != null) {
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }
    }

    public void reloadPluginConfig() {
        reloadConfig();
        loadSettings();
    }

    private void loadSettings() {
        this.requestTimeoutSeconds = Math.max(0, getConfig().getInt("request-timeout-seconds", 60));
        this.warmupSeconds = Math.max(0, getConfig().getInt("warmup-seconds", 3));
        this.cooldownSeconds = Math.max(0, getConfig().getInt("cooldown-seconds", 15));
    }

    public int getRequestTimeoutSeconds() {
        return requestTimeoutSeconds;
    }

    public int getWarmupSeconds() {
        return warmupSeconds;
    }

    public int getCooldownSeconds() {
        return cooldownSeconds;
    }

    public void sendMessage(CommandSender sender, String key, TagResolver... resolvers) {
        String prefix = getConfig().getString("messages.prefix", "<gray>[<aqua>SimpleTPA<gray>] <reset>");
        String template = getConfig().getString("messages." + key, key);
        Component message = MINI_MESSAGE.deserialize(prefix + template, resolvers);
        sender.sendMessage(message);
    }
}
