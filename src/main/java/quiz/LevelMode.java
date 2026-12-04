package quiz;

public enum LevelMode {
    EASY("easy", "questions_easy.txt"),
    MEDIUM("medium", "questions_medium.txt"),
    HARD("hard", "questions_hard.txt");

    private final String command;
    private final String fileName;

    LevelMode(String command, String fileName) {
        this.command = command;
        this.fileName = fileName;
    }

    public String getFileName() { return fileName; }

    public static LevelMode fromCommand(String command) {
        for (LevelMode mode : values()) {
            if (mode.command.equals(command)) return mode;
        }
        return EASY; // По умолчанию
    }
}