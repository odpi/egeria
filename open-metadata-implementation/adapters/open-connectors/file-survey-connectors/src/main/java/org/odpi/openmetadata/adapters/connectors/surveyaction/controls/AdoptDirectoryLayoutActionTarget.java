/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.controls;

import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ActionTargetType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.List;

/**
 * AdoptDirectoryLayoutActionTarget describes the action targets used and produced by the Adopt Directory
 * Layout governance action service.
 */
public enum AdoptDirectoryLayoutActionTarget
{
    /**
     * The directory that is to have a layout standard.
     */
    DIRECTORY("directory",
              "The directory (FileFolder) that is to have a layout standard.  The layout most recently proposed for it by the folder survey is adopted.",
              OpenMetadataType.FILE_FOLDER.typeName,
              false),

    /**
     * The proposed layout to adopt.
     */
    PROPOSED_LAYOUT("proposedLayout",
                    "The DirectoryStructureAnnotation that holds the proposed layout to adopt.  It is adopted for the directory that the annotation describes.",
                    OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName,
                    false),

    /**
     * The new layout.
     */
    DIRECTORY_LAYOUT("directoryLayout",
                     "The DirectorySchemaType created for the adopted layout.",
                     OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName,
                     true),

    /**
     * The new rule.
     */
    LAYOUT_STANDARD_RULE("layoutStandardRule",
                         "The LayoutStandardRule created for the adopted layout.  It is only produced when the enforcementMode request parameter is set.",
                         OpenMetadataType.LAYOUT_STANDARD_RULE.typeName,
                         true),
    ;

    public final String  name;
    public final String  description;
    public final String  typeName;
    public final boolean produced;


    /**
     * Create a specific Enum constant.
     *
     * @param name name of the action target
     * @param description description of the action target
     * @param typeName open metadata type of the action target
     * @param produced is this an action target that the service produces (true) or one that it is given (false)?
     */
    AdoptDirectoryLayoutActionTarget(String  name,
                                     String  description,
                                     String  typeName,
                                     boolean produced)
    {
        this.name        = name;
        this.description = description;
        this.typeName    = typeName;
        this.produced    = produced;
    }


    /**
     * Return the name of the action target.
     *
     * @return string name
     */
    public String getName()
    {
        return name;
    }


    /**
     * Return the description of the action target.
     *
     * @return text
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the open metadata type of the action target.
     *
     * @return type name
     */
    public String getTypeName()
    {
        return typeName;
    }


    /**
     * Return the action targets that the service is given.
     *
     * @return action target types
     */
    public static List<ActionTargetType> getSupportedActionTargetTypes()
    {
        return getActionTargetTypes(false);
    }


    /**
     * Return the action targets that the service produces.
     *
     * @return action target types
     */
    public static List<ActionTargetType> getProducedActionTargetTypes()
    {
        return getActionTargetTypes(true);
    }


    /**
     * Return the action targets that the service is given, or the ones it produces.
     *
     * @param produced which ones?
     * @return action target types
     */
    private static List<ActionTargetType> getActionTargetTypes(boolean produced)
    {
        List<ActionTargetType> actionTargetTypes = new ArrayList<>();

        for (AdoptDirectoryLayoutActionTarget actionTarget : AdoptDirectoryLayoutActionTarget.values())
        {
            if (actionTarget.produced == produced)
            {
                ActionTargetType actionTargetType = new ActionTargetType();

                actionTargetType.setName(actionTarget.name);
                actionTargetType.setDescription(actionTarget.description);
                actionTargetType.setOpenMetadataTypeName(actionTarget.typeName);

                actionTargetTypes.add(actionTargetType);
            }
        }

        return actionTargetTypes;
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "AdoptDirectoryLayoutActionTarget{ name='" + name + "}";
    }
}
