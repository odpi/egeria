/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

import org.odpi.openmetadata.frameworks.integration.bitol.BitolDocumentFormatter;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContract;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * Check that measurements are compared correctly with a data contract: a value that breaks a rule is a
 * violation, a difference in unit, type or presence is drift, and a warning does not fail the contract.
 */
public class ContractEvaluatorTest
{
    private static final String SCHEMA_OBJECT = "kpis";

    private DataContract contract;


    /**
     * Load the contract.
     *
     * @throws Exception the contract could not be read
     */
    @BeforeClass public void loadContract() throws Exception
    {
        try (InputStream stream = ContractEvaluatorTest.class.getResourceAsStream("/bitol/simulation-kpis.odcs.yaml"))
        {
            assertNotNull(stream);

            contract = BitolDocumentFormatter.parseDataContract(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }
    }


    /**
     * A set of values that meets every rule.
     *
     * @return resource properties
     */
    private Map<String, String> goodValues()
    {
        Map<String, String> properties = new HashMap<>();

        properties.put("value.peak_stress", "212.5");
        properties.put("unit.peak_stress", "MPa");
        properties.put("value.max_shear", "11.4");
        properties.put("unit.max_shear", "Pa");
        properties.put("value.compaction_pressure", "280");
        properties.put("unit.compaction_pressure", "MPa");
        properties.put("value.temperature", "37");
        properties.put("value.iterations", "1200");

        return properties;
    }


    /**
     * Evaluate the contract against a set of resource properties.
     *
     * @param properties resource properties
     * @return findings
     */
    private ContractEvaluationResult evaluate(Map<String, String> properties)
    {
        List<ContractMeasurement> measurements = ContractMeasurements.fromResourceProperties(properties, "test");

        return new ContractEvaluator(measurements).evaluate(contract, SCHEMA_OBJECT);
    }


    /**
     * Count the findings of a kind.
     *
     * @param result findings
     * @param kind kind of finding
     * @return count
     */
    private long count(ContractEvaluationResult result,
                       ContractFinding.Kind     kind)
    {
        return result.getFindings().stream().filter(finding -> finding.kind() == kind).count();
    }


    /**
     * Values that meet the contract produce no findings.
     */
    @Test public void testContractPassed()
    {
        ContractEvaluationResult result = this.evaluate(this.goodValues());

        assertEquals(result.getFindings().size(), 0, result.describeFindings(2000));
        assertTrue(result.getCheckCount() >= 5);
        assertFalse(result.hasShapeDrift());
        assertFalse(result.hasValueViolation());
    }


    /**
     * The high-shear case: 12.2 Pa against a limit of 12.0 Pa breaks the contract without any drift.
     */
    @Test public void testHighShearIsBusinessViolation()
    {
        Map<String, String> properties = this.goodValues();

        properties.put("value.max_shear", "12.2");

        ContractEvaluationResult result = this.evaluate(properties);

        assertTrue(result.hasValueViolation());
        assertFalse(result.hasShapeDrift());
        assertEquals(this.count(result, ContractFinding.Kind.VALUE_VIOLATION), 1);
        assertTrue(result.describeFindings(2000).contains("12.2 Pa"), result.describeFindings(2000));
    }


    /**
     * Run #7: the KPI is given in Pa where the contract is in MPa.  That is drift, and the value is not
     * compared with the limit because it would be meaningless.
     */
    @Test public void testWrongUnitIsCriticalDrift()
    {
        Map<String, String> properties = this.goodValues();

        properties.put("value.peak_stress", "212500000");
        properties.put("unit.peak_stress", "Pa");

        ContractEvaluationResult result = this.evaluate(properties);

        assertTrue(result.hasShapeDrift());
        assertFalse(result.hasValueViolation());

        /*
         * Restated in MPa the same run passes.
         */
        properties.put("value.peak_stress", "212.5");
        properties.put("unit.peak_stress", "MPa");

        assertEquals(this.evaluate(properties).getFindings().size(), 0);
    }


    /**
     * The case of an SI prefix matters: mPa is not MPa.
     */
    @Test public void testUnitsAreCaseSensitive()
    {
        Map<String, String> properties = this.goodValues();

        properties.put("unit.peak_stress", "mPa");

        assertTrue(this.evaluate(properties).hasShapeDrift());
    }


    /**
     * The over-limit compaction point: a value above the maximum in the logical type options.
     */
    @Test public void testOverLimitIsBusinessViolation()
    {
        Map<String, String> properties = this.goodValues();

        properties.put("value.compaction_pressure", "312");

        ContractEvaluationResult result = this.evaluate(properties);

        assertTrue(result.hasValueViolation());
        assertFalse(result.hasShapeDrift());
    }


    /**
     * A required field that is missing, when other fields are known, is drift.
     */
    @Test public void testMissingRequiredFieldIsDrift()
    {
        Map<String, String> properties = this.goodValues();

        properties.remove("value.peak_stress");
        properties.remove("unit.peak_stress");

        ContractEvaluationResult result = this.evaluate(properties);

        assertTrue(result.hasShapeDrift(), result.describeFindings(2000));
    }


    /**
     * A value of the wrong type is drift.
     */
    @Test public void testWrongTypeIsDrift()
    {
        Map<String, String> properties = this.goodValues();

        properties.put("value.iterations", "many");

        assertTrue(this.evaluate(properties).hasShapeDrift());
    }


    /**
     * A rule with warning severity is reported but the contract still passes.
     */
    @Test public void testWarningDoesNotFail()
    {
        Map<String, String> properties = this.goodValues();

        properties.put("value.temperature", "44");

        ContractEvaluationResult result = this.evaluate(properties);

        assertEquals(this.count(result, ContractFinding.Kind.WARNING), 1);
        assertFalse(result.hasShapeDrift());
        assertFalse(result.hasValueViolation());
    }


    /**
     * When nothing is known about the asset there is nothing to check - which is not the same as passing,
     * and is not drift either.
     */
    @Test public void testNothingMeasured()
    {
        ContractEvaluationResult result = new ContractEvaluator(new ArrayList<>()).evaluate(contract, SCHEMA_OBJECT);

        assertEquals(result.getCheckCount(), 0);
        assertFalse(result.hasShapeDrift());
        assertFalse(result.hasValueViolation());
        assertTrue(this.count(result, ContractFinding.Kind.NOT_MEASURED) > 0);
    }


    /**
     * A schema object that the contract does not have is not checked.
     */
    @Test public void testUnknownSchemaObject()
    {
        List<ContractMeasurement> measurements = ContractMeasurements.fromResourceProperties(this.goodValues(), "test");

        ContractEvaluationResult result = new ContractEvaluator(measurements).evaluate(contract, "somethingElse");

        assertEquals(result.getCheckCount(), 0);
        assertEquals(result.getFindings().size(), 0);
    }


    /**
     * Names are matched without regard to case, and a field that is only declared (no value) does not hide
     * a measured value.
     */
    @Test public void testNameMatching()
    {
        List<ContractMeasurement> measurements = new ArrayList<>(ContractMeasurements.fromResourceProperties(this.goodValues(), "test"));

        measurements.remove(measurements.stream().filter(measurement -> measurement.name().equals("max_shear")).findFirst().orElseThrow());
        measurements.add(new ContractMeasurement("KPIS.MAX_SHEAR", "12.2", "Pa", null, "test"));
        measurements.add(new ContractMeasurement("kpis.max_shear", null, null, "number", "declared"));

        ContractEvaluationResult result = new ContractEvaluator(measurements).evaluate(contract, SCHEMA_OBJECT);

        assertTrue(result.hasValueViolation(), result.describeFindings(2000));
    }


    /**
     * Numbers are read from numbers and text; anything else is not a number.
     */
    @Test public void testToNumber()
    {
        assertEquals(ContractEvaluator.toNumber("12.0").compareTo(new BigDecimal("12")), 0);
        assertEquals(ContractEvaluator.toNumber(12).compareTo(new BigDecimal("12")), 0);
        assertEquals(ContractEvaluator.toNumber(" 1e3 ").compareTo(new BigDecimal("1000")), 0);
        assertNull(ContractEvaluator.toNumber("twelve"));
        assertNull(ContractEvaluator.toNumber(null));
    }


    /**
     * Measurements are read from the resource properties and declared schema of the survey annotations.
     */
    @Test public void testMeasurements()
    {
        Map<String, String> properties = new HashMap<>();

        properties.put("value.max_shear", "12.2");
        properties.put("unit.max_shear", "Pa");
        properties.put("rowCount", "42");
        properties.put("unit.orphan", "m");

        List<ContractMeasurement> measurements = ContractMeasurements.fromResourceProperties(properties, "annotation");

        assertEquals(measurements.size(), 2);
        assertEquals(measurements.get(0).name(), "rowCount");
        assertNull(measurements.get(0).unit());
        assertEquals(measurements.get(1).name(), "max_shear");
        assertEquals(measurements.get(1).value(), "12.2");
        assertEquals(measurements.get(1).unit(), "Pa");

        assertTrue(ContractMeasurements.fromResourceProperties(null, "annotation").isEmpty());

        List<ContractMeasurement> declared = ContractMeasurements.fromDeclaredSchema("{\"fields\":[{\"name\":\"max_shear\",\"container\":\"kpis\",\"dataType\":\"number\"},{\"name\":\"note\"}]}", "schema");

        assertEquals(declared.size(), 3);
        assertEquals(declared.get(1).name(), "kpis.max_shear");
        assertEquals(declared.get(1).dataType(), "number");
        assertNull(declared.get(1).value());

        assertTrue(ContractMeasurements.fromDeclaredSchema("not json", "schema").isEmpty());
        assertTrue(ContractMeasurements.fromDeclaredSchema("{\"other\":1}", "schema").isEmpty());
        assertTrue(ContractMeasurements.fromDeclaredSchema(null, "schema").isEmpty());
    }


    /**
     * The highest version of a contract is chosen by comparing the numbers in the version, and annotations
     * from a folder's survey are only used when they describe a file in the asset.
     */
    @Test public void testVersionsAndPaths()
    {
        assertTrue(ODCSContractEvaluatorGovernanceActionConnector.compareVersions("1.10.0", "1.9.0") > 0);
        assertTrue(ODCSContractEvaluatorGovernanceActionConnector.compareVersions("2.0", "10.0") < 0);
        assertEquals(ODCSContractEvaluatorGovernanceActionConnector.compareVersions("1.2.0", "1.2.0"), 0);
        assertTrue(ODCSContractEvaluatorGovernanceActionConnector.compareVersions("1.2.1", "1.2") > 0);
        assertTrue(ODCSContractEvaluatorGovernanceActionConnector.compareVersions("1.0", null) > 0);

        assertTrue(ODCSContractEvaluatorGovernanceActionConnector.isBeneath("/data/run7/kpis.json", "/data/run7"));
        assertTrue(ODCSContractEvaluatorGovernanceActionConnector.isBeneath("/data/run7/kpis.json", "/data/run7/kpis.json"));
        assertFalse(ODCSContractEvaluatorGovernanceActionConnector.isBeneath("/data/run70/kpis.json", "/data/run7"));
        assertFalse(ODCSContractEvaluatorGovernanceActionConnector.isBeneath(null, "/data/run7"));
    }
}
