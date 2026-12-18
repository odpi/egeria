/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ObservedSegment describes the files or directories of one kind that were found at one place in a directory
 * tree when it was checked against a layout specification.  There is one for each path segment that was matched
 * in a folder, and one for each name that matched nothing, rather than one for each file.  The observed segments
 * form a tree that is the in-memory form of the PathSegmentAttributes of a DirectorySchemaType.
 */
public class ObservedSegment
{
    private final String                       segmentType;
    private final String                       namePattern;
    private final LayoutSegment                specificationSegment;
    private final boolean                      unchecked;
    private       int                          matchCount = 0;
    private final Map<String, ObservedSegment> children   = new LinkedHashMap<>();


    /**
     * Constructor.
     *
     * @param segmentType directory or file
     * @param namePattern the name pattern of the specification segment, or the name of the file or directory
     *                    that matches nothing
     * @param specificationSegment the path segment that the files or directories match (null if they match nothing)
     * @param unchecked are the files or directories allowed and not checked?
     */
    public ObservedSegment(String        segmentType,
                           String        namePattern,
                           LayoutSegment specificationSegment,
                           boolean       unchecked)
    {
        this.segmentType          = segmentType;
        this.namePattern          = namePattern;
        this.specificationSegment = specificationSegment;
        this.unchecked            = unchecked;
    }


    /**
     * Return whether the segment is a directory or a file.
     *
     * @return directory or file
     */
    public String getSegmentType()
    {
        return segmentType;
    }


    /**
     * Return whether the segment is a directory.
     *
     * @return boolean
     */
    public boolean isDirectory()
    {
        return LayoutSegment.DIRECTORY.equals(segmentType);
    }


    /**
     * Return the name pattern of the specification segment, or the name of the file or directory that matches
     * nothing.
     *
     * @return name or pattern
     */
    public String getNamePattern()
    {
        return namePattern;
    }


    /**
     * Return the path segment of the specification that the files or directories match.
     *
     * @return segment, or null if they match nothing in the specification
     */
    public LayoutSegment getSpecificationSegment()
    {
        return specificationSegment;
    }


    /**
     * Return whether the files or directories are allowed by the specification and not checked.
     *
     * @return boolean
     */
    public boolean isUnchecked()
    {
        return unchecked;
    }


    /**
     * Return the number of files or directories found.
     *
     * @return count
     */
    public int getMatchCount()
    {
        return matchCount;
    }


    /**
     * Record another file or directory.
     */
    void countMatch()
    {
        matchCount++;
    }


    /**
     * Return the segments observed inside the directories of this segment.
     *
     * @return list of segments
     */
    public List<ObservedSegment> getChildren()
    {
        return new ArrayList<>(children.values());
    }


    /**
     * Return the segment observed inside the directories of this segment for a path segment of the specification
     * or for a name that matches nothing, creating it if this is the first time it is seen.
     *
     * @param segmentType directory or file
     * @param namePattern the name pattern of the specification segment, or the name that matches nothing
     * @param specificationSegment the path segment that was matched (null if nothing was)
     * @param unchecked is the file or directory allowed and not checked?
     * @param maxUnexpected the largest number of segments that match nothing to keep - any more are left out
     * @return the observed segment, or null if it is left out
     */
    ObservedSegment getChild(String        segmentType,
                             String        namePattern,
                             LayoutSegment specificationSegment,
                             boolean       unchecked,
                             int           maxUnexpected)
    {
        String key = segmentType + ":" + (unchecked ? "unchecked:" : "") + namePattern;

        ObservedSegment child = children.get(key);

        if (child == null)
        {
            if (specificationSegment == null)
            {
                int unexpectedCount = 0;

                for (ObservedSegment existingChild : children.values())
                {
                    if (existingChild.getSpecificationSegment() == null)
                    {
                        unexpectedCount++;
                    }
                }

                if (unexpectedCount >= maxUnexpected)
                {
                    return null;
                }
            }

            child = new ObservedSegment(segmentType, namePattern, specificationSegment, unchecked);
            children.put(key, child);
        }

        return child;
    }
}
