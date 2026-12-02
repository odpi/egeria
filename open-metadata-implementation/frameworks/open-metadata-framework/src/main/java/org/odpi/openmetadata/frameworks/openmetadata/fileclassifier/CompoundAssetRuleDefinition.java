/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.fileclassifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * CompoundAssetRuleDefinition describes how to recognize a compound asset: a single logical data set that is
 * stored as many files.  A rule either recognizes a directory (from its name and/or the files and directories
 * directly inside it) or a group of files in the same directory that share a base name.
 * <br><br>
 * Names are matched with glob patterns: * matches any characters, ? matches one character and [abc] or [0-9]
 * matches one character from a set.  Matching is case-sensitive.
 * <br><br>
 * A rule is stored in open metadata as a valid metadata value for the compoundAssetRule property.  The rule's
 * name is the preferred value and the conditions are in the additional properties, using the property names
 * defined as constants in this class.
 */
public class CompoundAssetRuleDefinition
{
    /**
     * The name of the property that the valid metadata values for compound asset rules belong to.
     */
    public static final String VALID_VALUE_PROPERTY_NAME = "compoundAssetRule";

    /**
     * Type of rule - one of the names from CompoundAssetRuleType.
     */
    public static final String RULE_TYPE = "ruleType";

    /**
     * Glob pattern that the name of the directory must match.
     */
    public static final String DIRECTORY_NAME_PATTERN = "directoryNamePattern";

    /**
     * Comma-separated glob patterns.  Each must match a directory directly inside the directory.
     */
    public static final String REQUIRED_DIRECTORIES = "requiredDirectories";

    /**
     * Comma-separated glob patterns.  At least one must match a directory directly inside the directory.
     */
    public static final String ANY_OF_DIRECTORIES = "anyOfDirectories";

    /**
     * Comma-separated glob patterns.  Each must match a file directly inside the directory.
     */
    public static final String REQUIRED_FILES = "requiredFiles";

    /**
     * Comma-separated glob patterns.  At least one must match a file directly inside the directory.
     */
    public static final String ANY_OF_FILES = "anyOfFiles";

    /**
     * File extension (without the dot) of the file that leads a group of sibling files.
     */
    public static final String PRIMARY_EXTENSION = "primaryExtension";

    /**
     * Comma-separated file extensions.  A file with the same base name as the primary file and one of these
     * extensions belongs to the same data set.
     */
    public static final String COMPANION_EXTENSIONS = "companionExtensions";

    /**
     * The deployed implementation type to use for the data set that represents the compound asset.
     */
    public static final String DEPLOYED_IMPLEMENTATION_TYPE = "deployedImplementationType";


    private final String                name;
    private final String                displayName;
    private final String                description;
    private final CompoundAssetRuleType ruleType;
    private final String                directoryNamePattern;
    private final List<String>          requiredDirectories;
    private final List<String>          anyOfDirectories;
    private final List<String>          requiredFiles;
    private final List<String>          anyOfFiles;
    private final String                primaryExtension;
    private final List<String>          companionExtensions;
    private final String                deployedImplementationType;

    private final Pattern       directoryNameMatcher;
    private final List<Pattern> requiredDirectoryMatchers;
    private final List<Pattern> anyOfDirectoryMatchers;
    private final List<Pattern> requiredFileMatchers;
    private final List<Pattern> anyOfFileMatchers;


    /**
     * Create a rule from its name and conditions.
     *
     * @param name unique name of the rule
     * @param displayName display name of the rule (the name is used if this is null)
     * @param description description of the rule
     * @param conditions the conditions, using the property names defined in this class
     * @throws IllegalArgumentException the rule has no name, no recognizable type, an invalid pattern, or no
     * condition that could identify a compound asset
     */
    public CompoundAssetRuleDefinition(String              name,
                                       String              displayName,
                                       String              description,
                                       Map<String, String> conditions)
    {
        if ((name == null) || (name.isBlank()))
        {
            throw new IllegalArgumentException("A compound asset rule needs a name");
        }

        Map<String, String> values = (conditions == null) ? new HashMap<>() : conditions;

        this.name        = name.trim();
        this.displayName = ((displayName == null) || (displayName.isBlank())) ? this.name : displayName;
        this.description = description;
        this.ruleType    = CompoundAssetRuleType.fromName(values.get(RULE_TYPE));

        if (this.ruleType == null)
        {
            throw new IllegalArgumentException("The compound asset rule " + this.name + " has " + RULE_TYPE + " " + values.get(RULE_TYPE) + ", which is not a recognized type of rule");
        }

        this.directoryNamePattern       = getValue(values.get(DIRECTORY_NAME_PATTERN));
        this.requiredDirectories        = getList(values.get(REQUIRED_DIRECTORIES));
        this.anyOfDirectories           = getList(values.get(ANY_OF_DIRECTORIES));
        this.requiredFiles              = getList(values.get(REQUIRED_FILES));
        this.anyOfFiles                 = getList(values.get(ANY_OF_FILES));
        this.primaryExtension           = getExtension(values.get(PRIMARY_EXTENSION));
        this.companionExtensions        = new ArrayList<>();
        this.deployedImplementationType = getValue(values.get(DEPLOYED_IMPLEMENTATION_TYPE));

        for (String extension : getList(values.get(COMPANION_EXTENSIONS)))
        {
            this.companionExtensions.add(getExtension(extension));
        }

        this.directoryNameMatcher      = (directoryNamePattern == null) ? null : compileGlob(directoryNamePattern);
        this.requiredDirectoryMatchers = compileGlobs(requiredDirectories);
        this.anyOfDirectoryMatchers    = compileGlobs(anyOfDirectories);
        this.requiredFileMatchers      = compileGlobs(requiredFiles);
        this.anyOfFileMatchers         = compileGlobs(anyOfFiles);

        if (this.ruleType == CompoundAssetRuleType.SIBLING_PAIRING)
        {
            if ((primaryExtension == null) || (companionExtensions.isEmpty()))
            {
                throw new IllegalArgumentException("The compound asset rule " + this.name + " needs both " + PRIMARY_EXTENSION + " and " + COMPANION_EXTENSIONS);
            }
        }
        else if ((directoryNamePattern == null) && (requiredDirectories.isEmpty()) && (anyOfDirectories.isEmpty()) && (requiredFiles.isEmpty()) && (anyOfFiles.isEmpty()))
        {
            throw new IllegalArgumentException("The compound asset rule " + this.name + " has no condition, so it would match every directory");
        }
    }


    /**
     * Parse rules written as text.  There is one rule on each line, or the rules are separated by |:
     * <pre>
     * name: ruleType=marker; anyOfFiles=.zgroup,.zarray; deployedImplementationType=Zarr Store
     * </pre>
     * Blank lines, and lines that start with #, are ignored.
     *
     * @param rulesText the rules (may be null)
     * @return list of rules, which is empty if there are none
     * @throws IllegalArgumentException a line is not a valid rule
     */
    public static List<CompoundAssetRuleDefinition> fromText(String rulesText)
    {
        List<CompoundAssetRuleDefinition> rules = new ArrayList<>();

        if (rulesText == null)
        {
            return rules;
        }

        for (String line : rulesText.split("\\r?\\n|\\|"))
        {
            String ruleLine = line.trim();

            if ((ruleLine.isEmpty()) || (ruleLine.startsWith("#")))
            {
                continue;
            }

            int nameEnd = ruleLine.indexOf(':');

            if (nameEnd < 1)
            {
                throw new IllegalArgumentException("The compound asset rule '" + ruleLine + "' does not start with the name of the rule followed by a colon");
            }

            Map<String, String> conditions = new HashMap<>();

            for (String condition : ruleLine.substring(nameEnd + 1).split(";"))
            {
                if (condition.isBlank())
                {
                    continue;
                }

                int equals = condition.indexOf('=');

                if (equals < 1)
                {
                    throw new IllegalArgumentException("The compound asset rule '" + ruleLine + "' has the condition '" + condition.trim() + "', which is not written as name=value");
                }

                conditions.put(condition.substring(0, equals).trim(), condition.substring(equals + 1).trim());
            }

            rules.add(new CompoundAssetRuleDefinition(ruleLine.substring(0, nameEnd), null, null, conditions));
        }

        return rules;
    }


    /**
     * Return the conditions of this rule as a map, in the form used for the additional properties of the
     * rule's valid metadata value.
     *
     * @return map of property name to value
     */
    public Map<String, String> getConditions()
    {
        Map<String, String> conditions = new HashMap<>();

        conditions.put(RULE_TYPE, ruleType.getName());

        putValue(conditions, DIRECTORY_NAME_PATTERN, directoryNamePattern);
        putValue(conditions, REQUIRED_DIRECTORIES, String.join(",", requiredDirectories));
        putValue(conditions, ANY_OF_DIRECTORIES, String.join(",", anyOfDirectories));
        putValue(conditions, REQUIRED_FILES, String.join(",", requiredFiles));
        putValue(conditions, ANY_OF_FILES, String.join(",", anyOfFiles));
        putValue(conditions, PRIMARY_EXTENSION, primaryExtension);
        putValue(conditions, COMPANION_EXTENSIONS, String.join(",", companionExtensions));
        putValue(conditions, DEPLOYED_IMPLEMENTATION_TYPE, deployedImplementationType);

        return conditions;
    }


    /**
     * Return the unique name of the rule.
     *
     * @return string
     */
    public String getName()
    {
        return name;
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
     * Return the type of rule.
     *
     * @return enum
     */
    public CompoundAssetRuleType getRuleType()
    {
        return ruleType;
    }


    /**
     * Return the file extension of the file that leads a group of sibling files.
     *
     * @return file extension without the dot, or null
     */
    public String getPrimaryExtension()
    {
        return primaryExtension;
    }


    /**
     * Return the file extensions of the files that accompany the primary file.
     *
     * @return list of file extensions without the dot
     */
    public List<String> getCompanionExtensions()
    {
        return companionExtensions;
    }


    /**
     * Return the deployed implementation type to use for the data set that represents the compound asset.
     *
     * @return string, or null if the rule does not set one
     */
    public String getDeployedImplementationType()
    {
        return deployedImplementationType;
    }


    /**
     * Does this rule recognize groups of sibling files, rather than directories?
     *
     * @return boolean
     */
    public boolean isSiblingPairing()
    {
        return ruleType == CompoundAssetRuleType.SIBLING_PAIRING;
    }


    /**
     * Test a directory against this rule.
     *
     * @param directoryName name of the directory
     * @param nestedDirectoryNames names of the directories directly inside it
     * @param nestedFileNames names of the files directly inside it
     * @return a description of the evidence that the directory is a compound asset, or null if it does not
     * match this rule
     */
    public String matchDirectory(String       directoryName,
                                 List<String> nestedDirectoryNames,
                                 List<String> nestedFileNames)
    {
        if (this.isSiblingPairing())
        {
            return null;
        }

        List<String> evidence = new ArrayList<>();

        if (directoryNameMatcher != null)
        {
            if (! directoryNameMatcher.matcher(directoryName).matches())
            {
                return null;
            }

            evidence.add("directory name matches " + directoryNamePattern);
        }

        if (! matchAll(requiredDirectoryMatchers, nestedDirectoryNames, "directory", evidence))
        {
            return null;
        }

        if (! matchAny(anyOfDirectoryMatchers, nestedDirectoryNames, "directory", evidence))
        {
            return null;
        }

        if (! matchAll(requiredFileMatchers, nestedFileNames, "file", evidence))
        {
            return null;
        }

        if (! matchAny(anyOfFileMatchers, nestedFileNames, "file", evidence))
        {
            return null;
        }

        return String.join("; ", evidence);
    }


    /**
     * Check that every pattern matches at least one name.
     *
     * @param patterns patterns to match
     * @param names names to test
     * @param nameType directory or file - for the evidence
     * @param evidence list to add the evidence to
     * @return true if every pattern matched
     */
    private boolean matchAll(List<Pattern> patterns,
                             List<String>  names,
                             String        nameType,
                             List<String>  evidence)
    {
        for (Pattern pattern : patterns)
        {
            String match = firstMatch(pattern, names);

            if (match == null)
            {
                return false;
            }

            evidence.add("has " + nameType + " " + match);
        }

        return true;
    }


    /**
     * Check that at least one of the patterns matches a name.  An empty list of patterns is a match.
     *
     * @param patterns patterns to match
     * @param names names to test
     * @param nameType directory or file - for the evidence
     * @param evidence list to add the evidence to
     * @return true if there are no patterns, or one of them matched
     */
    private boolean matchAny(List<Pattern> patterns,
                             List<String>  names,
                             String        nameType,
                             List<String>  evidence)
    {
        if (patterns.isEmpty())
        {
            return true;
        }

        for (Pattern pattern : patterns)
        {
            String match = firstMatch(pattern, names);

            if (match != null)
            {
                evidence.add("has " + nameType + " " + match);
                return true;
            }
        }

        return false;
    }


    /**
     * Return the first name that matches a pattern.
     *
     * @param pattern pattern
     * @param names names to test (may be null)
     * @return name, or null if none match
     */
    private String firstMatch(Pattern      pattern,
                              List<String> names)
    {
        if (names != null)
        {
            for (String name : names)
            {
                if (pattern.matcher(name).matches())
                {
                    return name;
                }
            }
        }

        return null;
    }


    /**
     * Add a value to a map if it is not empty.
     *
     * @param conditions map
     * @param propertyName name
     * @param value value
     */
    private void putValue(Map<String, String> conditions,
                          String              propertyName,
                          String              value)
    {
        if ((value != null) && (! value.isEmpty()))
        {
            conditions.put(propertyName, value);
        }
    }


    /**
     * Return a trimmed value.
     *
     * @param value value from the conditions
     * @return trimmed value, or null if it is blank
     */
    private static String getValue(String value)
    {
        if ((value == null) || (value.isBlank()))
        {
            return null;
        }

        return value.trim();
    }


    /**
     * Return a file extension without its dot.
     *
     * @param value value from the conditions
     * @return file extension, or null
     */
    private static String getExtension(String value)
    {
        String extension = getValue(value);

        if ((extension != null) && (extension.startsWith(".")))
        {
            extension = extension.substring(1);
        }

        return extension;
    }


    /**
     * Split a comma-separated value.
     *
     * @param value value from the conditions
     * @return list of trimmed values, which is empty if there are none
     */
    private static List<String> getList(String value)
    {
        List<String> values = new ArrayList<>();

        if (value != null)
        {
            for (String item : value.split(","))
            {
                if (! item.isBlank())
                {
                    values.add(item.trim());
                }
            }
        }

        return values;
    }


    /**
     * Compile a list of glob patterns.
     *
     * @param globs patterns
     * @return compiled patterns
     */
    private List<Pattern> compileGlobs(List<String> globs)
    {
        List<Pattern> patterns = new ArrayList<>();

        for (String glob : globs)
        {
            patterns.add(compileGlob(glob));
        }

        return patterns;
    }


    /**
     * Turn a glob pattern into a regular expression.
     *
     * @param glob pattern where * matches any characters, ? matches one and [...] matches one from a set
     * @return compiled pattern
     * @throws IllegalArgumentException the pattern is not valid
     */
    private Pattern compileGlob(String glob)
    {
        StringBuilder regex = new StringBuilder();
        int           index = 0;

        while (index < glob.length())
        {
            char character = glob.charAt(index);

            if (character == '*')
            {
                regex.append(".*");
            }
            else if (character == '?')
            {
                regex.append('.');
            }
            else if (character == '[')
            {
                int end = glob.indexOf(']', index + 1);

                if (end < 0)
                {
                    throw new IllegalArgumentException("The compound asset rule " + name + " has the pattern " + glob + ", which has a [ that is not closed with ]");
                }

                regex.append('[').append(glob.substring(index + 1, end).replace("\\", "\\\\").replace("!", "^")).append(']');
                index = end;
            }
            else
            {
                regex.append(Pattern.quote(String.valueOf(character)));
            }

            index++;
        }

        try
        {
            return Pattern.compile(regex.toString());
        }
        catch (PatternSyntaxException error)
        {
            throw new IllegalArgumentException("The compound asset rule " + name + " has the pattern " + glob + ", which is not valid: " + error.getMessage(), error);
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
        return "CompoundAssetRuleDefinition{" +
                "name='" + name + '\'' +
                ", conditions=" + getConditions() +
                '}';
    }


    /**
     * Compare the values of the supplied object with those stored in the current object.
     *
     * @param objectToCompare supplied object
     * @return boolean result of comparison
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare) return true;
        if (objectToCompare == null || getClass() != objectToCompare.getClass()) return false;
        CompoundAssetRuleDefinition that = (CompoundAssetRuleDefinition) objectToCompare;
        return Objects.equals(name, that.name) && Objects.equals(getConditions(), that.getConditions());
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(name, getConditions());
    }
}
