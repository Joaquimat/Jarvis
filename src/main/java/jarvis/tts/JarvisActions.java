package jarvis.tts;

import jarvis.config.Config;
import javazoom.jl.player.Player;

import javax.sound.sampled.*;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ações executáveis pelo Jarvis:
 *  - Falar a hora e a data (TTS via SAPI5 ou Piper neural)
 *  - Controle de volume (aumentar, diminuir, mutar)
 *  - Temporizador por voz
 */
public class JarvisActions {

    // FIX scheduler: 2 threads são suficientes para alarmes
    private static final ScheduledExecutorService scheduler =
            Executors.newScheduledThreadPool(2, r -> {
                Thread t = new Thread(r, "jarvis-timer");
                t.setDaemon(true);
                return t;
            });

    // FIX #4: HttpClient é thread-safe e deve ser reutilizado (não criar um por chamada)
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.ALWAYS)
            .build();

    // Configuração global (definida no startup)
    private static String currentVoiceName   = "Microsoft David Desktop";
    private static int    currentVoiceRate    = 1;
    private static String currentTtsEngine    = "edgetts";
    private static String currentPiperPath    = "piper\\piper.exe";
    private static String currentPiperModel   = "piper\\pt_BR-faber-medium.onnx";
    private static String currentAzureKey     = "";
    private static String currentAzureRegion  = "brazilsouth";
    private static String currentAzureVoice   = "pt-BR-AntonioNeural";
    private static String currentEdgeTtsVoice = "pt-BR-AntonioNeural";

    /** Evita que duas falas ocorram ao mesmo tempo. */
    private static final AtomicBoolean isSpeaking = new AtomicBoolean(false);

    /** Retorna true se o Jarvis ainda está falando (bloqueia novos comandos). */
    public static boolean isBusy() {
        return isSpeaking.get();
    }

    /** Deve ser chamado uma vez antes de qualquer fala, passando o config. */
    public static void init(Config config) {
        currentVoiceName    = config.getVoiceName();
        currentVoiceRate    = config.getVoiceRate();
        currentTtsEngine    = config.getTtsEngine();
        currentPiperPath    = config.getPiperPath();
        currentPiperModel   = config.getPiperModel();
        currentAzureKey     = config.getAzureKey();
        currentAzureRegion  = config.getAzureRegion();
        currentAzureVoice   = config.getAzureVoice();
        currentEdgeTtsVoice = config.getEdgeTtsVoice();

        if ("edgetts".equalsIgnoreCase(currentTtsEngine)) {
            System.out.println("🎙️  Motor de voz: Edge TTS (" + currentEdgeTtsVoice + " — sem conta necessária)");
        } else if ("azure".equalsIgnoreCase(currentTtsEngine)) {
            if (currentAzureKey == null || currentAzureKey.isBlank()
                    || currentAzureKey.equals("COLE_SUA_CHAVE_AQUI")) {
                System.out.println("⚠️  Azure TTS: azureKey não configurada. Usando SAPI5.");
                currentTtsEngine = "sapi5";
            } else {
                System.out.println("🎙️  Motor de voz: Azure TTS (" + currentAzureVoice + ")");
            }
        } else if ("google".equalsIgnoreCase(currentTtsEngine)) {
            System.out.println("🎙️  Motor de voz: Google TTS (pt-BR, sem conta necessária)");
        } else if ("piper".equalsIgnoreCase(currentTtsEngine)) {
            File piperExe = resolveFile(currentPiperPath);
            if (piperExe.exists()) {
                System.out.println("🎙️  Motor de voz: Piper TTS (" + currentPiperModel + ")");
            } else {
                System.out.println("⚠️  Piper não encontrado em: " + piperExe.getAbsolutePath());
                System.out.println("    Execute scripts\\baixar-piper.bat para instalar.");
                System.out.println("    Usando SAPI5 como fallback.");
                currentTtsEngine = "sapi5";
            }
        } else {
            System.out.println("🎙️  Motor de voz: SAPI5 (" + currentVoiceName + ", velocidade: " + currentVoiceRate + ")");
        }
    }

    // ── TTS ──────────────────────────────────────────────────────────────────

    /**
     * Ponto de entrada único para TTS.
     * Gerencia UM único thread + flag isSpeaking.
     * Todos os engines internos são síncronos — sem threads próprias.
     */
    public static void speak(String text) {
        if (!isSpeaking.compareAndSet(false, true)) {
            System.out.println("⏭️  Ignorado (já falando): " + text);
            return;
        }
        System.out.println("🔊 Falando: " + text);
        Thread t = new Thread(() -> {
            try {
                doSpeak(text);
                Thread.sleep(400); // buffer pós-fala: evita eco no microfone
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            } finally {
                isSpeaking.set(false);
            }
        }, "jarvis-tts");
        t.setDaemon(true);
        t.start();
    }

    /** Roteador síncrono — roda dentro do único thread de speak(). */
    private static void doSpeak(String text) {
        System.out.println("🔍 [TTS] engine=" + currentTtsEngine + " | texto=" + text);
        if ("piper".equalsIgnoreCase(currentTtsEngine)) {
            if (!tryPiper(text)) trySapi5(text);
        } else if ("edgetts".equalsIgnoreCase(currentTtsEngine)) {
            if (!tryEdgeTts(text)) trySapi5(text);
        } else if ("azure".equalsIgnoreCase(currentTtsEngine)) {
            if (!tryAzure(text)) trySapi5(text);
        } else if ("google".equalsIgnoreCase(currentTtsEngine)) {
            if (!tryGoogle(text)) trySapi5(text);
        } else {
            trySapi5(text);
        }
    }

    // ── Engines síncronos ─────────────────────────────────────────────────────

    private static boolean tryPiper(String text) {
        System.out.println("🔍 [TTS] → tryPiper()");
        File wavFile = null;
        try {
            File piperExe  = resolveFile(currentPiperPath);
            File modelFile = resolveFile(currentPiperModel);
            if (!piperExe.exists()) {
                System.out.println("⚠️  Piper não encontrado em: " + piperExe.getAbsolutePath());
                return false;
            }
            if (!modelFile.exists()) {
                System.out.println("⚠️  Modelo Piper não encontrado em: " + modelFile.getAbsolutePath());
                return false;
            }

            wavFile = File.createTempFile("jarvis_p_", ".wav");
            wavFile.deleteOnExit();

            ProcessBuilder pb = new ProcessBuilder(
                piperExe.getAbsolutePath(),
                "--model", modelFile.getAbsolutePath(),
                "--output_file", wavFile.getAbsolutePath()
            );
            // Diretório de trabalho = pasta do piper.exe (encontra espeak-ng-data/ e DLLs)
            pb.directory(piperExe.getParentFile());
            pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            // FIX #8: stderr visível no console para facilitar diagnóstico de falhas do Piper
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);

            Process p = pb.start();
            try (java.io.OutputStream stdin = p.getOutputStream()) {
                stdin.write((text + "\n").getBytes(StandardCharsets.UTF_8));
                stdin.flush();
            }

            if (!p.waitFor(20, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                System.out.println("❌ Piper demorou demais (timeout 20s).");
                return false;
            }
            int exitCode = p.exitValue();
            if (exitCode != 0) {
                System.out.println("❌ Piper encerrou com erro (exit=" + exitCode + ").");
                return false;
            }
            if (wavFile.exists() && wavFile.length() > 0) {
                playWav(wavFile);
                return true;
            }
            System.out.println("❌ Piper não gerou áudio (arquivo vazio ou ausente).");
            return false;
        } catch (Exception e) {
            System.out.println("❌ Erro Piper: " + e.getMessage());
            return false;
        } finally {
            if (wavFile != null) wavFile.delete();
        }
    }

    private static boolean tryGoogle(String text) {
        System.out.println("🔍 [TTS] → tryGoogle()");
        File mp3File = null;
        try {
            String[] parts = splitText(text, 200);
            for (String part : parts) {
                String encoded = URLEncoder.encode(part, StandardCharsets.UTF_8);
                String url = "https://translate.google.com/translate_tts"
                           + "?ie=UTF-8&q=" + encoded + "&tl=pt-BR&client=gtx&ttsspeed=0.9";

                // FIX #4: reutiliza HTTP_CLIENT estático
                HttpResponse<byte[]> response = HTTP_CLIENT
                    .send(HttpRequest.newBuilder().uri(URI.create(url))
                        .header("User-Agent",
                            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                        .GET().build(),
                    HttpResponse.BodyHandlers.ofByteArray());

                if (response.statusCode() != 200 || response.body().length == 0) {
                    System.out.println("❌ Google TTS erro " + response.statusCode());
                    return false;
                }
                mp3File = File.createTempFile("jarvis_g_", ".mp3");
                mp3File.deleteOnExit();
                Files.write(mp3File.toPath(), response.body());
                try (FileInputStream fis = new FileInputStream(mp3File)) {
                    new Player(fis).play();
                }
                mp3File.delete();
                mp3File = null;
            }
            return true;
        } catch (Exception e) {
            System.out.println("❌ Erro Google TTS: " + e.getMessage());
            return false;
        } finally {
            if (mp3File != null) mp3File.delete();
        }
    }

    private static boolean trySapi5(String text) {
        System.out.println("🔍 [TTS] → trySapi5()");
        try {
            String safe  = text.replace("'", "").replace("\"", "");
            String voice = currentVoiceName.replace("'", "");
            String psCmd =
                "Add-Type -AssemblyName System.Speech; " +
                "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                "$s.Rate = " + currentVoiceRate + "; " +
                "try { $s.SelectVoice('" + voice + "') } catch {}; " +
                "$s.Speak('" + safe + "')";
            new ProcessBuilder("powershell", "-WindowStyle", "Hidden", "-Command", psCmd)
                    .start().waitFor();
            return true;
        } catch (Exception e) {
            System.out.println("❌ Erro SAPI5: " + e.getMessage());
            return false;
        }
    }

    private static boolean tryAzure(String text) {
        File wavFile = null;
        try {
            String ssml = "<?xml version='1.0' encoding='UTF-8'?>"
                + "<speak version='1.0' xml:lang='pt-BR'>"
                + "<voice name='" + currentAzureVoice + "'>"
                + escapeXml(text) + "</voice></speak>";
            String url = "https://" + currentAzureRegion
                       + ".tts.speech.microsoft.com/cognitiveservices/v1";

            // FIX #4: reutiliza HTTP_CLIENT estático
            HttpResponse<byte[]> response = HTTP_CLIENT
                .send(HttpRequest.newBuilder().uri(URI.create(url))
                    .header("Ocp-Apim-Subscription-Key", currentAzureKey)
                    .header("Content-Type", "application/ssml+xml")
                    .header("X-Microsoft-OutputFormat", "riff-16khz-16bit-mono-pcm")
                    .header("User-Agent", "Jarvis")
                    .POST(HttpRequest.BodyPublishers.ofString(ssml, StandardCharsets.UTF_8))
                    .build(),
                HttpResponse.BodyHandlers.ofByteArray());

            if (response.statusCode() != 200) {
                System.out.println("❌ Azure TTS erro " + response.statusCode());
                return false;
            }
            wavFile = File.createTempFile("jarvis_az_", ".wav");
            wavFile.deleteOnExit();
            Files.write(wavFile.toPath(), response.body());
            playWav(wavFile);
            return true;
        } catch (Exception e) {
            System.out.println("❌ Erro Azure TTS: " + e.getMessage());
            return false;
        } finally {
            if (wavFile != null) wavFile.delete();
        }
    }

    private static boolean tryEdgeTts(String text) {
        try {
            String requestId    = UUID.randomUUID().toString().replace("-", "");
            String connectionId = UUID.randomUUID().toString().replace("-", "");
            String timestamp    = getEdgeTimestamp();
            ByteArrayOutputStream audioBuffer = new ByteArrayOutputStream();
            CountDownLatch latch = new CountDownLatch(1);

            String configMsg = "X-Timestamp:" + timestamp + "\r\n"
                + "Content-Type:application/json; charset=utf-8\r\nPath:speech.config\r\n\r\n"
                + "{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":"
                + "{\"sentenceBoundaryEnabled\":\"false\",\"wordBoundaryEnabled\":\"false\"},"
                + "\"outputFormat\":\"audio-24khz-48kbitrate-mono-mp3\"}}}}";

            String ssmlMsg = "X-RequestId:" + requestId + "\r\n"
                + "Content-Type:application/ssml+xml\r\nX-Timestamp:" + timestamp + "Z\r\n"
                + "Path:ssml\r\n\r\n"
                + "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='pt-BR'>"
                + "<voice name='" + currentEdgeTtsVoice + "'>"
                + "<prosody pitch='+0Hz' rate='+0%' volume='+0%'>"
                + escapeXml(text) + "</prosody></voice></speak>";

            String wsUrl = "wss://speech.platform.bing.com/consumer/speech/synthesize/"
                + "readaloud/edge/v1?TrustedClientToken=6A5AA1D4EAFF4E9FB37E23D68491D6F4"
                + "&ConnectionId=" + connectionId;

            // FIX #4: reutiliza HTTP_CLIENT estático para o WebSocket
            WebSocket ws = HTTP_CLIENT.newWebSocketBuilder()
                .header("Origin", "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .buildAsync(URI.create(wsUrl), new WebSocket.Listener() {
                    @Override public void onOpen(WebSocket webSocket) {
                        webSocket.sendText(configMsg, true)
                                 .thenAccept(ws2 -> ws2.sendText(ssmlMsg, true));
                        webSocket.request(Long.MAX_VALUE);
                    }
                    @Override public CompletionStage<?> onText(WebSocket ws,
                                                               CharSequence d, boolean l) {
                        if (d.toString().contains("Path:turn.end")) latch.countDown();
                        return null;
                    }
                    @Override public CompletionStage<?> onBinary(WebSocket ws,
                                                                  ByteBuffer data, boolean l) {
                        byte[] b = new byte[data.remaining()]; data.get(b);
                        if (b.length >= 2) {
                            int hLen = ((b[0] & 0xFF) << 8) | (b[1] & 0xFF);
                            if (b.length > 2 + hLen) {
                                String hdr = new String(b, 2, hLen, StandardCharsets.US_ASCII);
                                if (hdr.contains("Path:audio"))
                                    audioBuffer.write(b, 2 + hLen, b.length - 2 - hLen);
                            }
                        }
                        return null;
                    }
                    @Override public void onError(WebSocket ws, Throwable e) {
                        System.out.println("⚠️  Edge TTS ws erro: " + e.getMessage());
                        latch.countDown();
                    }
                }).get(10, TimeUnit.SECONDS);

            boolean done = latch.await(30, TimeUnit.SECONDS);
            try { ws.sendClose(WebSocket.NORMAL_CLOSURE, "done"); } catch (Exception ignored) {}

            if (!done || audioBuffer.size() == 0) {
                System.out.println("❌ Edge TTS sem resposta.");
                return false;
            }
            File mp3File = File.createTempFile("jarvis_e_", ".mp3");
            mp3File.deleteOnExit();
            Files.write(mp3File.toPath(), audioBuffer.toByteArray());
            try (FileInputStream fis = new FileInputStream(mp3File)) {
                new Player(fis).play();
            }
            mp3File.delete();
            return true;
        } catch (Exception e) {
            System.out.println("❌ Erro Edge TTS: " + e.getMessage());
            return false;
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    // FIX #7: List/ArrayList agora com imports corretos, sem FQCN
    /** Divide texto em partes de no máximo maxLen chars, respeitando espaços. */
    private static String[] splitText(String text, int maxLen) {
        if (text.length() <= maxLen) return new String[]{text};
        List<String> parts = new ArrayList<>();
        while (text.length() > maxLen) {
            int cut = text.lastIndexOf(' ', maxLen);
            if (cut <= 0) cut = maxLen;
            parts.add(text.substring(0, cut).trim());
            text = text.substring(cut).trim();
        }
        if (!text.isEmpty()) parts.add(text);
        return parts.toArray(new String[0]);
    }

    private static String getEdgeTimestamp() {
        return ZonedDateTime.now(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern(
            "EEE MMM dd yyyy HH:mm:ss 'GMT+0000 (Coordinated Universal Time)'", Locale.ENGLISH));
    }

    private static String escapeXml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;")
                   .replace(">", "&gt;").replace("'", "&apos;").replace("\"", "&quot;");
    }

    /**
     * Reproduz WAV via SourceDataLine + drain().
     * O drain() bloqueia até o HARDWARE terminar de tocar o último sample —
     * elimina o bug do Clip onde STOP dispara prematuramente ao abrir o arquivo.
     */
    private static void playWav(File wavFile) throws Exception {
        try (AudioInputStream rawAis = AudioSystem.getAudioInputStream(wavFile)) {
            AudioFormat base = rawAis.getFormat();
            AudioFormat pcm = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                base.getSampleRate(), 16,
                base.getChannels(),
                base.getChannels() * 2,
                base.getSampleRate(), false
            );
            AudioInputStream ais = AudioSystem.isConversionSupported(pcm, base)
                ? AudioSystem.getAudioInputStream(pcm, rawAis)
                : rawAis;

            DataLine.Info info = new DataLine.Info(SourceDataLine.class, ais.getFormat());
            try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
                line.open(ais.getFormat());
                line.start();
                byte[] buf = new byte[4096];
                int read;
                while ((read = ais.read(buf, 0, buf.length)) != -1) {
                    line.write(buf, 0, read);
                }
                line.drain(); // bloqueia até o hardware terminar — evita corte prematuro
                line.stop();
            }
        }
    }

    /** Resolve caminho absoluto ou relativo ao diretório de trabalho. */
    private static File resolveFile(String path) {
        File f = new File(path);
        return f.isAbsolute() ? f : new File(System.getProperty("user.dir"), path);
    }

    // ── HORA / DATA ───────────────────────────────────────────────────────────

    public static void tellTime() {
        LocalTime now = LocalTime.now();
        int h = now.getHour();
        int m = now.getMinute();
        String msg = m == 0
                ? "Sao " + h + " horas senhor"
                : "Sao " + h + " horas e " + m + " minutos senhor";
        System.out.println("⏰ " + msg);
        speak(msg);
    }

    public static void tellDate() {
        LocalDate today = LocalDate.now();
        String[] months = {
            "janeiro", "fevereiro", "marco", "abril", "maio", "junho",
            "julho", "agosto", "setembro", "outubro", "novembro", "dezembro"
        };
        String[] daysOfWeek = {
            "segunda-feira", "terca-feira", "quarta-feira", "quinta-feira",
            "sexta-feira", "sabado", "domingo"
        };
        String dow   = daysOfWeek[today.getDayOfWeek().getValue() - 1];
        String month = months[today.getMonthValue() - 1];
        String msg = "Hoje e " + dow + ", " + today.getDayOfMonth()
                   + " de " + month + " de " + today.getYear() + ", senhor";
        System.out.println("📅 " + msg);
        speak(msg);
    }

    // ── VOLUME ────────────────────────────────────────────────────────────────

    public static void volumeUp() {
        volumeKey(175, 5);
        System.out.println("🔊 Volume aumentado!");
        speak("Volume aumentado senhor");
    }

    public static void volumeDown() {
        volumeKey(174, 5);
        System.out.println("🔉 Volume diminuido!");
        speak("Volume diminuido senhor");
    }

    public static void toggleMute() {
        volumeKey(173, 1);
        System.out.println("🔇 Volume silenciado/desmutado!");
        speak("Entendido senhor");
    }

    private static void volumeKey(int keyCode, int times) {
        try {
            String psCmd =
                "$wsh = New-Object -ComObject WScript.Shell; " +
                "1.." + times + " | ForEach-Object { " +
                "  $wsh.SendKeys([char]" + keyCode + "); " +
                "  Start-Sleep -Milliseconds 60 }";
            new ProcessBuilder("powershell", "-WindowStyle", "Hidden", "-Command", psCmd).start();
        } catch (Exception e) {
            System.out.println("❌ Erro no controle de volume: " + e.getMessage());
        }
    }

    // ── TEMPORIZADOR ──────────────────────────────────────────────────────────

    public static void startTimer(int minutes) {
        String unit = minutes == 1 ? "minuto" : "minutos";
        System.out.println("⏱️  Alarme definido para " + minutes + " " + unit + "!");
        speak("Certo alarme definido para " + minutes + " " + unit + " senhor");

        scheduler.schedule(() -> {
            System.out.println();
            System.out.println("⏰ ALARME DISPARADO! " + minutes + " " + unit + " se passaram!");

            // FIX #3: aguarda o TTS terminar antes de cada repetição
            for (int i = 0; i < 3; i++) {
                // Espera até que o TTS esteja livre (com timeout de segurança)
                long deadline = System.currentTimeMillis() + 15_000;
                while (isBusy() && System.currentTimeMillis() < deadline) {
                    try { Thread.sleep(200); } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                speak("Atencao senhor seus " + minutes + " " + unit + " acabaram");
                // Aguarda o speak() definir isBusy=true antes da próxima verificação
                try { Thread.sleep(300); } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }, minutes, TimeUnit.MINUTES);
    }

    /**
     * Extrai o número de minutos de uma frase de temporizador JÁ NORMALIZADA
     * (sem acentos, minúsculas). Retorna -1 se não for uma frase de alarme
     * ou se o número não for encontrado.
     */
    public static int extractTimerMinutes(String normalizedText) {
        boolean hasKeyword =
                normalizedText.contains("alarme")            ||
                normalizedText.contains("alarme em")         ||
                normalizedText.contains("define alarme")     ||
                normalizedText.contains("coloca alarme")     ||
                normalizedText.contains("bota alarme")       ||
                normalizedText.contains("cria alarme")       ||
                normalizedText.contains("novo alarme")       ||
                normalizedText.contains("set alarme")        ||
                normalizedText.contains("avisa")             ||
                normalizedText.contains("avisa em")          ||
                normalizedText.contains("me avisa")          ||
                normalizedText.contains("me avisa em")       ||
                normalizedText.contains("alerta em")         ||
                normalizedText.contains("me alerta")         ||
                normalizedText.contains("me alerta em")      ||
                normalizedText.contains("me lembra")         ||
                normalizedText.contains("me lembra em")      ||
                normalizedText.contains("lembra")            ||
                normalizedText.contains("temporizador")      ||
                normalizedText.contains("timer")             ||
                normalizedText.contains("cronometro")        ||
                normalizedText.contains("conta regressiva")  ||
                normalizedText.contains("contagem regressiva") ||
                normalizedText.contains("acorda em")         ||
                normalizedText.contains("me acorda em")      ||
                normalizedText.contains("daqui a")           ||
                normalizedText.contains("daqui em")          ||
                normalizedText.contains("em minutos")        ||
                normalizedText.contains("em horas")          ||
                normalizedText.contains("minutos avisa")     ||
                normalizedText.contains("minutos me avisa")  ||
                normalizedText.contains("bipa em")           ||
                normalizedText.contains("toca em")           ||
                normalizedText.contains("agenda para")       ||
                normalizedText.contains("programa para")     ||
                normalizedText.contains("programa em");
        if (!hasKeyword) return -1;

        Matcher m = Pattern.compile("\\d+").matcher(normalizedText);
        if (m.find()) {
            int n = Integer.parseInt(m.group());
            if (normalizedText.contains("hora") && !normalizedText.contains("minuto")) n *= 60;
            return n > 0 ? n : -1;
        }

        Map<String, Integer> words = new LinkedHashMap<>();
        words.put("meia hora",      30);
        words.put("uma hora",       60);
        words.put("um hora",        60);
        words.put("vinte e cinco",  25);
        words.put("vinte e quatro", 24);
        words.put("vinte e tres",   23);
        words.put("vinte e dois",   22);
        words.put("vinte e uma",    21);
        words.put("vinte e um",     21);
        words.put("dezenove",       19);
        words.put("dezoito",        18);
        words.put("dezessete",      17);
        words.put("dezesseis",      16);
        words.put("quatorze",       14);
        words.put("catorze",        14);
        words.put("treze",          13);
        words.put("quinze",         15);
        words.put("cinquenta",      50);
        words.put("quarenta",       40);
        words.put("trinta",         30);
        words.put("vinte",          20);
        words.put("onze",           11);
        words.put("doze",           12);
        words.put("tres",            3);
        words.put("duas",            2);
        words.put("dois",            2);
        words.put("quatro",          4);
        words.put("cinco",           5);
        words.put("seis",            6);
        words.put("sete",            7);
        words.put("oito",            8);
        words.put("nove",            9);
        words.put("dez",            10);
        words.put("uma",             1);
        words.put("um",              1);

        for (Map.Entry<String, Integer> entry : words.entrySet()) {
            if (normalizedText.contains(entry.getKey())) {
                int n = entry.getValue();
                if (normalizedText.contains("hora") && !entry.getKey().contains("hora")) n *= 60;
                return n;
            }
        }
        return -1;
    }
}

