/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.mermaid;

import org.odpi.openmetadata.frameworks.openmetadata.enums.DeploymentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.OpenMetadataRelationshipPurpose;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.actors.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ActionTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.connectors.CatalogTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.CollectionMembershipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.EmbeddedConnectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.AgreementActorProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.AgreementItemProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalidentifiers.ExternalIdProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalreferences.ExternalReferenceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.feedback.LikeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.feedback.RatingProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.feedback.SearchKeywordProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.governanceactions.TargetForGovernanceActionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.resources.ResourceListProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.AssociatedSecurityListProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.solutions.SolutionComponentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.RequestForActionTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.translations.TranslationDetailProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.validvalues.SpecificationPropertyAssignmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.*;

/**
 * Provides the basic functions for building flowchart based graph visualizations.
 */
public class MermaidGraphBuilderBase
{
    protected StringBuilder                  mermaidGraph      = new StringBuilder();

    private final   Set<String>              usedNodeNames     = new HashSet<>();
    private final   Set<String>              usedLinkNames     = new HashSet<>();
    private final   Set<String>              animatedLinkNames = new HashSet<>();
    private final   List<Integer>            thickLinkIndexes  = new ArrayList<>();

    /**
     * Number of links (of any style, including invisible ones) added to the graph so far.  Mermaid numbers
     * links in the order they are defined, and linkStyle statements use this number to identify a link.
     * Every method that writes a link must increment it.
     */
    private         int                      linkCount         = 0;
    protected final Map<String, VisualStyle> nodeColours       = new HashMap<>();
    protected final Map<String, String>      nodeClicks        = new HashMap<>();
    protected final PropertyHelper           propertyHelper    = new PropertyHelper();
    protected final String                   sourceName        = "MermaidGraphBuilder";
    protected int                            maxNodeCount      = 5;

    /**
     * Map from guid to nodeId
     */
    protected final Map<String, String> guidToNodeIdMap = new HashMap<>();

    /**
     * Map from anchorGUID to the AnchorNode record consisting of the anchorGUID and its typeName
     */
    private final Map<String, AnchorNode>    extractedAnchors = new HashMap<>();
    private final Map<String, Set<String>>   anchorLinks      = new HashMap<>();

    /**
     * Map from relationship type name to the purpose declared for it in OpenMetadataType.
     */
    private static final Map<String, OpenMetadataRelationshipPurpose> relationshipPurposes = new HashMap<>();

    static
    {
        for (OpenMetadataType openMetadataType : OpenMetadataType.values())
        {
            if (openMetadataType.relationshipPurpose != null)
            {
                relationshipPurposes.put(openMetadataType.typeName, openMetadataType.relationshipPurpose);
            }
        }
    }

    /**
     * Relationship purposes that are never drawn, at any depth of the graph.  Null means no exclusions.
     */
    private Set<OpenMetadataRelationshipPurpose> excludedRelationshipPurposes = null;

    /**
     * Relationship purposes that may be drawn from the graph's root element(s).  Null means any purpose.
     * Elements nested below a relationship that passes this test are drawn whatever their purpose
     * (subject to excludedRelationshipPurposes).
     */
    private Set<OpenMetadataRelationshipPurpose> rootRelationshipPurposes     = null;

    /**
     * How deep the builder is in nested related elements (0 means relationships attached to a root element).
     */
    private int                                  relatedElementDepth          = 0;


    /**
     * Description of an anchor node for the lineage graph.
     *
     * @param anchorGUID unique identifier
     * @param anchorTypeName type name
     */
    record AnchorNode (String anchorGUID, String anchorTypeName) { }


    /**
     * Constructor with default maximum node count parameter.
     */
    public MermaidGraphBuilderBase()
    {
    }


    /**
     * Constructor overriding maximum node count parameter.
     *
     * @param maxNodeCount maximum nodes linked by a particular relationship to an element to include in the graph
     */
    public MermaidGraphBuilderBase(int maxNodeCount)
    {
        this.maxNodeCount = maxNodeCount;
    }


    /**
     * Extract any anchor information to allow the graph to include linkages to anchors.  This can help
     * join up lineage graphs.
     *
     * @param elementHeader header of extracted element
     */
    protected void extractAnchorInfo(ElementHeader elementHeader)
    {
        if (elementHeader != null)
        {
            ElementClassification classification = elementHeader.getAnchor();

            if ((classification != null) && (classification.getClassificationProperties() instanceof AnchorsProperties anchorsProperties))
            {
                String anchorGUID = anchorsProperties.getAnchorGUID();

                /*
                 * Is the anchor different from the current element?
                 */
                if ((anchorGUID != null) && (! anchorGUID.equals(elementHeader.getGUID())))
                {
                    /*
                     * Have we seen this anchor before?
                     */
                    if (extractedAnchors.get(anchorGUID) == null)
                    {
                        /*
                         * New anchor so save details
                         */
                        String anchorTypeName = anchorsProperties.getAnchorTypeName();

                        if (anchorTypeName == null)
                        {
                            anchorTypeName = "null";
                        }

                        AnchorNode anchorNode = new AnchorNode(anchorGUID, anchorTypeName);

                        extractedAnchors.put(anchorGUID, anchorNode);
                    }

                    Set<String> anchoredElements = anchorLinks.get(anchorGUID);

                    if (anchoredElements == null)
                    {
                        anchoredElements = new HashSet<>();
                    }

                    anchoredElements.add(elementHeader.getGUID());

                    anchorLinks.put(anchorGUID, anchoredElements);
                }
            }
        }
    }


    /**
     * Add links to anchors to the graph.
     *
     * @param allAnchors should all anchors be added - or just those to known nodes?
     */
    protected void addAnchorLinks(boolean allAnchors)
    {
        for (String anchorGUID : anchorLinks.keySet())
        {
            Set<String> anchoredElements = anchorLinks.get(anchorGUID);
            AnchorNode  anchorNode       = extractedAnchors.get(anchorGUID);

            if (allAnchors)
            {
                appendNewMermaidNode(anchorGUID,
                                     anchorGUID,
                                     anchorNode.anchorTypeName,
                                     VisualStyle.LINEAGE_ANCHOR);

                if (anchoredElements != null)
                {
                    for (String anchoredElement : anchoredElements)
                    {
                        appendMermaidDottedLine(null,
                                                anchorGUID,
                                                "Anchor for",
                                                anchoredElement);
                    }
                }
            }
            else if (usedNodeNames.contains(anchorGUID))
            {
                if (anchoredElements != null)
                {
                    for (String anchoredElement : anchoredElements)
                    {
                        appendMermaidDottedLine(null,
                                                anchorGUID,
                                                "Anchor for",
                                                anchoredElement);
                    }
                }
            }
        }
    }


    /**
     * Switch the visual style of an element if the Memento or Template/TemplateSubstitute classification is set.
     *
     * @param classificationName name
     * @return visual style to use
     */
    protected VisualStyle getVisualStyleForClassification(String classificationName)
    {
        if (classificationName != null)
        {
            if (OpenMetadataType.MEMENTO_CLASSIFICATION.typeName.equals(classificationName))
            {
                return VisualStyle.MEMENTO;
            }
            else if (OpenMetadataType.PROMISE_CLASSIFICATION.typeName.equals(classificationName))
            {
                return VisualStyle.PROMISE;
            }
            else if (OpenMetadataType.TEMPLATE_CLASSIFICATION.typeName.equals(classificationName))
            {
                return VisualStyle.TEMPLATE;
            }
            else if (OpenMetadataType.TEMPLATE_SUBSTITUTE_CLASSIFICATION.typeName.equals(classificationName))
            {
                return VisualStyle.TEMPLATE;
            }
            else if (OpenMetadataType.OBJECT_IDENTIFIER_CLASSIFICATION.typeName.equals(classificationName))
            {
                return VisualStyle.OBJECT_IDENTIFIER;
            }
            else if (OpenMetadataType.DATA_SHARING_AGREEMENT_CLASSIFICATION.typeName.equals(classificationName))
            {
                return VisualStyle.DATA_SHARING_AGREEMENT;
            }
        }

        return null;
    }


    /**
     * Switch the visual style of an element if the Memento or Template/TemplateSubstitute classification is set.
     *
     * @param classificationName name
     * @return visual style to use
     */
    protected boolean checkForClassificationTypeName(String classificationName)
    {
        if (classificationName != null)
        {
            if (OpenMetadataType.MEMENTO_CLASSIFICATION.typeName.equals(classificationName))
            {
                return true;
            }
            else if (OpenMetadataType.PROMISE_CLASSIFICATION.typeName.equals(classificationName))
            {
                return true;
            }
            else if (OpenMetadataType.TEMPLATE_CLASSIFICATION.typeName.equals(classificationName))
            {
                return true;
            }
            else if (OpenMetadataType.TEMPLATE_SUBSTITUTE_CLASSIFICATION.typeName.equals(classificationName))
            {
                return true;
            }
            else if (OpenMetadataType.DATA_SHARING_AGREEMENT_CLASSIFICATION.typeName.equals(classificationName))
            {
                return true;
            }
            else return  (OpenMetadataType.OBJECT_IDENTIFIER_CLASSIFICATION.typeName.equals(classificationName));
        }

        return false;
    }


    /**
     * Switch the visual style of an element if the Memento or Template/TemplateSubstitute classification is set.
     *
     * @param elementHeader header of element
     * @param defaultVisualStyle normal visual style for element
     * @return visual style to use
     */
    protected VisualStyle getVisualStyleForClassifications(ElementHeader elementHeader,
                                                           VisualStyle   defaultVisualStyle)
    {
        if (elementHeader != null)
        {
            if (elementHeader.getMemento() != null)
            {
                return VisualStyle.MEMENTO;
            }

            if (elementHeader.getPromise() != null)
            {
                return VisualStyle.PROMISE;
            }

            if (elementHeader.getTemplate() != null)
            {
                return VisualStyle.TEMPLATE;
            }

            if (elementHeader.getCollectionKinds() != null)
            {
                for (ElementClassification classification : elementHeader.getCollectionKinds())
                {
                    if (classification != null)
                    {
                        VisualStyle specialVisualStyle = this.getVisualStyleForClassification(classification.getClassificationName());

                        if (specialVisualStyle != null)
                        {
                            return specialVisualStyle;
                        }
                    }
                }
            }

            if (elementHeader.getProjectKinds() != null)
            {
                for (ElementClassification classification : elementHeader.getProjectKinds())
                {
                    if (classification != null)
                    {
                        VisualStyle specialVisualStyle = this.getVisualStyleForClassification(classification.getClassificationName());

                        if (specialVisualStyle != null)
                        {
                            return specialVisualStyle;
                        }
                    }
                }
            }

            if (elementHeader.getOtherClassifications() != null)
            {
                for (ElementClassification classification : elementHeader.getOtherClassifications())
                {
                    if (classification != null)
                    {
                        VisualStyle specialVisualStyle = this.getVisualStyleForClassification(classification.getClassificationName());

                        if (specialVisualStyle != null)
                        {
                            return specialVisualStyle;
                        }
                    }
                }
            }
        }

        return defaultVisualStyle;
    }


    /**
     * Switch the visual style of an element if the Memento or Template classification is set.
     *
     * @param openMetadataElement header of element
     * @param defaultVisualStyle normal visual style for element
     * @return visual style to use
     */
    protected VisualStyle getVisualStyleForClassifications(OpenMetadataElement openMetadataElement,
                                                           VisualStyle         defaultVisualStyle)
    {
        if ((openMetadataElement != null) && (openMetadataElement.getClassifications() != null))
        {
            for (AttachedClassification classification : openMetadataElement.getClassifications())
            {
                if (classification != null)
                {
                    VisualStyle specialVisualStyle = this.getVisualStyleForClassification(classification.getClassificationName());

                    if (specialVisualStyle != null)
                    {
                        return specialVisualStyle;
                    }
                }
            }
        }

        return defaultVisualStyle;
    }


    /**
     * Switch the visual style of an element if the Memento or Template classification is set.
     *
     * @param openMetadataElement header of element
     * @param defaultVisualStyle normal visual style for element
     * @return visual style to use
     */
    protected VisualStyle getVisualStyleForClassifications(OpenMetadataElementStub openMetadataElement,
                                                           VisualStyle             defaultVisualStyle)
    {
        if ((openMetadataElement != null) && (openMetadataElement.getClassifications() != null))
        {
            for (AttachedClassification classification : openMetadataElement.getClassifications())
            {
                if (classification != null)
                {
                    VisualStyle specialVisualStyle = this.getVisualStyleForClassification(classification.getClassificationName());

                    if (specialVisualStyle != null)
                    {
                        return specialVisualStyle;
                    }
                }
            }
        }

        return defaultVisualStyle;
    }



    /**
     * Add a subgraph of an element's classification to the graph.
     *
     * @param elementHeader element's header
     */
    protected void addClassifications(ElementHeader elementHeader)
    {
        if (elementHeader != null)
        {
            this.startSubgraph("Classifications", VisualStyle.DESCRIPTION, "TB");

            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getAnchor());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getZoneMembership());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getImpact());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getCriticality());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getConfidentiality());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getConfidence());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getRetention());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getDigitalResourceOrigin());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getOwnership());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getMemento());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getTemplate());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getSchemaType());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getCalculatedValue());
            addClassificationToGraph(elementHeader.getGUID(), elementHeader.getPrimaryKey());

            if (elementHeader.getExecutionPoints() != null)
            {
                for (ElementClassification classification : elementHeader.getExecutionPoints())
                {
                    addClassificationToGraph(elementHeader.getGUID(), classification);
                }
            }

            if (elementHeader.getCollectionKinds() != null)
            {
                for (ElementClassification classification : elementHeader.getCollectionKinds())
                {
                    addClassificationToGraph(elementHeader.getGUID(), classification);
                }
            }

            if (elementHeader.getLocationKinds() != null)
            {
                for (ElementClassification classification : elementHeader.getCollectionKinds())
                {
                    addClassificationToGraph(elementHeader.getGUID(), classification);
                }
            }

            if (elementHeader.getGlossaryTermKinds() != null)
            {
                for (ElementClassification classification : elementHeader.getCollectionKinds())
                {
                    addClassificationToGraph(elementHeader.getGUID(), classification);
                }
            }

            if (elementHeader.getProjectKinds() != null)
            {
                for (ElementClassification classification : elementHeader.getProjectKinds())
                {
                    addClassificationToGraph(elementHeader.getGUID(), classification);
                }
            }

            if (elementHeader.getDuplicateClassifications() != null)
            {
                for (ElementClassification classification : elementHeader.getDuplicateClassifications())
                {
                    addClassificationToGraph(elementHeader.getGUID(), classification);
                }
            }

            if (elementHeader.getOtherClassifications() != null)
            {
                for (ElementClassification classification : elementHeader.getOtherClassifications())
                {
                    addClassificationToGraph(elementHeader.getGUID(), classification);
                }
            }

            endSubgraph();
        }
    }


    /**
     * Add a classification as a node in the graph.
     *
     * @param elementGUID unique identifier of the element that the classification cones from
     * @param classification classification to add
     */
    protected void addClassificationToGraph(String                elementGUID,
                                            ElementClassification classification)
    {
        if (classification != null)
        {
            // todo print out bean properties
            StringBuilder stringBuilder = new StringBuilder();
            if (classification.getClassificationProperties() != null)
            {
                if (classification.getClassificationProperties().getExtendedProperties() != null)
                {
                    for (String propertyName : classification.getClassificationProperties().getExtendedProperties().keySet())
                    {
                        stringBuilder.append(propertyName);

                        Object propertyValue = classification.getClassificationProperties().getExtendedProperties().get(propertyName);
                        if (propertyValue != null)
                        {
                            stringBuilder.append("\n");
                            stringBuilder.append(" - ");
                            stringBuilder.append(propertyValue);
                            stringBuilder.append("\n");
                        }
                    }
                }
            }

            appendNewMermaidNode(elementGUID + ":" + classification.getClassificationName(),
                                 stringBuilder.toString(),
                                 classification.getClassificationName(),
                                 getVisualStyleForClassification(classification.getClassificationName()));
        }
    }



    /**
     * Return the standard visual styles for entities.
     *
     * @param elementHeader header of the entity
     * @return visual style to use
     */
    protected String getTypeNameForEntity(ElementHeader elementHeader)
    {
        if (elementHeader.getTemplate() != null)
        {
            return elementHeader.getType().getTypeName() + " [" + elementHeader.getTemplate().getClassificationName() + "]";
        }

        if (elementHeader.getCalculatedValue() != null)
        {
            return elementHeader.getType().getTypeName() + " [" + elementHeader.getCalculatedValue().getClassificationName() + "]";
        }

        if (elementHeader.getPrimaryKey() != null)
        {
            return elementHeader.getType().getTypeName() + " [" + elementHeader.getPrimaryKey().getClassificationName() + "]";
        }

        if (elementHeader.getDuplicateClassifications() != null)
        {
            for (ElementClassification classification : elementHeader.getDuplicateClassifications())
            {
                if (classification != null)
                {
                    return elementHeader.getType().getTypeName() + " [" + classification.getClassificationName() + "]";
                }
            }
        }


        if (elementHeader.getProjectKinds() != null)
        {
            for (ElementClassification classification : elementHeader.getProjectKinds())
            {
                if (classification != null)
                {
                    return elementHeader.getType().getTypeName() + " [" + classification.getClassificationName() + "]";
                }
            }
        }

        if (elementHeader.getCollectionKinds() != null)
        {
            for (ElementClassification classification : elementHeader.getCollectionKinds())
            {
                if (classification != null)
                {
                    return elementHeader.getType().getTypeName() + " [" + classification.getClassificationName() + "]";
                }
            }
        }

        if (elementHeader.getOtherClassifications() != null)
        {
            for (ElementClassification classification : elementHeader.getOtherClassifications())
            {
                if (checkForClassificationTypeName(classification.getClassificationName()))
                {
                    return elementHeader.getType().getTypeName() + " [" + classification.getClassificationName() + "]";
                }
            }
        }

        return elementHeader.getType().getTypeName();
    }


    /**
     * Return the type name label.
     *
     * @param openMetadataElement header of the entity
     * @return visual style to use
     */
    protected String getTypeNameForEntity(OpenMetadataElement openMetadataElement)
    {
        if (openMetadataElement.getClassifications() != null)
        {
            for (AttachedClassification classification : openMetadataElement.getClassifications())
            {
                if (checkForClassificationTypeName(classification.getClassificationName()))
                {
                    return openMetadataElement.getType().getTypeName() + " [" + classification.getClassificationName() + "]";
                }
            }
        }

        return openMetadataElement.getType().getTypeName();
    }


    /**
     * Return the type name label.
     *
     * @param openMetadataElement header of the entity stub
     * @return visual style to use
     */
    protected String getTypeNameForEntity(OpenMetadataElementStub openMetadataElement)
    {
        if (openMetadataElement.getClassifications() != null)
        {
            for (AttachedClassification classification : openMetadataElement.getClassifications())
            {
                if (checkForClassificationTypeName(classification.getClassificationName()))
                {
                    return openMetadataElement.getType().getTypeName() + " [" + classification.getClassificationName() + "]";
                }
            }
        }

        return openMetadataElement.getType().getTypeName();
    }


    /**
     * Return the standard visual styles for entities.
     *
     * @param elementHeader header of the entity
     * @param defaultVisualStyle default style to use if no special style defined
     * @return visual style to use
     */
    protected VisualStyle getVisualStyleForEntity(ElementHeader elementHeader,
                                                  VisualStyle   defaultVisualStyle)
    {
        VisualStyle typeBasedStyle = this.getVisualStyleForEntityType(elementHeader, defaultVisualStyle);

        return this.getVisualStyleForClassifications(elementHeader, typeBasedStyle);
    }


    /**
     * Return the standard visual styles for entities.
     *
     * @param openMetadataElement header of the entity
     * @param defaultVisualStyle default style to use if no special style defined
     * @return visual style to use
     */
    protected VisualStyle getVisualStyleForEntity(OpenMetadataElement openMetadataElement,
                                                  VisualStyle         defaultVisualStyle)
    {
        VisualStyle typeBasedStyle = this.getVisualStyleForEntityType(openMetadataElement, defaultVisualStyle);

        return this.getVisualStyleForClassifications(openMetadataElement, typeBasedStyle);
    }


    /**
     * Return the standard visual styles for entities.
     *
     * @param openMetadataElement header of the entity
     * @param defaultVisualStyle default style to use if no special style defined
     * @return visual style to use
     */
    protected VisualStyle getVisualStyleForEntity(OpenMetadataElementStub openMetadataElement,
                                                  VisualStyle             defaultVisualStyle)
    {
        VisualStyle typeBasedStyle = this.getVisualStyleForEntityType(openMetadataElement, defaultVisualStyle);

        return this.getVisualStyleForClassifications(openMetadataElement, typeBasedStyle);
    }


    /**
     * Return the standard visual styles for entities.
     *
     * @param elementControlHeader header of the entity
     * @param defaultVisualStyle default style to use if no special style defined
     * @return visual style to use
     */
    protected VisualStyle getVisualStyleForEntityType(ElementControlHeader elementControlHeader,
                                                      VisualStyle          defaultVisualStyle)
    {
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.EXTERNAL_ID.typeName))
        {
            return VisualStyle.EXTERNAL_ID;
        }
        else if ((propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.COMMENT.typeName)) ||
                 (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.LIKE.typeName)) ||
                 (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.RATING.typeName)))
        {
            return VisualStyle.FEEDBACK;
        }
        else if ((propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.SEARCH_KEYWORD.typeName)) ||
                 (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.INFORMAL_TAG.typeName)))
        {
            return VisualStyle.TAG;
        }
        else if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.ACTOR.typeName))
        {
            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.USER_IDENTITY.typeName))
            {
                return VisualStyle.USER_IDENTITY;
            }
            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.ORGANIZATION.typeName))
            {
                return VisualStyle.ORGANIZATION;
            }
            else if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.TEAM.typeName))
            {
                return VisualStyle.GOVERNANCE_TEAM;
            }

            return VisualStyle.GOVERNANCE_ACTOR;
        }
        else if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.COLLECTION.typeName))
        {
            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DIGITAL_PRODUCT.typeName))
            {
                return VisualStyle.DIGITAL_PRODUCT;
            }

            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DIGITAL_PRODUCT_FAMILY.typeName))
            {
                return VisualStyle.DIGITAL_PRODUCT_FAMILY;
            }

            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.AGREEMENT.typeName))
            {
                if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DIGITAL_SUBSCRIPTION.typeName))
                {
                    return VisualStyle.DIGITAL_SUBSCRIPTION;
                }

                return VisualStyle.AGREEMENT;
            }
            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.BUSINESS_CAPABILITY.typeName))
            {
                return VisualStyle.BUSINESS_CAPABILITY;
            }
            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DATA_DICTIONARY_COLLECTION.typeName))
            {
                return VisualStyle.DATA_DICTIONARY;
            }

            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DATA_SPEC_COLLECTION.typeName))
            {
                return VisualStyle.DATA_SPEC;
            }

            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.GLOSSARY.typeName))
            {
                return VisualStyle.GLOSSARY;
            }

            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.ROOT_COLLECTION.typeName))
            {
                return VisualStyle.ROOT_COLLECTION;
            }

            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.COLLECTION_FOLDER.typeName))
            {
                return VisualStyle.COLLECTION_FOLDER;
            }

            return VisualStyle.COLLECTION;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.EXTERNAL_REFERENCE.typeName))
        {
            return VisualStyle.EXTERNAL_REFERENCE;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.HOST.typeName))
        {
            return VisualStyle.HOST;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.LOCATION.typeName))
        {
            return VisualStyle.LOCATION;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName))
        {
            return VisualStyle.GOVERNANCE_ACTION_PROCESS;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.GOVERNANCE_ACTION_TYPE.typeName))
        {
            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName))
            {
                return VisualStyle.GOVERNANCE_ACTION_PROCESS_STEP;
            }

            return VisualStyle.GOVERNANCE_ACTION;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.VALID_VALUE_DEFINITION.typeName))
        {
            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.VALID_METADATA_VALUE.typeName))
            {
                if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.TECHNOLOGY_TYPE.typeName))
                {
                    return VisualStyle.TECHNOLOGY_TYPE;
                }

                return VisualStyle.VALID_METADATA_VALUE;
            }
            else if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.REFERENCE_DATA_VALUE.typeName))
            {
                return VisualStyle.REFERENCE_DATA_VALUE;
            }
            else if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.SPECIFICATION_PROPERTY_VALUE.typeName))
            {
                return VisualStyle.SPECIFICATION_PROPERTY;
            }

            return VisualStyle.VALID_VALUE_SET;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.ASSET.typeName))
        {
            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DATA_ASSET.typeName))
            {
                if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.FILE_FOLDER.typeName))
                {
                    if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DATA_FOLDER.typeName))
                    {
                        return VisualStyle.DATA_STORE;
                    }

                    return VisualStyle.FILE_FOLDER;
                }

                if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DATA_STORE.typeName))
                {
                    if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DATA_FILE.typeName))
                    {
                        return VisualStyle.DATA_FILE;
                    }

                    return VisualStyle.DATA_STORE;
                }

                if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName))
                {
                    return VisualStyle.DEPLOYED_DB_SCHEMA;
                }

                return VisualStyle.DATA_ASSET;
            }

            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.IT_INFRASTRUCTURE.typeName))
            {
                return VisualStyle.IT_ASSET;
            }

            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.PROCESS.typeName))
            {
                if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.ACTION.typeName))
                {
                    if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.TO_DO.typeName))
                    {
                        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DATA_SHARING_REQUEST.typeName))
                        {
                            return VisualStyle.DATA_SHARING_REQUEST;
                        }
                        else
                        {
                            return VisualStyle.TO_DO;
                        }
                    }
                    if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.ENGINE_ACTION.typeName))
                    {
                        return VisualStyle.ENGINE_ACTION;
                    }
                }
                if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DEPLOYED_API.typeName))
                {
                    return VisualStyle.DEPLOYED_API;
                }
                if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DEPLOYED_CONNECTOR.typeName))
                {
                    return VisualStyle.CONNECTOR;
                }

                return VisualStyle.PROCESS;
            }

            return VisualStyle.ASSET;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.INFORMATION_SUPPLY_CHAIN.typeName))
        {
            return VisualStyle.INFORMATION_SUPPLY_CHAIN;
        }
        else if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.HOME_COLLECTION.typeName))
        {
            return VisualStyle.HOME_COLLECTION;
        }
        else if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.FOLIO_COLLECTION.typeName))
        {
            return VisualStyle.FOLIO_COLLECTION;
        }
        else if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DATA_SHARING_HUB.typeName))
        {
            return VisualStyle.DATA_HUB;
        }
        else if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.RESULTS_SET.typeName))
        {
            return VisualStyle.RESULTS_SET;
        }
        else if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.RECENT_ACCESS_COLLECTION.typeName))
        {
            return VisualStyle.RECENT_ACCESS;
        }
        else if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.WORK_ITEM_LIST_COLLECTION.typeName))
        {
            return VisualStyle.WORK_ITEM_LIST;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.SOLUTION_BLUEPRINT.typeName))
        {
            return VisualStyle.SOLUTION_BLUEPRINT;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.SOLUTION_BOUNDARY.typeName))
        {
            return VisualStyle.SOLUTION_BOUNDARY;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.ACTOR.typeName))
        {
            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.TEAM.typeName))
            {
                return VisualStyle.GOVERNANCE_TEAM;
            }

            return VisualStyle.GOVERNANCE_ACTOR;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.SOLUTION_PORT.typeName))
        {
            return VisualStyle.SOLUTION_PORT;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.SOLUTION_COMPONENT.typeName))
        {
            return VisualStyle.DEFAULT_SOLUTION_COMPONENT;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.GOVERNANCE_DEFINITION.typeName))
        {
            if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.GOVERNANCE_METRIC.typeName))
            {
                return VisualStyle.GOVERNANCE_METRIC;
            }

            return VisualStyle.GOVERNANCE_DEFINITION;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.PROJECT.typeName))
        {
            return VisualStyle.PROJECT;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DATA_STRUCTURE.typeName))
        {
            return VisualStyle.DATA_STRUCTURE;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DATA_FIELD.typeName))
        {
            return VisualStyle.DATA_FIELD;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.DATA_CLASS.typeName))
        {
            return VisualStyle.DATA_CLASS;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.GLOSSARY_TERM.typeName))
        {
            return VisualStyle.GLOSSARY_TERM;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.SCHEMA_ELEMENT.typeName))
        {
            return VisualStyle.SCHEMA_ELEMENT;
        }
        if (propertyHelper.isTypeOf(elementControlHeader, OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName))
        {
            return VisualStyle.REQUEST_FOR_ACTION;
        }


        return defaultVisualStyle;
    }


    /**
     * Use the type of the relationship to determine the shape of a linked entity.
     *
     * @param relationshipHeader header of the relationship
     * @return visual style enum
     */
    protected VisualStyle getVisualStyleForRelationship(ElementControlHeader relationshipHeader)
    {
        VisualStyle visualStyle = VisualStyle.LINKED_ELEMENT;

        if (propertyHelper.isTypeOf(relationshipHeader, OpenMetadataType.IMPLEMENTED_BY_RELATIONSHIP.typeName))
        {
            visualStyle = VisualStyle.DEFAULT_SOLUTION_COMPONENT;
        }
        else if (propertyHelper.isTypeOf(relationshipHeader, OpenMetadataType.DEPLOYED_ON_RELATIONSHIP.typeName))
        {
            visualStyle = VisualStyle.HOST;
        }
        else if ((propertyHelper.isTypeOf(relationshipHeader, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName)) ||
                (propertyHelper.isTypeOf(relationshipHeader, OpenMetadataType.PROCESS_CALL_RELATIONSHIP.typeName)) ||
                (propertyHelper.isTypeOf(relationshipHeader, OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName)) ||
                (propertyHelper.isTypeOf(relationshipHeader, OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName)))
        {
            visualStyle = VisualStyle.LINEAGE_ELEMENT;
        }

        return visualStyle;
    }


    /**
     * Map the solution component type to an appropriate visual style.
     *
     * @param solutionComponentType type of component
     * @return visual style enum
     */
    protected VisualStyle getVisualStyleForSolutionComponent(String solutionComponentType)
    {
        if (solutionComponentType != null)
        {
            for (SolutionComponentVisualStyle solutionComponentVisualStyle : SolutionComponentVisualStyle.values())
            {
                if (solutionComponentType.equals(solutionComponentVisualStyle.getSolutionComponentType().getSolutionComponentType()))
                {
                    return solutionComponentVisualStyle.getVisualStyle();
                }
            }
        }

        return VisualStyle.DEFAULT_SOLUTION_COMPONENT;
    }


    /**
     * Map the deployment status of a solution component to a visual style.  A component that is active, or has no
     * status, is assumed to be deployed and keeps the supplied style.  The promise classification is not considered
     * here - it overrides the deployment status because the component's real-world counterpart has not been delivered.
     *
     * @param deploymentStatus status of the solution component (may be null)
     * @param defaultVisualStyle style to use if the status does not call for anything special
     * @return visual style enum
     */
    protected VisualStyle getVisualStyleForDeploymentStatus(DeploymentStatus deploymentStatus,
                                                            VisualStyle      defaultVisualStyle)
    {
        if (deploymentStatus != null)
        {
            switch (deploymentStatus)
            {
                case PROPOSED, APPROVED_FOR_DEPLOYMENT ->
                {
                    return VisualStyle.PROPOSED_SOLUTION_COMPONENT;
                }
                case UNDER_DEVELOPMENT, DEVELOPMENT_COMPLETE ->
                {
                    return VisualStyle.IN_DEVELOPMENT_SOLUTION_COMPONENT;
                }
                case STANDBY ->
                {
                    return VisualStyle.STANDBY_SOLUTION_COMPONENT;
                }
                case DISABLED ->
                {
                    return VisualStyle.DISABLED_SOLUTION_COMPONENT;
                }
                case REJECTED ->
                {
                    return VisualStyle.REJECTED_SOLUTION_COMPONENT;
                }
                case FAILED ->
                {
                    return VisualStyle.FAILED_SOLUTION_COMPONENT;
                }
                default ->
                {
                    return defaultVisualStyle;
                }
            }
        }

        return defaultVisualStyle;
    }


    /**
     * Add a node for a solution component that reflects how far its implementation has progressed.
     * If the component has the Promise classification, the promise style is used because its real-world counterpart
     * has not been delivered.  Otherwise, the style is set from the deployment status.  When the status is anything
     * other than active, it is also shown in the node's label so that the status is still visible when the diagram
     * is rendered without colour.
     *
     * @param elementSummary solution component
     * @param nodeName unique name for the node - this allows the same component to appear in more than one area
     * @param defaultVisualStyle style to use for a component that is deployed
     */
    protected void appendNewSolutionComponentNode(MetadataElementSummary elementSummary,
                                                  String                 nodeName,
                                                  VisualStyle            defaultVisualStyle)
    {
        VisualStyle         visualStyle          = this.getVisualStyleForEntity(elementSummary.getElementHeader(), defaultVisualStyle);
        Map<String, String> additionalProperties = null;

        if (elementSummary.getProperties() instanceof SolutionComponentProperties solutionComponentProperties)
        {
            DeploymentStatus deploymentStatus = solutionComponentProperties.getDeploymentStatus();

            if ((deploymentStatus != null) && (deploymentStatus != DeploymentStatus.ACTIVE))
            {
                String statusName = deploymentStatus.getDisplayName();

                if ((deploymentStatus == DeploymentStatus.OTHER) && (solutionComponentProperties.getUserDefinedDeploymentStatus() != null))
                {
                    statusName = solutionComponentProperties.getUserDefinedDeploymentStatus();
                }

                additionalProperties = new HashMap<>();
                additionalProperties.put("Deployment Status", statusName);
            }

            if ((elementSummary.getElementHeader().getPromise() == null) && (elementSummary.getElementHeader().getMemento() == null))
            {
                visualStyle = this.getVisualStyleForDeploymentStatus(deploymentStatus, visualStyle);
            }
        }

        this.appendNewMermaidNode(nodeName,
                                  this.getNodeDisplayName(elementSummary),
                                  this.getTypeNameForEntity(elementSummary.getElementHeader()),
                                  additionalProperties,
                                  visualStyle);
    }


    /**
     * Convert a type name into a spaced string to allow the names to wrap nicely in a mermaid box.
     *
     * @param typeName type name
     * @return spaced type name
     */
    protected String addSpacesToTypeName(String typeName)
    {
        StringBuilder spacedName = new StringBuilder();

        if (typeName == null)
        {
            spacedName.append("<null>");
        }
        else
        {
            boolean newTypeName = true;
            for (char c : typeName.toCharArray())
            {
                if ((Character.isUpperCase(c)) && (! newTypeName))
                {
                    spacedName.append(' ');
                }

                spacedName.append(c);

                newTypeName = c == '[';
            }
        }

        return spacedName.toString();
    }


    /**
     * Convert an array into a comma separated string.
     *
     * @param labelValues array of labels
     * @return string value
     */
    public String getListLabel(List<String> labelValues)
    {
        if (labelValues != null)
        {
            StringBuilder stringBuilder = new StringBuilder();
            boolean firstValue = true;

            for (String labelValue : labelValues)
            {
                if (! firstValue)
                {
                    stringBuilder.append(",\n");
                }

                firstValue = false;
                stringBuilder.append(labelValue);
            }

            return stringBuilder.toString();
        }

        return "";
    }


    /**
     * Add a node to the graph for a metadata element summary.
     *
     * @param elementSummary entity summary
     * @param defaultVisualStyle default style to use if nothing is explicitly defined for the element's type or
     *                          classifications.
     */
    public void appendNewMermaidNode(MetadataElementSummary elementSummary,
                                     VisualStyle            defaultVisualStyle)
    {
        this.appendNewMermaidNode(elementSummary.getElementHeader().getGUID(),
                                  this.getNodeDisplayName(elementSummary),
                                  this.getTypeNameForEntity(elementSummary.getElementHeader()),
                                  elementSummary.getProperties(),
                                  this.getVisualStyleForEntity(elementSummary.getElementHeader(), defaultVisualStyle));
    }


    /**
     * Create a node in the mermaid graph.
     *
     * @param currentNodeName unique name/identifier
     * @param currentDisplayName display name
     * @param currentType type of element
     */
    public void appendMermaidNode(String        currentNodeName,
                                  String        currentDisplayName,
                                  String        currentType)
    {
        mermaidGraph.append(this.lookupNodeName(currentNodeName));
        mermaidGraph.append("(\"`*");
        mermaidGraph.append(addSpacesToTypeName(currentType));
        mermaidGraph.append("*\n");

        if (currentDisplayName != null)
        {
            mermaidGraph.append("**");
            mermaidGraph.append(removeTroublesomeCharacters(currentDisplayName.trim()));
            mermaidGraph.append("**");
        }

        mermaidGraph.append("`\")\n");
    }


    /**
     * Create a node in the mermaid graph.
     *
     * @param currentNodeName unique name/identifier
     * @param currentDisplayName display name
     * @param currentType type of element
     * @param visualStyle mermaid defined shape and colour value
     * @return whether a new node was created or not.
     */
    public boolean appendNewMermaidNode(String      currentNodeName,
                                        String      currentDisplayName,
                                        String      currentType,
                                        VisualStyle visualStyle)
    {
        return appendNewMermaidNode(currentNodeName,
                                    currentDisplayName,
                                    currentType,
                                    new OpenMetadataRootProperties(), visualStyle);
    }


    /**
     * Create a node in the mermaid graph.
     *
     * @param currentNodeName unique name/identifier
     * @param currentDisplayName display name
     * @param currentType type of element
     * @param visualStyle mermaid defined shape and colour value
     * @return whether a new node was created or not.
     */
    public boolean appendNewMermaidNode(String      currentNodeName,
                                        String      currentDisplayName,
                                        String      currentType,
                                        String      url,
                                        VisualStyle visualStyle)
    {
        ReferenceableProperties rootProperties = new ReferenceableProperties();

        rootProperties.setURL(url);

        return appendNewMermaidNode(currentNodeName,
                                    currentDisplayName,
                                    currentType,
                                    rootProperties,
                                    visualStyle);
    }



    /**
     * Create a node in the mermaid graph.
     *
     * @param currentNodeName unique name/identifier
     * @param currentDisplayName display name
     * @param currentType type of element
     * @param properties properties of the element - may be null
     * @param visualStyle mermaid defined shape and colour value
     * @return whether a new node was created or not.
     */
    public boolean appendNewMermaidNode(String                     currentNodeName,
                                        String                     currentDisplayName,
                                        String                     currentType,
                                        OpenMetadataRootProperties properties,
                                        VisualStyle                visualStyle)
    {
        if (!usedNodeNames.contains(currentNodeName))
        {
            usedNodeNames.add(currentNodeName);

            if (visualStyle != null)
            {
                nodeColours.put(this.lookupNodeName(currentNodeName), visualStyle);
            }

            mermaidGraph.append(this.lookupNodeName(currentNodeName));
            mermaidGraph.append("@{ shape: ");
            if ((visualStyle != null) && (visualStyle.getShape() != null))
            {
                mermaidGraph.append(visualStyle.getShape());
            }
            else
            {
                mermaidGraph.append("rounded");
            }
            mermaidGraph.append(", label: \"*");
            mermaidGraph.append(addSpacesToTypeName(currentType));
            mermaidGraph.append("*\n");
            if ((currentDisplayName != null) && (! currentDisplayName.isBlank()))
            {
                mermaidGraph.append("**");
                mermaidGraph.append(removeTroublesomeCharacters(currentDisplayName.trim()));
                mermaidGraph.append("**");
            }
            mermaidGraph.append("\"}\n");

            if (properties instanceof ReferenceableProperties referenceableProperties)
            {
                if (referenceableProperties.getURL() != null)
                {
                    nodeClicks.put(this.lookupNodeName(currentNodeName), referenceableProperties.getURL());
                }
            }

            return true;
        }

        return false;
    }


    /**
     * Create a node in the mermaid graph.
     *
     * @param currentNodeName unique name/identifier
     * @param currentDisplayName display name
     * @param currentType type of element
     * @param additionalProperties additional properties to add to the node
     * @param visualStyle mermaid defined shape and colour value
     * @return whether a new node was created or not.
     */
    public boolean appendNewMermaidNode(String              currentNodeName,
                                        String              currentDisplayName,
                                        String              currentType,
                                        Map<String, String> additionalProperties,
                                        VisualStyle         visualStyle)
    {
        if (!usedNodeNames.contains(currentNodeName))
        {
            usedNodeNames.add(currentNodeName);

            if (visualStyle != null)
            {
                nodeColours.put(this.lookupNodeName(currentNodeName), visualStyle);
            }

            mermaidGraph.append(this.lookupNodeName(currentNodeName));
            mermaidGraph.append("@{ shape: ");
            if ((visualStyle != null) && (visualStyle.getShape() != null))
            {
                mermaidGraph.append(visualStyle.getShape());
            }
            else
            {
                mermaidGraph.append("rounded");
            }
            mermaidGraph.append(", label: \"*");
            mermaidGraph.append(addSpacesToTypeName(currentType));
            mermaidGraph.append("*\n**");
            mermaidGraph.append(removeTroublesomeCharacters(currentDisplayName));
            mermaidGraph.append("**");

            if ((additionalProperties != null) && (! additionalProperties.isEmpty()))
            {
                for (String propertyName : additionalProperties.keySet())
                {
                    mermaidGraph.append("\n");
                    mermaidGraph.append(propertyName);
                    mermaidGraph.append(": ");
                    mermaidGraph.append(removeTroublesomeCharacters(additionalProperties.get(propertyName)));
                }
            }
            mermaidGraph.append("\"}\n");

            return true;
        }

        return false;
    }


    /**
     * If a display name has part of a URL in it (eg it is from a qualified name), Mermaid displays "unsupported link"
     * rather than the display name.  This change puts a space between the two slashes to allow the display.
     * In addition, some display names include messages that have double quotes in their content.  This removes them
     * to avoid confusing mermaid.
     * There also seems to be a problem with the new placeholder properties.
     * <br><br>
     * A backslash is replaced with the entity code #92; because node labels are markdown strings, where a
     * backslash escapes the character that follows it.  A name such as C:\data\ then escapes the closing **
     * of the bold text, and the label is shown wrongly.  A backtick ends a markdown string, so the label
     * cannot be parsed at all, and it is replaced with #96;.  Mermaid shows both entity codes as the original
     * characters, in node labels, line labels and subgraph titles alike.
     *
     * @param displayName original display name
     * @return doctored display name
     */
    protected String removeTroublesomeCharacters(String displayName)
    {
        if (displayName != null)
        {
            String quotesGone = replaceMarkdownSpecialCharacters(displayName).replaceAll("\"", "'");
            String doubleSlashGone = quotesGone.replaceAll("//", "/ /");
            String placeholderStartGone = doubleSlashGone.replaceAll("~\\{", " *");
            String placeholderEndGone =  placeholderStartGone.replaceAll("}~", "* ");
            return placeholderEndGone.replaceAll(": ", " - ");
        }

        return null;
    }


    /**
     * If a display name has part of a URL in it (eg it is from a qualified name), Mermaid displays "unsupported link"
     * rather than the display name.  This change puts a space between the two slashes to allow the display.
     * In addition, some display names include messages that have double quotes in their content.  This removes them
     * to avoid confusing mermaid.
     * There also seems to be a problem with the new placeholder properties.
     * Backslashes and backticks are left alone: a title in the front matter is shown as it is written, and
     * mermaid does not turn entity codes into characters there.
     *
     * @param displayName original display name
     * @return doctored display name
     */
    protected String removeTroublesomeTitleCharacters(String displayName)
    {
        if (displayName != null)
        {
            String quotesGone = displayName.replaceAll("\"", "'");
            return quotesGone.replaceAll(": ", " - ");
        }

        return null;
    }


    /**
     * Replace the characters that a mermaid markdown string treats specially with the entity codes that
     * mermaid displays as those characters: a backslash (#92;), which escapes the next character, and a
     * backtick (#96;), which ends the markdown string.
     *
     * @param text original text - may be null
     * @return text with the characters replaced, or null
     */
    static String replaceMarkdownSpecialCharacters(String text)
    {
        if (text != null)
        {
            return text.replace("\\", "#92;").replace("`", "#96;");
        }

        return null;
    }


    /**
     * Append a new single pixel width line to the graph.
     *
     * @param lineName unique identifier of the line - may be null
     * @param end1Id identifier of the starting end
     * @param label label for the line
     * @param end2Id identifier of the ending end
     * @param lineStyle required style of line
     */
    public void appendMermaidStyledLine(String    lineName,
                                        String    end1Id,
                                        String    label,
                                        String    end2Id,
                                        LineStyle lineStyle)
    {
        if (lineStyle != null)
        {
            switch (lineStyle)
            {
                case LONG -> appendMermaidLongLine(lineName, end1Id, label, end2Id);
                case THIN -> appendMermaidThinLine(lineName, end1Id, label, end2Id);
                case DOTTED -> appendMermaidDottedLine(lineName, end1Id, label, end2Id);
                case INVISIBLE -> appendInvisibleMermaidLine(end1Id, end2Id);
                case ANIMATED_LONG -> appendMermaidLongAnimatedLine(lineName, end1Id, label, end2Id);
                case THICK -> appendMermaidThickLine(lineName, end1Id, label, end2Id);
                default -> appendMermaidLine(lineName, end1Id, label, end2Id);
            }
        }
        else
        {
            appendMermaidLine(lineName, end1Id, label, end2Id);
        }
    }


    /**
     * Append a new single pixel width line to the graph.
     *
     * @param lineName unique identifier of the line - may be null
     * @param end1Id identifier of the starting end
     * @param label label for the line
     * @param end2Id identifier of the ending end
     */
    public void appendMermaidThinLine(String lineName,
                                      String end1Id,
                                      String label,
                                      String end2Id)
    {
        if ((lineName == null) || (! usedLinkNames.contains(lineName)))
        {
            if (lineName != null)
            {
                usedLinkNames.add(lineName);
            }

            mermaidGraph.append(this.lookupNodeName(end1Id));

            if (label != null)
            {
                mermaidGraph.append("-->|\"");
                mermaidGraph.append(removeTroublesomeCharacters(label));
                mermaidGraph.append("\"|");
            }
            else
            {
                mermaidGraph.append("-->");
            }

            mermaidGraph.append(this.lookupNodeName(end2Id));
            mermaidGraph.append("\n");
            linkCount++;
        }
    }



    /**
     * Append a new single pixel width line to the graph.
     *
     * @param lineName unique identifier of the line - may be null
     * @param end1Id identifier of the starting end
     * @param label label for the line
     * @param end2Id identifier of the ending end
     */
    public void appendMermaidLongAnimatedLine(String lineName,
                                              String end1Id,
                                              String label,
                                              String end2Id)
    {
        if ((lineName == null) || (! usedLinkNames.contains(lineName)))
        {
            if (lineName != null)
            {
                usedLinkNames.add(lineName);
            }

            mermaidGraph.append(this.lookupNodeName(end1Id));
            mermaidGraph.append(" ");

            if (lineName != null)
            {
                mermaidGraph.append(this.lookupNodeName(lineName));
                mermaidGraph.append("@");

                animatedLinkNames.add(this.lookupNodeName(lineName));
            }

            if (label != null)
            {

                mermaidGraph.append("-- \"");
                mermaidGraph.append(removeTroublesomeCharacters(label));
                mermaidGraph.append("\" ------>");
            }
            else
            {
                mermaidGraph.append("------>");
            }

            mermaidGraph.append(this.lookupNodeName(end2Id));
            mermaidGraph.append("\n");
            linkCount++;
        }
    }


    /**
     * Append a new single pixel width line to the graph.
     *
     * @param lineName unique identifier of the line - may be null
     * @param end1Id identifier of the starting end
     * @param label label for the line
     * @param end2Id identifier of the ending end
     */
    public void appendMermaidLongLine(String lineName,
                                      String end1Id,
                                      String label,
                                      String end2Id)
    {
        if ((lineName == null) || (! usedLinkNames.contains(lineName)))
        {
            if (lineName != null)
            {
                usedLinkNames.add(lineName);
            }

            mermaidGraph.append(this.lookupNodeName(end1Id));
            mermaidGraph.append(" ");

            if (label != null)
            {
                mermaidGraph.append("-- \"");
                mermaidGraph.append(removeTroublesomeCharacters(label));
                mermaidGraph.append("\" ------>");
            }
            else
            {
                mermaidGraph.append("------>");
            }

            mermaidGraph.append(this.lookupNodeName(end2Id));
            mermaidGraph.append("\n");
            linkCount++;
        }
    }


    /**
     * Append a new single pixel width line to the graph.
     *
     * @param lineName unique identifier of the line - may be null
     * @param end1Id identifier of the starting end
     * @param label label for the line
     * @param end2Id identifier of the ending end
     */
    public void appendMermaidDottedLine(String lineName,
                                        String end1Id,
                                        String label,
                                        String end2Id)
    {
        if ((lineName == null) || (! usedLinkNames.contains(lineName)))
        {
            if (lineName != null)
            {
                usedLinkNames.add(lineName);
            }

            mermaidGraph.append(this.lookupNodeName(end1Id));

            if (label != null)
            {
                mermaidGraph.append("-. \"");
                mermaidGraph.append(removeTroublesomeCharacters(label));
                mermaidGraph.append("\" .->");
            }
            else
            {
                mermaidGraph.append("-.->");
            }

            mermaidGraph.append(this.lookupNodeName(end2Id));
            mermaidGraph.append("\n");
            linkCount++;
        }
    }


    /**
     * Append a line to the graph.
     *
     * @param lineName unique identifier of the line - may be null
     * @param end1Id identifier of the starting end
     * @param label label for the line
     * @param end2Id identifier of the ending end
     */
    public void appendMermaidLine(String lineName,
                                  String end1Id,
                                  String label,
                                  String end2Id)
    {
        if ((lineName == null) || (! usedLinkNames.contains(lineName)))
        {
            if (lineName != null)
            {
                usedLinkNames.add(lineName);
            }
            mermaidGraph.append(this.lookupNodeName(end1Id));

            if (label != null)
            {
                mermaidGraph.append("==>|\"");
                mermaidGraph.append(removeTroublesomeCharacters(label));
                mermaidGraph.append("\"|");
            }
            else
            {
                mermaidGraph.append("==>");
            }

            mermaidGraph.append(this.lookupNodeName(end2Id));
            mermaidGraph.append("\n");
            linkCount++;
        }
    }


    /**
     * Append a line to the graph that is drawn wider than a normal line so that it stands out.
     * This is used, for example, to highlight the lineage relationships that belong to an information supply chain.
     *
     * @param lineName unique identifier of the line - may be null
     * @param end1Id identifier of the starting end
     * @param label label for the line
     * @param end2Id identifier of the ending end
     */
    public void appendMermaidThickLine(String lineName,
                                       String end1Id,
                                       String label,
                                       String end2Id)
    {
        int linkIndex = linkCount;

        appendMermaidLine(lineName, end1Id, label, end2Id);

        /*
         * The line is not written if its name has already been used.
         */
        if (linkCount > linkIndex)
        {
            thickLinkIndexes.add(linkIndex);
        }
    }


    /**
     * Append an invisible line to the graph.  This is used to line up descriptions etc
     *
     * @param end1Id identifier of the starting end
     * @param end2Id identifier of the ending end
     */
    public void appendInvisibleMermaidLine(String end1Id,
                                           String end2Id)
    {
        mermaidGraph.append(this.lookupNodeName(end1Id));
        mermaidGraph.append("~~~");
        mermaidGraph.append(this.lookupNodeName(end2Id));
        mermaidGraph.append("\n");
        linkCount++;
    }


    /**
     * Start a subgraph in the mermaid graph.
     *
     * @param subgraphName name of subgraph
     * @param visualStyle style of subgraph background
     */
    public void startSubgraph(String      subgraphName,
                              VisualStyle visualStyle)
    {
        startSubgraph(subgraphName, visualStyle, null);
    }


    /**
     * Start a subgraph in the mermaid graph.
     *
     * @param subgraphName name of subgraph
     * @param visualStyle style of subgraph background
     * @param direction direction of subgraph
     */
    public void startSubgraph(String      subgraphName,
                              VisualStyle visualStyle,
                              String      direction)
    {
        String subgraphId = this.lookupNodeName(subgraphName);

        mermaidGraph.append("subgraph ");
        mermaidGraph.append(subgraphId);
        mermaidGraph.append(" [");
        mermaidGraph.append(subgraphName);
        mermaidGraph.append("]\n");

        nodeColours.put(subgraphId, visualStyle);

        if (direction != null)
        {
            mermaidGraph.append("direction ");
            mermaidGraph.append(direction);
            mermaidGraph.append("\n");
        }
    }


    /**
     * Start a subgraph in the mermaid graph that represents a metadata element.  The subgraph is identified by the
     * element's unique identifier rather than its name, since different elements may have the same name.
     *
     * @param elementGUID unique identifier of the element that the subgraph represents
     * @param subgraphName name of subgraph to display
     * @param visualStyle style of subgraph
     */
    public void startElementSubgraph(String      elementGUID,
                                     String      subgraphName,
                                     VisualStyle visualStyle)
    {
        String subgraphId = this.lookupNodeName(elementGUID);

        mermaidGraph.append("subgraph ");
        mermaidGraph.append(subgraphId);
        mermaidGraph.append(" [\"");
        mermaidGraph.append(replaceMarkdownSpecialCharacters(this.removeTroublesomeTitleCharacters(subgraphName)));
        mermaidGraph.append("\"]\n");

        nodeColours.put(subgraphId, visualStyle);
    }


    /**
     * End the current subgraph.
     */
    public void endSubgraph()
    {
        mermaidGraph.append("end\n");
    }



    /**
     * Remove all the spaces from the node name along with the curly braces - found in the templates.
     *
     * @param currentNodeName qualifiedName
     * @return qualified name without spaces
     */
    String removeSpaces(String currentNodeName)
    {
        if (currentNodeName != null)
        {
            String noSpaces = currentNodeName.replaceAll("\\s+", "");
            return noSpaces.replaceAll("[\\[\\](){}]", "");
        }

        return null;
    }


    /**
     * Return the name of the node to use in the mermaid graph.
     *
     * @param guid unique identifier of element
     * @return nodeId to use in mermaid
     */
    String lookupNodeName(String guid)
    {
        String nodeId = guidToNodeIdMap.get(guid);

        if (nodeId == null)
        {
            nodeId = Integer.toString(guidToNodeIdMap.size() + 1);
            guidToNodeIdMap.put(guid, nodeId);
        }

        return nodeId;
    }


    /**
     * Extract the name of a node.
     *
     * @param metadataElementSummary description of an element
     * @return string name
     */
    protected String getNodeDisplayName(MetadataElementSummary metadataElementSummary)
    {
        String nodeDisplayName = null;

        if (metadataElementSummary.getProperties() instanceof ReferenceableProperties referenceableProperties)
        {
            nodeDisplayName = referenceableProperties.getDisplayName();

            if (nodeDisplayName == null)
            {
                nodeDisplayName = referenceableProperties.getIdentifier();
            }
            if (nodeDisplayName == null)
            {
                if (metadataElementSummary.getProperties() instanceof AssetProperties assetProperties)
                {
                    nodeDisplayName = assetProperties.getResourceName();
                }
            }
            if (nodeDisplayName == null)
            {
                if (metadataElementSummary.getProperties() instanceof ExternalIdProperties externalIdProperties)
                {
                    nodeDisplayName = externalIdProperties.getKey();
                }
            }
            if (nodeDisplayName == null)
            {
                if (metadataElementSummary.getProperties() instanceof PersonProperties personProperties)
                {
                    nodeDisplayName = personProperties.getFullName();
                }
            }
            if (nodeDisplayName == null)
            {
                if (metadataElementSummary.getProperties() instanceof UserIdentityProperties userIdentityProperties)
                {
                    nodeDisplayName = userIdentityProperties.getUserId();

                    if (nodeDisplayName == null)
                    {
                        nodeDisplayName = userIdentityProperties.getDistinguishedName();
                    }
                }
            }
            if (nodeDisplayName == null)
            {
                if (metadataElementSummary.getProperties() instanceof ExternalReferenceProperties externalReferenceProperties)
                {
                    nodeDisplayName = externalReferenceProperties.getURL();
                }
            }
            if (nodeDisplayName == null)
            {
                nodeDisplayName = referenceableProperties.getQualifiedName();
            }
        }
        else if (metadataElementSummary.getProperties() instanceof RatingProperties ratingProperties)
        {
            if (ratingProperties.getStarRating() != null)
            {
                nodeDisplayName = ratingProperties.getStarRating().getDisplayName();
            }
        }
        else if (metadataElementSummary.getProperties() instanceof SearchKeywordProperties searchKeywordProperties)
        {
            nodeDisplayName = searchKeywordProperties.getDisplayName();
        }
        else if (metadataElementSummary.getProperties() instanceof TranslationDetailProperties translationDetailProperties)
        {
            nodeDisplayName = translationDetailProperties.getLanguage();
        }
        else if (metadataElementSummary.getProperties() instanceof LikeProperties likeProperties)
        {
            if (likeProperties.getEmoji() != null)
            {
                nodeDisplayName = metadataElementSummary.getElementHeader().getVersions().getCreatedBy() + " ( " + likeProperties.getEmoji() + " )";
            }
            else
            {
                nodeDisplayName = metadataElementSummary.getElementHeader().getVersions().getCreatedBy();
            }
        }

        if (nodeDisplayName == null)
        {
            nodeDisplayName = metadataElementSummary.getElementHeader().getGUID();
        }

        return nodeDisplayName;
    }


    /**
     * Extract the name of a node.
     *
     * @param openMetadataRootElement description of an element
     * @return string name
     */
    protected String getNodeDisplayName(OpenMetadataRootElement openMetadataRootElement)
    {
        return this.getNodeDisplayName(openMetadataRootElement.getElementHeader(), openMetadataRootElement.getProperties());
    }


    /**
     * Extract the name of a node.
     *
     * @param elementHeader element header
     * @param properties description of an element
     * @return string name
     */
    protected String getNodeDisplayName(ElementHeader              elementHeader,
                                        OpenMetadataRootProperties properties)
    {
        Object nodeDisplayName = null;

        if (properties instanceof ReferenceableProperties referenceableProperties)
        {
            nodeDisplayName = referenceableProperties.getDisplayName();

            if (nodeDisplayName == null)
            {
                nodeDisplayName = referenceableProperties.getIdentifier();
            }
            if (nodeDisplayName == null)
            {
                if (properties instanceof AssetProperties assetProperties)
                {
                    nodeDisplayName = assetProperties.getResourceName();
                }
                else if (properties instanceof ActorProperties)
                {
                    if (properties instanceof UserIdentityProperties userIdentityProperties)
                    {
                        nodeDisplayName = userIdentityProperties.getUserId();

                        if (nodeDisplayName == null)
                        {
                            nodeDisplayName = userIdentityProperties.getDistinguishedName();
                        }
                    }
                    else if (properties instanceof ActorProfileProperties)
                    {
                        if (properties instanceof PersonProperties personProperties)
                        {
                            nodeDisplayName = personProperties.getFullName();
                        }
                    }
                }
                else if (properties instanceof ContributionRecordProperties contributionRecordProperties)
                {
                    nodeDisplayName = "karma points: " + OpenMetadataProperty.KARMA_POINTS.longValueOrDefault(contributionRecordProperties.getKarmaPoints());
                }
                else if (properties instanceof ExternalReferenceProperties externalReferenceProperties)
                {
                    nodeDisplayName = externalReferenceProperties.getURL();
                }
                else if (properties instanceof ExternalIdProperties externalIdentifierProperties)
                {
                    nodeDisplayName = externalIdentifierProperties.getKey();
                }
            }

            if (nodeDisplayName == null)
            {
                nodeDisplayName = referenceableProperties.getQualifiedName();
            }
        }
        else if (properties != null)
        {
            nodeDisplayName = properties.getExtendedProperties().get(OpenMetadataProperty.DISPLAY_NAME.name);

            if (nodeDisplayName == null)
            {
                nodeDisplayName = properties.getExtendedProperties().get(OpenMetadataProperty.RESOURCE_NAME.name);
            }
            if (nodeDisplayName == null)
            {
                nodeDisplayName = properties.getExtendedProperties().get(OpenMetadataProperty.FULL_NAME.name);
            }
            if (nodeDisplayName == null)
            {
                nodeDisplayName = properties.getExtendedProperties().get(OpenMetadataProperty.USER_ID.name);
            }
            if (nodeDisplayName == null)
            {
                nodeDisplayName = properties.getExtendedProperties().get(OpenMetadataProperty.DISTINGUISHED_NAME.name);
            }
            if (nodeDisplayName == null)
            {
                nodeDisplayName = properties.getExtendedProperties().get(OpenMetadataProperty.IDENTIFIER.name);
            }
            if (nodeDisplayName == null)
            {
                nodeDisplayName = properties.getExtendedProperties().get(OpenMetadataProperty.ANNOTATION_TYPE.name);
            }
            if (nodeDisplayName == null)
            {
                nodeDisplayName = properties.getExtendedProperties().get(OpenMetadataProperty.URL.name);
            }
            if (nodeDisplayName == null)
            {
                nodeDisplayName = properties.getExtendedProperties().get(OpenMetadataProperty.QUALIFIED_NAME.name);
            }
        }

        if (nodeDisplayName == null)
        {
            if ((elementHeader.getType().getTypeName().equals(OpenMetadataType.LIKE.typeName)) ||
                (elementHeader.getType().getTypeName().equals(OpenMetadataType.REVIEW.typeName)))
            {
                nodeDisplayName = elementHeader.getVersions().getCreatedBy();
            }
            else
            {
                nodeDisplayName = elementHeader.getGUID();
            }
        }

        return nodeDisplayName.toString();
    }


    /**
     * Restrict the relationships drawn by addRelatedElementSummary/addRelatedElementSummaries according to
     * the purpose declared for their relationship type.
     *
     * @param rootRelationshipPurposes purposes allowed for relationships attached to a root element (null for any)
     * @param excludedRelationshipPurposes purposes never drawn at any depth (null for none)
     */
    protected void setRelationshipPurposeFilter(Set<OpenMetadataRelationshipPurpose> rootRelationshipPurposes,
                                                Set<OpenMetadataRelationshipPurpose> excludedRelationshipPurposes)
    {
        this.rootRelationshipPurposes     = rootRelationshipPurposes;
        this.excludedRelationshipPurposes = excludedRelationshipPurposes;
    }


    /**
     * Return the purpose declared for a relationship type.  If the type itself has no declared purpose
     * (for example, it comes from an extension archive), the purpose of its nearest super type is used.
     *
     * @param relationshipType type of the relationship
     * @return purpose or null if none is known
     */
    public static OpenMetadataRelationshipPurpose getRelationshipPurpose(ElementType relationshipType)
    {
        if (relationshipType != null)
        {
            OpenMetadataRelationshipPurpose purpose = relationshipPurposes.get(relationshipType.getTypeName());

            if ((purpose == null) && (relationshipType.getSuperTypeNames() != null))
            {
                for (String superTypeName : relationshipType.getSuperTypeNames())
                {
                    purpose = relationshipPurposes.get(superTypeName);

                    if (purpose != null)
                    {
                        break;
                    }
                }
            }

            return purpose;
        }

        return null;
    }


    /**
     * Should this related element be drawn, given the relationship purpose filter and the current depth?
     *
     * @param relatedMetadataElement related element
     * @return boolean
     */
    protected boolean isRelationshipShown(RelatedMetadataElementSummary relatedMetadataElement)
    {
        if ((excludedRelationshipPurposes == null) && (rootRelationshipPurposes == null))
        {
            return true;
        }

        OpenMetadataRelationshipPurpose purpose = null;

        if ((relatedMetadataElement != null) && (relatedMetadataElement.getRelationshipHeader() != null))
        {
            purpose = getRelationshipPurpose(relatedMetadataElement.getRelationshipHeader().getType());
        }

        if ((excludedRelationshipPurposes != null) && (purpose != null) && (excludedRelationshipPurposes.contains(purpose)))
        {
            return false;
        }

        if ((relatedElementDepth == 0) && (rootRelationshipPurposes != null))
        {
            return (purpose != null) && (rootRelationshipPurposes.contains(purpose));
        }

        return true;
    }


    /**
     * Return the related elements that pass the relationship purpose filter.
     *
     * @param relatedMetadataElements list of related elements (may be null)
     * @return filtered list (null if the input is null)
     */
    private List<RelatedMetadataElementSummary> filterByRelationshipPurpose(List<RelatedMetadataElementSummary> relatedMetadataElements)
    {
        if ((relatedMetadataElements == null) || ((excludedRelationshipPurposes == null) && (rootRelationshipPurposes == null)))
        {
            return relatedMetadataElements;
        }

        List<RelatedMetadataElementSummary> results = new ArrayList<>();

        for (RelatedMetadataElementSummary relatedMetadataElement : relatedMetadataElements)
        {
            if ((relatedMetadataElement != null) && (isRelationshipShown(relatedMetadataElement)))
            {
                results.add(relatedMetadataElement);
            }
        }

        return results;
    }


    /**
     * Link the related element into the graph.
     *
     * @param relatedMetadataElement related element (if null, nothing is added to the graph)
     * @param visualStyle visual style for new nodes
     * @param lineStyle visual style of lines
     */
    public void addRelatedNodeSummary(RelatedMetadataNodeSummary relatedMetadataElement,
                                      VisualStyle                visualStyle,
                                      LineStyle                  lineStyle)
    {
        if (relatedMetadataElement != null)
        {
            addRelatedElementSummary(relatedMetadataElement, null, visualStyle, relatedMetadataElement.getStartingElementGUID(), lineStyle);
        }
    }


    /**
     * Link the list of related elements into the graph.
     *
     * @param relatedMetadataElements list of related element (if null, nothing is added to the graph)
     * @param visualStyle visual style for new nodes
     * @param startingEndId identity of the starting node
     */
    public void addRelatedElementSummaries(List<RelatedMetadataElementSummary> relatedMetadataElements,
                                           VisualStyle                         visualStyle,
                                           String                              startingEndId)
    {
        addRelatedElementSummaries(relatedMetadataElements, visualStyle, startingEndId, LineStyle.NORMAL);
    }


    /**
     * Link the list of related elements into the graph.
     *
     * @param unfilteredRelatedMetadataElements list of related elements before the relationship purpose filter is applied (if null, nothing is added to the graph)
     * @param visualStyle visual style for new nodes
     * @param startingEndId identity of the starting node
     * @param lineStyle type of line - null is for no line
     */
    public void addRelatedElementSummaries(List<RelatedMetadataElementSummary> unfilteredRelatedMetadataElements,
                                           VisualStyle                         visualStyle,
                                           String                              startingEndId,
                                           LineStyle                           lineStyle)
    {
        List<RelatedMetadataElementSummary> relatedMetadataElements = filterByRelationshipPurpose(unfilteredRelatedMetadataElements);

        if (relatedMetadataElements != null)
        {
            int nodeCount=0;

            for (RelatedMetadataElementSummary relatedMetadataElement : relatedMetadataElements)
            {
                if (relatedMetadataElement != null)
                {
                    /*
                     * If we have more than maxNodeCount related elements, create a "more" node to represent the rest.
                     * This helps to prevent the mermaid graph from being overwhelmed with too much detail.
                     */
                    if (nodeCount >= maxNodeCount)
                    {
                        String moreNodeId = UUID.randomUUID().toString();
                        appendNewMermaidNode(moreNodeId,
                                             " ... plus " + (relatedMetadataElements.size() - nodeCount) + " Items",
                                             relatedMetadataElement.getRelationshipHeader().getType().getTypeName(),
                                             VisualStyle.MORE_ELEMENTS);
                        if (relatedMetadataElement.getRelatedElementAtEnd1())
                        {
                            appendMermaidDottedLine(null, moreNodeId, null, startingEndId);
                        }
                        else
                        {
                            appendMermaidDottedLine(null, startingEndId, null, moreNodeId);
                        }
                        break;
                    }
                    addRelatedElementSummary(relatedMetadataElement, null, visualStyle, startingEndId, lineStyle);
                    nodeCount++;
                }
            }
        }
    }


    /**
     * Link the list of related elements into the graph.
     *
     * @param unfilteredRelatedMetadataElements list of related elements before the relationship purpose filter is applied (if null, nothing is added to the graph)
     * @param relatedElementTypeName type nam of element to add the the graph
     * @param visualStyle visual style for new nodes
     * @param startingEndId identity of the starting node
     * @param lineStyle type of line - null is for no line
     */
    public void addRelatedElementSummaries(List<RelatedMetadataElementSummary> unfilteredRelatedMetadataElements,
                                           String                              relatedElementTypeName,
                                           VisualStyle                         visualStyle,
                                           String                              startingEndId,
                                           LineStyle                           lineStyle)
    {
        List<RelatedMetadataElementSummary> relatedMetadataElements = filterByRelationshipPurpose(unfilteredRelatedMetadataElements);

        if (relatedMetadataElements != null)
        {
            int nodeCount=0;

            for (RelatedMetadataElementSummary relatedMetadataElement : relatedMetadataElements)
            {
                if ((relatedMetadataElement != null) && ((relatedElementTypeName == null) || (propertyHelper.isTypeOf(relatedMetadataElement.getRelatedElement().getElementHeader(), relatedElementTypeName))))
                {
                    /*
                     * If we have more than maxNodeCount related elements, create a "more" node to represent the rest.
                     * This helps to prevent the mermaid graph from being overwhelmed with too much detail.
                     */
                    if (nodeCount >= maxNodeCount)
                    {
                        String moreNodeId = UUID.randomUUID().toString();
                        appendNewMermaidNode(moreNodeId,
                                             " ... plus " + (relatedMetadataElements.size() - nodeCount) + " Items",
                                             relatedMetadataElement.getRelationshipHeader().getType().getTypeName(),
                                             VisualStyle.MORE_ELEMENTS);
                        if (relatedMetadataElement.getRelatedElementAtEnd1())
                        {
                            appendMermaidDottedLine(null, moreNodeId, null, startingEndId);
                        }
                        else
                        {
                            appendMermaidDottedLine(null, startingEndId, null, moreNodeId);
                        }
                        break;
                    }
                    addRelatedElementSummary(relatedMetadataElement, relatedElementTypeName, visualStyle, startingEndId, lineStyle);
                    nodeCount++;
                }
            }
        }
    }


    /**
     * Link the list of related elements into the graph.
     *
     * @param unfilteredRelatedMetadataElements list of related elements before the relationship purpose filter is applied (if null, nothing is added to the graph)
     * @param relatedElementTypeName type nam of element to add the the graph
     * @param visualStyle visual style for new nodes
     * @param startingEndId identity of the starting node
     */
    public void addUnlinkedRelatedElementSummaries(List<RelatedMetadataElementSummary> unfilteredRelatedMetadataElements,
                                                   String                              relatedElementTypeName,
                                                   VisualStyle                         visualStyle,
                                                   String                              startingEndId)
    {
        List<RelatedMetadataElementSummary> relatedMetadataElements = filterByRelationshipPurpose(unfilteredRelatedMetadataElements);

        if (relatedMetadataElements != null)
        {
            int nodeCount=0;

            for (RelatedMetadataElementSummary relatedMetadataElement : relatedMetadataElements)
            {
                if ((relatedMetadataElement != null) && (propertyHelper.isTypeOf(relatedMetadataElement.getRelatedElement().getElementHeader(), relatedElementTypeName)))
                {
                    /*
                     * If we have more than maxNodeCount related elements, create a "more" node to represent the rest.
                     * This helps to prevent the mermaid graph from being overwhelmed with too much detail.
                     */
                    if (nodeCount >= maxNodeCount)
                    {
                        String moreNodeId = UUID.randomUUID().toString();
                        appendNewMermaidNode(moreNodeId,
                                             " ... plus " + (relatedMetadataElements.size() - nodeCount) + " Items",
                                             relatedMetadataElement.getRelationshipHeader().getType().getTypeName(),
                                             VisualStyle.MORE_ELEMENTS);
                        if (relatedMetadataElement.getRelatedElementAtEnd1())
                        {
                            appendMermaidDottedLine(null, moreNodeId, null, startingEndId);
                        }
                        else
                        {
                            appendMermaidDottedLine(null, startingEndId, null, moreNodeId);
                        }
                        break;
                    }

                    appendNewMermaidNode(relatedMetadataElement.getRelatedElement(), visualStyle);
                    nodeCount++;
                }
            }
        }
    }


    /**
     * Link the related element into the graph.
     *
     * @param relatedMetadataElement related element (if null, nothing is added to the graph)
     * @param relatedElementTypeName type nam of element to add the the graph
     * @param visualStyle visual style for new nodes
     * @param startingEndId identity of the starting node
     * @param lineStyle type of line
     */
    public void addRelatedElementSummary(RelatedMetadataElementSummary relatedMetadataElement,
                                         String                        relatedElementTypeName,
                                         VisualStyle                   visualStyle,
                                         String                        startingEndId,
                                         LineStyle                     lineStyle)
    {
        if ((relatedMetadataElement != null) && (isRelationshipShown(relatedMetadataElement)))
        {
            appendNewMermaidNode(relatedMetadataElement.getRelatedElement(), this.getVisualStyleForClassifications(relatedMetadataElement.getRelatedElement().getElementHeader(), visualStyle));

            String label = this.getRelationshipLabel(relatedMetadataElement);

            if (label == null)
            {
                label = this.addSpacesToTypeName(relatedMetadataElement.getRelationshipHeader().getType().getTypeName());
            }
            else
            {
                label = label + " [" + this.addSpacesToTypeName(relatedMetadataElement.getRelationshipHeader().getType().getTypeName()) + "]";
            }

            if (relatedMetadataElement.getRelatedElementAtEnd1())
            {
                appendMermaidStyledLine(relatedMetadataElement.getRelationshipHeader().getGUID(),
                                        relatedMetadataElement.getRelatedElement().getElementHeader().getGUID(),
                                        label,
                                        startingEndId,
                                        lineStyle);
            }
            else
            {
                appendMermaidStyledLine(relatedMetadataElement.getRelationshipHeader().getGUID(),
                                        startingEndId,
                                        label,
                                        relatedMetadataElement.getRelatedElement().getElementHeader().getGUID(),
                                        lineStyle);
            }

            if (relatedMetadataElement instanceof RelatedMetadataHierarchySummary relatedMetadataHierarchySummary)
            {
                relatedElementDepth++;

                try
                {
                    this.addRelatedElementSummaries(relatedMetadataHierarchySummary.getNestedElements(),
                                                    relatedElementTypeName,
                                                    visualStyle,
                                                    relatedMetadataHierarchySummary.getRelatedElement().getElementHeader().getGUID(),
                                                    lineStyle);

                    this.addRelatedElementSummaries(relatedMetadataHierarchySummary.getSideLinks(),
                                                    relatedElementTypeName,
                                                    visualStyle,
                                                    relatedMetadataHierarchySummary.getRelatedElement().getElementHeader().getGUID(),
                                                    lineStyle);
                }
                finally
                {
                    relatedElementDepth--;
                }
            }
        }
    }


    /**
     * Extract a label value from the relationship properties using specific properties that describe
     * the relationship in context.
     *
     * @param relatedMetadataElement relationship
     * @return label or null
     */
    String getRelationshipLabel(RelatedMetadataElementSummary relatedMetadataElement)
    {
        String label = null;

        if (relatedMetadataElement.getRelationshipProperties() instanceof LabeledRelationshipProperties labeledRelationshipProperties)
        {
            label = labeledRelationshipProperties.getLabel();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof RoledRelationshipProperties roledRelationshipProperties)
        {
            label = roledRelationshipProperties.getRole();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof PartOfRelationshipProperties partOfRelationshipProperties)
        {
            label = this.getCardinalityLabel(OpenMetadataProperty.POSITION.intValueOrDefault(partOfRelationshipProperties.getPosition()),
                                             OpenMetadataProperty.MIN_CARDINALITY.intValueOrDefault(partOfRelationshipProperties.getMinCardinality()),
                                             OpenMetadataProperty.MAX_CARDINALITY.intValueOrDefault(partOfRelationshipProperties.getMaxCardinality()));
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof ActionTargetProperties actionTargetProperties)
        {
            label = actionTargetProperties.getActionTargetName();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof AgreementActorProperties agreementActorProperties)
        {
            label = agreementActorProperties.getAgreementPartyName();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof AgreementItemProperties agreementItemProperties)
        {
            label = agreementItemProperties.getAgreementItemId();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof AssignmentScopeProperties assignmentScopeProperties)
        {
            label = assignmentScopeProperties.getAssignmentType();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof AssociatedSecurityListProperties associatedSecurityListProperties)
        {
            label = associatedSecurityListProperties.getOperationName();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof CatalogTargetProperties catalogTargetProperties)
        {
            label = catalogTargetProperties.getCatalogTargetName();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof CollectionMembershipProperties collectionMembershipProperties)
        {
            label = collectionMembershipProperties.getMembershipType();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof EmbeddedConnectionProperties embeddedConnectionProperties)
        {
            label = embeddedConnectionProperties.getDisplayName();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof RequestForActionTargetProperties requestForActionTargetProperties)
        {
            label = requestForActionTargetProperties.getActionTargetName();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof ResourceListProperties resourceListProperties)
        {
            label = resourceListProperties.getResourceUse();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof SpecificationPropertyAssignmentProperties specificationPropertyAssignmentProperties)
        {
            label = specificationPropertyAssignmentProperties.getPropertyName();
        }
        else if (relatedMetadataElement.getRelationshipProperties() instanceof TargetForGovernanceActionProperties targetForGovernanceActionProperties)
        {
            label = targetForGovernanceActionProperties.getActionTargetName();
        }

        return label;
    }


    /**
     * Take the position, minCardinality, and maxCardinality attributes and turn them into a label.
     *
     * @param position position attribute
     * @param minCardinality minCardinality attribute
     * @param maxCardinality maxCardinality attribute
     * @return label
     */
    protected String getCardinalityLabel(int position,
                                         int minCardinality,
                                         int maxCardinality)
    {
        StringBuilder stringBuilder = new StringBuilder();

        stringBuilder.append("[");
        stringBuilder.append(position);
        stringBuilder.append("] ");

        if (minCardinality < 0)
        {
            stringBuilder.append("*");
        }
        else
        {
            stringBuilder.append(minCardinality);
        }

        stringBuilder.append("..");

        if (maxCardinality < 0)
        {
            stringBuilder.append("*");
        }
        else
        {
            stringBuilder.append(maxCardinality);
        }

        return stringBuilder.toString();
    }


    /**
     * This is used for creating solution blueprint or solution component internal graphs.  It adds
     * the list of nodes passed in as parameters and then adds the relationships between them, ignoring everything else.
     *
     * @param requiredSolutionComponents list of nodes
     * @param addAllActors should any additional actors be added to the graph (true for SolutionComponent, false for solution blueprint.
     */
    public void addSolutionComponentListToGraph(List<RelatedMetadataElementSummary> requiredSolutionComponents,
                                                boolean                             addAllActors)
    {
        List<String>                        solutionLinkingWireGUIDs = new ArrayList<>();
        List<String>                        validNodeGUIDs           = new ArrayList<>();
        List<RelatedMetadataElementSummary> solutionComponents       = new ArrayList<>();

        /*
         * The solution components displayed are the ones directly linked to the blueprint, or to a
         * solution boundary nested in it. Build a list of valid guids.  Later processing will hunt around
         * for links to tie them together.
         */
        this.addSolutionComponentNodesToGraph(requiredSolutionComponents, validNodeGUIDs, solutionComponents, new ArrayList<>());

        /*
         * Build out the relationships between the components in the graph.
         * Also add the actors.
         */
        for (RelatedMetadataElementSummary node : solutionComponents)
        {
            this.addSolutionComponentLinksToGraph(node,
                                                  solutionLinkingWireGUIDs,
                                                  validNodeGUIDs,
                                                  addAllActors);
        }
    }


    /**
     * Add the nodes for a list of solution components and actors.  If the list includes a solution boundary,
     * it is shown as a subgraph with its members inside.  Solution boundaries may be nested.
     *
     * @param members list of members of the blueprint, solution boundary or solution component
     * @param validNodeGUIDs the unique identifiers of the nodes that have been added to the graph
     * @param solutionComponents the solution components that have been added to the graph
     * @param solutionBoundaryGUIDs the unique identifiers of the solution boundaries that have been added to the graph
     */
    private void addSolutionComponentNodesToGraph(List<RelatedMetadataElementSummary> members,
                                                  List<String>                        validNodeGUIDs,
                                                  List<RelatedMetadataElementSummary> solutionComponents,
                                                  List<String>                        solutionBoundaryGUIDs)
    {
        if (members != null)
        {
            /*
             * The solution boundaries are processed first so that an element that is a member of both a
             * solution boundary and its parent is displayed inside the solution boundary.
             */
            for (RelatedMetadataElementSummary node : members)
            {
                if ((node != null) && (propertyHelper.isTypeOf(node.getRelatedElement().getElementHeader(), OpenMetadataType.SOLUTION_BOUNDARY.typeName)))
                {
                    String solutionBoundaryGUID = node.getRelatedElement().getElementHeader().getGUID();

                    if (! solutionBoundaryGUIDs.contains(solutionBoundaryGUID))
                    {
                        solutionBoundaryGUIDs.add(solutionBoundaryGUID);

                        this.startElementSubgraph(solutionBoundaryGUID,
                                                  getNodeDisplayName(node.getRelatedElement()),
                                                  VisualStyle.SOLUTION_BOUNDARY_GRAPH);

                        if (node instanceof RelatedMetadataHierarchySummary solutionBoundary)
                        {
                            this.addSolutionComponentNodesToGraph(solutionBoundary.getNestedElements(),
                                                                  validNodeGUIDs,
                                                                  solutionComponents,
                                                                  solutionBoundaryGUIDs);
                        }

                        this.endSubgraph();
                    }
                }
            }

            for (RelatedMetadataElementSummary node : members)
            {
                if ((node != null) && ((propertyHelper.isTypeOf(node.getRelatedElement().getElementHeader(), OpenMetadataType.SOLUTION_COMPONENT.typeName)) ||
                                       (propertyHelper.isTypeOf(node.getRelatedElement().getElementHeader(), OpenMetadataType.ACTOR.typeName))))
                {
                    validNodeGUIDs.add(node.getRelatedElement().getElementHeader().getGUID());

                    if (propertyHelper.isTypeOf(node.getRelatedElement().getElementHeader(), OpenMetadataType.SOLUTION_COMPONENT.typeName))
                    {
                        solutionComponents.add(node);
                    }

                    if (node.getRelatedElement().getProperties() instanceof SolutionComponentProperties solutionComponentProperties)
                    {
                        appendNewMermaidNode(node.getRelatedElement().getElementHeader().getGUID(),
                                             getNodeDisplayName(node.getRelatedElement()),
                                             node.getRelatedElement().getElementHeader().getType().getTypeName(),
                                             node.getRelatedElement().getProperties(),
                                             getVisualStyleForClassifications(node.getRelatedElement().getElementHeader(),
                                                                              this.getVisualStyleForSolutionComponent(solutionComponentProperties.getSolutionComponentType())));
                    }
                    else
                    {
                        appendNewMermaidNode(node.getRelatedElement().getElementHeader().getGUID(),
                                             getNodeDisplayName(node.getRelatedElement()),
                                             node.getRelatedElement().getElementHeader().getType().getTypeName(),
                                             node.getRelatedElement().getProperties(),
                                             getVisualStyleForClassifications(node.getRelatedElement().getElementHeader(),
                                                                              this.getVisualStyleForEntity(node.getRelatedElement().getElementHeader(), VisualStyle.GOVERNED_ELEMENT)));
                    }
                }
            }
        }
    }


    /**
     * Link a solution component in the graph.

     * @param solutionComponentElement element to process
     * @param solutionLinkingWireGUIDs list of solution wires already defined
     * @param validNodeGUIDs list of solution component nodes that ate allowed in the blueprint
     * @param addAllActors should any additional actors be added to the graph (true for SolutionComponent, false for solution blueprint.
     */
    public void addSolutionComponentLinksToGraph(RelatedMetadataElementSummary solutionComponentElement,
                                                 List<String>                  solutionLinkingWireGUIDs,
                                                 List<String>                  validNodeGUIDs,
                                                 boolean                       addAllActors)

    {
        if (solutionComponentElement != null)
        {
            if (solutionComponentElement instanceof RelatedMetadataHierarchySummary relatedMetadataHierarchySummary)
            {
                if (relatedMetadataHierarchySummary.getSideLinks() != null)
                {
                    for (RelatedMetadataElementSummary line : relatedMetadataHierarchySummary.getSideLinks())
                    {
                        if ((line != null) &&
                                (! solutionLinkingWireGUIDs.contains(line.getRelationshipHeader().getGUID())))
                        {
                            String relatedComponentDisplayName = getNodeDisplayName(line.getRelatedElement());

                            /*
                             * Only actors can be added to the graph at this point.
                             */
                            if ((addAllActors) && (propertyHelper.isTypeOf(line.getRelatedElement().getElementHeader(), OpenMetadataType.ACTOR.typeName)))
                            {
                                appendNewMermaidNode(line.getRelatedElement().getElementHeader().getGUID(),
                                                     relatedComponentDisplayName,
                                                     line.getRelatedElement().getElementHeader().getType().getTypeName(),
                                                     line.getRelatedElement().getProperties(),
                                                     getVisualStyleForClassifications(line.getRelationshipHeader(), VisualStyle.GOVERNANCE_ACTOR));
                                validNodeGUIDs.add(line.getRelatedElement().getElementHeader().getGUID());
                            }

                            if (validNodeGUIDs.contains(line.getRelatedElement().getElementHeader().getGUID()))
                            {
                                List<String> labelList = new ArrayList<>();

                                String label = this.getRelationshipLabel(line);

                                if (label != null)
                                {
                                    labelList.add(label);
                                    labelList.add("[" + this.addSpacesToTypeName(line.getRelationshipHeader().getType().getTypeName()) + "]");
                                }
                                else
                                {
                                    labelList.add(this.addSpacesToTypeName(line.getRelationshipHeader().getType().getTypeName()));
                                }

                                if (line.getRelatedElementAtEnd1())
                                {
                                    this.appendMermaidLine(line.getRelationshipHeader().getGUID(),
                                                           line.getRelatedElement().getElementHeader().getGUID(),
                                                           this.getListLabel(labelList),
                                                           solutionComponentElement.getRelatedElement().getElementHeader().getGUID());
                                }
                                else
                                {
                                    this.appendMermaidLine(line.getRelationshipHeader().getGUID(),
                                                           solutionComponentElement.getRelatedElement().getElementHeader().getGUID(),
                                                           this.getListLabel(labelList),
                                                           line.getRelatedElement().getElementHeader().getGUID());
                                }

                                solutionLinkingWireGUIDs.add(line.getRelationshipHeader().getGUID());
                            }
                        }
                    }
                }
            }
        }
    }


    /**
     * Add styling for nodes as requested.  These go at the end of the graph.
     */
    protected void addStyles(Map<String, VisualStyle> nodeColours)
    {
        if (! nodeColours.isEmpty())
        {
            for (String nodeId : nodeColours.keySet())
            {
                boolean isFirst = true;

                VisualStyle visualStyle = nodeColours.get(nodeId);

                if (visualStyle.getTextColour() != null || visualStyle.getFillColour() != null || visualStyle.getLineColour() != null)
                {
                    mermaidGraph.append("style ");
                    mermaidGraph.append(nodeId);

                    if (visualStyle.getTextColour() != null)
                    {
                        mermaidGraph.append(" color:");
                        mermaidGraph.append(visualStyle.getTextColour());

                        isFirst = false;
                    }

                    if (visualStyle.getFillColour() != null)
                    {
                        if (isFirst)
                        {
                            isFirst = false;
                        }
                        else
                        {
                            mermaidGraph.append(",");
                        }

                        mermaidGraph.append(" fill:");
                        mermaidGraph.append(visualStyle.getFillColour());
                    }

                    if (visualStyle.getLineColour() != null)
                    {
                        if (! isFirst)
                        {
                            mermaidGraph.append(",");
                        }

                        mermaidGraph.append(" stroke:");
                        mermaidGraph.append(visualStyle.getLineColour());
                    }

                    mermaidGraph.append("\n");
                }
            }
        }
    }



    /**
     * Add styling for nodes as requested.  These go at the end of the graph.
     */
    protected void addClicks(Map<String, String> nodeClicks)
    {
        if (! nodeClicks.isEmpty())
        {
            for (String nodeId : nodeClicks.keySet())
            {
                String url = nodeClicks.get(nodeId);

                if (url != null)
                {
                    mermaidGraph.append("click ");
                    mermaidGraph.append(nodeId);
                    mermaidGraph.append(" \"");
                    mermaidGraph.append(url);
                    mermaidGraph.append("\" \"Click for more documentation\" _blank\n");
                }
            }
        }
    }



    /**
     * Widen the links that should stand out.  The links are identified by their position in the graph
     * (rather than by edge ids) so that the graph still renders with mermaid versions that do not support edge ids.
     */
    private void addThickLinkStyles()
    {
        if (! thickLinkIndexes.isEmpty())
        {
            StringJoiner linkIndexes = new StringJoiner(",");

            for (Integer linkIndex : thickLinkIndexes)
            {
                linkIndexes.add(linkIndex.toString());
            }

            mermaidGraph.append("linkStyle ");
            mermaidGraph.append(linkIndexes);
            mermaidGraph.append(" stroke-width:6px\n");
        }
    }


    /**
     * Add the names of links that should be animated
     */
    private void addAnimation()
    {
        for (String lineName : animatedLinkNames)
        {
            mermaidGraph.append(lineName);
            mermaidGraph.append("@{ animation: fast }");
            mermaidGraph.append("\n");
        }
    }



    /**
     * Clear the graph
     */
    protected void clearGraph()
    {
        mermaidGraph = null;
    }


    /**
     * Add anchors, any style requests and return the built mermaid graph.
     *
     * @param allAnchors should all anchors be added - or just those to known nodes?
     * @return string markdown
     */
    public String getMermaidGraph(boolean allAnchors)
    {
        if (mermaidGraph == null)
        {
            return null;
        }

        /*
         * Do not output a single node
         */
        if (usedNodeNames.size() < 2)
        {
            return null;
        }

        addAnchorLinks(allAnchors);

        return this.getMermaidGraph();
    }


    /**
     * Add any style requests and return the built mermaid graph.
     *
     * @return string markdown
     */
    public String getMermaidGraph()
    {
        if (mermaidGraph == null)
        {
            return null;
        }

        if (usedNodeNames.size() < 2)
        {
            return null;
        }

        addStyles(nodeColours);
        addClicks(nodeClicks);
        addAnimation();
        addThickLinkStyles();

        return mermaidGraph.toString();
    }
}
