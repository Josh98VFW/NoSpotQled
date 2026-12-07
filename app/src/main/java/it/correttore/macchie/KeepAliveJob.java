package it.correttore.macchie;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;

/**
 * Controllo di riserva: il sistema lo esegue dopo l'accensione e poi periodicamente
 * (anche se il firmware non consegna l'avviso di avvio) e riaccende la velatura se serve.
 */
public class KeepAliveJob extends JobService {

    private static final int JOB_PERIODIC = 1001;
    private static final int JOB_SOON = 1002;

    /** Pianifica il controllo periodico (sopravvive ai riavvii) e uno a breve. */
    public static void schedule(Context ctx) {
        JobScheduler js = ctx.getSystemService(JobScheduler.class);
        if (js == null) return;
        ComponentName cn = new ComponentName(ctx, KeepAliveJob.class);
        try {
            js.schedule(new JobInfo.Builder(JOB_PERIODIC, cn)
                    .setPeriodic(15 * 60 * 1000L)
                    .setPersisted(true)
                    .build());
            js.schedule(new JobInfo.Builder(JOB_SOON, cn)
                    .setMinimumLatency(20 * 1000L)
                    .setOverrideDeadline(60 * 1000L)
                    .setPersisted(true)
                    .build());
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        Context ctx = getApplicationContext();
        if (Config.load(ctx).enabled && Settings.canDrawOverlays(ctx)) {
            try { OverlayService.start(ctx); } catch (RuntimeException ignored) { }
        }
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
