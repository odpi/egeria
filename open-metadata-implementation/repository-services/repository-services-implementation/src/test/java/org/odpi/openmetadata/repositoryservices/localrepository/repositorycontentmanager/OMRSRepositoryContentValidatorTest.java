/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.repositoryservices.localrepository.repositorycontentmanager;

import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.PrimitivePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyCondition;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.ArrayPropertyValue;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.ComponentDevelopmentStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.AttributeTypeDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.EntityDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.EnumDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.PrimitiveDefCategory;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefCategory;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.PropertyErrorException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceAuditHeader;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.ClassificationCondition;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications;
import org.mockito.Mockito;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;


/**
 * Validate the property matching used to push search criteria down into a repository.
 */
public class OMRSRepositoryContentValidatorTest
{
    private static final String testGUID = "0e2f1e0b-6b1a-4b0e-9a4d-9f2a5e0f1c33";


    /**
     * The validator requires a content manager, but property matching does not consult it.
     *
     * @return validator to test
     */
    private OMRSRepositoryContentValidator createValidator()
    {
        return new OMRSRepositoryContentValidator(new OMRSRepositoryContentManager("testUserId", null));
    }


    /**
     * Build the effectivity window that RepositoryHandler pushes into findRelationships():
     * each bound is a condition that only groups a nested "unset OR compares" pair.
     *
     * @param effectiveTime moment of interest
     * @return search properties
     */
    private SearchProperties getEffectivitySearchProperties(Date effectiveTime)
    {
        List<PropertyCondition> conditions = new ArrayList<>();

        conditions.add(this.getEffectivityBound("effectiveFromTime", PropertyComparisonOperator.LTE, effectiveTime));
        conditions.add(this.getEffectivityBound("effectiveToTime", PropertyComparisonOperator.GT, effectiveTime));

        SearchProperties searchProperties = new SearchProperties();

        searchProperties.setConditions(conditions);
        searchProperties.setMatchCriteria(MatchCriteria.ALL);

        return searchProperties;
    }


    private PropertyCondition getEffectivityBound(String                     propertyName,
                                                  PropertyComparisonOperator operator,
                                                  Date                       effectiveTime)
    {
        PropertyCondition unset = new PropertyCondition();

        unset.setProperty(propertyName);
        unset.setOperator(PropertyComparisonOperator.IS_NULL);

        PrimitivePropertyValue dateValue = new PrimitivePropertyValue();

        dateValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_DATE);
        dateValue.setPrimitiveValue(effectiveTime.getTime());

        PropertyCondition compared = new PropertyCondition();

        compared.setProperty(propertyName);
        compared.setOperator(operator);
        compared.setValue(dateValue);

        List<PropertyCondition> eitherWay = new ArrayList<>();

        eitherWay.add(unset);
        eitherWay.add(compared);

        SearchProperties nested = new SearchProperties();

        nested.setConditions(eitherWay);
        nested.setMatchCriteria(MatchCriteria.ANY);

        PropertyCondition bound = new PropertyCondition();

        bound.setNestedConditions(nested);

        return bound;
    }


    /**
     * A relationship with no properties of its own - such as ResourceConnection - must survive the
     * effectivity window when its effectivity dates are unset.  The nesting-only conditions carry no
     * property, operator or value at their own level, so they must contribute only their nested result.
     *
     * @throws InvalidParameterException unexpected
     */
    @Test
    public void testEffectivityMatchesInstanceWithNoProperties() throws InvalidParameterException
    {
        OMRSRepositoryContentValidator validator = createValidator();

        Relationship relationship = new Relationship();

        assertTrue(validator.verifyMatchingInstancePropertyValues(this.getEffectivitySearchProperties(new Date()),
                                                                  testGUID,
                                                                  relationship,
                                                                  null),
                   "an instance with no properties was excluded by the effectivity window");
    }


    /**
     * The same window must continue to match an instance that does have properties.
     *
     * @throws InvalidParameterException unexpected
     */
    @Test
    public void testEffectivityMatchesInstanceWithProperties() throws InvalidParameterException
    {
        OMRSRepositoryContentValidator validator = createValidator();

        Relationship relationship = new Relationship();

        PrimitivePropertyValue propertyValue = new PrimitivePropertyValue();

        propertyValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING);
        propertyValue.setPrimitiveValue("move-file");

        InstanceProperties instanceProperties = new InstanceProperties();

        instanceProperties.setProperty("requestType", propertyValue);

        assertTrue(validator.verifyMatchingInstancePropertyValues(this.getEffectivitySearchProperties(new Date()),
                                                                  testGUID,
                                                                  relationship,
                                                                  instanceProperties),
                   "an instance with properties was excluded by the effectivity window");
    }


    /**
     * An instance whose effectivity has expired must still be excluded.
     *
     * @throws InvalidParameterException unexpected
     */
    @Test
    public void testEffectivityExcludesExpiredInstance() throws InvalidParameterException
    {
        OMRSRepositoryContentValidator validator = createValidator();

        Relationship relationship = new Relationship();

        InstanceProperties instanceProperties = new InstanceProperties();

        instanceProperties.setEffectiveToTime(new Date(System.currentTimeMillis() - 100000L));

        assertTrue(! validator.verifyMatchingInstancePropertyValues(this.getEffectivitySearchProperties(new Date()),
                                                                    testGUID,
                                                                    relationship,
                                                                    instanceProperties),
                   "an expired instance was included by the effectivity window");
    }


    /**
     * Return a minimal entity type to validate against.
     *
     * @return type definition
     */
    private EntityDef getTestTypeDef()
    {
        EntityDef entityDef = new EntityDef();

        entityDef.setGUID("6f0a4a4c-6a20-4a9f-8c2f-1a3fbb3b0d21");
        entityDef.setName("TestType");
        entityDef.setCategory(TypeDefCategory.ENTITY_DEF);

        return entityDef;
    }


    /**
     * Return a string property value.
     *
     * @param value the string
     * @return property value
     */
    private PrimitivePropertyValue getStringValue(String value)
    {
        PrimitivePropertyValue propertyValue = new PrimitivePropertyValue();

        propertyValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING);
        propertyValue.setPrimitiveValue(value);

        return propertyValue;
    }


    /**
     * A null character cannot be stored by any repository, so it has to be refused before the store is
     * asked - otherwise the same request succeeds or fails depending on which repository is deployed.
     */
    @Test
    public void testNullCharacterInPropertyIsRejected()
    {
        InstanceProperties instanceProperties = new InstanceProperties();

        instanceProperties.setProperty("displayName", this.getStringValue("Coco Pharmaceuticals " + (char) 0 + " Database"));

        PropertyErrorException error = expectThrows(PropertyErrorException.class,
                                                    () -> createValidator().validatePropertiesForType("testSource",
                                                                                                      "properties",
                                                                                                      this.getTestTypeDef(),
                                                                                                      instanceProperties,
                                                                                                      "testMethod"));

        assertTrue(error.getReportedErrorMessage().contains("OMRS-REPOSITORY-400-084"),
                   "the rejection should name the null character rule.  Actual: " + error.getReportedErrorMessage());
        assertTrue(error.getReportedErrorMessage().contains("displayName"),
                   "the rejection should name the offending property.  Actual: " + error.getReportedErrorMessage());
    }


    /**
     * A null character nested inside an array is no more storable than one at the top level.
     */
    @Test
    public void testNullCharacterInsideAnArrayIsRejected()
    {
        ArrayPropertyValue arrayPropertyValue = new ArrayPropertyValue();

        arrayPropertyValue.setArrayCount(1);
        arrayPropertyValue.setArrayValue(0, this.getStringValue("zero " + (char) 0 + " byte"));

        InstanceProperties instanceProperties = new InstanceProperties();

        instanceProperties.setProperty("aliases", arrayPropertyValue);

        PropertyErrorException error = expectThrows(PropertyErrorException.class,
                                                    () -> createValidator().validatePropertiesForType("testSource",
                                                                                                      "properties",
                                                                                                      this.getTestTypeDef(),
                                                                                                      instanceProperties,
                                                                                                      "testMethod"));

        assertTrue(error.getReportedErrorMessage().contains("OMRS-REPOSITORY-400-084"),
                   "a nested null character should be refused too.  Actual: " + error.getReportedErrorMessage());
    }


    /**
     * Ordinary text - including the awkward but perfectly storable characters that the rest of the special
     * character testing is about - must not be caught by the null character rule.
     * <br>
     * The stub type here declares no attributes, so this value is refused for not belonging to the type.
     * That is a different rule and the point of the assertion: whatever this validator objects to, it is
     * not the content of the string.
     */
    @Test
    public void testOrdinaryTextIsNotCaughtByTheNullCharacterRule()
    {
        InstanceProperties instanceProperties = new InstanceProperties();

        instanceProperties.setProperty("displayName", this.getStringValue("Coco Pharmaceutical's \"data_lake\" 100% \\ done"));

        PropertyErrorException error = expectThrows(PropertyErrorException.class,
                                                    () -> createValidator().validatePropertiesForType("testSource",
                                                                                                      "properties",
                                                                                                      this.getTestTypeDef(),
                                                                                                      instanceProperties,
                                                                                                      "testMethod"));

        assertTrue((! error.getReportedErrorMessage().contains("OMRS-REPOSITORY-400-084")),
                   "ordinary text was rejected as containing a null character.  Actual: " + error.getReportedErrorMessage());
    }


    /**
     * Retrieving an attribute type by its identifiers must look it up by GUID and name.  The validator used to pass
     * the GUID parameter's name as the GUID and the GUID as the name, so every deleteAttributeTypeDef (and
     * reIdentifyAttributeTypeDef) failed with "unknown TypeDef" for an enum the server listed.  This test uses a real
     * content manager - the metadata collection tests mock the validator, so they never reached this code.
     *
     * @throws Exception unexpected
     */
    @Test
    public void testAttributeTypeDefRetrievedByItsIdentifiers() throws Exception
    {
        AuditLog                     auditLog       = new AuditLog(null, 1, ComponentDevelopmentStatus.IN_DEVELOPMENT, null, null, null);
        OMRSRepositoryContentManager contentManager = new OMRSRepositoryContentManager("testUserId", auditLog);
        EnumDef                      enumDef        = new EnumDef();

        enumDef.setGUID("118441be-6e03-4442-96c6-e431f75fcb3f");
        enumDef.setName("CuisineType");
        enumDef.setVersion(1);
        enumDef.setVersionName("1.0");

        contentManager.addAttributeTypeDef("unittest", enumDef);

        OMRSRepositoryContentValidator validator = new OMRSRepositoryContentValidator(contentManager);

        AttributeTypeDef retrieved = validator.getValidAttributeTypeDefFromIds("unittest",
                                                                               "obsoleteTypeDefGUID",
                                                                               "obsoleteTypeDefName",
                                                                               enumDef.getGUID(),
                                                                               enumDef.getName(),
                                                                               "deleteAttributeTypeDef");

        assertSame(retrieved, contentManager.getAttributeTypeDef("unittest", enumDef.getGUID(), "test"));
        assertEquals(retrieved.getName(), "CuisineType");

        /*
         * A name that does not belong to the GUID is still rejected.
         */
        expectThrows(InvalidParameterException.class,
                     () -> validator.getValidAttributeTypeDefFromIds("unittest",
                                                                     "obsoleteTypeDefGUID",
                                                                     "obsoleteTypeDefName",
                                                                     enumDef.getGUID(),
                                                                     "SomeOtherEnum",
                                                                     "deleteAttributeTypeDef"));
    }


    /**
     * IN matches a single-valued property equal to one of the listed values, and an array property sharing any
     * value with the list.  NONE of an IN is the "shares no value" test used to filter elements by zone.
     *
     * @throws InvalidParameterException unexpected
     */
    @Test
    public void testInMatchesValuesAndArrays() throws InvalidParameterException
    {
        OMRSRepositoryContentValidator validator = createValidator();
        Relationship                   instance  = new Relationship();
        InstanceProperties             properties = new InstanceProperties();

        properties.setProperty("name", this.getString("b"));
        properties.setProperty("zones", this.getStringArray("x", "y"));

        assertTrue(validator.verifyMatchingInstancePropertyValues(this.getInSearch(MatchCriteria.ALL, "name", "a", "b"), testGUID, instance, properties));
        assertTrue(! validator.verifyMatchingInstancePropertyValues(this.getInSearch(MatchCriteria.ALL, "name", "a", "c"), testGUID, instance, properties));
        assertTrue(validator.verifyMatchingInstancePropertyValues(this.getInSearch(MatchCriteria.ALL, "zones", "q", "y"), testGUID, instance, properties));
        assertTrue(! validator.verifyMatchingInstancePropertyValues(this.getInSearch(MatchCriteria.ALL, "zones", "q", "r"), testGUID, instance, properties));
        assertTrue(validator.verifyMatchingInstancePropertyValues(this.getInSearch(MatchCriteria.NONE, "zones", "q", "r"), testGUID, instance, properties));
        assertTrue(! validator.verifyMatchingInstancePropertyValues(this.getInSearch(MatchCriteria.ALL, "zones"), testGUID, instance, properties));
        assertTrue(! validator.verifyMatchingInstancePropertyValues(this.getInSearch(MatchCriteria.ALL, "missing", "x"), testGUID, instance, properties));
    }


    /**
     * IN needs a list of values.
     */
    @Test
    public void testInRequiresList()
    {
        OMRSRepositoryContentValidator validator = createValidator();
        SearchProperties               search    = new SearchProperties();
        PropertyCondition              condition = new PropertyCondition();

        condition.setProperty("name");
        condition.setOperator(PropertyComparisonOperator.IN);
        condition.setValue(this.getString("a"));
        search.setConditions(List.of(condition));
        search.setMatchCriteria(MatchCriteria.ALL);

        expectThrows(InvalidParameterException.class, () -> validator.validateSearchProperties("test", "search", search, "test"));
    }


    /**
     * Every string-matching operator needs a single primitive value.  CASE_INSENSITIVE_NOT_LIKE was missing from
     * the check, so a list was accepted and only failed (or silently matched nothing) when the search ran.
     *
     * @throws InvalidParameterException unexpected
     */
    @Test
    public void testStringOperatorsRequirePrimitive() throws InvalidParameterException
    {
        OMRSRepositoryContentValidator validator = createValidator();

        for (PropertyComparisonOperator operator : List.of(PropertyComparisonOperator.LIKE,
                                                           PropertyComparisonOperator.NOT_LIKE,
                                                           PropertyComparisonOperator.CASE_INSENSITIVE_LIKE,
                                                           PropertyComparisonOperator.CASE_INSENSITIVE_NOT_LIKE,
                                                           PropertyComparisonOperator.STARTS_WITH,
                                                           PropertyComparisonOperator.CASE_INSENSITIVE_STARTS_WITH,
                                                           PropertyComparisonOperator.ENDS_WITH,
                                                           PropertyComparisonOperator.CASE_INSENSITIVE_ENDS_WITH,
                                                           PropertyComparisonOperator.CASE_INSENSITIVE_EQ))
        {
            SearchProperties  search    = new SearchProperties();
            PropertyCondition condition = new PropertyCondition();

            condition.setProperty("name");
            condition.setOperator(operator);
            condition.setValue(this.getStringArray("a", "b"));
            search.setConditions(List.of(condition));
            search.setMatchCriteria(MatchCriteria.ALL);

            expectThrows(InvalidParameterException.class, () -> validator.validateSearchProperties("test", "search", search, "test"));

            condition.setValue(this.getString("a"));
            validator.validateSearchProperties("test", "search", search, "test");
        }
    }


    private SearchProperties getInSearch(MatchCriteria matchCriteria, String propertyName, String... values)
    {
        SearchProperties  search    = new SearchProperties();
        PropertyCondition condition = new PropertyCondition();

        condition.setProperty(propertyName);
        condition.setOperator(PropertyComparisonOperator.IN);
        condition.setValue(this.getStringArray(values));
        search.setConditions(List.of(condition));
        search.setMatchCriteria(matchCriteria);

        return search;
    }


    private PrimitivePropertyValue getString(String value)
    {
        PrimitivePropertyValue propertyValue = new PrimitivePropertyValue();

        propertyValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING);
        propertyValue.setPrimitiveValue(value);

        return propertyValue;
    }


    private ArrayPropertyValue getStringArray(String... values)
    {
        ArrayPropertyValue arrayValue = new ArrayPropertyValue();
        InstanceProperties elements   = new InstanceProperties();

        for (int i = 0; i < values.length; i++)
        {
            elements.setProperty(Integer.toString(i), this.getString(values[i]));
        }

        arrayValue.setArrayCount(values.length);
        arrayValue.setArrayValues(elements);

        return arrayValue;
    }


    /**
     * The conditions are tested on the overriding classification if the entity has it, whatever order the classifications are in.  The
     * other classification is then ignored.
     *
     * @throws InvalidParameterException unexpected
     */
    @Test
    public void testOverridingClassification() throws InvalidParameterException
    {
        OMRSRepositoryContentValidator validator = Mockito.spy(createValidator());

        Mockito.doAnswer(invocation -> invocation.getArgument(2).equals(((Classification)invocation.getArgument(1)).getName()))
               .when(validator).isATypeOf(any(), any(InstanceAuditHeader.class), any(), any());

        PropertyCondition hasZones = new PropertyCondition();

        hasZones.setProperty("zoneMembership");
        hasZones.setOperator(PropertyComparisonOperator.NOT_NULL);

        SearchProperties matchProperties = new SearchProperties();

        matchProperties.setConditions(List.of(hasZones));

        ClassificationCondition condition = new ClassificationCondition();

        condition.setName("Anchors");
        condition.setOverridingClassification("ZoneMembership");
        condition.setMatchProperties(matchProperties);

        SearchClassifications searchClassifications = new SearchClassifications();

        searchClassifications.setConditions(List.of(condition));

        Classification anchorsWithZones    = this.getClassification("Anchors", true);
        Classification anchorsWithoutZones = this.getClassification("Anchors", false);
        Classification ownZones            = this.getClassification("ZoneMembership", true);
        Classification noOwnZones          = this.getClassification("ZoneMembership", false);

        assertTrue(this.matches(validator, searchClassifications, anchorsWithZones));
        assertFalse(this.matches(validator, searchClassifications, anchorsWithoutZones));
        assertTrue(this.matches(validator, searchClassifications, anchorsWithoutZones, ownZones));
        assertTrue(this.matches(validator, searchClassifications, ownZones, anchorsWithoutZones));
        assertFalse(this.matches(validator, searchClassifications, anchorsWithZones, noOwnZones));
        assertFalse(this.matches(validator, searchClassifications, noOwnZones, anchorsWithZones));
    }


    private boolean matches(OMRSRepositoryContentValidator validator,
                            SearchClassifications          searchClassifications,
                            Classification...              classifications) throws InvalidParameterException
    {
        EntityDetail entity = new EntityDetail();

        entity.setClassifications(List.of(classifications));

        return validator.verifyMatchingClassifications("test", searchClassifications, entity);
    }


    private Classification getClassification(String  name,
                                             boolean hasZones)
    {
        Classification     classification = new Classification();
        InstanceProperties properties     = new InstanceProperties();

        if (hasZones)
        {
            PrimitivePropertyValue value = new PrimitivePropertyValue();

            value.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING);
            value.setPrimitiveValue("zone");
            properties.setProperty("zoneMembership", value);
        }

        classification.setName(name);
        classification.setProperties(properties);

        return classification;
    }
}
