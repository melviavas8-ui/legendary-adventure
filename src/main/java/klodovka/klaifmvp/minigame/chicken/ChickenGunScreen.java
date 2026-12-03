package klodovka.klaifmvp.minigame.chicken;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import java.util.HashSet;
import java.util.Set;
import klodovka.klaifmvp.minigame.chicken.ChickenGunSession.Actor;
import klodovka.klaifmvp.minigame.chicken.ChickenGunSession.Frame;
import klodovka.klaifmvp.minigame.chicken.ChickenGunSession.Frames;
import klodovka.klaifmvp.profile.UserProfile;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public final class ChickenGunScreen extends Screen {

    private long flashUntil;

    private int fireSeq;

    private WeaponType selectedWeapon;

    private long reloadUntil;

    private long hurtUntil;

    private int lastShot;

    private ChickenGunSession session;

    private final Set<Integer> keys = new HashSet<>();

    private boolean captured;

    private int lastHurt;

    private final ChickenGunHud hud;

    private boolean aim;

    private boolean fire;

    private double pitch;

    private boolean haveAngle;

    private final ChickenGunRenderer renderer = new ChickenGunRenderer();

    private int jumpSeq;

    private double angle;

    private boolean scoreboard;

    private long hitUntil;

    private int lastHit;

    public ChickenGunScreen() {
        super(Component.literal("ChickenGun"));
        this.selectedWeapon = WeaponType.AK;
        this.hud = new ChickenGunHud();
    }

    private void sendInput() {
        if (this.session != null) {
            boolean active = this.captured && this.minecraft.isWindowActive();
            double forward = active ? (this.keys.contains(26) ? 1 : 0) - (this.keys.contains(22) ? 1 : 0) : 0.0;
            double strafe = active ? (this.keys.contains(7) ? 1 : 0) - (this.keys.contains(4) ? 1 : 0) : 0.0;
            this.session.input(
                forward, 
                strafe, 
                this.angle, 
                this.pitch, 
                active && 
                this.fire, 
                active && 
                System.nanoTime() < this.reloadUntil, 
                active && 
                this.keys.contains(44), 
                active && 
                (this.keys.contains(224) || 
                this.keys.contains(228) || 
                this.keys.contains(6)), 
                active && 
                this.keys.contains(225), 
                active && 
                this.aim, 
                this.selectedWeapon, 
                this.fireSeq, 
                this.jumpSeq, 
                active);
        }
    }

    @Override
    public void removed() {
        this.capture(false);
        if (this.session != null) {
            this.session.close();
            this.session = null;
        }
        this.renderer.close();
        super.removed();
    }

    @Override
    public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
        if (var7 != 0.0) {
            this.selectedWeapon = this.selectedWeapon.next(var7 > 0.0 ? -1 : 1);
            this.sendInput();
        }
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        long previous = System.nanoTime();
        if (this.session != null) {
            if (this.captured && !this.minecraft.isWindowActive()) {
                this.capture(false);
            }
            Frames frames = this.session.frames();
            Frame frame = frames == null ? null : frames.current();
            Actor actor = frame == null ? null : frame.self();
            if (actor != null && !this.haveAngle) {
                this.angle = actor.angle();
                this.haveAngle = true;
                this.lastShot = actor.shot();
                this.lastHit = actor.hit();
                this.lastHurt = actor.hurt();
            }
            if (actor != null) {
                if (actor.shot() != this.lastShot) {
                    this.flashUntil = previous + 65000000L;
                    this.lastShot = actor.shot();
                    this.sound(false);
                }
                if (actor.hit() != this.lastHit) {
                    this.hitUntil = previous + 180000000L;
                    this.lastHit = actor.hit();
                    this.sound(true);
                }
                if (actor.hurt() != this.lastHurt) {
                    this.hurtUntil = previous + 140000000L;
                    this.lastHurt = actor.hurt();
                }
            }
            this.sendInput();
            Window window = this.minecraft.getWindow();
            this.renderer.draw(
                guiGraphicsExtractor, 
                this.session.map(), 
                frames, 
                this.angle, 
                this.pitch, 
                this.width, 
                this.height, 
                window.getScreenWidth(), 
                window.getScreenHeight(), 
                previous, 
                this.moving(), 
                previous < this.flashUntil);
            RenderContext.enter2D(this.minecraft.gui, guiGraphicsExtractor, this.minecraft.getDeltaTracker());
            try {
                GuiRenderer.beginFrame();
                GuiRenderer.nextLayer();
                this.renderer.drawLabels(this.width, this.height);
                this.renderer.drawDamageNumbers(this.width, this.height, previous);
                this.hud.draw(
                    this.width, 
                    this.height, 
                    var2, 
                    var3, 
                    this.captured, 
                    frame, 
                    this.session.status(), 
                    previous, 
                    this.moving(), 
                    this.selectedWeapon);
                if (this.scoreboard) {
                    this.hud.scoreboard(this.width, this.height, frame);
                }
            } finally {
                try {
                    GuiRenderer.flush();
                } finally {
                    RenderContext.exit2D();
                }
            }
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseEvent) {
        if (mouseEvent.button() == 1) {
            this.fire = false;
        }
        if (mouseEvent.button() == 3) {
            this.aim = false;
        }
        this.sendInput();
        return true;
    }

    private void sound(boolean var1) {
        if (this.minecraft.getSoundManager() != null) {
            this.minecraft.getSoundManager()
                .play(SimpleSoundInstance.forUI(var1 ? SoundEvents.EXPERIENCE_ORB_PICKUP : (this.selectedWeapon == WeaponType.DEAGLE ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.FIREWORK_ROCKET_BLAST), var1 ? 1.6F : (this.selectedWeapon == WeaponType.SHOTGUN ? 0.65F : 1.15F), var1 ? 0.35F : 0.28F));
        }
    }

    private void capture(boolean captured) {
        this.captured = captured;
        this.fire = false;
        this.aim = false;
        this.keys.clear();
        this.scoreboard = false;
        Window window = this.minecraft.getWindow();
        if (captured) {
            InputConstants.grabMouse(window, window.getScreenWidth() / 2.0, window.getScreenHeight() / 2.0);
        } else {
            InputConstants.releaseMouse(window, window.getScreenWidth() / 2.0, window.getScreenHeight() / 2.0);
        }
        this.minecraft.mouseHandler.resyncMousePosition();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseEvent, boolean var2) {
        if (mouseEvent.button() == 3) {
            if (this.captured) {
                this.aim = true;
                this.sendInput();
            }
            return true;
        } else if (mouseEvent.button() != 1) {
            return true;
        } else {
            if (!this.captured) {
                if (ChickenGunHud.closeHit(this.width, mouseEvent.x(), mouseEvent.y())) {
                    this.onClose();
                    return true;
                }
                int index = ChickenGunHud.weaponHit(this.width, this.height, mouseEvent.x(), mouseEvent.y());
                if (index >= 0) {
                    this.selectedWeapon = WeaponType.values()[index];
                    this.sendInput();
                    return true;
                }
                if (ChickenGunHud.deployHit(this.width, this.height, mouseEvent.x(), mouseEvent.y())) {
                    this.capture(true);
                }
            } else {
                this.fire = true;
                this.fireSeq = this.fireSeq + 1 & 2147483647;
                this.sendInput();
            }
            return true;
        }
    }

    private boolean moving() {
        return this.keys.contains(26) || this.keys.contains(4) || this.keys.contains(22) || this.keys.contains(7);
    }

    public boolean capturesMouse() {
        return this.captured;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        int var2 = keyEvent.key();
        if (var2 == 41) {
            if (this.captured) {
                this.capture(false);
            } else {
                this.onClose();
            }
            return true;
        } else if (var2 == 43) {
            this.scoreboard = true;
            return true;
        } else if (var2 >= 30 && var2 <= 32) {
            this.selectedWeapon = WeaponType.values()[var2 - 30];
            this.sendInput();
            return true;
        } else if (var2 == 5) {
            this.capture(false);
            return true;
        } else {
            if (this.captured) {
                boolean var3 = this.keys.add(var2);
                if (var3 && var2 == 44) {
                    this.jumpSeq = this.jumpSeq + 1 & 2147483647;
                }
                if (var2 == 21) {
                    this.reloadUntil = System.nanoTime() + 200000000L;
                }
                this.sendInput();
            }
            return true;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (!this.minecraft.isWindowActive() && this.captured) {
            this.capture(false);
        }
        KeyMapping.releaseAll();
        this.sendInput();
    }

    @Override
    protected void init() {
        if (this.session == null) {
            String name = UserProfile.getInstance().username();
            if (name == null || name.isBlank()) {
                name = this.minecraft.player == null ? "Chicken" : this.minecraft.player.getGameProfile().name();
            }
            this.session = new ChickenGunSession(name);
        }
        KeyMapping.releaseAll();
        this.capture(false);
    }

    @Override
    public boolean keyReleased(KeyEvent keyEvent) {
        this.keys.remove(keyEvent.key());
        if (keyEvent.key() == 43) {
            this.scoreboard = false;
        }
        this.sendInput();
        return true;
    }

    public void look(double var1, double var3) {
        if (this.captured && this.minecraft.isWindowActive()) {
            double var5 = this.aim ? 0.55 : 1.0;
            this.angle = (this.angle + var1 * 0.0028 * var5) % (Math.PI * 2);
            this.pitch = Math.clamp(this.pitch - var3 * 0.0022 * var5, -1.2, 1.2);
        }
    }
}
