/*
 * Copyright (C) 2026 The Android Open Source Project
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

package android.frameworks.stats;

/**
  * Metadata required for registering a Atom Callback.
  * All fields are optional, and defaults will be used for fields that are unspecified.
  */
@VintfStability
parcelable VendorPullAtomMetadata {
    /*
     * Set the cool down time of the pull in milliseconds. If two successive pulls are issued
     * within the cool down, a cached version of the first will be used for the second. The minimum
     * allowed cool down is one second.
     * Default is 1000 milliseconds, overriding is not recommended.
     */
    long coolDownMillis;

    /*
     * Set the maximum time the pull can take in milliseconds.
     * The maximum allowed timeout is 10 seconds.
     * Default is 1500 milliseconds, overriding is not recommended.
     */
    long timeoutMillis;

    /*
     * Set the additive fields of this pulled atom.
     *
     * This is only applicable for atoms which have a uid field. When tasks are run in
     * isolated processes, the data will be attributed to the host uid. Additive fields
     * will be combined when the non-additive fields are the same.
     */
    @nullable int[] additiveFields;
}
