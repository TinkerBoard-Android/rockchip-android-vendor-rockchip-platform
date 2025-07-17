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

#include <nativehelper/JNIHelp.h>
#include <jni.h>
#include <stdio.h>
#include <log/log.h>

namespace android {
int register_com_android_server_rkdisplay_RkDisplayModes(JNIEnv*);
int register_com_android_server_RkAiManagerService(JNIEnv*);
int register_com_android_server_RkHandWriteManagementService(JNIEnv* env);
};

using namespace android;

extern "C" jint JNI_OnLoad(JavaVM* vm, void* /* reserved */)
{
    JNIEnv* env = NULL;
    jint result = -1;

    if (vm->GetEnv((void**) &env, JNI_VERSION_1_4) != JNI_OK) {
        ALOGE("GetEnv failed!");
        return result;
    }
    ALOG_ASSERT(env, "Could not retrieve the env!");
    register_com_android_server_rkdisplay_RkDisplayModes(env);
    register_com_android_server_RkAiManagerService(env);
    register_com_android_server_RkHandWriteManagementService(env);
    return JNI_VERSION_1_4;
}
