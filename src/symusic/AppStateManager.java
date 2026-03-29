package symusic;
import symusic.model.Track;
import java.util.Vector;

public class AppStateManager {
    // Состояния экрана
    public static final int STATE_HOME = 0;
    public static final int STATE_PLAYER = 1;
    public static final int STATE_LIBRARY = 2;
    public static final int STATE_SETTINGS = 3;

    // Состояния Popup
    public static final int POPUP_NONE = 0;
    public static final int POPUP_LIBRARY = 1;
    public static final int POPUP_PLAYER = 2;

    public int currentState = STATE_HOME;
    public int previousState = STATE_HOME;
    public int popupState = POPUP_NONE;

    // Глобальные переменные UI
    public int scrollY = 0;
    public int targetScrollY = 0; // Для плавной прокрутки
    
    // Плеер
    public Track currentTrack = null;
    public Vector queue = new Vector();
    public Vector history = new Vector();
    public boolean isOffline = false;

    // Настройки
    public boolean fakeVisualizer = true;
    public int themeColor1 = 0x111111;
    public int themeColor2 = 0x444444;

    public void changeState(int newState) {
        // Жесткое правило: нельзя в плеер, если ничего не играет
        if (newState == STATE_PLAYER && currentTrack == null && !AudioEngine.getInstance().isPlaying()) {
            return; 
        }
        previousState = currentState;
        currentState = newState;
        scrollY = 0; 
        targetScrollY = 0;
    }

    public void showPopup(int popupType) {
        this.popupState = popupType;
    }

    public void closePopup() {
        this.popupState = POPUP_NONE;
    }
}