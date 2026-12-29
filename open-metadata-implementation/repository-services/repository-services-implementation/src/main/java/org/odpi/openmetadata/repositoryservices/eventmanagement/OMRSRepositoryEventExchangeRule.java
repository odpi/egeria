/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.repositoryservices.eventmanagement;

import org.odpi.openmetadata.adminservices.configuration.properties.OpenMetadataExchangeRule;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntitySummary;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.events.OMRSInstanceEvent;
import org.odpi.openmetadata.repositoryservices.ffdc.OMRSErrorCode;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.OMRSLogicErrorException;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceHeader;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefSummary;
import org.odpi.openmetadata.repositoryservices.localrepository.OMRSLocalRepository;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * OMRSRepositoryEventExchangeRule determines if particular types of events should be exchanged on the OMRS Topic.
 */
public class OMRSRepositoryEventExchangeRule
{
    private final OpenMetadataExchangeRule           exchangeRule;
    private final List<String>                       selectedTypesToProcess = new ArrayList<>();
    private final List<String>                       excludedZones;
    private final List<String>                       includedZones;
    private final OMRSLocalRepository                localRepository;
    private final String                             cohortName;


    /**
     * Constructor provides all the objects used in the event exchange decision.
     *
     * @param exchangeRule enum detailing the types of events to process.
     * @param selectedTypesToProcess supplementary list to support selective processing of events.
     * @param excludedZones governance zones to ignore
     * @param includedZones governance zones to send/receive
     * @param localRepository work with properties
     */
    public OMRSRepositoryEventExchangeRule(OpenMetadataExchangeRule     exchangeRule,
                                           List<TypeDefSummary>         selectedTypesToProcess,
                                           List<String>                 excludedZones,
                                           List<String>                 includedZones,
                                           OMRSLocalRepository          localRepository,
                                           String                       sourceName)
    {
        final String  methodName = "OMRSRepositoryEventExchangeRule constructor";

        /*
         * Validate the supplied parameters.
         */
        if (exchangeRule == null)
        {
            throw new OMRSLogicErrorException(OMRSErrorCode.NULL_EXCHANGE_RULE.getMessageDefinition(methodName,
                                                                                                    sourceName),
                                              this.getClass().getName(),
                                              methodName);
        }

        this.exchangeRule = exchangeRule;

        /*
         * The selected types are loaded into a hash map for easy retrieval.
         */
        if (selectedTypesToProcess != null)
        {
            for (TypeDefSummary  typeDefSummary : selectedTypesToProcess)
            {
                if (typeDefSummary != null)
                {
                    String   typeDefSummaryGUID = typeDefSummary.getGUID();

                    if (typeDefSummaryGUID != null)
                    {
                        this.selectedTypesToProcess.add(typeDefSummaryGUID);
                    }
                }
            }
        }

        if (exchangeRule == OpenMetadataExchangeRule.GOVERNANCE_ZONES)
        {
            this.excludedZones = excludedZones;
            this.includedZones = includedZones;
        }
        else
        {
            this.excludedZones = null;
            this.includedZones = null;
        }

        this.localRepository = localRepository;
        this.cohortName = sourceName;
    }


    /**
     * Determine if TypeDef events should be processed.  TypeDef events are processed unless the rule is set
     * to registration events only.
     *
     * @return boolean flag indicating if the event should be processed.
     */
    public boolean processTypeDefEvents()
    {
        return exchangeRule != OpenMetadataExchangeRule.REGISTRATION_ONLY;
    }


    /**
     * Determine from the type of the instance if an instance event should be processed.
     *
     * @param typeDefGUID unique identifier of the type
     * @param typeDefName unique name of the type
     * @return boolean flag
     */
    public boolean processInstanceEvent(String   typeDefGUID, String   typeDefName)
    {
        if ((exchangeRule == OpenMetadataExchangeRule.REGISTRATION_ONLY) ||
            (exchangeRule == OpenMetadataExchangeRule.JUST_TYPEDEFS))
        {
            /*
             * The rule says not to process instances
             */
            return false;
        }
        else if ((typeDefGUID == null) || (typeDefName == null))
        {
            /*
             * The instance is invalid this will be logged elsewhere.
             */
            return false;
        }
        else
        {
            if (exchangeRule == OpenMetadataExchangeRule.ALL)
            {
                /*
                 * All active types should be processed
                 */
                return true;
            }
            else if (exchangeRule == OpenMetadataExchangeRule.DESELECTED_TYPES)
            {
                /*
                 * All active types should be processed
                 */
                return (! selectedTypesToProcess.contains(typeDefGUID));
            }
            else
            {
                /*
                 * The exchange rule is either SELECTED_TYPES or LEARNED_TYPES. For either, the instance
                 * is processed if its type is in the selectedTypesToProcess list.
                 */
                return selectedTypesToProcess.contains(typeDefGUID);
            }
        }
    }


    /**
     * Determine from the type of the instance if an instance event should be processed.
     *
     * @param typeDefSummary details of the type
     * @return boolean flag
     */
    public boolean processInstanceEvent(TypeDefSummary   typeDefSummary)
    {
        if (typeDefSummary == null)
        {
            return false;
        }
        else
        {
            return this.processInstanceEvent(typeDefSummary.getGUID(), typeDefSummary.getName());
        }
    }


    /**
     * Determine from the type of the instance if an instance event should be processed.
     *
     * @param instance details of the instance to test
     * @return boolean flag
     */
    public boolean processInstanceEvent(InstanceHeader instance)
    {
        if (instance == null)
        {
            return false;
        }
        else
        {
            InstanceType type = instance.getType();

            if (type == null)
            {
                return false;
            }
            else if (this.isZoneRule())
            {
                if (instance instanceof EntitySummary entitySummary)
                {
                    return this.isInPermittedZones(entitySummary);
                }
                else if (instance instanceof Relationship relationship)
                {
                    /*
                     * A relationship includes details of the entities at both ends, so both need to be permitted.
                     */
                    return (relationship.getEntityOneProxy() != null) && (relationship.getEntityTwoProxy() != null) &&
                            (this.isInPermittedZones(relationship.getEntityOneProxy())) &&
                            (this.isInPermittedZones(relationship.getEntityTwoProxy()));
                }
            }

            return this.processInstanceEvent(type.getTypeDefGUID(), type.getTypeDefName());
        }
    }


    /**
     * Determine if an instance event should be processed.  If the rule is based on governance zones then the decision is made
     * from the instance in the event.  Otherwise, it is made from its type.
     *
     * @param event event to test (any event except for a batch, where each instance is tested individually)
     * @return boolean flag
     */
    public boolean processInstanceEvent(OMRSInstanceEvent event)
    {
        if (event == null)
        {
            return false;
        }

        if (this.isZoneRule())
        {
            if (event.getEntity() != null)
            {
                return this.processInstanceEvent(event.getEntity());
            }
            else if (event.getEntityProxy() != null)
            {
                return this.processInstanceEvent(event.getEntityProxy());
            }
            else if (event.getRelationship() != null)
            {
                return this.processInstanceEvent(event.getRelationship());
            }

            /*
             * Purges and refresh requests only identify the instance, so there are no zones to check, and nothing
             * from the instance is disclosed.
             */
            return (event.getTypeDefGUID() != null) && (event.getTypeDefName() != null) && (event.getInstanceGUID() != null);
        }

        return this.processInstanceEvent(event.getTypeDefGUID(), event.getTypeDefName());
    }


    /**
     * Is the decision based on governance zones?
     *
     * @return boolean flag
     */
    private boolean isZoneRule()
    {
        return (excludedZones != null) || (includedZones != null);
    }


    /**
     * Determine if an entity is in the governance zones that are permitted by this rule.  If there is a list of included zones,
     * the entity must be in at least one of them.  If there is a list of excluded zones, the entity must not be in any of them.
     *
     * @param entity entity to test
     * @return boolean flag
     */
    private boolean isInPermittedZones(EntitySummary entity)
    {
        if (localRepository == null)
        {
            /*
             * There is nothing to interpret the zones with, so the entity can not be shown to be permitted.
             */
            return false;
        }

        List<String> zoneMembership = this.getZoneMembership(entity);

        if ((includedZones != null) && ((zoneMembership == null) || (Collections.disjoint(zoneMembership, includedZones))))
        {
            return false;
        }

        return (excludedZones == null) || (zoneMembership == null) || (Collections.disjoint(zoneMembership, excludedZones));
    }


    /**
     * Return the zones that govern an entity.  These are its own zones if it has a ZoneMembership classification.  Otherwise, they are the
     * zones of its anchor, which are recorded in its Anchors classification.  This means that the anchor, which may not
     * be available to this server, does not need to be retrieved.
     *
     * @param entity entity to test
     * @return list of zones or null
     */
    private List<String> getZoneMembership(EntitySummary entity)
    {
        final String methodName = "getZoneMembership";

        Classification governingClassification = null;

        if (entity.getClassifications() != null)
        {
            for (Classification classification : entity.getClassifications())
            {
                if (classification != null)
                {
                    if (OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName.equals(classification.getName()))
                    {
                        governingClassification = classification;
                        break;
                    }
                    else if (OpenMetadataType.ANCHORS_CLASSIFICATION.typeName.equals(classification.getName()))
                    {
                        governingClassification = classification;
                    }
                }
            }
        }

        if (governingClassification == null)
        {
            return null;
        }

        return localRepository.getRepositoryHelper().getStringArrayProperty(cohortName,
                                                                            OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                            governingClassification.getProperties(),
                                                                            methodName);
    }


    /**
     * If the rule is in learning mode, determine if the type of the instance should be added to the list
     * of types being processed.  For this to happen, the instance header must include a valid type, the type
     * must be an active type for this server and not already included in the list.
     * Any errors discovered in the types, of this rule's set up result in a false result.  No diagnostics are
     * created because this method is called very frequently and the errors will be trapped and logged elsewhere.
     *
     * @param instance details of the instance to test
     * @return boolean flag true if the instance should be saved as a learned instance.
     */
    public boolean learnInstanceEvent(InstanceHeader instance)
    {

        if (exchangeRule == OpenMetadataExchangeRule.LEARNED_TYPES)
        {
            InstanceType type = instance.getType();

            if (type != null)
            {
                String  typeDefGUID = type.getTypeDefGUID();

                if (typeDefGUID != null)
                {
                    /*
                     * All active types should be learned and added to the rule so save copies are updated by
                     * incoming events.
                     */
                    if (! selectedTypesToProcess.contains(type.getTypeDefGUID()))
                    {
                        selectedTypesToProcess.add(typeDefGUID);
                    }

                    /*
                     * The instance should be saved if it is not already known.
                     */
                    return true;
                }
            }
        }

        return false; /* rule is not set to LEARNED_TYPES (or a problem with the instance) */
    }
}
