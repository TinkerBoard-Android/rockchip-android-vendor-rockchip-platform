package com.rockchip.server;

import com.rockchip.policy.PolicyBase;
import com.rockchip.policy.PolicyInfo;
import android.content.Context;
import com.rockchip.policy.AppPolicy;
import com.rockchip.policy.TouchPolicy;
import android.util.Slog;
import com.rockchip.policy.ScrollableViewPolicy;
import com.rockchip.policy.RotatePolicy;
import com.rockchip.policy.TestPolicy;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class PolicyLoader {
    private static final String TAG = PolicyLoader.class.getSimpleName();
    
    // Map of policy class names to their actual classes
    private static final Map<String, Class<? extends PolicyBase>> POLICY_CLASSES = new HashMap<>();
    
    static {
        POLICY_CLASSES.put("com.rockchip.policy.AppPolicy", AppPolicy.class);
        POLICY_CLASSES.put("com.rockchip.policy.TouchPolicy", TouchPolicy.class);
        POLICY_CLASSES.put("com.rockchip.policy.ScrollableViewPolicy", ScrollableViewPolicy.class);
        POLICY_CLASSES.put("com.rockchip.policy.RotatePolicy", RotatePolicy.class);
        POLICY_CLASSES.put("com.rockchip.policy.TestPolicy", TestPolicy.class);
    }

    public static List<PolicyBase> loadPolicies(Context context, String json) {
        List<PolicyBase> policies = new ArrayList<>();
        try {
            JSONObject jsonObject = new JSONObject(json);
            JSONArray policyArray = jsonObject.getJSONArray("policies");
            for (int i = 0; i < policyArray.length(); i++) {
                JSONObject policyJson = policyArray.getJSONObject(i);
                String name = policyJson.getString("name");
                String className = policyJson.getString("classname");
                boolean enable = policyJson.getBoolean("enable");

                if (enable) {
                    PolicyInfo policyInfo = new PolicyInfo(name, policyJson);
                    PolicyBase policy = createPolicyInstance(context, policyInfo);
                    if (policy != null) {
                        policies.add(policy);
                    }
                }
            }
        } catch (JSONException e) {
            Slog.e(TAG, "Error parsing policy JSON", e);
        }
        return policies;
    }

    private static PolicyBase createPolicyInstance(Context context, PolicyInfo policyInfo) {
        try {
            Class<? extends PolicyBase> clazz = POLICY_CLASSES.get(policyInfo.classname);
            if (clazz == null) {
                Slog.e(TAG, "Policy class not found: " + policyInfo.classname);
                return null;
            }
            
            Constructor<? extends PolicyBase> constructor = clazz.getConstructor(Context.class, PolicyInfo.class);
            return constructor.newInstance(context, policyInfo);
        } catch (Exception e) {
            Slog.e(TAG, "Error creating policy instance for " + policyInfo.name, e);
            return null;
        }
    }
}