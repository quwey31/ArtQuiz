package quiz;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProgressStorageTest {

    @TempDir
    Path tmp;

    ProgressStorage progress;

    @BeforeEach
    void setUp() {
        progress = new ProgressStorage(tmp.resolve("progress.json"));
    }

    @Test
    void unknownUserAndLevelReturnsZero() {
        assertEquals(0, progress.getIndex(1L, LevelMode.EASY));
    }

    @Test
    void setIndexStores() {
        progress.setIndex(1L, LevelMode.EASY, 5);
        assertEquals(5, progress.getIndex(1L, LevelMode.EASY));
    }

    @Test
    void levelsAreIndependent() {
        progress.setIndex(1L, LevelMode.EASY, 3);
        progress.setIndex(1L, LevelMode.HARD, 1);

        assertEquals(3, progress.getIndex(1L, LevelMode.EASY));
        assertEquals(1, progress.getIndex(1L, LevelMode.HARD));
        assertEquals(0, progress.getIndex(1L, LevelMode.MEDIUM));
    }

    @Test
    void usersAreIndependent() {
        progress.setIndex(1L, LevelMode.EASY, 3);
        progress.setIndex(2L, LevelMode.EASY, 7);

        assertEquals(3, progress.getIndex(1L, LevelMode.EASY));
        assertEquals(7, progress.getIndex(2L, LevelMode.EASY));
    }

    @Test
    void resetClearsProgress() {
        progress.setIndex(1L, LevelMode.EASY, 5);
        progress.reset(1L, LevelMode.EASY);
        assertEquals(0, progress.getIndex(1L, LevelMode.EASY));
    }

    @Test
    void persistsAcrossInstances() {
        progress.setIndex(1L, LevelMode.EASY, 4);

        ProgressStorage p2 = new ProgressStorage(tmp.resolve("progress.json"));
        assertEquals(4, p2.getIndex(1L, LevelMode.EASY));
    }
}