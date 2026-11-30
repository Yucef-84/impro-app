package com.codetone.impro;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.Switch;
import android.widget.TextView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowAudioRecord;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Collections;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 29)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@LooperMode(LooperMode.Mode.LEGACY)
public class LessonActivityTest {
    private ActivityController<LessonActivity> screen;
    private SharedPreferences editorPreferences;

    @Before public void resetProgress() {
        Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("lessons", Context.MODE_PRIVATE).edit().clear().commit();
        editorPreferences = app.getSharedPreferences("impro", Context.MODE_PRIVATE);
        editorPreferences.edit().clear().putString("progression", "Fmaj7 | Am7").putInt("bpm", 103).commit();
    }

    @After public void close() {
        if (screen != null) screen.pause().stop().destroy();
    }

    @Test public void opensAllTwentyOneLessonsFromTheEditor() {
        ActivityController<MainActivity> editor = Robolectric.buildActivity(MainActivity.class).setup();
        assertTrue(label(editor.get(), "레슨").performClick());
        Intent library = shadowOf(editor.get()).getNextStartedActivity();
        assertEquals(LessonActivity.class.getName(), library.getComponent().getClassName());
        editor.pause().stop().destroy();
        screen = Robolectric.buildActivity(LessonActivity.class, library).setup();
        assertNotNull(label(screen.get(), "0 / 21개 완료"));
        assertNotNull(label(screen.get(), "중급 · 9–16레슨"));
        assertNotNull(label(screen.get(), "고급 · 17–21레슨"));
        int number = 1;
        for (LessonCatalog.Lesson entry : LessonCatalog.ALL) {
            press(number + ". " + entry.title);
            Intent detail = shadowOf(screen.get()).getNextStartedActivity();
            assertEquals(entry.id, detail.getStringExtra(LessonActivity.EXTRA_LESSON));
            number++;
        }
    }

    @Test public void pickingARangeAndVariantUpdatesStartingChordAndTarget() {
        open("chord-targets");
        assertNotNull(label(screen.get(), "목표음  C · 루트"));
        press("바꿔 보기");
        assertNotNull(label(screen.get(), "목표음  E · 3음"));
        press("구간 · 1–4마디");
        choose(5); // 2–3마디
        assertNotNull(label(screen.get(), "구간 · 2–3마디"));
        assertNotNull(label(screen.get(), "2마디부터"));
        assertNotNull(label(screen.get(), "Am7"));
        assertNotNull(label(screen.get(), "목표음  C · 3음"));
    }

    @Test public void letsLearnersRevealChordTonesOrHideHints() {
        open("guide-tones");
        press("힌트 · 목표음");
        choose(1);
        assertEquals(View.VISIBLE, label(screen.get(), "구성음  D · F · A · C").getVisibility());
        press("힌트 · 구성음");
        choose(2);
        assertEquals(View.GONE, label(screen.get(), "구성음  D · F · A · C").getVisibility());
        press("힌트 · 숨김");
        choose(0);
        assertEquals(View.VISIBLE, label(screen.get(), "목표음  F · 3음").getVisibility());
    }

    @Test public void restoresPracticeControlsAfterRecreation() {
        open("question-answer");
        press("바꿔 보기");
        press("구간 · 1–2마디");
        choose(2);
        press("+");
        press("반주 구간 반복");
        press("힌트 · 목표음");
        choose(2);
        screen.recreate();
        assertTrue(label(screen.get(), "바꿔 보기").isSelected());
        assertNotNull(label(screen.get(), "구간 · 2마디"));
        assertNotNull(label(screen.get(), "64 BPM"));
        assertNotNull(label(screen.get(), "힌트 · 숨김"));
        assertFalse(((Switch) label(screen.get(), "반주 구간 반복")).isChecked());
    }

    @Test public void savesCompletionByLessonAndLeavesTheEditorDraftAlone() {
        open("one-note");
        assertFalse(label(screen.get(), "구간 · 1마디").isEnabled());
        press("레슨 완료");
        close();
        open(null);
        assertNotNull(label(screen.get(), "1 / 21개 완료"));
        close();
        open("one-note");
        assertTrue(((CheckBox) label(screen.get(), "레슨 완료")).isChecked());
        close();
        open("question-answer");
        assertFalse(((CheckBox) label(screen.get(), "레슨 완료")).isChecked());
        assertEquals("Fmaj7 | Am7", editorPreferences.getString("progression", ""));
        assertEquals(103, editorPreferences.getInt("bpm", 0));
    }

    @Test public void switchesChordAndHintOnTheThirdBeatOfLessonFive() {
        open("half-bar-changes");
        assertNotNull(label(screen.get(), "Dm7"));
        assertNotNull(label(screen.get(), "목표음  C · 1박"));
        LessonCatalog.Lesson lesson = LessonCatalog.find("half-bar-changes");
        AudioRenderer timeline = new AudioRenderer(lesson.progression, lesson.bpm, 4,
                true, true, 0, 2, true, Collections.emptyList());
        ReflectionHelpers.setField(screen.get(), "renderer", timeline);
        long change = timeline.countInFrames + Math.round(2 * timeline.framesPerBeat);
        showPlaybackFrame(change - 1);
        assertNotNull(label(screen.get(), "Dm7"));
        showPlaybackFrame(change);
        assertNotNull(label(screen.get(), "1마디 · 3 / 4박"));
        assertNotNull(label(screen.get(), "G7"));
        assertNotNull(label(screen.get(), "목표음  B · 3박"));
        press("힌트 · 목표음");
        choose(1);
        assertNotNull(label(screen.get(), "구성음  G · B · D · F"));
    }

    @Test public void offersQuickAndCustomRangesInTwelveBarLessons() {
        open("blues-form");
        press("구간 · 1–12마디");
        choose(3); // 9–12마디
        assertNotNull(label(screen.get(), "구간 · 9–12마디"));
        assertNotNull(label(screen.get(), "3구간 · 9마디부터"));
        assertNotNull(label(screen.get(), "G7"));
        press("구간 · 9–12마디");
        choose(4); // 직접 선택
        choose(9); // 시작 10마디
        choose(1); // 끝 11마디
        assertNotNull(label(screen.get(), "구간 · 10–11마디"));
        assertNotNull(label(screen.get(), "3구간 · 10마디부터"));
        assertNotNull(label(screen.get(), "F7"));
    }

    @Test public void changesKeysWhenVaryingTheListeningPhrase() {
        open("phrase-by-ear");
        assertNotNull(label(screen.get(), "Dm7"));
        assertNotNull(label(screen.get(), "목표음  F → E → D"));
        press("바꿔 보기");
        assertNotNull(label(screen.get(), "Gm7"));
        assertNotNull(label(screen.get(), "목표음  B♭ → A → G"));
        press("따라 하기");
        assertNotNull(label(screen.get(), "Dm7"));
    }

    @Test public void finalLessonDefaultsToOneChorus() {
        open("blues-chorus");
        assertNotNull(label(screen.get(), "구간 · 1–12마디"));
        assertFalse(((Switch) label(screen.get(), "반주 구간 반복")).isChecked());
        press("반주 구간 반복");
        assertTrue(((Switch) label(screen.get(), "반주 구간 반복")).isChecked());
    }

    @Test public void comparesStraightAndSwingAtTheSameTempo() {
        open("swing-comparison");
        assertNotNull(label(screen.get(), "리듬 · 스트레이트"));
        assertNotNull(label(screen.get(), "76 BPM"));
        press("바꿔 보기");
        assertNotNull(label(screen.get(), "리듬 · 스윙 (2:1)"));
        assertNotNull(label(screen.get(), "76 BPM"));
        press("리듬 · 스윙 (2:1)");
        choose(0);
        assertNotNull(label(screen.get(), "리듬 · 스트레이트"));
        assertNotNull(label(screen.get(), "76 BPM"));
    }

    @Test public void changesBackbeatAndRestoresCustomRhythmAfterRecreation() {
        open("swing-backbeat");
        assertNotNull(label(screen.get(), "클릭 · 매 박"));
        press("바꿔 보기");
        assertNotNull(label(screen.get(), "클릭 · 2·4박"));
        press("리듬 · 스윙 (2:1)");
        choose(0);
        press("클릭 · 2·4박");
        choose(0);
        screen.recreate();
        assertTrue(label(screen.get(), "바꿔 보기").isSelected());
        assertNotNull(label(screen.get(), "리듬 · 스트레이트"));
        assertNotNull(label(screen.get(), "클릭 · 매 박"));
        press("클릭 · 매 박");
        choose(1);
        assertNotNull(label(screen.get(), "클릭 · 2·4박"));
    }

    @Test public void reducesBluesClicksAndRestoresTheSelectedPattern() {
        open("sparse-blues-click");
        assertNotNull(label(screen.get(), "클릭 · 2·4박"));
        assertNotNull(label(screen.get(), "76 BPM"));
        assertNotNull(label(screen.get(), "F7"));
        press("클릭 · 2·4박");
        choose(2);
        screen.recreate();
        assertTrue(label(screen.get(), "따라 하기").isSelected());
        assertNotNull(label(screen.get(), "클릭 · 2박만"));
        press("클릭 · 2박만");
        choose(0);
        press("바꿔 보기");
        assertNotNull(label(screen.get(), "클릭 · 2박만"));
        assertNotNull(label(screen.get(), "76 BPM"));
        assertNotNull(label(screen.get(), "구간 · 1–12마디"));
    }

    @Test public void swingGuideTonesKeepsTheIIVIProgressionAndTargets() {
        open("swing-guide-tones");
        assertNotNull(label(screen.get(), "리듬 · 스윙 (2:1)"));
        assertNotNull(label(screen.get(), "Dm7"));
        press("바꿔 보기");
        press("구간 · 1–4마디");
        choose(7); // 3마디
        assertNotNull(label(screen.get(), "Cmaj7"));
        assertNotNull(label(screen.get(), "목표음  E · 3음"));
    }

    @Test public void showsBothApproachDirectionsAndAllowsHidingTheCues() {
        open("half-step-approach");
        assertNotNull(label(screen.get(), "접근음 D♯\nG7 · 4&"));
        assertNotNull(label(screen.get(), "도착음 E\nCmaj7 · 1박"));
        press("바꿔 보기");
        assertNull(label(screen.get(), "접근음 D♯\nG7 · 4&"));
        TextView fromAbove = label(screen.get(), "접근음 F\nG7 · 4&");
        assertNotNull(fromAbove);
        press("힌트 · 목표음");
        choose(2);
        assertEquals(View.GONE, ((View) fromAbove.getParent()).getVisibility());
        press("힌트 · 숨김");
        choose(1);
        assertEquals(View.GONE, ((View) fromAbove.getParent()).getVisibility());
        assertEquals(View.VISIBLE, label(screen.get(), "구성음  G · B · D · F").getVisibility());
    }

    @Test public void highlightsBothEnclosureNotesAndTheArrivalAtTheirFrames() {
        open("enclosure");
        TextView upper = label(screen.get(), "접근음 F\nG7 · 4박");
        TextView lower = label(screen.get(), "접근음 D♯\nG7 · 4&");
        TextView arrival = label(screen.get(), "도착음 E\nCmaj7 · 1박");
        assertNotNull(upper);
        assertNotNull(lower);
        assertNotNull(arrival);
        LessonCatalog.Lesson lesson = LessonCatalog.find("enclosure");
        AudioRenderer renderer = new AudioRenderer(lesson.progression, lesson.bpm, 4,
                true, true, 0, 2, true, Collections.emptyList(), lesson.exercises.get(0).rhythm);
        ReflectionHelpers.setField(screen.get(), "renderer", renderer);
        showPlaybackFrame(renderer.countInFrames - 1);
        assertFalse(upper.isSelected() || lower.isSelected() || arrival.isSelected());
        showPlaybackFrame(renderer.countInFrames + Math.round(3 * renderer.framesPerBeat));
        assertTrue(upper.isSelected());
        long offbeat = renderer.countInFrames + Math.round((3 + 2.0 / 3) * renderer.framesPerBeat);
        showPlaybackFrame(offbeat - 1);
        assertFalse(lower.isSelected());
        showPlaybackFrame(offbeat);
        assertTrue(lower.isSelected());
        assertFalse(upper.isSelected());
        showPlaybackFrame(renderer.countInFrames + Math.round(4 * renderer.framesPerBeat));
        assertTrue(arrival.isSelected());
        assertFalse(lower.isSelected());
        assertNotNull(label(screen.get(), "2마디 · 1 / 4박"));
    }

    @Test public void onlyShowsCuesInTheSelectedRange() {
        open("enclosure");
        press("구간 · 1–2마디");
        choose(2); // 2마디
        assertEquals(View.GONE, label(screen.get(), "접근음 F\nG7 · 4박").getVisibility());
        assertEquals(View.GONE, label(screen.get(), "접근음 D♯\nG7 · 4&").getVisibility());
        assertEquals(View.VISIBLE, label(screen.get(), "도착음 E\nCmaj7 · 1박").getVisibility());
    }

    @Test public void highlightsStartHoldAndArrivalOnThePlaybackClock() {
        open("across-bar-line");
        assertNotNull(label(screen.get(), "도착음 E\nCmaj7 · 1박"));
        press("바꿔 보기");
        TextView start = label(screen.get(), "시작 G\nG7 · 4&");
        TextView hold = label(screen.get(), "유지 G\nCmaj7 · 1박");
        TextView arrival = label(screen.get(), "도착음 E\nCmaj7 · 2박");
        assertNotNull(start);
        assertNotNull(hold);
        assertNotNull(arrival);
        press("예시 듣기");
        AudioRenderer timeline = ReflectionHelpers.getField(screen.get(), "renderer");
        long pickup = timeline.countInFrames + Math.round((3 + 2.0 / 3) * timeline.framesPerBeat);
        long downbeat = timeline.countInFrames + Math.round(4 * timeline.framesPerBeat);
        long target = timeline.countInFrames + Math.round(5 * timeline.framesPerBeat);
        showPlaybackFrame(pickup - 1);
        assertFalse(start.isSelected() || hold.isSelected() || arrival.isSelected());
        showPlaybackFrame(pickup);
        assertTrue(start.isSelected());
        assertFalse(hold.isSelected() || arrival.isSelected());
        assertNotNull(label(screen.get(), "1마디 · 4 / 4박"));
        showPlaybackFrame(downbeat);
        assertTrue(hold.isSelected());
        assertFalse(start.isSelected() || arrival.isSelected());
        assertNotNull(label(screen.get(), "2마디 · 1 / 4박"));
        showPlaybackFrame(target);
        assertTrue(arrival.isSelected());
        assertFalse(hold.isSelected() || start.isSelected());
        assertNotNull(label(screen.get(), "2마디 · 2 / 4박"));
        press("예시 정지");
        assertFalse(start.isSelected() || hold.isSelected() || arrival.isSelected());
    }

    @Test public void hidesHoldCardWhenThePickupBarIsExcluded() {
        open("across-bar-line");
        press("바꿔 보기");
        press("구간 · 1–2마디");
        choose(2); // 2마디
        assertEquals(View.GONE, label(screen.get(), "시작 G\nG7 · 4&").getVisibility());
        assertEquals(View.GONE, label(screen.get(), "유지 G\nCmaj7 · 1박").getVisibility());
        assertEquals(View.VISIBLE, label(screen.get(), "도착음 E\nCmaj7 · 2박").getVisibility());
    }

    @Test public void playsTheSelectedMinorBackingAndHighlightsItsResolution() {
        open("minor-resolution");
        assertTrue(label(screen.get(), "A · G7").isSelected());
        assertNotNull(label(screen.get(), "C단조\nDm7♭5 → G7 → Cm7"));
        assertNotNull(label(screen.get(), "해결음 E♭\nCm7 · 3마디 1박"));
        press("B · G7♭9");
        assertNotNull(label(screen.get(), "C단조\nDm7♭5 → G7♭9 → Cm7"));
        press("바꿔 보기");
        TextView approach = label(screen.get(), "접근음 A♭\nG7♭9 · 2마디 4&");
        TextView resolution = label(screen.get(), "해결음 G\nCm7 · 3마디 1박");
        assertNotNull(approach);
        assertNotNull(resolution);
        press("예시 듣기");
        assertFalse(label(screen.get(), "A · G7").isEnabled());
        AudioRenderer timeline = ReflectionHelpers.getField(screen.get(), "renderer");
        showPlaybackFrame(timeline.countInFrames + Math.round((7 + 2.0 / 3) * timeline.framesPerBeat));
        assertNotNull(label(screen.get(), "G7♭9"));
        assertTrue(approach.isSelected());
        assertFalse(resolution.isSelected());
        showPlaybackFrame(timeline.countInFrames + Math.round(8 * timeline.framesPerBeat));
        assertTrue(resolution.isSelected());
        assertFalse(approach.isSelected());
        assertNotNull(label(screen.get(), "3마디 · 1 / 4박"));
        press("예시 정지");
        assertFalse(resolution.isSelected());
    }

    @Test public void comparesSecondaryDominantsAtTheSameTempoRhythmAndRange() {
        open("secondary-dominant");
        assertNotNull(label(screen.get(), "C장조\nAm7 → Dm7 → G7 → Cmaj7"));
        press("+");
        press("클릭 · 매 박");
        choose(2);
        press("구간 · 1–4마디");
        choose(6); // 2–4마디
        press("B · A7");
        assertNotNull(label(screen.get(), "C장조\nA7 → Dm7 → G7 → Cmaj7"));
        press("바꿔 보기");
        screen.recreate();
        assertTrue(label(screen.get(), "B · A7").isSelected());
        assertTrue(label(screen.get(), "바꿔 보기").isSelected());
        assertNotNull(label(screen.get(), "76 BPM"));
        assertNotNull(label(screen.get(), "클릭 · 2박만"));
        assertNotNull(label(screen.get(), "구간 · 2–4마디"));
        assertNotNull(label(screen.get(), "해결음 D\nDm7 · 2마디 1박"));
        assertNotNull(label(screen.get(), "해결음 C\nCmaj7 · 4마디 1박"));
        press("A · Am7");
        assertTrue(label(screen.get(), "바꿔 보기").isSelected());
        assertNotNull(label(screen.get(), "76 BPM"));
        assertNotNull(label(screen.get(), "구간 · 2–4마디"));
    }

    @Test public void updatesTheTritoneApproachChordAndKeepsTheResolution() {
        open("tritone-substitution");
        assertNotNull(label(screen.get(), "접근음 F\nG7 · 2마디 4&"));
        assertNotNull(label(screen.get(), "해결음 E\nCmaj7 · 3마디 1박"));
        press("B · D♭7");
        assertNotNull(label(screen.get(), "C장조\nDm7 → D♭7 → Cmaj7"));
        assertNotNull(label(screen.get(), "접근음 F\nD♭7 · 2마디 4&"));
        assertNotNull(label(screen.get(), "해결음 E\nCmaj7 · 3마디 1박"));
        assertNull(label(screen.get(), "접근음 F\nG7 · 2마디 4&"));
    }

    @Test public void switchesPracticeKeysAndRestoresTheSelectedKeyAndRange() {
        open("transpose-ii-v-i");
        assertNotNull(label(screen.get(), "Dm7 → G7 → Cmaj7"));
        assertNotNull(label(screen.get(), "접근음 D♯\nG7 · 4&"));
        press("키 · C장조");
        choose(1);
        assertNotNull(label(screen.get(), "Gm7 → C7 → Fmaj7"));
        assertNotNull(label(screen.get(), "Gm7"));
        assertNotNull(label(screen.get(), "접근음 G♯\nC7 · 4&"));
        assertNotNull(label(screen.get(), "도착음 A\nFmaj7 · 1박"));
        press("바꿔 보기");
        press("구간 · 1–3마디");
        choose(4); // 2–3마디
        press("키 · F장조");
        choose(2);
        screen.recreate();
        assertTrue(label(screen.get(), "바꿔 보기").isSelected());
        assertNotNull(label(screen.get(), "키 · B♭장조"));
        assertNotNull(label(screen.get(), "Cm7 → F7 → B♭maj7"));
        assertNotNull(label(screen.get(), "구간 · 2–3마디"));
        assertNotNull(label(screen.get(), "F7"));
        assertNotNull(label(screen.get(), "접근음 C♯\nF7 · 4&"));
        assertNotNull(label(screen.get(), "도착음 D\nB♭maj7 · 1박"));
        assertNull(label(screen.get(), "도착음 A\nFmaj7 · 1박"));
        press("키 · B♭장조");
        choose(0);
        assertNotNull(label(screen.get(), "키 · C장조"));
        assertNotNull(label(screen.get(), "G7"));
        assertNotNull(label(screen.get(), "도착음 E\nCmaj7 · 1박"));
    }

    @Test public void startsANewCountInAndHighlightsTheTransposedNotes() {
        open("transpose-ii-v-i");
        press("키 · C장조");
        choose(2);
        press("예시 듣기");
        assertNotNull(label(screen.get(), "카운트인 · 1 / 4"));
        assertFalse(label(screen.get(), "키 · B♭장조").isEnabled());
        AudioRenderer timeline = ReflectionHelpers.getField(screen.get(), "renderer");
        TextView lower = label(screen.get(), "접근음 C♯\nF7 · 4&");
        TextView arrival = label(screen.get(), "도착음 D\nB♭maj7 · 1박");
        long offbeat = timeline.countInFrames + Math.round((7 + 2.0 / 3) * timeline.framesPerBeat);
        showPlaybackFrame(offbeat - 1);
        assertFalse(lower.isSelected() || arrival.isSelected());
        showPlaybackFrame(offbeat);
        assertNotNull(label(screen.get(), "2마디 · 4 / 4박"));
        assertTrue(lower.isSelected());
        showPlaybackFrame(timeline.countInFrames + Math.round(8 * timeline.framesPerBeat));
        assertNotNull(label(screen.get(), "3마디 · 1 / 4박"));
        assertNotNull(label(screen.get(), "B♭maj7"));
        assertTrue(arrival.isSelected());
        assertFalse(lower.isSelected());
        press("예시 정지");
        assertFalse(arrival.isSelected());
        press("키 · B♭장조");
        choose(1);
        press("반주에 맞춰 연주");
        assertNotNull(label(screen.get(), "카운트인 · 1 / 4"));
        assertNotNull(label(screen.get(), "Gm7"));
        press("반주 정지");
    }

    @Test public void savesPhraseCreationCompletionSeparatelyInFAndBFlat() {
        open("create-ii-v-i-phrase");
        assertNotNull(label(screen.get(), "Gm7 → C7 → Fmaj7"));
        assertNotNull(label(screen.get(), "도착음 A\nFmaj7 · 1박"));
        press("바꿔 보기");
        press("F장조 완료");
        press("키 · F장조");
        AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals(2, dialog.getListView().getCount());
        choose(1);
        assertNotNull(label(screen.get(), "Cm7 → F7 → B♭maj7"));
        assertNotNull(label(screen.get(), "도착음 D\nB♭maj7 · 1박"));
        assertFalse(((CheckBox) label(screen.get(), "B♭장조 완료")).isChecked());
        assertNotNull(label(screen.get(), "F장조 완료 · B♭장조 연습 전"));
        press("B♭장조 완료");
        screen.recreate();
        assertTrue(label(screen.get(), "바꿔 보기").isSelected());
        assertTrue(((CheckBox) label(screen.get(), "B♭장조 완료")).isChecked());
        assertNotNull(label(screen.get(), "F장조 완료 · B♭장조 완료"));
        press("B♭장조 완료");
        close();
        open(null);
        assertNotNull(label(screen.get(), "1 / 21개 완료"));
        assertNotNull(label(screen.get(), "완료\nF장조 완료 · B♭장조 연습 전"));
    }

    @Test public void playsOneBluesChorusWithANewCountInAfterSwitchingKeys() {
        open("blues-in-two-keys");
        assertNotNull(label(screen.get(), "C7 · F7 · G7"));
        assertNotNull(label(screen.get(), "구간 · 1–12마디"));
        assertFalse(((Switch) label(screen.get(), "반주 구간 반복")).isChecked());
        press("반주에 맞춰 연주");
        assertNotNull(label(screen.get(), "카운트인 · 1 / 4"));
        assertFalse(label(screen.get(), "키 · C장조").isEnabled());
        press("반주 정지");
        press("키 · C장조");
        choose(1);
        assertNotNull(label(screen.get(), "F7 · B♭7 · C7"));
        assertNotNull(label(screen.get(), "도착음 E\nC7 · 9마디 1박"));
        press("바꿔 보기");
        press("키 · F장조");
        choose(2);
        assertNotNull(label(screen.get(), "B♭7 · E♭7 · F7"));
        assertFalse(((Switch) label(screen.get(), "반주 구간 반복")).isChecked());
        press("반주에 맞춰 연주");
        assertNotNull(label(screen.get(), "카운트인 · 1 / 4"));
        assertNotNull(label(screen.get(), "B♭7"));
        AudioRenderer timeline = ReflectionHelpers.getField(screen.get(), "renderer");
        assertEquals(Math.round(48 * timeline.framesPerBeat), timeline.totalFrames);
        showPlaybackFrame(timeline.countInFrames + Math.round((31 + 2.0 / 3) * timeline.framesPerBeat));
        assertTrue(label(screen.get(), "접근음 G♯\nB♭7 · 8마디 4&").isSelected());
        showPlaybackFrame(timeline.countInFrames + Math.round(32 * timeline.framesPerBeat));
        assertTrue(label(screen.get(), "도착음 A\nF7 · 9마디 1박").isSelected());
        press("반주 정지");
    }

    @Test public void bluesCompletionRequiresCAndOneOtherKey() {
        open("blues-in-two-keys");
        press("키 · C장조");
        choose(1);
        press("F장조 완료");
        press("키 · F장조");
        choose(2);
        press("B♭장조 완료");
        close();
        open(null);
        assertNotNull(label(screen.get(), "0 / 21개 완료"));
        assertNotNull(label(screen.get(), "완료 전\nC장조 연습 전 · F장조 완료 · B♭장조 완료"));
        close();
        open("blues-in-two-keys");
        press("C장조 완료");
        press("키 · C장조");
        choose(1);
        assertTrue(((CheckBox) label(screen.get(), "F장조 완료")).isChecked());
        press("F장조 완료");
        close();
        open(null);
        assertNotNull(label(screen.get(), "1 / 21개 완료"));
        assertNotNull(label(screen.get(), "완료\nC장조 완료 · F장조 연습 전 · B♭장조 완료"));
    }

    @Test public void queuesFourBpmOnlyDuringRepeatingPractice() {
        open("transpose-ii-v-i");
        String raise = "안정적으로 연주했어요 · 다음 반복 +4 BPM";
        assertEquals(View.GONE, label(screen.get(), raise).getVisibility());
        press("반주에 맞춰 연주");
        AudioRenderer timeline = ReflectionHelpers.getField(screen.get(), "renderer");
        assertFalse(label(screen.get(), raise).isEnabled());
        showPlaybackFrame(timeline.countInFrames);
        press(raise);
        TextView queued = label(screen.get(), "2회차부터 76 BPM");
        assertNotNull(queued);
        assertTrue(((CheckBox) queued).isChecked());
        assertFalse(queued.isEnabled());
        assertNotNull(label(screen.get(), "72 BPM"));
        press("반주 정지");
        assertEquals(View.GONE, label(screen.get(), raise).getVisibility());
        assertNotNull(label(screen.get(), "72 BPM"));
    }

    @Test public void requestsMicrophoneOnDemandAndReviewsTheSavedTakeForTheSelectedKey() throws IOException {
        open("create-ii-v-i-phrase");
        assertFalse(label(screen.get(), "마지막 녹음 듣기").isEnabled());
        press("한 코러스 녹음");
        ShadowActivity.PermissionsRequest request = shadowOf(screen.get()).getLastRequestedPermission();
        assertArrayEquals(new String[]{Manifest.permission.RECORD_AUDIO}, request.requestedPermissions);
        screen.get().onRequestPermissionsResult(request.requestCode, request.requestedPermissions,
                new int[]{PackageManager.PERMISSION_DENIED});
        assertNotNull(label(screen.get(), "한 코러스를 녹음하려면 마이크 권한을 허용해 주세요."));

        File raw = new File(screen.get().getCacheDir(), "review-fixture.pcm");
        File saved = new File(screen.get().getFilesDir(), "recordings/create-ii-v-i-phrase-F.wav");
        assertTrue(saved.getParentFile().mkdirs() || saved.getParentFile().isDirectory());
        try {
            long frames = 2L * AudioRenderer.SAMPLE_RATE;
            Files.write(raw.toPath(), new byte[(int) (2 * frames)]);
            WaveTake.write(raw, saved, 0, frames);
            screen.recreate();
            press("마지막 녹음 듣기");
            assertNotNull(label(screen.get(), "녹음 재생 중"));
            assertFalse(label(screen.get(), "키 · F장조").isEnabled());
            press("녹음 재생 정지");
            assertNotNull(label(screen.get(), "녹음 재생을 멈췄어요."));
            press("키 · F장조");
            choose(1);
            assertFalse(label(screen.get(), "마지막 녹음 듣기").isEnabled());
            press("키 · B♭장조");
            choose(0);
            assertTrue(label(screen.get(), "마지막 녹음 듣기").isEnabled());
        } finally {
            Files.deleteIfExists(saved.toPath());
            Files.deleteIfExists(raw.toPath());
        }
    }

    @Test public void recordsTheFullChorusAndRestoresThePracticeRangeOnCancel() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO);
        ShadowAudioRecord.setSource(new ShadowAudioRecord.AudioRecordSource() {
            @Override public int readInShortArray(short[] buffer, int offset, int size, boolean blocking) {
                try {
                    Thread.sleep(20);
                    return size;
                } catch (InterruptedException stopped) {
                    Thread.currentThread().interrupt();
                    return 0;
                }
            }
        });
        try {
            open("blues-in-two-keys");
            press("구간 · 1–12마디");
            choose(3); // 9–12마디
            assertNotNull(label(screen.get(), "G7"));
            press("한 코러스 녹음");
            assertNotNull(label(screen.get(), "구간 · 1–12마디"));
            assertNotNull(label(screen.get(), "카운트인 · 1 / 4"));
            assertNotNull(label(screen.get(), "C7"));
            AudioRenderer timeline = ReflectionHelpers.getField(screen.get(), "renderer");
            assertEquals(Math.round(48 * timeline.framesPerBeat), timeline.totalFrames);
            assertFalse(timeline.looping);
            press("녹음 취소");
            assertNotNull(label(screen.get(), "구간 · 9–12마디"));
            assertNotNull(label(screen.get(), "G7"));
            assertNotNull(label(screen.get(), "녹음을 취소했어요."));
        } finally {
            ShadowAudioRecord.clearSource();
            shadowOf(RuntimeEnvironment.getApplication()).denyPermissions(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void showPlaybackFrame(long frame) {
        ReflectionHelpers.callInstanceMethod(screen.get(), "showPlaybackPosition",
                ReflectionHelpers.ClassParameter.from(long.class, frame));
    }

    private void open(String id) {
        Intent intent = new Intent(RuntimeEnvironment.getApplication(), LessonActivity.class);
        if (id != null) intent.putExtra(LessonActivity.EXTRA_LESSON, id);
        screen = Robolectric.buildActivity(LessonActivity.class, intent).setup();
    }

    private void press(String text) {
        TextView view = label(screen.get(), text);
        assertNotNull("Missing view: " + text, view);
        assertTrue("Disabled view: " + text, view.isEnabled());
        view.performClick();
    }

    private static void choose(int index) {
        AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
        assertTrue(dialog.getListView().performItemClick(null, index, index));
    }

    private static TextView label(Activity activity, String text) {
        return label(activity.getWindow().getDecorView(), text);
    }

    private static TextView label(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                TextView found = label(group.getChildAt(index), text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
