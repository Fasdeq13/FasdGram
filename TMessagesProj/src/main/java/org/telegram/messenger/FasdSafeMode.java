package org.telegram.messenger;

import android.content.Context;

import java.io.File;
import java.io.IOException;

public final class FasdSafeMode {
    public static final String RECOVERY_SUFFIX = ":fasd_recovery";
    private static volatile boolean active;

    private FasdSafeMode() {}

    public static boolean isActive() {
        return active;
    }

    private static File requestFile(Context context) {
        return new File(context.getNoBackupFilesDir(), "fasd-safe-start");
    }

    public static boolean request(Context context, boolean enable) throws IOException {
        File file = requestFile(context);
        return enable ? file.exists() || file.createNewFile() : !file.exists() || file.delete();
    }

    static void consumeRequest(Context context) {
        active = requestFile(context).delete();
    }
}
