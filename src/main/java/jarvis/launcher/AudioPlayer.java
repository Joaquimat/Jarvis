package jarvis.launcher;

import jarvis.config.SoundEntry;
import javazoom.jl.player.Player;

import java.io.File;
import java.io.FileInputStream;
import java.util.List;

public class AudioPlayer {

    /**
     * Toca todos os arquivos de áudio configurados em threads separadas (não bloqueia).
     * Suporta controle de volume individual por arquivo (0.0 = mudo, 1.0 = máximo).
     */
    public static void playAll(List<SoundEntry> soundEntries) {
        if (soundEntries == null || soundEntries.isEmpty()) return;

        for (SoundEntry entry : soundEntries) {
            if (entry == null || entry.getPath() == null) continue;

            File file = new File(entry.getPath());

            // Tenta como caminho relativo ao diretório de trabalho se não existir
            if (!file.isAbsolute() || !file.exists()) {
                file = new File(System.getProperty("user.dir"), entry.getPath());
            }

            if (!file.exists()) {
                System.out.println("⚠️  Áudio não encontrado: " + entry.getPath());
                continue;
            }

            double volume = entry.getVolume();
            int durationSeconds = entry.getDurationSeconds();
            String ext = getExtension(file.getName()).toLowerCase();

            String durInfo = durationSeconds > 0 ? ", duração: " + durationSeconds + "s" : "";
            System.out.println("🎵 Tocando: " + file.getName() + " (volume: " + (int)(volume * 100) + "%" + durInfo + ")");

            if (ext.equals("mp3") && volume >= 1.0) {
                // MP3 com volume máximo: usa JLayer (mais leve)
                playMp3(file, durationSeconds);
            } else {
                // Todos os outros formatos (M4A, WAV, etc.) ou MP3 com volume customizado:
                // usa PowerShell MediaPlayer que suporta volume nativo
                playWithVolume(file, volume, durationSeconds);
            }
        }
    }

    /**
     * Toca MP3 usando JLayer em uma thread separada (não bloqueia o programa).
     * Usado apenas quando volume = 1.0 (sem necessidade de ajuste).
     * durationSeconds > 0 limita a reprodução ao tempo indicado.
     */
    private static void playMp3(File file, int durationSeconds) {
        Thread t = new Thread(() -> {
            try (FileInputStream fis = new FileInputStream(file)) {
                Player player = new Player(fis);
                if (durationSeconds > 0) {
                    Thread playerThread = new Thread(() -> {
                        try { player.play(); } catch (Exception ignored) {}
                    });
                    playerThread.setDaemon(true);
                    playerThread.start();
                    playerThread.join(durationSeconds * 1000L);
                    player.close();
                } else {
                    player.play();
                }
            } catch (Exception e) {
                System.out.println("❌ Erro ao tocar áudio: " + file.getName() + " - " + e.getMessage());
            }
        });
        t.setDaemon(true);
        t.start();
    }

    /**
     * Toca qualquer formato de áudio via PowerShell Windows Media Foundation,
     * com controle de volume (0.0 a 1.0). Suporta MP3, M4A, WAV, etc.
     * durationSeconds > 0 limita a reprodução ao tempo indicado.
     */
    private static void playWithVolume(File file, double volume, int durationSeconds) {
        try {
            String filePath = file.getAbsolutePath().replace("\\", "/");
            double safeVolume = Math.max(0.0, Math.min(1.0, volume));

            String sleepPart;
            if (durationSeconds > 0) {
                sleepPart = "Start-Sleep -Seconds " + durationSeconds;
            } else {
                sleepPart =
                    "Start-Sleep -Milliseconds 800; " +
                    "$timeout = 0; " +
                    "while ($p.NaturalDuration.HasTimeSpan -eq $false -and $timeout -lt 100) { Start-Sleep -Milliseconds 100; $timeout++ }; " +
                    "if ($p.NaturalDuration.HasTimeSpan) { " +
                    "  $dur = [Math]::Ceiling($p.NaturalDuration.TimeSpan.TotalSeconds); " +
                    "  Start-Sleep -Seconds $dur " +
                    "} else { Start-Sleep -Seconds 60 }";
            }

            String psCommand =
                "Add-Type -AssemblyName PresentationCore; " +
                "$p = New-Object System.Windows.Media.MediaPlayer; " +
                "$p.Open([uri]'file:///" + filePath + "'); " +
                "$p.Volume = " + String.format("%.2f", safeVolume).replace(",", ".") + "; " +
                "$p.Play(); " +
                sleepPart + "; " +
                "$p.Close()";

            new ProcessBuilder("powershell.exe", "-WindowStyle", "Hidden", "-Command", psCommand).start();
        } catch (Exception e) {
            System.out.println("❌ Erro ao tocar áudio: " + file.getName() + " - " + e.getMessage());
            try {
                Runtime.getRuntime().exec("cmd /c start \"\" \"" + file.getAbsolutePath() + "\"");
            } catch (Exception ex) {
                System.out.println("❌ Fallback também falhou: " + ex.getMessage());
            }
        }
    }

    private static String getExtension(String fileName) {
        int i = fileName.lastIndexOf('.');
        return i >= 0 ? fileName.substring(i + 1) : "";
    }
}

