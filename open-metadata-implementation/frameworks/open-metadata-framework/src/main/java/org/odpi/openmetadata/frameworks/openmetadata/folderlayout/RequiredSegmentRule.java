/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.List;

/**
 * RequiredSegmentRule says that a file or directory that matches a path segment must be present directly inside
 * a folder.  It is the in-memory form of a RequiredPathSegment relationship.
 *
 * @param ruleId identifier of the rule in the specification (the label of the relationship; may be null)
 * @param segment the path segment
 * @param forEachTokens names of the tokens of the segment that the requirement is repeated for: every combination
 *                      of values seen for them, in any folder that the rule applies to, must be present in each
 *                      of those folders (null or empty for a requirement that is met by any one match)
 * @param whenPresent the rule applies only to a folder that contains this path (may be null)
 * @param whenAbsent the rule applies only to a folder with no file or directory that matches any of these names,
 *                   which may include * and ? (may be null)
 * @param category the kind of requirement, such as standard or study-consistency (may be null)
 */
public record RequiredSegmentRule(String        ruleId,
                                  LayoutSegment segment,
                                  List<String>  forEachTokens,
                                  String        whenPresent,
                                  List<String>  whenAbsent,
                                  String        category)
{
    /**
     * Create a requirement that is met by any one match and applies to every folder.
     *
     * @param ruleId identifier of the rule in the specification (may be null)
     * @param segment the path segment
     */
    public RequiredSegmentRule(String        ruleId,
                               LayoutSegment segment)
    {
        this(ruleId, segment, null, null, null, null);
    }


    /**
     * Is the requirement repeated for each value of some tokens?
     *
     * @return boolean
     */
    public boolean isForEach()
    {
        return (forEachTokens != null) && (! forEachTokens.isEmpty());
    }
}
