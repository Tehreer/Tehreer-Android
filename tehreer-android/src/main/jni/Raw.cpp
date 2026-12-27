/*
 * Copyright (C) 2017-2026 Muhammad Tayyab Akram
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

#include <cstddef>
#include <cstdint>
#include <cstdlib>
#include <jni.h>

#include "JavaBridge.h"
#include "Raw.h"

using namespace Tehreer;

static jint sizeOfIntPtr(JNIEnv *env, jclass clazz)
{
    return sizeof(uintptr_t);
}

static jlong allocateMemory(JNIEnv *env, jclass clazz, jlong size)
{
    return reinterpret_cast<jlong>(malloc(static_cast<size_t>(size)));
}

static void freeMemory(JNIEnv *env, jclass clazz, jlong pointer)
{
    free(reinterpret_cast<void *>(pointer));
}

static jobject createByteBuffer(JNIEnv *env, jclass clazz, jlong pointer, jlong size)
{
    return env->NewDirectByteBuffer(reinterpret_cast<void *>(pointer), size);
}

static jbyte getInt8Value(JNIEnv *env, jobject obj, jobject owner, jlong pointer)
{
    int8_t *buffer = reinterpret_cast<int8_t *>(pointer);
    jbyte value = static_cast<jbyte>(*buffer);

    return value;
}

static jshort getInt16Value(JNIEnv *env, jclass clazz, jobject owner, jlong pointer)
{
    return static_cast<jshort>(*reinterpret_cast<int16_t *>(pointer));
}

static jint getInt32Value(JNIEnv *env, jobject obj, jobject owner, jlong pointer)
{
    int32_t *buffer = reinterpret_cast<int32_t *>(pointer);
    jint value = static_cast<jint>(*buffer);

    return value;
}

static jlong getIntPtrValue(JNIEnv *env, jclass clazz, jobject owner, jlong pointer)
{
    return static_cast<jlong>(*reinterpret_cast<uintptr_t *>(pointer));
}

static jfloat getFloatValue(JNIEnv *env, jclass clazz, jobject owner, jlong pointer)
{
    return static_cast<jfloat>(*reinterpret_cast<float *>(pointer));
}

static void copyInt8Buffer(JNIEnv *env, jobject obj, jobject owner, jlong pointer, jbyteArray destination, jint start, jint length)
{
    int8_t *buffer = reinterpret_cast<int8_t *>(pointer);
    env->SetByteArrayRegion(destination, start, length, buffer);
}

static void copyUInt8Buffer(JNIEnv *env, jobject obj, jobject owner, jlong pointer, jintArray destination, jint start, jint length)
{
    uint8_t *buffer = reinterpret_cast<uint8_t *>(pointer);
    void *raw = env->GetPrimitiveArrayCritical(destination, nullptr);
    jint *values = static_cast<jint *>(raw) + start;

    for (jint i = 0; i < length; i++) {
        values[i] = static_cast<jint>(buffer[i]);
    }

    env->ReleasePrimitiveArrayCritical(destination, raw, 0);
}

template <typename T>
static void copyToInts(JNIEnv *env, jlong pointer, jintArray destination, jint start, jint length)
{
    auto buffer = reinterpret_cast<const T *>(pointer);
    void *raw = env->GetPrimitiveArrayCritical(destination, nullptr);
    jint *values = static_cast<jint *>(raw) + start;

    for (jint i = 0; i < length; i++) {
        values[i] = static_cast<jint>(buffer[i]);
    }

    env->ReleasePrimitiveArrayCritical(destination, raw, 0);
}

static void copyUInt16Buffer(JNIEnv *env, jclass clazz, jobject owner, jlong pointer, jintArray destination, jint start, jint length)
{
    copyToInts<uint16_t>(env, pointer, destination, start, length);
}

static void copyInt32Buffer(JNIEnv *env, jclass clazz, jobject owner, jlong pointer, jintArray destination, jint start, jint length)
{
    copyToInts<int32_t>(env, pointer, destination, start, length);
}

static void copyUIntPtrBuffer(JNIEnv *env, jclass clazz, jobject owner, jlong pointer, jintArray destination, jint start, jint length)
{
    copyToInts<uintptr_t>(env, pointer, destination, start, length);
}

static void copyFloatBuffer(JNIEnv *env, jclass clazz, jobject owner, jlong pointer, jfloatArray destination, jint start, jint length)
{
    env->SetFloatArrayRegion(destination, start, length, reinterpret_cast<const jfloat *>(pointer));
}

static JNINativeMethod JNI_METHODS[] = {
    { "sizeOfIntPtr", "()I", (void *)sizeOfIntPtr },
    { "allocateMemory", "(J)J", (void *)allocateMemory },
    { "freeMemory", "(J)V", (void *)freeMemory },
    { "createByteBuffer", "(JJ)Ljava/nio/ByteBuffer;", (void *)createByteBuffer },
    { "getInt16Value", "(Ljava/lang/Object;J)S", (void *)getInt16Value },
    { "getIntPtrValue", "(Ljava/lang/Object;J)J", (void *)getIntPtrValue },
    { "getFloatValue", "(Ljava/lang/Object;J)F", (void *)getFloatValue },
    { "copyUInt16Buffer", "(Ljava/lang/Object;J[III)V", (void *)copyUInt16Buffer },
    { "copyInt32Buffer", "(Ljava/lang/Object;J[III)V", (void *)copyInt32Buffer },
    { "copyUIntPtrBuffer", "(Ljava/lang/Object;J[III)V", (void *)copyUIntPtrBuffer },
    { "copyFloatBuffer", "(Ljava/lang/Object;J[FII)V", (void *)copyFloatBuffer },
    { "getInt8Value", "(Ljava/lang/Object;J)B", (void *)getInt8Value },
    { "getInt32Value", "(Ljava/lang/Object;J)I", (void *)getInt32Value },
    { "copyInt8Buffer", "(Ljava/lang/Object;J[BII)V", (void *)copyInt8Buffer },
    { "copyUInt8Buffer", "(Ljava/lang/Object;J[III)V", (void *)copyUInt8Buffer },
};

jint register_com_mta_tehreer_collections_Raw(JNIEnv *env)
{
    return JavaBridge::registerClass(env, "com/mta/tehreer/collections/Raw", JNI_METHODS, sizeof(JNI_METHODS) / sizeof(JNI_METHODS[0]));
}
