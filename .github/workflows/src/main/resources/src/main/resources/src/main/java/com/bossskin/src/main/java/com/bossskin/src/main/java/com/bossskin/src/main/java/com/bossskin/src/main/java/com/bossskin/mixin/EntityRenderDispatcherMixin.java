package com.bossskin.mixin;

import com.bossskin.BossSkinManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Shadow
    public abstract <E extends Entity> void render(E entity, double x, double y, double z, float yaw, float tickDelta,
                                                   MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light);

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void bossskin$render(Entity entity, double x, double y, double z, float yaw, float tickDelta,
                                 MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                                 CallbackInfo ci) {
        if (BossSkinManager.rendering) {
            return;
        }

        Entity proxy = BossSkinManager.proxyFor(entity);
        if (proxy != null) {
            ci.cancel();
            BossSkinManager.rendering = true;
            try {
                this.render(proxy, x, y, z, yaw, tickDelta, matrices, vertexConsumers, light);
            } finally {
                BossSkinManager.rendering = false;
            }
            return;
        }

        if (BossSkinManager.shouldHidePart(entity)) {
            ci.cancel();
        }
    }
}
