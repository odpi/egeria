/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

/**
 * ContractMeasurement is one thing that is known about an asset: a named value, its unit if that is known,
 * and where the value came from.
 *
 * @param name name of the measurement
 * @param value measured value (null if only the presence, type or unit of the field is known)
 * @param unit unit of the measured value, or null
 * @param dataType type of the field, if the source declares one, or null
 * @param source description of where the measurement came from
 */
public record ContractMeasurement(String name,
                                  String value,
                                  String unit,
                                  String dataType,
                                  String source)
{
}
