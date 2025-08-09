package com.rockchip.server;

import android.content.Context;
import com.rockchip.policy.PolicyBase;
import com.rockchip.policy.PolicyInfo;
import android.util.Slog;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PolicyManager {
    private static final String TAG = PolicyManager.class.getSimpleName();
    private final Context mContext;
    private final Map<String, PolicyBase> mPolicyMap = new HashMap<>();
    private final List<PolicyBase> mPolicyList = new ArrayList<>();

    public PolicyManager(Context context) {
        mContext = context;
    }

    public void loadPolicies(String policyDir) {
        List<PolicyBase> policies = PolicyLoader.loadPolicies(mContext, policyDir);
        for (PolicyBase policy : policies) {
            addPolicy(policy);
        }
    }

    public void addPolicy(PolicyBase policy) {
        if (policy != null) {
            String policyName = policy.getPolicyInfo().name;
            if (!mPolicyMap.containsKey(policyName)) {
                mPolicyMap.put(policyName, policy);
                mPolicyList.add(policy);
                Slog.i(TAG, "Policy added: " + policyName);
            } else {
                Slog.w(TAG, "Policy already exists: " + policyName);
            }
        }
    }

    public void removePolicy(String policyName) {
        if (mPolicyMap.containsKey(policyName)) {
            PolicyBase policy = mPolicyMap.remove(policyName);
            mPolicyList.remove(policy);
            Slog.i(TAG, "Policy removed: " + policyName);
        } else {
            Slog.w(TAG, "Policy not found: " + policyName);
        }
    }

    public String getPolicyNameByPolicyId(int policyId) {
        for (PolicyBase policy : mPolicyList) {
            if (policy.getPolicyInfo().id == policyId) {
                return policy.getPolicyInfo().name;
            }
        }
        return "unknown";
    }

    public PolicyBase getPolicy(String policyName) {
        return mPolicyMap.get(policyName);
    }

    public List<PolicyBase> getAllPolicies() {
        return mPolicyList;
    }

    public List<String> getPolicyNames() {
        return new ArrayList<>(mPolicyMap.keySet());
    }

    public void enablePolicy(String policyName) {
        PolicyBase policy = getPolicy(policyName);
        if (policy != null) {
            policy.enable();
        }
    }

    public void disablePolicy(String policyName) {
        PolicyBase policy = getPolicy(policyName);
        if (policy != null) {
            policy.disable();
        }
    }

    public Object execPolicyFunction(String policyName, String functionName, Object... args) {
        PolicyBase policy = getPolicy(policyName);
        if (policy != null) {
            return policy.execFunction(functionName, args);
        }
        return null;
    }

    public Object execPolicyFunction(int policyId, String functionName, Object... args) {
        for (PolicyBase policy : mPolicyList) {
            if (policy.getPolicyInfo().id == policyId) {
                return policy.execFunction(functionName, args);
            }
        }
        return null;
    }

    public PolicyInfo getPolicyInfo(String policyName) {
        PolicyBase policy = getPolicy(policyName);
        if (policy != null) {
            return policy.getPolicyInfo();
        }
        return null;
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("PolicyManager dump:");
        synchronized (mPolicyList) {
            for (PolicyBase policy : mPolicyList) {
                pw.println("  " + policy.getPolicyInfo());
            }
        }
    }

    public boolean switchDebug() {
        boolean debug = false;
        synchronized (mPolicyList) {
            for (PolicyBase policy : mPolicyList) {
                debug = policy.switchDebug();
            }
        }
        return debug;
    }
}