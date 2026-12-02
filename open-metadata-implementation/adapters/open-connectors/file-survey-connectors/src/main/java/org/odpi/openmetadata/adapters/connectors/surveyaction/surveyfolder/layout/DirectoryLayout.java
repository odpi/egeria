/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DirectoryLayout describes the files and directories expected beneath a directory.  It is the in-memory form
 * of a DirectorySchemaType and its PathSegmentAttributes.
 * <br><br>
 * A layout can be written as a template: one path pattern per line, where a line that ends in / is a directory.
 * A line may be followed by [optional], [multiple] and [role=...] to describe the last segment of the path.
 * <pre>
 * campaign={id}/ [multiple]
 * campaign={id}/dp={n}_pressure={p}/ [multiple]
 * campaign={id}/dp={n}_pressure={p}/deck.inp [role=input deck]
 * campaign={id}/dp={n}_pressure={p}/solver.log
 * campaign={id}/dp={n}_pressure={p}/kpis.json [role=results summary]
 * </pre>
 */
public class DirectoryLayout
{
    private static final Pattern FLAG_PATTERN = Pattern.compile("\\s+\\[(optional|multiple|role=[^\\]]*)]\\s*$");

    private final List<PathSegment> segments = new ArrayList<>();


    /**
     * Default constructor
     */
    public DirectoryLayout()
    {
    }


    /**
     * Return the segments expected directly inside the directory.
     *
     * @return list of segments
     */
    public List<PathSegment> getSegments()
    {
        return segments;
    }


    /**
     * Add a segment that is expected directly inside the directory.
     *
     * @param segment top-level segment
     * @return the segment
     */
    public PathSegment addSegment(PathSegment segment)
    {
        segments.add(segment);
        return segment;
    }


    /**
     * Return whether the layout describes anything.
     *
     * @return boolean
     */
    public boolean isEmpty()
    {
        return segments.isEmpty();
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     * Template
     */

    /**
     * Build a layout from a template.  Blank lines and lines that start with # are ignored.
     *
     * @param template one path pattern per line
     * @return layout
     * @throws IllegalArgumentException a line of the template is not valid
     */
    public static DirectoryLayout fromTemplate(String template)
    {
        DirectoryLayout layout = new DirectoryLayout();

        if (template == null)
        {
            return layout;
        }

        for (String templateLine : template.split("\\R"))
        {
            String line = templateLine.strip();

            if ((line.isEmpty()) || (line.startsWith("#")))
            {
                continue;
            }

            /*
             * Take the flags off the end of the line.
             */
            boolean optional = false;
            boolean multiple = false;
            String  role     = null;
            Matcher matcher  = FLAG_PATTERN.matcher(line);

            while (matcher.find())
            {
                String flag = matcher.group(1);

                if ("optional".equals(flag))
                {
                    optional = true;
                }
                else if ("multiple".equals(flag))
                {
                    multiple = true;
                }
                else
                {
                    role = flag.substring("role=".length()).strip();
                }

                line    = line.substring(0, matcher.start());
                matcher = FLAG_PATTERN.matcher(line);
            }

            boolean      lastIsDirectory = line.endsWith("/");
            List<String> names           = splitPath(line);

            if (names.isEmpty())
            {
                throw new IllegalArgumentException("The layout template line '" + templateLine + "' has no path");
            }

            List<PathSegment> siblings = layout.segments;

            for (int i = 0; i < names.size(); i++)
            {
                boolean last        = (i == names.size() - 1);
                String  segmentType = (last && ! lastIsDirectory) ? PathSegment.FILE : PathSegment.DIRECTORY;
                PathSegment segment = PathSegment.find(siblings, segmentType, names.get(i));

                if (segment == null)
                {
                    segment = new PathSegment(segmentType, names.get(i));
                    siblings.add(segment);
                }

                if (last)
                {
                    segment.setRequired(! optional);
                    segment.setMultiple(multiple);

                    if ((role != null) && (! role.isEmpty()))
                    {
                        segment.setArtifactRole(role);
                    }
                }

                siblings = segment.getChildren();
            }
        }

        return layout;
    }


    /**
     * Split a path pattern into the name pattern for each level.  A / inside a variable is not a separator.
     *
     * @param path path pattern
     * @return list of name patterns
     */
    private static List<String> splitPath(String path)
    {
        List<String>  names   = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int           depth   = 0;

        for (char character : path.toCharArray())
        {
            if (character == '{')
            {
                depth++;
            }
            else if (character == '}')
            {
                depth--;
            }

            if ((character == '/') && (depth <= 0))
            {
                if (! current.isEmpty())
                {
                    names.add(current.toString());
                    current.setLength(0);
                }
            }
            else
            {
                current.append(character);
            }
        }

        if (! current.isEmpty())
        {
            names.add(current.toString());
        }

        return names;
    }


    /**
     * Write the layout as a template.
     *
     * @return one path pattern per line
     */
    public String toTemplate()
    {
        StringBuilder template = new StringBuilder();

        addTemplateLines(template, "", segments);

        return template.toString();
    }


    /**
     * Add the template lines for a list of segments, and the segments nested in them.
     *
     * @param template template being built
     * @param parentPath path pattern of the parent directory, ending in / unless it is empty
     * @param nestedSegments segments to add
     */
    private void addTemplateLines(StringBuilder     template,
                                  String            parentPath,
                                  List<PathSegment> nestedSegments)
    {
        for (PathSegment segment : nestedSegments)
        {
            String path = parentPath + segment.getNamePattern();

            if (segment.isDirectory())
            {
                path = path + "/";
            }

            template.append(path);

            if (! segment.isRequired())
            {
                template.append(" [optional]");
            }

            if (segment.isMultiple())
            {
                template.append(" [multiple]");
            }

            if (segment.getArtifactRole() != null)
            {
                template.append(" [role=").append(segment.getArtifactRole()).append("]");
            }

            template.append("\n");

            if (segment.isDirectory())
            {
                addTemplateLines(template, path, segment.getChildren());
            }
        }
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     * Validation
     */

    /**
     * Check a directory tree against this layout.
     * <ul>
     *     <li>Every file and directory must match one of the segments expected in its parent directory.</li>
     *     <li>A required segment must be matched at least once.</li>
     *     <li>A segment that is not multiple must be matched at most once.</li>
     *     <li>The contents of a directory are checked only if its segment has nested segments.</li>
     *     <li>A directory that is not expected is reported once - its contents are not checked.</li>
     *     <li>Files and directories whose names start with a dot are ignored.</li>
     * </ul>
     *
     * @param rootDirectory directory to check
     * @return the violations found and the conformance score
     */
    public LayoutValidation validate(File rootDirectory)
    {
        LayoutValidation validation = new LayoutValidation();

        if ((rootDirectory != null) && (! segments.isEmpty()))
        {
            validateDirectory(rootDirectory, "", segments, validation);
        }

        return validation;
    }


    /**
     * Return the files and directories in a directory that take part in a layout, in name order.
     *
     * @param directory directory to list
     * @return list of files and directories (empty if the directory cannot be read)
     */
    static List<File> listEntries(File directory)
    {
        List<File> entries = new ArrayList<>();
        File[]     files   = directory.listFiles();

        if (files != null)
        {
            Arrays.sort(files);

            for (File file : files)
            {
                if (! file.getName().startsWith("."))
                {
                    entries.add(file);
                }
            }
        }

        return entries;
    }


    /**
     * Check the contents of one directory.
     *
     * @param directory directory to check
     * @param directoryPath path of the directory relative to the root directory (empty for the root)
     * @param expectedSegments segments expected in the directory
     * @param validation results
     */
    private void validateDirectory(File              directory,
                                   String            directoryPath,
                                   List<PathSegment> expectedSegments,
                                   LayoutValidation  validation)
    {
        Map<PathSegment, Integer> matchCounts = new HashMap<>();

        for (File entry : listEntries(directory))
        {
            boolean entryIsDirectory = entry.isDirectory();
            String  entryPath        = directoryPath.isEmpty() ? entry.getName() : directoryPath + "/" + entry.getName();
            String  segmentType      = entryIsDirectory ? PathSegment.DIRECTORY : PathSegment.FILE;

            validation.countCheck();

            PathSegment segment = findMatch(expectedSegments, segmentType, entry.getName());

            if (segment == null)
            {
                validation.addViolation(new PathViolation(entryIsDirectory ? PathViolationType.UNEXPECTED_DIRECTORY : PathViolationType.UNEXPECTED_FILE,
                                                          entryPath,
                                                          getExpectedPatterns(expectedSegments, segmentType)));
                continue;
            }

            int matchCount = matchCounts.getOrDefault(segment, 0) + 1;

            matchCounts.put(segment, matchCount);

            if ((matchCount > 1) && (! segment.isMultiple()))
            {
                validation.addViolation(new PathViolation(PathViolationType.TOO_MANY, entryPath, segment.getNamePattern()));
            }
            else if ((entryIsDirectory) && (! segment.getChildren().isEmpty()) && (! Files.isSymbolicLink(entry.toPath())))
            {
                validateDirectory(entry, entryPath, segment.getChildren(), validation);
            }
        }

        for (PathSegment segment : expectedSegments)
        {
            if ((segment.isRequired()) && (! matchCounts.containsKey(segment)))
            {
                validation.countCheck();
                validation.addViolation(new PathViolation(PathViolationType.MISSING_REQUIRED,
                                                          directoryPath,
                                                          segment.getNamePattern() + (segment.isDirectory() ? "/" : "")));
            }
        }
    }


    /**
     * Find the segment that a file or directory matches.  A segment with a fixed name is preferred to one
     * with a variable, so that kpis.json matches kpis.json before it matches {name}.json.
     *
     * @param expectedSegments segments expected in the directory
     * @param segmentType directory or file
     * @param name name of the file or directory
     * @return matching segment or null
     */
    private PathSegment findMatch(List<PathSegment> expectedSegments,
                                  String            segmentType,
                                  String            name)
    {
        PathSegment variableMatch = null;

        for (PathSegment segment : expectedSegments)
        {
            if ((segment.getSegmentType().equals(segmentType)) && (segment.matches(name)))
            {
                if (! segment.isVariable())
                {
                    return segment;
                }

                if (variableMatch == null)
                {
                    variableMatch = segment;
                }
            }
        }

        return variableMatch;
    }


    /**
     * Describe what is expected in a directory, for a violation.
     *
     * @param expectedSegments segments expected in the directory
     * @param segmentType directory or file
     * @return the name patterns of the requested type, or a statement that there are none
     */
    private String getExpectedPatterns(List<PathSegment> expectedSegments,
                                       String            segmentType)
    {
        StringBuilder patterns = new StringBuilder();

        for (PathSegment segment : expectedSegments)
        {
            if (segment.getSegmentType().equals(segmentType))
            {
                if (! patterns.isEmpty())
                {
                    patterns.append(" | ");
                }

                patterns.append(segment.getNamePattern());

                if (segment.isDirectory())
                {
                    patterns.append("/");
                }
            }
        }

        if (patterns.isEmpty())
        {
            return PathSegment.FILE.equals(segmentType) ? "no files" : "no directories";
        }

        return patterns.toString();
    }
}
