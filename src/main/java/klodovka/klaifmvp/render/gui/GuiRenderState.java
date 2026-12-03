package klodovka.klaifmvp.render.gui;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2fc;

abstract class GuiRenderState implements GuiElementRenderState {

    private final float m00;

    private final float m11;

    private final float m20;

    private final float m01;

    private final ScreenRectangle scissor;

    private final float m10;

    private final float m21;

    private final ScreenRectangle bounds;

    protected GuiRenderState(Matrix3x2fc pose, ScreenRectangle scissor, float var3, float var4, float var5, float var6) {
        this.m00 = pose.m00();
        this.m01 = pose.m01();
        this.m10 = pose.m10();
        this.m11 = pose.m11();
        this.m20 = pose.m20();
        this.m21 = pose.m21();
        this.scissor = scissor;
        float var7 = this.transformX(var3, var4);
        float var8 = this.transformX(var3 + var5, var4);
        float var9 = this.transformX(var3, var4 + var6);
        float var10 = this.transformX(var3 + var5, var4 + var6);
        float var11 = this.transformY(var3, var4);
        float var12 = this.transformY(var3 + var5, var4);
        float var13 = this.transformY(var3, var4 + var6);
        float var14 = this.transformY(var3 + var5, var4 + var6);
        int var15 = (int) Math.floor(Math.min(Math.min(var7, var8), Math.min(var9, var10)));
        int var16 = (int) Math.floor(Math.min(Math.min(var11, var12), Math.min(var13, var14)));
        int var17 = (int) Math.ceil(Math.max(Math.max(var7, var8), Math.max(var9, var10)));
        int var18 = (int) Math.ceil(Math.max(Math.max(var11, var12), Math.max(var13, var14)));
        this.bounds = new ScreenRectangle(var15, var16, Math.max(1, var17 - var15), Math.max(1, var18 - var16));
    }

    protected final float transformX(float var1, float var2) {
        return this.m00 * var1 + this.m10 * var2 + this.m20;
    }

    @Override
    public final ScreenRectangle bounds() {
        return this.bounds;
    }

    @Override
    public final ScreenRectangle scissorArea() {
        return this.scissor;
    }

    protected final float transformY(float var1, float var2) {
        return this.m01 * var1 + this.m11 * var2 + this.m21;
    }
}
