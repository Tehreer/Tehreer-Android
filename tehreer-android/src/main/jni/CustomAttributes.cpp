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

#include <atomic>
#include <jni.h>
#include <string>

#include <Tehreer/TRAttribute.h>

#include "CustomAttributes.h"
#include "JavaBridge.h"
#include "ScopedEnv.h"

using namespace Tehreer;

/*
 * A value of an attribute of the wrapper, which Core and Kotlin hold references to. The object of
 * a link is its string, which is kept here as well, so that links can be compared without Java.
 */
struct CustomValue {
    std::atomic<int> retainCount;
    jobject object;
    std::u16string text;
};

static const CustomValue *toValue(const void *value)
{
    return static_cast<const CustomValue *>(value);
}

static void retainValue(const void *value)
{
    const_cast<CustomValue *>(toValue(value))->retainCount.fetch_add(1);
}

static void releaseValue(const void *value)
{
    auto custom = const_cast<CustomValue *>(toValue(value));

    if (custom->retainCount.fetch_sub(1) == 1) {
        ScopedEnv scoped;
        if (scoped.env()) {
            scoped.env()->DeleteGlobalRef(custom->object);
        }

        delete custom;
    }
}

static TRBoolean equalLinks(const void *first, const void *second)
{
    return toValue(first)->text == toValue(second)->text ? TRTrue : TRFalse;
}

/* A span is equal only to itself. */
static TRBoolean equalSpans(const void *first, const void *second)
{
    ScopedEnv scoped;
    JNIEnv *env = scoped.env();

    return env && env->IsSameObject(toValue(first)->object, toValue(second)->object) ? TRTrue : TRFalse;
}

/* Makes a value for an object, with a reference that the caller releases. */
static jlong createValue(JNIEnv *env, jclass clazz, jobject object)
{
    auto custom = new CustomValue();
    custom->retainCount = 1;
    custom->object = env->NewGlobalRef(object);

    jclass stringClass = env->FindClass("java/lang/String");
    if (env->IsInstanceOf(object, stringClass)) {
        auto string = static_cast<jstring>(object);
        jsize length = env->GetStringLength(string);
        custom->text.resize(static_cast<size_t>(length));
        env->GetStringRegion(string, 0, length, reinterpret_cast<jchar *>(&custom->text[0]));
    }
    env->DeleteLocalRef(stringClass);

    return reinterpret_cast<jlong>(custom);
}

static void releaseCreatedValue(JNIEnv *env, jclass clazz, jlong handle)
{
    releaseValue(reinterpret_cast<const void *>(handle));
}

jobject newCustomObject(JNIEnv *env, const void *value)
{
    return env->NewLocalRef(toValue(value)->object);
}

static jobject getObject(JNIEnv *env, jclass clazz, jlong handle)
{
    return newCustomObject(env, reinterpret_cast<const void *>(handle));
}

static TRCustomAttributeInfo makeInfo(TRAttributeScope scope, TRAttributeGroup group,
    TRBoolean (*equal)(const void *, const void *))
{
    TRCustomAttributeInfo info = TRCustomAttributeInfo();
    info.scope = scope;
    info.group = group;
    info.equal = equal;
    info.retain = retainValue;
    info.release = releaseValue;

    return info;
}

/* Core takes these only once, and only before the first typesetter is created. */
static bool registerAttributes()
{
    const TRCustomAttributeInfo attributes[] = {
        // The glyph runs give the link, so they are split where it changes.
        makeInfo(TRAttributeScopeCharacter, TRAttributeGroupPaint, equalLinks),
        makeInfo(TRAttributeScopeCharacter, TRAttributeGroupNone, equalSpans),
        makeInfo(TRAttributeScopeParagraph, TRAttributeGroupNone, equalSpans),
        makeInfo(TRAttributeScopeCharacter, TRAttributeGroupNone, equalSpans),
    };

    return TRAttributeRegisterCustom(attributes, sizeof(attributes) / sizeof(attributes[0]));
}

static JNINativeMethod CUSTOM_ATTRIBUTES_METHODS[] = {
    { "nCreateValue", "(Ljava/lang/Object;)J", (void *)createValue },
    { "nReleaseValue", "(J)V", (void *)releaseCreatedValue },
    { "nGetObject", "(J)Ljava/lang/Object;", (void *)getObject },
};

jint register_com_mta_tehreer_layout_CustomAttributes(JNIEnv *env)
{
    ScopedEnv::prepare(env);

    if (!registerAttributes()) {
        return JNI_ERR;
    }

    return JavaBridge::registerClass(env, "com/mta/tehreer/layout/CustomAttributes", CUSTOM_ATTRIBUTES_METHODS,
                                     sizeof(CUSTOM_ATTRIBUTES_METHODS) / sizeof(CUSTOM_ATTRIBUTES_METHODS[0]));
}
