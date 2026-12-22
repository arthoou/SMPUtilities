package com.arthou.smputilities.client.tts;

import com.arthou.smputilities.mc.Texts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;

public final class VoiceClient {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "smputilities-voice");
            thread.setDaemon(true);
            return thread;
        }
    });
    private static final AtomicBoolean failureShown = new AtomicBoolean();

    private VoiceClient() {
    }

    public static void speak(String text, String voiceName, String pitch) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isBlank()) {
            return;
        }

        EXECUTOR.execute(() -> synthesizeAndPlay(trimmed, voiceName == null ? "" : voiceName.trim(), pitch == null ? "" : pitch.trim()));
    }

    /**
     * Everything happens inside the game: the cloud voice is fetched, decoded to PCM and
     * either handed to Simple Voice Chat (it goes out as your own voice, and anything
     * listening to the microphone, like NEXEL, receives it too) or played on the default
     * sound output when there is no voice chat to speak through.
     */
    private static void synthesizeAndPlay(String text, String voiceName, String pitch) {
        try {
            byte[] pcm = CloudTts.synthesize(text, voiceName, pitch);
            if (VoiceChatFeed.isReady()) {
                VoiceChatFeed.enqueue(pcm);
            } else {
                LocalPlayback.play(pcm);
            }
            failureShown.set(false);
        } catch (IOException | RuntimeException exception) {
            if (failureShown.compareAndSet(false, true)) {
                showClientMessage(Texts.translatable("tts.failed")
                    .withStyle(ChatFormatting.RED));
            }
        }
    }

    private static void showClientMessage(Component message) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(message, false);
            }
        });
    }
}
