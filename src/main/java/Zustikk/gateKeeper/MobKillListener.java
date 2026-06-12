package Zustikk.gateKeeper;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

public class MobKillListener implements Listener {

    private final GateKeeper plugin;

    public MobKillListener(GateKeeper plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMobKill(EntityDeathEvent event) {
        if (event.getEntity().getKiller() == null) return;

        Player player = event.getEntity().getKiller();
        String playerName = player.getName();

        // Получаем тип моба в верхнем регистре
        String killedMobType = event.getEntityType().name().toUpperCase();

        checkAndIncrementKill(player, playerName, killedMobType, "nether");
        checkAndIncrementKill(player, playerName, killedMobType, "the_end");
    }

    private void checkAndIncrementKill(Player player, String playerName, String killedMobType, String dimension) {
        // Проверяем, включено ли вообще измерение в плагине (если у тебя есть такой флаг global/enabled)
        if (!plugin.getConfig().getBoolean("dimensions." + dimension + ".enabled", true)) return;

        String configPath = "dimensions." + dimension + ".unlock-conditions";
        String reqMob = plugin.getConfig().getString(configPath + ".mob-type", "NONE");
        int reqAmount = plugin.getConfig().getInt(configPath + ".mob-amount", 0);

        // Безопасное сравнение строк — не упадет ни на одной версии Minecraft
        if (!reqMob.equalsIgnoreCase("NONE") && reqMob.equalsIgnoreCase(killedMobType) && reqAmount > 0) {

            // Если измерение для этого игрока УЖЕ разблокировано — ничего не делаем
            if (plugin.getPlayersConfig().getBoolean("players." + playerName + "." + dimension, false)) {
                return;
            }

            // ИСПРАВЛЕНО: Добавляем dimension в путь, чтобы счетчики Незера и Энда не сливались
            String playerKillPath = "players." + playerName + "." + dimension + ".kills." + killedMobType;
            int currentKills = plugin.getPlayersConfig().getInt(playerKillPath, 0);

            if (currentKills < reqAmount) {
                currentKills++;
                plugin.getPlayersConfig().set(playerKillPath, currentKills);
                plugin.savePlayersConfig();

                if (currentKills >= reqAmount) {
                    plugin.getPlayersConfig().set("players." + playerName + "." + dimension, true);
                    plugin.savePlayersConfig();

                    String msg = plugin.getMessage("progression.dimension-unlocked")
                            .replace("[dimension]", dimension.toUpperCase());
                    player.sendMessage(msg);
                } else {
                    int left = reqAmount - currentKills;
                    String msg = plugin.getMessage("progression.mob-kill-increment")
                            .replace("[dimension]", dimension.toUpperCase())
                            .replace("[current]", String.valueOf(currentKills))
                            .replace("[required]", String.valueOf(reqAmount))
                            .replace("[mob]", killedMobType)
                            .replace("[remaining]", String.valueOf(left));
                    player.sendMessage(msg);
                }
            }
        }
    }
}