/*
 * Copyright (C) 2026 Muhammad Tayyab Akram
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

#include <jni.h>

#include "ScopedEnv.h"

static JavaVM *javaVM = nullptr;

void ScopedEnv::prepare(JNIEnv *env)
{
    env->GetJavaVM(&javaVM);
}

ScopedEnv::ScopedEnv() : m_env(nullptr), m_isAttached(false)
{
    if (javaVM->GetEnv(reinterpret_cast<void **>(&m_env), JNI_VERSION_1_6) == JNI_EDETACHED) {
        if (javaVM->AttachCurrentThread(&m_env, nullptr) == JNI_OK) {
            m_isAttached = true;
        }
    }
}

ScopedEnv::~ScopedEnv()
{
    if (m_isAttached) {
        javaVM->DetachCurrentThread();
    }
}
