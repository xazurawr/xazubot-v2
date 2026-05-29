import com.github.philippheuer.credentialmanager.domain.OAuth2Credential;
import com.github.twitch4j.TwitchClient;
import com.github.twitch4j.TwitchClientBuilder;
import com.github.twitch4j.chat.events.channel.*;
import com.github.twitch4j.common.enums.CommandPermission;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.image.Image;
import lombok.extern.slf4j.Slf4j;
import top.jgroup.YandexMusicClient;
import top.jgroup.model.TrackInfo;

import java.util.List;
import java.util.Random;

@Slf4j
public class Bot {
    static OAuth2Credential credential;
    static TwitchClient twitchClient;
    static String botToken;

    static YandexMusicClient yandexMusicClient;

    static boolean isLaunch = false;

    static final Image switchOffImg = new Image("resources/images/switchOff.png",
            128, 128, false, true);
    static final Image switchOnImg = new Image("resources/images/switchOn.png",
            128, 128, false, true);
    static final Image switchLoadingImg = new Image("resources/images/switchLoading.png",
            128, 128, false, true);
    static final ObjectProperty<Image> switchIP = new SimpleObjectProperty<>(switchLoadingImg);

    public static void init() {
        Logs.log("Инициализация клиента Twitch...");
        botToken = Config.botToken;
        credential = new OAuth2Credential("twitch", botToken);
        twitchClient = TwitchClientBuilder.builder()
                .withEnableChat(true).withChatAccount(credential).build();

        twitchClient.getEventManager().onEvent(ChannelJoinEvent.class, event -> {
            switch (twitchClient.getChat().getConnectionState()) {
                case CONNECTED -> {
                    Logs.log("Подключение к " + event.getChannel().getName() + " успешно.");
                    if (!event.getChannel().getName().equals(Config.nickname)) {
                        switchIP.set(switchOnImg);
                        isLaunch = true;
                    } else {
                        switchIP.set(switchOffImg);
                    }
                }
                case CONNECTING -> Logs.log("Подключение к " + event.getChannel().getName() + "...");
                case DISCONNECTED -> Logs.log("Отключение от " + event.getChannel().getName() + " успешно.");
                case RECONNECTING -> Logs.log("Переподключение к " + event.getChannel().getName() + "...");
                case DISCONNECTING -> Logs.log("Отключение от " + event.getChannel().getName() + "...");
            }
        });

        twitchClient.getEventManager().onEvent(ChannelLeaveEvent.class, event -> {
            Logs.log("Отключение от " + event.getChannel().getName() + " успешно.");
            switchIP.set(switchOnImg);
        });

        twitchClient.getEventManager().onEvent(ChannelMessageEvent.class, event -> {
            if (event.getMessage().equals(Config.botCommandMusic)) {
                StringBuilder message = new StringBuilder();

                MediaSessionHelper.getMediaSessions(new MediaSessionHelper.MediaSessionsCallback() {
                    @Override
                    public void onResult(String[] mediaSessions) {
                        List<MediaSession> mediaSessionList = WinMediaInfo.getMediaSessionList(mediaSessions);

                        for (MediaSession mediaSession : mediaSessionList) {
                            if (Config.integrations.containsKey(mediaSession.appName())
                                    && Config.integrations.get(mediaSession.appName())
                                    && mediaSession.status() == 2) {
                                message.append(mediaSession.title());
                                message.append(" - ");
                                message.append(mediaSession.artist());
                                message.append(" music ");
                            }
                        }

                        if (Config.integrations.containsKey("yandexApi")
                                && Config.integrations.get("yandexApi")
                                && !Config.yandexToken.isEmpty()) {
                            String trackId = yandexMusicClient.getCurrentTrackIdAsync().join();
                            TrackInfo trackInfo = yandexMusicClient.getTrackInfoAsync(trackId).join();

                            message.append(trackInfo.title());
                            message.append(" - ");
                            message.append(trackInfo.artist());
                            message.append(" music ");
                        }

                        if (message.isEmpty()) {
                            message.append("Сейчас ничего не играет durak");
                        }

                        Logs.log(message.toString());

                        event.reply(event.getTwitchChat(), message.toString());
                    }

                    @Override
                    public void onError(String error) {
                        if (!error.equals("null")) {
                            Logs.log("Ошибка: " + error);
                        }
                    }
                });
            }
        });

        twitchClient.getEventManager().onEvent(ChannelMessageEvent.class, event -> {
            String[] message = event.getMessage().split(" ", 2);
            if (message.length == 2 && message[0].equals(Config.botCommandTTS)) {
                String nickname = event.getUser().getName();

                if (Config.ttsUniqueMap.containsKey(nickname)) {
                    Tts.speak(message[1], Config.ttsUniqueMap.get(nickname));
                }

                else {
                    for (CommandPermission role : event.getPermissions()) {
                        if (Config.roleRandomList.contains(role.toString())) {
                            Random random = new Random();
                            Tts.speak(message[1],
                                    Config.rvcRandomList.get(random.nextInt(Config.rvcRandomList.size())));
                            break;
                        }
                    }
                }
                Logs.log(message[0] + " " + message[1]);
            }

        });

        if (!Config.yandexToken.isEmpty()) {
            Logs.log("Инициализация клиента YandexMusic...");
            yandexMusicClient = new YandexMusicClient();
            yandexMusicClient.setToken(Config.yandexToken);
        }
    }

    static void joinChannel() {
        switchIP.set(switchLoadingImg);
        twitchClient.getChat().joinChannel(Config.nickname);
    }

    static void leaveChannel() {
        switchIP.set(switchLoadingImg);
        twitchClient.getChat().leaveChannel(Config.nickname);
        switchIP.set(switchOnImg);
    }

    public static void stop() {
        twitchClient.close();
    }
}
