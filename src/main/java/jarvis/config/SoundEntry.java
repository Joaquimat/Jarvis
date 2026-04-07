package jarvis.config;

/**
 * Representa um arquivo de áudio com seu volume e duração configuráveis.
 * volume: 0.0 (mudo) até 1.0 (volume máximo). Padrão: 1.0
 * durationSeconds: tempo máximo de reprodução em segundos. 0 ou negativo = duração completa.
 */
public class SoundEntry {

    private String path;
    private double volume = 1.0;
    private int durationSeconds = 0;

    public SoundEntry() {}

    public SoundEntry(String path, double volume) {
        this.path = path;
        this.volume = volume;
    }

    public SoundEntry(String path, double volume, int durationSeconds) {
        this.path = path;
        this.volume = volume;
        this.durationSeconds = durationSeconds;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    /** Retorna o volume garantindo que fique entre 0.0 e 1.0 */
    public double getVolume() {
        return Math.max(0.0, Math.min(1.0, volume));
    }

    public void setVolume(double volume) {
        this.volume = volume;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    @Override
    public String toString() {
        String dur = durationSeconds > 0 ? ", dur=" + durationSeconds + "s" : "";
        return path + " (volume=" + (int)(getVolume() * 100) + "%" + dur + ")";
    }
}


