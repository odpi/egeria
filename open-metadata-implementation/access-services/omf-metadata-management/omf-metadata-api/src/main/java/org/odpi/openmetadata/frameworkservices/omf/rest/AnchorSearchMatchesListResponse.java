/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworkservices.omf.rest;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AnchorSearchMatches;
import org.odpi.openmetadata.frameworks.openmetadata.search.FilteredElementList;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;


/**
 * The response structure used on REST API calls that returns a
 * list of AnchorSearchMatches objects as a response.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class AnchorSearchMatchesListResponse extends OMAGOMFAPIResponse
{
    private List<AnchorSearchMatches> elements = null;
    private Map<String, Long>         hiddenElementCounts = null;

    /**
     * Default constructor
     */
    public AnchorSearchMatchesListResponse()
    {
        super();
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public AnchorSearchMatchesListResponse(AnchorSearchMatchesListResponse template)
    {
        super(template);

        if (template != null)
        {
            this.elements = template.getElements();
            hiddenElementCounts = template.getHiddenElementCounts();
        }
    }


    /**
     * Return the properties objects.
     *
     * @return list of properties objects
     */
    public List<AnchorSearchMatches> getElements()
    {
        return elements;
    }


    /**
     * Set up the properties objects.
     *
     * @param elements  list of properties objects
     */
    public void setElements(List<AnchorSearchMatches> elements)
    {
        this.elements = elements;

        /*
         * A list of search results may carry the number of elements that the search hid.
         */
        Map<String, Long> carriedCounts = FilteredElementList.getHiddenElementCounts(elements);

        if (carriedCounts != null)
        {
            this.hiddenElementCounts = carriedCounts;
        }
    }


    /**
     * Return the number of matching elements that were hidden because the caller asked for their content
     * relevance class to be left out (skipContentRelevanceClasses).  The counts cover the whole result set,
     * not just this page of results.
     *
     * @return map of relevance class to count, or null if nothing was asked to be hidden
     */
    public Map<String, Long> getHiddenElementCounts()
    {
        return hiddenElementCounts;
    }


    /**
     * Set up the number of matching elements that were hidden because the caller asked for their content
     * relevance class to be left out.
     *
     * @param hiddenElementCounts map of relevance class to count
     */
    public void setHiddenElementCounts(Map<String, Long> hiddenElementCounts)
    {
        this.hiddenElementCounts = hiddenElementCounts;
    }


    /**
     * JSON-style toString
     *
     * @return return string containing the property names and values
     */
    @Override
    public String toString()
    {
        return "AnchorSearchMatchesListResponse{" +
                "elements=" + elements +
                ", hiddenElementCounts=" + hiddenElementCounts +
                "} " + super.toString();
    }


    /**
     * Return comparison result based on the content of the properties.
     *
     * @param objectToCompare test object
     * @return result of comparison
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare)
        {
            return true;
        }
        if (objectToCompare == null || getClass() != objectToCompare.getClass())
        {
            return false;
        }
        if (!super.equals(objectToCompare))
        {
            return false;
        }
        AnchorSearchMatchesListResponse that = (AnchorSearchMatchesListResponse) objectToCompare;
        return Objects.equals(getElements(), that.getElements());
    }

    
    /**
     * Return hash code for this object
     *
     * @return int hash code
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), getElements());
    }
}
