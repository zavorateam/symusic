package symusic;

import javax.microedition.io.Connector;
import javax.microedition.io.HttpConnection;
import javax.microedition.io.file.FileConnection;
import java.io.InputStream;
import java.io.OutputStream;

public class NetworkManager {
    
    // Скачивание трека во временную папку (кэш)
    public static void downloadAndCache(final String url, final String savePath, final Runnable onComplete) {
        new Thread(new Runnable() {
            public void run() {
                HttpConnection httpConn = null;
                FileConnection fileConn = null;
                InputStream is = null;
                OutputStream os = null;
                
                try {
                    httpConn = (HttpConnection) Connector.open(url);
                    httpConn.setRequestMethod(HttpConnection.GET);
                    
                    if (httpConn.getResponseCode() == HttpConnection.HTTP_OK) {
                        is = httpConn.openInputStream();
                        
                        // Открываем локальный файл для записи
                        fileConn = (FileConnection) Connector.open(savePath, Connector.READ_WRITE);
                        if (!fileConn.exists()) {
                            fileConn.create();
                        } else {
                            fileConn.truncate(0); // Очищаем старый кэш
                        }
                        os = fileConn.openOutputStream();
                        
                        // Буфер 4KB - оптимально для Symbian/J2ME
                        byte[] buffer = new byte[4096];
                        int bytesRead;
                        while ((bytesRead = is.read(buffer)) != -1) {
                            os.write(buffer, 0, bytesRead);
                        }
                        
                        if (onComplete != null) {
                            onComplete.run(); // Уведомляем об успешной загрузке
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    // Обязательное освобождение ресурсов в J2ME!
                    try { if (is != null) is.close(); } catch (Exception e) {}
                    try { if (os != null) os.close(); } catch (Exception e) {}
                    try { if (fileConn != null) fileConn.close(); } catch (Exception e) {}
                    try { if (httpConn != null) httpConn.close(); } catch (Exception e) {}
                }
            }
        }).start();
    }
}