package Zustikk.gateKeeper;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class WorldLockCommand implements CommandExecutor, TabCompleter {

    private final GateKeeper plugin;

    public WorldLockCommand(GateKeeper plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(plugin.getMessage("commands.usage"));
            return true;
        }

        String subCommand = args[0].toLowerCase();

        if (subCommand.equals("reload")) {
            if (!sender.hasPermission("gatekeeper.admin")) {
                sender.sendMessage(plugin.getMessage("commands.no-permission"));
                return true;
            }
            plugin.reloadPlugin();
            sender.sendMessage(plugin.getMessage("commands.reload-success"));
            return true;
        }

        if (subCommand.equals("unlock") || subCommand.equals("lock")) {
            if (!sender.hasPermission("gatekeeper.admin")) {
                sender.sendMessage(plugin.getMessage("commands.no-permission"));
                return true;
            }
            if (args.length < 3) {
                sender.sendMessage(plugin.getMessage("commands.admin-usage").replace("[subcommand]", subCommand));
                return true;
            }

            String targetName = args[1];
            String dimension = args[2].toLowerCase();

            if (!dimension.equals("nether") && !dimension.equals("the_end")) {
                sender.sendMessage(plugin.getMessage("commands.invalid-dimension"));
                return true;
            }

            boolean setUnlock = subCommand.equals("unlock");
            plugin.getPlayersConfig().set("players." + targetName + "." + dimension, setUnlock);
            plugin.savePlayersConfig();

            String statusStr = setUnlock ? plugin.getMessagesConfig().getString("status.unlocked", "UNLOCKED") : plugin.getMessagesConfig().getString("status.locked", "LOCKED");
            sender.sendMessage(plugin.getMessage("commands.access-changed")
                    .replace("[dimension]", dimension)
                    .replace("[target]", targetName)
                    .replace("[status]", statusStr));

            Player target = Bukkit.getPlayer(targetName);
            if (target != null) {
                String notificationKey = setUnlock ? "commands.target-notification-unlock" : "commands.target-notification-lock";
                target.sendMessage(plugin.getMessage(notificationKey).replace("[dimension]", dimension.toUpperCase()));
            }
            return true;
        }

        if (subCommand.equals("status")) {
            String targetName = (args.length > 1) ? args[1] : sender.getName();

            if (args.length > 1 && !sender.hasPermission("gatekeeper.status.others")) {
                sender.sendMessage(plugin.getMessage("commands.status-others-no-perm"));
                return true;
            }

            boolean netherUnlocked = plugin.getPlayersConfig().getBoolean("players." + targetName + ".nether", false);
            boolean endUnlocked = plugin.getPlayersConfig().getBoolean("players." + targetName + ".the_end", false);

            String unlLabel = plugin.getMessagesConfig().getString("status.unlocked", "");
            String locLabel = plugin.getMessagesConfig().getString("status.locked", "");

            sender.sendMessage(plugin.getMessage("status.header").replace("[target]", targetName));
            sender.sendMessage(plugin.getMessage("status.nether") + (netherUnlocked ? unlLabel : locLabel));
            sender.sendMessage(plugin.getMessage("status.end") + (endUnlocked ? unlLabel : locLabel));
            return true;
        }

        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("reload", "unlock", "lock", "status");
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("unlock") || args[0].equalsIgnoreCase("lock") || args[0].equalsIgnoreCase("status"))) {
            return null;
        }
        if (args.length == 3 && (args[0].equalsIgnoreCase("unlock") || args[0].equalsIgnoreCase("lock"))) {
            return Arrays.asList("nether", "the_end");
        }
        return new ArrayList<>();
    }
}