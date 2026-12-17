package quiz;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Подставной QuestionStorage для тестов — не читает файлы. */
class FakeQuestionStorage implements QuestionStorage {

    private final Map<LevelMode, List<Question>> byLevel = new EnumMap<>(LevelMode.class);
    private List<Question> current = new ArrayList<>();

    void setLevel(LevelMode level, List<Question> questions) {
        byLevel.put(level, new ArrayList<>(questions));
    }

    @Override
    public void loadQuestions(LevelMode level) {
        current = new ArrayList<>(byLevel.getOrDefault(level, List.of()));
    }

    @Override
    public Question getQuestion() {
        return current.isEmpty() ? null : current.get(0);
    }

    @Override
    public int size() {
        return current.size();
    }

    @Override
    public List<Question> getAllQuestions() {
        return new ArrayList<>(current);
    }
}