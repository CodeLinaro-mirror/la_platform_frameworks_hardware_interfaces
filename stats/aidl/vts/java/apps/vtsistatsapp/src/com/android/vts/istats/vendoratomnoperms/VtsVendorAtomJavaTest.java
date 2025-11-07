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

package com.android.vts.istats.vendoratomnoperms;

import static com.google.common.truth.Truth.assertThat;

import android.app.StatsManager;
import android.platform.test.annotations.RequiresFlagsEnabled;
import android.util.StatsLog;
import androidx.test.runner.AndroidJUnit4;
import com.android.internal.os.statsdutils.StatsConfigUtils;
import com.android.os.AtomsProto.Atom;
import com.android.server.stats_hal.Flags;
import com.android.vts.istats.common.VtsVendorAtomJavaTestBase;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class VtsVendorAtomJavaTest extends VtsVendorAtomJavaTestBase {
    /**
     * Tests adding a puller callback and that pulls complete successfully.
     */
    @Test
    @RequiresFlagsEnabled(Flags.FLAG_VENDOR_PULLED_ATOMS_ENABLED)
    public void testVendorPullAtom() throws Exception {
        // Add the puller.
        setStatsPuller(TestVendorPullAtomId);

        StatsManager statsManager = mContext.getSystemService(StatsManager.class);
        // Upload a config that captures that pulled atom.
        createAndAddConfigToStatsd(statsManager, Arrays.asList(TestVendorPullAtomId));

        // Trigger pull
        Thread.sleep(SHORT_SLEEP_MILLIS);
        StatsLog.logStart(AppBreadcrumbLabel);
        // Let the current bucket finish.
        Thread.sleep(LONG_SLEEP_MILLIS);
        List<Atom> data = StatsConfigUtils.getGaugeMetricDataList(statsManager, sConfigId);
        // must be empty due to lack of permissions
        assertThat(data.size()).isEqualTo(0);
    }
}
