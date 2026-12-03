/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

/**
 * Extractors that read what a file says about itself and the files around it, without reading its data.
 * Manifest extractors read the files that describe a set of files (RO-Crate, Frictionless data package, DVC,
 * Kedro data catalog, CDISC Define-XML).  Header extractors read the structure and attributes recorded at the
 * start of a scientific or engineering file (HDF5, Zarr, XDMF, STEP, OpenFOAM dictionaries, CalculiX and Abaqus
 * input decks).  Each extractor stops reading at a byte budget, and reports only what the file states.
 */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;
