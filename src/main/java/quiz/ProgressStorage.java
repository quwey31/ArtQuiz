package quiz;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class ProgressStorage {

    private static final Path FILE = Paths.get("progress.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static class ProgressEntry {
        public long userId;
        public LevelMode level;
        public int questionIndex;

        public ProgressEntry() {}

        public ProgressEntry(long userId, LevelMode level, int questionIndex) {
            this.userId = userId;
            this.level = level;
            this.questionIndex = questionIndex;
        }
    }

    private final List<ProgressEntry> entries = new ArrayList<>();

    public ProgressStorage() {
        load();
    }

    /** сколько вопросов пользователь уже прошёл на этом уровне */
    public int getIndex(long userId, LevelMode level) {
        for (ProgressEntry e : entries) {
            if (e.userId == userId && e.level == level) {
                return e.questionIndex;
            }
        }
        return 0;
    }

    /** на каком вопросе пользователь остановился */
    public void setIndex(long userId, LevelMode level, int questionIndex) {
        for (ProgressEntry e : entries) {
            if (e.userId == userId && e.level == level) {
                e.questionIndex = questionIndex;
                save();
                return;
            }
        }
        entries.add(new ProgressEntry(userId, level, questionIndex));
        save();
    }

    public void reset(long userId, LevelMode level) {
        entries.removeIf(e -> e.userId == userId && e.level == level);
        save();
    }

    private void load() {
        if (!Files.exists(FILE)) return;
        try {
            String json = Files.readString(FILE);
            Type type = new TypeToken<List<ProgressEntry>>() {}.getType();
            List<ProgressEntry> list = GSON.fromJson(json, type);
            if (list != null) entries.addAll(list);
        } catch (Exception ex) {
            System.out.println("Не удалось прочитать progress.json: " + ex.getMessage());
        }
    }

    private void save() {
        try {
            Files.writeString(FILE, GSON.toJson(entries));
        } catch (Exception ex) {
            System.out.println("Не удалось записать progress.json: " + ex.getMessage());
        }
    }
}