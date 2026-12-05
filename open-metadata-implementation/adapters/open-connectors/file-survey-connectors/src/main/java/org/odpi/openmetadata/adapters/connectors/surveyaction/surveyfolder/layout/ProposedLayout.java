/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout;

import java.util.ArrayList;
import java.util.List;

/**
 * ProposedLayout is the layout proposed for a directory tree that has no layout standard, with the evidence
 * for it.  It is a proposal for a steward to confirm - nothing is enforced from it.
 */
public class ProposedLayout
{
    /**
     * SiblingGroup describes a set of directories that sit in the same place in the tree and so are expected
     * to look the same.
     *
     * @param pathPattern path pattern that all the directories match
     * @param memberCount number of directories in the group
     * @param matchingCount number of them that share the most common structure
     * @param outliers paths of the directories that do not share it, relative to the surveyed directory
     */
    public record SiblingGroup(String       pathPattern,
                               int          memberCount,
                               int          matchingCount,
                               List<String> outliers)
    {
    }

    private final DirectoryLayout    layout;
    private final List<SiblingGroup> siblingGroups = new ArrayList<>();


    /**
     * Constructor.
     *
     * @param layout the proposed layout
     */
    ProposedLayout(DirectoryLayout layout)
    {
        this.layout = layout;
    }


    /**
     * Record a group of sibling directories.
     *
     * @param siblingGroup description of the group
     */
    void addSiblingGroup(SiblingGroup siblingGroup)
    {
        siblingGroups.add(siblingGroup);
    }


    /**
     * Return the proposed layout.
     *
     * @return layout
     */
    public DirectoryLayout getLayout()
    {
        return layout;
    }


    /**
     * Return the proposed layout as a template.
     *
     * @return one path pattern per line
     */
    public String getProposedTemplate()
    {
        return layout.toTemplate();
    }


    /**
     * Return the groups of sibling directories that the proposal is based on.
     *
     * @return list of groups
     */
    public List<SiblingGroup> getSiblingGroups()
    {
        return siblingGroups;
    }


    /**
     * Return the number of sibling directories that were compared.
     *
     * @return count
     */
    public int getMemberCount()
    {
        int memberCount = 0;

        for (SiblingGroup siblingGroup : siblingGroups)
        {
            memberCount = memberCount + siblingGroup.memberCount();
        }

        return memberCount;
    }


    /**
     * Return the number of sibling directories that share the most common structure of their group.
     *
     * @return count
     */
    public int getMatchingCount()
    {
        int matchingCount = 0;

        for (SiblingGroup siblingGroup : siblingGroups)
        {
            matchingCount = matchingCount + siblingGroup.matchingCount();
        }

        return matchingCount;
    }


    /**
     * Return the percentage of the sibling directories that share the most common structure of their group.
     * For example, 9 of 12 directories with the same contents gives 75.  It is 0 if the tree has no sibling
     * directories to compare.
     *
     * @return percentage from 0 to 100
     */
    public int getHomogeneity()
    {
        int memberCount = getMemberCount();

        if (memberCount == 0)
        {
            return 0;
        }

        return (getMatchingCount() * 100) / memberCount;
    }


    /**
     * Return the confidence that the proposed layout is the intended one.  It is the homogeneity, reduced when
     * fewer than five sibling directories were compared because a pattern seen two or three times is weak
     * evidence.
     *
     * @return percentage from 0 to 100
     */
    public int getConfidence()
    {
        int memberCount = getMemberCount();

        if (memberCount >= 5)
        {
            return getHomogeneity();
        }

        return (getHomogeneity() * memberCount) / 5;
    }
}
