package quiz;

public class ScoreEntry {
    public long userId;
    public String username;
    public int score;

    public ScoreEntry() {
    }

    public ScoreEntry(long userId, String username, int score) {
        this.userId = userId;
        this.username = username;
        this.score = score;
    }
}