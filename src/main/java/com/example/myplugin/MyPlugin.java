package com.example.myplugin;

import com.example.myplugin.commands.HelloCommand;
import com.example.myplugin.commands.MyPluginCommand;
import com.example.myplugin.listeners.PlayerJoinListener;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class MyPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();

        getServer().getPluginManager().registerEvents(new PlayerJoinListener(this), this);

        HelloCommand hello = new HelloCommand(this);
        PluginCommand helloCmd = Objects.requireNonNull(getCommand("hello"));
        helloCmd.setExecutor(hello);
        helloCmd.setTabCompleter(hello);

        MyPluginCommand admin = new MyPluginCommand(this);
        PluginCommand adminCmd = Objects.requireNonNull(getCommand("myplugin"));
        adminCmd.setExecutor(admin);
        adminCmd.setTabCompleter(admin);

        getLogger().info("MyPlugin enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("MyPlugin disabled.");
    }
}
