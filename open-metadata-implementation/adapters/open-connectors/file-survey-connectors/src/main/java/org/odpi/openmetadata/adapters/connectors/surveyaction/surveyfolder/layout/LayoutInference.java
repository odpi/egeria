/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LayoutInference proposes a layout for a directory tree by looking for directories that sit in the same place
 * and have the same structure.
 * <ol>
 *     <li>Each name is generalized: key=value becomes key={key}, a UUID becomes {uuid} and a run of digits
 *     becomes {n:\d+}.  So dp=004_pressure=150 becomes dp={dp}_pressure={pressure}.</li>
 *     <li>Directories in the same parent with the same generalized name are siblings.</li>
 *     <li>The structure of a sibling is the set of generalized names of its contents.  The most common
 *     structure among the siblings becomes the layout, and the proportion of siblings that have it is the
 *     homogeneity.</li>
 *     <li>A name that is identical in every sibling stays as it is (kpis.json); one that varies is
 *     written as its generalized pattern.</li>
 * </ol>
 */
public class LayoutInference
{
    private static final Pattern KEY_VALUE_PATTERN = Pattern.compile("([A-Za-z][A-Za-z0-9]*)=([^_=/]+)");
    private static final Pattern UUID_PATTERN      = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final Pattern DIGITS_PATTERN    = Pattern.compile("\\d+");
    private static final Pattern EXTENSION_PATTERN = Pattern.compile("\\.[A-Za-z][A-Za-z0-9]{0,7}$");

    private static final String  UUID_REGEX   = "[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}";
    private static final String  DIRECTORY_KEY = "d:";
    private static final String  FILE_KEY      = "f:";


    /**
     * Default constructor
     */
    public LayoutInference()
    {
    }


    /**
     * Propose a layout for a directory tree.
     *
     * @param rootDirectory directory to analyse
     * @return proposed layout with its homogeneity and confidence
     */
    public ProposedLayout infer(File rootDirectory)
    {
        DirectoryLayout layout   = new DirectoryLayout();
        ProposedLayout  proposal = new ProposedLayout(layout);

        if ((rootDirectory != null) && (rootDirectory.isDirectory()))
        {
            List<Member> members = new ArrayList<>();

            members.add(new Member(rootDirectory, ""));

            inferContents(members, "", layout.getSegments(), proposal);
        }

        return proposal;
    }


    /**
     * A directory that is being compared with its siblings.
     *
     * @param directory the directory
     * @param path its path relative to the root directory (empty for the root)
     */
    private record Member(File directory, String path)
    {
    }


    /**
     * Work out the segments expected inside a set of sibling directories.
     *
     * @param members the sibling directories
     * @param pathPattern path pattern that they all match (ending in / unless it is empty)
     * @param segments list to add the segments to
     * @param proposal proposal to add the description of the sibling group to
     */
    private void inferContents(List<Member>      members,
                               String            pathPattern,
                               List<PathSegment> segments,
                               ProposedLayout    proposal)
    {
        /*
         * Group the members by structure: the set of generalized names of their contents.
         */
        Map<String, List<Member>>                    membersByStructure = new TreeMap<>();
        Map<Member, Map<String, List<File>>>         contentsByMember   = new java.util.HashMap<>();

        for (Member member : members)
        {
            Map<String, List<File>> contents = new TreeMap<>();

            for (File entry : DirectoryLayout.listEntries(member.directory()))
            {
                boolean entryIsDirectory = entry.isDirectory();
                String  key              = (entryIsDirectory ? DIRECTORY_KEY : FILE_KEY) + generalize(entry.getName(), ! entryIsDirectory);

                contents.computeIfAbsent(key, k -> new ArrayList<>()).add(entry);
            }

            contentsByMember.put(member, contents);

            String structure = String.join("\n", new TreeSet<>(contents.keySet()));

            membersByStructure.computeIfAbsent(structure, k -> new ArrayList<>()).add(member);
        }

        /*
         * The most common structure is the one proposed.  With a tie, the first in sorted order is used so
         * the result does not depend on the order the directories are read.
         */
        List<Member> majority = null;

        for (List<Member> candidates : membersByStructure.values())
        {
            if ((majority == null) || (candidates.size() > majority.size()))
            {
                majority = candidates;
            }
        }

        if (majority == null)
        {
            return;
        }

        if (members.size() > 1)
        {
            List<String> outliers = new ArrayList<>();

            for (Member member : members)
            {
                if (! majority.contains(member))
                {
                    outliers.add(member.path());
                }
            }

            proposal.addSiblingGroup(new ProposedLayout.SiblingGroup(pathPattern, members.size(), majority.size(), outliers));
        }

        /*
         * Every member of the majority has the same keys.
         */
        for (String key : contentsByMember.get(majority.get(0)).keySet())
        {
            boolean      keyIsDirectory = key.startsWith(DIRECTORY_KEY);
            String       namePattern    = key.substring(DIRECTORY_KEY.length());
            boolean      multiple       = false;
            String       literalName    = null;
            boolean      sameName       = true;
            List<Member> nestedMembers  = new ArrayList<>();

            for (Member member : majority)
            {
                List<File> matches = contentsByMember.get(member).get(key);

                if (matches.size() > 1)
                {
                    multiple = true;
                }

                for (File match : matches)
                {
                    if (literalName == null)
                    {
                        literalName = match.getName();
                    }
                    else if (! literalName.equals(match.getName()))
                    {
                        sameName = false;
                    }

                    if ((keyIsDirectory) && (! Files.isSymbolicLink(match.toPath())))
                    {
                        nestedMembers.add(new Member(match, member.path().isEmpty() ? match.getName() : member.path() + "/" + match.getName()));
                    }
                }
            }

            if (sameName && (literalName != null) && (literalName.indexOf('{') < 0))
            {
                /*
                 * The name never varies, so it is expected exactly as it is.
                 */
                namePattern = literalName;
            }

            PathSegment segment = new PathSegment(keyIsDirectory ? PathSegment.DIRECTORY : PathSegment.FILE, namePattern);

            segment.setRequired(true);
            segment.setMultiple(multiple);
            segments.add(segment);

            if (! nestedMembers.isEmpty())
            {
                inferContents(nestedMembers, pathPattern + namePattern + "/", segment.getChildren(), proposal);
            }
        }
    }


    /**
     * Replace the parts of a name that vary from one file or directory to the next with variables.
     *
     * @param name name of a file or directory
     * @param isFile is this the name of a file (so that its extension is kept as it is)?
     * @return name pattern
     */
    static String generalize(String  name,
                             boolean isFile)
    {
        String stem      = name;
        String extension = "";

        if (isFile)
        {
            Matcher extensionMatcher = EXTENSION_PATTERN.matcher(name);

            if ((extensionMatcher.find()) && (extensionMatcher.start() > 0))
            {
                stem      = name.substring(0, extensionMatcher.start());
                extension = name.substring(extensionMatcher.start());
            }
        }

        /*
         * Braces in a name would be read as variables in the pattern, so a name that has them is left alone
         * and compared as it is.
         */
        if ((stem.indexOf('{') >= 0) || (stem.indexOf('}') >= 0))
        {
            return name;
        }

        /*
         * key=value becomes key={key}.  The parts between are generalized on their own.
         */
        StringBuilder pattern  = new StringBuilder();
        Matcher       matcher  = KEY_VALUE_PATTERN.matcher(stem);
        int           position = 0;

        while (matcher.find())
        {
            pattern.append(generalizeText(stem.substring(position, matcher.start())));
            pattern.append(matcher.group(1)).append("={").append(matcher.group(1)).append("}");
            position = matcher.end();
        }

        pattern.append(generalizeText(stem.substring(position)));
        pattern.append(extension);

        return pattern.toString();
    }


    /**
     * Replace UUIDs and runs of digits in a piece of text with variables.
     *
     * @param text part of a name
     * @return pattern
     */
    private static String generalizeText(String text)
    {
        StringBuilder pattern     = new StringBuilder();
        Matcher       uuidMatcher = UUID_PATTERN.matcher(text);
        int           position    = 0;

        while (uuidMatcher.find())
        {
            pattern.append(generalizeDigits(text.substring(position, uuidMatcher.start())));
            pattern.append("{uuid:").append(UUID_REGEX).append("}");
            position = uuidMatcher.end();
        }

        pattern.append(generalizeDigits(text.substring(position)));

        return pattern.toString();
    }


    /**
     * Replace runs of digits in a piece of text with a variable that matches digits.
     *
     * @param text part of a name
     * @return pattern
     */
    private static String generalizeDigits(String text)
    {
        return DIGITS_PATTERN.matcher(text).replaceAll(Matcher.quoteReplacement("{n:\\d+}"));
    }
}
