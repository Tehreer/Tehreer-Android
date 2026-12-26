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

#ifndef _TEHREER__SCOPED_ENV_H
#define _TEHREER__SCOPED_ENV_H

#include <jni.h>

/*
 * Gets the environment of the current thread for a callback of Core, attaching the thread if it is
 * not known yet.
 */
class ScopedEnv {
public:
    /* Remembers the virtual machine, which has to be done before a callback can run. */
    static void prepare(JNIEnv *env);

    ScopedEnv();
    ~ScopedEnv();

    JNIEnv *env() const { return m_env; }

private:
    JNIEnv *m_env;
    bool m_isAttached;
};

#endif
