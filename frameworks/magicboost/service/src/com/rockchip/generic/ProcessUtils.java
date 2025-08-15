package com.rockchip.generic;

import android.util.Slog;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;

public class ProcessUtils {
    private static final String TAG = ProcessUtils.class.getSimpleName();

    public static ArrayList<Integer> getPidsByName(String processName) {
        ArrayList<Integer> pids = new ArrayList<>();
        try {
            Files.list(Paths.get("/proc"))
                    .filter(p -> p.getFileName().toString().matches("\\d+"))
                    .map(p -> Integer.parseInt(p.getFileName().toString()))
                    .forEach(pid -> {
                        try {
                            byte[] bytes = Files.readAllBytes(Paths.get("/proc/" + pid + "/comm"));
                            String comm = new String(bytes).trim();
                            if (comm.contains(processName)) {
                                pids.add(pid);
                            }
                        } catch (IOException e) {
                            // 忽略读取失败的进程
                        }
                    });
        } catch (IOException e) {
            Slog.e(TAG, "Error reading /proc directory", e);
        }
        return pids;
    }
}
