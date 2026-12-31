package dev.neko;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.EnumSet;
import java.util.Set;

public class Neko implements ClientModInitializer {
    private Integer normalFov;
    private boolean openMenu;
    private final Set<Module> heldBinds = EnumSet.noneOf(Module.class);

    /** Settings, the cloud account and own backgrounds saved under the old name move to the new one. */
    private static void migrate() {
        java.nio.file.Path dir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
        String old = "fur" + "aito";
        for (String suffix : new String[]{".properties", ".cloud", ""}) {
            java.nio.file.Path from = dir.resolve(old + suffix);
            java.nio.file.Path to = dir.resolve("neko" + suffix);
            try {
                if (java.nio.file.Files.exists(from) && !java.nio.file.Files.exists(to)) java.nio.file.Files.move(from, to);
            } catch (java.io.IOException e) {
                System.err.println("[Neko] old settings not moved: " + e.getMessage());
            }
        }
    }

    @Override
    public void onInitializeClient() {
        migrate();
        Config.load();
        ScreenFx.register();
        ChatEdit.register();
        Binds.register();

        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Открыть меню Neko", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("neko", "main"))));

        // The way back from the ordinary menus to ours: a button and the menu key.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof TitleScreen || screen instanceof GameMenuScreen
                    || screen instanceof MultiplayerScreen || screen instanceof SelectWorldScreen)) return;
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Меню Neko"), button -> back(client))
                    .dimensions(4, 4, 90, 20).build());
            ScreenKeyboardEvents.afterKeyPress(screen).register((current, key) -> {
                if (menu.matchesKey(key)) back(client);
            });
        });

        KeyBinding zoom = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Зум Neko", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C,
                KeyBinding.Category.create(Identifier.of("neko", "tools"))));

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
                Extras.menu(true);
            }
            for (Module module : Module.values()) {
                boolean down = module.key >= 0 && Binds.down(client, module.key);
                if (!down) heldBinds.remove(module);
                else if (heldBinds.add(module) && client.currentScreen == null) {
                    module.enabled = !module.enabled;
                    Extras.toggled(module.enabled);
                    Notify.push(module);
                    Config.save();
                }
            }
            // Our main menu takes the place of the title screen.
            if (Ui.option("mainmenu", 0, 2) == 0 && client.currentScreen != null
                    && client.currentScreen.getClass() == TitleScreen.class && !MainMenu.vanilla) {
                client.setScreen(new MainMenu());
            }
            Cooldowns.tick(client);
            Notify.tick(client);
            Minimap.tick(client);
            Weather.tick(client);
            PlusFx.tick(client);
            Cloud.tick(client);
            Effects.tick(client);
            Extras.tick(client);
            Pets.tick(client);
            Glint.tick(client);
            DeathPoint.tick(client);
            Binds.tick(client);
            Discord.tick(client);
            Updater.tick();
            if (client.world != null && !Updater.message.isEmpty()) {
                Notify.info(Updater.message);
                client.player.sendMessage(net.minecraft.text.Text.literal("[Neko] " + Updater.message), false);
                Updater.message = "";
            }
            Session.tick(client);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("neko").executes(context -> {
                    openMenu = true;
                    return 1;
                })));

        // Our crosshair replaces the vanilla one instead of being drawn on top of it.
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (context, tickCounter) -> {
            if (!Module.CROSSHAIR.enabled || MinecraftClient.getInstance().getDebugHud().shouldShowDebugHud()) {
                vanilla.render(context, tickCounter);
            }
        });

        WorldRenderEvents.BEFORE_TRANSLUCENT.register(SkyDome::render);
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(WorldVisuals::render);
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(KillFx::render);
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(Cosmetics::render);
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(DeathPoint::render);
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(Weather::render);
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(PlusFx::render);

        // NoRender: the numbers are the positions of the module's options.
        hideable(VanillaHudElements.MISC_OVERLAYS, 3);
        hideable(VanillaHudElements.BOSS_BAR, 4, Module.BOSSBAR);
        hideable(VanillaHudElements.SCOREBOARD, 5, Module.SCOREBOARD);
        hideable(VanillaHudElements.STATUS_EFFECTS, 6);

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && !player.isSpectator()) {
                Effects.onHit(entity);
                PlusFx.hit();
            }
            return ActionResult.PASS;
        });

        HudElementRegistry.addLast(Identifier.of("neko", "hud"), (context, tickCounter) -> Hud.render(context));
    }

    /** In a world it opens the client menu, outside of it our main menu. */
    private static void back(MinecraftClient client) {
        if (client.world != null) {
            client.setScreen(new ClickGui());
            Extras.menu(true);
            return;
        }
        MainMenu.vanilla = false;
        Ui.setOption("mainmenu", 0);
        Config.save();
        client.setScreen(new MainMenu());
    }

    /** Hidden by NoRender, or replaced by our own movable version. */
    private static void hideable(Identifier element, int option, Module own) {
        HudElementRegistry.replaceElement(element, vanilla -> (context, tickCounter) -> {
            if (!Module.hidden(option) && !own.enabled) vanilla.render(context, tickCounter);
        });
    }

    private static void hideable(Identifier element, int option) {
        HudElementRegistry.replaceElement(element, vanilla -> (context, tickCounter) -> {
            if (!Module.hidden(option)) vanilla.render(context, tickCounter);
        });
    }
}
