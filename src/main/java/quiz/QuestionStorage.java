package quiz;

import java.util.List;

public interface QuestionStorage {
    List<Question> getQuestions(LevelMode level, int offest, int limit);
}
