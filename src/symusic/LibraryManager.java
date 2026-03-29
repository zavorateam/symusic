package symusic;

import javax.microedition.io.Connector;
import javax.microedition.io.file.FileConnection;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.Vector;
import symusic.model.Track;

public class LibraryManager {
    private static LibraryManager instance;
    private Vector tracks = new Vector(); // Список треков

    public static LibraryManager getInstance() {
        if (instance == null) instance = new LibraryManager();
        return instance;
    }

    // Асинхронная загрузка списка файлов
    public void loadLocalLibrary(final String rootPath) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    FileConnection fc = (FileConnection) Connector.open(rootPath, Connector.READ);
                    if (fc.isDirectory()) {
                        Enumeration filelist = fc.list("*.mp3", true); // Только MP3
                        int idCounter = 0;
                        tracks.removeAllElements();
                        
                        while (filelist.hasMoreElements()) {
                            String fileName = (String) filelist.nextElement();
                            String fullPath = rootPath + fileName;
                            
                            // Заглушка парсера ID3. В реальности здесь читаются последние 128 байт файла для ID3v1
                            String title = fileName.substring(0, fileName.length() - 4);
                            String artist = "Unknown Artist";
                            
                            Track t = new Track(idCounter++, title, artist, fullPath, 120);
                            tracks.addElement(t);
                        }
                    }
                    fc.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    public Vector getTracks() {
        return tracks;
    }
}