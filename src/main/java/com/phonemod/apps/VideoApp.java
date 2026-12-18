package com.phonemod.apps;

import com.phonemod.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** YouTube / TikTok launcher. Opens in your real browser (see README for why not embedded). */
public class VideoApp implements App {
	private final StringBuilder q = new StringBuilder();

	public String name() { return "Videos"; }
	public int color() { return 0xFFFF0000; }
	public String letter() { return "\u25B6"; }
	public boolean landscape() { return true; }
	public boolean wantsText() { return true; }

	private static void open(String url) {
		try { Util.getOperatingSystem().open(URI.create(url)); } catch (Throwable ignored) {}
	}

	private void search() {
		if (q.isEmpty()) open("https://www.youtube.com");
		else open("https://www.youtube.com/results?search_query=" + URLEncoder.encode(q.toString(), StandardCharsets.UTF_8));
	}

	public void render(DrawContext c, int x, int y, int w, int h, int mx, int my) {
		Ui.text(c, "Videos", x + 6, y + 4, Ui.WHITE);
		Ui.roundRect(c, x + 4, y + 16, w - 8, 14, 0xFF2E323C);
		String shown = Ui.tr().trimToWidth(q.toString(), w - 22, true);
		Ui.text(c, shown + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : ""), x + 8, y + 19, Ui.WHITE);
		if (q.isEmpty()) Ui.text(c, "Search YouTube...", x + 8, y + 19, 0xFF5E636E);
		int bw = (w - 14) / 2;
		Ui.button(c, "YouTube", x + 4, y + 36, bw, 18, mx, my, 0xFFE02020);
		Ui.button(c, "TikTok", x + 10 + bw, y + 36, bw, 18, mx, my, 0xFF0F0F12);
		Ui.text(c, "Opens in your browser.", x + 6, y + 62, Ui.GRAY);
	}

	public boolean click(int x, int y, int w, int h, double mx, double my) {
		int bw = (w - 14) / 2;
		if (Ui.in(mx, my, x + 4, y + 36, bw, 18)) { search(); return true; }
		if (Ui.in(mx, my, x + 10 + bw, y + 36, bw, 18)) { open("https://www.tiktok.com"); return true; }
		return false;
	}

	public boolean key(int key) {
		if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { search(); return true; }
		if (key == GLFW.GLFW_KEY_BACKSPACE) { if (!q.isEmpty()) q.deleteCharAt(q.length() - 1); return true; }
		return false;
	}

	public boolean chr(int cp) {
		if (cp < 32 || cp == 127 || q.length() >= 100) return false;
		q.appendCodePoint(cp);
		return true;
	}
}
