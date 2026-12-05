package it.correttore.macchie;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.Display;
import android.view.View;
import android.view.WindowManager;

/**
 * Disegna le zone scure sfumate. Le posizioni sono calcolate rispetto allo schermo
 * reale, così l'overlay e la schermata di calibrazione coincidono al pixel.
 */
public class SpotView extends View {

    private static final int STOPS = 32;

    protected Config config;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final int[] loc = new int[2];
    private final Point screen = new Point();

    public SpotView(Context ctx) {
        super(ctx);
        setWillNotDraw(false);
    }

    public void setConfig(Config c) {
        this.config = c;
        invalidate();
    }

    /** Dimensioni reali del display (non quelle della finestra). */
    protected Point screenSize() {
        WindowManager wm = (WindowManager) getContext().getSystemService(Context.WINDOW_SERVICE);
        Display d = wm.getDefaultDisplay();
        d.getRealSize(screen);
        if (screen.x <= 0 || screen.y <= 0) {
            screen.set(Math.max(1, getWidth()), Math.max(1, getHeight()));
        }
        return screen;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (config == null) return;
        Point s = screenSize();
        getLocationOnScreen(loc);
        canvas.save();
        canvas.translate(-loc[0], -loc[1]);
        for (Config.Spot spot : config.spots) {
            drawSpot(canvas, spot, s.x, s.y);
        }
        canvas.restore();
    }

    protected void drawSpot(Canvas canvas, Config.Spot sp, int w, int h) {
        if (sp.intensity <= 0f) return;
        float cx = sp.x * w, cy = sp.y * h;
        float rx = sp.rx * h, ry = sp.ry * h;

        // Colore della "velatura": nero, oppure leggermente colorato per correggere una dominante.
        // Una velatura gialla scura toglie più blu; una blu scura toglie più rosso/verde.
        int r = 0, g = 0, b = 0;
        if (sp.tint > 0) { r = Math.round(90 * sp.tint); g = Math.round(75 * sp.tint); }
        else if (sp.tint < 0) { b = Math.round(-90 * sp.tint); g = Math.round(-20 * sp.tint); }

        float plateau = 1f - sp.softness;
        int[] colors = new int[STOPS + 1];
        float[] pos = new float[STOPS + 1];
        for (int i = 0; i <= STOPS; i++) {
            float t = i / (float) STOPS;
            float a;
            if (t <= plateau) {
                a = 1f;
            } else {
                float u = (t - plateau) / (1f - plateau);
                a = 1f - u * u * (3f - 2f * u); // smoothstep: nessun bordo visibile
            }
            pos[i] = t;
            colors[i] = Color.argb(Math.round(255f * sp.intensity * a), r, g, b);
        }
        paint.setShader(new RadialGradient(0f, 0f, 1f, colors, pos, Shader.TileMode.CLAMP));
        canvas.save();
        canvas.translate(cx, cy);
        canvas.scale(rx, ry);
        canvas.drawCircle(0f, 0f, 1f, paint);
        canvas.restore();
        paint.setShader(null);
    }
}
