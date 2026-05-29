import javafx.application.Platform;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import okhttp3.*;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.TimeUnit;

public class Tts {
    static final String ttsServiceURL = "http://127.0.0.1:5000/synthesize";
    static final String ttsExePath = "resources\\tts.exe";
    static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();
    static Process ttsServiceProcess;
    static volatile boolean isLaunch = false;

    public static synchronized void start() throws IOException, InterruptedException {
        if (!isLaunch) {
            Logs.log("Инициализация клиента tts...");
            ProcessBuilder pb = new ProcessBuilder(ttsExePath);
            pb.redirectErrorStream(true);
            ttsServiceProcess = pb.start();

            new Thread(() -> {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(ttsServiceProcess.getInputStream()))) {
                    while (r.readLine() != null) {}
                } catch (IOException ignored) {}
            }).start();

            long deadline = System.currentTimeMillis() + 60_000;
            while (System.currentTimeMillis() < deadline) {
                try {
                    HttpURLConnection conn = (HttpURLConnection) new URL(ttsServiceURL).openConnection();
                    conn.setConnectTimeout(1000);
                    conn.setReadTimeout(1000);
                    conn.setRequestMethod("POST");
                    conn.connect();
                    isLaunch = true;
                    break;
                } catch (IOException ignored) {
                    Thread.sleep(500);
                }
            }
            if (!isLaunch) throw new RuntimeException("TTS service not started");
        }
    }

    public static synchronized void stop() {
        if (ttsServiceProcess != null) ttsServiceProcess.destroy();
    }

    public static void speak(String text, String model) {
        String json = String.format("{\"text\":\"%s\",\"model\":\"%s\"}", text.replace("\"", "\\\""), model.replace("\"", "\\\""));
        RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
        Request request = new Request.Builder().url(ttsServiceURL).post(body).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                System.out.println("HTTP error: " + e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) return;
                File tempWav = File.createTempFile("tts_", ".wav");
                tempWav.deleteOnExit();
                Files.copy(response.body().byteStream(), tempWav.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Platform.runLater(() -> playAudio(tempWav));
            }
        });
    }

    private static void playAudio(File audioFile) {
        Media media = new Media(audioFile.toURI().toString());
        MediaPlayer player = new MediaPlayer(media);
        player.setOnEndOfMedia(() -> {
            player.dispose();
            audioFile.delete();
        });
        player.play();
    }
}