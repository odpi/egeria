/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.converters;

import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementVersions;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.RelatedMetadataElementSummary;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementStatus;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.Test;

import java.util.Date;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;

/**
 * Verify that the FolderHierarchy relationship is read the right way round: the parent folder is at end 1
 * and the nested folders are at end 2.
 */
public class FolderHierarchyConverterTest
{
    private final PropertyHelper propertyHelper = new PropertyHelper();


    @Test
    public void testParentAndNestedFolders() throws Exception
    {
        OpenMetadataElement folder = newElement("folder-guid", "FileFolder::middle");

        folder.getType().setSuperTypeNames(List.of(OpenMetadataType.DATA_STORE.typeName,
                                                   OpenMetadataType.ASSET.typeName,
                                                   OpenMetadataType.REFERENCEABLE.typeName,
                                                   OpenMetadataType.OPEN_METADATA_ROOT.typeName));

        RelatedMetadataElement parent = newRelationship("parent-relationship-guid",
                                                        newElement("parent-folder-guid", "FileFolder::top"),
                                                        true);
        RelatedMetadataElement nested = newRelationship("nested-relationship-guid",
                                                        newElement("nested-folder-guid", "FileFolder::bottom"),
                                                        false);

        OpenMetadataRootConverter<OpenMetadataRootElement> converter = new OpenMetadataRootConverter<>(propertyHelper, "test", "testServer");

        OpenMetadataRootElement bean = converter.getNewComplexBean(OpenMetadataRootElement.class, folder, List.of(parent, nested), "test");

        assertNotNull(bean.getParentFolder(), "No parent folder");
        assertEquals(bean.getParentFolder().getRelatedElement().getElementHeader().getGUID(), "parent-folder-guid");

        assertNotNull(bean.getNestedFolders(), "No nested folders");
        assertEquals(bean.getNestedFolders().stream().map(RelatedMetadataElementSummary::getRelatedElement).map(e -> e.getElementHeader().getGUID()).toList(),
                     List.of("nested-folder-guid"));
    }


    private RelatedMetadataElement newRelationship(String               relationshipGUID,
                                                   OpenMetadataElement  relatedFolder,
                                                   boolean              relatedFolderAtEnd1)
    {
        RelatedMetadataElement relationship = new RelatedMetadataElement();

        relationship.setRelationshipGUID(relationshipGUID);
        relationship.setType(newType(OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName));
        relationship.setVersions(newVersions());
        relationship.setStatus(ElementStatus.ACTIVE);
        relationship.setElement(relatedFolder);
        relationship.setElementAtEnd1(relatedFolderAtEnd1);

        return relationship;
    }


    private OpenMetadataElement newElement(String guid, String qualifiedName)
    {
        OpenMetadataElement element = new OpenMetadataElement();

        element.setElementGUID(guid);
        element.setType(newType(OpenMetadataType.FILE_FOLDER.typeName));
        element.setVersions(newVersions());
        element.setStatus(ElementStatus.ACTIVE);
        element.setElementProperties(propertyHelper.addStringProperty(null, OpenMetadataProperty.QUALIFIED_NAME.name, qualifiedName));

        return element;
    }


    private ElementType newType(String typeName)
    {
        ElementType type = new ElementType();

        type.setTypeName(typeName);

        return type;
    }


    private ElementVersions newVersions()
    {
        ElementVersions versions = new ElementVersions();

        versions.setCreateTime(new Date());

        return versions;
    }
}
