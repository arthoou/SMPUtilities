package com.arthou.smputilities.voice;

import com.arthou.smputilities.client.tts.VoiceChatFeed;
import de.maxhenkel.voicechat.api.VoicechatClientApi;
import de.maxhenkel.voicechat.api.audiochannel.ClientAudioChannel;
import de.maxhenkel.voicechat.api.events.ClientVoicechatConnectionEvent;
import de.maxhenkel.voicechat.api.events.ClientVoicechatInitializationEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MergeClientSoundEvent;

import java.util.UUID;

/**
 * Client half of the Simple Voice Chat plugin: the TTS goes into the microphone stream.
 *
 * {@link MergeClientSoundEvent} fires on every 20 ms microphone tick, even when you are not
 * talking, and the merged audio then goes through the normal pipeline: it is sent to other
 * players like your voice, and mods that tap the microphone (NEXEL, for live transcription)
 * receive it as well. Nothing here needs those mods. The same frames are also played through
 * Simple Voice Chat's own output, so you hear yourself on the speaker you chose there.
 *
 * Registered from {@link SvcPlugin} inside a try/catch: an older Simple Voice Chat without
 * these events simply keeps the TTS local.
 */
final class SvcClientEvents {
    private static volatile VoicechatClientApi client;
    private static volatile boolean connected;
    private static ClientAudioChannel selfChannel;

    private SvcClientEvents() {
    }

    static void register(EventRegistration registration) {
        VoiceChatFeed.setReadiness(SvcClientEvents::isReady);

        registration.registerEvent(ClientVoicechatInitializationEvent.class, event -> client = event.getVoicechat());

        registration.registerEvent(ClientVoicechatConnectionEvent.class, event -> {
            connected = event.isConnected();
            if (!connected) {
                selfChannel = null;
                VoiceChatFeed.clear();
            }
        });

        registration.registerEvent(MergeClientSoundEvent.class, event -> {
            if (!isReady()) {
                // muted or disabled: nothing may leave the microphone, so drop what is queued
                VoiceChatFeed.clear();
                return;
            }

            short[] frame = VoiceChatFeed.poll();
            if (frame != null) {
                event.mergeAudio(frame);
                playToSelf(frame);
            }
        });
    }

    private static void playToSelf(short[] frame) {
        VoicechatClientApi api = client;
        if (api == null) {
            return;
        }
        try {
            if (selfChannel == null) {
                selfChannel = api.createStaticAudioChannel(UUID.randomUUID());
            }
            if (selfChannel != null) {
                selfChannel.play(frame);
            }
        } catch (RuntimeException ignored) {
            // hearing yourself is best effort
        }
    }

    private static boolean isReady() {
        VoicechatClientApi api = client;
        return api != null && connected && !api.isDisabled() && !api.isMuted() && !api.isDisconnected();
    }
}
