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

#ifndef _TEHREER__TYPESETTER_H
#define _TEHREER__TYPESETTER_H

#include <jni.h>
#include <vector>

#include <Tehreer/TRAttribute.h>

/* Makes the attribute of a type from the 64 bits of its value, as Kotlin hands them over. */
TRAttribute makeAttribute(TRAttributeType type, jlong bits);

/* Makes the attributes of the types and the bits of their values. */
std::vector<TRAttribute> readAttributes(JNIEnv *env, jintArray types, jlongArray values);

jint register_com_mta_tehreer_layout_Typesetter(JNIEnv *env);

#endif
