/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.refdata;

import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.ContentRelevanceRuleDefinition;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ContentRelevanceRule defines the starter set of rules for recognizing the part that a file plays in the
 * content that it belongs to, from its name and the names of the directories that it is in.  They are published
 * as valid metadata values for the property name contentRelevanceRule, so that an organization can change them
 * and add its own.  The rules are used in the order of their names, and the first rule that matches a file
 * decides its relevance class.  Nothing in the starter set assigns the primary class: a file that no rule
 * matches is left without a ContentRelevance classification.
 */
public enum ContentRelevanceRule
{
    /**
     * Audit trails, signatures and checksums that record what happened and must not change.
     */
    AUDIT_FILES("05-audit-files",
       "Audit and signature files",
       "Audit trails, signatures and checksums that record what happened and must not change.",
       ContentRelevanceClass.AUDIT,
       "*.audit,*.sig,*.asc,*.sha256,*.sha512,*.md5,audit*.log",
       null,
       60),

    /**
     * Temporary files, lock files, editor backups and partial downloads.
     */
    SCRATCH_FILES("10-scratch-files",
       "Scratch files",
       "Temporary files, lock files, editor backups and partial downloads.",
       ContentRelevanceClass.SCRATCH,
       "*.tmp,*.temp,*.swp,*.lock,~*,*~,.#*,*.part,.DS_Store,Thumbs.db",
       null,
       90),

    /**
     * Files in a temporary or scratch directory.
     */
    SCRATCH_DIRECTORIES("15-scratch-directories",
       "Scratch directories",
       "Files in a temporary or scratch directory.",
       ContentRelevanceClass.SCRATCH,
       null,
       "tmp,temp,scratch,.cache,__pycache__,.ipynb_checkpoints",
       80),

    /**
     * Backup copies and compressed archives of other content.
     */
    BACKUP_FILES("20-backup-files",
       "Backup and archive files",
       "Backup copies and compressed archives of other content.",
       ContentRelevanceClass.ARCHIVE,
       "*.bak,*.backup,*.old,*.orig,copy_of_*,copy of *,*.tar,*.tar.gz,*.tgz,*.tar.bz2,*.7z",
       null,
       70),

    /**
     * Files in a directory that is a backup or copy of other content.
     */
    BACKUP_DIRECTORIES("25-backup-directories",
       "Backup and archive directories",
       "Files in a directory that is a backup or copy of other content.",
       ContentRelevanceClass.ARCHIVE,
       null,
       "backup,backups,archive,archives,copy_of_*,copy of *",
       70),

    /**
     * Checkpoints and restart files written part way through a run.
     */
    CHECKPOINT_FILES("30-checkpoint-files",
       "Checkpoint and restart files",
       "Checkpoints and restart files written part way through a run.",
       ContentRelevanceClass.INTERMEDIATE,
       "*.chk,*.ckpt,*.checkpoint,*.restart,*.rst",
       null,
       70),

    /**
     * Files in a checkpoint, restart or intermediate directory.
     */
    CHECKPOINT_DIRECTORIES("35-checkpoint-directories",
       "Checkpoint and restart directories",
       "Files in a checkpoint, restart or intermediate directory.",
       ContentRelevanceClass.INTERMEDIATE,
       null,
       "checkpoint,checkpoints,restart,restarts,intermediate",
       70),

    /**
     * Logs and compiled code produced as a by-product of running a tool.
     */
    GENERATED_FILES("40-generated-files",
       "Generated files",
       "Logs and compiled code produced as a by-product of running a tool.",
       ContentRelevanceClass.GENERATED,
       "*.log,*.out,*.err,*.pyc,*.o,*.class",
       null,
       70),

    /**
     * Files in a build output, dependency or log directory.
     */
    GENERATED_DIRECTORIES("45-generated-directories",
       "Generated directories",
       "Files in a build output, dependency or log directory.",
       ContentRelevanceClass.GENERATED,
       null,
       "build,target,dist,node_modules,logs,log",
       70),

    /**
     * Files in a directory of plots, reports or post-processing output calculated from the results.
     */
    DERIVED_DIRECTORIES("50-derived-directories",
       "Derived content directories",
       "Files in a directory of plots, reports or post-processing output calculated from the results.",
       ContentRelevanceClass.DERIVED,
       null,
       "plots,figures,thumbnails,postProcessing,post-processing",
       50),

    /**
     * Documentation and notices that accompany the content.
     */
    SUPPORTING_FILES("60-supporting-files",
       "Supporting files",
       "Documentation and notices that accompany the content.",
       ContentRelevanceClass.SUPPORTING,
       "README*,LICENSE*,NOTICE*,CHANGELOG*",
       null,
       60),

    ;

    private final String                ruleName;
    private final String                displayName;
    private final String                description;
    private final ContentRelevanceClass relevanceClass;
    private final String                fileNames;
    private final String                directoryNames;
    private final int                   confidence;


    /**
     * Constructor for individual enum value.
     *
     * @param ruleName unique name of the rule - the rules are used in name order
     * @param displayName display name of the rule
     * @param description description of the rule
     * @param relevanceClass relevance class that the rule assigns
     * @param fileNames comma-separated list of file name patterns, or null
     * @param directoryNames comma-separated list of directory name patterns, or null
     * @param confidence confidence in the relevance class (1-100)
     */
    ContentRelevanceRule(String                ruleName,
                         String                displayName,
                         String                description,
                         ContentRelevanceClass relevanceClass,
                         String                fileNames,
                         String                directoryNames,
                         int                   confidence)
    {
        this.ruleName       = ruleName;
        this.displayName    = displayName;
        this.description    = description;
        this.relevanceClass = relevanceClass;
        this.fileNames      = fileNames;
        this.directoryNames = directoryNames;
        this.confidence     = confidence;
    }


    /**
     * Return the unique name of the rule.
     *
     * @return string
     */
    public String getRuleName()
    {
        return ruleName;
    }


    /**
     * Return the display name of the rule.
     *
     * @return string
     */
    public String getDisplayName()
    {
        return displayName;
    }


    /**
     * Return the description of the rule.
     *
     * @return string
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the conditions of the rule, as they are stored in the additional properties of its valid metadata value.
     *
     * @return map of condition name to value
     */
    public Map<String, String> getConditions()
    {
        Map<String, String> conditions = new HashMap<>();

        conditions.put(ContentRelevanceRuleDefinition.RELEVANCE_CLASS_CONDITION, relevanceClass.getName());
        conditions.put(ContentRelevanceRuleDefinition.CONFIDENCE_CONDITION, Integer.toString(confidence));

        if (fileNames != null)
        {
            conditions.put(ContentRelevanceRuleDefinition.FILE_NAMES_CONDITION, fileNames);
        }

        if (directoryNames != null)
        {
            conditions.put(ContentRelevanceRuleDefinition.DIRECTORY_NAMES_CONDITION, directoryNames);
        }

        return conditions;
    }


    /**
     * Return the rule in the form that the ContentRelevanceClassifier uses.
     *
     * @return rule definition
     */
    public ContentRelevanceRuleDefinition getRuleDefinition()
    {
        return new ContentRelevanceRuleDefinition(ruleName, this.getConditions());
    }


    /**
     * Return all the starter rules in the form that the ContentRelevanceClassifier uses.
     *
     * @return list of rule definitions
     */
    public static List<ContentRelevanceRuleDefinition> getRuleDefinitions()
    {
        List<ContentRelevanceRuleDefinition> ruleDefinitions = new ArrayList<>();

        for (ContentRelevanceRule rule : ContentRelevanceRule.values())
        {
            ruleDefinitions.add(rule.getRuleDefinition());
        }

        return ruleDefinitions;
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "ContentRelevanceRule{" + ruleName + '}';
    }
}
