package quiz;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScoreBoardTest {

    @TempDir
    Path tmp;

    ScoreBoard board;

    @BeforeEach
    void setUp() {
        board = new ScoreBoard(tmp.resolve("scores.json"));
    }

    @Test
    void newUserStartsWithZeroScore() {
        board.addUser(1L, "alice");
        assertEquals(0, board.getScore(1L));
    }

    @Test
    void unknownUserHasZeroScore() {
        assertEquals(0, board.getScore(42L));
    }

    @Test
    void addPointsAccumulates() {
        board.addUser(1L, "alice");
        board.addPoints(1L, 5);
        board.addPoints(1L, 3);
        assertEquals(8, board.getScore(1L));
    }

    @Test
    void negativePointsSubtract() {
        board.addUser(1L, "alice");
        board.addPoints(1L, 5);
        board.addPoints(1L, -2);
        assertEquals(3, board.getScore(1L));
    }

    @Test
    void rankIsCorrect() {
        board.addUser(1L, "alice");
        board.addUser(2L, "bob");
        board.addUser(3L, "charlie");
        board.addPoints(1L, 10);
        board.addPoints(2L, 5);
        board.addPoints(3L, 7);

        assertEquals(1, board.getRank(1L));
        assertEquals(2, board.getRank(3L));
        assertEquals(3, board.getRank(2L));
    }

    @Test
    void sortedListIsDescendingByScore() {
        board.addUser(1L, "alice");
        board.addUser(2L, "bob");
        board.addPoints(1L, 5);
        board.addPoints(2L, 10);

        List<ScoreEntry> sorted = board.getSorted();

        assertEquals(2, sorted.size());
        assertEquals("bob", sorted.get(0).username);
        assertEquals("alice", sorted.get(1).username);
    }

    @Test
    void persistsAcrossInstances() {
        board.addUser(1L, "alice");
        board.addPoints(1L, 7);

        ScoreBoard board2 = new ScoreBoard(tmp.resolve("scores.json"));
        assertEquals(7, board2.getScore(1L));
    }
}