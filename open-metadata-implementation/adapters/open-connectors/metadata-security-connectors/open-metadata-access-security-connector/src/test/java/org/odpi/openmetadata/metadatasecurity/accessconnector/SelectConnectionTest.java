/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.metadatasecurity.accessconnector;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.properties.users.AccessOperation;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityProxy;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstancePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.PrimitivePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.PrimitiveDefCategory;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.testng.annotations.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.expectThrows;

/**
 * When an asset has more than one connection, the connector returns one that the user may read.  A connection name
 * chooses between them, but never gives access to a connection that the user may not read.
 */
public class SelectConnectionTest
{
    /*
     * Enough attempts that a random choice between three connections would be seen to vary: the chance of a
     * particular connection being missed, or being returned every time by luck, is negligible.
     */
    private static final int ATTEMPTS = 200;

    private final OMRSRepositoryHelper repositoryHelper = this.getRepositoryHelper();

    private final EntityDetail asset   = this.getEntity("asset", "Asset");
    private final EntityDetail reader  = this.getEntity("reader-guid", "Connection");
    private final EntityDetail editor  = this.getEntity("editor-guid", "Connection");
    private final EntityDetail unnamed = this.getEntity("unnamed-guid", "Connection");

    private final List<EntityDetail> connections   = List.of(reader, editor, unnamed);
    private final List<Relationship> relationships = List.of(this.getRelationship(reader, "reader"),
                                                             this.getRelationship(editor, "editor"),
                                                             this.getRelationship(unnamed, null));


    /**
     * A repository helper that reads a string property from the instance properties.
     *
     * @return repository helper
     */
    private OMRSRepositoryHelper getRepositoryHelper()
    {
        OMRSRepositoryHelper helper = mock(OMRSRepositoryHelper.class);

        when(helper.getStringProperty(any(), any(), any(), any())).thenAnswer(invocation -> {
            InstanceProperties    properties    = invocation.getArgument(2);
            InstancePropertyValue propertyValue = (properties == null) ? null : properties.getPropertyValue(invocation.getArgument(1));

            return (propertyValue == null) ? null : propertyValue.valueAsString();
        });

        return helper;
    }


    private EntityDetail getEntity(String guid, String typeName)
    {
        EntityDetail entity = new EntityDetail();
        InstanceType type   = new InstanceType();

        type.setTypeDefName(typeName);
        entity.setGUID(guid);
        entity.setType(type);
        entity.setMaintainedBy(List.of(guid));

        return entity;
    }


    private Relationship getRelationship(EntityDetail connection, String connectionName)
    {
        InstanceProperties properties   = new InstanceProperties();
        EntityProxy        end2         = new EntityProxy();
        Relationship       relationship = new Relationship();

        end2.setGUID(connection.getGUID());
        relationship.setEntityTwoProxy(end2);

        if (connectionName != null)
        {
            PrimitivePropertyValue propertyValue = new PrimitivePropertyValue();

            propertyValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING);
            propertyValue.setPrimitiveValue(connectionName);
            properties.setProperty(OpenMetadataProperty.CONNECTION_NAME.name, propertyValue);
        }

        relationship.setProperties(properties);

        return relationship;
    }


    /**
     * Return the GUIDs of the connections returned over many requests.
     *
     * @param connectionName requested connection
     * @param relationships relationships from the asset
     * @param readable GUIDs of the connections that the user may read
     * @return GUIDs of the selected connections
     * @throws Exception problem selecting the connection
     */
    private Set<String> getSelected(String             connectionName,
                                    List<Relationship> relationships,
                                    String...          readable) throws Exception
    {
        OpenMetadataAccessSecurityConnector connector = this.getConnector(readable);
        Set<String>                         selected  = new HashSet<>();

        for (int i = 0; i < ATTEMPTS; i++)
        {
            selected.add(connector.selectConnection("user", asset, connectionName, connections, relationships, repositoryHelper, "service", "method").getGUID());
        }

        return selected;
    }


    /**
     * A connector that only lets the user read the listed elements.  The elements carry their GUID as their maintainer.
     *
     * @param readable GUIDs
     * @return connector
     */
    private OpenMetadataAccessSecurityConnector getConnector(String... readable)
    {
        OpenMetadataAccessSecurityConnector connector = new OpenMetadataAccessSecurityConnector()
        {
            @Override
            protected boolean validateZoneAccess(String               userId,
                                                 List<Classification> classifications,
                                                 AccessOperation      operation,
                                                 List<String>         maintainers,
                                                 OMRSRepositoryHelper repositoryHelper,
                                                 String               serviceName,
                                                 String               methodName)
            {
                return List.of(readable).contains(maintainers.getFirst());
            }
        };

        connector.setAuditLog(mock(AuditLog.class));

        return connector;
    }


    @Test
    public void testNamedConnectionIsSelected() throws Exception
    {
        assertEquals(this.getSelected("reader", relationships, "reader-guid", "editor-guid", "unnamed-guid"), Set.of("reader-guid"));
        assertEquals(this.getSelected("editor", relationships, "reader-guid", "editor-guid", "unnamed-guid"), Set.of("editor-guid"));
    }


    @Test
    public void testAnyConnectionIsSelectedWithoutAMatch() throws Exception
    {
        Set<String> all = Set.of("reader-guid", "editor-guid", "unnamed-guid");

        for (String connectionName : new String[]{null, "", "unknown", "Reader"})
        {
            assertEquals(this.getSelected(connectionName, relationships, "reader-guid", "editor-guid", "unnamed-guid"), all, "name: " + connectionName);
        }

        assertEquals(this.getSelected("reader", null, "reader-guid", "editor-guid", "unnamed-guid"), all);
    }


    @Test
    public void testSharedNameSelectsBetweenItsConnections() throws Exception
    {
        List<Relationship> shared = List.of(this.getRelationship(reader, "shared"),
                                            this.getRelationship(editor, "shared"),
                                            this.getRelationship(unnamed, null));

        assertEquals(this.getSelected("shared", shared, "reader-guid", "editor-guid", "unnamed-guid"), Set.of("reader-guid", "editor-guid"));
    }


    @Test
    public void testNameDoesNotGiveAccess() throws Exception
    {
        assertEquals(this.getSelected("editor", relationships, "reader-guid", "unnamed-guid"), Set.of("reader-guid", "unnamed-guid"));
        assertEquals(this.getSelected("editor", relationships, "reader-guid"), Set.of("reader-guid"));

        expectThrows(UserNotAuthorizedException.class, () -> this.getSelected("editor", relationships));
    }


    @Test
    public void testNoConnections() throws Exception
    {
        assertNull(this.getConnector().selectConnection("user", asset, "reader", null, null, repositoryHelper, "service", "method"));
        assertNull(this.getConnector().selectConnection("user", asset, "reader", List.of(), null, repositoryHelper, "service", "method"));
    }
}
