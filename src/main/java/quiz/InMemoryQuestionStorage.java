package quiz;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class InMemoryQuestionStorage implements QuestionStorage {

    @Override
    public List<Question> getQuestions(LevelMode level, int offset, int limit)  {
        String fileName = level.getFileName();

        try (Stream<String> lines = Files.lines(Paths.get(fileName))) {
            return lines
                    .skip(offset)
                    .filter(line -> line.contains("|"))
                    .limit(limit)
                    .map(line -> {
                        String[] parts = line.split("\\s*\\|\\s*", 2);
                        return new Question(parts[0].trim(), parts[1].trim());
                    })
                    .collect(Collectors.toList());
        } catch (Exception e) {
            System.out.println("Ошибка при чтении " + fileName + ": " + e.getMessage());
            return new ArrayList<>();
        }
    }
}