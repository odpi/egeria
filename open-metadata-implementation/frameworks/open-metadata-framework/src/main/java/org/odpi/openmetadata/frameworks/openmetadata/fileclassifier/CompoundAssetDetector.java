/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.fileclassifier;

import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ValidMetadataValuesClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ValidMetadataValueDetail;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * CompoundAssetDetector recognizes compound assets in a directory tree.  A compound asset is a single logical
 * data set that is stored as many files, such as an OpenFOAM case, a Zarr store or an XDMF file with its HDF5
 * data file.  The detector is driven by rules.  The standard rules are valid metadata values for the
 * compoundAssetRule property; a caller can add its own rules, which replace a standard rule of the same name.
 * <br><br>
 * The survey and cataloguing connectors use the same detector so that they agree on what is a compound asset.
 * When a directory is a compound asset, the caller treats it as one data set and does not look at the files
 * inside it individually.  Because callers work from the top of the tree down, a compound asset nested inside
 * another is never reached: the outermost wins.
 */
public class CompoundAssetDetector
{
    private static final int PAGE_SIZE = 100;

    private final List<CompoundAssetRuleDefinition> directoryRules = new ArrayList<>();
    private final List<CompoundAssetRuleDefinition> siblingRules   = new ArrayList<>();
    private final List<String>                      invalidRules   = new ArrayList<>();


    /**
     * Create a detector from a list of rules.  A later rule replaces an earlier rule of the same name.
     * Otherwise, the rules are tested in the order supplied and the first to match is used.
     *
     * @param rules rules to use (may be null)
     */
    public CompoundAssetDetector(List<CompoundAssetRuleDefinition> rules)
    {
        this.addRules(rules);
    }


    /**
     * Create a detector from the rules stored in open metadata, plus any additional rules.
     *
     * @param validMetadataValuesClient client to retrieve the standard rules through (may be null)
     * @param additionalRules rules written as text - see CompoundAssetRuleDefinition.fromText (may be null)
     * @throws IllegalArgumentException the additional rules are not valid
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    public CompoundAssetDetector(ValidMetadataValuesClient validMetadataValuesClient,
                                 String                    additionalRules) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        List<CompoundAssetRuleDefinition> rules = new ArrayList<>();

        if (validMetadataValuesClient != null)
        {
            int                            startFrom   = 0;
            List<ValidMetadataValueDetail> validValues = validMetadataValuesClient.getValidMetadataValues(null,
                                                                                                           CompoundAssetRuleDefinition.VALID_VALUE_PROPERTY_NAME,
                                                                                                           startFrom,
                                                                                                           PAGE_SIZE);

            while ((validValues != null) && (! validValues.isEmpty()))
            {
                for (ValidMetadataValueDetail validValue : validValues)
                {
                    if ((validValue != null) && (validValue.getPreferredValue() != null))
                    {
                        try
                        {
                            rules.add(new CompoundAssetRuleDefinition(validValue.getPreferredValue(),
                                                                      validValue.getDisplayName(),
                                                                      validValue.getDescription(),
                                                                      validValue.getAdditionalProperties()));
                        }
                        catch (IllegalArgumentException invalidRule)
                        {
                            /*
                             * One badly-formed rule in the reference data does not stop the others being used.
                             */
                            invalidRules.add(invalidRule.getMessage());
                        }
                    }
                }

                if (validValues.size() < PAGE_SIZE)
                {
                    break;
                }

                startFrom   = startFrom + PAGE_SIZE;
                validValues = validMetadataValuesClient.getValidMetadataValues(null,
                                                                               CompoundAssetRuleDefinition.VALID_VALUE_PROPERTY_NAME,
                                                                               startFrom,
                                                                               PAGE_SIZE);
            }
        }

        /*
         * The reference data is retrieved in no particular order.  The rules are used in name order so that
         * a directory that matches two rules is always given the same one.
         */
        rules.sort(Comparator.comparing(CompoundAssetRuleDefinition::getName));

        this.addRules(rules);
        this.addRules(CompoundAssetRuleDefinition.fromText(additionalRules));
    }


    /**
     * Add rules to the detector.
     *
     * @param rules rules to add
     */
    private void addRules(List<CompoundAssetRuleDefinition> rules)
    {
        if (rules != null)
        {
            for (CompoundAssetRuleDefinition rule : rules)
            {
                if (rule != null)
                {
                    directoryRules.removeIf(existingRule -> existingRule.getName().equals(rule.getName()));
                    siblingRules.removeIf(existingRule -> existingRule.getName().equals(rule.getName()));

                    if (rule.isSiblingPairing())
                    {
                        siblingRules.add(rule);
                    }
                    else
                    {
                        directoryRules.add(rule);
                    }
                }
            }
        }
    }


    /**
     * Return the names of the rules that this detector uses.
     *
     * @return list of names
     */
    public List<String> getRuleNames()
    {
        List<String> ruleNames = new ArrayList<>();

        for (CompoundAssetRuleDefinition rule : directoryRules)
        {
            ruleNames.add(rule.getName());
        }

        for (CompoundAssetRuleDefinition rule : siblingRules)
        {
            ruleNames.add(rule.getName());
        }

        return ruleNames;
    }


    /**
     * Return a description of the rules that this detector uses: their names and conditions.  Two detectors
     * with the same description recognize the same compound assets.
     *
     * @return description
     */
    public String getRuleSignature()
    {
        StringBuilder signature = new StringBuilder();

        for (CompoundAssetRuleDefinition rule : directoryRules)
        {
            signature.append(rule.getName()).append(new TreeMap<>(rule.getConditions())).append(';');
        }

        for (CompoundAssetRuleDefinition rule : siblingRules)
        {
            signature.append(rule.getName()).append(new TreeMap<>(rule.getConditions())).append(';');
        }

        return signature.toString();
    }


    /**
     * Return a description of each rule in the reference data that could not be used.
     *
     * @return list of messages, which is empty if every rule is valid
     */
    public List<String> getInvalidRules()
    {
        return invalidRules;
    }


    /**
     * Does this detector have any rules?
     *
     * @return boolean
     */
    public boolean hasRules()
    {
        return (! directoryRules.isEmpty()) || (! siblingRules.isEmpty());
    }


    /**
     * Test whether a directory is a compound asset.
     *
     * @param directory directory to test
     * @return description of the compound asset, or null if no rule matches the directory
     */
    public CompoundAsset matchDirectory(File directory)
    {
        if ((directoryRules.isEmpty()) || (directory == null) || (! directory.isDirectory()) || (Files.isSymbolicLink(directory.toPath())))
        {
            return null;
        }

        List<String> nestedDirectoryNames = new ArrayList<>();
        List<String> nestedFileNames      = new ArrayList<>();

        for (File nestedFile : listFiles(directory))
        {
            if (nestedFile.isDirectory())
            {
                nestedDirectoryNames.add(nestedFile.getName());
            }
            else
            {
                nestedFileNames.add(nestedFile.getName());
            }
        }

        for (CompoundAssetRuleDefinition rule : directoryRules)
        {
            String evidence = rule.matchDirectory(directory.getName(), nestedDirectoryNames, nestedFileNames);

            if (evidence != null)
            {
                return new CompoundAsset(rule, directory, evidence);
            }
        }

        return null;
    }


    /**
     * Find the groups of sibling files in a directory that each form a compound asset.
     *
     * @param directory directory to look in
     * @return list of compound assets, in the order of their primary file names; empty if there are none
     */
    public List<CompoundAsset> matchSiblingFiles(File directory)
    {
        List<CompoundAsset> compoundAssets = new ArrayList<>();

        if ((siblingRules.isEmpty()) || (directory == null))
        {
            return compoundAssets;
        }

        Map<String, File> filesByName = new LinkedHashMap<>();

        for (File nestedFile : listFiles(directory))
        {
            if (nestedFile.isFile())
            {
                filesByName.put(nestedFile.getName(), nestedFile);
            }
        }

        for (File primaryFile : filesByName.values())
        {
            String fileName = primaryFile.getName();
            int    lastDot  = fileName.lastIndexOf('.');

            if (lastDot < 1)
            {
                continue;
            }

            String baseName  = fileName.substring(0, lastDot);
            String extension = fileName.substring(lastDot + 1);

            for (CompoundAssetRuleDefinition rule : siblingRules)
            {
                if (! rule.getPrimaryExtension().equals(extension))
                {
                    continue;
                }

                List<File> memberFiles = new ArrayList<>();

                memberFiles.add(primaryFile);

                for (String companionExtension : rule.getCompanionExtensions())
                {
                    File companionFile = filesByName.get(baseName + "." + companionExtension);

                    if (companionFile != null)
                    {
                        memberFiles.add(companionFile);
                    }
                }

                if (memberFiles.size() > 1)
                {
                    List<String> companionNames = new ArrayList<>();

                    for (File memberFile : memberFiles.subList(1, memberFiles.size()))
                    {
                        companionNames.add(memberFile.getName());
                    }

                    compoundAssets.add(new CompoundAsset(rule,
                                                         primaryFile,
                                                         memberFiles,
                                                         fileName + " is accompanied by " + String.join(", ", companionNames)));
                    break;
                }
            }
        }

        return compoundAssets;
    }


    /**
     * Find the compound asset that a file or directory belongs to.  The directories between the root directory
     * and the file are tested from the top down, so the outermost compound asset is returned.  The root
     * directory itself is not tested.
     *
     * @param rootDirectory top of the directory tree being catalogued
     * @param file a file or directory beneath it
     * @return description of the compound asset, or null if the file is not part of one
     */
    public CompoundAsset findCompoundAsset(File rootDirectory,
                                           File file)
    {
        if ((! this.hasRules()) || (rootDirectory == null) || (file == null))
        {
            return null;
        }

        List<File> pathFromRoot = new ArrayList<>();
        File       rootFile     = rootDirectory.getAbsoluteFile();
        File       current      = file.getAbsoluteFile();

        while ((current != null) && (! current.equals(rootFile)))
        {
            pathFromRoot.add(0, current);
            current = current.getParentFile();
        }

        if (current == null)
        {
            /*
             * The file is not beneath the root directory.
             */
            return null;
        }

        for (File pathElement : pathFromRoot)
        {
            CompoundAsset compoundAsset = this.matchDirectory(pathElement);

            if (compoundAsset != null)
            {
                return compoundAsset;
            }
        }

        File absoluteFile = file.getAbsoluteFile();

        if (absoluteFile.getParentFile() != null)
        {
            for (CompoundAsset compoundAsset : this.matchSiblingFiles(absoluteFile.getParentFile()))
            {
                for (File memberFile : compoundAsset.getMemberFiles())
                {
                    if (memberFile.getAbsoluteFile().equals(absoluteFile))
                    {
                        return compoundAsset;
                    }
                }
            }
        }

        return null;
    }


    /**
     * List the content of a directory in name order, so that results do not depend on the file system.
     *
     * @param directory directory to list
     * @return files and directories, which is empty if the directory cannot be read
     */
    private List<File> listFiles(File directory)
    {
        File[] files = directory.listFiles();

        if (files == null)
        {
            return new ArrayList<>();
        }

        List<File> sortedFiles = new ArrayList<>(Arrays.asList(files));

        sortedFiles.sort(Comparator.comparing(File::getName));

        return sortedFiles;
    }
}
