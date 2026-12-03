package klodovka.klaifmvp.render.chams;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import klodovka.klaifmvp.module.impl.visual.ChamsModule;
import klodovka.klaifmvp.render.EntityRenderFrame;
import klodovka.klaifmvp.render.VisibilityVolumes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class ChamsTargetSelector {

    private static long cachedFrame = -1L;

    private static List<Entity> cachedTargets = List.of();

    private static final Int2ObjectOpenHashMap<Entity> BY_ID = new Int2ObjectOpenHashMap();

    private static final Map<EntityType<?>, List<Entity>> BY_TYPE = new IdentityHashMap<>();

    private static ChamsModule cachedFeature;

    private static ClientLevel cachedLevel;

    private ChamsTargetSelector() {
    }

    private static List<Entity> buildTargets(Minecraft client, ChamsModule chamsModule) {
        if (client.level != null && chamsModule != null && chamsModule.hasAnyVisual()) {
            ArrayList<Entity> entities = new ArrayList();
            for (Entity entity : client.level.entitiesForRendering()) {
                if (!entity.isInvisible() && 
                    chamsModule.shouldRender(entity) && 
                    VisibilityVolumes.visible(entity.getBoundingBox()
                    .inflate(1.0))) {
                    entities.add(entity);
                }
            }
            return entities;
        } else {
            return List.of();
        }
    }

    private static Entity indexedMatch(EntityRenderState entityRenderState) {
        if (entityRenderState instanceof AvatarRenderState avatarRenderState) {
            Entity entity = (Entity) BY_ID.get(avatarRenderState.id);
            if (entity != null) {
                return entity;
            }
        }
        List<Entity> entities = BY_TYPE.get(entityRenderState.entityType);
        if (entities == null) {
            return null;
        } else {
            Entity entity2 = null;
            double var3 = Double.MAX_VALUE;
            for (Entity entity3 : entities) {
                double var7 = entity3.getX() - entityRenderState.x;
                double var9 = entity3.getY() - entityRenderState.y;
                double var11 = entity3.getZ() - entityRenderState.z;
                double var13 = var7 * var7 + var9 * var9 + var11 * var11;
                if (var13 < var3) {
                    entity2 = entity3;
                    var3 = var13;
                }
            }
            return var3 <= 9.0 ? entity2 : null;
        }
    }

    public static Entity matchingTarget(EntityRenderState entityRenderState, List<Entity> entities) {
        if (entities == cachedTargets) {
            return indexedMatch(entityRenderState);
        } else {
            if (entityRenderState instanceof AvatarRenderState avatarRenderState) {
                for (Entity entity : entities) {
                    if (entity.getId() == avatarRenderState.id) {
                        return entity;
                    }
                }
            }
            Entity entity2 = null;
            double var16 = Double.MAX_VALUE;
            for (Entity entity3 : entities) {
                if (entity3.getType() == entityRenderState.entityType) {
                    double var7 = entity3.getX() - entityRenderState.x;
                    double var9 = entity3.getY() - entityRenderState.y;
                    double var11 = entity3.getZ() - entityRenderState.z;
                    double var13 = var7 * var7 + var9 * var9 + var11 * var11;
                    if (var13 < var16) {
                        entity2 = entity3;
                        var16 = var13;
                    }
                }
            }
            return var16 <= 9.0 ? entity2 : null;
        }
    }

    public static List<Entity> collectTargets(Minecraft client, ChamsModule cachedFeature2) {
        long cachedFrame2 = EntityRenderFrame.frame();
        if (cachedFrame2 == cachedFrame && cachedFeature2 == cachedFeature && client.level == cachedLevel) {
            return cachedTargets;
        } else {
            List<Entity> cachedTargets2 = buildTargets(client, cachedFeature2);
            BY_ID.clear();
            BY_TYPE.clear();
            for (Entity entity : cachedTargets2) {
                BY_ID.put(entity.getId(), entity);
                BY_TYPE.computeIfAbsent(entity.getType(), entityType -> new ArrayList<>(4)).add(entity);
            }
            cachedFrame = cachedFrame2;
            cachedFeature = cachedFeature2;
            cachedLevel = client.level;
            cachedTargets = cachedTargets2;
            return cachedTargets2;
        }
    }
}
