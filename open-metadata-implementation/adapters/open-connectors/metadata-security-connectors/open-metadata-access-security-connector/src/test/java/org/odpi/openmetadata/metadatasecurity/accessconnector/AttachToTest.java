/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.metadatasecurity.accessconnector;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.SecretsStoreConnector;
import org.odpi.openmetadata.frameworks.connectors.properties.users.AccessOperation;
import org.odpi.openmetadata.frameworks.connectors.properties.users.SecurityAccessControl;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

/**
 * The ATTACH_TO operation controls who can link to an element without changing it.  A zone that does not list it uses its
 * READ list, so that anyone who can read an element can add it to their own collections.
 */
public class AttachToTest
{
    private static final String UNAUTHORIZED_ANCHOR_ACCESS  = "OPEN-METADATA-SECURITY-403-007";
    private static final String UNAUTHORIZED_ELEMENT_ACCESS = "OPEN-METADATA-SECURITY-403-020";


    /**
     * The ATTACH_TO list is used if there is one, then READ, then DEFAULT.  No other operation falls back to READ.
     */
    @Test
    public void testSecurityListForAttachTo()
    {
        OpenMetadataAccessSecurityConnector connector = this.getConnector(Map.of(
                "attach-to", Map.of("ATTACH_TO", List.of("a"), "READ", List.of("b"), "DEFAULT", List.of("c")),
                "read",      Map.of("READ", List.of("b"), "DEFAULT", List.of("c")),
                "default",   Map.of("DEFAULT", List.of("c")),
                "neither",   Map.of("ATTACH", List.of("d"))));

        assertEquals(connector.getAssociatedSecurityListForZone("attach-to", AccessOperation.ATTACH_TO), List.of("a"));
        assertEquals(connector.getAssociatedSecurityListForZone("read", AccessOperation.ATTACH_TO), List.of("b"));
        assertEquals(connector.getAssociatedSecurityListForZone("default", AccessOperation.ATTACH_TO), List.of("c"));
        assertNull(connector.getAssociatedSecurityListForZone("neither", AccessOperation.ATTACH_TO));

        assertEquals(connector.getAssociatedSecurityListForZone("read", AccessOperation.ATTACH), List.of("c"));
        assertEquals(connector.getAssociatedSecurityListForZone("attach-to", AccessOperation.READ), List.of("b"));
    }


    /**
     * An element without zones of its own is governed by its anchor's zones.
     */
    @Test
    public void testElementWithoutZonesUsesItsAnchor()
    {
        EntityDetail anchor = this.getEntity("anchor-guid", "FileFolder");
        EntityDetail member = this.getEntity("member-guid", "CSVFile");

        anchor.setClassifications(List.of(this.getZones()));

        String message = this.getRefusal(member, anchor);

        assertTrue(message.contains(UNAUTHORIZED_ANCHOR_ACCESS), message);
        assertTrue(message.contains("anchor-guid"), message);
    }


    /**
     * An element's own zones are used in preference to its anchor's, and an unanchored element only has its own.
     */
    @Test
    public void testElementWithZonesUsesItsOwn()
    {
        EntityDetail member = this.getEntity("member-guid", "CSVFile");

        member.setClassifications(List.of(this.getZones()));

        for (EntityDetail anchor : new EntityDetail[]{this.getEntity("anchor-guid", "FileFolder"), null})
        {
            String message = this.getRefusal(member, anchor);

            assertTrue(message.contains(UNAUTHORIZED_ELEMENT_ACCESS), message);
            assertTrue(message.contains("member-guid"), message);
        }
    }


    /**
     * Return the message from an ATTACH_TO request to a connector that refuses any element that carries zones.
     */
    private String getRefusal(EntityDetail element, EntityDetail anchor)
    {
        OMRSRepositoryHelper repositoryHelper = mock(OMRSRepositoryHelper.class);

        if (element.getClassifications() != null)
        {
            when(repositoryHelper.getClassificationProperties(any(), eq(element.getClassifications()), eq(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName), any()))
                    .thenReturn(new InstanceProperties());
        }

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
                assertEquals(operation, AccessOperation.ATTACH_TO);

                return (classifications == null);
            }
        };

        connector.setAuditLog(mock(AuditLog.class));

        return expectThrows(UserNotAuthorizedException.class,
                            () -> connector.validateUserForElementAttachTo("user", element, anchor, "CollectionMembership", repositoryHelper, "test", "test")).getMessage();
    }


    private Classification getZones()
    {
        Classification classification = new Classification();

        classification.setName(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName);

        return classification;
    }


    private EntityDetail getEntity(String guid, String typeName)
    {
        EntityDetail entity = new EntityDetail();
        InstanceType type   = new InstanceType();

        type.setTypeDefName(typeName);
        entity.setGUID(guid);
        entity.setType(type);

        return entity;
    }


    private OpenMetadataAccessSecurityConnector getConnector(Map<String, Map<String, List<String>>> zones)
    {
        SecretsStoreConnector secretsStore = mock(SecretsStoreConnector.class);

        for (Map.Entry<String, Map<String, List<String>>> zone : zones.entrySet())
        {
            SecurityAccessControl control = new SecurityAccessControl();

            control.setAssociatedSecurityList(zone.getValue());

            try
            {
                when(secretsStore.getSecurityAccessControl(zone.getKey())).thenReturn(control);
            }
            catch (Exception error)
            {
                throw new IllegalStateException(error);
            }
        }

        return new OpenMetadataAccessSecurityConnector()
        {
            {
                secretsStoreConnectorMap = new HashMap<>(Map.of("test-store", secretsStore));
            }
        };
    }
}
