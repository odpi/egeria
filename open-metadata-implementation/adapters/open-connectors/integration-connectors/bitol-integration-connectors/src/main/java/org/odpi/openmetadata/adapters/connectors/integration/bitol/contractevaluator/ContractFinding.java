/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

/**
 * ContractFinding is one result from checking an asset against its contract.
 *
 * @param kind what sort of finding this is
 * @param subject name of the schema object, property or quality rule that was checked
 * @param message description of what was found
 */
public record ContractFinding(Kind   kind,
                              String subject,
                              String message)
{
    /**
     * The sorts of finding.
     */
    public enum Kind
    {
        /**
         * The data does not have the shape that the contract describes: a unit or type differs, or a
         * required or critical field is missing.
         */
        SHAPE_DRIFT,

        /**
         * A measured value fails a rule that the contract says makes the data unfit to use.
         */
        VALUE_VIOLATION,

        /**
         * A measured value fails a rule of severity warning.
         */
        WARNING,

        /**
         * A measured value fails a rule of severity info.
         */
        INFORMATION,

        /**
         * A rule could not be checked because nothing is known about the value it tests.
         */
        NOT_MEASURED
    }


    /**
     * Describe the finding in one line.
     *
     * @return text
     */
    @Override
    public String toString()
    {
        return kind + " [" + subject + "] " + message;
    }
}
