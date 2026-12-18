package com.phonemod.apps;

import com.phonemod.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * "Lane Dash" - an original 3-lane endless runner. Dodge blocks by switching lanes, jump hurdles,
 * slide under bars, grab gems. Hit two things and the Sentinel (a robot chaser) catches you.
 * Controls: A/D or arrows (or click left/right side) = lane, W/Up/Space = jump, S/Down = slide.
 */
public class RunnerApp implements App {
	private record Obj(int lane, float y, int type) {}  // type 0 block, 1 hurdle, 2 bar, 3 gem

	private final List<Obj> objs = new ArrayList<>();
	private final Random rng = new Random();
	private boolean running, dead;
	private int lane = 1, hits, score, gems, best;
	private float laneX = 1, jump, slide, speed, spawnT, dist, stumble;
	private long last = Util.getMeasuringTimeMs();

	public String name() { return "Lane Dash"; }
	public int color() { return 0xFF30D158; }
	public String letter() { return "L"; }

	private void reset() {
		objs.clear();
		running = true; dead = false;
		lane = 1; laneX = 1; hits = 0; score = 0; gems = 0; jump = 0; slide = 0; speed = 0.7f; spawnT = 0; dist = 0; stumble = 0;
	}

	public void onOpen() { running = false; dead = false; }

	public void render(DrawContext c, int x, int y, int w, int h, int mx, int my) {
		long now = Util.getMeasuringTimeMs();
		float dt = Math.min(0.05f, (now - last) / 1000f);
		last = now;
		if (running && !dead && PhoneView.interactive()) update(dt);

		c.fillGradient(x, y, x + w, y + h, 0xFF0B1B3A, 0xFF24103F);
		int laneW = (w - 16) / 3, lx = x + 8;
		for (int i = 0; i < 3; i++) c.fill(lx + i * laneW + 1, y, lx + (i + 1) * laneW - 1, y + h, 0xFF1C1F2B);
		// scrolling lane dashes
		int off = (int) ((dist * 60) % 20);
		for (int yy = y - 20 + off; yy < y + h; yy += 20)
			for (int i = 1; i < 3; i++) c.fill(lx + i * laneW - 1, yy, lx + i * laneW, yy + 8, 0xFF3A3F55);

		int groundY = y + h - 34;
		for (Obj o : objs) {
			int ox = lx + (int) (o.lane * laneW) + 3, oy = y + (int) (o.y * (groundY - y));
			int ow = laneW - 6;
			switch (o.type) {
				case 0 -> { c.fill(ox, oy - 14, ox + ow, oy, 0xFFB5483A); c.fill(ox + 2, oy - 12, ox + ow - 2, oy - 2, 0xFFD9674F); }
				case 1 -> { c.fill(ox, oy - 6, ox + ow, oy, 0xFFFFD60A); c.fill(ox, oy - 6, ox + ow, oy - 4, 0xFF7A5F00); }
				case 2 -> { c.fill(ox, oy - 16, ox + 3, oy, 0xFF777B8C); c.fill(ox + ow - 3, oy - 16, ox + ow, oy, 0xFF777B8C); c.fill(ox, oy - 16, ox + ow, oy - 11, 0xFFFF453A); }
				default -> { int cx = ox + ow / 2; c.fill(cx - 3, oy - 10, cx + 3, oy - 4, 0xFF64D2FF); c.fill(cx - 1, oy - 12, cx + 1, oy - 2, 0xFFBFEFFF); }
			}
		}

		// Sentinel chaser (original robot design), closes in after a hit
		float gap = hits == 0 ? 0f : 1f;
		int sy = groundY + 16 + (int) ((1 - gap) * 18);
		int sx = lx + (int) (laneX * laneW) + laneW / 2 - 7;
		if (running || dead) {
			c.fill(sx - 2, sy, sx + 16, sy + 14, 0xFF8A8FA3);
			c.fill(sx, sy - 7, sx + 14, sy, 0xFFB0B5C8);
			c.fill(sx + 3, sy - 5, sx + 6, sy - 3, 0xFFFF453A);
			c.fill(sx + 8, sy - 5, sx + 11, sy - 3, 0xFFFF453A);
		}

		// runner
		laneX += (lane - laneX) * Math.min(1f, dt * 14f);
		int rx = lx + (int) (laneX * laneW) + laneW / 2 - 6;
		int air = (int) (Math.sin(Math.min(1f, jump) * Math.PI) * 22);
		int hgt = slide > 0 ? 9 : 22;
		int ry = groundY - air - hgt;
		c.fill(rx - 1, groundY + 1, rx + 13, groundY + 3, 0x66000000); // shadow
		c.fill(rx, ry + hgt - 6, rx + 5, ry + hgt, 0xFF2D3A8C);
		c.fill(rx + 6, ry + hgt - 6, rx + 11, ry + hgt, 0xFF2D3A8C);
		c.fill(rx - 1, ry + 6, rx + 12, ry + hgt - 6, 0xFFFF9F0A);
		drawHead(c, rx - 1, ry - 4, 13);
		if (stumble > 0) c.fill(rx - 2, ry - 2, rx + 13, ry + hgt + 1, 0x66FF453A);

		Ui.text(c, "Score " + score, x + 6, y + 3, Ui.WHITE);
		var pl = net.minecraft.client.MinecraftClient.getInstance().player;
		if (pl != null) Ui.centered(c, pl.getName().getString(), x + w / 2, y + 14, Ui.GRAY);
		Ui.text(c, "Gems " + gems, x + w - 46, y + 3, 0xFF64D2FF);
		for (int i = 0; i < 2; i++) c.fill(x + 6 + i * 8, y + 14, x + 12 + i * 8, y + 19, i < 2 - hits ? 0xFF34C759 : 0xFF444444);
		if (!running && !dead) { Ui.centered(c, "LANE DASH", x + w / 2, y + h / 2 - 20, Ui.WHITE); Ui.centered(c, "Click or Space to run", x + w / 2, y + h / 2 - 8, Ui.GRAY); Ui.centered(c, "A/D lane  W jump  S slide", x + w / 2, y + h / 2 + 4, Ui.GRAY); }
		if (dead) { Ui.centered(c, "Caught!", x + w / 2, y + h / 2 - 16, 0xFFFF453A); Ui.centered(c, "Score " + score + "  Best " + best, x + w / 2, y + h / 2 - 4, Ui.WHITE); Ui.centered(c, "Click to retry", x + w / 2, y + h / 2 + 8, Ui.GRAY); }
	}

	/** Draws the face from the player's own skin, so the runner is whoever is playing. */
	private void drawHead(DrawContext c, int x, int y, int size) {
		try {
			var mc = net.minecraft.client.MinecraftClient.getInstance();
			if (mc.player != null) {
				net.minecraft.client.gui.PlayerSkinDrawer.draw(c, mc.player.getSkinTextures(), x, y, size);
				return;
			}
		} catch (Throwable ignored) {}
		c.fill(x, y, x + size, y + size, 0xFFE3AE86);
	}

	private void update(float dt) {
		dist += dt * speed;
		speed = Math.min(2.2f, speed + dt * 0.02f);
		score = (int) (dist * 40) + gems * 10;
		if (jump > 0) jump += dt * 1.8f; if (jump >= 1) jump = 0;
		if (slide > 0) slide -= dt; if (slide < 0) slide = 0;
		if (stumble > 0) stumble -= dt;
		spawnT -= dt;
		if (spawnT <= 0) {
			spawnT = 0.9f / speed + rng.nextFloat() * 0.4f;
			objs.add(new Obj(rng.nextInt(3), 0f, rng.nextInt(10) < 3 ? 3 : rng.nextInt(3)));
		}
		List<Obj> next = new ArrayList<>();
		for (Obj o : objs) {
			float ny = o.y + dt * speed * 0.9f;
			if (ny > 1.12f) continue;
			// collision window near runner (y ~ 1.0)
			if (ny > 0.93f && ny < 1.07f && o.lane == lane) {
				boolean avoid = switch (o.type) { case 1 -> jump > 0.15f && jump < 0.85f; case 2 -> slide > 0; default -> false; };
				if (o.type == 3) { gems++; continue; }
				if (!avoid && stumble <= 0) { hits++; stumble = 0.8f; if (hits >= 2) { dead = true; running = false; best = Math.max(best, score); } continue; }
			}
			next.add(new Obj(o.lane, ny, o.type));
		}
		objs.clear(); objs.addAll(next);
	}

	private void act() { if (!running) reset(); }

	public boolean click(int x, int y, int w, int h, double mx, double my) {
		if (!running) { reset(); return true; }
		if (mx < x + w / 2) lane = Math.max(0, lane - 1); else lane = Math.min(2, lane + 1);
		return true;
	}

	public boolean key(int k) {
		if (k == GLFW.GLFW_KEY_SPACE && !running) { reset(); return true; }
		if (!running) return false;
		switch (k) {
			case GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_LEFT -> { lane = Math.max(0, lane - 1); return true; }
			case GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_RIGHT -> { lane = Math.min(2, lane + 1); return true; }
			case GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_SPACE -> { if (jump == 0) { jump = 0.01f; slide = 0; } return true; }
			case GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_DOWN -> { if (jump == 0) slide = 0.6f; return true; }
		}
		return false;
	}
}
