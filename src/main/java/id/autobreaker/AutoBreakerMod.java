package id.autobreaker;

import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

public class AutoBreakerMod implements ClientModInitializer {
    public static final String ID = "autobreaker";
    public static final Breaker BREAKER = new Breaker();
    public static ModConfig config;
    private static Path configFile;

    public static void save() {
        config.save(configFile);
    }

    @Override
    public void onInitializeClient() {
        configFile = FabricLoader.getInstance().getConfigDir().resolve(ID + ".json");
        config = ModConfig.load(configFile);

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(ID, "main"));
        KeyBinding toggle = key("toggle", GLFW.GLFW_KEY_V, category);
        KeyBinding menu = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category);
        KeyBinding pick = key("pick", GLFW.GLFW_KEY_UNKNOWN, category);
        KeyBinding hud = key("hud", GLFW.GLFW_KEY_UNKNOWN, category);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.wasPressed()) {
                BREAKER.setEnabled(client, !BREAKER.isEnabled());
                message(client, Text.translatable(BREAKER.isEnabled() ? "autobreaker.on" : "autobreaker.off"));
            }
            while (hud.wasPressed()) {
                config.hud = !config.hud;
                save();
            }
            while (pick.wasPressed()) {
                String id = lookedAt(client);
                if (id != null) {
                    config.toggle(id);
                    save();
                    message(client, Text.translatable(config.activeList().contains(id)
                            ? "autobreaker.added" : "autobreaker.removed", id));
                }
            }
            while (menu.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new SettingsScreen(lookedAt(client)));
            }
            BREAKER.tick(client);
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                client.execute(() -> BREAKER.setEnabled(client, false)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(() -> BREAKER.setEnabled(client, false)));
        HudElementRegistry.addLast(Identifier.of(ID, "status"), (context, counter) -> drawHud(context));
    }

    private static KeyBinding key(String name, int code, KeyBinding.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key." + ID + "." + name, InputUtil.Type.KEYSYM, code, category));
    }

    private static void message(MinecraftClient client, Text text) {
        if (client.player != null) client.player.sendMessage(text, true);
    }

    private static String lookedAt(MinecraftClient client) {
        if (client.world != null && client.crosshairTarget instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK) {
            return Breaker.idOf(client.world.getBlockState(hit.getBlockPos()));
        }
        return null;
    }

    private static void drawHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!config.hud || client.options.hudHidden) return;
        boolean on = BREAKER.isEnabled();
        context.drawTextWithShadow(client.textRenderer,
                "Auto Breaker: " + (on ? "ON" : "OFF") + "  [" + config.aim + " / " + config.filter + "]",
                4, 4, on ? 0xFF55FF55 : 0xFFFF5555);
        context.drawTextWithShadow(client.textRenderer, "Target: " + BREAKER.target(), 4, 15, 0xFFFFFFFF);
        if (on && BREAKER.wasRejected()) {
            context.drawTextWithShadow(client.textRenderer,
                    Text.translatable("autobreaker.rejected"), 4, 26, 0xFFFFAA00);
        }
    }
}
