package klodovka.klaifmvp.server.trap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Set;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.WorldProjection.ScreenPoint;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import klodovka.klaifmvp.server.trap.TrapEventTracker.Change;
import klodovka.klaifmvp.server.trap.TrapEventTracker.Pos;
import klodovka.klaifmvp.server.trap.TrapEventTracker.Timer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

public final class TrapTimerOverlay {

    private static final Set<String> TERRAIN = Set.of(
        "grass_block", 
        "dirt", 
        "coarse_dirt", 
        "dirt_path", 
        "podzol", 
        "rooted_dirt", 
        "cave_vines", 
        "cave_vines_plant", 
        "short_grass", 
        "tall_grass", 
        "fern", 
        "large_fern");

    private ItemStack trapIcon;

    private long lastRenderMs;

    private ItemStack plastIcon;

    private final TrapEventTracker tracker = new TrapEventTracker();

    private ClientLevel world;

    private void block(Minecraft client, BlockPos pos, BlockState blockState) {
        if (!blockState.isAir() && 
            this.world.hasChunkAt(pos) && 
            !this.world.getBlockState(pos)
            .equals(blockState) && 
            inRange(client, pos.getX(), pos.getZ())) {
            String path = BuiltInRegistries.BLOCK.getKey(blockState.getBlock()).getPath();
            this.tracker.change(new Change(
                new Pos(pos.getX(), pos.getY(), pos.getZ()), 
                TERRAIN.contains(path), 
                path.equals("lodestone") || 
                path.equals("respawn_anchor"), 
                path.equals("smooth_stone"), 
                path.endsWith("_stairs") || 
                path.endsWith("_slab")));
        }
    }

    public void receive(Packet<?> packet) {
        Minecraft client = Minecraft.getInstance();
        if (client.isSameThread() && client.player != null && client.level != null) {
            this.syncWorld(client);
            if (packet instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
                this.block(client, clientboundBlockUpdatePacket.getPos(), clientboundBlockUpdatePacket.getBlockState());
            } else if (packet instanceof ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
                clientboundSectionBlocksUpdatePacket.runUpdates((pos, blockState) -> this.block(client, pos, blockState));
            } else if (packet instanceof ClientboundSoundPacket clientboundSoundPacket) {
                String path = clientboundSoundPacket.getSound().value().location().getPath();
                byte kind;
                if (path.equals("block.piston.extend") && Math.abs(clientboundSoundPacket.getPitch() - 0.5F) < 0.06F) {
                    kind = 0;
                } else if (path.equals("block.anvil.place") && Math.abs(clientboundSoundPacket.getPitch() - 0.5F) < 0.06F) {
                    kind = 1;
                } else {
                    if (!path.equals("entity.ender_dragon.growl")) {
                        return;
                    }
                    kind = 2;
                }
                if (inRange(client, clientboundSoundPacket.getX(), clientboundSoundPacket.getZ())) {
                    this.tracker.sound(kind, clientboundSoundPacket.getX(), clientboundSoundPacket.getY(), clientboundSoundPacket.getZ());
                }
            }
        }
    }

    private void syncWorld(Minecraft client) {
        if (this.world != client.level) {
            this.tracker.reset();
            this.world = client.level;
            this.lastRenderMs = 0L;
        }
    }

    public void tick(Minecraft client) {
        this.syncWorld(client);
        if (this.world != null) {
            this.tracker.tick(pos -> this.world.getBlockState(new BlockPos(pos.x(), pos.y(), pos.z())).isAir());
        }
    }

    private ItemStack icon(boolean var1) {
        if (var1) {
            if (this.trapIcon == null) {
                this.trapIcon = new ItemStack(Items.NETHERITE_SCRAP);
            }
            return this.trapIcon;
        } else {
            if (this.plastIcon == null) {
                this.plastIcon = new ItemStack(Items.DRIED_KELP);
            }
            return this.plastIcon;
        }
    }

    private static boolean inRange(Minecraft client, double var1, double var3) {
        double var5 = client.options.getEffectiveRenderDistance() * 16.0;
        double var7 = var1 - client.player.getX();
        double var9 = var3 - client.player.getZ();
        return var7 * var7 + var9 * var9 <= var5 * var5;
    }

    public void render(Render2DEvent event) {
        Minecraft client = event.getClient();
        this.syncWorld(client);
        if (this.world != null && client.player != null) {
            long lastRenderMs = System.currentTimeMillis();
            long var5 = this.lastRenderMs == 0L ? 16L : Math.min(100L, Math.max(0L, lastRenderMs - this.lastRenderMs));
            this.lastRenderMs = lastRenderMs;
            float var7 = Math.min(1.0F, (float) var5 / 140.0F);
            ArrayList<Timer> timers = new ArrayList<>(this.tracker.timers());
            timers.sort(Comparator.comparingDouble(timer -> client.player.distanceToSqr(timer.x, timer.y, timer.z)));
            ArrayList<float[]> valuesList = new ArrayList();
            for (Timer timer2 : timers) {
                timer2.alpha = timer2.alpha + ((timer2.expired ? 0.0F : 1.0F) - timer2.alpha) * var7;
                if (!(timer2.alpha <= 0.02F)) {
                    ScreenPoint screenPoint = WorldProjection.projectToScreen(client, new Vec3(timer2.x, timer2.labelY(), timer2.z));
                    if (screenPoint != null) {
                        float x = screenPoint.x() - 10.0F;
                        float y = screenPoint.y() - 24.0F;
                        float width = 20.0F;
                        float var16 = 30.0F;
                        if (!(x + width < 0.0F) && 
                            !(y + var16 < 0.0F) && 
                            !(x > client.getWindow()
                            .getGuiScaledWidth()) && 
                            !(y > client.getWindow()
                            .getGuiScaledHeight())) {
                            boolean var17 = false;
                            for (float[] values : valuesList) {
                                if (x < values[0] + width && x + width > values[0] && y < values[1] + var16 && y + var16 > values[1]) {
                                    var17 = true;
                                    break;
                                }
                            }
                            if (!var17) {
                                valuesList.add(new float[] { x, y });
                                int topLeftColor = (int) (220.0F * timer2.alpha) << 24 | 2170661;
                                int color = (int) (255.0F * timer2.alpha) << 24 | 16777215;
                                GuiRenderer.rect(x, y, width, 20.0F).radius(4.0F).color(topLeftColor).draw();
                                GuiRenderer.rect(x + 1.0F, y + 21.0F, width - 2.0F, 9.0F).radius(3.0F).color(topLeftColor).draw();
                                GuiRenderer.flush();
                                Matrix3x2fStack pose = event.getGuiGraphicsExtractor().pose();
                                pose.pushMatrix();
                                try {
                                    pose.translate(x + 3.0F, y + 3.0F);
                                    pose.scale(0.875F);
                                    event.getGuiGraphicsExtractor().item(this.icon(timer2.trap), 0, 0);
                                } finally {
                                    pose.popMatrix();
                                }
                                String var21 = timer2.seconds(this.tracker.tickCount()) + "s";
                                GuiRenderer.text(x + width / 2.0F, y + 22.0F, 7.0F, var21).align(TextAlignment.CENTER).color(color).draw();
                            }
                        }
                    }
                }
            }
        }
    }

    public void reset() {
        this.tracker.reset();
        this.world = null;
        this.lastRenderMs = 0L;
    }
}
