/*
 * Copyright (C) 2016-2021 Muhammad Tayyab Akram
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

extern "C" {
#include <SheenBidi/SBAlgorithm.h>
#include <SheenBidi/SBCodepointSequence.h>
#include <SheenBidi/SBLine.h>
#include <SheenBidi/SBMirrorLocator.h>
#include <SheenBidi/SBParagraph.h>
}

#include <jni.h>

#include "BidiBuffer.h"
#include "JavaBridge.h"
#include "BidiMirrorLocator.h"

using namespace Tehreer;

static jlong create(JNIEnv *env, jobject obj)
{
    SBMirrorLocatorRef mirrorLocator = SBMirrorLocatorCreate();
    return reinterpret_cast<jlong>(mirrorLocator);
}

/**
 * Loads a line of a single character into the locator.
 *
 * Releasing a locator that has never loaded a line crashes in SheenBidi, because its finalizer releases a null line.
 * Giving the locator a real line before it is released avoids that crash. See
 * https://github.com/Tehreer/SheenBidi/issues/64, and remove this workaround once SheenBidi has the fix.
 */
static void loadPlaceholderLine(SBMirrorLocatorRef mirrorLocator)
{
    static const char placeholder[] = "a";

    SBCodepointSequence sequence = { SBStringEncodingUTF8, (void *)placeholder, 1 };
    SBAlgorithmRef bidiAlgorithm = SBAlgorithmCreate(&sequence);
    SBParagraphRef bidiParagraph = SBAlgorithmCreateParagraph(bidiAlgorithm, 0, 1, SBLevelDefaultLTR);
    SBLineRef bidiLine = SBParagraphCreateLine(bidiParagraph, 0, 1);

    SBMirrorLocatorLoadLine(mirrorLocator, bidiLine, placeholder);

    SBLineRelease(bidiLine);
    SBParagraphRelease(bidiParagraph);
    SBAlgorithmRelease(bidiAlgorithm);
}

static void dispose(JNIEnv *env, jobject obj, jlong locatorHandle, jboolean hasLine)
{
    auto mirrorLocator = reinterpret_cast<SBMirrorLocatorRef>(locatorHandle);

    /* The finalizer can run on a locator whose constructor has not stored its handle. */
    if (mirrorLocator) {
        if (!hasLine) {
            loadPlaceholderLine(mirrorLocator);
        }

        SBMirrorLocatorRelease(mirrorLocator);
    }
}

static void loadLine(JNIEnv *env, jobject obj, jlong locatorHandle, jlong lineHandle, jlong bufferHandle)
{
    auto mirrorLocator = reinterpret_cast<SBMirrorLocatorRef>(locatorHandle);
    auto bidiLine = reinterpret_cast<SBLineRef>(lineHandle);
    auto bidiBuffer = reinterpret_cast<BidiBuffer *>(bufferHandle);
    auto stringBuffer = static_cast<void *>(bidiBuffer->data());

    SBMirrorLocatorLoadLine(mirrorLocator, bidiLine, stringBuffer);
}

static jobject getNextPair(JNIEnv *env, jobject obj, jlong locatorHandle)
{
    auto mirrorLocator = reinterpret_cast<SBMirrorLocatorRef>(locatorHandle);

    if (SBMirrorLocatorMoveNext(mirrorLocator)) {
        const SBMirrorAgent *mirrorAgent = SBMirrorLocatorGetAgent(mirrorLocator);
        auto charIndex = static_cast<jint>(mirrorAgent->index);
        auto actualCodePoint = static_cast<jint>(mirrorAgent->codepoint);
        auto pairingCodePoint = static_cast<jint>(mirrorAgent->mirror);

        return JavaBridge(env).BidiPair_construct(charIndex, actualCodePoint, pairingCodePoint);
    }

    return nullptr;
}

static JNINativeMethod JNI_METHODS[] = {
    { "nCreate", "()J", (void *)create },
    { "nDispose", "(JZ)V", (void *)dispose },
    { "nLoadLine", "(JJJ)V", (void *)loadLine },
    { "nGetNextPair", "(J)Lcom/mta/tehreer/unicode/BidiPair;", (void *)getNextPair },
};

jint register_com_mta_tehreer_unicode_BidiMirrorLocator(JNIEnv *env)
{
    return JavaBridge::registerClass(env, "com/mta/tehreer/unicode/BidiMirrorLocator", JNI_METHODS, sizeof(JNI_METHODS) / sizeof(JNI_METHODS[0]));
}
