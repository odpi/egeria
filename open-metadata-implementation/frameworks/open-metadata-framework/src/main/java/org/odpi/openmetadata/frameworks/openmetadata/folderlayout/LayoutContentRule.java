/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.List;

/**
 * LayoutContentRule describes the fields that the content of a file must have.  It is the in-memory form of a
 * PathSegmentContent relationship and the DataStructure that it links to.
 *
 * @param ruleId identifier of the rule (the label of the PathSegmentContent relationship; may be null)
 * @param dataStructureGUID unique identifier of the DataStructure (may be null)
 * @param dataStructureName display name of the DataStructure
 * @param fields the fields that the content must have
 */
public record LayoutContentRule(String                   ruleId,
                                String                   dataStructureGUID,
                                String                   dataStructureName,
                                List<LayoutContentField> fields)
{
}
