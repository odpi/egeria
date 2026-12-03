/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * PathViolationAnnotationProperties is a request for action on a file or directory that breaks the layout standard
 * for its parent directory.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class PathViolationAnnotationProperties extends RequestForActionProperties
{
    private String ruleViolated    = null;
    private String offendingPath   = null;
    private String expectedPattern = null;


    /**
     * Default constructor
     */
    public PathViolationAnnotationProperties()
    {
        super();
        super.typeName = OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public PathViolationAnnotationProperties(PathViolationAnnotationProperties template)
    {
        super(template);

        if (template != null)
        {
            this.ruleViolated    = template.getRuleViolated();
            this.offendingPath   = template.getOffendingPath();
            this.expectedPattern = template.getExpectedPattern();
        }
    }


    /**
     * Return the qualified name of the rule that has been broken.
     *
     * @return string
     */
    public String getRuleViolated()
    {
        return ruleViolated;
    }


    /**
     * Set up the qualified name of the rule that has been broken.
     *
     * @param ruleViolated string
     */
    public void setRuleViolated(String ruleViolated)
    {
        this.ruleViolated = ruleViolated;
    }


    /**
     * Return the path name of the file or directory that breaks the rule (or of the directory where something required is missing).
     *
     * @return string
     */
    public String getOffendingPath()
    {
        return offendingPath;
    }


    /**
     * Set up the path name of the file or directory that breaks the rule (or of the directory where something required is missing).
     *
     * @param offendingPath string
     */
    public void setOffendingPath(String offendingPath)
    {
        this.offendingPath = offendingPath;
    }


    /**
     * Return the pattern that was expected at the offending path.
     *
     * @return string
     */
    public String getExpectedPattern()
    {
        return expectedPattern;
    }


    /**
     * Set up the pattern that was expected at the offending path.
     *
     * @param expectedPattern string
     */
    public void setExpectedPattern(String expectedPattern)
    {
        this.expectedPattern = expectedPattern;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "PathViolationAnnotationProperties{" +
                "ruleViolated='" + ruleViolated + '\'' +
                ", offendingPath='" + offendingPath + '\'' +
                ", expectedPattern='" + expectedPattern + '\'' +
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
        PathViolationAnnotationProperties that = (PathViolationAnnotationProperties) objectToCompare;
        return Objects.equals(ruleViolated, that.ruleViolated) &&
                Objects.equals(offendingPath, that.offendingPath) &&
                Objects.equals(expectedPattern, that.expectedPattern);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), ruleViolated, offendingPath, expectedPattern);
    }
}
