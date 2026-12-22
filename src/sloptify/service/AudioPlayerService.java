package sloptify.service;

import sloptify.model.Track;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.SourceDataLine;
import javax.swing.SwingUtilities;
import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

// Lightweight audio engine for MP3 and WAV
public class AudioPlayerService {

    public enum State {
        STOPPED,
        PLAYING,
        PAUSED
    }

    public interface PlaybackListener {
        void onStateChanged(State state, Track track);
        void onProgress(int currentSeconds, int totalSeconds);
        void onTrackCompleted(Track track);
        void onPlaybackError(String message);
    }

    private final AtomicLong sessionCounter = new AtomicLong(0);
    private final Object pauseLock = new Object();

    private volatile State state = State.STOPPED;
    private volatile Track currentTrack;
    private volatile float volume = 0.8f; // Range 0.0 to 1.0
    private volatile SourceDataLine activeLine;
    private volatile Process activeMp4Process;
    private volatile BufferedWriter activeMp4Writer;
    private volatile PlaybackListener listener;
    private volatile int currentSeconds = 0;
    private volatile int totalSeconds = 0;

    public AudioPlayerService() {
        // Stop playback when JVM exits
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop, "audio-shutdown"));
    }

    public void setListener(PlaybackListener listener) {
        this.listener = listener;
    }

    public State getState() {
        return state;
    }

    public Track getCurrentTrack() {
        return currentTrack;
    }

    public float getVolume() {
        return volume;
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0f, Math.min(1f, volume));
        applyVolume(activeLine);
        sendMp4Command(String.format(Locale.US, "VOL:%.3f", this.volume));
    }

    public void play(Track track) {
        playFromFraction(track, 0.0);
    }

    public void seekToFraction(double fraction) {
        if (currentTrack == null) {
            return;
        }
        double clamped = Math.max(0.0, Math.min(0.99, fraction));
        boolean wasPaused = (state == State.PAUSED);
        playFromFraction(currentTrack, clamped);
        if (wasPaused) {
            pause();
        }
    }

    private void playFromFraction(Track track, double startFraction) {
        if (track == null || track.getFilePath() == null) {
            return;
        }

        File file = new File(track.getFilePath());
        if (!file.exists()) {
            notifyError("Audio file not found: " + track.getFilePath());
            return;
        }

        long sessionId = sessionCounter.incrementAndGet();
        synchronized (pauseLock) {
            state = State.PLAYING;
            pauseLock.notifyAll();
        }
        closeActiveLine();
        closeMp4Player();

        this.currentTrack = track;
        int probedDuration = track.getDurationSeconds() > 0
                ? track.getDurationSeconds()
                : probeDurationSeconds(file);
        if (probedDuration > 0 && track.getDurationSeconds() <= 0) {
            track.setDurationSeconds(probedDuration);
        }
        this.totalSeconds = Math.max(1, probedDuration);
        this.currentSeconds = (int) Math.round(this.totalSeconds * startFraction);

        notifyState(State.PLAYING, track);
        notifyProgress(this.currentSeconds, this.totalSeconds);

        Thread playbackThread = new Thread(() -> {
            String lower = file.getName().toLowerCase();
            try {
                if (isMp4Container(file)) {
                    playWithMediaPlayer(file, startFraction, sessionId, track, ".m4a");
                } else if (lower.endsWith(".mp3")) {
                    try {
                        playMp3(file, startFraction, sessionId, track);
                    } catch (Exception mp3Ex) {
                        if (sessionCounter.get() == sessionId) {
                            // Fallback to Windows media engine
                            playWithMediaPlayer(file, startFraction, sessionId, track, ".mp3");
                        }
                    }
                } else if (lower.endsWith(".wav")) {
                    playWav(file, startFraction, sessionId, track);
                } else {
                    notifyError("Unsupported audio format: " + file.getName());
                }
            } catch (Exception ex) {
                if (sessionCounter.get() == sessionId) {
                    notifyError("Playback error: " + ex.getMessage());
                }
            }
        }, "audio-playback-" + sessionId);
        playbackThread.setDaemon(true);
        playbackThread.start();
    }

    public void pause() {
        if (state == State.PLAYING) {
            state = State.PAUSED;
            sendMp4Command("PAUSE");
            notifyState(State.PAUSED, currentTrack);
        }
    }

    public void resume() {
        if (state == State.PAUSED) {
            synchronized (pauseLock) {
                state = State.PLAYING;
                pauseLock.notifyAll();
            }
            sendMp4Command("RESUME");
            notifyState(State.PLAYING, currentTrack);
        }
    }

    public void stop() {
        sessionCounter.incrementAndGet();
        synchronized (pauseLock) {
            state = State.STOPPED;
            pauseLock.notifyAll();
        }
        closeActiveLine();
        closeMp4Player();
        currentSeconds = 0;
        notifyState(State.STOPPED, currentTrack);
        notifyProgress(0, totalSeconds);
    }

    public static int probeDurationSeconds(File file) {
        if (file == null || !file.exists()) {
            return 0;
        }
        if (isMp4Container(file)) {
            return probeMp4DurationSeconds(file);
        }
        String lower = file.getName().toLowerCase();
        if (lower.endsWith(".wav")) {
            try (AudioInputStream ais = AudioSystem.getAudioInputStream(file)) {
                AudioFormat fmt = ais.getFormat();
                long frames = ais.getFrameLength();
                if (frames > 0 && fmt.getFrameRate() > 0) {
                    return Math.max(1, Math.round(frames / fmt.getFrameRate()));
                }
            } catch (Exception ignored) {
            }
        } else if (lower.endsWith(".mp3")) {
            try (InputStream is = new BufferedInputStream(new FileInputStream(file))) {
                Bitstream bitstream = new Bitstream(is);
                Header header = bitstream.readFrame();
                if (header != null) {
                    float totalMs = header.total_ms((int) file.length());
                    bitstream.closeFrame();
                    bitstream.close();
                    return Math.max(1, Math.round(totalMs / 1000.0f));
                }
                bitstream.close();
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    private void playMp3(File file, double startFraction, long sessionId, Track track) throws Exception {
        long fileLength = file.length();
        long skipBytes = Math.max(0L, (long) (fileLength * startFraction));

        try (FileInputStream fis = new FileInputStream(file);
             BufferedInputStream bis = new BufferedInputStream(fis)) {

            if (skipBytes > 0) {
                long remaining = skipBytes;
                while (remaining > 0) {
                    long skipped = bis.skip(remaining);
                    if (skipped <= 0) {
                        break;
                    }
                    remaining -= skipped;
                }
            }

            Bitstream bitstream = new Bitstream(bis);
            Decoder decoder = new Decoder();
            SourceDataLine line = null;
            long playedSamples = 0;
            int sampleRate = 44100;
            int channels = 2;
            int startOffsetSec = (int) Math.round(totalSeconds * startFraction);
            long lastUiUpdateMs = 0;
            int badFrames = 0;

            try {
                while (sessionCounter.get() == sessionId) {
                    waitIfPaused(sessionId);
                    if (sessionCounter.get() != sessionId) {
                        break;
                    }

                    Header header = bitstream.readFrame();
                    if (header == null) {
                        break; // End of stream
                    }

                    SampleBuffer output;
                    try {
                        output = (SampleBuffer) decoder.decodeFrame(header, bitstream);
                        badFrames = 0;
                    } catch (Exception frameEx) {
                        // Skip corrupt or misaligned frame
                        bitstream.closeFrame();
                        badFrames++;
                        if (badFrames > 50) {
                            throw frameEx;
                        }
                        continue;
                    }
                    if (line == null) {
                        sampleRate = decoder.getOutputFrequency();
                        channels = decoder.getOutputChannels();
                        AudioFormat format = new AudioFormat(sampleRate, 16, channels, true, false);
                        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
                        line = (SourceDataLine) AudioSystem.getLine(info);
                        line.open(format);
                        applyVolume(line);
                        line.start();
                        activeLine = line;
                    }

                    short[] pcm = output.getBuffer();
                    int len = output.getBufferLength();
                    byte[] bytes = new byte[len * 2];
                    for (int i = 0; i < len; i++) {
                        short s = pcm[i];
                        bytes[i * 2] = (byte) (s & 0xff);
                        bytes[i * 2 + 1] = (byte) ((s >> 8) & 0xff);
                    }
                    line.write(bytes, 0, bytes.length);

                    playedSamples += (len / Math.max(1, channels));
                    long now = System.currentTimeMillis();
                    if (now - lastUiUpdateMs >= 250) {
                        lastUiUpdateMs = now;
                        int elapsed = startOffsetSec + (int) (playedSamples / Math.max(1, sampleRate));
                        currentSeconds = Math.min(totalSeconds, elapsed);
                        notifyProgress(currentSeconds, totalSeconds);
                    }

                    bitstream.closeFrame();
                }

                if (sessionCounter.get() == sessionId) {
                    if (line != null) {
                        line.drain();
                    }
                    state = State.STOPPED;
                    notifyProgress(totalSeconds, totalSeconds);
                    notifyCompleted(track);
                }
            } finally {
                try {
                    bitstream.close();
                } catch (Exception ignored) {
                }
                if (line != null) {
                    try {
                        line.stop();
                        line.close();
                    } catch (Exception ignored) {
                    }
                    if (activeLine == line) {
                        activeLine = null;
                    }
                }
            }
        }
    }

    private void playWav(File file, double startFraction, long sessionId, Track track) throws Exception {
        try (AudioInputStream rawStream = AudioSystem.getAudioInputStream(file)) {
            AudioFormat baseFormat = rawStream.getFormat();
            AudioFormat decodedFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    baseFormat.getSampleRate(),
                    16,
                    baseFormat.getChannels(),
                    baseFormat.getChannels() * 2,
                    baseFormat.getSampleRate(),
                    false
            );

            try (AudioInputStream ais = AudioSystem.getAudioInputStream(decodedFormat, rawStream)) {
                int frameSize = Math.max(1, decodedFormat.getFrameSize());
                long totalFrames = rawStream.getFrameLength();
                if (startFraction > 0 && totalFrames > 0) {
                    long skipBytes = (long) (totalFrames * frameSize * startFraction);
                    skipBytes -= (skipBytes % frameSize);
                    while (skipBytes > 0) {
                        long skipped = ais.skip(skipBytes);
                        if (skipped <= 0) {
                            break;
                        }
                        skipBytes -= skipped;
                    }
                }

                DataLine.Info info = new DataLine.Info(SourceDataLine.class, decodedFormat);
                SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
                line.open(decodedFormat);
                applyVolume(line);
                line.start();
                activeLine = line;

                byte[] buffer = new byte[4096];
                long bytesReadTotal = 0;
                int startOffsetSec = (int) Math.round(totalSeconds * startFraction);
                long bytesPerSecond = (long) (decodedFormat.getSampleRate() * frameSize);
                long lastUiUpdateMs = 0;

                try {
                    int n;
                    while (sessionCounter.get() == sessionId && (n = ais.read(buffer, 0, buffer.length)) != -1) {
                        waitIfPaused(sessionId);
                        if (sessionCounter.get() != sessionId) {
                            break;
                        }
                        line.write(buffer, 0, n);
                        bytesReadTotal += n;

                        long now = System.currentTimeMillis();
                        if (now - lastUiUpdateMs >= 250 && bytesPerSecond > 0) {
                            lastUiUpdateMs = now;
                            int elapsed = startOffsetSec + (int) (bytesReadTotal / bytesPerSecond);
                            currentSeconds = Math.min(totalSeconds, elapsed);
                            notifyProgress(currentSeconds, totalSeconds);
                        }
                    }

                    if (sessionCounter.get() == sessionId) {
                        line.drain();
                        state = State.STOPPED;
                        notifyProgress(totalSeconds, totalSeconds);
                        notifyCompleted(track);
                    }
                } finally {
                    line.stop();
                    line.close();
                    if (activeLine == line) {
                        activeLine = null;
                    }
                }
            }
        }
    }

    private void waitIfPaused(long sessionId) {
        synchronized (pauseLock) {
            while (state == State.PAUSED && sessionCounter.get() == sessionId) {
                try {
                    pauseLock.wait(200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    private void applyVolume(SourceDataLine line) {
        if (line == null || !line.isOpen()) {
            return;
        }
        try {
            if (line.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) line.getControl(FloatControl.Type.MASTER_GAIN);
                if (volume <= 0.001f) {
                    gain.setValue(gain.getMinimum());
                } else {
                    float dB = (float) (20.0 * Math.log10(volume));
                    dB = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
                    gain.setValue(dB);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void closeActiveLine() {
        SourceDataLine line = activeLine;
        if (line != null) {
            try {
                line.stop();
                line.close();
            } catch (Exception ignored) {
            }
            activeLine = null;
        }
    }

    private void notifyState(State newState, Track track) {
        PlaybackListener l = listener;
        if (l != null) {
            SwingUtilities.invokeLater(() -> l.onStateChanged(newState, track));
        }
    }

    private void notifyProgress(int currentSec, int totalSec) {
        PlaybackListener l = listener;
        if (l != null) {
            SwingUtilities.invokeLater(() -> l.onProgress(currentSec, totalSec));
        }
    }

    private void notifyCompleted(Track track) {
        PlaybackListener l = listener;
        if (l != null) {
            SwingUtilities.invokeLater(() -> l.onTrackCompleted(track));
        }
    }

    private void playWithMediaPlayer(File file, double startFraction, long sessionId, Track track, String ext) throws Exception {
        File tempAudio = File.createTempFile("sloptify_", ext);
        File tempScript = File.createTempFile("sloptify_player_", ".ps1");
        Files.copy(file.toPath(), tempAudio.toPath(), StandardCopyOption.REPLACE_EXISTING);
        long parentPid = ProcessHandle.current().pid();

        String ps = """
                param([string]$path, [double]$startSec, [double]$vol, [long]$parentPid)
                Add-Type -AssemblyName PresentationCore,WindowsBase
                $code = @'
                using System;
                using System.Diagnostics;
                using System.Threading;
                using System.Windows.Media;
                using System.Windows.Threading;
                public class Mp4Host {
                    private static void ShutdownHost(Dispatcher disp, DispatcherTimer timer, MediaPlayer mp) {
                        timer.Stop();
                        mp.Stop();
                        mp.Close();
                        disp.BeginInvokeShutdown(DispatcherPriority.Background);
                    }
                    public static void Run(string path, double startSec, double vol, long parentPid) {
                        Dispatcher disp = Dispatcher.CurrentDispatcher;
                        MediaPlayer mp = new MediaPlayer();
                        mp.Volume = vol;
                        bool seekDone = false;
                        DispatcherTimer timer = new DispatcherTimer();
                        timer.Interval = TimeSpan.FromMilliseconds(250);
                        mp.MediaOpened += (s, e) => {
                            int dur = mp.NaturalDuration.HasTimeSpan ? (int)Math.Round(mp.NaturalDuration.TimeSpan.TotalSeconds) : 0;
                            Console.WriteLine("DURATION:" + dur);
                            Console.Out.Flush();
                            if (!seekDone && startSec > 0) {
                                seekDone = true;
                                mp.Position = TimeSpan.FromSeconds(startSec);
                            }
                        };
                        mp.MediaEnded += (s, e) => {
                            Console.WriteLine("COMPLETED");
                            Console.Out.Flush();
                            ShutdownHost(disp, timer, mp);
                        };
                        mp.MediaFailed += (s, e) => {
                            Console.WriteLine("ERROR:" + (e.ErrorException != null ? e.ErrorException.Message : "Unknown"));
                            Console.Out.Flush();
                            ShutdownHost(disp, timer, mp);
                        };
                        timer.Tick += (s, e) => {
                            try {
                                Process.GetProcessById((int)parentPid);
                            } catch {
                                ShutdownHost(disp, timer, mp);
                                return;
                            }
                            if (mp.NaturalDuration.HasTimeSpan) {
                                int cur = (int)Math.Floor(mp.Position.TotalSeconds);
                                int tot = (int)Math.Round(mp.NaturalDuration.TimeSpan.TotalSeconds);
                                Console.WriteLine("POS:" + cur + ":" + tot);
                                Console.Out.Flush();
                            }
                        };
                        Thread cmdThread = new Thread(() => {
                            string line;
                            while ((line = Console.ReadLine()) != null) {
                                string cmd = line.Trim();
                                disp.BeginInvoke(new Action(() => {
                                    if (cmd == "PAUSE") mp.Pause();
                                    else if (cmd == "RESUME") mp.Play();
                                    else if (cmd.StartsWith("VOL:")) {
                                        double v;
                                        if (double.TryParse(cmd.Substring(4), System.Globalization.NumberStyles.Float, System.Globalization.CultureInfo.InvariantCulture, out v)) mp.Volume = v;
                                    } else if (cmd == "STOP") {
                                        ShutdownHost(disp, timer, mp);
                                    }
                                }));
                                if (cmd == "STOP") return;
                            }
                            disp.BeginInvoke(new Action(() => ShutdownHost(disp, timer, mp)));
                        });
                        cmdThread.IsBackground = true;
                        cmdThread.Start();
                        mp.Open(new Uri(path));
                        mp.Play();
                        timer.Start();
                        Dispatcher.Run();
                    }
                }
                '@
                Add-Type -ReferencedAssemblies PresentationCore,WindowsBase -TypeDefinition $code
                [Mp4Host]::Run($path, $startSec, $vol, $parentPid)
                """;
        Files.writeString(tempScript.toPath(), ps, StandardCharsets.UTF_8);

        double startSec = Math.max(0.0, this.totalSeconds * startFraction);
        ProcessBuilder pb = new ProcessBuilder(
                "powershell", "-STA", "-NoProfile", "-ExecutionPolicy", "Bypass",
                "-File", tempScript.getAbsolutePath(),
                tempAudio.getAbsolutePath(),
                String.format(Locale.US, "%.2f", startSec),
                String.format(Locale.US, "%.3f", this.volume),
                String.valueOf(parentPid)
        );
        pb.redirectErrorStream(true);
        Process proc = pb.start();
        activeMp4Process = proc;
        activeMp4Writer = new BufferedWriter(new OutputStreamWriter(proc.getOutputStream(), StandardCharsets.UTF_8));

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (sessionCounter.get() == sessionId && (line = reader.readLine()) != null) {
                if (line.startsWith("DURATION:")) {
                    int dur = parseIntSafe(line.substring(9), totalSeconds);
                    if (dur > 0) {
                        totalSeconds = dur;
                        track.setDurationSeconds(dur);
                    }
                } else if (line.startsWith("POS:")) {
                    String[] parts = line.substring(4).split(":");
                    if (parts.length == 2) {
                        int cur = parseIntSafe(parts[0], currentSeconds);
                        int tot = parseIntSafe(parts[1], totalSeconds);
                        if (tot > 0) totalSeconds = tot;
                        currentSeconds = Math.min(totalSeconds, cur);
                        notifyProgress(currentSeconds, totalSeconds);
                    }
                } else if ("COMPLETED".equals(line)) {
                    if (sessionCounter.get() == sessionId) {
                        state = State.STOPPED;
                        notifyProgress(totalSeconds, totalSeconds);
                        notifyCompleted(track);
                    }
                    break;
                } else if (line.startsWith("ERROR:")) {
                    if (sessionCounter.get() == sessionId) {
                        notifyError("Playback error: " + line.substring(6));
                    }
                    break;
                }
            }
        } finally {
            closeMp4Player();
            proc.waitFor();
            Files.deleteIfExists(tempAudio.toPath());
            Files.deleteIfExists(tempScript.toPath());
        }
    }

    private void sendMp4Command(String cmd) {
        BufferedWriter w = activeMp4Writer;
        if (w != null) {
            try {
                w.write(cmd);
                w.newLine();
                w.flush();
            } catch (Exception ignored) {
            }
        }
    }

    private void closeMp4Player() {
        sendMp4Command("STOP");
        BufferedWriter w = activeMp4Writer;
        activeMp4Writer = null;
        if (w != null) {
            try {
                w.close();
            } catch (Exception ignored) {
            }
        }
        Process p = activeMp4Process;
        activeMp4Process = null;
        if (p != null && p.isAlive()) {
            p.destroyForcibly();
        }
    }

    private static int parseIntSafe(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int probeMp4DurationSeconds(File file) {
        // Scan MP4 header for mvhd atom
        try (InputStream is = new FileInputStream(file)) {
            byte[] buf = is.readNBytes(4096);
            for (int i = 0; i <= buf.length - 28; i++) {
                if (buf[i] == 'm' && buf[i + 1] == 'v' && buf[i + 2] == 'h' && buf[i + 3] == 'd') {
                    int version = buf[i + 4] & 0xFF;
                    if (version == 0 && i + 24 <= buf.length) {
                        long timescale = readUInt32(buf, i + 16);
                        long duration = readUInt32(buf, i + 20);
                        if (timescale > 0) {
                            return Math.max(1, (int) Math.round((double) duration / timescale));
                        }
                    } else if (version == 1 && i + 36 <= buf.length) {
                        long timescale = readUInt32(buf, i + 24);
                        long duration = readUInt64(buf, i + 28);
                        if (timescale > 0) {
                            return Math.max(1, (int) Math.round((double) duration / timescale));
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private static long readUInt32(byte[] b, int off) {
        return ((b[off] & 0xFFL) << 24) | ((b[off + 1] & 0xFFL) << 16)
                | ((b[off + 2] & 0xFFL) << 8) | (b[off + 3] & 0xFFL);
    }

    private static long readUInt64(byte[] b, int off) {
        return (readUInt32(b, off) << 32) | readUInt32(b, off + 4);
    }

    private static boolean isMp4Container(File file) {
        // Detect MP4 ftyp header bytes
        byte[] header = new byte[12];
        try (InputStream is = new FileInputStream(file)) {
            int read = is.read(header);
            return read >= 8 && header[4] == 'f' && header[5] == 't'
                    && header[6] == 'y' && header[7] == 'p';
        } catch (Exception ignored) {
            return false;
        }
    }

    private void notifyError(String message) {
        PlaybackListener l = listener;
        if (l != null) {
            SwingUtilities.invokeLater(() -> l.onPlaybackError(message));
        }
    }
}
