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

package android.frameworks.debugfileupload;

/**
 * Interface exposed by GMSCore and called by system services
 * (e.g. ProfcollectForwardingService) to upload debug/profile files.
 *
 * NOTE: Methods in this interface are annotated with @RequiresNoPermission because access control
 * is enforced dynamically rather than via manifest permissions:
 * 1. Receiver-side (GMSCore): The implementation MUST verify that the calling UID
 *    is Process.SYSTEM_UID (1000) or has a platform signature.
 * 2. Caller-side (System Server): The caller MUST verify that the target service package
 *    is authentic (platform-signed) before binding.
 *
 * {@hide}
 */
@VintfStability
interface IDebugFileUploadService {
    /**
     * Queues a file for background upload via Scotty.
     *
     * @param category The category identifier for policy enforcement (e.g., "PROFCOLLECT_PROFILE").
     * @param pfd The File Descriptor pointing to the file.
     * @param uuid A unique 16-byte representation of the UUID for correlation.
     */
    @RequiresNoPermission
    oneway void upload(in String category, in ParcelFileDescriptor pfd, in byte[16] uuid);
}
