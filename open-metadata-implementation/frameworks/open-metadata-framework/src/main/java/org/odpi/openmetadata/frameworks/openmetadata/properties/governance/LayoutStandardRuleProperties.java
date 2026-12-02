/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties.governance;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * LayoutStandardRuleProperties describes a rule that requires the files and directories beneath a directory to follow
 * a defined layout.  The layout is described by a DirectorySchemaType that is linked to the rule using the
 * ImplementedBy relationship.  The rule is linked to each directory it applies to using the GovernedBy relationship.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class LayoutStandardRuleProperties extends GovernanceRuleProperties
{
    private String enforcementMode = null;


    /**
     * Default constructor
     */
    public LayoutStandardRuleProperties()
    {
        super();
        super.typeName = OpenMetadataType.LAYOUT_STANDARD_RULE.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public LayoutStandardRuleProperties(LayoutStandardRuleProperties template)
    {
        super(template);

        if (template != null)
        {
            this.enforcementMode = template.getEnforcementMode();
        }
    }


    /**
     * Return how a breach of the rule is handled: advisory (counted in the conformance score) or enforced (also raised as a request for action).
     *
     * @return string
     */
    public String getEnforcementMode()
    {
        return enforcementMode;
    }


    /**
     * Set up how a breach of the rule is handled: advisory (counted in the conformance score) or enforced (also raised as a request for action).
     *
     * @param enforcementMode string
     */
    public void setEnforcementMode(String enforcementMode)
    {
        this.enforcementMode = enforcementMode;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "LayoutStandardRuleProperties{" +
                "enforcementMode='" + enforcementMode + '\'' +
                "} " + super.toString();
    }


    /**
     * Compare the values of the supplied object with those stored in the current object.
     *
     * @param objectToCompare supplied object
     * @return boolean result of comparison
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare)
        {
            return true;
        }
        if (objectToCompare == null || getClass() != objectToCompare.getClass())
        {
            return false;
        }
        if (!super.equals(objectToCompare))
        {
            return false;
        }
        LayoutStandardRuleProperties that = (LayoutStandardRuleProperties) objectToCompare;
        return Objects.equals(enforcementMode, that.enforcementMode);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), enforcementMode);
    }
}
