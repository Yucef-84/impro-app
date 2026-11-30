package com.codetone.impro;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/** Lesson library and practice, with progress saved independently from the chord editor. */
public final class LessonActivity extends Activity {
    static final String EXTRA_LESSON = "lesson";
    private static final int BG = Color.rgb(16, 21, 19);
    private static final int PANEL = Color.rgb(29, 37, 32);
    private static final int NOTE_PANEL = Color.rgb(44, 56, 47);
    private static final int GREEN = Color.rgb(194, 238, 140);
    private static final int TEXT = Color.rgb(238, 243, 235);
    private static final int MUTED = Color.rgb(148, 166, 151);
    private static final int INK = Color.rgb(26, 43, 23);
    private static final int MIN_BPM = 40, MAX_BPM = 120;
    private static final int RECORD_AUDIO_REQUEST = 1;
    private static final String[] HINT_MODES = {"목표음", "구성음", "숨김"};
    private static final String[] CLICK_MODES = {"매 박", "2·4박", "2박만"};
    private static final String READY = "재생 전 한 마디 카운트인";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<TextView> lessonStates = new ArrayList<>();
    private final List<Button> sessionControls = new ArrayList<>();
    private final List<TextView> noteCards = new ArrayList<>();
    private final Button[] exerciseButtons = new Button[2];
    private final Button[] backingButtons = new Button[2];
    private SharedPreferences progress;
    private LessonCatalog.Lesson lesson;
    private AudioPlayer player;
    private AudioRenderer renderer;
    private LoopingPractice loopingPractice;
    private LoopingPractice.Segment queuedTempo;
    private ChorusRecorder recorder;
    private TextView instruction, position, chord, hint, status, tempoLabel, completedCount;
    private TextView keyProgression, keyCompletionSummary, backingPreview;
    private LinearLayout timedHints, practiceButtons, recordingButtons;
    private Button rangeButton, hintButton, exampleButton, practiceButton, slower, faster;
    private Button feelButton, clickButton, keyButton, recordButton, reviewButton;
    private CheckBox completionCheck, tempoCheck;
    private Switch repeat;
    private int exerciseIndex, bpm, firstBar, endBar, hintMode;
    private boolean alternateBacking;
    private LessonCatalog.PracticeKey practiceKey = LessonCatalog.PracticeKey.C;
    private AudioRenderer.Feel feel;
    private AudioRenderer.ClickPattern clickPattern;
    private int displayedBeat = Integer.MIN_VALUE, displayedBar = -1, displayedChord;
    private long displayedPass;
    private enum Mode { IDLE, EXAMPLE, PRACTICE, RECORD, REVIEW }
    private Mode mode = Mode.IDLE;
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (renderer != null && player.isPlaying()) {
                showPlaybackPosition(player.playbackFrames());
                handler.postDelayed(this, 30);
            }
        }
    };
    private final BroadcastReceiver noisyReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { player.stop(); }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        progress = getSharedPreferences("lessons", MODE_PRIVATE);
        lesson = LessonCatalog.find(getIntent().getStringExtra(EXTRA_LESSON));
        LinearLayout root = column();
        root.setBackgroundColor(BG);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return insets;
            });
        } else root.setFitsSystemWindows(true);
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(6), dp(16), dp(6));
        Button back = button("‹ 뒤로", false);
        back.setOnClickListener(view -> finish());
        header.addView(back);
        TextView title = text(lesson == null ? "즉흥연주 레슨" : "레슨 " + (LessonCatalog.ALL.indexOf(lesson) + 1), 18, TEXT);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(dp(14), 0, 0, 0);
        header.addView(title);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = column();
        content.setPadding(dp(16), dp(8), dp(16), dp(16));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (lesson == null) {
            buildLibrary(content);
            return;
        }

        bpm = state == null ? lesson.bpm : state.getInt("bpm", lesson.bpm);
        exerciseIndex = state == null ? 0 : state.getInt("exercise");
        alternateBacking = state != null && state.getBoolean("alternateBacking");
        if (!lesson.keys.isEmpty()) practiceKey = lesson.keys.get(state == null ? 0 : state.getInt("key"));
        resetRhythm();
        if (state != null) {
            feel = state.getBoolean("swing", feel == AudioRenderer.Feel.SWING)
                    ? AudioRenderer.Feel.SWING : AudioRenderer.Feel.STRAIGHT;
            if (state.containsKey("backbeat")) {
                clickPattern = state.getBoolean("backbeat")
                        ? AudioRenderer.ClickPattern.BACKBEAT : AudioRenderer.ClickPattern.EVERY_BEAT;
            }
            clickPattern = AudioRenderer.ClickPattern.valueOf(state.getString("clickPattern", clickPattern.name()));
        }
        int bars = chart().bars.size();
        firstBar = state == null ? 0 : state.getInt("firstBar");
        endBar = state == null ? bars : state.getInt("endBar", bars);
        hintMode = state == null ? 0 : state.getInt("hint");
        player = new AudioPlayer(this, this::playbackStopped);
        buildPractice(root, content, state == null ? lesson.repeatByDefault : state.getBoolean("repeat", lesson.repeatByDefault));
    }

    private void buildLibrary(LinearLayout content) {
        completedCount = text("", 14, GREEN);
        add(content, completedCount, 0);
        for (int index = 0; index < LessonCatalog.ALL.size(); index++) {
            if (index == 0) add(content, text("입문 · 1–" + LessonCatalog.INTRODUCTORY_LESSONS + "레슨", 15, MUTED), 12);
            if (index == LessonCatalog.INTRODUCTORY_LESSONS) {
                add(content, text("중급 · " + (index + 1) + "–" + LessonCatalog.INTERMEDIATE_END + "레슨", 15, MUTED), 18);
            }
            if (index == LessonCatalog.INTERMEDIATE_END) {
                add(content, text("고급 · " + (index + 1) + "–" + LessonCatalog.ALL.size() + "레슨", 15, MUTED), 18);
            }
            LessonCatalog.Lesson entry = LessonCatalog.ALL.get(index);
            LinearLayout card = column();
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            card.setBackground(surface(PANEL, 14));
            Button open = button((index + 1) + ". " + entry.title, false);
            open.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            open.setBackgroundColor(Color.TRANSPARENT);
            open.setPadding(0, 0, 0, 0);
            open.setTextSize(18);
            open.setOnClickListener(view -> startActivity(new Intent(this, LessonActivity.class).putExtra(EXTRA_LESSON, entry.id)));
            add(card, open, 0);
            add(card, text(entry.goal, 14, MUTED), 2);
            TextView state = text("", 13, GREEN);
            lessonStates.add(state);
            add(card, state, 8);
            add(content, card, 10);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (lesson != null) return;
        int completed = 0;
        for (int index = 0; index < LessonCatalog.ALL.size(); index++) {
            LessonCatalog.Lesson entry = LessonCatalog.ALL.get(index);
            boolean done = isLessonComplete(entry);
            TextView state = lessonStates.get(index);
            if (entry.completionRule == LessonCatalog.CompletionRule.LESSON) {
                state.setText(done ? "완료" : "연습 전");
            } else {
                state.setText(getString(R.string.lesson_progress_with_keys, done ? "완료" : "완료 전", keyCompletionText(entry)));
            }
            if (done) completed++;
        }
        completedCount.setText(completed + " / " + LessonCatalog.ALL.size() + "개 완료");
    }

    private boolean isLessonComplete(LessonCatalog.Lesson entry) {
        return switch (entry.completionRule) {
            case LESSON -> progress.getBoolean(entry.id, false);
            case ANY_KEY -> entry.keys.stream().anyMatch(key -> isKeyComplete(entry, key));
            case C_AND_ANOTHER_KEY -> isKeyComplete(entry, LessonCatalog.PracticeKey.C)
                    && entry.keys.stream().anyMatch(key -> key != LessonCatalog.PracticeKey.C && isKeyComplete(entry, key));
        };
    }

    private boolean isKeyComplete(LessonCatalog.Lesson entry, LessonCatalog.PracticeKey key) {
        return progress.getBoolean(keyCompletionPreference(entry, key), false);
    }

    private static String keyCompletionPreference(LessonCatalog.Lesson entry, LessonCatalog.PracticeKey key) {
        return entry.id + ".completed." + key.name();
    }

    private String keyCompletionText(LessonCatalog.Lesson entry) {
        return entry.keys.stream()
                .map(key -> getString(isKeyComplete(entry, key) ? R.string.lesson_key_finished : R.string.lesson_key_pending,
                        key.label()))
                .collect(Collectors.joining(" · "));
    }

    private void buildPractice(LinearLayout root, LinearLayout content, boolean looping) {
        boolean compact = getResources().getConfiguration().screenHeightDp < 480;
        TextView title = text(lesson.title, compact ? 20 : 24, TEXT);
        title.setTypeface(null, Typeface.BOLD);
        add(content, title, 0);
        add(content, text(lesson.goal, 14, MUTED), 4);
        add(content, pair(exerciseButtons[0] = button("따라 하기", false),
                exerciseButtons[1] = button("바꿔 보기", false)), compact ? 8 : 12);
        for (int index = 0; index < exerciseButtons.length; index++) {
            final int selected = index;
            exerciseButtons[index].setOnClickListener(view -> {
                if (exerciseIndex != selected) {
                    exerciseIndex = selected;
                    if (lesson.comparison == null) resetRhythm();
                    updateExercise();
                }
            });
            sessionControls.add(exerciseButtons[index]);
        }
        if (lesson.comparison != null) {
            backingButtons[0] = button(getString(R.string.lesson_backing_a, lesson.comparison.originalLabel), false);
            backingButtons[1] = button(getString(R.string.lesson_backing_b, lesson.comparison.alternateLabel), false);
            add(content, pair(backingButtons[0], backingButtons[1]), 8);
            for (int index = 0; index < backingButtons.length; index++) {
                boolean alternate = index == 1;
                Button choice = backingButtons[index];
                choice.setOnClickListener(view -> {
                    if (alternateBacking != alternate) {
                        alternateBacking = alternate;
                        updateExercise();
                    }
                });
                sessionControls.add(choice);
            }
            backingPreview = text("", 15, TEXT);
            add(content, backingPreview, 6);
        }
        instruction = text("", 15, TEXT);
        add(content, instruction, 8);
        if (!lesson.keys.isEmpty()) {
            keyButton = button("", false);
            keyButton.setOnClickListener(view -> chooseKey());
            keyProgression = text("", 15, TEXT);
            keyProgression.setGravity(Gravity.CENTER);
            LinearLayout keyRow = pair(keyButton, keyProgression);
            keyRow.setGravity(Gravity.CENTER_VERTICAL);
            add(content, keyRow, 8);
            sessionControls.add(keyButton);
        }

        LinearLayout cue = column();
        cue.setPadding(dp(14), dp(compact ? 6 : 10), dp(14), dp(compact ? 6 : 10));
        cue.setBackground(surface(GREEN, 16));
        position = text("", 13, INK);
        chord = text("", compact ? 25 : 30, INK);
        chord.setTypeface(null, Typeface.BOLD);
        hint = text("", 15, INK);
        add(cue, position, 0);
        add(cue, chord, 2);
        add(cue, hint, 2);
        add(content, cue, compact ? 6 : 12);
        rangeButton = button("", false);
        rangeButton.setOnClickListener(view -> chooseRange());
        hintButton = button("", false);
        hintButton.setOnClickListener(view -> chooseHint());
        add(content, pair(rangeButton, hintButton), 8);

        if (exercise().rhythm != AudioRenderer.Rhythm.BASIC) {
            feelButton = button("", false);
            feelButton.setOnClickListener(view -> chooseFeel());
            clickButton = button("", false);
            clickButton.setOnClickListener(view -> chooseClickPattern());
            add(content, pair(feelButton, clickButton), 8);
            sessionControls.add(feelButton);
            sessionControls.add(clickButton);
        }

        LinearLayout tempoRow = new LinearLayout(this);
        tempoRow.setGravity(Gravity.CENTER_VERTICAL);
        slower = button("−", false);
        slower.setContentDescription("템포 4 BPM 낮추기");
        slower.setOnClickListener(view -> changeTempo(-4));
        faster = button("+", false);
        faster.setContentDescription("템포 4 BPM 높이기");
        faster.setOnClickListener(view -> changeTempo(4));
        tempoLabel = text("", 16, TEXT);
        tempoLabel.setGravity(Gravity.CENTER);
        tempoRow.addView(slower, new LinearLayout.LayoutParams(dp(48), -2));
        tempoRow.addView(tempoLabel, new LinearLayout.LayoutParams(0, -2, 1));
        tempoRow.addView(faster, new LinearLayout.LayoutParams(dp(48), -2));
        add(content, tempoRow, 8);
        repeat = new Switch(this);
        repeat.setText("반주 구간 반복");
        repeat.setTextColor(TEXT);
        repeat.setMinHeight(dp(48));
        repeat.setChecked(looping);
        add(content, repeat, 2);
        sessionControls.add(repeat);

        add(content, text(lesson.completion, 14, MUTED), 14);
        completionCheck = new CheckBox(this);
        completionCheck.setTextColor(TEXT);
        completionCheck.setTextSize(16);
        completionCheck.setMinHeight(dp(48));
        completionCheck.setOnClickListener(view -> {
            String preference = keyCompletionSummary == null ? lesson.id : keyCompletionPreference(lesson, practiceKey);
            progress.edit().putBoolean(preference, completionCheck.isChecked()).apply();
            if (keyCompletionSummary != null) keyCompletionSummary.setText(keyCompletionText(lesson));
        });
        add(content, completionCheck, 0);
        if (lesson.completionRule != LessonCatalog.CompletionRule.LESSON) {
            keyCompletionSummary = text("", 13, MUTED);
            add(content, keyCompletionSummary, 2);
        }

        LinearLayout transport = column();
        transport.setBackground(surface(PANEL, 0));
        transport.setPadding(dp(16), dp(8), dp(16), dp(10));
        if (!exercise().cues.isEmpty()) {
            timedHints = new LinearLayout(this);
            add(transport, timedHints, 0);
        }
        status = text(READY, 13, MUTED);
        add(transport, status, timedHints == null ? 0 : 6);
        tempoCheck = new CheckBox(this);
        tempoCheck.setTextColor(TEXT);
        tempoCheck.setTextSize(14);
        tempoCheck.setMinHeight(dp(48));
        tempoCheck.setOnClickListener(view -> queueTempoIncrease());
        add(transport, tempoCheck, 0);
        exampleButton = button("예시 듣기", false);
        exampleButton.setOnClickListener(view -> togglePlayback(Mode.EXAMPLE));
        practiceButton = button("반주에 맞춰 연주", true);
        practiceButton.setOnClickListener(view -> togglePlayback(Mode.PRACTICE));
        practiceButtons = pair(exampleButton, practiceButton);
        add(transport, practiceButtons, 6);
        recordButton = button(getString(R.string.lesson_record_chorus), false);
        recordButton.setOnClickListener(view -> toggleRecording());
        reviewButton = button(getString(R.string.lesson_review_take), false);
        reviewButton.setOnClickListener(view -> toggleReview());
        recordingButtons = pair(recordButton, reviewButton);
        add(transport, recordingButtons, 6);
        root.addView(transport);

        updateExercise();
        changeTempo(0);
    }

    private void updateExercise() {
        for (int index = 0; index < exerciseButtons.length; index++) {
            Button button = exerciseButtons[index];
            button.setSelected(index == exerciseIndex);
            style(button, index == exerciseIndex);
        }
        instruction.setText(exercise().instruction);
        MusicTheory.Progression chart = chart();
        int bars = chart.bars.size();
        if (backingPreview != null) {
            for (int index = 0; index < backingButtons.length; index++) {
                boolean selected = alternateBacking == (index == 1);
                backingButtons[index].setSelected(selected);
                style(backingButtons[index], selected);
            }
            backingPreview.setText(getString(R.string.lesson_backing_preview, lesson.comparison.keyLabel,
                    displayChordSymbols(chart.normalized().replace(" | ", " → "))));
        }
        if (keyButton != null) {
            keyButton.setText(getString(R.string.lesson_practice_key, practiceKey.label()));
            String preview = bars > LessonCatalog.BARS_PER_BLUES_SECTION
                    ? chart.bars.stream().map(MusicTheory.Bar::label).distinct().collect(Collectors.joining(" · "))
                    : chart.normalized().replace(" | ", " → ");
            keyProgression.setText(displayChordSymbols(preview));
        }
        rebuildNoteCards(chart);
        displayedBar = -1;
        setRange(Math.min(firstBar, bars - 1), Math.min(endBar, bars));
        updateRhythmLabels();
        updateCompletionCheck();
        updateControls();
    }

    private void updateCompletionCheck() {
        if (keyCompletionSummary == null) {
            completionCheck.setText(R.string.lesson_finished);
            completionCheck.setChecked(progress.getBoolean(lesson.id, false));
        } else {
            completionCheck.setText(getString(R.string.lesson_key_finished, practiceKey.label()));
            completionCheck.setChecked(isKeyComplete(lesson, practiceKey));
            keyCompletionSummary.setText(keyCompletionText(lesson));
        }
    }

    private void chooseRange() {
        int size = chart().bars.size();
        if (size > LessonCatalog.BARS_PER_BLUES_SECTION) {
            chooseGroupedRange(size);
            return;
        }
        List<String> labels = new ArrayList<>();
        List<int[]> ranges = new ArrayList<>();
        int selected = 0;
        for (int start = 0; start < size; start++) {
            for (int end = start + 1; end <= size; end++) {
                if (firstBar == start && endBar == end) selected = ranges.size();
                ranges.add(new int[]{start, end});
                labels.add(rangeLabel(start, end));
            }
        }
        new AlertDialog.Builder(this).setTitle("연습할 마디")
                .setSingleChoiceItems(labels.toArray(new String[0]), selected, (dialog, which) -> {
                    setRange(ranges.get(which)[0], ranges.get(which)[1]);
                    dialog.dismiss();
                }).setNegativeButton("취소", null).show();
    }

    private void chooseGroupedRange(int size) {
        int groupSize = LessonCatalog.BARS_PER_BLUES_SECTION;
        List<String> labels = new ArrayList<>();
        labels.add("전체 · " + rangeLabel(0, size));
        for (int start = 0; start < size; start += groupSize) {
            labels.add(rangeLabel(start, Math.min(size, start + groupSize)));
        }
        int custom = labels.size();
        labels.add("직접 선택");
        new AlertDialog.Builder(this).setTitle("연습할 마디")
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    if (which == custom) chooseCustomRange(size);
                    else if (which == 0) setRange(0, size);
                    else {
                        int start = (which - 1) * groupSize;
                        setRange(start, Math.min(size, start + groupSize));
                    }
                }).setNegativeButton("취소", null).show();
    }

    private void chooseCustomRange(int size) {
        new AlertDialog.Builder(this).setTitle("시작 마디")
                .setItems(barLabels(0, size), (dialog, start) -> new AlertDialog.Builder(this)
                        .setTitle("끝 마디")
                        .setItems(barLabels(start, size), (endDialog, offset) -> setRange(start, start + offset + 1))
                        .setNegativeButton("취소", null).show())
                .setNegativeButton("취소", null).show();
    }

    private static String[] barLabels(int first, int last) {
        String[] labels = new String[last - first];
        for (int i = 0; i < labels.length; i++) labels[i] = rangeLabel(first + i, first + i + 1);
        return labels;
    }

    private void setRange(int first, int end) {
        firstBar = first;
        endBar = Math.max(first + 1, end);
        showRange(firstBar, endBar);
        showReadyPosition();
        status.setText(READY);
    }

    private void showRange(int first, int end) {
        rangeButton.setText("구간 · " + rangeLabel(first, end));
        updateNoteCardRange(first, end);
    }

    private static String rangeLabel(int first, int end) {
        return (first + 1 == end ? Integer.toString(end) : (first + 1) + "–" + end) + "마디";
    }

    private void chooseKey() {
        String[] choices = new String[lesson.keys.size()];
        for (int i = 0; i < choices.length; i++) choices[i] = lesson.keys.get(i).label();
        new AlertDialog.Builder(this).setTitle("연습할 키")
                .setSingleChoiceItems(choices, lesson.keys.indexOf(practiceKey), (dialog, which) -> {
                    practiceKey = lesson.keys.get(which);
                    updateExercise();
                    dialog.dismiss();
                }).setNegativeButton("취소", null).show();
    }

    private void chooseHint() {
        new AlertDialog.Builder(this).setTitle("연주 힌트")
                .setSingleChoiceItems(HINT_MODES, hintMode, (dialog, which) -> {
                    hintMode = which;
                    updateHint();
                    dialog.dismiss();
                }).setNegativeButton("취소", null).show();
    }

    private void updateHint() {
        hintButton.setText("힌트 · " + HINT_MODES[hintMode]);
        boolean hasTimedHints = timedHints != null;
        if (hasTimedHints) timedHints.setVisibility(hintMode == 0 ? View.VISIBLE : View.GONE);
        hint.setVisibility(hintMode == 2 || (hasTimedHints && hintMode == 0) ? View.GONE : View.VISIBLE);
        if (hintMode == 0) {
            if (hasTimedHints) return;
            String label = chart().bars.size() > LessonCatalog.BARS_PER_BLUES_SECTION ? "연주 힌트  " : "목표음  ";
            hint.setText(label + exercise().targets.get(displayedBar).get(displayedChord));
        } else if (hintMode == 1) {
            hint.setText("구성음  " + chart().bars.get(displayedBar).chords.get(displayedChord).toneNames());
        }
    }

    private void rebuildNoteCards(MusicTheory.Progression chart) {
        if (timedHints == null) return;
        timedHints.removeAllViews();
        noteCards.clear();
        for (LessonCatalog.NoteCue cue : exercise().cues) {
            MusicTheory.Bar bar = chart.bars.get(cue.bar());
            double beat = cue.beat - cue.bar() * LessonCatalog.BEATS_PER_BAR;
            String symbol = displayChordSymbols(bar.atBeat(beat, LessonCatalog.BEATS_PER_BAR).symbol);
            String timing = lesson.comparison != null || chart.bars.size() > LessonCatalog.BARS_PER_BLUES_SECTION
                    ? getString(R.string.lesson_note_timing, cue.bar() + 1, cue.beatLabel()) : cue.beatLabel();
            TextView card = text(cue.role.label + " " + cue.pitch + "\n" + symbol + " · " + timing, 14, TEXT);
            card.setGravity(Gravity.CENTER);
            card.setMinHeight(dp(44));
            card.setPadding(dp(4), dp(5), dp(4), dp(5));
            card.setBackground(surface(NOTE_PANEL, 8));
            timedHints.addView(card, new LinearLayout.LayoutParams(0, -2, 1));
            noteCards.add(card);
        }
    }

    private void updateNoteCardRange(int first, int end) {
        boolean firstVisible = true;
        for (int index = 0; index < noteCards.size(); index++) {
            TextView card = noteCards.get(index);
            boolean inRange = exercise().cues.get(index).inRange(first, end);
            card.setVisibility(inRange ? View.VISIBLE : View.GONE);
            if (inRange) {
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) card.getLayoutParams();
                params.leftMargin = firstVisible ? 0 : dp(6);
                card.setLayoutParams(params);
                firstVisible = false;
            }
        }
    }

    private void updateActiveNoteCards(AudioRenderer timeline, long frames) {
        for (int index = 0; index < noteCards.size(); index++) {
            TextView card = noteCards.get(index);
            boolean active = timeline != null && exercise().cues.get(index).isActive(timeline, frames);
            if (card.isSelected() == active) continue;
            card.setSelected(active);
            card.setTextColor(active ? INK : TEXT);
            card.setBackground(surface(active ? GREEN : NOTE_PANEL, 8));
        }
    }

    private MusicTheory.Progression chart() { return lesson.progressionFor(exercise(), alternateBacking); }

    private LessonCatalog.Exercise exercise() { return lesson.exerciseFor(exerciseIndex, practiceKey); }

    private void resetRhythm() {
        feel = exercise().rhythm.feel;
        clickPattern = exercise().rhythm.click;
    }

    private void chooseFeel() {
        new AlertDialog.Builder(this).setTitle("8분음표 리듬")
                .setSingleChoiceItems(new String[]{"스트레이트", "스윙 (2:1)"}, feel.ordinal(), (dialog, which) -> {
                    feel = AudioRenderer.Feel.values()[which];
                    updateRhythmLabels();
                    status.setText(READY);
                    dialog.dismiss();
                }).setNegativeButton("취소", null).show();
    }

    private void chooseClickPattern() {
        new AlertDialog.Builder(this).setTitle("메트로놈 클릭")
                .setSingleChoiceItems(CLICK_MODES, clickPattern.ordinal(), (dialog, which) -> {
                    clickPattern = AudioRenderer.ClickPattern.values()[which];
                    updateRhythmLabels();
                    status.setText(READY);
                    dialog.dismiss();
                }).setNegativeButton("취소", null).show();
    }

    private void updateRhythmLabels() {
        if (feelButton == null) return;
        feelButton.setText(feel == AudioRenderer.Feel.SWING ? "리듬 · 스윙 (2:1)" : "리듬 · 스트레이트");
        clickButton.setText(getString(R.string.lesson_click_pattern, CLICK_MODES[clickPattern.ordinal()]));
    }

    private void changeTempo(int delta) {
        bpm = Math.min(MAX_BPM, Math.max(MIN_BPM, bpm + delta));
        tempoLabel.setText(getString(R.string.lesson_tempo, bpm));
        updateControls();
    }

    private void queueTempoIncrease() {
        if (loopingPractice != null && queuedTempo == null) queuedTempo = loopingPractice.queueIncrease(MAX_BPM);
        updateTempoCheck();
    }

    private void updateTempoCheck() {
        tempoCheck.setVisibility(loopingPractice == null ? View.GONE : View.VISIBLE);
        tempoCheck.setChecked(queuedTempo != null);
        if (queuedTempo != null) {
            tempoCheck.setText(getString(R.string.lesson_queued_tempo, queuedTempo.firstPass, queuedTempo.bpm));
        } else if (bpm + LoopingPractice.TEMPO_STEP > MAX_BPM) {
            tempoCheck.setText(R.string.lesson_tempo_limit);
        } else {
            tempoCheck.setText(R.string.lesson_raise_tempo);
        }
        enabled(tempoCheck, loopingPractice != null && displayedPass > 0 && queuedTempo == null
                && bpm + LoopingPractice.TEMPO_STEP <= MAX_BPM);
    }

    private void togglePlayback(Mode requested) {
        if (mode == requested) {
            player.stop();
            return;
        }
        if (mode != Mode.IDLE || recorder != null) return;
        boolean recording = requested == Mode.RECORD;
        MusicTheory.Progression progression = chart();
        int from = recording ? 0 : firstBar;
        int to = recording ? progression.bars.size() : endBar;
        LessonCatalog.Exercise exercise = exercise();
        AudioRenderer.Rhythm rhythm = new AudioRenderer.Rhythm(feel, clickPattern, exercise.rhythm.ride);
        boolean looping = requested == Mode.PRACTICE && repeat.isChecked();
        AudioRenderer session = new AudioRenderer(progression, bpm, LessonCatalog.BEATS_PER_BAR,
                looping, true, from, to, true,
                requested == Mode.EXAMPLE ? exercise.melody : Collections.emptyList(), rhythm);
        LoopingPractice practice = looping ? new LoopingPractice(bpm, session,
                fasterBpm -> new AudioRenderer(progression, fasterBpm, LessonCatalog.BEATS_PER_BAR,
                        true, true, from, to, false, Collections.emptyList(), rhythm)) : null;
        try {
            if (recording) recorder = ChorusRecorder.start(this, takeFile(), session, this::recordingFinished);
            if (practice == null) player.start(session);
            else player.start(practice::render);
        } catch (IOException | RuntimeException error) {
            if (recorder != null) recorder.cancel();
            updateControls();
            status.setText(recording ? getString(R.string.lesson_record_start_failed) : error.getMessage());
            return;
        }
        renderer = session;
        loopingPractice = practice;
        mode = requested;
        displayedBeat = Integer.MIN_VALUE;
        displayedPass = -1;
        if (recording) showRange(from, to);
        updateControls();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        showPlaybackPosition(0);
        handler.post(ticker);
    }

    private File takeFile() {
        String key = lesson.keys.isEmpty() ? (exercise().progression == null ? "" : "-alternate") : "-" + practiceKey.name();
        return new File(getFilesDir(), "recordings/" + lesson.id + key + ".wav");
    }

    private void toggleRecording() {
        if (mode == Mode.RECORD) {
            player.stop();
        } else if (mode == Mode.IDLE && recorder == null) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, RECORD_AUDIO_REQUEST);
            } else togglePlayback(Mode.RECORD);
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != RECORD_AUDIO_REQUEST || status == null || isFinishing() || isDestroyed()) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) togglePlayback(Mode.RECORD);
        else status.setText(R.string.lesson_microphone_needed);
    }

    private void toggleReview() {
        if (mode == Mode.REVIEW) {
            player.stop();
        } else if (mode == Mode.IDLE && recorder == null && takeFile().isFile()) {
            try {
                player.start(new WaveTake(takeFile()));
                mode = Mode.REVIEW;
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                status.setText(R.string.lesson_review_playing);
                updateControls();
            } catch (IllegalStateException error) {
                status.setText(error.getMessage());
            }
        }
    }

    private void recordingFinished(ChorusRecorder capture, boolean saved, String error) {
        if (recorder != capture) return;
        recorder = null;
        if (mode == Mode.RECORD) player.stop();
        if (isDestroyed()) return;
        updateControls();
        if (saved) status.setText(R.string.lesson_record_saved);
        else if (error != null) status.setText(error);
    }

    private void showPlaybackPosition(long frames) {
        AudioRenderer timeline = renderer;
        long localFrame = frames;
        long firstPass = 1;
        if (loopingPractice != null) {
            LoopingPractice.Segment segment = loopingPractice.segmentAt(frames);
            timeline = segment.renderer;
            localFrame = frames - segment.startFrame;
            firstPass = segment.firstPass;
            if (queuedTempo != null && segment == queuedTempo) {
                queuedTempo = null;
                changeTempo(segment.bpm - bpm);
            }
        }
        int beat = timeline.beatAt(localFrame);
        long pass = beat < 0 ? 0 : firstPass + timeline.passAt(localFrame) - 1;
        int beatsPerBar = LessonCatalog.BEATS_PER_BAR;
        int bar = (mode == Mode.RECORD ? 0 : firstBar) + Math.max(0, beat) / beatsPerBar;
        int chordCount = chart().bars.get(bar).chords.size();
        showCue(bar, timeline.chordIndexAt(localFrame, chordCount));
        updateActiveNoteCards(timeline, localFrame);
        if (mode == Mode.RECORD && beat >= 0 && recorder.needsAlignment()) {
            recorder.alignToDownbeat(player.timeOfFrame(timeline.countInFrames));
        }
        if (displayedBeat == beat && displayedPass == pass) return;
        boolean firstDownbeat = displayedPass <= 0 && pass > 0;
        displayedBeat = beat;
        displayedPass = pass;
        if (firstDownbeat) updateTempoCheck();
        if (beat < 0) {
            position.setText((beatsPerBar + beat + 1) + " / " + beatsPerBar + "박");
            status.setText("카운트인 · " + (beatsPerBar + beat + 1) + " / " + beatsPerBar);
        } else {
            position.setText(sectionPrefix(bar) + (bar + 1) + "마디 · " + (beat % beatsPerBar + 1) + " / " + beatsPerBar + "박");
            if (mode == Mode.RECORD) status.setText(R.string.lesson_record_playing);
            else status.setText(mode == Mode.EXAMPLE ? "예시 재생 중" : "반주 재생 중 · " + pass + "회차");
        }
    }

    private void showCue(int bar, int chordIndex) {
        if (displayedBar == bar && displayedChord == chordIndex) return;
        displayedBar = bar;
        displayedChord = chordIndex;
        chord.setText(displayChordSymbols(chart().bars.get(bar).chords.get(chordIndex).symbol));
        updateHint();
    }

    private static String displayChordSymbols(String symbols) {
        return symbols.replace('b', '♭').replace('#', '♯');
    }

    private String sectionPrefix(int bar) {
        int groupSize = LessonCatalog.BARS_PER_BLUES_SECTION;
        return chart().bars.size() > groupSize ? (bar / groupSize + 1) + "구간 · " : "";
    }

    private void showReadyPosition() {
        position.setText(sectionPrefix(firstBar) + (firstBar + 1) + "마디부터");
        showCue(firstBar, 0);
        updateActiveNoteCards(null, 0);
    }

    private void playbackStopped(boolean completed, String error) {
        Mode stopped = mode;
        mode = Mode.IDLE;
        renderer = null;
        loopingPractice = null;
        queuedTempo = null;
        handler.removeCallbacks(ticker);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (stopped == Mode.RECORD) {
            showRange(firstBar, endBar);
            if (recorder != null) {
                if (completed && error == null) recorder.finish();
                else recorder.cancel();
            }
        }
        showReadyPosition();
        updateControls();
        if (error != null) status.setText(error);
        else if (stopped == Mode.RECORD) status.setText(completed ? R.string.lesson_record_saving : R.string.lesson_record_cancelled);
        else if (stopped == Mode.REVIEW) status.setText(completed ? R.string.lesson_review_finished : R.string.lesson_review_stopped);
        else if (!completed) status.setText(READY);
        else status.setText(stopped == Mode.EXAMPLE ? "예시를 다 들었어요. 이제 반주에 맞춰 연주해 보세요." : "반주가 끝났어요.");
    }

    private void updateControls() {
        boolean idle = mode == Mode.IDLE && recorder == null;
        boolean example = mode == Mode.EXAMPLE;
        boolean practice = mode == Mode.PRACTICE;
        boolean recording = mode == Mode.RECORD;
        boolean reviewing = mode == Mode.REVIEW;
        for (View control : sessionControls) enabled(control, idle);
        enabled(rangeButton, idle && chart().bars.size() > 1);
        enabled(slower, idle && bpm > MIN_BPM);
        enabled(faster, idle && bpm < MAX_BPM);
        practiceButtons.setVisibility(idle || example || practice ? View.VISIBLE : View.GONE);
        recordingButtons.setVisibility(example || practice ? View.GONE : View.VISIBLE);
        enabled(exampleButton, idle || example);
        enabled(practiceButton, idle || practice);
        enabled(recordButton, idle || recording);
        enabled(reviewButton, reviewing || (idle && takeFile().isFile()));
        style(exampleButton, example);
        style(practiceButton, idle || practice);
        style(recordButton, recording);
        style(reviewButton, reviewing);
        exampleButton.setText(example ? "예시 정지" : "예시 듣기");
        practiceButton.setText(practice ? "반주 정지" : "반주에 맞춰 연주");
        recordButton.setText(recording ? R.string.lesson_record_cancel : R.string.lesson_record_chorus);
        reviewButton.setText(reviewing ? R.string.lesson_review_stop : R.string.lesson_review_take);
        updateTempoCheck();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (lesson == null) return;
        state.putInt("bpm", bpm);
        state.putInt("firstBar", firstBar);
        state.putInt("endBar", endBar);
        state.putInt("exercise", exerciseIndex);
        if (lesson.comparison != null) state.putBoolean("alternateBacking", alternateBacking);
        if (!lesson.keys.isEmpty()) state.putInt("key", lesson.keys.indexOf(practiceKey));
        state.putInt("hint", hintMode);
        state.putBoolean("swing", feel == AudioRenderer.Feel.SWING);
        state.putString("clickPattern", clickPattern.name());
        state.putBoolean("repeat", repeat.isChecked());
    }

    @Override protected void onStart() {
        super.onStart();
        if (player == null) return;
        IntentFilter filter = new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(noisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(noisyReceiver, filter);
    }

    @Override protected void onPause() {
        if (player != null) player.stop();
        super.onPause();
    }

    @Override protected void onStop() {
        if (player != null) unregisterReceiver(noisyReceiver);
        super.onStop();
    }

    private void enabled(View control, boolean enabled) {
        control.setEnabled(enabled);
        control.setAlpha(enabled ? 1f : .45f);
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private LinearLayout pair(View first, View second) {
        LinearLayout row = new LinearLayout(this);
        row.addView(first, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, -2, 1);
        right.leftMargin = dp(8);
        row.addView(second, right);
        return row;
    }

    private TextView text(String value, int sp, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(sp);
        view.setIncludeFontPadding(false);
        return view;
    }

    private Button button(String title, boolean primary) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(title);
        button.setTextSize(14);
        button.setPadding(dp(8), 0, dp(8), 0);
        button.setMinimumHeight(dp(48));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        style(button, primary);
        return button;
    }

    private void style(Button button, boolean primary) {
        GradientDrawable background = surface(primary ? GREEN : PANEL, 12);
        if (!primary) background.setStroke(dp(1), Color.rgb(61, 77, 64));
        button.setBackground(background);
        button.setTextColor(primary ? INK : TEXT);
    }

    private GradientDrawable surface(int fill, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(top);
        parent.addView(child, params);
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
