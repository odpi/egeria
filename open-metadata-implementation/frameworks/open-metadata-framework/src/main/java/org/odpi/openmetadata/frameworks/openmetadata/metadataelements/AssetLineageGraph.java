/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.metadataelements;


import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * AssetLineageGraph is used to return an asset along with all of its lineage relationships.
 */
public class AssetLineageGraph extends AssetLineageGraphNode
{
    private List<AssetLineageGraphNode>         linkedAssets            = null;
    private List<AssetLineageGraphRelationship> lineageRelationships    = null;
    private String                              fullLineageMermaidGraph = null;
    private String                              edgeMermaidGraph        = null;
    private Map<String, Long>                   hiddenElementCounts     = null;


    /**
     * Default constructor
     */
    public AssetLineageGraph()
    {
    }


    /**
     * Copy/clone constructor.  Note, this is a deep copy
     *
     * @param template template values for asset
     */
    public AssetLineageGraph(AssetLineageGraphNode template)
    {
        super(template);
    }


    /**
     * Copy/clone constructor.  Note, this is a deep copy
     *
     * @param template template values for asset graph
     */
    public AssetLineageGraph(AssetLineageGraph template)
    {
        super(template);

        if (template != null)
        {
            linkedAssets            = template.getLinkedAssets();
            lineageRelationships    = template.getLineageRelationships();
            fullLineageMermaidGraph = template.getFullLineageMermaidGraph();
            edgeMermaidGraph        = template.getEdgeMermaidGraph();
            hiddenElementCounts     = template.getHiddenElementCounts();
        }
    }


    /**
     * Return the list of elements that are linked to the asset by lineage relationships.
     *
     * @return linked elements
     */
    public List<AssetLineageGraphNode> getLinkedAssets()
    {
        return linkedAssets;
    }


    /**
     * Set up the list of elements that are linked to the asset by lineage relationships.
     *
     * @param linkedAssets  linked elements
     */
    public void setLinkedAssets(List<AssetLineageGraphNode> linkedAssets)
    {
        this.linkedAssets = linkedAssets;
    }


    /**
     * Return the relationships that connect the assets together in the lineage graph.
     *
     * @return relationships
     */
    public List<AssetLineageGraphRelationship> getLineageRelationships()
    {
        return lineageRelationships;
    }


    /**
     * Set up the relationships that connect the assets together in the lineage graph.
     *
     * @param lineageRelationships relationships
     */
    public void setLineageRelationships(List<AssetLineageGraphRelationship> lineageRelationships)
    {
        this.lineageRelationships = lineageRelationships;
    }


    /**
     * Return the full lineage graph in Mermaid markdown format.
     *
     * @return string in Mermaid markdown
     */
    public String getFullLineageMermaidGraph()
    {
        return fullLineageMermaidGraph;
    }


    /**
     * Set up the full lineage graph in Mermaid markdown format.
     *
     * @param fullLineageMermaidGraph string in Mermaid markdown
     */
    public void setFullLineageMermaidGraph(String fullLineageMermaidGraph)
    {
        this.fullLineageMermaidGraph = fullLineageMermaidGraph;
    }


    /**
     * Return the ultimate sources and destinations found within the lineage graph.
     *
     * @return string in Mermaid markdown
     */
    public String getEdgeMermaidGraph()
    {
        return edgeMermaidGraph;
    }


    /**
     * Set up the ultimate sources and destinations found within the lineage graph.
     *
     * @param edgeMermaidGraph string in Mermaid markdown
     */
    public void setEdgeMermaidGraph(String edgeMermaidGraph)
    {
        this.edgeMermaidGraph = edgeMermaidGraph;
    }


    /**
     * Return the number of elements that were left out of the graph because the caller asked for their content
     * relevance class to be hidden (skipContentRelevanceClasses).  The lineage walk does not continue beyond a
     * hidden element, so these are the elements where the graph was cut short.
     *
     * @return map of relevance class to count, or null if nothing was asked to be hidden
     */
    public Map<String, Long> getHiddenElementCounts()
    {
        return hiddenElementCounts;
    }


    /**
     * Set up the number of elements that were left out of the graph because the caller asked for their content
     * relevance class to be hidden.
     *
     * @param hiddenElementCounts map of relevance class to count
     */
    public void setHiddenElementCounts(Map<String, Long> hiddenElementCounts)
    {
        this.hiddenElementCounts = hiddenElementCounts;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "AssetLineageGraph{" +
                "linkedAssets=" + linkedAssets +
                ", lineageRelationships=" + lineageRelationships +
                ", fullLineageMermaidGraph='" + fullLineageMermaidGraph + '\'' +
                ", edgeMermaidGraph='" + edgeMermaidGraph + '\'' +
                ", hiddenElementCounts=" + hiddenElementCounts +
                "} " + super.toString();
    }


    /**
     * Compare the values of the supplied object with those stored in the current object.
     *
     * @param objectToCompare supplied object
     * @return boolean result of comparison
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare) return true;
        if (objectToCompare == null || getClass() != objectToCompare.getClass()) return false;
        if (!super.equals(objectToCompare)) return false;
        AssetLineageGraph that = (AssetLineageGraph) objectToCompare;
        return Objects.equals(linkedAssets, that.linkedAssets) &&
                Objects.equals(fullLineageMermaidGraph, that.fullLineageMermaidGraph) &&
                Objects.equals(lineageRelationships, that.lineageRelationships) &&
                Objects.equals(edgeMermaidGraph, that.edgeMermaidGraph) &&
                Objects.equals(hiddenElementCounts, that.hiddenElementCounts);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), linkedAssets, lineageRelationships, fullLineageMermaidGraph, edgeMermaidGraph, hiddenElementCounts);
    }
}
