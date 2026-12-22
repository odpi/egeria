/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.governanceservers.enginehostservices.admin;

import org.odpi.openmetadata.adminservices.configuration.properties.EngineConfig;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.ffdc.*;
import org.odpi.openmetadata.frameworks.opengovernance.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.GovernanceEngineProperties;
import org.odpi.openmetadata.frameworkservices.gaf.client.GovernanceConfigurationClient;
import org.odpi.openmetadata.frameworkservices.gaf.client.GovernanceContextClient;
import org.odpi.openmetadata.governanceservers.enginehostservices.ffdc.EngineHostServicesAuditCode;
import org.odpi.openmetadata.governanceservers.enginehostservices.ffdc.EngineHostServicesErrorCode;
import org.odpi.openmetadata.governanceservers.enginehostservices.properties.GovernanceEngineStatus;
import org.odpi.openmetadata.governanceservers.enginehostservices.properties.GovernanceEngineSummary;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The GovernanceEngineHandler is responsible for running governance services on demand.  It is initialized
 * with the configuration for the engine service it supports along with the clients to the metadata store where the
 * definitions of the governance engine are managed.
 */
public abstract class GovernanceEngineHandler
{
    protected EngineConfig            engineConfig;
    protected String                  serverName;         /* Initialized in constructor */
    protected GovernanceContextClient engineActionClient; /* Initialized in constructor */

    protected String                  engineUserId;      /* Initialized in constructor */
    protected AuditLog                auditLog;          /* Initialized in constructor */
    protected int                     maxPageSize;       /* Initialized in constructor */
    protected final String               engineServiceName;      /* Initialized in constructor */
    protected String                     governanceEngineName;   /* Initialized in constructor */
    protected String                     governanceEngineGUID       = null;
    protected GovernanceEngineProperties governanceEngineProperties = null;
    private   GovernanceEngineElement    governanceEngineElement    = null;
    private   boolean                    servicesToRestart          = true;

    private String        governanceEngineTypeName = null;
    private List<String>  governanceEngineSuperTypeNames = null;

    private final Map<String, EngineActionExecution> engineActionThreadMap = new HashMap<>();

    protected final GovernanceConfigurationClient configurationClient;        /* Initialized in constructor */

    private final GovernanceServiceCacheMap  governanceServiceLookupTable = new GovernanceServiceCacheMap();

    private static final Logger log = LoggerFactory.getLogger(GovernanceEngineHandler.class);

    /*
     * How long an engine's configuration is considered current for.  Refreshing it means re-reading the
     * engine definition and every governance service registered with it, and the events that ask for it
     * arrive in bursts - several at start-up alone - so it is deliberately not done on every request.
     */
    private static final long configurationRefreshIntervalMS = 1000L * 60L * 10L;

    private Date lastRefreshTime        = null;

    /*
     * The error that stopped the last sweep for missed engine actions, if it failed.  The sweep runs every few
     * seconds, so the same error is only logged again once a sweep has succeeded or the error has changed.
     */
    private String lastSweepError = null;
    private Date lastServiceRefreshTime = null;

    /**
     * Create a client-side object for calling a governance engine.
     *
     * @param engineConfig the properties of the governance engine.
     * @param localServerName the name of the engine host server where the governance engine is running
     * @param serverUserId user id for the server to use
     * @param engineServiceName name of the OMES that is supporting this governance engine
     * @param configurationClient client to retrieve the configuration
     * @param engineActionClient client to control the execution of engine action requests
     * @param auditLog logging destination
     * @param maxPageSize maximum number of results that can be returned in a single request
     */
    public GovernanceEngineHandler(EngineConfig                  engineConfig,
                                   String                        localServerName,
                                   String                        serverUserId,
                                   String                        engineServiceName,
                                   GovernanceConfigurationClient configurationClient,
                                   GovernanceContextClient       engineActionClient,
                                   AuditLog                      auditLog,
                                   int                           maxPageSize)
    {
        this.engineConfig = engineConfig;
        this.engineServiceName = engineServiceName;
        this.governanceEngineName = engineConfig.getEngineQualifiedName();
        this.serverName = localServerName;
        this.engineUserId = engineConfig.getEngineUserId();
        if (engineUserId == null)
        {
            engineUserId = serverUserId;
        }
        this.configurationClient     = configurationClient;
        this.engineActionClient      = engineActionClient;
        this.auditLog                = auditLog;
        this.maxPageSize             = maxPageSize;
    }

    /**
     * Return the governance engine name - used for error logging.
     *
     * @return governance engine name
     */
    public String getGovernanceEngineName()
    {
        return governanceEngineName;
    }


    /**
     * Return the governance engine element - used to determine if the governance
     * engine is configured.
     *
     * @return governance engine element
     */
    public GovernanceEngineElement getGovernanceEngineElement()
    {
        return governanceEngineElement;
    }


    /**
     * Return a summary of the governance engine
     *
     * @return governance engine summary
     */
    public synchronized GovernanceEngineSummary getSummary()
    {
        GovernanceEngineSummary mySummary = new GovernanceEngineSummary(engineConfig);


        mySummary.setGovernanceEngineName(governanceEngineName);
        mySummary.setGovernanceEngineTypeName(governanceEngineTypeName);
        mySummary.setGovernanceEngineService(engineServiceName);
        mySummary.setGovernanceEngineGUID(governanceEngineGUID);

        if (governanceEngineProperties != null)
        {
            mySummary.setGovernanceEngineDescription(governanceEngineProperties.getDescription());
        }

        mySummary.setGovernanceRequestTypes(governanceServiceLookupTable.getGovernanceRequestTypes());
        mySummary.setGovernanceEngineStatus(GovernanceEngineStatus.ASSIGNED);

        if (governanceEngineGUID != null)
        {
            mySummary.setGovernanceEngineStatus(GovernanceEngineStatus.CONFIGURING);
        }

        if (governanceServiceLookupTable.getGovernanceRequestTypes() != null)
        {
            mySummary.setGovernanceEngineStatus(GovernanceEngineStatus.RUNNING);
        }

        mySummary.setLastRefreshTime(lastRefreshTime);

        return mySummary;
    }


    /**
     * A change event for a governance engine has been received.  If this is for this governance engine (or
     * The GUID of this governance engine is not currently known), request that the governance engine refresh its configuration by calling the metadata server.
     * This request ensures that the latest configuration is in use.
     *
     * @param receivedGovernanceEngineGUID incoming governance engine guid
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException user id is not allowed to access configuration
     * @throws PropertyServerException problem in configuration server
     */
    public synchronized void refreshConfig(String receivedGovernanceEngineGUID) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        if ((governanceEngineGUID == null) || (governanceEngineGUID.equals(receivedGovernanceEngineGUID)))
        {
            refreshConfig();
        }
    }


    /**
     * Request that the governance engine refresh its configuration by calling the metadata server.
     * This request ensures that the latest configuration is in use.
     * <br><br>
     * Configuration only.  This used to sweep for engine actions this engine had not started as well, on both
     * the throttled and the full path - but every caller that wants the sweep already asks for it separately,
     * so it ran twice on each of their cycles, and the two callers that want nothing but the configuration
     * (the out topic's engine-configuration-change listener, and
     * {@link #validateGovernanceEngineInitialized}) were made to sweep whether they wanted to or not.
     * <br><br>
     * Keeping the sweep with the caller also keeps it in the right order.  In the refresh thread's first pass
     * the sweep has to follow {@code restartServices}, because restart re-runs every engine action this engine
     * has claimed and not finished - so a sweep that ran first would claim and start new actions that restart
     * would then start a second time.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException user id is not allowed to access configuration
     * @throws PropertyServerException problem in configuration server
     */
    public synchronized void refreshConfig() throws InvalidParameterException,
                                                    UserNotAuthorizedException,
                                                    PropertyServerException
    {
        final String methodName = "refreshConfig";

        if (lastRefreshTime != null)
        {
            long diff = new Date().getTime() - lastRefreshTime.getTime();

            if (diff < configurationRefreshIntervalMS)
            {
                /*
                 * The configuration was reloaded recently enough, so it is not read again.
                 */
                return;
            }
        }

        lastRefreshTime = new Date();

        /*
         * Begin by extracting the properties for the governance engine from the metadata server.
         * This method throws exceptions if a problem retrieving the governance engine properties.
         */
        this.governanceEngineElement = configurationClient.getGovernanceEngineByName(engineUserId, governanceEngineName);

        if ((governanceEngineElement == null) ||
                (governanceEngineElement.getElementHeader() == null) ||
                (governanceEngineElement.getElementHeader().getGUID() == null) ||
                (governanceEngineElement.getElementHeader().getType() == null) ||
                (governanceEngineElement.getProperties() == null))
        {
            this.governanceEngineGUID = null;
            this.governanceEngineTypeName = null;
            this.governanceEngineSuperTypeNames = null;
            this.governanceEngineProperties = null;

            throw new PropertyServerException(EngineHostServicesErrorCode.UNKNOWN_GOVERNANCE_ENGINE_CONFIG.getMessageDefinition(governanceEngineName,
                                                                                                                                configurationClient.getConfigurationServerName(),
                                                                                                                                serverName),
                                              this.getClass().getName(),
                                              methodName);
        }
        else
        {
            this.governanceEngineGUID = governanceEngineElement.getElementHeader().getGUID();
            this.governanceEngineTypeName = governanceEngineElement.getElementHeader().getType().getTypeName();
            this.governanceEngineSuperTypeNames = governanceEngineElement.getElementHeader().getType().getSuperTypeNames();
            this.governanceEngineProperties = governanceEngineElement.getProperties();

            refreshAllServiceConfig();
        }
    }


    /**
     * Request that the governance engine refreshes its configuration for all governance services
     * by calling the metadata server. This request just ensures that the latest configuration
     * is in use.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException user id is not allowed to access configuration
     * @throws PropertyServerException problem in configuration server
     */
    private void refreshAllServiceConfig() throws InvalidParameterException,
                                                  UserNotAuthorizedException,
                                                  PropertyServerException
    {
        final String methodName = "refreshAllServiceConfig";

        /*
         * Clear the lookup table - this will cause temporary failures in governance requests if services were already
         * configured.
         */
        final String actionDescription = "Retrieve all governance service configuration";

        auditLog.logMessage(actionDescription,
                            EngineHostServicesAuditCode.CLEARING_ALL_GOVERNANCE_SERVICE_CONFIG.getMessageDefinition(governanceEngineName));

        governanceServiceLookupTable.clear();

        int      startingFrom = 0;
        boolean  moreToReceive = true;

        while (moreToReceive)
        {
            List<RegisteredGovernanceServiceElement> registeredGovernanceServices = configurationClient.getRegisteredGovernanceServices(engineUserId,
                                                                                                                                        governanceEngineGUID,
                                                                                                                                        startingFrom,
                                                                                                                                        maxPageSize);

            if ((registeredGovernanceServices != null) && (! registeredGovernanceServices.isEmpty()))
            {
                for (RegisteredGovernanceServiceElement registeredGovernanceService : registeredGovernanceServices)
                {
                    refreshRegisteredGovernanceService(registeredGovernanceService, null, methodName);
                }

                startingFrom = startingFrom + maxPageSize;
            }
            else
            {
                moreToReceive = false;
            }
        }

        auditLog.logMessage(actionDescription,
                            EngineHostServicesAuditCode.FINISHED_ALL_GOVERNANCE_SERVICE_CONFIG.getMessageDefinition(governanceEngineName));
    }


    /**
     * Request that the governance engine refreshes its configuration for a single governance service
     * by calling the metadata server. This request just ensures that the latest configuration
     * is in use.
     *
     * @param registeredGovernanceServiceGUID unique identifier of the GovernanceService entity
     * @param specificRequestType specific request type to refresh
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException user id is not allowed to access configuration
     * @throws PropertyServerException problem in configuration server
     */
    public synchronized void refreshServiceConfig(String incomingGovernanceEngineGUID,
                                                  String registeredGovernanceServiceGUID,
                                                  String specificRequestType) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        final String methodName = "refreshServiceConfig";

        /*
         * Throttled on its own clock rather than the one refreshConfig uses.  The two answer different events -
         * one governance service changing, against the whole engine definition being reloaded - and sharing a
         * single timestamp meant either could silently suppress the other for ten minutes.
         */
        if (lastServiceRefreshTime != null)
        {
            long diff = new Date().getTime() - lastServiceRefreshTime.getTime();

            if (diff < configurationRefreshIntervalMS)
            {
                return;
            }
        }

        lastServiceRefreshTime = new Date();

        /*
         * Only process service events if the governance engine is known and matches the incoming request.
         */
        if ((governanceEngineGUID != null) && (governanceEngineGUID.equals(incomingGovernanceEngineGUID)))
        {
            if (registeredGovernanceServiceGUID != null)
            {
                RegisteredGovernanceServiceElement registeredGovernanceServiceElement = configurationClient.getRegisteredGovernanceService(engineUserId,
                                                                                                                                           governanceEngineGUID,
                                                                                                                                           registeredGovernanceServiceGUID);

                this.refreshRegisteredGovernanceService(registeredGovernanceServiceElement,
                                                        specificRequestType,
                                                        methodName);
            }
        }
    }


    /**
     * Set up the service cache for each registered service.  An entry is added for each governance request type.
     *
     * @param registeredGovernanceServiceElement description of the governance service and its governance request types
     * @param specificRequestType refresh all request types (null) or a specific one?
     * @param methodName calling method for message
     * @throws InvalidParameterException invalid configuration elements
     * @throws PropertyServerException error detected in remote server
     */
    private void refreshRegisteredGovernanceService(RegisteredGovernanceServiceElement registeredGovernanceServiceElement,
                                                    String                             specificRequestType,
                                                    String                             methodName) throws InvalidParameterException,
                                                                                                          PropertyServerException
    {
        if ((registeredGovernanceServiceElement != null) &&
                    (registeredGovernanceServiceElement.getElementHeader() != null) &&
                    (registeredGovernanceServiceElement.getProperties() != null))
        {
            RegisteredGovernanceService registeredGovernanceService = registeredGovernanceServiceElement.getProperties();

            if (registeredGovernanceService.getRequestTypes() != null)
            {
                Set<String> governanceRequestTypes;

                if (specificRequestType == null)
                {
                    governanceRequestTypes = registeredGovernanceService.getRequestTypes().keySet();
                }
                else
                {
                    governanceRequestTypes = new HashSet<>();

                    governanceRequestTypes.add(specificRequestType);
                }

                for (String governanceRequestType : governanceRequestTypes)
                {
                    GovernanceServiceCache governanceServiceCache = new GovernanceServiceCache(serverName,
                                                                                               governanceEngineName,
                                                                                               registeredGovernanceServiceElement,
                                                                                               governanceRequestType,
                                                                                               auditLog);
                    governanceServiceLookupTable.put(governanceRequestType, governanceServiceCache);

                    auditLog.logMessage(methodName,
                                        EngineHostServicesAuditCode.SUPPORTED_REQUEST_TYPE.getMessageDefinition(governanceEngineName,
                                                                                                                serverName,
                                                                                                                governanceRequestType));
                }
            }
        }
    }


    /**
     * Validate that the governance engine is initialized.  This is signified by the setting of the governance engine properties.
     *
     * @param expectedTypeName type of governance engine supported by the calling engine service
     * @param methodName calling method
     * @throws PropertyServerException governance engine is not initialized
     */
    protected void validateGovernanceEngineInitialized(String expectedTypeName,
                                                       String methodName) throws PropertyServerException
    {
        if (governanceEngineProperties == null)
        {
            try
            {
                refreshConfig();
            }
            catch (Exception error)
            {
                throw new PropertyServerException(EngineHostServicesErrorCode.GOVERNANCE_ENGINE_NOT_INITIALIZED.getMessageDefinition(serverName,
                                                                                                                                     governanceEngineName),
                                                  this.getClass().getName(),
                                                  methodName,
                                                  error);
            }

            if (governanceEngineProperties == null)
            {
                throw new PropertyServerException(EngineHostServicesErrorCode.GOVERNANCE_ENGINE_NOT_INITIALIZED.getMessageDefinition(serverName,
                                                                                                                                     governanceEngineName),
                                                  this.getClass().getName(),
                                                  methodName);
            }
        }

        if (expectedTypeName.equals(governanceEngineTypeName))
        {
            return;
        }

        if ((governanceEngineSuperTypeNames != null) && (governanceEngineSuperTypeNames.contains(expectedTypeName)))
        {
            return;
        }

        throw new PropertyServerException(EngineHostServicesErrorCode.WRONG_TYPE_OF_GOVERNANCE_ENGINE.getMessageDefinition(governanceEngineName,
                                                                                                                           configurationClient.getConfigurationServerName(),
                                                                                                                           expectedTypeName,
                                                                                                                           governanceEngineTypeName,
                                                                                                                           serverName),
                                          this.getClass().getName(),
                                          methodName);
    }


    /**
     * Restart any services that were running when the engine host shut down.
     *
     * @param governanceEngineElement governance engine description
     */
    public void restartServices(GovernanceEngineElement governanceEngineElement)
    {
        final String methodName = "restartServices";

        if ((servicesToRestart) && (governanceEngineElement != null))
        {
            try
            {
                int startFrom = 0;

                List<EngineActionElement> engineActionElements = engineActionClient.getActiveClaimedEngineActions(engineUserId,
                                                                                                                  governanceEngineElement.getElementHeader().getGUID(),
                                                                                                                  startFrom,
                                                                                                                  maxPageSize);

                servicesToRestart = false;
                while (engineActionElements != null)
                {
                    for (EngineActionElement engineActionElement : engineActionElements)
                    {
                        if (engineActionElement != null)
                        {
                            restartGovernanceService(engineActionElement);
                        }
                    }

                    startFrom            = startFrom + maxPageSize;
                    engineActionElements = engineActionClient.getActiveClaimedEngineActions(engineUserId,
                                                                                            governanceEngineElement.getElementHeader().getGUID(),
                                                                                            startFrom,
                                                                                            maxPageSize);
                }
            }
            catch (Exception error)
            {
                auditLog.logException(methodName,
                                      EngineHostServicesAuditCode.UNEXPECTED_EXCEPTION_DURING_RESTART.getMessageDefinition(methodName,
                                                                                                                           error.getClass().getName(),
                                                                                                                           error.getMessage()),
                                      error);
            }
        }
    }


    /**
     * Look for engine actions that were skipped - typically because the events were missed.  This runs every few
     * seconds, so it only asks for the engine actions approved to run on this engine that nobody has claimed:
     * it used to read every active engine action on the server, with their targets, and discard the rest.
     * Claiming an action takes it out of that set, so a later page can start beyond one or two actions that are
     * still waiting - the next sweep picks them up.
     * <br>
     * An error that stops the sweep is logged when it first happens and then only if it changes.  (The metadata
     * server leaves out of each page any engine action this engine's user cannot read in full, so one such action
     * does not stop the sweep.)
     */
    public void startMissedEngineActions()
    {
        final String methodName = "startMissedEngineActions";

        if (governanceEngineGUID == null)
        {
            /*
             * The engine's configuration has not been retrieved yet, so there is nothing to look for.
             */
            return;
        }

        int startFrom = 0;
        int pageSize  = 10;

        try
        {
            List<EngineActionElement> activeEngineActions = engineActionClient.getApprovedEngineActions(engineUserId,
                                                                                                        governanceEngineGUID,
                                                                                                        startFrom,
                                                                                                        pageSize);

            while (activeEngineActions != null)
            {
                for (EngineActionElement engineActionElement : activeEngineActions)
                {
                    if ((engineActionElement != null) &&
                            (engineActionElement.getActionStatus() == ActivityStatus.APPROVED) &&
                            (governanceEngineGUID.equals(engineActionElement.getGovernanceEngineGUID())))
                    {

                        try
                        {
                            this.executeEngineAction(engineActionElement.getElementHeader().getGUID());
                        }
                        catch (Exception error)
                        {
                            auditLog.logMessage(methodName,
                                                EngineHostServicesAuditCode.ENGINE_ACTION_FAILED.getMessageDefinition(engineActionElement.getGovernanceEngineName(),
                                                                                                                      error.getClass().getName(),
                                                                                                                      error.getMessage()),
                                                engineActionElement.toString());
                        }
                    }
                }

                startFrom           = startFrom + pageSize;
                activeEngineActions = engineActionClient.getApprovedEngineActions(engineUserId,
                                                                                  governanceEngineGUID,
                                                                                  startFrom,
                                                                                  pageSize);
            }

            lastSweepError = null;
        }
        catch (Exception error)
        {
            String sweepError = error.getClass().getName() + ": " + error.getMessage();

            if (sweepError.equals(lastSweepError))
            {
                log.debug("Sweep for missed engine actions failed again with the same error: {}", sweepError);
            }
            else
            {
                lastSweepError = sweepError;

                auditLog.logException(methodName,
                                      EngineHostServicesAuditCode.UNEXPECTED_EXCEPTION_DURING_RESTART.getMessageDefinition(methodName,
                                                                                                                           error.getClass().getName(),
                                                                                                                           error.getMessage()),
                                      error);
            }
        }
    }


    /**
     * Retrieve the governance service for the requested type.
     *
     * @param governanceRequestType governance request type.
     * @return governance service
     */
    synchronized protected GovernanceServiceCache getServiceCache(String governanceRequestType)
    {
        return governanceServiceLookupTable.get(governanceRequestType);
    }


    /**
     * GovernanceServiceCacheMap maintains the map of governance request types to governance services.
     * It is synchronized because the map is being rebuilt periodically.
     */
    static private class  GovernanceServiceCacheMap
    {
        private volatile Map<String, GovernanceServiceCache>  governanceServiceLookupTable = new HashMap<>();

        /**
         * Remove all governance services from the hash map
         */
        synchronized void clear()
        {
            Map<String, GovernanceServiceCache> oldLookupTable = governanceServiceLookupTable;

            governanceServiceLookupTable = new HashMap<>();

            for (GovernanceServiceCache governanceServiceCache : oldLookupTable.values())
            {
                governanceServiceCache.release();
            }
        }

        /**
         * Add a new governance service to the map, releasing any cache it replaces.
         *
         * @param governanceRequestType governance request type
         * @param governanceServiceCache mapped governance service
         */
        synchronized void put(String                 governanceRequestType,
                              GovernanceServiceCache governanceServiceCache)
        {
            GovernanceServiceCache oldGovernanceServiceCache = governanceServiceLookupTable.put(governanceRequestType, governanceServiceCache);

            if ((oldGovernanceServiceCache != null) && (oldGovernanceServiceCache != governanceServiceCache))
            {
                oldGovernanceServiceCache.release();
            }
        }


        /**
         * Retrieve the governance service for the requested type.
         *
         * @param governanceRequestType governance request type.
         * @return governance service
         */
        synchronized protected GovernanceServiceCache get(String governanceRequestType)
        {
            return governanceServiceLookupTable.get(governanceRequestType);
        }


        /**
         * Return the list of governance request types registered with a governance service.
         *
         * @return list of governance request types.
         */
        synchronized List<String>  getGovernanceRequestTypes()
        {
            if (governanceServiceLookupTable.isEmpty())
            {
                return null;
            }

            return new ArrayList<>(governanceServiceLookupTable.keySet());
        }
    }


    /**
     * Execute the requested engine action on or after the start time.
     *
     * @param engineActionGUID unique identifier of potential governance action to run.
     */
    public void executeEngineAction(String engineActionGUID)
    {
        final String methodName = "executeEngineAction";

        try
        {
            EngineActionElement latestEngineActionElement;

            try
            {
                latestEngineActionElement = engineActionClient.getEngineAction(engineUserId, engineActionGUID);
            }
            catch (InvalidParameterException noLongerThere)
            {
                /*
                 * The engine action has been deleted since the event about it was sent.  That is normal: an
                 * engine action is deleted with the element it is anchored to - cancelling a subscription
                 * deletes the engine action that cancelled it - and finished engine actions are cleared away.
                 * Every engine in the engine host hears each event, so reporting this as an error wrote one
                 * error for each engine each time.  There is nothing to run.
                 */
                log.debug("Engine action " + engineActionGUID + " for engine " + governanceEngineName +
                                  " was not started: it is no longer available (" + noLongerThere.getMessage() + ")");
                return;
            }

            if (latestEngineActionElement == null)
            {
                return;
            }

            /*
             * Is this engine action for this engine?
             */
            if (governanceEngineName.equals(latestEngineActionElement.getGovernanceEngineName()))
            {
                /*
                 * Is the engine action in the correct state to process it?
                 */
                if (latestEngineActionElement.getActionStatus() == ActivityStatus.APPROVED)
                {
                    try
                    {
                        engineActionClient.claimEngineAction(engineUserId, engineActionGUID);
                    }
                    catch (InvalidParameterException alreadyClaimed)
                    {
                        /*
                         * The engine action was claimed between reading it and claiming it - typically by this
                         * engine host acting on a second notification of the same engine action.  The claim that
                         * succeeded runs it, so there is nothing more to do here.
                         */
                        log.debug("Engine action " + engineActionGUID + " for engine " + governanceEngineName +
                                          " was not started: it has already been claimed (" + alreadyClaimed.getMessage() + ")");
                        return;
                    }

                    runGovernanceService(engineActionGUID,
                                         latestEngineActionElement.getRequestType(),
                                         latestEngineActionElement.getRequesterUserId(),
                                         latestEngineActionElement.getRequestedStartTime(),
                                         latestEngineActionElement.getRequestParameters(),
                                         latestEngineActionElement.getRequestSourceElements(),
                                         latestEngineActionElement.getActionTargetElements(),
                                         latestEngineActionElement.getDefaultZoneMembership());
                }
                else if ((latestEngineActionElement.getActionStatus() == ActivityStatus.CANCELLED) &&
                        (engineUserId.equals(latestEngineActionElement.getProcessingEngineUserId())))
                {
                    cancelGovernanceService(engineActionGUID);
                }
                else
                {
                    /*
                     * The action is for this engine but is not in a state this engine acts on - most often it
                     * is still REQUESTED, because the event announcing it arrived before it was approved.
                     * Nothing is done now and nothing further is scheduled; the action is picked up by
                     * startMissedEngineActions the next time this engine is asked to refresh.  Recorded
                     * because an engine action that quietly goes nowhere is otherwise indistinguishable from
                     * one nobody ever heard about.
                     */
                    log.debug("Engine action " + engineActionGUID + " for engine " + governanceEngineName +
                                      " was not started: its status is " + latestEngineActionElement.getActionStatus());
                }
            }
        }
        catch (Exception error)
        {
            auditLog.logException(methodName,
                                  EngineHostServicesAuditCode.ACTION_PROCESSING_ERROR.getMessageDefinition(methodName,
                                                                                                           error.getClass().getName(),
                                                                                                           engineActionGUID,
                                                                                                           error.getMessage()),
                                  error);
        }
    }


    /**
     * Run an instance of a governance service in its own thread and register the handler (for disconnect processing).
     *
     * @param engineActionGUID unique identifier of the engine action
     * @param governanceRequestType governance request type to use when calling the governance engine
     * @param requestedStartDate date/time to start the governance service
     * @param requesterUserId original user requesting this governance service
     * @param requestParameters name-value properties to control the governance service
     * @param requestSourceElements metadata elements associated with the request to the governance service
     * @param actionTargetElements metadata elements that need to be worked on by the governance service
     * @param defaultZoneMembership governance zones for the elements created by the governance service
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the governance engine.
     */
    public abstract void runGovernanceService(String                     engineActionGUID,
                                              String                     governanceRequestType,
                                              String                     requesterUserId,
                                              Date                       requestedStartDate,
                                              Map<String, String>        requestParameters,
                                              List<RequestSourceElement> requestSourceElements,
                                              List<ActionTargetElement>  actionTargetElements,
                                              List<String>               defaultZoneMembership) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException;

    /**
     * Restart an instance of a governance service in its own thread and register the handler (for disconnect processing).
     * This can be overridden by an engine service if restart needs different logic to the first time
     * a governance service starts for an engine action.
     *
     * @param engineActionElement details of the engine action
     */
    public  void restartGovernanceService(EngineActionElement engineActionElement)
    {
        final String methodName = "restartGovernanceService";

        try
        {
            runGovernanceService(engineActionElement.getElementHeader().getGUID(),
                                 engineActionElement.getRequestType(),
                                 engineActionElement.getRequesterUserId(),
                                 engineActionElement.getRequestedStartTime(),
                                 engineActionElement.getRequestParameters(),
                                 engineActionElement.getRequestSourceElements(),
                                 engineActionElement.getActionTargetElements(),
                                 engineActionElement.getDefaultZoneMembership());
        }
        catch (Exception error)
        {
            auditLog.logException(methodName,
                                  EngineHostServicesAuditCode.ACTION_PROCESSING_ERROR.getMessageDefinition(methodName,
                                                                                                           error.getClass().getName(),
                                                                                                           engineActionElement.getElementHeader().getGUID(),
                                                                                                           error.getMessage()),
                                  error);
        }
    }


    /**
     * Start the execution of the governance service on a new thread.
     *
     * @param engineActionGUID unique identifier of the engine action that initiated this request.
     * @param serviceToRun runnable packed with details of the governance service
     * @param threadName name of the thread for diagnostic purposes
     * @throws InvalidParameterException error updating engine action status
     * @throws PropertyServerException error updating engine action status
     * @throws UserNotAuthorizedException error updating engine action status
     */
    protected synchronized void startServiceExecutionThread(String                    engineActionGUID,
                                                            GovernanceServiceHandler  serviceToRun,
                                                            String                    threadName) throws InvalidParameterException,
                                                                                                         PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        EngineActionExecution engineActionExecution = new EngineActionExecution();

        /*
         * The engine action is tracked only while its governance service is running, so it can be cancelled.
         * Without removing it, every completed governance service - and the context, clients, caches and
         * results it holds - stayed reachable from this map until the server shut down.
         */
        Thread thread = new Thread(() -> runServiceExecution(engineActionGUID, engineActionExecution), threadName);

        engineActionExecution.executionThread = thread;
        engineActionExecution.governanceServiceHandler = serviceToRun;

        serviceToRun.setDisconnectListener(() -> removeEngineActionExecution(engineActionGUID, engineActionExecution));

        engineActionThreadMap.put(engineActionGUID, engineActionExecution);

        thread.start();
    }


    /**
     * Run the governance service on its thread.  When start() returns, the engine action is no longer tracked
     * unless the governance service is still active, waiting for events before it records its completion status.
     * An active governance service is removed when it is disconnected.
     *
     * @param engineActionGUID unique identifier of the engine action
     * @param engineActionExecution execution environment of the engine action
     */
    private void runServiceExecution(String                engineActionGUID,
                                     EngineActionExecution engineActionExecution)
    {
        try
        {
            engineActionExecution.governanceServiceHandler.run();
        }
        finally
        {
            if (! engineActionExecution.governanceServiceHandler.isGovernanceServiceActive())
            {
                removeEngineActionExecution(engineActionGUID, engineActionExecution);
            }
        }
    }


    /**
     * Stop tracking an engine action.  The execution is only removed if it is the one registered for the
     * engine action.
     *
     * @param engineActionGUID unique identifier of the engine action
     * @param engineActionExecution execution environment of the engine action
     */
    private synchronized void removeEngineActionExecution(String                engineActionGUID,
                                                          EngineActionExecution engineActionExecution)
    {
        engineActionThreadMap.remove(engineActionGUID, engineActionExecution);
    }


    /**
     * Cancelling a running governance service.  The ability to stop the running service is not guaranteed and
     * the engine host's platform may need to be restarted.
     *
     * @param engineActionGUID unique identifier of the engine action
     */
    private synchronized void cancelGovernanceService(String engineActionGUID) throws ConnectorCheckedException
    {
        final String methodName = "cancelGovernanceService";

        EngineActionExecution engineActionExecution = engineActionThreadMap.get(engineActionGUID);

        if ((engineActionExecution != null) && (engineActionExecution.executionThread != null))
        {
            auditLog.logMessage(methodName,
                                EngineHostServicesAuditCode.ENGINE_ACTION_CANCELLED.getMessageDefinition(governanceEngineName,
                                                                                                         engineActionGUID,
                                                                                                         engineActionExecution.executionThread.getName()));

            /*
             * Tell the service to shut down.  This will cause exceptions if the service accesses its context.
             */
            engineActionExecution.governanceServiceHandler.disconnect();

            /*
             * This interrupt should cause an exception to be received by the governance service thread.
             * However, it is highly unreliable unless the survey service is performing IO like writing to a file.
             */
            engineActionExecution.executionThread.interrupt();
        }
    }


    /**
     * A class to capture the execution environment.
     */
    static class EngineActionExecution
    {
        GovernanceServiceHandler governanceServiceHandler;
        Thread                   executionThread;
    }


    /**
     * Confirms termination of the governance engine.
     */
    public void terminate()
    {
        final String actionDescription = "terminate";

        auditLog.logMessage(actionDescription,
                            EngineHostServicesAuditCode.ENGINE_SHUTDOWN.getMessageDefinition(governanceEngineName, serverName));

        governanceEngineElement = null;
        governanceEngineGUID = null;
        governanceEngineProperties = null;
        governanceServiceLookupTable.clear();
    }
}
