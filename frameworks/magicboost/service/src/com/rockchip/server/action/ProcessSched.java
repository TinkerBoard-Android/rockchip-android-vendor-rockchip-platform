package com.rockchip.server.action;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import android.content.Context;
import android.os.Process;
import android.util.Slog;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

public class ProcessSched {
    private static final String TAG = ProcessSched.class.getSimpleName();

    public ProcessSched(Context context) {
        // Context is not used in this implementation
    }

    public void doAction(String actionInfo, boolean enable) {
        if (actionInfo == null) {
            return;
        }
        try {
            JSONObject json = new JSONObject(actionInfo);
            String processName = json.getString("process_name");
            int schedGroup = json.getInt("sched_group");

            int pid = getPidByName(processName);
            if (pid != -1) {
                if (enable) {
                    Slog.d(TAG, "Setting sched group for " + processName + " (pid: " + pid + ") to " + schedGroup);
                    Process.setProcessGroup(pid, schedGroup);
                } else {
                    // Reset to default sched group? The API does not directly support this.
                    // This might require setting it back to a known default group.
                }
            }
        } catch (JSONException e) {
            Slog.e(TAG, "Error parsing ProcessSched action info", e);
        }
    }

    private int getPidByName(String processName) {
        // This is a simplified and not very efficient way to get a PID.
        // A real implementation should use a more robust method.
        try {
            return Files.lines(Paths.get("/proc"))
                    .filter(line -> line.matches("\\d+"))
                    .map(Integer::parseInt)
                    .filter(pid -> {
                        try {
                            String cmdline = new String(Files.readAllBytes(Paths.get("/proc/" + pid + "/cmdline"))).trim();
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
}