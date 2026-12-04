/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.governancecontext;

import org.mockito.ArgumentCaptor;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertTrue;

/**
 * The builder is driven over a mocked metadata store.  The mock returns one page of related elements and
 * then null - the end of the results - so a paging loop that ignored the contract would never finish.
 */
public class GovernanceContextBundleBuilderTest
{
    private static final String USER_ID    = "testUser";
    private static final String ASSET_GUID = "asset-guid";
    private static final Date   AS_OF_TIME = new Date(1796292930000L);

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private OpenMetadataClient             openMetadataClient;
    private GovernanceContextBundleBuilder builder;


    @BeforeMethod
    public void setUp() throws Exception
    {
        openMetadataClient = mock(OpenMetadataClient.class);
        builder            = new GovernanceContextBundleBuilder(openMetadataClient);

        /*
         * Any relationship that a test has not set up has no related elements.
         */
        when(openMetadataClient.getRelatedMetadataElements(anyString(), anyString(), anyInt(), anyString(), any(QueryOptions.class))).thenReturn(null);
    }


    private OpenMetadataElement getElement(String guid, String typeName, String qualifiedName, AttachedClassification... classifications)
    {
        OpenMetadataElement element = new OpenMetadataElement();
        ElementType         type    = new ElementType();

        type.setTypeName(typeName);
        element.setElementGUID(guid);
        element.setType(type);
        element.setElementProperties(propertyHelper.addStringProperty(null, OpenMetadataProperty.QUALIFIED_NAME.name, qualifiedName));

        if (classifications.length > 0)
        {
            element.setClassifications(new ArrayList<>(Arrays.asList(classifications)));
        }

        return element;
    }


    private AttachedClassification getClassification(String name, ElementProperties properties)
    {
        AttachedClassification classification = new AttachedClassification();

        classification.setClassificationName(name);
        classification.setClassificationProperties(properties);

        return classification;
    }


    private RelatedMetadataElement getRelatedElement(String relationshipGUID, OpenMetadataElement element)
    {
        RelatedMetadataElement relatedElement = new RelatedMetadataElement();

        relatedElement.setRelationshipGUID(relationshipGUID);
        relatedElement.setElement(element);

        return relatedElement;
    }


    private void setRelatedElements(String elementGUID, int startingAtEnd, String relationshipTypeName, RelatedMetadataElement... relatedElements) throws Exception
    {
        RelatedMetadataElementList page = new RelatedMetadataElementList();

        page.setElementList(new ArrayList<>(Arrays.asList(relatedElements)));

        when(openMetadataClient.getRelatedMetadataElements(eq(USER_ID), eq(elementGUID), eq(startingAtEnd), eq(relationshipTypeName), any(QueryOptions.class)))
                .thenAnswer(invocation -> (((QueryOptions) invocation.getArgument(4)).getStartFrom() == 0) ? page : null);
    }


    private void setAsset(AttachedClassification... classifications) throws Exception
    {
        when(openMetadataClient.getMetadataElementByGUID(eq(USER_ID), eq(ASSET_GUID), any(GetOptions.class)))
                .thenReturn(getElement(ASSET_GUID, "CSVFile", "File::results.csv", classifications));
    }


    @Test
    public void bundleHoldsIdentityGovernanceClassificationsAndGovernanceRelationships() throws Exception
    {
        setAsset(getClassification(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                   propertyHelper.addStringArrayProperty(null, "zoneMembership", List.of("quarantine"))),
                 getClassification(OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION.typeName,
                                   propertyHelper.addIntProperty(null, "levelIdentifier", 3)),
                 getClassification(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName,
                                   propertyHelper.addStringProperty(null, "anchorGUID", ASSET_GUID)));

        setRelatedElements(ASSET_GUID, 1, OpenMetadataType.SEMANTIC_ASSIGNMENT_RELATIONSHIP.typeName,
                           getRelatedElement("rel-2", getElement("term-b", "GlossaryTerm", "Term::Pressure")),
                           getRelatedElement("rel-1", getElement("term-a", "GlossaryTerm", "Term::Force")));

        GovernanceContextBundle bundle = builder.getGovernanceContextBundle(USER_ID, ASSET_GUID, AS_OF_TIME, null);

        String canonicalBundle = bundle.getCanonicalBundle();

        assertEquals(bundle.getElementGUID(), ASSET_GUID);
        assertEquals(bundle.getAsOfTime(), AS_OF_TIME);
        assertEquals(bundle.getEffectiveTime(), AS_OF_TIME);
        assertEquals(bundle.getBundleFormat(), GovernanceContextBundleBuilder.BUNDLE_FORMAT);
        assertEquals(bundle.getFingerprintAlgorithm(), "SHA-256");
        assertEquals(bundle.getFingerprint(), new CanonicalJSONWriter().getFingerprint(canonicalBundle));

        assertTrue(canonicalBundle.startsWith("{\"bundleFormat\":\"egeria-governance-context/1\",\"classifications\":[{\"name\":\"Confidentiality\""), canonicalBundle);
        assertTrue(canonicalBundle.contains("\"element\":{\"guid\":\"asset-guid\",\"qualifiedName\":\"File::results.csv\",\"typeName\":\"CSVFile\"}"), canonicalBundle);
        assertTrue(canonicalBundle.contains("{\"name\":\"ZoneMembership\",\"properties\":{\"zoneMembership\":[\"quarantine\"]}}"), canonicalBundle);
        assertFalse(canonicalBundle.contains("Anchors"), "A classification that is not about governance is left out");
        assertTrue(canonicalBundle.indexOf("term-a") < canonicalBundle.indexOf("term-b"), "Relationships are in the order of the related element's guid");

        /*
         * The times are not part of the bundle, so they do not change the fingerprint.
         */
        assertFalse(canonicalBundle.contains("2026"), canonicalBundle);
    }


    @Test
    public void sameContextReadAtDifferentTimesHasTheSameFingerprint() throws Exception
    {
        setAsset(getClassification(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                   propertyHelper.addStringArrayProperty(null, "zoneMembership", List.of("quarantine"))));

        GovernanceContextBundle first  = builder.getGovernanceContextBundle(USER_ID, ASSET_GUID, AS_OF_TIME, null);
        GovernanceContextBundle second = builder.getGovernanceContextBundle(USER_ID, ASSET_GUID, new Date(AS_OF_TIME.getTime() + 86400000L), null);

        assertEquals(second.getFingerprint(), first.getFingerprint());
        assertEquals(second.getCanonicalBundle(), first.getCanonicalBundle());
        assertNotEquals(second.getAsOfTime(), first.getAsOfTime());
    }


    @Test
    public void aChangeToTheGovernanceContextChangesTheFingerprint() throws Exception
    {
        setAsset(getClassification(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                   propertyHelper.addStringArrayProperty(null, "zoneMembership", List.of("quarantine"))));

        GovernanceContextBundle before = builder.getGovernanceContextBundle(USER_ID, ASSET_GUID, AS_OF_TIME, null);

        setAsset(getClassification(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                   propertyHelper.addStringArrayProperty(null, "zoneMembership", List.of("released"))));

        GovernanceContextBundle after = builder.getGovernanceContextBundle(USER_ID, ASSET_GUID, AS_OF_TIME, null);

        assertNotEquals(after.getFingerprint(), before.getFingerprint());
    }


    @Test
    public void whenTheSealWasLastCheckedIsNotPartOfTheContext() throws Exception
    {
        ElementProperties firstCheck = propertyHelper.addStringProperty(null, OpenMetadataProperty.MANIFEST_FINGERPRINT.name, "abc");
        firstCheck = propertyHelper.addDateProperty(firstCheck, OpenMetadataProperty.LAST_VERIFIED_TIME.name, new Date(1000L));
        firstCheck = propertyHelper.addStringProperty(firstCheck, OpenMetadataProperty.LAST_VERIFIED_BY.name, "surveyor1");

        setAsset(getClassification(OpenMetadataType.SEALED_CLASSIFICATION.typeName, firstCheck));

        GovernanceContextBundle first = builder.getGovernanceContextBundle(USER_ID, ASSET_GUID, AS_OF_TIME, null);

        ElementProperties secondCheck = propertyHelper.addStringProperty(null, OpenMetadataProperty.MANIFEST_FINGERPRINT.name, "abc");
        secondCheck = propertyHelper.addDateProperty(secondCheck, OpenMetadataProperty.LAST_VERIFIED_TIME.name, new Date(2000L));
        secondCheck = propertyHelper.addStringProperty(secondCheck, OpenMetadataProperty.LAST_VERIFIED_BY.name, "surveyor2");

        setAsset(getClassification(OpenMetadataType.SEALED_CLASSIFICATION.typeName, secondCheck));

        GovernanceContextBundle second = builder.getGovernanceContextBundle(USER_ID, ASSET_GUID, AS_OF_TIME, null);

        assertTrue(first.getCanonicalBundle().contains("\"manifestFingerprint\":\"abc\""), first.getCanonicalBundle());
        assertEquals(second.getFingerprint(), first.getFingerprint());
    }


    @Test
    public void schemaAttributesBringTheirOwnContext() throws Exception
    {
        setAsset();

        setRelatedElements(ASSET_GUID, 1, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName,
                           getRelatedElement("rel-schema", getElement("schema-type", "TabularSchemaType", "Schema::results")));
        setRelatedElements("schema-type", 1, OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName,
                           getRelatedElement("rel-col-2", getElement("column-2", "TabularColumn", "Column::kpi")),
                           getRelatedElement("rel-col-1", getElement("column-1", "TabularColumn", "Column::run",
                                                                     getClassification(OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION.typeName,
                                                                                       propertyHelper.addIntProperty(null, "levelIdentifier", 1)))));
        setRelatedElements("column-2", 1, OpenMetadataType.DATA_VALUE_DEFINITION_RELATIONSHIP.typeName,
                           getRelatedElement("rel-dc", getElement("data-class", "DataClass", "DataClass::Pressure")));

        String canonicalBundle = builder.getGovernanceContextBundle(USER_ID, ASSET_GUID, AS_OF_TIME, null).getCanonicalBundle();

        assertTrue(canonicalBundle.contains("\"schemaAttributes\":[{\"classifications\":[{\"name\":\"Confidentiality\""), canonicalBundle);
        assertTrue(canonicalBundle.indexOf("column-1") < canonicalBundle.indexOf("column-2"), canonicalBundle);
        assertTrue(canonicalBundle.contains("\"qualifiedName\":\"DataClass::Pressure\""), canonicalBundle);
        assertFalse(canonicalBundle.contains("\"guid\":\"schema-type\""), "The schema type is walked through, not listed");
    }


    @Test
    public void agreementsBringTheirContracts() throws Exception
    {
        setAsset();

        setRelatedElements(ASSET_GUID, 2, OpenMetadataType.AGREEMENT_ITEM_RELATIONSHIP.typeName,
                           getRelatedElement("rel-item", getElement("agreement", "DataSharingAgreement", "Agreement::CAE")));
        setRelatedElements("agreement", 1, OpenMetadataType.CONTRACT_LINK_RELATIONSHIP.typeName,
                           getRelatedElement("rel-contract", getElement("contract", "ExternalReference", "Contract::CAE-2026")));

        String canonicalBundle = builder.getGovernanceContextBundle(USER_ID, ASSET_GUID, AS_OF_TIME, null).getCanonicalBundle();

        assertTrue(canonicalBundle.contains("\"contracts\":[{"), canonicalBundle);
        assertTrue(canonicalBundle.contains("\"qualifiedName\":\"Contract::CAE-2026\""), canonicalBundle);
    }


    @Test
    public void everyReadUsesTheRequestedTimes() throws Exception
    {
        setAsset();

        Date effectiveTime = new Date(AS_OF_TIME.getTime() - 1000L);

        GovernanceContextBundle bundle = builder.getGovernanceContextBundle(USER_ID, ASSET_GUID, AS_OF_TIME, effectiveTime);

        assertEquals(bundle.getEffectiveTime(), effectiveTime);

        ArgumentCaptor<GetOptions> getOptions = ArgumentCaptor.forClass(GetOptions.class);
        verify(openMetadataClient).getMetadataElementByGUID(eq(USER_ID), eq(ASSET_GUID), getOptions.capture());
        assertEquals(getOptions.getValue().getAsOfTime(), AS_OF_TIME);
        assertEquals(getOptions.getValue().getEffectiveTime(), effectiveTime);

        ArgumentCaptor<QueryOptions> queryOptions = ArgumentCaptor.forClass(QueryOptions.class);
        verify(openMetadataClient, atLeastOnce()).getRelatedMetadataElements(eq(USER_ID), eq(ASSET_GUID), anyInt(), anyString(), queryOptions.capture());

        for (QueryOptions options : queryOptions.getAllValues())
        {
            assertEquals(options.getAsOfTime(), AS_OF_TIME);
            assertEquals(options.getEffectiveTime(), effectiveTime);
        }
    }


    @Test
    public void bundlesForAListAreInGUIDOrderWithoutDuplicates() throws Exception
    {
        when(openMetadataClient.getMetadataElementByGUID(eq(USER_ID), anyString(), any(GetOptions.class)))
                .thenAnswer(invocation -> getElement(invocation.getArgument(1), "CSVFile", "File::" + invocation.getArgument(1)));

        List<GovernanceContextBundle> bundles = builder.getGovernanceContextBundles(USER_ID, Arrays.asList("guid-b", "guid-a", "guid-b"), null, null);

        assertEquals(bundles.size(), 2);
        assertEquals(bundles.get(0).getElementGUID(), "guid-a");
        assertEquals(bundles.get(1).getElementGUID(), "guid-b");
        assertEquals(bundles.get(0).getAsOfTime(), bundles.get(1).getAsOfTime());
    }
}
