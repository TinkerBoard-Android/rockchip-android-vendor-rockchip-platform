package com.rockchip.server;

import com.rockchip.policy.PolicyInfo;
import com.android.server.ProcessStateInfo;
import java.util.List;

/**
 * Internal interface for MagicBoostCoreService, available only within the system server.
 * @hide
 */
public abstract class MagicBoostInternal {
    public abstract boolean doAction(int policyId, String actionName, String actionInfo);
    public abstract Object exec(String policyName, String fun, Object... args);
    public abstract Object exec(int policyId, String fun, Object... args);
    public abstract PolicyInfo getPolicyInfo(String name);
    public abstract List<ProcessStateInfo> getRunningProcesses();
    public abstract ProcessStateInfo getTopApp();
}