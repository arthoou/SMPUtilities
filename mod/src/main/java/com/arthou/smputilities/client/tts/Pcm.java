package com.arthou.smputilities.client.tts;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Turns MP3 into raw PCM for voice chat mods: signed 16 bit little endian,
 * mono, 48 kHz. That is exactly what Simple Voice Chat expects for the
 * microphone, so the mod can cut it into 20 ms frames without any conversion.
 */
final class Pcm {
    static final int SAMPLE_RATE = 48_000;

    private Pcm() {
    }

    static byte[] fromMp3(byte[] mp3) throws IOException {
        Bitstream bitstream = new Bitstream(new ByteArrayInputStream(mp3));
        Decoder decoder = new Decoder();
        ByteArrayOutputStream mono = new ByteArrayOutputStream(mp3.length * 8);
        int sourceRate = 0;

        try {
            Header header;
            while ((header = bitstream.readFrame()) != null) {
                SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(header, bitstream);
                sourceRate = samples.getSampleFrequency();
                int channels = Math.max(1, samples.getChannelCount());
                short[] buffer = samples.getBuffer();
                int length = samples.getBufferLength();

                for (int i = 0; i + channels <= length; i += channels) {
                    int sum = 0;
                    for (int c = 0; c < channels; c++) {
                        sum += buffer[i + c];
                    }
                    short value = (short) (sum / channels);
                    mono.write(value & 0xFF);
                    mono.write((value >> 8) & 0xFF);
                }
                bitstream.closeFrame();
            }
        } catch (Exception exception) {
            throw new IOException("MP3 decode failed: " + exception.getMessage(), exception);
        } finally {
            try {
                bitstream.close();
            } catch (Exception ignored) {
                // nothing useful to do while closing
            }
        }

        if (sourceRate <= 0 || mono.size() == 0) {
            throw new IOException("MP3 contained no audio");
        }

        return resample(mono.toByteArray(), sourceRate);
    }

    /** Linear interpolation; plenty for speech. */
    private static byte[] resample(byte[] pcm, int sourceRate) {
        if (sourceRate == SAMPLE_RATE) {
            return pcm;
        }

        int inCount = pcm.length / 2;
        int outCount = (int) ((long) inCount * SAMPLE_RATE / sourceRate);
        byte[] out = new byte[outCount * 2];
        double step = (double) sourceRate / SAMPLE_RATE;

        for (int i = 0; i < outCount; i++) {
            double position = i * step;
            int index = (int) position;
            double fraction = position - index;
            int a = sample(pcm, index);
            int b = sample(pcm, Math.min(index + 1, inCount - 1));
            short value = (short) Math.round(a + (b - a) * fraction);
            out[i * 2] = (byte) (value & 0xFF);
            out[i * 2 + 1] = (byte) ((value >> 8) & 0xFF);
        }
        return out;
    }

    private static int sample(byte[] pcm, int index) {
        return (short) ((pcm[index * 2] & 0xFF) | (pcm[index * 2 + 1] << 8));
    }
}
