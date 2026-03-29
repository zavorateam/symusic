package symusic.model;

public class Track {
    public int id;
    public String title;
    public String artist;
    public String path;       // Путь (file:/// или http://)
    public int duration;
    public String coverPath;  // Путь к файлу обложки
    public int bpm;
    public int fadeIn;        // в миллисекундах
    public int fadeOut;

    public Track(int id, String title, String artist, String path, int bpm) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.path = path;
        this.bpm = bpm;
    }
}