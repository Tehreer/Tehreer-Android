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
#include <vector>

#include <Tehreer/TRAttribute.h>
#include <Tehreer/TRFontFeatures.h>
#include <Tehreer/TRReplacement.h>
#include <Tehreer/TRTypesetter.h>

#include "JavaBridge.h"
#include "LayoutHandles.h"
#include "MutableTypesetter.h"
#include "Typesetter.h"

using namespace Tehreer;

static JavaVM *javaVM = nullptr;
static jmethodID holderComputeRoom = nullptr;

/* Gets the environment of the current thread, attaching the thread if it is not known yet. */
class ScopedEnv {
public:
    ScopedEnv() : m_env(nullptr), m_isAttached(false) {
        if (javaVM->GetEnv(reinterpret_cast<void **>(&m_env), JNI_VERSION_1_6) == JNI_EDETACHED) {
            if (javaVM->AttachCurrentThread(&m_env, nullptr) == JNI_OK) {
                m_isAttached = true;
            }
        }
    }

    ~ScopedEnv() {
        if (m_isAttached) {
            javaVM->DetachCurrentThread();
        }
    }

    JNIEnv *env() const { return m_env; }

private:
    JNIEnv *m_env;
    bool m_isAttached;
};

/* The replacement of Core asks the holder of its span for the room when it is needed. */
static void computeRoom(void *userData, TRFloat layoutWidth, TRReplacementRoom *room)
{
    ScopedEnv scoped;
    JNIEnv *env = scoped.env();
    auto holder = static_cast<jobject>(userData);

    room->ascent = 0.0f;
    room->descent = 0.0f;
    room->extent = 0.0f;

    if (!env) {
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
}

static void finalizeReplacement(void *userData)
{
    ScopedEnv scoped;

    if (scoped.env()) {
        scoped.env()->DeleteGlobalRef(static_cast<jobject>(userData));
    }
}

static jlong createMutable(JNIEnv *env, jclass clazz, jintArray types, jlongArray values)
{
    std::vector<TRAttribute> defaults = readAttributes(env, types, values);

    return reinterpret_cast<jlong>(
        TRTypesetterCreateMutable(TRStringEncodingUTF16, defaults.data(), defaults.size()));
}

static void beginEditing(JNIEnv *env, jclass clazz, jlong handle)
{
    TRTypesetterBeginEditing(toMutableTypesetter(handle));
}

static void endEditing(JNIEnv *env, jclass clazz, jlong handle)
{
    TRTypesetterEndEditing(toMutableTypesetter(handle));
}

/* Gives the code units of a string to one of the editing functions of Core. */
template <typename Edit>
static jboolean withString(JNIEnv *env, jstring string, Edit edit)
{
    jsize length = env->GetStringLength(string);
    const jchar *chars = env->GetStringChars(string, nullptr);
    jboolean isDone = edit(chars, static_cast<TRUInteger>(length)) ? JNI_TRUE : JNI_FALSE;

    env->ReleaseStringChars(string, chars);

    return isDone;
}

static jboolean append(JNIEnv *env, jclass clazz, jlong handle, jstring string)
{
    return withString(env, string, [=](const jchar *chars, TRUInteger length) {
        return TRTypesetterAppendCodeUnits(toMutableTypesetter(handle), chars, length);
    });
}

static jboolean insert(JNIEnv *env, jclass clazz, jlong handle, jint index, jstring string)
{
    return withString(env, string, [=](const jchar *chars, TRUInteger length) {
        return TRTypesetterInsertCodeUnits(toMutableTypesetter(handle), static_cast<TRUInteger>(index), chars,
                                     length);
    });
}

static jboolean deleteRange(JNIEnv *env, jclass clazz, jlong handle, jint start, jint end)
{
    return TRTypesetterDeleteCodeUnits(toMutableTypesetter(handle), static_cast<TRUInteger>(start),
                                 static_cast<TRUInteger>(end - start)) ? JNI_TRUE : JNI_FALSE;
}

static jboolean replace(JNIEnv *env, jclass clazz, jlong handle, jint start, jint end,
    jstring string)
{
    return withString(env, string, [=](const jchar *chars, TRUInteger length) {
        return TRTypesetterReplaceCodeUnits(toMutableTypesetter(handle), static_cast<TRUInteger>(start),
                                      static_cast<TRUInteger>(end - start), chars, length);
    });
}

static jboolean setString(JNIEnv *env, jclass clazz, jlong handle, jstring string)
{
    return withString(env, string, [=](const jchar *chars, TRUInteger length) {
        return TRTypesetterSetCodeUnits(toMutableTypesetter(handle), chars, length);
    });
}

static jboolean removeAttribute(JNIEnv *env, jclass clazz, jlong handle, jint start, jint end,
    jint type)
{
    return TRTypesetterRemoveAttribute(toMutableTypesetter(handle), static_cast<TRUInteger>(start),
                                 static_cast<TRUInteger>(end - start),
                                 static_cast<TRAttributeType>(type)) ? JNI_TRUE : JNI_FALSE;
}

static void setTypedAttribute(JNIEnv *env, jclass clazz, jlong handle, jint start, jint end,
    jint type, jlong value)
{
    TRAttribute attribute = makeAttribute(static_cast<TRAttributeType>(type), value);
    TRTypesetterSetAttribute(toMutableTypesetter(handle), static_cast<TRUInteger>(start),
                             static_cast<TRUInteger>(end - start), &attribute);
}

/* The holder decides the room of the replacement, and has to stay alive as long as the typesetter. */
static jlong createReplacement(JNIEnv *env, jclass clazz, jobject holder, jboolean isBlock)
{
    TRReplacementCallbacks callbacks = {};
    callbacks.computeRoom = computeRoom;
    callbacks.finalize = finalizeReplacement;

    jobject global = env->NewGlobalRef(holder);
    TRReplacementRef replacement = TRReplacementCreate(&callbacks, global,
        isBlock ? TRReplacementKindBlock : TRReplacementKindInline);

    if (!replacement) {
        env->DeleteGlobalRef(global);
    }

    return reinterpret_cast<jlong>(replacement);
}

static void releaseReplacement(JNIEnv *env, jclass clazz, jlong replacementHandle)
{
    TRReplacementRelease(reinterpret_cast<TRReplacementRef>(replacementHandle));
}

static JNINativeMethod MUTABLE_TYPESETTER_METHODS[] = {
    { "nCreateMutable", "([I[J)J", (void *)createMutable },
    { "nBeginEditing", "(J)V", (void *)beginEditing },
    { "nEndEditing", "(J)V", (void *)endEditing },
    { "nAppend", "(JLjava/lang/String;)Z", (void *)append },
    { "nInsert", "(JILjava/lang/String;)Z", (void *)insert },
    { "nDelete", "(JII)Z", (void *)deleteRange },
    { "nReplace", "(JIILjava/lang/String;)Z", (void *)replace },
    { "nSetString", "(JLjava/lang/String;)Z", (void *)setString },
    { "nSetAttribute", "(JIIIJ)V", (void *)setTypedAttribute },
    { "nRemoveAttribute", "(JIII)Z", (void *)removeAttribute },
    { "nCreateReplacement", "(Ljava/lang/Object;Z)J", (void *)createReplacement },
    { "nReleaseReplacement", "(J)V", (void *)releaseReplacement },
};

jint register_com_mta_tehreer_layout_MutableTypesetter(JNIEnv *env)
{
    env->GetJavaVM(&javaVM);

    jclass holder = env->FindClass("com/mta/tehreer/layout/ReplacementHolder");
    if (!holder) {
        return JNI_ERR;
    }
    holderComputeRoom = env->GetMethodID(holder, "computeRoom", "(F[F)V");
    if (!holderComputeRoom) {
        return JNI_ERR;
    }

    return JavaBridge::registerClass(env, "com/mta/tehreer/layout/MutableTypesetter", MUTABLE_TYPESETTER_METHODS,
                                     sizeof(MUTABLE_TYPESETTER_METHODS) / sizeof(MUTABLE_TYPESETTER_METHODS[0]));
}
