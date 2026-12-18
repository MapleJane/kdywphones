package com.phonemod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Keys (rebindable under Controls > Phone Mod):
 *   P = take the phone out / put it away (it docks in your left hand, you keep playing)
 *   G = free your mouse to use the docked phone (press G or Esc again to let go)
 */
public class PhoneMod implements ClientModInitializer {
	public static KeyBinding OPEN, FREE;
	private static int shotDelay = -1;

	@Override
	public void onInitializeClient() {
		KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("phonemod", "phone"));
		OPEN = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.phonemod.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, cat));
		FREE = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.phonemod.free", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, cat));

		// Docked phone, drawn on the HUD while you play.
		HudElementRegistry.addLast(Identifier.of("phonemod", "phone"), (context, tickCounter) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.currentScreen != null || mc.options.hudHidden) return;
			PhoneView.render(context, mc.getWindow().getScaledWidth(), mc.getWindow().getScaledHeight(), -1000, -1000, false);
		});

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player == null) return;
			while (OPEN.wasPressed()) {
				if (mc.currentScreen == null) PhoneView.out = !PhoneView.out;
			}
			while (FREE.wasPressed()) {
				if (mc.currentScreen == null) mc.setScreen(new PhoneScreen());
			}
			if (shotDelay > 0 && --shotDelay == 0) {
				ScreenshotRecorder.saveScreenshot(mc.runDirectory, mc.getFramebuffer(),
						msg -> mc.execute(() -> mc.inGameHud.getChatHud().addMessage(msg)));
				PhoneView.hidden = false;
				PhoneView.flashAt = net.minecraft.util.Util.getMeasuringTimeMs();
				PhoneView.openCamera();
				mc.setScreen(new PhoneScreen());
			}
		});

		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> Messaging.intercept(message));
	}

	/** Camera app: hide the phone, wait a few frames, snap the world, bring the phone back. */
	public static void requestShot() {
		MinecraftClient.getInstance().setScreen(null);
		PhoneView.hidden = true;
		shotDelay = 4;
	}
}
