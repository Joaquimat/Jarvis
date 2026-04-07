package jarvis.voice;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import jarvis.config.Config;
import jarvis.config.SoundEntry;
import jarvis.launcher.AppLauncher;
import jarvis.launcher.AudioPlayer;
import jarvis.tts.JarvisActions;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

import javax.sound.sampled.*;
import java.io.File;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

public class VoiceListener {

    private final Config config;
    private volatile boolean running = true;

    private long lastActivationTime = 0;
    // volatile: escrito pela thread de shutdown (background), lido pela thread de reconhecimento
    private volatile long lastShutdownTime = 0;
    private static final long COOLDOWN_MS = 5000;

    private volatile boolean isShuttingDown = false;

    private long lastCommandTime = 0;
    private static final long COMMAND_COOLDOWN_MS = 3000;

    public VoiceListener(Config config) {
        this.config = config;
        try {
            System.setOut(new PrintStream(System.out, true, "UTF-8"));
            System.setErr(new PrintStream(System.err, true, "UTF-8"));
        } catch (Exception ignored) {}
    }

    public void start() {
        LibVosk.setLogLevel(LogLevel.WARNINGS);

        String modelPath = new File(config.getModelPath()).getAbsolutePath();
        System.out.println("Carregando modelo de voz: " + modelPath);

        File modelDir = new File(modelPath);
        if (!modelDir.exists()) {
            System.out.println("[ERRO] Modelo nao encontrado em: " + modelPath);
            System.out.println("Execute: scripts\\baixar-modelo.bat");
            return;
        }

        System.out.println("Iniciando VOSK...");

        try (Model model = new Model(modelPath);
             Recognizer recognizer = new Recognizer(model, 16000.0f)) {

            System.out.println("Modelo carregado com sucesso!");
            System.out.println();
            System.out.println("========================================");
            System.out.println("  OUVINDO... Diga a frase para ativar!");
            System.out.println("  >> Acorda crianca, papai chegou <<");
            System.out.println("========================================");
            System.out.println();

            AudioFormat format = new AudioFormat(16000, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);

            if (!AudioSystem.isLineSupported(info)) {
                System.out.println("[ERRO] Microfone nao suportado!");
                return;
            }

            TargetDataLine microphone = (TargetDataLine) AudioSystem.getLine(info);
            microphone.open(format);
            microphone.start();

            System.out.println("Microfone iniciado. Pode falar!");
            System.out.println();

            // FIX #1: garante fechamento do microfone mesmo em caso de exceção
            try {
                byte[] buffer = new byte[4096];
                Gson gson = new Gson();

                while (running) {
                    int bytesRead = microphone.read(buffer, 0, buffer.length);

                    if (recognizer.acceptWaveForm(buffer, bytesRead)) {
                        String resultJson = recognizer.getResult();
                        JsonObject result = gson.fromJson(resultJson, JsonObject.class);
                        String text = result.has("text") ? result.get("text").getAsString().trim() : "";

                        if (!text.isEmpty()) {
                            System.out.println("Reconhecido: \"" + text + "\"");
                            if (isActivationPhrase(text)) {
                                activate();
                            } else if (isShutdownPhrase(text)) {
                                shutdownSequence();
                            } else if (!JarvisActions.isBusy()) {
                                // FIX #6: normalize uma única vez e reutiliza
                                String normalized = normalize(text);
                                if (isTimePhrase(normalized)) {
                                    lastCommandTime = System.currentTimeMillis();
                                    JarvisActions.tellTime();
                                } else if (isDatePhrase(normalized)) {
                                    lastCommandTime = System.currentTimeMillis();
                                    JarvisActions.tellDate();
                                } else if (isVolumeUpPhrase(normalized)) {
                                    lastCommandTime = System.currentTimeMillis();
                                    JarvisActions.volumeUp();
                                } else if (isVolumeDownPhrase(normalized)) {
                                    lastCommandTime = System.currentTimeMillis();
                                    JarvisActions.volumeDown();
                                } else if (isMutePhrase(normalized)) {
                                    lastCommandTime = System.currentTimeMillis();
                                    JarvisActions.toggleMute();
                                } else {
                                    int mins = JarvisActions.extractTimerMinutes(normalized);
                                    if (mins > 0 && hasJarvis(normalized)) {
                                        lastCommandTime = System.currentTimeMillis();
                                        JarvisActions.startTimer(mins);
                                    }
                                }
                            }
                        }

                    } else {
                        String partialJson = recognizer.getPartialResult();
                        JsonObject partial = gson.fromJson(partialJson, JsonObject.class);
                        String partialText = partial.has("partial")
                            ? partial.get("partial").getAsString().trim() : "";

                        if (!partialText.isEmpty()) {
                            System.out.print("\rOuvindo: " + partialText + "                    ");
                            if (isActivationPhrase(partialText)) {
                                activate();
                            } else if (isShutdownPhrase(partialText)) {
                                shutdownSequence();
                            }
                        }
                    }
                }
            } finally {
                // FIX #1: sempre libera o microfone, seja saída normal ou exceção
                microphone.stop();
                microphone.close();
            }

        } catch (LineUnavailableException e) {
            System.out.println("[ERRO] Microfone indisponivel: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("[ERRO] " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    private static boolean hasJarvis(String normalizedText) {
        // Variantes diretas do nome
        return normalizedText.contains("jarvis")
            || normalizedText.contains("garvis")
            || normalizedText.contains("jarves")
            || normalizedText.contains("jarviz")
            || normalizedText.contains("jarvys")
            || normalizedText.contains("harvis")
            || normalizedText.contains("hervis")
            || normalizedText.contains("charvis")
            || normalizedText.contains("marvis")
            || normalizedText.contains("tarvis")
            || normalizedText.contains("darvis")
            || normalizedText.contains("arvis")
            || normalizedText.contains("jarbi")
            || normalizedText.contains("jarbis")
            || normalizedText.contains("jarvi ")
            || normalizedText.contains("jarv ")
            // Erros fonéticos comuns do VOSK
            || normalizedText.contains("ja vi")
            || normalizedText.contains("ja vis")
            || normalizedText.contains("james")
            || normalizedText.contains("jovens")
            || normalizedText.contains("jarbas")
            || normalizedText.contains("jarba ")
            || normalizedText.contains("jarba")
            || normalizedText.contains("jabis")
            || normalizedText.contains("gervis")
            || normalizedText.contains("servis")
            || normalizedText.startsWith("ja diz")
            || normalizedText.startsWith("ja que")
            || normalizedText.startsWith("jar ")
            // Qualquer coisa com "jarv" cobre variantes não mapeadas
            || normalizedText.contains("jarv");
    }

    // ── Ativação e descanso ───────────────────────────────────────────────────

    private boolean isActivationPhrase(String text) {
        long now = System.currentTimeMillis();
        if (now - lastActivationTime < COOLDOWN_MS) return false;

        String normalizedText = normalize(text);
        String textNoSpaces   = normalizedText.replace(" ", "");

        List<String> allPhrases = new ArrayList<>(config.getAlternativePhrases());
        allPhrases.add(0, config.getActivationPhrase());

        for (String phrase : allPhrases) {
            if (phrase == null || phrase.isBlank()) continue;
            String normalizedPhrase = normalize(phrase);
            String phraseNoSpaces   = normalizedPhrase.replace(" ", "");
            if (normalizedText.contains(normalizedPhrase)) return true;
            if (textNoSpaces.contains(phraseNoSpaces)) return true;
        }
        return false;
    }

    private void activate() {
        // FIX #2: cooldown marcado na thread de reconhecimento (imediato)
        lastActivationTime = System.currentTimeMillis();
        System.out.println();
        System.out.println(">>> FRASE DETECTADA! Abrindo aplicativos...");

        // Operações bloqueantes rodam em background para não travar o VOSK
        Thread t = new Thread(() -> {
            AppLauncher.launch(config);
            System.out.println(">>> Pronto! Ouvindo novamente...");
            System.out.println();
        }, "jarvis-activate");
        t.setDaemon(true);
        t.start();
    }

    private boolean isShutdownPhrase(String text) {
        if (isShuttingDown) return false;
        long now = System.currentTimeMillis();
        if (now - lastShutdownTime < COOLDOWN_MS) return false;

        String normalizedText = normalize(text);
        String textNoSpaces   = normalizedText.replace(" ", "");

        List<String> allPhrases = new ArrayList<>(config.getShutdownAlternativePhrases());
        allPhrases.add(0, config.getShutdownPhrase());

        for (String phrase : allPhrases) {
            if (phrase == null || phrase.isBlank()) continue;
            String normalizedPhrase = normalize(phrase);
            String phraseNoSpaces   = normalizedPhrase.replace(" ", "");
            if (normalizedText.contains(normalizedPhrase)) return true;
            if (textNoSpaces.contains(phraseNoSpaces)) return true;
        }
        return false;
    }

    private void shutdownSequence() {
        if (isShuttingDown) return;
        // FIX #2: flags marcadas na thread de reconhecimento (imediato)
        isShuttingDown = true;
        lastShutdownTime = System.currentTimeMillis();

        System.out.println();
        System.out.println(">>> HORA DE DESCANSAR! Fechando tudo...");

        // FIX #2: operações bloqueantes em background — VOSK continua rodando
        Thread t = new Thread(() -> {
            try {
                // FIX #5: sem FQCN — List/ArrayList já estão importados
                List<SoundEntry> goodbyeSound = new ArrayList<>();
                goodbyeSound.add(new SoundEntry("audio/bom descanso senhor .m4a", 1.0));
                AudioPlayer.playAll(goodbyeSound);
                Thread.sleep(3500);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            } catch (Exception ignored) {}

            AppLauncher.shutdown(config);
            System.out.println(">>> Até logo!");
            System.out.println();

            lastShutdownTime = System.currentTimeMillis();
            isShuttingDown = false;
        }, "jarvis-shutdown");
        t.setDaemon(true);
        t.start();
    }

    // ── Detecção de comandos (recebem texto JÁ normalizado) ──────────────────

    private boolean isTimePhrase(String n) {
        if (System.currentTimeMillis() - lastCommandTime < COMMAND_COOLDOWN_MS) return false;
        if (!hasJarvis(n)) return false;
        return // Perguntas diretas
               n.contains("que horas")        || n.contains("que hora")
            || n.contains("qual a hora")       || n.contains("qual e a hora")
            || n.contains("qual hora")         || n.contains("qual o horario")
            // Verbos: dizer/falar
            || n.contains("diz as horas")      || n.contains("diz a hora")
            || n.contains("diga as horas")     || n.contains("diga a hora")
            || n.contains("me diz as horas")   || n.contains("me diz a hora")
            || n.contains("me diga as horas")  || n.contains("me diga a hora")
            || n.contains("me informa a hora") || n.contains("me informa as horas")
            || n.contains("fala a hora")       || n.contains("fala as horas")
            || n.contains("me fala a hora")    || n.contains("me fala as horas")
            || n.contains("me fala hora")      || n.contains("fala hora")
            || n.contains("fale a hora")       || n.contains("fale as horas")
            // Com "agora"
            || n.contains("horas agora")       || n.contains("hora agora")
            || n.contains("horas e agora")     || n.contains("hora e agora")
            || n.contains("hora atual")        || n.contains("horas atuais")
            // Com "as"
            || n.contains("as horas")          || n.contains("a hora")
            // Quantas / horário
            || n.contains("quantas horas")     || n.contains("horario")
            || n.contains("que horario")       || n.contains("que horas esta")
            || n.contains("hora certa")        || n.contains("horas certas")
            // Variantes de "quanto" / coloquial
            || n.contains("quanto e a hora")   || n.contains("que hora e essa")
            || n.contains("sabe que horas")    || n.contains("pode me dizer a hora")
            || n.contains("pode me dizer as horas")
            // Erros fonéticos VOSK: H caindo / vogais trocadas
            || n.contains("vi que horas")      || n.contains("vi que hora")
            || n.contains("que oras")          || n.contains("as oras")
            || n.contains("oras sao")          || n.contains("que oras sao")
            || n.contains("horas sao")         || n.contains("hora sao")
            || n.contains("que horas sao")     || n.contains("que hora e")
            || n.contains("horas que sao")
            // Combinações booleanas (captura variantes não listadas)
            || (n.contains("horas") && n.contains("sao"))
            || (n.contains("hora")  && n.contains("agora"))
            || (n.contains("hora")  && n.contains("atual"))
            || (n.contains("horas") && n.contains("atual"));
    }

    private boolean isDatePhrase(String n) {
        if (System.currentTimeMillis() - lastCommandTime < COMMAND_COOLDOWN_MS) return false;
        if (!hasJarvis(n)) return false;
        return // Perguntas diretas
               n.contains("que dia")          || n.contains("qual dia")
            || n.contains("qual o dia")        || n.contains("qual e hoje")
            || n.contains("que dia e hoje")    || n.contains("que dia esta")
            || n.contains("que dia estamos")   || n.contains("que dia e esse")
            // Data
            || n.contains("que data")          || n.contains("qual a data")
            || n.contains("qual e a data")     || n.contains("data de hoje")
            || n.contains("data atual")        || n.contains("qual e a data de hoje")
            // Hoje
            || n.contains("dia e hoje")        || n.contains("dia hoje")
            || n.contains("hoje e que dia")    || n.contains("hoje e dia")
            || n.contains("que hoje")          || n.contains("qual e hoje")
            // Mês / semana
            || n.contains("dia do mes")        || n.contains("dia da semana")
            || n.contains("que mes")           || n.contains("qual mes")
            || n.contains("qual o mes")        || n.contains("que semana")
            || n.contains("quantos do mes")    || n.contains("quantos hoje")
            // Verbos: dizer/falar
            || n.contains("me diz que dia")    || n.contains("me diga que dia")
            || n.contains("me fala que dia")   || n.contains("fala que dia")
            || n.contains("diz que dia")       || n.contains("diga que dia")
            || n.contains("me informa a data") || n.contains("me diz a data")
            // Coloquial
            || n.contains("e hoje")            || n.contains("e que dia")
            // Combinações booleanas
            || (n.contains("dia")  && n.contains("hoje"))
            || (n.contains("data") && n.contains("hoje"))
            || (n.contains("dia")  && n.contains("semana"))
            || (n.contains("dia")  && n.contains("mes"))
            || (n.contains("hoje") && n.contains("mes"));
    }

    private boolean isVolumeUpPhrase(String n) {
        if (System.currentTimeMillis() - lastCommandTime < COMMAND_COOLDOWN_MS) return false;
        if (!hasJarvis(n)) return false;
        return // Verbos + substantivo
               ((n.contains("aumenta") || n.contains("aumentar") || n.contains("aumente"))
                    && (n.contains("volume") || n.contains("som") || n.contains("audio")))
            || ((n.contains("sobe")    || n.contains("subir")    || n.contains("suba"))
                    && (n.contains("volume") || n.contains("som") || n.contains("audio")))
            || ((n.contains("eleva")   || n.contains("elevar"))
                    && (n.contains("volume") || n.contains("som") || n.contains("audio")))
            || ((n.contains("coloca")  || n.contains("deixa")    || n.contains("bota"))
                    && n.contains("mais alto"))
            // Frases diretas
            || n.contains("mais volume")   || n.contains("mais alto")
            || n.contains("maior volume")  || n.contains("mais som")
            || n.contains("sobe o som")    || n.contains("sobe o volume")
            || n.contains("aumenta o som") || n.contains("aumenta o volume")
            || n.contains("volume alto")   || n.contains("som alto")
            || n.contains("volume pra cima") || n.contains("volume para cima")
            || n.contains("coloca no alto")  || n.contains("nivel mais alto")
            || n.contains("som mais alto")   || n.contains("audio mais alto")
            || n.contains("mais barulho")    || n.contains("aumenta ai")
            || n.contains("sobe ai")         || n.contains("aumenta isso")
            // Erros fonéticos
            || n.contains("aumens")        || n.contains("aumemta")
            || n.contains("aumeta")        || n.contains("sobe um pouco");
    }

    private boolean isVolumeDownPhrase(String n) {
        if (System.currentTimeMillis() - lastCommandTime < COMMAND_COOLDOWN_MS) return false;
        if (!hasJarvis(n)) return false;
        return // Verbos + substantivo
               ((n.contains("diminui") || n.contains("diminuir") || n.contains("diminua"))
                    && (n.contains("volume") || n.contains("som") || n.contains("audio")))
            || ((n.contains("baixa")   || n.contains("baixar")   || n.contains("abaixa") || n.contains("abaixar"))
                    && (n.contains("volume") || n.contains("som") || n.contains("audio")))
            || ((n.contains("reduz")   || n.contains("reduzir"))
                    && (n.contains("volume") || n.contains("som") || n.contains("audio")))
            || ((n.contains("coloca")  || n.contains("deixa")    || n.contains("bota"))
                    && n.contains("mais baixo"))
            // Frases diretas
            || n.contains("menos volume")  || n.contains("mais baixo")
            || n.contains("menor volume")  || n.contains("menos som")
            || n.contains("baixa o som")   || n.contains("baixa o volume")
            || n.contains("abaixa o som")  || n.contains("abaixa o volume")
            || n.contains("reduz o volume")|| n.contains("reduz o som")
            || n.contains("volume baixo")  || n.contains("som baixo")
            || n.contains("volume pra baixo") || n.contains("volume para baixo")
            || n.contains("nivel mais baixo") || n.contains("som mais baixo")
            || n.contains("audio mais baixo") || n.contains("menos barulho")
            || n.contains("baixa ai")      || n.contains("diminua")
            || n.contains("baixa isso")    || n.contains("baixa um pouco")
            // Erros fonéticos
            || n.contains("diminue")       || n.contains("diminuie")
            || n.contains("dimiui")        || n.contains("deminui");
    }

    private boolean isMutePhrase(String n) {
        if (System.currentTimeMillis() - lastCommandTime < COMMAND_COOLDOWN_MS) return false;
        if (!hasJarvis(n)) return false;
        return // Silenciar
               n.contains("silencia")      || n.contains("silencio")
            || n.contains("silencioso")    || n.contains("silenciar")
            || n.contains("modo silencioso")
            // Mutar
            || n.contains("muta")          || n.contains("mutar")
            || n.contains("mute")          || n.contains("mutado")
            // Sem som / mudo
            || n.contains("sem som")       || n.contains("sem barulho")
            || n.contains("sem audio")     || n.contains("mudo")
            || n.contains("fica mudo")     || n.contains("fique mudo")
            // Tirar o som
            || n.contains("tira o som")    || n.contains("tira som")
            || n.contains("tira o audio")  || n.contains("tira o barulho")
            || n.contains("tirar o som")   || n.contains("tirar o audio")
            // Cortar
            || n.contains("corta o som")   || n.contains("corta som")
            || n.contains("corta o audio") || n.contains("cortar o som")
            // Desligar
            || n.contains("desliga o audio") || n.contains("desliga audio")
            || n.contains("desliga o som")
            // Parar
            || n.contains("para o som")    || n.contains("para a musica")
            || n.contains("para o barulho")|| n.contains("para de tocar")
            || n.contains("para tudo")
            // Fechar / cancelar
            || n.contains("fecha o som")   || n.contains("cancela o som")
            || n.contains("zera o volume") || n.contains("zero o volume")
            // Calado / quieto
            || n.contains("cala")          || n.contains("fica quieto")
            || n.contains("quieto")        || n.contains("para de falar")
            // Desabilitar
            || n.contains("desabilita o som") || n.contains("desabilita audio")
            // Combinações booleanas
            || (n.contains("desliga") && n.contains("som"))
            || (n.contains("desliga") && n.contains("audio"))
            || (n.contains("tira")    && n.contains("audio"))
            || (n.contains("tira")    && n.contains("barulho"))
            || (n.contains("para")    && n.contains("musica"))
            || (n.contains("fecha")   && n.contains("som"));
    }

    private static String normalize(String text) {
        return text.toLowerCase()
                .replace("ã§", "c")
                .replace("ã£", "a")
                .replace("ã¡", "a")
                .replace("ã©", "e")
                .replace("ã³", "o")
                .replace("ãº", "u")
                .replaceAll("[áàãâä]", "a")
                .replaceAll("[éèêë]", "e")
                .replaceAll("[íìîï]", "i")
                .replaceAll("[óòõôö]", "o")
                .replaceAll("[úùûü]", "u")
                .replaceAll("ç", "c")
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
