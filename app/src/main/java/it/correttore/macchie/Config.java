package it.correttore.macchie;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Impostazioni salvate: elenco delle macchie da compensare e opzioni generali. */
public final class Config {

    public static final String PREFS = "correttore";
    public static final String KEY_JSON = "config";

    /** Una zona scura sfumata, a forma di ellisse. Coordinate in frazioni dello schermo. */
    public static final class Spot {
        /** Centro: 0..1 della larghezza / altezza dello schermo. */
        public float x = 0.5f, y = 0.5f;
        /** Raggi orizzontale e verticale, in frazioni dell'ALTEZZA dello schermo (così un cerchio resta tondo). */
        public float rx = 0.08f, ry = 0.08f;
        /** Opacità al centro: 0 = niente, 0.95 = quasi nero. */
        public float intensity = 0.15f;
        /** Quanto del raggio è sfumato: 0.05 = bordo netto, 1 = sfuma dal centro. */
        public float softness = 0.7f;
        /** Correzione colore: -1 = toglie più rosso/giallo, 0 = neutro, +1 = toglie più blu. */
        public float tint = 0f;

        JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("x", x); o.put("y", y); o.put("rx", rx); o.put("ry", ry);
            o.put("i", intensity); o.put("s", softness); o.put("t", tint);
            return o;
        }

        static Spot fromJson(JSONObject o) {
            Spot s = new Spot();
            s.x = (float) o.optDouble("x", s.x);
            s.y = (float) o.optDouble("y", s.y);
            s.rx = (float) o.optDouble("rx", s.rx);
            s.ry = (float) o.optDouble("ry", s.ry);
            s.intensity = (float) o.optDouble("i", s.intensity);
            s.softness = (float) o.optDouble("s", s.softness);
            s.tint = (float) o.optDouble("t", s.tint);
            s.clamp();
            return s;
        }

        public void clamp() {
            x = Config.lim(x, 0f, 1f);
            y = Config.lim(y, 0f, 1f);
            rx = Config.lim(rx, 0.005f, 1.5f);
            ry = Config.lim(ry, 0.005f, 1.5f);
            intensity = Config.lim(intensity, 0f, 0.95f);
            softness = Config.lim(softness, 0.05f, 1f);
            tint = Config.lim(tint, -1f, 1f);
        }
    }

    public boolean enabled = true;
    /** Livello di grigio dello sfondo di prova nella schermata di calibrazione (0..255). */
    public int testGray = 230;
    /** Colore dello sfondo di prova: indice in TEST_COLORS (1 = azzurro). */
    public int testColor = 1;

    /** Colori disponibili per lo sfondo di prova: nome e peso di rosso, verde, blu. */
    public static final String[] TEST_COLOR_NAMES = {
            "Grigio", "Azzurro", "Blu", "Ciano", "Verde", "Giallo", "Rosso", "Magenta"
    };
    public static final float[][] TEST_COLORS = {
            {1f, 1f, 1f}, {0.55f, 0.85f, 1f}, {0.2f, 0.35f, 1f}, {0.3f, 1f, 1f},
            {0.3f, 1f, 0.4f}, {1f, 0.95f, 0.4f}, {1f, 0.25f, 0.25f}, {1f, 0.4f, 1f}
    };
    public int selected = 0;
    public final List<Spot> spots = new ArrayList<>();

    public static Config load(Context ctx) {
        Config c = new Config();
        String json = prefs(ctx).getString(KEY_JSON, null);
        if (json != null) {
            try {
                JSONObject o = new JSONObject(json);
                c.enabled = o.optBoolean("enabled", true);
                c.testGray = o.optInt("gray2", 230);
                c.testColor = o.optInt("bgc", 1);
                c.selected = o.optInt("sel", 0);
                JSONArray arr = o.optJSONArray("spots");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        c.spots.add(Spot.fromJson(arr.getJSONObject(i)));
                    }
                }
            } catch (JSONException ignored) {
                // impostazioni corrotte: si riparte dai valori predefiniti
            }
        }
        if (c.spots.isEmpty()) c.spots.add(new Spot());
        c.selected = Math.max(0, Math.min(c.selected, c.spots.size() - 1));
        if (c.testColor < 0 || c.testColor >= TEST_COLORS.length) c.testColor = 1;
        return c;
    }

    public void save(Context ctx) {
        try {
            JSONObject o = new JSONObject();
            o.put("enabled", enabled);
            o.put("gray2", testGray);
            o.put("bgc", testColor);
            o.put("sel", selected);
            JSONArray arr = new JSONArray();
            for (Spot s : spots) arr.put(s.toJson());
            o.put("spots", arr);
            prefs(ctx).edit().putString(KEY_JSON, o.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public Spot current() {
        return spots.get(selected);
    }

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static float lim(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
