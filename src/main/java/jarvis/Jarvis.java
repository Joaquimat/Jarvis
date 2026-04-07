package jarvis;

import jarvis.config.Config;
import jarvis.config.ConfigLoader;
import jarvis.tts.JarvisActions;
import jarvis.voice.VoiceListener;

import java.io.File;
import java.nio.file.Files;

public class Jarvis {

    private static final File PID_FILE = new File("jarvis.pid");

    public static void main(String[] args) {
        encerrarInstanciaAnterior();
        printBanner();

        Config config = ConfigLoader.load("config.json");

        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║            CONFIGURAÇÃO ATUAL            ║");
        System.out.println("╠══════════════════════════════════════════╣");
        System.out.println("║  Ativar : \"Acorda criança, papai chegou\" ║");
        System.out.println("║  Descanso: \"Hora de descansar meu fi\"    ║");
        System.out.println("║  Apps  : " + config.getApps().size() + " configurado(s)" + "                        ║".substring(String.valueOf(config.getApps().size()).length()));
        System.out.println("╠══════════════════════════════════════════╣");
        System.out.println("║           COMANDOS DISPONÍVEIS           ║");
        System.out.println("╠══════════════════════════════════════════╣");
        System.out.println("║  ⏰ \"Jarvis, que horas são?\"             ║");
        System.out.println("║  📅 \"Jarvis, que dia é hoje?\"           ║");
        System.out.println("║  🔊 \"Jarvis, aumenta o volume\"          ║");
        System.out.println("║  🔉 \"Jarvis, diminui o volume\"          ║");
        System.out.println("║  🔇 \"Jarvis, silencia\"                  ║");
        System.out.println("║  ⏱️  \"Jarvis, alarme em X minutos\"      ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.println();

        JarvisActions.init(config);
        VoiceListener listener = new VoiceListener(config);
        listener.start();
    }

    private static void encerrarInstanciaAnterior() {
        if (PID_FILE.exists()) {
            try {
                String oldPid = Files.readString(PID_FILE.toPath()).trim();
                if (!oldPid.isEmpty()) {
                    System.out.println("⚠️  Encerrando instância anterior do Jarvis (PID " + oldPid + ")...");
                    new ProcessBuilder("taskkill", "/PID", oldPid, "/F", "/T")
                            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                            .redirectError(ProcessBuilder.Redirect.DISCARD)
                            .start()
                            .waitFor();
                    Thread.sleep(600);
                    System.out.println("✅ Instância anterior encerrada.");
                }
            } catch (Exception e) {
                // ignorado
            }
            PID_FILE.delete();
        }

        long pid = ProcessHandle.current().pid();
        try {
            Files.writeString(PID_FILE.toPath(), String.valueOf(pid));
        } catch (Exception e) {
            System.out.println("⚠️  Não foi possível gravar jarvis.pid: " + e.getMessage());
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try { PID_FILE.delete(); } catch (Exception ignored) {}
        }));
    }

    private static void printBanner() {
        System.out.println();
        System.out.println("  ╔══════════════════════════════════════════╗");
        System.out.println("  ║        🤖  J A R V I S  🤖              ║");
        System.out.println("  ║   Seu assistente de voz pessoal          ║");
        System.out.println("  ║   Diga a frase secreta para ativar!      ║");
        System.out.println("  ╚══════════════════════════════════════════╝");
        System.out.println();
    }
}
