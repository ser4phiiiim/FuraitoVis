package dev.furaito.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.furaito.Anim;
import dev.furaito.Module;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PlayerListHud.class)
public class PlayerListMixin {
    @Unique
    private final Anim furaito$anim = new Anim();

    @WrapMethod(method = "render", require = 0)
    private void furaito$smooth(DrawContext context, int width, Scoreboard scoreboard, ScoreboardObjective objective,
                                Operation<Void> original) {
        if (!Module.SMOOTH_TAB.enabled) {
            original.call(context, width, scoreboard, objective);
            return;
        }
        float p = furaito$anim.progress(new int[]{450, 250, 120}[Module.SMOOTH_TAB.setting(0)]);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(0f, (p - 1) * 120f);
        original.call(context, width, scoreboard, objective);
        context.getMatrices().popMatrix();
    }
}
