package com.macrokey;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class MacroKeyClient implements ClientModInitializer {
	/** Phím mở menu: đổi được trong Cài đặt > Điều khiển của Minecraft. */
	public static KeyBinding openKey;
	private static boolean openRequested;

	@Override
	public void onInitializeClient() {
		MacroConfig.load();

		openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.macrokey.open_menu",
			InputUtil.Type.KEYSYM,
			GLFW.GLFW_KEY_K,
			KeyBinding.Category.create(Identifier.of("macrokey", "main"))));

		ClientTickEvents.END_CLIENT_TICK.register(MacroKeyClient::tick);

		// /macrokey: mở menu bằng chat (tiện cho launcher điện thoại)
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			dispatcher.register(ClientCommandManager.literal("macrokey").executes(ctx -> {
				openRequested = true;
				return 1;
			})));
	}

	private static void tick(MinecraftClient client) {
		while (openKey.wasPressed()) {
			if (client.currentScreen == null && client.player != null) client.setScreen(new IslandScreen());
		}
		if (openRequested && client.currentScreen == null) {
			openRequested = false;
			client.setScreen(new IslandScreen());
		}

		long window = client.getWindow().getHandle();
		boolean canTrigger = client.player != null && client.currentScreen == null && client.isWindowFocused();
		for (Macro m : MacroConfig.get().macros) {
			boolean down = Keys.isDown(window, m.key);
			if (down && !m.wasDown && canTrigger) MacroRunner.toggle(m);
			m.wasDown = down;
		}

		MacroRunner.tick(client);
	}
}
