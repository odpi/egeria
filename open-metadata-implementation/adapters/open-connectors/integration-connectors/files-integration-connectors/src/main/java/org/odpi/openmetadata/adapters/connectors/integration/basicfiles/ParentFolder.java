/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ClassificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.ZoneMembershipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ParentFolder describes the nearest catalogued folder above a file (or directory) that is about to be
 * catalogued.  The new element takes its governance zones from this folder, so that a file that appears in a
 * restricted directory is restricted from the moment it is catalogued.
 */
public class ParentFolder
{
    /**
     * Used in the cache of parent folders to record that a directory has no catalogued folder above it.
     */
    static final ParentFolder NONE = new ParentFolder(null, null, null, false);

    private final String       guid;
    private final String       pathName;
    private final List<String> zones;
    private final boolean      directParent;


    /**
     * Constructor.
     *
     * @param guid unique identifier of the folder element
     * @param pathName canonical path name of the folder
     * @param zones governance zones of the folder (null or empty if it has none)
     * @param directParent is this folder the directory that holds the new element (true), or one further up (false)?
     */
    public ParentFolder(String       guid,
                        String       pathName,
                        List<String> zones,
                        boolean      directParent)
    {
        this.guid         = guid;
        this.pathName     = pathName;
        this.zones        = zones;
        this.directParent = directParent;
    }


    /**
     * Return the unique identifier of the folder element.
     *
     * @return guid
     */
    public String getGUID()
    {
        return guid;
    }


    /**
     * Return the canonical path name of the folder.
     *
     * @return path name
     */
    public String getPathName()
    {
        return pathName;
    }


    /**
     * Return the governance zones of the folder.
     *
     * @return list of zone names; null or empty if the folder has no zones
     */
    public List<String> getZones()
    {
        return zones;
    }


    /**
     * Return whether the folder is the directory that holds the new element.  Only a direct parent is linked
     * to the new element.
     *
     * @return boolean
     */
    public boolean isDirectParent()
    {
        return directParent;
    }


    /**
     * Return the same folder as seen from a directory further down the tree.
     *
     * @return parent folder that is not a direct parent
     */
    ParentFolder asAncestor()
    {
        if (directParent)
        {
            return new ParentFolder(guid, pathName, zones, false);
        }

        return this;
    }


    /**
     * Return the governance zones of a catalogued folder.
     *
     * @param folder element retrieved from the open metadata repositories
     * @return list of zone names, or null if the folder has none
     */
    public static List<String> getZones(OpenMetadataRootElement folder)
    {
        if ((folder != null) &&
            (folder.getElementHeader() != null) &&
            (folder.getElementHeader().getZoneMembership() != null) &&
            (folder.getElementHeader().getZoneMembership().getClassificationProperties() instanceof ZoneMembershipProperties zoneMembershipProperties) &&
            (zoneMembershipProperties.getZoneMembership() != null) &&
            (! zoneMembershipProperties.getZoneMembership().isEmpty()))
        {
            return new ArrayList<>(zoneMembershipProperties.getZoneMembership());
        }

        return null;
    }


    /**
     * Return the governance zones to request for a new element.  The zones of the parent folder are used
     * exactly as they are.  The connector's fallback zones are used only when there is no catalogued parent
     * folder, or it has no zones.
     *
     * @param parentFolder nearest catalogued folder above the new element (may be null)
     * @param fallbackZones the connector's fallback zones (may be null)
     * @return list of zone names, or null if no zones are to be requested
     */
    public static List<String> getNewElementZones(ParentFolder parentFolder,
                                                  List<String> fallbackZones)
    {
        if ((parentFolder != null) && (parentFolder.getZones() != null) && (! parentFolder.getZones().isEmpty()))
        {
            return new ArrayList<>(parentFolder.getZones());
        }

        if ((fallbackZones != null) && (! fallbackZones.isEmpty()))
        {
            return new ArrayList<>(fallbackZones);
        }

        return null;
    }


    /**
     * Turn the value of the fallbackZones configuration property into a list of zone names.  The value may be
     * a list, or a string of comma-separated names.
     *
     * @param propertyValue value from the configuration properties (may be null)
     * @return list of zone names, or null if there are none
     */
    public static List<String> getZoneNames(Object propertyValue)
    {
        List<String> zoneNames = new ArrayList<>();

        if (propertyValue instanceof List<?> values)
        {
            for (Object value : values)
            {
                if ((value != null) && (! value.toString().isBlank()))
                {
                    zoneNames.add(value.toString().trim());
                }
            }
        }
        else if (propertyValue != null)
        {
            for (String value : propertyValue.toString().split(","))
            {
                if (! value.isBlank())
                {
                    zoneNames.add(value.trim());
                }
            }
        }

        if (zoneNames.isEmpty())
        {
            return null;
        }

        return zoneNames;
    }


    /**
     * Add the ZoneMembership classification for a new element to its initial classifications.
     *
     * @param initialClassifications classifications already set up for the new element (may be null)
     * @param zones zones for the new element (may be null)
     * @return the initial classifications, which are null if there are none
     */
    public static Map<String, ClassificationProperties> addZoneMembership(Map<String, ClassificationProperties> initialClassifications,
                                                                          List<String>                          zones)
    {
        if ((zones == null) || (zones.isEmpty()))
        {
            return initialClassifications;
        }

        Map<String, ClassificationProperties> classifications = initialClassifications;

        if (classifications == null)
        {
            classifications = new HashMap<>();
        }

        ZoneMembershipProperties zoneMembershipProperties = new ZoneMembershipProperties();

        zoneMembershipProperties.setZoneMembership(new ArrayList<>(zones));

        classifications.put(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName, zoneMembershipProperties);

        return classifications;
    }
}
