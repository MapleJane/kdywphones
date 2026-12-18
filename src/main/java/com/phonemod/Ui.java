package com.phonemod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Tiny drawing helpers. All colours are ARGB (alpha is required on 1.21.6+). */
public final class Ui {
	public static final int WHITE = 0xFFFFFFFF, GRAY = 0xFF9AA0A6, DARK = 0xFF15171C, PANEL = 0xFF22252C;

	private Ui() {}

	public static TextRenderer tr() { return MinecraftClient.getInstance().textRenderer; }

	public static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public static int lighten(int c, int amt) {
		int a = c >>> 24, r = Math.min(255, ((c >> 16) & 255) + amt), g = Math.min(255, ((c >> 8) & 255) + amt), b = Math.min(255, (c & 255) + amt);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	public static void roundRect(DrawContext c, int x, int y, int w, int h, int color) {
		c.fill(x + 2, y, x + w - 2, y + h, color);
		c.fill(x, y + 2, x + w, y + h - 2, color);
		c.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
	}

	public static boolean button(DrawContext c, String label, int x, int y, int w, int h, int mx, int my, int color) {
		boolean hov = in(mx, my, x, y, w, h);
		roundRect(c, x, y, w, h, hov ? lighten(color, 28) : color);
		c.drawText(tr(), label, x + (w - tr().getWidth(label)) / 2, y + (h - 8) / 2, WHITE, true);
		return hov;
	}

	public static void text(DrawContext c, String s, int x, int y, int color) {
		c.drawText(tr(), s, x, y, color, false);
	}

	public static void centered(DrawContext c, String s, int cx, int y, int color) {
		c.drawText(tr(), s, cx - tr().getWidth(s) / 2, y, color, true);
	}

	public static float approach(float cur, float target, float step) {
		return cur < target ? Math.min(target, cur + step) : Math.max(target, cur - step);
	}

	public static float smooth(float t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

	public static float easeOutBack(float t) {
		t = Math.max(0, Math.min(1, t));
		float c1 = 1.35f, c3 = c1 + 1, p = t - 1;
		return 1 + c3 * p * p * p + c1 * p * p;
	}
}
