/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.ArrayList;
import java.util.List;

/**
 * LayoutFolderRules holds the rules for what may, and must, be directly inside one kind of folder in a layout.
 * The folder is either the top-level folder of a specification or the directories that match a path segment.
 */
public class LayoutFolderRules
{
    private final List<AllowedSegmentRule>   allowedSegments   = new ArrayList<>();
    private final List<RequiredSegmentRule>  requiredSegments  = new ArrayList<>();
    private final List<UncheckedSegmentRule> uncheckedSegments = new ArrayList<>();


    /**
     * Default constructor
     */
    public LayoutFolderRules()
    {
    }


    /**
     * Return the rules for the files and directories that are allowed in the folder.
     *
     * @return list of rules
     */
    public List<AllowedSegmentRule> getAllowedSegments()
    {
        return allowedSegments;
    }


    /**
     * Return the rules for the files and directories that must be in the folder.
     *
     * @return list of rules
     */
    public List<RequiredSegmentRule> getRequiredSegments()
    {
        return requiredSegments;
    }


    /**
     * Return the rules for the files and directories that may be in the folder and are not checked.
     *
     * @return list of rules
     */
    public List<UncheckedSegmentRule> getUncheckedSegments()
    {
        return uncheckedSegments;
    }


    /**
     * Allow the files or directories that match a segment, any number of them.
     *
     * @param segment the path segment
     * @return the segment
     */
    public LayoutSegment allow(LayoutSegment segment)
    {
        allowedSegments.add(new AllowedSegmentRule(null, segment, true));
        return segment;
    }


    /**
     * Require a file or directory that matches a segment.
     *
     * @param segment the path segment
     * @return the segment
     */
    public LayoutSegment require(LayoutSegment segment)
    {
        requiredSegments.add(new RequiredSegmentRule(null, segment));
        return segment;
    }


    /**
     * Is the folder closed?  Anything in a closed folder that matches none of its segments is unexpected.  A
     * folder is closed if it has at least one allowed segment.
     *
     * @return boolean
     */
    public boolean isClosed()
    {
        return ! allowedSegments.isEmpty();
    }


    /**
     * Is there nothing to check in the folder?
     *
     * @return boolean
     */
    public boolean isEmpty()
    {
        return allowedSegments.isEmpty() && requiredSegments.isEmpty();
    }
}
