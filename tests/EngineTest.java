package com.codetone.impro;

import java.util.Arrays;

/** Real engine tests without Android, JUnit, a device, or network dependencies. */
public final class EngineTest {
    private static int checks;
    public static void main(String[] args) {
        chordParsing();
        progressionParsing();
        touchEditing();
        audioTimingAndSignal();
        lessonPlayback();
        swingTimingAndBackbeat();
        sparseBluesClicks();
        approachCueTiming();
        acrossBarLineCueTiming();
        comparedHarmonyResolutions();
        iiVITransposition();
        phraseCreationInNewKeys();
        bluesChorusInNewKeys();
        tempoStepsAtRepeatBoundaries();
        System.out.println("PASS: " + checks + " engine checks");
    }

    private static void chordParsing() {
        equal(new int[]{60, 64, 67}, MusicTheory.parseChord("C").midiNotes(), "C major");
        equal(new int[]{62, 65, 69, 72}, MusicTheory.parseChord("Dm7").midiNotes(), "D minor seventh");
        equal(new int[]{60, 64, 67, 71}, MusicTheory.parseChord("CM7").midiNotes(), "capital M is major");
        equal(MusicTheory.parseChord("Cmaj7").midiNotes(), MusicTheory.parseChord("CΔ7").midiNotes(), "delta alias");
        equal(new int[]{66, 69, 72, 76}, MusicTheory.parseChord("F#m7b5").midiNotes(), "half diminished");
        equal(new int[]{60, 63, 66, 69}, MusicTheory.parseChord("Cdim7").midiNotes(), "diminished seventh");
        check(MusicTheory.parseChord("C/E").bass == 4, "slash bass");
        check(MusicTheory.parseChord("Bb7/Db").bass == 1, "flat slash bass");
        check(MusicTheory.parseChord("B#").root == 0 && MusicTheory.parseChord("Cb").root == 11, "enharmonic roots");
        check(MusicTheory.parseChord("F♯m7").root == 6, "unicode sharp");
        equal(MusicTheory.parseChord("C69").midiNotes(), MusicTheory.parseChord("C6/9").midiNotes(), "six nine");
        check(MusicTheory.parseChord("C6/9/E").bass == 4, "six nine plus slash bass");
        check(MusicTheory.parseChord("N.C.").rest, "rest");
        check(MusicTheory.parseChord("Dm7").toneNames().equals("D · F · A · C"), "minor seventh tone names");
        check(MusicTheory.parseChord("Bbm7/E").toneNames().equals("B♭ · D♭ · F · A♭"), "flat chord spelling");
        check(MusicTheory.parseChord("Cdim7").toneNames().equals("C · E♭ · G♭ · B♭♭"), "diminished seventh spelling");
        check(MusicTheory.parseChord("F#maj7").toneNames().equals("F♯ · A♯ · C♯ · E♯"), "sharp chord spelling");
        for (String chord : new String[]{"C", "Am7", "Dm9", "G13", "Cmaj7", "F#dim7", "Bb7#5#9"}) {
            int[] voicing = MusicTheory.parseChord(chord).voiceNear(new int[]{60, 64, 67, 71});
            for (int note : voicing) check(note >= 48 && note <= 88, "voicing register: " + chord);
            for (int i = 1; i < voicing.length; i++) check(voicing[i] >= voicing[i - 1], "sorted voicing: " + chord);
        }
        rejects(() -> MusicTheory.parseChord("H7"), "unknown root");
        rejects(() -> MusicTheory.parseChord("Cbanana"), "unknown quality");
        rejects(() -> MusicTheory.parseChord("C/E/F"), "extra slash");
        rejects(() -> MusicTheory.parseChord("C/"), "empty bass");
    }

    private static void progressionParsing() {
        MusicTheory.Progression p = MusicTheory.parse("Cmaj7 | Am7 | Dm7 | G7");
        check(p.bars.size() == 4, "four bars");
        check(MusicTheory.parse("C Am Dm G").bars.size() == 4, "space-only shorthand");
        check(MusicTheory.parse("C, Am, Dm, G").bars.size() == 4, "comma shorthand");
        check(MusicTheory.parse("C\nAm\nDm\nG").bars.size() == 4, "newline bars");
        check(MusicTheory.parse("| C | Am |\n| Dm | G |").bars.size() == 4, "wrapped leadsheet lines");
        check(MusicTheory.parse("C |\nAm | G").bars.size() == 3, "bar plus newline");
        MusicTheory.Bar two = MusicTheory.parse("Dm7 G7 | Cmaj7").bars.get(0);
        check(two.chords.size() == 2, "two chords in a bar");
        check(two.atBeat(1.999, 4).symbol.equals("Dm7"), "first half bar");
        check(two.atBeat(2, 4).symbol.equals("G7"), "second half bar");
        check(two.atBeat(1.5, 3).symbol.equals("G7"), "equal split in 3/4");
        p = MusicTheory.parse("Cmaj7 / | / | NC | C/E");
        check(p.bars.get(1).chords.get(0).symbol.equals("Cmaj7"), "repeat across bars");
        check(p.bars.get(2).chords.get(0).rest, "rest bar");
        rejects(() -> MusicTheory.parse(""), "empty progression");
        rejects(() -> MusicTheory.parse("/ | C"), "initial repeat");
        rejects(() -> MusicTheory.parse("C || G"), "empty inner bar");
        rejects(() -> MusicTheory.parse("C D E F G | C"), "too many chords per bar");
        rejects(() -> MusicTheory.parse(String.join(" | ", java.util.Collections.nCopies(65, "C"))), "bar limit");
        check(MusicTheory.parse(String.join(" | ", java.util.Collections.nCopies(64, "C"))).bars.size() == 64, "maximum bars");
    }

    private static void touchEditing() {
        ProgressionEditor editor = new ProgressionEditor("Cmaj7 | Am7 | Dm7 | G7");
        editor.moveBar(0, 2);
        check(editor.serialize().equals("Am7 | Dm7 | Cmaj7 | G7"), "drag forward inserts without swapping");
        editor.moveBar(3, 0);
        check(editor.serialize().equals("G7 | Am7 | Dm7 | Cmaj7"), "drag backward preserves intervening order");
        check(editor.undo(), "undo backward drag");
        check(editor.serialize().equals("Am7 | Dm7 | Cmaj7 | G7"), "undo restores bar order");
        check(editor.undo() && !editor.canUndo(), "undo first drag");
        long revision = editor.revision();
        editor.moveBar(1, 1);
        check(editor.revision() == revision && !editor.canUndo(), "dropping on same bar has no history");
        editor.setBar(0, java.util.List.of("Bbmaj7", "G7/Db"));
        check(editor.bar(0).equals(java.util.List.of("Bbmaj7", "G7/Db")), "picker edits multiple chords and slash bass");
        check(editor.progression().bars.get(0).chords.size() == 2, "edited chords reach playback snapshot");
        editor.duplicateBar(0);
        editor.setBar(1, java.util.List.of("NC"));
        check(editor.bar(0).size() == 2 && editor.bar(1).equals(java.util.List.of("NC")), "duplicated bar is independent");
        editor.removeBar(1);
        check(editor.size() == 4, "remove bar");
        editor.insertBar(4, java.util.List.of("F#m7b5"));
        check(editor.size() == 5 && editor.bar(4).get(0).equals("F#m7b5"), "append chosen chord");
        String before = editor.serialize();
        long beforeRevision = editor.revision();
        rejects(() -> editor.setBar(0, java.util.List.of("H7")), "invalid choice is rejected");
        rejects(() -> editor.setBar(0, java.util.List.of()), "empty chord list is rejected");
        rejects(() -> editor.setBar(0, java.util.List.of("C", "D", "E", "F", "G")), "five chord choices are rejected");
        check(editor.serialize().equals(before) && editor.revision() == beforeRevision, "failed edit is atomic");
        ProgressionEditor restored = new ProgressionEditor(editor.serialize());
        check(restored.serialize().equals(editor.serialize()), "touch edits survive persistence");
        ProgressionEditor last = new ProgressionEditor("C");
        rejects(() -> last.removeBar(0), "last bar cannot be deleted");
        check(last.size() == 1, "last bar remains");
        ProgressionEditor maximum = new ProgressionEditor(String.join(" | ", java.util.Collections.nCopies(64, "C")));
        rejects(() -> maximum.insertBar(64, java.util.List.of("G")), "touch editor bar limit");
        rejects(() -> maximum.duplicateBar(0), "duplicate obeys bar limit");
        check(maximum.size() == 64 && !maximum.canUndo(), "failed size limit leaves no history");
        editor.replace("Dm7 G7 | Cmaj7");
        check(editor.size() == 2 && editor.undo(), "preset replacement can be undone");
        check(editor.serialize().equals(before), "undo preset restores whole progression");

        ProgressionEditor single = new ProgressionEditor("Dm7");
        single.setBar(0, java.util.List.of("Dm7", "G7"));
        checkSingleBar(single);
        checkSingleBar(new ProgressionEditor(single.serialize()));
        check(single.undo() && single.size() == 1 && single.bar(0).size() == 1, "undo single-bar edit");

        ProgressionEditor deleteToOne = new ProgressionEditor("Dm7 G7 | Cmaj7");
        deleteToOne.removeBar(1);
        checkSingleBar(deleteToOne);
        checkSingleBar(new ProgressionEditor(deleteToOne.serialize()));
        check(deleteToOne.undo() && deleteToOne.size() == 2, "undo deletion that left one bar");
    }

    private static void checkSingleBar(ProgressionEditor editor) {
        check(editor.size() == 1 && editor.bar(0).equals(java.util.List.of("Dm7", "G7")), "one bar keeps two chords");
        MusicTheory.Bar bar = editor.progression().bars.get(0);
        check(bar.atBeat(1.999, 4).symbol.equals("Dm7") && bar.atBeat(2, 4).symbol.equals("G7"), "two beats per chord");
        AudioRenderer renderer = new AudioRenderer(editor.progression(), 120, 4, false, false);
        check(renderer.totalFrames == 2L * AudioRenderer.SAMPLE_RATE, "edited song plays for one bar");
    }

    private static void audioTimingAndSignal() {
        MusicTheory.Progression p = MusicTheory.parse("Dm7 G7 | Cmaj7");
        for (int bpm : new int[]{40, 97, 137, 240}) for (int meter : new int[]{3, 4}) {
            AudioRenderer renderer = new AudioRenderer(p, bpm, meter, false, false);
            long expected = Math.round(2 * meter * 44100 * 60.0 / bpm);
            check(renderer.totalFrames == expected, "sample duration " + bpm + " BPM " + meter + "/4");
            short[] block = new short[1024];
            long actual = 0;
            int n, peak = 0;
            double energy = 0;
            while ((n = renderer.render(block, 0, block.length)) != 0) {
                actual += n;
                for (int i = 0; i < n; i++) { peak = Math.max(peak, Math.abs((int) block[i])); energy += (double) block[i] * block[i]; }
            }
            check(actual == expected, "exact final block duration");
            check(peak > 2000 && peak < 32767, "audible, unclipped output");
            check(Math.sqrt(energy / actual) > 300, "nontrivial audio RMS");
        }
        short[] reference = render(new AudioRenderer(p, 240, 4, false, true), 1024);
        short[] otherBlocks = render(new AudioRenderer(p, 240, 4, false, true), 317);
        equal(reference, otherBlocks, "chunk boundaries never change timing or sound");
        AudioRenderer loop = new AudioRenderer(p, 240, 4, true, true);
        short[] doubleCycle = new short[(int) loop.totalFrames * 2];
        check(loop.render(doubleCycle, 0, doubleCycle.length) == doubleCycle.length, "loop continues");
        equal(reference, Arrays.copyOfRange(doubleCycle, reference.length, doubleCycle.length), "repeat has exact samples and no gap");
        MusicTheory.Progression rest = MusicTheory.parse("NC");
        short[] silent = render(new AudioRenderer(rest, 240, 3, false, false), 512);
        for (short sample : silent) if (sample != 0) throw new AssertionError("NC emitted sound");
        check(true, "rest without metronome is silent");
        short[] click = render(new AudioRenderer(rest, 240, 3, false, true), 512);
        check(!Arrays.equals(silent, click), "metronome on a rest bar");
        short[] withRest = render(new AudioRenderer(MusicTheory.parse("C | NC"), 240, 4, false, false), 511);
        for (int i = withRest.length / 2; i < withRest.length; i++) if (withRest[i] != 0) throw new AssertionError("Chord leaked into NC");
        check(true, "rest cuts off previous chord");
        rejects(() -> new AudioRenderer(p, 0, 4, false, false), "invalid tempo");
        rejects(() -> new AudioRenderer(p, 96, 5, false, false), "invalid meter");
    }

    private static void lessonPlayback() {
        MusicTheory.Progression sheet = MusicTheory.parse("C | NC | G7");
        var notes = java.util.List.of(
                new AudioRenderer.MelodyNote(0, 2, 72),
                new AudioRenderer.MelodyNote(5, .5, 77),
                new AudioRenderer.MelodyNote(8, 2, 76));
        int bpm = 240;
        int beatFrames = AudioRenderer.SAMPLE_RATE / 4;
        AudioRenderer example = new AudioRenderer(sheet, bpm, 4, false, false, 1, 2, true, notes);
        short[] take = render(example, 317);
        int countIn = (int) example.countInFrames;
        check(countIn == beatFrames * 4 && take.length == countIn * 2, "count-in adds exactly one bar");
        for (int beat = 0; beat < 4; beat++) {
            check(example.beatAt(beat * beatFrames) == beat - 4, "count-in beat position");
            check(!isSilent(take, beat * beatFrames, beat * beatFrames + 1500), "each count-in beat clicks");
            check(isSilent(take, beat * beatFrames + 1600, (beat + 1) * beatFrames), "count-in contains only short clicks");
        }
        check(example.passAt(countIn - 1) == 0 && example.beatAt(countIn) == 0, "music begins after the count-in");
        check(isSilent(take, countIn, countIn + beatFrames), "notes from before the selected range are excluded");
        check(!isSilent(take, countIn + beatFrames, countIn + beatFrames + 2000), "example note is audible at selected offset");
        check(isSilent(take, countIn + beatFrames * 2, take.length), "notes from after the selected range are excluded");
        check(example.render(new short[1], 0, 1) == 0, "example plays the selected range once");
        check(example.beatAt(take.length) == 3 && example.passAt(take.length) == 1, "example display does not wrap at its end");

        AudioRenderer practice = new AudioRenderer(sheet, bpm, 4, true, false, 2, 3, true, java.util.List.of());
        short[] looped = new short[countIn * 3];
        check(practice.render(looped, 0, looped.length) == looped.length, "range continues beyond its first pass");
        short[] lastBar = render(new AudioRenderer(MusicTheory.parse("G7"), bpm, 4, false, false), 1024);
        equal(lastBar, Arrays.copyOfRange(looped, countIn, countIn * 2), "practice starts on the selected bar after the count-in");
        equal(lastBar, Arrays.copyOfRange(looped, countIn * 2, countIn * 3), "loop repeats only the selected bar and does not count in again");
        check(practice.beatAt(countIn * 2) == 0 && practice.passAt(countIn * 2) == 2, "display wraps on exact loop boundary");
        AudioRenderer oddTempo = new AudioRenderer(sheet, 66, 4, true, true, 1, 3, true, notes);
        long thirdClick = Math.round(2 * oddTempo.framesPerBeat);
        check(oddTempo.beatAt(thirdClick - 1) == -3 && oddTempo.beatAt(thirdClick) == -2, "count-in display aligns at fractional sample boundaries");
        rejects(() -> new AudioRenderer(sheet, bpm, 4, false, false, 2, 2, true, notes), "empty lesson range");

        AudioRenderer split = new AudioRenderer(
                MusicTheory.parse("C | Dm7 G7 Cmaj7 | NC"), 67, 4, true, false, 1, 2, true, java.util.List.of());
        long firstChange = split.countInFrames + Math.round((4.0 / 3) * split.framesPerBeat);
        long secondChange = split.countInFrames + Math.round((2 * (4.0 / 3)) * split.framesPerBeat);
        check(split.chordIndexAt(split.countInFrames - 1, 3) == 0, "count-in previews first selected chord");
        check(split.chordIndexAt(firstChange - 1, 3) == 0 && split.chordIndexAt(firstChange, 3) == 1,
                "first chord change uses the scheduled frame even between beats");
        check(split.chordIndexAt(secondChange - 1, 3) == 1 && split.chordIndexAt(secondChange, 3) == 2,
                "second chord change uses the scheduled frame");
        check(split.chordIndexAt(split.countInFrames + split.totalFrames, 3) == 0, "chord cue resets at the range loop boundary");

        check(LessonCatalog.ALL.size() == 21, "twenty-one lessons are available");
        for (LessonCatalog.Lesson lesson : LessonCatalog.ALL) {
            check(LessonCatalog.find(lesson.id) == lesson, "lesson ID lookup");
            check(lesson.exercises.size() == 2, "each lesson has follow and vary exercises");
            for (int variant = 0; variant < lesson.exercises.size(); variant++) {
                LessonCatalog.Exercise exercise = lesson.exercises.get(variant);
                MusicTheory.Progression chart = lesson.progressionFor(variant);
                int bars = chart.bars.size();
                short[] backing = render(new AudioRenderer(chart, bpm, 4, false, true, 0, bars, true,
                        java.util.List.of(), exercise.rhythm), 1024);
                if (exercise.cues.isEmpty()) {
                    check(exercise.targets.size() == bars, "target hint provided for every lesson bar");
                    for (int bar = 0; bar < bars; bar++)
                        check(exercise.targets.get(bar).size() == chart.bars.get(bar).chords.size(), "hint provided for each chord change");
                } else {
                    for (LessonCatalog.NoteCue cue : exercise.cues)
                        check(cue.bar() < bars && exercise.melody.contains(cue.note), "timed hint comes from the example melody");
                }
                check(!exercise.melody.isEmpty(), "lesson has an example");
                for (AudioRenderer.MelodyNote note : exercise.melody)
                    check(note.beat + note.length <= bars * 4, "example note fits within the lesson");
                short[] demonstration = render(new AudioRenderer(chart, bpm, 4, false, true, 0, bars, true,
                        exercise.melody, exercise.rhythm), 513);
                check(!Arrays.equals(backing, demonstration), "example differs from its backing");
                equal(Arrays.copyOf(backing, countIn), Arrays.copyOf(demonstration, countIn), "examples enter after the same count-in");
            }
        }
        LessonCatalog.Lesson ear = LessonCatalog.find("phrase-by-ear");
        var original = ear.exercises.get(0).melody;
        var transposed = ear.exercises.get(1).melody;
        check(transposed.size() == original.size(), "transposed phrase has the same number of notes");
        for (int i = 0; i < original.size(); i++) {
            var source = original.get(i);
            var shifted = transposed.get(i);
            check(shifted.midi == source.midi + 5 && shifted.beat == source.beat && shifted.length == source.length,
                    "C-to-F transposition retains the phrase's rhythm");
        }
    }

    private static void swingTimingAndBackbeat() {
        var rest = MusicTheory.parse("NC");
        int bpm = 73;
        double framesPerBeat = AudioRenderer.SAMPLE_RATE * 60.0 / bpm;
        int straightOffbeat = (int) Math.round(.5 * framesPerBeat);
        int swingOffbeat = (int) Math.round(2 * framesPerBeat / 3);
        int thirdBeat = (int) Math.round(2 * framesPerBeat);
        var swing = new AudioRenderer.Rhythm(AudioRenderer.Feel.SWING, AudioRenderer.ClickPattern.EVERY_BEAT, false);
        var melody = java.util.List.of(
                new AudioRenderer.MelodyNote(.5, .5, 76),
                new AudioRenderer.MelodyNote(2, .5, 72));
        short[] straight = render(new AudioRenderer(rest, bpm, 4, false, false, 0, 1, false, melody), 513);
        short[] swung = render(new AudioRenderer(rest, bpm, 4, false, false, 0, 1, false, melody, swing), 1024);
        check(straight.length == swung.length, "straight and swing have the same bar duration");
        check(!isSilent(straight, straightOffbeat, straightOffbeat + 1024), "straight eighth enters at half a beat");
        check(isSilent(swung, 0, swingOffbeat), "swung offbeat waits until two thirds of a beat");
        check(!isSilent(swung, swingOffbeat, swingOffbeat + 1024), "swung eighth enters at the new position");
        int beatTwo = (int) Math.round(framesPerBeat);
        check(isSilent(swung, beatTwo, thirdBeat), "swung offbeat note still releases by the next pulse");
        equal(Arrays.copyOfRange(straight, thirdBeat, thirdBeat + 1024),
                Arrays.copyOfRange(swung, thirdBeat, thirdBeat + 1024), "quarter-note onsets stay fixed");

        var chart = MusicTheory.parse("Dm7 G7 Cmaj7 | NC");
        var straightHarmony = new AudioRenderer(chart, bpm, 4, false, false, 0, 2, true, java.util.List.of());
        var swungHarmony = new AudioRenderer(chart, bpm, 4, false, false, 0, 2, true, java.util.List.of(), swing);
        equal(render(straightHarmony, 1024), render(swungHarmony, 513),
                "swing leaves count-in, harmony, and bass PCM at the original frames");
        long chordChange = swungHarmony.countInFrames + Math.round((4.0 / 3) * framesPerBeat);
        check(swungHarmony.chordIndexAt(chordChange - 1, 3) == 0 && swungHarmony.chordIndexAt(chordChange, 3) == 1,
                "swing does not shift a fractional chord boundary");

        var backbeat = new AudioRenderer.Rhythm(AudioRenderer.Feel.SWING, AudioRenderer.ClickPattern.BACKBEAT, false);
        var click = new AudioRenderer(rest, bpm, 4, true, true, 0, 1, true, java.util.List.of(), backbeat);
        int bar = (int) click.totalFrames;
        int countIn = (int) click.countInFrames;
        short[] clicks = new short[countIn + 2 * bar];
        check(click.render(clicks, 0, clicks.length) == clicks.length, "backbeat loops the selected range");
        for (int beat = 0; beat < 4; beat++) {
            int offset = (int) Math.round(beat * framesPerBeat);
            check(!isSilent(clicks, offset, offset + 1024), "count-in still clicks on all four beats");
            check(isSilent(clicks, countIn + offset, countIn + offset + 1024) == (beat % 2 == 0),
                    "after count-in only beats two and four click");
        }
        equal(Arrays.copyOfRange(clicks, countIn, countIn + bar),
                Arrays.copyOfRange(clicks, countIn + bar, clicks.length), "backbeat repeats without another count-in");

        var straightRide = new AudioRenderer.Rhythm(AudioRenderer.Feel.STRAIGHT, AudioRenderer.ClickPattern.EVERY_BEAT, true);
        var swingRide = new AudioRenderer.Rhythm(AudioRenderer.Feel.SWING, AudioRenderer.ClickPattern.EVERY_BEAT, true);
        short[] rideStraight = render(new AudioRenderer(rest, bpm, 4, false, false, 0, 1, false,
                java.util.List.of(), straightRide), 1024);
        short[] rideSwung = render(new AudioRenderer(rest, bpm, 4, false, false, 0, 1, false,
                java.util.List.of(), swingRide), 1024);
        int rideAtStraight = (int) Math.round(1.5 * framesPerBeat);
        int rideAtSwing = (int) Math.round((1 + 2.0 / 3) * framesPerBeat);
        check(!isSilent(rideStraight, rideAtStraight, rideAtStraight + 1024), "ride sounds on the straight offbeat");
        check(isSilent(rideSwung, rideAtStraight, rideAtSwing), "ride waits for the same swung eighth as the melody");
        check(!isSilent(rideSwung, rideAtSwing, rideAtSwing + 1024), "swung ride sounds with the delayed offbeat");

        var comparison = LessonCatalog.find("swing-comparison");
        check(comparison.exercises.get(0).melody.equals(comparison.exercises.get(1).melody),
                "comparison uses exactly the same notes and written durations");
        check(comparison.exercises.get(0).rhythm.feel == AudioRenderer.Feel.STRAIGHT
                        && comparison.exercises.get(1).rhythm.feel == AudioRenderer.Feel.SWING,
                "comparison changes feel");
    }

    private static void sparseBluesClicks() {
        var lesson = LessonCatalog.find("sparse-blues-click");
        var follow = lesson.exercises.get(0);
        var vary = lesson.exercises.get(1);
        check(lesson.progression.bars.size() == 12 && lesson.progression.bars.get(0).label().equals("F7")
                && lesson.progression.bars.get(4).label().equals("Bb7") && lesson.progression.bars.get(8).label().equals("C7"),
                "sparse clicks teach the F blues form");
        check(follow.melody.equals(vary.melody) && follow.rhythm.click == AudioRenderer.ClickPattern.BACKBEAT
                && vary.rhythm.click == AudioRenderer.ClickPattern.SECOND_BEAT, "both examples compare only click density");
        for (int rest : new int[]{3, 7}) {
            check(vary.melody.stream().noneMatch(note -> note.beat < (rest + 1) * 4 && note.beat + note.length > rest * 4),
                    "the example leaves the fourth and eighth bars silent");
            check(vary.melody.stream().anyMatch(note -> note.beat == (rest + 1) * 4),
                    "the example returns on the next downbeat");
        }

        var rhythm = new AudioRenderer.Rhythm(vary.rhythm.feel, vary.rhythm.click, false);
        var click = new AudioRenderer(MusicTheory.parse("NC | NC | NC"), 73, 4, true, true, 1, 3, true,
                java.util.List.of(), rhythm);
        int countIn = (int) click.countInFrames;
        int pass = (int) click.totalFrames;
        short[] pcm = new short[countIn + 2 * pass];
        check(click.render(pcm, 0, pcm.length) == pcm.length, "sparse click loops the chosen bars");
        for (int beat = 0; beat < 4; beat++) {
            int frame = (int) Math.round(beat * click.framesPerBeat);
            check(!isSilent(pcm, frame, frame + 1024), "each count-in beat still clicks");
        }
        for (int beat = 0; beat < 8; beat++) {
            int frame = countIn + (int) Math.round(beat * click.framesPerBeat);
            int end = countIn + (int) Math.round((beat + 1) * click.framesPerBeat);
            check(isSilent(pcm, frame, end) == (beat % 4 != 1), "only beat two clicks in each bar");
        }
        equal(Arrays.copyOfRange(pcm, countIn, countIn + pass), Arrays.copyOfRange(pcm, countIn + pass, pcm.length),
                "the next repeat has the same sparse clicks and no count-in");
    }

    private static void acrossBarLineCueTiming() {
        var lesson = LessonCatalog.find("across-bar-line");
        var follow = lesson.exercises.get(0);
        var vary = lesson.exercises.get(1);
        var start = vary.cues.get(0);
        var hold = vary.cues.get(1);
        var arrival = vary.cues.get(2);
        check(lesson.progression.normalized().equals("G7 | Cmaj7") && follow.melody.get(0).beat == 4
                && follow.melody.get(0).midi == 76, "the first example lands on the Cmaj7 downbeat");
        check(vary.melody.size() == 2 && start.note == hold.note && start.note.beat == 3.5 && start.note.midi == 79
                && start.note.length == 1.5 && arrival.note.beat == 5 && arrival.note.midi == 76,
                "two visual phases share a single sustained G, followed by E");
        check(start.bar() == 0 && start.beatLabel().equals("4&") && hold.bar() == 1 && hold.beatLabel().equals("1박")
                && arrival.bar() == 1 && arrival.beatLabel().equals("2박"), "card labels use their phase's own bar and beat");

        var rests = MusicTheory.parse("NC | NC");
        for (AudioRenderer.Feel feel : AudioRenderer.Feel.values()) {
            var rhythm = new AudioRenderer.Rhythm(feel, vary.rhythm.click, false);
            var timeline = new AudioRenderer(rests, lesson.bpm, 4, false, false, 0, 2, true, vary.melody, rhythm);
            double offbeat = feel == AudioRenderer.Feel.SWING ? 2.0 / 3 : .5;
            int pickup = (int) (timeline.countInFrames + Math.round((3 + offbeat) * timeline.framesPerBeat));
            int downbeat = (int) (timeline.countInFrames + Math.round(4 * timeline.framesPerBeat));
            int target = (int) (timeline.countInFrames + Math.round(5 * timeline.framesPerBeat));
            short[] pcm = render(timeline, 513);
            check(isSilent(pcm, (int) timeline.countInFrames, pickup) && !isSilent(pcm, pickup, pickup + 1024),
                    "G starts at the specified offbeat in the actual melody PCM");
            check(!isSilent(pcm, downbeat - 256, downbeat) && !isSilent(pcm, downbeat, downbeat + 256),
                    "the sustained note sounds across the bar line");
            check(!start.isActive(timeline, pickup - 1) && start.isActive(timeline, pickup) && !hold.isActive(timeline, pickup),
                    "the start card enters with G");
            check(start.isActive(timeline, downbeat - 1) && !start.isActive(timeline, downbeat)
                    && hold.isActive(timeline, downbeat) && !arrival.isActive(timeline, downbeat),
                    "the hold card takes over at Cmaj7 without creating a second note");
            check(hold.isActive(timeline, target - 1) && !hold.isActive(timeline, target)
                    && arrival.isActive(timeline, target) && !isSilent(pcm, target, target + 1024),
                    "the arrival card switches on the exact beat of E");

            var secondBar = new AudioRenderer(rests, lesson.bpm, 4, true, false, 1, 2, true, vary.melody, rhythm);
            check(!start.inRange(1, 2) && !hold.inRange(1, 2) && arrival.inRange(1, 2)
                    && !hold.isActive(secondBar, secondBar.countInFrames)
                    && arrival.isActive(secondBar, secondBar.countInFrames + Math.round(secondBar.framesPerBeat)),
                    "starting mid-phrase excludes the missing G but keeps E on beat two");
        }
    }

    private static void comparedHarmonyResolutions() {
        String[] lessons = {"minor-resolution", "secondary-dominant", "tritone-substitution"};
        String[] keys = {"C단조", "C장조", "C장조"};
        String[][] charts = {
                {"Dm7b5 | G7 | Cm7", "Dm7b5 | G7b9 | Cm7"},
                {"Am7 | Dm7 | G7 | Cmaj7", "A7 | Dm7 | G7 | Cmaj7"},
                {"Dm7 | G7 | Cmaj7", "Dm7 | Db7 | Cmaj7"}
        };
        int[][][] resolutionNotes = {
                {{75}, {79}}, {{74, 72}, {74, 72}}, {{76}, {76}}
        };
        for (int i = 0; i < lessons.length; i++) {
            var lesson = LessonCatalog.find(lessons[i]);
            check(lesson.comparison.keyLabel.equals(keys[i]) && lesson.keys.isEmpty(), "both backings use one fixed key");
            for (int variant = 0; variant < 2; variant++) {
                var exercise = lesson.exercises.get(variant);
                var original = lesson.progressionFor(exercise, false);
                var alternate = lesson.progressionFor(exercise, true);
                check(original.normalized().equals(charts[i][0]) && alternate.normalized().equals(charts[i][1]),
                        "the selected A/B backing uses its chart in both exercises");
                AudioRenderer a = new AudioRenderer(original, lesson.bpm, 4, false, true, 0, original.bars.size(),
                        true, exercise.melody, exercise.rhythm);
                AudioRenderer b = new AudioRenderer(alternate, lesson.bpm, 4, false, true, 0, alternate.bars.size(),
                        true, exercise.melody, exercise.rhythm);
                check(a.framesPerBeat == b.framesPerBeat && a.totalFrames == b.totalFrames && a.countInFrames == b.countInFrames,
                        "backing comparison preserves BPM, form and count-in");
                short[] pcmA = render(a, 513);
                short[] pcmB = render(b, 1024);
                int countIn = (int) a.countInFrames;
                equal(Arrays.copyOf(pcmA, countIn), Arrays.copyOf(pcmB, countIn), "both versions use the same four count-in clicks");
                check(!Arrays.equals(pcmA, pcmB), "backing comparison changes audible PCM with the same example melody");

                var arrivals = exercise.cues.stream().filter(cue -> cue.role == LessonCatalog.CueRole.RESOLUTION)
                        .collect(java.util.stream.Collectors.toList());
                equal(resolutionNotes[i][variant], arrivals.stream().mapToInt(cue -> cue.note.midi).toArray(),
                        "resolution cards show the lesson's exact target pitches");
                for (var cue : arrivals) {
                    check(cue.beatLabel().equals("1박") && exercise.melody.contains(cue.note), "resolution is a melody note on beat one");
                    long frame = countIn + Math.round(cue.beat * a.framesPerBeat);
                    check(!cue.isActive(a, frame - 1) && cue.isActive(a, frame)
                            && !cue.isActive(b, frame - 1) && cue.isActive(b, frame), "both backings resolve at the same frame");
                    int pitchClass = cue.note.midi % 12;
                    check(Arrays.stream(original.bars.get(cue.bar()).chords.get(0).midiNotes()).anyMatch(note -> note % 12 == pitchClass)
                            && Arrays.stream(alternate.bars.get(cue.bar()).chords.get(0).midiNotes()).anyMatch(note -> note % 12 == pitchClass),
                            "the resolution lands on a chord tone in both backings");
                }
            }
        }
        var minor = LessonCatalog.find(lessons[0]);
        check(minor.exercises.get(1).melody.stream().anyMatch(note -> note.beat == 7.5 && note.midi == 80),
                "minor variation approaches G from A flat");
        var dominant = LessonCatalog.find(lessons[1]);
        check(dominant.exercises.get(1).melody.stream().anyMatch(note -> note.beat == 3.5 && note.midi == 73)
                && dominant.exercises.get(1).melody.stream().anyMatch(note -> note.beat == 11.5 && note.midi == 71),
                "applied dominant phrase uses C sharp and B on the preceding swung eighths");
        var tritone = LessonCatalog.find(lessons[2]);
        equal(new int[]{2, 1, 0}, tritone.comparison.alternate.bars.stream().mapToInt(bar -> bar.chords.get(0).bass).toArray(),
                "the substituted backing has a chromatically descending bass");
    }

    private static void approachCueTiming() {
        LessonCatalog.Lesson approach = LessonCatalog.find("half-step-approach");
        var below = approach.exercises.get(0).cues;
        var above = approach.exercises.get(1).cues;
        check(below.get(0).note.midi == 75 && above.get(0).note.midi == 77, "approach uses both sides of E");
        check(below.get(0).beatLabel().equals("4&") && below.get(1).beatLabel().equals("1박"),
                "single approach and landing labels match their beat positions");
        LessonCatalog.Lesson enclosure = LessonCatalog.find("enclosure");
        var cues = enclosure.exercises.get(0).cues;
        var upper = cues.get(0).note;
        var lower = cues.get(1).note;
        var arrival = cues.get(2).note;
        check(upper.midi == 77 && lower.midi == 75 && arrival.midi == 76, "enclosure approaches E from above and below");
        check(cues.get(0).role == LessonCatalog.CueRole.APPROACH && cues.get(1).role == LessonCatalog.CueRole.APPROACH
                && cues.get(2).role == LessonCatalog.CueRole.ARRIVAL, "arrival has a separate cue role");

        int bpm = 73;
        for (AudioRenderer.Feel feel : AudioRenderer.Feel.values()) {
            var rhythm = new AudioRenderer.Rhythm(feel, AudioRenderer.ClickPattern.EVERY_BEAT, false);
            var isolated = new AudioRenderer(MusicTheory.parse("NC | NC"), bpm, 4,
                    false, false, 0, 2, true, java.util.List.of(lower), rhythm);
            short[] pcm = render(isolated, 513);
            double eighth = feel == AudioRenderer.Feel.SWING ? 2.0 / 3 : .5;
            int start = (int) (isolated.countInFrames + Math.round((3 + eighth) * isolated.framesPerBeat));
            check(isSilent(pcm, (int) isolated.countInFrames, start) && !isSilent(pcm, start, start + 1024),
                    "approach PCM starts at the selected straight or swing subdivision");
            check(!isolated.isNoteActive(lower, start - 1) && isolated.isNoteActive(lower, start), "visual onset uses audio frame");
            long arrivalFrame = isolated.countInFrames + Math.round(4 * isolated.framesPerBeat);
            check(!isolated.isNoteActive(lower, arrivalFrame) && isolated.isNoteActive(arrival, arrivalFrame),
                    "approach highlight yields to arrival on the next downbeat");
            check(!isolated.isNoteActive(arrival, isolated.countInFrames + isolated.totalFrames),
                    "one-pass playback does not hold a highlight after completion");

            var backing = new AudioRenderer(enclosure.progression, bpm, 4, true, true,
                    0, 2, true, java.util.List.of(), rhythm);
            check(!backing.isNoteActive(lower, backing.countInFrames - 1), "count-in leaves all cues idle");
            check(backing.isNoteActive(lower, start + backing.totalFrames),
                    "backing-only playback highlights the swung cue on repeat");

            var finalBar = new AudioRenderer(enclosure.progression, bpm, 4, true, true,
                    1, 2, true, java.util.List.of(), rhythm);
            check(finalBar.isNoteActive(arrival, finalBar.countInFrames) && !finalBar.isNoteActive(lower, finalBar.countInFrames),
                    "a range starting at the second bar rebases the arrival and excludes the approach");
        }
    }

    private static void iiVITransposition() {
        var lesson = LessonCatalog.find("transpose-ii-v-i");
        check(lesson.keys.equals(java.util.List.of(LessonCatalog.PracticeKey.C, LessonCatalog.PracticeKey.F,
                LessonCatalog.PracticeKey.B_FLAT)), "keys follow the learning order C, F, Bb");
        String[] progressions = {"Dm7 | G7 | Cmaj7", "Gm7 | C7 | Fmaj7", "Cm7 | F7 | Bbmaj7"};
        String[][] pitches = {{"D♯", "E"}, {"G♯", "A"}, {"C♯", "D"}};
        int[] offsets = {0, 5, -2};
        short[] previousBacking = null;
        for (int i = 0; i < lesson.keys.size(); i++) {
            var key = lesson.keys.get(i);
            for (int variant = 0; variant < lesson.exercises.size(); variant++) {
                var source = lesson.exercises.get(variant);
                var exercise = lesson.exerciseFor(variant, key);
                var chart = lesson.progressionFor(exercise);
                check(chart.normalized().equals(progressions[i]), "ii-V-I chord qualities and roots follow the selected key");
                check(exercise.melody.size() == source.melody.size(), "transposition keeps the phrase length");
                for (int n = 0; n < source.melody.size(); n++) {
                    var base = source.melody.get(n);
                    var shifted = exercise.melody.get(n);
                    check(shifted.midi == base.midi + offsets[i] && shifted.beat == base.beat
                            && shifted.length == base.length, "transposition shifts every MIDI pitch and keeps its rhythm");
                }
                var approach = exercise.cues.get(0);
                var arrival = exercise.cues.get(1);
                check(approach.pitch.equals(pitches[i][0]) && arrival.pitch.equals(pitches[i][1])
                        && approach.note.midi + 1 == arrival.note.midi, "printed pitch names match the semitone approach");
                check(approach.bar() == 1 && arrival.bar() == 2 && approach.beatLabel().equals("4&")
                        && arrival.beatLabel().equals("1박"), "approach and arrival keep their bars and beats");
                check(Math.floorMod(arrival.note.midi, 12) == (chart.bars.get(2).chords.get(0).root + 4) % 12,
                        "the arrival is the tonic major seventh chord's third");

                var example = new AudioRenderer(chart, lesson.bpm, 4, false, true, 0, 3, true,
                        exercise.melody, exercise.rhythm);
                var practice = new AudioRenderer(chart, lesson.bpm, 4, false, true, 0, 3, true,
                        java.util.List.of(), exercise.rhythm);
                int leadIn = (int) example.countInFrames;
                int lowerStart = leadIn + (int) Math.round((7 + 2.0 / 3) * example.framesPerBeat);
                int arrivalStart = leadIn + (int) Math.round(8 * example.framesPerBeat);
                check(example.beatAt(0) == -4 && example.beatAt(leadIn) == 0
                        && !example.isNoteActive(approach.note, lowerStart - 1)
                        && example.isNoteActive(approach.note, lowerStart)
                        && !example.isNoteActive(approach.note, arrivalStart)
                        && example.isNoteActive(arrival.note, arrivalStart), "new key starts with a count-in and keeps cue timing");
                short[] backing = render(practice, 1024);
                short[] demo = render(example, 513);
                equal(Arrays.copyOf(backing, leadIn), Arrays.copyOf(demo, leadIn), "count-in is unchanged in the new key");
                check(!Arrays.equals(Arrays.copyOfRange(backing, lowerStart, lowerStart + 512),
                                Arrays.copyOfRange(demo, lowerStart, lowerStart + 512))
                        && !Arrays.equals(Arrays.copyOfRange(backing, arrivalStart, arrivalStart + 512),
                                Arrays.copyOfRange(demo, arrivalStart, arrivalStart + 512)),
                        "both transposed cues sound in the example");
                if (variant == 0) {
                    if (previousBacking != null) check(!Arrays.equals(previousBacking, backing), "new key changes backing audio");
                    previousBacking = backing;
                }
            }
        }
    }

    private static void phraseCreationInNewKeys() {
        var lesson = LessonCatalog.find("create-ii-v-i-phrase");
        check(lesson.keys.equals(java.util.List.of(LessonCatalog.PracticeKey.F, LessonCatalog.PracticeKey.B_FLAT)),
                "phrase creation offers F and Bb");
        String[] charts = {"Gm7 | C7 | Fmaj7", "Cm7 | F7 | Bbmaj7"};
        String[] pitches = {"A", "D"};
        int[] midi = {81, 74};
        for (int i = 0; i < lesson.keys.size(); i++) {
            var follow = lesson.exerciseFor(0, lesson.keys.get(i));
            var vary = lesson.exerciseFor(1, lesson.keys.get(i));
            check(follow.melody.get(0).beat != vary.melody.get(0).beat && follow.melody.size() != vary.melody.size(),
                    "phrase examples change the starting beat and number of notes");
            for (var exercise : java.util.List.of(follow, vary)) {
                var chart = lesson.progressionFor(exercise);
                var arrival = exercise.cues.get(0);
                check(chart.normalized().equals(charts[i]), "phrase creation uses the chosen ii-V-I");
                check(exercise.cues.size() == 1 && arrival.role == LessonCatalog.CueRole.ARRIVAL && arrival.note.beat == 8
                        && arrival.note.midi == midi[i] && arrival.pitch.equals(pitches[i]), "both phrases land together");
                check(exercise.melody.contains(arrival.note), "arrival card is the note in the demo");
            }
        }
    }

    private static void bluesChorusInNewKeys() {
        var lesson = LessonCatalog.find("blues-in-two-keys");
        check(lesson.keys.equals(java.util.List.of(LessonCatalog.PracticeKey.C, LessonCatalog.PracticeKey.F,
                LessonCatalog.PracticeKey.B_FLAT)), "blues begins in C and offers F and Bb");
        check(!lesson.repeatByDefault, "blues defaults to a single chorus");
        String[][] chordNames = {{"C7", "F7", "G7"}, {"F7", "Bb7", "C7"}, {"Bb7", "Eb7", "F7"}};
        int[] form = {0, 1, 0, 0, 1, 1, 0, 0, 2, 1, 0, 2};
        String[][] pitches = {{"A♯", "B"}, {"D♯", "E"}, {"G♯", "A"}};
        int[] midi = {71, 76, 69};
        short[] previousBacking = null;
        for (int i = 0; i < lesson.keys.size(); i++) {
            for (int variant = 0; variant < lesson.exercises.size(); variant++) {
                var exercise = lesson.exerciseFor(variant, lesson.keys.get(i));
                var chart = lesson.progressionFor(exercise);
                check(chart.bars.size() == form.length, "all keys have twelve bars");
                for (int bar = 0; bar < form.length; bar++) {
                    check(chart.bars.get(bar).label().equals(chordNames[i][form[bar]]), "transposed blues retains the full form");
                }
                for (int restStart : new int[]{4, 20, 36}) {
                    check(exercise.melody.stream().noneMatch(note -> note.beat < restStart + 4 && note.beat + note.length > restStart),
                            "example leaves a full bar of rest in each section");
                }
                var lower = exercise.cues.get(0);
                var arrival = exercise.cues.get(1);
                check(lower.note.beat == 31.5 && lower.pitch.equals(pitches[i][0]) && lower.note.midi == midi[i] - 1,
                        "the chromatic pickup in bar eight transposes");
                check(arrival.note.beat == 32 && arrival.pitch.equals(pitches[i][1]) && arrival.note.midi == midi[i]
                        && arrival.note.midi % 12 == (chart.bars.get(8).chords.get(0).root + 4) % 12,
                        "the pickup resolves to the third on bar nine's downbeat");
                var practice = new AudioRenderer(chart, lesson.bpm, 4, lesson.repeatByDefault, true, 0, form.length,
                        true, java.util.List.of(), exercise.rhythm);
                var example = new AudioRenderer(chart, lesson.bpm, 4, false, true, 0, form.length,
                        true, exercise.melody, exercise.rhythm);
                int downbeat = (int) example.countInFrames;
                int pickup = downbeat + (int) Math.round((31 + 2.0 / 3) * example.framesPerBeat);
                int landing = downbeat + (int) Math.round(32 * example.framesPerBeat);
                check(example.beatAt(0) == -4 && example.beatAt(downbeat) == 0
                        && practice.totalFrames == Math.round(48 * example.framesPerBeat), "fresh count-in and exactly one chorus");
                check(!example.isNoteActive(lower.note, pickup - 1) && example.isNoteActive(lower.note, pickup)
                        && !example.isNoteActive(lower.note, landing) && example.isNoteActive(arrival.note, landing),
                        "both notes display at their performance beats");
                short[] backing = render(practice, 1024);
                short[] demo = render(example, 513);
                equal(Arrays.copyOf(backing, downbeat), Arrays.copyOf(demo, downbeat), "backing and example start with the same count-in");
                check(practice.render(new short[1], 0, 1) == 0, "backing stops at the end of its chorus");
                check(!Arrays.equals(backing, demo), "blues example adds melody to its backing");
                if (variant == 0) {
                    if (previousBacking != null) check(!Arrays.equals(previousBacking, backing), "new blues key changes accompaniment");
                    previousBacking = backing;
                }
            }
        }
    }

    private static void tempoStepsAtRepeatBoundaries() {
        var chart = MusicTheory.parse("Dm7 | G7 | Cmaj7");
        var rhythm = new AudioRenderer.Rhythm(AudioRenderer.Feel.SWING, AudioRenderer.ClickPattern.BACKBEAT, true);
        var initial = new AudioRenderer(chart, 72, 4, true, true, 1, 3, true, java.util.List.of(), rhythm);
        java.util.function.IntFunction<AudioRenderer> loop = bpm ->
                new AudioRenderer(chart, bpm, 4, true, true, 1, 3, false, java.util.List.of(), rhythm);
        var practice = new LoopingPractice(72, initial, loop);
        int countIn = (int) initial.countInFrames;
        int oldBoundary = countIn + (int) initial.totalFrames;
        var faster = loop.apply(76);
        int newPass = (int) faster.totalFrames;
        short[] actual = new short[oldBoundary + newPass];
        int start = countIn + 973;
        fillPractice(practice, actual, 0, start);
        var change = practice.queueIncrease(120);
        check(change.bpm == 76 && change.firstPass == 2 && change.startFrame == oldBoundary,
                "stable practice queues exactly four BPM for the next pass");
        check(practice.queueIncrease(120) == null, "only one tempo step may be pending");
        fillPractice(practice, actual, start, actual.length);
        equal(render(new AudioRenderer(chart, 72, 4, false, true, 1, 3, true, java.util.List.of(), rhythm), 513),
                Arrays.copyOf(actual, oldBoundary), "original pass and count-in are sample-identical");
        equal(render(faster, 513), Arrays.copyOfRange(actual, oldBoundary, actual.length),
                "faster repeat preserves the selected range and swing with no new count-in or missing sample");
        check(practice.segmentAt(oldBoundary - 1).bpm == 72 && practice.segmentAt(oldBoundary) == change,
                "the UI switches only when the playback head reaches the boundary");
        var second = practice.queueIncrease(120);
        check(second.bpm == 80 && second.firstPass == 3 && second.startFrame == actual.length,
                "another check at a boundary affects the first pass not yet rendered");
        fillPractice(practice, new short[513], 0, 513);
        check(practice.segmentAt(actual.length).bpm == 80 && practice.segmentAt(actual.length - 1).bpm == 76,
                "multiple tempo changes retain the correct clock history");
        var delayed = practice.queueIncrease(120);
        check(delayed.firstPass == 4 && delayed.startFrame == actual.length + second.renderer.totalFrames,
                "a buffered downbeat is never changed mid-pass");
        check(new LoopingPractice(118, loop.apply(118), loop).queueIncrease(120) == null,
                "the cap does not turn a four BPM step into a smaller step");
    }

    private static void fillPractice(LoopingPractice practice, short[] audio, int start, int end) {
        while (start < end) {
            int count = practice.render(audio, start, Math.min(513, end - start));
            if (count <= 0) throw new AssertionError("loop ended");
            start += count;
        }
    }

    private static boolean isSilent(short[] samples, int start, int end) {
        for (int i = start; i < end; i++) if (samples[i] != 0) return false;
        return true;
    }

    private static short[] render(AudioRenderer renderer, int blockSize) {
        short[] all = new short[(int) (renderer.countInFrames + renderer.totalFrames)];
        int offset = 0;
        while (offset < all.length) {
            int n = renderer.render(all, offset, Math.min(blockSize, all.length - offset));
            if (n == 0) throw new AssertionError("unexpected early end");
            offset += n;
        }
        return all;
    }
    private static void rejects(Runnable action, String message) {
        try { action.run(); } catch (IllegalArgumentException expected) { check(true, message); return; }
        throw new AssertionError(message + " was accepted");
    }
    private static void equal(int[] expected, int[] actual, String message) { check(Arrays.equals(expected, actual), message); }
    private static void equal(short[] expected, short[] actual, String message) { check(Arrays.equals(expected, actual), message); }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }
}
