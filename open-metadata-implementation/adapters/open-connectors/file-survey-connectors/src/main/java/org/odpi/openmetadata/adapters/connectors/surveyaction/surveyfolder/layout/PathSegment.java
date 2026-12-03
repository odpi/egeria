/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * PathSegment describes a file or directory that is expected at one level of a directory layout.  It is the
 * in-memory form of a PathSegmentAttribute.
 * <br><br>
 * The name pattern is literal text with variables.  {name} matches any text and {name:regex} matches text that
 * also matches the regular expression.  For example, dp={n}_pressure={p} matches dp=004_pressure=150, and
 * run_{n:\d+}.log matches run_12.log but not run_final.log.
 */
public class PathSegment
{
    /**
     * Value of segmentType for a directory.
     */
    public static final String DIRECTORY = "directory";

    /**
     * Value of segmentType for a file.
     */
    public static final String FILE = "file";

    private static final String ANY_TEXT = "[^/]+?";

    private final String            segmentType;
    private final String            namePattern;
    private final Pattern           compiledPattern;
    private final boolean           variable;
    private       boolean           required     = true;
    private       boolean           multiple     = false;
    private       String            artifactRole = null;
    private final List<PathSegment> children     = new ArrayList<>();


    /**
     * Constructor.
     *
     * @param segmentType directory or file (anything other than "file" is treated as a directory)
     * @param namePattern pattern for the name of the file or directory
     * @throws IllegalArgumentException the name pattern is null, empty or not a valid pattern
     */
    public PathSegment(String segmentType,
                       String namePattern)
    {
        if ((namePattern == null) || (namePattern.isBlank()))
        {
            throw new IllegalArgumentException("A path segment needs a name pattern");
        }

        this.segmentType     = FILE.equalsIgnoreCase(segmentType) ? FILE : DIRECTORY;
        this.namePattern     = namePattern;
        this.variable        = namePattern.indexOf('{') >= 0;
        this.compiledPattern = compile(namePattern);
    }


    /**
     * Turn a name pattern into a regular expression.
     *
     * @param namePattern pattern for a name
     * @return compiled regular expression that must match the whole name
     * @throws IllegalArgumentException the pattern has an unclosed variable or an invalid regular expression
     */
    static Pattern compile(String namePattern)
    {
        StringBuilder regex   = new StringBuilder();
        StringBuilder literal = new StringBuilder();
        int           index   = 0;

        while (index < namePattern.length())
        {
            char character = namePattern.charAt(index);

            if (character == '{')
            {
                /*
                 * Find the matching close brace - the regular expression may itself use braces.
                 */
                int depth = 1;
                int end   = index + 1;

                while ((end < namePattern.length()) && (depth > 0))
                {
                    if (namePattern.charAt(end) == '{')
                    {
                        depth++;
                    }
                    else if (namePattern.charAt(end) == '}')
                    {
                        depth--;
                    }

                    end++;
                }

                if (depth > 0)
                {
                    throw new IllegalArgumentException("The name pattern " + namePattern + " has a variable that is not closed with }");
                }

                if (! literal.isEmpty())
                {
                    regex.append(Pattern.quote(literal.toString()));
                    literal.setLength(0);
                }

                String variableDefinition = namePattern.substring(index + 1, end - 1);
                int    colon              = variableDefinition.indexOf(':');

                if ((colon >= 0) && (colon < variableDefinition.length() - 1))
                {
                    regex.append("(?:").append(variableDefinition.substring(colon + 1)).append(")");
                }
                else
                {
                    regex.append(ANY_TEXT);
                }

                index = end;
            }
            else
            {
                literal.append(character);
                index++;
            }
        }

        if (! literal.isEmpty())
        {
            regex.append(Pattern.quote(literal.toString()));
        }

        try
        {
            return Pattern.compile(regex.toString());
        }
        catch (PatternSyntaxException error)
        {
            throw new IllegalArgumentException("The name pattern " + namePattern + " is not valid: " + error.getMessage(), error);
        }
    }


    /**
     * Does the name of a file or directory match this segment's name pattern?
     *
     * @param name name of a file or directory (not its path)
     * @return boolean
     */
    public boolean matches(String name)
    {
        return (name != null) && compiledPattern.matcher(name).matches();
    }


    /**
     * Return whether this segment describes a directory or a file.
     *
     * @return directory or file
     */
    public String getSegmentType()
    {
        return segmentType;
    }


    /**
     * Return whether this segment describes a directory.
     *
     * @return boolean
     */
    public boolean isDirectory()
    {
        return DIRECTORY.equals(segmentType);
    }


    /**
     * Return the pattern for the name of the file or directory.
     *
     * @return pattern
     */
    public String getNamePattern()
    {
        return namePattern;
    }


    /**
     * Return whether the name pattern includes a variable.
     *
     * @return boolean
     */
    public boolean isVariable()
    {
        return variable;
    }


    /**
     * Return whether a matching file or directory must be present.
     *
     * @return boolean
     */
    public boolean isRequired()
    {
        return required;
    }


    /**
     * Set up whether a matching file or directory must be present.
     *
     * @param required boolean
     * @return this segment
     */
    public PathSegment setRequired(boolean required)
    {
        this.required = required;
        return this;
    }


    /**
     * Return whether more than one file or directory in the same parent directory may match.
     *
     * @return boolean
     */
    public boolean isMultiple()
    {
        return multiple;
    }


    /**
     * Set up whether more than one file or directory in the same parent directory may match.
     *
     * @param multiple boolean
     * @return this segment
     */
    public PathSegment setMultiple(boolean multiple)
    {
        this.multiple = multiple;
        return this;
    }


    /**
     * Return the role of the matching file or directory.
     *
     * @return role or null
     */
    public String getArtifactRole()
    {
        return artifactRole;
    }


    /**
     * Set up the role of the matching file or directory.
     *
     * @param artifactRole role
     * @return this segment
     */
    public PathSegment setArtifactRole(String artifactRole)
    {
        this.artifactRole = artifactRole;
        return this;
    }


    /**
     * Return the segments expected inside a directory that matches this segment.  If there are none, the
     * contents of the directory are not checked.
     *
     * @return list of segments
     */
    public List<PathSegment> getChildren()
    {
        return children;
    }


    /**
     * Add a segment that is expected inside a directory that matches this segment.
     *
     * @param child nested segment
     * @return the nested segment
     */
    public PathSegment addChild(PathSegment child)
    {
        children.add(child);
        return child;
    }


    /**
     * Find the nested segment with the requested type and name pattern.
     *
     * @param segments segments to search
     * @param segmentType directory or file
     * @param namePattern name pattern
     * @return segment or null
     */
    static PathSegment find(List<PathSegment> segments,
                            String            segmentType,
                            String            namePattern)
    {
        for (PathSegment segment : segments)
        {
            if ((segment.getSegmentType().equals(segmentType)) && (segment.getNamePattern().equals(namePattern)))
            {
                return segment;
            }
        }

        return null;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "PathSegment{" +
                "segmentType='" + segmentType + '\'' +
                ", namePattern='" + namePattern + '\'' +
                ", required=" + required +
                ", multiple=" + multiple +
                ", artifactRole='" + artifactRole + '\'' +
                ", children=" + children +
                '}';
    }
}
