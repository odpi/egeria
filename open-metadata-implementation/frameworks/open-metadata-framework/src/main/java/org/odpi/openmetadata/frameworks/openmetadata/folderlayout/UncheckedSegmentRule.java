/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

/**
 * UncheckedSegmentRule says that the files or directories that match a path segment may be present directly
 * inside a folder and are not checked.  It is the in-memory form of an UncheckedPathSegment relationship.
 *
 * @param ruleId identifier of the rule in the specification (the label of the relationship; may be null)
 * @param segment the path segment
 */
public record UncheckedSegmentRule(String        ruleId,
                                   LayoutSegment segment)
{
}
