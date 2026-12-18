/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout;

import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.AllowedSegmentRule;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.FolderLayoutSpecification;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.LayoutFolderRules;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.LayoutSegment;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.RequiredSegmentRule;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DirectoryLayout describes the files and directories expected beneath a directory as a tree.  It is the form
 * of a layout that is proposed by the folder survey and written as a template by a steward.  Adopting it turns
 * it into a DataFolderLayoutSpecification, which is what a directory is checked against.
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
     * Conversion to a layout specification
     */

    /**
     * Return the identifier of the rule that allows a segment in its parent directory.
     *
     * @param path path pattern of the segment, ending in / if it is a directory
     * @return identifier
     */
    public static String getAllowedRuleId(String path)
    {
        return "allowed:" + path;
    }


    /**
     * Return the identifier of the rule that requires a segment in its parent directory.
     *
     * @param path path pattern of the segment, ending in / if it is a directory
     * @return identifier
     */
    public static String getRequiredRuleId(String path)
    {
        return "required:" + path;
    }


    /**
     * Return this layout as a layout specification, which can be used to check a directory tree.
     * <ul>
     *     <li>Each segment is allowed in its parent directory, so every file and directory must match one of
     *     the segments expected in its parent directory.</li>
     *     <li>A segment that is not optional is also required in its parent directory.</li>
     *     <li>A segment that is not multiple must be matched at most once.</li>
     *     <li>The contents of a directory are checked only if its segment has nested segments.</li>
     * </ul>
     *
     * @return layout specification
     */
    public FolderLayoutSpecification toSpecification()
    {
        FolderLayoutSpecification specification = new FolderLayoutSpecification();

        addRules(specification.getRules(), "", segments);

        return specification;
    }


    /**
     * Add the rules for the segments expected in a directory, and the segments nested in them.
     *
     * @param rules the rules of the directory
     * @param parentPath path pattern of the directory, ending in / unless it is empty
     * @param nestedSegments segments expected in the directory
     */
    private void addRules(LayoutFolderRules rules,
                          String            parentPath,
                          List<PathSegment> nestedSegments)
    {
        for (PathSegment segment : nestedSegments)
        {
            String        path          = parentPath + segment.getNamePattern() + (segment.isDirectory() ? "/" : "");
            LayoutSegment layoutSegment = new LayoutSegment(segment.getSegmentType(), segment.getNamePattern());

            layoutSegment.setArtifactRole(segment.getArtifactRole());

            rules.getAllowedSegments().add(new AllowedSegmentRule(getAllowedRuleId(path), layoutSegment, segment.isMultiple()));

            if (segment.isRequired())
            {
                rules.getRequiredSegments().add(new RequiredSegmentRule(getRequiredRuleId(path), layoutSegment));
            }

            if (segment.isDirectory())
            {
                addRules(layoutSegment.getRules(), path, segment.getChildren());
            }
        }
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
}
