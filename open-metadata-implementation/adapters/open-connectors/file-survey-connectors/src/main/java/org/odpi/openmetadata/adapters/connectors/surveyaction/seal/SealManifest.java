/* SPDX-License-Identifier: Apache 2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.seal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

/**
 * SealManifest lists the members of sealed content as they were when the content was sealed.  It is written
 * once, to a file outside the sealed content, and never changed.  The Sealed classification on the element
 * that describes the content holds the location of the manifest file and the hash of its bytes.
 *
 * @param manifestVersion version of the manifest format
 * @param sealedElementGUID unique identifier of the element that describes the sealed content
 * @param rootPathName path name of the sealed file or directory, as it is catalogued
 * @param algorithm algorithm used to hash the content of each member
 * @param sealedTime when the content was sealed (ISO 8601)
 * @param sealedBy who, or what, sealed the content
 * @param memberCount number of members
 * @param totalSize total size of the members in bytes
 * @param members the members, in path order
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonPropertyOrder({"manifestVersion", "sealedElementGUID", "rootPathName", "algorithm", "sealedTime", "sealedBy", "memberCount", "totalSize", "members"})
public record SealManifest(int                      manifestVersion,
                           String                   sealedElementGUID,
                           String                   rootPathName,
                           String                   algorithm,
                           String                   sealedTime,
                           String                   sealedBy,
                           long                     memberCount,
                           long                     totalSize,
                           List<SealManifestMember> members)
{
    /**
     * The version of the manifest format written by this release.
     */
    public static final int CURRENT_VERSION = 1;
}
