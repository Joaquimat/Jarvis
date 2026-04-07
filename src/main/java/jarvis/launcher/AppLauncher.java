                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             package jarvis.launcher;

import jarvis.config.Config;
import jarvis.config.SoundEntry;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.List;

public class AppLauncher {

    public static void launch(Config config) {
        List<String> apps = config.getApps();
        List<String> urls = config.getUrls();
        List<SoundEntry> sounds = config.getSounds();

        // Toca os áudios configurados imediatamente (em background)
        if (sounds != null && !sounds.isEmpty()) {
            AudioPlayer.playAll(sounds);
        }

        boolean hasAnything = (apps != null && !apps.isEmpty()) || (urls != null && !urls.isEmpty());

        if (!hasAnything && (sounds == null || sounds.isEmpty())) {
            System.out.println("⚠️  Nenhum app configurado! Edite o arquivo config.json");
            System.out.println("   Adicione os caminhos dos seus programas na seção \"apps\"");
            return;
        }

        // Abre os executáveis configurados
        if (apps != null) {
            for (String appPath : apps) {
                openApp(appPath);
                sleep(800);
            }
        }

        // Abre URLs no navegador padrão
        if (urls != null) {
            for (String url : urls) {
                openUrl(url);
                sleep(800);
            }
        }
    }

    /**
     * Fecha todos os aplicativos da lista de configuração,
     * todas as janelas abertas do Windows Explorer (arquivos/pastas)
     * e todos os demais programas com janela visível,
     * depois exibe o diálogo de desligamento do Windows
     * (igual ao Alt+F4 na área de trabalho: Desligar, Reiniciar, Suspender...).
     */
    public static void shutdown(Config config) {
        List<String> apps = config.getApps();

        System.out.println("💤 Fechando aplicativos...");

        // 1. Fecha processos configurados explicitamente
        if (apps != null) {
            for (String appPath : apps) {
                String processName = new File(appPath).getName();
                killProcess(processName);
                sleep(300);
            }
        }

        // 2. Fecha TODAS as janelas abertas do Windows Explorer (File Explorer)
        try {
            Runtime.getRuntime().exec(new String[]{
                "powershell", "-WindowStyle", "Hidden", "-Command",
                "(New-Object -ComObject Shell.Application).Windows() | ForEach-Object { $_.Quit() }"
            }).waitFor();
            System.out.println("✅ Janelas do Explorer fechadas");
            sleep(500);
        } catch (Exception e) {
            System.out.println("⚠️  Não foi possível fechar janelas do Explorer: " + e.getMessage());
        }

        // 3. Fecha todos os demais aplicativos com janela visível
        //    (ignora: explorer (shell), java/Jarvis, processos do sistema)
        try {
            String psClose =
                "Get-Process | Where-Object { " +
                "  $_.MainWindowTitle -ne '' -and " +
                "  $_.ProcessName -notmatch '^(explorer|java|javaw|powershell|cmd|svchost|dwm|winlogon|csrss|lsass|smss|wininit)$' " +
                "} | ForEach-Object { " +
                "  Write-Output ('Fechando: ' + $_.ProcessName); " +
                "  Stop-Process -Id $_.Id -Force -ErrorAction SilentlyContinue " +
                "}";
            Process p = Runtime.getRuntime().exec(new String[]{
                "powershell", "-WindowStyle", "Hidden", "-Command", psClose
            });
            BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println("✅ " + line);
            }
            p.waitFor();
            sleep(500);
        } catch (Exception e) {
            System.out.println("⚠️  Erro ao fechar outros apps: " + e.getMessage());
        }

        // Aguarda o sistema estabilizar antes de exibir o diálogo
        sleep(1500);

        System.out.println("🖥️  Abrindo opções de desligamento...");

        // Exibe o mesmo diálogo do Alt+F4 na área de trabalho
        try {
            File tempVbs = File.createTempFile("jarvis_sd_", ".vbs");
            tempVbs.deleteOnExit();
            try (PrintWriter pw = new PrintWriter(tempVbs, "UTF-8")) {
                pw.println("Set oShell = CreateObject(\"Shell.Application\")");
                pw.println("oShell.ShutdownWindows()");
            }
            new ProcessBuilder("wscript.exe", tempVbs.getAbsolutePath()).start();
        } catch (Exception e) {
            System.out.println("❌ Erro ao abrir diálogo de desligamento: " + e.getMessage());
            try {
                Runtime.getRuntime().exec(new String[]{
                    "powershell", "-ExecutionPolicy", "Bypass", "-Command",
                    "(New-Object -ComObject Shell.Application).ShutdownWindows()"
                });
            } catch (Exception ex) {
                System.out.println("❌ Fallback também falhou: " + ex.getMessage());
            }
        }
    }

    private static void killProcess(String processName) {
        try {
            Process p = Runtime.getRuntime().exec(
                new String[]{"taskkill", "/F", "/IM", processName}
            );
            p.waitFor();
            System.out.println("✅ Fechado: " + processName.replace(".exe", ""));
        } catch (Exception e) {
            System.out.println("⚠️  Não foi possível fechar: " + processName);
        }
    }

    private static void openApp(String appPath) {
        File file = new File(appPath);
        if (!file.exists()) {
            System.out.println("⚠️  Não encontrado: " + appPath);
            System.out.println("    Verifique o caminho no config.json");
            return;
        }

        try {
            new ProcessBuilder(appPath).start();
            System.out.println("✅ Abrindo: " + file.getName().replace(".exe", ""));
        } catch (Exception e) {
            System.out.println("❌ Erro ao abrir: " + appPath);
            System.out.println("   " + e.getMessage());
        }
    }

    private static void openUrl(String url) {
        try {
            Runtime.getRuntime().exec(new String[]{"rundll32", "url.dll,FileProtocolHandler", url});
            System.out.println("✅ Abrindo URL: " + url);
        } catch (Exception e) {
            System.out.println("❌ Erro ao abrir URL: " + url);
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {}
    }
}

