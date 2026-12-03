/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ActionTargetType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.List;

/**
 * ODCSContractEvaluatorActionTarget describes the action targets used and produced by the ODCS Contract Evaluator governance action service.
 */
public enum ODCSContractEvaluatorActionTarget
{
    /**
     * The asset to check.
     */
    ASSET("newAsset",
          "The element to check against its contract.  The action target may also be called *.  If no action target has either name, the one action target that is neither a contract, a steward nor a to do is used.",
          OpenMetadataType.REFERENCEABLE.typeName,
          false),

    /**
     * The contract to check the asset against.
     */
    SUPPLIED_CONTRACT("contract",
                      "The Agreement that holds the contract to check the asset against.  This is optional - the contract is normally found from the asset.",
                      OpenMetadataType.AGREEMENT.typeName,
                      false),

    /**
     * The contract that was used.
     */
    CONTRACT("contract",
             "The Agreement that holds the contract that the asset was checked against.",
             OpenMetadataType.AGREEMENT.typeName,
             true),

    /**
     * The steward for the steps that follow.
     */
    STEWARD("steward",
            "The person, team or role named in the stewardGUID request parameter.",
            OpenMetadataType.ACTOR.typeName,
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
    ODCSContractEvaluatorActionTarget(String  name,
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

        for (ODCSContractEvaluatorActionTarget actionTarget : ODCSContractEvaluatorActionTarget.values())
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
        return "ODCSContractEvaluatorActionTarget{ name='" + name + "}";
    }
}
