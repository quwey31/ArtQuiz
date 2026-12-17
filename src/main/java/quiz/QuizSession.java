package quiz;

import java.util.ArrayList;
import java.util.List;

public class QuizSession {
    private final long userId;
    private final ScoreBoard scoreBoard;
    private final ProgressStorage progress;
    private final QuestionStorage storage;

    private List<Question> pendingQuestions;
    private Question currentQuestion;
    private boolean isPlaying = false;
    private LevelMode currentLevel = LevelMode.EASY;

    private int revealedLetters = 0;
    private static final int HINT_COST = 1;
    private static final int BATCH_SIZE = 10;

    public QuizSession(long userId, ScoreBoard scoreBoard, ProgressStorage progress) {
        this(userId, scoreBoard, progress, new InMemoryQuestionStorage());
    }

    public QuizSession(long userId, ScoreBoard scoreBoard, ProgressStorage progress, QuestionStorage storage) {
        this.userId = userId;
        this.scoreBoard = scoreBoard;
        this.progress = progress;
        this.storage = storage;
        this.pendingQuestions = new ArrayList<>();
    }

    private void loadNextBatchIfNeeded() {
        if (pendingQuestions.isEmpty()) {
            int currentIndex = progress.getIndex(userId, currentLevel);
            List<Question> batch = storage.getQuestions(currentLevel, currentIndex, BATCH_SIZE);
            pendingQuestions.addAll(batch);
        }
    }

    public String startGame() {
        loadNextBatchIfNeeded();

        if (pendingQuestions.isEmpty()) {
            return "Вы уже прошли все вопросы на уровне " + currentLevel.name().toLowerCase()
                    + "! Смените уровень (/easy, /medium, /hard) или сбросьте прогресс (/reset).";
        }

        isPlaying = true;
        currentQuestion = pendingQuestions.removeFirst();
        resetHint();

        return "Привет! Я ArtQuizBot.\n" +
                "Посмотреть все мои команды: /help\n" +
                "Уровень: " + currentLevel.name().toLowerCase() +
                ", вопрос " + (progress.getIndex(userId, currentLevel) + 1) + ".\n" +
                "Вопрос:\n" + currentQuestion.getQuestion();
    }

    public String stopGame() {
        isPlaying = false;
        return "До свидания!";
    }

    public String getHelp() {
        return "Справка:\n" +
                "/help - эта справка\n" +
                "/skip - пропустить вопрос (прогресс сохраняется)\n" +
                "/hint - открыть одну букву ответа (стоит " + HINT_COST + " балл)\n" +
                "/art - случайная картина из Метрополитен-музея Нью-Йорка\n" +
                "/easy, /medium, /hard - уровни сложности\n" +
                "/score - ваш счёт и место в рейтинге\n" +
                "/top - таблица лучших игроков\n" +
                "/reset - сбросить прогресс на текущем уровне\n" +
                "/exit - выход\n\n" +
                "Текущий вопрос:\n" + (currentQuestion != null ? currentQuestion.getQuestion() : "Игра не запущена");
    }

    public String skipQuestion() {
        if (!isPlaying || currentQuestion == null) {
            return "Игра не запущена. Напишите /start.";
        }

        advanceProgress();
        resetHint();
        loadNextBatchIfNeeded();

        if (pendingQuestions.isEmpty()) {
            isPlaying = false;
            return "Вопросы на этом уровне закончились! Смените уровень или /reset.";
        }

        currentQuestion = pendingQuestions.removeFirst();
        return "Вопрос пропущен.\n\nСледующий вопрос:\n" + currentQuestion.getQuestion();
    }

    public String handleAnswer(String userAnswer) {
        if (!isPlaying || currentQuestion == null) {
            return "Игра не запущена. Напишите /start.";
        }

        if (userAnswer.equalsIgnoreCase(currentQuestion.getAnswer())) {
            int points = pointsForCurrentLevel();
            scoreBoard.addPoints(userId, points);
            int total = scoreBoard.getScore(userId);
            int rank = scoreBoard.getRank(userId);

            String award = "\n\n+" + points + " балл(ов). Всего: " + total
                    + " (место #" + rank + ")";

            advanceProgress();
            resetHint();
            loadNextBatchIfNeeded();

            if (pendingQuestions.isEmpty()) {
                isPlaying = false;
                return "Молодец! Вы ответили на все вопросы этого уровня!" + award;
            }

            currentQuestion = pendingQuestions.removeFirst();
            return "Молодец!" + award + "\n\nСледующий вопрос:\n" + currentQuestion.getQuestion();
        } else {
            return "Неправильно! Попробуй ещё раз.\n" + currentQuestion.getQuestion();
        }
    }

    public String resetWithNewQuestions(LevelMode level) {
        this.currentLevel = level;
        this.isPlaying = false;
        this.currentQuestion = null;
        this.pendingQuestions.clear();
        resetHint();
        return "Уровень изменён на " + level.name().toLowerCase()
                + "! Напишите /start, чтобы продолжить с того места, где остановились.";
    }

    public String resetProgress() {
        progress.reset(userId, currentLevel);
        isPlaying = false;
        currentQuestion = null;
        this.pendingQuestions.clear();
        resetHint();
        return "Прогресс на уровне " + currentLevel.name().toLowerCase()
                + " сброшен. Напишите /start, чтобы начать с первого вопроса.";
    }

    private void advanceProgress() {
        int newIndex = progress.getIndex(userId, currentLevel) + 1;
        progress.setIndex(userId, currentLevel, newIndex);
    }

    public String getHint() {
        if (!isPlaying || currentQuestion == null) {
            return "Игра не запущена. Напишите /start.";
        }

        String answer = currentQuestion.getAnswer();

        if (revealedLetters >= answer.length()) {
            return "Это название целиком, буквы кончились.\nОтвет: " + answer;
        }

        int balance = scoreBoard.getScore(userId);
        if (balance < HINT_COST) {
            return "Недостаточно баллов для подсказки (нужно " + HINT_COST
                    + ", у вас " + balance + ").";
        }

        revealedLetters++;
        scoreBoard.addPoints(userId, -HINT_COST);

        StringBuilder mask = new StringBuilder();
        for (int i = 0; i < answer.length(); i++) {
            char c = answer.charAt(i);
            if (i < revealedLetters) mask.append(c);
            else if (c == ' ') mask.append(' ');
            else mask.append('_');
        }

        String result = "Подсказка: " + mask
                + "\n(-" + HINT_COST + " балл, всего: " + scoreBoard.getScore(userId) + ")";

        if (revealedLetters >= answer.length()) {
            result += "\nЭто название целиком, буквы кончились.";
        }
        return result;
    }

    private void resetHint() {
        revealedLetters = 0;
    }

    public String getScoreInfo() {
        int total = scoreBoard.getScore(userId);
        int rank = scoreBoard.getRank(userId);
        int done = progress.getIndex(userId, currentLevel);
        return "Ваш счёт: " + total
                + "\nМесто в рейтинге: #" + rank
                + "\nПройдено на уровне " + currentLevel.name().toLowerCase() + ": " + done;
    }

    public String getTopTable() {
        List<ScoreEntry> top = scoreBoard.getSorted();
        if (top.isEmpty()) return "Пока никто не играл.";
        StringBuilder sb = new StringBuilder("🏆 Топ игроков:\n");
        int i = 1;
        for (ScoreEntry e : top) {
            sb.append(i++).append(". ").append(e.username)
                    .append(" — ").append(e.score).append("\n");
            if (i > 10) break;
        }
        return sb.toString().trim();
    }

    public String handleMessage(String message) {
        if (message.equals("/start")) return startGame();
        if (message.equals("/help")) return getHelp();
        if (message.equals("/skip")) return skipQuestion();
        if (message.equals("/exit")) return stopGame();
        if (message.equals("/hint")) return getHint();
        if (message.equals("/score")) return getScoreInfo();
        if (message.equals("/top")) return getTopTable();
        if (message.equals("/reset")) return resetProgress();
        if (message.equals("/easy") || message.equals("/medium") || message.equals("/hard")) {
            LevelMode level = LevelMode.fromCommand(message.substring(1));
            return resetWithNewQuestions(level);
        }
        return handleAnswer(message);
    }

    private int pointsForCurrentLevel() {
        return switch (currentLevel) {
            case MEDIUM -> 2;
            case HARD -> 3;
            default -> 1;
        };
    }

    public Question getCurrentQuestion() { return currentQuestion; }
    public boolean isPlaying() { return isPlaying; }
}