package quiz;

import java.util.ArrayList;
import java.util.List;

public class QuizSession {
    private final long userId;
    private final ScoreBoard scoreBoard;
    private final QuestionStorage storage;

    private List<Question> pendingQuestions;
    private final List<Question> answeredQuestions;
    private Question currentQuestion;
    private boolean isPlaying = false;
    private LevelMode currentLevel = LevelMode.EASY;

    public QuizSession(long userId, ScoreBoard scoreBoard) {
        this.userId = userId;
        this.scoreBoard = scoreBoard;
        this.storage = new InMemoryQuestionStorage();
        this.pendingQuestions = new ArrayList<>(storage.getAllQuestions());
        this.answeredQuestions = new ArrayList<>();
    }

    public String startGame() {
        isPlaying = true;
        pendingQuestions.addAll(answeredQuestions);
        answeredQuestions.clear();

        if (pendingQuestions.isEmpty()) {
            return "Нет доступных вопросов для игры.";
        }

        currentQuestion = pendingQuestions.removeFirst();
        return "Привет! Я ArtQuizBot.\n" +
                "Мои команды: /help, /skip, /easy, /medium, /hard, /exit, /art, /score, /top.\n" +
                "Вопрос:\n" + currentQuestion.getQuestion();
    }

    public String stopGame() {
        isPlaying = false;
        return "До свидания!";
    }

    public String getHelp() {
        return "Справка:\n" +
                "/help - эта справка\n" +
                "/skip - пропустить вопрос\n" +
                "/art - случайная картина из Метрополитен-музея Нью-Йорка\n" +
                "/easy, /medium, /hard - уровни сложности\n" +
                "/score - ваш счёт и место в рейтинге\n" +
                "/top - таблица лучших игроков\n" +
                "/exit - выход\n\n" +
                "Текущий вопрос:\n" + (currentQuestion != null ? currentQuestion.getQuestion() : "Игра не запущена");
    }

    public String skipQuestion() {
        if (!isPlaying || currentQuestion == null) {
            return "Игра не запущена. Напишите /start.";
        }

        pendingQuestions.add(currentQuestion);

        if (pendingQuestions.isEmpty()) {
            return "Вопросы закончились! Вы молодец!";
        }

        currentQuestion = pendingQuestions.removeFirst();
        return "Вопрос пропущен.\n\nСледующий вопрос:\n" + currentQuestion.getQuestion();
    }

    public String handleAnswer(String userAnswer) {
        if (!isPlaying || currentQuestion == null) {
            return "Игра не запущена. Напишите /start.";
        }

        if (userAnswer.equalsIgnoreCase(currentQuestion.getAnswer())) {
            answeredQuestions.add(currentQuestion);

            int points = pointsForCurrentLevel();
            scoreBoard.addPoints(userId, points);
            int total = scoreBoard.getScore(userId);
            int rank = scoreBoard.getRank(userId);

            String award = "\n\n+" + points + " балл(ов). Всего: " + total
                    + " (место #" + rank + ")";

            if (pendingQuestions.isEmpty()) {
                isPlaying = false;
                return "Молодец! Вы ответили на все вопросы!" + award;
            }

            currentQuestion = pendingQuestions.removeFirst();
            return "Молодец!" + award + "\n\nСледующий вопрос:\n" + currentQuestion.getQuestion();
        } else {
            return "Неправильно! Попробуй ещё раз.\n" + currentQuestion.getQuestion();
        }
    }

    public String resetWithNewQuestions(LevelMode level) {
        storage.loadQuestions(level);
        this.pendingQuestions = new ArrayList<>(storage.getAllQuestions());
        this.answeredQuestions.clear();
        this.isPlaying = false;
        this.currentQuestion = null;
        this.currentLevel = level;
        return "Уровень изменён на " + level.name().toLowerCase() + "! Напишите /start, чтобы начать.";
    }

    public String getScoreInfo() {
        int total = scoreBoard.getScore(userId);
        int rank = scoreBoard.getRank(userId);
        return "Ваш счёт: " + total + "\nМесто в рейтинге: #" + rank;
    }

    public String getTopTable() {
        List<ScoreEntry> top = scoreBoard.getSorted();
        if (top.isEmpty()) {
            return "Пока никто не играл.";
        }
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
        if (message.equals("/score")) return getScoreInfo();
        if (message.equals("/top")) return getTopTable();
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

    public Question getCurrentQuestion() {
        return currentQuestion;
    }

    public boolean isPlaying() {
        return isPlaying;
    }
}