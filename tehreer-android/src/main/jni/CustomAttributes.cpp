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
#include <vector>

#include <Tehreer/TRAttribute.h>

#include "CustomAttributes.h"
#include "JavaBridge.h"
#include "ScopedEnv.h"

using namespace Tehreer;

/*
 * A value of an attribute of the wrapper, which Core and Kotlin hold references to. It has either the
 * address of a link or spans. The spans are only referred to weakly, so that a span which refers back
 * to its typesetter does not keep it alive; the typesetter of Kotlin keeps them.
 */
struct CustomValue {
    std::atomic<int> retainCount;
    std::u16string link;
    std::vector<jweak> spans;
};

static const CustomValue *toValue(const void *value)
{
    return static_cast<const CustomValue *>(value);
}

static CustomValue *newValue()
{
    auto custom = new CustomValue();
    custom->retainCount = 1;

    return custom;
}

static void retainValue(const void *value)
{
    const_cast<CustomValue *>(toValue(value))->retainCount.fetch_add(1);
}

static void releaseValue(const void *value)
{
    auto custom = const_cast<CustomValue *>(toValue(value));

    if (custom->retainCount.fetch_sub(1) == 1) {
        if (!custom->spans.empty()) {
            ScopedEnv scoped;
            if (scoped.env()) {
                for (jweak span : custom->spans) {
                    scoped.env()->DeleteWeakGlobalRef(span);
                }
            }
        }

        delete custom;
    }
}

static TRBoolean equalLinks(const void *first, const void *second)
{
    return toValue(first)->link == toValue(second)->link ? TRTrue : TRFalse;
}

/* A span is equal only to itself. */
static TRBoolean equalSpans(const void *first, const void *second)
{
    const std::vector<jweak> &spans = toValue(first)->spans;
    const std::vector<jweak> &others = toValue(second)->spans;

    if (first == second) {
        return TRTrue;
    }
    if (spans.size() != others.size()) {
        return TRFalse;
    }

    ScopedEnv scoped;
    JNIEnv *env = scoped.env();
    if (!env) {
        return TRFalse;
    }

    for (size_t i = 0; i < spans.size(); i++) {
        if (!env->IsSameObject(spans[i], others[i])) {
            return TRFalse;
        }
    }

    return TRTrue;
}

/* These make a value with a reference that the caller releases. */
static jlong createLink(JNIEnv *env, jclass clazz, jstring url)
{
    auto custom = newValue();
    jsize length = env->GetStringLength(url);
    custom->link.resize(static_cast<size_t>(length));
    env->GetStringRegion(url, 0, length, reinterpret_cast<jchar *>(&custom->link[0]));

    return reinterpret_cast<jlong>(custom);
}

static jlong createSpans(JNIEnv *env, jclass clazz, jobjectArray spans)
{
    auto custom = newValue();
    jsize count = env->GetArrayLength(spans);
    custom->spans.reserve(static_cast<size_t>(count));

    for (jsize i = 0; i < count; i++) {
        jobject span = env->GetObjectArrayElement(spans, i);
        custom->spans.push_back(env->NewWeakGlobalRef(span));
        env->DeleteLocalRef(span);
    }

    return reinterpret_cast<jlong>(custom);
}

static void releaseCreatedValue(JNIEnv *env, jclass clazz, jlong handle)
{
    releaseValue(reinterpret_cast<const void *>(handle));
}

jstring newLinkString(JNIEnv *env, const void *value)
{
    const std::u16string &link = toValue(value)->link;

    return env->NewString(reinterpret_cast<const jchar *>(link.data()), static_cast<jsize>(link.size()));
}

static jstring getLink(JNIEnv *env, jclass clazz, jlong handle)
{
    return newLinkString(env, reinterpret_cast<const void *>(handle));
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
    { "nCreateLink", "(Ljava/lang/String;)J", (void *)createLink },
    { "nCreateSpans", "([Ljava/lang/Object;)J", (void *)createSpans },
    { "nReleaseValue", "(J)V", (void *)releaseCreatedValue },
    { "nGetLink", "(J)Ljava/lang/String;", (void *)getLink },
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
