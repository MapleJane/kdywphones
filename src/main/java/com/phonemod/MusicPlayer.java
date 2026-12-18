package com.phonemod;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import net.minecraft.client.MinecraftClient;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.*;

/**
 * Plays .mp3 (JLayer decoder) and .wav files from <game dir>/phone_music through our own audio line,
 * which is what makes real pause and volume possible (volume is applied to the samples).
 */
public final class MusicPlayer {
	public static volatile int index = -1;
	public static volatile boolean playing = false, paused = false;
	public static volatile float volume = 0.8f;
	public static volatile long posMs = 0;
	public static volatile List<File> tracks = new ArrayList<>();
	private static volatile long gen = 0;

	private MusicPlayer() {}

	public static File dir() {
		File d = new File(MinecraftClient.getInstance().runDirectory, "phone_music");
		d.mkdirs();
		return d;
	}

	public static boolean supported(String name) {
		String n = name.toLowerCase(Locale.ROOT);
		return n.endsWith(".mp3") || n.endsWith(".wav");
	}

	public static List<File> scan() {
		File[] fs = dir().listFiles((d, n) -> supported(n));
		List<File> l = new ArrayList<>();
		if (fs != null) { l.addAll(Arrays.asList(fs)); l.sort(Comparator.comparing(f -> f.getName().toLowerCase(Locale.ROOT))); }
		tracks = l;
		return l;
	}

	public static void setVolume(float v) { volume = Math.max(0f, Math.min(1f, v)); }

	public static void togglePause() {
		if (!playing) play(Math.max(0, index));
		else paused = !paused;
	}

	public static synchronized void play(int i) {
		stop();
		List<File> t = scan();
		if (i < 0 || i >= t.size()) return;
		index = i;
		playing = true;
		paused = false;
		posMs = 0;
		final File f = t.get(i);
		final long token = ++gen;
		Thread th = new Thread(() -> run(f, token), "phone-music");
		th.setDaemon(true);
		th.start();
	}

	public static synchronized void stop() {
		gen++;
		playing = false;
		paused = false;
		posMs = 0;
	}

	public static void next() { int n = scan().size(); if (n > 0) play((index + 1) % n); }
	public static void prev() { int n = scan().size(); if (n > 0) play((index - 1 + n) % n); }

	// ------------------------------------------------------------------ decoding thread
	private static void run(File f, long token) {
		SourceDataLine line = null;
		try {
			if (f.getName().toLowerCase(Locale.ROOT).endsWith(".mp3")) {
				try (InputStream in = new BufferedInputStream(new FileInputStream(f))) {
					Bitstream bs = new Bitstream(in);
					Decoder dec = new Decoder();
					while (token == gen) {
						line = waitWhilePaused(line, token);
						Header h = bs.readFrame();
						if (h == null) break;
						SampleBuffer sb = (SampleBuffer) dec.decodeFrame(h, bs);
						if (line == null) line = open(sb.getSampleFrequency(), sb.getChannelCount());
						short[] pcm = sb.getBuffer();
						int n = sb.getBufferLength();
						byte[] out = new byte[n * 2];
						float v = volume;
						for (int i = 0; i < n; i++) {
							int s = (int) (pcm[i] * v);
							out[2 * i] = (byte) s;
							out[2 * i + 1] = (byte) (s >> 8);
						}
						line.write(out, 0, out.length);
						posMs = line.getMicrosecondPosition() / 1000;
						bs.closeFrame();
					}
				}
			} else {
				AudioInputStream src = AudioSystem.getAudioInputStream(f);
				AudioFormat b = src.getFormat();
				AudioFormat pcmFmt = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, b.getSampleRate(), 16, b.getChannels(), b.getChannels() * 2, b.getSampleRate(), false);
				try (AudioInputStream pcm = AudioSystem.getAudioInputStream(pcmFmt, src)) {
					line = open(b.getSampleRate(), b.getChannels());
					byte[] buf = new byte[4096];
					int r;
					while (token == gen && (r = pcm.read(buf, 0, buf.length)) > 0) {
						line = waitWhilePaused(line, token);
						float v = volume;
						for (int i = 0; i + 1 < r; i += 2) {
							int s = (int) ((short) ((buf[i] & 0xFF) | (buf[i + 1] << 8)) * v);
							buf[i] = (byte) s;
							buf[i + 1] = (byte) (s >> 8);
						}
						line.write(buf, 0, r - (r % 2));
						posMs = line.getMicrosecondPosition() / 1000;
					}
				}
			}
			if (line != null && token == gen) line.drain();
		} catch (Throwable e) {
			System.err.println("[phonemod] could not play " + f.getName() + ": " + e);
		} finally {
			if (line != null) { try { line.stop(); line.close(); } catch (Throwable ignored) {} }
			if (token == gen && playing) next();
		}
	}

	private static SourceDataLine open(float rate, int channels) throws LineUnavailableException {
		AudioFormat fmt = new AudioFormat(rate, 16, channels, true, false);
		SourceDataLine l = AudioSystem.getSourceDataLine(fmt);
		l.open(fmt);
		l.start();
		return l;
	}

	private static SourceDataLine waitWhilePaused(SourceDataLine line, long token) throws InterruptedException {
		if (!paused) return line;
		if (line != null) line.stop();
		while (paused && token == gen) Thread.sleep(50);
		if (line != null) line.start();
		return line;
	}
}
