/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.controls;

/**
 * MissingResourceRequest holds the names used in the request for action annotation that records that the
 * real-world resource described by a catalogued element could not be found.  The connector that looked for
 * the resource creates the annotation and links it to the element; a steward (or the connector's next look)
 * decides what happens to the element.
 */
public final class MissingResourceRequest
{
    /**
     * Annotation type of the request for action that records a missing resource.
     */
    public static final String ANNOTATION_TYPE = "Missing Resource";

    /**
     * Name of the action target that links the request for action to the element whose resource is missing.
     */
    public static final String ACTION_TARGET_NAME = "missingResource";

    /**
     * Analysis step recorded in the survey report and the annotation.
     */
    public static final String ANALYSIS_STEP = "Check Resource Exists";

    /**
     * Action property that holds the steward's conclusion.
     */
    public static final String RESOLUTION_PROPERTY = "resolution";

    /**
     * The resource has gone: the element is archived.
     */
    public static final String RESOLUTION_CONFIRMED = "confirmed";

    /**
     * The element stays in the catalog even though its resource can not be found.
     */
    public static final String RESOLUTION_DISMISSED = "dismissed";

    /**
     * Action property that holds the user that resolved the request.
     */
    public static final String RESOLVED_BY_PROPERTY = "resolvedBy";

    /**
     * Action property that holds the time that the request was resolved.
     */
    public static final String RESOLVED_TIME_PROPERTY = "resolvedTime";

    /**
     * Action property that holds the path name of the missing resource.
     */
    public static final String PATH_NAME_PROPERTY = "pathName";

    /**
     * Action property that holds the time that the resource was first found to be missing.
     */
    public static final String FIRST_MISSING_TIME_PROPERTY = "firstMissingTime";


    /**
     * This class only holds constants.
     */
    private MissingResourceRequest()
    {
    }
}
