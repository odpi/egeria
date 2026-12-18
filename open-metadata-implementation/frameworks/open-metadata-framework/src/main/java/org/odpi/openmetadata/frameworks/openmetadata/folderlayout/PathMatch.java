/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.List;
import java.util.Map;

/**
 * PathMatch is the result of matching the path of one file or directory against a layout specification.
 *
 * @param status how the path relates to the specification
 * @param segment the path segment that the file or directory matches (null unless the status is MATCHED)
 * @param tokenValues the values of the tokens in the name of the file or directory, by token name, in the order
 *                    of the tokens in the name pattern (empty unless the status is MATCHED)
 * @param matchedSegments the path segments matched by each level of the path, from the top, as far as the path
 *                        matches
 * @param matchedNames the token values, and the descriptions of the tokens, for each of the matched segments
 */
public record PathMatch(PathMatchStatus      status,
                        LayoutSegment        segment,
                        Map<String, String>  tokenValues,
                        List<LayoutSegment>  matchedSegments,
                        List<LayoutNameMatch> matchedNames)
{
    /**
     * Return whether the file or directory matches a path segment of the specification.
     *
     * @return boolean
     */
    public boolean isMatched()
    {
        return status == PathMatchStatus.MATCHED;
    }
}
