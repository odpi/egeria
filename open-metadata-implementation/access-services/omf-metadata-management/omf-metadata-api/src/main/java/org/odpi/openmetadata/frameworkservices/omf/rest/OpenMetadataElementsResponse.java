/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworkservices.omf.rest;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.search.FilteredElementList;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * The response object for passing back a list of omf OpenMetadataElements
 * or an exception if the request failed.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class OpenMetadataElementsResponse extends OMAGOMFAPIResponse
{
    private List<OpenMetadataElement> elements = null;
    private Map<String, Long>         hiddenElementCounts = null;


    /**
     * Default constructor
     */
    public OpenMetadataElementsResponse()
    {
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public OpenMetadataElementsResponse(OpenMetadataElementsResponse template)
    {
        super(template);

        if (template != null)
        {
            elements = template.getElements();
            hiddenElementCounts = template.getHiddenElementCounts();
        }
    }


    /**
     * Return the list of metadata elements.
     *
     * @return result object
     */
    public List<OpenMetadataElement> getElements()
    {
        return elements;
    }


    /**
     * Set up the metadata element to return.
     *
     * @param elements result object
     */
    public void setElements(List<OpenMetadataElement> elements)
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
        return "OpenMetadataElementsResponse{" +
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
        OpenMetadataElementsResponse that = (OpenMetadataElementsResponse) objectToCompare;
        return Objects.equals(elements, that.elements) &&
                Objects.equals(hiddenElementCounts, that.hiddenElementCounts);
    }


    /**
     * Return hash code for this object
     *
     * @return int hash code
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), elements, hiddenElementCounts);
    }
}
