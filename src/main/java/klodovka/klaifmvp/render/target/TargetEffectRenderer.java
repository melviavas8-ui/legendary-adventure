package klodovka.klaifmvp.render.target;

import klodovka.klaifmvp.combat.CurrentCombatTarget;
import klodovka.klaifmvp.module.impl.combat.BowAimbotModule;
import klodovka.klaifmvp.module.impl.combat.TriggerBotModule;
import klodovka.klaifmvp.module.impl.visual.TargetESPModule;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.LivingEntity;

public final class TargetEffectRenderer {

    private final TargetGhostEffect testGhosts;

    private final TargetPentagramRenderer pentagram;

    private final TargetSoulEffect soulsRenderer;

    private final TargetCircleRenderer circle;

    private final SecondaryGhostEffect test2Ghosts;

    private final AuraMarkerRenderer marker = new AuraMarkerRenderer();

    private final TargetSpiralRenderer ghost;

    private final TargetLightningEffect lightning;

    private final DonorCrystalEffect donorRenderer;

    private final GhostOrbitEffect ghosts2Renderer;

    public TargetEffectRenderer() {
        this.soulsRenderer = new TargetSoulEffect();
        this.ghost = new TargetSpiralRenderer();
        this.ghosts2Renderer = new GhostOrbitEffect();
        this.circle = new TargetCircleRenderer();
        this.donorRenderer = new DonorCrystalEffect();
        this.pentagram = new TargetPentagramRenderer();
        this.lightning = new TargetLightningEffect();
        this.testGhosts = new TargetGhostEffect();
        this.test2Ghosts = new SecondaryGhostEffect();
    }

    public void release() {
        this.donorRenderer.reset();
        this.soulsRenderer.reset();
        this.testGhosts.reset();
        this.test2Ghosts.reset();
        this.ghosts2Renderer.reset();
        this.pentagram.release();
        this.lightning.release();
        this.marker.release();
    }

    public void render(TargetESPModule targetESPModule, float var2, LevelRenderState levelRenderState) {
        if (targetESPModule != null) {
            LivingEntity entity = null;
            BowAimbotModule enabled = BowAimbotModule.getEnabled();
            if (enabled != null && enabled.targetRender.getValue()) {
                entity = enabled.getCurrentTarget();
            }
            if (entity == null && targetESPModule.isEnabled()) {
                entity = CurrentCombatTarget.current();
            }
            if (entity == null && targetESPModule.isEnabled()) {
                TriggerBotModule enabled2 = TriggerBotModule.getEnabled();
                if (enabled2 != null) {
                    entity = enabled2.getCurrentTarget();
                }
            }
            boolean var17 = targetESPModule.usesSoulsTargetEsp();
            boolean var7 = targetESPModule.usesGhostTargetEsp();
            boolean var8 = targetESPModule.usesGhosts2TargetEsp();
            boolean var9 = targetESPModule.usesCircleTargetEsp();
            boolean var10 = targetESPModule.usesPentagramTargetEsp();
            boolean var11 = targetESPModule.usesTestTargetEsp();
            boolean var12 = targetESPModule.usesTest2TargetEsp();
            int markerColor = targetESPModule.getMarkerColor();
            boolean var14 = targetESPModule.redOnHit.getValue();
            boolean var15 = targetESPModule.usesLightningTargetEsp();
            boolean var16 = targetESPModule.usesDonorTargetEsp();
            this.marker.render(!var17 && 
                !var7 && 
                !var8 && 
                !var9 && 
                !var16 && 
                !var10 && 
                !var15 && 
                !var11 && 
                !var12 ? entity : null, var2, markerColor, var14);
            this.lightning.render(var15 ? entity : null, var2, markerColor, var14);
            this.soulsRenderer.render(var17 ? entity : null, var2, markerColor, var14);
            this.ghost.render(var7 ? entity : null, var2, markerColor, var14);
            this.ghosts2Renderer.render(var8 ? entity : null, var2, markerColor, var14);
            this.circle.render(var9 ? entity : null, var2, markerColor, var14);
            this.testGhosts.render(var11 ? entity : null, var2, markerColor, var14);
            this.test2Ghosts.render(var12 ? entity : null, var2, markerColor, targetESPModule.getSecondaryMarkerColor(), var14);
            this.donorRenderer.render(targetESPModule, var16 ? entity : null, var2, levelRenderState);
            this.pentagram.render(var10 ? entity : null, var2, markerColor, var14, targetESPModule.pentagramSize.getValue().floatValue());
        }
    }
}
