package com.phonemod.apps;

import com.phonemod.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.*;

/** Chat with other players who also have the mod. Pure client-side. */
public class MessagesApp implements App {
	private String peer;
	private final StringBuilder input = new StringBuilder();

	public String name() { return "Messages"; }
	public int color() { return 0xFF34C759; }
	public String letter() { return "M"; }
	public boolean wantsText() { return peer != null; }
	public void onOpen() { peer = null; input.setLength(0); }

	private List<String> contacts() {
		MinecraftClient mc = MinecraftClient.getInstance();
		LinkedHashSet<String> s = new LinkedHashSet<>(Messaging.threads.keySet());
		if (mc.getNetworkHandler() != null && mc.player != null) {
			String me = mc.player.getName().getString();
			for (PlayerListEntry e : mc.getNetworkHandler().getPlayerList()) {
				String n = e.getProfile().name();
				if (!n.equals(me)) s.add(n);
			}
		}
		return new ArrayList<>(s);
	}

	public void render(DrawContext c, int x, int y, int w, int h, int mx, int my) {
		TextRenderer tr = Ui.tr();
		if (peer == null) {
			Ui.text(c, "Messages", x + 6, y + 4, Ui.WHITE);
			Ui.text(c, "Only players with this mod see them", x + 6, y + 15, Ui.GRAY);
			int ry = y + 28;
			List<String> list = contacts();
			if (list.isEmpty()) Ui.text(c, "No one online", x + 6, ry, Ui.GRAY);
			for (String n : list) {
				if (ry + 20 > y + h) break;
				boolean hov = Ui.in(mx, my, x + 3, ry, w - 6, 20);
				Ui.roundRect(c, x + 3, ry, w - 6, 20, hov ? 0xFF2E323C : Ui.PANEL);
				Ui.text(c, n, x + 8, ry + 2, Ui.WHITE);
				List<Messaging.Msg> t = Messaging.threads.get(n);
				String prev = t == null || t.isEmpty() ? "Tap to chat" : t.get(t.size() - 1).text();
				Ui.text(c, tr.trimToWidth(prev, w - 24), x + 8, ry + 11, Ui.GRAY);
				if (Messaging.unread.contains(n)) c.fill(x + w - 12, ry + 7, x + w - 7, ry + 12, 0xFF0A84FF);
				ry += 22;
			}
			return;
		}
		// conversation
		Ui.button(c, "<", x + 2, y + 2, 14, 12, mx, my, 0xFF2E323C);
		Ui.text(c, tr.trimToWidth(peer, w - 24), x + 20, y + 4, Ui.WHITE);
		int top = y + 17, bottom = y + h - 19;
		c.enableScissor(x, top, x + w, bottom);
		List<Messaging.Msg> t = Messaging.thread(peer);
		int by = bottom - 2;
		for (int i = t.size() - 1; i >= 0 && by > top; i--) {
			Messaging.Msg m = t.get(i);
			int maxW = w - 28;
			List<OrderedText> lines = tr.wrapLines(Text.literal(m.text()), maxW);
			int tw = 0;
			for (OrderedText l : lines) tw = Math.max(tw, tr.getWidth(l));
			int bh = lines.size() * 9 + 5, bw = tw + 8;
			by -= bh;
			int bx = m.mine() ? x + w - bw - 4 : x + 4;
			Ui.roundRect(c, bx, by, bw, bh, m.mine() ? 0xFF0A84FF : 0xFF3A3D47);
			int ly = by + 3;
			for (OrderedText l : lines) { c.drawText(tr, l, bx + 4, ly, Ui.WHITE, false); ly += 9; }
			by -= 3;
		}
		c.disableScissor();
		int iy = y + h - 16;
		Ui.roundRect(c, x + 3, iy, w - 6, 14, 0xFF2E323C);
		String shown = tr.trimToWidth(input.toString(), w - 22, true);
		Ui.text(c, shown + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : ""), x + 7, iy + 3, Ui.WHITE);
		if (input.isEmpty()) Ui.text(c, "iMessage... (Enter)", x + 7, iy + 3, 0xFF5E636E);
	}

	public boolean click(int x, int y, int w, int h, double mx, double my) {
		if (peer != null) {
			if (Ui.in(mx, my, x + 2, y + 2, 14, 12)) { peer = null; input.setLength(0); return true; }
			return false;
		}
		int ry = y + 28;
		for (String n : contacts()) {
			if (ry + 20 > y + h) break;
			if (Ui.in(mx, my, x + 3, ry, w - 6, 20)) { peer = n; Messaging.unread.remove(n); return true; }
			ry += 22;
		}
		return false;
	}

	public boolean key(int key) {
		if (peer == null) return false;
		if (key == GLFW.GLFW_KEY_ESCAPE) { peer = null; input.setLength(0); return true; }
		if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
			if (!input.isEmpty()) { Messaging.send(peer, input.toString()); input.setLength(0); }
			return true;
		}
		if (key == GLFW.GLFW_KEY_BACKSPACE) { if (!input.isEmpty()) input.deleteCharAt(input.length() - 1); return true; }
		return false;
	}

	public boolean chr(int cp) {
		if (peer == null || cp < 32 || cp == 127 || cp == 0xA7 || input.length() >= 180) return false;
		input.appendCodePoint(cp);
		if (Messaging.unread.contains(peer)) Messaging.unread.remove(peer);
		return true;
	}
}
