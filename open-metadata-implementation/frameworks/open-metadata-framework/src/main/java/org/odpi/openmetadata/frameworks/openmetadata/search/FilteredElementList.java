/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.search;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * FilteredElementList is a list of search results that also carries the number of elements that the search
 * hid because the caller asked for particular content relevance classes to be left out
 * (see skipContentRelevanceClasses in QueryOptions).  The counts cover the whole result set, not just the
 * page of results in the list, so that hiding is never silent.
 * <br><br>
 * It is a list so that the methods that return search results keep their signatures; a caller that is
 * interested in the counts uses the static getHiddenElementCounts() method on the list it was given.
 *
 * @param <T> type of element in the list
 */
public class FilteredElementList<T> extends ArrayList<T>
{
    private final Map<String, Long> hiddenElementCounts;


    /**
     * Constructor.
     *
     * @param elements the page of results (null is treated as an empty page)
     * @param hiddenElementCounts map of relevance class to the number of matching elements that were hidden
     */
    public FilteredElementList(Collection<T>     elements,
                               Map<String, Long> hiddenElementCounts)
    {
        super();

        if (elements != null)
        {
            super.addAll(elements);
        }

        if (hiddenElementCounts == null)
        {
            this.hiddenElementCounts = null;
        }
        else
        {
            this.hiddenElementCounts = new TreeMap<>(hiddenElementCounts);
        }
    }


    /**
     * Return the number of matching elements that were hidden, for each content relevance class that the
     * caller asked to leave out.
     *
     * @return map of relevance class to count, or null
     */
    public Map<String, Long> getHiddenElementCounts()
    {
        return hiddenElementCounts;
    }


    /**
     * Return a copy of the list that carries its own copy of the hidden element counts.  (The clone inherited
     * from ArrayList would share the counts map with this list.)
     *
     * @return copy of the list
     */
    @Override
    public FilteredElementList<T> clone()
    {
        return new FilteredElementList<>(this, hiddenElementCounts);
    }


    /**
     * Return the hidden element counts carried by a list of search results.
     *
     * @param elements list returned by a search
     * @return map of relevance class to count, or null if the list does not carry any counts
     */
    public static Map<String, Long> getHiddenElementCounts(List<?> elements)
    {
        if (elements instanceof FilteredElementList<?> filteredElementList)
        {
            return filteredElementList.getHiddenElementCounts();
        }

        return null;
    }
}
