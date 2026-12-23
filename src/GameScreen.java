import java.io.IOException;
import java.util.Random;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.game.GameCanvas;

/** Layar utama: loop game, input, logika dunia, dan render. */
public class GameScreen extends GameCanvas implements Runnable {

    private static final int TS = World.TS;
    private static final int MAX_VEH = 24, MAX_PED = 22, MAX_BUL = 48;
    private static final int TICK_MS = 50;       // sekitar 20 FPS
    private static final int WANT_TIME = 200;    // sekitar 10 detik tanpa kejahatan
    private static final float WALK = 1.5f;

    private static final String[] WNAME = {"Pistol", "SMG", "Shotgun"};
    private static final int[] WDMG = {25, 8, 11};
    private static final int[] WCD = {12, 4, 26};
    private static final int[] WLIFE = {24, 20, 11};
    private static final int[] WPELLET = {1, 1, 5};
    private static final float[] WSPD = {6f, 7f, 6f};
    private static final float[] WSPREAD = {0.02f, 0.10f, 0.32f};

    private final World world = new World();
    private final Vehicle[] veh = new Vehicle[MAX_VEH];
    private final Ped[] peds = new Ped[MAX_PED];
    private final Bullet[] buls = new Bullet[MAX_BUL];
    private final Random rng = new Random();

    // pemain
    private float px, py;
    private float pdx = 0f, pdy = 1f;            // arah hadap saat jalan kaki
    private int hp, cash, weapon, wanted, wantedT, cd;
    private Vehicle inVeh;
    private final int spawnTx = 16, spawnTy = 9;

    // input
    private boolean kUp, kDown, kLeft, kRight, kFire;
    private boolean evEnter, evWeapon;

    // kamera, HUD, timer
    private int camX, camY, tick, msgT;
    private String msg = "";
    private int tRx, tRy;                        // hasil findTile

    private volatile boolean running, paused;
    private Thread thread;

    public GameScreen() {
        super(false);
        setFullScreenMode(true);
        try {
            world.load("/map.txt");
        } catch (IOException e) {
            throw new RuntimeException("map.txt gagal dimuat");
        }
        for (int i = 0; i < MAX_VEH; i++) veh[i] = new Vehicle();
        for (int i = 0; i < MAX_PED; i++) peds[i] = new Ped();
        for (int i = 0; i < MAX_BUL; i++) buls[i] = new Bullet();
        newGame();
    }

    // ------------------------------------------------------------ utilitas

    private int rnd(int n) {
        return (rng.nextInt() & 0x7fffffff) % n;
    }

    private static float dist(float ax, float ay, float bx, float by) {
        float dx = ax - bx, dy = ay - by;
        return Trig.sqrt(dx * dx + dy * dy);
    }

    private void showMsg(String s) {
        msg = s;
        msgT = 60;
    }

    /** Cari tile jenis want ('.' jalan / '=' trotoar) yang jaraknya dari pemain dalam [minD, maxD]. */
    private boolean findTile(char want, float minD, float maxD) {
        for (int t = 0; t < 300; t++) {
            int tx = rnd(world.cols), ty = rnd(world.rows);
            if (world.tile(tx, ty) != want) continue;
            float d = dist(tx * TS + 8, ty * TS + 8, px, py);
            if (d < minD || d > maxD) continue;
            tRx = tx;
            tRy = ty;
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------ spawn & reset

    private void newGame() {
        hp = 100;
        cash = 500;
        weapon = 0;
        wanted = 0;
        wantedT = 0;
        cd = 0;
        inVeh = null;
        px = spawnTx * TS + 8f;
        py = spawnTy * TS + 8f;
        pdx = 0f;
        pdy = 1f;
        for (int i = 0; i < MAX_VEH; i++) veh[i].active = false;
        for (int i = 0; i < MAX_PED; i++) peds[i].active = false;
        for (int i = 0; i < MAX_BUL; i++) buls[i].active = false;

        for (int i = 0; i < 6; i++) spawnVehicle(rnd(3) == 0 ? Vehicle.BIKE : Vehicle.CAR, false); // parkir kosong
        for (int i = 0; i < 4; i++) spawnVehicle(Vehicle.CAR, true);                                // lalu lintas
        for (int i = 0; i < 2; i++) spawnVehicle(Vehicle.BIKE, true);
        for (int i = 0; i < 10; i++) spawnPed(Ped.CIVIL);
        showMsg("Kota bebas! 1: naik/turun  5: tembak  3: senjata");
    }

    private void spawnVehicle(int type, boolean npc) {
        Vehicle v = null;
        for (int i = 0; i < MAX_VEH && v == null; i++) {
            if (!veh[i].active) v = veh[i];
        }
        if (v == null) return;
        if (!findTile('.', npc ? 150f : 60f, 9999f)) return;
        int tx = tRx, ty = tRy;
        boolean hRoad = (ty == 8 || ty == 9 || ty == 16 || ty == 17);
        int heading = hRoad ? (rnd(2) == 0 ? 0 : 180) : (rnd(2) == 0 ? 90 : 270);
        v.init(type, tx * TS + 8, ty * TS + 8, heading, npc);
        if (npc && type != Vehicle.POLICE) v.cap = 1.6f;
    }

    private void spawnPed(int kind) {
        Ped p = null;
        for (int i = 0; i < MAX_PED && p == null; i++) {
            if (!peds[i].active) p = peds[i];
        }
        if (p == null) return;
        float minD = (kind == Ped.COP) ? 140f : 80f;
        float maxD = (kind == Ped.COP) ? 220f : 400f;
        if (!findTile('=', minD, maxD)) return;
        p.spawn(kind, tRx * TS + 8, tRy * TS + 8);
    }

    // ------------------------------------------------------------ logika

    private void update() {
        tick++;
        if (msgT > 0) msgT--;
        if (cd > 0) cd--;
        updatePlayer();
        updateVehicles();
        updatePeds();
        updateBullets();
        updateSpawning();
        updateWanted();
        if (hp < 100 && wanted == 0 && tick % 40 == 0) hp++;
    }

    private void updatePlayer() {
        if (evEnter) {
            evEnter = false;
            toggleVehicle();
        }
        if (evWeapon) {
            evWeapon = false;
            weapon = (weapon + 1) % 3;
            showMsg("Senjata: " + WNAME[weapon]);
        }

        if (inVeh != null) {
            int thr = kUp ? 1 : (kDown ? -1 : 0);
            int str = kLeft ? -1 : (kRight ? 1 : 0);
            inVeh.update(world, thr, str);
            px = inVeh.x;
            py = inVeh.y;
            if (kFire && cd <= 0) shoot();
        } else {
            int dx = (kRight ? 1 : 0) - (kLeft ? 1 : 0);
            int dy = (kDown ? 1 : 0) - (kUp ? 1 : 0);
            if (dx != 0 || dy != 0) {
                float k = (dx != 0 && dy != 0) ? 0.707f : 1f;
                float nx = px + dx * WALK * k;
                float ny = py + dy * WALK * k;
                if (!world.blockedCircle(nx, py, 3f)) px = nx;
                if (!world.blockedCircle(px, ny, 3f)) py = ny;
                pdx = dx * k;
                pdy = dy * k;
            }
            if (kFire && cd <= 0) shoot();
        }
    }

    private void toggleVehicle() {
        if (inVeh != null) {
            // turun di sisi kiri kendaraan (atau kanan bila terhalang)
            Vehicle v = inVeh;
            float c = Trig.COS[v.hi()];
            float s = Trig.SIN[v.hi()];
            float ex = v.x + s * 12f, ey = v.y - c * 12f;
            if (world.solid(ex, ey)) {
                ex = v.x - s * 12f;
                ey = v.y + c * 12f;
            }
            if (world.solid(ex, ey)) {
                ex = v.x;
                ey = v.y;
            }
            px = ex;
            py = ey;
            v.occupied = false;
            v.ai = false;
            v.speed = 0f;
            inVeh = null;
            showMsg("Turun dari kendaraan");
            return;
        }

        Vehicle best = null;
        float bd = 26f;
        for (int i = 0; i < MAX_VEH; i++) {
            Vehicle v = veh[i];
            if (!v.active) continue;
            float d = dist(px, py, v.x, v.y);
            if (d < bd) {
                bd = d;
                best = v;
            }
        }
        if (best == null) return;

        if (best.ai) {
            addWanted(1);
            showMsg("Mencuri kendaraan!");
        } else {
            showMsg("Masuk kendaraan");
        }
        best.ai = false;
        best.occupied = true;
        best.cap = best.baseCap();
        inVeh = best;
        px = best.x;
        py = best.y;
    }

    private void shoot() {
        cd = WCD[weapon];
        float dx, dy, ox, oy;
        if (inVeh != null) {
            dx = Trig.COS[inVeh.hi()];
            dy = Trig.SIN[inVeh.hi()];
            ox = px + dx * 9f;
            oy = py + dy * 9f;
        } else {
            dx = pdx;
            dy = pdy;
            ox = px + dx * 5f;
            oy = py + dy * 5f;
        }
        for (int i = 0; i < WPELLET[weapon]; i++) {
            fireBullet(ox, oy, dx, dy, WSPD[weapon], WDMG[weapon], WLIFE[weapon], true, WSPREAD[weapon]);
        }
        // suara tembakan membuat warga sipil lari
        for (int i = 0; i < MAX_PED; i++) {
            Ped p = peds[i];
            if (p.active && p.kind == Ped.CIVIL && dist(px, py, p.x, p.y) < 70f) p.flee = 60;
        }
    }

    private void fireBullet(float x, float y, float dx, float dy, float spd,
                            int dmg, int life, boolean friendly, float spread) {
        for (int i = 0; i < MAX_BUL; i++) {
            Bullet b = buls[i];
            if (b.active) continue;
            float t = (rnd(201) - 100) / 100f * spread;   // sebaran kecil
            b.active = true;
            b.friendly = friendly;
            b.x = x;
            b.y = y;
            b.dx = (dx - dy * t) * spd;
            b.dy = (dy + dx * t) * spd;
            b.dmg = dmg;
            b.life = life;
            return;
        }
    }

    private void updateVehicles() {
        for (int i = 0; i < MAX_VEH; i++) {
            Vehicle v = veh[i];
            if (!v.active || v == inVeh) continue;
            float d = dist(px, py, v.x, v.y);

            if (v.ai) {
                int thr = 1, str = 0;
                if (v.type == Vehicle.POLICE) {
                    // polisi mengejar pemain dan menembak bila sudah dekat dan lurus
                    float tx = px - v.x, ty = py - v.y;
                    float c = Trig.COS[v.hi()], s = Trig.SIN[v.hi()];
                    float cross = c * ty - s * tx;
                    float dot = c * tx + s * ty;
                    if (cross > 4f) str = 1;
                    else if (cross < -4f) str = -1;
                    if (d < 26f) thr = 0;
                    if (v.cd > 0) {
                        v.cd--;
                    } else if (d > 0f && d < 150f && dot > 0.85f * d) {
                        v.cd = 30;
                        fireBullet(v.x, v.y, tx / d, ty / d, 5f, 7, 40, false, 0.05f);
                    }
                } else {
                    // warga: belok acak sesekali
                    if (v.aiTimer-- <= 0) {
                        v.aiTimer = 60 + rnd(120);
                        v.aiSteer = (rnd(4) == 0) ? ((rnd(2) == 0) ? -1 : 1) : 0;
                    }
                    str = v.aiSteer;
                }

                if (v.update(world, thr, str)) {
                    // mentok tembok: putar agar tidak nyangkut
                    v.ang += (rnd(2) == 0) ? 30f : -30f;
                    v.aiSteer = (rnd(2) == 0) ? -1 : 1;
                    v.aiTimer = 25;
                }
            }

            // kendaraan NPC yang melaju menabrak pemain yang jalan kaki
            float sp = (v.speed < 0f) ? -v.speed : v.speed;
            if (inVeh == null && v.ai && sp > 0.9f && d < 8f && tick % 8 == 0) {
                damagePlayer(12);
            }

            // NPC dihapus bila terlalu jauh agar hemat memori
            if (v.ai && (d > 520f || (v.type == Vehicle.POLICE && wanted == 0 && d > 300f))) {
                v.active = false;
            }
        }
    }

    private void updatePeds() {
        for (int i = 0; i < MAX_PED; i++) {
            Ped p = peds[i];
            if (!p.active) continue;
            if (p.cd > 0) p.cd--;

            if (p.kind == Ped.CIVIL) {
                if (p.flee > 0) {
                    p.flee--;
                    float ax = p.x - px, ay = p.y - py;
                    float d = dist(ax, ay, 0f, 0f);
                    if (d < 0.1f) d = 0.1f;
                    p.dx = ax / d;
                    p.dy = ay / d;
                    movePed(p, 1.3f);
                } else {
                    if (p.timer-- <= 0) {
                        p.timer = 40 + rnd(60);
                        int k = rnd(5);
                        p.dx = (k == 0) ? 1 : ((k == 1) ? -1 : 0);
                        p.dy = (k == 2) ? 1 : ((k == 3) ? -1 : 0);
                    }
                    movePed(p, 0.5f);
                }
            } else {
                // polisi jalan kaki: mendekat, memukul dari dekat, menembak dari jauh
                float ax = px - p.x, ay = py - p.y;
                float d = dist(ax, ay, 0f, 0f);
                if (d < 0.1f) d = 0.1f;
                p.dx = ax / d;
                p.dy = ay / d;
                if (d > 12f) movePed(p, 1.1f);
                if (p.cd <= 0) {
                    if (d < 12f) {
                        damagePlayer(3);
                        p.cd = 14;
                    } else if (d < 110f) {
                        p.cd = 38;
                        fireBullet(p.x, p.y, p.dx, p.dy, 4.5f, 5, 36, false, 0.1f);
                    }
                }
            }

            // ditabrak kendaraan yang sedang melaju
            for (int j = 0; j < MAX_VEH; j++) {
                Vehicle v = veh[j];
                if (!v.active) continue;
                float sp = (v.speed < 0f) ? -v.speed : v.speed;
                if (sp > 0.9f && dist(p.x, p.y, v.x, v.y) < 8f) {
                    killPed(p, v == inVeh);
                    break;
                }
            }
        }
    }

    private void movePed(Ped p, float sp) {
        float nx = p.x + p.dx * sp;
        float ny = p.y + p.dy * sp;
        if (!world.blockedCircle(nx, p.y, 2f)) p.x = nx;
        else p.timer = 0;
        if (!world.blockedCircle(p.x, ny, 2f)) p.y = ny;
        else p.timer = 0;
    }

    private void killPed(Ped p, boolean byPlayer) {
        p.active = false;
        if (!byPlayer) return;
        if (p.kind == Ped.COP) {
            cash += 100;
        } else {
            cash += 20;
            addWanted(1);
        }
    }

    private void updateBullets() {
        for (int i = 0; i < MAX_BUL; i++) {
            Bullet b = buls[i];
            if (!b.active) continue;
            b.x += b.dx;
            b.y += b.dy;
            b.life--;
            if (b.life <= 0 || world.solid(b.x, b.y)) {
                b.active = false;
                continue;
            }

            if (b.friendly) {
                boolean done = false;
                for (int j = 0; j < MAX_PED && !done; j++) {
                    Ped p = peds[j];
                    if (p.active && dist(b.x, b.y, p.x, p.y) < 6f) {
                        p.hp -= b.dmg;
                        if (p.hp <= 0) killPed(p, true);
                        else if (p.kind == Ped.CIVIL) p.flee = 50;
                        done = true;
                    }
                }
                for (int j = 0; j < MAX_VEH && !done; j++) {
                    Vehicle v = veh[j];
                    if (!v.active || v == inVeh) continue;
                    if (dist(b.x, b.y, v.x, v.y) < 7f) {
                        v.hp -= b.dmg;
                        if (v.hp <= 0) destroyVehicle(v);
                        done = true;
                    }
                }
                if (done) b.active = false;
            } else {
                if (dist(b.x, b.y, px, py) < 5f) {
                    b.active = false;
                    damagePlayer(b.dmg);
                }
            }
        }
    }

    private void destroyVehicle(Vehicle v) {
        v.active = false;
        addWanted(1);
        showMsg("Kendaraan hancur!");
    }

    private void updateSpawning() {
        if (tick % 60 == 0) {
            int n = 0;
            for (int i = 0; i < MAX_VEH; i++) {
                if (veh[i].active && veh[i].ai && veh[i].type != Vehicle.POLICE) n++;
            }
            if (n < 5) spawnVehicle(rnd(3) == 0 ? Vehicle.BIKE : Vehicle.CAR, true);
        }
        if (tick % 90 == 0) {
            int n = 0;
            for (int i = 0; i < MAX_PED; i++) {
                if (peds[i].active && peds[i].kind == Ped.CIVIL) n++;
            }
            if (n < 10) spawnPed(Ped.CIVIL);
        }
        if (wanted > 0 && tick % 30 == 0) {
            int n = 0;
            for (int i = 0; i < MAX_PED; i++) {
                if (peds[i].active && peds[i].kind == Ped.COP) n++;
            }
            if (n < wanted * 2) spawnPed(Ped.COP);
        }
        if (wanted >= 2 && tick % 50 == 0) {
            int n = 0;
            for (int i = 0; i < MAX_VEH; i++) {
                if (veh[i].active && veh[i].type == Vehicle.POLICE) n++;
            }
            int want = Math.min(4, wanted - 1);
            if (n < want) spawnVehicle(Vehicle.POLICE, true);
        }
    }

    private void addWanted(int n) {
        wanted = Math.min(5, wanted + n);
        wantedT = WANT_TIME;
    }

    private void updateWanted() {
        boolean seen = false;
        for (int i = 0; i < MAX_PED && !seen; i++) {
            if (peds[i].active && peds[i].kind == Ped.COP && dist(px, py, peds[i].x, peds[i].y) < 110f) seen = true;
        }
        for (int i = 0; i < MAX_VEH && !seen; i++) {
            if (veh[i].active && veh[i].type == Vehicle.POLICE && dist(px, py, veh[i].x, veh[i].y) < 150f) seen = true;
        }
        if (seen && wanted > 0) wantedT = WANT_TIME;
        if (wanted > 0) {
            if (wantedT > 0) {
                wantedT--;
            } else {
                wanted--;
                wantedT = WANT_TIME / 2;
            }
        }
    }

    private void damagePlayer(int dmg) {
        hp -= dmg;
        if (hp <= 0) busted();
    }

    private void busted() {
        showMsg("Kamu tertangkap! Uang dipotong separuh.");
        cash /= 2;
        hp = 100;
        wanted = 0;
        wantedT = 0;
        if (inVeh != null) {
            inVeh.occupied = false;
            inVeh.ai = false;
            inVeh.speed = 0f;
            inVeh = null;
        }
        px = spawnTx * TS + 8f;
        py = spawnTy * TS + 8f;
        for (int i = 0; i < MAX_PED; i++) {
            if (peds[i].active && peds[i].kind == Ped.COP) peds[i].active = false;
        }
        for (int i = 0; i < MAX_VEH; i++) {
            if (veh[i].active && veh[i].type == Vehicle.POLICE) veh[i].active = false;
        }
    }

    // ------------------------------------------------------------ render

    private void render() {
        Graphics g = getGraphics();
        int w = getWidth(), h = getHeight();
        int mapW = world.widthPx(), mapH = world.heightPx();

        camX = (int) px - w / 2;
        camY = (int) py - h / 2;
        if (camX > mapW - w) camX = mapW - w;
        if (camY > mapH - h) camY = mapH - h;
        if (camX < 0) camX = 0;
        if (camY < 0) camY = 0;

        g.setColor(0x000000);
        g.fillRect(0, 0, w, h);
        world.draw(g, camX, camY, w, h);
        for (int i = 0; i < MAX_PED; i++) {
            if (peds[i].active) peds[i].draw(g, camX, camY);
        }
        for (int i = 0; i < MAX_VEH; i++) {
            if (veh[i].active) veh[i].draw(g, camX, camY, tick);
        }
        if (inVeh == null) drawPlayer(g);
        for (int i = 0; i < MAX_BUL; i++) {
            if (buls[i].active) buls[i].draw(g, camX, camY);
        }
        drawHud(g, w, h);
        flushGraphics();
    }

    private void drawPlayer(Graphics g) {
        int sx = (int) px - camX;
        int sy = (int) py - camY;
        g.setColor(0x202020);
        g.fillRect(sx - 2, sy + 2, 2, 3);
        g.fillRect(sx, sy + 2, 2, 3);
        g.setColor(0x3080FF);
        g.fillRect(sx - 3, sy - 4, 6, 6);               // jaket
        g.setColor(0xF0C8A0);
        g.fillRect(sx - 2, sy - 8, 4, 4);               // kepala
        g.setColor(0x333333);
        g.drawLine(sx, sy, sx + (int) (pdx * 8f), sy + (int) (pdy * 8f));   // senjata
    }

    private void drawHud(Graphics g, int w, int h) {
        // darah
        g.setColor(0x400000);
        g.fillRect(4, 4, 42, 5);
        g.setColor(0xFF2020);
        g.fillRect(5, 5, Math.max(0, hp) * 40 / 100, 3);

        // bintang wanted level
        for (int i = 0; i < 5; i++) {
            g.setColor(i < wanted ? 0xFFD000 : 0x404040);
            g.fillRect(4 + i * 7, 11, 5, 5);
        }

        int top = Graphics.TOP | Graphics.LEFT;
        g.setColor(0x00FF60);
        g.drawString("$" + cash, 4, 18, top);
        g.setColor(0xFFFFFF);
        g.drawString(WNAME[weapon], 4, h - 16, top);

        // minimap di pojok kanan atas
        int mx = w - world.cols - 4, my = 4;
        g.setColor(0x000000);
        g.fillRect(mx - 1, my - 1, world.cols + 2, world.rows + 2);
        world.drawMini(g, mx, my);
        for (int i = 0; i < MAX_VEH; i++) {
            Vehicle v = veh[i];
            if (!v.active) continue;
            g.setColor(v.ai ? 0xFFFFFF : 0xFFD000);
            g.fillRect(mx + (int) (v.x / TS), my + (int) (v.y / TS), 1, 1);
        }
        g.setColor(0xFF0000);
        g.fillRect(mx + (int) (px / TS) - 1, my + (int) (py / TS) - 1, 3, 3);

        // pesan singkat di bawah layar
        if (msgT > 0) {
            Font f = Font.getDefaultFont();
            int tw = f.stringWidth(msg);
            int x = (w - tw) / 2;
            int y = h - 34;
            g.setColor(0x000000);
            g.fillRect(x - 3, y - 2, tw + 6, f.getHeight() + 4);
            g.setColor(0xFFFFFF);
            g.drawString(msg, x, y, top);
        }
    }

    // ------------------------------------------------------------ input

    protected void keyPressed(int code) {
        setKey(code, true);
    }

    protected void keyReleased(int code) {
        setKey(code, false);
    }

    private void setKey(int code, boolean on) {
        switch (getGameAction(code)) {
            case UP:    kUp = on; break;
            case DOWN:  kDown = on; break;
            case LEFT:  kLeft = on; break;
            case RIGHT: kRight = on; break;
            case FIRE:  kFire = on; break;
            default: break;
        }
        if (on) {
            if (code == '1') evEnter = true;     // masuk / keluar kendaraan
            if (code == '3') evWeapon = true;    // ganti senjata
        }
    }

    // ------------------------------------------------------------ lifecycle

    public void startGame() {
        running = true;
        thread = new Thread(this);
        thread.start();
    }

    public void pauseGame() {
        paused = true;
    }

    public void resumeGame() {
        paused = false;
    }

    public void stopGame() {
        running = false;
    }

    protected void hideNotify() {
        paused = true;
    }

    protected void showNotify() {
        paused = false;
    }

    public void run() {
        while (running) {
            long t0 = System.currentTimeMillis();
            if (!paused) {
                update();
                render();
            }
            long spent = System.currentTimeMillis() - t0;
            if (spent < TICK_MS) {
                try {
                    Thread.sleep(TICK_MS - spent);
                } catch (InterruptedException e) {
                    // abaikan
                }
            }
        }
    }
}
