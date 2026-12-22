/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * FolderLayoutValidator checks a directory tree, or the path of one file or directory, against a layout
 * specification.
 * <ul>
 *     <li>A folder with allowed segments is closed: every file and directory in it must match one of them, or
 *     one of its unchecked segments.  A name with the form of an allowed segment that does not match it is
 *     misnamed; any other is unexpected.</li>
 *     <li>A folder with no allowed segments is open: nothing in it is judged, although its required segments
 *     are still looked for.</li>
 *     <li>A segment with a fixed name is preferred to one with a token, so that kpis.json matches kpis.json
 *     before it matches {name}.json.</li>
 *     <li>A token that is described by a DataField keeps its value down the path: a file or directory matches
 *     a segment that uses the same token only if it has the same value.</li>
 *     <li>A required segment must be matched at least once.  If the requirement is repeated for some tokens,
 *     every combination of their values seen in any folder that the rule applies to must be present in each
 *     of those folders.</li>
 *     <li>The contents of a directory are checked only if its segment has rules of its own.  Nothing below a
 *     misnamed, unexpected or unchecked directory is checked.</li>
 *     <li>Files and directories whose names start with a dot are ignored, unless a segment of the folder
 *     names them.</li>
 *     <li>If content checking is requested, a file that matches a segment that describes the fields of its
 *     content is opened, and each of the fields is checked.</li>
 * </ul>
 */
public class FolderLayoutValidator
{
    private static final int MAX_UNEXPECTED_SEGMENTS = 25;

    /*
     * The values of the tokens in the path above are kept by the key that identifies a shared token, and also
     * by token name, with this prefix.
     */
    private static final String NAMED_VALUE_PREFIX = "::";

    private final FolderLayoutSpecification specification;
    private final FileContentChecker        contentChecker;


    /**
     * Constructor for checking names only.
     *
     * @param specification the layout specification to check against
     */
    public FolderLayoutValidator(FolderLayoutSpecification specification)
    {
        this(specification, false);
    }


    /**
     * Constructor.
     *
     * @param specification the layout specification to check against
     * @param checkContent are the files that the specification describes the content of to be opened and checked?
     */
    public FolderLayoutValidator(FolderLayoutSpecification specification,
                                 boolean                   checkContent)
    {
        this.specification  = specification;
        this.contentChecker = checkContent ? new FileContentChecker() : null;
    }


    /**
     * Check a directory tree against the specification.
     *
     * @param rootDirectory directory to check
     * @return the violations found, the conformance score and the segments that were found
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    public LayoutValidation validate(File rootDirectory)
    {
        LayoutValidation validation = new LayoutValidation();

        if ((rootDirectory != null) && (specification != null) && (! specification.isEmpty()))
        {
            Map<RequiredSegmentRule, List<FolderCombinations>> forEachResults = new IdentityHashMap<>();

            this.validateFolder(rootDirectory,
                                "",
                                specification.getRules(),
                                new HashMap<>(),
                                validation.getObservedRoot(),
                                validation,
                                forEachResults);

            this.checkForEachRequirements(forEachResults, validation);
        }

        return validation;
    }


    /**
     * Match the path of one file or directory against the specification.
     *
     * @param names the names of the directories from the top-level folder down to the file or directory, ending
     *              with its own name
     * @param isDirectory is the last name a directory?
     * @return how the path relates to the specification
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    public PathMatch matchPath(List<String> names,
                               boolean      isDirectory)
    {
        List<LayoutSegment>   matchedSegments = new ArrayList<>();
        List<LayoutNameMatch> matchedNames    = new ArrayList<>();

        if ((names == null) || (names.isEmpty()) || (specification == null))
        {
            return new PathMatch(PathMatchStatus.NOT_DESCRIBED, null, new LinkedHashMap<>(), matchedSegments, matchedNames);
        }

        LayoutFolderRules   rules       = specification.getRules();
        Map<String, String> boundTokens = new HashMap<>();

        for (int i = 0; i < names.size(); i++)
        {
            boolean last        = (i == names.size() - 1);
            String  segmentType = (last && ! isDirectory) ? LayoutSegment.FILE : LayoutSegment.DIRECTORY;
            String  name        = names.get(i);

            if (rules.isEmpty())
            {
                return new PathMatch(PathMatchStatus.NOT_DESCRIBED, null, new LinkedHashMap<>(), matchedSegments, matchedNames);
            }

            SegmentMatch match = this.findMatch(rules, segmentType, name, boundTokens);

            if (match == null)
            {
                PathMatchStatus status = PathMatchStatus.NOT_DESCRIBED;

                if (rules.isClosed())
                {
                    status = (this.findUnchecked(rules, segmentType, name) != null) ? PathMatchStatus.UNCHECKED : PathMatchStatus.UNEXPECTED;
                }

                return new PathMatch(status, null, new LinkedHashMap<>(), matchedSegments, matchedNames);
            }

            matchedSegments.add(match.segment());
            matchedNames.add(new LayoutNameMatch(match.tokenValues(), match.tokens()));

            if (last)
            {
                return new PathMatch(PathMatchStatus.MATCHED, match.segment(), match.tokenValues(), matchedSegments, matchedNames);
            }

            boundTokens = this.bindTokens(boundTokens, match);
            rules       = match.segment().getRules();
        }

        return new PathMatch(PathMatchStatus.NOT_DESCRIBED, null, new LinkedHashMap<>(), matchedSegments, matchedNames);
    }


    /**
     * A file or directory that matches a segment.
     *
     * @param segment the segment
     * @param allowedRule the rule that allows it (null if it is matched only because it is required)
     * @param tokenValues the values of the tokens in its name
     * @param tokens the descriptions of the tokens in its name
     */
    private record SegmentMatch(LayoutSegment            segment,
                                AllowedSegmentRule       allowedRule,
                                Map<String, String>      tokenValues,
                                Map<String, LayoutToken> tokens)
    {
    }


    /**
     * The combinations of token values found in one folder for a requirement that is repeated for some tokens.
     *
     * @param folderPath path of the folder relative to the checked directory
     * @param combinations the combinations of values found in the folder
     */
    private record FolderCombinations(String            folderPath,
                                      Set<List<String>> combinations)
    {
    }


    /**
     * Return the files and directories in a directory that take part in the layout, in name order.
     *
     * @param directory directory to list
     * @param rules the rules for the directory
     * @return list of files and directories (empty if the directory cannot be read)
     */
    private List<File> listEntries(File              directory,
                                   LayoutFolderRules rules)
    {
        List<File> entries = new ArrayList<>();
        File[]     files   = directory.listFiles();

        if (files != null)
        {
            boolean includeHidden = this.namesHiddenEntries(rules);

            Arrays.sort(files);

            for (File file : files)
            {
                if ((includeHidden) || (! file.getName().startsWith(".")))
                {
                    entries.add(file);
                }
            }
        }

        return entries;
    }


    /**
     * Does a segment of a folder name files or directories that start with a dot?
     *
     * @param rules the rules for the folder
     * @return boolean
     */
    private boolean namesHiddenEntries(LayoutFolderRules rules)
    {
        for (AllowedSegmentRule rule : rules.getAllowedSegments())
        {
            if (rule.segment().getNamePattern().startsWith("."))
            {
                return true;
            }
        }

        for (RequiredSegmentRule rule : rules.getRequiredSegments())
        {
            if (rule.segment().getNamePattern().startsWith("."))
            {
                return true;
            }
        }

        for (UncheckedSegmentRule rule : rules.getUncheckedSegments())
        {
            if (rule.segment().getNamePattern().startsWith("."))
            {
                return true;
            }
        }

        return false;
    }


    /**
     * Check the contents of one directory.
     *
     * @param directory directory to check
     * @param directoryPath path of the directory relative to the checked directory (empty for the checked directory)
     * @param rules the rules for the directory
     * @param boundTokens the values of the shared tokens in the path of the directory
     * @param observedDirectory where to record the segments found in the directory
     * @param validation results
     * @param forEachResults what was found for the requirements that are repeated for some tokens
     */
    private void validateFolder(File                                               directory,
                                String                                             directoryPath,
                                LayoutFolderRules                                  rules,
                                Map<String, String>                                boundTokens,
                                ObservedSegment                                    observedDirectory,
                                LayoutValidation                                   validation,
                                Map<RequiredSegmentRule, List<FolderCombinations>> forEachResults)
    {
        List<File>                       entries     = this.listEntries(directory, rules);
        List<SegmentMatch>               matches     = new ArrayList<>();
        Map<AllowedSegmentRule, Integer> matchCounts = new IdentityHashMap<>();

        for (File entry : entries)
        {
            boolean entryIsDirectory = entry.isDirectory();
            String  entryName        = entry.getName();
            String  entryPath        = directoryPath.isEmpty() ? entryName : directoryPath + "/" + entryName;
            String  segmentType      = entryIsDirectory ? LayoutSegment.DIRECTORY : LayoutSegment.FILE;

            SegmentMatch match = this.findMatch(rules, segmentType, entryName, boundTokens);

            if (match != null)
            {
                validation.countCheck();
                matches.add(match);

                ObservedSegment observedSegment = observedDirectory.getChild(segmentType,
                                                                             match.segment().getNamePattern(),
                                                                             match.segment(),
                                                                             false,
                                                                             MAX_UNEXPECTED_SEGMENTS);
                observedSegment.countMatch();

                if (match.allowedRule() != null)
                {
                    int matchCount = matchCounts.getOrDefault(match.allowedRule(), 0) + 1;

                    matchCounts.put(match.allowedRule(), matchCount);

                    if ((matchCount > 1) && (! match.allowedRule().multiple()))
                    {
                        validation.addViolation(new PathViolation(PathViolationType.TOO_MANY,
                                                                  entryPath,
                                                                  match.segment().getDisplayPattern(),
                                                                  match.allowedRule().ruleId()));
                        continue;
                    }
                }

                if ((contentChecker != null) && (! entryIsDirectory) && (! match.segment().getContentRules().isEmpty()))
                {
                    contentChecker.checkContent(entry, entryPath, match.segment().getContentRules(), validation);
                }

                if ((entryIsDirectory) && (! match.segment().getRules().isEmpty()) && (! Files.isSymbolicLink(entry.toPath())))
                {
                    this.validateFolder(entry,
                                        entryPath,
                                        match.segment().getRules(),
                                        this.bindTokens(boundTokens, match),
                                        observedSegment,
                                        validation,
                                        forEachResults);
                }
            }
            else if (rules.isClosed())
            {
                UncheckedSegmentRule uncheckedRule = this.findUnchecked(rules, segmentType, entryName);

                if (uncheckedRule != null)
                {
                    validation.countUnchecked();

                    observedDirectory.getChild(segmentType,
                                               uncheckedRule.segment().getNamePattern(),
                                               uncheckedRule.segment(),
                                               true,
                                               MAX_UNEXPECTED_SEGMENTS).countMatch();
                    continue;
                }

                validation.countCheck();

                ObservedSegment observedSegment = observedDirectory.getChild(segmentType, entryName, null, false, MAX_UNEXPECTED_SEGMENTS);

                if (observedSegment != null)
                {
                    observedSegment.countMatch();
                }

                AllowedSegmentRule misnamedRule = this.findShape(rules, segmentType, entryName);

                if (misnamedRule != null)
                {
                    validation.addViolation(new PathViolation(PathViolationType.MISNAMED,
                                                              entryPath,
                                                              misnamedRule.segment().getDisplayPattern(),
                                                              misnamedRule.ruleId()));
                }
                else
                {
                    validation.addViolation(new PathViolation(entryIsDirectory ? PathViolationType.UNEXPECTED_DIRECTORY : PathViolationType.UNEXPECTED_FILE,
                                                              entryPath,
                                                              this.getExpectedPatterns(rules, segmentType),
                                                              rules.getAllowedSegments().get(0).ruleId()));
                }
            }
        }

        for (RequiredSegmentRule rule : rules.getRequiredSegments())
        {
            if (! this.ruleApplies(rule, directory, entries))
            {
                continue;
            }

            if (rule.isForEach())
            {
                Set<List<String>> combinations = new LinkedHashSet<>();

                for (SegmentMatch match : matches)
                {
                    if (match.segment() == rule.segment())
                    {
                        List<String> combination = new ArrayList<>();

                        for (String tokenName : rule.forEachTokens())
                        {
                            combination.add(match.tokenValues().get(tokenName));
                        }

                        combinations.add(combination);
                    }
                }

                forEachResults.computeIfAbsent(rule, key -> new ArrayList<>()).add(new FolderCombinations(directoryPath, combinations));
            }
            else
            {
                boolean found = false;

                for (SegmentMatch match : matches)
                {
                    if (match.segment() == rule.segment())
                    {
                        found = true;
                        break;
                    }
                }

                if (! found)
                {
                    validation.countCheck();
                    validation.addViolation(new PathViolation(PathViolationType.MISSING_REQUIRED,
                                                              directoryPath,
                                                              rule.segment().getDisplayPattern(),
                                                              rule.ruleId()));
                }
            }
        }
    }


    /**
     * Report each folder that lacks a combination of token values that another folder has, for the requirements
     * that are repeated for some tokens.
     *
     * @param forEachResults what was found for each requirement
     * @param validation results
     */
    private void checkForEachRequirements(Map<RequiredSegmentRule, List<FolderCombinations>> forEachResults,
                                          LayoutValidation                                   validation)
    {
        for (Map.Entry<RequiredSegmentRule, List<FolderCombinations>> result : forEachResults.entrySet())
        {
            RequiredSegmentRule rule            = result.getKey();
            Set<List<String>>   allCombinations = new LinkedHashSet<>();

            for (FolderCombinations folderCombinations : result.getValue())
            {
                allCombinations.addAll(folderCombinations.combinations());
            }

            for (FolderCombinations folderCombinations : result.getValue())
            {
                if (allCombinations.isEmpty())
                {
                    /*
                     * Nothing matches the segment anywhere, so it is simply missing.
                     */
                    validation.countCheck();
                    validation.addViolation(new PathViolation(PathViolationType.MISSING_REQUIRED,
                                                              folderCombinations.folderPath(),
                                                              rule.segment().getDisplayPattern(),
                                                              rule.ruleId()));
                    continue;
                }

                for (List<String> combination : allCombinations)
                {
                    if (! folderCombinations.combinations().contains(combination))
                    {
                        Map<String, String> tokenValues = new HashMap<>();

                        for (int i = 0; i < rule.forEachTokens().size(); i++)
                        {
                            tokenValues.put(rule.forEachTokens().get(i), combination.get(i));
                        }

                        validation.countCheck();
                        validation.addViolation(new PathViolation(PathViolationType.MISSING_REQUIRED,
                                                                  folderCombinations.folderPath(),
                                                                  rule.segment().fillPattern(tokenValues) + (rule.segment().isDirectory() ? "/" : ""),
                                                                  rule.ruleId()));
                    }
                }
            }
        }
    }


    /**
     * Does a requirement apply to a folder?
     *
     * @param rule the requirement
     * @param directory the folder
     * @param entries the files and directories in the folder
     * @return boolean
     */
    private boolean ruleApplies(RequiredSegmentRule rule,
                                File                directory,
                                List<File>          entries)
    {
        if ((rule.whenPresent() != null) && (! rule.whenPresent().isBlank()))
        {
            if (! new File(directory, rule.whenPresent()).exists())
            {
                return false;
            }
        }

        if (rule.whenAbsent() != null)
        {
            for (String namePattern : rule.whenAbsent())
            {
                if ((namePattern == null) || (namePattern.isBlank()))
                {
                    continue;
                }

                Pattern pattern = this.getNameMatcher(namePattern);

                for (File entry : entries)
                {
                    if (pattern.matcher(entry.getName()).matches())
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }


    /**
     * Turn a name that may include * and ? into a regular expression.
     *
     * @param namePattern name
     * @return compiled regular expression
     */
    private Pattern getNameMatcher(String namePattern)
    {
        StringBuilder regex   = new StringBuilder();
        StringBuilder literal = new StringBuilder();

        for (char character : namePattern.toCharArray())
        {
            if ((character == '*') || (character == '?'))
            {
                if (! literal.isEmpty())
                {
                    regex.append(Pattern.quote(literal.toString()));
                    literal.setLength(0);
                }

                regex.append((character == '*') ? "[^/]*" : "[^/]");
            }
            else
            {
                literal.append(character);
            }
        }

        if (! literal.isEmpty())
        {
            regex.append(Pattern.quote(literal.toString()));
        }

        return Pattern.compile(regex.toString());
    }


    /**
     * Add the values of the shared tokens in a matching name to those from the path above it.
     *
     * @param boundTokens the values of the shared tokens in the path above
     * @param match the matching name
     * @return the values of the shared tokens for the path below
     */
    private Map<String, String> bindTokens(Map<String, String> boundTokens,
                                           SegmentMatch        match)
    {
        Map<String, String> newBoundTokens = new HashMap<>(boundTokens);

        for (Map.Entry<String, String> tokenValue : match.tokenValues().entrySet())
        {
            LayoutToken token = match.tokens().get(tokenValue.getKey());

            if ((token != null) && (token.getSharedKey() != null))
            {
                newBoundTokens.put(token.getSharedKey(), tokenValue.getValue());
            }

            newBoundTokens.put(NAMED_VALUE_PREFIX + tokenValue.getKey(), tokenValue.getValue());
        }

        return newBoundTokens;
    }


    /**
     * Find the segment that a file or directory matches.  The allowed segments are tried before the segments that
     * are only required, and a segment with a fixed name is preferred to one with a token.
     *
     * @param rules the rules for the folder
     * @param segmentType directory or file
     * @param name name of the file or directory
     * @param boundTokens the values of the shared tokens in the path above
     * @return matching segment or null
     */
    private SegmentMatch findMatch(LayoutFolderRules   rules,
                                   String              segmentType,
                                   String              name,
                                   Map<String, String> boundTokens)
    {
        SegmentMatch variableMatch = null;

        for (AllowedSegmentRule rule : rules.getAllowedSegments())
        {
            LayoutNameMatch nameMatch = this.matchSegment(rule.segment(), segmentType, name, boundTokens);

            if (nameMatch != null)
            {
                if (! rule.segment().isVariable())
                {
                    return new SegmentMatch(rule.segment(), rule, nameMatch.tokenValues(), nameMatch.tokens());
                }

                if (variableMatch == null)
                {
                    variableMatch = new SegmentMatch(rule.segment(), rule, nameMatch.tokenValues(), nameMatch.tokens());
                }
            }
        }

        if (variableMatch != null)
        {
            return variableMatch;
        }

        for (RequiredSegmentRule rule : rules.getRequiredSegments())
        {
            LayoutNameMatch nameMatch = this.matchSegment(rule.segment(), segmentType, name, boundTokens);

            if (nameMatch != null)
            {
                if (! rule.segment().isVariable())
                {
                    return new SegmentMatch(rule.segment(), null, nameMatch.tokenValues(), nameMatch.tokens());
                }

                if (variableMatch == null)
                {
                    variableMatch = new SegmentMatch(rule.segment(), null, nameMatch.tokenValues(), nameMatch.tokens());
                }
            }
        }

        return variableMatch;
    }


    /**
     * Test a file or directory against a segment.
     *
     * @param segment the segment
     * @param segmentType directory or file
     * @param name name of the file or directory
     * @param boundTokens the values of the shared tokens in the path above
     * @return the values of the tokens in the name and their descriptions, or null if it does not match
     */
    private LayoutNameMatch matchSegment(LayoutSegment       segment,
                                         String              segmentType,
                                         String              name,
                                         Map<String, String> boundTokens)
    {
        if (! segment.getSegmentType().equals(segmentType))
        {
            return null;
        }

        Map<String, String> contextValues = null;

        if (segment.isNameGrammar())
        {
            /*
             * The values of the tokens in the path above decide which descriptions of the tokens apply.
             */
            contextValues = new HashMap<>();

            for (Map.Entry<String, String> boundToken : boundTokens.entrySet())
            {
                if (boundToken.getKey().startsWith(NAMED_VALUE_PREFIX))
                {
                    contextValues.put(boundToken.getKey().substring(NAMED_VALUE_PREFIX.length()), boundToken.getValue());
                }
            }
        }

        LayoutNameMatch nameMatch = segment.matchName(name, contextValues);

        if (nameMatch == null)
        {
            return null;
        }

        for (Map.Entry<String, String> tokenValue : nameMatch.tokenValues().entrySet())
        {
            LayoutToken token = nameMatch.tokens().get(tokenValue.getKey());

            if ((token != null) && (token.getSharedKey() != null))
            {
                String boundValue = boundTokens.get(token.getSharedKey());

                if ((boundValue != null) && (! boundValue.equals(tokenValue.getValue())))
                {
                    return null;
                }
            }
        }

        return nameMatch;
    }


    /**
     * Find the unchecked segment that a file or directory matches.
     *
     * @param rules the rules for the folder
     * @param segmentType directory or file
     * @param name name of the file or directory
     * @return matching rule or null
     */
    private UncheckedSegmentRule findUnchecked(LayoutFolderRules rules,
                                               String            segmentType,
                                               String            name)
    {
        for (UncheckedSegmentRule rule : rules.getUncheckedSegments())
        {
            if ((rule.segment().getSegmentType().equals(segmentType)) && (rule.segment().match(name) != null))
            {
                return rule;
            }
        }

        return null;
    }


    /**
     * Find the allowed segment that a file or directory has the form of.
     *
     * @param rules the rules for the folder
     * @param segmentType directory or file
     * @param name name of the file or directory
     * @return rule or null
     */
    private AllowedSegmentRule findShape(LayoutFolderRules rules,
                                         String            segmentType,
                                         String            name)
    {
        AllowedSegmentRule variableRule = null;

        for (AllowedSegmentRule rule : rules.getAllowedSegments())
        {
            if ((rule.segment().getSegmentType().equals(segmentType)) && (rule.segment().hasShapeOf(name)))
            {
                if (! rule.segment().isVariable())
                {
                    return rule;
                }

                /*
                 * A segment that is nothing but a token has the form of every name, which says nothing.
                 */
                if ((variableRule == null) && (this.hasLiteralText(rule.segment())))
                {
                    variableRule = rule;
                }
            }
        }

        return variableRule;
    }


    /**
     * Does the name pattern of a segment have any literal text?
     *
     * @param segment the segment
     * @return boolean
     */
    private boolean hasLiteralText(LayoutSegment segment)
    {
        return ! segment.fillPattern(null).replaceAll("\\{[^{}]*}", "").isEmpty();
    }


    /**
     * Describe what is allowed in a folder, for a violation.
     *
     * @param rules the rules for the folder
     * @param segmentType directory or file
     * @return the name patterns of the requested type, or a statement that there are none
     */
    private String getExpectedPatterns(LayoutFolderRules rules,
                                       String            segmentType)
    {
        StringBuilder patterns = new StringBuilder();

        for (AllowedSegmentRule rule : rules.getAllowedSegments())
        {
            if (rule.segment().getSegmentType().equals(segmentType))
            {
                if (! patterns.isEmpty())
                {
                    patterns.append(" | ");
                }

                patterns.append(rule.segment().getDisplayPattern());
            }
        }

        if (patterns.isEmpty())
        {
            return LayoutSegment.FILE.equals(segmentType) ? "no files" : "no directories";
        }

        return patterns.toString();
    }
}
