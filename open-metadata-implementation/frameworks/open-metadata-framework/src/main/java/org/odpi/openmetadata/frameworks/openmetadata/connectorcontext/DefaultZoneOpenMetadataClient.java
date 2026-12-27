/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.connectorcontext;

import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.translations.TranslationDetailProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.SpecificationProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.*;

/**
 * DefaultZoneOpenMetadataClient wraps the open metadata client used by a connector's context.  It places the
 * elements that the connector creates in the connector's default zones.  The default zones come from the
 * engine action that started a governance service, or from the catalog target that an integration connector
 * is working on.
 * <br><br>
 * The zones are added to the ZoneMembership classification in the create request's initial classifications
 * (or the replacement classifications of a request to create from a template).  Zones that the caller has
 * already set in the ZoneMembership classification are kept, and the default zones are folded in.
 * <br><br>
 * Every element created through this client is given the zones, whether it is an anchor or is anchored to
 * another element.  An anchored element with a ZoneMembership classification of its own is governed by those
 * zones rather than its anchor's, so the elements a connector attaches to an asset - such as a survey report and
 * its annotations - can be restricted to the default zones while the asset itself stays visible more widely.
 * <br><br>
 * The exception is an anchored element whose anchor is already governed by exactly the default zones - such as
 * the schemas, tables and columns that a cataloguer creates under a database it has just catalogued in those
 * zones.  Giving it the same zones again would change nothing about who can see it, but would stop it following
 * any later change to its anchor's zones, so it is left to inherit them.  The anchor is read to find its zones,
 * which are remembered for a short time (ANCHOR_ZONE_CACHE_MILLIS) so a burst of elements created under one anchor
 * reads it once.  This only applies when neither the caller nor the template supplies zones of its own.
 * <br><br>
 * Every other request is passed straight to the wrapped client.
 */
public class DefaultZoneOpenMetadataClient extends OpenMetadataClient
{
    /**
     * How long the zones of an anchor are remembered.
     */
    static final long ANCHOR_ZONE_CACHE_MILLIS = 60000L;

    /**
     * The maximum number of anchors whose zones are remembered.
     */
    private static final int ANCHOR_ZONE_CACHE_SIZE = 200;

    private final OpenMetadataClient delegate;
    private       List<String>       defaultZoneMembership;

    /**
     * Zones of recently read anchors, keyed by anchor GUID.
     */
    private final Map<String, CachedAnchorZones> anchorZoneCache = new LinkedHashMap<>(16, 0.75f, true)
    {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, CachedAnchorZones> eldest)
        {
            return size() > ANCHOR_ZONE_CACHE_SIZE;
        }
    };


    /**
     * The zones that govern an anchor, and when they were read.
     *
     * @param zones zones, or null for none
     * @param readTime time the anchor was read
     */
    private record CachedAnchorZones(List<String> zones, long readTime)
    {
    }


    /**
     * Constructor.  Wrapping a client that is already a DefaultZoneOpenMetadataClient wraps the client
     * underneath it, so the zones set here replace (rather than add to) the zones of the supplied client.
     *
     * @param openMetadataClient client to wrap
     * @param defaultZoneMembership governance zones for the elements created through this client; null for none
     */
    public DefaultZoneOpenMetadataClient(OpenMetadataClient openMetadataClient,
                                         List<String>       defaultZoneMembership)
    {
        super(openMetadataClient.getServerName(), openMetadataClient.getServerPlatformURLRoot());

        if (openMetadataClient instanceof DefaultZoneOpenMetadataClient defaultZoneOpenMetadataClient)
        {
            this.delegate = defaultZoneOpenMetadataClient.delegate;
        }
        else
        {
            this.delegate = openMetadataClient;
        }

        this.setDefaultZoneMembership(defaultZoneMembership);
    }


    /**
     * Return the supplied client as a DefaultZoneOpenMetadataClient.  A client that is already wrapped is
     * returned unchanged, so the zones that it holds are kept; any other client is wrapped with no default zones.
     *
     * @param openMetadataClient client to wrap (may be null)
     * @return wrapped client, or null if the supplied client is null
     */
    public static DefaultZoneOpenMetadataClient getDefaultZoneOpenMetadataClient(OpenMetadataClient openMetadataClient)
    {
        if (openMetadataClient == null)
        {
            return null;
        }

        if (openMetadataClient instanceof DefaultZoneOpenMetadataClient defaultZoneOpenMetadataClient)
        {
            return defaultZoneOpenMetadataClient;
        }

        return new DefaultZoneOpenMetadataClient(openMetadataClient, null);
    }


    /**
     * Return the governance zones that the elements created through this client are placed in.
     *
     * @return list of zone names, or null for none
     */
    public synchronized List<String> getDefaultZoneMembership()
    {
        return defaultZoneMembership;
    }


    /**
     * Set up the governance zones that the elements created through this client are placed in.
     * Duplicate and null zone names are dropped; an empty list means no default zones.
     *
     * @param defaultZoneMembership list of zone names, or null for none
     */
    public final synchronized void setDefaultZoneMembership(List<String> defaultZoneMembership)
    {
        List<String> zones = null;

        if (defaultZoneMembership != null)
        {
            Set<String> uniqueZones = new LinkedHashSet<>();

            for (String zoneName : defaultZoneMembership)
            {
                if ((zoneName != null) && (! zoneName.isBlank()))
                {
                    uniqueZones.add(zoneName);
                }
            }

            if (! uniqueZones.isEmpty())
            {
                zones = List.copyOf(uniqueZones);
            }
        }

        this.defaultZoneMembership = zones;
    }


    /**
     * Return the classifications to send with a create request, with the default zones folded into the
     * ZoneMembership classification - unless the element is anchored to an element that is already governed by
     * exactly those zones (see the class comment).
     *
     * @param userId caller's userId, used to read the anchor
     * @param anchorOptions options from the create request
     * @param initialClassifications initial (or replacement) classifications from the create request
     * @param inheritedZones zones that the element would otherwise have (from a template) - may be null
     * @return classifications to use - the supplied map if nothing needs to change
     */
    Map<String, NewElementProperties> addDefaultZones(String                            userId,
                                                      AnchorOptions                     anchorOptions,
                                                      Map<String, NewElementProperties> initialClassifications,
                                                      List<String>                      inheritedZones)
    {
        final String methodName = "addDefaultZones";

        List<String> defaultZones = this.getDefaultZoneMembership();

        if (defaultZones == null)
        {
            return initialClassifications;
        }

        NewElementProperties callersZoneMembership = null;
        List<String>         callersZones          = null;

        if (initialClassifications != null)
        {
            callersZoneMembership = initialClassifications.get(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName);

            if (callersZoneMembership != null)
            {
                callersZones = propertyHelper.getStringArrayProperty(delegate.getServerName(),
                                                                     OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                     callersZoneMembership,
                                                                     methodName);
            }
        }

        if ((callersZones == null) && (inheritedZones == null))
        {
            String anchorGUID = this.getAnchorGUID(anchorOptions, initialClassifications);

            if ((anchorGUID != null) &&
                    (new HashSet<>(defaultZones).equals(this.getAnchorZoneSet(userId, anchorOptions, anchorGUID))))
            {
                /*
                 * The anchored element inherits the same zones from its anchor, and keeps following them.
                 */
                return initialClassifications;
            }
        }

        Set<String> zones = new LinkedHashSet<>();

        if (callersZones != null)
        {
            zones.addAll(callersZones);
        }
        else if (inheritedZones != null)
        {
            zones.addAll(inheritedZones);
        }

        zones.addAll(defaultZones);

        ElementProperties zoneProperties;

        if (callersZoneMembership != null)
        {
            zoneProperties = new ElementProperties(callersZoneMembership);
        }
        else
        {
            zoneProperties = new ElementProperties();
        }

        zoneProperties = propertyHelper.addStringArrayProperty(zoneProperties,
                                                               OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                               new ArrayList<>(zones));

        NewElementProperties zoneMembership = new NewElementProperties(zoneProperties);

        if (callersZoneMembership != null)
        {
            zoneMembership.setEffectiveFrom(callersZoneMembership.getEffectiveFrom());
            zoneMembership.setEffectiveTo(callersZoneMembership.getEffectiveTo());
        }

        Map<String, NewElementProperties> classifications = new HashMap<>();

        if (initialClassifications != null)
        {
            classifications.putAll(initialClassifications);
        }

        classifications.put(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName, zoneMembership);

        return classifications;
    }


    /**
     * Return the anchor of the element in a create request, using the same rules as the server: an element that
     * is its own anchor has none; otherwise it is the anchor named in the options, or in an Anchors classification
     * in the initial classifications.
     *
     * @param anchorOptions options from the create request
     * @param initialClassifications initial (or replacement) classifications from the create request
     * @return anchor GUID, or null if the new element is not anchored to another element
     */
    String getAnchorGUID(AnchorOptions                     anchorOptions,
                         Map<String, NewElementProperties> initialClassifications)
    {
        final String methodName = "getAnchorGUID";

        if ((anchorOptions == null) || (anchorOptions.getIsOwnAnchor()))
        {
            return null;
        }

        if (anchorOptions.getAnchorGUID() != null)
        {
            return anchorOptions.getAnchorGUID();
        }

        if (initialClassifications != null)
        {
            NewElementProperties anchorsClassification = initialClassifications.get(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);

            if (anchorsClassification != null)
            {
                return propertyHelper.getStringProperty(delegate.getServerName(),
                                                        OpenMetadataProperty.ANCHOR_GUID.name,
                                                        anchorsClassification,
                                                        methodName);
            }
        }

        return null;
    }


    /**
     * Return the zones that govern an anchor: those of its own ZoneMembership classification if it has one,
     * otherwise those in its Anchors classification, which it inherits from its own anchor.  Zones read within
     * the last ANCHOR_ZONE_CACHE_MILLIS are reused.  An anchor that cannot be read returns null, so the new
     * element is given the default zones.
     *
     * @param userId caller's userId
     * @param anchorOptions options from the create request
     * @param anchorGUID unique identifier of the anchor
     * @return set of zone names, or null if the anchor has none or could not be read
     */
    private Set<String> getAnchorZoneSet(String        userId,
                                         AnchorOptions anchorOptions,
                                         String        anchorGUID)
    {
        final String methodName = "getAnchorZoneSet";

        long now = System.currentTimeMillis();

        synchronized (anchorZoneCache)
        {
            CachedAnchorZones cached = anchorZoneCache.get(anchorGUID);

            if ((cached != null) && (now - cached.readTime() < ANCHOR_ZONE_CACHE_MILLIS))
            {
                return (cached.zones() == null) ? null : new HashSet<>(cached.zones());
            }
        }

        List<String> zones = null;

        try
        {
            OpenMetadataElement anchor = delegate.getMetadataElementByGUID(userId, anchorGUID, new GetOptions(anchorOptions));

            if ((anchor != null) && (anchor.getClassifications() != null))
            {
                List<String> anchorsZones = null;
                boolean      hasOwnZones  = false;

                for (AttachedClassification classification : anchor.getClassifications())
                {
                    if (classification != null)
                    {
                        if (OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName.equals(classification.getClassificationName()))
                        {
                            hasOwnZones = true;
                            zones = propertyHelper.getStringArrayProperty(delegate.getServerName(),
                                                                          OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                          classification.getClassificationProperties(),
                                                                          methodName);
                        }
                        else if (OpenMetadataType.ANCHORS_CLASSIFICATION.typeName.equals(classification.getClassificationName()))
                        {
                            anchorsZones = propertyHelper.getStringArrayProperty(delegate.getServerName(),
                                                                                 OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                                 classification.getClassificationProperties(),
                                                                                 methodName);
                        }
                    }
                }

                if (! hasOwnZones)
                {
                    zones = anchorsZones;
                }
            }
        }
        catch (InvalidParameterException | UserNotAuthorizedException | PropertyServerException error)
        {
            /*
             * The anchor's zones are unknown, so the element is given the default zones, and nothing is remembered.
             */
            return null;
        }

        synchronized (anchorZoneCache)
        {
            anchorZoneCache.put(anchorGUID, new CachedAnchorZones(zones, now));
        }

        return (zones == null) ? null : new HashSet<>(zones);
    }


    /**
     * Return the zones of the template, which the new element would have if the replacement classifications
     * did not include a ZoneMembership classification.
     *
     * @param userId caller's userId
     * @param templateOptions options for the create request
     * @param templateGUID unique identifier of the template
     * @return list of zone names or null
     * @throws InvalidParameterException the template GUID is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to read the template
     * @throws PropertyServerException a problem with the metadata store
     */
    private List<String> getTemplateZones(String          userId,
                                          TemplateOptions templateOptions,
                                          String          templateGUID) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        final String methodName = "getTemplateZones";

        GetOptions getOptions = (templateOptions == null) ? new GetOptions() : new GetOptions(templateOptions);

        OpenMetadataElement template = delegate.getMetadataElementByGUID(userId, templateGUID, getOptions);

        if ((template != null) && (template.getClassifications() != null))
        {
            for (AttachedClassification classification : template.getClassifications())
            {
                if ((classification != null) &&
                        (OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName.equals(classification.getClassificationName())))
                {
                    return propertyHelper.getStringArrayProperty(delegate.getServerName(),
                                                                 OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                 classification.getClassificationProperties(),
                                                                 methodName);
                }
            }
        }

        return null;
    }


    /**
     * Create a new metadata element in the metadata store, placing it in the default zones as described in the
     * class comment.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName metadataElementTypeName
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties properties of the new metadata element
     * @param parentRelationshipProperties properties to include in parent relationship
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status or one of the properties is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public String createMetadataElementInStore(String                            userId,
                                               String                            metadataElementTypeName,
                                               NewElementOptions                 newElementOptions,
                                               Map<String, NewElementProperties> initialClassifications,
                                               NewElementProperties              properties,
                                               NewElementProperties              parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                      UserNotAuthorizedException,
                                                                                                                      PropertyServerException
    {
        return delegate.createMetadataElementInStore(userId,
                                                     metadataElementTypeName,
                                                     newElementOptions,
                                                     this.addDefaultZones(userId, newElementOptions, initialClassifications, null),
                                                     properties,
                                                     parentRelationshipProperties);
    }


    /**
     * Create a new metadata element in the metadata store using the template identified by the templateGUID,
     * placing it in the default zones as described in the class comment.  The template's own zones are kept
     * unless the replacement classifications set the zones.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName expected type name for the new element
     * @param templateOptions details of the element to create
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties properties of the new metadata element.  These override the template values
     * @param replacementClassifications map of classification names to classification properties to include in the entity creation request. These override the template values.
     * @param placeholderProperties property name-to-property value map to replace any placeholder values in the
     *                              template element - and their anchored elements, which are also copied as part of this operation.
     * @param parentRelationshipProperties properties to include in parent relationship
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status, or one of the properties is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public String createMetadataElementFromTemplate(String                            userId,
                                                    String                            metadataElementTypeName,
                                                    TemplateOptions                   templateOptions,
                                                    String                            templateGUID,
                                                    ElementProperties                 replacementProperties,
                                                    Map<String, NewElementProperties> replacementClassifications,
                                                    Map<String, String>               placeholderProperties,
                                                    NewElementProperties              parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                           UserNotAuthorizedException,
                                                                                                                           PropertyServerException
    {
        Map<String, NewElementProperties> classifications = replacementClassifications;

        if ((this.getDefaultZoneMembership() != null) && (templateGUID != null) &&
                ((replacementClassifications == null) || (! replacementClassifications.containsKey(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName))))
        {
            classifications = this.addDefaultZones(userId,
                                                   templateOptions,
                                                   replacementClassifications,
                                                   this.getTemplateZones(userId, templateOptions, templateGUID));
        }
        else
        {
            classifications = this.addDefaultZones(userId, templateOptions, replacementClassifications, null);
        }

        return delegate.createMetadataElementFromTemplate(userId,
                                                          metadataElementTypeName,
                                                          templateOptions,
                                                          templateGUID,
                                                          replacementProperties,
                                                          classifications,
                                                          placeholderProperties,
                                                          parentRelationshipProperties);
    }


    /* ======================================================================================
     * The remaining requests are passed to the wrapped client unchanged.
     */

    /**
     * Get the maximum paging size.
     *
     * @return maxPagingSize new value
     */
    @Override
    public int getMaxPagingSize()
    {
        return delegate.getMaxPagingSize();
    }


    /**
     * Returns the list of different types of metadata organized into two groups.  The first are the
     * attribute type definitions (AttributeTypeDefs).  These provide types for properties in full
     * type definitions.  Full type definitions (TypeDefs) describe types for entities, relationships,
     * and classifications.
     *
     * @param userId unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     *
     * @return TypeDefGallery  List of different categories of type definitions.
     *
     * @throws InvalidParameterException  the userId is null
     * @throws PropertyServerException    a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataTypeDefGallery getAllTypes(String  userId,
                                                  boolean getInheritedAttributes,
                                                  boolean getRelationshipAttributes) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        return delegate.getAllTypes(userId, getInheritedAttributes, getRelationshipAttributes);
    }


    /**
     * Returns all the TypeDefs for a specific category.
     *
     * @param userId   unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     * @param category enum value for the category of TypeDef to return.
     *
     * @return TypeDefs list.
     *
     * @throws InvalidParameterException  the TypeDefCategory is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public TypeDefList findTypeDefsByCategory(String                      userId,
                                              boolean                     getInheritedAttributes,
                                              boolean                     getRelationshipAttributes,
                                              OpenMetadataTypeDefCategory category) throws InvalidParameterException,
                                                                                                            PropertyServerException,
                                                                                                            UserNotAuthorizedException
    {
        return delegate.findTypeDefsByCategory(userId, getInheritedAttributes, getRelationshipAttributes, category);
    }


    /**
     * Returns all the AttributeTypeDefs for an optional specific category.  If the category is null then
     * all attribute type defs are returned.
     *
     * @param userId   unique identifier for requesting user.
     * @param category enum value for the category of an AttributeTypeDef to return.
     *
     * @return AttributeTypeDefs list.
     *
     * @throws InvalidParameterException  the TypeDefCategory is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public List<OpenMetadataAttributeTypeDef> getAttributeTypeDefs(String                               userId,
                                                                   OpenMetadataAttributeTypeDefCategory category) throws InvalidParameterException,
                                                                                                                         PropertyServerException,
                                                                                                                         UserNotAuthorizedException
    {
        return delegate.getAttributeTypeDefs(userId, category);
    }


    /**
     * Return the types that are linked to the elements from the specified standard.
     *
     * @param userId       unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     * @param standard     name of the standard null means any.
     * @param organization name of the organization null means any.
     * @param identifier   identifier of the element in the standard null means any.
     *
     * @return TypeDefs list  each entry in the list contains a TypeDef.  This is a structure
     * describing the TypeDef's category and properties.
     *
     * @throws InvalidParameterException  all attributes of the external id are null.
     * @throws PropertyServerException    a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public TypeDefList findTypesByExternalId(String  userId,
                                             boolean getInheritedAttributes,
                                             boolean getRelationshipAttributes,
                                             String  standard,
                                             String  organization,
                                             String  identifier) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        return delegate.findTypesByExternalId(userId, getInheritedAttributes, getRelationshipAttributes, standard, organization, identifier);
    }


    /**
     * Returns all the TypeDefs for a specific subtype.  If a null result is returned it means the
     * type has no subtypes.     *
     * @param userId       unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     * @param typeName     name of the standard null means any.
     *
     * @return TypeDefs list  each entry in the list contains a TypeDef.  This is a structure
     * describing the TypeDef's category and properties.  If null is returned as the TypeDef list it means the type
     * has no known subtypes
     *
     * @throws InvalidParameterException  all attributes of the external id are null.
     * @throws PropertyServerException    a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public TypeDefList getSubTypes(String  userId,
                                   boolean getInheritedAttributes,
                                   boolean getRelationshipAttributes,
                                   String  typeName) throws InvalidParameterException,
                                                           PropertyServerException,
                                                           UserNotAuthorizedException
    {
        return delegate.getSubTypes(userId, getInheritedAttributes, getRelationshipAttributes, typeName);
    }


    /**
     * Return the list of entity type names starting from the requested entity, walking its suerType hierarchy.
     *
     * @param userId calling user
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     * @param entityDef retrieved entity
     * @return list of type names
     * @throws InvalidParameterException bad parameter
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException security error
     */
    @Override
    public List<String> getEntityTypeNames(String              userId,
                                           boolean             getInheritedAttributes,
                                           boolean             getRelationshipAttributes,
                                           OpenMetadataTypeDef entityDef) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        return delegate.getEntityTypeNames(userId, getInheritedAttributes, getRelationshipAttributes, entityDef);
    }


    /**
     * Return the TypeDef identified by the GUID.
     *
     * @param userId unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     * @param guid   String unique id of the TypeDef
     *
     * @return TypeDef structure describing its category and properties.
     *
     * @throws InvalidParameterException  the guid is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataTypeDef getTypeDefByGUID(String  userId,
                                                boolean getInheritedAttributes,
                                                boolean getRelationshipAttributes,
                                                String  guid) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        return delegate.getTypeDefByGUID(userId, getInheritedAttributes, getRelationshipAttributes, guid);
    }


    /**
     * Return the AttributeTypeDef identified by the GUID.
     *
     * @param userId unique identifier for requesting user.
     * @param guid   String unique id of the TypeDef
     *
     * @return TypeDef structure describing its category and properties.
     *
     * @throws InvalidParameterException  the guid is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataAttributeTypeDef getAttributeTypeDefByGUID(String userId,
                                                                  String guid) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        return delegate.getAttributeTypeDefByGUID(userId, guid);
    }


    /**
     * Return the TypeDef identified by the unique name.
     *
     * @param userId unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     * @param name   String name of the TypeDef.
     *
     * @return TypeDef structure describing its category and properties.
     *
     * @throws InvalidParameterException  the name is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataTypeDef getTypeDefByName(String  userId,
                                                boolean getInheritedAttributes,
                                                boolean getRelationshipAttributes,
                                                String  name) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        return delegate.getTypeDefByName(userId, getInheritedAttributes, getRelationshipAttributes, name);
    }


    /**
     * Return the AttributeTypeDef identified by the unique name.
     *
     * @param userId unique identifier for requesting user.
     * @param name   String name of the TypeDef.
     *
     * @return TypeDef structure describing its category and properties.
     *
     * @throws InvalidParameterException  the name is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataAttributeTypeDef getAttributeTypeDefByName(String userId,
                                                                  String name) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        return delegate.getAttributeTypeDefByName(userId, name);
    }


    /**
     * Add a new type definition for an entity, relationship or classification.  The type definition is homed in
     * the metadata access store's local repository: it is validated against the types already defined, stored
     * with the metadata so that it survives a restart, and announced to the other members of the cohort.
     * If no unique identifier is supplied, one is generated; if no version is supplied, it is version 1.
     *
     * @param userId unique identifier for requesting user.
     * @param newTypeDef the new type definition.
     * @return unique identifier of the new type definition
     * @throws InvalidParameterException the type definition is invalid, already defined, or conflicts with the
     *                                   types that are defined.
     * @throws PropertyServerException a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public String addTypeDef(String              userId,
                             OpenMetadataTypeDef newTypeDef) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        return delegate.addTypeDef(userId, newTypeDef);
    }


    /**
     * Update a type definition that was added through the API.  The types from the open metadata archives, and
     * from other members of the cohort, are maintained by their originators and cannot be updated this way.
     *
     * @param userId unique identifier for requesting user.
     * @param typeDefPatch the changes to make and the version they apply to.
     * @return the updated type definition
     * @throws InvalidParameterException the type definition is not known, was not added through the API, is at a
     *                                   different version, or the patch is incompatible with it.
     * @throws PropertyServerException a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataTypeDef updateTypeDef(String                   userId,
                                             OpenMetadataTypeDefPatch typeDefPatch) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        return delegate.updateTypeDef(userId, typeDefPatch);
    }


    /**
     * Delete a type definition that was added through the API.  This is only possible while nothing uses it:
     * there must be no instances of the type, including soft-deleted ones, and no other type definition may
     * refer to it.
     *
     * @param userId unique identifier for requesting user.
     * @param typeDefGUID unique identifier of the type definition.
     * @param typeDefName unique name of the type definition.
     * @throws InvalidParameterException the type definition is not known or was not added through the API.
     * @throws PropertyServerException a problem communicating with the metadata repository, or the type
     *                                 definition is still in use.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public void deleteTypeDef(String userId,
                              String typeDefGUID,
                              String typeDefName) throws InvalidParameterException,
                                                         PropertyServerException,
                                                         UserNotAuthorizedException
    {
        delegate.deleteTypeDef(userId, typeDefGUID, typeDefName);
    }


    /**
     * Add a new enum definition, which can then be used as the type of attributes in new type definitions.
     * As with addTypeDef(), the enum definition is homed in the metadata access store's local repository.
     *
     * @param userId unique identifier for requesting user.
     * @param newEnumDef the new enum definition.
     * @return unique identifier of the new enum definition
     * @throws InvalidParameterException the enum definition is invalid or already defined.
     * @throws PropertyServerException a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public String addEnumDef(String              userId,
                             OpenMetadataEnumDef newEnumDef) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        return delegate.addEnumDef(userId, newEnumDef);
    }


    /**
     * Delete an enum definition that was added through the API.  This is only possible while no type definition
     * has an attribute of this type.
     *
     * @param userId unique identifier for requesting user.
     * @param enumDefGUID unique identifier of the enum definition.
     * @param enumDefName unique name of the enum definition.
     * @throws InvalidParameterException the enum definition is not known or was not added through the API.
     * @throws PropertyServerException a problem communicating with the metadata repository, or the enum
     *                                 definition is still in use.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public void deleteEnumDef(String userId,
                              String enumDefGUID,
                              String enumDefName) throws InvalidParameterException,
                                                         PropertyServerException,
                                                         UserNotAuthorizedException
    {
        delegate.deleteEnumDef(userId, enumDefGUID, enumDefName);
    }


    /**
     * Retrieve the metadata element using its unique identifier.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier for the metadata element
     * @param getOptions multiple options to control the query
     *
     * @return metadata element properties
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public OpenMetadataElement getMetadataElementByGUID(String     userId,
                                                        String     elementGUID,
                                                        GetOptions getOptions) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        return delegate.getMetadataElementByGUID(userId, elementGUID, getOptions);
    }


    /**
     * Retrieve the metadata element using its unique name (typically the qualified name).
     *
     * @param userId caller's userId
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of property name to test in the open metadata element - if null "qualifiedName" is used
     * @param getOptions multiple options to control the query
     *
     * @return metadata element properties or null if not found
     * @throws InvalidParameterException the unique identifier is null.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public OpenMetadataElement getMetadataElementByUniqueName(String     userId,
                                                              String     uniqueName,
                                                              String     uniquePropertyName,
                                                              GetOptions getOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        return delegate.getMetadataElementByUniqueName(userId, uniqueName, uniquePropertyName, getOptions);
    }


    /**
     * Retrieve the metadata element using its unique name (typically the qualified name) and the DELETED status.
     * This method assumes all effective dates, and forLineage and forDuplicateProcessing is set false,
     * to cast the widest net.
     *
     * @param userId                 caller's userId
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of property name to test in the open metadata element - if null "qualifiedName" is used
     *
     * @return metadata element properties or null if not found
     * @throws InvalidParameterException the unique identifier is null.
     * @throws UserNotAuthorizedException the governance action service is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public OpenMetadataElement getDeletedElementByUniqueName(String  userId,
                                                             String  uniqueName,
                                                             String  uniquePropertyName) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        return delegate.getDeletedElementByUniqueName(userId, uniqueName, uniquePropertyName);
    }


    /**
     * Retrieve the unique identifier of a metadata element using its unique name (typically the qualified name).
     *
     * @param userId caller's userId
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of property name to test in the open metadata element - if null "qualifiedName" is used
     * @param getOptions multiple options to control the query
     *
     * @return metadata element unique identifier (guid)
     * @throws InvalidParameterException the unique name is null or not known.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public String getMetadataElementGUIDByUniqueName(String     userId,
                                                     String     uniqueName,
                                                     String     uniquePropertyName,
                                                     GetOptions getOptions) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        return delegate.getMetadataElementGUIDByUniqueName(userId, uniqueName, uniquePropertyName, getOptions);
    }


    /**
     * Retrieve metadata elements with any of the supplied list of property names similar to the supplied value.
     *
     * @param userId                     caller's userId
     * @param propertyName               property name to match against
     * @param propertyValue              value to match against
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> getMetadataElementsByPropertyValue(String                userId,
                                                                        String                propertyName,
                                                                        String                propertyValue,
                                                                        QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                                                   UserNotAuthorizedException,
                                                                                                                   PropertyServerException
    {
        return delegate.getMetadataElementsByPropertyValue(userId, propertyName, propertyValue, queryOptions);
    }


    /**
     * Retrieve metadata elements with any of the supplied list of property names similar to the supplied value.
     *
     * @param userId                     caller's userId
     * @param propertyName               property name to match against
     * @param propertyValue              value to match against
     * @param searchOptions               multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> findMetadataElementsByPropertyValue(String        userId,
                                                                         String        propertyName,
                                                                         String        propertyValue,
                                                                         SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                            UserNotAuthorizedException,
                                                                                                            PropertyServerException
    {
        return delegate.findMetadataElementsByPropertyValue(userId, propertyName, propertyValue, searchOptions);
    }


    /**
     * Retrieve metadata elements with any of the supplied list of property names similar to the supplied value.
     *
     * @param userId                     caller's userId
     * @param propertyNames              list of property names to match against
     * @param propertyValue              value to match against
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> getMetadataElementsByPropertyValue(String                userId,
                                                                        List<String>          propertyNames,
                                                                        String                propertyValue,
                                                                        QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                                                   UserNotAuthorizedException,
                                                                                                                   PropertyServerException
    {
        return delegate.getMetadataElementsByPropertyValue(userId, propertyNames, propertyValue, queryOptions);
    }


    /**
     * Retrieve metadata elements with any of the supplied list of property names set (exactly) to the supplied value.
     *
     * @param userId                     caller's userId
     * @param propertyNames              list of property names to match against
     * @param propertyValue              value to match against
     * @param searchOptions multiple options to control the query

     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> findMetadataElementsByPropertyValue(String        userId,
                                                                         List<String>  propertyNames,
                                                                         String        propertyValue,
                                                                         SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                             UserNotAuthorizedException,
                                                                                                             PropertyServerException
    {
        return delegate.findMetadataElementsByPropertyValue(userId, propertyNames, propertyValue, searchOptions);
    }


    /**
     * Retrieve metadata elements with any of the supplied list of property names similar to the supplied value.
     *
     * @param userId                     caller's userId
     * @param classificationName         name of the classification
     * @param classificationPropertyName  property name to match against
     * @param classificationPropertyValue value to match against
     * @param queryOptions                multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> getMetadataElementsByClassificationPropertyValue(String                userId,
                                                                                      String                classificationName,
                                                                                      String                classificationPropertyName,
                                                                                      String                classificationPropertyValue,
                                                                                      QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                                                                 UserNotAuthorizedException,
                                                                                                                                 PropertyServerException
    {
        return delegate.getMetadataElementsByClassificationPropertyValue(userId, classificationName, classificationPropertyName, classificationPropertyValue, queryOptions);
    }


    /**
     * Retrieve metadata elements with any of the supplied list of property names similar to the supplied value.
     *
     * @param userId                     caller's userId
     * @param classificationName         name of the classification
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> getMetadataElementsByClassification(String                userId,
                                                                         String                classificationName,
                                                                         QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                                                    UserNotAuthorizedException,
                                                                                                                    PropertyServerException
    {
        return delegate.getMetadataElementsByClassification(userId, classificationName, queryOptions);
    }


    /**
     * Retrieve metadata elements with any of the supplied list of property names similar to the supplied value.
     *
     * @param userId                     caller's userId
     * @param classificationName         name of the classification
     * @param classificationPropertyName  property name to match against
     * @param classificationPropertyValue value to match against
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> getMetadataElementsByClassificationPropertyValue(String                userId,
                                                                                      String                classificationName,
                                                                                      String                classificationPropertyName,
                                                                                      int                   classificationPropertyValue,
                                                                                      QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                                                                 UserNotAuthorizedException,
                                                                                                                                 PropertyServerException
    {
        return delegate.getMetadataElementsByClassificationPropertyValue(userId, classificationName, classificationPropertyName, classificationPropertyValue, queryOptions);
    }


    /**
     * Retrieve metadata elements with any of the supplied list of property names similar to the supplied value.
     *
     * @param userId                     caller's userId
     * @param classificationName         name of the classification
     * @param classificationPropertyName  property name to match against
     * @param classificationPropertyValue value to match against
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> findMetadataElementsByClassificationPropertyValue(String                userId,
                                                                                       String                classificationName,
                                                                                       String                classificationPropertyName,
                                                                                       String                classificationPropertyValue,
                                                                                       QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                                                                  UserNotAuthorizedException,
                                                                                                                                  PropertyServerException
    {
        return delegate.findMetadataElementsByClassificationPropertyValue(userId, classificationName, classificationPropertyName, classificationPropertyValue, queryOptions);
    }


    /**
     * Retrieve metadata elements with the requested classification containing any of the supplied list of property
     * names exactly matching the supplied value.
     *
     * @param userId                     caller's userId
     * @param classificationName         name of the classification
     * @param classificationPropertyNames property name to match against
     * @param classificationPropertyValue value to match against
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> getMetadataElementsByClassificationPropertyValue(String       userId,
                                                                                      String       classificationName,
                                                                                      List<String> classificationPropertyNames,
                                                                                      String       classificationPropertyValue,
                                                                                      QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                                        UserNotAuthorizedException,
                                                                                                                        PropertyServerException
    {
        return delegate.getMetadataElementsByClassificationPropertyValue(userId, classificationName, classificationPropertyNames, classificationPropertyValue, queryOptions);
    }


    /**
     * Retrieve metadata elements with the requested classification containing any of the supplied list of property
     * names exactly matching the supplied value.
     *
     * @param userId                     caller's userId
     * @param classificationName         name of the classification
     * @param classificationPropertyNames property name to match against
     * @param classificationPropertyValue value to match against
     * @param searchOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> findMetadataElementsByClassificationPropertyValue(String                userId,
                                                                                       String                classificationName,
                                                                                       List<String>          classificationPropertyNames,
                                                                                       String                classificationPropertyValue,
                                                                                       SearchOptions         searchOptions) throws InvalidParameterException,
                                                                                                                                  UserNotAuthorizedException,
                                                                                                                                  PropertyServerException
    {
        return delegate.findMetadataElementsByClassificationPropertyValue(userId, classificationName, classificationPropertyNames, classificationPropertyValue, searchOptions);
    }


    /**
     * Retrieve the metadata elements of the requested type that contain the requested string.
     *
     * @param userId caller's userId
     * @param searchString name to retrieve
     * @param searchOptions multiple options to control the query
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     * @throws InvalidParameterException the qualified name is null
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> findMetadataElementsWithString(String        userId,
                                                                    String        searchString,
                                                                    SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException
    {
        return delegate.findMetadataElementsWithString(userId, searchString, searchOptions);
    }


    /**
     * Return a list of elements with the requested search string in their (display, resource)name, qualified name,
     * title, text, summary, identifier or description.
     * The breadth of the search is determined by the supplied anchorGUID.
     *
     * @param userId caller's userId
     * @param searchString name to retrieve
     * @param anchorGUID unique identifier of anchor
     * @param searchOptions multiple options to control the query
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     * @throws InvalidParameterException the qualified name is null
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public AnchorSearchMatches findElementsForAnchor(String        userId,
                                                     String        searchString,
                                                     String        anchorGUID,
                                                     SearchOptions searchOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        return delegate.findElementsForAnchor(userId, searchString, anchorGUID, searchOptions);
    }


    /**
     * Return a list of elements with the requested search string in their (display, resource)name, qualified name,
     * title, text, summary, identifier or description.
     * The breadth of the search is determined by the supplied domain name. The results are organized by anchor element.
     * Paging (startFrom and pageSize) applies to the matching elements, before they are grouped by anchor.
     * A page may therefore hold fewer anchors than pageSize, and an anchor whose matches fall on more than
     * one page is returned on each of those pages, with the matches from that page.
     *
     * @param userId caller's userId
     * @param searchString name to retrieve
     * @param anchorDomainName name of open metadata type for the domain
     * @param searchOptions multiple options to control the query
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     * @throws InvalidParameterException the qualified name is null
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public List<AnchorSearchMatches> findElementsInAnchorDomain(String        userId,
                                                                String        searchString,
                                                                String        anchorDomainName,
                                                                SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                    UserNotAuthorizedException,
                                                                                                    PropertyServerException
    {
        return delegate.findElementsInAnchorDomain(userId, searchString, anchorDomainName, searchOptions);
    }


    /**
     * Return a list of elements with the requested search string in their (display, resource)name, qualified name,
     * title, text, summary, identifier or description.
     * The breadth of the search is determined by the supplied scope guid. The results are organized by anchor element.
     * Paging (startFrom and pageSize) applies to the matching elements, before they are grouped by anchor.
     * A page may therefore hold fewer anchors than pageSize, and an anchor whose matches fall on more than
     * one page is returned on each of those pages, with the matches from that page.
     *
     * @param userId caller's userId
     * @param searchString name to retrieve
     * @param anchorScopeGUID unique identifier of the scope to use
     * @param searchOptions multiple options to control the query
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     * @throws InvalidParameterException the qualified name is null
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public List<AnchorSearchMatches> findElementsInAnchorScope(String              userId,
                                                               String              searchString,
                                                               String              anchorScopeGUID,
                                                               SearchOptions        searchOptions) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException
    {
        return delegate.findElementsInAnchorScope(userId, searchString, anchorScopeGUID, searchOptions);
    }


    /**
     * Retrieve the metadata elements connected to the supplied element.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier for the starting metadata element
     * @param startingAtEnd indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param relationshipTypeName type name of relationships to follow (or null for all)
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public RelatedMetadataElementList getRelatedMetadataElements(String       userId,
                                                                 String       elementGUID,
                                                                 int          startingAtEnd,
                                                                 String       relationshipTypeName,
                                                                 QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        return delegate.getRelatedMetadataElements(userId, elementGUID, startingAtEnd, relationshipTypeName, queryOptions);
    }


    /**
     * Return all the elements that are anchored to an asset plus relationships between these elements and to other elements.
     *
     * @param userId name of the server instances for this request
     * @param elementGUID  unique identifier for the element
     * @param queryOptions multiple options to control the query
     *
     * @return graph of elements
     *
     * @throws InvalidParameterException  the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public OpenMetadataElementGraph getAnchoredElementsGraph(String       userId,
                                                             String       elementGUID,
                                                             QueryOptions queryOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        return delegate.getAnchoredElementsGraph(userId, elementGUID, queryOptions);
    }


    /**
     * Retrieve the metadata element connected to the supplied element for a relationship type that only allows one
     * relationship to be attached.
     *
     * @param userId                 caller's userId
     * @param elementGUID            unique identifier for the starting metadata element
     * @param startingAtEnd          indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param relationshipTypeName   type name of relationships to follow (or null for all)
     * @param getOptions multiple options to control the query
     * @return related element
     *
     * @throws InvalidParameterException  the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store or multiple relationships have been returned
     */
    @Override
    public RelatedMetadataElement getRelatedMetadataElement(String     userId,
                                                             String     elementGUID,
                                                             int        startingAtEnd,
                                                             String     relationshipTypeName,
                                                             GetOptions getOptions) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        return delegate.getRelatedMetadataElement(userId, elementGUID, startingAtEnd, relationshipTypeName, getOptions);
    }


    /**
     * Return each of the versions of a metadata element.
     *
     * @param userId caller's userId
     * @param elementGUID            unique identifier for the metadata element
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> getMetadataElementHistory(String                 userId,
                                                                String                 elementGUID,
                                                                HistoricalQueryOptions queryOptions) throws InvalidParameterException,
                                                                                                            UserNotAuthorizedException,
                                                                                                            PropertyServerException
    {
        return delegate.getMetadataElementHistory(userId, elementGUID, queryOptions);
    }


    /**
     * Return each of the versions of a metadata element's classification.
     *
     * @param userId caller's userId
     * @param elementGUID            unique identifier for the metadata element
     * @param classificationName name of the classification to retrieve
     * @param queryOptions multiple options to control the query
     *
     * @return a list of classifications matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public List<AttachedClassification> getClassificationHistory(String                 userId,
                                                                 String                 elementGUID,
                                                                 String                 classificationName,
                                                                 HistoricalQueryOptions queryOptions) throws InvalidParameterException,
                                                                                                             UserNotAuthorizedException,
                                                                                                             PropertyServerException
    {
        return delegate.getClassificationHistory(userId, elementGUID, classificationName, queryOptions);
    }


    /**
     * Retrieve the relationships linking to the supplied elements.
     *
     * @param userId caller's userId
     * @param metadataElementAtEnd1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElementAtEnd2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param relationshipTypeName type name of relationships to follow (or null for all)
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public OpenMetadataRelationshipList getMetadataElementRelationships(String              userId,
                                                                        String              metadataElementAtEnd1GUID,
                                                                        String              metadataElementAtEnd2GUID,
                                                                        String              relationshipTypeName,
                                                                        QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                                 UserNotAuthorizedException,
                                                                                                                 PropertyServerException
    {
        return delegate.getMetadataElementRelationships(userId, metadataElementAtEnd1GUID, metadataElementAtEnd2GUID, relationshipTypeName, queryOptions);
    }


    /**
     * Return a list of metadata elements that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param userId caller's userId
     * @param searchProperties Optional list of entity property conditions to match.
     * @param matchClassifications Optional list of classifications to match.
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> findMetadataElements(String                userId,
                                                           SearchProperties      searchProperties,
                                                           SearchClassifications matchClassifications,
                                                           QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        return delegate.findMetadataElements(userId, searchProperties, matchClassifications, queryOptions);
    }


    /**
     * Return a count of the metadata elements that match the supplied criteria.  This has the same search
     * semantics as findMetadataElements(), but returns the number of matching elements rather than the elements
     * themselves.
     *
     * @param userId caller's userId
     * @param searchProperties Optional list of entity property conditions to match.
     * @param matchClassifications Optional list of classifications to match.
     * @param queryOptions multiple options to control the query
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public long countMetadataElements(String                userId,
                                      SearchProperties      searchProperties,
                                      SearchClassifications matchClassifications,
                                      QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                 UserNotAuthorizedException,
                                                                                 PropertyServerException
    {
        return delegate.countMetadataElements(userId, searchProperties, matchClassifications, queryOptions);
    }


    /**
     * Return a count of the metadata elements that match the supplied criteria, choosing how the count is
     * arrived at.
     *
     * @param userId caller's userId
     * @param searchProperties Optional list of entity property conditions to match.
     * @param matchClassifications Optional list of classifications to match.
     * @param queryOptions multiple options to control the query
     * @param pushDown when true (the default) the repository counts the matching rows itself, which is fast but
     *                 counts what matches the search rather than what a caller would be given - the retrieval
     *                 applies a visibility check and silently drops what the caller cannot read.  When false the
     *                 elements are retrieved and counted, so the answer agrees with the list at the cost of
     *                 reading every one of them.
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public long countMetadataElements(String                userId,
                                      SearchProperties      searchProperties,
                                      SearchClassifications matchClassifications,
                                      QueryOptions          queryOptions,
                                      boolean               pushDown) throws InvalidParameterException,
                                                                             UserNotAuthorizedException,
                                                                             PropertyServerException
    {
        return delegate.countMetadataElements(userId, searchProperties, matchClassifications, queryOptions, pushDown);
    }


    /**
     * Return a list of relationships that match the requested conditions.  The results can be received as a series of pages.
     *
     * @param userId caller's userId
     * @param relationshipTypeName relationship's type.  Null means all types
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if the queryOptions' skipSubtypes flag is true, exclude from) the search results.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     *
     * @return a list of relationships.  Null means no matching relationships.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public OpenMetadataRelationshipList findRelationshipsBetweenMetadataElements(String           userId,
                                                                                String           relationshipTypeName,
                                                                                List<String>     relationshipSubtypeNames,
                                                                                List<String>     end1EntityGUIDs,
                                                                                List<String>     end2EntityGUIDs,
                                                                                EndMatchCriteria endMatchCriteria,
                                                                                SearchProperties searchProperties,
                                                                                QueryOptions     queryOptions) throws InvalidParameterException,
                                                                                                                      UserNotAuthorizedException,
                                                                                                                      PropertyServerException
    {
        return delegate.findRelationshipsBetweenMetadataElements(userId, relationshipTypeName, relationshipSubtypeNames, end1EntityGUIDs, end2EntityGUIDs, endMatchCriteria, searchProperties, queryOptions);
    }


    /**
     * Return a list of relationships that match the requested conditions, including the types of the entities
     * that must be at each end.  The results can be received as a series of pages.
     *
     * @param userId caller's userId
     * @param relationshipTypeName relationship's type.  Null means all types
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if the queryOptions' skipSubtypes flag is true, exclude from) the search results.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeName optional name of the type that the entity at end 1 must belong to.  Subtypes of
     *                           the named type match too.  It is independent of the end 1 guids: naming the type
     *                           on its own asks for the relationships that start at any entity of that type.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeName optional name of the type that the entity at end 2 must belong to.  Subtypes of
     *                           the named type match too.  It is independent of the end 2 guids.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     *
     * @return a list of relationships.  Null means no matching relationships.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public OpenMetadataRelationshipList findRelationshipsBetweenMetadataElements(String           userId,
                                                                                  String           relationshipTypeName,
                                                                                  List<String>     relationshipSubtypeNames,
                                                                                  List<String>     end1EntityGUIDs,
                                                                                  String           end1EntityTypeName,
                                                                                  List<String>     end2EntityGUIDs,
                                                                                  String           end2EntityTypeName,
                                                                                  EndMatchCriteria endMatchCriteria,
                                                                                  SearchProperties searchProperties,
                                                                                  QueryOptions     queryOptions) throws InvalidParameterException,
                                                                                                                        UserNotAuthorizedException,
                                                                                                                        PropertyServerException
    {
        return delegate.findRelationshipsBetweenMetadataElements(userId, relationshipTypeName, relationshipSubtypeNames, end1EntityGUIDs, end1EntityTypeName, end2EntityGUIDs, end2EntityTypeName, endMatchCriteria, searchProperties, queryOptions);
    }


    /**
     * Return a count of the relationships that match the requested conditions.  This has the same search
     * semantics as findRelationshipsBetweenMetadataElements(), but returns the number of matching relationships
     * rather than the relationships themselves.
     *
     * @param userId caller's userId
     * @param relationshipTypeName relationship's type.  Null means all types
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if the queryOptions' skipSubtypes flag is true, exclude from) the search results.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     *
     * @return the number of relationships matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public long countRelationshipsBetweenMetadataElements(String           userId,
                                                          String           relationshipTypeName,
                                                          List<String>     relationshipSubtypeNames,
                                                          List<String>     end1EntityGUIDs,
                                                          List<String>     end2EntityGUIDs,
                                                          EndMatchCriteria endMatchCriteria,
                                                          SearchProperties searchProperties,
                                                          QueryOptions     queryOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        return delegate.countRelationshipsBetweenMetadataElements(userId, relationshipTypeName, relationshipSubtypeNames, end1EntityGUIDs, end2EntityGUIDs, endMatchCriteria, searchProperties, queryOptions);
    }


    /**
     * Return a count of the relationships that match the requested conditions, including the types of the
     * entities that must be at each end.  This has the same search semantics as
     * findRelationshipsBetweenMetadataElements(), but returns the number of matching relationships rather
     * than the relationships themselves.
     *
     * @param userId caller's userId
     * @param relationshipTypeName relationship's type.  Null means all types
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if the queryOptions' skipSubtypes flag is true, exclude from) the search results.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeName optional name of the type that the entity at end 1 must belong to.  Subtypes of
     *                           the named type match too.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeName optional name of the type that the entity at end 2 must belong to.  Subtypes of
     *                           the named type match too.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     *
     * @return the number of relationships matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public long countRelationshipsBetweenMetadataElements(String           userId,
                                                          String           relationshipTypeName,
                                                          List<String>     relationshipSubtypeNames,
                                                          List<String>     end1EntityGUIDs,
                                                          String           end1EntityTypeName,
                                                          List<String>     end2EntityGUIDs,
                                                          String           end2EntityTypeName,
                                                          EndMatchCriteria endMatchCriteria,
                                                          SearchProperties searchProperties,
                                                          QueryOptions     queryOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        return delegate.countRelationshipsBetweenMetadataElements(userId, relationshipTypeName, relationshipSubtypeNames, end1EntityGUIDs, end1EntityTypeName, end2EntityGUIDs, end2EntityTypeName, endMatchCriteria, searchProperties, queryOptions);
    }


    /**
     * Return a count of the relationships that match the requested conditions, choosing how the count is
     * arrived at.
     *
     * @param userId caller's userId
     * @param relationshipTypeName relationship's type.  Null means all types
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeName optional name of the type that the entity at end 1 must belong to.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeName optional name of the type that the entity at end 2 must belong to.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     * @param pushDown when true (the default) the repository counts the matching rows itself, which is fast but
     *                 counts what matches the search rather than what a caller would be given - the retrieval
     *                 applies a visibility check and silently drops what the caller cannot read.  When false the
     *                 elements are retrieved and counted, so the answer agrees with the list at the cost of
     *                 reading every one of them.
     *
     * @return the number of relationships matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public long countRelationshipsBetweenMetadataElements(String           userId,
                                                           String           relationshipTypeName,
                                                           List<String>     relationshipSubtypeNames,
                                                           List<String>     end1EntityGUIDs,
                                                           String           end1EntityTypeName,
                                                           List<String>     end2EntityGUIDs,
                                                           String           end2EntityTypeName,
                                                           EndMatchCriteria endMatchCriteria,
                                                           SearchProperties searchProperties,
                                                           QueryOptions     queryOptions,
                                                           boolean          pushDown) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        return delegate.countRelationshipsBetweenMetadataElements(userId, relationshipTypeName, relationshipSubtypeNames, end1EntityGUIDs, end1EntityTypeName, end2EntityGUIDs, end2EntityTypeName, endMatchCriteria, searchProperties, queryOptions, pushDown);
    }


    /**
     * Retrieve the relationship using its unique identifier.
     *
     * @param userId caller's userId
     * @param relationshipGUID unique identifier for the relationship
     * @param getOptions multiple options to control the query
     *
     * @return relationship properties
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public OpenMetadataRelationship getRelationshipByGUID(String     userId,
                                                           String     relationshipGUID,
                                                           GetOptions getOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        return delegate.getRelationshipByGUID(userId, relationshipGUID, getOptions);
    }


    /**
     * Return each of the versions of a relationship.
     *
     * @param userId caller's userId
     * @param relationshipGUID            unique identifier for the relationship
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public OpenMetadataRelationshipList getRelationshipHistory(String                 userId,
                                                                String                 relationshipGUID,
                                                                HistoricalQueryOptions queryOptions) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException
    {
        return delegate.getRelationshipHistory(userId, relationshipGUID, queryOptions);
    }


    /**
     * Update the properties of a specific metadata element.  The properties must match the type definition associated with the
     * metadata element when it was created.  However, it is possible to update a few properties, or replace all them by
     * the value used in the replaceProperties flag.
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param updateOptions provides a structure for the additional options when updating an element.
     * @param properties new properties for the metadata element
     *
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException either the unique identifier or the properties are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public boolean updateMetadataElementInStore(String            userId,
                                                String            metadataElementGUID,
                                                UpdateOptions     updateOptions,
                                                ElementProperties properties) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        return delegate.updateMetadataElementInStore(userId, metadataElementGUID, updateOptions, properties);
    }


    /**
     * Update the zone membership to increase its visibility.  The publishZones are defined in the caller's account in the user directory and replace the element's current zones; an empty list removes all zones.  The request fails with UserNotAuthorizedException if the account does not define publishZones.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void publishMetadataElement(String                userId,
                                       String                metadataElementGUID,
                                       MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        delegate.publishMetadataElement(userId, metadataElementGUID, metadataSourceOptions);
    }


    /**
     * Update the zone membership to reduce its visibility.  The defaultZones are defined in the caller's account in the user directory and replace the element's current zones; an empty list removes all zones.  The request fails with UserNotAuthorizedException if the account does not define defaultZones.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void withdrawMetadataElement(String                userId,
                                        String                metadataElementGUID,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        delegate.withdrawMetadataElement(userId, metadataElementGUID, metadataSourceOptions);
    }


    /**
     * Undo the last update to a metadata element, restoring its previous version.  Undo works on the one element.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the element has no previous version
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void undoMetadataElementUpdate(String                userId,
                                          String                metadataElementGUID,
                                          MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              UserNotAuthorizedException,
                                                                                              PropertyServerException
    {
        delegate.undoMetadataElementUpdate(userId, metadataElementGUID, metadataSourceOptions);
    }


    /**
     * Reverse the delete or archive that removed a metadata element.  Everything the same delete or archive changed -
     * the members a cascaded delete removed, the elements an archive classified - is restored with it.  A purged element
     * can not be restored.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the element is neither deleted nor archived
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void restoreMetadataElementInStore(String                userId,
                                              String                metadataElementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        delegate.restoreMetadataElementInStore(userId, metadataElementGUID, metadataSourceOptions);
    }


    /**
     * Check, and correct, the governance zones and anchor ownership held in Anchors classifications.  These record the zones that
     * govern each element - its own if it has a ZoneMembership classification, otherwise its anchor's - and are
     * used to filter searches by the zones the caller can read.  They can be out of date in a repository populated
     * before the server maintained them, or for elements loaded from an open metadata archive.  With a unique
     * identifier, the element is checked, and if it is an anchor, so are its members.  With null, every element in
     * the repository is checked.  Each correction is sent to the repository that owns the classification, as
     * recorded in its header: its home metadata collection, or for metadata from an external source, the cohort
     * member that replicates it.  Reference copies are therefore corrected through the cohort member that owns
     * them, which then sends the change to the other members.  An element that can not be checked or corrected,
     * for example because that member is not connected, is logged by the server and the check moves on; once
     * every element has been checked, the request fails with PropertyServerException if there were any.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the element to check, or null for the whole repository
     * @param metadataSourceOptions  options to control access to open metadata
     * @return number of Anchors classifications that were corrected
     *
     * @throws InvalidParameterException  the element is not known or not visible to the caller
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store, or some elements could not be corrected
     */
    @Override
    public long resynchronizeAnchorsZoneMembership(String                userId,
                                                   String                metadataElementGUID,
                                                   MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        return delegate.resynchronizeAnchorsZoneMembership(userId, metadataElementGUID, metadataSourceOptions);
    }


    /**
     * Undo the last update to a relationship, restoring its previous properties.
     *
     * @param userId                 caller's userId
     * @param relationshipGUID       unique identifier of the relationship
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the relationship has no previous version
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void undoRelationshipUpdate(String                userId,
                                       String                relationshipGUID,
                                       MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        delegate.undoRelationshipUpdate(userId, relationshipGUID, metadataSourceOptions);
    }


    /**
     * Restore a soft-deleted relationship.  Both its ends must be active.
     *
     * @param userId                 caller's userId
     * @param relationshipGUID       unique identifier of the relationship
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the relationship is not deleted, or one of its ends is not active
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void restoreRelationshipInStore(String                userId,
                                           String                relationshipGUID,
                                           MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        delegate.restoreRelationshipInStore(userId, relationshipGUID, metadataSourceOptions);
    }


    /**
     * Update the effectivity dates control the visibility of the element through specific APIs.
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void updateMetadataElementEffectivityInStore(String                userId,
                                                        String                metadataElementGUID,
                                                        MetadataSourceOptions metadataSourceOptions,
                                                        Date                  effectiveFrom,
                                                        Date                  effectiveTo) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        delegate.updateMetadataElementEffectivityInStore(userId, metadataElementGUID, metadataSourceOptions, effectiveFrom, effectiveTo);
    }


    /**
     * Delete a specific metadata element.
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param deleteOptions options for a delete request
     *
     * @throws InvalidParameterException the unique identifier is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void deleteMetadataElementInStore(String        userId,
                                             String        metadataElementGUID,
                                             DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                 UserNotAuthorizedException,
                                                                                 PropertyServerException
    {
        delegate.deleteMetadataElementInStore(userId, metadataElementGUID, deleteOptions);
    }


    /**
     * Archive a specific metadata element.
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param deleteOptions description of the archiving process
     *
     * @throws InvalidParameterException the unique identifier is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void archiveMetadataElementInStore(String        userId,
                                              String        metadataElementGUID,
                                              DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        delegate.archiveMetadataElementInStore(userId, metadataElementGUID, deleteOptions);
    }


    /**
     * Add a new classification to the metadata element.  Note that only one classification with the same name can be attached to
     * a metadata element.
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName name of the classification to add (if the classification is already present then use reclassify)
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties properties to store in the new classification.  These must conform to the valid properties associated with the
     *                   classification name
     *
     * @throws InvalidParameterException the unique identifier or classification name is null or invalid in some way; properties do not match the
     *                                   valid properties associated with the classification's type definition
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void classifyMetadataElementInStore(String                userId,
                                               String                metadataElementGUID,
                                               String                classificationName,
                                               MetadataSourceOptions metadataSourceOptions,
                                               NewElementProperties  properties) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        delegate.classifyMetadataElementInStore(userId, metadataElementGUID, classificationName, metadataSourceOptions, properties);
    }


    /**
     * Update the properties of a classification that is currently attached to a specific metadata element.
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName unique name of the classification to update
     * @param updateOptions provides a structure for the additional options when updating a classification.
     * @param properties new properties for the classification
     *
     * @throws InvalidParameterException the unique identifier or classification name is null or invalid in some way; properties do not match the
     *                                   valid properties associated with the classification's type definition
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void reclassifyMetadataElementInStore(String            userId,
                                                 String            metadataElementGUID,
                                                 String            classificationName,
                                                 UpdateOptions     updateOptions,
                                                 ElementProperties properties) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        delegate.reclassifyMetadataElementInStore(userId, metadataElementGUID, classificationName, updateOptions, properties);
    }


    /**
     * Update the effectivity dates of a specific classification attached to a metadata element.
     * The effectivity dates control the visibility of the classification through specific APIs.
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName unique name of the classification to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void updateClassificationEffectivityInStore(String                userId,
                                                       String                metadataElementGUID,
                                                       String                classificationName,
                                                       MetadataSourceOptions metadataSourceOptions,
                                                       Date                  effectiveFrom,
                                                       Date                  effectiveTo) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        delegate.updateClassificationEffectivityInStore(userId, metadataElementGUID, classificationName, metadataSourceOptions, effectiveFrom, effectiveTo);
    }


    /**
     * Remove the named classification from a specific metadata element.
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName unique name of the classification to remove
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException the unique identifier or classification name is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void declassifyMetadataElementInStore(String                userId,
                                                 String                metadataElementGUID,
                                                 String                classificationName,
                                                 MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                     UserNotAuthorizedException,
                                                                                                     PropertyServerException
    {
        delegate.declassifyMetadataElementInStore(userId, metadataElementGUID, classificationName, metadataSourceOptions);
    }


    /**
     * Create a relationship between two metadata elements.  It is important to put the right element at each end of the relationship
     * according to the type definition since this will affect how the relationship is interpreted.
     *
     * @param userId caller's userId
     * @param relationshipTypeName name of the type of relationship to create.  This will determine the types of metadata elements that can be
     *                             related and the properties that can be associated with this relationship.
     * @param metadataElement1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElement2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param makeAnchorOptions  options to control access to open metadata
     * @param properties the properties of the relationship
     *
     * @return unique identifier of the new relationship
     *
     * @throws InvalidParameterException the unique identifier's of the metadata elements are null or invalid in some way; the properties are
     *                                    not valid for this type of relationship
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public String createRelatedElementsInStore(String                userId,
                                               String                relationshipTypeName,
                                               String                metadataElement1GUID,
                                               String                metadataElement2GUID,
                                               MakeAnchorOptions     makeAnchorOptions,
                                               NewElementProperties  properties) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        return delegate.createRelatedElementsInStore(userId,
                                                     relationshipTypeName,
                                                     metadataElement1GUID,
                                                     metadataElement2GUID,
                                                     makeAnchorOptions,
                                                     this.addDefaultZonesToCatalogTarget(relationshipTypeName, properties));
    }


    /**
     * A catalog target created by a connector that is working with default zones passes those zones on, so the
     * integration connector that works with the catalog target creates its elements in the same zones.  This
     * only happens when the caller has not set the defaultZoneMembership property itself.
     *
     * @param relationshipTypeName type of relationship being created
     * @param properties properties supplied by the caller
     * @return properties to send to the metadata store
     */
    private NewElementProperties addDefaultZonesToCatalogTarget(String               relationshipTypeName,
                                                                NewElementProperties properties)
    {
        final String methodName = "addDefaultZonesToCatalogTarget";

        List<String> defaultZones = this.getDefaultZoneMembership();

        if ((defaultZones == null) || (! OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName.equals(relationshipTypeName)))
        {
            return properties;
        }

        if ((properties != null) && (propertyHelper.getStringArrayProperty(delegate.getServerName(),
                                                                           OpenMetadataProperty.DEFAULT_ZONE_MEMBERSHIP.name,
                                                                           properties,
                                                                           methodName) != null))
        {
            return properties;
        }

        ElementProperties catalogTargetProperties;

        if (properties != null)
        {
            catalogTargetProperties = new ElementProperties(properties);
        }
        else
        {
            catalogTargetProperties = new ElementProperties();
        }

        catalogTargetProperties = propertyHelper.addStringArrayProperty(catalogTargetProperties,
                                                                        OpenMetadataProperty.DEFAULT_ZONE_MEMBERSHIP.name,
                                                                        defaultZones);

        NewElementProperties newProperties = new NewElementProperties(catalogTargetProperties);

        if (properties != null)
        {
            newProperties.setEffectiveFrom(properties.getEffectiveFrom());
            newProperties.setEffectiveTo(properties.getEffectiveTo());
        }

        return newProperties;
    }


    /**
     * Update the properties associated with a relationship.
     *
     * @param userId caller's userId
     * @param relationshipGUID unique identifier of the relationship to update
     * @param updateOptions provides a structure for the additional options when updating a relationship.
     * @param properties new properties for the relationship
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way; the properties are
     *                                    not valid for this type of relationship
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void updateRelationshipInStore(String            userId,
                                          String            relationshipGUID,
                                          UpdateOptions     updateOptions,
                                          ElementProperties properties) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        delegate.updateRelationshipInStore(userId, relationshipGUID, updateOptions, properties);
    }


    /**
     * Update all relationships of a particular type between two metadata elements.
     *
     * @param userId caller's userId
     * @param relationshipTypeName name of the type of relationship to create.  This will determine the types of metadata elements that can be
     *                             related and the properties that can be associated with this relationship.
     * @param metadataElement1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElement2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param updateOptions provides a structure for the additional options when updating a relationship.
     * @param properties new properties for the relationship
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void updateRelatedElementsInStore(String            userId,
                                             String            relationshipTypeName,
                                             String            metadataElement1GUID,
                                             String            metadataElement2GUID,
                                             UpdateOptions     updateOptions,
                                             ElementProperties properties) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        delegate.updateRelatedElementsInStore(userId, relationshipTypeName, metadataElement1GUID, metadataElement2GUID, updateOptions, properties);
    }


    /**
     * Update the effectivity dates of a specific relationship between metadata elements.
     * The effectivity dates control the visibility of the classification through specific APIs.
     *
     * @param userId caller's userId
     * @param relationshipGUID unique identifier of the relationship to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void updateRelationshipEffectivityInStore(String                userId,
                                                     String                relationshipGUID,
                                                     MetadataSourceOptions metadataSourceOptions,
                                                     Date                  effectiveFrom,
                                                     Date                  effectiveTo) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        delegate.updateRelationshipEffectivityInStore(userId, relationshipGUID, metadataSourceOptions, effectiveFrom, effectiveTo);
    }


    /**
     * Delete a relationship between two metadata elements.
     *
     * @param userId caller's userId
     * @param relationshipGUID unique identifier of the relationship to delete
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void deleteRelationshipInStore(String        userId,
                                          String        relationshipGUID,
                                          DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                              UserNotAuthorizedException,
                                                                              PropertyServerException
    {
        delegate.deleteRelationshipInStore(userId, relationshipGUID, deleteOptions);
    }


    /**
     * Delete all relationships of a particular type between two metadata elements.
     *
     * @param userId caller's userId
     * @param relationshipTypeName name of the type of relationship to create.  This will determine the types of metadata elements that can be
     *                             related and the properties that can be associated with this relationship.
     * @param metadataElement1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElement2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void detachRelatedElementsInStore(String        userId,
                                             String        relationshipTypeName,
                                             String        metadataElement1GUID,
                                             String        metadataElement2GUID,
                                             DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                 UserNotAuthorizedException,
                                                                                 PropertyServerException
    {
        delegate.detachRelatedElementsInStore(userId, relationshipTypeName, metadataElement1GUID, metadataElement2GUID, deleteOptions);
    }


    /**
     * Retrieve the reference data for this element.
     *
     * @param userId calling user
     * @param elementGUID element to query
     * @return map of reference data
     * @throws InvalidParameterException bad parameter
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException authorization issue
     */
    @Override
    public Map<String, List<SpecificationProperty>> getSpecification(String userId,
                                                                     String elementGUID) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        return delegate.getSpecification(userId, elementGUID);
    }


    /**
     * Return the changes made to open metadata since a watermark, oldest first.  Each change is a new version of
     * an element, relationship or classification.  The result includes the watermark to pass on the next
     * request, so that the caller can follow the changes without missing or repeating one.  A change that
     * alters what was previously understood to be true - a restore, an element marked as superseded, or
     * effectivity dates set in the past - is marked as a restatement.
     * <br><br>
     * A change appears once it has settled, which is a few seconds after it was made.  Purged elements,
     * relationships and classifications do not appear: a purge leaves nothing behind.
     *
     * @param userId caller's userId
     * @param watermark the nextWatermark returned by the previous request - null to start from the earliest change
     * @param toTime the time to stop at - null for all the changes that have settled
     * @param maxChanges the number of changes wanted - 0 for the default.  More are returned if more changes
     *                   than this were made at the same time.
     * @return the changes and the next watermark
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store, or it does not keep the versions
     *                                 of its elements
     */
    @Override
    public OpenMetadataChangeList getMetadataChanges(String userId,
                                                     Date   watermark,
                                                     Date   toTime,
                                                     int    maxChanges) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        return delegate.getMetadataChanges(userId, watermark, toTime, maxChanges);
    }


    /**
     * Change the unique identifier of a metadata element.  This is used if two different elements are discovered to
     * have the same unique identifier.  The request is routed to the repository that is the home of the element.
     *
     * @param userId                  caller's userId
     * @param metadataElementGUID     current unique identifier of the metadata element
     * @param metadataSourceOptions   options to control access to open metadata
     * @param newMetadataElementGUID  new unique identifier for the metadata element
     *
     * @throws InvalidParameterException  either of the unique identifiers is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reIdentifyMetadataElementInStore(String                userId,
                                                 String                metadataElementGUID,
                                                 MetadataSourceOptions metadataSourceOptions,
                                                 String                newMetadataElementGUID) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        delegate.reIdentifyMetadataElementInStore(userId, metadataElementGUID, metadataSourceOptions, newMetadataElementGUID);
    }


    /**
     * Change the type of a metadata element.  Typically, this action is taken to move an element's type to either a
     * supertype (so the subtype can be deleted) or a new subtype (so additional properties can be added).  The request
     * is routed to the repository that is the home of the element.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param newTypeName            name of the new type for the metadata element
     *
     * @throws InvalidParameterException  the unique identifier or the new type name is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reTypeMetadataElementInStore(String                userId,
                                             String                metadataElementGUID,
                                             MetadataSourceOptions metadataSourceOptions,
                                             String                newTypeName) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        delegate.reTypeMetadataElementInStore(userId, metadataElementGUID, metadataSourceOptions, newTypeName);
    }


    /**
     * Change the home repository of a metadata element.  This action is taken, for example, if the original home
     * repository becomes permanently unavailable, or if the user community updating this element moves to working
     * from a different repository in the open metadata repository cohort.
     *
     * @param userId                        caller's userId
     * @param metadataElementGUID           unique identifier of the metadata element to update
     * @param metadataSourceOptions         options to control access to open metadata
     * @param newHomeMetadataCollectionId   unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     *
     * @throws InvalidParameterException  the unique identifier or the new home identifier is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reHomeMetadataElementInStore(String                userId,
                                             String                metadataElementGUID,
                                             MetadataSourceOptions metadataSourceOptions,
                                             String                newHomeMetadataCollectionId,
                                             String                newHomeMetadataCollectionName) throws InvalidParameterException,
                                                                                                         UserNotAuthorizedException,
                                                                                                         PropertyServerException
    {
        delegate.reHomeMetadataElementInStore(userId, metadataElementGUID, metadataSourceOptions, newHomeMetadataCollectionId, newHomeMetadataCollectionName);
    }


    /**
     * Change the unique identifier of a relationship.  This is used if two different relationships are discovered to
     * have the same unique identifier.  The request is routed to the repository that is the home of the relationship.
     *
     * @param userId                 caller's userId
     * @param relationshipGUID       current unique identifier of the relationship
     * @param metadataSourceOptions  options to control access to open metadata
     * @param newRelationshipGUID    new unique identifier for the relationship
     *
     * @throws InvalidParameterException  either of the unique identifiers is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reIdentifyRelationshipInStore(String                userId,
                                              String                relationshipGUID,
                                              MetadataSourceOptions metadataSourceOptions,
                                              String                newRelationshipGUID) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        delegate.reIdentifyRelationshipInStore(userId, relationshipGUID, metadataSourceOptions, newRelationshipGUID);
    }


    /**
     * Change the type of a relationship.  Typically, this action is taken to move a relationship's type to either a
     * supertype (so the subtype can be deleted) or a new subtype (so additional properties can be added).  The request
     * is routed to the repository that is the home of the relationship.
     *
     * @param userId                 caller's userId
     * @param relationshipGUID       unique identifier of the relationship to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param newTypeName            name of the new type for the relationship
     *
     * @throws InvalidParameterException  the unique identifier or the new type name is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reTypeRelationshipInStore(String                userId,
                                          String                relationshipGUID,
                                          MetadataSourceOptions metadataSourceOptions,
                                          String                newTypeName) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        delegate.reTypeRelationshipInStore(userId, relationshipGUID, metadataSourceOptions, newTypeName);
    }


    /**
     * Change the home repository of a relationship.  This action is taken, for example, if the original home
     * repository becomes permanently unavailable, or if the user community updating this relationship moves to
     * working from a different repository in the open metadata repository cohort.
     *
     * @param userId                        caller's userId
     * @param relationshipGUID              unique identifier of the relationship to update
     * @param metadataSourceOptions         options to control access to open metadata
     * @param newHomeMetadataCollectionId   unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     *
     * @throws InvalidParameterException  the unique identifier or the new home identifier is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reHomeRelationshipInStore(String                userId,
                                          String                relationshipGUID,
                                          MetadataSourceOptions metadataSourceOptions,
                                          String                newHomeMetadataCollectionId,
                                          String                newHomeMetadataCollectionName) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        delegate.reHomeRelationshipInStore(userId, relationshipGUID, metadataSourceOptions, newHomeMetadataCollectionId, newHomeMetadataCollectionName);
    }


    /**
     * Create or update the translation for a particular language/locale for a metadata element.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier of the element that this translation is related to
     * @param initialClassifications    map of classifications to add to the new translation
     * @param translationDetail properties of the translation
     *
     * @throws InvalidParameterException  the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the service is not able to access the element
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public void setTranslation(String            userId,
                               String            elementGUID,
                               Map<String, ClassificationProperties> initialClassifications,
                               TranslationDetailProperties translationDetail) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        delegate.setTranslation(userId, elementGUID, initialClassifications, translationDetail);
    }


    /**
     * Remove the translation for a particular language/locale for a metadata element.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier of the element that this translation is related to
     * @param language language requested
     * @param locale optional locale to qualify which translation if there are multiple translations for the language.
     *
     * @throws InvalidParameterException  the language is null or not known or not unique (add locale)
     * @throws UserNotAuthorizedException the service is not able to access the element
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public void clearTranslation(String userId,
                                 String elementGUID,
                                 String language,
                                 String locale) throws InvalidParameterException,
                                                       UserNotAuthorizedException,
                                                       PropertyServerException
    {
        delegate.clearTranslation(userId, elementGUID, language, locale);
    }


    /**
     * Retrieve the translation for the matching language/locale.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier of the element that this translation is related to
     * @param language language requested
     * @param locale optional locale to qualify which translation if there are multiple translations for the language.
     *
     * @return the properties of the translation or null if there is none
     *
     * @throws InvalidParameterException  the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the service is not able to access the element
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public TranslationDetailProperties getTranslation(String userId,
                                                      String elementGUID,
                                                      String language,
                                                      String locale) throws InvalidParameterException,
                                                                  UserNotAuthorizedException,
                                                                  PropertyServerException
    {
        return delegate.getTranslation(userId, elementGUID, language, locale);
    }


    /**
     * Retrieve all translations associated with a metadata element.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier of the element that this translation is related to
     * @param startFrom  index of the list to start from (0 for start)
     * @param pageSize   maximum number of elements to return
     *
     * @return list of translation properties or null if there are none
     *
     * @throws InvalidParameterException  the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the service is not able to access the element
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<TranslationDetailProperties> getTranslations(String userId,
                                                             String elementGUID,
                                                             int    startFrom,
                                                             int    pageSize) throws InvalidParameterException,
                                                                           UserNotAuthorizedException,
                                                                           PropertyServerException
    {
        return delegate.getTranslations(userId, elementGUID, startFrom, pageSize);
    }
}
