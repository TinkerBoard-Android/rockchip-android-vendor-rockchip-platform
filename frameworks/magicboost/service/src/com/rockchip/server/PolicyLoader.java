package com.rockchip.server;

import com.google.gson.Gson;
import com.rockchip.policy.PolicyBase;
import com.rockchip.policy.PolicyInfo;
import android.content.Context;
import android.util.Slog;

import java.io.File;
import java.io.FileReader;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

public class PolicyLoader {
    private static final String TAG = PolicyLoader.class.getSimpleName();

    public static List<PolicyBase> loadPolicies(Context context, String policyDir) {
        List<PolicyBase> policies = new ArrayList<>();
        File dir = new File(policyDir);
        if (!dir.exists() || !dir.isDirectory()) {
            Slog.e(TAG, "Policy directory does not exist or is not a directory: " + policyDir);
            return policies;
        }

        Gson gson = new Gson();
        File[] policyFiles = dir.listFiles((d, name) -> name.endsWith(".json"));

        if (policyFiles != null) {
            for (File policyFile : policyFiles) {
                try (FileReader reader = new FileReader(policyFile)) {
                    PolicyInfo policyInfo = gson.fromJson(reader, PolicyInfo.class);
                    if (policyInfo != null && policyInfo.enable) {
                        policyInfo.compile(); // Pre-compile the actions
                        PolicyBase policy = createPolicyInstance(context, policyInfo);
                        if (policy != null) {
                            policies.add(policy);
                            Slog.i(TAG, "Loaded policy: " + policyInfo.name);
                        }
                    }
                } catch (Exception e) {
                    Slog.e(TAG, "Error parsing policy file: " + policyFile.getName(), e);
                }
            }
        }
        return policies;
    }

    private static PolicyBase createPolicyInstance(Context context, PolicyInfo policyInfo) {
        try {
            Class<?> clazz = Class.forName(policyInfo.classname);
            if (!PolicyBase.class.isAssignableFrom(clazz)) {
                 Slog.e(TAG, "Class " + policyInfo.classname + " is not a subclass of PolicyBase");
                 return null;
            }
            Class<? extends PolicyBase> policyClass = clazz.asSubclass(PolicyBase.class);
            Constructor<? extends PolicyBase> constructor = policyClass.getConstructor(Context.class, PolicyInfo.class);
            return constructor.newInstance(context, policyInfo);
        } catch (ClassNotFoundException e) {
            Slog.e(TAG, "Policy class not found: " + policyInfo.classname, e);
            return null;
        } catch (Exception e) { // Catches NoSuchMethodException, InstantiationException, etc.
            Slog.e(TAG, "Error creating policy instance for " + policyInfo.name, e);
            return null;
        }
    }
}
