package it.correttore.macchie;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/** Riattiva la velatura all'accensione del TV e dopo un aggiornamento dell'app. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        KeepAliveJob.schedule(ctx);
        if (Config.load(ctx).enabled && Settings.canDrawOverlays(ctx)) {
            try {
                OverlayService.start(ctx);
            } catch (RuntimeException ignored) {
                // alcuni firmware rifiutano l'avvio: si riattiva aprendo l'app
            }
        }
    }
}
