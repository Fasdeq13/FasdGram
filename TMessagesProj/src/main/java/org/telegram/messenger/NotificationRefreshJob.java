package org.telegram.messenger;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.SystemClock;
import android.text.TextUtils;

import org.telegram.tgnet.ConnectionsManager;

import java.util.concurrent.TimeUnit;

public final class NotificationRefreshJob extends JobService {
    private static final int JOB_ID = 0x46415344;
    private static final long TIMEOUT_MS = 18_000L;

    private volatile JobParameters running;

    static void updateSchedule() {
        Context context = ApplicationLoader.applicationContext;
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler == null) return;

        if (!shouldSync()) {
            if (scheduler.getPendingJob(JOB_ID) != null) scheduler.cancel(JOB_ID);
            return;
        }
        if (scheduler.getPendingJob(JOB_ID) == null) {
            scheduler.schedule(new JobInfo.Builder(JOB_ID, new ComponentName(context, NotificationRefreshJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .setPeriodic(TimeUnit.MINUTES.toMillis(15))
                    .build());
        }
    }

    static boolean shouldSync() {
        boolean available = ApplicationLoader.getPushProvider().hasServices() && !TextUtils.isEmpty(SharedConfig.pushString);
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
            if (needsFallback(account, available)) return true;
        }
        return false;
    }

    private static boolean needsFallback(int account, boolean pushAvailable) {
        UserConfig config = UserConfig.getInstance(account);
        return config.isClientActivated() && (!pushAvailable || !config.registeredForPush)
                && MessagesController.getNotificationsSettings(account).getBoolean("pushConnection", true);
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        ApplicationLoader.postInitApplication();
        if (!shouldSync()) return false;
        running = params;
        long deadline = SystemClock.elapsedRealtime() + TIMEOUT_MS;
        Utilities.stageQueue.postRunnable(() -> {
            if (running != params) return;
            requestAccountUpdates();
            awaitSync(params, deadline);
        });
        return true;
    }

    static void requestAccountUpdates() {
        boolean pushAvailable = ApplicationLoader.getPushProvider().hasServices() && !TextUtils.isEmpty(SharedConfig.pushString);
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
            if (!needsFallback(account, pushAvailable)) continue;
            ConnectionsManager.getInstance(account).resumeNetworkMaybe();
            MessagesController.getInstance(account).getDifference();
        }
    }

    private void awaitSync(JobParameters params, long deadline) {
        if (running != params) return;
        if (SystemClock.elapsedRealtime() < deadline) {
            for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
                if (UserConfig.getInstance(account).isClientActivated()
                        && MessagesController.getInstance(account).isNotificationSyncInProgress()) {
                    Utilities.stageQueue.postRunnable(() -> awaitSync(params, deadline), 500);
                    return;
                }
            }
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (running == params) {
                running = null;
                jobFinished(params, false);
            }
        });
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        if (running == params) running = null;
        return false;
    }
}
