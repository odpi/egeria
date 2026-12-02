/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayout;

/**
 * LayoutStandard is the layout standard that applies to a directory, as retrieved from open metadata.
 *
 * @param layout the files and directories expected beneath the directory
 * @param schemaTypeGUID unique identifier of the DirectorySchemaType that describes the layout
 * @param schemaTypeQualifiedName qualified name of the DirectorySchemaType
 * @param ruleGUID unique identifier of the LayoutStandardRule that governs the directory (null if there is none)
 * @param ruleQualifiedName qualified name of the LayoutStandardRule (null if there is none)
 * @param enforcementMode enforcement mode from the LayoutStandardRule (null if there is no rule, or it is not set)
 */
public record LayoutStandard(DirectoryLayout layout,
                             String          schemaTypeGUID,
                             String          schemaTypeQualifiedName,
                             String          ruleGUID,
                             String          ruleQualifiedName,
                             String          enforcementMode)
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
     * Is each violation to be raised as a request for action?  This needs a LayoutStandardRule - a layout that is
     * attached to a directory without one is advisory.  A rule is enforced unless its enforcement mode is
     * advisory.
     *
     * @return boolean
     */
    public boolean isEnforced()
    {
        return (ruleGUID != null) && (! ADVISORY.equalsIgnoreCase(enforcementMode));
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
