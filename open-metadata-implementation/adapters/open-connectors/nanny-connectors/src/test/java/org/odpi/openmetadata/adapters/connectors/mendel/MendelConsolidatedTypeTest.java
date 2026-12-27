/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.mendel;

import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertSame;


/**
 * Checks which member of a cluster of duplicates supplies the type of the consolidated element.  The members are
 * always supplied latest first.
 */
public class MendelConsolidatedTypeTest
{
    private final PropertyHelper propertyHelper = new PropertyHelper();

    private final OpenMetadataElement folder = this.getElement(OpenMetadataType.FILE_FOLDER.typeName, OpenMetadataType.DATA_STORE.typeName);
    private final OpenMetadataElement volume = this.getElement(OpenMetadataType.DATA_FOLDER.typeName, OpenMetadataType.FILE_FOLDER.typeName, OpenMetadataType.DATA_STORE.typeName);
    private final OpenMetadataElement file   = this.getElement(OpenMetadataType.DATA_FILE.typeName, OpenMetadataType.DATA_STORE.typeName);


    @Test
    public void testMoreSpecificTypeIsUsed()
    {
        assertSame(this.getTypeMember(folder, volume), volume);
        assertSame(this.getTypeMember(volume, folder), volume);
        assertSame(this.getTypeMember(folder, this.getElement(OpenMetadataType.FILE_FOLDER.typeName, OpenMetadataType.DATA_STORE.typeName), volume), volume);
    }


    @Test
    public void testLatestMemberIsUsedForTheSameType()
    {
        OpenMetadataElement olderVolume = this.getElement(OpenMetadataType.DATA_FOLDER.typeName, OpenMetadataType.FILE_FOLDER.typeName, OpenMetadataType.DATA_STORE.typeName);

        assertSame(this.getTypeMember(volume, olderVolume), volume);
    }


    @Test
    public void testLatestMemberIsUsedForUnrelatedTypes()
    {
        assertSame(this.getTypeMember(file, volume), file);
        assertSame(this.getTypeMember(volume, file), volume);
    }


    private OpenMetadataElement getTypeMember(OpenMetadataElement... clusterMembers)
    {
        return MendelDuplicateConsolidator.getTypeMember(List.of(clusterMembers), propertyHelper);
    }


    private OpenMetadataElement getElement(String    typeName,
                                           String... superTypeNames)
    {
        ElementType elementType = new ElementType();

        elementType.setTypeName(typeName);
        elementType.setSuperTypeNames(List.of(superTypeNames));

        OpenMetadataElement element = new OpenMetadataElement();

        element.setType(elementType);

        return element;
    }
}
