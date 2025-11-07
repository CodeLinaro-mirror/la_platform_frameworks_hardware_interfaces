/*
 * Copyright (C) 2023 The Android Open Source Project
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

package com.android.vts.istats.vendoratom;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.Assert.fail;

import android.app.StatsManager;
import android.frameworks.stats.VendorAtom;
import android.frameworks.stats.VendorAtomValue;
import android.os.RemoteException;
import android.platform.test.annotations.RequiresFlagsEnabled;
import android.util.Log;
import android.util.StatsLog;
import android.vts.stats_hal.protos.TestAtoms;
import androidx.test.runner.AndroidJUnit4;
import com.android.internal.os.statsdutils.StatsConfigUtils;
import com.android.os.AtomsProto.Atom;
import com.android.server.stats_hal.Flags;
import com.android.vts.istats.common.VtsVendorAtomJavaTestBase;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class VtsVendorAtomJavaTest extends VtsVendorAtomJavaTestBase {
    private static final int TestVendorAtomId = 109999;

    /*
     * Test IStats::reportVendorAtom with int field
     */
    @Test
    public void testReportVendorAtomInt() {
        VendorAtom atom = new VendorAtom();
        atom.atomId = TestVendorAtomId;
        atom.reverseDomainName = "com.test.domain";
        atom.values = new VendorAtomValue[1];
        atom.values[0] = VendorAtomValue.intValue(7);

        try {
            statsService.get().reportVendorAtom(atom);
        } catch (NoSuchElementException e) {
            Log.e(TAG, "Failed to get IStats service", e);
            fail();
        } catch (RemoteException e) {
            Log.e(TAG, "Failed to log atom to IStats service", e);
            fail();
        }
    }

    /*
     * Test IStats::reportVendorAtom with wrong atom code - this event will be
     * dropped.
     */
    @Test
    public void testReportVendorAtomWrongId() {
        VendorAtom atom = new VendorAtom();
        atom.atomId = 1000;
        atom.reverseDomainName = "com.test.domain";
        atom.values = new VendorAtomValue[1];
        atom.values[0] = VendorAtomValue.intValue(7);
        try {
            statsService.get().reportVendorAtom(atom);
        } catch (NoSuchElementException e) {
            Log.e(TAG, "Failed to get IStats service", e);
            fail();
        } catch (RemoteException e) {
            Log.e(TAG, "Failed to log atom to IStats service", e);
            fail();
        }
    }

    /*
     * Test IStats::reportVendorAtom with generic vendor atom code - this event will
     * be collected.
     */
    @Test
    public void testReportGenericVendorAtom() {
        VendorAtom atom = new VendorAtom();
        atom.atomId = 349999; // TestGenericVendorAtomReported
        atom.reverseDomainName = "com.test.domain";
        atom.values = new VendorAtomValue[1];
        atom.values[0] = VendorAtomValue.intValue(77);
        try {
            statsService.get().reportVendorAtom(atom);
        } catch (NoSuchElementException e) {
            Log.e(TAG, "Failed to get IStats service", e);
            fail();
        } catch (RemoteException e) {
            Log.e(TAG, "Failed to log atom to IStats service", e);
            fail();
        }
    }

    /*
     * Test IStats::reportVendorAtom with repeated fields.
     */
    @Test
    public void testReportVendorAtomRepeated() {
        VendorAtom atom = new VendorAtom();
        atom.atomId = TestVendorAtomId;
        atom.reverseDomainName = "com.test.domain";
        atom.values = new VendorAtomValue[10];
        atom.values[0] = VendorAtomValue.intValue(7);
        atom.values[1] = VendorAtomValue.longValue(70000L);
        atom.values[2] = VendorAtomValue.floatValue(8.5f);
        atom.values[3] = VendorAtomValue.stringValue("testString");
        atom.values[4] = VendorAtomValue.boolValue(true);
        atom.values[5] = VendorAtomValue.repeatedIntValue(new int[] {11, 12, 13});
        atom.values[6] = VendorAtomValue.repeatedLongValue(new long[] {11000L, 12000L, 13000L});
        atom.values[7] = VendorAtomValue.repeatedFloatValue(new float[] {0.1f, 0.2f, 0.3f});
        atom.values[8] = VendorAtomValue.repeatedStringValue(new String[] {"abc", "def", "xyz"});
        atom.values[9] =
            VendorAtomValue.repeatedBoolValue(new boolean[] {true, false, false, true});

        try {
            statsService.get().reportVendorAtom(atom);
        } catch (NoSuchElementException e) {
            Log.e(TAG, "Failed to get IStats service", e);
            fail();
        } catch (RemoteException e) {
            Log.e(TAG, "Failed to log atom to IStats service", e);
            fail();
        }
    }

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
        assertThat(data.size()).isEqualTo(1);
        verifyPulledAtom(data.get(0), atom -> {
            assertThat(atom.hasTestVendorPulledAtom()).isTrue();
            TestAtoms.TestVendorPulledAtom testPulledAtom = atom.getTestVendorPulledAtom();
            assertThat(testPulledAtom.getReverseDomainName()).isEqualTo("com.test.domain");
            assertThat(testPulledAtom.getIntValue()).isEqualTo(54321);
        });
    }

    /**
     * Tests removing a puller callback.
     */
    @Test
    @RequiresFlagsEnabled(Flags.FLAG_VENDOR_PULLED_ATOMS_ENABLED)
    public void testVendorClearPullAtomCallback() throws Exception {
        testVendorPullAtom();

        // remove the puller and verify that no data is pulled
        clearStatsPuller(TestVendorPullAtomId);

        StatsManager statsManager = mContext.getSystemService(StatsManager.class);
        // Upload a config that captures that pulled atom.
        createAndAddConfigToStatsd(statsManager, Arrays.asList(TestVendorPullAtomId));

        // Trigger pull
        Thread.sleep(SHORT_SLEEP_MILLIS);
        StatsLog.logStart(AppBreadcrumbLabel);
        // Let the current bucket finish.
        Thread.sleep(LONG_SLEEP_MILLIS);
        List<Atom> data = StatsConfigUtils.getGaugeMetricDataList(statsManager, sConfigId);
        assertThat(data.size()).isEqualTo(0);
    }

    /**
     * Tests support of single callback for multiple pulled atoms.
     */
    @Test
    @RequiresFlagsEnabled(Flags.FLAG_VENDOR_PULLED_ATOMS_ENABLED)
    public void testSingleCallbackForMultiplePullAtom() throws Exception {
        // Add the puller.
        setStatsPuller(TestVendorPullAtomId);
        setStatsPuller(TestVendorPullAtomId2);

        StatsManager statsManager = mContext.getSystemService(StatsManager.class);
        // Upload config that captures 2 distinct pulled atoms.
        createAndAddConfigToStatsd(
            statsManager, Arrays.asList(TestVendorPullAtomId, TestVendorPullAtomId2));

        // Trigger pull
        Thread.sleep(SHORT_SLEEP_MILLIS);
        StatsLog.logStart(AppBreadcrumbLabel);
        // Let the current bucket finish.
        Thread.sleep(LONG_SLEEP_MILLIS);
        List<Atom> data = StatsConfigUtils.getGaugeMetricDataList(statsManager, sConfigId);
        assertThat(data.size()).isEqualTo(2);
        verifyPulledAtom(data.get(0), atom -> {
            assertThat(atom.hasTestVendorPulledAtom()).isTrue();
            TestAtoms.TestVendorPulledAtom testPulledAtom = atom.getTestVendorPulledAtom();
            assertThat(testPulledAtom.getReverseDomainName()).isEqualTo("com.test.domain");
            assertThat(testPulledAtom.getIntValue()).isEqualTo(54321);
        });
        verifyPulledAtom(data.get(1), atom -> {
            assertThat(atom.hasTestVendorPulledAtom2()).isTrue();
            TestAtoms.TestVendorPulledAtom2 testPulledAtom = atom.getTestVendorPulledAtom2();
            assertThat(testPulledAtom.getReverseDomainName()).isEqualTo("com.test.domain");
            assertThat(testPulledAtom.getIntValue()).isEqualTo(98765);
        });
    }
}
