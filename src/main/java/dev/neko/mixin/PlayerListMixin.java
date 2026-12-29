package dev.neko.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.neko.Anim;
import dev.neko.Cloud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.neko.Module;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PlayerListHud.class)
public class PlayerListMixin {
    @Unique
    private final Anim neko$anim = new Anim();

    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true, require = 0)
    private void neko$logo(PlayerListEntry entry, CallbackInfoReturnable<Text> info) {
        if (!Cloud.uses(entry.getProfile().name())) return;
        MutableText logo = Text.literal("\uE000").setStyle(Style.EMPTY.withColor(0xFFFFFF)
                .withFont(new StyleSpriteSource.Font(Identifier.of("neko", "logo"))));
        info.setReturnValue(Text.empty().append(logo).append(" ").append(info.getReturnValue()));
    }

    @WrapMethod(method = "render", require = 0)
    private void neko$smooth(DrawContext context, int width, Scoreboard scoreboard, ScoreboardObjective objective,
                                Operation<Void> original) {
        if (!Module.SMOOTH_TAB.enabled) {
            original.call(context, width, scoreboard, objective);
            return;
        }
        float p = neko$anim.progress(new int[]{450, 250, 120}[Module.SMOOTH_TAB.setting(0)]);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(0f, (p - 1) * 120f);
        original.call(context, width, scoreboard, objective);
        context.getMatrices().popMatrix();
    }
}
