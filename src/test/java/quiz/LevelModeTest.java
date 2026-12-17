package quiz;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LevelModeTest {

    @Test
    void parsesEasy() {
        assertEquals(LevelMode.EASY, LevelMode.fromCommand("easy"));
    }

    @Test
    void parsesMedium() {
        assertEquals(LevelMode.MEDIUM, LevelMode.fromCommand("medium"));
    }

    @Test
    void parsesHard() {
        assertEquals(LevelMode.HARD, LevelMode.fromCommand("hard"));
    }

    @Test
    void unknownFallsBackToEasy() {
        assertEquals(LevelMode.EASY, LevelMode.fromCommand("xxx"));
    }
}