/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.fileclassifier;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * CompoundAsset describes a single logical data set that has been recognized in a directory tree by a compound
 * asset rule.  It is either a whole directory, or a group of files in the same directory.
 */
public class CompoundAsset
{
    private final CompoundAssetRuleDefinition rule;
    private final File                        location;
    private final List<File>                  memberFiles;
    private final String                      evidence;

    private boolean              summarized       = false;
    private long                 fileCount        = 0L;
    private long                 directoryCount   = 0L;
    private long                 totalSize        = 0L;
    private Date                 lastModifiedTime = null;
    private Date                 oldestModifiedTime = null;
    private final Map<String, Integer> fileExtensionCounts = new TreeMap<>();


    /**
     * Constructor for a directory that is a compound asset.
     *
     * @param rule rule that recognized it
     * @param directory the directory
     * @param evidence what the rule found
     */
    CompoundAsset(CompoundAssetRuleDefinition rule,
                  File                        directory,
                  String                      evidence)
    {
        this.rule        = rule;
        this.location    = directory;
        this.memberFiles = null;
        this.evidence    = evidence;
    }


    /**
     * Constructor for a group of sibling files that form a compound asset.
     *
     * @param rule rule that recognized it
     * @param primaryFile the file that leads the group
     * @param memberFiles all the files in the group, including the primary file
     * @param evidence what the rule found
     */
    CompoundAsset(CompoundAssetRuleDefinition rule,
                  File                        primaryFile,
                  List<File>                  memberFiles,
                  String                      evidence)
    {
        this.rule        = rule;
        this.location    = primaryFile;
        this.memberFiles = new ArrayList<>(memberFiles);
        this.evidence    = evidence;
    }


    /**
     * Return the rule that recognized the compound asset.
     *
     * @return rule
     */
    public CompoundAssetRuleDefinition getRule()
    {
        return rule;
    }


    /**
     * Return where the compound asset is: its directory, or the file that leads a group of sibling files.
     *
     * @return file
     */
    public File getLocation()
    {
        return location;
    }


    /**
     * Is the compound asset a whole directory (true) or a group of sibling files (false)?
     *
     * @return boolean
     */
    public boolean isDirectory()
    {
        return memberFiles == null;
    }


    /**
     * Return the files in a group of sibling files.
     *
     * @return list of files, or null if the compound asset is a directory
     */
    public List<File> getMemberFiles()
    {
        return memberFiles;
    }


    /**
     * Return what the rule found that identifies this as a compound asset.
     *
     * @return description
     */
    public String getEvidence()
    {
        return evidence;
    }


    /**
     * Return the number of files in the compound asset.
     *
     * @return count
     */
    public long getFileCount()
    {
        summarize();
        return fileCount;
    }


    /**
     * Return the number of directories inside the compound asset.
     *
     * @return count
     */
    public long getDirectoryCount()
    {
        summarize();
        return directoryCount;
    }


    /**
     * Return the total size of the files in the compound asset.
     *
     * @return bytes
     */
    public long getTotalSize()
    {
        summarize();
        return totalSize;
    }


    /**
     * Return the latest time that one of the files in the compound asset was modified.
     *
     * @return date, or null if there are no files
     */
    public Date getLastModifiedTime()
    {
        summarize();
        return lastModifiedTime;
    }


    /**
     * Return the modification time of the file in the compound asset that has been left unchanged for the longest time.
     *
     * @return date, or null if there are no files, or the file system does not supply modification times
     */
    public Date getOldestModifiedTime()
    {
        summarize();
        return oldestModifiedTime;
    }


    /**
     * Return the number of files with each file extension.  Files with no extension are counted under an
     * empty string.
     *
     * @return map of file extension to count, in file extension order
     */
    public Map<String, Integer> getFileExtensionCounts()
    {
        summarize();
        return fileExtensionCounts;
    }


    /**
     * Count the files inside the compound asset.  The files are not opened.
     */
    private synchronized void summarize()
    {
        if (! summarized)
        {
            if (memberFiles != null)
            {
                for (File memberFile : memberFiles)
                {
                    this.addFile(memberFile);
                }
            }
            else
            {
                this.addDirectory(location);
            }

            summarized = true;
        }
    }


    /**
     * Count the files in a directory and the directories beneath it.  Symbolic links are not followed.
     *
     * @param directory directory to count
     */
    private void addDirectory(File directory)
    {
        File[] nestedFiles = directory.listFiles();

        if (nestedFiles != null)
        {
            for (File nestedFile : nestedFiles)
            {
                if (Files.isSymbolicLink(nestedFile.toPath()))
                {
                    fileCount++;
                }
                else if (nestedFile.isDirectory())
                {
                    directoryCount++;
                    this.addDirectory(nestedFile);
                }
                else
                {
                    this.addFile(nestedFile);
                }
            }
        }
    }


    /**
     * Count a file.
     *
     * @param file file to count
     */
    private void addFile(File file)
    {
        fileCount++;
        totalSize = totalSize + file.length();

        long lastModified = file.lastModified();

        if ((lastModified > 0) && ((lastModifiedTime == null) || (lastModifiedTime.getTime() < lastModified)))
        {
            lastModifiedTime = new Date(lastModified);
        }

        if ((lastModified > 0) && ((oldestModifiedTime == null) || (oldestModifiedTime.getTime() > lastModified)))
        {
            oldestModifiedTime = new Date(lastModified);
        }

        String fileName  = file.getName();
        int    lastDot   = fileName.lastIndexOf('.');
        String extension = (lastDot > 0) ? fileName.substring(lastDot + 1) : "";

        fileExtensionCounts.merge(extension, 1, Integer::sum);
    }


    /**
     * Return the canonical path of the compound asset's location, or its absolute path if that fails.
     *
     * @return path name
     */
    public String getPathName()
    {
        try
        {
            return location.getCanonicalPath();
        }
        catch (IOException error)
        {
            return location.getAbsolutePath();
        }
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "CompoundAsset{" +
                "rule=" + rule.getName() +
                ", location=" + location +
                ", evidence='" + evidence + '\'' +
                '}';
    }
}
