/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.fileclassifier;

import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ValidMetadataValuesClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ContentRelevanceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ValidMetadataValueDetail;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * ContentRelevanceClassifier works out the part that a file plays in the content that it belongs to, using
 * rules that test the file's name and the names of the directories that it is in.  The rules come from the
 * open metadata reference data (valid metadata values for the property name contentRelevanceRule) plus any
 * additional rules supplied by the caller.  An additional rule with the same name as a stored rule replaces it.
 * The rules are used in the order of their names, and the first rule that matches decides the relevance class.
 */
public class ContentRelevanceClassifier
{
    private static final int PAGE_SIZE = 100;

    /**
     * The start of the basis recorded with a relevance class that was assigned by a rule.
     */
    public static final String RULE_BASIS_PREFIX = ContentRelevanceRuleDefinition.VALID_VALUE_PROPERTY_NAME + ": ";

    private final List<ContentRelevanceRuleDefinition> rules        = new ArrayList<>();
    private final List<String>                         invalidRules = new ArrayList<>();


    /**
     * Create a classifier from a list of rules.
     *
     * @param rules the rules
     */
    public ContentRelevanceClassifier(List<ContentRelevanceRuleDefinition> rules)
    {
        this.addRules(rules);
    }


    /**
     * Create a classifier from the rules in the open metadata reference data and any additional rules.
     *
     * @param validMetadataValuesClient client for retrieving the rules stored as valid metadata values
     * @param additionalRules additional rules written as text (may be null)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException problem accessing the metadata store
     * @throws UserNotAuthorizedException the caller is not allowed to read the rules
     */
    public ContentRelevanceClassifier(ValidMetadataValuesClient validMetadataValuesClient,
                                      String                    additionalRules) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        List<ContentRelevanceRuleDefinition> storedRules = new ArrayList<>();

        if (validMetadataValuesClient != null)
        {
            int                            startFrom   = 0;
            List<ValidMetadataValueDetail> validValues = validMetadataValuesClient.getValidMetadataValues(null,
                                                                                                           ContentRelevanceRuleDefinition.VALID_VALUE_PROPERTY_NAME,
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
                            storedRules.add(new ContentRelevanceRuleDefinition(validValue.getPreferredValue(),
                                                                               validValue.getAdditionalProperties()));
                        }
                        catch (IllegalArgumentException invalidRule)
                        {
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
                                                                               ContentRelevanceRuleDefinition.VALID_VALUE_PROPERTY_NAME,
                                                                               startFrom,
                                                                               PAGE_SIZE);
            }
        }

        this.addRules(storedRules);
        this.addRules(ContentRelevanceRuleDefinition.fromText(additionalRules, invalidRules));
    }


    /**
     * Add rules to the classifier, replacing any rule with the same name, and keeping the rules in name order.
     *
     * @param newRules rules to add
     */
    private void addRules(List<ContentRelevanceRuleDefinition> newRules)
    {
        if (newRules != null)
        {
            for (ContentRelevanceRuleDefinition newRule : newRules)
            {
                if (newRule != null)
                {
                    int position = 0;

                    while (position < rules.size())
                    {
                        int comparison = rules.get(position).getName().compareTo(newRule.getName());

                        if (comparison == 0)
                        {
                            rules.remove(position);
                            break;
                        }

                        if (comparison > 0)
                        {
                            break;
                        }

                        position++;
                    }

                    rules.add(position, newRule);
                }
            }
        }
    }


    /**
     * Return the descriptions of the rules that could not be used.
     *
     * @return list of messages
     */
    public List<String> getInvalidRules()
    {
        return invalidRules;
    }


    /**
     * Return whether there are any rules.
     *
     * @return boolean
     */
    public boolean hasRules()
    {
        return ! rules.isEmpty();
    }


    /**
     * Work out the part that a file plays in the content that it belongs to.
     *
     * @param file file to classify
     * @param rootDirectory the directory that is being catalogued; only the directories beneath it are tested
     * @return the properties for the file's ContentRelevance classification, or null if no rule matches the file
     */
    public ContentRelevanceProperties classifyFile(File file,
                                                   File rootDirectory)
    {
        for (ContentRelevanceRuleDefinition rule : rules)
        {
            if (rule.matches(file, rootDirectory))
            {
                ContentRelevanceProperties properties = new ContentRelevanceProperties();

                properties.setRelevanceClass(rule.getRelevanceClass());
                properties.setBasis(RULE_BASIS_PREFIX + rule.getName());
                properties.setConfidence(rule.getConfidence());

                return properties;
            }
        }

        return null;
    }
}
