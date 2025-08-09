package com.rockchip.server;

import com.android.server.ProcessStateInfo;
import com.rockchip.policy.PolicyInfo;

import java.util.List;

/**
 * The internal interface for the MagicBoostCoreService.
 * This is used for communication between different components within the system server.
 */
public abstract class MagicBoostInternal {

    public abstract boolean doAction(int policyId, PolicyInfo.ExecutableAction action, String data);

    public abstract Object exec(String policyName, String fun, Object... args);

    public abstract Object exec(int policyId, String fun, Object... args);

    public abstract PolicyInfo getPolicyInfo(String name);

    public abstract List<ProcessStateInfo> getRunningProcesses();

    public abstract ProcessStateInfo getTopApp();
}
