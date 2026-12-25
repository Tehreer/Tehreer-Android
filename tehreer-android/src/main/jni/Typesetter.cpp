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

#include <cstdint>
#include <cstring>
#include <jni.h>
#include <vector>

#include <Tehreer/TRAttribute.h>
#include <Tehreer/TRAttributeList.h>
#include <Tehreer/TRFontFeatures.h>
#include <Tehreer/TRTypesetter.h>

#include "JavaBridge.h"
#include "LayoutHandles.h"
#include "ShapingEngine.h"
#include "Typesetter.h"

using namespace std;
using namespace Tehreer;

/* Every typesetter of the wrapper has UTF-16 code units, which is the encoding of Java strings. */

TRAttribute makeAttribute(TRAttributeType type, jlong bits)
{
    TRAttribute attribute = TRAttribute();
    attribute.type = type;

    TRAttributeValue &value = attribute.value;
    auto low = static_cast<uint32_t>(bits);
    TRFloat number = 0.0f;
    memcpy(&number, &low, sizeof(number));

    switch (type) {
    case TRAttributeTypeface:
        value.typeface = reinterpret_cast<TRTypefaceRef>(bits);
        break;
    case TRAttributeTypeSize:
        value.typeSize = number;
        break;
    case TRAttributeScaleX:
        value.scaleX = number;
        break;
    case TRAttributeScaleY:
        value.scaleY = number;
        break;
    case TRAttributeBaselineOffset:
        value.baselineOffset = number;
        break;
    case TRAttributeObliqueness:
        value.obliqueness = number;
        break;
    case TRAttributeReplacement:
        value.replacement = reinterpret_cast<TRReplacementRef>(bits);
        break;
    case TRAttributeLanguage:
        value.language = static_cast<TRTag>(bits);
        break;
    case TRAttributeFontFeatures:
        value.fontFeatures = reinterpret_cast<TRFontFeaturesRef>(bits);
        break;
    case TRAttributeForegroundColor:
        value.foregroundColor = static_cast<TRColor>(bits);
        break;
    case TRAttributeBackgroundColor:
        value.backgroundColor = static_cast<TRColor>(bits);
        break;
    case TRAttributeUnderline:
        value.underline = bits ? TRTrue : TRFalse;
        break;
    case TRAttributeStrikethrough:
        value.strikethrough = bits ? TRTrue : TRFalse;
        break;
    case TRAttributeDecorationColor:
        value.decorationColor = static_cast<TRColor>(bits);
        break;
    case TRAttributeTextAlignment:
        value.textAlignment = static_cast<TRTextAlignment>(bits);
        break;
    case TRAttributeFirstLineHeadIndent:
        value.firstLineHeadIndent = number;
        break;
    case TRAttributeHeadIndent:
        value.headIndent = number;
        break;
    case TRAttributeTailIndent:
        value.tailIndent = number;
        break;
    case TRAttributeFirstIndentLineCount:
        value.firstIndentLineCount = static_cast<TRUInteger>(bits);
        break;
    case TRAttributeParagraphSpacingBefore:
        value.paragraphSpacingBefore = number;
        break;
    case TRAttributeParagraphSpacing:
        value.paragraphSpacing = number;
        break;
    case TRAttributeLineHeightMultiple:
        value.lineHeightMultiple = number;
        break;
    case TRAttributeMinimumLineHeight:
        value.minimumLineHeight = number;
        break;
    case TRAttributeMaximumLineHeight:
        value.maximumLineHeight = number;
        break;
    case TRAttributeLineSpacing:
        value.lineSpacing = number;
        break;
    default:
        value.custom = reinterpret_cast<const void *>(bits);
        break;
    }

    return attribute;
}

vector<TRAttribute> readAttributes(JNIEnv *env, jintArray types, jlongArray values)
{
    jsize count = env->GetArrayLength(types);
    vector<jint> typeItems(count);
    vector<jlong> valueItems(count);
    env->GetIntArrayRegion(types, 0, count, typeItems.data());
    env->GetLongArrayRegion(values, 0, count, valueItems.data());

    vector<TRAttribute> attributes;
    attributes.reserve(count);

    for (jsize i = 0; i < count; i++) {
        attributes.push_back(makeAttribute(static_cast<TRAttributeType>(typeItems[i]), valueItems[i]));
    }

    return attributes;
}

static jlong create(JNIEnv *env, jclass clazz, jstring string, jintArray types, jlongArray values)
{
    vector<TRAttribute> defaults = readAttributes(env, types, values);
    jsize length = env->GetStringLength(string);
    const jchar *chars = env->GetStringChars(string, nullptr);

    TRTypesetterRef typesetter = TRTypesetterCreate(chars, static_cast<TRUInteger>(length),
                                                    TRStringEncodingUTF16, defaults.data(),
                                                    defaults.size());
    env->ReleaseStringChars(string, chars);

    return reinterpret_cast<jlong>(typesetter);
}

static jlong createCopy(JNIEnv *env, jclass clazz, jlong handle)
{
    return reinterpret_cast<jlong>(TRTypesetterCreateCopy(toTypesetter(handle)));
}

static jlong createMutableCopy(JNIEnv *env, jclass clazz, jlong handle)
{
    return reinterpret_cast<jlong>(TRTypesetterCreateMutableCopy(toTypesetter(handle)));
}

static jint getLength(JNIEnv *env, jobject obj, jlong handle)
{
    return static_cast<jint>(TRTypesetterGetLength(toTypesetter(handle)));
}

static jstring getString(JNIEnv *env, jobject obj, jlong handle, jint start, jint end)
{
    vector<jchar> chars(static_cast<size_t>(end - start));
    jstring string = nullptr;

    if (TRTypesetterGetCodeUnits(toTypesetter(handle), static_cast<TRUInteger>(start),
                           static_cast<TRUInteger>(end - start), chars.data())) {
        string = env->NewString(chars.data(), static_cast<jsize>(chars.size()));
    }

    return string;
}

/* Puts the value of an attribute in 64 bits, as the bits of a float, a number or a pointer. */
static jlong toBits(const TRAttribute &attribute)
{
    const TRAttributeValue &value = attribute.value;
    TRFloat number = 0.0f;
    bool isNumber = true;

    switch (attribute.type) {
    case TRAttributeTypeSize:
        number = value.typeSize;
        break;
    case TRAttributeScaleX:
        number = value.scaleX;
        break;
    case TRAttributeScaleY:
        number = value.scaleY;
        break;
    case TRAttributeBaselineOffset:
        number = value.baselineOffset;
        break;
    case TRAttributeObliqueness:
        number = value.obliqueness;
        break;
    case TRAttributeFirstLineHeadIndent:
        number = value.firstLineHeadIndent;
        break;
    case TRAttributeHeadIndent:
        number = value.headIndent;
        break;
    case TRAttributeTailIndent:
        number = value.tailIndent;
        break;
    case TRAttributeParagraphSpacingBefore:
        number = value.paragraphSpacingBefore;
        break;
    case TRAttributeParagraphSpacing:
        number = value.paragraphSpacing;
        break;
    case TRAttributeLineHeightMultiple:
        number = value.lineHeightMultiple;
        break;
    case TRAttributeMinimumLineHeight:
        number = value.minimumLineHeight;
        break;
    case TRAttributeMaximumLineHeight:
        number = value.maximumLineHeight;
        break;
    case TRAttributeLineSpacing:
        number = value.lineSpacing;
        break;
    default:
        isNumber = false;
        break;
    }

    if (isNumber) {
        uint32_t bits = 0;
        memcpy(&bits, &number, sizeof(bits));

        return static_cast<jlong>(bits);
    }

    switch (attribute.type) {
    case TRAttributeTypeface:
        return reinterpret_cast<jlong>(value.typeface);
    case TRAttributeReplacement:
        return reinterpret_cast<jlong>(value.replacement);
    case TRAttributeFontFeatures:
        return reinterpret_cast<jlong>(value.fontFeatures);
    case TRAttributeForegroundColor:
        return static_cast<jlong>(value.foregroundColor);
    case TRAttributeBackgroundColor:
        return static_cast<jlong>(value.backgroundColor);
    case TRAttributeDecorationColor:
        return static_cast<jlong>(value.decorationColor);
    case TRAttributeUnderline:
        return value.underline ? 1 : 0;
    case TRAttributeStrikethrough:
        return value.strikethrough ? 1 : 0;
    case TRAttributeLanguage:
        return static_cast<jlong>(value.language);
    case TRAttributeTextAlignment:
        return static_cast<jlong>(value.textAlignment);
    case TRAttributeFirstIndentLineCount:
        return static_cast<jlong>(value.firstIndentLineCount);
    default:
        return attribute.type >= TRAttributeFirstCustom ? reinterpret_cast<jlong>(value.custom) : 0;
    }
}

/* Hands the type and the bits of each attribute that applies at an index, one after the other. */
static jlongArray getAttributes(JNIEnv *env, jobject obj, jlong handle, jint index,
    jintArray runLength)
{
    TRUInteger length = 0;
    TRAttributeListRef list = TRTypesetterCopyAttributes(toTypesetter(handle), static_cast<TRUInteger>(index),
                                                   &length);
    jlongArray result = nullptr;

    if (list) {
        TRUInteger count = TRAttributeListGetCount(list);
        vector<jlong> items(count * 2);

        for (TRUInteger i = 0; i < count; i++) {
            const TRAttribute *attribute = TRAttributeListGetItem(list, i);
            items[i * 2] = static_cast<jlong>(attribute->type);
            items[i * 2 + 1] = toBits(*attribute);
        }

        jint runValue = static_cast<jint>(length);
        env->SetIntArrayRegion(runLength, 0, 1, &runValue);

        result = env->NewLongArray(static_cast<jsize>(items.size()));
        env->SetLongArrayRegion(result, 0, static_cast<jsize>(items.size()), items.data());

        TRAttributeListRelease(list);
    }

    return result;
}

/* Hands the tag and the value of each feature, one after the other. */
static jintArray getFontFeatures(JNIEnv *env, jclass clazz, jlong featuresHandle)
{
    auto features = reinterpret_cast<TRFontFeaturesRef>(featuresHandle);
    TRUInteger count = TRFontFeaturesGetCount(features);
    const TROpenTypeFeature *items = TRFontFeaturesGetItemsPtr(features);
    vector<jint> values(count * 2);

    for (TRUInteger i = 0; i < count; i++) {
        values[i * 2] = static_cast<jint>(items[i].tag);
        values[i * 2 + 1] = static_cast<jint>(items[i].value);
    }

    jintArray result = env->NewIntArray(static_cast<jsize>(values.size()));
    env->SetIntArrayRegion(result, 0, static_cast<jsize>(values.size()), values.data());

    return result;
}

/* Makes the features of an attribute, which the caller releases after giving it to Core. */
static jlong createFontFeatures(JNIEnv *env, jclass clazz, jintArray tags, jintArray values)
{
    vector<TROpenTypeFeature> items = readOpenTypeFeatures(env, tags, values);

    return reinterpret_cast<jlong>(TRFontFeaturesCreate(items.data(), items.size()));
}

static void releaseFontFeatures(JNIEnv *env, jclass clazz, jlong featuresHandle)
{
    if (featuresHandle) {
        TRFontFeaturesRelease(reinterpret_cast<TRFontFeaturesRef>(featuresHandle));
    }
}

static jboolean isEqual(JNIEnv *env, jobject obj, jlong handle, jlong otherHandle)
{
    return TRTypesetterIsEqual(toTypesetter(handle), toTypesetter(otherHandle)) ? JNI_TRUE : JNI_FALSE;
}

static void disposeTypesetter(JNIEnv *env, jclass clazz, jlong handle)
{
    TRTypesetterRelease(toTypesetter(handle));
}

/* Gives the boundary index, or -1 if there is none. */
static jint findBoundary(JNIEnv *env, jobject obj, jlong handle, jint index, jint type,
    jint direction)
{
    TRUInteger boundary = TRTypesetterFindBoundary(toTypesetter(handle),
        static_cast<TRUInteger>(index), static_cast<TRBoundaryType>(type),
        static_cast<TRBoundaryDirection>(direction));

    return boundary != TRInvalidIndex ? static_cast<jint>(boundary) : -1;
}

/* Packs the start and the end of the range in 64 bits, or gives -1 if there is no range. */
static jlong getBoundaryRange(JNIEnv *env, jobject obj, jlong handle, jint index, jint type)
{
    TRRange range = TRTypesetterGetBoundaryRange(toTypesetter(handle),
        static_cast<TRUInteger>(index), static_cast<TRBoundaryType>(type));
    if (range.index == TRInvalidIndex) {
        return -1;
    }

    jlong start = static_cast<jlong>(range.index);
    jlong end = static_cast<jlong>(range.index + range.length);

    return (start << 32) | end;
}

static jint suggestForwardBreak(JNIEnv *env, jobject obj, jlong handle, jint start, jint end,
    jfloat extent, jint breakMode)
{
    return static_cast<jint>(TRTypesetterSuggestForwardBreak(toTypesetter(handle),
        toIndex(start), toLength(start, end), extent, static_cast<TRBreakMode>(breakMode)));
}

static jint suggestBackwardBreak(JNIEnv *env, jobject obj, jlong handle, jint start, jint end,
    jfloat extent, jint breakMode)
{
    return static_cast<jint>(TRTypesetterSuggestBackwardBreak(toTypesetter(handle),
        toIndex(start), toLength(start, end), extent, static_cast<TRBreakMode>(breakMode)));
}

static jlong createSimpleLine(JNIEnv *env, jobject obj, jlong handle, jint start, jint end,
    jfloat layoutWidth)
{
    return reinterpret_cast<jlong>(TRTypesetterCreateSimpleLine(toTypesetter(handle), toIndex(start),
                                                                toLength(start, end), layoutWidth));
}

static jlong createTruncationToken(JNIEnv *env, jobject obj, jlong handle, jint start, jint end,
    jint place, jstring token)
{
    const jchar *chars = nullptr;
    jsize length = 0;

    if (token) {
        length = env->GetStringLength(token);
        chars = env->GetStringChars(token, nullptr);
    }

    TRComposedLineRef line = TRTypesetterCreateTruncationToken(toTypesetter(handle),
        toIndex(start), toLength(start, end), static_cast<TRTruncationPlace>(place), chars,
        static_cast<TRUInteger>(length), TRStringEncodingUTF16);

    if (chars) {
        env->ReleaseStringChars(token, chars);
    }

    return reinterpret_cast<jlong>(line);
}

static jlong createTruncatedLine(JNIEnv *env, jobject obj, jlong handle, jint start, jint end,
    jfloat extent, jint breakMode, jint place, jlong tokenHandle, jobject token)
{
    return reinterpret_cast<jlong>(TRTypesetterCreateTruncatedLine(toTypesetter(handle),
        toIndex(start), toLength(start, end), extent, static_cast<TRBreakMode>(breakMode),
        static_cast<TRTruncationPlace>(place), toLine(tokenHandle)));
}

static jlong createJustifiedLine(JNIEnv *env, jobject obj, jlong handle, jint start, jint end,
    jfloat factor, jfloat extent)
{
    return reinterpret_cast<jlong>(TRTypesetterCreateJustifiedLine(toTypesetter(handle),
        toIndex(start), toLength(start, end), factor, extent));
}

static JNINativeMethod TYPESETTER_METHODS[] = {
    { "nCreate", "(Ljava/lang/String;[I[J)J", (void *)create },
    { "nCreateCopy", "(J)J", (void *)createCopy },
    { "nCreateMutableCopy", "(J)J", (void *)createMutableCopy },
    { "nGetFontFeatures", "(J)[I", (void *)getFontFeatures },
    { "nCreateFontFeatures", "([I[I)J", (void *)createFontFeatures },
    { "nReleaseFontFeatures", "(J)V", (void *)releaseFontFeatures },
    { "nDispose", "(J)V", (void *)disposeTypesetter },
    { "nGetLength", "(J)I", (void *)getLength },
    { "nIsEqual", "(JJ)Z", (void *)isEqual },
    { "nGetString", "(JII)Ljava/lang/String;", (void *)getString },
    { "nGetAttributes", "(JI[I)[J", (void *)getAttributes },
    { "nFindBoundary", "(JIII)I", (void *)findBoundary },
    { "nGetBoundaryRange", "(JII)J", (void *)getBoundaryRange },
    { "nSuggestForwardBreak", "(JIIFI)I", (void *)suggestForwardBreak },
    { "nSuggestBackwardBreak", "(JIIFI)I", (void *)suggestBackwardBreak },
    { "nCreateSimpleLine", "(JIIF)J", (void *)createSimpleLine },
    { "nCreateTruncationToken", "(JIIILjava/lang/String;)J", (void *)createTruncationToken },
    { "nCreateTruncatedLine", "(JIIFIIJLjava/lang/Object;)J", (void *)createTruncatedLine },
    { "nCreateJustifiedLine", "(JIIFF)J", (void *)createJustifiedLine },
};

jint register_com_mta_tehreer_layout_Typesetter(JNIEnv *env)
{
    return JavaBridge::registerClass(env, "com/mta/tehreer/layout/Typesetter", TYPESETTER_METHODS,
                                     sizeof(TYPESETTER_METHODS) / sizeof(TYPESETTER_METHODS[0]));
}
