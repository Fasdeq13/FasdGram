package org.telegram.ui;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.Process;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.FasdSafeMode;
import org.telegram.messenger.R;

import java.io.IOException;
import java.util.List;

public final class FasdRecoveryActivity extends Activity {
    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        int padding = Math.round(24 * getResources().getDisplayMetrics().density);
        content.setPadding(padding, padding, padding, padding);

        TextView title = new TextView(this);
        title.setText(R.string.PluginsSafeMode);
        title.setTextSize(25);
        title.setGravity(Gravity.CENTER);
        content.addView(title);

        TextView info = new TextView(this);
        info.setText(R.string.FasdSafeModeInfo);
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, padding, 0, padding);
        content.addView(info);

        Button recovery = new Button(this);
        recovery.setText(R.string.FasdSafeModeStart);
        recovery.setOnClickListener(v -> restart(true));
        content.addView(recovery, new LinearLayout.LayoutParams(-1, -2));

        Button ordinary = new Button(this);
        ordinary.setText(R.string.FasdSafeModeExit);
        ordinary.setOnClickListener(v -> restart(false));
        content.addView(ordinary, new LinearLayout.LayoutParams(-1, -2));
        setContentView(content);
    }

    private void restart(boolean safe) {
        try {
            if (!FasdSafeMode.request(this, safe)) throw new IOException();
        } catch (IOException e) {
            Toast.makeText(this, R.string.ErrorOccurred, Toast.LENGTH_SHORT).show();
            return;
        }

        ActivityManager manager = getSystemService(ActivityManager.class);
        List<ActivityManager.RunningAppProcessInfo> processes = manager == null ? null : manager.getRunningAppProcesses();
        if (processes != null) {
            for (ActivityManager.RunningAppProcessInfo process : processes) {
                if (process.uid == Process.myUid() && getPackageName().equals(process.processName)) {
                    Process.killProcess(process.pid);
                    break;
                }
            }
        }
        Intent launch = new Intent(this, LaunchActivity.class)
                .setAction(Intent.ACTION_MAIN)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(launch);
        finish();
    }
}
