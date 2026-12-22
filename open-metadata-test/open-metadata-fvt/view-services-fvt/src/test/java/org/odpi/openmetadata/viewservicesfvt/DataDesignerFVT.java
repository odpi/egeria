/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.viewservicesfvt;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adminservices.configuration.registration.ViewServiceDescription;
import org.odpi.openmetadata.commonservices.ffdc.rest.BooleanResponse;
import org.odpi.openmetadata.commonservices.ffdc.rest.DeleteElementRequestBody;
import org.odpi.openmetadata.commonservices.ffdc.rest.DeleteRelationshipRequestBody;
import org.odpi.openmetadata.commonservices.ffdc.rest.GetRequestBody;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.RelatedMetadataElementSummary;
import org.odpi.openmetadata.commonservices.ffdc.rest.NewRelationshipRequestBody;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ReportProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ReportSpecProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ReportTypeInstanceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.ReportRunOfProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.ResultsSetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.AllowedPathSegmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.AsOfDataFieldProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.BasisDataFieldProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataClassCompositionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataClassProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataFieldProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataFieldValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataFolderLayoutDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataFolderLayoutExtensionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataFolderLayoutSpecificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataStructureDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataStructureProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataValueAssignmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataValueDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataValueHierarchyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataValueSpecificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DirectorySchemaTypeDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.LinkedDataFieldProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.MeasurementSpecificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.MemberDataFieldProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.NestedDataFieldProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathGrammarProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathSegmentContentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathSegmentDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathSegmentSpecificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathSegmentTokenProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.RequiredPathSegmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.SchemaAttributeDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.SchemaTypeDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.SemanticDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.UncheckedPathSegmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.DataValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.glossaries.GlossaryTermProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.CertificationTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.LayoutStandardRuleProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.DirectorySchemaTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.PathSegmentAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.SchemaAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.StructSchemaTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DataDesignerFVT covers every request of the Data Designer OMVS: the create/update/find/retrieve/delete
 * lifecycle of data structures, data fields and data value specifications (including data classes), and every
 * relationship it links and detaches - member data fields, nested and linked data fields, nested data classes,
 * specialized data value specifications, data value assignment and definition, semantic definitions, the
 * certification type's data structure definition, and the schema attribute and schema type definitions that tie a
 * data design to its implementation schemas.  It also covers the folder layout requests: the lifecycle of data folder
 * layout specifications and path segment specifications and the relationships that say which path segments a layout
 * declares, allows, requires and leaves unchecked, which data fields describe a segment's tokens, and which
 * catalogued schema elements were matched to the layout.
 * <br>
 * The elements at the far end of some relationships belong to other services: the glossary term is created with
 * Glossary Manager, the certification type with Governance Officer, and the schema attribute and schema type
 * with Schema Maker.  Each link is checked by reading the Data Designer element back, finding the relationship
 * with its label (or position), then detaching it and checking it has gone.
 */
@ExtendWith(OMAGPlatformExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DataDesignerFVT
{
    private static final ViewServiceClient dataDesigner      = new ViewServiceClient(ViewServiceDescription.DATA_DESIGNER);
    private static final ViewServiceClient glossaryManager   = new ViewServiceClient(ViewServiceDescription.GLOSSARY_MANAGER);
    private static final ViewServiceClient governanceOfficer = new ViewServiceClient(ViewServiceDescription.GOVERNANCE_OFFICER);
    private static final ViewServiceClient schemaMaker       = new ViewServiceClient(ViewServiceDescription.SCHEMA_MAKER);
    private static final ViewServiceClient collectionManager = new ViewServiceClient(ViewServiceDescription.COLLECTION_MANAGER);
    private static final ViewServiceClient assetMaker        = new ViewServiceClient(ViewServiceDescription.ASSET_MAKER);
    private static final ViewServiceClient explorer          = new ViewServiceClient(ViewServiceDescription.CLASSIFICATION_EXPLORER);
    private static final ViewServiceClient dataEngineer      = new ViewServiceClient(ViewServiceDescription.DATA_ENGINEER);

    private static final String DATA_STRUCTURES = "/data-structures/";
    private static final String DATA_FIELDS     = "/data-fields/";
    private static final String DVS             = "/data-value-specifications/";
    private static final String LAYOUTS         = "/data-folder-layout-specifications/";
    private static final String SEGMENTS        = "/path-segment-specifications/";
    private static final String FOLDERS         = "/data-folder-layouts/folders/";

    private static final List<String> createdDataStructures = new ArrayList<>();
    private static final List<String> createdDataFields     = new ArrayList<>();
    private static final List<String> createdSpecifications = new ArrayList<>();
    private static final List<String> createdLayouts        = new ArrayList<>();
    private static final List<String> createdSegments       = new ArrayList<>();

    private static String dataStructureGUID = null;
    private static String dataFieldGUID     = null;
    private static String specificationGUID = null;


    /**
     * Create a data structure, read it back, update it, find it and copy it from a template.
     */
    @Test
    @Order(1)
    void dataStructureLifecycle()
    {
        String qualifiedName = ViewServicesFvtTestSupport.qualifiedName("DataStructure", "customer");

        dataStructureGUID = createDataStructure("customer");

        DesignFvtSupport.assertReadable(dataDesigner, retrieve(DATA_STRUCTURES, dataStructureGUID), OpenMetadataType.DATA_STRUCTURE.typeName, qualifiedName);

        DataStructureProperties updateProperties = new DataStructureProperties();

        updateProperties.setDescription("Updated by DataDesignerFVT");
        updateProperties.setNamespacePath("sales.customer");

        assertTrue(dataDesigner.post(DATA_STRUCTURES + dataStructureGUID + "/update", DesignFvtSupport.update(updateProperties), BooleanResponse.class).getFlag(),
                   "updateDataStructure reported no change");

        DataStructureProperties readBack = assertInstanceOf(DataStructureProperties.class, read(DATA_STRUCTURES, dataStructureGUID).getProperties());

        assertEquals("Updated by DataDesignerFVT", readBack.getDescription());
        assertEquals("sales.customer", readBack.getNamespacePath());
        assertEquals("customer", readBack.getDisplayName(), "a merge update should keep the display name");

        DesignFvtSupport.assertContains(dataDesigner.elements("/data-structures/by-name", DesignFvtSupport.byName(qualifiedName)),
                                        dataStructureGUID, "getDataStructuresByName");
        DesignFvtSupport.assertContains(dataDesigner.elements("/data-structures/by-search-string", DesignFvtSupport.runSearch()),
                                        dataStructureGUID, "findDataStructures");

        DataStructureProperties copyProperties = new DataStructureProperties();
        String                  copyName       = ViewServicesFvtTestSupport.qualifiedName("DataStructure", "customer-copy");

        copyProperties.setQualifiedName(copyName);

        String copyGUID = dataDesigner.create("/data-structures/from-template", DesignFvtSupport.fromTemplate(dataStructureGUID, copyProperties));

        createdDataStructures.add(copyGUID);
        assertNotEquals(dataStructureGUID, copyGUID);

        OpenMetadataRootElement copy = DesignFvtSupport.assertReadable(dataDesigner, retrieve(DATA_STRUCTURES, copyGUID), OpenMetadataType.DATA_STRUCTURE.typeName, copyName);

        assertEquals("sales.customer", assertInstanceOf(DataStructureProperties.class, copy.getProperties()).getNamespacePath(),
                     "the copy should take the template's namespace path");
    }


    /**
     * Create a data field, read it back, update it, find it and copy it from a template.
     */
    @Test
    @Order(2)
    void dataFieldLifecycle()
    {
        String qualifiedName = ViewServicesFvtTestSupport.qualifiedName("DataField", "customer-name");

        dataFieldGUID = createDataField("customer-name");

        DesignFvtSupport.assertReadable(dataDesigner, retrieve(DATA_FIELDS, dataFieldGUID), OpenMetadataType.DATA_FIELD.typeName, qualifiedName);

        DataFieldProperties updateProperties = new DataFieldProperties();

        updateProperties.setDescription("Updated by DataDesignerFVT");
        updateProperties.setDataType("string");

        assertTrue(dataDesigner.post(DATA_FIELDS + dataFieldGUID + "/update", DesignFvtSupport.update(updateProperties), BooleanResponse.class).getFlag(),
                   "updateDataField reported no change");

        DataFieldProperties readBack = assertInstanceOf(DataFieldProperties.class, read(DATA_FIELDS, dataFieldGUID).getProperties());

        assertEquals("Updated by DataDesignerFVT", readBack.getDescription());
        assertEquals("string", readBack.getDataType());
        assertEquals("customer-name", readBack.getDisplayName(), "a merge update should keep the display name");

        DesignFvtSupport.assertContains(dataDesigner.elements("/data-fields/by-name", DesignFvtSupport.byName(qualifiedName)),
                                        dataFieldGUID, "getDataFieldsByName");
        DesignFvtSupport.assertContains(dataDesigner.elements("/data-fields/by-search-string", DesignFvtSupport.runSearch()),
                                        dataFieldGUID, "findDataFields");

        DataFieldProperties copyProperties = new DataFieldProperties();
        String              copyName       = ViewServicesFvtTestSupport.qualifiedName("DataField", "customer-name-copy");

        copyProperties.setQualifiedName(copyName);

        String copyGUID = dataDesigner.create("/data-fields/from-template", DesignFvtSupport.fromTemplate(dataFieldGUID, copyProperties));

        createdDataFields.add(copyGUID);
        assertNotEquals(dataFieldGUID, copyGUID);

        OpenMetadataRootElement copy = DesignFvtSupport.assertReadable(dataDesigner, retrieve(DATA_FIELDS, copyGUID), OpenMetadataType.DATA_FIELD.typeName, copyName);

        assertEquals("string", assertInstanceOf(DataFieldProperties.class, copy.getProperties()).getDataType(),
                     "the copy should take the template's data type");
    }


    /**
     * Create a data value specification, read it back, update it, find it and copy it from a template.
     */
    @Test
    @Order(3)
    void dataValueSpecificationLifecycle()
    {
        String qualifiedName = ViewServicesFvtTestSupport.qualifiedName("DataValueSpecification", "customer-name-format");

        specificationGUID = createSpecification(new DataValueSpecificationProperties(), "customer-name-format");

        DesignFvtSupport.assertReadable(dataDesigner, retrieve(DVS, specificationGUID), OpenMetadataType.DATA_VALUE_SPECIFICATION.typeName, qualifiedName);

        DataValueSpecificationProperties updateProperties = new DataValueSpecificationProperties();

        updateProperties.setDescription("Updated by DataDesignerFVT");
        updateProperties.setDataType("string");

        assertTrue(dataDesigner.post(DVS + specificationGUID + "/update", DesignFvtSupport.update(updateProperties), BooleanResponse.class).getFlag(),
                   "updateDataValueSpecification reported no change");

        DataValueSpecificationProperties readBack = assertInstanceOf(DataValueSpecificationProperties.class, read(DVS, specificationGUID).getProperties());

        assertEquals("Updated by DataDesignerFVT", readBack.getDescription());
        assertEquals("string", readBack.getDataType());

        DesignFvtSupport.assertContains(dataDesigner.elements("/data-value-specifications/by-name", DesignFvtSupport.byName(qualifiedName)),
                                        specificationGUID, "getDataValueSpecificationsByName");
        DesignFvtSupport.assertContains(dataDesigner.elements("/data-value-specifications/by-search-string", DesignFvtSupport.runSearch()),
                                        specificationGUID, "findDataValueSpecifications");

        DataValueSpecificationProperties copyProperties = new DataValueSpecificationProperties();
        String                           copyName       = ViewServicesFvtTestSupport.qualifiedName("DataValueSpecification", "customer-name-format-copy");

        copyProperties.setQualifiedName(copyName);

        String copyGUID = dataDesigner.create("/data-value-specifications/from-template", DesignFvtSupport.fromTemplate(specificationGUID, copyProperties));

        createdSpecifications.add(copyGUID);
        assertNotEquals(specificationGUID, copyGUID);

        DesignFvtSupport.assertReadable(dataDesigner, retrieve(DVS, copyGUID), OpenMetadataType.DATA_VALUE_SPECIFICATION.typeName, copyName);
    }


    /**
     * MemberDataField links a data structure to its fields; NestedDataField and LinkedDataField link fields.
     */
    @Test
    @Order(4)
    void dataFieldRelationships()
    {
        DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                            DATA_STRUCTURES + dataStructureGUID + "/member-data-fields/" + dataFieldGUID,
                                            retrieve(DATA_STRUCTURES, dataStructureGUID),
                                            OpenMetadataType.MEMBER_DATA_FIELD_RELATIONSHIP.typeName,
                                            dataFieldGUID,
                                            DesignFvtSupport.positioned(new MemberDataFieldProperties(), 2));

        String firstNameGUID = createDataField("customer-first-name");

        DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                            DATA_FIELDS + dataFieldGUID + "/nested-data-fields/" + firstNameGUID,
                                            retrieve(DATA_FIELDS, dataFieldGUID),
                                            OpenMetadataType.NESTED_DATA_FIELD_RELATIONSHIP.typeName,
                                            firstNameGUID,
                                            DesignFvtSupport.positioned(new NestedDataFieldProperties(), 1));

        LinkedDataFieldProperties linkedDataFieldProperties = new LinkedDataFieldProperties();

        linkedDataFieldProperties.setDisplayName("same customer");

        String path = DATA_FIELDS + dataFieldGUID + "/linked-data-fields/" + firstNameGUID;

        DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                            path,
                                            retrieve(DATA_FIELDS, dataFieldGUID),
                                            OpenMetadataType.LINKED_DATA_FIELD_RELATIONSHIP.typeName,
                                            firstNameGUID,
                                            linkedDataFieldProperties);
    }


    /**
     * DataClassComposition nests data classes; DataValueHierarchy specializes data value specifications.
     */
    @Test
    @Order(5)
    void dataValueSpecificationHierarchies()
    {
        String parentClassGUID = createSpecification(new DataClassProperties(), "name-class");
        String childClassGUID  = createSpecification(new DataClassProperties(), "first-name-class");

        DesignFvtSupport.assertReadable(dataDesigner, retrieve(DVS, parentClassGUID), OpenMetadataType.DATA_CLASS.typeName,
                                        ViewServicesFvtTestSupport.qualifiedName(OpenMetadataType.DATA_CLASS.typeName, "name-class"));

        DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                            "/data-classes/" + parentClassGUID + "/nested-data-classes/" + childClassGUID,
                                            retrieve(DVS, parentClassGUID),
                                            OpenMetadataType.DATA_CLASS_COMPOSITION_RELATIONSHIP.typeName,
                                            childClassGUID,
                                            DesignFvtSupport.labeled(new DataClassCompositionProperties(), "first name is part of a name"));

        String specializedGUID = createSpecification(new DataValueSpecificationProperties(), "customer-name-format-uk");

        DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                            DVS + specificationGUID + "/specialized-data-value-specifications/" + specializedGUID,
                                            retrieve(DVS, specificationGUID),
                                            OpenMetadataType.DATA_VALUE_HIERARCHY_RELATIONSHIP.typeName,
                                            specializedGUID,
                                            DesignFvtSupport.labeled(new DataValueHierarchyProperties(), "UK format"));
    }


    /**
     * DataValueAssignment and DataValueDefinition link any element (here a data field) to a data value
     * specification.
     */
    @Test
    @Order(6)
    void dataValueAssignmentAndDefinition()
    {
        DataValueAssignmentProperties assignmentProperties = new DataValueAssignmentProperties();

        assignmentProperties.setMethod("profiled");
        assignmentProperties.setConfidence(80);

        String assignmentPath = "/elements/" + dataFieldGUID + "/data-value-specifications/" + specificationGUID;

        dataDesigner.call(assignmentPath + "/attach", DesignFvtSupport.relationship(assignmentProperties));

        RelatedMetadataElementSummary assignment = DesignFvtSupport.assertLinked(dataDesigner,
                                                                                 retrieve(DATA_FIELDS, dataFieldGUID),
                                                                                 OpenMetadataType.DATA_VALUE_ASSIGNMENT_RELATIONSHIP.typeName,
                                                                                 specificationGUID);
        DataValueAssignmentProperties assignmentReadBack = assertInstanceOf(DataValueAssignmentProperties.class, assignment.getRelationshipProperties());

        assertEquals("profiled", assignmentReadBack.getMethod());
        assertEquals(80, assignmentReadBack.getConfidence());

        dataDesigner.call(assignmentPath + "/detach", new DeleteRelationshipRequestBody());
        DesignFvtSupport.assertNotLinked(dataDesigner, retrieve(DATA_FIELDS, dataFieldGUID), OpenMetadataType.DATA_VALUE_ASSIGNMENT_RELATIONSHIP.typeName, specificationGUID);

        DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                            "/data-definitions/" + dataFieldGUID + "/data-value-specification-definition/" + specificationGUID,
                                            retrieve(DATA_FIELDS, dataFieldGUID),
                                            OpenMetadataType.DATA_VALUE_DEFINITION_RELATIONSHIP.typeName,
                                            specificationGUID,
                                            DesignFvtSupport.labeled(new DataValueDefinitionProperties(), "defined format"));
    }


    /**
     * DataValueAssignmentProperties is a LabeledRelationshipProperties, so a caller can give the assignment a
     * label and description.  The DataValueAssignment relationship type declares both attributes (added in
     * the 6.3 types), so they are stored with the relationship.
     */
    @Test
    @Order(7)
    void labeledDataValueAssignment()
    {
        DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                            "/elements/" + dataFieldGUID + "/data-value-specifications/" + specificationGUID,
                                            retrieve(DATA_FIELDS, dataFieldGUID),
                                            OpenMetadataType.DATA_VALUE_ASSIGNMENT_RELATIONSHIP.typeName,
                                            specificationGUID,
                                            DesignFvtSupport.labeled(new DataValueAssignmentProperties(), "assigned format"));
    }


    /**
     * SemanticDefinition links a data definition to the glossary term that describes its meaning.
     */
    @Test
    @Order(8)
    void semanticDefinition()
    {
        GlossaryTermProperties termProperties = new GlossaryTermProperties();

        termProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("GlossaryTerm", "customer-name"));
        termProperties.setDisplayName("Customer Name");

        String termGUID = glossaryManager.create("/glossaries/terms", DesignFvtSupport.newElement(termProperties));

        try
        {
            DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                                "/data-definitions/" + dataFieldGUID + "/semantic-definition/" + termGUID,
                                                retrieve(DATA_FIELDS, dataFieldGUID),
                                                OpenMetadataType.SEMANTIC_DEFINITION_RELATIONSHIP.typeName,
                                                termGUID,
                                                DesignFvtSupport.labeled(new SemanticDefinitionProperties(), "means"));
        }
        finally
        {
            DesignFvtSupport.deleteAndCheck(glossaryManager, "/glossaries/terms/" + termGUID, "/glossaries/terms/" + termGUID);
        }
    }


    /**
     * DataStructureDefinition links a certification type to the data structure that a certified element
     * must conform to.
     */
    @Test
    @Order(9)
    void certificationTypeDataStructure()
    {
        CertificationTypeProperties certificationTypeProperties = new CertificationTypeProperties();

        certificationTypeProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("CertificationType", "customer-data"));
        certificationTypeProperties.setDisplayName("Certified customer data");

        String certificationTypeGUID = governanceOfficer.create("/governance-definitions", DesignFvtSupport.newElement(certificationTypeProperties));

        try
        {
            DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                                "/certification-types/" + certificationTypeGUID + "/data-structure-definition/" + dataStructureGUID,
                                                retrieve(DATA_STRUCTURES, dataStructureGUID),
                                                OpenMetadataType.DATA_STRUCTURE_DEFINITION_RELATIONSHIP.typeName,
                                                certificationTypeGUID,
                                                DesignFvtSupport.labeled(new DataStructureDefinitionProperties(), "certified structure"));
        }
        finally
        {
            DesignFvtSupport.deleteAndCheck(governanceOfficer,
                                            "/governance-definitions/" + certificationTypeGUID,
                                            "/governance-definitions/" + certificationTypeGUID + "/retrieve");
        }
    }


    /**
     * SchemaAttributeDefinition and SchemaTypeDefinition link the data design to the schema elements that
     * implement it.
     */
    @Test
    @Order(10)
    void schemaDefinitions()
    {
        SchemaAttributeProperties schemaAttributeProperties = new SchemaAttributeProperties();

        schemaAttributeProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("SchemaAttribute", "customer-name-column"));
        schemaAttributeProperties.setDisplayName("CUSTNAME");

        String schemaAttributeGUID = schemaMaker.create("/schema-attributes", DesignFvtSupport.newElement(schemaAttributeProperties));

        StructSchemaTypeProperties schemaTypeProperties = new StructSchemaTypeProperties();

        schemaTypeProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("StructSchemaType", "customer-table"));
        schemaTypeProperties.setDisplayName("CUSTOMER");

        String schemaTypeGUID = schemaMaker.create("/schema-types", DesignFvtSupport.newElement(schemaTypeProperties));

        try
        {
            DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                                DATA_FIELDS + dataFieldGUID + "/schema-attribute-definitions/" + schemaAttributeGUID,
                                                retrieve(DATA_FIELDS, dataFieldGUID),
                                                OpenMetadataType.SCHEMA_ATTRIBUTE_DEFINITION_RELATIONSHIP.typeName,
                                                schemaAttributeGUID,
                                                DesignFvtSupport.labeled(new SchemaAttributeDefinitionProperties(), "implemented by"));

            DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                                DATA_STRUCTURES + dataStructureGUID + "/schema-type-definitions/" + schemaTypeGUID,
                                                retrieve(DATA_STRUCTURES, dataStructureGUID),
                                                OpenMetadataType.SCHEMA_TYPE_DEFINITION_RELATIONSHIP.typeName,
                                                schemaTypeGUID,
                                                DesignFvtSupport.labeled(new SchemaTypeDefinitionProperties(), "implemented by"));
        }
        finally
        {
            DesignFvtSupport.deleteAndCheck(schemaMaker, "/schema-attributes/" + schemaAttributeGUID, "/schema-attributes/" + schemaAttributeGUID + "/retrieve");
            DesignFvtSupport.deleteAndCheck(schemaMaker, "/schema-types/" + schemaTypeGUID, "/schema-types/" + schemaTypeGUID + "/retrieve");
        }
    }


    /**
     * SchemaAttributeDefinition and SchemaTypeDefinition are one-to-many: a data field may be implemented by many
     * schema attributes and a data structure by many schema types (for example, the same table in two databases).
     * Both links are returned in the plural lists of the root element.
     */
    @Test
    @Order(11)
    void schemaDefinitionsAreMany()
    {
        List<String> schemaAttributeGUIDs = new ArrayList<>();
        List<String> schemaTypeGUIDs      = new ArrayList<>();

        for (String database : List.of("sales", "warehouse"))
        {
            SchemaAttributeProperties schemaAttributeProperties = new SchemaAttributeProperties();

            schemaAttributeProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("SchemaAttribute", database + "-customer-name-column"));
            schemaAttributeProperties.setDisplayName("CUSTNAME");

            schemaAttributeGUIDs.add(schemaMaker.create("/schema-attributes", DesignFvtSupport.newElement(schemaAttributeProperties)));

            StructSchemaTypeProperties schemaTypeProperties = new StructSchemaTypeProperties();

            schemaTypeProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("StructSchemaType", database + "-customer-table"));
            schemaTypeProperties.setDisplayName("CUSTOMER");

            schemaTypeGUIDs.add(schemaMaker.create("/schema-types", DesignFvtSupport.newElement(schemaTypeProperties)));
        }

        try
        {
            for (int i = 0; i < 2; i++)
            {
                dataDesigner.call(DATA_FIELDS + dataFieldGUID + "/schema-attribute-definitions/" + schemaAttributeGUIDs.get(i) + "/attach",
                                  DesignFvtSupport.relationship(DesignFvtSupport.labeled(new SchemaAttributeDefinitionProperties(), "implemented by " + i)));
                dataDesigner.call(DATA_STRUCTURES + dataStructureGUID + "/schema-type-definitions/" + schemaTypeGUIDs.get(i) + "/attach",
                                  DesignFvtSupport.relationship(DesignFvtSupport.labeled(new SchemaTypeDefinitionProperties(), "implemented by " + i)));
            }

            OpenMetadataRootElement dataField = read(DATA_FIELDS, dataFieldGUID);

            assertNotNull(dataField.getEquivalentSchemaAttributes(), "no equivalentSchemaAttributes: " + DesignFvtSupport.describe(dataField));
            assertEquals(2, dataField.getEquivalentSchemaAttributes().size(), "equivalentSchemaAttributes: " + DesignFvtSupport.describe(dataField));

            OpenMetadataRootElement dataStructure = read(DATA_STRUCTURES, dataStructureGUID);

            assertNotNull(dataStructure.getEquivalentSchemaTypes(), "no equivalentSchemaTypes: " + DesignFvtSupport.describe(dataStructure));
            assertEquals(2, dataStructure.getEquivalentSchemaTypes().size(), "equivalentSchemaTypes: " + DesignFvtSupport.describe(dataStructure));

            OpenMetadataRootElement schemaType = explorer.element("/elements/" + schemaTypeGUIDs.get(0), new GetRequestBody());

            assertNotNull(schemaType.getDerivedFromDataStructure(), "schema type does not show derivedFromDataStructure: " + DesignFvtSupport.describe(schemaType));
            assertEquals(dataStructureGUID, schemaType.getDerivedFromDataStructure().getRelatedElement().getElementHeader().getGUID());

            for (int i = 0; i < 2; i++)
            {
                dataDesigner.call(DATA_FIELDS + dataFieldGUID + "/schema-attribute-definitions/" + schemaAttributeGUIDs.get(i) + "/detach",
                                  new DeleteRelationshipRequestBody());
                dataDesigner.call(DATA_STRUCTURES + dataStructureGUID + "/schema-type-definitions/" + schemaTypeGUIDs.get(i) + "/detach",
                                  new DeleteRelationshipRequestBody());
            }

            assertTrue(read(DATA_FIELDS, dataFieldGUID).getEquivalentSchemaAttributes() == null, "equivalentSchemaAttributes remain after detach");
            assertTrue(read(DATA_STRUCTURES, dataStructureGUID).getEquivalentSchemaTypes() == null, "equivalentSchemaTypes remain after detach");
        }
        finally
        {
            for (String guid : schemaAttributeGUIDs)
            {
                DesignFvtSupport.deleteAndCheck(schemaMaker, "/schema-attributes/" + guid, "/schema-attributes/" + guid + "/retrieve");
            }

            for (String guid : schemaTypeGUIDs)
            {
                DesignFvtSupport.deleteAndCheck(schemaMaker, "/schema-types/" + guid, "/schema-types/" + guid + "/retrieve");
            }
        }
    }


    /**
     * A MeasurementSpecification is a data value specification whose basis and as-of time are described by data
     * fields.  It is created through Data Designer, its own attributes come back, and BasisDataField and
     * AsOfDataField link it to the data field.
     */
    @Test
    @Order(12)
    void measurementSpecifications()
    {
        MeasurementSpecificationProperties properties = new MeasurementSpecificationProperties();

        properties.setUnits("percent");
        properties.setCompletenessDeclared("lower_bound");
        properties.setConfidenceForm("measured");
        properties.setUncertaintyForm("plus_minus");
        properties.setAbsenceSentences(Map.of("nothing_found", "No customers were found.",
                                              "not_measured", "Customers have not been counted."));

        String measurementGUID = createSpecification(properties, "customer-share");

        MeasurementSpecificationProperties readBack = assertInstanceOf(MeasurementSpecificationProperties.class,
                                                                       read(DVS, measurementGUID).getProperties());

        assertEquals("lower_bound", readBack.getCompletenessDeclared());
        assertEquals("measured", readBack.getConfidenceForm());
        assertEquals("plus_minus", readBack.getUncertaintyForm());
        assertEquals(properties.getAbsenceSentences(), readBack.getAbsenceSentences());
        assertEquals("percent", readBack.getUnits());

        DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                            DVS + measurementGUID + "/basis-data-fields/" + dataFieldGUID,
                                            retrieve(DVS, measurementGUID),
                                            OpenMetadataType.BASIS_DATA_FIELD_RELATIONSHIP.typeName,
                                            dataFieldGUID,
                                            DesignFvtSupport.labeled(new BasisDataFieldProperties(), "denominator"));

        DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                            DVS + measurementGUID + "/as-of-data-fields/" + dataFieldGUID,
                                            retrieve(DVS, measurementGUID),
                                            OpenMetadataType.AS_OF_DATA_FIELD_RELATIONSHIP.typeName,
                                            dataFieldGUID,
                                            DesignFvtSupport.labeled(new AsOfDataFieldProperties(), "measured at"));

        /*
         * Check the root element puts each end in its named field.
         */
        dataDesigner.call(DVS + measurementGUID + "/basis-data-fields/" + dataFieldGUID + "/attach",
                          DesignFvtSupport.relationship(DesignFvtSupport.labeled(new BasisDataFieldProperties(), "denominator")));
        dataDesigner.call(DVS + measurementGUID + "/as-of-data-fields/" + dataFieldGUID + "/attach",
                          DesignFvtSupport.relationship(DesignFvtSupport.labeled(new AsOfDataFieldProperties(), "measured at")));

        OpenMetadataRootElement measurement = read(DVS, measurementGUID);

        assertNotNull(measurement.getBasisDataField(), "no basisDataField: " + DesignFvtSupport.describe(measurement));
        assertEquals(dataFieldGUID, measurement.getBasisDataField().getRelatedElement().getElementHeader().getGUID());
        assertNotNull(measurement.getAsOfDataField(), "no asOfDataField: " + DesignFvtSupport.describe(measurement));
        assertEquals(dataFieldGUID, measurement.getAsOfDataField().getRelatedElement().getElementHeader().getGUID());

        OpenMetadataRootElement dataField = read(DATA_FIELDS, dataFieldGUID);

        assertNotNull(dataField.getProvidesBasisForMeasurements(), "no providesBasisForMeasurements: " + DesignFvtSupport.describe(dataField));
        assertEquals(measurementGUID, dataField.getProvidesBasisForMeasurements().get(0).getRelatedElement().getElementHeader().getGUID());
        assertNotNull(dataField.getProvidesAsOfTimeForMeasurements(), "no providesAsOfTimeForMeasurements: " + DesignFvtSupport.describe(dataField));
        assertEquals(measurementGUID, dataField.getProvidesAsOfTimeForMeasurements().get(0).getRelatedElement().getElementHeader().getGUID());

        dataDesigner.call(DVS + measurementGUID + "/basis-data-fields/" + dataFieldGUID + "/detach", new DeleteRelationshipRequestBody());
        dataDesigner.call(DVS + measurementGUID + "/as-of-data-fields/" + dataFieldGUID + "/detach", new DeleteRelationshipRequestBody());
    }


    /**
     * ReportTypeInstance links a report type (here a ReportSpec, created with Collection Manager) to a report
     * generated from it, and ReportRunOf links the results set used for the run to the report.  The report and
     * results set belong to Asset Maker and Collection Manager; the links are made through Data Designer.
     */
    @Test
    @Order(13)
    void reportSpecifications()
    {
        ReportSpecProperties reportSpecProperties = new ReportSpecProperties();

        reportSpecProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("ReportSpec", "customer-lineage"));
        reportSpecProperties.setDisplayName("Customer lineage");
        reportSpecProperties.setTargetTypeName("Asset");
        reportSpecProperties.setMicroflow("[{\"stage\": \"find\"}]");
        reportSpecProperties.setAliases(List.of("Lineage of customers"));
        reportSpecProperties.setOutputTypes(List.of("MD", "JSON"));
        reportSpecProperties.setIncludePreamble(true);

        String reportSpecGUID = collectionManager.create("/collections", DesignFvtSupport.newElement(reportSpecProperties));

        ReportProperties reportProperties = new ReportProperties();

        reportProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("Report", "customer-lineage-run"));
        reportProperties.setDisplayName("Customer lineage report");
        reportProperties.setOutputFormat("MD");
        reportProperties.setReportParameters("{\"searchString\": \"customer\"}");

        String reportGUID = assetMaker.create("/assets", DesignFvtSupport.newElement(reportProperties));

        ResultsSetProperties resultsSetProperties = new ResultsSetProperties();

        resultsSetProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("ResultsSet", "customer-lineage-results"));
        resultsSetProperties.setDisplayName("Customer lineage results");

        String resultsSetGUID = collectionManager.create("/collections", DesignFvtSupport.newElement(resultsSetProperties));

        try
        {
            ReportSpecProperties specReadBack = assertInstanceOf(ReportSpecProperties.class,
                                                                 explorer.element("/elements/" + reportSpecGUID, new GetRequestBody()).getProperties());

            assertEquals("Asset", specReadBack.getTargetTypeName());
            assertEquals(List.of("MD", "JSON"), specReadBack.getOutputTypes());
            assertEquals(Boolean.TRUE, specReadBack.getIncludePreamble());

            ReportProperties reportReadBack = assertInstanceOf(ReportProperties.class,
                                                               explorer.element("/elements/" + reportGUID, new GetRequestBody()).getProperties());

            assertEquals("MD", reportReadBack.getOutputFormat());
            assertEquals(reportProperties.getReportParameters(), reportReadBack.getReportParameters());

            /*
             * ReportTypeInstance
             */
            String reportTypeInstancePath = "/report-types/" + reportSpecGUID + "/report-type-instances/" + reportGUID;

            dataDesigner.call(reportTypeInstancePath + "/attach",
                              DesignFvtSupport.relationship(DesignFvtSupport.labeled(new ReportTypeInstanceProperties(), "generated from")));

            RelatedMetadataElementSummary instance = DesignFvtSupport.assertLinked(explorer, "/elements/" + reportSpecGUID,
                                                                                   OpenMetadataType.REPORT_TYPE_INSTANCE_RELATIONSHIP.typeName, reportGUID);

            DesignFvtSupport.assertRelationshipProperties(reportTypeInstancePath, DesignFvtSupport.labeled(new ReportTypeInstanceProperties(), "generated from"), instance);

            OpenMetadataRootElement report = explorer.element("/elements/" + reportGUID, new GetRequestBody());

            assertNotNull(report.getDerivedFromReportType(), "no derivedFromReportType: " + DesignFvtSupport.describe(report));
            assertEquals(reportSpecGUID, report.getDerivedFromReportType().getRelatedElement().getElementHeader().getGUID());
            assertNotNull(explorer.element("/elements/" + reportSpecGUID, new GetRequestBody()).getReportTypeInstances(), "no reportTypeInstances");

            dataDesigner.call(reportTypeInstancePath + "/detach", new DeleteRelationshipRequestBody());

            DesignFvtSupport.assertNotLinked(explorer, "/elements/" + reportSpecGUID, OpenMetadataType.REPORT_TYPE_INSTANCE_RELATIONSHIP.typeName, reportGUID);

            /*
             * ReportRunOf
             */
            String reportRunPath = "/results-sets/" + resultsSetGUID + "/report-runs/" + reportGUID;

            ReportRunOfProperties reportRunOfProperties = DesignFvtSupport.labeled(new ReportRunOfProperties(), "run");

            reportRunOfProperties.setResultState("complete");
            reportRunOfProperties.setResultStateReason("all stages ran");
            reportRunOfProperties.setResultLocation("file://reports/customer-lineage.md");

            NewRelationshipRequestBody reportRunRequestBody = DesignFvtSupport.relationship(reportRunOfProperties);

            dataDesigner.call(reportRunPath + "/attach", reportRunRequestBody);

            RelatedMetadataElementSummary run = DesignFvtSupport.assertLinked(explorer, "/elements/" + reportGUID,
                                                                              OpenMetadataType.REPORT_RUN_OF_RELATIONSHIP.typeName, resultsSetGUID);

            ReportRunOfProperties runReadBack = assertInstanceOf(ReportRunOfProperties.class, run.getRelationshipProperties());

            assertEquals("complete", runReadBack.getResultState());
            assertEquals("all stages ran", runReadBack.getResultStateReason());
            assertEquals("file://reports/customer-lineage.md", runReadBack.getResultLocation());

            report = explorer.element("/elements/" + reportGUID, new GetRequestBody());

            assertNotNull(report.getUsesResultsSets(), "no usesResultsSets: " + DesignFvtSupport.describe(report));
            assertNotNull(explorer.element("/elements/" + resultsSetGUID, new GetRequestBody()).getUsedInReports(), "no usedInReports");

            dataDesigner.call(reportRunPath + "/detach", new DeleteRelationshipRequestBody());

            DesignFvtSupport.assertNotLinked(explorer, "/elements/" + reportGUID, OpenMetadataType.REPORT_RUN_OF_RELATIONSHIP.typeName, resultsSetGUID);
        }
        finally
        {
            assetMaker.call("/assets/" + reportGUID + "/delete", new DeleteElementRequestBody());
            ViewServicesFvtTestSupport.assertGone(explorer, "/elements/" + reportGUID);
            DesignFvtSupport.deleteAndCheck(collectionManager, "/collections/" + reportSpecGUID, "/collections/" + reportSpecGUID + "/retrieve");
            DesignFvtSupport.deleteAndCheck(collectionManager, "/collections/" + resultsSetGUID, "/collections/" + resultsSetGUID + "/retrieve");
        }
    }


    /**
     * A data folder layout specification and its path segment specifications are created, read back, updated,
     * found and copied from a template.  Each request returns only elements of its own type, although the two
     * types share a handler.
     */
    @Test
    @Order(14)
    void folderLayoutLifecycle()
    {
        String layoutName  = ViewServicesFvtTestSupport.qualifiedName("DataFolderLayoutSpecification", "sweep");
        String segmentName = ViewServicesFvtTestSupport.qualifiedName("PathSegmentSpecification", "design-point");

        DataFolderLayoutSpecificationProperties layoutProperties = new DataFolderLayoutSpecificationProperties();

        layoutProperties.setAppliesTo(List.of("DataFolder", "FileFolder"));

        String layoutGUID = createLayout(layoutProperties, "sweep");

        PathSegmentSpecificationProperties segmentProperties = new PathSegmentSpecificationProperties();

        segmentProperties.setSegmentType("directory");
        segmentProperties.setNamePattern("dp={n}_pressure={p}");
        segmentProperties.setTokenSeparator("_");
        segmentProperties.setKeySeparator("=");
        segmentProperties.setArtifactRole("design-point");

        String segmentGUID = createSegment(segmentProperties, "design-point");

        DataFolderLayoutSpecificationProperties layoutReadBack = assertInstanceOf(DataFolderLayoutSpecificationProperties.class,
                                                                                  DesignFvtSupport.assertReadable(dataDesigner, retrieve(LAYOUTS, layoutGUID), OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName, layoutName).getProperties());

        assertEquals(List.of("DataFolder", "FileFolder"), layoutReadBack.getAppliesTo());

        PathSegmentSpecificationProperties segmentReadBack = assertInstanceOf(PathSegmentSpecificationProperties.class,
                                                                              DesignFvtSupport.assertReadable(dataDesigner, retrieve(SEGMENTS, segmentGUID), OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName, segmentName).getProperties());

        assertEquals("directory", segmentReadBack.getSegmentType());
        assertEquals("dp={n}_pressure={p}", segmentReadBack.getNamePattern());
        assertEquals("_", segmentReadBack.getTokenSeparator());
        assertEquals("=", segmentReadBack.getKeySeparator());
        assertEquals("design-point", segmentReadBack.getArtifactRole());

        /*
         * A layout is not a path segment, so it is not returned by the path segment retrieve - and vice versa.
         */
        ViewServicesFvtTestSupport.assertGone(dataDesigner, retrieve(SEGMENTS, layoutGUID));
        ViewServicesFvtTestSupport.assertGone(dataDesigner, retrieve(LAYOUTS, segmentGUID));

        DataFolderLayoutSpecificationProperties layoutUpdate = new DataFolderLayoutSpecificationProperties();

        layoutUpdate.setDescription("Updated by DataDesignerFVT");

        assertTrue(dataDesigner.post(LAYOUTS + layoutGUID + "/update", DesignFvtSupport.update(layoutUpdate), BooleanResponse.class).getFlag(),
                   "updateDataFolderLayoutSpecification reported no change");

        PathSegmentSpecificationProperties segmentUpdate = new PathSegmentSpecificationProperties();

        segmentUpdate.setNamePattern("dp={n}");

        assertTrue(dataDesigner.post(SEGMENTS + segmentGUID + "/update", DesignFvtSupport.update(segmentUpdate), BooleanResponse.class).getFlag(),
                   "updatePathSegmentSpecification reported no change");

        layoutReadBack  = assertInstanceOf(DataFolderLayoutSpecificationProperties.class, read(LAYOUTS, layoutGUID).getProperties());
        segmentReadBack = assertInstanceOf(PathSegmentSpecificationProperties.class, read(SEGMENTS, segmentGUID).getProperties());

        assertEquals("Updated by DataDesignerFVT", layoutReadBack.getDescription());
        assertEquals(List.of("DataFolder", "FileFolder"), layoutReadBack.getAppliesTo(), "a merge update should keep appliesTo");
        assertEquals("dp={n}", segmentReadBack.getNamePattern());
        assertEquals("directory", segmentReadBack.getSegmentType(), "a merge update should keep the segment type");
        assertEquals("_", segmentReadBack.getTokenSeparator(), "a merge update should keep the token separator");

        DesignFvtSupport.assertContains(dataDesigner.elements("/data-folder-layout-specifications/by-name", DesignFvtSupport.byName(layoutName)),
                                        layoutGUID, "getDataFolderLayoutSpecificationsByName");
        DesignFvtSupport.assertContains(dataDesigner.elements("/path-segment-specifications/by-name", DesignFvtSupport.byName(segmentName)),
                                        segmentGUID, "getPathSegmentSpecificationsByName");
        DesignFvtSupport.assertContains(dataDesigner.elements("/path-segment-specifications/by-name", DesignFvtSupport.byName("dp={n}")),
                                        segmentGUID, "getPathSegmentSpecificationsByName (name pattern)");

        List<OpenMetadataRootElement> foundLayouts  = dataDesigner.elements("/data-folder-layout-specifications/by-search-string", DesignFvtSupport.runSearch());
        List<OpenMetadataRootElement> foundSegments = dataDesigner.elements("/path-segment-specifications/by-search-string", DesignFvtSupport.runSearch());

        DesignFvtSupport.assertContains(foundLayouts, layoutGUID, "findDataFolderLayoutSpecifications");
        DesignFvtSupport.assertNotContains(foundLayouts, segmentGUID, "findDataFolderLayoutSpecifications returned a path segment");
        DesignFvtSupport.assertContains(foundSegments, segmentGUID, "findPathSegmentSpecifications");
        DesignFvtSupport.assertNotContains(foundSegments, layoutGUID, "findPathSegmentSpecifications returned a layout");

        DataFolderLayoutSpecificationProperties layoutCopyProperties = new DataFolderLayoutSpecificationProperties();
        String                                  layoutCopyName       = ViewServicesFvtTestSupport.qualifiedName("DataFolderLayoutSpecification", "sweep-copy");

        layoutCopyProperties.setQualifiedName(layoutCopyName);

        String layoutCopyGUID = dataDesigner.create("/data-folder-layout-specifications/from-template", DesignFvtSupport.fromTemplate(layoutGUID, layoutCopyProperties));

        createdLayouts.add(layoutCopyGUID);
        assertNotEquals(layoutGUID, layoutCopyGUID);

        OpenMetadataRootElement layoutCopy = DesignFvtSupport.assertReadable(dataDesigner, retrieve(LAYOUTS, layoutCopyGUID), OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName, layoutCopyName);

        assertEquals(List.of("DataFolder", "FileFolder"), assertInstanceOf(DataFolderLayoutSpecificationProperties.class, layoutCopy.getProperties()).getAppliesTo(),
                     "the copy should take the template's appliesTo");

        PathSegmentSpecificationProperties segmentCopyProperties = new PathSegmentSpecificationProperties();
        String                             segmentCopyName       = ViewServicesFvtTestSupport.qualifiedName("PathSegmentSpecification", "design-point-copy");

        segmentCopyProperties.setQualifiedName(segmentCopyName);

        String segmentCopyGUID = dataDesigner.create("/path-segment-specifications/from-template", DesignFvtSupport.fromTemplate(segmentGUID, segmentCopyProperties));

        createdSegments.add(segmentCopyGUID);
        assertNotEquals(segmentGUID, segmentCopyGUID);

        OpenMetadataRootElement segmentCopy = DesignFvtSupport.assertReadable(dataDesigner, retrieve(SEGMENTS, segmentCopyGUID), OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName, segmentCopyName);

        assertEquals("dp={n}", assertInstanceOf(PathSegmentSpecificationProperties.class, segmentCopy.getProperties()).getNamePattern(),
                     "the copy should take the template's name pattern");
    }


    /**
     * The relationships inside a folder layout: PathGrammar declares a path segment in a layout;
     * AllowedPathSegment, RequiredPathSegment and UncheckedPathSegment say what may, must and need not be checked
     * inside a folder (the layout for the top-level folder, a directory path segment below it);
     * PathSegmentToken names the data field behind a token in a segment's name pattern; DataFieldValue links a
     * data field to a value found for it; and DataFolderLayoutExtension layers one layout on another.  Each
     * relationship's own properties are returned with it and each end appears in its named list.
     */
    @Test
    @Order(15)
    void folderLayoutRelationships()
    {
        String layoutGUID     = createLayout(new DataFolderLayoutSpecificationProperties(), "study");
        String baseLayoutGUID = createLayout(new DataFolderLayoutSpecificationProperties(), "study-base");

        PathSegmentSpecificationProperties directoryProperties = new PathSegmentSpecificationProperties();

        directoryProperties.setSegmentType("directory");
        directoryProperties.setNamePattern("run_{id}");

        String directoryGUID = createSegment(directoryProperties, "run-directory");

        PathSegmentSpecificationProperties fileProperties = new PathSegmentSpecificationProperties();

        fileProperties.setSegmentType("file");
        fileProperties.setNamePattern("results_{id}.csv");

        String fileGUID = createSegment(fileProperties, "results-file");

        DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                            LAYOUTS + layoutGUID + "/path-grammar/" + directoryGUID,
                                            retrieve(LAYOUTS, layoutGUID),
                                            OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName,
                                            directoryGUID,
                                            DesignFvtSupport.labeled(new PathGrammarProperties(), "declares"));

        DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                            LAYOUTS + layoutGUID + "/extended-data-folder-layouts/" + baseLayoutGUID,
                                            retrieve(LAYOUTS, layoutGUID),
                                            OpenMetadataType.DATA_FOLDER_LAYOUT_EXTENSION_RELATIONSHIP.typeName,
                                            baseLayoutGUID,
                                            DesignFvtSupport.labeled(new DataFolderLayoutExtensionProperties(), "extends"));

        /*
         * The top-level folder is the layout; the folder below it is the directory path segment.
         */
        AllowedPathSegmentProperties allowedProperties = DesignFvtSupport.labeled(new AllowedPathSegmentProperties(), "allowed");

        allowedProperties.setMultiple(true);
        allowedProperties.setBasis("convention");
        allowedProperties.setConfidence(90);

        dataDesigner.call(FOLDERS + layoutGUID + "/allowed-path-segments/" + directoryGUID + "/attach", DesignFvtSupport.relationship(allowedProperties));

        RequiredPathSegmentProperties requiredProperties = DesignFvtSupport.labeled(new RequiredPathSegmentProperties(), "required");

        requiredProperties.setForEachTokens(List.of("id"));
        requiredProperties.setWhenPresent("run.log");
        requiredProperties.setWhenAbsent(List.of("SKIPPED"));
        requiredProperties.setCategory("standard");
        requiredProperties.setBasis("specification");
        requiredProperties.setConfidence(100);

        dataDesigner.call(FOLDERS + directoryGUID + "/required-path-segments/" + fileGUID + "/attach", DesignFvtSupport.relationship(requiredProperties));

        UncheckedPathSegmentProperties uncheckedProperties = DesignFvtSupport.labeled(new UncheckedPathSegmentProperties(), "unchecked");

        uncheckedProperties.setBasis("convention");
        uncheckedProperties.setConfidence(50);

        dataDesigner.call(FOLDERS + layoutGUID + "/unchecked-path-segments/" + fileGUID + "/attach", DesignFvtSupport.relationship(uncheckedProperties));

        PathSegmentTokenProperties tokenProperties = DesignFvtSupport.labeled(new PathSegmentTokenProperties(), "run identifier");

        tokenProperties.setTokenName("id");
        tokenProperties.setPosition(1);
        tokenProperties.setRecordValue(true);
        tokenProperties.setTokenKey("run");
        tokenProperties.setOptional(true);
        tokenProperties.setWhenTokenName("datatype");
        tokenProperties.setWhenValues(List.of("func", "dwi"));
        tokenProperties.setRequiredWhenTokenName("suffix");
        tokenProperties.setRequiredWhenValues(List.of("bold"));

        dataDesigner.call(SEGMENTS + directoryGUID + "/path-segment-tokens/" + dataFieldGUID + "/attach", DesignFvtSupport.relationship(tokenProperties));

        /*
         * PathSegmentContent links the file to the data structure that describes the fields of its content.
         */
        String contentStructureGUID = createDataStructure("results-content");

        dataDesigner.call(SEGMENTS + fileGUID + "/path-segment-contents/" + contentStructureGUID + "/attach",
                          DesignFvtSupport.relationship(DesignFvtSupport.labeled(new PathSegmentContentProperties(), "CT-results")));

        DataValueProperties dataValueProperties = new DataValueProperties();

        dataValueProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("DataValue", "run-identifier-42"));
        dataValueProperties.setDisplayName("42");

        String dataValueGUID = dataEngineer.create("/data-values", DesignFvtSupport.newElement(dataValueProperties));

        try
        {
            dataDesigner.call(DATA_FIELDS + dataFieldGUID + "/data-field-values/" + dataValueGUID + "/attach",
                              DesignFvtSupport.relationship(DesignFvtSupport.labeled(new DataFieldValueProperties(), "value")));

            /*
             * Each relationship is returned with its own properties ...
             */
            AllowedPathSegmentProperties allowedReadBack = assertInstanceOf(AllowedPathSegmentProperties.class,
                                                                            DesignFvtSupport.assertLinked(dataDesigner, retrieve(LAYOUTS, layoutGUID), OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, directoryGUID).getRelationshipProperties());

            assertEquals(Boolean.TRUE, allowedReadBack.getMultiple());
            assertEquals("convention", allowedReadBack.getBasis());
            assertEquals(90, allowedReadBack.getConfidence());
            assertEquals("allowed", allowedReadBack.getLabel());

            RequiredPathSegmentProperties requiredReadBack = assertInstanceOf(RequiredPathSegmentProperties.class,
                                                                              DesignFvtSupport.assertLinked(dataDesigner, retrieve(SEGMENTS, directoryGUID), OpenMetadataType.REQUIRED_PATH_SEGMENT_RELATIONSHIP.typeName, fileGUID).getRelationshipProperties());

            assertEquals(List.of("id"), requiredReadBack.getForEachTokens());
            assertEquals("run.log", requiredReadBack.getWhenPresent());
            assertEquals(List.of("SKIPPED"), requiredReadBack.getWhenAbsent());
            assertEquals("standard", requiredReadBack.getCategory());
            assertEquals("specification", requiredReadBack.getBasis());
            assertEquals(100, requiredReadBack.getConfidence());

            UncheckedPathSegmentProperties uncheckedReadBack = assertInstanceOf(UncheckedPathSegmentProperties.class,
                                                                                DesignFvtSupport.assertLinked(dataDesigner, retrieve(LAYOUTS, layoutGUID), OpenMetadataType.UNCHECKED_PATH_SEGMENT_RELATIONSHIP.typeName, fileGUID).getRelationshipProperties());

            assertEquals("convention", uncheckedReadBack.getBasis());
            assertEquals(50, uncheckedReadBack.getConfidence());

            PathSegmentTokenProperties tokenReadBack = assertInstanceOf(PathSegmentTokenProperties.class,
                                                                        DesignFvtSupport.assertLinked(dataDesigner, retrieve(SEGMENTS, directoryGUID), OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName, dataFieldGUID).getRelationshipProperties());

            assertEquals("id", tokenReadBack.getTokenName());
            assertEquals(1, tokenReadBack.getPosition());
            assertEquals(Boolean.TRUE, tokenReadBack.getRecordValue());
            assertEquals("run", tokenReadBack.getTokenKey());
            assertEquals(Boolean.TRUE, tokenReadBack.getOptional());
            assertEquals("datatype", tokenReadBack.getWhenTokenName());
            assertEquals(List.of("func", "dwi"), tokenReadBack.getWhenValues());
            assertEquals("suffix", tokenReadBack.getRequiredWhenTokenName());
            assertEquals(List.of("bold"), tokenReadBack.getRequiredWhenValues());

            PathSegmentContentProperties contentReadBack = assertInstanceOf(PathSegmentContentProperties.class,
                                                                            DesignFvtSupport.assertLinked(dataDesigner, retrieve(SEGMENTS, fileGUID), OpenMetadataType.PATH_SEGMENT_CONTENT_RELATIONSHIP.typeName, contentStructureGUID).getRelationshipProperties());

            assertEquals("CT-results", contentReadBack.getLabel());

            DesignFvtSupport.assertLinked(dataDesigner, retrieve(DATA_FIELDS, dataFieldGUID), OpenMetadataType.DATA_FIELD_VALUE_RELATIONSHIP.typeName, dataValueGUID);

            /*
             * ... and each end is in its named list.
             */
            OpenMetadataRootElement layout    = read(LAYOUTS, layoutGUID);
            OpenMetadataRootElement directory = read(SEGMENTS, directoryGUID);
            OpenMetadataRootElement file      = read(SEGMENTS, fileGUID);
            OpenMetadataRootElement dataField = read(DATA_FIELDS, dataFieldGUID);

            assertEquals(List.of(directoryGUID), relatedGUIDs(layout.getAllowedPathSegments()), "allowedPathSegments: " + DesignFvtSupport.describe(layout));
            assertEquals(List.of(fileGUID), relatedGUIDs(layout.getUncheckedPathSegments()), "uncheckedPathSegments: " + DesignFvtSupport.describe(layout));
            assertEquals(List.of(layoutGUID), relatedGUIDs(directory.getAllowedWithinFolders()), "allowedWithinFolders: " + DesignFvtSupport.describe(directory));
            assertEquals(List.of(fileGUID), relatedGUIDs(directory.getRequiredPathSegments()), "requiredPathSegments: " + DesignFvtSupport.describe(directory));
            assertEquals(List.of(dataFieldGUID), relatedGUIDs(directory.getPathSegmentTokens()), "pathSegmentTokens: " + DesignFvtSupport.describe(directory));
            assertEquals(List.of(directoryGUID), relatedGUIDs(file.getRequiredWithinFolders()), "requiredWithinFolders: " + DesignFvtSupport.describe(file));
            assertEquals(List.of(layoutGUID), relatedGUIDs(file.getUncheckedWithinFolders()), "uncheckedWithinFolders: " + DesignFvtSupport.describe(file));
            assertEquals(List.of(directoryGUID), relatedGUIDs(dataField.getTokenInPathSegments()), "tokenInPathSegments: " + DesignFvtSupport.describe(dataField));
            assertEquals(List.of(dataValueGUID), relatedGUIDs(dataField.getDataFieldValues()), "dataFieldValues: " + DesignFvtSupport.describe(dataField));
            assertEquals(List.of(contentStructureGUID), relatedGUIDs(file.getPathSegmentContents()), "pathSegmentContents: " + DesignFvtSupport.describe(file));
            assertEquals(List.of(fileGUID), relatedGUIDs(read(DATA_STRUCTURES, contentStructureGUID).getContentOfPathSegments()), "contentOfPathSegments");

            dataDesigner.call(FOLDERS + layoutGUID + "/allowed-path-segments/" + directoryGUID + "/detach", new DeleteRelationshipRequestBody());
            dataDesigner.call(FOLDERS + directoryGUID + "/required-path-segments/" + fileGUID + "/detach", new DeleteRelationshipRequestBody());
            dataDesigner.call(FOLDERS + layoutGUID + "/unchecked-path-segments/" + fileGUID + "/detach", new DeleteRelationshipRequestBody());
            dataDesigner.call(SEGMENTS + directoryGUID + "/path-segment-tokens/" + dataFieldGUID + "/detach", new DeleteRelationshipRequestBody());
            dataDesigner.call(SEGMENTS + fileGUID + "/path-segment-contents/" + contentStructureGUID + "/detach", new DeleteRelationshipRequestBody());
            dataDesigner.call(DATA_FIELDS + dataFieldGUID + "/data-field-values/" + dataValueGUID + "/detach", new DeleteRelationshipRequestBody());

            DesignFvtSupport.assertNotLinked(dataDesigner, retrieve(LAYOUTS, layoutGUID), OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, directoryGUID);
            DesignFvtSupport.assertNotLinked(dataDesigner, retrieve(SEGMENTS, directoryGUID), OpenMetadataType.REQUIRED_PATH_SEGMENT_RELATIONSHIP.typeName, fileGUID);
            DesignFvtSupport.assertNotLinked(dataDesigner, retrieve(SEGMENTS, fileGUID), OpenMetadataType.PATH_SEGMENT_CONTENT_RELATIONSHIP.typeName, contentStructureGUID);
            DesignFvtSupport.assertNotLinked(dataDesigner, retrieve(LAYOUTS, layoutGUID), OpenMetadataType.UNCHECKED_PATH_SEGMENT_RELATIONSHIP.typeName, fileGUID);
            DesignFvtSupport.assertNotLinked(dataDesigner, retrieve(SEGMENTS, directoryGUID), OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName, dataFieldGUID);
            DesignFvtSupport.assertNotLinked(dataDesigner, retrieve(DATA_FIELDS, dataFieldGUID), OpenMetadataType.DATA_FIELD_VALUE_RELATIONSHIP.typeName, dataValueGUID);
        }
        finally
        {
            DesignFvtSupport.deleteAndCheck(dataEngineer, "/data-values/" + dataValueGUID, "/data-values/" + dataValueGUID + "/retrieve");
        }
    }


    /**
     * The relationships that tie a folder layout to the rest of the catalog: DataFolderLayoutDefinition links the
     * layout standard rule (created with Governance Officer) to the layout it requires, and
     * DirectorySchemaTypeDefinition and PathSegmentDefinition link the layout and its path segments to the
     * directory schema type and path segment attributes (created with Schema Maker) that record the path names
     * matched against them.
     */
    @Test
    @Order(16)
    void folderLayoutDefinitions()
    {
        String layoutGUID = createLayout(new DataFolderLayoutSpecificationProperties(), "catalogued-study");

        PathSegmentSpecificationProperties segmentProperties = new PathSegmentSpecificationProperties();

        segmentProperties.setSegmentType("file");
        segmentProperties.setNamePattern("{name}.csv");

        String segmentGUID = createSegment(segmentProperties, "catalogued-file");

        LayoutStandardRuleProperties ruleProperties = new LayoutStandardRuleProperties();

        ruleProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("LayoutStandardRule", "study-layout"));
        ruleProperties.setDisplayName("Study layout rule");

        String ruleGUID = governanceOfficer.create("/governance-definitions", DesignFvtSupport.newElement(ruleProperties));

        DirectorySchemaTypeProperties schemaTypeProperties = new DirectorySchemaTypeProperties();

        schemaTypeProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("DirectorySchemaType", "study-paths"));
        schemaTypeProperties.setDisplayName("Study paths");

        String schemaTypeGUID = schemaMaker.create("/schema-types", DesignFvtSupport.newElement(schemaTypeProperties));

        PathSegmentAttributeProperties attributeProperties = new PathSegmentAttributeProperties();

        attributeProperties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("PathSegmentAttribute", "results.csv"));
        attributeProperties.setDisplayName("results.csv");
        attributeProperties.setSegmentType("file");
        attributeProperties.setNamePattern("results.csv");

        String attributeGUID = schemaMaker.create("/schema-attributes", DesignFvtSupport.newElement(attributeProperties));

        try
        {
            DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                                "/governance-definitions/" + ruleGUID + "/data-folder-layout-definitions/" + layoutGUID,
                                                retrieve(LAYOUTS, layoutGUID),
                                                OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName,
                                                ruleGUID,
                                                DesignFvtSupport.labeled(new DataFolderLayoutDefinitionProperties(), "required layout"));

            DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                                LAYOUTS + layoutGUID + "/directory-schema-type-definitions/" + schemaTypeGUID,
                                                retrieve(LAYOUTS, layoutGUID),
                                                OpenMetadataType.DIRECTORY_SCHEMA_TYPE_DEFINITION_RELATIONSHIP.typeName,
                                                schemaTypeGUID,
                                                DesignFvtSupport.labeled(new DirectorySchemaTypeDefinitionProperties(), "matched"));

            DesignFvtSupport.linkCheckAndDetach(dataDesigner,
                                                SEGMENTS + segmentGUID + "/path-segment-definitions/" + attributeGUID,
                                                retrieve(SEGMENTS, segmentGUID),
                                                OpenMetadataType.PATH_SEGMENT_DEFINITION_RELATIONSHIP.typeName,
                                                attributeGUID,
                                                DesignFvtSupport.labeled(new PathSegmentDefinitionProperties(), "matched"));
        }
        finally
        {
            DesignFvtSupport.deleteAndCheck(schemaMaker, "/schema-attributes/" + attributeGUID, "/schema-attributes/" + attributeGUID + "/retrieve");
            DesignFvtSupport.deleteAndCheck(schemaMaker, "/schema-types/" + schemaTypeGUID, "/schema-types/" + schemaTypeGUID + "/retrieve");
            DesignFvtSupport.deleteAndCheck(governanceOfficer, "/governance-definitions/" + ruleGUID, "/governance-definitions/" + ruleGUID + "/retrieve");
        }
    }


    /**
     * Delete everything this class created; deleted elements are no longer found.
     */
    @Test
    @Order(99)
    void deleteEverything()
    {
        for (String guid : createdDataFields)
        {
            DesignFvtSupport.deleteAndCheck(dataDesigner, DATA_FIELDS + guid, retrieve(DATA_FIELDS, guid));
        }

        for (String guid : createdDataStructures)
        {
            DesignFvtSupport.deleteAndCheck(dataDesigner, DATA_STRUCTURES + guid, retrieve(DATA_STRUCTURES, guid));
        }

        for (String guid : createdSpecifications)
        {
            DesignFvtSupport.deleteAndCheck(dataDesigner, DVS + guid, retrieve(DVS, guid));
        }

        for (String guid : createdSegments)
        {
            DesignFvtSupport.deleteAndCheck(dataDesigner, SEGMENTS + guid, retrieve(SEGMENTS, guid));
        }

        for (String guid : createdLayouts)
        {
            DesignFvtSupport.deleteAndCheck(dataDesigner, LAYOUTS + guid, retrieve(LAYOUTS, guid));
        }

        if (dataStructureGUID != null)
        {
            DesignFvtSupport.assertNotContains(dataDesigner.elements("/data-structures/by-search-string", DesignFvtSupport.runSearch()),
                                               dataStructureGUID, "findDataStructures after delete");
        }

        if (dataFieldGUID != null)
        {
            DesignFvtSupport.assertNotContains(dataDesigner.elements("/data-fields/by-search-string", DesignFvtSupport.runSearch()),
                                               dataFieldGUID, "findDataFields after delete");
        }

        if (specificationGUID != null)
        {
            DesignFvtSupport.assertNotContains(dataDesigner.elements("/data-value-specifications/by-search-string", DesignFvtSupport.runSearch()),
                                               specificationGUID, "findDataValueSpecifications after delete");
        }
    }


    /*
     * Helpers
     */

    private static String createDataStructure(String name)
    {
        DataStructureProperties properties = new DataStructureProperties();

        properties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("DataStructure", name));
        properties.setDisplayName(name);

        String guid = dataDesigner.create("/data-structures", DesignFvtSupport.newElement(properties));

        createdDataStructures.add(0, guid);

        return guid;
    }


    private static String createDataField(String name)
    {
        DataFieldProperties properties = new DataFieldProperties();

        properties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("DataField", name));
        properties.setDisplayName(name);

        String guid = dataDesigner.create("/data-fields", DesignFvtSupport.newElement(properties));

        createdDataFields.add(0, guid);

        return guid;
    }


    private static String createSpecification(DataValueSpecificationProperties properties,
                                              String                           name)
    {
        properties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName(properties.getTypeName(), name));
        properties.setDisplayName(name);

        String guid = dataDesigner.create("/data-value-specifications", DesignFvtSupport.newElement(properties));

        createdSpecifications.add(0, guid);

        return guid;
    }


    private static String createLayout(DataFolderLayoutSpecificationProperties properties,
                                       String                                  name)
    {
        properties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("DataFolderLayoutSpecification", name));
        properties.setDisplayName(name);

        String guid = dataDesigner.create("/data-folder-layout-specifications", DesignFvtSupport.newElement(properties));

        createdLayouts.add(0, guid);

        return guid;
    }


    private static String createSegment(PathSegmentSpecificationProperties properties,
                                        String                             name)
    {
        properties.setQualifiedName(ViewServicesFvtTestSupport.qualifiedName("PathSegmentSpecification", name));
        properties.setDisplayName(name);

        String guid = dataDesigner.create("/path-segment-specifications", DesignFvtSupport.newElement(properties));

        createdSegments.add(0, guid);

        return guid;
    }


    private static List<String> relatedGUIDs(List<RelatedMetadataElementSummary> relatedElements)
    {
        List<String> guids = new ArrayList<>();

        if (relatedElements != null)
        {
            for (RelatedMetadataElementSummary relatedElement : relatedElements)
            {
                guids.add(relatedElement.getRelatedElement().getElementHeader().getGUID());
            }
        }

        return guids;
    }


    private static OpenMetadataRootElement read(String collection,
                                                String guid)
    {
        return dataDesigner.element(retrieve(collection, guid), new GetRequestBody());
    }


    private static String retrieve(String collection,
                                   String guid)
    {
        return collection + guid + "/retrieve";
    }
}
