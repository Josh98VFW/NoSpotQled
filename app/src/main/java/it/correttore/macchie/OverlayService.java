package it.correttore.macchie;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;

/** Servizio in primo piano che tiene la velatura sopra a tutte le app. */
public class OverlayService extends Service implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static final String CHANNEL = "overlay";
    private static final int NOTIF_ID = 1;
    private static final int TYPE_SPECIAL_USE = 0x40000000; // ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE

    private static OverlayService instance;
    /** Vero mentre è aperta la calibrazione, che disegna le macchie per conto suo. */
    private static boolean suspended;

    private WindowManager wm;
    private SpotView view;
    private boolean attached;

    public static void start(Context ctx) {
        Intent i = new Intent(ctx, OverlayService.class);
        ctx.startForegroundService(i);
    }

    public static void setSuspended(boolean s) {
        suspended = s;
        if (instance != null) instance.refresh();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        goForeground();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        view = new SpotView(this);
        Config.prefs(this).registerOnSharedPreferenceChangeListener(this);
        refresh();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        refresh();
        return START_STICKY;
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        refresh();
    }

    private void refresh() {
        Config c = Config.load(this);
        boolean canDraw = Settings.canDrawOverlays(this);
        boolean show = c.enabled && !suspended && canDraw;
        view.setConfig(c);
        if (show && !attached) {
            try {
                wm.addView(view, buildParams());
                attached = true;
            } catch (RuntimeException e) {
                attached = false; // permesso revocato o finestra rifiutata
            }
        } else if (!show && attached) {
            try { wm.removeView(view); } catch (RuntimeException ignored) { }
            attached = false;
        }
        if (!c.enabled) {
            stopSelf();
        }
    }

    private WindowManager.LayoutParams buildParams() {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 0;
        lp.y = 0;
        lp.setTitle("CorrettoreMacchie");
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        return lp;
    }

    private void goForeground() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Correttore macchie", NotificationManager.IMPORTANCE_MIN);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
        PendingIntent pi = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setContentTitle("Correttore macchie attivo")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }
    }

    @Override
    public void onDestroy() {
        Config.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        if (attached) {
            try { wm.removeView(view); } catch (RuntimeException ignored) { }
            attached = false;
        }
        if (instance == this) instance = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
