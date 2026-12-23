/** Tabel sinus/kosinus (derajat). Dihitung sekali saat class dimuat. */
public final class Trig {
    public static final float[] COS = new float[360];
    public static final float[] SIN = new float[360];

    static {
        for (int i = 0; i < 360; i++) {
            double r = i * Math.PI / 180.0;
            COS[i] = (float) Math.cos(r);
            SIN[i] = (float) Math.sin(r);
        }
    }

    public static float sqrt(float v) {
        return (float) Math.sqrt(v);
    }
}
