package com.codetone.impro;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;

/** The mono, 16-bit WAV format used for private lesson recordings. */
final class WaveTake implements AudioPlayer.Source {
    private static final int HEADER_BYTES = 44;
    private static final int FRAME_BYTES = 2;
    private static final int RIFF = 0x52494646, WAVE = 0x57415645, FMT = 0x666d7420, DATA = 0x64617461;
    private static final int SAMPLE_RATE = AudioRenderer.SAMPLE_RATE;

    private final File file;
    private DataInputStream input;
    private int remainingFrames;
    private byte[] bytes = new byte[0];

    WaveTake(File file) { this.file = file; }

    static void write(File pcm, File wav, long firstFrame, long frames) throws IOException {
        if (firstFrame < 0 || frames <= 0 || frames > (Integer.MAX_VALUE - HEADER_BYTES) / FRAME_BYTES)
            throw new IOException("녹음 구간이 올바르지 않습니다.");
        long byteCount = frames * FRAME_BYTES;
        try (RandomAccessFile raw = new RandomAccessFile(pcm, "r");
             DataOutputStream output = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(wav)))) {
            if (firstFrame > raw.length() / FRAME_BYTES - frames) throw new IOException("한 코러스 전체가 녹음되지 않았습니다.");
            raw.seek(firstFrame * FRAME_BYTES);
            output.writeInt(RIFF);
            output.writeInt(Integer.reverseBytes(HEADER_BYTES - 8 + (int) byteCount));
            output.writeInt(WAVE);
            output.writeInt(FMT);
            output.writeInt(Integer.reverseBytes(16));
            output.writeShort(Short.reverseBytes((short) 1)); // PCM
            output.writeShort(Short.reverseBytes((short) 1)); // mono
            output.writeInt(Integer.reverseBytes(SAMPLE_RATE));
            output.writeInt(Integer.reverseBytes(SAMPLE_RATE * FRAME_BYTES));
            output.writeShort(Short.reverseBytes((short) FRAME_BYTES));
            output.writeShort(Short.reverseBytes((short) 16));
            output.writeInt(DATA);
            output.writeInt(Integer.reverseBytes((int) byteCount));
            byte[] buffer = new byte[8192];
            while (byteCount > 0) {
                int length = (int) Math.min(buffer.length, byteCount);
                raw.readFully(buffer, 0, length);
                output.write(buffer, 0, length);
                byteCount -= length;
            }
        }
    }

    @Override public int render(short[] buffer, int offset, int count) throws IOException {
        if (input == null) open();
        int frames = Math.min(count, remainingFrames);
        int length = frames * FRAME_BYTES;
        if (bytes.length < length) bytes = new byte[length];
        input.readFully(bytes, 0, length);
        for (int i = 0; i < frames; i++) {
            int index = i * FRAME_BYTES;
            buffer[offset + i] = (short) ((bytes[index] & 0xff) | (bytes[index + 1] << 8));
        }
        remainingFrames -= frames;
        return frames;
    }

    private void open() throws IOException {
        // Retain ownership of the stream so AudioPlayer can close it after any read error.
        input = new DataInputStream(new BufferedInputStream(new FileInputStream(file)));
        if (input.readInt() != RIFF) throw invalidWave();
        int riffLength = Integer.reverseBytes(input.readInt());
        if (input.readInt() != WAVE || input.readInt() != FMT || Integer.reverseBytes(input.readInt()) != 16
                || Short.reverseBytes(input.readShort()) != 1 || Short.reverseBytes(input.readShort()) != 1
                || Integer.reverseBytes(input.readInt()) != SAMPLE_RATE
                || Integer.reverseBytes(input.readInt()) != SAMPLE_RATE * FRAME_BYTES
                || Short.reverseBytes(input.readShort()) != FRAME_BYTES || Short.reverseBytes(input.readShort()) != 16
                || input.readInt() != DATA) throw invalidWave();
        int size = Integer.reverseBytes(input.readInt());
        if (size <= 0 || size % FRAME_BYTES != 0 || riffLength != file.length() - 8
                || size != file.length() - HEADER_BYTES) throw invalidWave();
        remainingFrames = size / FRAME_BYTES;
    }

    private static IOException invalidWave() { return new IOException("저장한 녹음 파일을 읽지 못했습니다."); }

    @Override public void close() throws IOException {
        if (input != null) input.close();
    }
}
