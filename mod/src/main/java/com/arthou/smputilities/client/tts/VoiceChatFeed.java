package com.arthou.smputilities.client.tts;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/**
 * Hand-off between the TTS client and Simple Voice Chat.
 *
 * This class deliberately knows nothing about any voice chat API, so it is safe
 * to load whether or not one is installed. A voice chat integration (see
 * {@code com.arthou.smputilities.voice.SvcClientEvents}) registers a readiness check and drains frames;
 * when none is registered, {@link #isReady()} stays false and the TTS plays
 * straight to the default sound output.
 */
public final class VoiceChatFeed {
    /** Simple Voice Chat microphone frame: 20 ms of 48 kHz mono. */
    public static final int FRAME_SAMPLES = 960;
    /** Never queue more than a minute of speech. */
    private static final int MAX_FRAMES = 3000;

    private static final ConcurrentLinkedQueue<short[]> FRAMES = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger SIZE = new AtomicInteger();
    private static volatile BooleanSupplier readiness = () -> false;

    private VoiceChatFeed() {
    }

    public static void setReadiness(BooleanSupplier supplier) {
        readiness = supplier == null ? () -> false : supplier;
    }

    /** True when speech can be sent through a connected, unmuted voice chat. */
    public static boolean isReady() {
        try {
            return readiness.getAsBoolean();
        } catch (RuntimeException | LinkageError exception) {
            return false;
        }
    }

    /** Splits s16le mono PCM into frames and queues them. */
    public static void enqueue(byte[] pcm) {
        int samples = pcm.length / 2;
        for (int offset = 0; offset < samples; offset += FRAME_SAMPLES) {
            if (SIZE.get() >= MAX_FRAMES) {
                return;
            }

            short[] frame = new short[FRAME_SAMPLES];
            int count = Math.min(FRAME_SAMPLES, samples - offset);
            for (int i = 0; i < count; i++) {
                int index = (offset + i) * 2;
                frame[i] = (short) ((pcm[index] & 0xFF) | (pcm[index + 1] << 8));
            }
            FRAMES.add(frame);
            SIZE.incrementAndGet();
        }
    }

    /** Next frame to send, or null when nothing is being spoken. */
    public static short[] poll() {
        short[] frame = FRAMES.poll();
        if (frame != null) {
            SIZE.decrementAndGet();
        }
        return frame;
    }

    public static void clear() {
        FRAMES.clear();
        SIZE.set(0);
    }
}
