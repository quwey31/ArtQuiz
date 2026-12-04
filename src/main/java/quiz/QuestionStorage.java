package quiz;

import java.util.List;

public interface QuestionStorage {
    Question getQuestion();
    int size();
    void loadQuestions(LevelMode level);
    List<Question> getAllQuestions();
}
