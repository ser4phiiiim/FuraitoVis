package dev.furaito.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.furaito.Swords;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.HeldItemContext;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemModelManager.class)
public class ItemModelMixin {
    @WrapMethod(method = "update", require = 0)
    private void furaito$sword(ItemRenderState state, ItemStack stack, ItemDisplayContext display, World world,
                               HeldItemContext holder, int seed, Operation<Void> original) {
        original.call(state, Swords.look(stack), display, world, holder, seed);
    }
}
