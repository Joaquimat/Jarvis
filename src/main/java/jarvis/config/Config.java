package jarvis.config;

import java.util.ArrayList;
import java.util.List;

public class Config {

    private String activationPhrase = "acorda crianca papai chegou";
    private List<String> alternativePhrases = new ArrayList<>();
    private String shutdownPhrase = "hora de descansar meu fi";
    private List<String> shutdownAlternativePhrases = new ArrayList<>();
    private String modelPath = "model-pt";
    private List<String> apps = new ArrayList<>();
    private List<String> urls = new ArrayList<>();
    private List<SoundEntry> sounds = new ArrayList<>();
    private String voiceName = "Microsoft Maria Desktop";
    private int voiceRate = 1;
    private String ttsEngine = "sapi5";
    private String piperPath = "piper\\piper.exe";
    private String piperModel = "piper\\pt_BR-faber-medium.onnx";
    private String azureKey = "";
    private String azureRegion = "brazilsouth";
    private String azureVoice = "pt-BR-AntonioNeural";
    private String edgeTtsVoice = "pt-BR-AntonioNeural";

    public String getActivationPhrase() {
        return activationPhrase != null ? activationPhrase : "acorda crianca papai chegou";
    }

    public void setActivationPhrase(String activationPhrase) {
        this.activationPhrase = activationPhrase;
    }

    public List<String> getAlternativePhrases() {
        return alternativePhrases != null ? alternativePhrases : new ArrayList<>();
    }

    public void setAlternativePhrases(List<String> alternativePhrases) {
        this.alternativePhrases = alternativePhrases;
    }

    public String getShutdownPhrase() {
        return shutdownPhrase != null ? shutdownPhrase : "hora de descansar meu fi";
    }

    public void setShutdownPhrase(String shutdownPhrase) {
        this.shutdownPhrase = shutdownPhrase;
    }

    public List<String> getShutdownAlternativePhrases() {
        return shutdownAlternativePhrases != null ? shutdownAlternativePhrases : new ArrayList<>();
    }

    public void setShutdownAlternativePhrases(List<String> shutdownAlternativePhrases) {
        this.shutdownAlternativePhrases = shutdownAlternativePhrases;
    }

    public String getModelPath() {
        return modelPath != null ? modelPath : "model-pt";
    }

    public void setModelPath(String modelPath) {
        this.modelPath = modelPath;
    }

    public List<String> getApps() {
        return apps != null ? apps : new ArrayList<>();
    }

    public void setApps(List<String> apps) {
        this.apps = apps;
    }

    public List<String> getUrls() {
        return urls != null ? urls : new ArrayList<>();
    }

    public void setUrls(List<String> urls) {
        this.urls = urls;
    }

    public List<SoundEntry> getSounds() {
        return sounds != null ? sounds : new ArrayList<>();
    }

    public void setSounds(List<SoundEntry> sounds) {
        this.sounds = sounds;
    }

    public String getVoiceName() {
        return voiceName != null ? voiceName : "Microsoft Maria Desktop";
    }

    public void setVoiceName(String voiceName) {
        this.voiceName = voiceName;
    }

    public int getVoiceRate() {
        return voiceRate;
    }

    public void setVoiceRate(int voiceRate) {
        this.voiceRate = voiceRate;
    }

    public String getTtsEngine() {
        return ttsEngine != null ? ttsEngine : "sapi5";
    }

    public void setTtsEngine(String ttsEngine) {
        this.ttsEngine = ttsEngine;
    }

    public String getPiperPath() {
        return piperPath != null ? piperPath : "piper\\piper.exe";
    }

    public void setPiperPath(String piperPath) {
        this.piperPath = piperPath;
    }

    public String getPiperModel() {
        return piperModel != null ? piperModel : "piper\\pt_BR-faber-medium.onnx";
    }

    public void setPiperModel(String piperModel) {
        this.piperModel = piperModel;
    }

    public String getAzureKey() {
        return azureKey != null ? azureKey : "";
    }

    public void setAzureKey(String azureKey) {
        this.azureKey = azureKey;
    }

    public String getAzureRegion() {
        return azureRegion != null ? azureRegion : "brazilsouth";
    }

    public void setAzureRegion(String azureRegion) {
        this.azureRegion = azureRegion;
    }

    public String getAzureVoice() {
        return azureVoice != null ? azureVoice : "pt-BR-AntonioNeural";
    }

    public void setAzureVoice(String azureVoice) {
        this.azureVoice = azureVoice;
    }

    public String getEdgeTtsVoice() {
        return edgeTtsVoice != null ? edgeTtsVoice : "pt-BR-AntonioNeural";
    }

    public void setEdgeTtsVoice(String edgeTtsVoice) {
        this.edgeTtsVoice = edgeTtsVoice;
    }
}

