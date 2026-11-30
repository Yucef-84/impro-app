package com.codetone.impro;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** A continuous backing stream whose tempo changes only between complete passes. */
final class LoopingPractice {
    static final int TEMPO_STEP = 4;

    static final class Segment {
        final int bpm;
        final long startFrame, firstPass;
        final AudioRenderer renderer;

        Segment(int bpm, long startFrame, long firstPass, AudioRenderer renderer) {
            this.bpm = bpm;
            this.startFrame = startFrame;
            this.firstPass = firstPass;
            this.renderer = renderer;
        }
    }

    private final IntFunction<AudioRenderer> renderPasses;
    private final List<Segment> segments = new ArrayList<>();
    private Segment current, pending;

    LoopingPractice(int bpm, AudioRenderer initial, IntFunction<AudioRenderer> renderPasses) {
        this.renderPasses = renderPasses;
        current = new Segment(bpm, 0, 1, initial);
        segments.add(current);
    }

    synchronized Segment queueIncrease(int maximumBpm) {
        int faster = current.bpm + TEMPO_STEP;
        if (pending != null || faster > maximumBpm) return null;
        long passesBeforeChange = passesUntilBoundary();
        long boundary = current.startFrame + current.renderer.countInFrames
                + passesBeforeChange * current.renderer.totalFrames;
        pending = new Segment(faster, boundary, current.firstPass + passesBeforeChange, renderPasses.apply(faster));
        return pending;
    }

    synchronized Segment segmentAt(long heardFrame) {
        for (int i = segments.size() - 1; i > 0; i--) {
            Segment segment = segments.get(i);
            if (heardFrame >= segment.startFrame) return segment;
        }
        return segments.get(0);
    }

    synchronized int render(short[] target, int offset, int count) {
        if (pending != null) {
            long untilChange = pending.startFrame - current.startFrame - current.renderer.renderedFrames();
            if (untilChange == 0) {
                current = pending;
                segments.add(current);
                pending = null;
            } else {
                count = (int) Math.min(count, untilChange);
            }
        } else {
            // Do not pre-render across a repeat boundary in the same output block.
            long untilBoundary = current.renderer.countInFrames
                    + passesUntilBoundary() * current.renderer.totalFrames - current.renderer.renderedFrames();
            if (untilBoundary > 0) count = (int) Math.min(count, untilBoundary);
        }
        return current.renderer.render(target, offset, count);
    }

    private long passesUntilBoundary() {
        long writePosition = current.renderer.renderedFrames() - current.renderer.countInFrames;
        return Math.max(0, writePosition - 1) / current.renderer.totalFrames + 1;
    }
}
