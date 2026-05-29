import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import org.ini4j.Ini;
import org.ini4j.Profile;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class Config {
    static final File file = new File("resources/config.ini");
    static Ini ini = new Ini();

    static String nickname;
    static Map<String, Boolean> integrations = new HashMap<>();
    static boolean isMinToTray;
    static String botToken;
    static String botCommandMusic;
    static String botCommandTTS;
    static String yandexToken;
    static Map<String, String> ttsUniqueMap = new HashMap<>();
    static List<String> roleRandomList = new ArrayList<>();
    static List<String> rvcRandomList = new ArrayList<>();
    static List<String> rolesList =  new ArrayList<>();

    static Profile.Section channelSection;
    static Profile.Section integrationsSection;
    static Profile.Section settingsSection;
    static Profile.Section botSection;
    static Profile.Section ttsUniqueSection;
    static Profile.Section ttsRandomSection;
    static Profile.Section ttsRolesSection;

    static StringProperty nicknameSP;

    static boolean isLaunch = false;

    public static void init() throws IOException {
        if (file.exists()) {
            ini.load(file);
        }
        String section = "channel";
        if (!ini.containsKey(section)) {
            channelSection = ini.add(section);
        } else {
            channelSection = ini.get(section);
        }
        if (!channelSection.containsKey("nickname")) {
            channelSection.put("nickname", "");
        }
        nickname = channelSection.get("nickname", String.class);
        nicknameSP = new SimpleStringProperty(nickname);

        section = "integrations";
        if (!ini.containsKey(section)) {
            integrationsSection = ini.add(section);
        } else {
            integrationsSection = ini.get(section);
        }
        for (String k : integrationsSection.keySet()) {
            integrations.put(k, integrationsSection.get(k, boolean.class));
        }

        section = "settings";
        if (!ini.containsKey(section)) {
            settingsSection = ini.add(section);
        } else {
            settingsSection = ini.get(section);
        }
        if (!settingsSection.containsKey("isMinToTray")) {
            settingsSection.put("isMinToTray", false);
        }
        isMinToTray = settingsSection.get("isMinToTray", boolean.class);

        section = "bot";
        if (!ini.containsKey(section)) {
            botSection = ini.add(section);
        } else {
            botSection = ini.get(section);
        }
        if (!botSection.containsKey("botToken")) {
            botSection.put("botToken", "past your bot token here");
        }
        if (!botSection.containsKey("botCommandMusic")) {
            botSection.put("botCommandMusic", "!media");
        }
        if (!botSection.containsKey("botCommandTTS")) {
            botSection.put("botCommandTTS", "!tts");
        }
        botToken = botSection.get("botToken", String.class);
        botCommandMusic = botSection.get("botCommandMusic", String.class);
        botCommandTTS = botSection.get("botCommandTTS", String.class);
        if (botSection.containsKey("yandexToken")) {
            yandexToken = botSection.get("yandexToken", String.class);
        } else {
            yandexToken = "";
        }

        section = "ttsUnique";
        if (!ini.containsKey(section)) {
            ttsUniqueSection = ini.add(section);
        } else {
            ttsUniqueSection = ini.get(section);
        }
        if (!ttsUniqueSection.isEmpty()) {
            for (String nickname : ttsUniqueSection.keySet()) {
                ttsUniqueMap.put(nickname, ttsUniqueSection.get(nickname));
            }
        }

        section = "ttsRandom";
        if (!ini.containsKey(section)) {
            ttsRandomSection = ini.add(section);
        } else {
            ttsRandomSection = ini.get(section);
        }
        if (!ttsRandomSection.containsKey("roleRandomList")) {
            ttsRandomSection.put("roleRandomList", "BROADCASTER");
        }
        if (!ttsRandomSection.containsKey("rvcRandomList")) {
            ttsRandomSection.put("rvcRandomList", "");
        }
        roleRandomList = Arrays.stream(ttsRandomSection.get("roleRandomList")
                .split(",")).map(String::trim)
                .toList();
        rvcRandomList = Arrays.stream(ttsRandomSection.get("rvcRandomList")
                .split(",")).map(String::trim)
                .toList();

        section = "roles";
        if (!ini.containsKey(section)) {
            ttsRolesSection = ini.add(section);
        } else {
            ttsRolesSection = ini.get(section);
        }
        if (!ttsRolesSection.isEmpty()) {
            ttsRolesSection.put("rolesList", "BROADCASTER,MODERATOR,VIP,SUBSCRIBER,EVERYONE");
        }
        rolesList = Arrays.stream(ttsRolesSection.get("rolesList")
                .split(",")).map(String::trim)
                .toList();

        ini.store(file);

        isLaunch = true;
    }

    public static void updateFile(String key) throws IOException {
        switch (key) {
            case "nickname": channelSection.put("nickname", nickname);
            case "integrations": {
                for (String k : integrations.keySet()) {
                    integrationsSection.put(k, integrations.get(k));
                }
            }
            case "isMinToTray": settingsSection.put("isMinToTray", isMinToTray);
            case "botCommandMusic": botSection.put("botCommandMusic", botCommandMusic);
            case "botCommandTTS": botSection.put("botCommandTTS", botCommandTTS);
        }

        ini.store(file);
    }
}
