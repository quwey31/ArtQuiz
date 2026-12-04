package quiz;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ArtQuizBot extends TelegramLongPollingBot {

    private final String botUsername;
    private final Map<Long, QuizSession> sessions = new HashMap<>();
    private final ScoreBoard scoreBoard = new ScoreBoard();
    private final ProgressStorage progressStorage = new ProgressStorage();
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
        // 1. обработка нажатий на inline-кнопки
        if (update.hasCallbackQuery()) {
            handleCallbackQuery(update.getCallbackQuery());
            return;
        }

        // 2. обработка обычных текстовых сообщений
        if (!update.hasMessage() || !update.getMessage().hasText()) return;

        long chatId = update.getMessage().getChatId();
        long userId = update.getMessage().getFrom().getId();
        String username = update.getMessage().getFrom().getUserName();
        if (username == null) username = update.getMessage().getFrom().getFirstName();
        if (username == null) username = "user" + userId;

        String messageText = update.getMessage().getText();

        // регистрируем/обновляем пользователя в рейтинге
        scoreBoard.addUser(userId, username);

        if (messageText.equals("/art")) {
            Artwork artwork = artworkService.getRandomArtwork();
            if (artwork != null) {
                sendPhoto(chatId, artwork.primaryImageSmall,
                        "🎨 " + artwork.title + "\nАвтор: " + artwork.artistDisplayName);
            } else {
                sendMessage(chatId, "Не удалось загрузить картину.", null);
            }
            return;
        }

        QuizSession session = sessions.computeIfAbsent(chatId,
                id -> new QuizSession(userId, scoreBoard, progressStorage));

        String responseText = session.handleMessage(messageText);

        if (messageText.equals("/exit")) {
            sessions.remove(chatId);
        }

        sendMessage(chatId, responseText, buildMainKeyboard());
    }

    private void handleCallbackQuery(CallbackQuery callbackQuery) {
        AnswerCallbackQuery answer = new AnswerCallbackQuery();
        answer.setCallbackQueryId(callbackQuery.getId());
        try {
            execute(answer);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }

        long chatId = callbackQuery.getMessage().getChatId();
        long userId = callbackQuery.getFrom().getId();
        String username = callbackQuery.getFrom().getUserName();
        if (username == null) username = callbackQuery.getFrom().getFirstName();
        if (username == null) username = "user" + userId;

        String callbackData = callbackQuery.getData();

        scoreBoard.addUser(userId, username);

        QuizSession session = sessions.computeIfAbsent(chatId,
                id -> new QuizSession(userId, scoreBoard, progressStorage));

        String responseText = session.handleMessage(callbackData);

        Integer messageId = callbackQuery.getMessage().getMessageId();
        editMessage(chatId, messageId, responseText, buildMainKeyboard());
    }

    private InlineKeyboardMarkup buildMainKeyboard() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        // Ряд 1: игра
        rows.add(List.of(
                createButton("▶️ Начать", "/start"),
                createButton("⏭ Пропустить", "/skip"),
                createButton("💡 Подсказка (-1)", "/hint")
        ));

        // Ряд 2: уровни
        rows.add(List.of(
                createButton("🟢 Легкий", "/easy"),
                createButton("🟡 Средний", "/medium"),
                createButton("🔴 Сложный", "/hard")
        ));

        // Ряд 3: статистика и выход
        rows.add(List.of(
                createButton("📊 Мой счёт", "/score"),
                createButton("🏆 Топ", "/top"),
                createButton("🚪 Выход", "/exit")
        ));

        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.setKeyboard(rows);
        return markup;
    }

    private InlineKeyboardButton createButton(String text, String callbackData) {
        InlineKeyboardButton button = new InlineKeyboardButton();
        button.setText(text);
        button.setCallbackData(callbackData);
        return button;
    }

    private void sendMessage(long chatId, String text, InlineKeyboardMarkup keyboard) {
        SendMessage message = new SendMessage();
        message.setChatId(String.valueOf(chatId));
        message.setText(text);
        if (keyboard != null) {
            message.setReplyMarkup(keyboard);
        }
        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    /**
     * Редактирование существующего текстового сообщения (для ответов на кнопки).
     * Если сообщение содержит фото, редактирование текста не сработает —
     * в этом случае просто отправляем новое сообщение.
     */
    private void editMessage(long chatId, Integer messageId, String text, InlineKeyboardMarkup keyboard) {
        if (messageId == null) {
            sendMessage(chatId, text, keyboard);
            return;
        }
        EditMessageText edit = new EditMessageText();
        edit.setChatId(String.valueOf(chatId));
        edit.setMessageId(messageId);
        edit.setText(text);
        if (keyboard != null) {
            edit.setReplyMarkup(keyboard);
        }
        try {
            execute(edit);
        } catch (TelegramApiException e) {
            sendMessage(chatId, text, keyboard);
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