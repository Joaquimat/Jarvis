package jarvis.config;

import com.google.gson.Gson;

import java.io.File;
import java.nio.file.Files;

public class ConfigLoader {

    public static Config load(String configPath) {
        File file = new File(configPath);

        if (!file.exists()) {
            System.out.println("⚠️  config.json não encontrado! Usando configuração padrão.");
            System.out.println("    Crie um arquivo config.json na pasta raiz do projeto.");
            return new Config();
        }

        try {
            String json = new String(Files.readAllBytes(file.toPath()));
            Gson gson = new Gson();
            Config config = gson.fromJson(json, Config.class);
            System.out.println("✅ config.json carregado com sucesso!");
            return config;
        } catch (Exception e) {
            System.err.println("❌ Erro ao ler config.json: " + e.getMessage());
            return new Config();
        }
    }
}

