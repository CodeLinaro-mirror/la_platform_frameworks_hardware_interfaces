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

package com.android.vts.istats.common;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.StatsManager;
import android.content.Context;
import android.frameworks.stats.IStats;
import android.frameworks.stats.IVendorPullAtomCallback;
import android.frameworks.stats.IVendorPullAtomResultReceiver;
import android.frameworks.stats.VendorAtom;
import android.frameworks.stats.VendorAtomValue;
import android.frameworks.stats.VendorPullAtomReturnCode;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.platform.test.flag.junit.CheckFlagsRule;
import android.platform.test.flag.junit.DeviceFlagsValueProvider;
import android.util.Log;
import android.util.StatsLog;
import android.vts.stats_hal.protos.TestAtoms;
import androidx.test.InstrumentationRegistry;
import com.android.internal.os.StatsdConfigProto.AtomMatcher;
import com.android.internal.os.StatsdConfigProto.FieldFilter;
import com.android.internal.os.StatsdConfigProto.GaugeMetric;
import com.android.internal.os.StatsdConfigProto.PullAtomPackages;
import com.android.internal.os.StatsdConfigProto.SimpleAtomMatcher;
import com.android.internal.os.StatsdConfigProto.StatsdConfig;
import com.android.internal.os.StatsdConfigProto.TimeUnit;
import com.android.internal.os.statsdutils.StatsConfigUtils;
import com.android.os.AtomsProto.Atom;
import com.android.server.stats_hal.Flags;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Consumer;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

public class VtsVendorAtomJavaTestBase {
    protected static final String TAG = "VtsTest";

    @Rule
    public final CheckFlagsRule mCheckFlagsRule = DeviceFlagsValueProvider.createCheckFlagsRule();

    protected Optional<IStats> statsService = Optional.empty();

    protected static final int SHORT_SLEEP_MILLIS = 250;
    protected static final int LONG_SLEEP_MILLIS = 1_000;
    protected static final int TestVendorPullAtomId =
        TestAtoms.Atom.TEST_VENDOR_PULLED_ATOM_FIELD_NUMBER;
    protected static final int TestVendorPullAtomId2 =
        TestAtoms.Atom.TEST_VENDOR_PULLED_ATOM2_FIELD_NUMBER;
    protected static final int AppBreadcrumbLabel = 3;
    protected static long sConfigId;
    protected Context mContext;

    @Before
    public void setUp() {
        Log.i(TAG, "Setup start");
        mContext = InstrumentationRegistry.getTargetContext();
        assertThat(InstrumentationRegistry.getInstrumentation()).isNotNull();

        try {
            final String[] instances = ServiceManager.getDeclaredInstances(IStats.DESCRIPTOR);
            assertEquals(1, instances.length);
            assertEquals(instances[0], "default");

            final String instanceName = IStats.DESCRIPTOR + "/default";
            if (!ServiceManager.isDeclared(instanceName)) {
                Log.e(TAG, "IStats is not registered");
            } else {
                statsService = Optional.ofNullable(
                    IStats.Stub.asInterface(ServiceManager.waitForDeclaredService(instanceName)));
            }
        } catch (SecurityException e) {
            Log.e(TAG, "Failed to connect to IStats service", e);
        } catch (NullPointerException e) {
            Log.e(TAG, "Failed to connect to IStats service", e);
        }
        assertTrue(statsService.isPresent());
        Log.i(TAG, "Setup done");
    }

    @After
    public void tearDown() throws Exception {
        mContext.getSystemService(StatsManager.class).removeConfig(sConfigId);
        if (Flags.vendorPulledAtomsEnabled()) {
            clearStatsPuller(TestVendorPullAtomId);
            clearStatsPuller(TestVendorPullAtomId2);
        }
    }

    @Test
    public void testIStatsPresent() {
        Log.i(TAG, "testIStatsPresent");
        assertTrue(statsService.isPresent());
        Log.i(TAG, "testIStatsPresent done");
    }

    public class StatsVendorPullAtomCallbackImpl extends IVendorPullAtomCallback.Stub {
        @Override
        public void onPullAtom(int atomTag, IVendorPullAtomResultReceiver resultReceiver)
            throws RemoteException {
            VendorAtom atom = new VendorAtom();
            atom.reverseDomainName = "com.test.domain";
            atom.values = new VendorAtomValue[1];
            if (atomTag == TestVendorPullAtomId) {
                atom.atomId = TestVendorPullAtomId;
                atom.values[0] = VendorAtomValue.intValue(54321);
            } else if (atomTag == TestVendorPullAtomId2) {
                atom.atomId = TestVendorPullAtomId2;
                atom.values[0] = VendorAtomValue.intValue(98765);
            }

            List<VendorAtom> output = new java.util.ArrayList<>();
            output.add(atom);

            resultReceiver.pullFinished(atomTag, VendorPullAtomReturnCode.PULL_SUCCESS, output);
        }

        @Override
        public String getInterfaceHash() {
            return IVendorPullAtomCallback.HASH;
        }

        @Override
        public int getInterfaceVersion() {
            return IVendorPullAtomCallback.VERSION;
        }
    }

    protected StatsVendorPullAtomCallbackImpl mCallbackImpl = new StatsVendorPullAtomCallbackImpl();

    protected void setStatsPuller(int atomTag) {
        try {
            statsService.get().setPullAtomCallback(atomTag, null, mCallbackImpl);
        } catch (NoSuchElementException e) {
            Log.e(TAG, "Failed to get IStats service", e);
            fail();
        } catch (RemoteException e) {
            Log.e(TAG, "Failed to unregister puller from IStats service", e);
            fail();
        }
    }

    protected void clearStatsPuller(int atomTag) {
        try {
            statsService.get().clearPullAtomCallback(atomTag);
        } catch (NoSuchElementException e) {
            Log.e(TAG, "Failed to get IStats service", e);
            fail();
        } catch (RemoteException e) {
            Log.e(TAG, "Failed to unregister puller from IStats service", e);
            fail();
        }
    }

    protected static final String[] DEFAULT_PULL_SOURCES = {
        "AID_SYSTEM",
    };

    protected static long uniqueIdStart = System.currentTimeMillis();

    protected long getUniqueId() { return uniqueIdStart++; }

    protected void createAndAddConfigToStatsd(StatsManager statsManager, List<Integer> pullAtomIds)
        throws Exception {
        sConfigId = getUniqueId();
        long triggerMatcherId = getUniqueId();

        StatsdConfig.Builder configBuilder =
            StatsConfigUtils.getSimpleTestConfig(sConfigId, mContext.getPackageName())
                .addAllDefaultPullPackages(Arrays.asList(DEFAULT_PULL_SOURCES))
                .addAtomMatcher(
                    StatsConfigUtils.getAppBreadcrumbMatcher(triggerMatcherId, AppBreadcrumbLabel));

        for (int atomId : pullAtomIds) {
            long pullerMatcherId = getUniqueId();
            long metricId = getUniqueId();

            configBuilder
                .addAtomMatcher(AtomMatcher.newBuilder()
                        .setId(pullerMatcherId)
                        .setSimpleAtomMatcher(SimpleAtomMatcher.newBuilder().setAtomId(atomId)))
                .addGaugeMetric(GaugeMetric.newBuilder()
                        .setId(metricId)
                        .setWhat(pullerMatcherId)
                        .setTriggerEvent(triggerMatcherId)
                        .setGaugeFieldsFilter(FieldFilter.newBuilder().setIncludeAll(true))
                        .setBucket(TimeUnit.CTS)
                        .setSamplingType(GaugeMetric.SamplingType.FIRST_N_SAMPLES)
                        .setMaxNumGaugeAtomsPerBucket(1))
                .addPullAtomPackages(PullAtomPackages.newBuilder().setAtomId(atomId).addPackages(
                    mContext.getPackageName()));
        }

        StatsdConfig config = configBuilder.build();
        statsManager.addConfig(sConfigId, config.toByteArray());
        assertThat(StatsConfigUtils.verifyValidConfigExists(statsManager, sConfigId)).isTrue();
    }

    protected static void verifyPulledAtom(Atom dataAtom, Consumer<TestAtoms.Atom> atomChecks) {
        TestAtoms.Atom atom = null;
        try {
            atom = TestAtoms.Atom.parser().parseFrom(dataAtom.toByteArray());
        } catch (Exception e) {
            Log.e(TAG, "Failed to parse pulled vendor atom", e);
        }
        assertThat(atom).isNotNull();
        atomChecks.accept(atom);
    }
}
