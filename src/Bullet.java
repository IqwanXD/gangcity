import javax.microedition.lcdui.Graphics;

/** Peluru. friendly = true bila dari pemain, false bila dari polisi. */
public class Bullet {
    public boolean active;
    public boolean friendly;
    public float x, y, dx, dy;   // dx, dy sudah dikalikan kecepatan
    public int life, dmg;

    public void draw(Graphics g, int camX, int camY) {
        g.setColor(friendly ? 0xFFFF80 : 0xFF5050);
        g.fillRect((int) x - camX, (int) y - camY, 2, 2);
    }
}
