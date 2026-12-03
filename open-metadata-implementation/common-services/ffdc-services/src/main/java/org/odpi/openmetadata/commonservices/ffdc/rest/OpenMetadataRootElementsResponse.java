/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.ffdc.rest;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.search.FilteredElementList;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;


/**
 * OpenMetadataRootElementsResponse is the response structure used on the OMVS REST API calls that returns
 * a list of open metadata bean elements.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class OpenMetadataRootElementsResponse extends FFDCResponseBase
{
    private List<OpenMetadataRootElement> elements = null;
    private Map<String, Long>             hiddenElementCounts = null;
    private String                        mermaidGraph = null;


    /**
     * Default constructor
     */
    public OpenMetadataRootElementsResponse()
    {
        super();
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public OpenMetadataRootElementsResponse(OpenMetadataRootElementsResponse template)
    {
        super(template);

        if (template != null)
        {
            this.elements = template.getElements();
            hiddenElementCounts = template.getHiddenElementCounts();
            this.mermaidGraph = template.getMermaidGraph();
        }
    }


    /**
     * Return the element list result.
     *
     * @return unique identifier
     */
    public List<OpenMetadataRootElement> getElements()
    {
        return elements;
    }


    /**
     * Set up the element list result.
     *
     * @param elements - unique identifier
     */
    public void setElements(List<OpenMetadataRootElement> elements)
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
     * Return mermaid graph for the list.
     *
     * @return string
     */
    public String getMermaidGraph()
    {
        return mermaidGraph;
    }


    /**
     * Set up mermaid graph for the list.
     *
     * @param mermaidGraph string
     */
    public void setMermaidGraph(String mermaidGraph)
    {
        this.mermaidGraph = mermaidGraph;
    }

    /**
     * JSON-style toString
     *
     * @return return string containing the property names and values
     */
    @Override
    public String toString()
    {
        return "OpenMetadataRootElementsResponse{" +
                "elements=" + elements +
                ", hiddenElementCounts=" + hiddenElementCounts +
                ", mermaidGraph='" + mermaidGraph + '\'' +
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
        if (!(objectToCompare instanceof OpenMetadataRootElementsResponse that))
        {
            return false;
        }
        if (!super.equals(objectToCompare))
        {
            return false;
        }
        return Objects.equals(elements, that.elements) &&
                Objects.equals(hiddenElementCounts, that.hiddenElementCounts) &&
                Objects.equals(this.mermaidGraph, that.mermaidGraph);
    }


    /**
     * Return hash code for this object
     *
     * @return int hash code
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), elements, mermaidGraph, hiddenElementCounts);
    }
}
