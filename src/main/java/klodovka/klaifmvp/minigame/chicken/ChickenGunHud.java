package klodovka.klaifmvp.minigame.chicken;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;
import klodovka.klaifmvp.minigame.chicken.ChickenGunSession.Actor;
import klodovka.klaifmvp.minigame.chicken.ChickenGunSession.Frame;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.gui.GuiRenderer;

public final class ChickenGunHud {

    private static final int RED = -755352;

    private static final int AMBER = -14756;

    private float spread;

    private long hitAt;

    private float health = 100.0F;

    private int hurt;

    private long headAt;

    private long previous;

    private static final int WHITE = -724503;

    private static final int GREEN = -7810396;

    private static final int INK = -350740449;

    private long killAt;

    private int kills;

    private static final int MUTED = -6050903;

    private int hit;

    private int shot;

    private int heads;

    private boolean initialized;

    private long hurtAt;

    private static float ui(int var0, int var1) {
        return Math.min(scale(var0), var1 / 560.0F);
    }

    public static boolean closeHit(int var0, double var1, double var3) {
        float var5 = scale(var0);
        return var1 >= var0 - 60.0F * var5 && var1 <= var0 - 14.0F * var5 && var3 >= 14.0F * var5 && var3 <= 60.0F * var5;
    }

    private static void cross(float var0, float var1, float var2, float width, int topLeftColor, float var5) {
        box(var0 - var2 - width, var1 - var5, width, 2.0F * var5, topLeftColor);
        box(var0 + var2, var1 - var5, width, 2.0F * var5, topLeftColor);
        box(var0 - var5, var1 - var2 - width, 2.0F * var5, width, topLeftColor);
        box(var0 - var5, var1 + var2, 2.0F * var5, width, topLeftColor);
    }

    public void scoreboard(int var1, int var2, Frame frame) {
        if (frame != null) {
            float var4 = ui(var1, var2);
            ArrayList list = new ArrayList<>(frame.players());
            list.sort(Comparator.comparingInt(Actor::kills).reversed());
            float width = 480.0F * var4;
            float height = (list.size() * 27 + 72) * var4;
            float x = (var1 - width) / 2.0F;
            float y = (var2 - height) / 2.0F;
            panel(x, y, width, height);
            text(x + 18.0F * var4, y + 17.0F * var4, 13.0F * var4, "ТАБЛИЦА МАТЧА", -14756, 700);
            text(x + width - 161.0F * var4, y + 21.0F * var4, 9.0F * var4, "УБ. / СМ.    В ГОЛОВУ", -6050903, 600);
            for (int index = 0; index < list.size(); index++) {
                Actor actor = (Actor) list.get(index);
                float y2 = y + (52 + index * 27) * var4;
                text(
                    x + 18.0F * var4, 
                    y2, 
                    11.0F * var4, 
                    (actor.bot() ? "[БОТ] " : "") + actor.name(), 
                    actor.id()
                    .equals(frame.you()) ? -7810396 : -724503, 
                    500);
                text(x + width - 150.0F * var4, y2, 11.0F * var4, actor.kills() + " / " + actor.deaths(), -724503, 600);
                text(x + width - 52.0F * var4, y2, 11.0F * var4, actor.headshots() + "", -14756, 600);
            }
        }
    }

    private static void text(float x, float y, float size, String var3, int color, int var5) {
        GuiRenderer.text(x, y, size, var3).font(Fonts.sfPro(var5)).color(color).draw();
    }

    private static void diagonal(float var0, float var1, int var2, int var3, float var4, int topLeftColor, float width) {
        int var7 = Math.max(2, (int) Math.ceil(var4));
        for (int index = 0; index <= var7; index++) {
            float var9 = (float) index / var7 * var4;
            box(var0 + var2 * var9 - width / 2.0F, var1 + var3 * var9 - width / 2.0F, width, width, topLeftColor);
        }
    }

    public static float scale(int var0) {
        return Math.clamp(var0 / 960.0F, 0.55F, 1.6F);
    }

    private static void center(int var0, float y, float size, String var3, int color) {
        text((var0 - Fonts.sfPro(600).measureWidth(var3, size, 0.0F)) / 2.0F, y, size, var3, color, 600);
    }

    public void draw(
        int width, 
        int height, 
        int var3, 
        int var4, 
        boolean var5, 
        Frame frame, 
        String var7, 
        long previous, 
        boolean var10, 
        WeaponType weaponType) {
        float width2 = ui(width, height);
        float var13 = this.previous == 0L ? 0.0F : Math.clamp((float) (previous - this.previous) / 1.0E9F, 0.0F, 0.1F);
        this.previous = previous;
        Actor actor = frame == null ? null : frame.self();
        if (actor != null) {
            if (!this.initialized) {
                this.shot = actor.shot();
                this.hit = actor.hit();
                this.hurt = actor.hurt();
                this.kills = actor.kills();
                this.heads = actor.headshots();
                this.health = actor.hp();
                this.initialized = true;
            }
            if (this.shot != actor.shot()) {
                this.spread = this.spread + (actor.loadout() == WeaponType.DEAGLE ? 9.0F : 4.0F);
                this.shot = actor.shot();
            }
            if (this.hit != actor.hit()) {
                this.hitAt = previous;
                this.hit = actor.hit();
            }
            if (this.hurt != actor.hurt()) {
                this.hurtAt = previous;
                this.hurt = actor.hurt();
            }
            if (this.kills != actor.kills()) {
                this.killAt = previous;
                this.kills = actor.kills();
            }
            if (this.heads != actor.headshots()) {
                this.headAt = previous;
                this.heads = actor.headshots();
            }
            this.health = approach(this.health, actor.hp(), var13, 12.0F);
        }
        this.spread = approach(this.spread, var10 ? 3.0F : 0.0F, var13, 14.0F);
        if (previous - this.hurtAt < 300000000L) {
            int topLeftColor = alpha(-755352, 0.55F * (1.0F - (float) (previous - this.hurtAt) / 3.0E8F));
            box(0.0F, 0.0F, width, 5.0F * width2, topLeftColor);
            box(0.0F, height - 5.0F * width2, width, 5.0F * width2, topLeftColor);
            box(0.0F, 0.0F, 5.0F * width2, height, topLeftColor);
            box(width - 5.0F * width2, 0.0F, 5.0F * width2, height, topLeftColor);
        }
        panel(18.0F * width2, 18.0F * width2, 210.0F * width2, 51.0F * width2);
        text(30.0F * width2, 27.0F * width2, 15.0F * width2, "CHICKEN GUN", -724503, 700);
        text(
            30.0F * width2, 
            49.0F * width2, 
            9.0F * width2, 
            frame == null ? "ПОДКЛЮЧЕНИЕ" : (frame.humans() == 1 ? "ФЕРМА / ТРЕНИРОВКА" : "ФЕРМА / " + frame.humans() + " ИГРОКОВ"), 
            -7810396, 
            600);
        if (actor != null) {
            panel(width / 2.0F - 77.0F * width2, 18.0F * width2, 154.0F * width2, 44.0F * width2);
            center(width, 26.0F * width2, 10.0F * width2, "УБИЙСТВА    /    СМЕРТИ", -6050903);
            center(width, 42.0F * width2, 13.0F * width2, actor.kills() + "          " + actor.deaths(), -724503);
            panel(18.0F * width2, height - 81.0F * width2, 201.0F * width2, 63.0F * width2);
            text(30.0F * width2, height - 70.0F * width2, 10.0F * width2, "ЗДОРОВЬЕ", -6050903, 600);
            text(30.0F * width2, height - 56.0F * width2, 24.0F * width2, actor.hp() + "", -724503, 700);
            text(90.0F * width2, height - 43.0F * width2, 10.0F * width2, "/ 100", -6050903, 500);
            box(30.0F * width2, height - 28.0F * width2, 177.0F * width2, 3.0F * width2, -12498107);
            box(
                30.0F * width2, 
                height - 28.0F * width2, 
                177.0F * width2 * Math.clamp(this.health / 100.0F, 0.0F, 1.0F), 
                3.0F * width2, 
                this.health > 30.0F ? -7810396 : -755352);
            String var33 = actor.crouch() ? "ПРИСЕД" : (actor.elevation() > 0.03 ? "В ВОЗДУХЕ" : (actor.sprint() ? "СПРИНТ" : (actor.aiming() ? "ПРИЦЕЛ" : "")));
            text(18.0F * width2, height - 103.0F * width2, 10.0F * width2, var33, -7810396, 600);
            WeaponType weaponType2 = actor.loadout();
            float x = width - 235.0F * width2;
            float y = height - 107.0F * width2;
            panel(x, y, 217.0F * width2, 89.0F * width2);
            text(x + 12.0F * width2, y + 10.0F * width2, 11.0F * width2, weaponType2.label(), -724503, 700);
            text(x + 12.0F * width2, y + 29.0F * width2, 29.0F * width2, actor.ammo() + "", actor.ammo() <= 2 ? -755352 : -724503, 700);
            text(x + 63.0F * width2, y + 44.0F * width2, 12.0F * width2, "/ " + actor.magazine(), -6050903, 500);
            text(x + 159.0F * width2, y + 41.0F * width2, 10.0F * width2, "R  /  ∞", -14756, 600);
            int var19 = Math.max(1, Math.min(60, actor.magazine()));
            float var20 = 190.0F / var19;
            for (int index = 0; index < var19; index++) {
                box(
                    x + 12.0F * width2 + index * var20 * width2, 
                    y + 73.0F * width2, 
                    (var20 - 1.5F) * width2, 
                    4.0F * width2, 
                    index < actor.ammo() ? -14756 : -12498107);
            }
            float var36 = width / 2.0F;
            float var22 = height / 2.0F;
            if (actor.hp() > 0) {
                float var23 = (actor.aiming() ? 2.0F : 5.0F + this.spread) * width2;
                int topLeftColor2 = actor.loadout() == WeaponType.SHOTGUN ? -14756 : -724503;
                cross(var36, var22, var23, 6.0F * width2, topLeftColor2, width2);
                if (previous - this.hitAt < 200000000L) {
                    for (int var28 : new int[] { -1, 1 }) {
                        for (int var32 : new int[] { -1, 1 }) {
                            diagonal(
                                var36 + var28 * 7 * width2, 
                                var22 + var32 * 7 * width2, 
                                var28, 
                                var32, 
                                5.0F * width2, 
                                previous - this.headAt < 200000000L ? -755352 : -14756, 
                                width2);
                        }
                    }
                    text(var36 + 19.0F * width2, var22 - 19.0F * width2, 11.0F * width2, actor.damage() + "", -724503, 700);
                }
                if (previous - this.headAt < 700000000L) {
                    center(width, var22 + 31.0F * width2, 10.0F * width2, "В ГОЛОВУ", -755352);
                }
                float var41 = Math.max(0.0F, actor.shield() - (float) (previous - frame.received()) / 1.0E9F);
                if (var41 > 0.0F) {
                    center(width, 82.0F * width2, 10.0F * width2, "ЗАЩИТА ПОСЛЕ ВОЗРОЖДЕНИЯ", -7810396);
                }
            }
            float var37 = Math.max(0.0F, actor.reload() - (float) (previous - frame.received()) / 1.0E9F);
            if (var37 > 0.0F) {
                float var38 = Math.clamp(1.0F - var37 / Math.max(0.1F, actor.reloadTime()), 0.0F, 1.0F);
                center(width, height - 97.0F * width2, 10.0F * width2, String.format(Locale.ROOT, "ПЕРЕЗАРЯДКА  %.1f", var37), -14756);
                box(var36 - 80.0F * width2, height - 76.0F * width2, 160.0F * width2, 3.0F * width2, -12498107);
                box(var36 - 80.0F * width2, height - 76.0F * width2, 160.0F * width2 * var38, 3.0F * width2, -14756);
            }
            if (previous - this.killAt < 1100000000L && this.killAt != 0L) {
                center(width, height * 0.28F, 14.0F * width2, "+1 УСТРАНЕНИЕ", -14756);
            }
            for (int index2 = 0; index2 < 3; index2++) {
                float x2 = var36 - 115.0F * width2 + index2 * 78 * width2;
                box(x2, height - 49.0F * width2, 74.0F * width2, 24.0F * width2, weaponType.ordinal() == index2 ? -350740449 : 1696079903);
                if (weaponType.ordinal() == index2) {
                    box(x2, height - 27.0F * width2, 74.0F * width2, 2.0F * width2, -14756);
                }
                text(
                    x2 + 7.0F * width2, 
                    height - 42.0F * width2, 
                    9.0F * width2, 
                    index2 + 1 + " " + new String[] { "AK-47", "ДИГЛ", "ДРОБЬ" }[index2], 
                    weaponType.ordinal() == index2 ? -14756 : -6050903, 
                    600);
            }
            int var40 = 0;
            for (String var44 : frame.events()) {
                if (var44.length() > 60) {
                    var44 = var44.substring(0, 57) + "…";
                }
                float var45 = Fonts.sfPro(500).measureWidth(var44, 9.0F * width2, 0.0F);
                panel(width - var45 - 34.0F * width2, 81.0F * width2 + var40 * 24 * width2, var45 + 16.0F * width2, 21.0F * width2);
                text(
                    width - var45 - 26.0F * width2, 
                    87.0F * width2 + var40++ * 24 * width2, 
                    9.0F * width2, 
                    var44, 
                    var44.endsWith("HS") ? -14756 : -724503, 
                    500);
            }
            if (actor.hp() <= 0) {
                box(0.0F, 0.0F, width, height, -1307436776);
                center(width, height * 0.36F, 25.0F * width2, "ТЕБЯ ПОДЖАРИЛИ", -724503);
                center(
                    width, 
                    height * 0.36F + 37.0F * width2, 
                    12.0F * width2, 
                    String.format(Locale.ROOT, "Возрождение через %.1f с", Math.max(0.0, actor.respawn() - (previous - frame.received()) / 1.0E9)), 
                    -14756);
            }
        }
        if (!var5) {
            this.loadout(width, height, var3, var4, width2, actor == null ? var7 : "Выбери оружие и выходи на арену", weaponType);
        }
        GuiRenderer.nextLayer();
        float var34 = scale(width);
        boolean var35 = !var5 && closeHit(width, var3, var4);
        box(width - 60.0F * var34, 14.0F * var34, 46.0F * var34, 46.0F * var34, var35 ? -755352 : -350740449);
        diagonal(width - 43.0F * var34, 31.0F * var34, 1, 1, 12.0F * var34, -724503, 2.0F * var34);
        diagonal(width - 31.0F * var34, 31.0F * var34, -1, 1, 12.0F * var34, -724503, 2.0F * var34);
    }

    private void loadout(int width, int height, int var3, int var4, float var5, String var6, WeaponType weaponType) {
        box(0.0F, 0.0F, width, height, -15327715);
        text(30.0F * var5, 25.0F * var5, 13.0F * var5, "DAAMKY / CHICKEN GUN", -6050903, 600);
        center(width, height * 0.21F, 36.0F * var5, "ПТИЦЕФАБРИКА", -724503);
        center(width, height * 0.21F + 48.0F * var5, 12.0F * var5, var6, -6050903);
        center(width, height * 0.49F - 28.0F * var5, 10.0F * var5, "СНАРЯЖЕНИЕ   /   1 — 3 ИЛИ КОЛЕСО МЫШИ", -14756);
        float var8 = (width - 684.0F * var5) / 2.0F;
        float y = height * 0.49F;
        for (WeaponType weaponType2 : WeaponType.values()) {
            int var14 = weaponType2.ordinal();
            float x = var8 + var14 * 232 * var5;
            boolean var16 = weaponType2 == weaponType;
            boolean var17 = weaponHit(width, height, var3, var4) == var14;
            box(x, y, 220.0F * var5, 116.0F * var5, var17 ? -13615818 : -14537433);
            box(x, y, 220.0F * var5, 2.0F * var5, var16 ? -14756 : -12233910);
            text(x + 13.0F * var5, y + 12.0F * var5, 10.0F * var5, "0" + (var14 + 1), var16 ? -14756 : -6050903, 600);
            weaponIcon(x + 65.0F * var5, y + 27.0F * var5, var5, weaponType2, var16 ? -724503 : -6050903);
            text(x + 13.0F * var5, y + 60.0F * var5, 12.0F * var5, weaponType2.label(), -724503, 700);
            text(
                x + 13.0F * var5, 
                y + 79.0F * var5, 
                9.0F * var5, 
                weaponType2.description() + " / " + weaponType2.magazine() + " ПАТР.", 
                -6050903, 
                500);
            text(
                x + 13.0F * var5, 
                y + 98.0F * var5, 
                9.0F * var5, 
                "ТЕЛО " + weaponType2.body() + "  /  ГОЛОВА " + weaponType2.head(), 
                var16 ? -14756 : -6050903, 
                600);
        }
        float x2 = (width - 220.0F * var5) / 2.0F;
        float y2 = y + 136.0F * var5;
        box(x2, y2, 220.0F * var5, 40.0F * var5, deployHit(width, height, var3, var4) ? -10362 : -14756);
        center(width, y2 + 13.0F * var5, 12.0F * var5, "НА АРЕНУ", -15196129);
        center(width, height - 42.0F * var5, 10.0F * var5, "SPACE — ПРЫЖОК   CTRL / C — ПРИСЕД   SHIFT — СПРИНТ   ПКМ — ПРИЦЕЛ", -6050903);
        center(
            width, 
            height - 23.0F * var5, 
            9.0F * var5, 
            "WASD — ДВИЖЕНИЕ   R — ПЕРЕЗАРЯДКА   B — ОРУЖИЕ   TAB — СЧЁТ   ESC — КУРСОР", 
            -6050903);
    }

    public static int weaponHit(int var0, int var1, double var2, double var4) {
        float var6 = ui(var0, var1);
        float var7 = (var0 - 684.0F * var6) / 2.0F;
        float var8 = var1 * 0.49F;
        for (int index = 0; index < 3; index++) {
            if (inside(var2, var4, var7 + index * 232 * var6, var8, 220.0F * var6, 116.0F * var6)) {
                return index;
            }
        }
        return -1;
    }

    private static void panel(float x, float y, float width, float height) {
        box(x, y, width, height, -350740449);
    }

    private static boolean inside(double var0, double var2, float var4, float var5, float var6, float var7) {
        return var0 >= var4 && var0 <= var4 + var6 && var2 >= var5 && var2 <= var5 + var7;
    }

    private static int alpha(int var0, float var1) {
        return (int) (Math.clamp(var1, 0.0F, 1.0F) * 255.0F) << 24 | var0 & 16777215;
    }

    private static float approach(float var0, float var1, float var2, float var3) {
        return var0 + (var1 - var0) * (1.0F - (float) Math.exp(-var2 * var3));
    }

    private static void box(float x, float y, float width, float height, int topLeftColor) {
        if (width > 0.0F && height > 0.0F) {
            GuiRenderer.rect(x, y, width, height).radius(3.0F).color(topLeftColor).draw();
        }
    }

    private static void weaponIcon(float x, float y, float var2, WeaponType weaponType, int topLeftColor) {
        float var5 = weaponType == WeaponType.DEAGLE ? 61.0F : 110.0F;
        box(x, y, var5 * var2, 7.0F * var2, topLeftColor);
        box(x + 8.0F * var2, y + 7.0F * var2, 35.0F * var2, 9.0F * var2, topLeftColor);
        box(x + 11.0F * var2, y + 16.0F * var2, 8.0F * var2, 16.0F * var2, topLeftColor);
        if (weaponType != WeaponType.DEAGLE) {
            box(x - 17.0F * var2, y + 7.0F * var2, 24.0F * var2, 8.0F * var2, topLeftColor);
            box(x + 40.0F * var2, y + 15.0F * var2, 9.0F * var2, 18.0F * var2, topLeftColor);
        }
        if (weaponType == WeaponType.SHOTGUN) {
            box(x + 65.0F * var2, y + 9.0F * var2, 28.0F * var2, 8.0F * var2, topLeftColor);
        }
    }

    public static boolean deployHit(int var0, int var1, double var2, double var4) {
        float var6 = ui(var0, var1);
        return inside(var2, var4, (var0 - 220.0F * var6) / 2.0F, var1 * 0.49F + 136.0F * var6, 220.0F * var6, 40.0F * var6);
    }
}
