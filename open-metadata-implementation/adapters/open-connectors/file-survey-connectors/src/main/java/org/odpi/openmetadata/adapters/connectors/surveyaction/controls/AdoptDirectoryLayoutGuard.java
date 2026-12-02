/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.controls;

import org.odpi.openmetadata.frameworks.opengovernance.controls.Guard;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.GuardType;

import java.util.ArrayList;
import java.util.List;

/**
 * AdoptDirectoryLayoutGuard describes the guards produced by the Adopt Directory Layout governance action service.
 */
public enum AdoptDirectoryLayoutGuard
{
    /**
     * The layout is now the layout standard for the directory.
     */
    LAYOUT_ADOPTED("layout-adopted", CompletionStatus.ACTIONED, "The layout is now the layout standard for the directory.  The next folder survey checks the directory against it."),

    /**
     * No layout has been proposed for the directory.
     */
    NO_PROPOSED_LAYOUT("no-proposed-layout", CompletionStatus.INVALID, "No layout has been proposed for the directory and none was supplied in the layoutTemplate request parameter.  Survey the directory with the layoutAnalysis request parameter set to VALIDATE_OR_PROPOSE first."),

    /**
     * The directory already has a layout standard.
     */
    LAYOUT_ALREADY_DEFINED("layout-already-defined", CompletionStatus.INVALID, "The directory already has a layout standard.  It has not been changed."),

    /**
     * Too few of the sibling directories share the proposed layout.
     */
    HOMOGENEITY_TOO_LOW("homogeneity-too-low", CompletionStatus.INVALID, "The homogeneity of the proposed layout is lower than the minimumHomogeneity request parameter.  The layout has not been adopted."),

    /**
     * One of the request parameters is not valid.
     */
    INVALID_REQUEST_PARAMETER("invalid-request-parameter", CompletionStatus.INVALID, "The layoutTemplate request parameter could not be understood, the enforcementMode request parameter is not 'enforced' or 'advisory', or the minimumHomogeneity request parameter is not a number.  Nothing has been changed."),

    /**
     * The action target is not a directory or a proposed layout.
     */
    INVALID_ACTION_TARGET_TYPE(Guard.INVALID_ACTION_TARGET_TYPE.getName(),
                               Guard.INVALID_ACTION_TARGET_TYPE.getCompletionStatus(),
                               Guard.INVALID_ACTION_TARGET_TYPE.getDescription()),

    /**
     * No action targets were supplied.
     */
    NO_TARGETS(Guard.NO_TARGETS_DETECTED.getName(),
               Guard.NO_TARGETS_DETECTED.getCompletionStatus(),
               Guard.NO_TARGETS_DETECTED.getDescription()),
    ;

    public final String           name;
    public final CompletionStatus completionStatus;
    public final String           description;


    /**
     * Create a specific Enum constant.
     *
     * @param name name of the guard
     * @param completionStatus completion status that goes with the guard
     * @param description description of the guard
     */
    AdoptDirectoryLayoutGuard(String name, CompletionStatus completionStatus, String description)
    {
        this.name             = name;
        this.completionStatus = completionStatus;
        this.description      = description;
    }


    /**
     * Return the name of the guard.
     *
     * @return string name
     */
    public String getName()
    {
        return name;
    }


    /**
     * Return the typical completion status used with this guard.
     *
     * @return completion status
     */
    public CompletionStatus getCompletionStatus()
    {
        return completionStatus;
    }


    /**
     * Return the description of the guard.
     *
     * @return text
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return details of all the guards.
     *
     * @return guard types
     */
    public static List<GuardType> getGuardTypes()
    {
        List<GuardType> guardTypes = new ArrayList<>();

        for (AdoptDirectoryLayoutGuard guard : AdoptDirectoryLayoutGuard.values())
        {
            guardTypes.add(guard.getGuardType());
        }

        return guardTypes;
    }


    /**
     * Return details of a specific guard.
     *
     * @return guard type
     */
    public GuardType getGuardType()
    {
        GuardType guardType = new GuardType();

        guardType.setName(name);
        guardType.setDescription(description);
        guardType.setCompletionStatus(completionStatus);

        return guardType;
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "AdoptDirectoryLayoutGuard{ name='" + name + "}";
    }
}
