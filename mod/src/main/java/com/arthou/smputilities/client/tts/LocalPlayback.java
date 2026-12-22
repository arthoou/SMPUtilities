package com.arthou.smputilities.client.tts;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.IOException;

/** Plays PCM on the default output; used when there is no voice chat to speak through. */
final class LocalPlayback {
    private LocalPlayback() {
    }

    static void play(byte[] pcm) throws IOException {
        SourceDataLine line = null;
        try {
            AudioFormat format = new AudioFormat(Pcm.SAMPLE_RATE, 16, 1, true, false);
            line = AudioSystem.getSourceDataLine(format);
            line.open(format);
            line.start();
            line.write(pcm, 0, pcm.length - (pcm.length % 2));
            line.drain();
        } catch (Exception exception) {
            throw new IOException("Audio playback failed: " + exception.getMessage(), exception);
        } finally {
            if (line != null) {
                line.close();
            }
        }
    }
}
