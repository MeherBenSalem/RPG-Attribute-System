package tn.nightbeam.ras.util;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import tn.nightbeam.ras.network.PlayerVariables;
import tn.nightbeam.ras.platform.Services;

/**
 * Shows each player's RPG Stats level under their name and in the player list (Tab), through a vanilla
 * scoreboard objective, so other players see it without any client change. The objective takes the
 * below-name and player-list slots only when it is first made and only where no other objective is shown;
 * {@code show_level_on_nameplate: false} in {@code config/ras/settings.json} removes it.
 */
public final class LevelDisplay {
    public static final String OBJECTIVE = "ras_level";
    private static final String KEY = "show_level_on_nameplate";

    private LevelDisplay() {
    }

    public static void update(PlayerVariables variables, Entity entity) {
        if (!(entity instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        try {
            Scoreboard board = level.getServer().getScoreboard();
            Objective objective = board.getObjective(OBJECTIVE);
            if (!enabled()) {
                if (objective != null) {
                    board.removeObjective(objective);
                }
                return;
            }
            if (objective == null) {
                objective = board.addObjective(OBJECTIVE, ObjectiveCriteria.DUMMY, Component.literal("Lv"),
                        ObjectiveCriteria.RenderType.INTEGER);
                if (board.getDisplayObjective(Scoreboard.DISPLAY_SLOT_BELOW_NAME) == null) {
                    board.setDisplayObjective(Scoreboard.DISPLAY_SLOT_BELOW_NAME, objective);
                }
                if (board.getDisplayObjective(Scoreboard.DISPLAY_SLOT_LIST) == null) {
                    board.setDisplayObjective(Scoreboard.DISPLAY_SLOT_LIST, objective);
                }
            }
            board.getOrCreatePlayerScore(player.getScoreboardName(), objective).setScore((int) Math.floor(variables.Level));
        } catch (RuntimeException ignored) {
            // Showing the level must never stop a player's stats from syncing.
        }
    }

    private static boolean enabled() {
        return !Services.CONFIG.arrayKeyExists("ras", "settings", KEY) || Services.CONFIG.getBooleanValue("ras", "settings", KEY);
    }
}
