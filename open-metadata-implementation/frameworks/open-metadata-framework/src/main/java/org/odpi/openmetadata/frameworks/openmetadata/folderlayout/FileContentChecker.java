/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * FileContentChecker checks the content of a file against the fields that a folder layout says it must have.
 * It reads the top-level fields of a JSON file.  A file in another format is not checked.  A JSON file that is
 * too big, or that cannot be parsed, is reported as unreadable.
 */
public class FileContentChecker
{
    /**
     * The largest file that is read.
     */
    public static final long MAX_FILE_SIZE = 1024L * 1024L;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();


    /**
     * Default constructor
     */
    public FileContentChecker()
    {
    }


    /**
     * Return whether the content of a file can be checked.
     *
     * @param file the file
     * @return boolean
     */
    public boolean isSupported(File file)
    {
        return (file != null) && (file.getName().toLowerCase(Locale.ROOT).endsWith(".json"));
    }


    /**
     * Check the content of a file.
     *
     * @param file the file
     * @param filePath path of the file relative to the directory that is being checked
     * @param contentRules the fields that the content must have
     * @param validation where the checks and violations are recorded
     */
    public void checkContent(File                    file,
                             String                  filePath,
                             List<LayoutContentRule> contentRules,
                             LayoutValidation        validation)
    {
        if ((contentRules == null) || (contentRules.isEmpty()) || (! this.isSupported(file)))
        {
            return;
        }

        JsonNode content = this.readContent(file);

        if (content == null)
        {
            validation.countCheck();
            validation.addViolation(new PathViolation(PathViolationType.UNREADABLE_CONTENT,
                                                      filePath,
                                                      "a JSON object of no more than " + MAX_FILE_SIZE + " bytes",
                                                      contentRules.get(0).ruleId()));
            return;
        }

        for (LayoutContentRule contentRule : contentRules)
        {
            for (LayoutContentField field : contentRule.fields())
            {
                validation.countCheck();

                JsonNode fieldValue = content.get(field.fieldName());

                if ((fieldValue == null) || (fieldValue.isNull()))
                {
                    if (field.required())
                    {
                        validation.addViolation(new PathViolation(PathViolationType.MISSING_CONTENT_FIELD,
                                                                  filePath,
                                                                  field.getExpectation(),
                                                                  contentRule.ruleId()));
                    }
                }
                else if (! this.isValid(field, fieldValue))
                {
                    validation.addViolation(new PathViolation(PathViolationType.INVALID_CONTENT_VALUE,
                                                              filePath,
                                                              field.getExpectation(),
                                                              contentRule.ruleId()));
                }
            }
        }
    }


    /**
     * Read a JSON file.
     *
     * @param file the file
     * @return the JSON object, or null if the file is too big, cannot be read or is not a JSON object
     */
    private JsonNode readContent(File file)
    {
        if (file.length() > MAX_FILE_SIZE)
        {
            return null;
        }

        try
        {
            JsonNode content = OBJECT_MAPPER.readTree(file);

            if ((content != null) && (content.isObject()))
            {
                return content;
            }
        }
        catch (Exception error)
        {
            /*
             * The file is reported as unreadable.
             */
        }

        return null;
    }


    /**
     * Test the value of a field.
     *
     * @param field what is expected of the field
     * @param fieldValue the value in the file
     * @return boolean
     */
    private boolean isValid(LayoutContentField field,
                            JsonNode           fieldValue)
    {
        /*
         * A list or an object has a value if it has something in it.  Its content is not checked.
         */
        if (fieldValue.isContainerNode())
        {
            return (! field.required()) || (! fieldValue.isEmpty());
        }

        String value = fieldValue.asText();

        if ((field.required()) && (value.isBlank()))
        {
            return false;
        }

        if (value.trim().length() < field.minimumLength())
        {
            return false;
        }

        boolean constrained = false;

        if (field.validValues() != null)
        {
            for (String validValue : field.validValues())
            {
                if ((validValue != null) && (! validValue.isEmpty()))
                {
                    constrained = true;

                    if (validValue.equals(value))
                    {
                        return true;
                    }
                }
            }
        }

        if (field.valuePatterns() != null)
        {
            for (String valuePattern : field.valuePatterns())
            {
                if ((valuePattern != null) && (! valuePattern.isBlank()))
                {
                    constrained = true;

                    try
                    {
                        if (Pattern.compile(valuePattern).matcher(value).matches())
                        {
                            return true;
                        }
                    }
                    catch (PatternSyntaxException error)
                    {
                        throw new IllegalArgumentException("The pattern " + valuePattern + " for the field " + field.fieldName() + " is not valid: " + error.getMessage(), error);
                    }
                }
            }
        }

        return ! constrained;
    }
}
