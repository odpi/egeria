/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.ArrayList;
import java.util.List;

/**
 * FolderLayoutSpecification describes a standard layout for the files and directories beneath a directory.  It
 * is the in-memory form of a DataFolderLayoutSpecification, with the rules of the specifications that it
 * extends added to its own.
 */
public class FolderLayoutSpecification
{
    private final String            guid;
    private final String            qualifiedName;
    private final String            displayName;
    private final LayoutFolderRules rules = new LayoutFolderRules();


    /**
     * Constructor for a specification that is not catalogued.
     */
    public FolderLayoutSpecification()
    {
        this(null, null, null);
    }


    /**
     * Constructor.
     *
     * @param guid unique identifier of the DataFolderLayoutSpecification (may be null)
     * @param qualifiedName qualified name of the DataFolderLayoutSpecification (may be null)
     * @param displayName display name of the DataFolderLayoutSpecification (may be null)
     */
    public FolderLayoutSpecification(String guid,
                                     String qualifiedName,
                                     String displayName)
    {
        this.guid          = guid;
        this.qualifiedName = qualifiedName;
        this.displayName   = displayName;
    }


    /**
     * Return the unique identifier of the DataFolderLayoutSpecification.
     *
     * @return guid or null
     */
    public String getGUID()
    {
        return guid;
    }


    /**
     * Return the qualified name of the DataFolderLayoutSpecification.
     *
     * @return name or null
     */
    public String getQualifiedName()
    {
        return qualifiedName;
    }


    /**
     * Return the display name of the DataFolderLayoutSpecification.
     *
     * @return name or null
     */
    public String getDisplayName()
    {
        return displayName;
    }


    /**
     * Return the rules for what may, and must, be directly inside the top-level folder.
     *
     * @return rules
     */
    public LayoutFolderRules getRules()
    {
        return rules;
    }


    /**
     * Return whether the specification has any rules.
     *
     * @return boolean
     */
    public boolean isEmpty()
    {
        return rules.isEmpty();
    }


    /**
     * Describe the specification as text: one path pattern per line, where a line that ends in / is a directory.
     * A line is followed by [optional] if the segment is allowed but not required, [multiple] if more than one
     * file or directory may match it, [unchecked] if matching files and directories are not checked,
     * [required] if the segment is required in a folder that allows anything, and [role=...] if it has an
     * artifact role.  A requirement that has conditions is followed by [for each ...], [when present ...] or
     * [when absent ...].
     *
     * @return one path pattern per line
     */
    public String toTemplate()
    {
        StringBuilder template = new StringBuilder();

        addTemplateLines(template, "", rules, new ArrayList<>());

        return template.toString();
    }


    /**
     * Add the lines for the rules of a folder, and the folders nested in it.
     *
     * @param template text being built
     * @param parentPath path pattern of the folder, ending in / unless it is empty
     * @param folderRules rules of the folder
     * @param segmentsAbove the segments of the folders above - a segment may be nested in itself
     */
    private void addTemplateLines(StringBuilder       template,
                                  String              parentPath,
                                  LayoutFolderRules   folderRules,
                                  List<LayoutSegment> segmentsAbove)
    {
        List<LayoutSegment> described = new ArrayList<>();

        for (AllowedSegmentRule rule : folderRules.getAllowedSegments())
        {
            RequiredSegmentRule requiredRule = null;

            for (RequiredSegmentRule candidateRule : folderRules.getRequiredSegments())
            {
                if (candidateRule.segment() == rule.segment())
                {
                    requiredRule = candidateRule;
                    break;
                }
            }

            String flags = "";

            if (requiredRule == null)
            {
                flags = flags + " [optional]";
            }

            if (rule.multiple())
            {
                flags = flags + " [multiple]";
            }

            described.add(rule.segment());

            addTemplateLine(template, parentPath, rule.segment(), flags + getConditions(requiredRule), segmentsAbove);
        }

        for (RequiredSegmentRule rule : folderRules.getRequiredSegments())
        {
            if (! described.contains(rule.segment()))
            {
                addTemplateLine(template, parentPath, rule.segment(), " [required]" + getConditions(rule), segmentsAbove);
            }
        }

        for (UncheckedSegmentRule rule : folderRules.getUncheckedSegments())
        {
            addTemplateLine(template, parentPath, rule.segment(), " [unchecked]", segmentsAbove);
        }
    }


    /**
     * Describe the conditions of a requirement.
     *
     * @param rule the requirement (may be null)
     * @return text to follow the path pattern
     */
    private String getConditions(RequiredSegmentRule rule)
    {
        String conditions = "";

        if (rule != null)
        {
            if (rule.isForEach())
            {
                conditions = conditions + " [for each " + String.join(", ", rule.forEachTokens()) + "]";
            }

            if ((rule.whenPresent() != null) && (! rule.whenPresent().isBlank()))
            {
                conditions = conditions + " [when present " + rule.whenPresent() + "]";
            }

            if ((rule.whenAbsent() != null) && (! rule.whenAbsent().isEmpty()))
            {
                conditions = conditions + " [when absent " + String.join(", ", rule.whenAbsent()) + "]";
            }
        }

        return conditions;
    }


    /**
     * Add the line for a segment, and the lines for the rules of its folder.
     *
     * @param template text being built
     * @param parentPath path pattern of the folder that the segment is in, ending in / unless it is empty
     * @param segment the segment
     * @param flags text to follow the path pattern
     * @param segmentsAbove the segments of the folders above
     */
    private void addTemplateLine(StringBuilder       template,
                                 String              parentPath,
                                 LayoutSegment       segment,
                                 String              flags,
                                 List<LayoutSegment> segmentsAbove)
    {
        String path = parentPath + segment.getDisplayPattern();

        template.append(path).append(flags);

        if (segment.getArtifactRole() != null)
        {
            template.append(" [role=").append(segment.getArtifactRole()).append("]");
        }

        template.append("\n");

        if ((segment.isDirectory()) && (! segment.getRules().isEmpty()) && (! segmentsAbove.contains(segment)))
        {
            List<LayoutSegment> segmentsToHere = new ArrayList<>(segmentsAbove);

            segmentsToHere.add(segment);

            addTemplateLines(template, path, segment.getRules(), segmentsToHere);
        }
    }
}
