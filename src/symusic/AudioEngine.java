package symusic;

import javax.microedition.media.*;
import javax.microedition.media.control.VolumeControl;
import java.util.Timer;
import java.util.TimerTask;
import symusic.model.Track;

public class AudioEngine implements PlayerListener {
    private static AudioEngine instance;
    private Player player;
    private VolumeControl volumeControl;
    private boolean playing = false;
    private Timer fadeTimer;

    public static AudioEngine getInstance() {
        if (instance == null) instance = new AudioEngine();
        return instance;
    }

    public void playTrack(final Track track) {
        stop();
        new Thread(new Runnable() {
            public void run() {
                try {
                    // Если локальный файл - используем file://
                    // Если сеть - используем NetworkManager для скачивания в RMS/ФС и затем локальный URL
                    player = Manager.createPlayer(track.path);
                    player.addPlayerListener(AudioEngine.this);
                    player.realize();
                    
                    volumeControl = (VolumeControl) player.getControl("VolumeControl");
                    if (volumeControl != null) {
                        volumeControl.setLevel(0); // Начинаем с тишины
                    }
                    
                    player.prefetch();
                    player.start();
                    playing = true;

                    // Запуск Fade-In
                    startFade(true, track.fadeIn);

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    public void stop() {
        if (player != null) {
            try {
                player.stop();
                player.deallocate();
                player.close();
            } catch (Exception e) {}
            player = null;
        }
        playing = false;
        if (fadeTimer != null) {
            fadeTimer.cancel();
            fadeTimer = null;
        }
    }

    private void startFade(final boolean in, int durationMs) {
        if (volumeControl == null || durationMs <= 0) {
            if (volumeControl != null) volumeControl.setLevel(100);
            return;
        }

        fadeTimer = new Timer();
        final int stepTime = 100;
        final int steps = durationMs / stepTime;
        
        fadeTimer.scheduleAtFixedRate(new TimerTask() {
            int currentStep = 0;
            public void run() {
                if (currentStep > steps || volumeControl == null) {
                    this.cancel();
                    return;
                }
                int level = in ? (currentStep * 100 / steps) : (100 - (currentStep * 100 / steps));
                volumeControl.setLevel(level);
                currentStep++;
            }
        }, 0, stepTime);
    }

    public boolean isPlaying() {
        return playing;
    }

    public int getMediaTime() {
        return player != null ? (int)(player.getMediaTime() / 1000000) : 0; // в секундах
    }

    // Слушатель событий JSR-135 (AutoDJ / авто-переключение)
    public void playerUpdate(Player p, String event, Object eventData) {
        if (event.equals(PlayerListener.END_OF_MEDIA)) {
            playing = false;
            
            // Логика AutoDJ
            AppStateManager state = ((MainMIDlet) MIDlet).getCanvas().state; // Схематичный доступ
            
            if (state.isOffline) {
                // Оффлайн: берем случайный трек из локальной библиотеки
                Vector localTracks = LibraryManager.getInstance().getTracks();
                if (!localTracks.isEmpty()) {
                    int nextIdx = new java.util.Random().nextInt(localTracks.size());
                    Track nextTrack = (Track) localTracks.elementAt(nextIdx);
                    
                    state.history.addElement(state.currentTrack); // Сохраняем в историю
                    state.currentTrack = nextTrack;
                    playTrack(nextTrack);
                }
            } else {
                // Онлайн: Проверяем очередь (Queue). Если пусто - запрашиваем с сервера следующий трек
                if (!state.queue.isEmpty()) {
                    Track nextTrack = (Track) state.queue.firstElement();
                    state.queue.removeElementAt(0);
                    
                    state.currentTrack = nextTrack;
                    // Если трек из сети, кэшируем его и потом играем
                    if (nextTrack.path.startsWith("http")) {
                        String localPath = "file:///e:/music/cache/" + nextTrack.id + ".mp3";
                        NetworkManager.downloadAndCache(nextTrack.path, localPath, new Runnable() {
                            public void run() {
                                nextTrack.path = localPath; // Подменяем путь на локальный
                                playTrack(nextTrack);
                            }
                        });
                    } else {
                        playTrack(nextTrack);
                    }
                }
            }
        }
    }
}