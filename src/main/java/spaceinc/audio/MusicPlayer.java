package spaceinc.audio;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.JavaLayerException;
import javazoom.jl.decoder.SampleBuffer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.IntSupplier;

/**
 * Plays the soundtrack in a random order, a fresh one each pass, on a background thread.
 * Without a usable audio device the game carries on silently.
 */
public final class MusicPlayer implements AutoCloseable {
    /** Audio queued ahead of the speakers, which is also how fast volume changes are heard. */
    private static final double BUFFER_SECONDS = 0.2;

    private final List<String> tracks;
    private final IntSupplier volumePercent;
    private final Thread thread = new Thread(this::playLoop, "soundtrack");
    private volatile boolean running = true;
    private SourceDataLine line;

    public MusicPlayer(List<String> tracks, IntSupplier volumePercent) {
        this.tracks = tracks;
        this.volumePercent = volumePercent;
        thread.setDaemon(true);
    }

    public void start() {
        if (!tracks.isEmpty()) thread.start();
    }

    @Override
    public void close() {
        running = false;
        try {
            thread.join(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void playLoop() {
        try {
            TrackShuffle order = new TrackShuffle(tracks, new Random());
            // Stop once every track has failed since the last that played, rather than spinning on bad files.
            Set<String> failed = new HashSet<>();
            while (running && failed.size() < tracks.size()) {
                String track = order.next();
                if (playTrack(track)) failed.clear();
                else failed.add(track);
            }
        } catch (LineUnavailableException e) {
            System.err.println("Music disabled, no audio output: " + e.getMessage());
        } finally {
            closeLine();
        }
    }

    /** Returns true if any of the track played. A track that cannot be read is skipped. */
    private boolean playTrack(String resource) throws LineUnavailableException {
        if (!running) return false;
        boolean played = false;
        try (InputStream in = MusicPlayer.class.getResourceAsStream(resource)) {
            if (in == null) throw new IOException("not found");
            Bitstream stream = new Bitstream(new BufferedInputStream(in));
            Decoder decoder = new Decoder();
            for (Header frame = stream.readFrame(); running && frame != null; frame = stream.readFrame()) {
                write((SampleBuffer) decoder.decodeFrame(frame, stream));
                stream.closeFrame();
                played = true;
            }
        } catch (IOException | JavaLayerException | RuntimeException e) {
            System.err.println("Skipping music track " + resource + ": " + e);
        }
        return played;
    }

    private void write(SampleBuffer decoded) throws LineUnavailableException {
        AudioFormat format = new AudioFormat(
            decoded.getSampleFrequency(), 16, decoded.getChannelCount(), true, false);
        if (line == null || !line.getFormat().matches(format)) openLine(format);
        byte[] pcm = scaledPcm(decoded.getBuffer(), decoded.getBufferLength(), gain(volumePercent.getAsInt()));
        line.write(pcm, 0, pcm.length);
    }

    /** Squared so the slider sounds even: loudness is not heard linearly. */
    static float gain(int percent) {
        float level = percent / 100f;
        return level * level;
    }

    /** 16-bit little-endian bytes of the samples at the given volume. */
    private static byte[] scaledPcm(short[] samples, int count, float gain) {
        byte[] pcm = new byte[count * 2];
        for (int i = 0; i < count; i++) {
            int value = Math.round(samples[i] * gain);
            pcm[i * 2] = (byte) value;
            pcm[i * 2 + 1] = (byte) (value >> 8);
        }
        return pcm;
    }

    private void openLine(AudioFormat format) throws LineUnavailableException {
        closeLine();
        int bufferBytes = (int) (format.getSampleRate() * BUFFER_SECONDS) * format.getFrameSize();
        try {
            line = AudioSystem.getSourceDataLine(format);
        } catch (IllegalArgumentException e) {
            throw new LineUnavailableException(e.getMessage());
        }
        line.open(format, bufferBytes);
        line.start();
    }

    private void closeLine() {
        if (line == null) return;
        line.stop();
        line.flush();
        line.close();
        line = null;
    }
}
