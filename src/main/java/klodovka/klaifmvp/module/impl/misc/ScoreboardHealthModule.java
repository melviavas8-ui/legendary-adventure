package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

public final class ScoreboardHealthModule extends Module {

    private static ScoreboardHealthModule instance;

    public static boolean isFeatureEnabled() {
        return instance != null && instance.isEnabled();
    }

    public static float getEffectiveHealth(LivingEntity entity) {
        if (entity == null) {
            return 0.0F;
        } else if (!isFeatureEnabled()) {
            return entity.getHealth() + Math.max(0.0F, entity.getAbsorptionAmount());
        } else {
            Minecraft client = Minecraft.getInstance();
            if (entity instanceof LocalPlayer || entity == client.player) {
                return entity.getHealth() + Math.max(0.0F, entity.getAbsorptionAmount());
            } else if (entity instanceof Player player) {
                Float scoreboardHealth = getScoreboardHealth(player);
                return scoreboardHealth != null ? Math.max(0.0F, scoreboardHealth) : entity.getHealth() + Math.max(0.0F, entity.getAbsorptionAmount());
            } else {
                return entity.getHealth() + Math.max(0.0F, entity.getAbsorptionAmount());
            }
        }
    }

    public ScoreboardHealthModule() {
        super("Scoreboard Health", "Альтернативный метод получения здоровья противника через скорборд", ModuleCategory.MISC, -1);
        instance = this;
    }

    public static Float getScoreboardHealth(Player player) {
        if (player == null) {
            return null;
        } else {
            Minecraft client = Minecraft.getInstance();
            if (client.level == null) {
                return null;
            } else {
                Scoreboard scoreboard = client.level.getScoreboard();
                if (scoreboard == null) {
                    return null;
                } else {
                    Objective displayObjective = scoreboard.getDisplayObjective(DisplaySlot.BELOW_NAME);
                    if (displayObjective != null) {
                        Float score = readScore(scoreboard, player, displayObjective);
                        if (score != null) {
                            return score;
                        }
                    }
                    Objective displayObjective2 = scoreboard.getDisplayObjective(DisplaySlot.LIST);
                    if (displayObjective2 != null) {
                        Float score2 = readScore(scoreboard, player, displayObjective2);
                        if (score2 != null) {
                            return score2;
                        }
                    }
                    for (Objective objective : scoreboard.getObjectives()) {
                        if (objective.getCriteria() == ObjectiveCriteria.HEALTH || 
                            objective.getName()
                            .equalsIgnoreCase("health") || 
                            objective.getName()
                            .equalsIgnoreCase("hp")) {
                            Float score3 = readScore(scoreboard, player, objective);
                            if (score3 != null) {
                                return score3;
                            }
                        }
                    }
                    return null;
                }
            }
        }
    }

    private static Float readScore(Scoreboard scoreboard, Player player, Objective objective) {
        if (scoreboard != null && player != null && objective != null) {
            try {
                ReadOnlyScoreInfo playerScoreInfo = scoreboard.getPlayerScoreInfo(player, objective);
                if (playerScoreInfo == null) {
                    String var4 = player.getGameProfile().name();
                    if (var4 != null && !var4.isEmpty()) {
                        playerScoreInfo = scoreboard.getPlayerScoreInfo(ScoreHolder.forNameOnly(var4), objective);
                    }
                }
                if (playerScoreInfo == null) {
                    String scoreboardName = player.getScoreboardName();
                    if (scoreboardName != null && !scoreboardName.isEmpty()) {
                        playerScoreInfo = scoreboard.getPlayerScoreInfo(ScoreHolder.forNameOnly(scoreboardName), objective);
                    }
                }
                if (playerScoreInfo != null) {
                    return (float) playerScoreInfo.value();
                }
            } catch (Exception failure) {
            }
            return null;
        } else {
            return null;
        }
    }

    public static float getHealth(LivingEntity entity) {
        if (entity == null) {
            return 0.0F;
        } else if (!isFeatureEnabled()) {
            return entity.getHealth();
        } else {
            Minecraft client = Minecraft.getInstance();
            if (entity instanceof LocalPlayer || entity == client.player) {
                return entity.getHealth();
            } else if (entity instanceof Player player) {
                Float scoreboardHealth = getScoreboardHealth(player);
                if (scoreboardHealth != null) {
                    float var4 = entity.getHealth() + Math.max(0.0F, entity.getAbsorptionAmount());
                    if (scoreboardHealth == (float) Math.floor(var4)) {
                        return entity.getHealth();
                    } else {
                        float var5 = Math.max(0.0F, entity.getAbsorptionAmount());
                        return scoreboardHealth > player.getMaxHealth() && 
                            var5 > 0.0F ? Math.max(0.0F, scoreboardHealth - var5) : Math.max(0.0F, scoreboardHealth);
                    }
                } else {
                    return entity.getHealth();
                }
            } else {
                return entity.getHealth();
            }
        }
    }
}
