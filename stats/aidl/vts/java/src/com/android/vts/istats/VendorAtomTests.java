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
package com.android.vts.istats;

import static com.google.common.truth.Truth.assertThat;

import android.cts.statsdatom.lib.AtomTestUtils;
import android.cts.statsdatom.lib.ConfigUtils;
import android.cts.statsdatom.lib.DeviceUtils;
import android.cts.statsdatom.lib.ReportUtils;
import android.platform.test.annotations.RequiresFlagsEnabled;
import android.platform.test.flag.junit.CheckFlagsRule;
import android.platform.test.flag.junit.host.HostFlagsValueProvider;
import android.vts.stats_hal.protos.TestAtoms;
import com.android.compatibility.common.util.NonApiTest;
import com.android.os.AtomsProto.Atom;
import com.android.os.StatsLog.EventMetricData;
import com.android.server.stats_hal.Flags;
import com.android.tradefed.build.IBuildInfo;
import com.android.tradefed.device.DeviceNotAvailableException;
import com.android.tradefed.device.ITestDevice;
import com.android.tradefed.log.LogUtil.CLog;
import com.android.tradefed.result.TestRunResult;
import com.android.tradefed.testtype.DeviceJUnit4ClassRunner;
import com.android.tradefed.testtype.IBuildReceiver;
import com.android.tradefed.testtype.junit4.BaseHostJUnit4Test;
import com.google.protobuf.CodedInputStream;
import com.google.protobuf.CodedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/* VTS test to verify IStats reportVendorAtom APIs. */
@NonApiTest(exemptionReasons = {}, justification = "METRIC")
@RunWith(DeviceJUnit4ClassRunner.class)
public class VendorAtomTests extends BaseHostJUnit4Test implements IBuildReceiver {
    private static final String ISTATS_TEST_PKG = "com.android.vts.istats.vendoratom";

    @Rule
    public final CheckFlagsRule mCheckFlagsRule =
        HostFlagsValueProvider.createCheckFlagsRule(this::getDevice);

    private IBuildInfo mVtsBuild;

    @Before
    public void setUp() throws Exception {
        assertThat(mVtsBuild).isNotNull();
        ConfigUtils.removeConfig(getDevice());
        ReportUtils.clearReports(getDevice());
        Thread.sleep(AtomTestUtils.WAIT_TIME_LONG);
    }

    @After
    public void tearDown() throws Exception {
        ConfigUtils.removeConfig(getDevice());
        ReportUtils.clearReports(getDevice());
    }

    @Override
    public void setBuild(IBuildInfo buildInfo) {
        mVtsBuild = buildInfo;
    }

    @Test
    public void testReportVendorAtomWrongId() throws Exception {
        assertThat(isIStatsPresentOnDevice()).isTrue();
        ConfigUtils.uploadConfigForPushedAtom(getDevice(), ISTATS_TEST_PKG, 1000);
        List<EventMetricData> data = runVendorAtomDeviceTests("testReportVendorAtomWrongId");
        assertThat(data).hasSize(0);
    }

    @Test
    public void testReportVendorAtomInt() throws Exception {
        assertThat(isIStatsPresentOnDevice()).isTrue();
        ConfigUtils.uploadConfigForPushedAtom(
            getDevice(), ISTATS_TEST_PKG, TestAtoms.Atom.TEST_VENDOR_ATOM_REPORTED_FIELD_NUMBER);

        List<EventMetricData> data = runVendorAtomDeviceTests("testReportVendorAtomInt");
        final TestAtoms.TestVendorAtomReported vendorAtom = getVendorAtom(data);
        assertThat(vendorAtom.getReverseDomainName()).isEqualTo("com.test.domain");
        assertThat(vendorAtom.getIntValue()).isEqualTo(7);
    }

    @Test
    public void testReportGenericVendorAtom() throws Exception {
        assertThat(isIStatsPresentOnDevice()).isTrue();
        ConfigUtils.uploadConfigForPushedAtom(getDevice(), ISTATS_TEST_PKG,
            TestAtoms.Atom.TEST_GENERIC_VENDOR_ATOM_REPORTED_FIELD_NUMBER);

        List<EventMetricData> data = runVendorAtomDeviceTests("testReportGenericVendorAtom");
        final TestAtoms.TestGenericVendorAtomReported vendorAtom = getGenericVendorAtom(data);
        assertThat(vendorAtom.getReverseDomainName()).isEqualTo("com.test.domain");
        assertThat(vendorAtom.getIntValue()).isEqualTo(77);
    }

    @Test
    public void testReportVendorAtomRepeated() throws Exception {
        assertThat(isIStatsPresentOnDevice()).isTrue();
        ConfigUtils.uploadConfigForPushedAtom(
            getDevice(), ISTATS_TEST_PKG, TestAtoms.Atom.TEST_VENDOR_ATOM_REPORTED_FIELD_NUMBER);

        List<EventMetricData> data = runVendorAtomDeviceTests("testReportVendorAtomRepeated");

        final TestAtoms.TestVendorAtomReported vendorAtom = getVendorAtom(data);
        assertThat(vendorAtom.getReverseDomainName()).isEqualTo("com.test.domain");
        assertThat(vendorAtom.getIntValue()).isEqualTo(7);
        assertThat(vendorAtom.getLongValue()).isEqualTo(70000L);
        assertThat(vendorAtom.getFloatValue()).isEqualTo(8.5f);
        assertThat(vendorAtom.getStringValue()).isEqualTo("testString");
        assertThat(vendorAtom.getBoolValue()).isEqualTo(true);

        assertThat(vendorAtom.getRepeatedIntValueList()).isEqualTo(Arrays.asList(11, 12, 13));
        assertThat(vendorAtom.getRepeatedLongValueList())
            .isEqualTo(Arrays.asList(11000L, 12000L, 13000L));
        assertThat(vendorAtom.getRepeatedFloatValueList())
            .isEqualTo(Arrays.asList(0.1f, 0.2f, 0.3f));
        assertThat(vendorAtom.getRepeatedStringValueList())
            .isEqualTo(Arrays.asList("abc", "def", "xyz"));
        assertThat(vendorAtom.getRepeatedBoolValueList())
            .isEqualTo(Arrays.asList(true, false, false, true));
    }

    @Test
    @RequiresFlagsEnabled(Flags.FLAG_VENDOR_PULLED_ATOMS_ENABLED)
    public void testVendorPullAtom() throws Exception {
        assertThat(isIStatsPresentOnDevice()).isTrue();
        ConfigUtils.uploadConfigForPulledAtom(
            getDevice(), ISTATS_TEST_PKG, TestAtoms.Atom.TEST_VENDOR_PULLED_ATOM_FIELD_NUMBER);

        runDeviceTestsOnVendorAtom(getDevice(), "testVendorPullAtom");

        List<Atom> data = ReportUtils.getGaugeMetricAtoms(getDevice());
        assertThat(data.size()).isEqualTo(1);
        verifyPulledAtom(data.get(0), atom -> {
            assertThat(atom.hasTestVendorPulledAtom()).isTrue();
            TestAtoms.TestVendorPulledAtom testPulledAtom = atom.getTestVendorPulledAtom();
            assertThat(testPulledAtom.getReverseDomainName()).isEqualTo("com.test.domain");
            assertThat(testPulledAtom.getIntValue()).isEqualTo(54321);
        });
    }

    @Test
    @RequiresFlagsEnabled(Flags.FLAG_VENDOR_PULLED_ATOMS_ENABLED)
    public void testVendorClearPullAtomCallback() throws Exception {
        assertThat(isIStatsPresentOnDevice()).isTrue();
        ConfigUtils.uploadConfigForPulledAtom(
            getDevice(), ISTATS_TEST_PKG, TestAtoms.Atom.TEST_VENDOR_PULLED_ATOM_FIELD_NUMBER);

        runDeviceTestsOnVendorAtom(getDevice(), "testVendorClearPullAtomCallback");

        List<Atom> data = ReportUtils.getGaugeMetricAtoms(getDevice());
        assertThat(data.size()).isEqualTo(0);
    }

    @Test
    @RequiresFlagsEnabled(Flags.FLAG_VENDOR_PULLED_ATOMS_ENABLED)
    public void testVendorPullAtomPermissions() throws Exception {
        assertThat(isIStatsPresentOnDevice()).isTrue();
        ConfigUtils.uploadConfigForPulledAtom(
            getDevice(), ISTATS_TEST_PKG, TestAtoms.Atom.TEST_VENDOR_PULLED_ATOM_FIELD_NUMBER);

        runDeviceTestsOnVendorAtom(
            getDevice(), "com.android.vts.istats.vendoratomnoperms", "testVendorPullAtom");

        List<Atom> data = ReportUtils.getGaugeMetricAtoms(getDevice());
        assertThat(data.size()).isEqualTo(0);
    }

    @Test
    @RequiresFlagsEnabled(Flags.FLAG_VENDOR_PULLED_ATOMS_ENABLED)
    public void testSingleCallbackForMultiplePullAtom() throws Exception {
        assertThat(isIStatsPresentOnDevice()).isTrue();
        ConfigUtils.uploadConfigForPulledAtom(
            getDevice(), ISTATS_TEST_PKG, TestAtoms.Atom.TEST_VENDOR_PULLED_ATOM_FIELD_NUMBER);

        runDeviceTestsOnVendorAtom(getDevice(), "testSingleCallbackForMultiplePullAtom");

        List<Atom> data = ReportUtils.getGaugeMetricAtoms(getDevice());
        assertThat(data.size()).isEqualTo(1);
        verifyPulledAtom(data.get(0), atom -> {
            assertThat(atom.hasTestVendorPulledAtom()).isTrue();
            TestAtoms.TestVendorPulledAtom testPulledAtom = atom.getTestVendorPulledAtom();
            assertThat(testPulledAtom.getReverseDomainName()).isEqualTo("com.test.domain");
            assertThat(testPulledAtom.getIntValue()).isEqualTo(54321);
        });

        ConfigUtils.removeConfig(getDevice());
        ReportUtils.clearReports(getDevice());

        ConfigUtils.uploadConfigForPulledAtom(
            getDevice(), ISTATS_TEST_PKG, TestAtoms.Atom.TEST_VENDOR_PULLED_ATOM2_FIELD_NUMBER);

        runDeviceTestsOnVendorAtom(getDevice(), "testSingleCallbackForMultiplePullAtom");

        data = ReportUtils.getGaugeMetricAtoms(getDevice());
        assertThat(data.size()).isEqualTo(1);
        verifyPulledAtom(data.get(0), atom -> {
            assertThat(atom.hasTestVendorPulledAtom2()).isTrue();
            TestAtoms.TestVendorPulledAtom2 testPulledAtom = atom.getTestVendorPulledAtom2();
            assertThat(testPulledAtom.getReverseDomainName()).isEqualTo("com.test.domain");
            assertThat(testPulledAtom.getIntValue()).isEqualTo(98765);
        });
    }

    private boolean isIStatsPresentOnDevice() throws Exception {
        return checkDeviceFor("testIStatsPresent");
    }

    private boolean checkDeviceFor(String methodName) throws Exception {
        try {
            runDeviceTestsOnVendorAtom(getDevice(), methodName);
            // Test passes, meaning that the answer is true.
            CLog.d(methodName + "() indicates true.");
            return true;
        } catch (AssertionError e) {
            // Method is designed to fail if the answer is false.
            CLog.d(methodName + "() indicates false.");
            return false;
        }
    }

    private <T> T getSpecificVendorAtom(@Nonnull List<EventMetricData> data,
        Function<TestAtoms.Atom, T> atomExtractor,
        Function<TestAtoms.Atom, Boolean> presenceChecker) throws Exception {
        assertThat(data).hasSize(1);
        final TestAtoms.Atom atom = TestAtoms.Atom.parseFrom(data.get(0).getAtom().toByteArray());
        assertThat(presenceChecker.apply(atom)).isTrue();
        return atomExtractor.apply(atom);
    }

    private TestAtoms.TestVendorAtomReported getVendorAtom(@Nonnull List<EventMetricData> data)
        throws Exception {
        return getSpecificVendorAtom(data, TestAtoms.Atom::getTestVendorAtomReported,
            TestAtoms.Atom::hasTestVendorAtomReported);
    }

    private TestAtoms.TestGenericVendorAtomReported getGenericVendorAtom(
        @Nonnull List<EventMetricData> data) throws Exception {
        return getSpecificVendorAtom(data, TestAtoms.Atom::getTestGenericVendorAtomReported,
            TestAtoms.Atom::hasTestGenericVendorAtomReported);
    }

    private List<EventMetricData> runVendorAtomDeviceTests(String testMethodName) throws Exception {
        runDeviceTestsOnVendorAtom(getDevice(), testMethodName);
        Thread.sleep(AtomTestUtils.WAIT_TIME_LONG * 2);
        // Sorted list of events in order in which they occurred.
        return ReportUtils.getEventMetricDataList(getDevice());
    }

    /**
     * Runs device side tests from the com.android.vts.istats.vendoratom package.
     */
    private static @Nonnull TestRunResult runDeviceTestsOnVendorAtom(
        ITestDevice device, @Nullable String testMethodName) throws DeviceNotAvailableException {
        return runDeviceTestsOnVendorAtom(device, ISTATS_TEST_PKG, testMethodName);
    }

    private static @Nonnull TestRunResult runDeviceTestsOnVendorAtom(ITestDevice device,
        String packageName, String testMethodName) throws DeviceNotAvailableException {
        return DeviceUtils.runDeviceTests(
            device, packageName, ".VtsVendorAtomJavaTest", testMethodName);
    }

    protected static void verifyPulledAtom(Atom dataAtom, Consumer<TestAtoms.Atom> atomChecks) {
        TestAtoms.Atom atom = null;
        try {
            atom = TestAtoms.Atom.parser().parseFrom(dataAtom.toByteArray());
        } catch (Exception e) {
            CLog.d("Failed to parse pulled vendor atom: " + e);
        }
        assertThat(atom).isNotNull();
        atomChecks.accept(atom);
    }

    @Test
    @RequiresFlagsEnabled(Flags.FLAG_ADD_TIMESTAMP_TO_VENDOR_ATOM)
    public void testReportVendorAtomWithTimestamp() throws Exception {
        assertThat(isIStatsPresentOnDevice()).isTrue();
        ConfigUtils.uploadConfigForPushedAtom(
            getDevice(), ISTATS_TEST_PKG, TestAtoms.Atom.TEST_VENDOR_ATOM_REPORTED_FIELD_NUMBER);

        long startTimeNs = getDeviceElapsedNanos();

        List<EventMetricData> data = runVendorAtomDeviceTests("testReportVendorAtomWithTimestamp");
        assertThat(data).hasSize(1);

        long loggedTimestampNs = data.get(0).getElapsedTimestampNanos();

        // Assert that the timestamp was backdated (older than start time)
        assertThat(loggedTimestampNs).isLessThan(startTimeNs);
        // And it should be reasonably close to startTimeNs - 5s.
        assertThat(loggedTimestampNs).isGreaterThan(startTimeNs - 10000000000L);
    }

    @Test
    @RequiresFlagsEnabled(Flags.FLAG_ADD_TIMESTAMP_TO_VENDOR_ATOM)
    public void testReportVendorAtomWithFutureTimestamp() throws Exception {
        assertThat(isIStatsPresentOnDevice()).isTrue();
        ConfigUtils.uploadConfigForPushedAtom(
            getDevice(), ISTATS_TEST_PKG, TestAtoms.Atom.TEST_VENDOR_ATOM_REPORTED_FIELD_NUMBER);

        long startTimeNs = getDeviceElapsedNanos();

        List<EventMetricData> data =
            runVendorAtomDeviceTests("testReportVendorAtomWithFutureTimestamp");
        assertThat(data).hasSize(1);

        long loggedTimestampNs = data.get(0).getElapsedTimestampNanos();

        // The future timestamp was set to now + 100s on device.
        // It should have been ignored, so the logged timestamp should be close to when the test
        // ran.
        assertThat(loggedTimestampNs).isGreaterThan(startTimeNs);
        assertThat(loggedTimestampNs).isLessThan(startTimeNs + 100000000000L);
    }

    private long getDeviceElapsedNanos() throws Exception {
        String uptime = getDevice().executeShellCommand("cat /proc/uptime").trim();
        String[] parts = uptime.split("\\s+");
        double uptimeSec = Double.parseDouble(parts[0]);
        return (long) (uptimeSec * 1_000_000_000L);
    }
}
