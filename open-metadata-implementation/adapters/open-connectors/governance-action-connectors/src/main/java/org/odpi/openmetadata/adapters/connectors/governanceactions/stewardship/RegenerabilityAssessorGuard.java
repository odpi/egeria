/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.frameworks.opengovernance.controls.Guard;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.GuardType;

import java.util.ArrayList;
import java.util.List;

/**
 * RegenerabilityAssessorGuard describes the guards produced by the Regenerability Assessor governance action service.
 */
public enum RegenerabilityAssessorGuard
{
    /**
     * The resource has gone and the element has been archived.
     */
    REGENERABLE("regenerable", CompletionStatus.ACTIONED, "The process that produces the content is known and all of its inputs were looked for and found."),
    NOT_REGENERABLE("not-regenerable", CompletionStatus.ACTIONED, "The content can not be produced again because the process that produced it, or one or more of its inputs, has gone."),
    REGENERABILITY_NOT_ESTABLISHED("regenerability-not-established", CompletionStatus.ACTIONED, "It is not known whether the content can be produced again: the process that produces it is not known, it has no known inputs, or it is not known whether all of its inputs are present."),
    NOT_DERIVED("not-derived", CompletionStatus.ACTIONED, "No process produces any of the elements assessed, and none is classified as derived, generated or intermediate content.  Nothing has been changed."),
    STEWARD_ASSESSMENT_KEPT("steward-assessment-kept", CompletionStatus.ACTIONED, "One or more elements already have a DerivedData classification that was not set by this service.  They have been left as they are."),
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
    RegenerabilityAssessorGuard(String name, CompletionStatus completionStatus, String description)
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

        for (RegenerabilityAssessorGuard guard : RegenerabilityAssessorGuard.values())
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
        return "RegenerabilityAssessorGuard{ name='" + name + "}";
    }
}
