package com.codetone.impro;

import android.Manifest;
import android.content.Context;
import android.media.AudioRecord;
import android.os.Looper;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowAudioRecord;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.nio.file.Files;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 29)
@LooperMode(LooperMode.Mode.PAUSED)
public class ChorusRecorderTest {
    @Rule public TemporaryFolder directory = new TemporaryFolder();

    private final CountDownLatch readGate = new CountDownLatch(1);
    private boolean finished, saved;
    private String error;

    @Before public void setMicrophoneSource() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO);
        ShadowAudioRecord.setSource(new ShadowAudioRecord.AudioRecordSource() {
            private int sample;

            @Override public int readInShortArray(short[] buffer, int offset, int size, boolean blocking) {
                try {
                    if (!readGate.await(4, TimeUnit.SECONDS)) return AudioRecord.ERROR_INVALID_OPERATION;
                } catch (InterruptedException stop) {
                    Thread.currentThread().interrupt();
                    return AudioRecord.ERROR_INVALID_OPERATION;
                }
                for (int i = 0; i < size; i++) buffer[offset + i] = (short) (sample++ - 40);
                return size;
            }
        });
    }

    @After public void clearMicrophoneSource() {
        readGate.countDown();
        ShadowAudioRecord.clearSource();
    }

    @Test public void savesTheAlignedChorusAndReadsItBackWithoutTheCountIn() throws Exception {
        File destination = new File(directory.getRoot(), "last.wav");
        byte[] previous = {7, 3};
        Files.write(destination.toPath(), previous);
        AudioRenderer backing = backing();
        ChorusRecorder recorder = start(destination, backing);
        try {
            long started = ReflectionHelpers.getField(recorder, "startedNanos");
            int prefix = (int) backing.countInFrames;
            recorder.alignToDownbeat(started + Math.round(prefix * (1_000_000_000.0 / AudioRenderer.SAMPLE_RATE)));
            recorder.finish();
            readGate.countDown();
            waitForCapture();
            assertTrue(error, saved);
            try (WaveTake replay = new WaveTake(destination)) {
                short[] samples = new short[(int) backing.totalFrames + 2];
                assertEquals(backing.totalFrames, replay.render(samples, 1, samples.length - 1));
                assertEquals((short) (prefix - 40), samples[1]);
                assertEquals((short) (prefix + backing.totalFrames - 1 - 40), samples[samples.length - 2]);
                assertEquals(0, replay.render(samples, 0, 1));
            }
        } finally {
            recorder.cancel();
        }
    }

    @Test public void cancelledChorusLeavesThePreviousRecordingInPlace() throws Exception {
        File destination = new File(directory.getRoot(), "last.wav");
        byte[] previous = {7, 3};
        Files.write(destination.toPath(), previous);
        ChorusRecorder recorder = start(destination, backing());
        recorder.cancel();
        readGate.countDown();
        waitForCapture();
        assertFalse(saved);
        assertNull(error);
        assertArrayEquals(previous, Files.readAllBytes(destination.toPath()));
    }

    private static AudioRenderer backing() {
        return new AudioRenderer(MusicTheory.parse("Cmaj7"), 120, 4, false, true,
                0, 1, true, java.util.Collections.emptyList());
    }

    private ChorusRecorder start(File file, AudioRenderer backing) throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        return ChorusRecorder.start(context, file, backing, (capture, saved, error) -> {
            this.saved = saved;
            this.error = error;
            finished = true;
        });
    }

    private void waitForCapture() throws InterruptedException {
        for (int i = 0; i < 100 && !finished; i++) {
            shadowOf(Looper.getMainLooper()).idle();
            if (!finished) Thread.sleep(25);
        }
        assertTrue("No recorder completion callback", finished);
    }
}
