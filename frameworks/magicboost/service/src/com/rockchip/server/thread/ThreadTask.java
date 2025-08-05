package com.rockchip.server.thread;

import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;

public class ThreadTask<T> extends FutureTask<T> {
    private final Object lock = new Object();
    private T result;

    public ThreadTask(Callable<T> callable) {
        super(callable);
    }

    @Override
    protected void done() {
        try {
            result = get();
        } catch (Exception e) {
            e.printStackTrace();
        }
        synchronized (lock) {
            lock.notifyAll();
        }
    }

    public T getResult() {
        if (isDone()) {
            return result;
        }
        synchronized (lock) {
            try {
                lock.wait();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        return result;
    }
}