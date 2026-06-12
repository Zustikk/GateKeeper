package Zustikk.gateKeeper;

import org.bukkit.Material;
import org.bukkit.World.Environment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

public class PortalListener implements Listener {

    private final GateKeeper plugin;

    public PortalListener(GateKeeper plugin) {
        this.plugin = plugin;
    }

    private boolean isWorldUnlocked(Player player, String dimension) {
        String path = "dimensions." + dimension;

        if (plugin.getPlayersConfig().getBoolean("players." + player.getName() + "." + dimension, false)) {
            return true;
        }

        if (plugin.getConfig().getBoolean(path + ".enabled")) {
            return true;
        }

        String mode = plugin.getConfig().getString("settings.mode", "GLOBAL");

        if (mode.equalsIgnoreCase("GLOBAL")) {
            long daysPassed = player.getWorld().getFullTime() / 24000;
            long requiredDays = plugin.getConfig().getLong(path + ".unlock-conditions.days-passed", 0);
            if (requiredDays > 0 && daysPassed >= requiredDays) {
                return true;
            }
        }

        String reqItemStr = plugin.getConfig().getString(path + ".unlock-conditions.required-item", "NONE");
        if (!reqItemStr.equalsIgnoreCase("NONE")) {
            Material reqItem = Material.matchMaterial(reqItemStr);
            if (reqItem != null && player.getInventory().contains(reqItem)) {
                return true;
            }
        }

        return false;
    }

    private void sendBlockedMessage(Player player, String dimension, String messageConfigKey) {
        String msg = plugin.getMessage("dimensions." + dimension + "." + messageConfigKey);

        String reqMob = plugin.getConfig().getString("dimensions." + dimension + ".unlock-conditions.mob-type", "NONE");
        int reqAmount = plugin.getConfig().getInt("dimensions." + dimension + ".unlock-conditions.mob-amount", 0);

        int currentKills = plugin.getPlayersConfig().getInt("players." + player.getName() + ".kills." + reqMob, 0);
        int remaining = Math.max(0, reqAmount - currentKills);

        msg = msg.replace("[remaining]", String.valueOf(remaining));
        player.sendMessage(msg);
    }

    @EventHandler
    public void onPortalIgnite(PlayerInteractEvent event) {
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
            Material item = event.getMaterial();
            Material clicked = event.getClickedBlock().getType();

            if ((item == Material.FLINT_AND_STEEL || item == Material.FIRE_CHARGE) && clicked == Material.OBSIDIAN) {
                Player player = event.getPlayer();
                if (!isWorldUnlocked(player, "nether")) {
                    event.setCancelled(true);
                    sendBlockedMessage(player, "nether", "portal-creation-blocked");
                }
            }
        }
    }

    @EventHandler
    public void onEndPortalFrameInteract(PlayerInteractEvent event) {
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
            if (event.getClickedBlock().getType() == Material.END_PORTAL_FRAME && event.getMaterial() == Material.ENDER_EYE) {
                Player player = event.getPlayer();
                if (!isWorldUnlocked(player, "the_end")) {
                    event.setCancelled(true);
                    sendBlockedMessage(player, "the_end", "portal-creation-blocked");
                }
            }
        }
    }

    @EventHandler
    public void onPlayerPortal(PlayerPortalEvent event) {
        Player player = event.getPlayer();
        TeleportCause cause = event.getCause();

        if (cause == TeleportCause.NETHER_PORTAL) {
            if (!isWorldUnlocked(player, "nether")) {
                event.setCancelled(true);
                sendBlockedMessage(player, "nether", "teleport-blocked");
                player.teleport(player.getLocation().add(player.getLocation().getDirection().multiply(-1)));
            }
        }
        else if (cause == TeleportCause.END_PORTAL) {
            if (!isWorldUnlocked(player, "the_end")) {
                event.setCancelled(true);
                sendBlockedMessage(player, "the_end", "teleport-blocked");
                if (player.getRespawnLocation() != null) {
                    player.teleport(player.getRespawnLocation());
                } else {
                    player.teleport(player.getWorld().getSpawnLocation());
                }
            }
        }
    }

    // <-- ДОБАВЛЕННЫЙ МЕТОД ДЛЯ ЗАЩИТЫ ОТ ЭНДЕР-ЖЕМЧУГА
    @EventHandler
    public void onEnderPearlTeleport(PlayerTeleportEvent event) {
        if (event.getCause() == TeleportCause.ENDER_PEARL) {
            Player player = event.getPlayer();

            // Проверяем тип мира, КУДА летит жемчуг
            Environment targetEnvironment = event.getTo().getWorld().getEnvironment();

            if (targetEnvironment == Environment.NETHER) {
                if (!isWorldUnlocked(player, "nether")) {
                    event.setCancelled(true);
                    sendBlockedMessage(player, "nether", "teleport-blocked");
                }
            }
            else if (targetEnvironment == Environment.THE_END) {
                if (!isWorldUnlocked(player, "the_end")) {
                    event.setCancelled(true);
                    sendBlockedMessage(player, "the_end", "teleport-blocked");
                }
            }
        }
    }
}