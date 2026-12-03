/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.fileclassifier;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * ContentRelevanceRuleDefinition is a rule that recognizes the part that a file plays in the content that it
 * belongs to, from the file's name and the names of the directories that it is in.  For example, a file called
 * debug.tmp is scratch, and a file in a directory called backup is an archive copy.
 * <br><br>
 * A rule has a name, the relevance class that it assigns, a list of file name patterns, a list of directory name
 * patterns, and the confidence in the result.  The patterns may use * (any characters) and ? (one character)
 * and are not case-sensitive.  A file matches the rule if its name matches one of the file name patterns
 * (when there are any) and one of the directories between the monitored directory and the file matches
 * one of the directory name patterns (when there are any).
 * <br><br>
 * The rules are stored as valid metadata values for the property name contentRelevanceRule, with the conditions
 * in the additional properties.  They can also be written as text: the rule's name, a colon, and the conditions
 * separated by semicolons - for example:
 * <br><br>
 * solver-scratch: relevanceClass=scratch; fileNames=*.tmp,*.lock; directoryNames=work; confidence=90
 */
public class ContentRelevanceRuleDefinition
{
    /**
     * The property name that the rules are stored under as valid metadata values.
     */
    public static final String VALID_VALUE_PROPERTY_NAME = "contentRelevanceRule";

    /**
     * Condition: the relevance class that the rule assigns.
     */
    public static final String RELEVANCE_CLASS_CONDITION = "relevanceClass";

    /**
     * Condition: comma-separated list of file name patterns.
     */
    public static final String FILE_NAMES_CONDITION = "fileNames";

    /**
     * Condition: comma-separated list of directory name patterns.
     */
    public static final String DIRECTORY_NAMES_CONDITION = "directoryNames";

    /**
     * Condition: the confidence in the relevance class (1-100).
     */
    public static final String CONFIDENCE_CONDITION = "confidence";

    /**
     * The confidence used when a rule does not supply one.
     */
    public static final int DEFAULT_CONFIDENCE = 50;

    private final String        name;
    private final String        relevanceClass;
    private final int           confidence;
    private final List<Pattern> fileNamePatterns      = new ArrayList<>();
    private final List<Pattern> directoryNamePatterns = new ArrayList<>();


    /**
     * Create a rule from its name and conditions.
     *
     * @param name unique name of the rule
     * @param conditions the rule's conditions
     * @throws IllegalArgumentException the rule is not valid; the message says why
     */
    public ContentRelevanceRuleDefinition(String              name,
                                          Map<String, String> conditions) throws IllegalArgumentException
    {
        if ((name == null) || (name.isBlank()))
        {
            throw new IllegalArgumentException("A content relevance rule has no name");
        }

        this.name = name.trim();

        if (conditions == null)
        {
            throw new IllegalArgumentException("Content relevance rule " + this.name + " has no conditions");
        }

        String suppliedRelevanceClass = conditions.get(RELEVANCE_CLASS_CONDITION);

        if ((suppliedRelevanceClass == null) || (suppliedRelevanceClass.isBlank()))
        {
            throw new IllegalArgumentException("Content relevance rule " + this.name + " has no " + RELEVANCE_CLASS_CONDITION);
        }

        this.relevanceClass = suppliedRelevanceClass.trim();

        this.addPatterns(conditions.get(FILE_NAMES_CONDITION), fileNamePatterns);
        this.addPatterns(conditions.get(DIRECTORY_NAMES_CONDITION), directoryNamePatterns);

        if ((fileNamePatterns.isEmpty()) && (directoryNamePatterns.isEmpty()))
        {
            throw new IllegalArgumentException("Content relevance rule " + this.name + " has neither " + FILE_NAMES_CONDITION + " nor " + DIRECTORY_NAMES_CONDITION);
        }

        String suppliedConfidence = conditions.get(CONFIDENCE_CONDITION);

        if ((suppliedConfidence == null) || (suppliedConfidence.isBlank()))
        {
            this.confidence = DEFAULT_CONFIDENCE;
        }
        else
        {
            try
            {
                this.confidence = Integer.parseInt(suppliedConfidence.trim());
            }
            catch (NumberFormatException notNumber)
            {
                throw new IllegalArgumentException("Content relevance rule " + this.name + " has a " + CONFIDENCE_CONDITION + " that is not a number: " + suppliedConfidence);
            }

            if ((this.confidence < 1) || (this.confidence > 100))
            {
                throw new IllegalArgumentException("Content relevance rule " + this.name + " has a " + CONFIDENCE_CONDITION + " that is not between 1 and 100: " + suppliedConfidence);
            }
        }
    }


    /**
     * Convert a comma-separated list of name patterns into regular expressions.
     *
     * @param patternList comma-separated list of patterns that may include * and ?
     * @param patterns list to add to
     */
    private void addPatterns(String        patternList,
                             List<Pattern> patterns)
    {
        if (patternList != null)
        {
            for (String namePattern : patternList.split(","))
            {
                if (! namePattern.isBlank())
                {
                    StringBuilder regex = new StringBuilder();

                    for (char character : namePattern.trim().toCharArray())
                    {
                        if (character == '*')
                        {
                            regex.append(".*");
                        }
                        else if (character == '?')
                        {
                            regex.append('.');
                        }
                        else
                        {
                            regex.append(Pattern.quote(String.valueOf(character)));
                        }
                    }

                    patterns.add(Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE));
                }
            }
        }
    }


    /**
     * Parse rules written as text.  There is one rule per line (or separated by '|'), written as the rule's name,
     * a colon and then its conditions separated by semicolons.
     *
     * @param rulesText text of the rules (may be null)
     * @param invalidRules list that the description of each invalid rule is added to
     * @return list of rules
     */
    public static List<ContentRelevanceRuleDefinition> fromText(String       rulesText,
                                                                List<String> invalidRules)
    {
        List<ContentRelevanceRuleDefinition> rules = new ArrayList<>();

        if (rulesText != null)
        {
            for (String ruleText : rulesText.split("[\\n|]"))
            {
                if (! ruleText.isBlank())
                {
                    try
                    {
                        int colon = ruleText.indexOf(':');

                        if (colon < 1)
                        {
                            throw new IllegalArgumentException("Content relevance rule has no name before a colon: " + ruleText.trim());
                        }

                        Map<String, String> conditions = new java.util.HashMap<>();

                        for (String condition : ruleText.substring(colon + 1).split(";"))
                        {
                            int equals = condition.indexOf('=');

                            if (equals > 0)
                            {
                                conditions.put(condition.substring(0, equals).trim(), condition.substring(equals + 1).trim());
                            }
                        }

                        rules.add(new ContentRelevanceRuleDefinition(ruleText.substring(0, colon), conditions));
                    }
                    catch (IllegalArgumentException invalidRule)
                    {
                        if (invalidRules != null)
                        {
                            invalidRules.add(invalidRule.getMessage());
                        }
                    }
                }
            }
        }

        return rules;
    }


    /**
     * Does the file match this rule?
     *
     * @param file file to test
     * @param rootDirectory the directory that is being catalogued; only the directories beneath it are tested
     *                      against the directory name patterns.  If null, or the file is not beneath it, only
     *                      the file's own directory is tested.
     * @return true if the rule applies to the file
     */
    public boolean matches(File file,
                           File rootDirectory)
    {
        if (file == null)
        {
            return false;
        }

        if ((! fileNamePatterns.isEmpty()) && (! this.matchesName(file.getName(), fileNamePatterns)))
        {
            return false;
        }

        if (directoryNamePatterns.isEmpty())
        {
            return true;
        }

        String rootPath = (rootDirectory == null) ? null : rootDirectory.getAbsolutePath();
        File   directory = file.getAbsoluteFile().getParentFile();

        if ((rootPath == null) || (! file.getAbsolutePath().startsWith(rootPath + File.separator)))
        {
            return (directory != null) && (this.matchesName(directory.getName(), directoryNamePatterns));
        }

        while ((directory != null) && (! directory.getAbsolutePath().equals(rootPath)))
        {
            if (this.matchesName(directory.getName(), directoryNamePatterns))
            {
                return true;
            }

            directory = directory.getParentFile();
        }

        return false;
    }


    /**
     * Does the name match one of the patterns?
     *
     * @param name file or directory name
     * @param patterns patterns to test
     * @return true if one matches
     */
    private boolean matchesName(String        name,
                                List<Pattern> patterns)
    {
        for (Pattern pattern : patterns)
        {
            if (pattern.matcher(name).matches())
            {
                return true;
            }
        }

        return false;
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
     * Return the relevance class that the rule assigns.
     *
     * @return string
     */
    public String getRelevanceClass()
    {
        return relevanceClass;
    }


    /**
     * Return the confidence in the relevance class that the rule assigns (1-100).
     *
     * @return int
     */
    public int getConfidence()
    {
        return confidence;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "ContentRelevanceRuleDefinition{" +
                "name='" + name + '\'' +
                ", relevanceClass='" + relevanceClass + '\'' +
                ", confidence=" + confidence +
                ", fileNamePatterns=" + fileNamePatterns +
                ", directoryNamePatterns=" + directoryNamePatterns +
                '}';
    }
}
