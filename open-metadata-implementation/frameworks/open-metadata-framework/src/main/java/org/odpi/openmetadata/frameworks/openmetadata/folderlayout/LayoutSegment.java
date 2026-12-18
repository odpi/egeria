/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * LayoutSegment describes the name of one kind of file or directory in a folder layout.  It is the in-memory
 * form of a PathSegmentSpecification.  Where the file or directory belongs is described by the rules of the
 * folders that it is used in, so one segment may be used in several places.
 * <br><br>
 * The name pattern is literal text with tokens.  {name} is a token: it matches any text unless the segment has a
 * LayoutToken of that name, which supplies the regular expressions or the values that it must match.
 * {name:regex} is a token that must match the regular expression.  For example, dp={n}_pressure={p} matches
 * dp=004_pressure=150, and run_{n:\d+}.log matches run_12.log but not run_final.log.
 * <br><br>
 * A segment with a token separator has a name grammar instead: its name is made up of its tokens, in the order of
 * their positions, with the separator between them.  A token may have a key, which is written in front of its
 * value, it may be optional, and it may have different descriptions depending on the value of another token.
 * For example, with the separator _ and the key separator -, the tokens sub (key sub), ses (key ses, optional),
 * suffix and extension match sub-01_ses-02_bold.nii.gz.  A token with no key whose values all begin with a dot is
 * a file extension, and is written directly after the token before it.
 */
public class LayoutSegment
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

    private static final int MAX_GRAMMAR_STEPS = 20000;

    private final String                   guid;
    private final String                   qualifiedName;
    private final String                   segmentType;
    private final String                   namePattern;
    private final boolean                  variable;
    private       String                   artifactRole = null;
    private       String                   category     = null;
    private final Map<String, LayoutToken> tokens       = new LinkedHashMap<>();
    private final LayoutFolderRules        rules        = new LayoutFolderRules();

    private       String                   tokenSeparator = null;
    private       String                   keySeparator   = "";
    private final List<LayoutGrammarToken> grammarTokens  = new ArrayList<>();
    private final List<LayoutContentRule>  contentRules   = new ArrayList<>();

    /*
     * The patterns are compiled when they are first needed, so that the tokens can be added first.
     */
    private Pattern      strictPattern  = null;
    private Pattern      shapePattern   = null;
    private List<String> patternTokens  = null;

    private List<List<LayoutGrammarToken>>       grammarGroups   = null;
    private Map<LayoutGrammarToken, Pattern>     grammarPatterns = null;


    /**
     * Constructor for a segment that is not catalogued.
     *
     * @param segmentType directory or file (anything other than "file" is treated as a directory)
     * @param namePattern pattern for the name of the file or directory
     * @throws IllegalArgumentException the name pattern is null or empty
     */
    public LayoutSegment(String segmentType,
                         String namePattern)
    {
        this(null, null, segmentType, namePattern);
    }


    /**
     * Constructor.
     *
     * @param guid unique identifier of the PathSegmentSpecification (may be null)
     * @param qualifiedName qualified name of the PathSegmentSpecification (may be null)
     * @param segmentType directory or file (anything other than "file" is treated as a directory)
     * @param namePattern pattern for the name of the file or directory
     * @throws IllegalArgumentException the name pattern is null or empty
     */
    public LayoutSegment(String guid,
                         String qualifiedName,
                         String segmentType,
                         String namePattern)
    {
        if ((namePattern == null) || (namePattern.isBlank()))
        {
            throw new IllegalArgumentException("A path segment needs a name pattern");
        }

        this.guid          = guid;
        this.qualifiedName = qualifiedName;
        this.segmentType   = FILE.equalsIgnoreCase(segmentType) ? FILE : DIRECTORY;
        this.namePattern   = namePattern;
        this.variable      = namePattern.indexOf('{') >= 0;
    }


    /**
     * Return the unique identifier of the PathSegmentSpecification.
     *
     * @return guid or null
     */
    public String getGUID()
    {
        return guid;
    }


    /**
     * Return the qualified name of the PathSegmentSpecification.
     *
     * @return name or null
     */
    public String getQualifiedName()
    {
        return qualifiedName;
    }


    /**
     * Return whether the segment is a directory or a file.
     *
     * @return directory or file
     */
    public String getSegmentType()
    {
        return segmentType;
    }


    /**
     * Return whether the segment is a directory.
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
     * Return the name pattern, followed by / if the segment is a directory.
     *
     * @return pattern for display
     */
    public String getDisplayPattern()
    {
        return isDirectory() ? namePattern + "/" : namePattern;
    }


    /**
     * Return whether the name pattern includes a token.
     *
     * @return boolean
     */
    public boolean isVariable()
    {
        return (variable) || (this.isNameGrammar());
    }


    /**
     * Set up the separators of a name that is made up of an ordered list of tokens.
     *
     * @param tokenSeparator the text between the tokens (null if the name is described by the name pattern)
     * @param keySeparator the text between the key of a token and its value (may be null)
     * @return this segment
     */
    public LayoutSegment setNameGrammar(String tokenSeparator,
                                        String keySeparator)
    {
        this.tokenSeparator = ((tokenSeparator == null) || (tokenSeparator.isEmpty())) ? null : tokenSeparator;
        this.keySeparator   = (keySeparator == null) ? "" : keySeparator;
        this.grammarGroups  = null;

        return this;
    }


    /**
     * Return whether the name is made up of an ordered list of tokens, rather than described by the name pattern.
     *
     * @return boolean
     */
    public boolean isNameGrammar()
    {
        return (tokenSeparator != null) && (! grammarTokens.isEmpty());
    }


    /**
     * Return the text between the tokens of a name that is made up of an ordered list of tokens.
     *
     * @return separator or null
     */
    public String getTokenSeparator()
    {
        return tokenSeparator;
    }


    /**
     * Return the text between the key of a token and its value.
     *
     * @return separator (may be empty)
     */
    public String getKeySeparator()
    {
        return keySeparator;
    }


    /**
     * Return the tokens of a name that is made up of an ordered list of tokens.
     *
     * @return list of the uses of tokens
     */
    public List<LayoutGrammarToken> getGrammarTokens()
    {
        return grammarTokens;
    }


    /**
     * Add a token to a name that is made up of an ordered list of tokens.
     *
     * @param grammarToken the use of the token
     * @return this segment
     */
    public LayoutSegment addGrammarToken(LayoutGrammarToken grammarToken)
    {
        grammarTokens.add(grammarToken);
        tokens.putIfAbsent(grammarToken.token().tokenName(), grammarToken.token());

        grammarGroups = null;

        return this;
    }


    /**
     * Return the descriptions of the fields that the content of a matching file must have.
     *
     * @return list of rules
     */
    public List<LayoutContentRule> getContentRules()
    {
        return contentRules;
    }


    /**
     * Return the role that a matching file or directory plays.
     *
     * @return role or null
     */
    public String getArtifactRole()
    {
        return artifactRole;
    }


    /**
     * Set up the role that a matching file or directory plays.
     *
     * @param artifactRole role, for example solver log
     * @return this segment
     */
    public LayoutSegment setArtifactRole(String artifactRole)
    {
        this.artifactRole = artifactRole;
        return this;
    }


    /**
     * Return the kind of thing that a matching file or directory is.
     *
     * @return category or null
     */
    public String getCategory()
    {
        return category;
    }


    /**
     * Set up the kind of thing that a matching file or directory is.
     *
     * @param category category, for example partition
     * @return this segment
     */
    public LayoutSegment setCategory(String category)
    {
        this.category = category;
        return this;
    }


    /**
     * Return the tokens that are described for this segment, by token name.
     *
     * @return map of token name to token
     */
    public Map<String, LayoutToken> getTokens()
    {
        return tokens;
    }


    /**
     * Add the description of a token in the name pattern.
     *
     * @param token the token
     * @return this segment
     */
    public LayoutSegment addToken(LayoutToken token)
    {
        tokens.put(token.tokenName(), token);

        strictPattern = null;
        shapePattern  = null;
        patternTokens = null;

        return this;
    }


    /**
     * Return the rules for what may, and must, be directly inside a directory that matches this segment.
     *
     * @return rules
     */
    public LayoutFolderRules getRules()
    {
        return rules;
    }


    /**
     * Check that the name pattern, and the regular expressions of its tokens, are valid.
     *
     * @throws IllegalArgumentException the pattern has an unclosed token or an invalid regular expression
     */
    public void validatePattern()
    {
        this.compile();

        if (this.isNameGrammar())
        {
            this.compileGrammar();
        }
    }


    /**
     * Test a name against the name pattern.
     *
     * @param name name of a file or directory
     * @return the value of each token in the name, in the order of the tokens in the pattern (empty if the pattern
     * has no tokens), or null if the name does not match
     * @throws IllegalArgumentException the pattern has an unclosed token or an invalid regular expression
     */
    public Map<String, String> match(String name)
    {
        if (name == null)
        {
            return null;
        }

        if (this.isNameGrammar())
        {
            LayoutNameMatch nameMatch = this.matchName(name, null);

            return (nameMatch == null) ? null : nameMatch.tokenValues();
        }

        this.compile();

        Matcher matcher = strictPattern.matcher(name);

        if (! matcher.matches())
        {
            return null;
        }

        Map<String, String> tokenValues = new LinkedHashMap<>();

        for (int i = 0; i < patternTokens.size(); i++)
        {
            /*
             * A token that appears twice keeps its first value.
             */
            tokenValues.putIfAbsent(patternTokens.get(i), matcher.group("t" + i));
        }

        return tokenValues;
    }


    /**
     * Test a name against the segment, using the values of the tokens in the path above it.
     *
     * @param name name of a file or directory
     * @param contextValues the values of the tokens in the path above, by token name (may be null).  They decide
     *                      which description of a token applies in a name that is made up of a list of tokens.
     * @return the values of the tokens in the name and the descriptions of those tokens, or null if the name does
     * not match
     * @throws IllegalArgumentException the pattern has an unclosed token or an invalid regular expression
     */
    public LayoutNameMatch matchName(String              name,
                                     Map<String, String> contextValues)
    {
        if (name == null)
        {
            return null;
        }

        if (this.isNameGrammar())
        {
            this.compileGrammar();

            GrammarParse parse = new GrammarParse(name, contextValues);

            if (! parse.parse(0, 0, false))
            {
                return null;
            }

            Map<String, LayoutToken> matchedTokens = new LinkedHashMap<>();

            for (Map.Entry<String, LayoutGrammarToken> chosenToken : parse.chosen.entrySet())
            {
                matchedTokens.put(chosenToken.getKey(), chosenToken.getValue().token());
            }

            return new LayoutNameMatch(parse.values, matchedTokens);
        }

        Map<String, String> tokenValues = this.match(name);

        if (tokenValues == null)
        {
            return null;
        }

        Map<String, LayoutToken> matchedTokens = new LinkedHashMap<>();

        for (String tokenName : tokenValues.keySet())
        {
            if (tokens.get(tokenName) != null)
            {
                matchedTokens.put(tokenName, tokens.get(tokenName));
            }
        }

        return new LayoutNameMatch(tokenValues, matchedTokens);
    }


    /**
     * Test whether a name has the shape of the name pattern: its literal text matches when case is ignored, and
     * its tokens have some value, whether or not the value is valid.  A name with the shape of the pattern that
     * does not match it is a misnamed file or directory, rather than an unexpected one.
     *
     * @param name name of a file or directory
     * @return boolean
     * @throws IllegalArgumentException the pattern has an unclosed token or an invalid regular expression
     */
    public boolean hasShapeOf(String name)
    {
        if (name == null)
        {
            return false;
        }

        if (this.isNameGrammar())
        {
            return this.hasGrammarShapeOf(name);
        }

        this.compile();

        return shapePattern.matcher(name).matches();
    }


    /**
     * Return the name pattern with the values of some of its tokens filled in.
     *
     * @param tokenValues values by token name
     * @return name pattern
     */
    public String fillPattern(Map<String, String> tokenValues)
    {
        StringBuilder filled = new StringBuilder();

        for (PatternPart part : splitPattern(namePattern))
        {
            if (part.tokenName() == null)
            {
                filled.append(part.text());
            }
            else if ((tokenValues != null) && (tokenValues.get(part.tokenName()) != null))
            {
                filled.append(tokenValues.get(part.tokenName()));
            }
            else
            {
                filled.append("{").append(part.tokenName()).append("}");
            }
        }

        return filled.toString();
    }


    /**
     * Turn the name pattern into regular expressions.
     *
     * @throws IllegalArgumentException the pattern has an unclosed token or an invalid regular expression
     */
    private synchronized void compile()
    {
        if (strictPattern != null)
        {
            return;
        }

        StringBuilder strict     = new StringBuilder();
        StringBuilder shape      = new StringBuilder();
        List<String>  tokenNames = new ArrayList<>();

        for (PatternPart part : splitPattern(namePattern))
        {
            if (part.tokenName() == null)
            {
                strict.append(Pattern.quote(part.text()));
                shape.append("(?i:").append(Pattern.quote(part.text())).append(")");
            }
            else
            {
                strict.append("(?<t").append(tokenNames.size()).append(">").append(getTokenExpression(part)).append(")");
                shape.append(ANY_TEXT);
                tokenNames.add(part.tokenName());
            }
        }

        try
        {
            Pattern compiledShape  = Pattern.compile(shape.toString());
            Pattern compiledStrict = Pattern.compile(strict.toString());

            shapePattern  = compiledShape;
            patternTokens = tokenNames;
            strictPattern = compiledStrict;
        }
        catch (PatternSyntaxException error)
        {
            throw new IllegalArgumentException("The name pattern " + namePattern + " is not valid: " + error.getMessage(), error);
        }
    }


    /**
     * Group the tokens of a name grammar by token name, in the order of their positions, and compile the
     * regular expressions for their values.
     *
     * @throws IllegalArgumentException one of the tokens has an invalid regular expression
     */
    private synchronized void compileGrammar()
    {
        if (grammarGroups != null)
        {
            return;
        }

        List<LayoutGrammarToken> orderedTokens = new ArrayList<>(grammarTokens);

        orderedTokens.sort(Comparator.comparingInt(grammarToken -> grammarToken.token().position()));

        Map<String, List<LayoutGrammarToken>> groups   = new LinkedHashMap<>();
        Map<LayoutGrammarToken, Pattern>      patterns = new IdentityHashMap<>();

        for (LayoutGrammarToken grammarToken : orderedTokens)
        {
            groups.computeIfAbsent(grammarToken.token().tokenName(), key -> new ArrayList<>()).add(grammarToken);

            String expression = this.getValueExpression(grammarToken.token());

            if (expression != null)
            {
                try
                {
                    patterns.put(grammarToken, Pattern.compile(expression));
                }
                catch (PatternSyntaxException error)
                {
                    throw new IllegalArgumentException("The values of the token " + grammarToken.token().tokenName() + " are not valid: " + error.getMessage(), error);
                }
            }
        }

        grammarPatterns = patterns;
        grammarGroups   = new ArrayList<>(groups.values());
    }


    /**
     * Test whether a name looks like an attempt at the name grammar: one of its parts starts with the key of a
     * token, or it ends with one of the values of a token that has no key (ignoring case).
     *
     * @param name name of a file or directory
     * @return boolean
     */
    private boolean hasGrammarShapeOf(String name)
    {
        String lowerName = name.toLowerCase(Locale.ROOT);
        String separator = tokenSeparator.toLowerCase(Locale.ROOT);

        for (LayoutGrammarToken grammarToken : grammarTokens)
        {
            if (grammarToken.hasKey())
            {
                String keyText = (grammarToken.tokenKey() + keySeparator).toLowerCase(Locale.ROOT);

                if ((lowerName.startsWith(keyText)) || (lowerName.contains(separator + keyText)))
                {
                    return true;
                }
            }
            else if ((! grammarToken.isExtension()) && (grammarToken.token().validValues() != null))
            {
                String lastPart = lowerName.substring(lowerName.lastIndexOf(separator) + ((lowerName.contains(separator)) ? separator.length() : 1));

                for (String validValue : grammarToken.token().validValues())
                {
                    if ((validValue != null) && (! validValue.isEmpty()))
                    {
                        String lowerValue = validValue.toLowerCase(Locale.ROOT);

                        if ((lastPart.equals(lowerValue)) || (lastPart.startsWith(lowerValue + ".")))
                        {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }


    /**
     * GrammarParse matches one name against the name grammar.  The tokens are tried in order.  Each may be
     * present, with any of its descriptions, or absent.  Once the whole name has been read, the choices are checked:
     * the description used for each token must be one that applies, and a token may only be absent if it is
     * optional.
     */
    private class GrammarParse
    {
        private final String                          name;
        private final Map<String, String>             contextValues;
        private final Map<String, String>             values = new LinkedHashMap<>();
        private final Map<String, LayoutGrammarToken> chosen = new LinkedHashMap<>();
        private       int                             steps  = 0;


        /**
         * Constructor.
         *
         * @param name name of a file or directory
         * @param contextValues the values of the tokens in the path above, by token name (may be null)
         */
        GrammarParse(String              name,
                     Map<String, String> contextValues)
        {
            this.name          = name;
            this.contextValues = contextValues;
        }


        /**
         * Match the rest of the name against the rest of the tokens.
         *
         * @param groupIndex which token is next
         * @param offset how much of the name has been read
         * @param started has a token been read from the name?
         * @return boolean
         */
        boolean parse(int     groupIndex,
                      int     offset,
                      boolean started)
        {
            steps++;

            if (steps > MAX_GRAMMAR_STEPS)
            {
                return false;
            }

            if (groupIndex == grammarGroups.size())
            {
                return (offset == name.length()) && (started) && (this.choicesAreValid());
            }

            for (LayoutGrammarToken grammarToken : grammarGroups.get(groupIndex))
            {
                if (this.isRuledOut(grammarToken))
                {
                    continue;
                }

                int start = offset;

                if ((started) && (! grammarToken.isExtension()))
                {
                    if (! name.startsWith(tokenSeparator, start))
                    {
                        continue;
                    }

                    start = start + tokenSeparator.length();
                }

                if (grammarToken.hasKey())
                {
                    String keyText = grammarToken.tokenKey() + keySeparator;

                    if (! name.startsWith(keyText, start))
                    {
                        continue;
                    }

                    start = start + keyText.length();
                }

                String tokenName = grammarToken.token().tokenName();

                for (int end : this.getValueEnds(grammarToken, start))
                {
                    values.put(tokenName, name.substring(start, end));
                    chosen.put(tokenName, grammarToken);

                    if (this.parse(groupIndex + 1, end, true))
                    {
                        return true;
                    }

                    values.remove(tokenName);
                    chosen.remove(tokenName);
                }
            }

            /*
             * The token is left out.
             */
            return this.parse(groupIndex + 1, offset, started);
        }


        /**
         * Return the places where the value of a token could end, longest value first.
         *
         * @param grammarToken the use of the token
         * @param start where the value starts in the name
         * @return list of offsets into the name
         */
        private List<Integer> getValueEnds(LayoutGrammarToken grammarToken,
                                           int                start)
        {
            List<Integer> ends    = new ArrayList<>();
            Pattern       pattern = grammarPatterns.get(grammarToken);

            if (pattern == null)
            {
                /*
                 * A token with no description is any text up to the next separator.
                 */
                int limit = name.indexOf(tokenSeparator, start);

                if (limit < 0)
                {
                    limit = name.length();
                }

                for (int end = limit; end > start; end--)
                {
                    ends.add(end);
                }
            }
            else
            {
                Matcher matcher = pattern.matcher(name);

                for (int end = name.length(); end > start; end--)
                {
                    if (matcher.region(start, end).matches())
                    {
                        ends.add(end);
                    }
                }
            }

            return ends;
        }


        /**
         * Return the value of a token, from the name or from the path above it.
         *
         * @param tokenName name of the token
         * @return value or null
         */
        private String getValue(String tokenName)
        {
            String value = values.get(tokenName);

            if ((value == null) && (contextValues != null))
            {
                value = contextValues.get(tokenName);
            }

            return value;
        }


        /**
         * Is a description of a token already known not to apply?
         *
         * @param grammarToken the use of the token
         * @return boolean
         */
        private boolean isRuledOut(LayoutGrammarToken grammarToken)
        {
            if (! grammarToken.isGuarded())
            {
                return false;
            }

            String guardValue = this.getValue(grammarToken.whenTokenName());

            return (guardValue != null) && ((grammarToken.whenValues() == null) || (! grammarToken.whenValues().contains(guardValue)));
        }


        /**
         * Does a description of a token apply, now that the values of all the tokens are known?
         *
         * @param grammarToken the use of the token
         * @return boolean
         */
        private boolean guardIsMet(LayoutGrammarToken grammarToken)
        {
            String guardValue = this.getValue(grammarToken.whenTokenName());

            return (guardValue != null) && (grammarToken.whenValues() != null) && (grammarToken.whenValues().contains(guardValue));
        }


        /**
         * Check the description used for each token, and each token that was left out.  The descriptions that
         * apply to a token are those whose condition is met.  If there are none, the descriptions with no
         * condition apply.
         *
         * @return boolean
         */
        private boolean choicesAreValid()
        {
            for (List<LayoutGrammarToken> group : grammarGroups)
            {
                List<LayoutGrammarToken> applicable = new ArrayList<>();

                for (LayoutGrammarToken grammarToken : group)
                {
                    if ((grammarToken.isGuarded()) && (this.guardIsMet(grammarToken)))
                    {
                        applicable.add(grammarToken);
                    }
                }

                if (applicable.isEmpty())
                {
                    for (LayoutGrammarToken grammarToken : group)
                    {
                        if (! grammarToken.isGuarded())
                        {
                            applicable.add(grammarToken);
                        }
                    }
                }

                LayoutGrammarToken chosenToken = chosen.get(group.get(0).token().tokenName());

                if (chosenToken != null)
                {
                    boolean found = false;

                    for (LayoutGrammarToken grammarToken : applicable)
                    {
                        if (grammarToken == chosenToken)
                        {
                            found = true;
                            break;
                        }
                    }

                    if (! found)
                    {
                        return false;
                    }
                }
                else
                {
                    for (LayoutGrammarToken grammarToken : applicable)
                    {
                        if (! grammarToken.optional())
                        {
                            return false;
                        }

                        if ((grammarToken.requiredWhenTokenName() != null) && (grammarToken.requiredWhenValues() != null))
                        {
                            String requiredValue = this.getValue(grammarToken.requiredWhenTokenName());

                            if ((requiredValue != null) && (grammarToken.requiredWhenValues().contains(requiredValue)))
                            {
                                return false;
                            }
                        }
                    }
                }
            }

            return true;
        }
    }


    /**
     * Return the regular expression for a token.
     *
     * @param part the token in the name pattern
     * @return regular expression
     */
    private String getTokenExpression(PatternPart part)
    {
        if (part.text() != null)
        {
            /*
             * The regular expression written in the pattern.
             */
            return "(?:" + part.text() + ")";
        }

        LayoutToken token = tokens.get(part.tokenName());

        if (token == null)
        {
            return ANY_TEXT;
        }

        String expression = this.getValueExpression(token);

        return (expression == null) ? ANY_TEXT : expression;
    }


    /**
     * Return the regular expression for the values that a token may take.
     *
     * @param token the token
     * @return regular expression, or null if the token may take any value
     */
    private String getValueExpression(LayoutToken token)
    {
        List<String> alternatives = new ArrayList<>();

        if (token.valuePatterns() != null)
        {
            for (String valuePattern : token.valuePatterns())
            {
                if ((valuePattern != null) && (! valuePattern.isBlank()))
                {
                    alternatives.add("(?:" + valuePattern + ")");
                }
            }
        }

        if (token.validValues() != null)
        {
            for (String validValue : token.validValues())
            {
                if ((validValue != null) && (! validValue.isEmpty()))
                {
                    alternatives.add(Pattern.quote(validValue));
                }
            }
        }

        if (alternatives.isEmpty())
        {
            return null;
        }

        return "(?:" + String.join("|", alternatives) + ")";
    }


    /**
     * A part of a name pattern.
     *
     * @param tokenName name of the token, or null if the part is literal text
     * @param text the literal text, or the regular expression written for the token (null if it has none)
     */
    private record PatternPart(String tokenName, String text)
    {
    }


    /**
     * Split a name pattern into its literal text and its tokens.
     *
     * @param namePattern pattern for a name
     * @return the parts in order
     * @throws IllegalArgumentException the pattern has a token that is not closed
     */
    private static List<PatternPart> splitPattern(String namePattern)
    {
        List<PatternPart> parts   = new ArrayList<>();
        StringBuilder     literal = new StringBuilder();
        int               index   = 0;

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
                    throw new IllegalArgumentException("The name pattern " + namePattern + " has a token that is not closed with }");
                }

                if (! literal.isEmpty())
                {
                    parts.add(new PatternPart(null, literal.toString()));
                    literal.setLength(0);
                }

                String tokenDefinition = namePattern.substring(index + 1, end - 1);
                int    colon           = tokenDefinition.indexOf(':');

                if ((colon >= 0) && (colon < tokenDefinition.length() - 1))
                {
                    parts.add(new PatternPart(tokenDefinition.substring(0, colon), tokenDefinition.substring(colon + 1)));
                }
                else if (colon >= 0)
                {
                    parts.add(new PatternPart(tokenDefinition.substring(0, colon), null));
                }
                else
                {
                    parts.add(new PatternPart(tokenDefinition, null));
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
            parts.add(new PatternPart(null, literal.toString()));
        }

        return parts;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "LayoutSegment{" +
                "segmentType='" + segmentType + '\'' +
                ", namePattern='" + namePattern + '\'' +
                ", artifactRole='" + artifactRole + '\'' +
                ", category='" + category + '\'' +
                ", qualifiedName='" + qualifiedName + '\'' +
                '}';
    }
}
