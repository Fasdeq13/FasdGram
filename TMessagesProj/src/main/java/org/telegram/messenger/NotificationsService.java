/*
 * This is the source code of Telegram for Android v. 1.3.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.messenger;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import org.telegram.ui.LaunchActivity;

public class NotificationsService extends Service {
    private static final String CHANNEL = "fasd_notification_connection";
    private static final int NOTICE = 0x46415345;
    private static final long REFRESH_MS = 60_000L;

    private final Runnable refresh = this::refreshNotifications;

    private void refreshNotifications() {
        if (NotificationRefreshJob.shouldSync()) {
            Utilities.stageQueue.postRunnable(NotificationRefreshJob::requestAccountUpdates);
        } else if (!MessagesController.getGlobalNotificationsSettings().getBoolean("pushService",
                MessagesController.getMainSettings(UserConfig.selectedAccount).getBoolean("keepAliveService", false))) {
            stopSelf();
            return;
        }
        AndroidUtilities.runOnUIThread(refresh, REFRESH_MS);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            String title = LocaleController.getString(R.string.FasdNotificationConnection);
            Notification.Builder builder;
            if (Build.VERSION.SDK_INT >= 26) {
                getSystemService(NotificationManager.class).createNotificationChannel(
                        new NotificationChannel(CHANNEL, title, NotificationManager.IMPORTANCE_MIN));
                builder = new Notification.Builder(this, CHANNEL);
            } else {
                builder = new Notification.Builder(this).setPriority(Notification.PRIORITY_MIN);
            }
            startForeground(NOTICE, builder.setContentTitle(title)
                    .setSmallIcon(R.drawable.notification)
                    .setContentIntent(PendingIntent.getActivity(this, 0,
                            new Intent(this, LaunchActivity.class), PendingIntent.FLAG_IMMUTABLE))
                    .setOngoing(true).setShowWhen(false).build());
        } catch (RuntimeException e) {
            FileLog.e(e);
            stopSelf();
            return START_NOT_STICKY;
        }
        ApplicationLoader.postInitApplication();
        AndroidUtilities.cancelRunOnUIThread(refresh);
        refresh.run();
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        AndroidUtilities.cancelRunOnUIThread(refresh);
        super.onDestroy();
    }
}
