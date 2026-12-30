package dev.neko.mixin;

import dev.neko.Gear;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The chosen armour set on our own body. */
@Mixin(BipedEntityRenderer.class)
public class ArmorLookMixin {
    @Inject(method = "updateBipedRenderState", at = @At("TAIL"), require = 0)
    private static void neko$armor(LivingEntity entity, BipedEntityRenderState state, float tickProgress,
                                   ItemModelManager items, CallbackInfo info) {
        if (entity != MinecraftClient.getInstance().player) return;
        state.equippedHeadStack = Gear.onBody(state.equippedHeadStack);
        state.equippedChestStack = Gear.onBody(state.equippedChestStack);
        state.equippedLegsStack = Gear.onBody(state.equippedLegsStack);
        state.equippedFeetStack = Gear.onBody(state.equippedFeetStack);
    }
}
