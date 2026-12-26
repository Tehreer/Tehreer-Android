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

#ifndef _TEHREER__CUSTOM_ATTRIBUTES_H
#define _TEHREER__CUSTOM_ATTRIBUTES_H

#include <jni.h>

#include <Tehreer/TRAttribute.h>

/* The attributes of the wrapper, in the order that they are registered in. */
static const TRAttributeType ATTRIBUTE_LINK = TRAttributeFirstCustom;
static const TRAttributeType ATTRIBUTE_CLICKABLE = TRAttributeFirstCustom + 1;
static const TRAttributeType ATTRIBUTE_LEADING_MARGIN = TRAttributeFirstCustom + 2;
static const TRAttributeType ATTRIBUTE_LINE_BACKGROUND = TRAttributeFirstCustom + 3;

/* Returns a local reference to a new string of the address that a value of a link has. */
jstring newLinkString(JNIEnv *env, const void *value);

jint register_com_mta_tehreer_layout_CustomAttributes(JNIEnv *env);

#endif
