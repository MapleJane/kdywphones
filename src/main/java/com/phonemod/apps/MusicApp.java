package com.phonemod.apps;

import com.phonemod.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

import java.io.File;
import java.util.List;

/** Local music player with real pause and volume. Drop .mp3/.wav onto the game window (or into .minecraft/phone_music). */
public class MusicApp implements App {
	private int scroll = 0;
	private static final int LIST_Y = 76;

	public String name() { return "Music"; }
	public int color() { return 0xFFFF375F; }
	public String letter() { return "\u266B"; }
	public void onOpen() { MusicPlayer.scan(); scroll = 0; }

	private static String time(long ms) { long s = ms / 1000; return String.format("%d:%02d", s / 60, s % 60); }

	public void render(DrawContext c, int x, int y, int w, int h, int mx, int my) {
		Ui.text(c, "Music", x + 6, y + 4, Ui.WHITE);
		Ui.button(c, "Folder", x + w - 42, y + 2, 38, 12, mx, my, 0xFF2E323C);

		List<File> tr = MusicPlayer.tracks;
		int idx = MusicPlayer.index;
		String now = idx >= 0 && idx < tr.size() ? tr.get(idx).getName() : "Nothing playing";
		Ui.roundRect(c, x + 3, y + 18, w - 6, 40, 0xFF2A1F3D);
		Ui.text(c, Ui.tr().trimToWidth(now, w - 16), x + 8, y + 22, Ui.WHITE);
		Ui.text(c, MusicPlayer.playing ? (MusicPlayer.paused ? "Paused  " : "Playing  ") + time(MusicPlayer.posMs) : "Stopped", x + 8, y + 33, Ui.GRAY);
		long t = System.currentTimeMillis();
		boolean live = MusicPlayer.playing && !MusicPlayer.paused;
		for (int i = 0; i < 8; i++) {
			int bh = live ? 3 + (int) ((Math.sin(t / 140.0 + i * 1.3) * 0.5 + 0.5) * 9) : 2;
			c.fill(x + 8 + i * 5, y + 54 - bh, x + 11 + i * 5, y + 54, 0xFFFF375F);
		}
		int by = y + 40;
		Ui.button(c, "|<", x + w - 64, by, 18, 14, mx, my, 0xFF3A3D47);
		Ui.button(c, live ? "||" : ">", x + w - 44, by, 18, 14, mx, my, 0xFFFF375F);
		Ui.button(c, ">|", x + w - 24, by, 18, 14, mx, my, 0xFF3A3D47);

		// volume bar (click anywhere on it)
		int vy = y + 63, vx = x + 28, vw = w - 40;
		Ui.text(c, "Vol", x + 6, vy - 1, Ui.GRAY);
		c.fill(vx, vy + 1, vx + vw, vy + 5, 0xFF3A3D47);
		c.fill(vx, vy + 1, vx + (int) (vw * MusicPlayer.volume), vy + 5, 0xFFFF375F);
		int kx = vx + (int) (vw * MusicPlayer.volume);
		c.fill(kx - 2, vy - 1, kx + 2, vy + 7, 0xFFFFFFFF);

		int ry = y + LIST_Y;
		if (tr.isEmpty()) {
			Ui.text(c, "No songs yet.", x + 6, ry + 2, Ui.GRAY);
			Ui.text(c, "Drag .mp3/.wav files onto", x + 6, ry + 13, Ui.GRAY);
			Ui.text(c, "the game window.", x + 6, ry + 24, Ui.GRAY);
			return;
		}
		int rows = Math.max(1, (y + h - ry) / 14);
		c.enableScissor(x, ry, x + w, y + h);
		for (int i = scroll; i < tr.size() && i < scroll + rows; i++) {
			boolean cur = i == idx && MusicPlayer.playing;
			boolean hov = Ui.in(mx, my, x + 3, ry, w - 6, 13);
			Ui.roundRect(c, x + 3, ry, w - 6, 13, cur ? 0xFF4A2340 : hov ? 0xFF2E323C : Ui.PANEL);
			Ui.text(c, Ui.tr().trimToWidth((cur ? "\u25B6 " : "") + tr.get(i).getName(), w - 14), x + 7, ry + 3, Ui.WHITE);
			ry += 14;
		}
		c.disableScissor();
		if (tr.size() > rows) {
			Ui.button(c, "\u2191", x + w - 12, y + LIST_Y, 10, 10, mx, my, 0xAA2E323C);
			Ui.button(c, "\u2193", x + w - 12, y + h - 12, 10, 10, mx, my, 0xAA2E323C);
		}
	}

	public boolean click(int x, int y, int w, int h, double mx, double my) {
		List<File> tr = MusicPlayer.tracks;
		if (Ui.in(mx, my, x + w - 42, y + 2, 38, 12)) {
			try { Util.getOperatingSystem().open(MusicPlayer.dir()); } catch (Throwable ignored) {}
			return true;
		}
		int by = y + 40;
		if (Ui.in(mx, my, x + w - 64, by, 18, 14)) { MusicPlayer.prev(); return true; }
		if (Ui.in(mx, my, x + w - 24, by, 18, 14)) { MusicPlayer.next(); return true; }
		if (Ui.in(mx, my, x + w - 44, by, 18, 14)) { MusicPlayer.togglePause(); return true; }
		int vy = y + 63, vx = x + 28, vw = w - 40;
		if (Ui.in(mx, my, vx - 4, vy - 3, vw + 8, 12)) { MusicPlayer.setVolume((float) ((mx - vx) / vw)); return true; }
		int ry = y + LIST_Y, rows = Math.max(1, (y + h - ry) / 14);
		if (tr.size() > rows) {
			if (Ui.in(mx, my, x + w - 12, y + LIST_Y, 10, 10)) { scroll = Math.max(0, scroll - 1); return true; }
			if (Ui.in(mx, my, x + w - 12, y + h - 12, 10, 10)) { scroll = Math.min(tr.size() - rows, scroll + 1); return true; }
		}
		for (int i = scroll; i < tr.size() && i < scroll + rows; i++) {
			if (Ui.in(mx, my, x + 3, ry, w - 6, 13)) { MusicPlayer.play(i); return true; }
			ry += 14;
		}
		return false;
	}
}
