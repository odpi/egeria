/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.List;

/**
 * LayoutGrammarToken describes one use of a token in a name that is made up of an ordered list of tokens, such as
 * sub-01_ses-02_task-rest_bold.nii.gz.  It is the in-memory form of a PathSegmentToken relationship of a path
 * segment that has a token separator.  A token may have several descriptions at the same position: each one
 * applies when another token has one of a list of values.
 *
 * @param token the token and the values that it may take
 * @param tokenKey the literal text that introduces the value of the token in the name (null or empty if the
 *                 token is written as its value alone)
 * @param optional may the token be left out of the name?
 * @param whenTokenName name of the token whose value decides whether this description applies (null if it
 *                      always applies)
 * @param whenValues this description applies when the token named in whenTokenName has one of these values
 * @param requiredWhenTokenName name of the token whose value decides whether this optional token is required
 *                              (null if it is always optional)
 * @param requiredWhenValues this optional token is required when the token named in requiredWhenTokenName has
 *                           one of these values
 */
public record LayoutGrammarToken(LayoutToken  token,
                                 String       tokenKey,
                                 boolean      optional,
                                 String       whenTokenName,
                                 List<String> whenValues,
                                 String       requiredWhenTokenName,
                                 List<String> requiredWhenValues)
{
    /**
     * Create a token that is always needed and always applies.
     *
     * @param token the token and the values that it may take
     * @param tokenKey the literal text that introduces the value of the token (may be null)
     */
    public LayoutGrammarToken(LayoutToken token,
                              String      tokenKey)
    {
        this(token, tokenKey, false, null, null, null, null);
    }


    /**
     * Return whether the token is written with a key in front of its value.
     *
     * @return boolean
     */
    public boolean hasKey()
    {
        return (tokenKey != null) && (! tokenKey.isEmpty());
    }


    /**
     * Return whether this description applies only when another token has a particular value.
     *
     * @return boolean
     */
    public boolean isGuarded()
    {
        return (whenTokenName != null) && (! whenTokenName.isBlank());
    }


    /**
     * Return whether the token is a file extension: a token with no key whose values all begin with a dot.
     * A file extension is written directly after the token before it, with no separator.
     *
     * @return boolean
     */
    public boolean isExtension()
    {
        if ((this.hasKey()) || (token.validValues() == null) || (token.validValues().isEmpty()))
        {
            return false;
        }

        for (String validValue : token.validValues())
        {
            if ((validValue == null) || (! validValue.startsWith(".")))
            {
                return false;
            }
        }

        return true;
    }
}
