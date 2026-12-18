/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

/**
 * GovernedFolderLayout is a layout specification that applies to a directory, with the governance definition
 * (typically a LayoutStandardRule) that requires it.
 *
 * @param specification the layout specification
 * @param ruleGUID unique identifier of the governance definition that governs the directory
 * @param ruleQualifiedName qualified name of the governance definition
 * @param enforcementMode enforcement mode from the governance definition (null if it is not set)
 */
public record GovernedFolderLayout(FolderLayoutSpecification specification,
                                   String                    ruleGUID,
                                   String                    ruleQualifiedName,
                                   String                    enforcementMode)
{
    /**
     * Value of enforcementMode when violations are counted in the conformance score and nothing more.
     */
    public static final String ADVISORY = "advisory";

    /**
     * Value of enforcementMode when each violation is also raised as a request for action.
     */
    public static final String ENFORCED = "enforced";


    /**
     * Is each violation to be raised as a request for action?  A layout is enforced unless the enforcement mode
     * of its governance definition is advisory.
     *
     * @return boolean
     */
    public boolean isEnforced()
    {
        return ! ADVISORY.equalsIgnoreCase(enforcementMode);
    }


    /**
     * Return the enforcement mode that is in effect.
     *
     * @return advisory or enforced
     */
    public String getEffectiveEnforcementMode()
    {
        return isEnforced() ? ENFORCED : ADVISORY;
    }
}
