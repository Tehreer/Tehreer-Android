/*
 * Copyright (C) 2016-2026 Muhammad Tayyab Akram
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

#ifndef _TEHREER__SHAPING_ENGINE_H
#define _TEHREER__SHAPING_ENGINE_H

#include <algorithm>
#include <jni.h>
#include <vector>

#include <Tehreer/TRShapingEngine.h>

namespace Tehreer {

/**
 * Reads the settings of the OpenType features from the arrays of their tags and their values, and
 * puts them in the order of both. Core compares features in their order and applies the last one of
 * a tag, while equal sets of Kotlin can give their elements in different orders. A negative value is
 * taken as zero.
 */
inline std::vector<TROpenTypeFeature> readFontFeatures(JNIEnv *env, jintArray tags, jintArray values)
{
    jsize count = env->GetArrayLength(tags);
    std::vector<jint> tagItems(count);
    std::vector<jint> valueItems(count);
    std::vector<TROpenTypeFeature> features(count);

    env->GetIntArrayRegion(tags, 0, count, tagItems.data());
    env->GetIntArrayRegion(values, 0, count, valueItems.data());

    for (jsize i = 0; i < count; i++) {
        features[i].tag = static_cast<TRTag>(tagItems[i]);
        features[i].value = static_cast<TRUInt32>(std::max(valueItems[i], 0));
    }

    std::sort(features.begin(), features.end(),
        [](const TROpenTypeFeature &first, const TROpenTypeFeature &second) {
            return first.tag != second.tag ? first.tag < second.tag : first.value < second.value;
        });

    return features;
}

/** Hands the tag and the value of each feature, one after the other. */
inline jintArray writeFontFeatures(JNIEnv *env, const TROpenTypeFeature *features, TRUInteger count)
{
    std::vector<jint> values(count * 2);

    for (TRUInteger i = 0; i < count; i++) {
        values[i * 2] = static_cast<jint>(features[i].tag);
        values[i * 2 + 1] = static_cast<jint>(features[i].value);
    }

    jintArray result = env->NewIntArray(static_cast<jsize>(values.size()));
    env->SetIntArrayRegion(result, 0, static_cast<jsize>(values.size()), values.data());

    return result;
}

}

jint register_com_mta_tehreer_sfnt_ShapingEngine(JNIEnv *env);

#endif
