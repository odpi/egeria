/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.frameworks.opengovernance.controls.Guard;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.GuardType;

import java.util.ArrayList;
import java.util.List;

/**
 * MissingResourceResolverGuard describes the guards produced by the Missing Resource Resolver governance action service.
 */
public enum MissingResourceResolverGuard
{
    /**
     * The resource has gone and the element has been archived.
     */
    MISSING_RESOURCE_CONFIRMED("missing-resource-confirmed", CompletionStatus.ACTIONED, "The resource has gone.  The element that describes it, and everything catalogued beneath it, has been archived."),

    /**
     * The element stays in the catalog.
     */
    MISSING_RESOURCE_DISMISSED("missing-resource-dismissed", CompletionStatus.ACTIONED, "The element stays in the catalog even though its resource can not be found.  The connector that reported it leaves it alone."),

    /**
     * None of the action targets has been reported as missing.
     */
    NO_MISSING_RESOURCE_REQUEST("no-missing-resource-request", CompletionStatus.INVALID, "None of the action targets is a Missing Resource request for action, or an element that has one.  Nothing has been changed."),

    /**
     * The resolution is not understood.
     */
    INVALID_REQUEST_PARAMETER("invalid-request-parameter", CompletionStatus.INVALID, "The resolution request parameter is not 'confirmed' or 'dismissed'.  Nothing has been changed."),

    /**
     * There is nothing to resolve.
     */
    NO_TARGETS(Guard.NO_TARGETS_DETECTED.getName(),
               Guard.NO_TARGETS_DETECTED.getCompletionStatus(),
               "No action target was supplied.  Nothing has been changed."),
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
    MissingResourceResolverGuard(String name, CompletionStatus completionStatus, String description)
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

        for (MissingResourceResolverGuard guard : MissingResourceResolverGuard.values())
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
        return "MissingResourceResolverGuard{ name='" + name + "}";
    }
}
