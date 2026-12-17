package quiz;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ScoreBoard {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private final Map<Long, ScoreEntry> users = new LinkedHashMap<>();

    public ScoreBoard() {
        this(Paths.get("scores.json"));
    }

    public ScoreBoard(Path file) {
        this.file = file;
        load();
    }

    public void addUser(long userId, String username) {
        ScoreEntry e = users.get(userId);
        if (e == null) {
            users.put(userId, new ScoreEntry(userId, username, 0));
        } else {
            e.username = username;
        }
        save();
    }

    public void addPoints(long userId, int points) {
        ScoreEntry e = users.get(userId);
        if (e == null) return;
        e.score += points;
        save();
    }

    public int getScore(long userId) {
        ScoreEntry e = users.get(userId);
        return e == null ? 0 : e.score;
    }

    public List<ScoreEntry> getSorted() {
        List<ScoreEntry> list = new ArrayList<>(users.values());
        list.sort(Comparator.comparingInt((ScoreEntry s) -> s.score).reversed());
        return list;
    }

    public int getRank(long userId) {
        int my = getScore(userId);
        int better = 0;
        for (ScoreEntry e : users.values()) {
            if (e.score > my) better++;
        }
        return better + 1;
    }

    private void load() {
        if (!Files.exists(file)) return;
        try {
            String json = Files.readString(file);
            Type type = new TypeToken<List<ScoreEntry>>() {}.getType();
            List<ScoreEntry> list = GSON.fromJson(json, type);
            if (list != null) {
                for (ScoreEntry e : list) users.put(e.userId, e);
            }
        } catch (Exception ex) {
            System.out.println("Не удалось прочитать " + file + ": " + ex.getMessage());
        }
    }

    private void save() {
        try {
            Files.writeString(file, GSON.toJson(users.values()));
        } catch (Exception ex) {
            System.out.println("Не удалось записать " + file + ": " + ex.getMessage());
        }
    }
}