package com.android.server;

import android.annotation.NonNull;
import android.annotation.Nullable;
import androidx.annotation.Keep;

/**
 * ProcessStateInfo
 * 如果外部（除了直接编译到 services.jar 的）需要使用 ProcessStateInfo 类，
 * 需要添加 @Keep 注解，否则编译时会被优化或混淆，导致运行时无法找到此类而崩溃。
 * @hide
 */
@Keep
public class ProcessStateInfo {

    private String packageName;
    private String processName;
    private int pid;
    private int uid;
    private int userId;
    private int curAdj;
    private String curAdjType;
    private long lastPss;
    private int flags;
    private int privateFlags;
    private int curProcState;
    private int curSchedGroup;
    //store the tunning result
    private boolean adjTunned;
    private int tunnedAdj;
    private String tunnedAdjType;
    private int tunnedProcState;
    private int tunnedSchedGroup;
    private int renderThreadTid;

    public ProcessStateInfo() {
    }

    public void resetTunningParams() {
        adjTunned = false;
        tunnedAdj = curAdj;
        tunnedAdjType = curAdjType;
        tunnedProcState = curProcState;
        tunnedSchedGroup = curSchedGroup;
    }

    @Nullable
    public String getPackageName() {
        return packageName;
    }

    @Nullable
    public String getProcessName() {
        return processName;
    }

    public int getPid() {
        return pid;
    }

    public int getUid() {
        return uid;
    }

    public int getUserId() {
        return userId;
    }

    public int getCurAdj() {
        return curAdj;
    }

    @Nullable
    public String getCurAdjType() {
        return curAdjType;
    }

    public long getLastPss() {
        return lastPss;
    }

    public int getFlags() {
        return flags;
    }

    public int getPrivateFlags() {
        return privateFlags;
    }

    public int getCurProcState() {
        return curProcState;
    }

    public int getCurSchedGroup() {
        return curSchedGroup;
    }

    public boolean isAdjTunned() {
        return adjTunned;
    }

    public int getTunnedAdj() {
        return tunnedAdj;
    }

    @Nullable
    public String getTunnedAdjType() {
        return tunnedAdjType;
    }

    public int getTunnedProcState() {
        return tunnedProcState;
    }

    public int getRenderThreadTid() {
        return renderThreadTid;
    }

    public void setPackageName(@NonNull String packageName) {
        this.packageName = packageName;
    }

    public void setProcessName(@NonNull String processName) {
        this.processName = processName;
    }

    public void setPid(int pid) {
        this.pid = pid;
    }

    public void setUid(int uid) {
        this.uid = uid;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public void setCurAdj(int curAdj) {
        this.curAdj = curAdj;
    }

    public void setCurAdjType(@NonNull String curAdjType) {
        this.curAdjType = curAdjType;
    }

    public void setLastPss(long lastPss) {
        this.lastPss = lastPss;
    }

    public void setFlags(int flags) {
        this.flags = flags;
    }

    public void setPrivateFlags(int privateFlags) {
        this.privateFlags = privateFlags;
    }

    public void setCurProcState(int curProcState) {
        this.curProcState = curProcState;
    }

    public void setCurSchedGroup(int curSchedGroup) {
        this.curSchedGroup = curSchedGroup;
    }

    public void setAdjTunned(boolean adjTunned) {
        this.adjTunned = adjTunned;
    }

    public void setTunnedAdj(int tunnedAdj) {
        this.tunnedAdj = tunnedAdj;
    }

    public void setTunnedAdjType(@NonNull String tunnedAdjType) {
        this.tunnedAdjType = tunnedAdjType;
    }

    public void setTunnedProcState(int tunnedProcState) {
        this.tunnedProcState = tunnedProcState;
    }

    public void setTunnedSchedGroup(int tunnedSchedGroup) {
        this.tunnedSchedGroup = tunnedSchedGroup;
    }

    public void setRenderThreadTid(int renderThreadTid) {
        this.renderThreadTid = renderThreadTid;
    }

    @Override
    public String toString() {
        return "ProcessStateInfo{" +
                "packageName='" + packageName + '\'' +
                ", processName='" + processName + '\'' +
                ", pid=" + pid +
                ", uid=" + uid +
                '}';
    }
}