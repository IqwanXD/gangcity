import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;

/** Titik masuk aplikasi MIDP. */
public class GangMIDlet extends MIDlet {
    private GameScreen game;

    protected void startApp() {
        if (game == null) {
            game = new GameScreen();
            Display.getDisplay(this).setCurrent(game);
            game.startGame();
        } else {
            game.resumeGame();
        }
    }

    protected void pauseApp() {
        if (game != null) game.pauseGame();
    }

    protected void destroyApp(boolean unconditional) {
        if (game != null) game.stopGame();
    }
}
