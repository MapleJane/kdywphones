package com.phonemod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.text.Text;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Client-side-only messaging. Messages travel as normal /msg whispers carrying an invisible
 * tag. Players WITHOUT the mod just see a whisper with a few blank characters; players WITH the
 * mod have it hidden from chat and shown in their phone instead. Works on any server that has /msg.
 */
public final class Messaging {
	public static final String TAG = "\u200B\u200C\u200B\u200C";
	public record Msg(boolean mine, String text, long time) {}

	public static final Map<String, List<Msg>> threads = new LinkedHashMap<>();
	public static final Set<String> unread = new HashSet<>();

	private static final Pattern WHISPER_FROM = Pattern.compile("([A-Za-z0-9_]{3,16})\\s+whispers to you");
	private static final Pattern ANY_NAME = Pattern.compile("([A-Za-z0-9_]{3,16})");

	private Messaging() {}

	public static List<Msg> thread(String peer) { return threads.computeIfAbsent(peer, k -> new ArrayList<>()); }

	public static void send(String peer, String text) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.getNetworkHandler() == null || text.isBlank()) return;
		mc.getNetworkHandler().sendChatCommand("msg " + peer + " " + TAG + text);
		thread(peer).add(new Msg(true, text, System.currentTimeMillis()));
	}

	/** @return true to let the chat line through, false to swallow it. */
	public static boolean intercept(Text message) {
		String s = message.getString();
		int i = s.indexOf(TAG);
		if (i < 0) return true;
		if (s.startsWith("You whisper")) return false; // our own echo, already stored
		String body = s.substring(i + TAG.length());
		String head = s.substring(0, i);
		Matcher m = WHISPER_FROM.matcher(head);
		String sender = null;
		if (m.find()) sender = m.group(1);
		else { Matcher a = ANY_NAME.matcher(head); if (a.find()) sender = a.group(1); }
		if (sender == null) return true;
		thread(sender).add(new Msg(false, body, System.currentTimeMillis()));
		unread.add(sender);
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null) mc.player.sendMessage(Text.literal("\u00A7a\u2709 " + sender + "\u00A7f: " + body), true);
		mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.4f));
		return false;
	}
}
