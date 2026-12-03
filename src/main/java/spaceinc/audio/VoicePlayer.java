package spaceinc.audio;

import spaceinc.story.VoiceOut;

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
import java.util.function.IntSupplier;

/**
 * Says comms lines, one at a time, on a background thread at the effects volume. A new line
 * cuts off one still playing. Without a usable audio device the game carries on silently.
 */
public final class VoicePlayer implements VoiceOut, AutoCloseable {
    private static final double BUFFER_SECONDS = 0.2;

    private final IntSupplier volumePercent;
    private final Thread thread = new Thread(this::playLoop, "comms voice");
    private final Object lock = new Object();
    private volatile boolean running = true;
    private volatile boolean speaking;
    /** The line asked for and not yet started, or null. */
    private String next;
    private SourceDataLine line;

    public VoicePlayer(IntSupplier volumePercent) {
        this.volumePercent = volumePercent;
        thread.setDaemon(true);
    }

    public void start() {
        thread.start();
    }

    @Override
    public void say(String resource) {
        synchronized (lock) {
            next = resource;
            speaking = true;
            lock.notifyAll();
        }
    }

    @Override
    public boolean speaking() {
        return speaking;
    }

    @Override
    public void close() {
        synchronized (lock) {
            running = false;
            lock.notifyAll();
        }
        try {
            thread.join(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void playLoop() {
        try {
            for (String resource = await(); resource != null; resource = await()) play(resource);
        } catch (LineUnavailableException e) {
            System.err.println("Comms voices disabled, no audio output: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            speaking = false;
            closeLine();
        }
    }

    /** Waits for a line to say. @return it, or null once closed */
    private String await() throws InterruptedException {
        synchronized (lock) {
            while (running && next == null) {
                speaking = false;
                lock.wait();
            }
            String resource = next;
            next = null;
            return running ? resource : null;
        }
    }

    /** Plays a line until it ends or another is asked for. */
    private void play(String resource) throws LineUnavailableException {
        try (InputStream in = VoicePlayer.class.getResourceAsStream(resource)) {
            if (in == null) throw new IOException("not found");
            Bitstream stream = new Bitstream(new BufferedInputStream(in));
            Decoder decoder = new Decoder();
            for (Header frame = stream.readFrame(); frame != null && !interrupted(); frame = stream.readFrame()) {
                write((SampleBuffer) decoder.decodeFrame(frame, stream));
                stream.closeFrame();
            }
            if (line != null) line.drain();
        } catch (IOException | JavaLayerException | RuntimeException e) {
            System.err.println("Skipping comms line " + resource + ": " + e);
        }
    }

    /** True once the player has closed or another line is waiting. */
    private boolean interrupted() {
        synchronized (lock) {
            return !running || next != null;
        }
    }

    private void write(SampleBuffer decoded) throws LineUnavailableException {
        AudioFormat format = new AudioFormat(decoded.getSampleFrequency(), 16, decoded.getChannelCount(), true, false);
        if (line == null || !line.getFormat().matches(format)) openLine(format);
        float gain = MusicPlayer.gain(volumePercent.getAsInt());
        byte[] pcm = MusicPlayer.scaledPcm(decoded.getBuffer(), decoded.getBufferLength(), gain);
        line.write(pcm, 0, pcm.length);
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
