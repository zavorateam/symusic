package symusic;

import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import symusic.model.Track;
import java.util.Vector;

public class UIRenderer {
    private MainCanvas canvas;
    private int width, height;
    
    // Метрики нового UI
    public static final int BOTTOM_NAV_H = 55;
    public static final int MINI_PLAYER_H = 60;
    
    // Цвета дизайна
    private static final int COLOR_BG = 0x121212; // Глубокий темный
    private static final int COLOR_TEXT = 0xFFFFFF;
    private static final int COLOR_SUBTEXT = 0xA0A0A0;
    private static final int COLOR_SURFACE = 0x2A2A2A;
    private static final int COLOR_ACCENT = 0x1DB954; // Зеленый акцент (или цвет обложки)

    // Шрифты
    private Font fontLargeBold = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_LARGE);
    private Font fontMedBold = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_MEDIUM);
    private Font fontSmall = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL);

    private int vinylAngle = 0;

    public UIRenderer(MainCanvas canvas) {
        this.canvas = canvas;
        this.width = canvas.getWidth();
        this.height = canvas.getHeight();
    }

    public void updateAnimations() {
        if (AudioEngine.getInstance().isPlaying() && canvas.state.currentTrack != null) {
            vinylAngle = (vinylAngle + 5) % 360;
        }
    }

    public void render(Graphics g, AppStateManager state) {
        // Базовая заливка
        g.setColor(COLOR_BG);
        g.fillRect(0, 0, width, height);

        // Отрисовка контента в зависимости от экрана
        switch (state.currentState) {
            case AppStateManager.STATE_HOME: drawHome(g, state); break;
            case AppStateManager.STATE_LIBRARY: drawLibrary(g, state); break;
            case AppStateManager.STATE_SETTINGS: drawSettings(g, state); break;
            case AppStateManager.STATE_PLAYER: drawPlayerFull(g, state); return; // Player на весь экран, без навигации
        }

        // Элементы, которые всегда поверх основных экранов (кроме самого плеера)
        if (state.currentState != AppStateManager.STATE_PLAYER) {
            drawMiniPlayer(g, state);
            drawBottomNav(g, state);
        }

        // Попапы рисуются поверх абсолютно всего
        if (state.popupState != AppStateManager.POPUP_NONE) {
            drawPopupOverlay(g, state);
        }
    }

    // ================= ЭКРАН HOME =================
    private void drawHome(Graphics g, AppStateManager state) {
        int yOffset = -state.scrollY;

        // "Моя волна" + Визуализатор / Винил (Имитация большого цветного блока сверху)
        g.setColor(0x4A148C); // Заглушка градиента (тут должен быть Image из tube42)
        g.fillRect(0, yOffset, width, 220);
        
        // Кнопка Play в центре блоба
        g.setColor(COLOR_TEXT);
        g.setFont(fontLargeBold);
        g.drawString("Моя волна", width/2, yOffset + 110, Graphics.HCENTER | Graphics.TOP);
        
        // Винил рисуем за текстом или рядом
        drawVinylSprite(g, width/2, yOffset + 100, vinylAngle, 80);

        // Блок "Continue Listening" (Сетка 2 колонки)
        int sectionY = yOffset + 240;
        g.setFont(fontMedBold);
        g.drawString("Continue Listening", 15, sectionY, Graphics.LEFT | Graphics.TOP);
        
        sectionY += 30;
        int cardW = (width - 45) / 2;
        
        for (int i=0; i<4; i++) { // 4 карточки
            int col = i % 2;
            int row = i / 2;
            int x = 15 + col * (cardW + 15);
            int y = sectionY + row * 60;
            
            g.setColor(COLOR_SURFACE);
            g.fillRoundRect(x, y, cardW, 50, 10, 10);
            g.setColor(0x888888);
            g.fillRect(x, y, 50, 50); // Место под картинку
            g.setColor(COLOR_TEXT);
            g.setFont(fontSmall);
            g.drawString("Playlist " + i, x + 55, y + 15, Graphics.LEFT | Graphics.TOP);
        }
    }

    // ================= ЭКРАН БИБЛИОТЕКИ =================
    private void drawLibrary(Graphics g, AppStateManager state) {
        int yOffset = -state.scrollY;
        
        // Chips header (Folders, Playlists...)
        g.setColor(COLOR_SURFACE);
        g.fillRoundRect(15, yOffset + 15, 80, 30, 15, 15);
        g.setColor(0x00E676); // Cyan/Green highlight
        g.fillRoundRect(105, yOffset + 15, 80, 30, 15, 15); // Выбранный чип

        g.setColor(COLOR_TEXT);
        g.setFont(fontSmall);
        g.drawString("Folders", 15 + 40, yOffset + 22, Graphics.HCENTER | Graphics.TOP);
        g.setColor(COLOR_BG);
        g.drawString("Playlists", 105 + 40, yOffset + 22, Graphics.HCENTER | Graphics.TOP);

        int listY = yOffset + 70;
        g.setColor(0x00E676);
        g.drawString("↑↓ Recently played", 15, listY, Graphics.LEFT | Graphics.TOP);
        listY += 30;

        Vector tracks = LibraryManager.getInstance().getTracks();
        for (int i = 0; i < tracks.size(); i++) {
            int itemY = listY + (i * 70);
            if (itemY + 70 < 0 || itemY > height - BOTTOM_NAV_H - MINI_PLAYER_H) continue;

            Track t = (Track) tracks.elementAt(i);

            // Иконка / Обложка
            g.setColor(COLOR_SURFACE);
            g.fillRect(15, itemY, 50, 50);

            // Тексты
            g.setColor(i == state.selectedIndex ? COLOR_ACCENT : COLOR_TEXT);
            g.setFont(fontMedBold);
            g.drawString(t.title, 80, itemY + 5, Graphics.LEFT | Graphics.TOP);
            
            g.setColor(COLOR_SUBTEXT);
            g.setFont(fontSmall);
            g.drawString(t.artist + " • " + t.bpm + " BPM", 80, itemY + 30, Graphics.LEFT | Graphics.TOP);
        }
    }

    // ================= ПОЛНОЭКРАННЫЙ ПЛЕЕР (Player) =================
    private void drawPlayerFull(Graphics g, AppStateManager state) {
        // Динамический фон (Градиент)
        fillGradient(g, 0, 0, width, height, 0x5C1616, 0x1A0505); // Бордовый к черному

        // Top Header
        g.setColor(COLOR_TEXT);
        g.setFont(fontLargeBold);
        g.drawString("V", 20, 20, Graphics.LEFT | Graphics.TOP); // Back
        g.drawString("...", width - 20, 20, Graphics.RIGHT | Graphics.TOP); // Menu

        Track t = state.currentTrack;
        if (t != null) {
            // Обложка (Большой квадрат в центре)
            int coverSize = width - 60;
            int coverX = 30;
            int coverY = 70;
            
            g.setColor(0x000000); // Тень
            g.fillRect(coverX+5, coverY+5, coverSize, coverSize);
            g.setColor(0xFF8800); // Сама обложка (заглушка)
            g.fillRect(coverX, coverY, coverSize, coverSize);

            int textY = coverY + coverSize + 30;

            // Название и Артист
            g.setColor(COLOR_TEXT);
            g.setFont(fontLargeBold);
            g.drawString(t.title, 30, textY, Graphics.LEFT | Graphics.TOP);
            
            g.setColor(COLOR_SUBTEXT);
            g.setFont(fontMedBold);
            g.drawString(t.artist, 30, textY + 25, Graphics.LEFT | Graphics.TOP);

            // Heart Icon (Лайк)
            g.setColor(COLOR_TEXT);
            g.drawString("♡", width - 30, textY + 5, Graphics.RIGHT | Graphics.TOP);

            // Прогресс бар
            int progY = textY + 70;
            int playTime = AudioEngine.getInstance().getMediaTime();
            int progW = (int) ((playTime * (width - 60)) / Math.max(t.duration, 1));
            
            g.setColor(0x555555);
            g.fillRect(30, progY, width - 60, 4); // База
            g.setColor(COLOR_TEXT);
            g.fillRect(30, progY, progW, 4);      // Заполнение
            g.fillArc(30 + progW - 4, progY - 2, 8, 8, 0, 360); // Ползунок

            // Время 0:12 --- 4:26
            g.setFont(fontSmall);
            g.setColor(COLOR_SUBTEXT);
            g.drawString(formatTime(playTime), 30, progY + 10, Graphics.LEFT | Graphics.TOP);
            g.drawString(formatTime(t.duration), width - 30, progY + 10, Graphics.RIGHT | Graphics.TOP);

            // Кнопки управления (Низ экрана)
            int btnY = progY + 50;
            // Shuffle
            g.drawString("S", 40, btnY, Graphics.HCENTER | Graphics.TOP);
            // Prev
            g.drawString("|<", width/2 - 60, btnY, Graphics.HCENTER | Graphics.TOP);
            
            // Play/Pause (Круглая кнопка)
            g.setColor(COLOR_TEXT);
            g.fillArc(width/2 - 25, btnY - 15, 50, 50, 0, 360);
            g.setColor(0x000000);
            if(AudioEngine.getInstance().isPlaying()) {
                g.fillRect(width/2 - 6, btnY - 2, 4, 16);
                g.fillRect(width/2 + 2, btnY - 2, 4, 16);
            } else {
                g.fillTriangle(width/2 - 4, btnY - 4, width/2 - 4, btnY + 14, width/2 + 8, btnY + 5);
            }
            
            g.setColor(COLOR_SUBTEXT);
            // Next
            g.drawString(">|", width/2 + 60, btnY, Graphics.HCENTER | Graphics.TOP);
            // Repeat
            g.drawString("R", width - 40, btnY, Graphics.HCENTER | Graphics.TOP);
        }
    }

    // ================= ПОВЕРХНОСТНЫЕ UI ЭЛЕМЕНТЫ =================

    private void drawMiniPlayer(Graphics g, AppStateManager state) {
        if (state.currentTrack == null) return;
        int startY = height - BOTTOM_NAV_H - MINI_PLAYER_H;
        
        // Фон с закруглениями и градиентом
        g.setColor(0x3E1C1C); 
        g.fillRoundRect(10, startY, width - 20, MINI_PLAYER_H - 5, 10, 10);
        
        Track t = state.currentTrack;
        // Обложка
        g.setColor(0xFF8800);
        g.fillRoundRect(15, startY + 5, 40, 40, 5, 5);

        // Текст
        g.setColor(COLOR_TEXT);
        g.setFont(fontMedBold);
        g.drawString(t.title, 65, startY + 8, Graphics.LEFT | Graphics.TOP);
        g.setFont(fontSmall);
        g.setColor(COLOR_SUBTEXT);
        g.drawString(t.artist, 65, startY + 28, Graphics.LEFT | Graphics.TOP);

        // Кнопки (Like, Play)
        g.setColor(COLOR_TEXT);
        g.drawString("♡", width - 70, startY + 15, Graphics.LEFT | Graphics.TOP);
        
        if (AudioEngine.getInstance().isPlaying()) {
            g.drawString("||", width - 35, startY + 15, Graphics.LEFT | Graphics.TOP);
        } else {
            g.drawString(">", width - 35, startY + 15, Graphics.LEFT | Graphics.TOP);
        }

        // Микро-прогресс бар снизу карточки
        int progW = (int) ((AudioEngine.getInstance().getMediaTime() * (width - 40)) / Math.max(t.duration, 1));
        g.setColor(COLOR_TEXT);
        g.fillRect(20, startY + MINI_PLAYER_H - 7, progW, 2);
    }

    private void drawBottomNav(Graphics g, AppStateManager state) {
        int startY = height - BOTTOM_NAV_H;
        
        // Полупрозрачный/темный фон (тут градиент к черному)
        fillGradient(g, 0, startY - 10, width, 10, COLOR_BG, COLOR_BG); // Тень
        g.setColor(COLOR_BG);
        g.fillRect(0, startY, width, BOTTOM_NAV_H);

        String[] tabs = {"Home", "Search", "Library", "Settings"};
        int tabW = width / 4;

        g.setFont(fontSmall);
        for (int i = 0; i < tabs.length; i++) {
            g.setColor(state.currentState == i ? COLOR_TEXT : COLOR_SUBTEXT);
            // Иконка (Заглушка)
            g.drawRect(i * tabW + (tabW/2) - 10, startY + 10, 20, 20);
            // Текст
            g.drawString(tabs[i], i * tabW + (tabW/2), startY + 35, Graphics.HCENTER | Graphics.TOP);
        }
    }

    private void drawPopupOverlay(Graphics g, AppStateManager state) {
        // Темный фон поверх всего
        g.setColor(0x000000);
        // В J2ME нет альфа-блендинга для fillRect, делаем через сетку пикселей (dithering), 
        // но для скорости просто закрасим 90% экрана темно-серым (или full screen).
        g.fillRect(0, 0, width, height);

        Track t = state.currentSelectedTrack != null ? state.currentSelectedTrack : state.currentTrack;
        if (t == null) return;

        int listY = 20;

        // Заголовок попапа (Обложка + Трек)
        g.setColor(0xFF8800);
        g.fillRect(20, listY, 60, 60);
        g.setColor(COLOR_TEXT);
        g.setFont(fontLargeBold);
        g.drawString(t.title, 90, listY + 10, Graphics.LEFT | Graphics.TOP);
        g.setColor(COLOR_SUBTEXT);
        g.setFont(fontSmall);
        g.drawString(t.artist, 90, listY + 35, Graphics.LEFT | Graphics.TOP);
        
        // Разделитель
        listY += 80;
        g.setColor(0x333333);
        g.drawLine(20, listY, width-20, listY);
        listY += 20;

        // Действия
        String[] actions;
        if (state.popupState == AppStateManager.POPUP_PLAYER) {
            actions = new String[]{"Stop Following", "Report", "Share"};
        } else {
            actions = new String[]{"Add to playlist", "Add to queue", "Modify tags", "View Artist", "Download"};
        }

        g.setFont(fontMedBold);
        g.setColor(COLOR_TEXT);
        for (int i=0; i<actions.length; i++) {
            g.drawString("O", 30, listY + i*50, Graphics.LEFT | Graphics.TOP); // Иконка
            g.drawString(actions[i], 70, listY + i*50, Graphics.LEFT | Graphics.TOP); // Текст
        }

        // Кнопка Close снизу
        g.setFont(fontLargeBold);
        g.drawString("Close", width/2, height - 40, Graphics.HCENTER | Graphics.TOP);
    }

    // --- Утилиты ---
    private String formatTime(int seconds) {
        int m = seconds / 60;
        int s = seconds % 60;
        return m + ":" + (s < 10 ? "0" + s : "" + s);
    }

    private void fillGradient(Graphics g, int x, int y, int w, int h, int color1, int color2) {
        int r1 = (color1 >> 16) & 0xFF, g1 = (color1 >> 8) & 0xFF, b1 = color1 & 0xFF;
        int r2 = (color2 >> 16) & 0xFF, g2 = (color2 >> 8) & 0xFF, b2 = color2 & 0xFF;
        for (int i = 0; i < h; i++) {
            int r = r1 + (r2 - r1) * i / h;
            int green = g1 + (g2 - g1) * i / h;
            int b = b1 + (b2 - b1) * i / h;
            g.setColor((r << 16) | (green << 8) | b);
            g.drawLine(x, y + i, x + w, y + i);
        }
    }

    private void drawVinylSprite(Graphics g, int x, int y, int angle, int radius) {
        g.setColor(0x222222);
        g.fillArc(x - radius, y - radius, radius*2, radius*2, 0, 360);
        // Заглушка анимации
        g.setColor(0x444444);
        g.fillArc(x - radius, y - radius, radius*2, radius*2, angle, 45);
        g.fillArc(x - radius, y - radius, radius*2, radius*2, angle + 180, 45);
        g.setColor(0x111111);
        g.fillArc(x - 15, y - 15, 30, 30, 0, 360);
    }
}