/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

/**
 * AllowedSegmentRule says that the files or directories that match a path segment are allowed directly inside
 * a folder.  It is the in-memory form of an AllowedPathSegment relationship.
 *
 * @param ruleId identifier of the rule in the specification (the label of the relationship; may be null)
 * @param segment the path segment
 * @param multiple may more than one file or directory in the folder match the segment?
 */
public record AllowedSegmentRule(String        ruleId,
                                 LayoutSegment segment,
                                 boolean       multiple)
{
}
