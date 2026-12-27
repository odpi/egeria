/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.integration.context;


import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.client.ConnectedAssetClient;
import org.odpi.openmetadata.frameworks.integration.bitol.BitolDocumentListener;
import org.odpi.openmetadata.frameworks.integration.bitol.BitolDocumentManager;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContract;
import org.odpi.openmetadata.frameworks.integration.bitol.odps.DataProduct;
import org.odpi.openmetadata.frameworks.integration.dcat.DcatDocumentListener;
import org.odpi.openmetadata.frameworks.integration.dcat.DcatDocumentManager;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageEventListener;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageListenerManager;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageDataSetEvent;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageJobEvent;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageRunEvent;
import org.odpi.openmetadata.frameworks.opengovernance.client.GovernanceConfiguration;
import org.odpi.openmetadata.frameworks.opengovernance.client.OpenGovernanceClient;
import org.odpi.openmetadata.frameworks.opengovernance.connectorcontext.NotificationManagerClient;
import org.odpi.openmetadata.frameworks.opengovernance.connectorcontext.StewardshipAction;
import org.odpi.openmetadata.frameworks.opengovernance.properties.CatalogTarget;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.DefaultZoneOpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementOriginCategory;
import org.odpi.openmetadata.frameworks.openmetadata.enums.PermittedSynchronization;
import org.odpi.openmetadata.frameworks.openmetadata.events.OpenMetadataEventClient;
import org.odpi.openmetadata.frameworks.openmetadata.events.OpenMetadataEventListener;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * IntegrationContext is the base class for the integration context provided to the integration connector to provide access to open metadata
 * services.  Each integration service specializes this class to provide the method appropriate for the particular type of technology it
 * is supporting.
 * This base class supports the common methods available to all types of integration connectors.
 */
public class IntegrationContext extends ConnectorContextBase
{
    protected final OpenMetadataEventClient    openMetadataEventClient;
    private final   OpenLineageListenerManager openLineageListenerManager;

    /*
     * The listeners registered through this context, so that they can be removed when the connector is disconnected.
     */
    private final List<OpenLineageEventListener> openLineageListeners = new ArrayList<>();
    private final List<BitolDocumentListener>    bitolListeners       = new ArrayList<>();
    private final List<DcatDocumentListener>     dcatListeners        = new ArrayList<>();
    private final   BitolDocumentManager       bitolDocumentManager;
    private final   DcatDocumentManager        dcatDocumentManager;

    protected final OpenGovernanceClient      openGovernanceClient;
    protected final ConnectedAssetClient      connectedAssetClient;
    protected final GovernanceConfiguration   governanceConfiguration;
    protected final StewardshipAction         stewardshipAction;
    protected final NotificationManagerClient notificationManagerClient;
    private final   ConnectedAssetContext     connectedAssetContext;
    private final   Map<String, String>       externalSourceCache = new HashMap<>();

    protected final PermittedSynchronization permittedSynchronization;

    private boolean isRefreshInProgress      = false;
    private long    minMinutesBetweenRefresh = 0;

    private boolean listenerRegistered = false;

    /**
     * Constructor handles standard values for all integration contexts.
     *
     * @param localServerName           name of local server
     * @param localServiceName          name of the service to call
     * @param externalSourceGUID        metadata collection unique id
     * @param externalSourceName        metadata collection unique name
     * @param connectorId               unique identifier of the connector (used to configure the event listener)
     * @param connectorName             name of connector from config
     * @param connectorUserId           userId for the connector
     * @param connectorGUID             unique identifier of the integration connector entity (maybe null)
     * @param generateIntegrationReport should the connector generate integration reports?
     * @param permittedSynchronization  enum
     * @param openMetadataClient        client to access open metadata store
     * @param openMetadataEventClient   client to access open metadata events
     * @param connectedAssetClient      client for working with connectors
     * @param openLineageListenerManager distributes open lineage events to listeners
     * @param bitolDocumentManager distributes Bitol documents (ODCS data contracts and ODPS data products) to listeners
     * @param dcatDocumentManager distributes DCAT documents to listeners
     * @param governanceConfiguration   client for managing catalog targets
     * @param openGovernanceClient      client for initiating governance actions
     * @param auditLog                  logging destination
     * @param maxPageSize               max elements that can be returned on a query
     * @param deleteMethod              default delete method
     */
    public IntegrationContext(String                     localServerName,
                              String                     localServiceName,
                              String                     externalSourceGUID,
                              String                     externalSourceName,
                              String                     connectorId,
                              String                     connectorName,
                              String                     connectorUserId,
                              String                     connectorGUID,
                              boolean                    generateIntegrationReport,
                              PermittedSynchronization   permittedSynchronization,
                              OpenMetadataClient         openMetadataClient,
                              OpenMetadataEventClient    openMetadataEventClient,
                              ConnectedAssetClient       connectedAssetClient,
                              OpenLineageListenerManager openLineageListenerManager,
                              BitolDocumentManager       bitolDocumentManager,
                              DcatDocumentManager        dcatDocumentManager,
                              GovernanceConfiguration    governanceConfiguration,
                              OpenGovernanceClient       openGovernanceClient,
                              AuditLog                   auditLog,
                              int                        maxPageSize,
                              DeleteMethod               deleteMethod)
    {
        super(localServerName,
              localServiceName,
              externalSourceGUID,
              externalSourceName,
              connectorId,
              connectorName,
              connectorUserId,
              connectorGUID,
              generateIntegrationReport,
              openMetadataClient,
              auditLog,
              maxPageSize,
              deleteMethod);

        this.openLineageListenerManager = openLineageListenerManager;
        this.bitolDocumentManager       = bitolDocumentManager;
        this.dcatDocumentManager        = dcatDocumentManager;
        this.governanceConfiguration    = governanceConfiguration;
        this.openGovernanceClient       = openGovernanceClient;
        this.connectedAssetClient       = connectedAssetClient;
        this.permittedSynchronization   = permittedSynchronization;

        this.openMetadataEventClient = openMetadataEventClient;

        this.connectedAssetContext = new ConnectedAssetContext(connectorUserId, connectedAssetClient);


        this.stewardshipAction = new StewardshipAction(this,
                                                       localServerName,
                                                       localServiceName,
                                                       connectorUserId,
                                                       connectorGUID,
                                                       externalSourceGUID,
                                                       externalSourceName,
                                                       openGovernanceClient,
                                                       auditLog,
                                                       maxPageSize);

        this.notificationManagerClient = new NotificationManagerClient(this,
                                                                       localServerName,
                                                                       localServiceName,
                                                                       connectorUserId,
                                                                       connectorGUID,
                                                                       externalSourceGUID,
                                                                       externalSourceName,
                                                                       this.openMetadataClient,
                                                                       openGovernanceClient,
                                                                       auditLog,
                                                                       maxPageSize);
    }


    /**
     * Return a new context for a configured catalog target.  The elements that the connector creates through
     * this context are placed in the catalog target's default zones (if any).
     *
     * @param requestedCatalogTarget details of the catalog target configuration
     * @return new context with the correct external source
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public CatalogTargetContext getCatalogTargetContext(CatalogTarget requestedCatalogTarget) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        String metadataSourceName = requestedCatalogTarget.getMetadataCollectionQualifiedName();

        if (metadataSourceName == null)
        {
            metadataSourceName = externalSourceName; // default to the value set up for the connector in RegisteredIntegrationConnector
        }

        String metadataSourceGUID = getMetadataSourceGUID(metadataSourceName,
                                                          requestedCatalogTarget.getCatalogTargetElement());

        return new CatalogTargetContext(localServerName,
                                        localServiceName,
                                        metadataSourceGUID,
                                        metadataSourceName,
                                        connectorInstanceId,
                                        connectorName,
                                        connectorUserId,
                                        connectorGUID,
                                        generateIntegrationReport,
                                        requestedCatalogTarget.getPermittedSynchronization(),
                                        new DefaultZoneOpenMetadataClient(openMetadataClient,
                                                                          requestedCatalogTarget.getDefaultZoneMembership()),
                                        openMetadataEventClient,
                                        connectedAssetClient,
                                        openLineageListenerManager,
                                        bitolDocumentManager,
                                        dcatDocumentManager,
                                        governanceConfiguration,
                                        openGovernanceClient,
                                        auditLog,
                                        maxPageSize,
                                        requestedCatalogTarget.getDeleteMethod());
    }


    /* ======================================================================================
     * Register a listener to receive open lineage events.
     */

    /**
     * The listener is implemented by the integration connector.  Once it is registered with the context, its processOpenLineageRunEvent()
     * method is called each time an open lineage event is published to the integration daemon.
     *
     * @param listener listener to call
     */
    public synchronized void registerOpenLineageListener(OpenLineageEventListener listener)
    {
        openLineageListenerManager.registerListener(listener);
        openLineageListeners.add(listener);
    }


    /**
     * Remove the listeners that the connector registered for open lineage events, Bitol documents and DCAT
     * documents, and then disconnect the context.  Without this, a connector that is restarted (for example
     * because its configuration properties have been updated) carries on receiving events through the instance
     * that was replaced, as well as through the new one.
     */
    @Override
    public synchronized void disconnect()
    {
        for (OpenLineageEventListener listener : openLineageListeners)
        {
            openLineageListenerManager.unregisterListener(listener);
        }

        openLineageListeners.clear();

        for (BitolDocumentListener listener : bitolListeners)
        {
            bitolDocumentManager.unregisterListener(listener);
        }

        bitolListeners.clear();

        for (DcatDocumentListener listener : dcatListeners)
        {
            dcatDocumentManager.unregisterDcatListener(listener);
        }

        dcatListeners.clear();

        super.disconnect();
    }


    /**
     * Called each time an integration connector wishes to publish an open lineage run event.  The event is formatted and passed to each of the
     * registered open lineage event listeners.
     *
     * @param rawEvent json payload to send for the event
     */
    public void publishOpenLineageRunEvent(String rawEvent)
    {
        openLineageListenerManager.publishOpenLineageRunEvent(rawEvent);
    }


    /**
     * Called each time an open lineage run event is published to the integration daemon.  The integration connector is able to
     * work with the formatted event using the Egeria beans or reformat the open lineage run event using the supplied open lineage backend beans
     * or another set of beans.
     *
     * @param event bean for the event
     */
    public void publishOpenLineageRunEvent(OpenLineageRunEvent event)
    {
        openLineageListenerManager.publishOpenLineageRunEvent(event);
    }


    /**
     * Called each time an open lineage job event is published to the integration daemon as a bean.  The event is
     * delivered to each of the registered listeners.
     *
     * @param event bean for the event
     */
    public void publishOpenLineageJobEvent(OpenLineageJobEvent event)
    {
        openLineageListenerManager.publishOpenLineageJobEvent(event);
    }


    /* ======================================================================================
     * DCAT documents describing catalogs, datasets and data services.
     */

    /**
     * The listener is implemented by the integration connector.  Once it is registered with the context, its processDcatDocument()
     * method is called each time a DCAT document is published to the integration daemon.
     *
     * @param listener listener to call
     */
    public synchronized void registerDcatListener(DcatDocumentListener listener)
    {
        dcatDocumentManager.registerDcatListener(listener);
        dcatListeners.add(listener);
    }


    /**
     * Called when an integration connector wishes to publish a DCAT document.  The document is parsed and passed to each of the
     * registered DCAT document listeners.
     *
     * @param rawDocument JSON-LD payload
     */
    public void publishDcatDocument(String rawDocument)
    {
        dcatDocumentManager.publishDcatDocument(rawDocument);
    }


    /* ======================================================================================
     * Register a listener to receive Bitol documents (ODCS data contracts and ODPS data products).
     */

    /**
     * The listener is implemented by the integration connector.  Once it is registered with the context, its processDataContract()
     * and processDataProduct() methods are called each time a Bitol document is published to the integration daemon.
     *
     * @param listener listener to call
     */
    public synchronized void registerBitolListener(BitolDocumentListener listener)
    {
        bitolDocumentManager.registerListener(listener);
        bitolListeners.add(listener);
    }


    /**
     * Called each time an open lineage dataset event is published to the integration daemon as a bean.  The event is
     * delivered to each of the registered listeners.
     *
     * @param event bean for the event
     */
    public void publishOpenLineageDataSetEvent(OpenLineageDataSetEvent event)
    {
        openLineageListenerManager.publishOpenLineageDataSetEvent(event);
    }


    /**
     * Called when an integration connector wishes to publish a Bitol document of either kind.  The document is parsed, routed by
     * its kind property and passed to each of the registered Bitol document listeners.
     *
     * @param rawDocument YAML or JSON payload
     */
    public void publishBitolDocument(String rawDocument)
    {
        bitolDocumentManager.publishBitolDocument(rawDocument);
    }


    /**
     * Called when an integration connector wishes to publish an Open Data Contract Standard (ODCS) data contract.  The document is
     * parsed and passed to each of the registered Bitol document listeners.
     *
     * @param rawDocument YAML or JSON payload
     */
    public void publishDataContract(String rawDocument)
    {
        bitolDocumentManager.publishDataContract(rawDocument);
    }


    /**
     * Called when an integration connector wishes to publish an Open Data Contract Standard (ODCS) data contract.  The bean is
     * serialized and passed, with the bean, to each of the registered Bitol document listeners.
     *
     * @param dataContract bean for the document
     */
    public void publishDataContract(DataContract dataContract)
    {
        bitolDocumentManager.publishDataContract(dataContract);
    }


    /**
     * Called when an integration connector wishes to publish an Open Data Product Standard (ODPS) data product.  The document is
     * parsed and passed to each of the registered Bitol document listeners.
     *
     * @param rawDocument YAML or JSON payload
     */
    public void publishDataProduct(String rawDocument)
    {
        bitolDocumentManager.publishDataProduct(rawDocument);
    }


    /**
     * Called when an integration connector wishes to publish an Open Data Product Standard (ODPS) data product.  The bean is
     * serialized and passed, with the bean, to each of the registered Bitol document listeners.
     *
     * @param dataProduct bean for the document
     */
    public void publishDataProduct(DataProduct dataProduct)
    {
        bitolDocumentManager.publishDataProduct(dataProduct);
    }


    /**
     * Called when an integration connector wishes to publish an Open Data Contract Standard (ODCS) data contract that it
     * generated from open metadata.  The bean is serialized and passed to each of the registered Bitol document listeners
     * except those that catalogue documents into open metadata, since the document describes elements that are already
     * catalogued.
     *
     * @param dataContract bean for the document
     */
    public void publishGeneratedDataContract(DataContract dataContract)
    {
        bitolDocumentManager.publishGeneratedDataContract(dataContract);
    }


    /**
     * Called when an integration connector wishes to publish an Open Data Product Standard (ODPS) data product that it
     * generated from open metadata.  The bean is serialized and passed to each of the registered Bitol document listeners
     * except those that catalogue documents into open metadata, since the document describes elements that are already
     * catalogued.
     *
     * @param dataProduct bean for the document
     */
    public void publishGeneratedDataProduct(DataProduct dataProduct)
    {
        bitolDocumentManager.publishGeneratedDataProduct(dataProduct);
    }


    /* ========================================================
     * Configuration information
     */

    /**
     * Return the permitted synchronization direction.  This setting may affect which method in the context are available to the integration
     * connector.
     *
     * @return permittedSynchronization enum
     */
    public PermittedSynchronization getPermittedSynchronization()
    {
        return permittedSynchronization;
    }


    /**
     * Determine whether a particular element should be catalogued.  The include list takes precedent over
     * the exclude list.
     *
     * @param elementName   name of the element
     * @param excludedNames list of names to exclude (null means ignore value)
     * @param includedNames list of names to include (null, or a list containing "*", means ignore value)
     * @return flag indicating whether to work with the database
     */
    public boolean elementShouldBeCatalogued(String       elementName,
                                             List<String> excludedNames,
                                             List<String> includedNames)
    {
        if (elementName == null)
        {
            return false;
        }

        if ((includedNames != null) && (! includedNames.contains("*")))
        {
            return includedNames.contains(elementName);
        }
        else if (excludedNames != null)
        {
            return !excludedNames.contains(elementName);
        }

        return true;
    }



    /* ========================================================
     * Register for inbound events from the Open Metadata OutTopic
     */


    /**
     * Return a flag indicating whether a listener has been registered or not.
     *
     * @return true means the listener has been successfully registered
     */
    public boolean noListenerRegistered()
    {
        return !listenerRegistered;
    }


    /**
     * Register a listener object that will be passed each of the events published by
     * the Open Metadata Server.
     *
     * @param listener listener object
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void registerListener(OpenMetadataEventListener listener) throws InvalidParameterException,
                                                                            PropertyServerException,
                                                                            UserNotAuthorizedException
    {
        openMetadataEventClient.registerListener(connectorUserId, listener);
        this.listenerRegistered = true;
    }


    /**
     * Return the connected asset context that support an integration connector working with assets and their connectors.
     *
     * @return connected asset context
     */
    public ConnectedAssetContext getConnectedAssetContext()
    {
        return connectedAssetContext;
    }


    /**
     * Return the stewardship action that support an integration connector activating governance actions.
     *
     * @return stewardship action
     */
    public StewardshipAction getStewardshipAction()
    {
        return stewardshipAction;
    }


    /**
     * Return the notification manager that support working with notification types, monitored resources, and subscribers.
     *
     * @return notification manager
     */
    public NotificationManagerClient getNotificationManager()
    {
        return notificationManagerClient;
    }


    /**
     * Return the open governance client.  This supports defining and initiating governance actions,
     * and managing duplicates.
     *
     * @return client
     */
    public OpenGovernanceClient getOpenGovernanceClient()
    {
        return openGovernanceClient;
    }


    /**
     * Return the unique identifier of the element that represents this integration connector in open metadata.
     *
     * @return string guid
     */
    public String getIntegrationConnectorGUID()
    {
        return connectorGUID;
    }


    /**
     * Return the qualified name of the software capability that represents an external source of metadata.
     * Used to control external provenance and as a parent for some asset cataloguing.
     * If null the provenance is LOCAL_COHORT.
     *
     * @return string name
     */
    public String getMetadataSourceQualifiedName()
    {
        return externalSourceName;
    }


    /**
     * Return the guid  of the software capability that represents an external source of metadata.
     * Used to control external provenance and as a parent for some asset cataloguing.
     * If null the provenance is LOCAL_COHORT.
     *
     * @return string name
     */
    public String getMetadataSourceGUID()
    {
        return externalSourceGUID;
    }


    /**
     * Return the unique identifier of metadata collection that corresponds to the qualified name
     * of a software capability,  This qualified name is supplied through open metadata values and may be incorrect
     * which is why any exceptions from retrieving the software capability are passed through to the caller.
     *
     * @param metadataSourceQualifiedName supplied qualified name for the metadata collection
     * @return null or unique identifier of the associated software capability
     * @throws InvalidParameterException  the unique name is null or not known.
     * @throws UserNotAuthorizedException the caller's userId is not able to access the element
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    private String getMetadataSourceGUID(String                  metadataSourceQualifiedName,
                                         OpenMetadataRootElement catalogTargetElement) throws InvalidParameterException,
                                                                                              UserNotAuthorizedException,
                                                                                              PropertyServerException
    {
        if (metadataSourceQualifiedName != null)
        {
            if (externalSourceCache.get(metadataSourceQualifiedName) != null)
            {
                return externalSourceCache.get(metadataSourceQualifiedName);
            }
            else
            {
                AssetClient assetClient = this.getAssetClient(OpenMetadataType.METADATA_COLLECTION.typeName);

                String metadataCollectionGUID = assetClient.setUpMetadataSource(metadataSourceQualifiedName,
                                                                                catalogTargetElement.getElementHeader().getGUID(),
                                                                                connectorName,
                                                                                connectorUserId,
                                                                                ElementOriginCategory.EXTERNAL_SOURCE);

                if (metadataCollectionGUID != null)
                {
                    externalSourceCache.put(metadataSourceQualifiedName, metadataCollectionGUID);

                    return metadataCollectionGUID;
                }
            }
        }

        return null;
    }


    /**
     * Return whether there is a refresh in progress.  This method is used in processEvent() to enable to connector to ignore
     * events while it is running refresh() since many of the events are caused by the refresh process.  Using this flag
     * prevents the connector from processing the same elements multiple times.
     *
     * @return boolean flag
     */
    public boolean noRefreshInProgress()
    {
        return !isRefreshInProgress;
    }


    /**
     * Set up whether the refresh is in progress or not.
     *
     * @param refreshInProgress boolean flag
     */
    public void setRefreshInProgress(boolean refreshInProgress,
                                     long    minMinutesBetweenRefresh)
    {
        isRefreshInProgress = refreshInProgress;
        this.minMinutesBetweenRefresh = minMinutesBetweenRefresh;

        if (connectorActivityReportWriter != null)
        {
            if (refreshInProgress)
            {
                connectorActivityReportWriter.setRefreshStartDate();
            }
            else
            {
                connectorActivityReportWriter.setRefreshEndDate();
            }
        }
    }


    /**
     * Return the time when this refresh started.
     *
     * @return date/time or null if no refresh is in progress.
     */
    public Date getRefreshStartTime()
    {
        if (connectorActivityReportWriter == null)
        {
            return new Date();
        }

        return new Date(connectorActivityReportWriter.getRefreshStartDate().getTime());
    }


    /**
     * Return the time when the next refresh is scheduled to start.
     * This is the earliest time - it may be later if the Integration Daemon is busy.
     *
     * @return date/time or null if no refresh is scheduled.
     */
    public Date getNextScheduledRefreshTime()
    {
        if (minMinutesBetweenRefresh == 0)
        {
            return null;
        }

        if (connectorActivityReportWriter == null)
        {
            return new Date(System.currentTimeMillis() + (minMinutesBetweenRefresh * 60 * 1000));
        }
        else
        {
            return new Date(connectorActivityReportWriter.getRefreshStartDate().getTime() + (minMinutesBetweenRefresh * 60 * 1000));
        }
    }


    /**
     * Return the minimum minutes between refreshes.  This is used to schedule the next refresh.
     *
     * @return long
     */
    public long getMinMinutesBetweenRefresh()
    {
        return minMinutesBetweenRefresh;
    }


    /* ==========================================================================================================
     * Connectors may need to convert names between different naming conventions.  Standards such as the
     * Tabular Data Source exchange names using a canonical format to allow connectors that support different
     * technologies with their own naming conventions to exchange schema information.
     * The methods below provide mechanisms to convert between standard naming conventions and the canonical format.
     *
     * The canonical format has a space between each word, and the first character in each word is capitalized -
     * eg "My Table Name".
     *
     * Snake case is all lower case with underscores between the words - eg "my_table_name".
     *
     * Camel case has the spaces removed from the canonical format.
     * The first character of the first word is lower case; the first character of
     * subsequent works is upper case - eg myTableName.
     *
     * Kebab case is like snake case but uses dashes rather than underscores = eg "my-table-name".
     *
     * Pascal case is like camel case except that the first character of the first word is also upper case - eg "MyTableName".
     */

    /**
     * Convert a canonical name to a name in snake case.  Snake case is all in lower case with underscores between
     * the words.
     *
     * @param name string to convert
     * @return converted string
     */
    public String fromCanonicalToSnakeCase(String name)
    {
        if (name == null || name.isEmpty())
        {
            return name;
        }

        /*
         * The result is used unquoted as a table or column name in SQL, so it has to be a legal identifier:
         * letters, digits and underscores, not starting with a digit.  Replacing only the spaces let anything
         * else through - "Globally Unique Identifier (GUID)" became globally_unique_identifier_(guid), and
         * "Is Case Sensitive?" became is_case_sensitive?, whose question mark a JDBC driver reads as a statement
         * parameter - and every table with such a column failed to be created.  Each run of characters that
         * are not letters or digits becomes a single underscore.  A name that was already legal is unchanged.
         */
        String snakeCase = name.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");

        if (snakeCase.isEmpty())
        {
            snakeCase = "_";
        }
        else if (Character.isDigit(snakeCase.charAt(0)))
        {
            snakeCase = "_" + snakeCase;
        }

        return snakeCase;
    }


    /**
     * Return the supplied name in a canonical format used for this data source.  Each word in the name should be capitalized, with spaces
     * between the words to allow translation between different naming conventions.
     *
     * @param name string to convert
     * @return string
     */
    public String fromSnakeToCanonicalCase(String name)
    {
        if (name == null || name.isEmpty())
        {
            return name;
        }

        StringBuilder converted = new StringBuilder();
        boolean convertNext = true;

        for (Character ch : name.toCharArray())
        {
            if (ch.equals('_'))
            {
                ch = ' ';
                convertNext = true; // next letter should be in upper case
            }
            else if (convertNext)
            {
                ch = Character.toTitleCase(ch);
                convertNext = false;
            }
            else
            {
                ch = Character.toLowerCase(ch);
            }

            converted.append(ch);
        }

        return converted.toString();
    }


    /**
     * Return the camel case form of a canonical name.
     *
     * @param name string to convert
     * @return string
     */
    public String fromCanonicalToCamelCase(String name)
    {
        if (name == null || name.isEmpty())
        {
            return name;
        }

        String newName = name.replaceAll("\\s", "");

        return Character.toLowerCase(newName.charAt(0)) + newName.substring(1);
    }


    /**
     * Return the canonical form of a name in camel case.
     *
     * @param name string to convert
     * @return string
     */
    public String fromCamelToCanonicalCase(String name)
    {
        if (name == null || name.isEmpty())
        {
            return name;
        }

        StringBuilder stringBuilder = new StringBuilder();
        char[] c = name.toCharArray();

        for (char value : c)
        {
            if (stringBuilder.isEmpty())
            {
                /*
                 * Make sure first character is upper case
                 */
                stringBuilder.append(Character.toUpperCase(value));
            }
            else if (Character.isUpperCase(value))
            {
                /*
                 * Insert space before upper case character
                 */
                stringBuilder.append(' ');
                stringBuilder.append(value);
            }
            else
            {
                stringBuilder.append(value);
            }
        }

        return stringBuilder.toString();
    }



    /**
     * Convert a canonical name to a name in kebab case.  Kebab case is all in lower case with dashes between
     * the words.
     *
     * @param name string to convert
     * @return converted string
     */
    public String fromCanonicalToKebabCase(String name)
    {
        if (name == null || name.isEmpty())
        {
            return name;
        }

        return name.replace(' ', '-').toLowerCase();
    }


    /**
     * Return the supplied name in a canonical format used for this data source.
     * Each word in the name should be capitalized, with spaces
     * between the words to allow translation between different naming conventions.
     *
     * @param name string to convert
     * @return string
     */
    public String fromKebabToCanonicalCase(String name)
    {
        if (name == null || name.isEmpty())
        {
            return name;
        }

        StringBuilder converted = new StringBuilder();
        boolean convertNext = true;

        for (Character ch : name.toCharArray())
        {
            if (ch.equals('-'))
            {
                ch = ' ';
                convertNext = true; // next letter should be in upper case
            }
            else if (convertNext)
            {
                ch = Character.toTitleCase(ch);
                convertNext = false;
            }
            else
            {
                ch = Character.toLowerCase(ch);
            }

            converted.append(ch);
        }

        return converted.toString();
    }
}
