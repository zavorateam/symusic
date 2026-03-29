package symusic;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.game.GameCanvas;

public class MainCanvas extends GameCanvas implements Runnable {
    private boolean isRunning;
    private Thread gameThread;
    public AppStateManager state;
    private UIRenderer renderer;
    private int pointerY;

    public MainCanvas() {
        super(false); // Отключаем стандартный обработчик клавиш GameCanvas для полного ручного контроля
        setFullScreenMode(true);
        state = new AppStateManager();
        renderer = new UIRenderer(this);
    }

    public void start() {
        isRunning = true;
        gameThread = new Thread(this);
        gameThread.setPriority(Thread.MAX_PRIORITY);
        gameThread.start();
    }

    public void stop() {
        isRunning = false;
    }

    public void run() {
        Graphics g = getGraphics();
        long startTime, timeDiff, sleepTime;
        final int FRAME_PERIOD = 33; // ~30 FPS

        while (isRunning) {
            startTime = System.currentTimeMillis();

            updateLogic();
            renderer.render(g, state);
            flushGraphics(); // Вывод на экран (GameCanvas)

            timeDiff = System.currentTimeMillis() - startTime;
            sleepTime = FRAME_PERIOD - timeDiff;
            if (sleepTime > 0) {
                try { Thread.sleep(sleepTime); } catch (Exception e) {}
            }
        }
    }

    private void updateLogic() {
        // Плавный скроллинг (инерция)
        if (state.scrollY != state.targetScrollY) {
            state.scrollY += (state.targetScrollY - state.scrollY) / 4;
        }
        renderer.updateAnimations(); // Апдейт визуализатора и винила
    }

    // --- Управление ---
    protected void keyPressed(int keyCode) {
        int action = getGameAction(keyCode);

        // 1. Если открыт Popup, перехватываем управление
        if (state.popupState != AppStateManager.POPUP_NONE) {
            handlePopupKeys(action, keyCode);
            return;
        }

        // 2. Глобальная навигация (Left/Right Soft Keys или D-Pad Left/Right)
        if (keyCode == -6 || keyCode == -7) { // Коды Soft ключей часто -6 (Left) и -7 (Right)
            if (state.currentState == AppStateManager.STATE_HOME) {
                state.changeState(AppStateManager.STATE_LIBRARY);
            } else {
                state.changeState(AppStateManager.STATE_HOME);
            }
            return;
        }

        // 3. Обработка списков (Library / Settings)
        if (state.currentState == AppStateManager.STATE_LIBRARY || state.currentState == AppStateManager.STATE_SETTINGS) {
            Vector list = (state.currentState == AppStateManager.STATE_LIBRARY) ? LibraryManager.getInstance().getTracks() : null;
            int maxItems = (list != null) ? list.size() : 3; // 3 - это кол-во настроек

            if (action == UP && state.selectedIndex > 0) {
                state.selectedIndex--;
                adjustScrollToSelection(state.selectedIndex, 40);
            } else if (action == DOWN && state.selectedIndex < maxItems - 1) {
                state.selectedIndex++;
                adjustScrollToSelection(state.selectedIndex, 40);
            } else if (action == FIRE || keyCode == 8) { // Нажатие (ОК)
                handleListSelection();
            }
        }
    }

    private void handleListSelection() {
        if (state.currentState == AppStateManager.STATE_LIBRARY) {
            Vector tracks = LibraryManager.getInstance().getTracks();
            if (tracks.size() > state.selectedIndex) {
                Track t = (Track) tracks.elementAt(state.selectedIndex);
                // Открываем контекстное меню трека
                state.currentSelectedTrack = t; // Добавим это поле в AppStateManager
                state.showPopup(AppStateManager.POPUP_LIBRARY);
            }
        } else if (state.currentState == AppStateManager.STATE_SETTINGS) {
            // Переключаем настройки
            if (state.selectedIndex == 0) state.isOffline = !state.isOffline;
            if (state.selectedIndex == 1) state.fakeVisualizer = !state.fakeVisualizer;
        }
    }

    private void handlePopupKeys(int action, int keyCode) {
        // Упрощенная логика: закрываем попап по любой кнопке или выполняем действие
        if (action == FIRE || keyCode == 8) { // Если выбрали пункт
            if (state.popupState == AppStateManager.POPUP_LIBRARY) {
                // Если был выбран "1. Play" (псевдокод, нужно добавить popupSelectedIndex)
                AudioEngine.getInstance().playTrack(state.currentSelectedTrack);
                state.changeState(AppStateManager.STATE_PLAYER);
            }
            state.closePopup();
        } else if (keyCode == -7) { // Правый софткей = Назад/Отмена
            state.closePopup();
        }
    }

    // Авто-скроллинг экрана вслед за курсором
    private void adjustScrollToSelection(int index, int itemHeight) {
        int itemY = index * itemHeight;
        if (itemY < state.scrollY) {
            state.targetScrollY = itemY;
        } else if (itemY + itemHeight > state.scrollY + getHeight()) {
            state.targetScrollY = itemY + itemHeight - getHeight();
        }
    }

    protected void pointerPressed(int x, int y) {
        pointerY = y;
    }

    protected void pointerDragged(int x, int y) {
        int delta = pointerY - y;
        state.targetScrollY += delta;
        pointerY = y; 
    }

    protected void pointerReleased(int x, int y) {
        int w = getWidth();
        int h = getHeight();

        // 1. Проверка Попапа
        if (state.popupState != AppStateManager.POPUP_NONE) {
            // Клик по "Close" (Низ экрана)
            if (y > h - 60) {
                state.closePopup();
            }
            return;
        }

        // 2. Проверка полноэкранного Плеера
        if (state.currentState == AppStateManager.STATE_PLAYER) {
            if (y < 60 && x < 60) {
                // Нажата кнопка V (Назад)
                state.changeState(state.previousState);
            } else if (y < 60 && x > w - 60) {
                // Нажато меню "..."
                state.showPopup(AppStateManager.POPUP_PLAYER);
            } else if (y > h - 100) {
                // Зона кнопок управления воспроизведением
                if (x > w/2 - 30 && x < w/2 + 30) {
                    // Play/Pause
                    if (AudioEngine.getInstance().isPlaying()) {
                        AudioEngine.getInstance().stop(); // Условно пауза
                    } else {
                        AudioEngine.getInstance().playTrack(state.currentTrack);
                    }
                }
            }
            return;
        }

        // 3. Проверка Bottom Nav (Нижняя навигация)
        if (y > h - UIRenderer.BOTTOM_NAV_H) {
            int tabW = w / 4;
            int tabIndex = x / tabW;
            if (tabIndex == 0) state.changeState(AppStateManager.STATE_HOME);
            else if (tabIndex == 2) state.changeState(AppStateManager.STATE_LIBRARY);
            else if (tabIndex == 3) state.changeState(AppStateManager.STATE_SETTINGS);
            return;
        }

        // 4. Проверка Mini Player
        if (y > h - UIRenderer.BOTTOM_NAV_H - UIRenderer.MINI_PLAYER_H && y <= h - UIRenderer.BOTTOM_NAV_H) {
            if (state.currentTrack != null) {
                if (x > w - 60) {
                    // Клик на Play/Pause в мини-плеере
                    if (AudioEngine.getInstance().isPlaying()) AudioEngine.getInstance().stop();
                    else AudioEngine.getInstance().playTrack(state.currentTrack);
                } else {
                    // Клик по самому мини-плееру -> Открываем полноэкранный плеер
                    state.changeState(AppStateManager.STATE_PLAYER);
                }
            }
            return;
        }

        // 5. Обработка кликов по контенту (Library)
        if (state.currentState == AppStateManager.STATE_LIBRARY) {
            int yOffset = -state.scrollY;
            int listY = yOffset + 100; // Смещение начала списка
            if (y > listY) {
                int clickedIndex = (y - listY) / 70;
                Vector tracks = LibraryManager.getInstance().getTracks();
                if (clickedIndex >= 0 && clickedIndex < tracks.size()) {
                    state.selectedIndex = clickedIndex;
                    state.currentSelectedTrack = (Track) tracks.elementAt(clickedIndex);
                    // Долгое нажатие эмулируем пока обычным кликом -> открываем меню трека
                    state.showPopup(AppStateManager.POPUP_LIBRARY);
                }
            }
        }
    }

    // Для плавной прокрутки пальцем (Drag)
    protected void pointerDragged(int x, int y) {
        if (state.popupState != AppStateManager.POPUP_NONE || state.currentState == AppStateManager.STATE_PLAYER) return;
        
        int delta = pointerY - y;
        state.targetScrollY += delta;

        // Ограничение прокрутки (Bounce limits)
        if (state.targetScrollY < 0) state.targetScrollY = 0;
        
        pointerY = y;
    }
}