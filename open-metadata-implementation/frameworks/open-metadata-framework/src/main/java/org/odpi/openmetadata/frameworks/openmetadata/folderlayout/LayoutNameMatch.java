/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.Map;

/**
 * LayoutNameMatch describes how the name of a file or directory matches a path segment.
 *
 * @param tokenValues the value of each token in the name, by token name, in the order that they appear
 * @param tokens the description of each token that has one, by token name.  Where a token has several
 *               descriptions, this is the one that applies to the name.
 */
public record LayoutNameMatch(Map<String, String>      tokenValues,
                              Map<String, LayoutToken> tokens)
{
}
