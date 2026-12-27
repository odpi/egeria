/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.postgresfvt;

import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementOriginCategory;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The elements catalogued beneath a database server.  They can be created here, with the same structure, anchors and
 * home metadata collections as those created by the cataloguers, or created by the cataloguers and recorded here.  Either
 * way, this class knows what should have gone when the server is deleted.
 */
class CatalogContents
{
    private final PropertyHelper      propertyHelper = new PropertyHelper();
    private final Map<String, String> qualifiedNames = new LinkedHashMap<>();
    private final Set<String>         externalSourceGUIDs = new HashSet<>();
    private final OpenMetadataStore   openMetadataStore;
    private final String              serverGUID;


    /**
     * Constructor
     *
     * @param openMetadataStore client to the repository
     * @param serverGUID unique identifier of the database server
     */
    CatalogContents(OpenMetadataStore openMetadataStore,
                    String            serverGUID)
    {
        this.openMetadataStore = openMetadataStore;
        this.serverGUID        = serverGUID;
    }


    /**
     * Return the metadata collection for an external source, in the way that an integration daemon does for a connector.
     *
     * @param externalSourceName name of the external source
     * @param catalogTargetGUID unique identifier of the element that is being catalogued
     * @return unique identifier of the metadata collection
     * @throws Exception problem using the repository
     */
    static String getMetadataCollectionGUID(String externalSourceName,
                                            String catalogTargetGUID) throws Exception
    {
        return ConnectorContextFactory.newContext()
                                      .getAssetClient(OpenMetadataType.METADATA_COLLECTION.typeName)
                                      .setUpMetadataSource(externalSourceName,
                                                           catalogTargetGUID,
                                                           PostgresFvtTestSupport.TEST_MARKER,
                                                           OMAGPlatformExtension.USER_ID,
                                                           ElementOriginCategory.EXTERNAL_SOURCE);
    }


    /**
     * Return the server's database manager, which is created with the server from its template.
     *
     * @return database manager
     * @throws Exception problem using the repository
     */
    OpenMetadataElement getDatabaseManager() throws Exception
    {
        for (OpenMetadataElement capability : getRelated(serverGUID, 1, OpenMetadataType.SUPPORTED_SOFTWARE_CAPABILITY_RELATIONSHIP.typeName))
        {
            if (OpenMetadataType.DATABASE_MANAGER.typeName.equals(capability.getType().getTypeName()))
            {
                return capability;
            }
        }

        throw new AssertionError("Server " + serverGUID + " has no database manager.");
    }


    /**
     * Return the databases that are catalogued for the server.
     *
     * @return list of databases
     * @throws Exception problem using the repository
     */
    List<OpenMetadataElement> getDatabases() throws Exception
    {
        return getRelated(getDatabaseManager().getElementGUID(), 1, OpenMetadataType.CAPABILITY_ASSET_USE_RELATIONSHIP.typeName);
    }


    /**
     * Add a database to the server.  A server cataloguer creates these for the local cohort.
     *
     * @param databaseName name of the database
     * @return unique identifier of the database
     * @throws Exception problem using the repository
     */
    String addDatabase(String databaseName) throws Exception
    {
        OpenMetadataElement databaseManager = getDatabaseManager();

        return addElement(OpenMetadataType.RELATIONAL_DATABASE.typeName,
                          getQualifiedName(databaseManager) + "::" + databaseName,
                          databaseName,
                          serverGUID,
                          databaseManager.getElementGUID(),
                          OpenMetadataType.CAPABILITY_ASSET_USE_RELATIONSHIP.typeName,
                          true,
                          null,
                          null);
    }


    /**
     * Add a schema, that has one table with one column, to a database.  The JDBC Database Cataloguer creates these for an
     * external source.
     *
     * @param databaseGUID unique identifier of the database
     * @param databaseQualifiedName unique name of the database
     * @param schemaName name of the schema
     * @param externalSourceGUID unique identifier of the metadata collection
     * @param externalSourceName name of the metadata collection
     * @throws Exception problem using the repository
     */
    void addSchema(String databaseGUID,
                   String databaseQualifiedName,
                   String schemaName,
                   String externalSourceGUID,
                   String externalSourceName) throws Exception
    {
        String schemaQualifiedName = databaseQualifiedName + "::" + schemaName;

        String schemaGUID = addElement(OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, schemaQualifiedName, schemaName, databaseGUID,
                                       databaseGUID, OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName, false,
                                       externalSourceGUID, externalSourceName);

        String schemaTypeGUID = addElement(OpenMetadataType.RELATIONAL_DB_SCHEMA_TYPE.typeName, schemaQualifiedName + "_schemaType", schemaName, databaseGUID,
                                           schemaGUID, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName, true,
                                           externalSourceGUID, externalSourceName);

        String tableGUID = addElement(OpenMetadataType.RELATIONAL_TABLE.typeName, schemaQualifiedName + "::orders", "orders", databaseGUID,
                                      schemaTypeGUID, OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName, true,
                                      externalSourceGUID, externalSourceName);

        addElement(OpenMetadataType.RELATIONAL_COLUMN.typeName, schemaQualifiedName + "::orders::id", "id", databaseGUID,
                   tableGUID, OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName, true,
                   externalSourceGUID, externalSourceName);
    }


    /**
     * Record an element that was created by a cataloguer or governance service.
     *
     * @param elementGUID unique identifier of the element
     * @throws Exception problem using the repository
     */
    void addExisting(String elementGUID) throws Exception
    {
        OpenMetadataElement element = openMetadataStore.getMetadataElementByGUID(elementGUID);

        assertNotNull(element, "Element " + elementGUID + " is not in the repository.");

        qualifiedNames.put(elementGUID, getQualifiedName(element));

        if (element.getOrigin().getOriginCategory() == ElementOriginCategory.EXTERNAL_SOURCE)
        {
            externalSourceGUIDs.add(element.getOrigin().getHomeMetadataCollectionId());
        }
    }


    /**
     * Record a database that was catalogued by the cataloguers, with its schemas, tables and columns.
     *
     * @param databaseGUID unique identifier of the database
     * @return number of tables and views that were found
     * @throws Exception problem using the repository
     */
    int addCataloguedDatabase(String databaseGUID) throws Exception
    {
        int tableCount = 0;

        addExisting(databaseGUID);

        for (OpenMetadataElement schema : getRelated(databaseGUID, 2, OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName))
        {
            addExisting(schema.getElementGUID());

            for (OpenMetadataElement schemaType : getRelated(schema.getElementGUID(), 1, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName))
            {
                addExisting(schemaType.getElementGUID());

                for (OpenMetadataElement table : getRelated(schemaType.getElementGUID(), 1, OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName))
                {
                    addExisting(table.getElementGUID());
                    tableCount++;

                    for (OpenMetadataElement column : getRelated(table.getElementGUID(), 1, OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName))
                    {
                        addExisting(column.getElementGUID());
                    }
                }
            }
        }

        return tableCount;
    }


    /**
     * Return the unique name of a recorded element.
     *
     * @param elementGUID unique identifier of the element
     * @return qualified name
     */
    String getQualifiedName(String elementGUID)
    {
        return qualifiedNames.get(elementGUID);
    }


    /**
     * Return the home metadata collections of the recorded elements that come from an external source.
     *
     * @return set of unique identifiers
     */
    Set<String> getExternalSourceGUIDs()
    {
        return externalSourceGUIDs;
    }


    /**
     * Check that none of the recorded elements are still in the repository.
     *
     * @throws Exception problem using the repository
     */
    void assertAllDeleted() throws Exception
    {
        List<String> remaining = new ArrayList<>();

        for (String qualifiedName : qualifiedNames.values())
        {
            if (openMetadataStore.getMetadataElementByUniqueName(qualifiedName, OpenMetadataProperty.QUALIFIED_NAME.name) != null)
            {
                remaining.add(qualifiedName);
            }
        }

        assertEquals(List.of(), remaining, "These elements should have been deleted with their server.");
    }


    /**
     * Remove whatever a failed test left behind.
     */
    void purge()
    {
        for (String externalSourceGUID : externalSourceGUIDs)
        {
            PostgresFvtTestSupport.purgeElement(openMetadataStore, serverGUID, externalSourceGUID, null);
        }

        PostgresFvtTestSupport.purgeElement(openMetadataStore, serverGUID);
    }


    private String getQualifiedName(OpenMetadataElement element)
    {
        return PostgresFvtTestSupport.getStringProperty(element, OpenMetadataProperty.QUALIFIED_NAME.name);
    }


    private String addElement(String  typeName,
                              String  qualifiedName,
                              String  displayName,
                              String  anchorGUID,
                              String  parentGUID,
                              String  parentRelationshipTypeName,
                              boolean parentAtEnd1,
                              String  externalSourceGUID,
                              String  externalSourceName) throws Exception
    {
        NewElementOptions newElementOptions = new NewElementOptions(openMetadataStore.getMetadataSourceOptions());

        newElementOptions.setExternalSourceGUID(externalSourceGUID);
        newElementOptions.setExternalSourceName(externalSourceName);
        newElementOptions.setIsOwnAnchor(false);
        newElementOptions.setAnchorGUID(anchorGUID);
        newElementOptions.setParentGUID(parentGUID);
        newElementOptions.setParentRelationshipTypeName(parentRelationshipTypeName);
        newElementOptions.setParentAtEnd1(parentAtEnd1);

        NewElementProperties properties = new NewElementProperties(propertyHelper.addStringProperty(propertyHelper.addStringProperty(null,
                                                                                                                                     OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                                                                     qualifiedName),
                                                                                                    OpenMetadataProperty.DISPLAY_NAME.name,
                                                                                                    displayName));

        String elementGUID = openMetadataStore.createMetadataElementInStore(typeName, newElementOptions, null, properties, null);

        addExisting(elementGUID);

        return elementGUID;
    }


    private List<OpenMetadataElement> getRelated(String elementGUID,
                                                 int    startingAtEnd,
                                                 String relationshipTypeName) throws Exception
    {
        List<OpenMetadataElement>  elements        = new ArrayList<>();
        RelatedMetadataElementList relatedElements = openMetadataStore.getRelatedMetadataElements(elementGUID,
                                                                                                  startingAtEnd,
                                                                                                  relationshipTypeName,
                                                                                                  0,
                                                                                                  PostgresFvtTestSupport.MAX_PAGE_SIZE);

        if ((relatedElements != null) && (relatedElements.getElementList() != null))
        {
            for (RelatedMetadataElement relatedElement : relatedElements.getElementList())
            {
                elements.add(relatedElement.getElement());
            }
        }

        return elements;
    }
}
