package com.codetone.impro;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTimestamp;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Captures microphone PCM and saves just the backing's first full chorus. */
final class ChorusRecorder {
    interface Listener { void finished(ChorusRecorder capture, boolean saved, String error); }

    private static final int RATE = AudioRenderer.SAMPLE_RATE;
    private static final double NANOS_PER_FRAME = 1_000_000_000.0 / RATE;
    private static final int BUFFER_FRAMES = 1024;

    private final AudioRecord input;
    private final File destination, scratchDirectory;
    private final long takeFrames, maxFrames, startedNanos;
    private final Listener listener;
    private volatile long downbeatNanos;
    private volatile boolean finishRequested, cancelled;

    static ChorusRecorder start(Context context, File destination, AudioRenderer backing, Listener listener) throws IOException {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            throw new IOException("녹음하려면 마이크 권한이 필요합니다.");
        File directory = destination.getParentFile();
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("녹음 폴더를 만들지 못했습니다.");
        int minimum = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minimum <= 0) throw new IOException("이 기기의 마이크를 준비하지 못했습니다.");
        AudioRecord input = new AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_IN_MONO).build())
                .setBufferSizeInBytes(Math.max(minimum, 4 * BUFFER_FRAMES))
                .build();
        try {
            input.startRecording();
            if (input.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING)
                throw new IOException("마이크 녹음을 시작하지 못했습니다.");
            ChorusRecorder capture = new ChorusRecorder(input, destination, context.getCacheDir(), backing, listener);
            new Thread(capture::run, "impro-recording").start();
            return capture;
        } catch (RuntimeException | IOException problem) {
            input.release();
            throw problem;
        }
    }

    private ChorusRecorder(AudioRecord input, File destination, File cache, AudioRenderer backing, Listener listener) {
        this.input = input;
        this.destination = destination;
        scratchDirectory = cache;
        takeFrames = backing.totalFrames;
        maxFrames = backing.countInFrames + takeFrames + 5L * RATE;
        startedNanos = System.nanoTime();
        this.listener = listener;
    }

    void alignToDownbeat(long timeNanos) {
        if (downbeatNanos == 0 && timeNanos != 0) downbeatNanos = timeNanos;
    }

    boolean needsAlignment() { return downbeatNanos == 0; }

    void finish() { finishRequested = true; }

    synchronized void cancel() { cancelled = true; }

    private void run() {
        File raw = null, wave = null;
        boolean saved = false;
        String error = null;
        try {
            long firstFrame;
            try {
                raw = File.createTempFile("lesson-take-", ".pcm", scratchDirectory);
                try (OutputStream stream = new BufferedOutputStream(new FileOutputStream(raw))) {
                    firstFrame = readChorus(stream);
                }
            } finally {
                try {
                    input.stop();
                } finally {
                    input.release();
                }
            }
            if (!cancelled) {
                wave = File.createTempFile("lesson-take-", ".tmp", destination.getParentFile());
                WaveTake.write(raw, wave, firstFrame, takeFrames);
                synchronized (this) {
                    if (!cancelled) {
                        Files.move(wave.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE,
                                StandardCopyOption.REPLACE_EXISTING);
                        saved = true;
                    }
                }
            }
        } catch (IOException | RuntimeException | InterruptedException problem) {
            if (!cancelled) error = "한 코러스를 녹음하지 못했어요. 마이크와 저장 공간을 확인해 주세요.";
        } finally {
            if (raw != null) raw.delete();
            if (wave != null) wave.delete();
            boolean tookRecording = saved;
            String reason = error;
            new Handler(Looper.getMainLooper()).post(() -> listener.finished(this, tookRecording, reason));
        }
    }

    private long readChorus(OutputStream stream) throws IOException, InterruptedException {
        short[] audio = new short[BUFFER_FRAMES];
        byte[] bytes = new byte[BUFFER_FRAMES * 2];
        long written = 0;
        long microphoneZero = startedNanos;
        boolean timestampAvailable = false;
        AudioTimestamp timestamp = new AudioTimestamp();
        long deadline = startedNanos + Math.round(maxFrames * NANOS_PER_FRAME);
        while (!cancelled) {
            if (finishRequested) {
                if (downbeatNanos == 0) throw new IOException("No backing timestamp");
                long firstFrame = Math.round((downbeatNanos - microphoneZero) / NANOS_PER_FRAME);
                if (firstFrame >= 0 && written >= firstFrame + takeFrames) return firstFrame;
            }
            if (written >= maxFrames || System.nanoTime() >= deadline) throw new IOException("Incomplete recording");
            int length = input.read(audio, 0, (int) Math.min(audio.length, maxFrames - written), AudioRecord.READ_BLOCKING);
            if (length < 0) throw new IOException("Microphone read failed");
            if (length == 0) {
                Thread.sleep(10);
                continue;
            }
            if (!timestampAvailable && input.getTimestamp(timestamp, AudioTimestamp.TIMEBASE_MONOTONIC) == AudioRecord.SUCCESS
                    && timestamp.framePosition > 0) {
                microphoneZero = timestamp.nanoTime - Math.round(timestamp.framePosition * NANOS_PER_FRAME);
                timestampAvailable = true;
            }
            for (int i = 0; i < length; i++) {
                bytes[2 * i] = (byte) audio[i];
                bytes[2 * i + 1] = (byte) (audio[i] >>> 8);
            }
            stream.write(bytes, 0, length * 2);
            written += length;
        }
        return 0;
    }
}
