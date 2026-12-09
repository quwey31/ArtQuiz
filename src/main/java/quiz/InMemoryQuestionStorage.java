package quiz;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class InMemoryQuestionStorage implements QuestionStorage {

    @Override
    public List<Question> getQuestions(LevelMode level, int offset, int limit)  {
        List<Question> batch = new ArrayList<>();
        String fileName = level.getFileName();

        try {
            // Читаем файл построчно, чтобы не грузить весь файл в память
            List<String> lines = Files.readAllLines(Paths.get(fileName));

            // Идем по строкам, начиная с offset
            for (int i = offset; i < lines.size() && batch.size() < limit; i++) {
                String line = lines.get(i);
                if (line.contains("|")) {
                    String[] parts = line.split("\\s*\\|\\s*", 2);
                    batch.add(new Question(parts[0].trim(), parts[1].trim()));
                }
            }
        } catch (Exception e) {
            System.out.println("Ошибка при чтении " + fileName + ": " + e.getMessage());
        }
        return batch;
    }
}