import javax.microedition.lcdui.Graphics;

/** Mobil, motor, dan mobil polisi. Sudut 0 = hadap kanan, 90 = hadap bawah. */
public class Vehicle {
    public static final int CAR = 0, BIKE = 1, POLICE = 2;
    private static final int[] CAR_COLORS = {0xE0E0E0, 0xD8B020, 0x30A050, 0x8040C0, 0x2A2A2A};

    public boolean active;
    public int type;
    public float x, y;
    public float speed, cap;
    public float ang;          // derajat (float agar belokan halus)
    public int hp;
    public boolean occupied;   // ada pengemudi (pemain atau NPC)
    public boolean ai;         // true = dikendalikan NPC
    public int color;
    public int aiTimer, aiSteer;
    public int cd;             // cooldown tembak untuk polisi

    public float baseCap() {
        if (type == BIKE) return 3.2f;
        if (type == POLICE) return 3.0f;
        return 2.6f;
    }

    public void init(int type, float x, float y, int heading, boolean driverNpc) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.ang = heading;
        speed = 0f;
        aiTimer = 0;
        aiSteer = 0;
        cd = 0;
        active = true;
        ai = driverNpc;
        occupied = driverNpc;
        switch (type) {
            case BIKE:
                hp = 60;
                color = 0xD03030;
                break;
            case POLICE:
                hp = 120;
                color = 0x2850E0;
                break;
            default:
                hp = 100;
                color = CAR_COLORS[(int) (x + y) % CAR_COLORS.length];
        }
        cap = baseCap();
    }

    /** Indeks sudut 0..359 untuk tabel Trig. */
    public int hi() {
        int a = (int) ang;
        a %= 360;
        if (a < 0) a += 360;
        return a;
    }

    /**
     * Gerak dan belok kendaraan.
     * throttle: 1 gas, -1 rem/mundur, 0 luncur.  steer: -1 kiri, 0 lurus, 1 kanan.
     * Mengembalikan true bila menabrak tembok.
     */
    public boolean update(World w, int throttle, int steer) {
        float accel = (type == BIKE) ? 0.20f : 0.15f;
        if (throttle > 0) {
            speed += accel;
            if (speed > cap) speed = cap;
        } else if (throttle < 0) {
            if (speed > 0.1f) {
                speed -= 0.3f;
            } else {
                speed -= 0.06f;
                if (speed < -1.0f) speed = -1.0f;
            }
        } else {
            speed *= 0.95f;
            if (speed < 0.04f && speed > -0.04f) speed = 0f;
        }

        if (steer != 0 && speed != 0f) {
            float k = (speed > 0f) ? speed : -speed;
            if (k > 1f) k = 1f;
            float rate = ((type == BIKE) ? 6f : 4f) * k;
            if (speed < 0f) steer = -steer;   // mundur: setir terbalik
            ang += steer * rate;
        }
        while (ang < 0f) ang += 360f;
        while (ang >= 360f) ang -= 360f;

        float c = Trig.COS[hi()];
        float s = Trig.SIN[hi()];
        float r = (type == BIKE) ? 4f : 6f;
        boolean hit = false;

        float nx = x + c * speed;
        if (w.blockedCircle(nx, y, r)) {
            hit = true;
            speed *= 0.5f;
        } else {
            x = nx;
        }
        float ny = y + s * speed;
        if (w.blockedCircle(x, ny, r)) {
            hit = true;
            speed *= 0.5f;
        } else {
            y = ny;
        }
        return hit;
    }

    /** Gambar persegi panjang lokal (x0..x1, y0..y1) yang sudah diputar sesuai arah kendaraan. */
    private static void quad(Graphics g, float cx, float cy, float c, float s,
                             float x0, float y0, float x1, float y1, int col) {
        int ax = ir(cx + x0 * c - y0 * s), ay = ir(cy + x0 * s + y0 * c);
        int bx = ir(cx + x1 * c - y0 * s), by = ir(cy + x1 * s + y0 * c);
        int dx = ir(cx + x1 * c - y1 * s), dy = ir(cy + x1 * s + y1 * c);
        int ex = ir(cx + x0 * c - y1 * s), ey = ir(cy + x0 * s + y1 * c);
        g.setColor(col);
        g.fillTriangle(ax, ay, bx, by, dx, dy);
        g.fillTriangle(ax, ay, dx, dy, ex, ey);
    }

    private static int ir(float v) {
        return (v >= 0f) ? (int) (v + 0.5f) : -(int) (-v + 0.5f);
    }

    public void draw(Graphics g, int camX, int camY, int tick) {
        float c = Trig.COS[hi()];
        float s = Trig.SIN[hi()];
        float cx = x - camX;
        float cy = y - camY;

        if (type == BIKE) {
            quad(g, cx, cy, c, s, -5f, -1.5f, 5f, 1.5f, color);           // badan motor
            quad(g, cx, cy, c, s, -2.5f, -1.5f, 1f, 1.5f, 0x303030);      // pengendara
            quad(g, cx, cy, c, s, 3f, -1f, 5f, 1f, 0xFFFF80);             // lampu depan
            return;
        }

        float hl = 8f, hw = 4.5f;
        quad(g, cx, cy, c, s, -hl, -hw, hl, hw, color);                  // badan mobil
        if (type == POLICE) {
            quad(g, cx, cy, c, s, -hl, -1f, hl, 1f, 0xFFFFFF);           // garis putih
        }
        quad(g, cx, cy, c, s, 1.5f, -hw + 1f, hl - 1f, hw - 1f, 0x90C8FF); // kaca depan
        quad(g, cx, cy, c, s, -hl + 1f, -hw + 1f, -3f, hw - 1f, 0x405060); // kaca belakang
        quad(g, cx, cy, c, s, hl - 1.5f, -hw, hl, -hw + 1.5f, 0xFFFF80);   // lampu depan
        quad(g, cx, cy, c, s, hl - 1.5f, hw - 1.5f, hl, hw, 0xFFFF80);
        if (type == POLICE) {
            int siren = (((tick / 2) & 1) == 0) ? 0xFF0000 : 0x0040FF;
            quad(g, cx, cy, c, s, -1.5f, -1.5f, 1.5f, 1.5f, siren);      // sirene
        }
    }
}
