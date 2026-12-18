package com.phonemod;

import net.minecraft.client.gui.DrawContext;

/** One phone app. Coordinates passed in describe the app's content rectangle. */
public interface App {
	String name();
	int color();
	String letter();
	default boolean landscape() { return false; }
	default boolean wantsText() { return false; }
	default boolean seeThrough() { return false; }
	default void onOpen() {}
	void render(DrawContext c, int x, int y, int w, int h, int mx, int my);
	default boolean click(int x, int y, int w, int h, double mx, double my) { return false; }
	default boolean key(int key) { return false; }
	default boolean chr(int codepoint) { return false; }
}
