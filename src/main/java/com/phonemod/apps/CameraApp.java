package com.phonemod.apps;

import com.phonemod.*;
import net.minecraft.client.gui.DrawContext;

/** See-through viewfinder: you look at the real world through the phone. Shutter saves a screenshot. */
public class CameraApp implements App {
	public String name() { return "Camera"; }
	public int color() { return 0xFF8E8E93; }
	public String letter() { return "C"; }
	public boolean seeThrough() { return true; }

	public void render(DrawContext c, int x, int y, int w, int h, int mx, int my) {
		int m = 8, len = 10, col = 0xFFFFD60A;
		// focus brackets
		int l = x + m, r = x + w - m, t = y + m, b = y + h - 34;
		c.fill(l, t, l + len, t + 1, col); c.fill(l, t, l + 1, t + len, col);
		c.fill(r - len, t, r, t + 1, col); c.fill(r - 1, t, r, t + len, col);
		c.fill(l, b - 1, l + len, b, col); c.fill(l, b - len, l + 1, b, col);
		c.fill(r - len, b - 1, r, b, col); c.fill(r - 1, b - len, r, b, col);
		// centre focus square pulse
		int pulse = (int) (Math.sin(System.currentTimeMillis() / 300.0) * 1.5);
		int cx = x + w / 2, cy = (t + b) / 2;
		c.fill(cx - 8 - pulse, cy - 8 - pulse, cx + 8 + pulse, cy - 7 - pulse, 0x99FFFFFF);
		c.fill(cx - 8 - pulse, cy + 7 + pulse, cx + 8 + pulse, cy + 8 + pulse, 0x99FFFFFF);
		c.fill(cx - 8 - pulse, cy - 8 - pulse, cx - 7 - pulse, cy + 8 + pulse, 0x99FFFFFF);
		c.fill(cx + 7 + pulse, cy - 8 - pulse, cx + 8 + pulse, cy + 8 + pulse, 0x99FFFFFF);
		// shutter button
		int sx = x + w / 2 - 12, sy = y + h - 29;
		boolean hov = Ui.in(mx, my, sx, sy, 24, 24);
		Ui.roundRect(c, sx, sy, 24, 24, 0xFFFFFFFF);
		Ui.roundRect(c, sx + 3, sy + 3, 18, 18, hov ? 0xFFE0E0E0 : 0xFFF5F5F5);
		Ui.text(c, "Photo", x + 6, y + h - 12, 0xFFFFFFFF);
	}

	public boolean click(int x, int y, int w, int h, double mx, double my) {
		if (Ui.in(mx, my, x + w / 2 - 12, y + h - 29, 24, 24)) { PhoneMod.requestShot(); return true; }
		return false;
	}
}
