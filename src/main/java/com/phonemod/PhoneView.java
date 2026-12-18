package com.phonemod;

import com.phonemod.apps.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Shared phone renderer + state. The phone is drawn at a fixed "design size" (130x250, or 250x130 in
 * landscape) and scaled by a matrix, so text always fits. It lives in two modes with one smooth blend:
 *  - docked: small, in your left hand, bottom-left of the HUD, you keep playing normally
 *  - focused: bigger, mouse freed (PhoneScreen) so you can click around with the pointer
 */
public final class PhoneView {
	public static final App[] APPS = { new MessagesApp(), new CameraApp(), new MusicApp(), new VideoApp(), new RunnerApp() };
	public static final int CAMERA_INDEX = 1;
	public static long flashAt = 0;
	public static boolean out = false;     // phone is in your hand
	public static boolean hidden = false;  // temporarily hidden (camera shot)

	private static final int SKIN = 0xFFE3AE86, SKIN_SHADE = 0xFFC48B63, BODY = 0xFF0E0F13, RIM = 0xFF44464F;
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

	private static App current;
	private static float outAnim, focus, rot, appAnim, targetRot, thumbY = -1;
	private static long last = Util.getMeasuringTimeMs();
	private static float ox, oy, sc = 1f;
	private static int pw = 130, ph = 250;

	private PhoneView() {}

	public static boolean interactive() { return focus > 0.5f; }
	public static boolean wantsText() { return current != null && current.wantsText(); }
	public static boolean visible() { return outAnim > 0 && !hidden; }

	private static void openApp(App a) { current = a; a.onOpen(); targetRot = a.landscape() ? 1 : 0; }
	public static void openCamera() { openApp(APPS[CAMERA_INDEX]); out = true; }
	public static void goHome() { current = null; targetRot = 0; }
	public static void toggleRot() { targetRot = targetRot > 0.5f ? 0 : 1; }

	// ------------------------------------------------------------------ render
	public static void render(DrawContext c, int sw, int sh, double mx, double my, boolean focused) {
		long now = Util.getMeasuringTimeMs();
		float dt = Math.min(0.1f, (now - last) / 1000f);
		last = now;
		outAnim = Ui.approach(outAnim, out ? 1 : 0, dt * (out ? 2.8f : 4.2f));
		focus = Ui.approach(focus, focused ? 1 : 0, dt * 4.2f);
		rot = Ui.approach(rot, targetRot, dt * 3.2f);
		appAnim = Ui.approach(appAnim, current == null ? 0 : 1, dt * 5.5f);
		if (hidden || outAnim <= 0) return;

		float sr = Ui.smooth(rot), f = Ui.smooth(focus);
		pw = Math.round(130 + 120 * sr);
		ph = Math.round(250 - 120 * sr);
		float want = 0.62f + (0.92f - 0.62f) * f;
		sc = Math.min(want, Math.min((sh - 24f) / Math.max(pw, ph), (sw - 60f) / Math.max(pw, ph)));
		float ease = out ? Ui.easeOutBack(outAnim) : Ui.smooth(outAnim);
		ox = 14 + (34 - 14) * f;
		float restY = sh - ph * sc + ((0.20f * ph * sc) + (-16 - 0.20f * ph * sc) * f); // docked: lower part sits "in the hand"
		oy = restY + (1 - ease) * (ph * sc + 60);

		double dmx = focused ? (mx - ox) / sc : -1000, dmy = focused ? (my - oy) / sc : -1000;
		float sway = (float) Math.sin(now / 700.0) * 1.4f * (1 - f * 0.6f) * ease;

		var m = c.getMatrices();
		m.pushMatrix();
		m.translate(ox, oy);
		m.scale(sc, sc);

		int below = (int) ((sh - oy) / sc) + 80;
		drawHandBehind(c, sway, below);
		drawBody(c);

		int sx = 4, sy = 4, swd = pw - 8, sht = ph - 8;
		c.enableScissor(sx, sy, sx + swd, sy + sht);
		boolean see = current != null && current.seeThrough();
		if (!see) {
			if (current == null) c.fillGradient(sx, sy, sx + swd, sy + sht, 0xFF1B2A5C, 0xFF5B2A7A);
			else c.fill(sx, sy, sx + swd, sy + sht, Ui.DARK);
		}
		int cy = sy + 11, ch = sht - 23;
		if (current == null) renderHome(c, sx, cy, swd, ch, dmx, dmy);
		else {
			int slide = Math.round((1 - Ui.smooth(appAnim)) * 18);
			current.render(c, sx, cy + slide, swd, ch - slide, (int) dmx, (int) dmy);
		}
		drawStatusBar(c, sx, sy, swd, see);
		drawNavBar(c, sx, sy + sht - 12, swd, dmx, dmy, see);
		if (now - flashAt < 350) {
			int a = (int) (200 * (1 - (now - flashAt) / 350f));
			c.fill(sx, sy, sx + swd, sy + sht, (a << 24) | 0xFFFFFF);
		}
		c.disableScissor();

		drawHandFront(c, dmy, dt, sway);
		if (focus > 0.5f) Ui.button(c, "Rotate", pw + 6, 6, 38, 14, (int) dmx, (int) dmy, 0xCC2A2D36);
		m.popMatrix();
	}

	private static void drawBody(DrawContext c) {
		Ui.roundRect(c, -1, -1, pw + 2, ph + 2, RIM);
		Ui.roundRect(c, 0, 0, pw, ph, BODY);
		if (ph > pw) c.fill(pw / 2 - 12, 1, pw / 2 + 12, 3, 0xFF2B2D34);
		else c.fill(1, ph / 2 - 12, 3, ph / 2 + 12, 0xFF2B2D34);
	}

	private static void drawStatusBar(DrawContext c, int x, int y, int w, boolean see) {
		c.fill(x, y, x + w, y + 11, see ? 0x66000000 : 0x55000000);
		Ui.text(c, LocalTime.now().format(CLOCK), x + 4, y + 2, Ui.WHITE);
		int bx = x + w - 20;
		c.fill(bx, y + 3, bx + 14, y + 8, 0xFFFFFFFF);
		c.fill(bx + 1, y + 4, bx + 13, y + 7, 0xFF34C759);
		c.fill(bx + 14, y + 4, bx + 15, y + 7, 0xFFFFFFFF);
	}

	private static void drawNavBar(DrawContext c, int x, int y, int w, double mx, double my, boolean see) {
		c.fill(x, y, x + w, y + 12, see ? 0x66000000 : 0x88000000);
		boolean hov = Ui.in(mx, my, x + w / 2 - 14, y, 28, 12);
		c.fill(x + w / 2 - 12, y + 5, x + w / 2 + 12, y + 7, hov ? 0xFFFFFFFF : 0xFFBBBBBB);
	}

	private static void renderHome(DrawContext c, int x, int y, int w, int h, double mx, double my) {
		int cols = Math.max(3, w / 44), cell = w / cols, size = 26;
		Ui.centered(c, "Phone", x + w / 2, y + 6, Ui.WHITE);
		for (int i = 0; i < APPS.length; i++) {
			App a = APPS[i];
			int gx = x + (i % cols) * cell + (cell - size) / 2, gy = y + 24 + (i / cols) * 44;
			boolean hov = Ui.in(mx, my, gx, gy, size, size + 12);
			int off = hov ? -1 : 0;
			Ui.roundRect(c, gx, gy + off, size, size, hov ? Ui.lighten(a.color(), 25) : a.color());
			Ui.centered(c, a.letter(), gx + size / 2, gy + off + 9, Ui.WHITE);
			Ui.centered(c, a.name(), gx + size / 2, gy + size + 3, 0xFFEEEEEE);
			if (a instanceof MessagesApp && !Messaging.unread.isEmpty()) {
				c.fill(gx + size - 6, gy - 3, gx + size + 3, gy + 6, 0xFFFF3B30);
				Ui.centered(c, "" + Messaging.unread.size(), gx + size - 1, gy - 2, Ui.WHITE);
			}
		}
	}

	// ------------------------------------------------------------------ hands (plain fills, design space)
	private static void drawHandBehind(DrawContext c, float sway, int below) {
		int sy = Math.round(sway);
		if (pw <= ph) {
			int w = Math.round(pw * 0.62f), x = (pw - w) / 2;
			Ui.roundRect(c, x, ph / 2 + sy, w, below - ph / 2, SKIN_SHADE);
			// forearm / sleeve running down-left, like holding it in your left hand
			c.fill(x - 14, ph - 30 + sy, x + 8, below, 0xFF3FA7FF);
		} else {
			Ui.roundRect(c, -10, ph / 3 + sy, 26, below - ph / 3, SKIN_SHADE);
			Ui.roundRect(c, pw - 16, ph / 3 + sy, 26, below - ph / 3, SKIN_SHADE);
		}
	}

	private static void drawHandFront(DrawContext c, double dmy, float dt, float sway) {
		int sy = Math.round(sway);
		float lo = ph * 0.30f, hi = ph - 20;
		float target = dmy < -500 ? ph * 0.62f : (float) Math.max(lo, Math.min(hi, dmy));
		thumbY = thumbY < 0 ? target : thumbY + (target - thumbY) * Math.min(1f, dt * 10f);
		int ty = Math.round(thumbY) + sy;
		if (pw <= ph) {
			for (int i = 0; i < 4; i++) {
				int fy = ph / 2 + 6 + i * 15 + sy;
				Ui.roundRect(c, pw - 5, fy, 14, 12, SKIN);
				c.fill(pw - 5, fy + 10, pw + 9, fy + 12, SKIN_SHADE);
			}
			Ui.roundRect(c, -8, ty, 15, 26, SKIN);
			c.fill(3, ty + 2, 6, ty + 8, 0xFFF3D0B6);
		} else {
			Ui.roundRect(c, -8, ty, 15, 24, SKIN);
			Ui.roundRect(c, pw - 7, ty, 15, 24, SKIN);
		}
	}

	// ------------------------------------------------------------------ input (screen coords in)
	public static void click(double mx, double my) {
		if (outAnim < 1 || hidden) return;
		double x = (mx - ox) / sc, y = (my - oy) / sc;
		if (focus > 0.5f && Ui.in(x, y, pw + 6, 6, 38, 14)) { toggleRot(); return; }
		int sx = 4, sy = 4, sw = pw - 8, sh = ph - 8;
		if (Ui.in(x, y, sx + sw / 2 - 14, sy + sh - 12, 28, 12)) { if (current != null) goHome(); return; }
		if (!Ui.in(x, y, sx, sy + 11, sw, sh - 23)) return;
		int cy = sy + 11, ch = sh - 23;
		if (current == null) {
			int cols = Math.max(3, sw / 44), cell = sw / cols, size = 26;
			for (int i = 0; i < APPS.length; i++) {
				int gx = sx + (i % cols) * cell + (cell - size) / 2, gy = cy + 24 + (i / cols) * 44;
				if (Ui.in(x, y, gx, gy, size, size + 12)) { openApp(APPS[i]); return; }
			}
		} else current.click(sx, cy, sw, ch, x, y);
	}

	public static boolean key(int k) { return current != null && current.key(k); }
	public static void chr(int cp) { if (current != null) current.chr(cp); }
}
