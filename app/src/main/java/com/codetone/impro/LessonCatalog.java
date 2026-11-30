package com.codetone.impro;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.codetone.impro.AudioRenderer.ClickPattern.BACKBEAT;
import static com.codetone.impro.AudioRenderer.ClickPattern.EVERY_BEAT;
import static com.codetone.impro.AudioRenderer.ClickPattern.SECOND_BEAT;
import static com.codetone.impro.AudioRenderer.Feel.STRAIGHT;
import static com.codetone.impro.AudioRenderer.Feel.SWING;

/** Built-in lessons and their practice exercises. */
final class LessonCatalog {
    static final int BEATS_PER_BAR = 4;
    static final int BARS_PER_BLUES_SECTION = 4;
    static final int INTRODUCTORY_LESSONS = 8;
    static final int INTERMEDIATE_END = 16;
    private static final AudioRenderer.MelodyNote[] LISTENING_PHRASE = {
            note(.5, .5, 77), note(1, .5, 76), note(2, 1, 74),
            note(4.5, .5, 77), note(5, .5, 74), note(6, 1, 71),
            note(8, 2, 72)
    };
    private static final AudioRenderer.MelodyNote[] TWO_NOTE_EIGHTHS = {
            note(0, .5, 72), note(.5, .5, 76), note(1, .5, 72), note(1.5, .5, 76),
            note(2, .5, 72), note(2.5, .5, 76), note(3, .5, 72), note(3.5, .5, 76)
    };
    private static final AudioRenderer.MelodyNote[] SWING_BLUES_PHRASE = {
            note(0, .5, 72), note(.5, .5, 75), note(2, 1, 79),
            note(8, .5, 72), note(8.5, .5, 75), note(10, 1, 79),
            note(16, .5, 72), note(16.5, .5, 75), note(18, 1, 79),
            note(24, .5, 72), note(24.5, .5, 75), note(26, 1, 79),
            note(32, .5, 79), note(32.5, .5, 75), note(34, 1, 72), note(40, 1, 72)
    };
    private static final String[] SWING_BLUES_HINTS = {
            "첫 구간 · C–E♭–G", "한 마디 쉬기", "질문을 한 번 더", "둘째 구간 준비",
            "둘째 구간 · C–E♭–G", "한 마디 쉬기", "질문을 한 번 더", "마지막 구간 준비",
            "마지막 구간 · G–E♭–C", "한 마디 쉬기", "짧게 마무리", "첫 마디로 돌아가기"
    };
    private static final String[] SWING_GUIDE_TONES = {"F · 3음", "F · 7음", "E · 3음", "E · 3음"};
    static final List<Lesson> ALL = Collections.unmodifiableList(Arrays.asList(
            new Lesson("one-note", "한 음으로 박자 타기",
                    "같은 음으로 연주하는 박과 쉬는 박을 구분합니다.", 60, "Cmaj7",
                    exercise("1박과 3박에만 한 음씩 연주하세요. 다른 박에는 소리를 내지 않고 박을 셉니다.",
                            new String[]{"C · 1박과 3박"}, note(0, 1, 72), note(2, 1, 72)),
                    exercise("이번에는 2박과 4박에 들어가세요. 첫 박을 쉬어도 숫자는 계속 셉니다.",
                            new String[]{"C · 2박과 4박"}, note(1, 1, 72), note(3, 1, 72)),
                    "각 리듬을 4마디씩 두 번 연주하면서, 쉬는 박에도 박자를 유지했나요?"),
            new Lesson("question-answer", "두 음으로 질문과 대답",
                    "한 마디씩 주고받으며 짧은 프레이즈를 만듭니다.", 60, "Cmaj7 | Cmaj7",
                    exercise("첫 마디의 질문과 둘째 마디의 대답을 듣고 따라 하세요. 두 마디의 끝음에 귀를 기울입니다.",
                            new String[]{"질문 · C → E", "대답 · E → C"},
                            note(0, 1, 72), note(2, 1, 76), note(4, 1, 76), note(6, 1, 72)),
                    exercise("질문을 그대로 두고, 대답이 들어오는 박을 바꿔 보세요. 예시는 대답을 2박에서 시작합니다.",
                            new String[]{"질문 · C → E", "대답 · E → C"},
                            note(0, 1, 72), note(2, 1, 76), note(5, 1, 76), note(7, 1, 72)),
                    "질문과 대답을 두 번 이어 연주하고, 대답의 끝음이나 시작 박을 바꿨나요?"),
            new Lesson("chord-targets", "코드가 바뀔 때 목표음 찾기",
                    "다음 코드의 첫 박에 그 코드에 속하는 음으로 들어갑니다.", 64, "Cmaj7 | Am7 | Dm7 | G7",
                    exercise("각 마디 첫 박에 코드의 루트음을 연주하세요. 나머지 박은 다음 코드를 듣고 준비합니다.",
                            new String[]{"C · 루트", "A · 루트", "D · 루트", "G · 루트"},
                            note(0, 2, 72), note(4, 2, 69), note(8, 2, 74), note(12, 2, 67)),
                    exercise("이번에는 루트음 대신 각 코드의 3음을 첫 박에 연주합니다.",
                            new String[]{"E · 3음", "C · 3음", "F · 3음", "B · 3음"},
                            note(0, 2, 76), note(4, 2, 72), note(8, 2, 77), note(12, 2, 71)),
                    "루트음과 3음으로 각각 두 바퀴를 돌며, 마디 첫 박에 맞춰 들어갔나요?"),
            new Lesson("guide-tones", "ii–V–I를 가까운 음으로 연결하기",
                    "Dm7의 3음과 G7의 7음을 이어 듣고 Cmaj7의 3음으로 해결합니다.", 66,
                    "Dm7 | G7 | Cmaj7 | Cmaj7",
                    exercise("첫 두 마디에서 같은 음을 연주하고, 셋째 마디 첫 박에 반음 내려가세요.",
                            new String[]{"F · 3음", "F · 7음", "E · 3음", "E · 3음"},
                            note(0, 3, 77), note(4, 3, 77), note(8, 3, 76), note(12, 3, 76)),
                    exercise("마디 첫 박의 목표음을 유지하면서 중간에 짧은 음이나 쉼을 넣어 보세요.",
                            new String[]{"F · 3음", "F · 7음", "E · 3음", "E · 3음"},
                            note(0, 1, 77), note(2, .5, 74), note(4, 1, 77), note(6, .5, 74),
                            note(8, 2, 76), note(12, 1, 76), note(14, 1, 72)),
                    "목표음 힌트를 숨긴 뒤 두 바퀴를 연주하면서, G7에서 Cmaj7으로 갈 때 반음 내려갔나요?"),
            new Lesson("half-bar-changes", "한 마디 안에서 코드 바꾸기",
                    "첫 마디의 Dm7과 G7을 각각 2박씩 듣고 다음 마디의 Cmaj7으로 연결합니다.", 64,
                    "Dm7 G7 | Cmaj7",
                    exercise("첫 마디 1박과 3박, 다음 마디 1박에 한 음씩 연주하세요. 코드가 바뀌어도 박을 계속 셉니다.",
                            new String[][]{{"C · 1박", "B · 3박"}, {"C · 1박"}},
                            note(0, 2, 72), note(2, 2, 71), note(4, 2, 72)),
                    exercise("첫 마디 3박에 같은 음을 한 번 더 연주하세요. 다음 마디 첫 박에 반음 내려갑니다.",
                            new String[][]{{"F · 1박", "F · 3박"}, {"E · 1박"}},
                            note(0, 1, 77), note(2, 1, 77), note(4, 2, 76)),
                    "두 과제에서 첫 마디의 3박과 다음 마디의 1박을 놓치지 않고 두 바퀴 연주했나요?"),
            new Lesson("blues-form", "12마디 블루스의 세 구간",
                    "4마디씩 세 구간으로 듣고, 시작·전환·복귀 지점을 찾습니다.", 72, MusicTheory.C_BLUES,
                    exercise("반주를 한 바퀴 듣고 1·5·9마디의 시작을 손뼉으로 짚으세요. 예시에서는 그 첫 박에만 음이 나옵니다.",
                            new String[]{"첫 구간 시작 · C", "박을 세기", "박을 세기", "다음 구간 준비",
                                    "둘째 구간 시작 · F", "박을 세기", "박을 세기", "다음 구간 준비",
                                    "마지막 구간 시작 · G", "박을 세기", "박을 세기", "첫 마디로 돌아가기"},
                            note(0, 1, 72), note(16, 1, 77), note(32, 1, 79)),
                    exercise("첫 구간에 두세 음으로 질문을 만들고, 둘째 구간에서 반복하세요. 마지막 구간에서는 리듬이나 끝음을 바꿔 대답합니다.",
                            new String[]{"질문 · C, E♭, G", "쉼", "질문을 한 번 더", "쉼",
                                    "질문 반복 · C, E♭, G", "쉼", "질문을 한 번 더", "쉼",
                                    "대답 · G, E♭, C", "쉼", "C로 마무리", "첫 마디로 돌아가기"},
                            note(0, 1, 72), note(1, .5, 75), note(2, 1, 79),
                            note(8, 1, 72), note(9, .5, 75), note(10, 1, 79),
                            note(16, 1, 72), note(17, .5, 75), note(18, 1, 79),
                            note(24, 1, 72), note(25, .5, 75), note(26, 1, 79),
                            note(32, 1, 79), note(33.5, .5, 75), note(34, 1, 72), note(40, 2, 72)),
                    "화면을 계속 보지 않고도 5·9마디를 짚고, 끝에서 다시 1마디로 돌아왔나요?"),
            new Lesson("phrase-by-ear", "들은 프레이즈를 다른 키로",
                    "짧은 예시를 듣고 리듬과 음을 따라 한 뒤 끝음이나 시작 박을 바꿔 봅니다.", 68,
                    "Dm7 | G7 | Cmaj7 | Cmaj7",
                    exercise("힌트를 숨기고 예시를 들으세요. 먼저 리듬을 손뼉으로 따라 하고, 다음에는 악기나 목소리로 음을 찾아봅니다.",
                            new String[]{"F → E → D", "F → D → B", "C로 마무리", "한 마디 쉬기"}, LISTENING_PHRASE),
                    inKey("Gm7 | C7 | Fmaj7 | Fmaj7",
                            "같은 프레이즈를 F장조에서 듣고 따라 하세요. 익숙해지면 시작 박이나 마지막 음을 바꿔 봅니다.",
                            new String[]{"B♭ → A → G", "B♭ → G → E", "F로 마무리", "한 마디 쉬기"},
                            transpose(LISTENING_PHRASE, 5)),
                    "C장조와 F장조에서 프레이즈를 흉내 낸 뒤, 시작 박이나 마지막 음을 바꿔 봤나요?"),
            new Lesson("blues-chorus", "블루스 한 코러스 솔로",
                    "12마디 동안 모티브를 반복하고 변형하며, 쉼을 넣고 한 코러스를 마칩니다.", 76, MusicTheory.C_BLUES, false,
                    exercise("예시를 듣고 첫 4마디의 모티브를 따라 하세요. 둘째 구간에서는 끝음을 바꾸고, 마지막 구간에서는 쉼을 들으세요.",
                            new String[]{"모티브 · C, E♭, G", "한 마디 쉬기", "모티브를 다시", "쉼",
                                    "끝음 바꾸기 · A", "쉼", "원래 모티브", "쉼",
                                    "G에서 대답 시작", "한 마디 쉬기", "C로 마무리", "다음 첫 마디 준비"},
                            note(0, 1, 72), note(1.5, .5, 75), note(2, 1, 79),
                            note(8, 1, 72), note(9.5, .5, 75), note(10, 1, 79),
                            note(16, 1, 72), note(17.5, .5, 75), note(18, 1, 81),
                            note(24, 1, 72), note(25.5, .5, 75), note(26, 1, 79),
                            note(32, 1, 79), note(34, 1, 75), note(40, 2, 72), note(46, 1, 71)),
                    exercise("전체 구간에서 힌트를 숨기고 자신만의 솔로를 연주하세요. 예시처럼 모티브를 한 번 바꾸고, 한 마디 이상은 의도적으로 쉽니다.",
                            new String[]{"짧은 모티브 만들기", "쉼", "모티브를 다시", "다음 구간 준비",
                                    "시작 박 바꾸기", "쉼", "짧게 대답하기", "한 마디 쉬기",
                                    "마지막 구간 시작", "쉼", "끝음 정하기", "박을 유지하며 마치기"},
                            note(.5, .5, 79), note(1, 1, 75), note(3, .5, 72),
                            note(8.5, .5, 79), note(9, 1, 75), note(11, .5, 72), note(14, 1, 72),
                            note(17, 1, 79), note(18, 1, 75), note(19.5, .5, 72), note(24, 2, 72),
                            note(32, 1, 79), note(34, .5, 75), note(35, .5, 72), note(40, 2, 72)),
                    "12마디 동안 박을 유지하고 모티브를 한 번 변형했나요? 한 마디 이상 쉬고, 다음 첫 마디가 어디인지 짚었나요?"),
            new Lesson("swing-comparison", "스트레이트와 스윙 듣기",
                    "같은 음과 템포에서 8분음표 두 번째 음이 들어오는 위치를 비교합니다.", 76, "Cmaj7",
                    rhythmExercise(STRAIGHT, EVERY_BEAT,
                            "스트레이트 예시를 듣고 한 박을 반씩 나누어 따라 연주하세요. 첫 음은 메트로놈과 함께 들어갑니다.",
                            new String[]{"C–E · 두 음을 균등하게"}, TWO_NOTE_EIGHTHS),
                    rhythmExercise(SWING, EVERY_BEAT,
                            "같은 예시를 2:1 스윙으로 들어 보세요. 같은 BPM에서 두 번째 음만 더 늦게 들어오는 차이를 손뼉과 악기로 따라 합니다.",
                            new String[]{"C–E · 두 번째 음을 늦게"}, TWO_NOTE_EIGHTHS),
                    "스트레이트와 스윙의 차이를 듣고, 스윙으로 네 마디를 이어 연주하며 매 박 첫 음을 맞췄나요?"),
            new Lesson("swing-backbeat", "2·4박을 느끼며 스윙하기",
                    "12마디 블루스에서 2·4박을 느끼고, 쉬는 동안에도 마디를 셉니다.", 80, MusicTheory.C_BLUES,
                    rhythmExercise(SWING, EVERY_BEAT,
                            "매 박 클릭과 함께 예시를 듣고 짧은 모티브를 연주하세요. 한 마디를 쉬어도 박을 계속 셉니다.",
                            SWING_BLUES_HINTS, SWING_BLUES_PHRASE),
                    rhythmExercise(SWING, BACKBEAT,
                            "클릭이 나오는 곳을 2박과 4박으로 세세요. 같은 모티브를 연주하고, 5·9·다음 1마디를 짚습니다.",
                            SWING_BLUES_HINTS, SWING_BLUES_PHRASE),
                    "2·4박 클릭만 들으면서 쉬는 마디를 지나 5·9·다음 1마디에 제때 들어갔나요?"),
            new Lesson("swing-guide-tones", "스윙 위에서 코드 전환 맞추기",
                    "ii–V–I에서 목표음에 맞춰 들어가고, 그 사이에 스윙 8분음표를 넣습니다.", 80,
                    "Dm7 | G7 | Cmaj7 | Cmaj7",
                    rhythmExercise(SWING, EVERY_BEAT,
                            "코드마다 첫 박에 한 음씩 연주하세요. 첫 두 마디는 같은 음을, 셋째 마디에서는 반음 아래 음을 연주합니다.",
                            SWING_GUIDE_TONES, note(0, 3, 77), note(4, 3, 77), note(8, 3, 76), note(12, 3, 76)),
                    rhythmExercise(SWING, EVERY_BEAT,
                            "마디 중간에 스윙 8분음표 두 개를 더해 보세요. 셋째 마디의 첫 박은 그대로 유지합니다.",
                            SWING_GUIDE_TONES, note(0, 1, 77), note(2, .5, 74), note(2.5, .5, 76),
                            note(4, 1, 77), note(6, .5, 74), note(6.5, .5, 71),
                            note(8, 2, 76), note(12, 2, 76)),
                    "8분음표를 넣어도 Cmaj7 첫 박에 E를 늦지 않게 두 번 연주했나요?"),
            new Lesson("half-step-approach", "반음 하나로 목표음에 접근하기",
                    "G7의 마지막 8분음표에서 Cmaj7 첫 박의 목표음으로 이어 갑니다.", 72, "G7 | Cmaj7",
                    approachExercise("반주에서 먼저 둘째 마디 첫 박의 도착음만 연주하세요. 그다음 첫 마디 4&에 아래 반음을 넣고 같은 박에 도착합니다.",
                            Collections.emptyList(), approach(3.5, 75, "D♯"), arrival()),
                    approachExercise("이번에는 첫 마디 4&에 위 반음에서 내려오세요. 접근음이 바뀌어도 도착음은 둘째 마디 첫 박에 놓습니다.",
                            Collections.emptyList(), approach(3.5, 77, "F"), arrival()),
                    "아래와 위에서 각각 두 번 접근하면서도 둘째 마디 첫 박에 도착했나요?"),
            new Lesson("enclosure", "위아래에서 목표음 감싸기",
                    "목표음의 위 반음과 아래 반음을 차례로 들은 뒤 목표음에 도착합니다.", 72, "G7 | Cmaj7",
                    approachExercise("첫 마디 4박에 위 반음, 4&에 아래 반음, 둘째 마디 1박에 목표음을 연주합니다. 세 음이 한 프레이즈로 들리는지 확인하세요.",
                            Collections.emptyList(), approach(3, 77, "F"), approach(3.5, 75, "D♯"), arrival()),
                    approachExercise("첫 마디 앞부분의 리듬을 직접 바꿔 보세요. 끝의 세 음과 도착 박은 유지합니다.",
                            Arrays.asList(note(.5, .5, 74), note(1, 1, 71)),
                            approach(3, 77, "F"), approach(3.5, 75, "D♯"), arrival()),
                    "프레이즈 앞부분을 바꾼 뒤에도 두 접근음을 지나 둘째 마디 첫 박에 도착했나요?"),
            transpositionLesson(),
            phraseCreationLesson(),
            bluesInTwoKeysLesson(),
            sparseBluesClickLesson(),
            acrossBarLineLesson(),
            minorResolutionLesson(),
            secondaryDominantLesson(),
            tritoneSubstitutionLesson()
    ));

    private LessonCatalog() {}

    static Lesson find(String id) {
        for (Lesson lesson : ALL) if (lesson.id.equals(id)) return lesson;
        return null;
    }

    private static AudioRenderer.MelodyNote note(double beat, double length, int midi) {
        return new AudioRenderer.MelodyNote(beat, length, midi);
    }

    private static Exercise exercise(String instruction, String[] targets, AudioRenderer.MelodyNote... melody) {
        return inKey(null, instruction, targets, melody);
    }

    private static Exercise inKey(String progression, String instruction, String[] targets, AudioRenderer.MelodyNote... melody) {
        return exercise(progression, instruction, singleTargets(targets), AudioRenderer.Rhythm.BASIC, melody);
    }

    private static Exercise rhythmExercise(AudioRenderer.Feel feel, AudioRenderer.ClickPattern click, String instruction,
            String[] targets, AudioRenderer.MelodyNote... melody) {
        return exercise(null, instruction, singleTargets(targets), new AudioRenderer.Rhythm(feel, click, true), melody);
    }

    private static Exercise approachExercise(String instruction, List<AudioRenderer.MelodyNote> opening, NoteCue... cues) {
        return approachExercise(null, instruction, opening, cues);
    }

    private static Lesson transpositionLesson() {
        AudioRenderer.MelodyNote[] followOpening = {note(0, 2, 77), note(4, 2, 77)};
        AudioRenderer.MelodyNote[] varyOpening = {note(1, .5, 77), note(1.5, .5, 74), note(5, 1, 77)};
        NoteCue approach = approach(7.5, 75, "D♯");
        NoteCue arrival = new NoteCue(note(8, 2, 76), "E", CueRole.ARRIVAL);
        Map<PracticeKey, List<Exercise>> exercises = new EnumMap<>(PracticeKey.class);
        for (PracticeKey key : PracticeKey.values()) {
            MusicTheory.Progression chart = iiVI(key);
            exercises.put(key, Collections.unmodifiableList(Arrays.asList(
                    transposedExercise(key, chart,
                            "C에서 듣고 따라 한 뒤 F와 B♭으로 옮기세요. V7의 4&에 아래 반음을 넣고, Imaj7 첫 박에 3음으로 도착합니다.",
                            followOpening, approach, arrival),
                    transposedExercise(key, chart,
                            "다른 키를 골라 ii–V의 앞부분 리듬을 바꿔 보세요. 익숙해지면 힌트를 숨기고 같은 박에 도착합니다.",
                            varyOpening, approach, arrival))));
        }
        return keyedLesson("transpose-ii-v-i", "같은 연결을 C·F·B♭으로 옮기기",
                "ii–V–I의 마지막 두 음을 다른 조에서도 같은 박에 맞춰 연주합니다.", 72, true,
                "C·F·B♭에서 각각 Imaj7의 3음을 찾고, 아래 반음에서 첫 박으로 이어 연주했나요?",
                CompletionRule.LESSON, exercises);
    }

    private static Lesson phraseCreationLesson() {
        AudioRenderer.MelodyNote[] firstPhrase = {
                note(0, .5, 77), note(.5, .5, 76), note(1, 1, 74), note(4.5, .5, 74), note(5, 1, 71)
        };
        AudioRenderer.MelodyNote[] secondPhrase = {
                note(1.5, .5, 77), note(2, 1, 74), note(5, .5, 71), note(6, 1, 74)
        };
        NoteCue arrival = new NoteCue(note(8, 2, 76), "E", CueRole.ARRIVAL);
        Map<PracticeKey, List<Exercise>> exercises = new EnumMap<>(PracticeKey.class);
        for (PracticeKey key : Arrays.asList(PracticeKey.F, PracticeKey.B_FLAT)) {
            MusicTheory.Progression chart = iiVI(key);
            exercises.put(key, Collections.unmodifiableList(Arrays.asList(
                    transposedExercise(key, chart,
                            "Imaj7 첫 박에 놓을 목표음 하나를 정하세요. 카드의 3음으로 시작해도 됩니다. 반주 위에서 ii–V에 넣을 음과 쉼을 직접 골라 짧은 프레이즈를 만드세요.",
                            firstPhrase, arrival),
                    transposedExercise(key, chart,
                            "같은 키와 목표음을 유지하고, 시작 박이나 음의 개수를 바꿔 두 번째 프레이즈를 만드세요. 두 프레이즈 모두 셋째 마디 첫 박에 도착하세요.",
                            secondPhrase, arrival))));
        }
        return keyedLesson("create-ii-v-i-phrase", "새 키에서 내 프레이즈 만들기",
                "F 또는 B♭의 ii–V–I에서 같은 목표음에 닿는 두 프레이즈를 만듭니다.", 72, true,
                "이 키에서 서로 다른 두 프레이즈를 만들고, 둘 다 같은 목표음에 맞춰 첫 박에 도착했나요?",
                CompletionRule.ANY_KEY, exercises);
    }

    private static Lesson bluesInTwoKeysLesson() {
        AudioRenderer.MelodyNote[] follow = {
                note(0, 1, 72), note(1.5, .5, 75), note(2, 1, 79),
                note(16, 1, 72), note(17.5, .5, 75), note(18, 1, 79),
                note(24, 1, 72), note(25.5, .5, 75), note(26, 1, 81),
                note(40, 2, 72), note(46, 1, 71)
        };
        AudioRenderer.MelodyNote[] vary = {
                note(.5, .5, 72), note(1, 1, 75), note(3, .5, 79),
                note(16.5, .5, 72), note(17, 1, 75), note(19, .5, 79),
                note(24.5, .5, 72), note(25, 1, 75), note(26, .5, 81),
                note(41, 1, 75), note(42, 1, 72), note(46, 1, 71)
        };
        int ninthBar = 8 * BEATS_PER_BAR;
        NoteCue approach = approach(ninthBar - .5, 70, "A♯");
        NoteCue arrival = new NoteCue(note(ninthBar, 2, 71), "B", CueRole.ARRIVAL);
        Map<PracticeKey, List<Exercise>> exercises = new EnumMap<>(PracticeKey.class);
        for (PracticeKey key : PracticeKey.values()) {
            MusicTheory.Progression chart = MusicTheory.parse(
                    MusicTheory.blues(key.tonic, key.transposePitch("F"), key.transposePitch("G")));
            exercises.put(key, Collections.unmodifiableList(Arrays.asList(
                    transposedExercise(key, chart,
                            "먼저 C에서 12마디를 연주하세요. 짧은 모티브를 1·5마디에 반복하고 한 번 변형합니다. 한 마디를 의도적으로 쉬고, 8마디 4&의 반음에서 9마디 첫 박으로 이어 보세요.",
                            follow, approach, arrival),
                    transposedExercise(key, chart,
                            "F 또는 B♭으로 바꿔 한 코러스를 연주하세요. 모티브 반복·변형, 반음 접근 한 번, 한 마디 쉼을 넣으세요. 끝난 뒤 박·목표음·프레이즈 중 다음에 고칠 한 가지를 정합니다.",
                            vary, approach, arrival))));
        }
        return keyedLesson("blues-in-two-keys", "두 키에서 블루스 한 코러스씩",
                "C 블루스 한 코러스를 연주하고, F 또는 B♭에서 12마디를 다시 연주합니다.", 76, false,
                "12마디를 끝까지 유지했나요? C와 함께 F·B♭ 중 한 키를 체크하면 레슨이 완료됩니다.",
                CompletionRule.C_AND_ANOTHER_KEY, exercises);
    }

    private static Lesson sparseBluesClickLesson() {
        AudioRenderer.MelodyNote[] phrase = transpose(SWING_BLUES_PHRASE, 5);
        String[] targets = {
                "첫 구간 · F–A♭–C", "박을 계속 세기", "모티브를 한 번 더", "한 마디 쉬기",
                "첫 박에 F", "박을 계속 세기", "모티브를 한 번 더", "한 마디 쉬기",
                "첫 박에 C", "박을 계속 세기", "F로 마무리", "코러스 끝을 세기"
        };
        return new Lesson("sparse-blues-click", "클릭이 줄어도 박 유지하기",
                "F 블루스에서 클릭을 줄이고, 한 마디를 쉰 뒤 첫 박에 다시 들어갑니다.",
                76, MusicTheory.blues("F", "B♭", "C"), false,
                rhythmExercise(SWING, BACKBEAT,
                        "2·4박 클릭으로 12마디를 연주하세요. 4·8마디를 통째로 쉬면서도 박을 세고, 5·9마디 첫 박에 다시 들어옵니다.",
                        targets, phrase),
                rhythmExercise(SWING, SECOND_BEAT,
                        "같은 템포에서 마디마다 2박만 들립니다. 4·8마디를 쉬고 5·9마디 첫 박에 들어오는 연습을 반복하세요.",
                        targets, phrase),
                "2박 클릭으로 연주해도 쉰 뒤 5·9마디 첫 박에 들어오고, 12마디의 끝을 짚었나요?");
    }

    private static Lesson acrossBarLineLesson() {
        AudioRenderer.MelodyNote firstBeat = note(4, 2, 76);
        AudioRenderer.MelodyNote held = note(3.5, 1.5, 79);
        AudioRenderer.MelodyNote secondBeat = note(5, 2, 76);
        return new Lesson("across-bar-line", "당김음으로 마디선 넘기기",
                "G7의 4&에서 시작한 음을 Cmaj7 첫 박 너머까지 이어서 2박에 해결합니다.", 72, "G7 | Cmaj7",
                timedExercise(null, "먼저 G7을 듣고, Cmaj7으로 바뀌는 첫 박에 E를 연주하세요.",
                        Collections.singletonList(firstBeat), new NoteCue(firstBeat, "E", CueRole.ARRIVAL)),
                timedExercise(null, "G7의 4&에서 G를 시작하세요. Cmaj7 첫 박에서도 같은 음을 이어서 내고, 2박에 E로 옮기세요.",
                        Arrays.asList(held, secondBeat),
                        new NoteCue(held, "G", CueRole.START, 3.5, 4),
                        new NoteCue(held, "G", CueRole.HOLD, 4, 5),
                        new NoteCue(secondBeat, "E", CueRole.ARRIVAL)),
                "같은 템포에서 두 버전을 연주하고, 녹음에서 E가 1박과 2박에 들어오는 차이를 구분했나요?");
    }

    private static Lesson minorResolutionLesson() {
        return new Lesson("minor-resolution", "단조 ii–V–i에서 해결하기",
                "C단조에서 두 가지 해결음을 익히고 G7과 G7♭9를 비교합니다.", 72,
                new BackingComparison("C단조", "G7", "Dm7♭5 | G7 | Cm7", "G7♭9", "Dm7♭5 | G7♭9 | Cm7"),
                approachExercise("첫 두 코드에서 F를 연주하고 Cm7 첫 박에서 E♭으로 내려오세요. 반주 A와 B에서 같은 선율을 듣습니다.",
                        Arrays.asList(note(0, 2, 77), note(4, 2, 77)), resolution(8, 75, "E♭")),
                approachExercise("이번에는 두 번째 마디 4&에서 A♭을 연주하고, Cm7 첫 박에서 G로 해결하세요. B에서는 반주에도 A♭이 들어 있습니다.",
                        Collections.singletonList(note(0, 2, 77)), approach(7.5, 80, "A♭"), resolution(8, 79, "G")),
                "힌트를 숨긴 뒤 F–F–E♭과 A♭–G를 연주하고, 두 번 모두 Cm7의 첫 박에 도착했나요?");
    }

    private static Lesson secondaryDominantLesson() {
        return new Lesson("secondary-dominant", "세컨더리 도미넌트 듣기",
                "C장조에서 첫 코드를 A7으로 바꾸고 Dm7로 향하는 소리를 듣습니다.", 72,
                new BackingComparison("C장조", "Am7", "Am7 | Dm7 | G7 | Cmaj7",
                        "A7", "A7 | Dm7 | G7 | Cmaj7"),
                approachExercise("같은 선율을 A와 B에서 들어 보세요. Dm7과 Cmaj7의 첫 박에서 각각 D와 C에 도착합니다.",
                        Arrays.asList(note(3.5, .5, 76), note(11.5, .5, 71)),
                        resolution(4, 74, "D"), resolution(12, 72, "C")),
                approachExercise("반주 B를 고르고 A7의 C♯에서 Dm7의 D로, G7의 B에서 Cmaj7의 C로 연주하세요. 두 접근음은 앞 마디 4&에 놓습니다.",
                        Arrays.asList(note(3.5, .5, 73), note(11.5, .5, 71)),
                        resolution(4, 74, "D"), resolution(12, 72, "C")),
                "짧은 프레이즈 안에서 C♯–D와 B–C를 연결하고, 두 도착음을 제 박에 연주했나요?");
    }

    private static Lesson tritoneSubstitutionLesson() {
        return new Lesson("tritone-substitution", "트라이톤 대리에서도 목표음 유지하기",
                "G7과 D♭7을 바꿔 듣고 두 반주에서 같은 F–E를 연주합니다.", 72,
                new BackingComparison("C장조", "G7", "Dm7 | G7 | Cmaj7", "D♭7", "Dm7 | D♭7 | Cmaj7"),
                approachExercise("A와 B에서 같은 프레이즈를 들어 보세요. 두 번째 마디 4&에 F를 연주하고 Cmaj7 첫 박에 E로 내려옵니다.",
                        Collections.singletonList(note(0, 2, 77)), approach(7.5, 77, "F"), resolution(8, 76, "E")),
                approachExercise("B에서 베이스가 D–D♭–C로 내려가는 것을 들으세요. 앞부분의 리듬을 바꿔도 마지막 F–E의 박은 유지합니다.",
                        Arrays.asList(note(1, .5, 74), note(2, 1, 77)), approach(7.5, 77, "F"), resolution(8, 76, "E")),
                "G7과 D♭7 반주에서 같은 F–E 프레이즈로 Cmaj7 첫 박에 도착했나요?");
    }

    private static Lesson keyedLesson(String id, String title, String goal, int bpm, boolean repeatByDefault,
            String completion, CompletionRule completionRule, Map<PracticeKey, List<Exercise>> keyedExercises) {
        List<Exercise> firstKey = keyedExercises.values().iterator().next();
        return new Lesson(id, title, goal, bpm, firstKey.get(0).progression, repeatByDefault,
                firstKey, completion, completionRule, keyedExercises, null);
    }

    private static MusicTheory.Progression iiVI(PracticeKey key) {
        return MusicTheory.parse(key.transposePitch("D") + "m7 | " + key.transposePitch("G") + "7 | " + key.tonic + "maj7");
    }

    private static Exercise transposedExercise(PracticeKey key, MusicTheory.Progression chart, String instruction,
            AudioRenderer.MelodyNote[] phrase, NoteCue... cues) {
        NoteCue[] shifted = new NoteCue[cues.length];
        for (int i = 0; i < cues.length; i++) {
            NoteCue cue = cues[i];
            shifted[i] = new NoteCue(transpose(cue.note, key.semitones), key.transposePitch(cue.pitch),
                    cue.role, cue.beat, cue.endBeat);
        }
        return approachExercise(chart, instruction, Arrays.asList(transpose(phrase, key.semitones)), shifted);
    }

    private static Exercise approachExercise(MusicTheory.Progression progression, String instruction,
            List<AudioRenderer.MelodyNote> phrase, NoteCue... cues) {
        List<AudioRenderer.MelodyNote> melody = new ArrayList<>(phrase);
        for (NoteCue cue : cues) melody.add(cue.note);
        return timedExercise(progression, instruction, melody, cues);
    }

    private static Exercise timedExercise(MusicTheory.Progression progression, String instruction,
            List<AudioRenderer.MelodyNote> melody, NoteCue... cues) {
        return new Exercise(instruction, progression, new AudioRenderer.Rhythm(SWING, EVERY_BEAT, true),
                Collections.emptyList(), Collections.unmodifiableList(melody),
                Collections.unmodifiableList(Arrays.asList(cues)));
    }

    private static NoteCue approach(double beat, int midi, String pitch) {
        return new NoteCue(note(beat, .5, midi), pitch, CueRole.APPROACH);
    }

    private static NoteCue arrival() {
        return new NoteCue(note(4, 2, 76), "E", CueRole.ARRIVAL);
    }

    private static NoteCue resolution(double beat, int midi, String pitch) {
        return new NoteCue(note(beat, 2, midi), pitch, CueRole.RESOLUTION);
    }

    private static String[][] singleTargets(String[] targets) {
        String[][] perBar = new String[targets.length][];
        for (int i = 0; i < targets.length; i++) perBar[i] = new String[]{targets[i]};
        return perBar;
    }

    private static Exercise exercise(String instruction, String[][] targets, AudioRenderer.MelodyNote... melody) {
        return exercise(null, instruction, targets, AudioRenderer.Rhythm.BASIC, melody);
    }

    private static Exercise exercise(String progression, String instruction, String[][] targets, AudioRenderer.Rhythm rhythm,
            AudioRenderer.MelodyNote... melody) {
        List<List<String>> byBar = new ArrayList<>();
        for (String[] bar : targets) byBar.add(Collections.unmodifiableList(Arrays.asList(bar)));
        return new Exercise(instruction, progression == null ? null : MusicTheory.parse(progression), rhythm,
                Collections.unmodifiableList(byBar),
                Collections.unmodifiableList(Arrays.asList(melody)), Collections.emptyList());
    }

    private static AudioRenderer.MelodyNote[] transpose(AudioRenderer.MelodyNote[] phrase, int semitones) {
        AudioRenderer.MelodyNote[] transposed = new AudioRenderer.MelodyNote[phrase.length];
        for (int i = 0; i < phrase.length; i++) transposed[i] = transpose(phrase[i], semitones);
        return transposed;
    }

    private static AudioRenderer.MelodyNote transpose(AudioRenderer.MelodyNote source, int semitones) {
        return note(source.beat, source.length, source.midi + semitones);
    }

    enum CompletionRule { LESSON, ANY_KEY, C_AND_ANOTHER_KEY }

    static final class BackingComparison {
        final String keyLabel, originalLabel, alternateLabel;
        final MusicTheory.Progression original, alternate;

        BackingComparison(String keyLabel, String originalLabel, String original,
                String alternateLabel, String alternate) {
            this.keyLabel = keyLabel;
            this.originalLabel = originalLabel;
            this.alternateLabel = alternateLabel;
            this.original = MusicTheory.parse(original);
            this.alternate = MusicTheory.parse(alternate);
            if (this.original.bars.size() != this.alternate.bars.size())
                throw new IllegalArgumentException("비교 반주의 마디 수가 같아야 합니다.");
        }
    }

    enum PracticeKey {
        C("C", 0), F("F", 5), B_FLAT("B♭", -2);

        final String tonic;
        final int semitones;

        PracticeKey(String tonic, int semitones) {
            this.tonic = tonic;
            this.semitones = semitones;
        }

        String label() { return tonic + "장조"; }

        String transposePitch(String pitch) { return MusicTheory.transposeNoteFromC(pitch, tonic, semitones); }
    }

    static final class Lesson {
        final String id, title, goal, completion;
        final int bpm;
        final boolean repeatByDefault;
        final MusicTheory.Progression progression;
        final List<Exercise> exercises;
        final List<PracticeKey> keys;
        final CompletionRule completionRule;
        final BackingComparison comparison;
        private final Map<PracticeKey, List<Exercise>> keyedExercises;

        Lesson(String id, String title, String goal, int bpm, String progression,
                Exercise follow, Exercise vary, String completion) {
            this(id, title, goal, bpm, progression, true, follow, vary, completion);
        }

        Lesson(String id, String title, String goal, int bpm, String progression, boolean repeatByDefault,
                Exercise follow, Exercise vary, String completion) {
            this(id, title, goal, bpm, MusicTheory.parse(progression), repeatByDefault,
                    Collections.unmodifiableList(Arrays.asList(follow, vary)), completion, CompletionRule.LESSON,
                    Collections.emptyMap(), null);
        }

        Lesson(String id, String title, String goal, int bpm, BackingComparison comparison,
                Exercise follow, Exercise vary, String completion) {
            this(id, title, goal, bpm, comparison.original, true,
                    Collections.unmodifiableList(Arrays.asList(follow, vary)), completion, CompletionRule.LESSON,
                    Collections.emptyMap(), comparison);
        }

        private Lesson(String id, String title, String goal, int bpm, MusicTheory.Progression progression,
                boolean repeatByDefault, List<Exercise> exercises, String completion, CompletionRule completionRule,
                Map<PracticeKey, List<Exercise>> keyedExercises, BackingComparison comparison) {
            this.id = id;
            this.title = title;
            this.goal = goal;
            this.bpm = bpm;
            this.repeatByDefault = repeatByDefault;
            this.progression = progression;
            this.exercises = exercises;
            this.completion = completion;
            this.completionRule = completionRule;
            this.comparison = comparison;
            this.keyedExercises = Collections.unmodifiableMap(keyedExercises);
            this.keys = Collections.unmodifiableList(new ArrayList<>(keyedExercises.keySet()));
        }

        MusicTheory.Progression progressionFor(int exerciseIndex) {
            return progressionFor(exercises.get(exerciseIndex));
        }

        MusicTheory.Progression progressionFor(Exercise exercise) {
            MusicTheory.Progression alternative = exercise.progression;
            return alternative == null ? progression : alternative;
        }

        MusicTheory.Progression progressionFor(Exercise exercise, boolean alternateBacking) {
            return alternateBacking && comparison != null ? comparison.alternate : progressionFor(exercise);
        }

        Exercise exerciseFor(int exerciseIndex, PracticeKey key) {
            return keyedExercises.getOrDefault(key, exercises).get(exerciseIndex);
        }
    }

    static final class Exercise {
        final String instruction;
        final MusicTheory.Progression progression;
        final List<List<String>> targets;
        final List<AudioRenderer.MelodyNote> melody;
        final AudioRenderer.Rhythm rhythm;
        final List<NoteCue> cues;

        Exercise(String instruction, MusicTheory.Progression progression, AudioRenderer.Rhythm rhythm, List<List<String>> targets,
                List<AudioRenderer.MelodyNote> melody, List<NoteCue> cues) {
            this.instruction = instruction;
            this.progression = progression;
            this.rhythm = rhythm;
            this.targets = targets;
            this.melody = melody;
            this.cues = cues;
        }
    }

    enum CueRole {
        APPROACH("접근음"), ARRIVAL("도착음"), START("시작"), HOLD("유지"), RESOLUTION("해결음");

        final String label;

        CueRole(String label) { this.label = label; }
    }

    static final class NoteCue {
        final AudioRenderer.MelodyNote note;
        final String pitch;
        final CueRole role;
        final double beat, endBeat;

        NoteCue(AudioRenderer.MelodyNote note, String pitch, CueRole role) {
            this(note, pitch, role, note.beat, note.beat + note.length);
        }

        NoteCue(AudioRenderer.MelodyNote note, String pitch, CueRole role, double beat, double endBeat) {
            if (beat % .5 != 0 || beat < note.beat || endBeat <= beat || endBeat > note.beat + note.length)
                throw new IllegalArgumentException("연주 힌트는 음의 길이 안에서 8분음표 위치에 시작해야 합니다.");
            this.note = note;
            this.pitch = pitch;
            this.role = role;
            this.beat = beat;
            this.endBeat = endBeat;
        }

        int bar() { return (int) beat / BEATS_PER_BAR; }

        boolean inRange(int firstBar, int endBar) {
            return note.beat >= firstBar * BEATS_PER_BAR && bar() < endBar;
        }

        boolean isActive(AudioRenderer timeline, long frames) {
            return timeline.isNoteActive(note, beat, endBeat, frames);
        }

        String beatLabel() {
            double inBar = beat - bar() * BEATS_PER_BAR;
            int number = (int) inBar + 1;
            return inBar % 1 == 0 ? number + "박" : number + "&";
        }
    }
}
