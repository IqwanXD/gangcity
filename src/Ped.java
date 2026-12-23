import javax.microedition.lcdui.Graphics;

/** Pejalan kaki: warga sipil (CIVIL) atau polisi jalan kaki (COP). */
public class Ped {
    public static final int CIVIL = 0, COP = 1;
    private static final int[] SHIRTS = {0xC03030, 0x30A0C0, 0xD0D040, 0x806040};

    public boolean active;
    public int kind;
    public float x, y;
    public float dx, dy;   // arah gerak (satuan ~1)
    public int hp;
    public int timer;      // hitung mundur ganti arah
    public int flee;       // sisa waktu lari
    public int cd;         // cooldown tembak / pukul
    public int shirt;

    public void spawn(int kind, float x, float y) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        active = true;
        hp = (kind == COP) ? 40 : 20;
        timer = 0;
        flee = 0;
        cd = 0;
        dx = 0f;
        dy = 0f;
        shirt = SHIRTS[(int) (x + y) & 3];
    }

    public void draw(Graphics g, int camX, int camY) {
        int sx = (int) x - camX;
        int sy = (int) y - camY;
        g.setColor(0x202020);
        g.fillRect(sx - 2, sy + 2, 2, 3);
        g.fillRect(sx, sy + 2, 2, 3);                       // kaki
        g.setColor(kind == COP ? 0x1E3CA0 : shirt);
        g.fillRect(sx - 3, sy - 4, 6, 6);                   // badan
        g.setColor(0xF0C8A0);
        g.fillRect(sx - 2, sy - 8, 4, 4);                   // kepala
        if (kind == COP) {
            g.setColor(0x202060);
            g.fillRect(sx - 2, sy - 9, 4, 2);               // topi polisi
        }
    }
}
