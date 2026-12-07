package it.correttore.macchie;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;

import java.util.Locale;

/**
 * Schermata di calibrazione, comandata con le frecce del telecomando.
 * OK cambia modalità, Indietro salva ed esce (la velatura resta attiva sopra le altre app).
 */
public class MainActivity extends Activity {

    private static final String[] MODES = {
            "POSIZIONE", "DIMENSIONE", "INTENSITÀ E SFUMATURA", "COLORE",
            "MACCHIE", "SFONDO DI PROVA", "COLORE SFONDO", "ATTIVA / DISATTIVA"
    };
    private static final String[] HELP = {
            "Frecce: sposta la macchia",
            "◀ ▶ larghezza   ▲ ▼ altezza",
            "▲ ▼ intensità   ◀ ▶ sfumatura del bordo",
            "◀ ▶ correzione colore (blu ↔ giallo)",
            "◀ ▶ scegli macchia   ▲ aggiungi   ▼ elimina",
            "▲ ▼ luminosità sfondo   ◀ ▶ confronto con/senza correzione",
            "◀ ▶ cambia colore dello sfondo di prova",
            "Qualsiasi freccia: attiva o disattiva la correzione"
    };

    private Config config;
    private CalibrationView view;
    private int mode = 0;
    private boolean showCorrection = true;
    private boolean permAsked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        config = Config.load(this);
        view = new CalibrationView(this);
        view.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        view.setConfig(config);
        setContentView(view);
    }

    @Override
    protected void onResume() {
        super.onResume();
        OverlayService.setSuspended(true);
        if (!Settings.canDrawOverlays(this) && !permAsked) {
            permAsked = true;
            openOverlaySettings();
        }
        view.invalidate();
    }

    @Override
    protected void onPause() {
        config.save(this);
        OverlayService.setSuspended(false);
        if (config.enabled && Settings.canDrawOverlays(this)) {
            try { OverlayService.start(this); } catch (RuntimeException ignored) { }
            KeepAliveJob.schedule(this);
        }
        super.onPause();
    }

    private void openOverlaySettings() {
        Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            // Su molti Google TV questa schermata non esiste: istruzioni ADB mostrate a video.
            view.invalidate();
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        int rep = event.getRepeatCount();
        float acc = 1f + Math.min(rep, 40) / 4f; // tenendo premuto accelera
        Config.Spot s = config.current();
        boolean handled = true;

        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_BUTTON_A:
                if (rep == 0) mode = (mode + 1) % MODES.length;
                break;
            case KeyEvent.KEYCODE_MENU:
                if (rep == 0) mode = (mode + MODES.length - 1) % MODES.length;
                break;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                arrow(keyCode, rep, acc, s);
                break;
            default:
                handled = false;
        }
        if (handled) {
            for (Config.Spot sp : config.spots) sp.clamp();
            config.save(this);
            view.invalidate();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void arrow(int key, int rep, float acc, Config.Spot s) {
        int dx = key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 0;
        int dy = key == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : key == KeyEvent.KEYCODE_DPAD_UP ? -1 : 0;
        switch (mode) {
            case 0: // posizione (passo ~2 px su 1080p)
                Point p = view.screenSize();
                s.x += dx * acc * 2f / p.x;
                s.y += dy * acc * 2f / p.y;
                break;
            case 1: // dimensione
                s.rx *= (float) Math.pow(1.01, dx * acc);
                s.ry *= (float) Math.pow(1.01, -dy * acc);
                break;
            case 2: // intensità e sfumatura
                s.intensity += -dy * 0.005f * Math.min(acc, 4f);
                s.softness += dx * 0.01f * Math.min(acc, 4f);
                break;
            case 3: // colore
                s.tint += dx * 0.02f;
                break;
            case 4: // gestione macchie
                if (rep > 0) break;
                if (dx != 0) {
                    int n = config.spots.size();
                    config.selected = (config.selected + dx + n) % n;
                } else if (dy < 0) {
                    Config.Spot ns = new Config.Spot();
                    config.spots.add(ns);
                    config.selected = config.spots.size() - 1;
                } else if (dy > 0 && config.spots.size() > 1) {
                    config.spots.remove(config.selected);
                    config.selected = Math.max(0, config.selected - 1);
                }
                break;
            case 5: // sfondo di prova / confronto
                if (dy != 0) config.testGray = Math.max(0, Math.min(255, config.testGray - dy * Math.round(acc)));
                if (dx != 0 && rep == 0) showCorrection = !showCorrection;
                break;
            case 6: // colore dello sfondo di prova
                if (rep > 0 || dx == 0) break;
                int nc = Config.TEST_COLORS.length;
                config.testColor = (config.testColor + dx + nc) % nc;
                break;
            case 7: // on/off
                if (rep > 0) break;
                config.enabled = !config.enabled;
                if (config.enabled && !Settings.canDrawOverlays(this)) openOverlaySettings();
                break;
        }
    }

    /** Sfondo grigio uniforme + macchie + indicazioni a video. */
    private class CalibrationView extends SpotView {
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint box = new Paint();
        private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);

        CalibrationView(Context ctx) {
            super(ctx);
            setFocusable(true);
            box.setColor(Color.argb(200, 0, 0, 0));
            outline.setStyle(Paint.Style.STROKE);
            outline.setStrokeWidth(2f);
            outline.setColor(Color.argb(160, 255, 80, 80));
            outline.setPathEffect(new DashPathEffect(new float[]{12f, 10f}, 0f));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int g = config.testGray;
            float[] k = Config.TEST_COLORS[config.testColor];
            canvas.drawColor(Color.rgb(Math.round(g * k[0]), Math.round(g * k[1]), Math.round(g * k[2])));
            if (showCorrection) super.onDraw(canvas);

            Point scr = screenSize();
            int w = scr.x, h = scr.y;
            Config.Spot s = config.current();
            float cx = s.x * w, cy = s.y * h;

            // Contorno e mirino solo nelle modalità di posizionamento, per giudicare le altre "a occhio pulito".
            if (mode == 0 || mode == 1 || mode == 4) {
                float rx = s.rx * h, ry = s.ry * h;
                canvas.drawOval(new RectF(cx - rx, cy - ry, cx + rx, cy + ry), outline);
                canvas.drawLine(cx - 15, cy, cx + 15, cy, outline);
                canvas.drawLine(cx, cy - 15, cx, cy + 15, outline);
            }

            // Riquadro informazioni dal lato opposto alla macchia selezionata.
            float ts = h / 36f;
            text.setTextSize(ts);
            String[] lines = buildLines(s);
            float lh = ts * 1.35f;
            float bw = 0;
            for (String l : lines) bw = Math.max(bw, text.measureText(l));
            float bh = lh * lines.length + ts * 0.6f;
            float bx = (s.x < 0.5f) ? w - bw - ts * 2.5f : ts * 1.5f;
            float by = (s.y < 0.5f) ? h - bh - ts * 1.5f : ts * 1.5f;
            canvas.drawRect(bx - ts * 0.5f, by, bx + bw + ts * 0.5f, by + bh, box);
            for (int i = 0; i < lines.length; i++) {
                text.setColor(i == 0 ? Color.rgb(255, 210, 90)
                        : lines[i].startsWith("!") ? Color.rgb(255, 120, 120) : Color.WHITE);
                canvas.drawText(lines[i], bx, by + lh * (i + 1), text);
            }
        }

        private String[] buildLines(Config.Spot s) {
            boolean perm = Settings.canDrawOverlays(getContext());
            String state = config.enabled ? "ATTIVA" : "DISATTIVATA";
            String cmp = showCorrection ? "" : "   [correzione nascosta]";
            String l0 = "Modalità: " + MODES[mode] + "   (OK = cambia)";
            String l1 = HELP[mode];
            String l2 = String.format(Locale.ITALY,
                    "Macchia %d/%d   intensità %.0f%%   sfumatura %.0f%%   colore %+.2f",
                    config.selected + 1, config.spots.size(),
                    s.intensity * 100, s.softness * 100, s.tint);
            String l3 = "Correzione: " + state + "   sfondo " + Config.TEST_COLOR_NAMES[config.testColor] + " " + config.testGray + cmp
                    + "   Indietro = salva ed esci";
            if (!perm) {
                return new String[]{l0, l1, l2, l3,
                        "! Manca il permesso \"mostra sopra altre app\".",
                        "! Da PC:  adb shell appops set " + getContext().getPackageName()
                                + " SYSTEM_ALERT_WINDOW allow"};
            }
            return new String[]{l0, l1, l2, l3};
        }
    }
}
