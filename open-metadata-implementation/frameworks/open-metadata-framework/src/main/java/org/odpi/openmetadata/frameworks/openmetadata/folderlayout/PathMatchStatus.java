/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

/**
 * PathMatchStatus describes how the path of a file or directory relates to a layout specification.
 */
public enum PathMatchStatus
{
    /**
     * The file or directory matches a path segment of the specification.
     */
    MATCHED,

    /**
     * The file or directory, or a directory above it, is one that the specification allows and does not check.
     */
    UNCHECKED,

    /**
     * The file or directory, or a directory above it, is in a folder that the specification describes and
     * matches nothing that is allowed there.
     */
    UNEXPECTED,

    /**
     * The file or directory is in a folder that the specification says nothing about.
     */
    NOT_DESCRIBED
}
