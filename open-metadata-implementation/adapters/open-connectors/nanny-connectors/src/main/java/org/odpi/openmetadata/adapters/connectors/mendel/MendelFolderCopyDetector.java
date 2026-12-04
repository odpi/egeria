/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.mendel;

import org.odpi.openmetadata.adapters.connectors.mendel.ffdc.MendelAuditCode;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLoggingBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentMatch;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataRelationship;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.StatusIdentifier;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyComparisonOperator;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyCondition;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.SearchProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.UpdateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * MendelFolderCopyDetector finds the folders, and the data sets stored as many files, that are copies of one
 * another, and links each pair with a PeerDuplicateLink that carries the evidence.
 * <br><br>
 * It works from the content fingerprints that a survey has recorded in the fingerprint property of the elements
 * that describe the folders and their files (the Folder Survey Service does this when its contentFingerprints
 * request parameter is RECORD).  It does not read any files.
 * <ul>
 *     <li>IDENTICAL - the two folders have the same content fingerprint, so they hold the same files with the
 *     same content.</li>
 *     <li>SUBSET - every catalogued file in one folder is at the same place in the other with the same content,
 *     and the other has more.</li>
 *     <li>DIVERGED - the folders share enough files with the same content to have a common origin, and each has
 *     files that differ from, or are missing from, the other.</li>
 * </ul>
 * The folder whose files were created first is recorded as the likely source.
 * <br><br>
 * A copy is a separate resource, not a second description of the same resource, so these links are left at
 * DISCOVERED.  The rest of Mendel does not validate them, raise to dos for them or consolidate their ends.  A
 * steward who decides otherwise changes the status of the link.
 * <br><br>
 * When two folders are linked, the folders at the same place beneath each of them are not linked as well: the
 * link between the parents explains them.  A link that this class created is updated when the evidence changes
 * and withdrawn (DEPRECATED) when the folders are no longer copies - but only while it is still DISCOVERED.
 */
public class MendelFolderCopyDetector extends AuditLoggingBase
{
    /**
     * The fewest files that must match before two folders with different fingerprints are linked.
     */
    static final int minimumPartialMatches = 2;

    /**
     * A file at the same relative path with the same content in more folders than this is not used to find
     * candidate pairs: it is boilerplate, such as a licence file, rather than evidence of a copy.
     */
    static final int maximumFoldersPerMember = 50;

    /**
     * The content fingerprint of an empty file, which is not evidence of anything.
     */
    static final String emptyContentFingerprint = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

    static final String withdrawnExplanation =
            "Withdrawn automatically: the content fingerprints no longer show that one of these elements is a copy of the other.";

    private final OpenMetadataStore  openMetadataStore;
    private final int                maxPageSize;
    private final PropertyHelper     propertyHelper;
    private final String             connectorName;
    private final int                overlapThreshold;


    /**
     * A folder, or a data set stored as many files, that has a content fingerprint.
     */
    static class Folder
    {
        final String              guid;
        final String              pathName;
        final String              fingerprint;
        final Map<String, String> members = new TreeMap<>();
        Date                      contentTime;

        Folder(String guid, String pathName, String fingerprint, Date contentTime)
        {
            this.guid        = guid;
            this.pathName    = pathName;
            this.fingerprint = fingerprint;
            this.contentTime = contentTime;
        }
    }


    /**
     * How the content of two folders compares.
     *
     * @param contentMatch the kind of match
     * @param matched members at the same place in both with the same content
     * @param differing members at the same place in both with different content
     * @param onlyInFirst members only in the first folder
     * @param onlyInSecond members only in the second folder
     */
    record Comparison(ContentMatch contentMatch,
                      int          matched,
                      int          differing,
                      int          onlyInFirst,
                      int          onlyInSecond)
    {
    }


    /**
     * What happened in one pass.
     *
     * @param linked new links
     * @param updated links whose evidence changed
     * @param withdrawn links whose grounds have gone
     */
    public record Outcome(int linked, int updated, int withdrawn)
    {
    }


    /**
     * Constructor.
     *
     * @param openMetadataStore access to open metadata
     * @param maxPageSize the largest page that the open metadata store returns
     * @param propertyHelper helper for working with element properties
     * @param connectorName name of the calling connector - used in messages and recorded in the links
     * @param overlapThreshold the percentage of the smaller folder's files that must match for two folders that
     *                         have each changed to be linked as diverged copies
     * @param auditLog logging destination
     */
    public MendelFolderCopyDetector(OpenMetadataStore  openMetadataStore,
                                    int                maxPageSize,
                                    PropertyHelper     propertyHelper,
                                    String             connectorName,
                                    int                overlapThreshold,
                                    AuditLog           auditLog)
    {
        super(auditLog);

        this.openMetadataStore  = openMetadataStore;
        this.maxPageSize        = maxPageSize;
        this.propertyHelper     = propertyHelper;
        this.connectorName      = connectorName;
        this.overlapThreshold   = overlapThreshold;
    }


    /**
     * Compare the content of two folders.
     *
     * @param first the first folder
     * @param second the second folder
     * @param overlapThreshold percentage of the smaller folder's members that must match for a diverged copy
     * @return how they compare, or null if there is no evidence that one is a copy of the other
     */
    static Comparison compare(Folder first,
                              Folder second,
                              int    overlapThreshold)
    {
        int matched      = 0;
        int differing    = 0;
        int onlyInFirst  = 0;

        for (Map.Entry<String, String> member : first.members.entrySet())
        {
            String otherFingerprint = second.members.get(member.getKey());

            if (otherFingerprint == null)
            {
                onlyInFirst++;
            }
            else if (otherFingerprint.equals(member.getValue()))
            {
                matched++;
            }
            else
            {
                differing++;
            }
        }

        int onlyInSecond = second.members.size() - matched - differing;

        if ((first.fingerprint != null) && (first.fingerprint.equals(second.fingerprint)))
        {
            return new Comparison(ContentMatch.IDENTICAL, matched, differing, onlyInFirst, onlyInSecond);
        }

        if (matched < minimumPartialMatches)
        {
            return null;
        }

        if (differing == 0)
        {
            if ((onlyInFirst == 0) && (onlyInSecond == 0))
            {
                /*
                 * Every catalogued file matches, and yet the fingerprints of the folders differ: the
                 * difference is in files that are not catalogued.
                 */
                return new Comparison(ContentMatch.DIVERGED, matched, differing, onlyInFirst, onlyInSecond);
            }

            if ((onlyInFirst == 0) || (onlyInSecond == 0))
            {
                return new Comparison(ContentMatch.SUBSET, matched, differing, onlyInFirst, onlyInSecond);
            }
        }

        int smaller = Math.min(first.members.size(), second.members.size());

        if ((long) matched * 100L >= (long) overlapThreshold * (long) smaller)
        {
            return new Comparison(ContentMatch.DIVERGED, matched, differing, onlyInFirst, onlyInSecond);
        }

        return null;
    }


    /**
     * Return the folder that is likely to be the original: the one whose content was created first.
     *
     * @param first the first folder
     * @param second the second folder
     * @return the likely source, or null if the creation times do not say
     */
    static Folder getLikelySource(Folder first,
                                  Folder second)
    {
        if ((first.contentTime == null) || (second.contentTime == null) || (first.contentTime.equals(second.contentTime)))
        {
            return null;
        }

        return first.contentTime.before(second.contentTime) ? first : second;
    }


    /**
     * Is one path the other, or above it?
     *
     * @param firstPath first path name
     * @param secondPath second path name
     * @return boolean
     */
    static boolean isSameOrNested(String firstPath,
                                  String secondPath)
    {
        return firstPath.equals(secondPath) || firstPath.startsWith(secondPath + "/") || secondPath.startsWith(firstPath + "/");
    }


    /**
     * Are two folders at the same place beneath two folders that are already linked?
     *
     * @param firstPath first path name
     * @param secondPath second path name
     * @param linkedPaths the pairs of path names that are linked
     * @return boolean
     */
    static boolean isCovered(String      firstPath,
                             String      secondPath,
                             Set<String> linkedPaths)
    {
        String first  = firstPath;
        String second = secondPath;

        while (true)
        {
            int firstSeparator  = first.lastIndexOf('/');
            int secondSeparator = second.lastIndexOf('/');

            if ((firstSeparator <= 0) || (secondSeparator <= 0) ||
                (! first.substring(firstSeparator).equals(second.substring(secondSeparator))))
            {
                return false;
            }

            first  = first.substring(0, firstSeparator);
            second = second.substring(0, secondSeparator);

            if (linkedPaths.contains(getPairKey(first, second)))
            {
                return true;
            }
        }
    }


    /**
     * Return a key for a pair of values that does not depend on their order.
     *
     * @param first first value
     * @param second second value
     * @return key
     */
    static String getPairKey(String first,
                             String second)
    {
        return (first.compareTo(second) <= 0) ? first + "\n" + second : second + "\n" + first;
    }


    /**
     * Give each folder the catalogued files beneath it, and the time its content was created.
     *
     * @param folders folders
     * @param filePathName path name of a file
     * @param fileFingerprint content fingerprint of the file
     * @param fileCreateTime when the file was created (may be null)
     */
    static void addMember(Map<String, List<Folder>> folders,
                          String                    filePathName,
                          String                    fileFingerprint,
                          Date                      fileCreateTime)
    {
        int separator = filePathName.lastIndexOf('/');

        while (separator > 0)
        {
            List<Folder> foldersAtPath = folders.get(filePathName.substring(0, separator));

            if (foldersAtPath != null)
            {
                for (Folder folder : foldersAtPath)
                {
                    folder.members.put(filePathName.substring(separator + 1), fileFingerprint);

                    if ((fileCreateTime != null) && ((folder.members.size() == 1) || (folder.contentTime == null) || (fileCreateTime.before(folder.contentTime))))
                    {
                        folder.contentTime = fileCreateTime;
                    }
                }
            }

            separator = filePathName.lastIndexOf('/', separator - 1);
        }
    }


    /**
     * Find the pairs of folders that may be copies of one another, parents before the folders beneath them.
     *
     * @param folders folders with their members
     * @return list of pairs
     */
    static List<Folder[]> getCandidates(List<Folder> folders)
    {
        Map<String, Folder[]> candidates = new HashMap<>();

        /*
         * The folders with the same fingerprint.  Each is paired with the likely original rather than with
         * every other, so that five copies produce four links rather than ten.
         */
        Map<String, List<Folder>> sameFingerprint = new HashMap<>();
        Set<String>               otherCopies     = new HashSet<>();

        for (Folder folder : folders)
        {
            sameFingerprint.computeIfAbsent(folder.fingerprint, key -> new ArrayList<>()).add(folder);
        }

        for (List<Folder> group : sameFingerprint.values())
        {
            if (group.size() > 1)
            {
                group.sort(Comparator.comparing((Folder folder) -> (folder.contentTime == null) ? Long.MAX_VALUE : folder.contentTime.getTime())
                                     .thenComparing(folder -> folder.pathName)
                                     .thenComparing(folder -> folder.guid));

                for (int i = 1; i < group.size(); i++)
                {
                    candidates.put(getPairKey(group.get(0).guid, group.get(i).guid), new Folder[]{group.get(0), group.get(i)});

                    /*
                     * The likely original stands for its identical copies when the folders with different
                     * fingerprints are compared.
                     */
                    if (! isSameOrNested(group.get(0).pathName, group.get(i).pathName))
                    {
                        otherCopies.add(group.get(i).guid);
                    }
                }
            }
        }

        /*
         * The folders that share a file: the same content at the same place beneath each.
         */
        Map<String, List<Folder>> sameMember = new HashMap<>();

        for (Folder folder : folders)
        {
            for (Map.Entry<String, String> member : folder.members.entrySet())
            {
                if (! emptyContentFingerprint.equals(member.getValue()))
                {
                    sameMember.computeIfAbsent(member.getKey() + "\n" + member.getValue(), key -> new ArrayList<>()).add(folder);
                }
            }
        }

        for (List<Folder> group : sameMember.values())
        {
            if ((group.size() > 1) && (group.size() <= maximumFoldersPerMember))
            {
                for (int i = 0; i < group.size(); i++)
                {
                    for (int j = i + 1; j < group.size(); j++)
                    {
                        if ((! group.get(i).fingerprint.equals(group.get(j).fingerprint)) &&
                            (! otherCopies.contains(group.get(i).guid)) && (! otherCopies.contains(group.get(j).guid)))
                        {
                            candidates.putIfAbsent(getPairKey(group.get(i).guid, group.get(j).guid), new Folder[]{group.get(i), group.get(j)});
                        }
                    }
                }
            }
        }

        List<Folder[]> ordered = new ArrayList<>(candidates.values());

        ordered.sort(Comparator.comparing((Folder[] pair) -> getDepth(pair[0].pathName) + getDepth(pair[1].pathName))
                               .thenComparing(pair -> getPairKey(pair[0].pathName, pair[1].pathName))
                               .thenComparing(pair -> getPairKey(pair[0].guid, pair[1].guid)));

        return ordered;
    }


    /**
     * Return the number of directories in a path name.
     *
     * @param pathName path name
     * @return count
     */
    private static int getDepth(String pathName)
    {
        int depth = 0;

        for (int i = 0; i < pathName.length(); i++)
        {
            if (pathName.charAt(i) == '/')
            {
                depth++;
            }
        }

        return depth;
    }


    /**
     * Describe the evidence for a link, for the people who read it.
     *
     * @param first the folder at end 1
     * @param second the folder at end 2
     * @param comparison how they compare
     * @param likelySource the likely original (may be null)
     * @return text
     */
    static String getNotes(Folder     first,
                           Folder     second,
                           Comparison comparison,
                           Folder     likelySource)
    {
        StringBuilder notes = new StringBuilder("Detected automatically from content fingerprints: ");

        switch (comparison.contentMatch())
        {
            case IDENTICAL -> notes.append(first.pathName).append(" and ").append(second.pathName)
                                   .append(" have the same content fingerprint, so they hold the same files with the same content.");
            case SUBSET ->
            {
                Folder smaller = (comparison.onlyInFirst() == 0) ? first : second;
                Folder larger  = (smaller == first) ? second : first;

                notes.append("each of the ").append(comparison.matched()).append(" catalogued files in ").append(smaller.pathName)
                     .append(" is at the same place in ").append(larger.pathName).append(" with the same content, and ")
                     .append(larger.pathName).append(" has ").append(comparison.onlyInFirst() + comparison.onlyInSecond()).append(" more.");
            }
            default -> notes.append(first.pathName).append(" and ").append(second.pathName).append(" share ")
                            .append(comparison.matched()).append(" catalogued files with the same content; ")
                            .append(comparison.differing()).append(" are at the same place with different content, ")
                            .append(comparison.onlyInFirst()).append(" are only in the first and ")
                            .append(comparison.onlyInSecond()).append(" are only in the second.");
        }

        if (likelySource != null)
        {
            notes.append("  ").append(likelySource.pathName).append(" is likely to be the original because its files were created first.");
        }
        else
        {
            notes.append("  The creation times of the files do not say which is the original.");
        }

        notes.append("  A copy is a separate resource, so this link is not validated automatically.");

        return notes.toString();
    }


    /**
     * Find the folders that are copies of one another and bring their duplicate links up to date.  A failure is
     * logged and left for the next refresh.
     *
     * @param duplicateLinks all of the duplicate links in the open metadata ecosystem
     * @return what was done
     */
    public Outcome detectCopies(List<OpenMetadataRelationship> duplicateLinks)
    {
        final String methodName = "detectCopies";

        int linked    = 0;
        int updated   = 0;
        int withdrawn = 0;

        try
        {
            /*
             * The folders with a content fingerprint, and the catalogued files beneath them.
             */
            Map<String, Folder>       foldersByGUID = new HashMap<>();
            Map<String, List<Folder>> foldersByPath = new HashMap<>();

            this.loadFolders(OpenMetadataType.FILE_FOLDER.typeName, OpenMetadataProperty.PATH_NAME.name, foldersByGUID, foldersByPath);
            this.loadFolders(OpenMetadataType.DATA_FILE_COLLECTION.typeName, OpenMetadataProperty.RESOURCE_NAME.name, foldersByGUID, foldersByPath);

            if (foldersByGUID.size() > 1)
            {
                for (OpenMetadataElement file : this.getFingerprintedElements(OpenMetadataType.DATA_FILE.typeName))
                {
                    String pathName = propertyHelper.getStringProperty(connectorName, OpenMetadataProperty.PATH_NAME.name, file.getElementProperties(), methodName);

                    if (pathName != null)
                    {
                        addMember(foldersByPath,
                                  pathName,
                                  propertyHelper.getStringProperty(connectorName, OpenMetadataProperty.FINGERPRINT.name, file.getElementProperties(), methodName),
                                  propertyHelper.getDateProperty(connectorName, OpenMetadataProperty.STORE_CREATE_TIME.name, file.getElementProperties(), methodName));
                    }
                }
            }

            /*
             * The links that are already there, whoever made them.
             */
            Map<String, OpenMetadataRelationship> existingLinks = new HashMap<>();

            for (OpenMetadataRelationship duplicateLink : duplicateLinks)
            {
                if ((duplicateLink.getElementAtEnd1() != null) && (duplicateLink.getElementAtEnd2() != null))
                {
                    existingLinks.put(getPairKey(duplicateLink.getElementAtEnd1().getGUID(), duplicateLink.getElementAtEnd2().getGUID()), duplicateLink);
                }
            }

            Set<String> linkedPaths  = new HashSet<>();
            Set<String> reviewedGUIDs = new HashSet<>();

            for (Folder[] pair : getCandidates(new ArrayList<>(foldersByGUID.values())))
            {
                if ((isSameOrNested(pair[0].pathName, pair[1].pathName)) || (isCovered(pair[0].pathName, pair[1].pathName, linkedPaths)))
                {
                    continue;
                }

                Comparison comparison = compare(pair[0], pair[1], overlapThreshold);

                if (comparison == null)
                {
                    continue;
                }

                linkedPaths.add(getPairKey(pair[0].pathName, pair[1].pathName));

                OpenMetadataRelationship existingLink = existingLinks.get(getPairKey(pair[0].guid, pair[1].guid));

                if (existingLink == null)
                {
                    Folder likelySource = getLikelySource(pair[0], pair[1]);
                    Folder first        = (likelySource == pair[1]) ? pair[1] : pair[0];
                    Folder second       = (first == pair[0]) ? pair[1] : pair[0];

                    if (first != pair[0])
                    {
                        comparison = new Comparison(comparison.contentMatch(), comparison.matched(), comparison.differing(), comparison.onlyInSecond(), comparison.onlyInFirst());
                    }

                    openMetadataStore.createRelatedElementsInStore(OpenMetadataType.PEER_DUPLICATE_LINK.typeName,
                                                                   first.guid,
                                                                   second.guid,
                                                                   null,
                                                                   null,
                                                                   this.getLinkProperties(first, second, comparison, likelySource));

                    linked++;
                }
                else
                {
                    reviewedGUIDs.add(existingLink.getRelationshipGUID());

                    if (this.refreshLink(existingLink, foldersByGUID))
                    {
                        updated++;
                    }
                }
            }

            /*
             * The links that this connector made earlier and that were not met above.
             */
            for (OpenMetadataRelationship duplicateLink : duplicateLinks)
            {
                if ((! reviewedGUIDs.contains(duplicateLink.getRelationshipGUID())) && (this.isOwnUndecidedLink(duplicateLink)))
                {
                    Folder first  = foldersByGUID.get(duplicateLink.getElementAtEnd1().getGUID());
                    Folder second = foldersByGUID.get(duplicateLink.getElementAtEnd2().getGUID());

                    if ((first != null) && (second != null) && (isCovered(first.pathName, second.pathName, linkedPaths)))
                    {
                        continue;
                    }

                    if ((first == null) || (second == null) || (isSameOrNested(first.pathName, second.pathName)) ||
                        (compare(first, second, overlapThreshold) == null))
                    {
                        ElementProperties properties = propertyHelper.addIntProperty(null,
                                                                                     OpenMetadataProperty.STATUS_IDENTIFIER.name,
                                                                                     StatusIdentifier.DEPRECATED.getOrdinal());

                        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.NOTES.name, withdrawnExplanation);

                        UpdateOptions updateOptions = openMetadataStore.getUpdateOptions(true);

                        updateOptions.setForDuplicateProcessing(true);

                        openMetadataStore.updateRelatedElementsInStore(duplicateLink.getRelationshipGUID(), updateOptions, properties);

                        withdrawn++;
                    }
                    else if (this.refreshLink(duplicateLink, foldersByGUID))
                    {
                        updated++;
                    }
                }
            }

            if ((linked > 0) || (updated > 0) || (withdrawn > 0))
            {
                logRecord(methodName,
                          MendelAuditCode.FOLDER_COPIES_LINKED.getMessageDefinition(connectorName,
                                                                                    Integer.toString(foldersByGUID.size()),
                                                                                    Integer.toString(linked),
                                                                                    Integer.toString(updated),
                                                                                    Integer.toString(withdrawn)));
            }
        }
        catch (Exception error)
        {
            logExceptionRecord(methodName,
                               MendelAuditCode.FOLDER_COPY_DETECTION_FAILED.getMessageDefinition(connectorName,
                                                                                                 error.getClass().getName(),
                                                                                                 error.getMessage()),
                               error);
        }

        return new Outcome(linked, updated, withdrawn);
    }


    /**
     * Is this a link that this connector created for a copy, and that nobody has ruled on?
     *
     * @param duplicateLink duplicate link
     * @return boolean
     */
    boolean isOwnUndecidedLink(OpenMetadataRelationship duplicateLink)
    {
        final String methodName = "isOwnUndecidedLink";

        if ((duplicateLink.getElementAtEnd1() == null) || (duplicateLink.getElementAtEnd2() == null))
        {
            return false;
        }

        ElementProperties properties = duplicateLink.getRelationshipProperties();

        return (propertyHelper.getEnumPropertySymbolicName(connectorName, OpenMetadataProperty.CONTENT_MATCH.name, properties, methodName) != null) &&
               (connectorName.equals(propertyHelper.getStringProperty(connectorName, OpenMetadataProperty.SOURCE.name, properties, methodName))) &&
               (propertyHelper.getIntProperty(connectorName, OpenMetadataProperty.STATUS_IDENTIFIER.name, properties, methodName) == StatusIdentifier.DISCOVERED.getOrdinal());
    }


    /**
     * Bring the evidence on a link up to date, if it is one that this connector made and nobody has ruled on.
     *
     * @param duplicateLink the link
     * @param foldersByGUID the folders
     * @return whether the link was updated
     * @throws Exception the update failed
     */
    private boolean refreshLink(OpenMetadataRelationship duplicateLink,
                                Map<String, Folder>      foldersByGUID) throws Exception
    {
        final String methodName = "refreshLink";

        if (! this.isOwnUndecidedLink(duplicateLink))
        {
            return false;
        }

        Folder first  = foldersByGUID.get(duplicateLink.getElementAtEnd1().getGUID());
        Folder second = foldersByGUID.get(duplicateLink.getElementAtEnd2().getGUID());

        if ((first == null) || (second == null))
        {
            return false;
        }

        Comparison comparison = compare(first, second, overlapThreshold);

        if (comparison == null)
        {
            return false;
        }

        Folder            likelySource = getLikelySource(first, second);
        ElementProperties properties   = duplicateLink.getRelationshipProperties();

        String recordedSource = propertyHelper.getStringProperty(connectorName, OpenMetadataProperty.LIKELY_SOURCE_GUID.name, properties, methodName);
        String newSource      = (likelySource == null) ? null : likelySource.guid;

        if ((comparison.contentMatch().name().equals(propertyHelper.getEnumPropertySymbolicName(connectorName, OpenMetadataProperty.CONTENT_MATCH.name, properties, methodName))) &&
            (comparison.matched() == propertyHelper.getIntProperty(connectorName, OpenMetadataProperty.MEMBERS_MATCHED.name, properties, methodName)) &&
            (comparison.differing() == propertyHelper.getIntProperty(connectorName, OpenMetadataProperty.MEMBERS_DIFFERING.name, properties, methodName)) &&
            (comparison.onlyInFirst() == propertyHelper.getIntProperty(connectorName, OpenMetadataProperty.MEMBERS_ONLY_AT_END1.name, properties, methodName)) &&
            (comparison.onlyInSecond() == propertyHelper.getIntProperty(connectorName, OpenMetadataProperty.MEMBERS_ONLY_AT_END2.name, properties, methodName)) &&
            ((newSource == null) ? (recordedSource == null) : newSource.equals(recordedSource)))
        {
            return false;
        }

        UpdateOptions updateOptions = openMetadataStore.getUpdateOptions(false);

        updateOptions.setForDuplicateProcessing(true);

        openMetadataStore.updateRelatedElementsInStore(duplicateLink.getRelationshipGUID(),
                                                       updateOptions,
                                                       this.getLinkProperties(first, second, comparison, likelySource));

        return true;
    }


    /**
     * Return the properties of a link between two copies.
     *
     * @param first the folder at end 1
     * @param second the folder at end 2
     * @param comparison how they compare
     * @param likelySource the likely original (may be null)
     * @return properties
     */
    private ElementProperties getLinkProperties(Folder     first,
                                                Folder     second,
                                                Comparison comparison,
                                                Folder     likelySource)
    {
        ElementProperties properties = propertyHelper.addIntProperty(null,
                                                                     OpenMetadataProperty.STATUS_IDENTIFIER.name,
                                                                     StatusIdentifier.DISCOVERED.getOrdinal());

        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.SOURCE.name, connectorName);
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.NOTES.name, getNotes(first, second, comparison, likelySource));
        properties = propertyHelper.addEnumProperty(properties, OpenMetadataProperty.CONTENT_MATCH.name, ContentMatch.getOpenTypeName(), comparison.contentMatch().name());

        if (likelySource != null)
        {
            properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.LIKELY_SOURCE_GUID.name, likelySource.guid);
        }

        properties = propertyHelper.addIntProperty(properties, OpenMetadataProperty.MEMBERS_MATCHED.name, comparison.matched());
        properties = propertyHelper.addIntProperty(properties, OpenMetadataProperty.MEMBERS_DIFFERING.name, comparison.differing());
        properties = propertyHelper.addIntProperty(properties, OpenMetadataProperty.MEMBERS_ONLY_AT_END1.name, comparison.onlyInFirst());
        properties = propertyHelper.addIntProperty(properties, OpenMetadataProperty.MEMBERS_ONLY_AT_END2.name, comparison.onlyInSecond());

        return properties;
    }


    /**
     * Retrieve the folders, or data sets, that have a content fingerprint.
     *
     * @param typeName type of element
     * @param pathPropertyName the property that holds its path name
     * @param foldersByGUID receives the folders
     * @param foldersByPath receives the folders
     * @throws Exception the retrieval failed
     */
    private void loadFolders(String                    typeName,
                             String                    pathPropertyName,
                             Map<String, Folder>       foldersByGUID,
                             Map<String, List<Folder>> foldersByPath) throws Exception
    {
        final String methodName = "loadFolders";

        for (OpenMetadataElement element : this.getFingerprintedElements(typeName))
        {
            String pathName    = propertyHelper.getStringProperty(connectorName, pathPropertyName, element.getElementProperties(), methodName);
            String fingerprint = propertyHelper.getStringProperty(connectorName, OpenMetadataProperty.FINGERPRINT.name, element.getElementProperties(), methodName);

            if ((pathName != null) && (fingerprint != null) && (! foldersByGUID.containsKey(element.getElementGUID())))
            {
                while ((pathName.length() > 1) && (pathName.endsWith("/")))
                {
                    pathName = pathName.substring(0, pathName.length() - 1);
                }

                Folder folder = new Folder(element.getElementGUID(),
                                           pathName,
                                           fingerprint,
                                           propertyHelper.getDateProperty(connectorName, OpenMetadataProperty.STORE_CREATE_TIME.name, element.getElementProperties(), methodName));

                foldersByGUID.put(folder.guid, folder);
                foldersByPath.computeIfAbsent(pathName, key -> new ArrayList<>()).add(folder);
            }
        }
    }


    /**
     * Retrieve the elements of a type that have a fingerprint.
     *
     * @param typeName type of element
     * @return list of elements
     * @throws Exception the retrieval failed
     */
    private List<OpenMetadataElement> getFingerprintedElements(String typeName) throws Exception
    {
        List<OpenMetadataElement> elements = new ArrayList<>();

        PropertyCondition condition = new PropertyCondition();

        condition.setProperty(OpenMetadataProperty.FINGERPRINT.name);
        condition.setOperator(PropertyComparisonOperator.NOT_NULL);

        SearchProperties searchProperties = new SearchProperties();

        searchProperties.setConditions(List.of(condition));

        int startFrom = 0;
        int pageSize  = maxPageSize;

        if (pageSize <= 0)
        {
            pageSize = 100;
        }

        while (true)
        {
            QueryOptions queryOptions = new QueryOptions();

            queryOptions.setForDuplicateProcessing(true);
            queryOptions.setMetadataElementTypeName(typeName);
            queryOptions.setStartFrom(startFrom);
            queryOptions.setPageSize(pageSize);

            List<OpenMetadataElement> page = openMetadataStore.findMetadataElements(searchProperties, null, queryOptions);

            /*
             * An empty page is one whose elements were all filtered out; a null page is the end.
             */
            if (page == null)
            {
                break;
            }

            for (OpenMetadataElement element : page)
            {
                if (element != null)
                {
                    elements.add(element);
                }
            }

            startFrom = startFrom + pageSize;
        }

        return elements;
    }
}
