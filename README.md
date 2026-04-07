# 🤖 JARVIS — Assistente de Voz Pessoal

![Java](https://img.shields.io/badge/Java-11%2B-orange?logo=openjdk)
![Maven](https://img.shields.io/badge/Maven-3.6%2B-blue?logo=apachemaven)
![Platform](https://img.shields.io/badge/Platform-Windows-lightgrey?logo=windows)
![Offline](https://img.shields.io/badge/Reconhecimento%20de%20voz-Offline-green)

Assistente de voz offline para Windows que reconhece comandos em **português**, abre aplicativos, responde a hora/data, controla o volume e define alarmes — tudo por voz.

---

## 🛠️ Tecnologias utilizadas

| Tecnologia | Versão | Função |
|------------|--------|--------|
| **Java** | 11+ | Linguagem principal |
| **Maven** | 3.6+ | Gerenciamento de dependências |
| **VOSK** | 0.3.32 | Reconhecimento de voz offline (modelo pt-BR) |
| **Piper TTS** | — | Síntese de voz neural offline |
| **Edge TTS** | — | Síntese de voz neural online (sem conta) |
| **Azure TTS** | — | Síntese de voz neural online (requer conta) |
| **Google TTS** | — | Síntese de voz online (sem conta) |
| **SAPI5** | — | Voz do Windows (fallback) |
| **JLayer** | 1.0.1 | Reprodução de MP3 |
| **Gson** | 2.10.1 | Leitura do `config.json` |
| **JNA** | 5.13.0 | Carregamento das DLLs nativas do VOSK |

---

## 📋 Pré-requisitos

Antes de usar o Jarvis, instale:

| Requisito | Versão mínima | Download |
|-----------|--------------|---------|
| **Java JDK** | 11 ou superior | https://adoptium.net |
| **Apache Maven** | 3.6 ou superior | https://maven.apache.org/download.cgi |

> 💡 **Dica rápida para instalar Maven:**
> ```
> winget install Apache.Maven
> ```
> Ou via Scoop: `scoop install maven`

---

## 🚀 Primeira vez? Siga estes passos

### Passo 1 — Baixar o modelo de voz (~50 MB)
```
Execute: scripts\baixar-modelo.bat
```
Aguarde o download. O modelo fica salvo na pasta `model-pt\`.

### Passo 2 — Baixar o motor de voz Piper (opcional, recomendado)
```
Execute: scripts\baixar-piper.bat
```
Escolha a voz desejada. O Piper gera uma voz neural muito mais natural que o Windows padrão.

### Passo 3 — Configurar seus aplicativos
```
Execute: configurar.bat
```
Adicione os programas e URLs que devem abrir quando você disser a frase de ativação.

### Passo 4 — Iniciar o Jarvis
```
Execute: rodar.bat
```

---

## 🎙️ Como usar

### Frase de ativação
Diga a frase para abrir todos os seus apps configurados:
```
"Acorda criança, papai chegou"
```

### Frase de descanso
Diga para fechar tudo e abrir o menu de desligamento do Windows:
```
"Hora de descansar meu filho"
```

### Comandos disponíveis
Todos os comandos precisam conter a palavra **"Jarvis"**:

| Comando | Exemplos de frase |
|---------|------------------|
| ⏰ **Hora** | "Jarvis, que horas são?" / "Jarvis, me fala a hora" |
| 📅 **Data** | "Jarvis, que dia é hoje?" / "Jarvis, qual a data?" |
| 🔊 **Volume +** | "Jarvis, aumenta o volume" / "Jarvis, sobe o som" |
| 🔉 **Volume -** | "Jarvis, diminui o volume" / "Jarvis, baixa o som" |
| 🔇 **Silenciar** | "Jarvis, silencia" / "Jarvis, sem som" |
| ⏱️ **Alarme** | "Jarvis, coloca alarme em 10 minutos" / "Jarvis, me avisa em 30 minutos" |

---

## ⚙️ Configuração

### Via interface interativa (recomendado)
```
Execute: configurar.bat
```
Permite adicionar/remover apps e URLs, alterar a frase de ativação e trocar o motor de voz — sem precisar editar nenhum arquivo.

### Via arquivo direto
Edite o arquivo `config.json` para configurações avançadas:

```json
{
  "ttsEngine": "piper",
  "activationPhrase": "acorda crianca papai chegou",
  "shutdownPhrase": "hora de descansar meu fi",
  "apps": [
    "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe"
  ],
  "urls": [
    "https://www.youtube.com"
  ],
  "sounds": [
    {"path": "audio/meu-audio.mp3", "volume": 0.8}
  ]
}
```

### Motores de voz disponíveis (`ttsEngine`)

| Motor | Qualidade | Requer internet | Requer conta |
|-------|-----------|----------------|--------------|
| `piper` | ⭐⭐⭐⭐⭐ Neural offline | ❌ | ❌ |
| `edgetts` | ⭐⭐⭐⭐⭐ Neural online | ✅ | ❌ |
| `google` | ⭐⭐⭐⭐ | ✅ | ❌ |
| `sapi5` | ⭐⭐ Voz do Windows | ❌ | ❌ |
| `azure` | ⭐⭐⭐⭐⭐ Neural online | ✅ | ✅ Pago |

---

## 🔧 Scripts auxiliares

| Script | Função |
|--------|--------|
| `rodar.bat` | Inicia o Jarvis |
| `configurar.bat` | Interface de configuração |
| `scripts\baixar-modelo.bat` | Baixa o modelo de reconhecimento de voz |
| `scripts\baixar-piper.bat` | Baixa e instala o motor de voz Piper |
| `scripts\registrar-startup.bat` | Faz o Jarvis iniciar com o Windows |
| `scripts\remover-startup.bat` | Remove o Jarvis do startup do Windows |

---

## 📁 Estrutura do projeto

```
Jarvis/
├── rodar.bat               ← Inicia o Jarvis
├── configurar.bat          ← Configurações
├── config.json             ← Configuração principal
├── pom.xml                 ← Dependências Java (Maven)
│
├── audio/                  ← Áudios de ativação e descanso
├── piper/                  ← Motor de voz neural (após instalar)
├── model-pt/               ← Modelo de reconhecimento de voz (após instalar)
├── libs/                   ← Bibliotecas nativas (VOSK)
├── scripts/                ← Scripts auxiliares
│
└── src/main/java/jarvis/
    ├── Jarvis.java         ← Entrada principal
    ├── config/             ← Modelos de configuração
    ├── voice/              ← Reconhecimento de voz (VOSK)
    ├── tts/                ← Síntese de voz (TTS engines)
    └── launcher/           ← Abertura de apps e reprodução de áudio
```

---

## ❓ Problemas comuns

**"Modelo de voz não encontrado"**
→ Execute `scripts\baixar-modelo.bat` primeiro.

**"Maven não encontrado"**
→ Instale o Maven: `winget install Apache.Maven`
→ Após instalar, feche e abra o terminal novamente.

**"Java não encontrado" ou "Java 8 detectado"**
→ Instale o Java 11+: https://adoptium.net

**Jarvis não reconhece a frase de ativação**
→ Fale de forma clara e pausada.
→ Adicione variações da frase em `configurar.bat` → opção 5.

**Voz do Piper não sai / Jarvis fica em silêncio**
→ Execute `scripts\baixar-piper.bat` para instalar/reinstalar o Piper.
→ Ou troque o motor de voz em `configurar.bat` → opção 6.

**Jarvis abre os apps mas não fala nada**
→ Verifique se o `ttsEngine` está configurado corretamente no `config.json`.
→ Tente trocar para `edgetts` (não precisa instalar nada).

---

## 📜 Licença

Este projeto está licenciado sob a licença MIT. Veja o arquivo [LICENSE](LICENSE) para mais detalhes.

---

## 📅 Histórico de versões

| Data | Versão | Descrição |
|------|--------|-----------|
| 2023-10-01 | 1.0.0 | Lançamento inicial |
| 2023-10-15 | 1.1.0 | Adicionada opção de voz Piper |
| 2023-10-20 | 1.1.1 | Correção de bugs e melhorias gerais |
