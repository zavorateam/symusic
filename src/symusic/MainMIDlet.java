package symusic;

import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;

public class MainMIDlet extends MIDlet {
    private MainCanvas canvas;

    public MainMIDlet() {
        canvas = new MainCanvas(this);
    }

    protected void startApp() {
        Display.getDisplay(this).setCurrent(canvas);
        canvas.start(); // Запускаем Game Loop
    }

    protected void pauseApp() {
        // Вызывается системой при входящем звонке или сворачивании
        canvas.stop();
        if (AudioEngine.getInstance().isPlaying()) {
            // Опционально: ставим на паузу или приглушаем звук
        }
    }

    protected void destroyApp(boolean unconditional) {
        canvas.stop();
        AudioEngine.getInstance().stop();
        notifyDestroyed();
    }
    
    public void exit() {
        destroyApp(true);
    }
}