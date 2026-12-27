package dev.furaito;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class Furaito implements ClientModInitializer {
    private Integer normalFov;

    @Override
    public void onInitializeClient() {
        Config.load();

        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Открыть меню Furaito", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("furaito", "main"))));

        KeyBinding zoom = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Зум Furaito", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C,
                KeyBinding.Category.create(Identifier.of("furaito", "tools"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean zooming = Module.ZOOM.enabled && zoom.isPressed() && client.currentScreen == null;
            if (zooming && normalFov == null) {
                normalFov = client.options.getFov().getValue();
                client.options.getFov().setValue(30);
            } else if (!zooming && normalFov != null) {
                client.options.getFov().setValue(normalFov);
                normalFov = null;
            }
            while (menu.wasPressed()) client.setScreen(new ClickGui());
            Effects.tick(client);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && !player.isSpectator()) Effects.onHit(entity);
            return ActionResult.PASS;
        });

        HudElementRegistry.addLast(Identifier.of("furaito", "hud"), (context, tickCounter) -> Hud.render(context));
    }
}
