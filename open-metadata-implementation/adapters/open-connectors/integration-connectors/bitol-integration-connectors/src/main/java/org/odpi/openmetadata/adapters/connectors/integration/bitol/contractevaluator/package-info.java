/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

/**
 * The contract evaluator is a governance action service that checks what is known about an asset against
 * the Bitol Open Data Contract Standard (ODCS) contract that covers it.  The contract is read as it is
 * catalogued in open metadata (an Agreement classified as a DataSharingAgreement), and the measurements
 * of the asset are read from its survey annotations and data values.  The evaluator never opens the data.
 */
package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;
