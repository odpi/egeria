/* SPDX-License-Identifier: Apache 2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.seal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * SealManifestMember describes one file in sealed content, as it was when the content was sealed.
 *
 * @param path path of the file relative to the root of the sealed content, using / as the separator.  For a
 *             sealed file, this is the name of the file.
 * @param size size of the file in bytes
 * @param lastModified last modified time of the file, in milliseconds since the epoch
 * @param hash hash of the content of the file, in hexadecimal
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonPropertyOrder({"path", "size", "lastModified", "hash"})
public record SealManifestMember(String path,
                                 long   size,
                                 long   lastModified,
                                 String hash)
{
}
