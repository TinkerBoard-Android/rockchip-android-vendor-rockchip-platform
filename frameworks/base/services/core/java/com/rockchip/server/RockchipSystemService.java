/*
 * Copyright (C) 2024 Rockchip Limited
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.rockchip.server;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.ServiceManager;
import android.util.Log;
import android.util.Slog;
import android.app.ActivityThread;

import androidx.annotation.NonNull;

import static android.content.RKFeatureManager.FEATURE_ROCKCHIP_AI;
import static android.content.RKFeatureManager.FEATURE_ROCKCHIP_DISPLAY;
import static android.content.RKFeatureManager.FEATURE_ROCKCHIP_RKHANDWRITE;
import static android.content.RKContext.PLATFORM_AI_MANAGEMENT;
import static android.content.RKContext.PLATFORM_DISPLAY_MANAGEMENT;
import static android.content.RKContext.PLATFORM_HANDWRITE_MANAGEMENT;

import com.android.server.SystemService;
import com.android.server.RkDisplayDeviceManagementService;
import com.android.server.RkAiManagerService;
import com.android.server.RkHandWriteManagementService;

public class RockchipSystemService extends SystemService {

    private static final String TAG = "RockchipSystemService";
    private PackageManager mPackageManager;
    private Context mSystemContext;

    public RockchipSystemService(@NonNull Context context) {
        super(context);
        mSystemContext = context;
        mPackageManager = context.getPackageManager();
    }

    @Override
    public void onStart() {
        // Initialize native services.
        System.loadLibrary("rockchip_servers");
        Log.d(TAG, "Apex service onStart");
    }

    @Override
    public void onBootPhase(int phase) {
        Slog.d(TAG, "onBootPhase: " + phase);
        final Context context = mSystemContext;
        if (mPackageManager.hasSystemFeature(FEATURE_ROCKCHIP_DISPLAY)) {
            try {
                ServiceManager.addService(PLATFORM_DISPLAY_MANAGEMENT, 
                    new RkDisplayDeviceManagementService(context));
            } catch (Throwable e) {
                Slog.e(TAG, "Failed to start " + PLATFORM_DISPLAY_MANAGEMENT);
            }
        }

        if (mPackageManager.hasSystemFeature(FEATURE_ROCKCHIP_AI)) {
            try {
                Slog.i(TAG, "add service: " + PLATFORM_AI_MANAGEMENT);
                ServiceManager.addService(PLATFORM_AI_MANAGEMENT,
                    new RkAiManagerService(context));
            } catch (Exception e) {
                Slog.e(TAG, "Failed to start " + PLATFORM_AI_MANAGEMENT);
                e.printStackTrace();
            }
        }

        if (mPackageManager.hasSystemFeature(FEATURE_ROCKCHIP_RKHANDWRITE)) {
            try {
                Slog.i(TAG, "add service: " + PLATFORM_HANDWRITE_MANAGEMENT);
                ServiceManager.addService(PLATFORM_HANDWRITE_MANAGEMENT,
                    new RkHandWriteManagementService(context));
            } catch (Exception e) {
                Slog.e(TAG, "Failed to start " + PLATFORM_HANDWRITE_MANAGEMENT);
                e.printStackTrace();
            }
        }
    }

    @Override
    public void onUserUnlocking(@NonNull TargetUser user) {
        Slog.d(TAG, "onUserUnlocking: " + user);
    }

    @Override
    public void onUserUnlocked(@NonNull TargetUser user) {
        Log.d(TAG, "Apex onUserUnlocked " + user);
    }
}
