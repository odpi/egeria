/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.integration.openlineage;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

/**
 * OpenLineageEgeriaFacetReader finds Egeria's custom run facets in the facets of a run.  A producer that
 * cannot emit a facet under Egeria's name (egeria_runRetry, egeria_parametricSweep) may send the same content in
 * a facet with a name of its own; the caller lists those alternative facet names and the facet found under one of
 * them is read as if it had Egeria's name.  The facet under Egeria's name always wins.
 */
public class OpenLineageEgeriaFacetReader
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();


    /**
     * Private constructor - this class only has static methods.
     */
    private OpenLineageEgeriaFacetReader()
    {
    }


    /**
     * Return the run retry facet for a run.
     *
     * @param runFacets facets of the run (may be null)
     * @param alternativeFacetNames other facet names that carry the content of egeria_runRetry (may be null)
     * @return facet or null if the run has none
     */
    public static OpenLineageEgeriaRunRetryRunFacet getRunRetry(OpenLineageRunFacets runFacets,
                                                                List<String>         alternativeFacetNames)
    {
        if (runFacets == null)
        {
            return null;
        }

        if (runFacets.getEgeriaRunRetry() != null)
        {
            return runFacets.getEgeriaRunRetry();
        }

        return getAlternativeFacet(runFacets, alternativeFacetNames, OpenLineageEgeriaRunRetryRunFacet.class);
    }


    /**
     * Return the parametric sweep facet for a run.
     *
     * @param runFacets facets of the run (may be null)
     * @param alternativeFacetNames other facet names that carry the content of egeria_parametricSweep (may be null)
     * @return facet or null if the run has none
     */
    public static OpenLineageEgeriaParametricSweepRunFacet getParametricSweep(OpenLineageRunFacets runFacets,
                                                                              List<String>         alternativeFacetNames)
    {
        if (runFacets == null)
        {
            return null;
        }

        if (runFacets.getEgeriaParametricSweep() != null)
        {
            return runFacets.getEgeriaParametricSweep();
        }

        return getAlternativeFacet(runFacets, alternativeFacetNames, OpenLineageEgeriaParametricSweepRunFacet.class);
    }


    /**
     * Turn a configured list of facet names (separated by commas) into a list.
     *
     * @param facetNames configured value (may be null)
     * @return list of names, empty if there are none
     */
    public static List<String> parseFacetNames(String facetNames)
    {
        List<String> results = new ArrayList<>();

        if (facetNames != null)
        {
            for (String facetName : facetNames.split(","))
            {
                String trimmedName = facetName.trim();

                if ((! trimmedName.isEmpty()) && (! results.contains(trimmedName)))
                {
                    results.add(trimmedName);
                }
            }
        }

        return results;
    }


    /**
     * Read the first facet found under one of the alternative names as the requested type of facet.
     *
     * @param runFacets facets of the run
     * @param alternativeFacetNames facet names to look under, in order
     * @param facetClass class of the facet to return
     * @return facet, or null if there is no facet under these names or it does not have the right shape
     * @param <T> class of the facet to return
     */
    private static <T extends OpenLineageRunFacet> T getAlternativeFacet(OpenLineageRunFacets runFacets,
                                                                         List<String>         alternativeFacetNames,
                                                                         Class<T>             facetClass)
    {
        if ((alternativeFacetNames == null) || (runFacets.getAdditionalProperties() == null))
        {
            return null;
        }

        for (String facetName : alternativeFacetNames)
        {
            OpenLineageRunFacet facet = runFacets.getAdditionalProperties().get(facetName);

            if (facet != null)
            {
                try
                {
                    return OBJECT_MAPPER.convertValue(facet, facetClass);
                }
                catch (IllegalArgumentException wrongShape)
                {
                    /*
                     * The facet under this name does not have the fields of the Egeria facet, so it is ignored.
                     */
                }
            }
        }

        return null;
    }
}
