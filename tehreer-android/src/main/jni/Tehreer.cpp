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

#include "Tehreer.h"

using namespace Tehreer;

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *jvm, void *reserved) {
    JNIEnv *env;
    jint result;

    if (jvm->GetEnv((void **)&env, JNI_VERSION_1_6)) {
        return JNI_ERR;
    }

    if (env == nullptr) {
        return JNI_ERR;
    }

    JavaBridge::load(env);

    result = register_com_mta_tehreer_font_FontFile(env) == JNI_OK
          && register_com_mta_tehreer_graphics_Typeface(env) == JNI_OK
          && register_com_mta_tehreer_graphics_TypefaceManager(env) == JNI_OK
          && register_com_mta_tehreer_collections_Raw(env) == JNI_OK
          && register_com_mta_tehreer_sfnt_tables_SfntTables(env) == JNI_OK
          && register_com_mta_tehreer_graphics_GlyphCache(env) == JNI_OK
          && register_com_mta_tehreer_graphics_GlyphImage(env) == JNI_OK
          && register_com_mta_tehreer_graphics_Renderer(env) == JNI_OK
          && register_com_mta_tehreer_layout_CustomAttributes(env) == JNI_OK
          && register_com_mta_tehreer_layout_MutableTypesetter(env) == JNI_OK
          && register_com_mta_tehreer_layout_ReplacementHolder(env) == JNI_OK
          && register_com_mta_tehreer_layout_Typesetter(env) == JNI_OK
          && register_com_mta_tehreer_layout_ComposedLine(env) == JNI_OK
          && register_com_mta_tehreer_layout_GlyphRun(env) == JNI_OK
          && register_com_mta_tehreer_layout_FrameResolver(env) == JNI_OK
          && register_com_mta_tehreer_layout_ComposedFrame(env) == JNI_OK
          && register_com_mta_tehreer_layout_LineLocator(env) == JNI_OK
          && register_com_mta_tehreer_sfnt_ShapingEngine(env) == JNI_OK
          && register_com_mta_tehreer_sfnt_ShapingResult(env) == JNI_OK
          && register_com_mta_tehreer_unicode_BidiAlgorithm(env) == JNI_OK
          && register_com_mta_tehreer_unicode_BidiBuffer(env) == JNI_OK
          && register_com_mta_tehreer_unicode_BidiLine(env) == JNI_OK
          && register_com_mta_tehreer_unicode_BidiMirrorLocator(env) == JNI_OK
          && register_com_mta_tehreer_unicode_BidiParagraph(env) == JNI_OK
          && register_com_mta_tehreer_unicode_ScriptClassifier(env) == JNI_OK
          && register_com_mta_tehreer_unicode_Unicode(env) == JNI_OK;

    if (!result) {
        return JNI_ERR;
    }

    return JNI_VERSION_1_6;
}
