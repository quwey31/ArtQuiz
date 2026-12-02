package quiz;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.HashMap;
import java.util.Map;

public class ArtQuizBot extends TelegramLongPollingBot {

    private final String botUsername;
    private final Map<Long, QuizSession> sessions = new HashMap<>();
    private final ScoreBoard scoreBoard = new ScoreBoard();
    private final ArtworkServiceApi artworkService = new ArtworkServiceApi();

    public ArtQuizBot(String botUsername, String botToken) {
        super(botToken);
        this.botUsername = botUsername;
    }

    @Override
    public String getBotUsername() {
        return botUsername;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) return;

        long chatId = update.getMessage().getChatId();
        long userId = update.getMessage().getFrom().getId();
        String username = update.getMessage().getFrom().getUserName();
        if (username == null) username = update.getMessage().getFrom().getFirstName();
        if (username == null) username = "user" + userId;

        String messageText = update.getMessage().getText();

        // регистрация/обновление имени — данные всегда свежие
        scoreBoard.addUser(userId, username);

        if (messageText.equals("/art")) {
            Artwork artwork = artworkService.getRandomArtwork();
            if (artwork != null) {
                sendPhoto(chatId, artwork.primaryImageSmall,
                        "🎨 " + artwork.title + "\nАвтор: " + artwork.artistDisplayName);
            } else {
                sendMessage(chatId, "Не удалось загрузить картину.");
            }
            return;
        }

        QuizSession session = sessions.computeIfAbsent(chatId,
                id -> new QuizSession(userId, scoreBoard));

        String responseText = session.handleMessage(messageText);

        if (messageText.equals("/exit")) {
            sessions.remove(chatId);
        }

        sendMessage(chatId, responseText);
    }

    private void sendMessage(long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(String.valueOf(chatId));
        message.setText(text);
        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void sendPhoto(long chatId, String photoUrl, String caption) {
        SendPhoto photo = new SendPhoto();
        photo.setChatId(String.valueOf(chatId));
        photo.setPhoto(new InputFile(photoUrl));
        photo.setCaption(caption);
        try {
            execute(photo);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }
}