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

#include <Tehreer/TRReplacement.h>

#include "JavaBridge.h"
#include "ReplacementHolder.h"
#include "ScopedEnv.h"

using namespace Tehreer;

static jmethodID holderComputeRoom = nullptr;

/*
 * The replacement of Core asks its holder for the room when it is needed. The holder owns the
 * replacement and the replacement only refers to it weakly, so that neither keeps the other.
 */
static void computeRoom(void *userData, TRFloat layoutWidth, TRReplacementRoom *room)
{
    ScopedEnv scoped;
    JNIEnv *env = scoped.env();

    room->ascent = 0.0f;
    room->descent = 0.0f;
    room->extent = 0.0f;

    if (!env) {
        return;
    }

    jobject holder = env->NewLocalRef(static_cast<jweak>(userData));
    if (!holder) {
        return;
    }

    jfloatArray result = env->NewFloatArray(3);
    env->CallVoidMethod(holder, holderComputeRoom, layoutWidth, result);

    if (env->ExceptionCheck()) {
        env->ExceptionClear();
    } else {
        jfloat values[3];
        env->GetFloatArrayRegion(result, 0, 3, values);

        room->ascent = values[0];
        room->descent = values[1];
        room->extent = values[2];
    }

    env->DeleteLocalRef(result);
    env->DeleteLocalRef(holder);
}

static void finalizeReplacement(void *userData)
{
    ScopedEnv scoped;

    if (scoped.env()) {
        scoped.env()->DeleteWeakGlobalRef(static_cast<jweak>(userData));
    }
}

/* Makes a replacement, with a reference that the holder releases. */
static jlong create(JNIEnv *env, jclass clazz, jobject holder, jboolean isBlock)
{
    TRReplacementCallbacks callbacks = {};
    callbacks.computeRoom = computeRoom;
    callbacks.finalize = finalizeReplacement;

    jweak weak = env->NewWeakGlobalRef(holder);
    TRReplacementRef replacement = TRReplacementCreate(&callbacks, weak,
        isBlock ? TRReplacementKindBlock : TRReplacementKindInline);

    if (!replacement) {
        env->DeleteWeakGlobalRef(weak);
    }

    return reinterpret_cast<jlong>(replacement);
}

static void release(JNIEnv *env, jclass clazz, jlong handle)
{
    TRReplacementRelease(reinterpret_cast<TRReplacementRef>(handle));
}

static JNINativeMethod REPLACEMENT_HOLDER_METHODS[] = {
    { "nCreate", "(Ljava/lang/Object;Z)J", (void *)create },
    { "nRelease", "(J)V", (void *)release },
};

jint register_com_mta_tehreer_layout_ReplacementHolder(JNIEnv *env)
{
    ScopedEnv::prepare(env);

    jclass holder = env->FindClass("com/mta/tehreer/layout/ReplacementHolder");
    if (!holder) {
        return JNI_ERR;
    }
    holderComputeRoom = env->GetMethodID(holder, "computeRoom", "(F[F)V");
    if (!holderComputeRoom) {
        return JNI_ERR;
    }

    return JavaBridge::registerClass(env, "com/mta/tehreer/layout/ReplacementHolder", REPLACEMENT_HOLDER_METHODS,
                                     sizeof(REPLACEMENT_HOLDER_METHODS) / sizeof(REPLACEMENT_HOLDER_METHODS[0]));
}
