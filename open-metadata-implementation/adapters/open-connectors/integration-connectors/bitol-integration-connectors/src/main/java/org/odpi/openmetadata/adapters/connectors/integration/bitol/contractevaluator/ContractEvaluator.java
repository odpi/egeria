/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

import org.odpi.openmetadata.frameworks.integration.bitol.common.BitolCustomProperty;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContract;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractLogicalTypeOptions;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractQualityRule;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractSchemaObject;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractSchemaProperty;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ContractEvaluator checks what is known about an asset against an Open Data Contract Standard (ODCS)
 * contract.  It works only from the contract and a set of named measurements, so it reads no metadata and
 * opens no data.
 * <p>
 * There are two sorts of failure.  The shape of the data has drifted when a field that the contract
 * requires, or marks as a critical data element, is missing; when a value is not of the contracted type; or
 * when a value is given in a different unit from the contract.  A value breaks the contract when it fails a
 * quality rule, or lies outside the range that the contract gives for its field.  A quality rule of severity
 * warning or info is reported, but does not fail the asset.
 */
public class ContractEvaluator
{
    private static final String VALUE_METRIC    = "value";
    private static final String SEVERITY_INFO   = "info";
    private static final String SEVERITY_WARN   = "warning";

    private static final int MAX_NESTING = 6;

    private final Map<String, ContractMeasurement> measurements = new HashMap<>();


    /**
     * Constructor.
     *
     * @param measurements what is known about the asset (a later measurement replaces an earlier one of the
     *                     same name; names are compared without regard to case)
     */
    public ContractEvaluator(List<ContractMeasurement> measurements)
    {
        if (measurements != null)
        {
            for (ContractMeasurement measurement : measurements)
            {
                if ((measurement != null) && (measurement.name() != null))
                {
                    String              name     = normalize(measurement.name());
                    ContractMeasurement existing = this.measurements.get(name);

                    /*
                     * Knowing that a field is declared does not replace knowing its value.
                     */
                    if ((existing == null) || (measurement.value() != null) || (existing.value() == null))
                    {
                        this.measurements.put(name, measurement);
                    }
                }
            }
        }
    }


    /**
     * Check the asset against a contract.
     *
     * @param contract the contract
     * @param schemaObjectName name of the schema object in the contract that describes the asset, or null
     *                         to check the asset against every schema object
     * @return the findings
     */
    public ContractEvaluationResult evaluate(DataContract contract,
                                             String       schemaObjectName)
    {
        ContractEvaluationResult result = new ContractEvaluationResult();

        if ((contract == null) || (contract.getSchema() == null))
        {
            return result;
        }

        for (DataContractSchemaObject schemaObject : contract.getSchema())
        {
            if ((schemaObject != null) &&
                ((schemaObjectName == null) || (schemaObjectName.equalsIgnoreCase(schemaObject.getName()))))
            {
                this.evaluateSchemaObject(schemaObject, result);
            }
        }

        return result;
    }


    /**
     * Check the asset against one schema object.
     *
     * @param schemaObject schema object from the contract
     * @param result findings
     */
    private void evaluateSchemaObject(DataContractSchemaObject schemaObject,
                                      ContractEvaluationResult result)
    {
        String objectName = schemaObject.getName();

        if (schemaObject.getQuality() != null)
        {
            for (DataContractQualityRule rule : schemaObject.getQuality())
            {
                if (rule != null)
                {
                    this.evaluateRule(rule, objectName, null, objectName, null, result);
                }
            }
        }

        if (schemaObject.getProperties() == null)
        {
            return;
        }

        /*
         * A missing field is only evidence of drift when something is known about the fields of this schema
         * object.  If none of them has been measured, the asset has not been surveyed in a way that shows
         * its fields, and nothing can be said about them.
         */
        boolean fieldsKnown = this.anyPropertyKnown(objectName, null, schemaObject.getProperties(), 1);

        for (DataContractSchemaProperty property : schemaObject.getProperties())
        {
            if (property != null)
            {
                this.evaluateProperty(objectName, null, property, fieldsKnown, 1, result);
            }
        }
    }


    /**
     * Is anything known about any of these properties?
     *
     * @param objectName name of the schema object
     * @param parentPath path of the property that the properties are nested in, or null
     * @param properties properties from the contract
     * @param depth depth of nesting
     * @return boolean
     */
    private boolean anyPropertyKnown(String                           objectName,
                                     String                           parentPath,
                                     List<DataContractSchemaProperty> properties,
                                     int                              depth)
    {
        for (DataContractSchemaProperty property : properties)
        {
            if ((property != null) && (property.getName() != null))
            {
                String path = (parentPath == null) ? property.getName() : parentPath + "." + property.getName();

                if (this.findMeasurement(objectName, path, property.getPhysicalName(), null) != null)
                {
                    return true;
                }

                if ((property.getProperties() != null) && (depth < MAX_NESTING) &&
                    (this.anyPropertyKnown(objectName, path, property.getProperties(), depth + 1)))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Check one property of the contract, and the properties nested in it.
     *
     * @param objectName name of the schema object
     * @param parentPath path of the property that this one is nested in, or null
     * @param property property from the contract
     * @param fieldsKnown is anything known about the fields of the schema object?
     * @param depth depth of nesting
     * @param result findings
     */
    private void evaluateProperty(String                     objectName,
                                  String                     parentPath,
                                  DataContractSchemaProperty property,
                                  boolean                    fieldsKnown,
                                  int                        depth,
                                  ContractEvaluationResult   result)
    {
        if (property.getName() == null)
        {
            return;
        }

        String              path        = (parentPath == null) ? property.getName() : parentPath + "." + property.getName();
        String              subject     = (objectName == null) ? path : objectName + "." + path;
        ContractMeasurement measurement = this.findMeasurement(objectName, path, property.getPhysicalName(), null);
        boolean             isContainer = (property.getProperties() != null) && (! property.getProperties().isEmpty());

        if (measurement == null)
        {
            if ((fieldsKnown) && (! isContainer))
            {
                if (Boolean.TRUE.equals(property.getCriticalDataElement()))
                {
                    result.countCheck();
                    result.addFinding(ContractFinding.Kind.SHAPE_DRIFT, subject, "The critical data element " + path + " is missing.");
                }
                else if (Boolean.TRUE.equals(property.getRequired()))
                {
                    result.countCheck();
                    result.addFinding(ContractFinding.Kind.SHAPE_DRIFT, subject, "The required field " + path + " is missing.");
                }
            }
        }
        else
        {
            result.countCheck();

            String contractUnit = this.getContractUnit(property);
            String typeProblem  = this.getTypeProblem(property.getLogicalType(), measurement);
            boolean unitDiffers = this.unitsDiffer(contractUnit, measurement.unit());

            if (typeProblem != null)
            {
                result.addFinding(ContractFinding.Kind.SHAPE_DRIFT, subject, typeProblem);
            }

            if (unitDiffers)
            {
                result.addFinding(ContractFinding.Kind.SHAPE_DRIFT,
                                  subject,
                                  "The value of " + path + " is in " + measurement.unit() + " where the contract gives " + contractUnit + ".");
            }

            /*
             * A value in the wrong unit, or of the wrong type, cannot be compared with the contract's limits.
             */
            if ((typeProblem == null) && (! unitDiffers) && (measurement.value() != null))
            {
                this.evaluateRange(property.getLogicalTypeOptions(), measurement, path, subject, result);
            }
        }

        if (property.getQuality() != null)
        {
            for (DataContractQualityRule rule : property.getQuality())
            {
                if (rule != null)
                {
                    this.evaluateRule(rule, objectName, path, subject, property.getPhysicalName(), result);
                }
            }
        }

        if ((isContainer) && (depth < MAX_NESTING))
        {
            for (DataContractSchemaProperty nestedProperty : property.getProperties())
            {
                if (nestedProperty != null)
                {
                    this.evaluateProperty(objectName, path, nestedProperty, fieldsKnown, depth + 1, result);
                }
            }
        }
    }


    /**
     * Check a measured value against the range that the contract gives for its field.
     *
     * @param options logical type options from the contract (may be null)
     * @param measurement the measured value
     * @param path path of the property
     * @param subject name to report
     * @param result findings
     */
    private void evaluateRange(DataContractLogicalTypeOptions options,
                               ContractMeasurement            measurement,
                               String                         path,
                               String                         subject,
                               ContractEvaluationResult       result)
    {
        if (options == null)
        {
            return;
        }

        BigDecimal value = toNumber(measurement.value());

        if (value == null)
        {
            return;
        }

        BigDecimal minimum          = toNumber(options.getMinimum());
        BigDecimal maximum          = toNumber(options.getMaximum());
        BigDecimal exclusiveMinimum = toNumber(options.getExclusiveMinimum());
        BigDecimal exclusiveMaximum = toNumber(options.getExclusiveMaximum());

        String problem = null;

        if ((minimum != null) && (value.compareTo(minimum) < 0))
        {
            problem = "is less than the minimum of " + minimum.toPlainString();
        }
        else if ((exclusiveMinimum != null) && (value.compareTo(exclusiveMinimum) <= 0))
        {
            problem = "is not greater than " + exclusiveMinimum.toPlainString();
        }
        else if ((maximum != null) && (value.compareTo(maximum) > 0))
        {
            problem = "is greater than the maximum of " + maximum.toPlainString();
        }
        else if ((exclusiveMaximum != null) && (value.compareTo(exclusiveMaximum) >= 0))
        {
            problem = "is not less than " + exclusiveMaximum.toPlainString();
        }

        if (problem != null)
        {
            result.addFinding(ContractFinding.Kind.VALUE_VIOLATION,
                              subject,
                              "The value of " + path + ", " + describeValue(measurement) + ", " + problem + ".");
        }
    }


    /**
     * Check a quality rule.  A rule with no metric, or the metric "value", tests the value of the property it
     * is attached to.  Any other metric names a measurement of the property (or of the schema object).
     *
     * @param rule quality rule from the contract
     * @param objectName name of the schema object
     * @param path path of the property that the rule is attached to, or null for a rule on the schema object
     * @param subject name to report
     * @param physicalName physical name of the property, or null
     * @param result findings
     */
    private void evaluateRule(DataContractQualityRule  rule,
                              String                   objectName,
                              String                   path,
                              String                   subject,
                              String                   physicalName,
                              ContractEvaluationResult result)
    {
        String operator = this.getOperator(rule);

        if (operator == null)
        {
            /*
             * The rule is a description, a query for a quality engine or an engine-specific check.  It has
             * nothing to compare a measurement with.
             */
            return;
        }

        String metric   = ((rule.getMetric() == null) || (rule.getMetric().isBlank())) ? rule.getRule() : rule.getMetric();
        String ruleName = this.getRuleName(rule, metric, operator);

        ContractMeasurement measurement;

        if ((metric == null) || (metric.isBlank()) || (VALUE_METRIC.equalsIgnoreCase(metric)))
        {
            measurement = (path == null) ? null : this.findMeasurement(objectName, path, physicalName, null);
        }
        else
        {
            measurement = this.findMeasurement(objectName, path, physicalName, metric);
        }

        if ((measurement == null) || (measurement.value() == null))
        {
            result.addFinding(ContractFinding.Kind.NOT_MEASURED, subject, "Nothing is known that the rule " + ruleName + " can be checked against.");
            return;
        }

        result.countCheck();

        if (this.unitsDiffer(rule.getUnit(), measurement.unit()))
        {
            result.addFinding(ContractFinding.Kind.SHAPE_DRIFT,
                              subject,
                              "The rule " + ruleName + " is in " + rule.getUnit() + " but the value, " + describeValue(measurement) + ", is in " + measurement.unit() + ".");
            return;
        }

        Boolean passed = this.compare(rule, measurement.value());

        if (passed == null)
        {
            result.addFinding(ContractFinding.Kind.SHAPE_DRIFT,
                              subject,
                              "The rule " + ruleName + " needs a number but the value is " + describeValue(measurement) + ".");
        }
        else if (! passed)
        {
            ContractFinding.Kind kind = ContractFinding.Kind.VALUE_VIOLATION;

            if (SEVERITY_WARN.equalsIgnoreCase(rule.getSeverity()))
            {
                kind = ContractFinding.Kind.WARNING;
            }
            else if (SEVERITY_INFO.equalsIgnoreCase(rule.getSeverity()))
            {
                kind = ContractFinding.Kind.INFORMATION;
            }

            result.addFinding(kind, subject, "The value " + describeValue(measurement) + " fails the rule " + ruleName + ".");
        }
    }


    /**
     * Return the name of the comparison that a rule makes, or null if it makes none.
     *
     * @param rule quality rule
     * @return operator name
     */
    private String getOperator(DataContractQualityRule rule)
    {
        if (rule.getMustBe() != null)                 { return "mustBe"; }
        if (rule.getMustNotBe() != null)              { return "mustNotBe"; }
        if (rule.getMustBeGreaterThan() != null)      { return "mustBeGreaterThan"; }
        if (rule.getMustBeGreaterOrEqualTo() != null) { return "mustBeGreaterOrEqualTo"; }
        if (rule.getMustBeLessThan() != null)         { return "mustBeLessThan"; }
        if (rule.getMustBeLessOrEqualTo() != null)    { return "mustBeLessOrEqualTo"; }
        if (rule.getMustBeBetween() != null)          { return "mustBeBetween"; }
        if (rule.getMustNotBeBetween() != null)       { return "mustNotBeBetween"; }

        return null;
    }


    /**
     * Describe a rule for a finding.
     *
     * @param rule quality rule
     * @param metric metric that the rule tests, or null
     * @param operator comparison that the rule makes
     * @return text
     */
    private String getRuleName(DataContractQualityRule rule,
                               String                  metric,
                               String                  operator)
    {
        Object threshold = switch (operator)
        {
            case "mustBe"                 -> rule.getMustBe();
            case "mustNotBe"              -> rule.getMustNotBe();
            case "mustBeGreaterThan"      -> rule.getMustBeGreaterThan();
            case "mustBeGreaterOrEqualTo" -> rule.getMustBeGreaterOrEqualTo();
            case "mustBeLessThan"         -> rule.getMustBeLessThan();
            case "mustBeLessOrEqualTo"    -> rule.getMustBeLessOrEqualTo();
            case "mustBeBetween"          -> rule.getMustBeBetween();
            default                       -> rule.getMustNotBeBetween();
        };

        StringBuilder name = new StringBuilder();

        if (rule.getName() != null)
        {
            name.append(rule.getName()).append(" (");
        }

        if ((metric != null) && (! metric.isBlank()))
        {
            name.append(metric).append(" ");
        }

        name.append(operator).append(" ").append(threshold);

        if (rule.getUnit() != null)
        {
            name.append(" ").append(rule.getUnit());
        }

        if (rule.getName() != null)
        {
            name.append(")");
        }

        return name.toString();
    }


    /**
     * Compare a measured value with the thresholds of a rule.
     *
     * @param rule quality rule
     * @param measuredValue the measured value
     * @return true if the value passes, false if it fails, null if the rule needs a number and the value is not one
     */
    private Boolean compare(DataContractQualityRule rule,
                            String                  measuredValue)
    {
        BigDecimal value = toNumber(measuredValue);

        if (rule.getMustBe() != null)
        {
            return this.isEqual(rule.getMustBe(), measuredValue, value);
        }

        if (rule.getMustNotBe() != null)
        {
            return ! this.isEqual(rule.getMustNotBe(), measuredValue, value);
        }

        if (value == null)
        {
            return null;
        }

        if (rule.getMustBeGreaterThan() != null)
        {
            return value.compareTo(toNumber(rule.getMustBeGreaterThan())) > 0;
        }

        if (rule.getMustBeGreaterOrEqualTo() != null)
        {
            return value.compareTo(toNumber(rule.getMustBeGreaterOrEqualTo())) >= 0;
        }

        if (rule.getMustBeLessThan() != null)
        {
            return value.compareTo(toNumber(rule.getMustBeLessThan())) < 0;
        }

        if (rule.getMustBeLessOrEqualTo() != null)
        {
            return value.compareTo(toNumber(rule.getMustBeLessOrEqualTo())) <= 0;
        }

        List<Number> bounds  = (rule.getMustBeBetween() != null) ? rule.getMustBeBetween() : rule.getMustNotBeBetween();
        List<BigDecimal> limits = new ArrayList<>();

        if (bounds != null)
        {
            for (Number bound : bounds)
            {
                if (toNumber(bound) != null)
                {
                    limits.add(toNumber(bound));
                }
            }
        }

        if (limits.size() < 2)
        {
            /*
             * The rule does not give two bounds, so there is nothing to fail.
             */
            return true;
        }

        boolean between = (value.compareTo(limits.get(0)) >= 0) && (value.compareTo(limits.get(1)) <= 0);

        return (rule.getMustBeBetween() != null) == between;
    }


    /**
     * Is the measured value equal to a threshold?  Numbers are compared as numbers, anything else as text.
     *
     * @param threshold threshold from the rule
     * @param measuredValue the measured value as text
     * @param measuredNumber the measured value as a number, or null if it is not one
     * @return boolean
     */
    private boolean isEqual(Object     threshold,
                            String     measuredValue,
                            BigDecimal measuredNumber)
    {
        BigDecimal thresholdNumber = toNumber(threshold);

        if ((thresholdNumber != null) && (measuredNumber != null))
        {
            return thresholdNumber.compareTo(measuredNumber) == 0;
        }

        return threshold.toString().trim().equalsIgnoreCase(measuredValue.trim());
    }


    /**
     * Return the unit that the contract gives for a property: the unit custom property, or the unit of the
     * first quality rule that tests the property's own value.
     *
     * @param property property from the contract
     * @return unit or null
     */
    private String getContractUnit(DataContractSchemaProperty property)
    {
        if (property.getCustomProperties() != null)
        {
            for (BitolCustomProperty customProperty : property.getCustomProperties())
            {
                if ((customProperty != null) && (customProperty.getValue() != null) &&
                    (("unit".equalsIgnoreCase(customProperty.getProperty())) || ("units".equalsIgnoreCase(customProperty.getProperty()))))
                {
                    return customProperty.getValue().toString();
                }
            }
        }

        if (property.getQuality() != null)
        {
            for (DataContractQualityRule rule : property.getQuality())
            {
                if ((rule != null) && (rule.getUnit() != null) && (! rule.getUnit().isBlank()))
                {
                    String metric = ((rule.getMetric() == null) || (rule.getMetric().isBlank())) ? rule.getRule() : rule.getMetric();

                    if ((metric == null) || (metric.isBlank()) || (VALUE_METRIC.equalsIgnoreCase(metric)))
                    {
                        return rule.getUnit();
                    }
                }
            }
        }

        return null;
    }


    /**
     * Do two units differ?  Units are compared exactly, because the case of an SI prefix matters (mPa is not
     * MPa).  If either unit is not known, nothing can be said.
     *
     * @param contractUnit unit from the contract
     * @param measuredUnit unit of the measurement
     * @return boolean
     */
    private boolean unitsDiffer(String contractUnit,
                                String measuredUnit)
    {
        if ((contractUnit == null) || (measuredUnit == null) || (contractUnit.isBlank()) || (measuredUnit.isBlank()))
        {
            return false;
        }

        return ! contractUnit.trim().equals(measuredUnit.trim());
    }


    /**
     * Describe how a measurement differs from the logical type that the contract gives, or return null if
     * it does not.
     *
     * @param logicalType logical type from the contract
     * @param measurement the measurement
     * @return description of the difference or null
     */
    private String getTypeProblem(String              logicalType,
                                  ContractMeasurement measurement)
    {
        if (logicalType == null)
        {
            return null;
        }

        String contractType = typeFamily(logicalType);
        String value        = measurement.value();

        if (contractType == null)
        {
            return null;
        }

        if (value != null)
        {
            boolean matches = switch (contractType)
            {
                case "number"  -> toNumber(value) != null;
                case "integer" -> (toNumber(value) != null) && (toNumber(value).stripTrailingZeros().scale() <= 0);
                case "boolean" -> ("true".equalsIgnoreCase(value.trim())) || ("false".equalsIgnoreCase(value.trim()));
                default        -> true;
            };

            if (! matches)
            {
                return "The value of " + measurement.name() + ", " + value + ", is not of the contracted type " + logicalType + ".";
            }

            return null;
        }

        String measuredType = typeFamily(measurement.dataType());

        if ((measuredType != null) && (! measuredType.equals(contractType)) &&
            (! ((contractType.equals("number")) && (measuredType.equals("integer")))))
        {
            return "The field " + measurement.name() + " is declared as " + measurement.dataType() + " where the contract gives " + logicalType + ".";
        }

        return null;
    }


    /**
     * Return the family of a type name, or null if it is not one that can be compared.
     *
     * @param typeName name of a type
     * @return number, integer, boolean, string or null
     */
    private static String typeFamily(String typeName)
    {
        if (typeName == null)
        {
            return null;
        }

        return switch (typeName.trim().toLowerCase())
        {
            case "number", "double", "float", "decimal", "real", "float32", "float64" -> "number";
            case "integer", "int", "long", "bigint", "smallint", "int32", "int64"     -> "integer";
            case "boolean", "bool"                                                    -> "boolean";
            case "string", "text", "varchar", "char"                                  -> "string";
            default                                                                   -> null;
        };
    }


    /**
     * Find what is known about a property, or about a metric of a property or schema object.  The names
     * tried are the most specific first: with the schema object's name, then without it, then the physical
     * name.
     *
     * @param objectName name of the schema object (may be null)
     * @param path path of the property (null for the schema object itself)
     * @param physicalName physical name of the property (may be null)
     * @param metric name of the metric, or null for the property's own value
     * @return measurement or null
     */
    private ContractMeasurement findMeasurement(String objectName,
                                                String path,
                                                String physicalName,
                                                String metric)
    {
        List<String> names = new ArrayList<>();

        if (path != null)
        {
            if (objectName != null)
            {
                names.add(join(objectName + "." + path, metric));
            }

            names.add(join(path, metric));

            if (path.contains("."))
            {
                names.add(join(path.substring(path.lastIndexOf('.') + 1), metric));
            }

            if (physicalName != null)
            {
                names.add(join(physicalName, metric));
            }
        }
        else if (metric != null)
        {
            if (objectName != null)
            {
                names.add(join(objectName, metric));
            }

            names.add(metric);
        }

        for (String name : names)
        {
            ContractMeasurement measurement = measurements.get(normalize(name));

            if (measurement != null)
            {
                return measurement;
            }
        }

        return null;
    }


    /**
     * Add a metric to a name.
     *
     * @param name name of a property or schema object
     * @param metric name of the metric or null
     * @return name
     */
    private static String join(String name,
                               String metric)
    {
        return (metric == null) ? name : name + "." + metric;
    }


    /**
     * Names are compared without regard to case.
     *
     * @param name name
     * @return name to use as a key
     */
    private static String normalize(String name)
    {
        return name.trim().toLowerCase();
    }


    /**
     * Describe a measured value with its unit.
     *
     * @param measurement measurement
     * @return text
     */
    private static String describeValue(ContractMeasurement measurement)
    {
        return (measurement.unit() == null) ? measurement.value() : measurement.value() + " " + measurement.unit();
    }


    /**
     * Read a number.
     *
     * @param value number, or text holding a number
     * @return number, or null if the value is not one
     */
    static BigDecimal toNumber(Object value)
    {
        if (value == null)
        {
            return null;
        }

        try
        {
            return new BigDecimal(value.toString().trim());
        }
        catch (NumberFormatException notNumber)
        {
            return null;
        }
    }
}
