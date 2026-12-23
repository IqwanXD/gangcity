import java.io.IOException;
import java.io.InputStream;
import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Peta kota berbasis tile. Legenda karakter di map.txt:
 *   .  jalan      =  trotoar     g  rumput (bisa dilewati)
 *   #  gedung (solid)            ~  air (solid)
 */
public class World {
    public static final int TS = 16;   // ukuran satu tile (piksel)

    public int cols, rows;
    private char[][] map;
    private Image mini;

    public void load(String path) throws IOException {
        InputStream in = getClass().getResourceAsStream(path);
        if (in == null) throw new IOException("Resource tidak ditemukan: " + path);
        StringBuffer sb = new StringBuffer();
        int ch;
        while ((ch = in.read()) != -1) sb.append((char) ch);
        in.close();

        String all = sb.toString();
        Vector lines = new Vector();
        int start = 0;
        for (int i = 0; i <= all.length(); i++) {
            if (i == all.length() || all.charAt(i) == '\n') {
                String ln = all.substring(start, i).trim();
                if (ln.length() > 0) lines.addElement(ln);
                start = i + 1;
            }
        }

        rows = lines.size();
        cols = 0;
        for (int r = 0; r < rows; r++) {
            int len = ((String) lines.elementAt(r)).length();
            if (len > cols) cols = len;
        }
        map = new char[rows][cols];
        for (int r = 0; r < rows; r++) {
            String ln = (String) lines.elementAt(r);
            for (int x = 0; x < cols; x++) {
                map[r][x] = (x < ln.length()) ? ln.charAt(x) : '~';
            }
        }
        buildMini();
    }

    public char tile(int tx, int ty) {
        if (tx < 0 || ty < 0 || tx >= cols || ty >= rows) return '~';
        return map[ty][tx];
    }

    public static boolean isSolid(char c) {
        return c == '#' || c == '~';
    }

    public boolean solid(float x, float y) {
        if (x < 0f || y < 0f) return true;
        return isSolid(tile((int) (x / TS), (int) (y / TS)));
    }

    /** Cek lingkaran berjari-jari r di (x,y) terhadap tembok (8 titik sampel). */
    public boolean blockedCircle(float x, float y, float r) {
        float d = r * 0.7f;
        return solid(x + r, y) || solid(x - r, y) || solid(x, y + r) || solid(x, y - r)
            || solid(x + d, y + d) || solid(x - d, y + d)
            || solid(x + d, y - d) || solid(x - d, y - d);
    }

    public int widthPx() { return cols * TS; }
    public int heightPx() { return rows * TS; }

    private static int colorOf(char c) {
        switch (c) {
            case '.': return 0x3A3A44;
            case '=': return 0x9C9C9C;
            case 'g': return 0x2E8B2E;
            case '#': return 0x7A4A3A;
            default:  return 0x1F5FBF;
        }
    }

    /** Peta mini dibuat sekali (1 piksel per tile) lalu disalin tiap frame. */
    private void buildMini() {
        mini = Image.createImage(cols, rows);
        Graphics g = mini.getGraphics();
        for (int ty = 0; ty < rows; ty++) {
            for (int tx = 0; tx < cols; tx++) {
                g.setColor(colorOf(map[ty][tx]));
                g.fillRect(tx, ty, 1, 1);
            }
        }
    }

    public void drawMini(Graphics g, int x, int y) {
        g.drawImage(mini, x, y, Graphics.TOP | Graphics.LEFT);
    }

    public void draw(Graphics g, int camX, int camY, int vw, int vh) {
        int tx0 = Math.max(0, camX / TS);
        int ty0 = Math.max(0, camY / TS);
        int tx1 = Math.min(cols - 1, (camX + vw) / TS);
        int ty1 = Math.min(rows - 1, (camY + vh) / TS);
        for (int ty = ty0; ty <= ty1; ty++) {
            for (int tx = tx0; tx <= tx1; tx++) {
                drawTile(g, tx, ty, tx * TS - camX, ty * TS - camY);
            }
        }
    }

    private void drawTile(Graphics g, int tx, int ty, int sx, int sy) {
        char c = map[ty][tx];
        switch (c) {
            case '.':
                g.setColor(0x3A3A44);
                g.fillRect(sx, sy, TS, TS);
                g.setColor(0xD8C040);                       // garis tengah jalan
                if ((ty == 8 || ty == 16) && (tx & 3) < 2) g.fillRect(sx + 2, sy + TS - 1, 11, 1);
                if ((tx == 10 || tx == 21) && (ty & 3) < 2) g.fillRect(sx + TS - 1, sy + 2, 1, 11);
                break;
            case '=':
                g.setColor(0x9C9C9C);
                g.fillRect(sx, sy, TS, TS);
                g.setColor(0x7C7C7C);
                g.fillRect(sx, sy + TS - 1, TS, 1);
                break;
            case 'g':
                g.setColor(0x2E8B2E);
                g.fillRect(sx, sy, TS, TS);
                g.setColor(0x46B046);
                g.fillRect(sx + 3 + ((tx * 5) & 3), sy + 4 + ((ty * 3) & 7), 2, 2);
                break;
            case '#': {
                int pal = (tx * 7 + ty * 13) % 3;
                int wall = (pal == 0) ? 0x7A4A3A : (pal == 1) ? 0x5C5C78 : 0x8A7A4A;
                g.setColor(0x201818);
                g.fillRect(sx, sy, TS, TS);
                g.setColor(wall);
                g.fillRect(sx + 1, sy + 1, TS - 2, TS - 2);
                g.setColor(wall + 0x202020);                // atap
                g.fillRect(sx + 3, sy + 3, TS - 6, TS - 6);
                break;
            }
            case '~':
                g.setColor(0x1F5FBF);
                g.fillRect(sx, sy, TS, TS);
                g.setColor(0x4F8FEF);
                g.fillRect(sx + ((tx + ty) & 7), sy + 6, 4, 1);
                break;
            default:
                g.setColor(0x000000);
                g.fillRect(sx, sy, TS, TS);
        }
    }
}
