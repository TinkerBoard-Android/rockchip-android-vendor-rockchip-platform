package com.rockchip.server.action;

import android.content.Context;
import android.os.Process;
import android.util.Slog;
import com.rockchip.policy.PolicyInfo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;
import java.util.List;

public class ProcessSched {
    private static final String TAG = ProcessSched.class.getSimpleName();
    private static Boolean DEBUG = false;

    public ProcessSched(Context context) {
    }

    public boolean switchDebug() {
        DEBUG = !DEBUG;
        return DEBUG;
    }

    public void doAction(PolicyInfo.ExecutableAction action, String runtimeData) {
        Map<String, Object> params = action.getParams();
        if (params == null) return;

        String processName = asString(params.get("processName"));
        if (processName == null) {
            Slog.w(TAG, "ProcessSched action is missing 'processName' in params.");
            return;
        }

        int pid = getPidByName(processName);
        if (pid != -1) {
            if (DEBUG) Slog.d(TAG, "Handling ProcessSched for " + processName + " (pid: " + pid + ")");
            
            Object threadRulesObj = params.get("thread_rules");
            if (threadRulesObj instanceof List) {
                // Full implementation to set thread priorities would go here.
                // This is a placeholder to show where the logic would be.
                 Slog.i(TAG, "Thread-specific rules found but not yet implemented.");
            }
        } else {
            if (DEBUG) Slog.w(TAG, "Could not find PID for process: " + processName);
        }
    }

    private int getPidByName(String processName) {
        try {
            return Files.list(Paths.get("/proc"))
                    .filter(p -> p.getFileName().toString().matches("\\d+"))
                    .map(p -> Integer.parseInt(p.getFileName().toString()))
                    .filter(pid -> {
                        try {
                            byte[] bytes = Files.readAllBytes(Paths.get("/proc/" + pid + "/cmdline"));
                            String cmdline = new String(bytes).trim();
                            int idx = cmdline.indexOf('\0');
                            if (idx > 0) cmdline = cmdline.substring(0, idx);
                            return cmdline.equals(processName);
                        } catch (IOException e) {
                            return false;
                        }
                    })
                    .findFirst()
                    .orElse(-1);
        } catch (IOException e) {
            Slog.e(TAG, "Error reading /proc directory", e);
            return -1;
        }
    }

    private static String asString(Object o) {
        return (o instanceof String) ? (String) o : null;
    }
}
