/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.frameworks.opengovernance.controls.Guard;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.GuardType;

import java.util.ArrayList;
import java.util.List;

/**
 * DecisionRecorderGuard describes the guards produced by the Decision Recorder governance action service.
 */
public enum DecisionRecorderGuard
{
    /**
     * The decision has been recorded.
     */
    DECISION_RECORDED("decision-recorded", CompletionStatus.ACTIONED, "The decision has been recorded.  It is linked to the elements that it is about and to the elements that were assessed in making it."),

    /**
     * There is nothing for the decision to be about.
     */
    NO_TARGETS(Guard.NO_TARGETS_DETECTED.getName(),
               Guard.NO_TARGETS_DETECTED.getCompletionStatus(),
               "No action target was supplied for the decision to be about.  No decision has been recorded."),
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
    DecisionRecorderGuard(String name, CompletionStatus completionStatus, String description)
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

        for (DecisionRecorderGuard guard : DecisionRecorderGuard.values())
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
        return "DecisionRecorderGuard{ name='" + name + "}";
    }
}
