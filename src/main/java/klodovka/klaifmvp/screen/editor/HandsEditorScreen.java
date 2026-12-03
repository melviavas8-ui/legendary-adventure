package klodovka.klaifmvp.screen.editor;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.visual.ShaderHandsModule;
import klodovka.klaifmvp.module.impl.visual.ViewModelModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState.HandRenderSelection;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector4f;

public final class HandsEditorScreen extends Screen {

    private final CameraType previousCamera;

    public static HumanoidArm drawingArm;

    private static HandsEditorScreen current;

    private final double[][] axes;

    private static ShaderHandsModule outline;

    private double startX;

    private final Screen previousScreen;

    private double[] dragAxes;

    private static final float SAVE_TOP = 16.0F;

    private final ViewModelModule feature;

    private boolean finished;

    private double originalX;

    private static final float SAVE_FONT = 10.5F;

    private double originalY;

    private final List<Vector2f>[] points;

    private static final float SAVE_WIDTH = 96.0F;

    private double startY;

    private static final float SAVE_HEIGHT = 25.5F;

    private final Matrix4f projection;

    private HumanoidArm dragging;

    private final double[][] draft = new double[2][3];

    private final Object world;

    public static float offset(HumanoidArm humanoidArm, int index2) {
        return current == null ? 0.0F : (float) current.draft[index(humanoidArm)][index2];
    }

    // $VF: Removed empty exception range
    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        RenderContext.enter2D(this.minecraft.gui, guiGraphicsExtractor, this.minecraft.getDeltaTracker());
        try {
            GuiRenderer.beginFrame();
            boolean var5 = this.saveHovered(var2, var3);
            GuiRenderer.rect(this.width / 2.0F - 48.0F, 16.0F, 96.0F, 25.5F)
                .radius(8.25F)
                .color(var5 ? -198432467 : -350414053)
                .blur(16.5F)
                .border(0.75F, var5 ? AccentColors.getAccent() : 905969663)
                .draw();
            SdfFont sdfFont = Fonts.googleSans(500);
            String var7 = "Сохранить";
            GuiRenderer.text(this.width / 2.0F - sdfFont.measureWidth(var7, 10.5F, 0.0F) / 2.0F, sdfFont.centeredTextY(28.75F, 10.5F), 10.5F, var7)
                .font(sdfFont)
                .color(-1)
                .draw();
            GuiRenderer.flush();
        } finally {
            RenderContext.exit2D();
        }
    }

    @Override
    protected void init() {
        KeyMapping.releaseAll();
        this.minecraft.mouseHandler.releaseMouse();
    }

    public static void capture(ItemStackRenderState itemStackRenderState, PoseStack pose) {
        if (current != null && drawingArm != null) {
            HandsEditorScreen handsEditorScreen = current;
            int index2 = index(drawingArm);
            Matrix4f matrix = new Matrix4f(handsEditorScreen.projection).mul(RenderSystem.getModelViewStack()).mul(pose.last().pose());
            itemStackRenderState.visitExtents(vector -> {
                Vector2f vector2 = handsEditorScreen.project(matrix, vector.x(), vector.y(), vector.z());
                if (vector2 != null) {
                    handsEditorScreen.points[index2].add(vector2);
                }
            });
        }
    }

    private static int index(HumanoidArm humanoidArm) {
        return humanoidArm == HumanoidArm.LEFT ? 0 : 1;
    }

    private HumanoidArm hit(double var1, double var3) {
        boolean var5 = EditorGeometry.contains(EditorGeometry.hull(this.points[0]), var1, var3);
        boolean var6 = EditorGeometry.contains(EditorGeometry.hull(this.points[1]), var1, var3);
        if (var5 && var6) {
            return var1 < this.width / 2.0 ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
        } else {
            return var5 ? HumanoidArm.LEFT : (var6 ? HumanoidArm.RIGHT : null);
        }
    }

    public static boolean active() {
        return current != null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseEvent, boolean var2) {
        if (mouseEvent.button() != 1) {
            return true;
        } else if (this.saveHovered(mouseEvent.x(), mouseEvent.y())) {
            this.finish(true, true);
            return true;
        } else {
            this.dragging = this.hit(mouseEvent.x(), mouseEvent.y());
            this.setDragging(this.dragging != null);
            if (this.dragging != null) {
                int index2 = index(this.dragging);
                this.dragAxes = (double[]) this.axes[index2].clone();
                this.startX = mouseEvent.x();
                this.startY = mouseEvent.y();
                this.originalX = this.draft[index2][0];
                this.originalY = this.draft[index2][1];
            }
            return true;
        }
    }

    public static void open() {
        Minecraft client = Minecraft.getInstance();
        if (!active() && client.player != null && client.level != null && !client.player.isSpectator()) {
            ViewModelModule feature = ModuleManager.INSTANCE.getFeature(ViewModelModule.class);
            if (feature != null) {
                HandsEditorScreen current2 = new HandsEditorScreen(feature, client);
                ClickGuiManager.suspendForViewModel();
                current = current2;
                client.options.setCameraType(CameraType.FIRST_PERSON);
                client.gui.setScreen(current2);
                if (client.gui.screen() != current2) {
                    current = null;
                    client.options.setCameraType(current2.previousCamera);
                    ClickGuiManager.resumeFromViewModel(client);
                }
            }
        }
    }

    private boolean saveHovered(double var1, double var3) {
        return var1 >= this.width / 2.0 - 48.0 && var1 <= this.width / 2.0 + 48.0 && var3 >= 16.0 && var3 <= 41.5;
    }

    @Override
    public boolean mouseScrolled(double startX, double startY, double var5, double var7) {
        HumanoidArm humanoidArm = this.dragging != null ? this.dragging : this.hit(startX, startY);
        if (humanoidArm != null && var7 != 0.0) {
            int index2 = index(humanoidArm);
            this.draft[index2][2] = EditorGeometry.clamp(this.draft[index2][2] - var7 * 0.05);
            if (this.dragging != null) {
                this.startX = startX;
                this.startY = startY;
                this.originalX = this.draft[index2][0];
                this.originalY = this.draft[index2][1];
                this.dragAxes = (double[]) this.axes[index2].clone();
            }
        }
        return true;
    }

    private Vector2f project(Matrix4f matrix, float var2, float var3, float var4) {
        Vector4f vector = new Vector4f(var2, var3, var4, 1.0F).mul(matrix);
        if (!(vector.w <= 0.001F) && Float.isFinite(vector.w)) {
            Window window = Minecraft.getInstance().getWindow();
            return new Vector2f((vector.x / vector.w * 0.5F + 0.5F) * window.getGuiScaledWidth(), (0.5F - vector.y / vector.w * 0.5F) * window.getGuiScaledHeight());
        } else {
            return null;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (keyEvent.key() == 41) {
            this.onClose();
        }
        return true;
    }

    public static void dragAxes(PoseStack pose, HumanoidArm humanoidArm) {
        if (current != null) {
            HandsEditorScreen handsEditorScreen = current;
            Matrix4f matrix = new Matrix4f(handsEditorScreen.projection).mul(RenderSystem.getModelViewStack()).mul(pose.last().pose());
            int index2 = index(humanoidArm);
            float var5 = (humanoidArm == HumanoidArm.RIGHT ? 0.56F : -0.56F) + (float) handsEditorScreen.draft[index2][0];
            float var6 = -0.52F + (float) handsEditorScreen.draft[index2][1];
            float var7 = -0.72F + (float) handsEditorScreen.draft[index2][2];
            Vector2f vector = handsEditorScreen.project(matrix, var5, var6, var7);
            Vector2f vector2 = handsEditorScreen.project(matrix, var5 + 0.01F, var6, var7);
            Vector2f vector3 = handsEditorScreen.project(matrix, var5, var6 + 0.01F, var7);
            if (vector != null && vector2 != null && vector3 != null) {
                handsEditorScreen.axes[index2] = new double[] { (vector2.x - vector.x) / 0.01, (vector3.x - vector.x) / 0.01, (vector2.y - vector.y) / 0.01, (vector3.y - vector.y) / 0.01 };
            }
        }
    }

    @Override
    public void removed() {
        current = null;
        drawingArm = null;
        this.minecraft.options.setCameraType(this.previousCamera);
        if (!this.finished) {
            ClickGuiManager.discardViewModel();
        }
        super.removed();
    }

    private HandsEditorScreen(ViewModelModule feature, Minecraft client) {
        super(Component.literal("Custom Settings"));
        this.axes = new double[2][4];
        this.projection = new Matrix4f();
        this.feature = feature;
        this.previousScreen = client.gui.screen();
        this.previousCamera = client.options.getCameraType();
        this.world = client.level;
        this.points = new List[] { new ArrayList(), new ArrayList() };
        this.draft[0] = new double[] { feature.leftX.getValue(), feature.leftY.getValue(), feature.leftZ.getValue() };
        this.draft[1] = new double[] { feature.rightX.getValue(), feature.rightY.getValue(), feature.rightZ.getValue() };
    }

    @Override
    public void onClose() {
        this.finish(false, true);
    }

    public static ShaderHandsModule outlineStyle() {
        if (outline == null) {
            outline = new ShaderHandsModule();
            outline.effects.setValue(Set.of("Outline"));
            outline.outlineThickness.setValue(0.4);
        }
        return outline;
    }

    public static void preview(LocalPlayer player, FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState) {
        if (active()) {
            Minecraft client = Minecraft.getInstance();
            boolean var3 = player.getMainArm() == HumanoidArm.RIGHT;
            firstPersonHandsAndItemsRenderState.mainHandItem = new ItemStack(var3 ? Items.NETHERITE_SWORD : Items.PLAYER_HEAD);
            firstPersonHandsAndItemsRenderState.offHandItem = new ItemStack(var3 ? Items.PLAYER_HEAD : Items.NETHERITE_SWORD);
            firstPersonHandsAndItemsRenderState.mainHandHeight = firstPersonHandsAndItemsRenderState.oldMainHandHeight = firstPersonHandsAndItemsRenderState.offHandHeight = firstPersonHandsAndItemsRenderState.oldOffHandHeight = 1.0F;
            firstPersonHandsAndItemsRenderState.mainHandSwapScale = firstPersonHandsAndItemsRenderState.offHandSwapScale = 1.0F;
            firstPersonHandsAndItemsRenderState.viewXRot = firstPersonHandsAndItemsRenderState.xBob = client.gameRenderer.mainCamera()
                .xRot();
            firstPersonHandsAndItemsRenderState.viewYRot = firstPersonHandsAndItemsRenderState.yBob = client.gameRenderer.mainCamera()
                .yRot();
            firstPersonHandsAndItemsRenderState.handRenderSelection = HandRenderSelection.RENDER_BOTH_HANDS;
            firstPersonHandsAndItemsRenderState.isScoping = false;
            firstPersonHandsAndItemsRenderState.useItemRemainingTicks = 0;
            client.getItemModelResolver()
                .updateForLiving(firstPersonHandsAndItemsRenderState.mainHandRenderState, firstPersonHandsAndItemsRenderState.mainHandItem, var3 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, player);
            client.getItemModelResolver()
                .updateForLiving(firstPersonHandsAndItemsRenderState.offHandRenderState, firstPersonHandsAndItemsRenderState.offHandItem, var3 ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, player);
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent mouseEvent, double var2, double var4) {
        if (this.dragging == null) {
            return true;
        } else {
            int index2 = index(this.dragging);
            double[] values = EditorGeometry.drag(
                this.originalX, 
                this.originalY, 
                mouseEvent.x() - this.startX, 
                mouseEvent.y() - this.startY, 
                this.dragAxes);
            this.draft[index2][0] = values[0];
            this.draft[index2][1] = values[1];
            return true;
        }
    }

    public static void beginHands(Projection projection) {
        if (current != null) {
            projection.getMatrix(current.projection);
            current.points[0].clear();
            current.points[1].clear();
            drawingArm = null;
        }
    }

    private void finish(boolean var1, boolean var2) {
        if (!this.finished) {
            this.finished = true;
            if (var1) {
                this.feature.leftX.setValue(this.draft[0][0]);
                this.feature.leftY.setValue(this.draft[0][1]);
                this.feature.leftZ.setValue(this.draft[0][2]);
                this.feature.rightX.setValue(this.draft[1][0]);
                this.feature.rightY.setValue(this.draft[1][1]);
                this.feature.rightZ.setValue(this.draft[1][2]);
                this.feature.setEnabled(true);
                ModuleManager.INSTANCE.save();
            }
            this.minecraft.gui.setScreen(var2 ? this.previousScreen : null);
            if (var2) {
                ClickGuiManager.resumeFromViewModel(this.minecraft);
            } else {
                ClickGuiManager.discardViewModel();
            }
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseEvent) {
        this.dragging = null;
        this.setDragging(false);
        return true;
    }

    @Override
    public void tick() {
        KeyMapping.releaseAll();
        if (this.minecraft.level != this.world || this.minecraft.player == null || !this.minecraft.player.isAlive()) {
            this.finish(false, false);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
    }
}
