package quiz;

import java.util.Scanner;

public class ConsoleApp {
    private final ArtworkServiceApi artworkService = new ArtworkServiceApi();

    public void start() {
        ScoreBoard scoreBoard = new ScoreBoard();
        ProgressStorage progressStorage = new ProgressStorage();
        long userId = 1L;
        scoreBoard.addUser(userId, "player");
        QuizSession session = new QuizSession(userId, scoreBoard, progressStorage);
        Scanner scanner = new Scanner(System.in);

        System.out.println(session.startGame());

        while (true) {
            String input = scanner.nextLine();

            if (input.equals("/art")) {
                Artwork artwork = artworkService.getRandomArtwork();
                if (artwork != null) {
                    System.out.println("🎨 " + artwork.title + "\nАвтор: " + artwork.artistDisplayName);
                    System.out.println("Ссылка на картинку: " + artwork.primaryImageSmall);
                } else {
                    System.out.println("Не удалось загрузить картину.");
                }
                continue;
            }

            String response = session.handleMessage(input);
            System.out.println(response);

            if (!session.isPlaying() && input.equals("/exit")) {
                break;
            }
        }
    }
}