package com.rockchip.server;

import com.google.gson.Gson;
import com.rockchip.policy.PolicyBase;
import com.rockchip.policy.PolicyInfo;
import android.content.Context;
import android.util.Slog;
import android.os.SystemProperties;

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
                Slog.i(TAG, "Loading policy: " + policyFile.getName());
                try (FileReader reader = new FileReader(policyFile)) {
                    PolicyInfo policyInfo = gson.fromJson(reader, PolicyInfo.class);
                    Slog.i(TAG, "Readed policy: " + policyInfo.name + " " + policyInfo.platform + " " + policyInfo.model);
                    // 检查策略信息是否有效且已启用
                    if (policyInfo == null || !policyInfo.enable) {
                        continue;
                    }

                    // 获取系统平台和ODM信息
                    String currentPlatform = SystemProperties.get("ro.board.platform", "");
                    String currentOdmModel = SystemProperties.get("ro.product.odm.model", "");

                    // 检查平台兼容性
                    boolean platformMatch = "generic".equals(policyInfo.platform)
                                         || policyInfo.platform.equals(currentPlatform);

                    // 检查ODM兼容性
                    boolean odmMatch = "generic".equals(policyInfo.model)
                                    || policyInfo.model.equals(currentOdmModel);

                    if (platformMatch && odmMatch) {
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
