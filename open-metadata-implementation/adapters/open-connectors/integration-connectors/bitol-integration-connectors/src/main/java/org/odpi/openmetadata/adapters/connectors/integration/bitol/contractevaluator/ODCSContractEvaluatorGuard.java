/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

import org.odpi.openmetadata.frameworks.opengovernance.controls.Guard;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.GuardType;

import java.util.ArrayList;
import java.util.List;

/**
 * ODCSContractEvaluatorGuard describes the guards produced by the ODCS Contract Evaluator governance action service.
 */
public enum ODCSContractEvaluatorGuard
{
    /**
     * Everything that could be checked meets the contract.
     */
    CONTRACT_PASSED("contract-passed", CompletionStatus.ACTIONED, "Everything that is known about the asset meets its contract.  Rules of severity warning or info that failed are listed in the completion message."),

    /**
     * A measured value breaks the contract.
     */
    CONTRACT_BUSINESS_VIOLATION("contract-business-violation", CompletionStatus.ACTIONED, "The asset has the shape that its contract describes, but a measured value fails a quality rule of severity error (or with no severity), or lies outside the range that the contract gives for its field."),

    /**
     * The shape of the data has moved away from the contract.
     */
    CONTRACT_CRITICAL_DRIFT("contract-critical-drift", CompletionStatus.ACTIONED, "The asset no longer has the shape that its contract describes: a value is in a different unit or of a different type, or a required field or critical data element is missing.  This guard is used in preference to contract-business-violation when both apply."),

    /**
     * No contract covers the asset.
     */
    CONTRACT_NOT_FOUND("contract-not-found", CompletionStatus.INVALID, "No data contract was found for the asset.  The asset, or the data set or one of the folders that it belongs to, needs to be an agreement item of an Agreement that is classified as a DataSharingAgreement; or the contract needs to be named in the contractGUID or contractId request parameter."),

    /**
     * Nothing is known about the asset that the contract can be checked against.
     */
    CONTRACT_NOT_MEASURED("contract-not-measured", CompletionStatus.INVALID, "The asset has a contract, but nothing is known about the asset that any part of the contract can be checked against.  Survey the asset, or attach data values to it, and try again."),

    /**
     * No action targets were supplied.
     */
    NO_TARGETS(Guard.NO_TARGETS_DETECTED.getName(),
               Guard.NO_TARGETS_DETECTED.getCompletionStatus(),
               Guard.NO_TARGETS_DETECTED.getDescription()),

    /**
     * More than one asset was supplied.
     */
    MULTIPLE_TARGETS(Guard.MULTIPLE_TARGETS_DETECTED.getName(),
                     Guard.MULTIPLE_TARGETS_DETECTED.getCompletionStatus(),
                     "More than one element was supplied to evaluate.  Each evaluation is of one asset, so that the guard describes that asset."),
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
    ODCSContractEvaluatorGuard(String name, CompletionStatus completionStatus, String description)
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

        for (ODCSContractEvaluatorGuard guard : ODCSContractEvaluatorGuard.values())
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
        return "ODCSContractEvaluatorGuard{ name='" + name + "}";
    }
}
