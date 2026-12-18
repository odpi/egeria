/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.ArrayList;
import java.util.List;

/**
 * LayoutValidation is the result of checking a directory tree against a layout specification.
 */
public class LayoutValidation
{
    private final List<PathViolation> violations     = new ArrayList<>();
    private       long                checkedCount   = 0;
    private       long                uncheckedCount = 0;
    private final ObservedSegment     observedRoot   = new ObservedSegment(LayoutSegment.DIRECTORY, ".", null, false);


    /**
     * Default constructor
     */
    public LayoutValidation()
    {
    }


    /**
     * Record that a file, a directory, or a requirement for one, has been checked.
     */
    void countCheck()
    {
        checkedCount++;
    }


    /**
     * Record that a file or directory was found that the specification allows and does not check.
     */
    void countUnchecked()
    {
        uncheckedCount++;
    }


    /**
     * Record a violation.
     *
     * @param violation description of the violation
     */
    void addViolation(PathViolation violation)
    {
        violations.add(violation);
    }


    /**
     * Return the violations, in the order they were found.
     *
     * @return list of violations
     */
    public List<PathViolation> getViolations()
    {
        return violations;
    }


    /**
     * Return the number of checks made: one for each file and directory examined, plus one for each
     * required file or directory that was missing.
     *
     * @return count
     */
    public long getCheckedCount()
    {
        return checkedCount;
    }


    /**
     * Return the number of files and directories found that the specification allows and does not check.
     * Nothing inside such a directory is counted.
     *
     * @return count
     */
    public long getUncheckedCount()
    {
        return uncheckedCount;
    }


    /**
     * Return the segments that were found directly inside the checked directory.  Each has the segments found
     * inside its directories.
     *
     * @return list of observed segments
     */
    public List<ObservedSegment> getObservedSegments()
    {
        return observedRoot.getChildren();
    }


    /**
     * Return the holder of the segments found directly inside the checked directory.
     *
     * @return observed segment for the checked directory
     */
    ObservedSegment getObservedRoot()
    {
        return observedRoot;
    }


    /**
     * Return the percentage of the checks that found no violation.  It is 100 only when there are no
     * violations, and it is 100 for an empty directory with nothing required.
     *
     * @return percentage from 0 to 100
     */
    public int getConformanceScore()
    {
        if (violations.isEmpty() || (checkedCount == 0))
        {
            return 100;
        }

        long conforming = checkedCount - violations.size();

        if (conforming <= 0)
        {
            return 0;
        }

        /*
         * Rounded down so that a tree with any violation never scores 100.
         */
        return (int) ((conforming * 100) / checkedCount);
    }
}
