/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.seal;

import org.odpi.openmetadata.frameworks.openmetadata.enums.SealStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * SealVerification is the result of comparing sealed content with its manifest.
 */
public class SealVerification
{
    private final SealVerificationLevel level;
    private final List<String>          changedMembers    = new ArrayList<>();
    private final List<String>          missingMembers    = new ArrayList<>();
    private final List<String>          addedMembers      = new ArrayList<>();
    private final List<String>          unreadableMembers = new ArrayList<>();
    private long                        checkedCount      = 0L;
    private String                      manifestProblem   = null;
    private boolean                     manifestAltered   = false;


    /**
     * Constructor.
     *
     * @param level how thorough the verification is
     */
    public SealVerification(SealVerificationLevel level)
    {
        this.level = level;
    }


    /**
     * Return how thorough the verification was.
     *
     * @return level
     */
    public SealVerificationLevel getLevel() { return level; }


    /**
     * Return the members whose size, last modified time (quick verification) or content (full verification)
     * is different from the manifest.
     *
     * @return relative paths
     */
    public List<String> getChangedMembers() { return Collections.unmodifiableList(changedMembers); }


    /**
     * Record a member (relative path) for getChangedMembers.
     *
     * @param path relative path
     */
    void addChangedMember(String path) { changedMembers.add(path); }


    /**
     * Return the members in the manifest that can not be found.
     *
     * @return relative paths
     */
    public List<String> getMissingMembers() { return Collections.unmodifiableList(missingMembers); }


    /**
     * Record a member (relative path) for getMissingMembers.
     *
     * @param path relative path
     */
    void addMissingMember(String path) { missingMembers.add(path); }


    /**
     * Return the files in the sealed directory that are not in the manifest.
     *
     * @return relative paths
     */
    public List<String> getAddedMembers() { return Collections.unmodifiableList(addedMembers); }


    /**
     * Record a member (relative path) for getAddedMembers.
     *
     * @param path relative path
     */
    void addAddedMember(String path) { addedMembers.add(path); }


    /**
     * Return the members that could not be read, and so could not be hashed.
     *
     * @return relative paths
     */
    public List<String> getUnreadableMembers() { return Collections.unmodifiableList(unreadableMembers); }


    /**
     * Record a member (relative path) for getUnreadableMembers.
     *
     * @param path relative path
     */
    void addUnreadableMember(String path) { unreadableMembers.add(path); }


    /**
     * Return the number of members in the manifest that were looked for.
     *
     * @return count
     */
    public long getCheckedCount() { return checkedCount; }


    /**
     * Count a member that was looked for.
     */
    void incrementCheckedCount() { checkedCount++; }


    /**
     * Return why the manifest could not be used (null if it could).
     *
     * @return description or null
     */
    public String getManifestProblem() { return manifestProblem; }


    /**
     * Return whether the manifest is different from when the content was sealed.
     *
     * @return boolean
     */
    public boolean isManifestAltered() { return manifestAltered; }


    /**
     * Record that the manifest could not be read, so the content could not be compared with it.
     *
     * @param manifestProblem description of the problem
     */
    void setManifestUnavailable(String manifestProblem)
    {
        this.manifestProblem = manifestProblem;
    }


    /**
     * Record that the manifest is not the one written when the content was sealed.
     *
     * @param manifestProblem description of the problem
     */
    void setManifestAltered(String manifestProblem)
    {
        this.manifestProblem = manifestProblem;
        this.manifestAltered = true;
    }


    /**
     * Return the status that this verification gives the seal.  Missing members are reported in preference to
     * changed members, since nothing more can be said about a member that is not there.
     *
     * @return status
     */
    public SealStatus getStatus()
    {
        if (manifestAltered)
        {
            return SealStatus.CHANGED;
        }

        if (manifestProblem != null)
        {
            return SealStatus.NOT_VERIFIED;
        }

        if (! missingMembers.isEmpty())
        {
            return SealStatus.MISSING_MEMBERS;
        }

        if ((! changedMembers.isEmpty()) || (! addedMembers.isEmpty()))
        {
            return SealStatus.CHANGED;
        }

        if (! unreadableMembers.isEmpty())
        {
            return SealStatus.NOT_VERIFIED;
        }

        return SealStatus.INTACT;
    }


    /**
     * Return whether the verification found evidence that the sealed content is not as it was sealed.
     *
     * @return boolean
     */
    public boolean isBroken()
    {
        SealStatus status = this.getStatus();

        return (status == SealStatus.CHANGED) || (status == SealStatus.MISSING_MEMBERS);
    }
}
