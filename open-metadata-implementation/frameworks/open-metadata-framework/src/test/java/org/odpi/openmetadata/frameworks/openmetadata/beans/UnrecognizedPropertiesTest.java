/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.beans;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.odpi.openmetadata.frameworks.openmetadata.builders.OpenMetadataClassificationBuilder;
import org.odpi.openmetadata.frameworks.openmetadata.builders.OpenMetadataElementBuilder;
import org.odpi.openmetadata.frameworks.openmetadata.builders.OpenMetadataRelationshipBuilder;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFErrorCode;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ClassificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.EntityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileCollectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataValueAssignmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.ConfidentialityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.LineageRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.BasicOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

/**
 * A request that names a property the properties bean does not have used to succeed with the property
 * silently dropped.  The beans now capture such properties when they are deserialized, and the builders reject
 * them unless the caller has turned off strict property validation.
 */
public class UnrecognizedPropertiesTest
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final OpenMetadataElementBuilder        elementBuilder        = new OpenMetadataElementBuilder();
    private final OpenMetadataRelationshipBuilder   relationshipBuilder   = new OpenMetadataRelationshipBuilder();
    private final OpenMetadataClassificationBuilder classificationBuilder = new OpenMetadataClassificationBuilder();


    /**
     * This is the case that was reported: pathName belongs to DataStoreProperties, not DataFileCollectionProperties.
     */
    private static final String ENTITY_JSON = """
            {
              "class" : "DataFileCollectionProperties",
              "qualifiedName" : "DataFileCollection::/data/campaign=v1",
              "displayName" : "campaign v1",
              "pathName" : "/data/campaign=v1",
              "misspeltPropertty" : 42
            }
            """;

    private static final String CLEAN_ENTITY_JSON = """
            {
              "class" : "DataFileCollectionProperties",
              "qualifiedName" : "DataFileCollection::/data/campaign=v1",
              "displayName" : "campaign v1"
            }
            """;

    private static final String RELATIONSHIP_JSON = """
            {
              "class" : "DataValueAssignmentProperties",
              "confidence" : 100,
              "confidenceLevel" : "high"
            }
            """;

    private static final String CLASSIFICATION_JSON = """
            {
              "class" : "ConfidentialityProperties",
              "confidentialityLevel" : 3,
              "level" : 3
            }
            """;


    private NewElementOptions getOptions(boolean strictPropertyValidation)
    {
        NewElementOptions options = new NewElementOptions();

        options.setStrictPropertyValidation(strictPropertyValidation);

        return options;
    }


    private void assertRejected(InvalidParameterException error, String beanName, String... propertyNames)
    {
        assertEquals(error.getReportedErrorMessageId(), OMFErrorCode.UNRECOGNIZED_PROPERTIES.getMessageDefinition().getMessageId());
        assertTrue(error.getReportedErrorMessage().contains(beanName), error.getReportedErrorMessage());

        for (String propertyName : propertyNames)
        {
            assertTrue(error.getReportedErrorMessage().contains(propertyName), error.getReportedErrorMessage());
        }
    }


    @Test
    public void strictValidationIsTheDefault()
    {
        assertTrue(new BasicOptions().getStrictPropertyValidation());
        assertTrue(new NewElementOptions().getStrictPropertyValidation());
        assertFalse(new NewElementOptions(getOptions(false)).getStrictPropertyValidation());
    }


    @Test
    public void entityCapturesUnrecognizedProperties() throws Exception
    {
        EntityProperties properties = OBJECT_MAPPER.readValue(ENTITY_JSON, EntityProperties.class);

        assertTrue(properties instanceof DataFileCollectionProperties);
        assertEquals(((DataFileCollectionProperties) properties).getDisplayName(), "campaign v1");
        assertNotNull(properties.getUnrecognizedProperties());
        assertEquals(properties.getUnrecognizedProperties().keySet(), Set.of("pathName", "misspeltPropertty"));
        assertEquals(properties.getUnrecognizedProperties().get("pathName"), "/data/campaign=v1");

        /*
         * The copy constructors carry the unrecognized properties with the bean.
         */
        assertEquals(new DataFileCollectionProperties((DataFileCollectionProperties) properties).getUnrecognizedProperties(),
                     properties.getUnrecognizedProperties());
    }


    @Test
    public void recognizedPropertiesAreNotCaptured() throws Exception
    {
        EntityProperties properties = OBJECT_MAPPER.readValue(CLEAN_ENTITY_JSON, EntityProperties.class);

        assertNull(properties.getUnrecognizedProperties());
        assertNotNull(elementBuilder.getNewElementProperties(properties, null));
        assertNotNull(elementBuilder.getElementProperties(properties, getOptions(true)));

        /*
         * A bean with no unrecognized properties serializes as before.
         */
        assertFalse(OBJECT_MAPPER.writeValueAsString(properties).contains("unrecognizedProperties"));
    }


    @Test
    public void entityBuilderRejectsUnrecognizedProperties() throws Exception
    {
        EntityProperties properties = OBJECT_MAPPER.readValue(ENTITY_JSON, EntityProperties.class);

        try
        {
            elementBuilder.getNewElementProperties(properties, getOptions(true));
            fail("unrecognized properties accepted");
        }
        catch (InvalidParameterException error)
        {
            assertRejected(error, "DataFileCollectionProperties", "misspeltPropertty", "pathName");
        }

        try
        {
            elementBuilder.getElementProperties(properties, null);
            fail("unrecognized properties accepted when no options supplied");
        }
        catch (InvalidParameterException error)
        {
            assertRejected(error, "DataFileCollectionProperties", "misspeltPropertty", "pathName");
        }
    }


    @Test
    public void entityBuilderIgnoresUnrecognizedPropertiesWhenNotStrict() throws Exception
    {
        EntityProperties properties = OBJECT_MAPPER.readValue(ENTITY_JSON, EntityProperties.class);

        assertNotNull(elementBuilder.getNewElementProperties(properties, getOptions(false)));
        assertNotNull(elementBuilder.getElementProperties(properties, getOptions(false)));
    }


    @Test
    public void relationshipBuilderValidatesUnrecognizedProperties() throws Exception
    {
        RelationshipProperties properties = OBJECT_MAPPER.readValue(RELATIONSHIP_JSON, RelationshipProperties.class);

        assertTrue(properties instanceof DataValueAssignmentProperties);
        assertEquals(properties.getUnrecognizedProperties().keySet(), Set.of("confidenceLevel"));

        try
        {
            relationshipBuilder.getNewElementProperties(properties, getOptions(true));
            fail("unrecognized properties accepted");
        }
        catch (InvalidParameterException error)
        {
            assertRejected(error, "DataValueAssignmentProperties", "confidenceLevel");
        }

        try
        {
            relationshipBuilder.getElementProperties(properties, null);
            fail("unrecognized properties accepted when no options supplied");
        }
        catch (InvalidParameterException error)
        {
            assertRejected(error, "DataValueAssignmentProperties", "confidenceLevel");
        }

        assertNotNull(relationshipBuilder.getNewElementProperties(properties, getOptions(false)));
        assertNotNull(relationshipBuilder.getElementProperties(properties, getOptions(false)));
    }


    @Test
    public void classificationBuilderValidatesUnrecognizedProperties() throws Exception
    {
        ClassificationProperties properties = OBJECT_MAPPER.readValue(CLASSIFICATION_JSON, ClassificationProperties.class);

        assertTrue(properties instanceof ConfidentialityProperties);
        assertEquals(properties.getUnrecognizedProperties().keySet(), Set.of("level"));

        Map<String, ClassificationProperties> initialClassifications = new HashMap<>();
        initialClassifications.put("Confidentiality", properties);

        try
        {
            classificationBuilder.getNewElementProperties(properties, getOptions(true));
            fail("unrecognized properties accepted");
        }
        catch (InvalidParameterException error)
        {
            assertRejected(error, "ConfidentialityProperties", "level");
        }

        try
        {
            classificationBuilder.getInitialClassifications(initialClassifications, null);
            fail("unrecognized properties accepted in initial classifications");
        }
        catch (InvalidParameterException error)
        {
            assertRejected(error, "ConfidentialityProperties", "level");
        }

        assertNotNull(classificationBuilder.getNewElementProperties(properties, getOptions(false)));
        assertNotNull(classificationBuilder.getElementProperties(properties, getOptions(false)));
        assertNotNull(classificationBuilder.getInitialClassifications(initialClassifications, getOptions(false)));
    }


    /**
     * iscQualifiedName is declared with an explicit JSON name because its accessors are getISCQualifiedName
     * and setISCQualifiedName.  It must be recognized on the lineage relationships.
     */
    @Test
    public void iscQualifiedNameIsRecognizedOnLineageRelationships() throws Exception
    {
        final String json = """
                {
                  "class" : "DataFlowProperties",
                  "iscQualifiedName" : "InformationSupplyChain::Clinical Trials",
                  "label" : "feeds"
                }
                """;

        RelationshipProperties properties = OBJECT_MAPPER.readValue(json, RelationshipProperties.class);

        assertNull(properties.getUnrecognizedProperties());
        assertEquals(((LineageRelationshipProperties) properties).getISCQualifiedName(), "InformationSupplyChain::Clinical Trials");
        assertNotNull(relationshipBuilder.getNewElementProperties(properties, getOptions(true)));
    }


    /**
     * A property that the bean accepts must also be written by the builder, or it is lost just as silently as
     * an unrecognized one.  The containment type of a process hierarchy relationship used to be dropped.
     */
    @Test
    public void containmentTypeIsWrittenForProcessHierarchy() throws Exception
    {
        final String json = """
                {
                  "class" : "ProcessHierarchyProperties",
                  "containmentType" : "OWNED"
                }
                """;

        RelationshipProperties properties = OBJECT_MAPPER.readValue(json, RelationshipProperties.class);

        assertNull(properties.getUnrecognizedProperties());

        ElementProperties elementProperties = relationshipBuilder.getElementProperties(properties, getOptions(true));

        assertNotNull(elementProperties);
        assertNotNull(elementProperties.getPropertyValue(OpenMetadataProperty.CONTAINMENT_TYPE.name));
    }
}
