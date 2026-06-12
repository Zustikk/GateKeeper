package Zustikk.gateKeeper;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.io.IOException;

public final class GateKeeper extends JavaPlugin {

    private File playersFile;
    private FileConfiguration playersConfig;

    private File messagesFile;
    private FileConfiguration messagesConfig;

    @Override
    public void onEnable() {
        String endMob = getConfig().getString("dimensions.the_end.unlock-conditions.mob-type");
        try {
            java.lang.Enum.valueOf((Class<Enum>) Class.forName("org.bukkit.entity.EntityType"), endMob.toUpperCase());
        } catch (Exception e) {
            getLogger().warning("!!! WARNING !!!");
            getLogger().warning("The mob '" + endMob + "' does not exist on this Minecraft version!");
            getLogger().warning("Players will NOT be able to complete this unlock condition.");
        }
        saveDefaultConfig();
        createPlayersConfig();
        createMessagesConfig();

        getServer().getPluginManager().registerEvents(new PortalListener(this), this);
        getServer().getPluginManager().registerEvents(new MobKillListener(this), this);

        WorldLockCommand commandExecutor = new WorldLockCommand(this);
        this.getCommand("gatekeeper").setExecutor(commandExecutor);
        this.getCommand("gatekeeper").setTabCompleter(commandExecutor);

        getLogger().info("GateKeeper successfully enabled!");
    }

    private void createPlayersConfig() {
        playersFile = new File(getDataFolder(), "players.yml");
        if (!playersFile.exists()) {
            playersFile.getParentFile().mkdirs();
            try {
                playersFile.createNewFile();
            } catch (IOException e) {
                getLogger().severe("Could not create players.yml!");
            }
        }
        playersConfig = YamlConfiguration.loadConfiguration(playersFile);
    }

    private void createMessagesConfig() {
        messagesFile = new File(getDataFolder(), "messages.yml");
        if (!messagesFile.exists()) {
            messagesFile.getParentFile().mkdirs();
            saveResource("messages.yml", false);
        }
        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
    }


    public FileConfiguration getPlayersConfig() {
        return this.playersConfig;
    }

    public FileConfiguration getMessagesConfig() {
        return this.messagesConfig;
    }

    public void savePlayersConfig() {
        try {
            playersConfig.save(playersFile);
        } catch (IOException e) {
            getLogger().severe("Failed to save file players.yml!");
        }
    }

    public void reloadPlugin() {
        reloadConfig();
        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
        playersConfig = YamlConfiguration.loadConfiguration(playersFile);
    }

    // Удобный метод для получения сообщений с префиксом
    public String getMessage(String path) {
        String prefix = messagesConfig.getString("prefix", "");
        String msg = messagesConfig.getString(path, "");
        if (msg.isEmpty()) return "";
        return prefix + msg;
    }
}