package com.rockchip.server.thread;

import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;

public class ThreadPool {
    private static final int CPU_COUNT = Runtime.getRuntime().availableProcessors();
    private static final int CORE_POOL_SIZE = Math.max(2, Math.min(CPU_COUNT - 1, 4));
    private static final int MAXIMUM_POOL_SIZE = CPU_COUNT * 2 + 1;
    private static final int KEEP_ALIVE_SECONDS = 60;
    private static final ThreadPoolExecutor sExecutor = new ThreadPoolExecutor(CORE_POOL_SIZE, MAXIMUM_POOL_SIZE,
            KEEP_ALIVE_SECONDS, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
    private static Handler sMainHandler;
    private static HandlerThread sWorkerThread;
    private static Handler sWorkerHandler;

    public static Executor getExecutor() {
        return sExecutor;
    }

    public static Handler getWorkerHandler() {
        if (sWorkerThread == null) {
            sWorkerThread = new HandlerThread("worker");
            sWorkerThread.start();
            sWorkerHandler = new Handler(sWorkerThread.getLooper());
        }
        return sWorkerHandler;
    }

    public static Looper getWorkerLooper() {
        return getWorkerHandler().getLooper();
    }

    public static Handler getMainHandler() {
        if (sMainHandler == null) {
            sMainHandler = new Handler(Looper.getMainLooper());
        }
        return sMainHandler;
    }

    public static void runOnWorker(Runnable runnable) {
        getWorkerHandler().post(runnable);
    }

    public static void runOnMain(Runnable runnable) {
        getMainHandler().post(runnable);
    }
}