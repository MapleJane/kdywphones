package com.phonemod;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * "Free mouse" mode. Opens when you press the free-mouse key (default G): your cursor is released, the phone
 * grows slightly and a pointer appears. Esc or G lets go again - the phone stays docked in your hand.
 */
public class PhoneScreen extends Screen {
	public PhoneScreen() {
		super(Text.literal("Phone"));
		PhoneView.out = true;
	}

	@Override public boolean shouldPause() { return false; }
	@Override public boolean shouldCloseOnEsc() { return false; }
	@Override public void renderBackground(DrawContext c, int mx, int my, float delta) { /* keep the world visible */ }

	@Override
	public void render(DrawContext c, int mx, int my, float delta) {
		PhoneView.render(c, width, height, mx, my, true);
		drawPointer(c, mx, my);
	}

	/** A small arrow pointer drawn on top of everything. */
	private static void drawPointer(DrawContext c, int x, int y) {
		for (int i = 0; i < 12; i++) {
			int w = 2 + i / 2;
			c.fill(x - 1, y + i - 1, x + w + 1, y + i + 1, 0xFF000000);
		}
		for (int i = 0; i < 12; i++) {
			int w = 1 + i / 2;
			c.fill(x, y + i, x + w, y + i + 1, 0xFFFFFFFF);
		}
		c.fill(x - 1, y - 1, x + 2, y + 2, 0xFFFF453A); // red tip so you can see the click point
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() == 0) PhoneView.click(click.x(), click.y());
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		int k = input.key();
		boolean typing = PhoneView.wantsText();
		if (PhoneView.key(k)) return true;
		if (k == GLFW.GLFW_KEY_ESCAPE || (!typing && PhoneMod.FREE.matchesKey(input))) { close(); return true; }
		if (!typing && PhoneMod.OPEN.matchesKey(input)) { PhoneView.out = false; close(); return true; }
		if (!typing && k == GLFW.GLFW_KEY_R) { PhoneView.toggleRot(); return true; }
		return true;
	}

	@Override
	public boolean charTyped(CharInput input) {
		PhoneView.chr(input.codepoint());
		return true;
	}

	/** Drag .mp3 / .wav files onto the game window to "upload" them. */
	@Override
	public void onFilesDropped(List<Path> paths) {
		int n = 0;
		for (Path p : paths) {
			String name = p.getFileName().toString();
			if (!MusicPlayer.supported(name)) continue;
			try {
				Files.copy(p, MusicPlayer.dir().toPath().resolve(name), StandardCopyOption.REPLACE_EXISTING);
				n++;
			} catch (Exception e) { System.err.println("[phonemod] copy failed: " + e); }
		}
		if (n > 0 && client != null && client.player != null)
			client.player.sendMessage(Text.literal("\u00A7a\u266B Added " + n + " song(s) to your phone"), true);
		MusicPlayer.scan();
	}
}
