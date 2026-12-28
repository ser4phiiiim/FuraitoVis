package dev.furaito.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.furaito.Hands;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(HeldItemRenderer.class)
public class HeldItemMixin {
    @WrapMethod(method = "renderFirstPersonItem", require = 0)
    private void furaito$hands(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                               float swing, ItemStack item, float equip, MatrixStack matrices,
                               OrderedRenderCommandQueue queue, int light, Operation<Void> original) {
        matrices.push();
        float vanillaSwing = Hands.apply(matrices, player, hand, swing, item);
        original.call(player, tickProgress, pitch, hand, vanillaSwing, item, equip, matrices, queue, light);
        matrices.pop();
    }
}
