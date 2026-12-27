package dev.furaito;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class Furaito implements ClientModInitializer {
    private Integer normalFov;
    private boolean openMenu;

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
            while (menu.wasPressed()) openMenu = true;
            // Opened on the next tick: the chat closes itself after a command and would close the menu too.
            if (openMenu) {
                openMenu = false;
                client.setScreen(new ClickGui());
            }
            Effects.tick(client);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("furaito").executes(context -> {
                    openMenu = true;
                    return 1;
                })));

        // Our crosshair replaces the vanilla one instead of being drawn on top of it.
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (context, tickCounter) -> {
            if (!Module.CROSSHAIR.enabled || MinecraftClient.getInstance().getDebugHud().shouldShowDebugHud()) {
                vanilla.render(context, tickCounter);
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && !player.isSpectator()) Effects.onHit(entity);
            return ActionResult.PASS;
        });

        HudElementRegistry.addLast(Identifier.of("furaito", "hud"), (context, tickCounter) -> Hud.render(context));
    }
}
