package quiz;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QuizSessionTest {

    private static final long USER_ID = 1L;

    @TempDir
    Path tmp;

    ScoreBoard board;
    ProgressStorage progress;
    FakeQuestionStorage questions;
    QuizSession session;

    @BeforeEach
    void setUp() {
        board = new ScoreBoard(tmp.resolve("scores.json"));
        progress = new ProgressStorage(tmp.resolve("progress.json"));
        questions = new FakeQuestionStorage();

        questions.setLevel(LevelMode.EASY, List.of(
                new Question("Вопрос 1", "Кот"),
                new Question("Вопрос 2", "Пес"),
                new Question("Вопрос 3", "Лев")));

        questions.setLevel(LevelMode.MEDIUM, List.of(
                new Question("Медиум 1", "Слон"),
                new Question("Медиум 2", "Тигр")));

        questions.setLevel(LevelMode.HARD, List.of(
                new Question("Хард 1", "Жираф")));

        board.addUser(USER_ID, "alice");
        session = new QuizSession(USER_ID, board, progress, questions);
    }

    @Test
    void startGameShowsFirstQuestion() {
        String response = session.startGame();
        assertTrue(response.contains("Вопрос 1"));
        assertTrue(session.isPlaying());
    }

    @Test
    void startGameOnCompletedLevel() {
        session.startGame();
        session.handleMessage("Кот");
        session.handleMessage("Пес");
        session.handleMessage("Лев");

        String response = session.startGame();
        assertTrue(response.contains("прошли все вопросы"));
    }

    @Test
    void stopGameSetsNotPlaying() {
        session.startGame();
        session.handleMessage("/exit");
        assertFalse(session.isPlaying());
    }

    @Test
    void correctAnswerAwardsOnePointOnEasy() {
        session.startGame();
        String response = session.handleMessage("Кот");

        assertTrue(response.contains("+1"));
        assertEquals(1, board.getScore(USER_ID));
    }

    @Test
    void correctAnswerIsCaseInsensitive() {
        session.startGame();
        String response = session.handleMessage("кот");

        assertTrue(response.contains("Молодец"));
        assertEquals(1, board.getScore(USER_ID));
    }

    @Test
    void wrongAnswerDoesNotAdvance() {
        session.startGame();
        String response = session.handleMessage("Собака");

        assertTrue(response.contains("Неправильно"));
        assertEquals(0, board.getScore(USER_ID));
        assertEquals(0, progress.getIndex(USER_ID, LevelMode.EASY));
    }

    @Test
    void correctAnswerAdvancesToNextQuestion() {
        session.startGame();
        session.handleMessage("Кот");

        assertEquals("Вопрос 2", session.getCurrentQuestion().getQuestion());
        assertEquals(1, progress.getIndex(USER_ID, LevelMode.EASY));
    }

    @Test
    void answeringBeforeStartIsRejected() {
        String response = session.handleMessage("Кот");
        assertTrue(response.contains("не запущена"));
    }

    @Test
    void mediumLevelAwardsTwoPoints() {
        session.handleMessage("/medium");
        session.startGame();
        session.handleMessage("Слон");

        assertEquals(2, board.getScore(USER_ID));
    }

    @Test
    void hardLevelAwardsThreePoints() {
        session.handleMessage("/hard");
        session.startGame();
        session.handleMessage("Жираф");

        assertEquals(3, board.getScore(USER_ID));
    }

    @Test
    void changingLevelStopsGame() {
        session.startGame();
        session.handleMessage("/medium");
        assertFalse(session.isPlaying());
    }

    @Test
    void levelsHaveSeparateProgress() {
        session.startGame();
        session.handleMessage("Кот");

        session.handleMessage("/medium");
        session.startGame();

        assertEquals("Медиум 1", session.getCurrentQuestion().getQuestion());
        assertEquals(1, progress.getIndex(USER_ID, LevelMode.EASY));
        assertEquals(0, progress.getIndex(USER_ID, LevelMode.MEDIUM));
    }

    @Test
    void skipAdvancesProgress() {
        session.startGame();
        session.handleMessage("/skip");

        assertEquals(1, progress.getIndex(USER_ID, LevelMode.EASY));
        assertEquals("Вопрос 2", session.getCurrentQuestion().getQuestion());
    }

    @Test
    void skipBeforeStartIsRejected() {
        String response = session.handleMessage("/skip");
        assertTrue(response.contains("не запущена"));
    }

    @Test
    void hintRevealsFirstLetterAndCostsPoint() {
        board.addPoints(USER_ID, 5);
        session.startGame();

        String response = session.getHint();

        assertTrue(response.contains("К"));
        assertTrue(response.contains("_"));
        assertEquals(4, board.getScore(USER_ID));
    }

    @Test
    void hintWithoutMoneyIsRejected() {
        session.startGame();
        String response = session.getHint();

        assertTrue(response.contains("Недостаточно"));
        assertEquals(0, board.getScore(USER_ID));
    }

    @Test
    void hintBeforeStartIsRejected() {
        String response = session.getHint();
        assertTrue(response.contains("не запущена"));
    }

    @Test
    void hintRevealsAllThenSaysFinished() {
        board.addPoints(USER_ID, 10);
        session.startGame();

        session.getHint();
        session.getHint();
        String response = session.getHint();

        assertTrue(response.contains("Кот"));
        assertTrue(response.contains("буквы кончились"));
        assertEquals(7, board.getScore(USER_ID));
    }

    @Test
    void hintAfterAllRevealedIsFree() {
        board.addPoints(USER_ID, 10);
        session.startGame();

        session.getHint();
        session.getHint();
        session.getHint();

        int balance = board.getScore(USER_ID);
        session.getHint();

        assertEquals(balance, board.getScore(USER_ID));
    }

    @Test
    void hintResetsAfterCorrectAnswer() {
        board.addPoints(USER_ID, 10);
        session.startGame();
        session.getHint();
        session.handleMessage("Кот");

        String response = session.getHint();
        assertTrue(response.contains("П"));
    }

    @Test
    void progressPersistsAcrossSessions() {
        session.startGame();
        session.handleMessage("Кот");
        session.handleMessage("Пес");

        QuizSession session2 = new QuizSession(USER_ID, board, progress, questions);
        String response = session2.startGame();

        assertTrue(response.contains("Вопрос 3"));
    }

    @Test
    void resetProgressStartsFromBeginning() {
        session.startGame();
        session.handleMessage("Кот");
        session.handleMessage("/reset");

        QuizSession session2 = new QuizSession(USER_ID, board, progress, questions);
        session2.startGame();

        assertEquals("Вопрос 1", session2.getCurrentQuestion().getQuestion());
    }

    @Test
    void scoreInfoShowsTotalAndRank() {
        session.startGame();
        session.handleMessage("Кот");

        String response = session.handleMessage("/score");
        assertTrue(response.contains("Ваш счёт: 1"));
        assertTrue(response.contains("Место"));
    }

    @Test
    void topTableSortsByScore() {
        board.addUser(2L, "bob");
        board.addPoints(USER_ID, 5);
        board.addPoints(2L, 10);

        String response = session.handleMessage("/top");

        int bobPos = response.indexOf("bob");
        int alicePos = response.indexOf("alice");
        assertTrue(bobPos < alicePos, "bob (10) должен быть выше alice (5)");
    }
}