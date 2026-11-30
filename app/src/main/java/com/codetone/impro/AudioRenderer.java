package com.codetone.impro;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Offline-capable, sample-clocked piano/bass synthesis. No network or soundfont. */
public final class AudioRenderer {
    public static final int SAMPLE_RATE = 44100;
    private static final int TABLE_SIZE = 4096;
    private static final int PIANO = 0, BASS = 1, CLICK = 2, MELODY = 3, RIDE = 4;
    private static final double[] SINE = new double[TABLE_SIZE];
    static {
        for (int i = 0; i < TABLE_SIZE; i++) SINE[i] = Math.sin(2 * Math.PI * i / TABLE_SIZE);
    }

    public final double framesPerBeat;
    public final long totalFrames;
    public final long countInFrames;
    public final int beatsPerBar;
    public volatile boolean looping;
    public volatile boolean metronome;
    private long frame;
    private int nextHit;
    private final Feel feel;
    private final int firstBeat, endBeat;
    private final List<Hit> hits = new ArrayList<>();
    private final List<Hit> countInHits = new ArrayList<>();
    private final List<Voice> voices = new ArrayList<>();

    public AudioRenderer(MusicTheory.Progression progression, int bpm, int beatsPerBar, boolean looping, boolean metronome) {
        this(progression, bpm, beatsPerBar, looping, metronome, 0, progression.bars.size(), false,
                java.util.Collections.emptyList());
    }

    AudioRenderer(MusicTheory.Progression progression, int bpm, int beatsPerBar, boolean looping,
            boolean metronome, int firstBar, int endBar, boolean countIn, List<MelodyNote> melody) {
        this(progression, bpm, beatsPerBar, looping, metronome, firstBar, endBar, countIn, melody, Rhythm.BASIC);
    }

    AudioRenderer(MusicTheory.Progression progression, int bpm, int beatsPerBar, boolean looping,
            boolean metronome, int firstBar, int endBar, boolean countIn, List<MelodyNote> melody, Rhythm rhythm) {
        if (bpm < 40 || bpm > 240) throw new IllegalArgumentException("템포는 40–240 BPM입니다.");
        if (beatsPerBar != 3 && beatsPerBar != 4) throw new IllegalArgumentException("박자는 3/4 또는 4/4입니다.");
        if (firstBar < 0 || firstBar >= endBar || endBar > progression.bars.size())
            throw new IllegalArgumentException("재생할 마디 범위를 확인해 주세요.");
        this.beatsPerBar = beatsPerBar;
        this.looping = looping;
        this.metronome = metronome;
        feel = rhythm.feel;
        firstBeat = firstBar * beatsPerBar;
        endBeat = endBar * beatsPerBar;
        framesPerBeat = SAMPLE_RATE * 60.0 / bpm;
        totalFrames = beatFrame((endBar - firstBar) * beatsPerBar);
        countInFrames = countIn ? beatFrame(beatsPerBar) : 0;
        if (countIn) {
            for (int beat = 0; beat < beatsPerBar; beat++) {
                countInHits.add(clickAt(beatFrame(beat), beat == 0));
            }
        }
        int[] previous = null;
        for (int barIndex = firstBar; barIndex < endBar; barIndex++) {
            MusicTheory.Bar bar = progression.bars.get(barIndex);
            double startBeat = (barIndex - firstBar) * beatsPerBar;
            double chordBeats = (double) beatsPerBar / bar.chords.size();
            for (int chordIndex = 0; chordIndex < bar.chords.size(); chordIndex++) {
                MusicTheory.Chord chord = bar.chords.get(chordIndex);
                if (chord.rest) continue;
                int[] voicing = chord.voiceNear(previous);
                previous = voicing;
                long start = Math.round((startBeat + chordIndex * chordBeats) * framesPerBeat);
                long end = Math.round((startBeat + (chordIndex + 1) * chordBeats) * framesPerBeat);
                hits.add(new Hit(start, end - start, voicing, PIANO));
                hits.add(new Hit(start, Math.min(end - start, Math.round(framesPerBeat * .80)), new int[]{36 + chord.bass}, BASS));
            }
            for (int beat = 0; beat < beatsPerBar; beat++) {
                long start = beatFrame(startBeat + beat);
                boolean backbeat = beat % 2 == 1;
                if (rhythm.click.playsAt(beat)) hits.add(clickAt(start, beat == 0));
                if (rhythm.ride) {
                    addRide(start);
                    if (backbeat) addRide(melodyFrame(startBeat + beat + .5));
                }
                if (beat == 2) {
                    MusicTheory.Chord chord = bar.atBeat(beat, beatsPerBar);
                    double chordPosition = beat / chordBeats;
                    if (!chord.rest && Math.abs(chordPosition - Math.rint(chordPosition)) > .001) {
                        // Reinforce beat three only if a chord-change bass is not already there.
                        long chordEnd = Math.round((startBeat + (Math.floor(chordPosition) + 1) * chordBeats) * framesPerBeat);
                        hits.add(new Hit(start, Math.min(chordEnd - start, Math.round(framesPerBeat * .8)), new int[]{36 + chord.bass}, BASS));
                    }
                }
            }
        }
        for (MelodyNote note : melody) {
            if (!includesNote(note)) continue;
            long start = noteStart(note);
            long end = noteEnd(note);
            hits.add(new Hit(start, end - start, new int[]{note.midi}, MELODY));
        }
        hits.sort(Comparator.comparingLong(hit -> hit.start));
    }

    private long beatFrame(double beat) { return Math.round(beat * framesPerBeat); }
    private long melodyFrame(double beat) { return beatFrame(feel.time(beat)); }
    private long noteStart(MelodyNote note) { return melodyFrame(note.beat - firstBeat); }
    private long noteEnd(MelodyNote note) { return melodyFrame(Math.min(endBeat, note.beat + note.length) - firstBeat); }
    private boolean includesNote(MelodyNote note) { return note.beat >= firstBeat && note.beat < endBeat; }

    // Use the same sample boundaries as the example, including during backing-only practice.
    boolean isNoteActive(MelodyNote note, long playbackFrames) {
        return isNoteActive(note, note.beat, note.beat + note.length, playbackFrames);
    }

    boolean isNoteActive(MelodyNote note, double fromBeat, double toBeat, long playbackFrames) {
        if (playbackFrames < countInFrames || !includesNote(note)) return false;
        if (!looping && playbackFrames - countInFrames >= totalFrames) return false;
        long position = frameInMusic(playbackFrames);
        return position >= melodyFrame(fromBeat - firstBeat)
                && position < melodyFrame(Math.min(endBeat, toBeat) - firstBeat);
    }

    private void addRide(long start) {
        hits.add(new Hit(start, Math.min(totalFrames - start, SAMPLE_RATE / 7), new int[]{96}, RIDE));
    }

    private static Hit clickAt(long position, boolean accent) {
        return new Hit(position, SAMPLE_RATE / 28, new int[]{accent ? 91 : 84}, CLICK);
    }

    // Negative beats count up to the first downbeat. After that, beats are relative to the selected range.
    int beatAt(long playbackFrames) {
        boolean countingIn = playbackFrames < countInFrames;
        long position = countingIn ? playbackFrames : frameInMusic(playbackFrames);
        int beat = (int) (position / framesPerBeat);
        if (position >= beatFrame(beat + 1)) beat++;
        return countingIn ? beat - beatsPerBar : beat;
    }

    int chordIndexAt(long playbackFrames, int chordCount) {
        if (chordCount == 1 || playbackFrames < countInFrames) return 0;
        int barStartBeat = beatAt(playbackFrames) / beatsPerBar * beatsPerBar;
        long position = frameInMusic(playbackFrames);
        double chordBeats = (double) beatsPerBar / chordCount;
        for (int index = chordCount - 1; index > 0; index--) {
            if (position >= beatFrame(barStartBeat + index * chordBeats)) return index;
        }
        return 0;
    }

    private long frameInMusic(long playbackFrames) {
        long musicFrame = playbackFrames - countInFrames;
        return looping ? musicFrame % totalFrames : Math.min(musicFrame, totalFrames - 1);
    }

    long passAt(long playbackFrames) {
        if (playbackFrames < countInFrames) return 0;
        return looping ? (playbackFrames - countInFrames) / totalFrames + 1 : 1;
    }

    public int render(short[] buffer, int offset, int count) {
        if (offset < 0 || count < 0 || offset + count > buffer.length) throw new IndexOutOfBoundsException();
        int produced = 0;
        while (produced < count) {
            long musicFrame = frame - countInFrames;
            if (!looping && musicFrame >= totalFrames) break;
            boolean countingIn = musicFrame < 0;
            long localFrame = countingIn ? frame : musicFrame % totalFrames;
            List<Hit> timeline = countingIn ? countInHits : hits;
            if (localFrame == 0) nextHit = 0;
            while (nextHit < timeline.size() && timeline.get(nextHit).start <= localFrame) {
                Hit hit = timeline.get(nextHit++);
                if (hit.type != CLICK || countingIn || metronome) {
                    double volume = switch (hit.type) {
                        case PIANO -> .23 / Math.sqrt(hit.notes.length);
                        case BASS -> .24;
                        case MELODY -> .38;
                        case RIDE -> .075;
                        default -> .15;
                    };
                    for (int note : hit.notes) voices.add(new Voice(note, hit.duration, volume, hit.type));
                }
            }
            double sample = 0;
            for (int i = voices.size() - 1; i >= 0; i--) {
                Voice voice = voices.get(i);
                if (voice.age >= voice.duration) { voices.remove(i); continue; }
                sample += voice.next();
            }
            // Smooth limiting avoids clipping even with extended chords and bass.
            buffer[offset + produced++] = (short) Math.round(32767 * sample / (1 + Math.abs(sample)));
            frame++;
        }
        return produced;
    }

    public long renderedFrames() { return frame; }

    enum Feel {
        STRAIGHT, SWING;

        // Stretch each pair of written eighths around a fixed quarter-note pulse.
        double time(double beat) {
            if (this == STRAIGHT) return beat;
            double whole = Math.floor(beat);
            double part = beat - whole;
            return whole + (part < .5 ? part * 4 / 3 : (1 + part * 2) / 3);
        }
    }

    enum ClickPattern {
        EVERY_BEAT, BACKBEAT, SECOND_BEAT;

        boolean playsAt(int beatIndex) {
            return switch (this) {
                case EVERY_BEAT -> true;
                case BACKBEAT -> beatIndex % 2 == 1;
                case SECOND_BEAT -> beatIndex == 1;
            };
        }
    }

    static final class Rhythm {
        static final Rhythm BASIC = new Rhythm(Feel.STRAIGHT, ClickPattern.EVERY_BEAT, false);
        final Feel feel;
        final ClickPattern click;
        final boolean ride;

        Rhythm(Feel feel, ClickPattern click, boolean ride) {
            this.feel = feel;
            this.click = click;
            this.ride = ride;
        }
    }

    static final class MelodyNote {
        final double beat, length;
        final int midi;

        MelodyNote(double beat, double length, int midi) {
            if (!Double.isFinite(beat) || beat < 0 || !Double.isFinite(length) || length <= 0 || midi < 0 || midi > 127)
                throw new IllegalArgumentException("예시 음의 위치, 길이 또는 음높이가 잘못되었습니다.");
            this.beat = beat;
            this.length = length;
            this.midi = midi;
        }
    }

    private static final class Hit {
        final long start, duration;
        final int[] notes;
        final int type;
        Hit(long start, long duration, int[] notes, int type) {
            this.start = start; this.duration = duration; this.notes = notes; this.type = type;
        }
    }

    private static final class Voice {
        final long duration;
        final double step, volume, decay;
        final int type;
        long age;
        double phase, level = 1;
        int noise = 0x41c64e6d;
        double previousNoise;
        Voice(int midi, long duration, double volume, int type) {
            this.duration = Math.max(1, duration);
            this.volume = volume;
            this.type = type;
            step = 440 * Math.pow(2, (midi - 69) / 12.0) * TABLE_SIZE / SAMPLE_RATE;
            double damping = switch (type) {
                case CLICK -> 80;
                case RIDE -> 28;
                case BASS -> 3.2;
                case MELODY -> .9;
                default -> 1.25;
            };
            decay = Math.exp(-damping / SAMPLE_RATE);
        }
        double next() {
            int index = (int) phase;
            double wave = SINE[index];
            if (type == RIDE) {
                // A short high-passed noise burst with a quiet metallic partial.
                noise ^= noise << 13;
                noise ^= noise >>> 17;
                noise ^= noise << 5;
                double white = noise / 2147483648.0;
                wave = .48 * (white - previousNoise) + .15 * wave;
                previousNoise = white;
            } else if (type == MELODY) wave += .18 * SINE[(index * 3) & (TABLE_SIZE - 1)];
            else if (type != CLICK) wave += (type == BASS ? .22 : .35) * SINE[(index * 2) & (TABLE_SIZE - 1)]
                    + .12 * SINE[(index * 3) & (TABLE_SIZE - 1)] + .035 * SINE[(index * 4) & (TABLE_SIZE - 1)];
            double attack = Math.min(1, age / (SAMPLE_RATE * (type == CLICK || type == RIDE ? .001 : .008)));
            double release = Math.min(1, (duration - age) / (SAMPLE_RATE * .025));
            double result = wave * volume * level * attack * release;
            phase += step;
            if (phase >= TABLE_SIZE) phase -= TABLE_SIZE;
            level *= decay;
            age++;
            return result;
        }
    }
}
