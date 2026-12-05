/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * FolderProfileCache is the profile of a directory, and everything beneath it, as it is stored in the JSON
 * properties of the directory's change fingerprint annotation.  When a later survey finds that the directory's
 * change fingerprint is the same, it uses these figures instead of profiling the directory again.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class FolderProfileCache
{
    /**
     * The key used in the maps for a value that is null, such as a file with no file type.
     */
    public static final String NULL_KEY = "<null>";

    /**
     * The current version of the layout of this cache.  Version 2 added the oldest file modification times.
     * A profile cached by an earlier version is not used, because it is missing values that the survey reports.
     */
    public static final int CURRENT_VERSION = 2;

    /**
     * Version of the layout of this cache.
     */
    public int version = CURRENT_VERSION;

    /**
     * The survey options that the profile depends on.  The cache is only used by a survey with the same options.
     */
    public String options = null;

    /**
     * Path of the directory relative to the surveyed directory, using / as the separator.  The surveyed
     * directory is the empty string.
     */
    public String relativePath = null;

    /**
     * Number of files.
     */
    public long fileCount = 0L;

    /**
     * Number of directories.
     */
    public long folderCount = 0L;

    /**
     * Number of readable files.
     */
    public long canReadCount = 0L;

    /**
     * Number of writable files.
     */
    public long canWriteCount = 0L;

    /**
     * Number of executable files.
     */
    public long canExecuteCount = 0L;

    /**
     * Number of symbolic links.
     */
    public long symLinkCount = 0L;

    /**
     * Number of hidden files.
     */
    public long hiddenCount = 0L;

    /**
     * Number of files that are inside compound assets.
     */
    public long compoundAssetFileCount = 0L;

    /**
     * Total size of the files.
     */
    public double totalSize = 0D;

    /**
     * Latest file creation time.
     */
    public Long lastFileCreationTime = null;

    /**
     * Latest file modification time.
     */
    public Long lastFileModificationTime = null;

    /**
     * Modification time of the file that has been left unchanged for the longest time.
     */
    public Long oldestFileModificationTime = null;

    /**
     * Number of files with each file extension.
     */
    public Map<String, Integer> fileExtensionCounts = new TreeMap<>();

    /**
     * Number of files of each file type.
     */
    public Map<String, Integer> fileTypeCounts = new TreeMap<>();

    /**
     * Number of files with each file name.
     */
    public Map<String, Integer> fileNameCounts = new TreeMap<>();

    /**
     * Number of files that would be catalogued as each type of asset.
     */
    public Map<String, Integer> assetTypeCounts = new TreeMap<>();

    /**
     * Number of files of each deployed implementation type.
     */
    public Map<String, Integer> deployedImplementationTypeCounts = new TreeMap<>();

    /**
     * The files that could not be classified from the reference data, as rows for the log file.
     */
    public List<String> missingReferenceData = new ArrayList<>();

    /**
     * The compound assets found.
     */
    public List<CompoundAssetSummary> compoundAssets = new ArrayList<>();


    /**
     * Default constructor
     */
    public FolderProfileCache()
    {
    }


    /**
     * Copy a map of counts in a form that can be written as JSON: in key order, with no null key.
     *
     * @param counts counts
     * @return copy
     */
    static Map<String, Integer> toCachedCounts(Map<String, Integer> counts)
    {
        Map<String, Integer> cachedCounts = new TreeMap<>();

        for (Map.Entry<String, Integer> count : counts.entrySet())
        {
            cachedCounts.put((count.getKey() == null) ? NULL_KEY : count.getKey(), count.getValue());
        }

        return cachedCounts;
    }


    /**
     * Add cached counts to a map of counts.
     *
     * @param cachedCounts counts from the cache (may be null)
     * @param counts map to add them to
     */
    static void fromCachedCounts(Map<String, Integer> cachedCounts,
                                 Map<String, Integer> counts)
    {
        if (cachedCounts != null)
        {
            for (Map.Entry<String, Integer> count : cachedCounts.entrySet())
            {
                if (count.getValue() != null)
                {
                    counts.merge(NULL_KEY.equals(count.getKey()) ? null : count.getKey(), count.getValue(), Integer::sum);
                }
            }
        }
    }


    /**
     * CompoundAssetSummary describes a compound asset: a single data set that is stored as many files.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown=true)
    public static class CompoundAssetSummary
    {
        /**
         * Path of the compound asset relative to the surveyed directory, using / as the separator.
         */
        public String relativePath = null;

        /**
         * Name of the rule that recognized the compound asset.
         */
        public String ruleName = null;

        /**
         * Display name of the rule.
         */
        public String ruleDisplayName = null;

        /**
         * Type of rule.
         */
        public String ruleType = null;

        /**
         * The deployed implementation type that the rule gives to the data set.
         */
        public String deployedImplementationType = null;

        /**
         * What the rule found.
         */
        public String foldEvidence = null;

        /**
         * Is the compound asset a whole directory (true) or a group of files in the same directory (false)?
         */
        public boolean directory = true;

        /**
         * Names of the files in a group of files in the same directory.
         */
        public List<String> memberFiles = null;

        /**
         * Number of files in the compound asset.
         */
        public long fileCount = 0L;

        /**
         * Number of directories inside the compound asset.
         */
        public long directoryCount = 0L;

        /**
         * Total size of the files in the compound asset.
         */
        public long totalFileSize = 0L;

        /**
         * Latest time that a file in the compound asset was modified.
         */
        public Long lastFileModificationTime = null;

        /**
         * Modification time of the file in the compound asset that has been left unchanged for the longest time.
         */
        public Long oldestFileModificationTime = null;

        /**
         * Number of files with each file extension.
         */
        public Map<String, Integer> fileExtensionCounts = null;


        /**
         * Default constructor
         */
        public CompoundAssetSummary()
        {
        }
    }
}
