/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

import java.util.ArrayList;
import java.util.List;

/**
 * ContractEvaluationResult is the outcome of checking an asset against its contract: the findings, and the
 * number of checks that could be made.
 */
public class ContractEvaluationResult
{
    private final List<ContractFinding> findings     = new ArrayList<>();
    private int                         checkCount   = 0;


    /**
     * Default constructor
     */
    public ContractEvaluationResult()
    {
    }


    /**
     * Record a finding.
     *
     * @param kind sort of finding
     * @param subject what was checked
     * @param message what was found
     */
    void addFinding(ContractFinding.Kind kind,
                    String               subject,
                    String               message)
    {
        findings.add(new ContractFinding(kind, subject, message));
    }


    /**
     * Record that a check was made against something that is known about the asset.
     */
    void countCheck()
    {
        checkCount++;
    }


    /**
     * Return the findings, in the order that they were made.
     *
     * @return list
     */
    public List<ContractFinding> getFindings()
    {
        return findings;
    }


    /**
     * Return the number of checks that were made against something that is known about the asset.
     *
     * @return count
     */
    public int getCheckCount()
    {
        return checkCount;
    }


    /**
     * Return the number of findings of a particular kind.
     *
     * @param kind sort of finding
     * @return count
     */
    public int getFindingCount(ContractFinding.Kind kind)
    {
        int count = 0;

        for (ContractFinding finding : findings)
        {
            if (finding.kind() == kind)
            {
                count++;
            }
        }

        return count;
    }


    /**
     * Has the shape of the data moved away from the contract?
     *
     * @return boolean
     */
    public boolean hasShapeDrift()
    {
        return getFindingCount(ContractFinding.Kind.SHAPE_DRIFT) > 0;
    }


    /**
     * Does a measured value break a rule that makes the data unfit to use?
     *
     * @return boolean
     */
    public boolean hasValueViolation()
    {
        return getFindingCount(ContractFinding.Kind.VALUE_VIOLATION) > 0;
    }


    /**
     * Describe the findings that matter, most serious first, in a text of limited length.
     *
     * @param maxLength the most characters to return
     * @return text, or null if there are no findings
     */
    public String describeFindings(int maxLength)
    {
        StringBuilder text = new StringBuilder();

        for (ContractFinding.Kind kind : ContractFinding.Kind.values())
        {
            for (ContractFinding finding : findings)
            {
                if (finding.kind() == kind)
                {
                    if (! text.isEmpty())
                    {
                        text.append("; ");
                    }

                    text.append(finding);
                }
            }
        }

        if (text.isEmpty())
        {
            return null;
        }

        if (text.length() > maxLength)
        {
            return text.substring(0, maxLength - 3) + "...";
        }

        return text.toString();
    }
}
