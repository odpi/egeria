/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.openlineage;

import org.odpi.openmetadata.adapters.connectors.controls.*;
import org.odpi.openmetadata.frameworks.openmetadata.controls.FileSystemConfigurationProperty;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.openmetadata.controls.TemplateDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataFeedProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFolderProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DocumentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.VirtualRelationalTableProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.odpi.openmetadata.adapters.connectors.integration.openlineage.controls.OpenLineageCataloguerConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.integration.openlineage.controls.OpenLineageCataloguerTemplateType;
import org.odpi.openmetadata.adapters.connectors.integration.openlineage.controls.OpenLineageParameterMaterialization;
import org.odpi.openmetadata.adapters.connectors.integration.openlineage.ffdc.OpenLineageIntegrationConnectorAuditCode;
import org.odpi.openmetadata.frameworks.integration.connectors.IntegrationConnectorBase;
import org.odpi.openmetadata.frameworks.integration.context.IntegrationContext;
import org.odpi.openmetadata.frameworks.integration.openlineage.*;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ActorProfileClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AnnotationClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ClassificationExplorerClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.CollectionClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.DataValueClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.LineageClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaAttributeClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaTypeClient;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ProcessContainmentType;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ClassificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataRelationship;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataRelationshipList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.PartOfRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataAssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataSetContentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataScopeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataSetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataStoreProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.DeployedSoftwareComponentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.ProcessHierarchyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.ProcessProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.RunMetricsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.connectors.CatalogTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.SurveyReportProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.topics.TopicProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.OwnershipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.PeerDuplicateLinkProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.ControlFlowProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.DataFlowProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.DataMappingProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.LineageRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.AttributeForSchemaProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.NestedSchemaAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.NativeDataTypeMapper;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.SchemaTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.SchemaAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.TypeEmbeddedAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.tabular.TabularColumnProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.tabular.TabularSchemaTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.SupersededProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.analytics.ParametricSweepProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.CollectionMembershipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.LiteralDataValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.ProcessingVariableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.QualityAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.RequestForActionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.RequestForActionTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceProfileAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.StatusIdentifier;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;


/**
 * OpenLineageCataloguerIntegrationConnector receives OpenLineage events published to the integration daemon and
 * catalogues what they describe in open metadata:
 * <ul>
 *     <li>Each OpenLineage <b>job</b> is matched to an existing process by namespace and resource name, or becomes a
 *     new process (DeployedSoftwareComponent) created from the catalog template for its jobType facet.  Its documentation, sql,
 *     sourceCode, sourceCodeLocation, jobType, ownership and tags facets populate the process's properties.</li>
 *     <li>The <b>parent</b> and <b>root</b> jobs from the parent run facet become processes that own the job's process
 *     (OWNED ProcessHierarchy relationships, with the parent as the anchor of a newly created child).  Job dependencies (jobDependencies run facet and the JOB entries of the
 *     lineage job facet) become ControlFlow relationships between processes.</li>
 *     <li>Each <b>input and output dataset</b> is matched to an existing data asset by namespace and resource name,
 *     or becomes a new data asset created from the catalog template for the technology in the dataset's namespace
 *     (ambiguous or wrong-typed matches are linked to it as peer duplicates).  Its documentation, dataSource, storage, catalog, version, symlinks,
 *     hierarchy, ownership and tags facets populate the asset.  The schema facet creates a tabular schema for the asset
 *     (optional).</li>
 *     <li>Inputs are linked to the process, and the process to the outputs, with lineage relationships.
 *     Lineage between assets is a DataFlow.  Lineage with a schema attribute (a table or column) at either end is a
 *     <b>DataMapping</b>, and a DataFlow is added between the table's asset and the other end.
 *     The columnLineage and lineage dataset facets create DataMapping relationships between columns.  Every lineage
 *     relationship carries the information supply chain's qualified name when the run event supplies one.</li>
 *     <li>Run counts, timings and data volumes are always maintained in the RunMetrics classification of the job's process.  Each <b>run</b> can
 *     optionally also become a TransientEmbeddedProcess owned by the job's process, recording the run's status,
 *     timing and run facets.  The run can optionally be linked to the datasets that it read and wrote with the same
 *     lineage relationships that link them to the job's process.</li>
 *     <li>The inputStatistics, outputStatistics, dataQualityMetrics, dataQualityAssertions and test facets are optionally
 *     captured as annotations in a SurveyReport created for the run, and the <b>DataScope</b> classification of the
 *     output data assets is optionally maintained from the times and statistics of the writes.</li>
 * </ul>
 * The optional behaviours are controlled by the configuration properties defined in
 * {@link OpenLineageCataloguerConfigurationProperty}.  The catalog templates are chosen using the names defined in
 * {@link OpenLineageCataloguerTemplateType}, which also defines the default template for each name.  The templates
 * property of the connector's catalog targets can replace the default template for a name, or supply a template
 * for a name that has no default.  (The element that a catalog target points to is not used by this connector.)
 */
public class OpenLineageCataloguerIntegrationConnector extends IntegrationConnectorBase implements OpenLineageEventListener
{
    /*
     * Qualified name prefixes for the elements created by this connector.
     */
    private static final String LEGACY_JOB_QUALIFIED_NAME_PREFIX = "OpenLineageJob:";
    private static final String RUN_QUALIFIED_NAME_PREFIX        = "OpenLineageRun::";
    private static final String REPORT_QUALIFIED_NAME_PREFIX     = "OpenLineageRunReport::";

    /*
     * The derivation recorded on each lineage relationship this connector creates: the part of the OpenLineage event
     * that it was derived from.  A relationship supported by several parts of an event records the part that first
     * created it.
     */
    public static final String DERIVED_FROM_RUN_INPUTS_AND_OUTPUTS = "derived from OpenLineage run inputs and outputs";
    public static final String DERIVED_FROM_TABLE_LINEAGE          = "derived from OpenLineage table lineage";
    public static final String DERIVED_FROM_COLUMN_LINEAGE_FACET   = "derived from OpenLineage columnLineage facet";
    public static final String DERIVED_FROM_LINEAGE_FACET          = "derived from OpenLineage lineage facet";
    public static final String DERIVED_FROM_JOB_DEPENDENCIES_FACET = "derived from OpenLineage jobDependencies facet";
    public static final String DERIVED_FROM_RUN_RETRY_FACET        = "derived from OpenLineage run retry facet";

    /**
     * Guard on the ControlFlow relationship that links a run to the run that retried it.
     */
    public static final String RETRY_GUARD = "RETRY";

    /**
     * Label on the ProcessingVariable relationship that links a run to the data value holding all of its parameters.
     */
    public static final String COMPOSITE_PARAMETERS_LABEL = "parameters";

    static final String SWEEP_QUALIFIED_NAME_PREFIX     = "ParametricSweep::";
    static final String PARAMETER_QUALIFIED_NAME_PREFIX = "OpenLineageParameter::";

    /**
     * The longest parameter value used as is in the qualified name of its data value; a longer value is cut
     * short and made unique with a hash.
     */
    static final int MAX_PARAMETER_VALUE_IN_NAME = 200;
    private static final String QUALIFIED_NAME_SEPARATOR         = "::";
    private static final String FILE_SCHEME                      = "file";
    private static final String UNKNOWN_NAMESPACE                = "default";

    /*
     * Names of additional properties maintained in the DataScope classification.
     */
    private static final String WRITE_COUNT_PROPERTY          = "writeCount";
    private static final String READ_COUNT_PROPERTY           = "readCount";
    private static final String LAST_WRITTEN_BY_PROPERTY      = "lastWrittenByRunId";
    private static final String LAST_WRITTEN_AT_PROPERTY      = "lastWrittenAt";
    private static final String LAST_READ_BY_PROPERTY         = "lastReadByRunId";
    private static final String LAST_READ_AT_PROPERTY         = "lastReadAt";
    private static final String LAST_ROW_COUNT_PROPERTY       = "lastRowCount";
    private static final String LAST_SIZE_PROPERTY            = "lastSize";
    private static final String LAST_FILE_COUNT_PROPERTY      = "lastFileCount";
    private static final String LAST_PARTITION_PROPERTY       = "lastSubsetWritten";
    private static final String LAST_LIFECYCLE_CHANGE_PROPERTY = "lastLifecycleStateChange";
    private static final String DATASET_VERSION_PROPERTY      = "lastDatasetVersion";

    /*
     * Names of additional properties recorded in the Ownership classification.
     */
    private static final String OPEN_LINEAGE_OWNER_NAME_PROPERTY = "openLineageOwnerName";
    private static final String OPEN_LINEAGE_OWNER_TYPE_PROPERTY = "openLineageOwnerType";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /*
     * Values from the jobType facet of jobs run by Apache Airflow.
     */
    private static final String AIRFLOW_INTEGRATION  = "AIRFLOW";
    private static final String AIRFLOW_DAG_JOB_TYPE = "DAG";

    /*
     * The kinds of element that are created from catalog templates.
     */
    private static final String JOB_KIND      = OpenLineageCataloguerTemplateType.JOB_PREFIX;
    private static final String DATA_SET_KIND = OpenLineageCataloguerTemplateType.DATA_SET_PREFIX;

    protected String             destinationName = "Unknown";
    protected IntegrationContext myContext       = null;

    private boolean catalogRuns          = false;
    private boolean catalogRunLineage    = false;
    private OpenLineageFileMatching fileMatching = OpenLineageFileMatching.getDefault();

    /*
     * Logical name of the file system for the files in an OpenLineage file namespace.  It is part of the
     * qualified name of the files and folders, which are named as the files connectors name them.
     */
    private String fileSystemName = FileSystemConfigurationProperty.FILE_SYSTEM_NAME.getExample();
    private boolean                 bindToCompoundAssets = true;

    /*
     * The inner paths already recorded on lineage relationships (relationship key and inner path), and the most
     * that one relationship records - a compound asset can have many thousands of files.
     */
    private final Set<String> knownInnerPaths = ConcurrentHashMap.newKeySet();
    private static final int  MAX_INNER_PATHS = 100;

    /*
     * Display name of the schemas that this connector creates.  Other schemas are maintained by the connector that created them.
     */
    private static final String SCHEMA_DISPLAY_NAME = "Schema from OpenLineage";

    /*
     * Unique identifiers of the schemas whose data types have been checked since this connector started.
     */
    private final Set<String> checkedSchemaTypeGUIDs = ConcurrentHashMap.newKeySet();

    private boolean catalogSchemas       = true;
    private boolean captureStatistics    = true;
    private boolean captureDataQuality   = true;
    private boolean updateDataScope      = true;
    private boolean escalateFailures     = true;
    private OpenLineageParameterMaterialization parameterMaterialization = OpenLineageParameterMaterialization.getDefault();
    private List<String> runRetryFacetNames        = new ArrayList<>();
    private List<String> parametricSweepFacetNames = new ArrayList<>();

    /*
     * Elements that this connector instance has found or created for sweeps, parameter values and earlier runs
     * (key = qualified name, value = GUID).
     */
    private final Map<String, String> knownElementGUIDs = new ConcurrentHashMap<>();

    /*
     * Datasets that this connector instance has classified as superseded (key = element GUID | superseding GUID).
     */
    private final Set<String> knownSupersededElements = Collections.synchronizedSet(new HashSet<>());

    /*
     * Relationships that this connector instance has confirmed exist (key = end1GUID|end2GUID|typeName).
     * This avoids a repository query for every input/output of every event for long-running jobs.
     */
    private final Set<String> knownRelationships = Collections.synchronizedSet(new HashSet<>());

    /**
     * Finds the elements in open metadata that describe the datasets.
     */
    private OpenLineageDataSetResolver resolver = null;

    /**
     * Finds the governance action process, step and instance behind a run from the governance action publisher.
     */
    private OpenLineageGovernanceActionResolver governanceActionResolver = null;

    /**
     * Which catalog templates are loaded (template GUID to flag).
     */
    private final Map<String, Boolean> loadedTemplates = new ConcurrentHashMap<>();

    /**
     * The templates supplied by the connector's catalog targets (lower case template name to template GUID).  These
     * are used in place of the default templates.  The map is replaced, never updated, on each refresh.
     */
    private volatile Map<String, String> catalogTargetTemplates = Collections.emptyMap();

    /**
     * Details of the templates supplied by the catalog targets (kind of element and template GUID to details -
     * empty for a template that can not be used).  Cleared on each refresh.
     */
    private final Map<String, Optional<CatalogTemplate>> catalogTargetTemplateDetails = new ConcurrentHashMap<>();

    /**
     * The changes to the RunMetrics classifications of processes (and process steps), and to the DataScope
     * classifications of datasets, that have arrived since the last refresh, keyed by element GUID.  The events are
     * queued as they arrive and replayed on each refresh onto the classification as it is then, so that each
     * element is read and updated once per refresh rather than once per event (each update adds another version to
     * the repository's history).  Replaying onto the latest classification keeps the values that the Lovelace
     * OpenLineage analysis services write to the same classifications.  Events arrive on the listener's thread and
     * are replayed on the refresh thread, so every access is synchronized on pendingClassificationLock.
     */
    private final Object                                       pendingClassificationLock = new Object();
    private final Map<String, List<OpenLineageRunEvent>>       pendingRunMetrics         = new LinkedHashMap<>();
    private final Map<String, List<PendingDataScopeChange>>    pendingDataScopes         = new LinkedHashMap<>();


    /**
     * A change to the DataScope classification of a dataset from a run event: a write to the dataset (output is
     * set) or a read of it (output is null).
     *
     * @param event run event
     * @param output the output dataset written, or null for a read
     */
    record PendingDataScopeChange(OpenLineageRunEvent      event,
                                  OpenLineageOutputDataSet output)
    {
    }


    /**
     * The catalog template for a new process or data asset.
     *
     * @param templateGUID unique identifier of the template
     * @param typeName open metadata type of the element that the template creates
     * @param propertiesTypeName the open metadata type that determines the properties bean for the new element
     *                           (the same as typeName, or one of its super types)
     * @param deployedImplementationType technology type of the element that the template creates (may be null)
     * @param definition definition of the template if it is one of the templates from the content packs; null for
     *                   any other template supplied by a catalog target
     */
    private record CatalogTemplate(String             templateGUID,
                                   String             typeName,
                                   String             propertiesTypeName,
                                   String             deployedImplementationType,
                                   TemplateDefinition definition)
    {
        /**
         * Constructor for a template from the content packs.
         *
         * @param definition definition of the template
         */
        CatalogTemplate(TemplateDefinition definition)
        {
            this(definition.getTemplateGUID(),
                 definition.getDeployedImplementationType().getAssociatedTypeName(),
                 definition.getDeployedImplementationType().getAssociatedTypeName(),
                 definition.getDeployedImplementationType().getDeployedImplementationType(),
                 definition);
        }
    }


    /**
     * Details of a process, data asset or schema attribute (such as a relational table) that is catalogued for an
     * OpenLineage element.
     *
     * @param guid unique identifier of the element
     * @param qualifiedName qualified name of the element
     * @param element full element (null if it has just been created, or is a schema attribute)
     * @param schemaAttribute the element is a schema attribute (for example a RelationalTable) rather than an asset
     * @param parentAsset for a schema attribute, the asset it belongs to (for example its DeployedDatabaseSchema);
     *                    lineage is recorded at this asset level as well as on the schema attribute
     * @param innerPath when the element is a compound asset standing in for one of the files inside it, the path of
     *                  that file relative to the compound asset; otherwise null
     */
    private record CataloguedElement(String                  guid,
                                     String                  qualifiedName,
                                     OpenMetadataRootElement element,
                                     boolean                 schemaAttribute,
                                     CataloguedElement       parentAsset,
                                     String                  innerPath)
    {
        /**
         * Constructor for an element that is the dataset itself.
         *
         * @param guid unique identifier of the element
         * @param qualifiedName qualified name of the element
         * @param element full element (null if it has just been created, or is a schema attribute)
         * @param schemaAttribute the element is a schema attribute
         * @param parentAsset for a schema attribute, the asset it belongs to
         */
        CataloguedElement(String                  guid,
                          String                  qualifiedName,
                          OpenMetadataRootElement element,
                          boolean                 schemaAttribute,
                          CataloguedElement       parentAsset)
        {
            this(guid, qualifiedName, element, schemaAttribute, parentAsset, null);
        }


        /**
         * Constructor for an asset or process.
         *
         * @param guid unique identifier of the element
         * @param qualifiedName qualified name of the element
         * @param element full element (null if it has just been created)
         */
        CataloguedElement(String                  guid,
                          String                  qualifiedName,
                          OpenMetadataRootElement element)
        {
            this(guid, qualifiedName, element, false, null);
        }
    }


    /**
     * Default constructor
     */
    public OpenLineageCataloguerIntegrationConnector()
    {
    }


    /**
     * Indicates that the connector is completely configured and can begin processing.
     * This call can be used to register with non-blocking services.
     *
     * @throws ConnectorCheckedException there is a problem within the connector.
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     */
    @Override
    public synchronized void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        super.start();

        if (connectionBean != null)
        {
            if (connectionBean.getDisplayName() != null)
            {
                destinationName = connectionBean.getDisplayName();
            }
            else if (connectionBean.getConnectorType() != null)
            {
                if (connectionBean.getConnectorType().getDisplayName() != null)
                {
                    destinationName = connectionBean.getConnectorType().getDisplayName();
                }
            }

            Map<String, Object> configurationProperties = connectionBean.getConfigurationProperties();

            catalogRuns          = getBooleanConfigurationProperty(OpenLineageCataloguerConfigurationProperty.CATALOG_RUNS.getName(), configurationProperties, false);
            catalogRunLineage    = getBooleanConfigurationProperty(OpenLineageCataloguerConfigurationProperty.CATALOG_RUN_LINEAGE.getName(), configurationProperties, false);
            catalogSchemas       = getBooleanConfigurationProperty(OpenLineageCataloguerConfigurationProperty.CATALOG_SCHEMAS.getName(), configurationProperties, true);
            captureStatistics    = getBooleanConfigurationProperty(OpenLineageCataloguerConfigurationProperty.CAPTURE_STATISTICS.getName(), configurationProperties, true);
            captureDataQuality   = getBooleanConfigurationProperty(OpenLineageCataloguerConfigurationProperty.CAPTURE_DATA_QUALITY.getName(), configurationProperties, true);
            updateDataScope      = getBooleanConfigurationProperty(OpenLineageCataloguerConfigurationProperty.UPDATE_DATA_SCOPE.getName(), configurationProperties, true);
            escalateFailures     = getBooleanConfigurationProperty(OpenLineageCataloguerConfigurationProperty.ESCALATE_FAILURES.getName(), configurationProperties, true);

            fileMatching         = getFileMatching(configurationProperties);
            fileSystemName       = getStringConfigurationProperty(FileSystemConfigurationProperty.FILE_SYSTEM_NAME.getName(), configurationProperties, fileSystemName);
            bindToCompoundAssets = getBooleanConfigurationProperty(OpenLineageCataloguerConfigurationProperty.BIND_TO_COMPOUND_ASSETS.getName(), configurationProperties, true);

            parameterMaterialization  = getParameterMaterialization(configurationProperties);
            runRetryFacetNames        = getFacetNames(configurationProperties, OpenLineageCataloguerConfigurationProperty.RUN_RETRY_FACET_NAMES.getName());
            parametricSweepFacetNames = getFacetNames(configurationProperties, OpenLineageCataloguerConfigurationProperty.PARAMETRIC_SWEEP_FACET_NAMES.getName());

            /*
             * The lineage of a run is attached to the run's element, so the runs must be catalogued.
             */
            if (catalogRunLineage)
            {
                catalogRuns = true;
            }
        }

        myContext = integrationContext;

        if (myContext != null)
        {
            resolver                 = new OpenLineageDataSetResolver(myContext, connectorName);
            resolver.setFileMatching(fileMatching);
            resolver.setBindToEnclosingDataSets(bindToCompoundAssets);
            governanceActionResolver = new OpenLineageGovernanceActionResolver(myContext, connectorName);

            /*
             * The templates from the catalog targets are needed before the first event arrives.
             */
            refreshCatalogTargetTemplates();

            myContext.registerOpenLineageListener(this);
        }
    }


    /**
     * Retrieve the parameter materialization configuration property.  A value that is not recognized is reported
     * and the default is used.
     *
     * @param configurationProperties configuration properties from the connection
     * @return parameter materialization to use
     */
    private OpenLineageParameterMaterialization getParameterMaterialization(Map<String, Object> configurationProperties)
    {
        final String methodName = "getParameterMaterialization";

        Object value = (configurationProperties == null) ? null : configurationProperties.get(OpenLineageCataloguerConfigurationProperty.PARAMETER_MATERIALIZATION.getName());

        if ((value == null) || (value.toString().isBlank()))
        {
            return OpenLineageParameterMaterialization.getDefault();
        }

        OpenLineageParameterMaterialization configuredMaterialization = OpenLineageParameterMaterialization.fromName(value.toString());

        if (configuredMaterialization == null)
        {
            List<String> validValues = new ArrayList<>();

            for (OpenLineageParameterMaterialization validMaterialization : OpenLineageParameterMaterialization.values())
            {
                validValues.add(validMaterialization.getName());
            }

            logRecord(methodName,
                      OpenLineageIntegrationConnectorAuditCode.INVALID_PARAMETER_MATERIALIZATION.getMessageDefinition(connectorName,
                                                                                                                      value.toString(),
                                                                                                                      validValues.toString(),
                                                                                                                      OpenLineageParameterMaterialization.getDefault().getName()));

            return OpenLineageParameterMaterialization.getDefault();
        }

        return configuredMaterialization;
    }


    /**
     * Retrieve a configuration property that lists facet names.
     *
     * @param configurationProperties configuration properties from the connection
     * @param propertyName name of the configuration property
     * @return list of facet names (empty if none are configured)
     */
    private List<String> getFacetNames(Map<String, Object> configurationProperties,
                                       String              propertyName)
    {
        Object value = (configurationProperties == null) ? null : configurationProperties.get(propertyName);

        return OpenLineageEgeriaFacetReader.parseFacetNames((value == null) ? null : value.toString());
    }


    /**
     * Retrieve the file matching configuration property.  A value that is not recognized is reported and the
     * default is used.
     *
     * @param configurationProperties configuration properties from the connection
     * @return file matching to use
     */
    private OpenLineageFileMatching getFileMatching(Map<String, Object> configurationProperties)
    {
        final String methodName = "getFileMatching";

        Object value = (configurationProperties == null) ? null : configurationProperties.get(OpenLineageCataloguerConfigurationProperty.FILE_MATCHING.getName());

        if ((value == null) || (value.toString().isBlank()))
        {
            return OpenLineageFileMatching.getDefault();
        }

        OpenLineageFileMatching configuredMatching = OpenLineageFileMatching.fromName(value.toString());

        if (configuredMatching == null)
        {
            List<String> validValues = new ArrayList<>();

            for (OpenLineageFileMatching validMatching : OpenLineageFileMatching.values())
            {
                validValues.add(validMatching.getName());
            }

            logRecord(methodName,
                      OpenLineageIntegrationConnectorAuditCode.INVALID_FILE_MATCHING.getMessageDefinition(connectorName,
                                                                                                          value.toString(),
                                                                                                          validValues.toString(),
                                                                                                          OpenLineageFileMatching.getDefault().getName()));

            return OpenLineageFileMatching.getDefault();
        }

        return configuredMatching;
    }


    /**
     * Retrieve a boolean configuration property, using the default if it is not set.
     *
     * @param propertyName name of property
     * @param configurationProperties configuration properties from the connection
     * @param defaultValue value to use if the property is not set
     * @return boolean
     */
    private boolean getBooleanConfigurationProperty(String              propertyName,
                                                    Map<String, Object> configurationProperties,
                                                    boolean             defaultValue)
    {
        if ((configurationProperties != null) && (configurationProperties.get(propertyName) != null))
        {
            return Boolean.parseBoolean(configurationProperties.get(propertyName).toString());
        }

        return defaultValue;
    }


    /**
     * Requests that the connector does a comparison of the metadata in the third party technology and open metadata repositories.
     * Refresh is called when the integration connector first starts and then at intervals defined in the connector's configuration
     * as well as any external REST API calls to explicitly refresh the connector.
     * The lineage is catalogued as the events arrive.  The refresh writes the RunMetrics and DataScope
     * classifications that the events have changed since the last refresh, and picks up changes to the templates
     * supplied by the connector's catalog targets.
     */
    @Override
    public void refresh()
    {
        refreshCatalogTargetTemplates();
        writeCachedClassifications();
    }


    /**
     * Read the templates supplied by the connector's catalog targets.  The templates property of each catalog
     * target relationship maps the template names defined in OpenLineageCataloguerTemplateType to the unique
     * identifiers of the templates to use in place of the defaults.  Only the relationships are read: the elements
     * that the catalog targets point to are not used, and no connectors to them are created.
     */
    private void refreshCatalogTargetTemplates()
    {
        final String methodName = "refreshCatalogTargetTemplates";

        if ((myContext == null) || (myContext.getIntegrationConnectorGUID() == null))
        {
            return;
        }

        try
        {
            AssetClient         assetClient = myContext.getAssetClient();
            Map<String, String> templates   = new TreeMap<>();
            int                 startFrom   = 0;
            int                 pageSize    = myContext.getMaxPageSize();

            List<OpenMetadataRootElement> catalogTargets = assetClient.getCatalogTargets(myContext.getIntegrationConnectorGUID(),
                                                                                         elementOnly(assetClient.getQueryOptions(startFrom, pageSize)));

            while (catalogTargets != null)
            {
                for (OpenMetadataRootElement catalogTarget : catalogTargets)
                {
                    if ((catalogTarget != null) &&
                        (catalogTarget.getRelatedBy() != null) &&
                        (catalogTarget.getRelatedBy().getRelationshipProperties() instanceof CatalogTargetProperties catalogTargetProperties) &&
                        (catalogTargetProperties.getTemplates() != null))
                    {
                        for (Map.Entry<String, String> template : catalogTargetProperties.getTemplates().entrySet())
                        {
                            if ((template.getKey() != null) && (template.getValue() != null) && (! template.getValue().isBlank()))
                            {
                                templates.put(template.getKey().trim().toLowerCase(), template.getValue().trim());
                            }
                        }
                    }
                }

                /*
                 * A page size of zero means everything was returned in the first page.
                 */
                if (pageSize <= 0)
                {
                    break;
                }

                startFrom      = startFrom + pageSize;
                catalogTargets = assetClient.getCatalogTargets(myContext.getIntegrationConnectorGUID(),
                                                               elementOnly(assetClient.getQueryOptions(startFrom, pageSize)));
            }

            /*
             * A template that could not be used is tried again, in case it has been loaded or corrected.
             */
            catalogTargetTemplateDetails.clear();

            if (! templates.equals(catalogTargetTemplates))
            {
                catalogTargetTemplates = templates;

                logRecord(methodName, OpenLineageIntegrationConnectorAuditCode.CATALOG_TARGET_TEMPLATES.getMessageDefinition(connectorName,
                                                                                                                             templates.toString()));
            }
        }
        catch (Exception error)
        {
            /*
             * The templates from the last successful refresh (or the defaults) are still used.
             */
            logExceptionRecord(methodName,
                               OpenLineageIntegrationConnectorAuditCode.UNEXPECTED_EXCEPTION.getMessageDefinition(connectorName,
                                                                                                                  error.getClass().getName(),
                                                                                                                  methodName,
                                                                                                                  error.getMessage()),
                               error);
        }
    }


    /**
     * Write the cached classifications before the connector shuts down, so the changes from the events received
     * since the last refresh are not lost.
     *
     * @throws ConnectorCheckedException there is a problem within the connector.
     */
    @Override
    public void disconnect() throws ConnectorCheckedException
    {
        if (myContext != null)
        {
            writeCachedClassifications();
        }

        super.disconnect();
    }


    /**
     * Apply the run events received since the last refresh to the RunMetrics and DataScope classifications.  Each
     * element's queue is taken before its classification is read, so events that arrive during the update are kept
     * for the next refresh.  If the repository is unavailable, the events are put back to try again on the next
     * refresh.  If the element is no longer there, or the connector is not permitted to change it, trying again
     * will not help, so the events are discarded.
     */
    private void writeCachedClassifications()
    {
        final String methodName = "writeCachedClassifications";

        int updatedElements = 0;

        for (String processGUID : takePendingGUIDs(pendingRunMetrics))
        {
            List<OpenLineageRunEvent> events;

            synchronized (pendingClassificationLock)
            {
                events = pendingRunMetrics.remove(processGUID);
            }

            if (events == null)
            {
                continue;
            }

            try
            {
                ClassificationExplorerClient classificationClient = myContext.getClassificationExplorerClient();

                /*
                 * A process step is not an asset, so the element is retrieved generically.
                 */
                OpenMetadataRootElement process    = classificationClient.getRootElementByGUID(processGUID, elementOnly(classificationClient.getGetOptions()));
                RunMetricsProperties    runMetrics = new RunMetricsProperties();
                boolean                 classified = false;

                if ((process != null) && (process.getElementHeader() != null) && (process.getElementHeader().getRunMetrics() != null))
                {
                    classified = true;

                    if (process.getElementHeader().getRunMetrics().getClassificationProperties() instanceof RunMetricsProperties existingMetrics)
                    {
                        runMetrics = new RunMetricsProperties(existingMetrics);
                    }
                }

                for (OpenLineageRunEvent event : events)
                {
                    applyRunEvent(runMetrics, event);
                }

                if (classified)
                {
                    classificationClient.updateRunMetricsClassification(processGUID, runMetrics, classificationClient.getUpdateOptions(false));
                }
                else
                {
                    classificationClient.addRunMetricsClassification(processGUID, runMetrics, classificationClient.getMetadataSourceOptions());
                }

                updatedElements++;
            }
            catch (Exception error)
            {
                handleWriteFailure(pendingRunMetrics, processGUID, events, "process run metrics", error, methodName);
            }
        }

        for (String assetGUID : takePendingGUIDs(pendingDataScopes))
        {
            List<PendingDataScopeChange> changes;

            synchronized (pendingClassificationLock)
            {
                changes = pendingDataScopes.remove(assetGUID);
            }

            if (changes == null)
            {
                continue;
            }

            try
            {
                ClassificationExplorerClient classificationClient = myContext.getClassificationExplorerClient();

                /*
                 * The dataset may be an asset or a schema attribute such as a table, so it is retrieved generically.
                 */
                OpenMetadataRootElement asset      = classificationClient.getRootElementByGUID(assetGUID, elementOnly(classificationClient.getGetOptions()));
                DataScopeProperties     dataScope  = new DataScopeProperties();
                boolean                 classified = false;

                if ((asset != null) && (asset.getElementHeader() != null) && (asset.getElementHeader().getDataScope() != null))
                {
                    classified = true;

                    if (asset.getElementHeader().getDataScope().getClassificationProperties() instanceof DataScopeProperties existingProperties)
                    {
                        dataScope = new DataScopeProperties(existingProperties);
                    }
                }

                for (PendingDataScopeChange change : changes)
                {
                    if (change.output() == null)
                    {
                        applyDataScopeRead(dataScope, change.event());
                    }
                    else
                    {
                        applyDataScopeWrite(dataScope, change.event(), change.output());
                    }
                }

                if (classified)
                {
                    classificationClient.updateDataScopeClassification(assetGUID, dataScope, classificationClient.getUpdateOptions(false));
                }
                else
                {
                    classificationClient.addDataScopeClassification(assetGUID, dataScope, classificationClient.getMetadataSourceOptions());
                }

                updatedElements++;
            }
            catch (Exception error)
            {
                handleWriteFailure(pendingDataScopes, assetGUID, changes, "data scope", error, methodName);
            }
        }

        if (updatedElements > 0)
        {
            logRecord(methodName,
                      OpenLineageIntegrationConnectorAuditCode.CLASSIFICATIONS_WRITTEN.getMessageDefinition(connectorName,
                                                                                                           Integer.toString(updatedElements)));
        }
    }


    /**
     * Return the GUIDs of the elements with queued changes.
     *
     * @param pendingChanges queued changes
     * @return list of element GUIDs
     */
    private List<String> takePendingGUIDs(Map<String, ?> pendingChanges)
    {
        synchronized (pendingClassificationLock)
        {
            return new ArrayList<>(pendingChanges.keySet());
        }
    }


    /**
     * Queue a change to an element's classification for the next refresh.
     *
     * @param pendingChanges queued changes
     * @param elementGUID element to change
     * @param change change to queue
     * @param <C> type of change
     */
    private <C> void queueChange(Map<String, List<C>> pendingChanges,
                                 String               elementGUID,
                                 C                    change)
    {
        synchronized (pendingClassificationLock)
        {
            pendingChanges.computeIfAbsent(elementGUID, guid -> new ArrayList<>()).add(change);
        }
    }


    /**
     * Handle a classification that could not be updated.  If the element is no longer there, or the connector is
     * not permitted to change it, trying again will not help, so the changes are discarded.  Otherwise, the
     * repository is probably unavailable, so the changes are put back in front of any that arrived since, ready
     * for the next refresh.
     *
     * @param pendingChanges queued changes
     * @param elementGUID element that was being updated
     * @param changes the changes that were taken from the queue
     * @param metadataDescription what could not be written
     * @param error exception from the update
     * @param methodName calling method
     * @param <C> type of change
     */
    private <C> void handleWriteFailure(Map<String, List<C>> pendingChanges,
                                        String               elementGUID,
                                        List<C>              changes,
                                        String               metadataDescription,
                                        Exception            error,
                                        String               methodName)
    {
        if ((! (error instanceof InvalidParameterException)) && (! (error instanceof UserNotAuthorizedException)))
        {
            synchronized (pendingClassificationLock)
            {
                List<C> laterChanges = pendingChanges.remove(elementGUID);

                List<C> allChanges = new ArrayList<>(changes);

                if (laterChanges != null)
                {
                    allChanges.addAll(laterChanges);
                }

                pendingChanges.put(elementGUID, allChanges);
            }
        }

        logOptionalMetadataFailed(methodName, metadataDescription, "the run events received since the last refresh for element " + elementGUID, error);
    }


    /* =======================================================================================
     * Event entry points
     */

    /**
     * Called each time an open lineage run event is published to the integration daemon.
     *
     * @param event bean representation of the run event
     * @param rawEvent event in Json form from the originator - may have facets that are not known to Egeria
     */
    @Override
    public void processOpenLineageRunEvent(OpenLineageRunEvent event,
                                           String              rawEvent)
    {
        final String methodName = "processOpenLineageRunEvent";

        if ((event == null) || (myContext == null))
        {
            return;
        }

        String eventDescription = getEventDescription(event);

        try
        {
            /*
             * The job's process is the hub of the lineage - nothing else can be catalogued without it.
             */
            CataloguedElement jobProcess;
            CataloguedElement metricsElement;
            CataloguedElement runProcess = null;

            OpenLineageGovernanceActionResolver.GovernanceActionElements governanceAction = resolveGovernanceAction(event.getRun(), eventDescription);

            if (governanceAction != null)
            {
                /*
                 * A run of a governance action process: the lineage is attached to the governance action process,
                 * the run metrics are kept on the process step (each step runs separately), and the process
                 * instance already represents this run.
                 */
                jobProcess = new CataloguedElement(governanceAction.processGUID(), governanceAction.processQualifiedName(), null);
                runProcess = new CataloguedElement(governanceAction.processInstanceGUID(), governanceAction.processInstanceQualifiedName(), null);

                if (governanceAction.processStepGUID() == null)
                {
                    metricsElement = null;
                }
                else
                {
                    metricsElement = new CataloguedElement(governanceAction.processStepGUID(), governanceAction.processStepQualifiedName(), null);
                }
            }
            else
            {
                CataloguedElement parentProcess = syncParentJobs(event.getRun(), event.getJob(), eventDescription);

                jobProcess     = syncJob(event.getJob(), parentProcess, eventDescription);
                metricsElement = jobProcess;
            }

            if (jobProcess == null)
            {
                return;
            }

            List<String> iscQualifiedNames = getISCQualifiedNames(event.getRun());

            List<CataloguedElement> inputAssets  = syncInputDataSets(event.getInputs(), jobProcess, iscQualifiedNames, eventDescription);
            List<CataloguedElement> outputAssets = syncOutputDataSets(event.getOutputs(), jobProcess, iscQualifiedNames, eventDescription);

            syncJobDependencies(event.getRun(), jobProcess, iscQualifiedNames, eventDescription);
            syncExplicitLineage(event.getJob(), jobProcess, iscQualifiedNames, eventDescription);
            syncColumnLineage(event.getOutputs(), outputAssets, iscQualifiedNames, eventDescription);

            /*
             * The remaining metadata is optional and does not affect the lineage so a failure in one part
             * should not stop the others.
             */
            if ((catalogRuns) && (governanceAction == null))
            {
                runProcess = syncRun(event, jobProcess, eventDescription);

                if ((catalogRunLineage) && (runProcess != null))
                {
                    syncRunLineage(runProcess, inputAssets, outputAssets, iscQualifiedNames, eventDescription);
                }
            }

            if (governanceAction == null)
            {
                syncRunRetry(event, jobProcess, runProcess, iscQualifiedNames, eventDescription);
                syncParametricSweep(event, jobProcess, runProcess, eventDescription);
                syncRunParameters(event, runProcess, eventDescription);
            }

            if (metricsElement != null)
            {
                updateProcessMetrics(event, metricsElement);
            }

            /*
             * A run of a governance action process is not escalated: its failure is already recorded by the
             * engine action and the process instance.
             */
            boolean escalateFailure = (escalateFailures) && (governanceAction == null) && (isFailedRun(event.getEventType()));

            if ((captureStatistics) || (captureDataQuality) || (escalateFailure))
            {
                captureRunObservations(event, jobProcess, runProcess, inputAssets, outputAssets, escalateFailure, eventDescription);
            }

            if (updateDataScope)
            {
                updateDataScope(event, inputAssets, outputAssets);
            }
        }
        catch (Exception error)
        {
            logUnexpectedException(methodName, error, rawEvent, event);
        }
    }


    /**
     * Called each time an open lineage job event is published to the integration daemon.  Job events describe a job
     * and its inputs/outputs independently of a run - typically when the job is deployed.
     *
     * @param event bean representation of the job event
     * @param rawEvent event in Json form from the originator - may have facets that are not known to Egeria
     */
    @Override
    public void processOpenLineageJobEvent(OpenLineageJobEvent event,
                                           String              rawEvent)
    {
        final String methodName = "processOpenLineageJobEvent";

        if ((event == null) || (myContext == null))
        {
            return;
        }

        String eventDescription = "job event at " + event.getEventTime();

        try
        {
            CataloguedElement jobProcess = syncJob(event.getJob(), null, eventDescription);

            if (jobProcess != null)
            {
                List<CataloguedElement> outputAssets = syncOutputDataSets(event.getOutputs(), jobProcess, null, eventDescription);

                syncInputDataSets(event.getInputs(), jobProcess, null, eventDescription);
                syncExplicitLineage(event.getJob(), jobProcess, null, eventDescription);
                syncColumnLineage(event.getOutputs(), outputAssets, null, eventDescription);
            }
        }
        catch (Exception error)
        {
            logUnexpectedException(methodName, error, rawEvent, event);
        }
    }


    /**
     * Called each time an open lineage dataset event is published to the integration daemon.  Dataset events describe
     * a dataset independently of a run - typically when it is created or its schema changes.
     *
     * @param event bean representation of the dataset event
     * @param rawEvent event in Json form from the originator - may have facets that are not known to Egeria
     */
    @Override
    public void processOpenLineageDataSetEvent(OpenLineageDataSetEvent event,
                                               String                  rawEvent)
    {
        final String methodName = "processOpenLineageDataSetEvent";

        if ((event == null) || (myContext == null) || (event.getDataset() == null))
        {
            return;
        }

        String eventDescription = "dataset event at " + event.getEventTime();

        try
        {
            syncDataSet(event.getDataset().getNamespace(), event.getDataset().getName(), event.getDataset().getFacets(), null, eventDescription);
        }
        catch (Exception error)
        {
            logUnexpectedException(methodName, error, rawEvent, event);
        }
    }


    /* =======================================================================================
     * Jobs and runs
     */

    /**
     * Find or create the process that represents an OpenLineage job.
     *
     * @param job job from the event
     * @param parentProcess process that owns this job (from the parent run facet) or null
     * @param eventDescription description of the event for logging
     * @return catalogued process or null if the job is not identifiable (or is ambiguous)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private CataloguedElement syncJob(OpenLineageJob    job,
                                      CataloguedElement parentProcess,
                                      String            eventDescription) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        if (job == null)
        {
            return null;
        }

        return syncJob(job.getNamespace(), job.getName(), job.getFacets(), parentProcess, eventDescription);
    }


    /**
     * Find or create the process that represents an OpenLineage job.
     *
     * @param namespace job namespace
     * @param name job name
     * @param facets job facets (may be null)
     * @param parentProcess process that owns this job (from the parent run facet) or null.  A new process is anchored
     *                      to its parent and linked with an OWNED ProcessHierarchy relationship; an existing process
     *                      keeps its anchor and is linked with the same relationship.
     * @param eventDescription description of the event for logging
     * @return catalogued process or null if the job is not identifiable (or is ambiguous)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private CataloguedElement syncJob(String               namespace,
                                      String               name,
                                      OpenLineageJobFacets facets,
                                      CataloguedElement    parentProcess,
                                      String               eventDescription) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        return syncJob(namespace, name, facets, getJobTemplate(facets), parentProcess, eventDescription);
    }


    /**
     * Find or create the process that represents an OpenLineage job.
     *
     * @param namespace job namespace
     * @param name job name
     * @param facets job facets (may be null)
     * @param template catalog template for a new process (null for a generic DeployedSoftwareComponent)
     * @param parentProcess process that owns this job (from the parent run facet) or null.  A new process is anchored
     *                      to its parent and linked with an OWNED ProcessHierarchy relationship; an existing process
     *                      keeps its anchor and is linked with the same relationship.
     * @param eventDescription description of the event for logging
     * @return catalogued process or null if the job is not identifiable (or is ambiguous)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private CataloguedElement syncJob(String               namespace,
                                      String               name,
                                      OpenLineageJobFacets facets,
                                      CatalogTemplate      template,
                                      CataloguedElement    parentProcess,
                                      String               eventDescription) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {

        if (name == null)
        {
            logEventIgnored(eventDescription, "the job has no name");
            return null;
        }

        AssetClient processClient = myContext.getAssetClient(OpenMetadataType.PROCESS.typeName);

        String qualifiedName = getJobQualifiedName(namespace, name);

        /*
         * Look for the process this connector would have created (current and legacy naming), then for processes
         * created by other connectors that match on namespace and resource name - the same rules as for datasets.
         */
        OpenMetadataRootElement existingProcess = processClient.getAssetByUniqueName(qualifiedName,
                                                                                     OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                     elementOnly(processClient.getGetOptions()));

        if (existingProcess == null)
        {
            existingProcess = processClient.getAssetByUniqueName(LEGACY_JOB_QUALIFIED_NAME_PREFIX + name,
                                                                 OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                 elementOnly(processClient.getGetOptions()));
        }

        List<OpenMetadataRootElement> matchingProcesses = findMatchingAssets(namespace, name);
        List<OpenMetadataRootElement> peerDuplicates    = new ArrayList<>();

        if (existingProcess == null)
        {
            OpenMetadataRootElement compatibleMatch   = null;
            int                     compatibleMatches = 0;

            for (OpenMetadataRootElement matchingProcess : matchingProcesses)
            {
                if (propertyHelper.isTypeOf(matchingProcess.getElementHeader(), OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName))
                {
                    compatibleMatch = matchingProcess;
                    compatibleMatches++;
                }
            }

            if ((compatibleMatches == 1) && (matchingProcesses.size() == 1))
            {
                existingProcess = compatibleMatch;
            }
            else
            {
                peerDuplicates.addAll(matchingProcesses);
            }
        }
        else
        {
            for (OpenMetadataRootElement matchingProcess : matchingProcesses)
            {
                if (! existingProcess.getElementHeader().getGUID().equals(matchingProcess.getElementHeader().getGUID()))
                {
                    peerDuplicates.add(matchingProcess);
                }
            }
        }

        CataloguedElement process;

        if (existingProcess == null)
        {
            DeployedSoftwareComponentProperties processProperties = new DeployedSoftwareComponentProperties();

            processProperties.setTypeName(OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName);
            processProperties.setQualifiedName(qualifiedName);
            processProperties.setDisplayName(name);
            processProperties.setResourceName(name);
            processProperties.setNamespacePath(namespace);
            processProperties.setDeployedImplementationType(DeployedImplementationType.PROCESS.getDeployedImplementationType());

            fillJobProperties(processProperties, facets, new HashMap<>());

            if (template != null)
            {
                if (template.deployedImplementationType() != null)
                {
                    processProperties.setDeployedImplementationType(template.deployedImplementationType());
                }

                /*
                 * A template supplied by a catalog target may create a more specific type of process.
                 */
                if (template.definition() == null)
                {
                    processProperties.setTypeName(template.typeName());
                }
            }

            TemplateOptions            newElementOptions   = new TemplateOptions(processClient.getMetadataSourceOptions());
            ProcessHierarchyProperties hierarchyProperties = null;

            if (parentProcess != null)
            {
                /*
                 * The parent owns the new process: it becomes the anchor and the ProcessHierarchy relationship
                 * is created along with the element.
                 */
                newElementOptions.setAnchorGUID(parentProcess.guid());
                newElementOptions.setIsOwnAnchor(false);
                newElementOptions.setParentGUID(parentProcess.guid());
                newElementOptions.setParentRelationshipTypeName(OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName);
                newElementOptions.setParentAtEnd1(true);

                hierarchyProperties = new ProcessHierarchyProperties();
                hierarchyProperties.setContainmentType(ProcessContainmentType.OWNED);
            }
            else
            {
                newElementOptions.setIsOwnAnchor(true);
            }

            String processGUID = createAsset(processClient,
                                             newElementOptions,
                                             template,
                                             processProperties,
                                             getPlaceholderProperties(template, namespace, name, processProperties.getDescription()),
                                             hierarchyProperties);

            processClient.publishElement(processGUID);

            addOwnership(processGUID, (facets == null) ? null : facets.getOwnership(), null);

            logElementCatalogued(processProperties.getTypeName(), qualifiedName, processGUID, "job", name);

            process = new CataloguedElement(processGUID, qualifiedName, null);

            if (parentProcess != null)
            {
                rememberRelationship(parentProcess.guid(), processGUID, OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName);
                logLineageCatalogued(OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName, parentProcess.qualifiedName(), qualifiedName);
            }
        }
        else
        {
            String processGUID = existingProcess.getElementHeader().getGUID();

            process = new CataloguedElement(processGUID, getQualifiedName(existingProcess), existingProcess);

            /*
             * Fill in any properties that are missing from the existing process.  Existing values are not
             * overwritten because they may have been set by a steward.
             */
            if ((facets != null) && (existingProcess.getProperties() instanceof ProcessProperties existingProperties))
            {
                DeployedSoftwareComponentProperties updateProperties = new DeployedSoftwareComponentProperties();
                Map<String, String> additionalProperties = new HashMap<>();

                if (existingProperties.getAdditionalProperties() != null)
                {
                    additionalProperties.putAll(existingProperties.getAdditionalProperties());
                }

                fillJobProperties(updateProperties, facets, additionalProperties);

                boolean changed = false;

                if ((existingProperties.getDescription() == null) && (updateProperties.getDescription() != null))
                {
                    changed = true;
                }
                else
                {
                    updateProperties.setDescription(null);
                }

                if ((existingProperties.getFormula() == null) && (updateProperties.getFormula() != null))
                {
                    changed = true;
                }
                else
                {
                    updateProperties.setFormula(null);
                    updateProperties.setFormulaType(null);
                }

                if ((existingProperties.getDeployedImplementationType() == null) && (updateProperties.getDeployedImplementationType() != null))
                {
                    changed = true;
                }
                else
                {
                    updateProperties.setDeployedImplementationType(null);
                }

                updateProperties.setImplementationLanguage(null);

                if (! additionalProperties.equals(existingProperties.getAdditionalProperties()))
                {
                    updateProperties.setAdditionalProperties(additionalProperties);
                    changed = true;
                }
                else
                {
                    updateProperties.setAdditionalProperties(null);
                }

                if (changed)
                {
                    processClient.updateAsset(processGUID, processClient.getUpdateOptions(true), updateProperties);
                }

                if (existingProcess.getElementHeader().getOwnership() == null)
                {
                    addOwnership(processGUID, facets.getOwnership(), null);
                }
            }
        }

        if ((parentProcess != null) && (! parentProcess.guid().equals(process.guid())))
        {
            ensureProcessHierarchy(parentProcess, process);
        }

        linkPeerDuplicates(process, peerDuplicates, namespace, name, eventDescription);

        return process;
    }


    /**
     * Extract the qualified name of an existing element.
     *
     * @param element element
     * @return qualified name
     */
    private String getQualifiedName(OpenMetadataRootElement element)
    {
        if (element.getProperties() instanceof org.odpi.openmetadata.frameworks.openmetadata.properties.ReferenceableProperties referenceableProperties)
        {
            return referenceableProperties.getQualifiedName();
        }

        return null;
    }


    /**
     * Copy the values from the job facets into the process properties.
     *
     * @param processProperties properties to fill
     * @param facets job facets (may be null)
     * @param additionalProperties additional properties map to fill (facets that have no natural home in the process properties)
     */
    private void fillJobProperties(DeployedSoftwareComponentProperties processProperties,
                                   OpenLineageJobFacets                facets,
                                   Map<String, String>                 additionalProperties)
    {
        if (facets == null)
        {
            return;
        }

        if ((facets.getDocumentation() != null) && (facets.getDocumentation().getDescription() != null))
        {
            processProperties.setDescription(facets.getDocumentation().getDescription());
        }

        if ((facets.getSql() != null) && (facets.getSql().getQuery() != null))
        {
            processProperties.setFormula(facets.getSql().getQuery());

            if (facets.getSql().getDialect() != null)
            {
                processProperties.setFormulaType("SQL:" + facets.getSql().getDialect());
            }
            else
            {
                processProperties.setFormulaType("SQL");
            }
        }

        if (facets.getSourceCode() != null)
        {
            processProperties.setImplementationLanguage(facets.getSourceCode().getLanguage());
        }

        OpenLineageJobTypeJobFacet jobType = facets.getJobType();

        if (jobType != null)
        {
            if ((jobType.getIntegration() != null) && (jobType.getJobType() != null))
            {
                processProperties.setDeployedImplementationType(jobType.getIntegration() + " " + jobType.getJobType());
            }
            else if (jobType.getIntegration() != null)
            {
                processProperties.setDeployedImplementationType(jobType.getIntegration());
            }

            putIfNotNull(additionalProperties, "jobType.processingType", jobType.getProcessingType());
            putIfNotNull(additionalProperties, "jobType.integration", jobType.getIntegration());
            putIfNotNull(additionalProperties, "jobType.jobType", jobType.getJobType());
        }

        OpenLineageSourceCodeLocationJobFacet sourceCodeLocation = facets.getSourceCodeLocation();

        if (sourceCodeLocation != null)
        {
            putIfNotNull(additionalProperties, "sourceCodeLocation.type", sourceCodeLocation.getType());
            putIfNotNull(additionalProperties, "sourceCodeLocation.url", sourceCodeLocation.getUrl());
            putIfNotNull(additionalProperties, "sourceCodeLocation.repoUrl", sourceCodeLocation.getRepoUrl());
            putIfNotNull(additionalProperties, "sourceCodeLocation.path", sourceCodeLocation.getPath());
            putIfNotNull(additionalProperties, "sourceCodeLocation.version", sourceCodeLocation.getVersion());
            putIfNotNull(additionalProperties, "sourceCodeLocation.tag", sourceCodeLocation.getTag());
            putIfNotNull(additionalProperties, "sourceCodeLocation.branch", sourceCodeLocation.getBranch());
            putIfNotNull(additionalProperties, "sourceCodeLocation.pullRequestNumber", sourceCodeLocation.getPullRequestNumber());
        }

        if ((facets.getTags() != null) && (facets.getTags().getTags() != null))
        {
            for (OpenLineageTagsJobFacetTag tag : facets.getTags().getTags())
            {
                if ((tag != null) && (tag.getKey() != null))
                {
                    putIfNotNull(additionalProperties, "tag:" + tag.getKey(), tag.getValue());
                }
            }
        }

        if (! additionalProperties.isEmpty())
        {
            processProperties.setAdditionalProperties(additionalProperties);
        }
    }


    /**
     * Create the processes for the root job and parent job (if any) from the parent run facet.  The root job owns
     * the parent job and the parent job owns the event's job, so the processes are created from the top down and
     * the immediate owner of the event's job is returned so that its process can be anchored to it.
     *
     * @param run run from the event
     * @param eventDescription description of the event for logging
     * @return process that owns the event's job (the parent, or the root if there is no separate parent), or null
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private CataloguedElement syncParentJobs(OpenLineageRun run,
                                             OpenLineageJob job,
                                             String         eventDescription) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        if ((run == null) || (run.getFacets() == null) || (run.getFacets().getParent() == null))
        {
            return null;
        }

        OpenLineageParentRunFacet parent = run.getFacets().getParent();

        /*
         * The parent run facet does not say what type of job the parent is.  The parent of an Apache Airflow task
         * is its DAG; any other parent is just a job.
         */
        CatalogTemplate parentTemplate;

        if (isAirflowTask(job))
        {
            parentTemplate = getJobTemplate(AIRFLOW_INTEGRATION, AIRFLOW_DAG_JOB_TYPE);
        }
        else
        {
            parentTemplate = getJobTemplate(null, null);
        }

        CataloguedElement rootProcess   = null;
        CataloguedElement parentProcess = null;

        if ((parent.getRoot() != null) && (parent.getRoot().getJob() != null) && (parent.getRoot().getJob().getName() != null))
        {
            rootProcess = syncJob(parent.getRoot().getJob().getNamespace(), parent.getRoot().getJob().getName(), null, parentTemplate, null, eventDescription);
        }

        if ((parent.getJob() != null) && (parent.getJob().getName() != null))
        {
            if ((rootProcess != null) &&
                (parent.getJob().getName().equals(parent.getRoot().getJob().getName())) &&
                (java.util.Objects.equals(parent.getJob().getNamespace(), parent.getRoot().getJob().getNamespace())))
            {
                parentProcess = rootProcess;
            }
            else
            {
                parentProcess = syncJob(parent.getJob().getNamespace(), parent.getJob().getName(), null, parentTemplate, rootProcess, eventDescription);
            }
        }

        if (parentProcess != null)
        {
            return parentProcess;
        }

        return rootProcess;
    }


    /**
     * Create an OWNED ProcessHierarchy relationship between two processes if it does not already exist.  This is
     * used when the child process already existed (so its anchor is left alone).
     *
     * @param parentProcess parent
     * @param childProcess child
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void ensureProcessHierarchy(CataloguedElement parentProcess,
                                        CataloguedElement childProcess) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        if (! isRelationshipKnown(parentProcess.guid(), childProcess.guid(), OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName))
        {
            AssetClient processClient = myContext.getAssetClient(OpenMetadataType.PROCESS.typeName);

            ProcessHierarchyProperties properties = new ProcessHierarchyProperties();
            properties.setContainmentType(ProcessContainmentType.OWNED);

            processClient.linkProcessHierarchy(parentProcess.guid(),
                                               childProcess.guid(),
                                               new MakeAnchorOptions(processClient.getMetadataSourceOptions()),
                                               properties);

            rememberRelationship(parentProcess.guid(), childProcess.guid(), OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName);

            logLineageCatalogued(OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName, parentProcess.qualifiedName(), childProcess.qualifiedName());
        }
    }


    /**
     * Create ControlFlow relationships between the job's process and the processes of its upstream/downstream jobs
     * described in the jobDependencies run facet.
     *
     * @param run run from the event
     * @param jobProcess catalogued process for the job
     * @param iscQualifiedNames qualified names of the information supply chains for the lineage (may be empty)
     * @param eventDescription description of the event for logging
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void syncJobDependencies(OpenLineageRun    run,
                                     CataloguedElement jobProcess,
                                     List<String>      iscQualifiedNames,
                                     String            eventDescription) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        if ((run == null) || (run.getFacets() == null) || (run.getFacets().getJobDependencies() == null))
        {
            return;
        }

        OpenLineageJobDependenciesRunFacet jobDependencies = run.getFacets().getJobDependencies();

        if (jobDependencies.getUpstream() != null)
        {
            for (OpenLineageJobDependenciesRunFacetDependency dependency : jobDependencies.getUpstream())
            {
                if ((dependency != null) && (dependency.getJob() != null))
                {
                    CataloguedElement upstreamProcess = syncJob(dependency.getJob().getNamespace(), dependency.getJob().getName(), null, null, eventDescription);

                    if (upstreamProcess != null)
                    {
                        ensureControlFlow(upstreamProcess, jobProcess, dependency, iscQualifiedNames);
                    }
                }
            }
        }

        if (jobDependencies.getDownstream() != null)
        {
            for (OpenLineageJobDependenciesRunFacetDependency dependency : jobDependencies.getDownstream())
            {
                if ((dependency != null) && (dependency.getJob() != null))
                {
                    CataloguedElement downstreamProcess = syncJob(dependency.getJob().getNamespace(), dependency.getJob().getName(), null, null, eventDescription);

                    if (downstreamProcess != null)
                    {
                        ensureControlFlow(jobProcess, downstreamProcess, dependency, iscQualifiedNames);
                    }
                }
            }
        }
    }


    /**
     * Create a ControlFlow relationship between two processes if it does not already exist.
     *
     * @param fromProcess upstream process
     * @param toProcess downstream process
     * @param dependency details of the dependency (may be null)
     * @param iscQualifiedNames qualified names of the information supply chains for the lineage (may be empty)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void ensureControlFlow(CataloguedElement                           fromProcess,
                                   CataloguedElement                           toProcess,
                                   OpenLineageJobDependenciesRunFacetDependency dependency,
                                   List<String>                                iscQualifiedNames) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        ControlFlowProperties properties = new ControlFlowProperties();

        if (dependency != null)
        {
            properties.setLabel(dependency.getDependencyType());
            properties.setGuard(dependency.getStatusTriggerRule());
            properties.setDescription(dependency.getSequenceTriggerRule());
        }

        ensureLineage(fromProcess, toProcess, OpenMetadataType.CONTROL_FLOW_RELATIONSHIP.typeName, properties, DERIVED_FROM_JOB_DEPENDENCIES_FACET, iscQualifiedNames);
    }


    /**
     * Create a run element (TransientEmbeddedProcess) for the run, owned by the job's process, or update it with the
     * latest status if it already exists.  The run facets are recorded in the run's additional properties.
     *
     * @param event run event
     * @param jobProcess catalogued process for the job
     * @param eventDescription description of the event for logging
     * @return catalogued run element (null if the run could not be catalogued)
     */
    private CataloguedElement syncRun(OpenLineageRunEvent event,
                                      CataloguedElement   jobProcess,
                                      String              eventDescription)
    {
        final String methodName = "syncRun";

        try
        {
            if ((event.getRun() == null) || (event.getRun().getRunId() == null))
            {
                return null;
            }

            OpenLineageRun run           = event.getRun();
            String         runId         = run.getRunId().toString();
            String         qualifiedName = getRunQualifiedName(event.getJob(), runId);

            AssetClient processClient = myContext.getAssetClient(OpenMetadataType.PROCESS.typeName);

            OpenMetadataRootElement existingRun = processClient.getAssetByUniqueName(qualifiedName,
                                                                                     OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                     elementOnly(processClient.getGetOptions()));

            ProcessProperties runProperties = new ProcessProperties();
            Map<String, String> additionalProperties = new HashMap<>();

            if ((existingRun != null) && (existingRun.getProperties() instanceof ProcessProperties existingProperties) && (existingProperties.getAdditionalProperties() != null))
            {
                additionalProperties.putAll(existingProperties.getAdditionalProperties());
            }

            runProperties.setTypeName(OpenMetadataType.TRANSIENT_EMBEDDED_PROCESS.typeName);
            runProperties.setQualifiedName(qualifiedName);
            runProperties.setIdentifier(runId);
            runProperties.setDisplayName(event.getJob().getName() + " run " + runId);
            runProperties.setResourceName(runId);
            runProperties.setNamespacePath(event.getJob().getNamespace());
            runProperties.setDeployedImplementationType(DeployedImplementationType.PROCESS.getDeployedImplementationType());
            runProperties.setActivityStatus(getActivityStatus(event.getEventType()));

            Date eventTime = parseTimestamp(event.getEventTime());

            if ("START".equals(event.getEventType()))
            {
                runProperties.setStartTime(eventTime);
            }
            else if (("COMPLETE".equals(event.getEventType())) || ("FAIL".equals(event.getEventType())) || ("ABORT".equals(event.getEventType())))
            {
                runProperties.setCompletionTime(eventTime);
            }

            putIfNotNull(additionalProperties, "lastEventType", event.getEventType());
            putIfNotNull(additionalProperties, "lastEventTime", event.getEventTime());
            putIfNotNull(additionalProperties, "producer", event.getProducer());

            OpenLineageRunFacets facets = run.getFacets();

            if (facets != null)
            {
                if (facets.getNominalTime() != null)
                {
                    runProperties.setRequestedStartTime(parseTimestamp(facets.getNominalTime().getNominalStartTime()));
                    putIfNotNull(additionalProperties, "nominalStartTime", facets.getNominalTime().getNominalStartTime());
                    putIfNotNull(additionalProperties, "nominalEndTime", facets.getNominalTime().getNominalEndTime());
                }

                if (facets.getParent() != null)
                {
                    if (facets.getParent().getRun() != null)
                    {
                        putIfNotNull(additionalProperties, "parentRunId", facets.getParent().getRun().getRunId());
                    }
                    if ((facets.getParent().getRoot() != null) && (facets.getParent().getRoot().getRun() != null))
                    {
                        putIfNotNull(additionalProperties, "rootRunId", facets.getParent().getRoot().getRun().getRunId());
                    }
                }

                if (facets.getProcessingEngine() != null)
                {
                    putIfNotNull(additionalProperties, "processingEngine.name", facets.getProcessingEngine().getName());
                    putIfNotNull(additionalProperties, "processingEngine.version", facets.getProcessingEngine().getVersion());
                    putIfNotNull(additionalProperties, "processingEngine.openlineageAdapterVersion", facets.getProcessingEngine().getOpenlineageAdapterVersion());
                }

                if (facets.getErrorMessage() != null)
                {
                    putIfNotNull(additionalProperties, "errorMessage", facets.getErrorMessage().getMessage());
                    putIfNotNull(additionalProperties, "errorMessage.programmingLanguage", facets.getErrorMessage().getProgrammingLanguage());
                }

                if (facets.getExternalQuery() != null)
                {
                    putIfNotNull(additionalProperties, "externalQuery.id", facets.getExternalQuery().getExternalQueryId());
                    putIfNotNull(additionalProperties, "externalQuery.source", facets.getExternalQuery().getSource());
                }

                if (facets.getExtractionError() != null)
                {
                    putIfNotNull(additionalProperties, "extractionError.totalTasks", facets.getExtractionError().getTotalTasks());
                    putIfNotNull(additionalProperties, "extractionError.failedTasks", facets.getExtractionError().getFailedTasks());
                }

                if ((facets.getExecutionParameters() != null) && (facets.getExecutionParameters().getParameters() != null))
                {
                    for (OpenLineageExecutionParametersRunFacetParameter parameter : facets.getExecutionParameters().getParameters())
                    {
                        if ((parameter != null) && (parameter.getKey() != null))
                        {
                            putIfNotNull(additionalProperties, "parameter:" + parameter.getKey(), parameter.getValue());
                        }
                    }
                }

                OpenLineageEgeriaRunRetryRunFacet runRetry = OpenLineageEgeriaFacetReader.getRunRetry(facets, runRetryFacetNames);

                if (runRetry != null)
                {
                    putIfNotNull(additionalProperties, "runRetry.priorRunId", runRetry.getPriorRunId());
                    putIfNotNull(additionalProperties, "runRetry.attempt", runRetry.getAttempt());
                    putIfNotNull(additionalProperties, "runRetry.reason", runRetry.getReason());
                }

                OpenLineageEgeriaParametricSweepRunFacet parametricSweep = OpenLineageEgeriaFacetReader.getParametricSweep(facets, parametricSweepFacetNames);

                if (parametricSweep != null)
                {
                    putIfNotNull(additionalProperties, "parametricSweep.name", parametricSweep.getSweepName());
                    putIfNotNull(additionalProperties, "parametricSweep.designPoint", parametricSweep.getDesignPoint());

                    if (parametricSweep.getParameters() != null)
                    {
                        for (Map.Entry<String, String> parameter : parametricSweep.getParameters().entrySet())
                        {
                            putIfNotNull(additionalProperties, "parameter:" + parameter.getKey(), parameter.getValue());
                        }
                    }
                }

                if ((facets.getTags() != null) && (facets.getTags().getTags() != null))
                {
                    for (OpenLineageTagsRunFacetTag tag : facets.getTags().getTags())
                    {
                        if ((tag != null) && (tag.getKey() != null))
                        {
                            putIfNotNull(additionalProperties, "tag:" + tag.getKey(), tag.getValue());
                        }
                    }
                }
            }

            runProperties.setAdditionalProperties(additionalProperties);

            if (existingRun == null)
            {
                /*
                 * The run is anchored to the job's process and linked to it with a ProcessHierarchy relationship.
                 */
                NewElementOptions newElementOptions = new NewElementOptions(processClient.getMetadataSourceOptions());

                newElementOptions.setAnchorGUID(jobProcess.guid());
                newElementOptions.setIsOwnAnchor(false);
                newElementOptions.setParentGUID(jobProcess.guid());
                newElementOptions.setParentRelationshipTypeName(OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName);
                newElementOptions.setParentAtEnd1(true);

                ProcessHierarchyProperties hierarchyProperties = new ProcessHierarchyProperties();
                hierarchyProperties.setContainmentType(ProcessContainmentType.OWNED);

                String runGUID = processClient.createAsset(newElementOptions, null, runProperties, hierarchyProperties);

                logElementCatalogued(OpenMetadataType.TRANSIENT_EMBEDDED_PROCESS.typeName, qualifiedName, runGUID, "run", runId);

                return new CataloguedElement(runGUID, qualifiedName, null);
            }
            else
            {
                String runGUID = existingRun.getElementHeader().getGUID();

                processClient.updateAsset(runGUID, processClient.getUpdateOptions(true), runProperties);

                return new CataloguedElement(runGUID, qualifiedName, existingRun);
            }
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "run details", eventDescription, error);
        }

        return null;
    }


    /**
     * Link a run to the datasets that it read and wrote, with the same lineage relationships that link the datasets
     * to the job's process (DataFlow for an asset; DataMapping for a table, plus a DataFlow to the table's asset).
     * The lineage on the job's process shows every dataset that any of its runs has used; this shows the datasets
     * that this run used.
     *
     * @param runProcess catalogued run
     * @param inputAssets catalogued input datasets (may include nulls)
     * @param outputAssets catalogued output datasets (may include nulls)
     * @param iscQualifiedNames qualified names of the information supply chains for the lineage (may be empty)
     * @param eventDescription description of the event for logging
     */
    private void syncRunLineage(CataloguedElement       runProcess,
                                List<CataloguedElement> inputAssets,
                                List<CataloguedElement> outputAssets,
                                List<String>            iscQualifiedNames,
                                String                  eventDescription)
    {
        final String methodName = "syncRunLineage";

        try
        {
            for (CataloguedElement inputAsset : inputAssets)
            {
                ensureDataLineage(inputAsset, runProcess, null, DERIVED_FROM_RUN_INPUTS_AND_OUTPUTS, iscQualifiedNames);
            }

            for (CataloguedElement outputAsset : outputAssets)
            {
                ensureDataLineage(runProcess, outputAsset, null, DERIVED_FROM_RUN_INPUTS_AND_OUTPUTS, iscQualifiedNames);
            }
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "run lineage", eventDescription, error);
        }
    }


    /**
     * Maintain the RunMetrics classification on the job's process (or, for a governance action process, on the
     * process step).  This is always maintained (whether or not runs are catalogued as elements) so that the process
     * records how often it runs and how much data it handles.  The event is queued and applied on the next refresh.
     *
     * @param event run event
     * @param jobProcess catalogued process (or process step) that holds the run metrics
     */
    private void updateProcessMetrics(OpenLineageRunEvent event,
                                      CataloguedElement   jobProcess)
    {
        queueChange(pendingRunMetrics, jobProcess.guid(), event);
    }


    /**
     * Update run metrics with the details of a run event: the run count and timings, and the volumes of data
     * read and written if the event reports them.
     *
     * @param runMetrics run metrics to update
     * @param event run event
     */
    void applyRunEvent(RunMetricsProperties runMetrics,
                       OpenLineageRunEvent  event)
    {
        String runId     = getRunId(event);
        String eventType = event.getEventType();
        Date   eventTime = parseTimestamp(event.getEventTime());

        if ((runId != null) && (! runId.equals(runMetrics.getLastRunId())))
        {
            /*
             * First event seen for this run.
             */
            runMetrics.setRunCount(OpenMetadataProperty.RUN_COUNT.longValueOrDefault(runMetrics.getRunCount()) + 1);
            runMetrics.setFailedRunCount(OpenMetadataProperty.FAILED_RUN_COUNT.longValueOrDefault(runMetrics.getFailedRunCount()));
            runMetrics.setLastRunId(runId);
            runMetrics.setLastRunStartTime(eventTime);
            runMetrics.setLastRunEndTime(null);
            runMetrics.setLastRunDuration(0L);

            if (runMetrics.getFirstRunStartTime() == null)
            {
                runMetrics.setFirstRunStartTime(eventTime);
            }
        }

        if (("START".equals(eventType)) && (eventTime != null))
        {
            runMetrics.setLastRunStartTime(eventTime);

            if ((runMetrics.getFirstRunStartTime() == null) || (eventTime.before(runMetrics.getFirstRunStartTime())))
            {
                runMetrics.setFirstRunStartTime(eventTime);
            }
        }

        if (eventType != null)
        {
            runMetrics.setLastRunStatus(eventType);
        }

        if (("COMPLETE".equals(eventType)) || ("FAIL".equals(eventType)) || ("ABORT".equals(eventType)))
        {
            runMetrics.setLastRunEndTime(eventTime);

            if ((runMetrics.getLastRunStartTime() != null) && (eventTime != null))
            {
                long duration = eventTime.getTime() - runMetrics.getLastRunStartTime().getTime();

                runMetrics.setLastRunDuration(duration);
                runMetrics.setTotalRunDuration(OpenMetadataProperty.TOTAL_RUN_DURATION.longValueOrDefault(runMetrics.getTotalRunDuration()) + duration);
            }

            if ("FAIL".equals(eventType))
            {
                runMetrics.setFailedRunCount(OpenMetadataProperty.FAILED_RUN_COUNT.longValueOrDefault(runMetrics.getFailedRunCount()) + 1);
            }
        }

        long    rowsRead          = 0;
        long    bytesRead         = 0;
        long    rowsWritten       = 0;
        long    bytesWritten      = 0;
        boolean statisticsPresent = false;

        if (event.getInputs() != null)
        {
            for (OpenLineageInputDataSet input : event.getInputs())
            {
                if ((input != null) && (input.getInputFacets() != null))
                {
                    OpenLineageInputStatisticsInputDataSetFacet    inputStatistics = input.getInputFacets().getInputStatistics();
                    OpenLineageDataQualityMetricsInputDataSetFacet inputMetrics    = input.getInputFacets().getDataQualityMetrics();

                    if (inputStatistics != null)
                    {
                        if (inputStatistics.getRowCount() != null)
                        {
                            rowsRead += inputStatistics.getRowCount();
                            statisticsPresent = true;
                        }
                        if (inputStatistics.getSize() != null)
                        {
                            bytesRead += inputStatistics.getSize();
                            statisticsPresent = true;
                        }
                    }
                    else if (inputMetrics != null)
                    {
                        if (inputMetrics.getRowCount() != null)
                        {
                            rowsRead += inputMetrics.getRowCount();
                            statisticsPresent = true;
                        }
                        if (inputMetrics.getBytes() != null)
                        {
                            bytesRead += inputMetrics.getBytes();
                            statisticsPresent = true;
                        }
                    }
                }
            }
        }

        if (event.getOutputs() != null)
        {
            for (OpenLineageOutputDataSet output : event.getOutputs())
            {
                if ((output != null) && (output.getOutputFacets() != null) && (output.getOutputFacets().getOutputStatistics() != null))
                {
                    OpenLineageOutputStatisticsOutputDataSetFacet outputStatistics = output.getOutputFacets().getOutputStatistics();

                    if (outputStatistics.getRowCount() != null)
                    {
                        rowsWritten += outputStatistics.getRowCount();
                        statisticsPresent = true;
                    }
                    if (outputStatistics.getSize() != null)
                    {
                        bytesWritten += outputStatistics.getSize();
                        statisticsPresent = true;
                    }
                }
            }
        }

        if (statisticsPresent)
        {
            runMetrics.setLastRunRowsRead(rowsRead);
            runMetrics.setLastRunBytesRead(bytesRead);
            runMetrics.setLastRunRowsWritten(rowsWritten);
            runMetrics.setLastRunBytesWritten(bytesWritten);
            runMetrics.setTotalRowsRead(OpenMetadataProperty.TOTAL_ROWS_READ.longValueOrDefault(runMetrics.getTotalRowsRead()) + rowsRead);
            runMetrics.setTotalBytesRead(OpenMetadataProperty.TOTAL_BYTES_READ.longValueOrDefault(runMetrics.getTotalBytesRead()) + bytesRead);
            runMetrics.setTotalRowsWritten(OpenMetadataProperty.TOTAL_ROWS_WRITTEN.longValueOrDefault(runMetrics.getTotalRowsWritten()) + rowsWritten);
            runMetrics.setTotalBytesWritten(OpenMetadataProperty.TOTAL_BYTES_WRITTEN.longValueOrDefault(runMetrics.getTotalBytesWritten()) + bytesWritten);
        }
    }


    /**
     * Return the elements behind a run from the governance action publisher - the governance action process, the
     * process step and the process instance - using the process instance and process step named in the run's
     * egeria_governanceAction facet (see OpenLineageGovernanceActionResolver).  A failure is logged and treated as
     * a run that is not from a governance action process, so the run is still catalogued as a job.
     *
     * @param run run from the event
     * @param eventDescription description of the event for logging
     * @return governance action elements, or null if the run is not from a governance action process
     */
    private OpenLineageGovernanceActionResolver.GovernanceActionElements resolveGovernanceAction(OpenLineageRun run,
                                                                                                 String         eventDescription)
    {
        final String methodName = "resolveGovernanceAction";

        if ((run == null) || (run.getFacets() == null) || (run.getFacets().getEgeriaGovernanceAction() == null))
        {
            return null;
        }

        try
        {
            return governanceActionResolver.resolve(run.getFacets().getEgeriaGovernanceAction());
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "governance action process", eventDescription, error);

            return null;
        }
    }


    /**
     * Return the information supply chains that the run is part of.  They are named by Egeria's
     * egeria_informationSupplyChain run facet (which any producer, such as an Apache Airflow DAG, can add) - its
     * iscQualifiedName and/or its iscQualifiedNames list - or else by the egeria_governanceAction facet that the
     * governance action publisher adds.  The lineage relationships are multi-links, so each one created from the
     * event is created once for each information supply chain.
     *
     * @param run run from the event
     * @return qualified names of the information supply chains - empty if the run names none
     */
    private List<String> getISCQualifiedNames(OpenLineageRun run)
    {
        if ((run == null) || (run.getFacets() == null))
        {
            return Collections.emptyList();
        }

        OpenLineageEgeriaInformationSupplyChainRunFacet supplyChainFacet = run.getFacets().getEgeriaInformationSupplyChain();

        if (supplyChainFacet != null)
        {
            Set<String> iscQualifiedNames = new LinkedHashSet<>();

            if (supplyChainFacet.getIscQualifiedName() != null)
            {
                iscQualifiedNames.add(supplyChainFacet.getIscQualifiedName());
            }

            if (supplyChainFacet.getIscQualifiedNames() != null)
            {
                for (String iscQualifiedName : supplyChainFacet.getIscQualifiedNames())
                {
                    if (iscQualifiedName != null)
                    {
                        iscQualifiedNames.add(iscQualifiedName);
                    }
                }
            }

            if (! iscQualifiedNames.isEmpty())
            {
                return new ArrayList<>(iscQualifiedNames);
            }
        }

        if ((run.getFacets().getEgeriaGovernanceAction() != null) &&
            (run.getFacets().getEgeriaGovernanceAction().getIscQualifiedName() != null))
        {
            return Collections.singletonList(run.getFacets().getEgeriaGovernanceAction().getIscQualifiedName());
        }

        return Collections.emptyList();
    }


    /**
     * Return the information supply chains to create a lineage relationship for: once for each information supply
     * chain, or once with no information supply chain if there are none.
     *
     * @param iscQualifiedNames qualified names of the information supply chains (may be empty)
     * @return list with at least one entry - a null entry means no information supply chain
     */
    private List<String> getLineageSupplyChains(List<String> iscQualifiedNames)
    {
        if ((iscQualifiedNames == null) || (iscQualifiedNames.isEmpty()))
        {
            return Collections.singletonList(null);
        }

        return iscQualifiedNames;
    }


    /* =======================================================================================
     * Datasets
     */

    /**
     * Catalogue the input datasets and link them to the job's process (DataFlow for an asset, DataMapping for a table).
     *
     * @param inputs input datasets from the event
     * @param jobProcess catalogued process for the job
     * @param iscQualifiedNames qualified names of the information supply chains for the lineage (may be empty)
     * @param eventDescription description of the event for logging
     * @return catalogued assets in the same order as the inputs (null entries for inputs that could not be catalogued)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private List<CataloguedElement> syncInputDataSets(List<OpenLineageInputDataSet> inputs,
                                                      CataloguedElement             jobProcess,
                                                      List<String>                  iscQualifiedNames,
                                                      String                        eventDescription) throws InvalidParameterException,
                                                                                                             PropertyServerException,
                                                                                                             UserNotAuthorizedException
    {
        List<CataloguedElement> assets = new ArrayList<>();

        if (inputs != null)
        {
            for (OpenLineageInputDataSet input : inputs)
            {
                CataloguedElement asset = null;

                if (input != null)
                {
                    asset = syncDataSet(input.getNamespace(), input.getName(), input.getFacets(), iscQualifiedNames, eventDescription);

                    ensureDataLineage(asset, jobProcess, null, DERIVED_FROM_RUN_INPUTS_AND_OUTPUTS, iscQualifiedNames);
                }

                assets.add(asset);
            }
        }

        return assets;
    }


    /**
     * Catalogue the output datasets and link the job's process to them (DataFlow for an asset, DataMapping for a table).
     *
     * @param outputs output datasets from the event
     * @param jobProcess catalogued process for the job
     * @param iscQualifiedNames qualified names of the information supply chains for the lineage (may be empty)
     * @param eventDescription description of the event for logging
     * @return catalogued assets in the same order as the outputs (null entries for outputs that could not be catalogued)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private List<CataloguedElement> syncOutputDataSets(List<OpenLineageOutputDataSet> outputs,
                                                       CataloguedElement              jobProcess,
                                                       List<String>                   iscQualifiedNames,
                                                       String                         eventDescription) throws InvalidParameterException,
                                                                                                               PropertyServerException,
                                                                                                               UserNotAuthorizedException
    {
        List<CataloguedElement> assets = new ArrayList<>();

        if (outputs != null)
        {
            for (OpenLineageOutputDataSet output : outputs)
            {
                CataloguedElement asset = null;

                if (output != null)
                {
                    asset = syncDataSet(output.getNamespace(), output.getName(), output.getFacets(), iscQualifiedNames, eventDescription);

                    ensureDataLineage(jobProcess, asset, null, DERIVED_FROM_RUN_INPUTS_AND_OUTPUTS, iscQualifiedNames);
                }

                assets.add(asset);
            }
        }

        return assets;
    }


    /**
     * Find or create the element that represents an OpenLineage dataset.  The lineage from OpenLineage events is
     * attached to the elements that describe the physical landscape, and the abstractions over them (tabular data
     * sets and tabular data set collections, such as the data sets of digital products) are linked above them with
     * DataSetContent.  See OpenLineageDataSetResolver for how the matching elements are found.
     * <ul>
     *     <li>The first of the matching physical elements is used for the dataset.  Elements catalogued by technology
     *     connectors come before elements created from OpenLineage events, and within each group the oldest comes
     *     first.  The other matching physical elements are linked to it with DISCOVERED PeerDuplicateLink
     *     relationships so that the duplicate management process can resolve them.</li>
     *     <li>A relational table is a schema attribute rather than an asset.  The lineage is attached to the table and
     *     to the asset that the table belongs to (see CataloguedElement.parentAsset).</li>
     *     <li>If there is no physical element but the dataset is itself an abstraction (for example a tabular data set
     *     collection named in the egeria namespace), the abstraction is used rather than creating a new asset.</li>
     *     <li>If nothing is catalogued under the dataset's namespace and name, each identifier in its symlinks facet
     *     is looked up in the same way and the first that is catalogued is used.</li>
     *     <li>Otherwise a new asset is created with the qualified name {typeName}::{namespace}::{name}, from the
     *     catalog template for the technology in the namespace (see getDataSetTemplate), or as a generic DataStore
     *     if the technology is not known.</li>
     *     <li>Each abstraction is linked to the element it is a view over with a DataSetContent relationship for the
     *     event's information supply chain, if there is not one already.  Its derivation records how the abstraction
     *     was matched (for example "matched by endpoint and table name").</li>
     * </ul>
     * The dataset facets update the element only when this connector owns it (it created it from OpenLineage events);
     * elements catalogued by technology connectors only gain an ownership classification (if they have none) and the
     * OpenLineage identity (resourceName/namespacePath) if they have none.
     *
     * @param namespace dataset namespace
     * @param name dataset name
     * @param facets dataset facets (may be null)
     * @param iscQualifiedNames qualified names of the information supply chains for the relationships (may be empty)
     * @param eventDescription description of the event for logging
     * @return catalogued element or null if the dataset is not identifiable
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private CataloguedElement syncDataSet(String                   namespace,
                                          String                   name,
                                          OpenLineageDataSetFacets facets,
                                          List<String>             iscQualifiedNames,
                                          String                   eventDescription) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        if (name == null)
        {
            logEventIgnored(eventDescription, "a dataset has no name");
            return null;
        }

        AssetClient         assetClient      = myContext.getAssetClient();
        CatalogTemplate     template         = getDataSetTemplate(namespace, name, facets);
        DataAssetProperties assetProperties  = getDataSetProperties(template, namespace, name, facets);
        String              expectedTypeName = assetProperties.getTypeName();
        String              qualifiedName    = assetProperties.getQualifiedName();

        /*
         * A renamed dataset is identified by its previous name - rename the asset created for it from OpenLineage
         * events before looking it up under its new identity.  Elements catalogued by technology connectors are
         * renamed by those connectors.
         */
        OpenLineageLifecycleStateChangeDataSetFacet lifecycleStateChange = (facets == null) ? null : facets.getLifecycleStateChange();

        if ((lifecycleStateChange != null) && ("RENAME".equalsIgnoreCase(lifecycleStateChange.getLifecycleStateChange())) &&
            (lifecycleStateChange.getPreviousIdentifier() != null) && (lifecycleStateChange.getPreviousIdentifier().getName() != null))
        {
            renameDataSet(lifecycleStateChange.getPreviousIdentifier().getNamespace(),
                          lifecycleStateChange.getPreviousIdentifier().getName(),
                          namespace,
                          name,
                          expectedTypeName,
                          qualifiedName,
                          eventDescription);

            /*
             * The asset has moved from the previous identity to the new one, so neither cached resolution is valid.
             */
            resolver.forget(lifecycleStateChange.getPreviousIdentifier().getNamespace(), lifecycleStateChange.getPreviousIdentifier().getName());
            resolver.forget(namespace, name);
        }

        OpenLineageDataSetResolver.ResolvedDataSet resolvedDataSet = resolveDataSet(namespace, name, eventDescription);
        OpenLineageDataSetResolver.MatchedElement  primary         = getPrimaryElement(resolvedDataSet);

        /*
         * Nothing is catalogued under the dataset's own identity.  The symlinks facet lists the other identities
         * that the producer knows the dataset by (for example, its table name in a catalog as well as its
         * location), so the dataset may already be catalogued under one of them.
         */
        if ((primary == null) && (facets != null) && (facets.getSymlinks() != null) && (facets.getSymlinks().getIdentifiers() != null))
        {
            for (OpenLineageSymlinksDataSetFacetIdentifier identifier : facets.getSymlinks().getIdentifiers())
            {
                if ((identifier != null) && (identifier.getName() != null))
                {
                    OpenLineageDataSetResolver.ResolvedDataSet symlinkDataSet = resolveDataSet(identifier.getNamespace(), identifier.getName(), eventDescription);
                    OpenLineageDataSetResolver.MatchedElement  symlinkPrimary = getPrimaryElement(symlinkDataSet);

                    if (symlinkPrimary != null)
                    {
                        resolvedDataSet = symlinkDataSet;
                        primary         = symlinkPrimary;

                        /*
                         * The element found is given the dataset's own identity below (if it has none), so the
                         * empty resolution that has just been cached for the dataset is no longer valid.
                         */
                        resolver.forget(namespace, name);
                        break;
                    }
                }
            }
        }

        CataloguedElement asset;
        boolean           ownedByThisConnector;

        if (primary == null)
        {
            /*
             * A new asset: from the catalog template for the dataset's technology, or a generic DataStore (that can
             * be retyped later) if the technology is not known.
             */
            TemplateOptions templateOptions = new TemplateOptions(assetClient.getMetadataSourceOptions());
            templateOptions.setIsOwnAnchor(true);

            String assetGUID = createAsset(assetClient,
                                           templateOptions,
                                           template,
                                           assetProperties,
                                           getPlaceholderProperties(template, namespace, name, assetProperties.getDescription()),
                                           null);

            assetClient.publishElement(assetGUID);

            resolver.forget(namespace, name);

            addOwnership(assetGUID, null, (facets == null) ? null : facets.getOwnership());

            logElementCatalogued(expectedTypeName, qualifiedName, assetGUID, "dataset", namespace + "/" + name);

            asset                = new CataloguedElement(assetGUID, qualifiedName, null);
            ownedByThisConnector = true;

            if ((catalogSchemas) && (facets != null) && (facets.getSchema() != null))
            {
                createSchema(assetGUID, qualifiedName, facets.getSchema(), eventDescription);
            }
        }
        else if (primary.schemaAttribute())
        {
            CataloguedElement parentAsset = null;

            if (primary.parentAssetGUID() != null)
            {
                parentAsset = new CataloguedElement(primary.parentAssetGUID(), primary.parentAssetQualifiedName(), null);
            }

            SchemaAttributeClient   schemaAttributeClient = myContext.getSchemaAttributeClient();
            OpenMetadataRootElement table                 = schemaAttributeClient.getSchemaAttributeByGUID(primary.guid(), elementOnly(schemaAttributeClient.getGetOptions()));

            asset                = new CataloguedElement(primary.guid(), primary.qualifiedName(), table, true, parentAsset);
            ownedByThisConnector = false;

            if ((facets != null) && (table != null) && (table.getElementHeader().getOwnership() == null))
            {
                addOwnership(primary.guid(), null, facets.getOwnership());
            }
        }
        else
        {
            OpenMetadataRootElement existingAsset = assetClient.getAssetByGUID(primary.guid(), elementOnly(assetClient.getGetOptions()));

            asset                = new CataloguedElement(primary.guid(), primary.qualifiedName(), existingAsset, false, null, primary.innerPath());
            ownedByThisConnector = primary.createdFromOpenLineage();

            /*
             * A compound asset standing in for one of its files is not changed by what is reported for the file.
             */
            if (primary.innerPath() != null)
            {
                return asset;
            }

            if ((facets != null) && (existingAsset != null))
            {
                if (ownedByThisConnector)
                {
                    updateDataSetProperties(existingAsset, facets, eventDescription);
                }

                if (existingAsset.getElementHeader().getOwnership() == null)
                {
                    addOwnership(primary.guid(), null, facets.getOwnership());
                }
            }

            if (existingAsset != null)
            {
                recordOpenLineageIdentity(existingAsset, namespace, name);
            }
        }

        linkPeerDuplicateElements(asset, resolvedDataSet.physical(), namespace, name, eventDescription);
        linkAbstractions(asset, resolvedDataSet.abstractions(), iscQualifiedNames, eventDescription);

        /*
         * A dropped dataset is archived or deleted according to the connector's delete method, and takes no
         * further part in the lineage of this event.  Only elements this connector owns are dropped - elements
         * catalogued by technology connectors are removed by those connectors.
         */
        if ((lifecycleStateChange != null) && ("DROP".equalsIgnoreCase(lifecycleStateChange.getLifecycleStateChange())))
        {
            if (ownedByThisConnector)
            {
                dropDataSet(asset, eventDescription);
                resolver.forget(namespace, name);
            }

            return null;
        }

        return asset;
    }


    /**
     * Update an asset that this connector created from OpenLineage events with the latest dataset facets.  The
     * description is only set if the asset has none (stewards' edits are preserved).
     *
     * @param existingAsset asset
     * @param facets dataset facets
     * @param eventDescription description of the event for logging
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void updateDataSetProperties(OpenMetadataRootElement  existingAsset,
                                         OpenLineageDataSetFacets facets,
                                         String                   eventDescription) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        if (! (existingAsset.getProperties() instanceof AssetProperties existingProperties))
        {
            return;
        }

        AssetClient         assetClient          = myContext.getAssetClient();
        String              assetGUID            = existingAsset.getElementHeader().getGUID();
        DataAssetProperties updateProperties     = new DataAssetProperties();
        Map<String, String> additionalProperties = new HashMap<>();

        if (existingProperties.getAdditionalProperties() != null)
        {
            additionalProperties.putAll(existingProperties.getAdditionalProperties());
        }

        fillDataSetProperties(updateProperties, facets, additionalProperties);

        boolean changed = false;

        if ((existingProperties.getDescription() == null) && (updateProperties.getDescription() != null))
        {
            changed = true;
        }
        else
        {
            updateProperties.setDescription(null);
        }

        if ((updateProperties.getVersionIdentifier() != null) && (! updateProperties.getVersionIdentifier().equals(existingProperties.getVersionIdentifier())))
        {
            changed = true;
        }
        else
        {
            updateProperties.setVersionIdentifier(null);
        }

        if (! additionalProperties.equals(existingProperties.getAdditionalProperties()))
        {
            updateProperties.setAdditionalProperties(additionalProperties);
            changed = true;
        }
        else
        {
            updateProperties.setAdditionalProperties(null);
        }

        if (changed)
        {
            assetClient.updateAsset(assetGUID, assetClient.getUpdateOptions(true), updateProperties);
        }

        if ((catalogSchemas) && (facets.getSchema() != null))
        {
            SchemaTypeClient schemaTypeClient = myContext.getSchemaTypeClient();

            OpenMetadataRootElement schemaType = schemaTypeClient.getSchemaTypeForAsset(assetGUID, elementOnly(schemaTypeClient.getGetOptions()));

            if (schemaType == null)
            {
                createSchema(assetGUID, getQualifiedName(existingAsset), facets.getSchema(), eventDescription);
            }
            else
            {
                maintainSchemaDataTypes(schemaType, getQualifiedName(existingAsset), facets.getSchema(), eventDescription);
            }
        }
    }


    /**
     * Apply a dataset rename to the existing asset.  The asset is located under its previous identity (the qualified
     * name this connector would have used, or a single type-compatible match on namespace and resource name) and,
     * provided nothing is already catalogued under the new identity, its names are updated in place.  The repository
     * is bi-temporal so the previous names remain visible at their point in time.  The qualified name is only changed
     * when it followed this connector's convention for the previous name, so that assets named by other connectors
     * keep the qualified name those connectors expect.
     *
     * @param previousNamespace namespace before the rename
     * @param previousName name before the rename
     * @param namespace namespace after the rename
     * @param name name after the rename
     * @param expectedTypeName open metadata type expected for the dataset
     * @param qualifiedName qualified name this connector uses for the new identity
     * @param eventDescription description of the event for logging
     */
    private void renameDataSet(String previousNamespace,
                               String previousName,
                               String namespace,
                               String name,
                               String expectedTypeName,
                               String qualifiedName,
                               String eventDescription)
    {
        final String methodName = "renameDataSet";

        try
        {
            AssetClient assetClient = myContext.getAssetClient();

            if (assetClient.getAssetByUniqueName(qualifiedName, OpenMetadataProperty.QUALIFIED_NAME.name, elementOnly(assetClient.getGetOptions())) != null)
            {
                logEventIgnored(eventDescription, "the rename of " + previousNamespace + "/" + previousName + " cannot be applied because an asset already exists for " + namespace + "/" + name);
                return;
            }

            String previousQualifiedName = getDataSetQualifiedName(expectedTypeName, previousNamespace, previousName);
            String newQualifiedName      = qualifiedName;

            OpenMetadataRootElement previousAsset = assetClient.getAssetByUniqueName(previousQualifiedName,
                                                                                     OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                     elementOnly(assetClient.getGetOptions()));

            if (previousAsset == null)
            {
                List<OpenMetadataRootElement> matchingAssets = findMatchingAssets(previousNamespace, previousName);

                if ((matchingAssets.size() == 1) && (isRenameCompatible(matchingAssets.get(0), previousNamespace, expectedTypeName)))
                {
                    previousAsset = matchingAssets.get(0);

                    /*
                     * The asset keeps its type, which is part of its qualified name.
                     */
                    String previousTypeName = previousAsset.getElementHeader().getType().getTypeName();

                    previousQualifiedName = getDataSetQualifiedName(previousTypeName, previousNamespace, previousName);
                    newQualifiedName      = getDataSetQualifiedName(previousTypeName, namespace, name);
                }
            }

            if (previousAsset == null)
            {
                return;
            }

            DataAssetProperties updateProperties = new DataAssetProperties();

            updateProperties.setDisplayName(name);
            updateProperties.setResourceName(name);
            updateProperties.setNamespacePath(namespace);

            if (previousAsset.getProperties() instanceof AssetProperties previousProperties)
            {
                if (previousQualifiedName.equals(previousProperties.getQualifiedName()))
                {
                    updateProperties.setQualifiedName(newQualifiedName);
                }

                if (previousProperties instanceof DataStoreProperties)
                {
                    DataStoreProperties dataStoreProperties = new DataStoreProperties();

                    dataStoreProperties.setDisplayName(name);
                    dataStoreProperties.setResourceName(name);
                    dataStoreProperties.setNamespacePath(namespace);
                    dataStoreProperties.setQualifiedName(updateProperties.getQualifiedName());
                    dataStoreProperties.setPathName(name);

                    updateProperties = dataStoreProperties;
                }
            }

            String assetGUID = previousAsset.getElementHeader().getGUID();

            assetClient.updateAsset(assetGUID, assetClient.getUpdateOptions(true), updateProperties);

            logRecord(methodName, OpenLineageIntegrationConnectorAuditCode.DATASET_RENAMED.getMessageDefinition(connectorName,
                                                                                                                 assetGUID,
                                                                                                                 previousNamespace + "/" + previousName,
                                                                                                                 namespace + "/" + name,
                                                                                                                 eventDescription));
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "rename of " + previousNamespace + "/" + previousName, eventDescription, error);
        }
    }


    /**
     * Can the asset be the one that a dataset had before it was renamed?  It must be of the type expected for the new
     * name - except that files and folders are often only told apart by their names, so a rename may appear to change
     * one to the other.
     *
     * @param asset asset that matches the previous name
     * @param previousNamespace namespace before the rename
     * @param expectedTypeName open metadata type expected for the new name
     * @return boolean
     */
    private boolean isRenameCompatible(OpenMetadataRootElement asset,
                                       String                  previousNamespace,
                                       String                  expectedTypeName)
    {
        return (propertyHelper.isTypeOf(asset.getElementHeader(), expectedTypeName)) ||
               ((OpenLineageNamespace.isFileStoreScheme(getNamespaceScheme(previousNamespace))) &&
                ((propertyHelper.isTypeOf(asset.getElementHeader(), OpenMetadataType.DATA_FILE.typeName)) ||
                 (propertyHelper.isTypeOf(asset.getElementHeader(), OpenMetadataType.DATA_FOLDER.typeName))));
    }


    /**
     * Apply a dataset drop to the asset.  The asset is archived (Memento classification) or deleted according to
     * the delete method configured for the connector, which is carried in the delete options from the context.
     * The archive details record the event that reported the drop.
     *
     * @param asset catalogued asset
     * @param eventDescription description of the event for logging
     */
    private void dropDataSet(CataloguedElement asset,
                             String            eventDescription)
    {
        final String methodName = "dropDataSet";

        try
        {
            AssetClient assetClient = myContext.getAssetClient();

            /*
             * Anything nested in a dropped data set has gone with it.
             */
            DeleteOptions deleteOptions = assetClient.getDeleteOptions(true);

            deleteOptions.setArchiveDate(new Date());
            deleteOptions.setArchiveProcess(connectorName);

            Map<String, String> archiveProperties = new HashMap<>();

            archiveProperties.put("reason", "OpenLineage lifecycleStateChange DROP");
            archiveProperties.put("event", eventDescription);
            deleteOptions.setArchiveProperties(archiveProperties);

            assetClient.deleteAsset(asset.guid(), deleteOptions);

            logRecord(methodName, OpenLineageIntegrationConnectorAuditCode.DATASET_DROPPED.getMessageDefinition(connectorName,
                                                                                                                 asset.qualifiedName(),
                                                                                                                 asset.guid(),
                                                                                                                 (deleteOptions.getDeleteMethod() == null) ? "default" : deleteOptions.getDeleteMethod().name(),
                                                                                                                 eventDescription));
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "drop of " + asset.qualifiedName(), eventDescription, error);
        }
    }


    /**
     * Return the element to use for a dataset: the first physical element or, when there is none, an abstraction
     * that is the dataset itself (rather than a view over the dataset's parent).
     *
     * @param resolvedDataSet elements that describe the dataset
     * @return element to use, or null if there is none
     */
    private OpenLineageDataSetResolver.MatchedElement getPrimaryElement(OpenLineageDataSetResolver.ResolvedDataSet resolvedDataSet)
    {
        if (resolvedDataSet.primary() != null)
        {
            return resolvedDataSet.primary();
        }

        for (OpenLineageDataSetResolver.MatchedElement abstraction : resolvedDataSet.abstractions())
        {
            if (! abstraction.coversParent())
            {
                return abstraction;
            }
        }

        return null;
    }


    /**
     * Find the elements in open metadata that describe a dataset.  A failure to resolve is logged and treated as no
     * match so that the lineage is still catalogued.
     *
     * @param namespace dataset namespace
     * @param name dataset name
     * @param eventDescription description of the event for logging
     * @return resolved dataset (the lists are empty if nothing matches)
     */
    private OpenLineageDataSetResolver.ResolvedDataSet resolveDataSet(String namespace,
                                                                      String name,
                                                                      String eventDescription)
    {
        final String methodName = "resolveDataSet";

        try
        {
            return resolver.resolve(namespace, name);
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "resolution of dataset " + namespace + "/" + name, eventDescription, error);

            return new OpenLineageDataSetResolver.ResolvedDataSet(new ArrayList<>(), new ArrayList<>());
        }
    }


    /**
     * Record the OpenLineage namespace and name of a dataset in an existing asset that has neither, so that the
     * asset is recognized by its OpenLineage identity from now on (for example, by the governance action publisher
     * when the asset is an action target).
     *
     * @param existingAsset asset used for the dataset
     * @param namespace dataset namespace
     * @param name dataset name
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void recordOpenLineageIdentity(OpenMetadataRootElement existingAsset,
                                           String                  namespace,
                                           String                  name) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        if ((namespace == null) || (GovernanceActionOpenLineageIntegrationConnector.EGERIA_NAMESPACE.equals(namespace)))
        {
            return;
        }

        if ((existingAsset.getProperties() instanceof AssetProperties existingProperties) &&
            (existingProperties.getResourceName() == null) && (existingProperties.getNamespacePath() == null))
        {
            AssetClient     assetClient      = myContext.getAssetClient();
            AssetProperties updateProperties = new AssetProperties();

            updateProperties.setTypeName(existingProperties.getTypeName());
            updateProperties.setResourceName(name);
            updateProperties.setNamespacePath(namespace);

            assetClient.updateAsset(existingAsset.getElementHeader().getGUID(), assetClient.getUpdateOptions(true), updateProperties);
        }
    }


    /**
     * Return how an abstraction was found to be a view over the element it is linked to, for the derivation of the
     * DataSetContent relationship.  This is how the abstraction was matched to the dataset - except when the dataset
     * is the abstraction itself (named by its qualified name in the egeria namespace), when the element was found
     * through the abstraction's own endpoint.
     *
     * @param abstraction matched abstraction
     * @return derivation
     */
    private String getDataSetContentDerivation(OpenLineageDataSetResolver.MatchedElement abstraction)
    {
        if (OpenLineageDataSetResolver.MATCHED_BY_QUALIFIED_NAME.equals(abstraction.matchedBy()))
        {
            return OpenLineageDataSetResolver.MATCHED_THROUGH_DATA_SET_ENDPOINT;
        }

        return abstraction.matchedBy();
    }


    /**
     * Link each abstraction over a dataset (a tabular data set or tabular data set collection) to the element it is a
     * view over with a DataSetContent relationship - the data set is at end 1 and its content at end 2.  An
     * abstraction over the dataset's parent (for example a collection over the schema that holds a table) is linked
     * to the parent.  DataSetContent is multi-link: there is one relationship for each information supply chain.
     *
     * @param asset element used for the dataset
     * @param abstractions abstractions over the dataset
     * @param iscQualifiedNames qualified names of the information supply chains (may be empty)
     * @param eventDescription description of the event for logging
     */
    private void linkAbstractions(CataloguedElement                               asset,
                                  List<OpenLineageDataSetResolver.MatchedElement> abstractions,
                                  List<String>                                    iscQualifiedNames,
                                  String                                          eventDescription)
    {
        final String methodName = "linkAbstractions";

        for (OpenLineageDataSetResolver.MatchedElement abstraction : abstractions)
        {
            CataloguedElement content = asset;

            if ((abstraction.coversParent()) && (asset.parentAsset() != null))
            {
                content = asset.parentAsset();
            }

            if (abstraction.guid().equals(content.guid()))
            {
                continue;
            }

            try
            {
                for (String iscQualifiedName : getLineageSupplyChains(iscQualifiedNames))
                {
                    if (! isRelationshipKnown(abstraction.guid(), content.guid(), OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName, iscQualifiedName))
                    {
                        AssetClient              assetClient = myContext.getAssetClient();
                        DataSetContentProperties properties  = new DataSetContentProperties();

                        properties.setISCQualifiedName(iscQualifiedName);
                        properties.setDerivation(getDataSetContentDerivation(abstraction));

                        assetClient.linkDataSetContent(abstraction.guid(),
                                                       content.guid(),
                                                       new MakeAnchorOptions(assetClient.getMetadataSourceOptions()),
                                                       properties);

                        rememberRelationship(abstraction.guid(), content.guid(), OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName, iscQualifiedName);

                        logLineageCatalogued(OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName, abstraction.qualifiedName(), content.qualifiedName());
                    }
                }
            }
            catch (Exception error)
            {
                logOptionalMetadataFailed(methodName, "link from " + abstraction.qualifiedName() + " to " + content.qualifiedName(), eventDescription, error);
            }
        }
    }


    /**
     * Find the assets whose resourceName and namespacePath match an OpenLineage dataset's name and namespace.
     * These are the values extracted from the technology by whichever connector catalogued the asset, so they
     * are the most reliable way to recognise the same resource.  Other naming conventions used by technologies
     * that publish OpenLineage can be added here as they are discovered.
     *
     * @param namespace dataset namespace
     * @param name dataset name
     * @return list of matching assets (empty if none)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private List<OpenMetadataRootElement> findMatchingAssets(String namespace,
                                                             String name) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        List<OpenMetadataRootElement> matchingAssets = new ArrayList<>();

        AssetClient assetClient = myContext.getAssetClient();
        int         pageSize    = myContext.getMaxPageSize();
        int         startFrom   = 0;

        List<OpenMetadataRootElement> candidates = assetClient.getAssetsByName(name, elementOnly(assetClient.getQueryOptions(startFrom, pageSize)));

        while ((candidates != null) && (! candidates.isEmpty()))
        {
            for (OpenMetadataRootElement candidate : candidates)
            {
                if ((candidate != null) && (candidate.getElementHeader() != null) && (candidate.getProperties() instanceof AssetProperties candidateProperties))
                {
                    if ((name.equals(candidateProperties.getResourceName())) && (java.util.Objects.equals(namespace, candidateProperties.getNamespacePath())))
                    {
                        matchingAssets.add(candidate);
                    }
                }
            }

            if (candidates.size() < pageSize)
            {
                break;
            }

            startFrom  = startFrom + pageSize;
            candidates = assetClient.getAssetsByName(name, elementOnly(assetClient.getQueryOptions(startFrom, pageSize)));
        }

        return matchingAssets;
    }


    /**
     * Link the assets that match an OpenLineage job or dataset, but could not be used directly, to the element that
     * is being used with DISCOVERED PeerDuplicateLink relationships.  The duplicate management process (stewards, or
     * the automated duplicate manager) decides whether they are the same resource.
     *
     * @param asset element used for the job or dataset
     * @param peerDuplicates matching assets
     * @param namespace OpenLineage namespace
     * @param name OpenLineage name
     * @param eventDescription description of the event for logging
     */
    private void linkPeerDuplicates(CataloguedElement             asset,
                                    List<OpenMetadataRootElement> peerDuplicates,
                                    String                        namespace,
                                    String                        name,
                                    String                        eventDescription)
    {
        for (OpenMetadataRootElement peerDuplicate : peerDuplicates)
        {
            linkPeerDuplicate(asset,
                              peerDuplicate.getElementHeader().getGUID(),
                              getQualifiedName(peerDuplicate),
                              "Both assets have resourceName " + name + " and namespacePath " + namespace +
                                      ", which is the identity of a dataset or job in OpenLineage events (" + eventDescription + ").",
                              eventDescription);
        }
    }


    /**
     * Link the other physical elements that describe an OpenLineage dataset to the element that is being used for
     * it with DISCOVERED PeerDuplicateLink relationships.
     *
     * @param asset element used for the dataset
     * @param physicalElements all the physical elements that describe the dataset
     * @param namespace OpenLineage namespace
     * @param name OpenLineage name
     * @param eventDescription description of the event for logging
     */
    private void linkPeerDuplicateElements(CataloguedElement                               asset,
                                           List<OpenLineageDataSetResolver.MatchedElement> physicalElements,
                                           String                                          namespace,
                                           String                                          name,
                                           String                                          eventDescription)
    {
        for (OpenLineageDataSetResolver.MatchedElement physicalElement : physicalElements)
        {
            if (! physicalElement.guid().equals(asset.guid()))
            {
                linkPeerDuplicate(asset,
                                  physicalElement.guid(),
                                  physicalElement.qualifiedName(),
                                  "Both elements describe the OpenLineage dataset " + namespace + "/" + name + " (" + eventDescription + ").",
                                  eventDescription);
            }
        }
    }


    /**
     * Link a peer duplicate to the element being used, unless they are already linked.
     *
     * @param asset element being used
     * @param peerGUID unique identifier of the peer duplicate
     * @param peerQualifiedName qualified name of the peer duplicate
     * @param notes why they are thought to be duplicates
     * @param eventDescription description of the event for logging
     */
    private void linkPeerDuplicate(CataloguedElement asset,
                                   String            peerGUID,
                                   String            peerQualifiedName,
                                   String            notes,
                                   String            eventDescription)
    {
        final String methodName = "linkPeerDuplicate";

        try
        {
            if ((! isRelationshipKnown(asset.guid(), peerGUID, OpenMetadataType.PEER_DUPLICATE_LINK.typeName)) &&
                (! isRelationshipKnown(peerGUID, asset.guid(), OpenMetadataType.PEER_DUPLICATE_LINK.typeName)))
            {
                ClassificationExplorerClient classificationClient = myContext.getClassificationExplorerClient();

                PeerDuplicateLinkProperties properties = new PeerDuplicateLinkProperties();

                properties.setStatusIdentifier(StatusIdentifier.DISCOVERED.getOrdinal());
                properties.setSource(connectorName);
                properties.setNotes(notes);

                classificationClient.linkElementsAsPeerDuplicates(asset.guid(),
                                                                  peerGUID,
                                                                  properties,
                                                                  new MakeAnchorOptions(classificationClient.getMetadataSourceOptions()));

                rememberRelationship(asset.guid(), peerGUID, OpenMetadataType.PEER_DUPLICATE_LINK.typeName);

                logLineageCatalogued(OpenMetadataType.PEER_DUPLICATE_LINK.typeName, asset.qualifiedName(), peerQualifiedName);
            }
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "peer duplicate link for " + asset.qualifiedName(), eventDescription, error);
        }
    }


    /**
     * Create an asset from its catalog template, or directly from its properties if there is no template or the
     * template is not loaded (the default templates for some technologies are in optional content packs - for example the
     * PostgreSQL Table template is in the Postgres content pack).  The properties set the asset's type, names,
     * technology type and OpenLineage identity either way.
     *
     * @param assetClient client
     * @param options anchor and parent options
     * @param template catalog template (may be null)
     * @param properties properties of the new asset
     * @param placeholderProperties values for the template's placeholders
     * @param parentRelationshipProperties properties of the relationship to the parent (may be null)
     * @return unique identifier of the new asset
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private String createAsset(AssetClient                   assetClient,
                               TemplateOptions               options,
                               CatalogTemplate               template,
                               AssetProperties               properties,
                               Map<String, String>           placeholderProperties,
                               ProcessHierarchyProperties    parentRelationshipProperties) throws InvalidParameterException,
                                                                                                  PropertyServerException,
                                                                                                  UserNotAuthorizedException
    {
        /*
         * A template supplied by a catalog target that is not from the content packs was retrieved when it was chosen.
         */
        if ((template != null) && ((template.definition() == null) || (isTemplateLoaded(assetClient, template.definition()))))
        {
            TemplateOptions templateOptions = options;

            /*
             * An element created from a template is the template's type unless a subtype is requested - for
             * example a .csv file created from the Data File resource template is a CSVFile.
             */
            if ((properties.getTypeName() != null) && (! properties.getTypeName().equals(template.typeName())))
            {
                templateOptions = new TemplateOptions(options);
                templateOptions.setMetadataElementSubtypeName(properties.getTypeName());
            }

            return assetClient.createAssetFromTemplate(templateOptions,
                                                       template.templateGUID(),
                                                       properties,
                                                       null,
                                                       placeholderProperties,
                                                       parentRelationshipProperties);
        }

        return assetClient.createAsset(options, null, properties, parentRelationshipProperties);
    }


    /**
     * Is the template loaded into the open metadata repositories?  The answer is remembered, since content packs are
     * not loaded while the connector is running.
     *
     * @param assetClient client
     * @param template catalog template
     * @return boolean
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private boolean isTemplateLoaded(AssetClient        assetClient,
                                     TemplateDefinition template) throws PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        Boolean loaded = loadedTemplates.get(template.getTemplateGUID());

        if (loaded == null)
        {
            try
            {
                loaded = (assetClient.getAssetByGUID(template.getTemplateGUID(), elementOnly(assetClient.getGetOptions())) != null);
            }
            catch (InvalidParameterException unknownTemplate)
            {
                loaded = false;
            }

            loadedTemplates.put(template.getTemplateGUID(), loaded);
        }

        return loaded;
    }


    /**
     * Choose the catalog template for a job that is not catalogued yet, from its jobType facet (the integration
     * that ran it and the type of job).
     *
     * @param facets job facets (may be null)
     * @return template, or null for a generic DeployedSoftwareComponent
     */
    private CatalogTemplate getJobTemplate(OpenLineageJobFacets facets)
    {
        if ((facets == null) || (facets.getJobType() == null))
        {
            return getJobTemplate(null, null);
        }

        return getJobTemplate(facets.getJobType().getIntegration(), facets.getJobType().getJobType());
    }


    /**
     * Choose the catalog template for a job that is not catalogued yet.
     *
     * @param integration integration from the jobType facet (may be null)
     * @param jobType jobType from the jobType facet (may be null)
     * @return template, or null for a generic DeployedSoftwareComponent
     */
    private CatalogTemplate getJobTemplate(String integration,
                                           String jobType)
    {
        return getTemplate(JOB_KIND, OpenLineageCataloguerTemplateType.getJobTemplateNames(integration, jobType));
    }


    /**
     * Is the job a task run by Apache Airflow (rather than an Airflow DAG)?
     *
     * @param job job from the event (may be null)
     * @return boolean
     */
    private boolean isAirflowTask(OpenLineageJob job)
    {
        if ((job == null) || (job.getFacets() == null) || (job.getFacets().getJobType() == null))
        {
            return false;
        }

        return (AIRFLOW_INTEGRATION.equalsIgnoreCase(job.getFacets().getJobType().getIntegration())) &&
               (! AIRFLOW_DAG_JOB_TYPE.equalsIgnoreCase(job.getFacets().getJobType().getJobType()));
    }


    /**
     * Choose the catalog template for a dataset that is not catalogued yet, from the technology in its namespace's
     * URI scheme (see https://openlineage.io/docs/spec/naming).  The default templates create just the asset (see the
     * DatabaseTable, NoSQL, FileStore, DocumentManagement, EventStream and DataPipeline template types), apart from
     * the Apache Kafka topic template, which also creates the topic's connection.
     *
     * @param namespace dataset namespace
     * @param name dataset name
     * @param facets dataset facets (may be null) - the storage layer helps to tell folders from files
     * @return template, or null if the technology is not known (the dataset becomes a generic DataStore)
     */
    private CatalogTemplate getDataSetTemplate(String                   namespace,
                                               String                   name,
                                               OpenLineageDataSetFacets facets)
    {
        String storageLayer = ((facets != null) && (facets.getStorage() != null)) ? facets.getStorage().getStorageLayer() : null;

        return getTemplate(DATA_SET_KIND,
                           OpenLineageCataloguerTemplateType.getDataSetTemplateNames(getRawNamespaceScheme(namespace),
                                                                                     getNamespaceScheme(namespace),
                                                                                     name,
                                                                                     storageLayer));
    }


    /**
     * Choose the catalog template for a job or dataset.  The template names are tried from the most specific to
     * the least specific.  For each name, the template supplied by a catalog target is used if there is one,
     * and the default template if not.
     *
     * @param elementKind job or dataset
     * @param templateNames template names for the job or dataset, most specific first
     * @return template, or null if none of the names has a template
     */
    private CatalogTemplate getTemplate(String       elementKind,
                                        List<String> templateNames)
    {
        Map<String, String> suppliedTemplates = catalogTargetTemplates;

        for (String templateName : templateNames)
        {
            String suppliedTemplateGUID = suppliedTemplates.get(templateName.toLowerCase());

            if (suppliedTemplateGUID != null)
            {
                CatalogTemplate suppliedTemplate = getCatalogTargetTemplate(elementKind, templateName, suppliedTemplateGUID);

                if (suppliedTemplate != null)
                {
                    return suppliedTemplate;
                }
            }

            TemplateDefinition defaultTemplate = OpenLineageCataloguerTemplateType.getDefaultTemplate(templateName);

            if (defaultTemplate != null)
            {
                return new CatalogTemplate(defaultTemplate);
            }
        }

        return null;
    }


    /**
     * Return the details of a template supplied by a catalog target.  If it is one of the templates from the
     * content packs, its definition supplies the details.  Any other template is retrieved to find the type of
     * element it creates.  The answer is remembered until the next refresh.
     *
     * @param elementKind job or dataset
     * @param templateName name that the template was supplied for
     * @param templateGUID unique identifier of the template
     * @return template, or null if the template can not be used
     */
    private CatalogTemplate getCatalogTargetTemplate(String elementKind,
                                                     String templateName,
                                                     String templateGUID)
    {
        final String methodName = "getCatalogTargetTemplate";

        String cacheKey = elementKind + "|" + templateGUID;

        Optional<CatalogTemplate> knownTemplate = catalogTargetTemplateDetails.get(cacheKey);

        if (knownTemplate != null)
        {
            return knownTemplate.orElse(null);
        }

        CatalogTemplate template     = null;
        String          ignoreReason = null;

        try
        {
            TemplateDefinition definition = OpenLineageCataloguerTemplateType.getDefaultTemplateByGUID(templateGUID);
            String             typeName   = null;

            if (definition != null)
            {
                /*
                 * One of the templates from the content packs, used for a different name.
                 */
                typeName = definition.getDeployedImplementationType().getAssociatedTypeName();

                if (isDefaultTemplateFor(elementKind, templateGUID))
                {
                    template = new CatalogTemplate(definition);
                }
            }
            else
            {
                AssetClient             assetClient     = myContext.getAssetClient();
                OpenMetadataRootElement templateElement = assetClient.getAssetByGUID(templateGUID, elementOnly(assetClient.getGetOptions()));

                if (templateElement == null)
                {
                    ignoreReason = "it is not a known asset";
                }
                else
                {
                    String propertiesTypeName;

                    typeName = templateElement.getElementHeader().getType().getTypeName();

                    if (JOB_KIND.equals(elementKind))
                    {
                        propertiesTypeName = (propertyHelper.isTypeOf(templateElement.getElementHeader(), OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName)) ? OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName : null;
                    }
                    else
                    {
                        propertiesTypeName = getDataSetPropertiesTypeName(templateElement);
                    }

                    if (propertiesTypeName != null)
                    {
                        String deployedImplementationType = null;

                        if (templateElement.getProperties() instanceof AssetProperties templateProperties)
                        {
                            deployedImplementationType = templateProperties.getDeployedImplementationType();
                        }

                        template = new CatalogTemplate(templateGUID, typeName, propertiesTypeName, deployedImplementationType, null);
                    }
                }
            }

            if ((template == null) && (ignoreReason == null))
            {
                if (JOB_KIND.equals(elementKind))
                {
                    ignoreReason = "it creates a " + typeName + " element and a job needs a template for a " + OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName;
                }
                else
                {
                    ignoreReason = "it creates a " + typeName + " element and a dataset needs a template for a data asset";
                }
            }
        }
        catch (Exception error)
        {
            ignoreReason = "it could not be retrieved; the " + error.getClass().getName() + " exception message was: " + error.getMessage();
        }

        if (template == null)
        {
            logRecord(methodName, OpenLineageIntegrationConnectorAuditCode.CATALOG_TARGET_TEMPLATE_IGNORED.getMessageDefinition(connectorName,
                                                                                                                                templateGUID,
                                                                                                                                templateName,
                                                                                                                                ignoreReason));
        }

        catalogTargetTemplateDetails.put(cacheKey, Optional.ofNullable(template));

        return template;
    }


    /**
     * Is the template one of the default templates for this kind of element?
     *
     * @param elementKind job or dataset
     * @param templateGUID unique identifier of a template
     * @return boolean
     */
    private boolean isDefaultTemplateFor(String elementKind,
                                         String templateGUID)
    {
        for (OpenLineageCataloguerTemplateType templateType : OpenLineageCataloguerTemplateType.values())
        {
            if ((templateType.getTemplateName().startsWith(elementKind + ":")) &&
                (templateType.getDefaultTemplate().getTemplateGUID().equals(templateGUID)))
            {
                return true;
            }
        }

        return false;
    }


    /**
     * Work out which properties bean describes the data asset that a template creates.
     *
     * @param templateElement template supplied by a catalog target
     * @return type that determines the properties bean, or null if the template does not create a data asset
     */
    private String getDataSetPropertiesTypeName(OpenMetadataRootElement templateElement)
    {
        /*
         * The more specific types come before their super types.
         */
        final String[] propertiesTypeNames = { OpenMetadataType.DATA_FOLDER.typeName,
                                               OpenMetadataType.DOCUMENT.typeName,
                                               OpenMetadataType.DATA_FILE.typeName,
                                               OpenMetadataType.TOPIC.typeName,
                                               OpenMetadataType.DATA_FEED.typeName,
                                               OpenMetadataType.VIRTUAL_RELATIONAL_TABLE.typeName,
                                               OpenMetadataType.DATA_SET.typeName,
                                               OpenMetadataType.DATA_STORE.typeName };

        for (String propertiesTypeName : propertiesTypeNames)
        {
            if (propertyHelper.isTypeOf(templateElement.getElementHeader(), propertiesTypeName))
            {
                return propertiesTypeName;
            }
        }

        return null;
    }


    /**
     * Return the properties for a new dataset asset: a bean of the template's open metadata type (or DataStore if
     * there is no template), named with this connector's convention and carrying the OpenLineage identity.  The
     * properties replace the template's values, so an asset created from a template supplied by a catalog target
     * is named in the same way as one created from a default template.
     *
     * @param template catalog template (may be null)
     * @param namespace dataset namespace
     * @param name dataset name
     * @param facets dataset facets (may be null)
     * @return properties bean
     */
    private DataAssetProperties getDataSetProperties(CatalogTemplate          template,
                                                     String                   namespace,
                                                     String                   name,
                                                     OpenLineageDataSetFacets facets)
    {
        String              typeName           = (template == null) ? OpenMetadataType.DATA_STORE.typeName : template.typeName();
        String              propertiesTypeName = (template == null) ? OpenMetadataType.DATA_STORE.typeName : template.propertiesTypeName();

        /*
         * A local file's format says more than the generic data file technology type - and, as the files
         * connectors do, it chooses the asset's type (for example CSVFile), which is part of its qualified name.
         */
        DeployedImplementationType fileTechnologyType = null;

        if ((template != null) && (template.definition() == FileStoreTemplateType.LOCAL_FILE_TEMPLATE))
        {
            String fileFormat = ((facets != null) && (facets.getStorage() != null)) ? facets.getStorage().getFileFormat() : null;

            fileTechnologyType = getFileDeployedImplementationType(fileFormat, name);

            if (OpenMetadataType.DATA_FILE.typeName.equals(typeName))
            {
                typeName = fileTechnologyType.getAssociatedTypeName();
            }
        }
        DataAssetProperties properties;

        if (OpenMetadataType.DATA_FOLDER.typeName.equals(propertiesTypeName))
        {
            DataFolderProperties folderProperties = new DataFolderProperties();

            folderProperties.setPathName(name);
            properties = folderProperties;
        }
        else if (OpenMetadataType.DOCUMENT.typeName.equals(propertiesTypeName))
        {
            DocumentProperties documentProperties = new DocumentProperties();

            documentProperties.setPathName(name);
            properties = documentProperties;
        }
        else if (OpenMetadataType.DATA_FILE.typeName.equals(propertiesTypeName))
        {
            DataFileProperties fileProperties = new DataFileProperties();

            fileProperties.setPathName(name);
            properties = fileProperties;
        }
        else if (OpenMetadataType.TOPIC.typeName.equals(propertiesTypeName))
        {
            properties = new TopicProperties();
        }
        else if (OpenMetadataType.DATA_FEED.typeName.equals(propertiesTypeName))
        {
            properties = new DataFeedProperties();
        }
        else if (OpenMetadataType.VIRTUAL_RELATIONAL_TABLE.typeName.equals(propertiesTypeName))
        {
            properties = new VirtualRelationalTableProperties();
        }
        else if (OpenMetadataType.DATA_SET.typeName.equals(propertiesTypeName))
        {
            properties = new DataSetProperties();
        }
        else
        {
            DataStoreProperties storeProperties = new DataStoreProperties();

            storeProperties.setPathName(name);
            properties = storeProperties;
        }

        properties.setTypeName(typeName);
        properties.setQualifiedName(getDataSetQualifiedName(typeName, namespace, name));
        properties.setDisplayName(name);
        properties.setResourceName(name);
        properties.setNamespacePath(namespace);

        if (template != null)
        {
            properties.setDeployedImplementationType(template.deployedImplementationType());

            if (fileTechnologyType != null)
            {
                properties.setDeployedImplementationType(fileTechnologyType.getDeployedImplementationType());
            }
        }

        fillDataSetProperties(properties, facets, new HashMap<>());

        return properties;
    }


    /**
     * Return the values for the placeholders in a template.  The properties that the connector sets replace most
     * of the template's values; the placeholders fill the rest (for example the connection and endpoint that the
     * Apache Kafka topic template creates).
     *
     * @param template catalog template (may be null)
     * @param namespace dataset or job namespace
     * @param name dataset or job name
     * @param description description (may be null)
     * @return map of placeholder name to value
     */
    private Map<String, String> getPlaceholderProperties(CatalogTemplate    template,
                                                         String             namespace,
                                                         String             name,
                                                         String             description)
    {
        Map<String, String> placeholderProperties = new HashMap<>();

        placeholderProperties.put(PlaceholderProperty.DISPLAY_NAME.getName(), name);
        placeholderProperties.put(PlaceholderProperty.RESOURCE_NAME.getName(), name);
        placeholderProperties.put(PlaceholderProperty.NAMESPACE_PATH.getName(), namespace);
        placeholderProperties.put(PlaceholderProperty.DESCRIPTION.getName(), description);
        placeholderProperties.put(PlaceholderProperty.VERSION_IDENTIFIER.getName(), null);
        placeholderProperties.put(PlaceholderProperty.FILE_PATH_NAME.getName(), name);
        placeholderProperties.put(PlaceholderProperty.DIRECTORY_PATH_NAME.getName(), name);
        placeholderProperties.put(PlaceholderProperty.FILE_SYSTEM_NAME.getName(), fileSystemName);

        /*
         * The Apache Kafka topic template describes where the topic is.  A template supplied by a catalog target
         * that is not from the content packs may do the same, so it is given the same values.
         */
        if ((template != null) && ((template.definition() == null) || (template.definition() == KafkaTemplateType.KAFKA_TOPIC_TEMPLATE)))
        {
            OpenLineageNamespace location = OpenLineageNamespace.fromNamespace(namespace);

            if (location == null)
            {
                return placeholderProperties;
            }

            placeholderProperties.put(PlaceholderProperty.HOST_IDENTIFIER.getName(), location.host());
            placeholderProperties.put(PlaceholderProperty.PORT_NUMBER.getName(), location.port());
            placeholderProperties.put(PlaceholderProperty.SERVER_NAME.getName(), (location.port() == null) ? location.host() : location.host() + ":" + location.port());
            placeholderProperties.put(KafkaPlaceholderProperty.FULL_TOPIC_NAME.getName(), name);
            placeholderProperties.put(KafkaPlaceholderProperty.SHORT_TOPIC_NAME.getName(), name);
            placeholderProperties.put(KafkaPlaceholderProperty.EVENT_DIRECTION.getName(), "inOut");
        }

        return placeholderProperties;
    }


    /**
     * Choose a deployed implementation type for a file based on its format or extension.
     *
     * @param fileFormat file format from the storage facet (may be null)
     * @param name dataset name (path)
     * @return deployed implementation type
     */
    private DeployedImplementationType getFileDeployedImplementationType(String fileFormat,
                                                                         String name)
    {
        String format = fileFormat;

        if ((format == null) && (name.lastIndexOf('.') > name.lastIndexOf('/')))
        {
            format = name.substring(name.lastIndexOf('.') + 1);
        }

        if (format != null)
        {
            switch (format.toLowerCase())
            {
                case "csv" -> { return DeployedImplementationType.CSV_FILE; }
                case "json" -> { return DeployedImplementationType.JSON_FILE; }
                case "avro" -> { return DeployedImplementationType.AVRO_FILE; }
                case "parquet" -> { return DeployedImplementationType.PARQUET_FILE; }
                case "xml" -> { return DeployedImplementationType.XML_FILE; }
                case "yaml", "yml" -> { return DeployedImplementationType.YAML_FILE; }
                default -> { return DeployedImplementationType.DATA_FILE; }
            }
        }

        return DeployedImplementationType.DATA_FILE;
    }


    /**
     * Copy the values from the dataset facets into the asset properties.
     *
     * @param assetProperties properties to fill
     * @param facets dataset facets (may be null)
     * @param additionalProperties additional properties map to fill (facets that have no natural home in the asset properties)
     */
    private void fillDataSetProperties(AssetProperties          assetProperties,
                                       OpenLineageDataSetFacets facets,
                                       Map<String, String>      additionalProperties)
    {
        if (facets == null)
        {
            return;
        }

        if ((facets.getDocumentation() != null) && (facets.getDocumentation().getDescription() != null))
        {
            assetProperties.setDescription(facets.getDocumentation().getDescription());
        }

        if ((facets.getVersion() != null) && (facets.getVersion().getDatasetVersion() != null))
        {
            assetProperties.setVersionIdentifier(facets.getVersion().getDatasetVersion());
        }

        if (facets.getDataSource() != null)
        {
            putIfNotNull(additionalProperties, "dataSource.name", facets.getDataSource().getName());
            putIfNotNull(additionalProperties, "dataSource.uri", facets.getDataSource().getUri());
        }

        if (facets.getDatasetType() != null)
        {
            putIfNotNull(additionalProperties, "datasetType", facets.getDatasetType().getDatasetType());
            putIfNotNull(additionalProperties, "datasetType.subType", facets.getDatasetType().getSubType());
        }

        if (facets.getStorage() != null)
        {
            putIfNotNull(additionalProperties, "storage.storageLayer", facets.getStorage().getStorageLayer());
            putIfNotNull(additionalProperties, "storage.fileFormat", facets.getStorage().getFileFormat());
        }

        if (facets.getCatalog() != null)
        {
            putIfNotNull(additionalProperties, "catalog.framework", facets.getCatalog().getFramework());
            putIfNotNull(additionalProperties, "catalog.type", facets.getCatalog().getType());
            putIfNotNull(additionalProperties, "catalog.name", facets.getCatalog().getName());
            putIfNotNull(additionalProperties, "catalog.metadataUri", facets.getCatalog().getMetadataUri());
            putIfNotNull(additionalProperties, "catalog.warehouseUri", facets.getCatalog().getWarehouseUri());
            putIfNotNull(additionalProperties, "catalog.source", facets.getCatalog().getSource());
        }

        if ((facets.getSymlinks() != null) && (facets.getSymlinks().getIdentifiers() != null))
        {
            for (OpenLineageSymlinksDataSetFacetIdentifier identifier : facets.getSymlinks().getIdentifiers())
            {
                if ((identifier != null) && (identifier.getName() != null))
                {
                    String key = (identifier.getType() != null) ? "symlink:" + identifier.getType() : "symlink";

                    additionalProperties.put(key, identifier.getNamespace() + "/" + identifier.getName());
                }
            }
        }

        if ((facets.getHierarchy() != null) && (facets.getHierarchy().getHierarchy() != null))
        {
            for (OpenLineageHierarchyDataSetFacetLevel level : facets.getHierarchy().getHierarchy())
            {
                if ((level != null) && (level.getType() != null))
                {
                    putIfNotNull(additionalProperties, "hierarchy:" + level.getType(), level.getName());
                }
            }
        }

        if ((facets.getTags() != null) && (facets.getTags().getTags() != null))
        {
            for (OpenLineageTagsDataSetFacetTag tag : facets.getTags().getTags())
            {
                if ((tag != null) && (tag.getKey() != null))
                {
                    if (tag.getField() != null)
                    {
                        putIfNotNull(additionalProperties, "tag:" + tag.getField() + ":" + tag.getKey(), tag.getValue());
                    }
                    else
                    {
                        putIfNotNull(additionalProperties, "tag:" + tag.getKey(), tag.getValue());
                    }
                }
            }
        }

        if (facets.getLifecycleStateChange() != null)
        {
            putIfNotNull(additionalProperties, LAST_LIFECYCLE_CHANGE_PROPERTY, facets.getLifecycleStateChange().getLifecycleStateChange());

            if (facets.getLifecycleStateChange().getPreviousIdentifier() != null)
            {
                putIfNotNull(additionalProperties, "previousIdentifier", facets.getLifecycleStateChange().getPreviousIdentifier().getNamespace() + "/" +
                        facets.getLifecycleStateChange().getPreviousIdentifier().getName());
            }
        }

        if (! additionalProperties.isEmpty())
        {
            assetProperties.setAdditionalProperties(additionalProperties);
        }
    }


    /**
     * Create a tabular schema for a data asset from the schema dataset facet.  Nested fields become nested schema attributes.
     *
     * @param assetGUID unique identifier of the asset
     * @param assetQualifiedName qualified name of the asset (prefix for the schema element qualified names)
     * @param schemaFacet schema facet
     * @param eventDescription description of the event for logging
     */
    private void createSchema(String                       assetGUID,
                              String                       assetQualifiedName,
                              OpenLineageSchemaDataSetFacet schemaFacet,
                              String                        eventDescription)
    {
        final String methodName = "createSchema";

        try
        {
            if ((schemaFacet.getFields() == null) || (schemaFacet.getFields().isEmpty()))
            {
                return;
            }

            SchemaTypeClient schemaTypeClient = myContext.getSchemaTypeClient();

            TabularSchemaTypeProperties schemaTypeProperties = new TabularSchemaTypeProperties();

            schemaTypeProperties.setTypeName(OpenMetadataType.TABULAR_SCHEMA_TYPE.typeName);
            schemaTypeProperties.setQualifiedName(assetQualifiedName + QUALIFIED_NAME_SEPARATOR + "schema");
            schemaTypeProperties.setDisplayName(SCHEMA_DISPLAY_NAME);

            NewElementOptions newElementOptions = new NewElementOptions(schemaTypeClient.getMetadataSourceOptions());

            newElementOptions.setAnchorGUID(assetGUID);
            newElementOptions.setIsOwnAnchor(false);

            String schemaTypeGUID = schemaTypeClient.createSchemaType(newElementOptions, null, schemaTypeProperties, null);

            schemaTypeClient.linkSchema(assetGUID, schemaTypeGUID, new MakeAnchorOptions(schemaTypeClient.getMetadataSourceOptions()), null);

            createColumns(assetGUID, assetQualifiedName, schemaTypeGUID, OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName, schemaFacet.getFields());
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "schema for " + assetQualifiedName, eventDescription, error);
        }
    }


    /**
     * Correct the data types of the columns in a schema that this connector has already created.  Those that were
     * catalogued by earlier releases have the event's name for the data type.  Each schema is checked once after the
     * connector starts, and nothing is written if the data types are correct.
     *
     * @param schemaType schema attached to the asset
     * @param assetQualifiedName qualified name of the asset
     * @param schemaFacet schema facet
     * @param eventDescription description of the event for logging
     */
    private void maintainSchemaDataTypes(OpenMetadataRootElement       schemaType,
                                         String                        assetQualifiedName,
                                         OpenLineageSchemaDataSetFacet schemaFacet,
                                         String                        eventDescription)
    {
        final String methodName = "maintainSchemaDataTypes";

        String schemaTypeGUID = schemaType.getElementHeader().getGUID();

        if ((schemaFacet.getFields() == null) ||
            (! (schemaType.getProperties() instanceof SchemaTypeProperties schemaTypeProperties)) ||
            (! SCHEMA_DISPLAY_NAME.equals(schemaTypeProperties.getDisplayName())) ||
            (! checkedSchemaTypeGUIDs.add(schemaTypeGUID)))
        {
            return;
        }

        try
        {
            maintainColumnDataTypes(schemaTypeGUID, true, schemaFacet.getFields());
        }
        catch (Exception error)
        {
            checkedSchemaTypeGUIDs.remove(schemaTypeGUID);
            logOptionalMetadataFailed(methodName, "schema for " + assetQualifiedName, eventDescription, error);
        }
    }


    /**
     * Correct the data types of the columns below a schema type or a column.
     *
     * @param parentGUID unique identifier of the schema type or parent attribute
     * @param parentIsSchemaType is the parent a schema type?
     * @param fields fields from the schema facet that describe the columns
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void maintainColumnDataTypes(String                                   parentGUID,
                                         boolean                                  parentIsSchemaType,
                                         List<OpenLineageSchemaDataSetFacetField> fields) throws InvalidParameterException,
                                                                                                 PropertyServerException,
                                                                                                 UserNotAuthorizedException
    {
        SchemaAttributeClient      schemaAttributeClient = myContext.getSchemaAttributeClient();
        Map<String, ElementHeader> columns               = new HashMap<>();
        int                        pageSize              = myContext.getMaxPageSize();
        int                        startFrom             = 0;

        List<OpenMetadataRootElement> elements;

        do
        {
            QueryOptions queryOptions = elementOnly(schemaAttributeClient.getQueryOptions(startFrom, pageSize));

            elements = parentIsSchemaType ? schemaAttributeClient.getAttributesForSchemaType(parentGUID, queryOptions)
                                          : schemaAttributeClient.getNestedSchemaAttributes(parentGUID, queryOptions);

            if (elements != null)
            {
                for (OpenMetadataRootElement element : elements)
                {
                    if ((element != null) && (element.getProperties() instanceof SchemaAttributeProperties columnProperties))
                    {
                        columns.put(columnProperties.getDisplayName(), element.getElementHeader());
                    }
                }
            }

            startFrom = startFrom + pageSize;
        }
        while ((elements != null) && (pageSize > 0));

        for (OpenLineageSchemaDataSetFacetField field : fields)
        {
            ElementHeader column = (field == null) ? null : columns.get(field.getName());

            if (column != null)
            {
                schemaAttributeClient.maintainDataType(column, getDataTypeProperties(field));

                if ((field.getFields() != null) && (! field.getFields().isEmpty()))
                {
                    maintainColumnDataTypes(column.getGUID(), false, field.getFields());
                }
            }
        }
    }


    /**
     * Return the canonical data type of a field, along with the name for the type that was in the event.
     *
     * @param field field from the schema facet
     * @return classification properties, or null if the event does not give the field's type
     */
    static TypeEmbeddedAttributeProperties getDataTypeProperties(OpenLineageSchemaDataSetFacetField field)
    {
        return NativeDataTypeMapper.getTypeEmbeddedAttributeProperties(NativeDataTypeMapper.getDataTypeFromName(field.getType()), field.getType());
    }


    /**
     * Create the columns (schema attributes) for a list of schema facet fields.
     *
     * @param assetGUID unique identifier of the asset (anchor)
     * @param parentQualifiedName qualified name of the asset or parent attribute
     * @param parentGUID unique identifier of the schema type or parent attribute
     * @param parentRelationshipTypeName relationship type to link the new attribute to its parent
     * @param fields fields to create
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void createColumns(String                                assetGUID,
                               String                                parentQualifiedName,
                               String                                parentGUID,
                               String                                parentRelationshipTypeName,
                               List<OpenLineageSchemaDataSetFacetField> fields) throws InvalidParameterException,
                                                                                       PropertyServerException,
                                                                                       UserNotAuthorizedException
    {
        SchemaAttributeClient schemaAttributeClient = myContext.getSchemaAttributeClient();

        int position = 0;

        for (OpenLineageSchemaDataSetFacetField field : fields)
        {
            position++;

            if ((field != null) && (field.getName() != null))
            {
                TabularColumnProperties columnProperties = new TabularColumnProperties();

                columnProperties.setTypeName(OpenMetadataType.TABULAR_COLUMN.typeName);
                columnProperties.setQualifiedName(parentQualifiedName + QUALIFIED_NAME_SEPARATOR + field.getName());
                columnProperties.setDisplayName(field.getName());
                columnProperties.setDescription(field.getDescription());

                /*
                 * The position of the column is a property of the relationship to its parent.
                 */
                PartOfRelationshipProperties parentRelationshipProperties;

                if (OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName.equals(parentRelationshipTypeName))
                {
                    parentRelationshipProperties = new NestedSchemaAttributeProperties();
                }
                else
                {
                    parentRelationshipProperties = new AttributeForSchemaProperties();
                }

                if (field.getOrdinalPosition() != null)
                {
                    parentRelationshipProperties.setPosition(field.getOrdinalPosition().intValue());
                }
                else
                {
                    parentRelationshipProperties.setPosition(position);
                }

                Map<String, ClassificationProperties> initialClassifications = null;

                TypeEmbeddedAttributeProperties typeEmbeddedAttributeProperties = getDataTypeProperties(field);

                if (typeEmbeddedAttributeProperties != null)
                {
                    initialClassifications = new HashMap<>();
                    initialClassifications.put(OpenMetadataType.TYPE_EMBEDDED_ATTRIBUTE_CLASSIFICATION.typeName, typeEmbeddedAttributeProperties);
                }

                NewElementOptions newElementOptions = new NewElementOptions(schemaAttributeClient.getMetadataSourceOptions());

                newElementOptions.setAnchorGUID(assetGUID);
                newElementOptions.setIsOwnAnchor(false);
                newElementOptions.setParentGUID(parentGUID);
                newElementOptions.setParentRelationshipTypeName(parentRelationshipTypeName);
                newElementOptions.setParentAtEnd1(true);

                String columnGUID = schemaAttributeClient.createSchemaAttribute(newElementOptions, initialClassifications, columnProperties, parentRelationshipProperties);

                if ((field.getFields() != null) && (! field.getFields().isEmpty()))
                {
                    createColumns(assetGUID,
                                  columnProperties.getQualifiedName(),
                                  columnGUID,
                                  OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName,
                                  field.getFields());
                }
            }
        }
    }


    /* =======================================================================================
     * Lineage relationships
     */

    /**
     * Create the relationships described by the lineage job facet (OpenLineage 1.53+).  Each entry names a target
     * dataset or job and the datasets/jobs that feed it.
     *
     * @param job job from the event
     * @param jobProcess catalogued process for the job
     * @param iscQualifiedNames qualified names of the information supply chains for the lineage (may be empty)
     * @param eventDescription description of the event for logging
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void syncExplicitLineage(OpenLineageJob    job,
                                     CataloguedElement jobProcess,
                                     List<String>      iscQualifiedNames,
                                     String            eventDescription) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        if ((job == null) || (job.getFacets() == null) || (job.getFacets().getLineage() == null) || (job.getFacets().getLineage().getEntries() == null))
        {
            return;
        }

        for (OpenLineageLineageEntry entry : job.getFacets().getLineage().getEntries())
        {
            if (entry == null)
            {
                continue;
            }

            CataloguedElement target;

            if ("DATASET".equalsIgnoreCase(entry.getType()))
            {
                target = syncDataSet(entry.getNamespace(), entry.getName(), null, iscQualifiedNames, eventDescription);

                /*
                 * The event's job writes the target dataset unless the inputs say otherwise.
                 */
                ensureDataLineage(jobProcess, target, null, DERIVED_FROM_LINEAGE_FACET, iscQualifiedNames);
            }
            else if (entry.getName() == null)
            {
                target = jobProcess;
            }
            else
            {
                target = syncJob(entry.getNamespace(), entry.getName(), null, null, eventDescription);
            }

            if (target == null)
            {
                continue;
            }

            if (entry.getInputs() != null)
            {
                for (OpenLineageLineageInput input : entry.getInputs())
                {
                    CataloguedElement source = syncLineageInput(input, jobProcess, iscQualifiedNames, eventDescription);

                    if (source != null)
                    {
                        if (("JOB".equalsIgnoreCase(input.getType())) && ("JOB".equalsIgnoreCase(entry.getType())))
                        {
                            ensureLineage(source, target, OpenMetadataType.CONTROL_FLOW_RELATIONSHIP.typeName, getLineageProperties(new ControlFlowProperties(), input.getTransformations()), DERIVED_FROM_LINEAGE_FACET, iscQualifiedNames);
                        }
                        else
                        {
                            ensureDataLineage(source, target, input.getTransformations(), DERIVED_FROM_LINEAGE_FACET, iscQualifiedNames);
                        }
                    }
                }
            }

            if (("DATASET".equalsIgnoreCase(entry.getType())) && (entry.getFields() != null))
            {
                syncFieldLineage(target, entry.getFields(), iscQualifiedNames, eventDescription);
            }
        }
    }


    /**
     * Find or create the element for a source in the lineage facets.
     *
     * @param input source
     * @param jobProcess the event's job process (used when the source is the event's own job)
     * @param iscQualifiedNames qualified names of the information supply chains for the relationships (may be empty)
     * @param eventDescription description of the event for logging
     * @return catalogued element or null
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private CataloguedElement syncLineageInput(OpenLineageLineageInput input,
                                               CataloguedElement       jobProcess,
                                               List<String>            iscQualifiedNames,
                                               String                  eventDescription) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        if (input == null)
        {
            return null;
        }

        if ("JOB".equalsIgnoreCase(input.getType()))
        {
            if (input.getName() == null)
            {
                return jobProcess;
            }

            return syncJob(input.getNamespace(), input.getName(), null, null, eventDescription);
        }

        return syncDataSet(input.getNamespace(), input.getName(), null, iscQualifiedNames, eventDescription);
    }


    /**
     * Create DataMapping relationships between columns from the field-level entries of the lineage facets.
     *
     * @param targetAsset asset that owns the target fields
     * @param fields map of target field name to its source inputs
     * @param iscQualifiedNames qualified names of the information supply chains for the lineage (may be empty)
     * @param eventDescription description of the event for logging
     */
    private void syncFieldLineage(CataloguedElement                        targetAsset,
                                  Map<String, OpenLineageLineageFieldEntry> fields,
                                  List<String>                              iscQualifiedNames,
                                  String                                    eventDescription)
    {
        final String methodName = "syncFieldLineage";

        try
        {
            for (String targetFieldName : fields.keySet())
            {
                OpenLineageLineageFieldEntry fieldEntry = fields.get(targetFieldName);

                if ((fieldEntry == null) || (fieldEntry.getInputs() == null))
                {
                    continue;
                }

                CataloguedElement targetColumn = findColumn(targetAsset, targetFieldName);

                if (targetColumn == null)
                {
                    continue;
                }

                for (OpenLineageLineageInput input : fieldEntry.getInputs())
                {
                    if ((input != null) && ("DATASET".equalsIgnoreCase(input.getType())) && (input.getField() != null))
                    {
                        CataloguedElement sourceAsset  = syncDataSet(input.getNamespace(), input.getName(), null, iscQualifiedNames, eventDescription);
                        CataloguedElement sourceColumn = findColumn(sourceAsset, input.getField());

                        if (sourceColumn != null)
                        {
                            ensureLineage(sourceColumn, targetColumn, OpenMetadataType.DATA_MAPPING_RELATIONSHIP.typeName, getLineageProperties(new DataMappingProperties(), input.getTransformations()), DERIVED_FROM_LINEAGE_FACET, iscQualifiedNames);
                            ensureTableMapping(sourceAsset, targetAsset, DERIVED_FROM_LINEAGE_FACET, iscQualifiedNames);
                        }
                    }
                }
            }
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "column lineage for " + targetAsset.qualifiedName(), eventDescription, error);
        }
    }


    /**
     * Create DataMapping relationships between columns from the columnLineage facets of the output datasets.
     *
     * @param outputs output datasets from the event
     * @param outputAssets catalogued assets for the outputs (same order)
     * @param iscQualifiedNames qualified names of the information supply chains for the lineage (may be empty)
     * @param eventDescription description of the event for logging
     */
    private void syncColumnLineage(List<OpenLineageOutputDataSet> outputs,
                                   List<CataloguedElement>        outputAssets,
                                   List<String>                   iscQualifiedNames,
                                   String                         eventDescription)
    {
        final String methodName = "syncColumnLineage";

        if ((outputs == null) || (outputAssets == null))
        {
            return;
        }

        for (int i = 0; i < outputs.size() && i < outputAssets.size(); i++)
        {
            OpenLineageOutputDataSet output      = outputs.get(i);
            CataloguedElement        outputAsset = outputAssets.get(i);

            if ((output == null) || (outputAsset == null) || (output.getFacets() == null))
            {
                continue;
            }

            try
            {
                OpenLineageColumnLineageDataSetFacet columnLineage = output.getFacets().getColumnLineage();

                if ((columnLineage != null) && (columnLineage.getFields() != null))
                {
                    for (String outputFieldName : columnLineage.getFields().keySet())
                    {
                        OpenLineageColumnLineageDataSetFacetField outputField = columnLineage.getFields().get(outputFieldName);

                        if ((outputField == null) || (outputField.getInputFields() == null))
                        {
                            continue;
                        }

                        CataloguedElement targetColumn = findColumn(outputAsset, outputFieldName);

                        if (targetColumn == null)
                        {
                            continue;
                        }

                        for (OpenLineageColumnLineageDataSetFacetInputField inputField : outputField.getInputFields())
                        {
                            if ((inputField != null) && (inputField.getField() != null))
                            {
                                CataloguedElement sourceAsset  = syncDataSet(inputField.getNamespace(), inputField.getName(), null, iscQualifiedNames, eventDescription);
                                CataloguedElement sourceColumn = findColumn(sourceAsset, inputField.getField());

                                if (sourceColumn != null)
                                {
                                    DataMappingProperties properties = new DataMappingProperties();

                                    if (inputField.getTransformations() != null)
                                    {
                                        StringBuilder label       = new StringBuilder();
                                        StringBuilder description = new StringBuilder();

                                        for (OpenLineageColumnLineageDataSetFacetTransformation transformation : inputField.getTransformations())
                                        {
                                            if (transformation != null)
                                            {
                                                appendTransformation(label, description, transformation.getType(), transformation.getSubtype(), transformation.getDescription(), transformation.getMasking());
                                            }
                                        }

                                        setLabelAndDescription(properties, label, description);
                                    }
                                    else
                                    {
                                        properties.setLabel(outputField.getTransformationType());
                                        properties.setDescription(outputField.getTransformationDescription());
                                    }

                                    ensureLineage(sourceColumn, targetColumn, OpenMetadataType.DATA_MAPPING_RELATIONSHIP.typeName, properties, DERIVED_FROM_COLUMN_LINEAGE_FACET, iscQualifiedNames);
                                    ensureTableMapping(sourceAsset, outputAsset, DERIVED_FROM_COLUMN_LINEAGE_FACET, iscQualifiedNames);
                                }
                            }
                        }
                    }
                }

                OpenLineageLineageDataSetFacet lineage = output.getFacets().getLineage();

                if (lineage != null)
                {
                    if (lineage.getInputs() != null)
                    {
                        for (OpenLineageLineageInput input : lineage.getInputs())
                        {
                            CataloguedElement source = syncLineageInput(input, null, iscQualifiedNames, eventDescription);

                            if (source != null)
                            {
                                ensureDataLineage(source, outputAsset, input.getTransformations(), DERIVED_FROM_LINEAGE_FACET, iscQualifiedNames);
                            }
                        }
                    }

                    if (lineage.getFields() != null)
                    {
                        syncFieldLineage(outputAsset, lineage.getFields(), iscQualifiedNames, eventDescription);
                    }
                }
            }
            catch (Exception error)
            {
                logOptionalMetadataFailed(methodName, "column lineage for " + outputAsset.qualifiedName(), eventDescription, error);
            }
        }
    }


    /**
     * Build the label and description of a lineage relationship from the transformations of a lineage facet input.
     *
     * @param properties properties to fill
     * @param transformations transformations (may be null)
     * @param <T> type of properties
     * @return filled properties
     */
    private <T extends LineageRelationshipProperties> T getLineageProperties(T                                  properties,
                                                                             List<OpenLineageLineageTransformation> transformations)
    {
        if (transformations != null)
        {
            StringBuilder label       = new StringBuilder();
            StringBuilder description = new StringBuilder();

            for (OpenLineageLineageTransformation transformation : transformations)
            {
                if (transformation != null)
                {
                    appendTransformation(label, description, transformation.getType(), transformation.getSubtype(), transformation.getDescription(), transformation.getMasking());
                }
            }

            setLabelAndDescription(properties, label, description);
        }

        return properties;
    }


    /**
     * Append the details of a transformation to a label and description.
     *
     * @param label label builder
     * @param description description builder
     * @param type transformation type
     * @param subtype transformation subtype
     * @param transformationDescription transformation description
     * @param masking is the data masked
     */
    private void appendTransformation(StringBuilder label,
                                      StringBuilder description,
                                      String        type,
                                      String        subtype,
                                      String        transformationDescription,
                                      Boolean       masking)
    {
        if (type != null)
        {
            if (label.length() > 0)
            {
                label.append(", ");
            }

            label.append(type);

            if (subtype != null)
            {
                label.append(":").append(subtype);
            }

            if (Boolean.TRUE.equals(masking))
            {
                label.append(" (masked)");
            }
        }

        if (transformationDescription != null)
        {
            if (description.length() > 0)
            {
                description.append("; ");
            }

            description.append(transformationDescription);
        }
    }


    /**
     * Set the label and description on lineage properties if they have content.
     *
     * @param properties properties
     * @param label label
     * @param description description
     */
    private void setLabelAndDescription(LineageRelationshipProperties properties,
                                        StringBuilder                 label,
                                        StringBuilder                 description)
    {
        if (label.length() > 0)
        {
            properties.setLabel(label.toString());
        }

        if (description.length() > 0)
        {
            properties.setDescription(description.toString());
        }
    }


    /**
     * Find a column (schema attribute) of a data asset by name, by walking the asset's schema.  This works for
     * schemas created by this connector and for schemas created by other connectors.  Nested fields are named
     * with dots (for example customer.email) and are followed through the nested schema attributes.  When the
     * dataset is a table (a schema attribute, such as a RelationalTable), its columns are its nested attributes.
     *
     * @param asset catalogued asset or table
     * @param fieldName name of the field
     * @return catalogued column or null if not found
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private CataloguedElement findColumn(CataloguedElement asset,
                                         String            fieldName) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        if ((asset == null) || (fieldName == null))
        {
            return null;
        }

        SchemaTypeClient      schemaTypeClient      = myContext.getSchemaTypeClient();
        SchemaAttributeClient schemaAttributeClient = myContext.getSchemaAttributeClient();

        OpenMetadataRootElement schemaType = null;

        if (! asset.schemaAttribute())
        {
            schemaType = schemaTypeClient.getSchemaTypeForAsset(asset.guid(), elementOnly(schemaTypeClient.getGetOptions()));

            if (schemaType == null)
            {
                return null;
            }
        }

        String[]                parts   = fieldName.split("\\.");
        OpenMetadataRootElement current = null;
        int                     pageSize = myContext.getMaxPageSize();

        for (int level = 0; level < parts.length; level++)
        {
            String                        partName  = parts[level];
            OpenMetadataRootElement       found     = null;
            int                           startFrom = 0;
            List<OpenMetadataRootElement> attributes;

            if ((level == 0) && (schemaType != null))
            {
                attributes = schemaAttributeClient.getAttributesForSchemaType(schemaType.getElementHeader().getGUID(), elementOnly(schemaAttributeClient.getQueryOptions(startFrom, pageSize)));
            }
            else
            {
                attributes = schemaAttributeClient.getNestedSchemaAttributes((level == 0) ? asset.guid() : current.getElementHeader().getGUID(), elementOnly(schemaAttributeClient.getQueryOptions(startFrom, pageSize)));
            }

            while ((attributes != null) && (! attributes.isEmpty()) && (found == null))
            {
                for (OpenMetadataRootElement attribute : attributes)
                {
                    if ((attribute != null) && (attribute.getProperties() instanceof org.odpi.openmetadata.frameworks.openmetadata.properties.ReferenceableProperties attributeProperties))
                    {
                        if ((partName.equals(attributeProperties.getDisplayName())) ||
                            (fieldName.equals(attributeProperties.getDisplayName())) ||
                            ((attributeProperties.getQualifiedName() != null) && (attributeProperties.getQualifiedName().endsWith(QUALIFIED_NAME_SEPARATOR + partName))))
                        {
                            found = attribute;
                            break;
                        }
                    }
                }

                if ((found != null) || (attributes.size() < pageSize))
                {
                    break;
                }

                startFrom  = startFrom + pageSize;

                if ((level == 0) && (schemaType != null))
                {
                    attributes = schemaAttributeClient.getAttributesForSchemaType(schemaType.getElementHeader().getGUID(), elementOnly(schemaAttributeClient.getQueryOptions(startFrom, pageSize)));
                }
                else
                {
                    attributes = schemaAttributeClient.getNestedSchemaAttributes((level == 0) ? asset.guid() : current.getElementHeader().getGUID(), elementOnly(schemaAttributeClient.getQueryOptions(startFrom, pageSize)));
                }
            }

            if (found == null)
            {
                return null;
            }

            current = found;

            /*
             * A schema created from a flattened field list may hold the whole dotted name as one column.
             */
            if ((current.getProperties() instanceof org.odpi.openmetadata.frameworks.openmetadata.properties.ReferenceableProperties currentProperties) &&
                (fieldName.equals(currentProperties.getDisplayName())))
            {
                break;
            }
        }

        if (current == null)
        {
            return null;
        }

        return new CataloguedElement(current.getElementHeader().getGUID(), getQualifiedName(current), current, true, null);
    }


    /**
     * When either end of the lineage is a table, add a DataFlow between the assets that the tables belong to (or
     * between the table's asset and the other end when that is an asset, such as a process).  This keeps the
     * lineage visible at the asset level as well as in detail.  Its derivation is always the table lineage, whatever
     * part of the event the table-level relationship came from.
     *
     * @param end1 source of the data
     * @param end2 destination of the data
     * @param iscQualifiedNames qualified names of the information supply chains (may be empty)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void ensureAssetLevelDataFlow(CataloguedElement end1,
                                          CataloguedElement end2,
                                          List<String>      iscQualifiedNames) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        if ((end1 == null) || (end2 == null) || ((end1.parentAsset() == null) && (end2.parentAsset() == null)))
        {
            return;
        }

        CataloguedElement assetLevelEnd1 = (end1.parentAsset() == null) ? end1 : end1.parentAsset();
        CataloguedElement assetLevelEnd2 = (end2.parentAsset() == null) ? end2 : end2.parentAsset();

        /*
         * A table whose asset is not known has no asset-level lineage.
         */
        if ((assetLevelEnd1.schemaAttribute()) || (assetLevelEnd2.schemaAttribute()))
        {
            return;
        }

        ensureLineage(assetLevelEnd1, assetLevelEnd2, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName, new DataFlowProperties(), DERIVED_FROM_TABLE_LINEAGE, iscQualifiedNames);
    }


    /**
     * Create the lineage relationship for data that flows from one element to another.  Lineage between assets
     * (data sets and processes) is a DataFlow.  When either end is a schema attribute (such as a table), the
     * lineage is a DataMapping, and a DataFlow is added between the table's asset and the other end (see
     * ensureAssetLevelDataFlow).
     *
     * @param source source of the data
     * @param target destination of the data
     * @param transformations transformations from the lineage facet (may be null)
     * @param derivation the part of the event the relationship is derived from (one of the DERIVED_FROM constants)
     * @param iscQualifiedNames qualified names of the information supply chains (may be empty)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void ensureDataLineage(CataloguedElement                      source,
                                   CataloguedElement                      target,
                                   List<OpenLineageLineageTransformation> transformations,
                                   String                                 derivation,
                                   List<String>                           iscQualifiedNames) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        if ((source == null) || (target == null))
        {
            return;
        }

        if ((source.schemaAttribute()) || (target.schemaAttribute()))
        {
            ensureLineage(source, target, OpenMetadataType.DATA_MAPPING_RELATIONSHIP.typeName, getLineageProperties(new DataMappingProperties(), transformations), derivation, iscQualifiedNames);
            ensureAssetLevelDataFlow(source, target, iscQualifiedNames);
        }
        else
        {
            ensureLineage(source, target, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName, getLineageProperties(new DataFlowProperties(), transformations), derivation, iscQualifiedNames);
        }
    }


    /**
     * When data flows from one table to another, link the tables with a DataMapping (the columns are linked with
     * DataMapping too, where the column lineage is known).
     *
     * @param source source table
     * @param target target table
     * @param derivation the part of the event the column lineage came from (one of the DERIVED_FROM constants)
     * @param iscQualifiedNames qualified names of the information supply chains (may be empty)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void ensureTableMapping(CataloguedElement source,
                                    CataloguedElement target,
                                    String            derivation,
                                    List<String>      iscQualifiedNames) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        if ((source != null) && (target != null) && (source.schemaAttribute()) && (target.schemaAttribute()))
        {
            ensureLineage(source, target, OpenMetadataType.DATA_MAPPING_RELATIONSHIP.typeName, new DataMappingProperties(), derivation, iscQualifiedNames);
        }
    }


    /**
     * Retrieve the full element for a catalogued dataset - an asset, or a schema attribute such as a table.
     *
     * @param asset catalogued dataset
     * @return element or null
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private OpenMetadataRootElement retrieveElement(CataloguedElement asset) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        if (asset.schemaAttribute())
        {
            SchemaAttributeClient schemaAttributeClient = myContext.getSchemaAttributeClient();

            return schemaAttributeClient.getSchemaAttributeByGUID(asset.guid(), elementOnly(schemaAttributeClient.getGetOptions()));
        }

        AssetClient assetClient = myContext.getAssetClient();

        return assetClient.getAssetByGUID(asset.guid(), elementOnly(assetClient.getGetOptions()));
    }


    /**
     * Limit a request to the element itself.  This connector reads only the header (GUID, type, classifications
     * such as Ownership, DataScope and RunMetrics) and the properties of the elements it retrieves, never their
     * related elements.  The default graph query depth would retrieve several levels of related elements -
     * thousands of them for an asset that has accumulated, for example, survey annotations - only to discard them.
     *
     * @param options options from a client
     * @param <T> GetOptions or QueryOptions
     * @return the same options with a graph query depth of zero
     */
    private <T extends GetOptions> T elementOnly(T options)
    {
        options.setGraphQueryDepth(0);

        return options;
    }


    /**
     * Create a lineage relationship between two elements if it does not already exist.
     *
     * @param end1 element at end 1
     * @param end2 element at end 2
     * @param relationshipTypeName type of lineage relationship
     * @param properties properties for the relationship
     * @param derivation the part of the event the relationship is derived from (one of the DERIVED_FROM constants)
     * @param iscQualifiedNames qualified names of the information supply chains that the lineage belongs to (may be empty)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void ensureLineage(CataloguedElement             end1,
                               CataloguedElement             end2,
                               String                        relationshipTypeName,
                               LineageRelationshipProperties properties,
                               String                        derivation,
                               List<String>                  iscQualifiedNames) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        if ((end1 == null) || (end2 == null) || (end1.guid().equals(end2.guid())))
        {
            return;
        }

        properties.setDerivation(derivation);

        List<String> innerPaths = new ArrayList<>();

        if (end1.innerPath() != null)
        {
            innerPaths.add(end1.innerPath());
        }

        if ((end2.innerPath() != null) && (! innerPaths.contains(end2.innerPath())))
        {
            innerPaths.add(end2.innerPath());
        }

        properties.setInnerPaths(innerPaths.isEmpty() ? null : innerPaths);

        for (String iscQualifiedName : getLineageSupplyChains(iscQualifiedNames))
        {
            properties.setISCQualifiedName(iscQualifiedName);

            if (isRelationshipKnown(end1.guid(), end2.guid(), relationshipTypeName, iscQualifiedName))
            {
                addInnerPaths(end1.guid(), end2.guid(), relationshipTypeName, iscQualifiedName, innerPaths);
            }
            else
            {
                for (String innerPath : innerPaths)
                {
                    knownInnerPaths.add(getRelationshipKey(end1.guid(), end2.guid(), relationshipTypeName, iscQualifiedName) + "|" + innerPath);
                }

                LineageClient lineageClient = myContext.getLineageClient();

                lineageClient.linkLineage(end1.guid(),
                                          end2.guid(),
                                          relationshipTypeName,
                                          new MakeAnchorOptions(lineageClient.getMetadataSourceOptions()),
                                          properties);

                rememberRelationship(end1.guid(), end2.guid(), relationshipTypeName, iscQualifiedName);

                logLineageCatalogued(relationshipTypeName, end1.qualifiedName(), end2.qualifiedName());
            }
        }
    }


    /**
     * Add the paths of files inside a compound asset to the innerPaths of an existing lineage relationship.  A
     * relationship records at most MAX_INNER_PATHS paths.
     *
     * @param end1GUID element at end 1
     * @param end2GUID element at end 2
     * @param relationshipTypeName type of lineage relationship
     * @param iscQualifiedName qualified name of the information supply chain (may be null)
     * @param innerPaths paths to add (may be empty)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void addInnerPaths(String       end1GUID,
                               String       end2GUID,
                               String       relationshipTypeName,
                               String       iscQualifiedName,
                               List<String> innerPaths) throws InvalidParameterException,
                                                               PropertyServerException,
                                                               UserNotAuthorizedException
    {
        final String methodName = "addInnerPaths";

        String       key      = getRelationshipKey(end1GUID, end2GUID, relationshipTypeName, iscQualifiedName);
        List<String> newPaths = new ArrayList<>();

        for (String innerPath : innerPaths)
        {
            if (! knownInnerPaths.contains(key + "|" + innerPath))
            {
                newPaths.add(innerPath);
            }
        }

        if (newPaths.isEmpty())
        {
            return;
        }

        OpenMetadataStore            openMetadataStore = myContext.getOpenMetadataStore();
        int                          pageSize          = myContext.getMaxPageSize();
        int                          startFrom         = 0;
        OpenMetadataRelationshipList relationships     = openMetadataStore.getMetadataElementRelationships(end1GUID, end2GUID, relationshipTypeName, startFrom, pageSize);

        while ((relationships != null) && (relationships.getRelationships() != null) && (! relationships.getRelationships().isEmpty()))
        {
            for (OpenMetadataRelationship relationship : relationships.getRelationships())
            {
                if ((relationship != null) && (end1GUID.equals(relationship.getElementGUIDAtEnd1())) &&
                    ((iscQualifiedName == null) ||
                     (iscQualifiedName.equals(propertyHelper.getStringProperty(connectorName,
                                                                               OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                               relationship.getRelationshipProperties(),
                                                                               methodName)))))
                {
                    List<String> recordedPaths = propertyHelper.getStringArrayProperty(connectorName,
                                                                                       OpenMetadataProperty.INNER_PATHS.name,
                                                                                       relationship.getRelationshipProperties(),
                                                                                       methodName);

                    List<String> allPaths = (recordedPaths == null) ? new ArrayList<>() : new ArrayList<>(recordedPaths);
                    boolean      changed  = false;

                    for (String newPath : newPaths)
                    {
                        if ((! allPaths.contains(newPath)) && (allPaths.size() < MAX_INNER_PATHS))
                        {
                            allPaths.add(newPath);
                            changed = true;
                        }
                    }

                    if (changed)
                    {
                        LineageClient                 lineageClient    = myContext.getLineageClient();
                        LineageRelationshipProperties updateProperties = new LineageRelationshipProperties();

                        updateProperties.setTypeName(relationshipTypeName);
                        updateProperties.setInnerPaths(allPaths);

                        lineageClient.updateLineage(relationship.getRelationshipGUID(), lineageClient.getUpdateOptions(true), updateProperties);
                    }

                    for (String newPath : newPaths)
                    {
                        knownInnerPaths.add(key + "|" + newPath);
                    }

                    return;
                }
            }

            if (relationships.getRelationships().size() < pageSize)
            {
                break;
            }

            startFrom     = startFrom + pageSize;
            relationships = openMetadataStore.getMetadataElementRelationships(end1GUID, end2GUID, relationshipTypeName, startFrom, pageSize);
        }
    }


    /**
     * Determine whether a relationship already exists between two elements - first from the connector's cache and
     * then from the repository.
     *
     * @param end1GUID element at end 1
     * @param end2GUID element at end 2
     * @param relationshipTypeName type of relationship
     * @return boolean
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private boolean isRelationshipKnown(String end1GUID,
                                        String end2GUID,
                                        String relationshipTypeName) throws InvalidParameterException,
                                                                            PropertyServerException,
                                                                            UserNotAuthorizedException
    {
        return isRelationshipKnown(end1GUID, end2GUID, relationshipTypeName, null);
    }


    /**
     * Determine whether a relationship already exists between two elements - first from the connector's cache and
     * then from the repository.  When an information supply chain is supplied, only a relationship for that
     * information supply chain counts: the same data flow can be part of several information supply chains, and
     * each has its own relationship.
     *
     * @param end1GUID element at end 1
     * @param end2GUID element at end 2
     * @param relationshipTypeName type of relationship
     * @param iscQualifiedName qualified name of the information supply chain (may be null)
     * @return boolean
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private boolean isRelationshipKnown(String end1GUID,
                                        String end2GUID,
                                        String relationshipTypeName,
                                        String iscQualifiedName) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        final String methodName = "isRelationshipKnown";

        String key = getRelationshipKey(end1GUID, end2GUID, relationshipTypeName, iscQualifiedName);

        if (knownRelationships.contains(key))
        {
            return true;
        }

        OpenMetadataStore openMetadataStore = myContext.getOpenMetadataStore();

        if (OpenMetadataType.PEER_DUPLICATE_LINK.typeName.equals(relationshipTypeName))
        {
            /*
             * Peer duplicate links are only returned to queries made for duplicate processing.
             */
            QueryOptions queryOptions = openMetadataStore.getQueryOptions(0, myContext.getMaxPageSize());

            queryOptions.setForDuplicateProcessing(true);

            OpenMetadataRelationshipList peerLinks = openMetadataStore.findRelationshipsBetweenMetadataElements(relationshipTypeName,
                                                                                                                null,
                                                                                                                List.of(end1GUID),
                                                                                                                List.of(end2GUID),
                                                                                                                null,
                                                                                                                null,
                                                                                                                queryOptions);

            if ((peerLinks != null) && (peerLinks.getRelationships() != null) && (! peerLinks.getRelationships().isEmpty()))
            {
                knownRelationships.add(key);
                return true;
            }

            return false;
        }

        int                          pageSize      = myContext.getMaxPageSize();
        int                          startFrom     = 0;
        OpenMetadataRelationshipList relationships = openMetadataStore.getMetadataElementRelationships(end1GUID, end2GUID, relationshipTypeName, startFrom, pageSize);

        while ((relationships != null) && (relationships.getRelationships() != null) && (! relationships.getRelationships().isEmpty()))
        {
            for (OpenMetadataRelationship relationship : relationships.getRelationships())
            {
                /*
                 * The relationships between the two elements are returned whichever way round they are, so a data
                 * flow from the process to a schema is not mistaken for one from the schema to the process.
                 */
                if ((relationship != null) && (end1GUID.equals(relationship.getElementGUIDAtEnd1())) &&
                    ((iscQualifiedName == null) ||
                     (iscQualifiedName.equals(propertyHelper.getStringProperty(connectorName,
                                                                               OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                               relationship.getRelationshipProperties(),
                                                                               methodName)))))
                {
                    knownRelationships.add(key);
                    return true;
                }
            }

            if (relationships.getRelationships().size() < pageSize)
            {
                break;
            }

            startFrom     = startFrom + pageSize;
            relationships = openMetadataStore.getMetadataElementRelationships(end1GUID, end2GUID, relationshipTypeName, startFrom, pageSize);
        }

        return false;
    }


    /**
     * Record that a relationship exists.
     *
     * @param end1GUID element at end 1
     * @param end2GUID element at end 2
     * @param relationshipTypeName type of relationship
     */
    private void rememberRelationship(String end1GUID,
                                      String end2GUID,
                                      String relationshipTypeName)
    {
        rememberRelationship(end1GUID, end2GUID, relationshipTypeName, null);
    }


    /**
     * Record that a relationship exists.
     *
     * @param end1GUID element at end 1
     * @param end2GUID element at end 2
     * @param relationshipTypeName type of relationship
     * @param iscQualifiedName qualified name of the information supply chain (may be null)
     */
    private void rememberRelationship(String end1GUID,
                                      String end2GUID,
                                      String relationshipTypeName,
                                      String iscQualifiedName)
    {
        knownRelationships.add(getRelationshipKey(end1GUID, end2GUID, relationshipTypeName, iscQualifiedName));
    }


    /**
     * Return the key used to cache a relationship.
     *
     * @param end1GUID element at end 1
     * @param end2GUID element at end 2
     * @param relationshipTypeName type of relationship
     * @param iscQualifiedName qualified name of the information supply chain (may be null)
     * @return key
     */
    private String getRelationshipKey(String end1GUID,
                                      String end2GUID,
                                      String relationshipTypeName,
                                      String iscQualifiedName)
    {
        String key = end1GUID + "|" + end2GUID + "|" + relationshipTypeName;

        if (iscQualifiedName != null)
        {
            key = key + "|" + iscQualifiedName;
        }

        return key;
    }


    /* =======================================================================================
     * Retries, superseded datasets, parametric sweeps and parameters
     */

    /**
     * Process the run retry facet of a run.  If runs are catalogued, the earlier run is linked to this run with a
     * ControlFlow relationship whose guard is RETRY.  When this run completes, each dataset that the facet lists
     * as superseded is classified as Superseded.
     *
     * @param event run event
     * @param jobProcess catalogued process for the job
     * @param runProcess catalogued run (null if runs are not catalogued)
     * @param iscQualifiedNames qualified names of the information supply chains for the lineage (may be empty)
     * @param eventDescription description of the event for logging
     */
    private void syncRunRetry(OpenLineageRunEvent event,
                              CataloguedElement   jobProcess,
                              CataloguedElement   runProcess,
                              List<String>        iscQualifiedNames,
                              String              eventDescription)
    {
        final String methodName = "syncRunRetry";

        try
        {
            if (event.getRun() == null)
            {
                return;
            }

            OpenLineageEgeriaRunRetryRunFacet runRetry = OpenLineageEgeriaFacetReader.getRunRetry(event.getRun().getFacets(), runRetryFacetNames);

            if (runRetry == null)
            {
                return;
            }

            if ((runProcess != null) && (runRetry.getPriorRunId() != null))
            {
                /*
                 * The earlier run is only linked if it has been catalogued.
                 */
                String priorRunQualifiedName = getRunQualifiedName(getPriorJob(event.getJob(), runRetry), runRetry.getPriorRunId());
                String priorRunGUID          = getElementGUID(priorRunQualifiedName);

                if (priorRunGUID != null)
                {
                    ensureLineage(new CataloguedElement(priorRunGUID, priorRunQualifiedName, null),
                                  runProcess,
                                  OpenMetadataType.CONTROL_FLOW_RELATIONSHIP.typeName,
                                  getRetryControlFlow(runRetry),
                                  DERIVED_FROM_RUN_RETRY_FACET,
                                  iscQualifiedNames);
                }
            }

            if (("COMPLETE".equals(event.getEventType())) && (runRetry.getSupersededDatasets() != null))
            {
                CataloguedElement supersededBy = (runProcess != null) ? runProcess : jobProcess;

                for (OpenLineageEgeriaRunRetryRunFacetSupersededDataSet supersededDataSet : runRetry.getSupersededDatasets())
                {
                    if ((supersededDataSet != null) && (supersededDataSet.getName() != null))
                    {
                        markSuperseded(supersededDataSet, runRetry, supersededBy, event, eventDescription);
                    }
                }
            }
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "run retry", eventDescription, error);
        }
    }


    /**
     * Return the job of the earlier run named in a run retry facet: the job named in the facet or, if it names
     * none, the job of this run.
     *
     * @param job job of this run
     * @param runRetry run retry facet
     * @return job of the earlier run
     */
    static OpenLineageJob getPriorJob(OpenLineageJob                    job,
                                      OpenLineageEgeriaRunRetryRunFacet runRetry)
    {
        if (runRetry.getPriorJobName() == null)
        {
            return job;
        }

        OpenLineageJob priorJob = new OpenLineageJob();

        priorJob.setNamespace((runRetry.getPriorJobNamespace() != null) ? runRetry.getPriorJobNamespace() : (job == null) ? null : job.getNamespace());
        priorJob.setName(runRetry.getPriorJobName());

        return priorJob;
    }


    /**
     * Build the properties of the ControlFlow relationship that links a run to the run that retried it.
     *
     * @param runRetry run retry facet
     * @return properties
     */
    static ControlFlowProperties getRetryControlFlow(OpenLineageEgeriaRunRetryRunFacet runRetry)
    {
        ControlFlowProperties properties = new ControlFlowProperties();

        properties.setGuard(RETRY_GUARD);
        properties.setLabel((runRetry.getAttempt() == null) ? "retry" : "attempt " + runRetry.getAttempt());
        properties.setDescription(runRetry.getReason());

        return properties;
    }


    /**
     * Classify the element that describes a dataset as Superseded.  A dataset that is not catalogued is ignored:
     * nothing is created just to say that it has been replaced.
     *
     * @param supersededDataSet dataset from the run retry facet
     * @param runRetry run retry facet
     * @param supersededBy the run (or the job's process if runs are not catalogued) that supersedes the dataset
     * @param event run event
     * @param eventDescription description of the event for logging
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void markSuperseded(OpenLineageEgeriaRunRetryRunFacetSupersededDataSet supersededDataSet,
                                OpenLineageEgeriaRunRetryRunFacet                  runRetry,
                                CataloguedElement                                  supersededBy,
                                OpenLineageRunEvent                                event,
                                String                                             eventDescription) throws InvalidParameterException,
                                                                                                             PropertyServerException,
                                                                                                             UserNotAuthorizedException
    {
        final String methodName = "markSuperseded";

        OpenLineageDataSetResolver.MatchedElement element = getPrimaryElement(resolveDataSet(supersededDataSet.getNamespace(), supersededDataSet.getName(), eventDescription));

        if (element == null)
        {
            return;
        }

        String key = element.guid() + "|" + supersededBy.guid();

        if (knownSupersededElements.contains(key))
        {
            return;
        }

        OpenMetadataElement storedElement = myContext.getOpenMetadataStore().getMetadataElementByGUID(element.guid());

        if (storedElement == null)
        {
            return;
        }

        ClassificationExplorerClient classificationClient = myContext.getClassificationExplorerClient();
        SupersededProperties         properties           = getSupersededProperties(supersededDataSet, runRetry, supersededBy.guid(), parseTimestamp(event.getEventTime()), new Date());

        if (isClassified(storedElement, OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName))
        {
            classificationClient.updateSupersededClassification(element.guid(), properties, classificationClient.getUpdateOptions(true));
        }
        else
        {
            classificationClient.addSupersededClassification(element.guid(), properties, classificationClient.getMetadataSourceOptions());
        }

        knownSupersededElements.add(key);

        logRecord(methodName,
                  OpenLineageIntegrationConnectorAuditCode.DATA_SET_SUPERSEDED.getMessageDefinition(connectorName,
                                                                                                    element.qualifiedName(),
                                                                                                    supersededBy.qualifiedName(),
                                                                                                    getRunId(event),
                                                                                                    supersededDataSet.getNamespace() + "/" + supersededDataSet.getName()));
    }


    /**
     * Build the properties of the Superseded classification for a dataset.  The dataset is superseded from the
     * time of the event, unless that is in the future, in which case it is superseded from now (a classification
     * that is not yet effective would not be visible).
     *
     * @param supersededDataSet dataset from the run retry facet
     * @param runRetry run retry facet
     * @param supersededByGUID unique identifier of the element that supersedes the dataset
     * @param eventTime time of the event (may be null)
     * @param now current time
     * @return properties
     */
    static SupersededProperties getSupersededProperties(OpenLineageEgeriaRunRetryRunFacetSupersededDataSet supersededDataSet,
                                                        OpenLineageEgeriaRunRetryRunFacet                  runRetry,
                                                        String                                             supersededByGUID,
                                                        Date                                               eventTime,
                                                        Date                                               now)
    {
        SupersededProperties properties = new SupersededProperties();

        properties.setSupersededBy(supersededByGUID);
        properties.setReason((supersededDataSet.getReason() != null) ? supersededDataSet.getReason() : runRetry.getReason());

        if ((eventTime != null) && (! eventTime.after(now)))
        {
            properties.setEffectiveFrom(eventTime);
        }

        return properties;
    }


    /**
     * Does the element have this classification?
     *
     * @param element element
     * @param classificationName name of the classification
     * @return boolean
     */
    private boolean isClassified(OpenMetadataElement element,
                                 String              classificationName)
    {
        if (element.getClassifications() != null)
        {
            for (AttachedClassification classification : element.getClassifications())
            {
                if ((classification != null) && (classificationName.equals(classification.getClassificationName())))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Return the unique identifier of the element with this qualified name, if there is one.  Elements that have
     * been found are remembered; an element that is not found is looked for again next time.
     *
     * @param qualifiedName qualified name
     * @return unique identifier or null
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private String getElementGUID(String qualifiedName) throws InvalidParameterException,
                                                               PropertyServerException,
                                                               UserNotAuthorizedException
    {
        String guid = knownElementGUIDs.get(qualifiedName);

        if (guid == null)
        {
            OpenMetadataElement element = myContext.getOpenMetadataStore().getMetadataElementByUniqueName(qualifiedName, OpenMetadataProperty.QUALIFIED_NAME.name);

            if (element != null)
            {
                guid = element.getElementGUID();

                rememberElementGUID(qualifiedName, guid);
            }
        }

        return guid;
    }


    /**
     * Remember the unique identifier of an element.  The cache is emptied if it grows very large.
     *
     * @param qualifiedName qualified name
     * @param guid unique identifier
     */
    private void rememberElementGUID(String qualifiedName,
                                     String guid)
    {
        if (knownElementGUIDs.size() > 50000)
        {
            knownElementGUIDs.clear();
        }

        knownElementGUIDs.put(qualifiedName, guid);
    }


    /**
     * Process the parametric sweep facet of a run.  The sweep is a ParametricSweep collection, created the first
     * time that a run names it.  The run is a member of the sweep or, if runs are not catalogued, the job's
     * process is.
     *
     * @param event run event
     * @param jobProcess catalogued process for the job
     * @param runProcess catalogued run (null if runs are not catalogued)
     * @param eventDescription description of the event for logging
     */
    private void syncParametricSweep(OpenLineageRunEvent event,
                                     CataloguedElement   jobProcess,
                                     CataloguedElement   runProcess,
                                     String              eventDescription)
    {
        final String methodName = "syncParametricSweep";

        try
        {
            if (event.getRun() == null)
            {
                return;
            }

            OpenLineageEgeriaParametricSweepRunFacet parametricSweep = OpenLineageEgeriaFacetReader.getParametricSweep(event.getRun().getFacets(), parametricSweepFacetNames);

            if ((parametricSweep == null) || (parametricSweep.getSweepName() == null) || (parametricSweep.getSweepName().isBlank()))
            {
                return;
            }

            String           qualifiedName    = getSweepQualifiedName(event.getJob(), parametricSweep.getSweepName());
            CollectionClient collectionClient = myContext.getCollectionClient(OpenMetadataType.PARAMETRIC_SWEEP.typeName);
            String           sweepGUID;

            synchronized (knownElementGUIDs)
            {
                sweepGUID = getElementGUID(qualifiedName);

                if (sweepGUID == null)
                {
                    ParametricSweepProperties sweepProperties = new ParametricSweepProperties();

                    sweepProperties.setQualifiedName(qualifiedName);
                    sweepProperties.setDisplayName(parametricSweep.getSweepName());
                    sweepProperties.setDescription(parametricSweep.getSweepDescription());

                    NewElementOptions newElementOptions = new NewElementOptions(collectionClient.getMetadataSourceOptions());

                    newElementOptions.setIsOwnAnchor(true);

                    sweepGUID = collectionClient.createCollection(newElementOptions, null, sweepProperties, null);

                    rememberElementGUID(qualifiedName, sweepGUID);

                    logElementCatalogued(OpenMetadataType.PARAMETRIC_SWEEP.typeName, qualifiedName, sweepGUID, "parametric sweep", parametricSweep.getSweepName());
                }
            }

            CataloguedElement member = (runProcess != null) ? runProcess : jobProcess;

            if (! isRelationshipKnown(sweepGUID, member.guid(), OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName))
            {
                collectionClient.addToCollection(sweepGUID,
                                                 member.guid(),
                                                 new MakeAnchorOptions(collectionClient.getMetadataSourceOptions()),
                                                 getSweepMembership(parametricSweep, runProcess != null));

                rememberRelationship(sweepGUID, member.guid(), OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName);

                logLineageCatalogued(OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName, qualifiedName, member.qualifiedName());
            }
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "parametric sweep", eventDescription, error);
        }
    }


    /**
     * Return the qualified name of the collection for a parametric sweep.  Runs with the same sweep name in the
     * same job namespace belong to the same sweep.
     *
     * @param job job of the run
     * @param sweepName name of the sweep
     * @return qualified name
     */
    static String getSweepQualifiedName(OpenLineageJob job,
                                        String         sweepName)
    {
        String namespace = ((job == null) || (job.getNamespace() == null)) ? UNKNOWN_NAMESPACE : job.getNamespace();

        return SWEEP_QUALIFIED_NAME_PREFIX + namespace + QUALIFIED_NAME_SEPARATOR + sweepName;
    }


    /**
     * Build the properties of the membership of a run (or job) in a parametric sweep.  The design point is
     * recorded when the member is a run; a job is a member for all of its design points.
     *
     * @param parametricSweep parametric sweep facet
     * @param memberIsRun is the member the run (rather than the job's process)?
     * @return properties
     */
    CollectionMembershipProperties getSweepMembership(OpenLineageEgeriaParametricSweepRunFacet parametricSweep,
                                                      boolean                                  memberIsRun)
    {
        CollectionMembershipProperties properties = new CollectionMembershipProperties();

        properties.setSource(connectorName);

        if (memberIsRun)
        {
            properties.setMembershipType("design point");
            properties.setMembershipRationale((parametricSweep.getDesignPoint() == null) ? "A run of the parametric sweep."
                                                                                         : "The run of design point " + parametricSweep.getDesignPoint() + " of the parametric sweep.");
        }
        else
        {
            properties.setMembershipType("job");
            properties.setMembershipRationale("The job whose runs are the design points of the parametric sweep.");
        }

        return properties;
    }


    /**
     * Record the parameter values of a run as data values, according to the parameterMaterialization option.
     * Data values are only created when runs are catalogued, because they describe one run.
     *
     * @param event run event
     * @param runProcess catalogued run (null if runs are not catalogued)
     * @param eventDescription description of the event for logging
     */
    private void syncRunParameters(OpenLineageRunEvent event,
                                   CataloguedElement   runProcess,
                                   String              eventDescription)
    {
        final String methodName = "syncRunParameters";

        try
        {
            if ((runProcess == null) || (parameterMaterialization == OpenLineageParameterMaterialization.NONE) || (event.getRun() == null))
            {
                return;
            }

            OpenLineageRunFacets facets     = event.getRun().getFacets();
            Map<String, String>  parameters = getRunParameters(facets, OpenLineageEgeriaFacetReader.getParametricSweep(facets, parametricSweepFacetNames));

            if (parameters.isEmpty())
            {
                return;
            }

            if (parameterMaterialization == OpenLineageParameterMaterialization.COMPOSITE)
            {
                String              qualifiedName = PARAMETER_QUALIFIED_NAME_PREFIX + getRunQualifiedNameSuffix(event);
                Map<String, String> description   = new HashMap<>();

                description.put("displayName", "Parameters of run " + getRunId(event));
                description.put("description", "The parameter values that an OpenLineage producer reported for run " + getRunId(event) + " of " + event.getJob().getName() + ".");

                linkParameterValue(runProcess, qualifiedName, description, null, parameters, runProcess.guid(), COMPOSITE_PARAMETERS_LABEL, 0);
            }
            else
            {
                int position = 0;

                for (Map.Entry<String, String> parameter : parameters.entrySet())
                {
                    String              qualifiedName = getParameterQualifiedName(event.getJob(), parameter.getKey(), parameter.getValue());
                    Map<String, String> description   = new HashMap<>();

                    description.put("displayName", parameter.getKey() + " = " + parameter.getValue());
                    description.put("description", "A value of the parameter " + parameter.getKey() + " that an OpenLineage producer reported for runs in the namespace " + event.getJob().getNamespace() + ".");

                    linkParameterValue(runProcess, qualifiedName, description, parameter.getValue(), null, null, parameter.getKey(), position);

                    position++;
                }
            }
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "run parameters", eventDescription, error);
        }
    }


    /**
     * Find or create the LiteralDataValue for a parameter value (or for all of the parameter values of a run) and
     * link it to the run with a ProcessingVariable relationship.
     *
     * @param runProcess catalogued run
     * @param qualifiedName qualified name of the data value
     * @param description displayName and description for a new data value
     * @param dataValue the value, for a data value that holds one parameter value
     * @param dataValueMap the values, for a data value that holds all of a run's parameter values
     * @param anchorGUID unique identifier of the element that a new data value is anchored to (null for its own anchor)
     * @param label label for the relationship - the name of the parameter
     * @param position position of the parameter in the run's parameters
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void linkParameterValue(CataloguedElement   runProcess,
                                    String              qualifiedName,
                                    Map<String, String> description,
                                    String              dataValue,
                                    Map<String, String> dataValueMap,
                                    String              anchorGUID,
                                    String              label,
                                    int                 position) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        DataValueClient dataValueClient = myContext.getDataValueClient();
        String          dataValueGUID;

        synchronized (knownElementGUIDs)
        {
            dataValueGUID = getElementGUID(qualifiedName);

            if (dataValueGUID == null)
            {
                LiteralDataValueProperties dataValueProperties = new LiteralDataValueProperties();

                dataValueProperties.setQualifiedName(qualifiedName);
                dataValueProperties.setDisplayName(description.get("displayName"));
                dataValueProperties.setDescription(description.get("description"));
                dataValueProperties.setDataType("string");
                dataValueProperties.setDataValue(dataValue);
                dataValueProperties.setDataValueMap(dataValueMap);

                NewElementOptions newElementOptions = new NewElementOptions(dataValueClient.getMetadataSourceOptions());

                if (anchorGUID == null)
                {
                    newElementOptions.setIsOwnAnchor(true);
                }
                else
                {
                    newElementOptions.setAnchorGUID(anchorGUID);
                    newElementOptions.setIsOwnAnchor(false);
                }

                dataValueGUID = dataValueClient.createDataValue(newElementOptions, null, dataValueProperties, null);

                rememberElementGUID(qualifiedName, dataValueGUID);

                logElementCatalogued(OpenMetadataType.LITERAL_DATA_VALUE.typeName, qualifiedName, dataValueGUID, "parameter", label);
            }
        }

        if (! isRelationshipKnown(runProcess.guid(), dataValueGUID, OpenMetadataType.PROCESSING_VARIABLE_RELATIONSHIP.typeName))
        {
            ProcessingVariableProperties relationshipProperties = new ProcessingVariableProperties();

            relationshipProperties.setLabel(label);
            relationshipProperties.setPosition(position);

            dataValueClient.linkProcessingVariable(runProcess.guid(),
                                                   dataValueGUID,
                                                   new MakeAnchorOptions(dataValueClient.getMetadataSourceOptions()),
                                                   relationshipProperties);

            rememberRelationship(runProcess.guid(), dataValueGUID, OpenMetadataType.PROCESSING_VARIABLE_RELATIONSHIP.typeName);

            logLineageCatalogued(OpenMetadataType.PROCESSING_VARIABLE_RELATIONSHIP.typeName, runProcess.qualifiedName(), qualifiedName);
        }
    }


    /**
     * Return the parameter values of a run: those in the executionParameters facet and those in the parametric
     * sweep facet, in name order.  The sweep's value wins if both give a value for the same parameter.
     *
     * @param facets run facets (may be null)
     * @param parametricSweep parametric sweep facet (may be null)
     * @return map of parameter name to value (empty if there are none)
     */
    static Map<String, String> getRunParameters(OpenLineageRunFacets                     facets,
                                                OpenLineageEgeriaParametricSweepRunFacet parametricSweep)
    {
        Map<String, String> parameters = new TreeMap<>();

        if ((facets != null) && (facets.getExecutionParameters() != null) && (facets.getExecutionParameters().getParameters() != null))
        {
            for (OpenLineageExecutionParametersRunFacetParameter parameter : facets.getExecutionParameters().getParameters())
            {
                if ((parameter != null) && (parameter.getKey() != null) && (parameter.getValue() != null))
                {
                    parameters.put(parameter.getKey(), parameter.getValue());
                }
            }
        }

        if ((parametricSweep != null) && (parametricSweep.getParameters() != null))
        {
            for (Map.Entry<String, String> parameter : parametricSweep.getParameters().entrySet())
            {
                if ((parameter.getKey() != null) && (parameter.getValue() != null))
                {
                    parameters.put(parameter.getKey(), parameter.getValue());
                }
            }
        }

        return parameters;
    }


    /**
     * Return the qualified name of the data value for a value of a parameter.  Runs in the same job namespace
     * that use the same value of the same parameter share a data value.
     *
     * @param job job of the run
     * @param parameterName name of the parameter
     * @param parameterValue value of the parameter
     * @return qualified name
     */
    static String getParameterQualifiedName(OpenLineageJob job,
                                            String         parameterName,
                                            String         parameterValue)
    {
        String namespace = ((job == null) || (job.getNamespace() == null)) ? UNKNOWN_NAMESPACE : job.getNamespace();
        String value     = parameterValue;

        if (value.length() > MAX_PARAMETER_VALUE_IN_NAME)
        {
            value = value.substring(0, MAX_PARAMETER_VALUE_IN_NAME) + "#" + Integer.toHexString(parameterValue.hashCode());
        }

        return PARAMETER_QUALIFIED_NAME_PREFIX + namespace + QUALIFIED_NAME_SEPARATOR + parameterName + "=" + value;
    }


    /* =======================================================================================
     * Statistics, data quality and data scope
     */

    /**
     * Capture the statistics and data quality results carried in the event as annotations in a survey report.
     * The survey report is anchored to the run (or the job's process if runs are not catalogued), the run/process is
     * recorded as the originator of the report and each dataset with annotations is a subject of the report.
     * If the run failed (or was aborted) and failures are escalated, the report also has a request for action
     * annotation that describes the failure and names the job's process as the element that needs attention.
     *
     * @param event run event
     * @param jobProcess catalogued process for the job
     * @param runProcess catalogued run (may be null)
     * @param inputAssets catalogued input assets (same order as the event's inputs)
     * @param outputAssets catalogued output assets (same order as the event's outputs)
     * @param escalateFailure should a request for action be created for the failure reported in this event?
     * @param eventDescription description of the event for logging
     */
    private void captureRunObservations(OpenLineageRunEvent     event,
                                        CataloguedElement       jobProcess,
                                        CataloguedElement       runProcess,
                                        List<CataloguedElement> inputAssets,
                                        List<CataloguedElement> outputAssets,
                                        boolean                 escalateFailure,
                                        String                  eventDescription)
    {
        final String methodName = "captureRunObservations";

        try
        {
            Set<String> subjectGUIDs = new HashSet<>();

            /*
             * Work out what there is to record before creating the report so that events without statistics
             * do not generate empty reports.
             */
            List<AnnotationRequest> annotationRequests = new ArrayList<>();

            if (event.getInputs() != null)
            {
                for (int i = 0; i < event.getInputs().size() && i < inputAssets.size(); i++)
                {
                    OpenLineageInputDataSet input = event.getInputs().get(i);
                    CataloguedElement       asset = inputAssets.get(i);

                    if ((input == null) || (asset == null))
                    {
                        continue;
                    }

                    if (captureStatistics)
                    {
                        if (input.getFacets() != null)
                        {
                            addMetricsAnnotation(annotationRequests, asset, "OpenLineage Dataset Metrics", "input", input.getFacets().getDataQualityMetrics(), null, event);
                        }

                        if (input.getInputFacets() != null)
                        {
                            addMetricsAnnotation(annotationRequests, asset, "OpenLineage Input Metrics", null, input.getInputFacets().getDataQualityMetrics(), input.getInputFacets().getInputStatistics(), event);
                        }
                    }

                    if ((captureDataQuality) && (input.getInputFacets() != null) && (input.getInputFacets().getDataQualityAssertions() != null) &&
                        (input.getInputFacets().getDataQualityAssertions().getAssertions() != null))
                    {
                        for (OpenLineageDataQualityAssertionsInputDataSetFacetAssertions assertion : input.getInputFacets().getDataQualityAssertions().getAssertions())
                        {
                            if (assertion != null)
                            {
                                annotationRequests.add(new AnnotationRequest(asset, getAssertionAnnotation(assertion, event)));
                            }
                        }
                    }
                }
            }

            if (event.getOutputs() != null)
            {
                for (int i = 0; i < event.getOutputs().size() && i < outputAssets.size(); i++)
                {
                    OpenLineageOutputDataSet output = event.getOutputs().get(i);
                    CataloguedElement        asset  = outputAssets.get(i);

                    if ((output == null) || (asset == null))
                    {
                        continue;
                    }

                    if (captureStatistics)
                    {
                        if (output.getFacets() != null)
                        {
                            addMetricsAnnotation(annotationRequests, asset, "OpenLineage Dataset Metrics", "output", output.getFacets().getDataQualityMetrics(), null, event);
                        }

                        if ((output.getOutputFacets() != null) && (output.getOutputFacets().getOutputStatistics() != null))
                        {
                            OpenLineageOutputStatisticsOutputDataSetFacet outputStatistics = output.getOutputFacets().getOutputStatistics();

                            ResourceProfileAnnotationProperties properties = getResourceProfileAnnotation("OpenLineage Output Statistics", event);
                            Map<String, Long> profileCounts = new HashMap<>();

                            putIfNotNull(profileCounts, "rowCount", outputStatistics.getRowCount());
                            putIfNotNull(profileCounts, "size", outputStatistics.getSize());
                            putIfNotNull(profileCounts, "fileCount", outputStatistics.getFileCount());

                            properties.setProfileCounts(profileCounts);
                            properties.setProfilePropertyNames(new ArrayList<>(profileCounts.keySet()));
                            properties.setSummary("Data written to " + output.getName() + " by run " + getRunId(event));
                            properties.setAnnotationSubject(asset.qualifiedName());

                            annotationRequests.add(new AnnotationRequest(asset, properties));
                        }
                    }
                }
            }

            if ((captureDataQuality) && (event.getRun() != null) && (event.getRun().getFacets() != null) && (event.getRun().getFacets().getTest() != null) &&
                (event.getRun().getFacets().getTest().getTests() != null))
            {
                for (OpenLineageTestRunFacetTestExecution test : event.getRun().getFacets().getTest().getTests())
                {
                    if (test != null)
                    {
                        annotationRequests.add(new AnnotationRequest((runProcess != null) ? runProcess : jobProcess, getTestAnnotation(test, event)));
                    }
                }
            }

            if (escalateFailure)
            {
                annotationRequests.add(new AnnotationRequest((runProcess != null) ? runProcess : jobProcess, getFailureAnnotation(event)));
            }

            if (annotationRequests.isEmpty())
            {
                return;
            }

            /*
             * Create the survey report.
             */
            AssetClient reportClient = myContext.getAssetClient(OpenMetadataType.SURVEY_REPORT.typeName);
            CataloguedElement reportAnchor = (runProcess != null) ? runProcess : jobProcess;

            SurveyReportProperties reportProperties = new SurveyReportProperties();

            reportProperties.setTypeName(OpenMetadataType.SURVEY_REPORT.typeName);
            reportProperties.setQualifiedName(REPORT_QUALIFIED_NAME_PREFIX + getRunQualifiedNameSuffix(event) + QUALIFIED_NAME_SEPARATOR + event.getEventType() + QUALIFIED_NAME_SEPARATOR + event.getEventTime());
            reportProperties.setDisplayName("OpenLineage " + event.getEventType() + " event for run " + getRunId(event) + " of " + event.getJob().getName());
            if (escalateFailure)
            {
                reportProperties.setDescription("Failure of a run, with any statistics and data quality results, reported in an OpenLineage event by " + event.getProducer());
                reportProperties.setPurpose("Record the failure of a run of a data pipeline so that it can be investigated.");
            }
            else
            {
                reportProperties.setDescription("Statistics and data quality results reported in an OpenLineage event by " + event.getProducer());
                reportProperties.setPurpose("Record the statistics and data quality results observed by a run of a data pipeline.");
            }
            reportProperties.setAnalysisStep(event.getEventType());
            reportProperties.setCompletionTime(parseTimestamp(event.getEventTime()));

            Map<String, String> analysisParameters = new HashMap<>();

            putIfNotNull(analysisParameters, "runId", getRunId(event));
            putIfNotNull(analysisParameters, "eventType", event.getEventType());
            putIfNotNull(analysisParameters, "producer", event.getProducer());
            reportProperties.setAnalysisParameters(analysisParameters);

            if ((event.getRun() != null) && (event.getRun().getFacets() != null) && (event.getRun().getFacets().getNominalTime() != null))
            {
                reportProperties.setStartTime(parseTimestamp(event.getRun().getFacets().getNominalTime().getNominalStartTime()));
            }

            NewElementOptions newElementOptions = new NewElementOptions(reportClient.getMetadataSourceOptions());

            newElementOptions.setAnchorGUID(reportAnchor.guid());
            newElementOptions.setIsOwnAnchor(false);

            String reportGUID = reportClient.createAsset(newElementOptions, null, reportProperties, null);

            reportClient.linkReportOriginator(reportAnchor.guid(), reportGUID, new MakeAnchorOptions(reportClient.getMetadataSourceOptions()), null);

            AnnotationClient annotationClient = myContext.getAnnotationClient();
            int              annotationCount  = 0;

            for (AnnotationRequest annotationRequest : annotationRequests)
            {
                annotationCount++;

                /*
                 * Every annotation needs a unique name of its own.
                 */
                annotationRequest.properties().setQualifiedName(reportProperties.getQualifiedName() + QUALIFIED_NAME_SEPARATOR +
                                                                        annotationRequest.properties().getAnnotationType() + QUALIFIED_NAME_SEPARATOR + annotationCount);

                /*
                 * The annotation is anchored to the report's own anchor - the process - and is reused if an
                 * earlier event recorded exactly the same thing for the element it describes.  An annotation
                 * with no described element describes the process.
                 */
                String describedElementGUID = (annotationRequest.describedElement() == null) ? null : annotationRequest.describedElement().guid();

                String annotationGUID = annotationClient.addAnnotationToReport(reportAnchor.guid(), reportGUID, describedElementGUID, annotationRequest.properties());

                if ((annotationGUID != null) && (annotationRequest.properties() instanceof RequestForActionProperties))
                {
                    /*
                     * The job's process is what needs attention; the run (if it is catalogued) is the evidence.
                     */
                    linkFailureTarget(annotationClient, annotationGUID, jobProcess, FAILED_JOB_ACTION_TARGET);

                    if (runProcess != null)
                    {
                        linkFailureTarget(annotationClient, annotationGUID, runProcess, FAILED_RUN_ACTION_TARGET);
                    }
                }

                if (annotationRequest.describedElement() != null)
                {
                    if ((! annotationRequest.describedElement().guid().equals(reportAnchor.guid())) && (subjectGUIDs.add(annotationRequest.describedElement().guid())))
                    {
                        reportClient.linkReportSubject(annotationRequest.describedElement().guid(), reportGUID, new MakeAnchorOptions(reportClient.getMetadataSourceOptions()), null);
                    }
                }
            }

            logElementCatalogued(OpenMetadataType.SURVEY_REPORT.typeName, reportProperties.getQualifiedName(), reportGUID, "run", getRunId(event));
        }
        catch (Exception error)
        {
            logOptionalMetadataFailed(methodName, "statistics and data quality results", eventDescription, error);
        }
    }


    /**
     * Name of the action target that links a failure's request for action to the job's process.
     */
    public static final String FAILED_JOB_ACTION_TARGET = "failedJob";

    /**
     * Name of the action target that links a failure's request for action to the run.
     */
    public static final String FAILED_RUN_ACTION_TARGET = "failedRun";

    /**
     * Annotation type for the request for action created when a run fails.
     */
    static final String FAILED_RUN_ANNOTATION_TYPE = "OpenLineage Failed Run";

    /**
     * Annotation type for the request for action created when a run is aborted.
     */
    static final String ABORTED_RUN_ANNOTATION_TYPE = "OpenLineage Aborted Run";

    /**
     * The longest stack trace recorded in a request for action; the rest is dropped.
     */
    static final int MAX_STACK_TRACE_LENGTH = 4000;


    /**
     * Does this type of event report that a run ended without completing?
     *
     * @param eventType type of run event
     * @return true for FAIL and ABORT
     */
    static boolean isFailedRun(String eventType)
    {
        return ("FAIL".equals(eventType)) || ("ABORT".equals(eventType));
    }


    /**
     * Link a request for action to an element that it concerns.
     *
     * @param annotationClient client
     * @param annotationGUID unique identifier of the request for action annotation
     * @param target element to link to
     * @param actionTargetName name of the role that the element has in the request
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void linkFailureTarget(AnnotationClient  annotationClient,
                                   String            annotationGUID,
                                   CataloguedElement target,
                                   String            actionTargetName) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        RequestForActionTargetProperties targetProperties = new RequestForActionTargetProperties();

        targetProperties.setActionTargetName(actionTargetName);

        annotationClient.linkRequestForActionTarget(annotationGUID,
                                                    target.guid(),
                                                    new MakeAnchorOptions(annotationClient.getMetadataSourceOptions()),
                                                    targetProperties);
    }


    /**
     * Create a request for action annotation for a run that failed or was aborted.  The details of the failure
     * (error message, programming language, stack trace and the counts of failed extraction tasks) are in the
     * action properties.
     *
     * @param event FAIL or ABORT run event
     * @return properties
     */
    RequestForActionProperties getFailureAnnotation(OpenLineageRunEvent event)
    {
        boolean aborted = "ABORT".equals(event.getEventType());
        String  runId   = getRunId(event);
        String  jobName = (event.getJob() == null) ? null : event.getJob().getName();

        RequestForActionProperties properties = new RequestForActionProperties();

        properties.setTypeName(OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName);
        properties.setAnnotationType(aborted ? ABORTED_RUN_ANNOTATION_TYPE : FAILED_RUN_ANNOTATION_TYPE);

        /*
         * The job is the element to act on.
         */
        properties.setAnnotationSubject((event.getJob() == null) ? runId : event.getJob().getNamespace() + QUALIFIED_NAME_SEPARATOR + jobName);
        properties.setAnalysisStep(event.getEventType());
        properties.setExplanation("Reported by " + event.getProducer() + " in an OpenLineage " + event.getEventType() + " event at " + event.getEventTime());
        properties.setActionSourceName((event.getJob() == null) ? null : event.getJob().getNamespace() + QUALIFIED_NAME_SEPARATOR + jobName);
        properties.setActionRequested(aborted ? "Find out why the run was aborted and decide whether it needs to run again."
                                              : "Investigate why the run failed, correct the cause and decide whether it needs to run again.");

        Map<String, String> actionProperties = new HashMap<>();
        String              errorMessage     = null;

        putIfNotNull(actionProperties, "runId", runId);
        putIfNotNull(actionProperties, "eventType", event.getEventType());
        putIfNotNull(actionProperties, "eventTime", event.getEventTime());
        putIfNotNull(actionProperties, "producer", event.getProducer());

        if (event.getJob() != null)
        {
            putIfNotNull(actionProperties, "jobNamespace", event.getJob().getNamespace());
            putIfNotNull(actionProperties, "jobName", jobName);
        }

        if ((event.getRun() != null) && (event.getRun().getFacets() != null))
        {
            OpenLineageRunFacets facets = event.getRun().getFacets();

            if (facets.getErrorMessage() != null)
            {
                errorMessage = facets.getErrorMessage().getMessage();

                putIfNotNull(actionProperties, "errorMessage", errorMessage);
                putIfNotNull(actionProperties, "errorMessage.programmingLanguage", facets.getErrorMessage().getProgrammingLanguage());

                String stackTrace = facets.getErrorMessage().getStackTrace();

                if ((stackTrace != null) && (stackTrace.length() > MAX_STACK_TRACE_LENGTH))
                {
                    stackTrace = stackTrace.substring(0, MAX_STACK_TRACE_LENGTH);
                }

                putIfNotNull(actionProperties, "errorMessage.stackTrace", stackTrace);
            }

            if (facets.getExtractionError() != null)
            {
                putIfNotNull(actionProperties, "extractionError.totalTasks", facets.getExtractionError().getTotalTasks());
                putIfNotNull(actionProperties, "extractionError.failedTasks", facets.getExtractionError().getFailedTasks());
            }
        }

        properties.setActionProperties(actionProperties);

        StringBuilder summary = new StringBuilder();

        summary.append("Run ").append(runId).append(" of ").append(jobName).append(aborted ? " was aborted" : " failed");

        if (errorMessage != null)
        {
            summary.append(": ").append(errorMessage);
        }

        properties.setSummary(summary.toString());

        return properties;
    }


    /**
     * An annotation to create along with the element it describes.
     *
     * @param describedElement element the annotation describes (null if it describes the report's anchor)
     * @param properties annotation properties
     */
    private record AnnotationRequest(CataloguedElement    describedElement,
                                     AnnotationProperties properties)
    {
    }


    /**
     * Add a resource profile annotation for the data quality metrics and/or input statistics of a dataset, if there are any.
     *
     * @param annotationRequests list to add to
     * @param asset catalogued asset
     * @param annotationType type of annotation
     * @param direction "input" or "output" if the annotation type is used for both inputs and outputs, otherwise null
     * @param metrics data quality metrics (may be null)
     * @param inputStatistics input statistics (may be null)
     * @param event run event
     */
    private void addMetricsAnnotation(List<AnnotationRequest>                     annotationRequests,
                                      CataloguedElement                           asset,
                                      String                                      annotationType,
                                      String                                      direction,
                                      OpenLineageDataQualityMetricsDataSetFacet   metrics,
                                      OpenLineageInputStatisticsInputDataSetFacet inputStatistics,
                                      OpenLineageRunEvent                         event)
    {
        if ((metrics == null) && (inputStatistics == null))
        {
            return;
        }

        ResourceProfileAnnotationProperties properties    = getResourceProfileAnnotation(annotationType, event);
        Map<String, Long>                   profileCounts = new HashMap<>();
        Map<String, Double>                 profileDoubles = new HashMap<>();
        Map<String, Date>                   profileDates  = new HashMap<>();

        if (inputStatistics != null)
        {
            putIfNotNull(profileCounts, "rowCount", inputStatistics.getRowCount());
            putIfNotNull(profileCounts, "size", inputStatistics.getSize());
            putIfNotNull(profileCounts, "fileCount", inputStatistics.getFileCount());
        }

        if (metrics != null)
        {
            putIfNotNull(profileCounts, "rowCount", metrics.getRowCount());
            putIfNotNull(profileCounts, "bytes", metrics.getBytes());
            putIfNotNull(profileCounts, "fileCount", metrics.getFileCount());

            Date lastUpdated = parseTimestamp(metrics.getLastUpdated());

            if (lastUpdated != null)
            {
                profileDates.put("lastUpdated", lastUpdated);
            }

            if (metrics.getColumnMetrics() != null)
            {
                for (String columnName : metrics.getColumnMetrics().keySet())
                {
                    OpenLineageDataQualityMetricsColumnMetrics columnMetrics = metrics.getColumnMetrics().get(columnName);

                    if (columnMetrics != null)
                    {
                        putIfNotNull(profileCounts, columnName + ".nullCount", columnMetrics.getNullCount());
                        putIfNotNull(profileCounts, columnName + ".distinctCount", columnMetrics.getDistinctCount());
                        putIfNotNull(profileDoubles, columnName + ".sum", columnMetrics.getSum());
                        putIfNotNull(profileDoubles, columnName + ".count", columnMetrics.getCount());
                        putIfNotNull(profileDoubles, columnName + ".min", columnMetrics.getMin());
                        putIfNotNull(profileDoubles, columnName + ".max", columnMetrics.getMax());

                        if (columnMetrics.getQuantiles() != null)
                        {
                            for (String quantile : columnMetrics.getQuantiles().keySet())
                            {
                                putIfNotNull(profileDoubles, columnName + ".quantile." + quantile, columnMetrics.getQuantiles().get(quantile));
                            }
                        }
                    }
                }
            }
        }

        if ((profileCounts.isEmpty()) && (profileDoubles.isEmpty()) && (profileDates.isEmpty()))
        {
            return;
        }

        List<String> propertyNames = new ArrayList<>(profileCounts.keySet());
        propertyNames.addAll(profileDoubles.keySet());
        propertyNames.addAll(profileDates.keySet());

        properties.setProfilePropertyNames(propertyNames);

        if (! profileCounts.isEmpty())
        {
            properties.setProfileCounts(profileCounts);
        }
        if (! profileDoubles.isEmpty())
        {
            properties.setProfileDoubles(profileDoubles);
        }
        if (! profileDates.isEmpty())
        {
            properties.setProfileDates(profileDates);
        }

        properties.setSummary(annotationType + " for " + asset.qualifiedName() + " from run " + getRunId(event));

        /*
         * The subject is the dataset that the metrics describe.  The dataset metrics of a dataset that is both
         * an input and an output of the run are reported twice in one event, so the direction is added to tell
         * them apart.
         */
        properties.setAnnotationSubject((direction == null) ? asset.qualifiedName() : asset.qualifiedName() + QUALIFIED_NAME_SEPARATOR + direction);

        annotationRequests.add(new AnnotationRequest(asset, properties));
    }


    /**
     * Add a resource profile annotation for the input-level data quality metrics and input statistics of a dataset.
     * The input-level metrics facet has the same content as the dataset-level one so it is converted and delegated.
     *
     * @param annotationRequests list to add to
     * @param asset catalogued asset
     * @param annotationType type of annotation
     * @param direction "input" or "output" if the annotation type is used for both inputs and outputs, otherwise null
     * @param inputMetrics data quality metrics from the input facets (may be null)
     * @param inputStatistics input statistics (may be null)
     * @param event run event
     */
    private void addMetricsAnnotation(List<AnnotationRequest>                        annotationRequests,
                                      CataloguedElement                              asset,
                                      String                                         annotationType,
                                      String                                         direction,
                                      OpenLineageDataQualityMetricsInputDataSetFacet inputMetrics,
                                      OpenLineageInputStatisticsInputDataSetFacet    inputStatistics,
                                      OpenLineageRunEvent                            event)
    {
        OpenLineageDataQualityMetricsDataSetFacet metrics = null;

        if (inputMetrics != null)
        {
            metrics = new OpenLineageDataQualityMetricsDataSetFacet();

            metrics.setRowCount(inputMetrics.getRowCount());
            metrics.setBytes(inputMetrics.getBytes());
            metrics.setFileCount(inputMetrics.getFileCount());
            metrics.setLastUpdated(inputMetrics.getLastUpdated());
            metrics.setColumnMetrics(inputMetrics.getColumnMetrics());
        }

        addMetricsAnnotation(annotationRequests, asset, annotationType, direction, metrics, inputStatistics, event);
    }


    /**
     * Create the common properties for a resource profile annotation.
     *
     * @param annotationType type of annotation
     * @param event run event
     * @return properties
     */
    private ResourceProfileAnnotationProperties getResourceProfileAnnotation(String              annotationType,
                                                                             OpenLineageRunEvent event)
    {
        ResourceProfileAnnotationProperties properties = new ResourceProfileAnnotationProperties();

        properties.setTypeName(OpenMetadataType.RESOURCE_PROFILE_ANNOTATION.typeName);
        properties.setAnnotationType(annotationType);
        properties.setAnalysisStep(event.getEventType());
        properties.setExplanation("Reported by " + event.getProducer() + " in an OpenLineage " + event.getEventType() + " event at " + event.getEventTime());

        return properties;
    }


    /**
     * Create a quality annotation for a data quality assertion.
     *
     * @param assertion assertion
     * @param event run event
     * @return properties
     */
    private QualityAnnotationProperties getAssertionAnnotation(OpenLineageDataQualityAssertionsInputDataSetFacetAssertions assertion,
                                                               OpenLineageRunEvent                                          event)
    {
        QualityAnnotationProperties properties = new QualityAnnotationProperties();

        properties.setTypeName(OpenMetadataType.QUALITY_ANNOTATION.typeName);
        properties.setAnnotationType("OpenLineage Data Quality Assertion");
        properties.setAnalysisStep(event.getEventType());
        properties.setQualityDimension(assertion.getAssertion());
        properties.setQualityScore(assertion.isSuccess() ? 100 : 0);

        /*
         * The subject is the quality dimension.  A dataset often has the same assertion on several columns,
         * and may have more than one named assertion of the same kind, so these are added to tell them apart.
         */
        properties.setAnnotationSubject(getQualitySubject(assertion.getAssertion(), assertion.getColumn(), assertion.getName()));

        StringBuilder summary = new StringBuilder();

        if (assertion.getName() != null)
        {
            summary.append(assertion.getName());
        }
        else if (assertion.getAssertion() != null)
        {
            summary.append(assertion.getAssertion());
        }

        if (assertion.getColumn() != null)
        {
            summary.append(" on column ").append(assertion.getColumn());
        }

        summary.append(assertion.isSuccess() ? " passed" : " failed");

        properties.setSummary(summary.toString());
        properties.setQualityDescription(getQualityDescription(assertion.getDescription(), assertion.getExpected(), assertion.getActual(), assertion.getSeverity()));
        properties.setExpression(assertion.getContent());
        properties.setExplanation("Reported by " + event.getProducer() + " in an OpenLineage " + event.getEventType() + " event at " + event.getEventTime());
        properties.setJsonProperties(getJSON(assertion.getParams()));

        return properties;
    }


    /**
     * Create a quality annotation for a test execution from the test run facet.
     *
     * @param test test execution
     * @param event run event
     * @return properties
     */
    private QualityAnnotationProperties getTestAnnotation(OpenLineageTestRunFacetTestExecution test,
                                                          OpenLineageRunEvent                  event)
    {
        QualityAnnotationProperties properties = new QualityAnnotationProperties();

        properties.setTypeName(OpenMetadataType.QUALITY_ANNOTATION.typeName);
        properties.setAnnotationType("OpenLineage Test");
        properties.setAnalysisStep(event.getEventType());
        properties.setQualityDimension((test.getType() != null) ? test.getType() : test.getName());

        /*
         * The subject is the quality dimension.  A run can execute several tests of the same type, so the name
         * of the test is added to tell them apart.
         */
        properties.setAnnotationSubject(getQualitySubject(properties.getQualityDimension(), null, test.getName()));

        if ("pass".equalsIgnoreCase(test.getStatus()))
        {
            properties.setQualityScore(100);
        }
        else if ("fail".equalsIgnoreCase(test.getStatus()))
        {
            properties.setQualityScore(0);
        }

        properties.setSummary(test.getName() + " " + test.getStatus());
        properties.setQualityDescription(getQualityDescription(test.getDescription(), test.getExpected(), test.getActual(), test.getSeverity()));
        properties.setExpression(test.getContent());
        properties.setExplanation("Reported by " + event.getProducer() + " in an OpenLineage " + event.getEventType() + " event at " + event.getEventTime());
        properties.setJsonProperties(getJSON(test.getParams()));

        return properties;
    }


    /**
     * Build the subject of a quality annotation: its quality dimension, followed by the column and the name of
     * the check if they are known (the name is left out if it is the same as the quality dimension).
     *
     * @param qualityDimension quality dimension
     * @param column column checked (may be null)
     * @param checkName name of the check (may be null)
     * @return subject, or null if nothing is known
     */
    static String getQualitySubject(String qualityDimension,
                                    String column,
                                    String checkName)
    {
        List<String> parts = new ArrayList<>();

        if (qualityDimension != null)
        {
            parts.add(qualityDimension);
        }
        if (column != null)
        {
            parts.add(column);
        }
        if ((checkName != null) && (! checkName.equals(qualityDimension)))
        {
            parts.add(checkName);
        }

        if (parts.isEmpty())
        {
            return null;
        }

        return String.join(QUALIFIED_NAME_SEPARATOR, parts);
    }


    /**
     * Build a description for a quality annotation.
     *
     * @param description description of the check
     * @param expected expected value
     * @param actual actual value
     * @param severity severity
     * @return description or null if there is nothing to say
     */
    private String getQualityDescription(String description,
                                         String expected,
                                         String actual,
                                         String severity)
    {
        StringBuilder result = new StringBuilder();

        if (description != null)
        {
            result.append(description);
        }
        if (expected != null)
        {
            result.append(" [expected: ").append(expected).append("]");
        }
        if (actual != null)
        {
            result.append(" [actual: ").append(actual).append("]");
        }
        if (severity != null)
        {
            result.append(" [severity: ").append(severity).append("]");
        }

        if (result.length() == 0)
        {
            return null;
        }

        return result.toString().trim();
    }


    /**
     * Maintain the DataScope classification on the datasets read and written by the run.  The classification
     * describes the data held in the store: dataCollectionStartTime is when the first record was stored and
     * dataCollectionEndTime is the last known write.  For outputs, the window is extended (or restarted when the
     * store is created, overwritten or truncated) from the time of the write, and the latest write statistics are
     * held in the additional properties.  For inputs, only the read statistics are recorded.  The changes are
     * queued and applied on the next refresh.
     *
     * @param event run event
     * @param inputAssets catalogued input assets
     * @param outputAssets catalogued output assets
     */
    private void updateDataScope(OpenLineageRunEvent     event,
                                 List<CataloguedElement> inputAssets,
                                 List<CataloguedElement> outputAssets)
    {
        boolean runComplete = "COMPLETE".equals(event.getEventType());

        if (event.getOutputs() != null)
        {
            for (int i = 0; i < event.getOutputs().size() && i < outputAssets.size(); i++)
            {
                OpenLineageOutputDataSet output = event.getOutputs().get(i);
                CataloguedElement        asset  = outputAssets.get(i);

                /*
                 * A write is recorded when the run completes, or when a streaming/RUNNING event reports output statistics.
                 */
                if ((output != null) && (asset != null) &&
                    ((runComplete) || ((output.getOutputFacets() != null) && (output.getOutputFacets().getOutputStatistics() != null))))
                {
                    queueChange(pendingDataScopes, asset.guid(), new PendingDataScopeChange(event, output));
                }
            }
        }

        if ((runComplete) && (event.getInputs() != null))
        {
            for (int i = 0; i < event.getInputs().size() && i < inputAssets.size(); i++)
            {
                if ((event.getInputs().get(i) != null) && (inputAssets.get(i) != null))
                {
                    queueChange(pendingDataScopes, inputAssets.get(i).guid(), new PendingDataScopeChange(event, null));
                }
            }
        }
    }


    /**
     * Update a DataScope classification with a write to its dataset reported by a run event.
     *
     * @param dataScope classification properties to update
     * @param event run event
     * @param output the dataset written
     */
    void applyDataScopeWrite(DataScopeProperties      dataScope,
                             OpenLineageRunEvent      event,
                             OpenLineageOutputDataSet output)
    {
        boolean runComplete = "COMPLETE".equals(event.getEventType());

        OpenLineageOutputStatisticsOutputDataSetFacet outputStatistics = (output.getOutputFacets() != null) ? output.getOutputFacets().getOutputStatistics() : null;

        Map<String, String> additionalProperties = new HashMap<>();

        if (dataScope.getAdditionalProperties() != null)
        {
            additionalProperties.putAll(dataScope.getAdditionalProperties());
        }

        /*
         * The data collection window is the span of the data held in the store: it starts when the first
         * record was stored and ends with the last known write.  The write time is the event time of the
         * event that reports the write, or the dataset's lastUpdated metric if the producer supplies it.
         * A CREATE, OVERWRITE or TRUNCATE means the store now holds only this write's records, so the
         * window restarts.
         */
        Date writeTime = parseTimestamp(event.getEventTime());

        if ((output.getFacets() != null) && (output.getFacets().getDataQualityMetrics() != null))
        {
            Date lastUpdated = parseTimestamp(output.getFacets().getDataQualityMetrics().getLastUpdated());

            if ((lastUpdated != null) && ((writeTime == null) || (lastUpdated.after(writeTime))))
            {
                writeTime = lastUpdated;
            }
        }

        String lifecycleStateChange = null;

        if ((output.getFacets() != null) && (output.getFacets().getLifecycleStateChange() != null))
        {
            lifecycleStateChange = output.getFacets().getLifecycleStateChange().getLifecycleStateChange();
        }

        boolean storeReplaced = ("CREATE".equalsIgnoreCase(lifecycleStateChange)) ||
                                ("OVERWRITE".equalsIgnoreCase(lifecycleStateChange)) ||
                                ("TRUNCATE".equalsIgnoreCase(lifecycleStateChange));

        if (writeTime != null)
        {
            if ((storeReplaced) || (dataScope.getDataCollectionStartTime() == null) || (writeTime.before(dataScope.getDataCollectionStartTime())))
            {
                dataScope.setDataCollectionStartTime(writeTime);
            }

            if ((storeReplaced) || (dataScope.getDataCollectionEndTime() == null) || (writeTime.after(dataScope.getDataCollectionEndTime())))
            {
                dataScope.setDataCollectionEndTime(writeTime);
            }
        }

        if (runComplete)
        {
            incrementCounter(additionalProperties, WRITE_COUNT_PROPERTY);
        }

        putIfNotNull(additionalProperties, LAST_WRITTEN_BY_PROPERTY, getRunId(event));
        putIfNotNull(additionalProperties, LAST_WRITTEN_AT_PROPERTY, event.getEventTime());

        if (outputStatistics != null)
        {
            putIfNotNull(additionalProperties, LAST_ROW_COUNT_PROPERTY, outputStatistics.getRowCount());
            putIfNotNull(additionalProperties, LAST_SIZE_PROPERTY, outputStatistics.getSize());
            putIfNotNull(additionalProperties, LAST_FILE_COUNT_PROPERTY, outputStatistics.getFileCount());
        }

        if ((output.getOutputFacets() != null) && (output.getOutputFacets().getSubset() != null))
        {
            putIfNotNull(additionalProperties, LAST_PARTITION_PROPERTY, getJSON(output.getOutputFacets().getSubset().getOutputCondition()));
        }

        if (output.getFacets() != null)
        {
            if (output.getFacets().getLifecycleStateChange() != null)
            {
                putIfNotNull(additionalProperties, LAST_LIFECYCLE_CHANGE_PROPERTY, output.getFacets().getLifecycleStateChange().getLifecycleStateChange());
            }
            if (output.getFacets().getVersion() != null)
            {
                putIfNotNull(additionalProperties, DATASET_VERSION_PROPERTY, output.getFacets().getVersion().getDatasetVersion());
            }
        }

        dataScope.setAdditionalProperties(additionalProperties);
    }


    /**
     * Update a DataScope classification with a read of its dataset by a completed run.
     *
     * @param dataScope classification properties to update
     * @param event run event
     */
    void applyDataScopeRead(DataScopeProperties dataScope,
                            OpenLineageRunEvent event)
    {
        Map<String, String> additionalProperties = new HashMap<>();

        if (dataScope.getAdditionalProperties() != null)
        {
            additionalProperties.putAll(dataScope.getAdditionalProperties());
        }

        incrementCounter(additionalProperties, READ_COUNT_PROPERTY);
        putIfNotNull(additionalProperties, LAST_READ_BY_PROPERTY, getRunId(event));
        putIfNotNull(additionalProperties, LAST_READ_AT_PROPERTY, event.getEventTime());

        dataScope.setAdditionalProperties(additionalProperties);
    }


    /**
     * Add an Ownership classification to an element from the ownership facet of a job or dataset (first owner only).
     * The OpenLineage owner name is matched to an actor profile in open metadata (by user identity, then by name);
     * if one is found the classification identifies it, otherwise the classification carries the OpenLineage name.
     * The OpenLineage owner name and type are always recorded in the classification's additional properties.
     *
     * @param elementGUID element to classify
     * @param jobOwnership ownership facet from a job (may be null)
     * @param dataSetOwnership ownership facet from a dataset (may be null)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private void addOwnership(String                          elementGUID,
                              OpenLineageOwnershipJobFacet     jobOwnership,
                              OpenLineageOwnershipDataSetFacet dataSetOwnership) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        String ownerName = null;
        String ownerType = null;

        if ((jobOwnership != null) && (jobOwnership.getOwners() != null))
        {
            for (OpenLineageOwnershipJobFacetOwner owner : jobOwnership.getOwners())
            {
                if ((owner != null) && (owner.getName() != null))
                {
                    ownerName = owner.getName();
                    ownerType = owner.getType();
                    break;
                }
            }
        }
        else if ((dataSetOwnership != null) && (dataSetOwnership.getOwners() != null))
        {
            for (OpenLineageOwnershipDataSetFacetOwner owner : dataSetOwnership.getOwners())
            {
                if ((owner != null) && (owner.getName() != null))
                {
                    ownerName = owner.getName();
                    ownerType = owner.getType();
                    break;
                }
            }
        }

        if (ownerName != null)
        {
            ClassificationExplorerClient classificationClient = myContext.getClassificationExplorerClient();

            OwnershipProperties ownershipProperties = new OwnershipProperties();
            Map<String, String> additionalProperties = new HashMap<>();

            additionalProperties.put(OPEN_LINEAGE_OWNER_NAME_PROPERTY, ownerName);
            putIfNotNull(additionalProperties, OPEN_LINEAGE_OWNER_TYPE_PROPERTY, ownerType);

            OpenMetadataRootElement actorProfile = findActorProfile(ownerName);

            if ((actorProfile != null) && (actorProfile.getProperties() instanceof org.odpi.openmetadata.frameworks.openmetadata.properties.ReferenceableProperties profileProperties))
            {
                ownershipProperties.setOwner(profileProperties.getQualifiedName());
                ownershipProperties.setOwnerTypeName(actorProfile.getElementHeader().getType().getTypeName());
                ownershipProperties.setOwnerPropertyName(OpenMetadataProperty.QUALIFIED_NAME.name);
            }
            else
            {
                ownershipProperties.setOwner(ownerName);
            }

            ownershipProperties.setAdditionalProperties(additionalProperties);

            classificationClient.addOwnership(elementGUID, ownershipProperties, classificationClient.getMetadataSourceOptions());
        }
    }


    /**
     * Try to match an OpenLineage owner name to an actor profile.  OpenLineage recommends owner names as URNs such as
     * user:jdoe, team:data or application:foo, so the name is tried both as given and with the prefix removed:
     * first as a user identity (which leads to its profile), then as the qualified name, identifier or display name
     * of a profile.  A match is only accepted when it is unambiguous.
     *
     * @param ownerName owner name from the ownership facet
     * @return actor profile or null
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private OpenMetadataRootElement findActorProfile(String ownerName) throws PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        ActorProfileClient actorProfileClient = myContext.getActorProfileClient();

        List<String> candidates = new ArrayList<>();

        candidates.add(ownerName);

        int separator = ownerName.indexOf(':');

        if ((separator > 0) && (separator < ownerName.length() - 1))
        {
            candidates.add(ownerName.substring(separator + 1));
        }

        for (String candidate : candidates)
        {
            try
            {
                OpenMetadataRootElement profile = actorProfileClient.getActorProfileByUserId(candidate, elementOnly(actorProfileClient.getGetOptions()));

                if (profile != null)
                {
                    return profile;
                }
            }
            catch (InvalidParameterException notFound)
            {
                /*
                 * No user identity with this userId.
                 */
            }

            try
            {
                List<OpenMetadataRootElement> profiles = actorProfileClient.getActorProfilesByName(candidate, elementOnly(actorProfileClient.getQueryOptions()));

                if ((profiles != null) && (profiles.size() == 1) && (profiles.get(0) != null))
                {
                    return profiles.get(0);
                }
            }
            catch (InvalidParameterException notFound)
            {
                /*
                 * No profile with this name.
                 */
            }
        }

        return null;
    }


    /* =======================================================================================
     * Naming and conversion helpers
     */

    /**
     * Build the qualified name for a job's process using the standard convention {typeName}::{namespace}::{name}.
     *
     * @param namespace job namespace
     * @param name job name
     * @return qualified name
     */
    private String getJobQualifiedName(String namespace,
                                       String name)
    {
        return OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName + QUALIFIED_NAME_SEPARATOR + ((namespace == null) ? UNKNOWN_NAMESPACE : namespace) + QUALIFIED_NAME_SEPARATOR + name;
    }


    /**
     * Build the qualified name for a run.
     *
     * @param job job
     * @param runId run identifier
     * @return qualified name
     */
    private String getRunQualifiedName(OpenLineageJob job,
                                       String         runId)
    {
        return RUN_QUALIFIED_NAME_PREFIX + ((job.getNamespace() == null) ? UNKNOWN_NAMESPACE : job.getNamespace()) + QUALIFIED_NAME_SEPARATOR + job.getName() + QUALIFIED_NAME_SEPARATOR + runId;
    }


    /**
     * Build the namespace/job/run part of a qualified name.
     *
     * @param event run event
     * @return string
     */
    private String getRunQualifiedNameSuffix(OpenLineageRunEvent event)
    {
        return ((event.getJob().getNamespace() == null) ? UNKNOWN_NAMESPACE : event.getJob().getNamespace()) + QUALIFIED_NAME_SEPARATOR + event.getJob().getName() + QUALIFIED_NAME_SEPARATOR + getRunId(event);
    }


    /**
     * Build the qualified name for a dataset's asset using the standard convention {typeName}::{namespace}::{resourceName}.
     * A dataset in a file namespace (file or file://{host}) is a file or folder on the configured file system, and is
     * named as the files connectors name it: {typeName}::{fileSystemName}:{pathName}.  So the same file has the same
     * name whichever host reports it, and whichever connector catalogues it.
     *
     * @param typeName open metadata type name of the asset
     * @param namespace dataset namespace
     * @param name dataset name
     * @return qualified name
     */
    private String getDataSetQualifiedName(String typeName,
                                           String namespace,
                                           String name)
    {
        OpenLineageNamespace location = OpenLineageNamespace.fromNamespace(namespace);

        if ((location != null) && (FILE_SCHEME.equals(location.scheme())))
        {
            return typeName + QUALIFIED_NAME_SEPARATOR + fileSystemName + ":" + name;
        }

        return typeName + QUALIFIED_NAME_SEPARATOR + ((namespace == null) ? UNKNOWN_NAMESPACE : namespace) + QUALIFIED_NAME_SEPARATOR + name;
    }


    /**
     * Extract the URI scheme from a dataset namespace as it is written (in lower case), before alternative
     * spellings are reduced - for example sqlserver (used for Azure Synapse) rather than mssql.
     *
     * @param namespace namespace
     * @return scheme in lower case or null
     */
    private String getRawNamespaceScheme(String namespace)
    {
        if (namespace == null)
        {
            return null;
        }

        int separator = namespace.indexOf("://");

        if (separator <= 0)
        {
            separator = namespace.indexOf(':');
        }

        return ((separator > 0) ? namespace.substring(0, separator) : namespace).toLowerCase();
    }


    /**
     * Extract the URI scheme (technology) from a dataset namespace, for example "postgres" from "postgres://host:5432".
     * Namespaces without a scheme separator (for example "bigquery" or "file") are returned as is.  Alternative
     * spellings are reduced to the one in the OpenLineage naming conventions (for example postgresql to postgres).
     *
     * @param namespace namespace
     * @return canonical scheme in lower case or null
     */
    private String getNamespaceScheme(String namespace)
    {
        if (namespace == null)
        {
            return null;
        }

        int separator = namespace.indexOf("://");

        if (separator > 0)
        {
            return OpenLineageNamespace.getCanonicalScheme(namespace.substring(0, separator));
        }

        separator = namespace.indexOf(':');

        if (separator > 0)
        {
            return OpenLineageNamespace.getCanonicalScheme(namespace.substring(0, separator));
        }

        return OpenLineageNamespace.getCanonicalScheme(namespace);
    }


    /**
     * Return the run identifier of an event as a string.
     *
     * @param event run event
     * @return string or null
     */
    private String getRunId(OpenLineageRunEvent event)
    {
        if ((event.getRun() != null) && (event.getRun().getRunId() != null))
        {
            return event.getRun().getRunId().toString();
        }

        return null;
    }


    /**
     * Build a short description of the event for log messages.
     *
     * @param event run event
     * @return description
     */
    private String getEventDescription(OpenLineageRunEvent event)
    {
        StringBuilder description = new StringBuilder();

        description.append(event.getEventType()).append(" event");

        if (event.getJob() != null)
        {
            description.append(" for job ").append(event.getJob().getNamespace()).append("/").append(event.getJob().getName());
        }

        if (getRunId(event) != null)
        {
            description.append(" run ").append(getRunId(event));
        }

        description.append(" at ").append(event.getEventTime());

        return description.toString();
    }


    /**
     * Map the OpenLineage event type to an activity status.
     *
     * @param eventType event type (START, RUNNING, COMPLETE, ABORT, FAIL, OTHER)
     * @return activity status
     */
    private ActivityStatus getActivityStatus(String eventType)
    {
        if (eventType == null)
        {
            return ActivityStatus.OTHER;
        }

        return switch (eventType)
        {
            case "START", "RUNNING" -> ActivityStatus.IN_PROGRESS;
            case "COMPLETE" -> ActivityStatus.COMPLETED;
            case "FAIL" -> ActivityStatus.FAILED;
            case "ABORT" -> ActivityStatus.ABANDONED;
            default -> ActivityStatus.OTHER;
        };
    }


    /**
     * Parse an ISO-8601 timestamp from an OpenLineage event.  Timestamps without a zone are treated as UTC.
     *
     * @param timestamp string timestamp
     * @return date or null if the timestamp is missing or unparsable
     */
    private Date parseTimestamp(String timestamp)
    {
        if ((timestamp == null) || (timestamp.isBlank()))
        {
            return null;
        }

        try
        {
            return Date.from(OffsetDateTime.parse(timestamp).toInstant());
        }
        catch (Exception offsetError)
        {
            try
            {
                return Date.from(Instant.parse(timestamp));
            }
            catch (Exception instantError)
            {
                try
                {
                    return Date.from(LocalDateTime.parse(timestamp).toInstant(ZoneOffset.UTC));
                }
                catch (Exception localError)
                {
                    return null;
                }
            }
        }
    }


    /**
     * Convert a map to JSON for storing in a string property.
     *
     * @param map map (may be null)
     * @return JSON string or null
     */
    private String getJSON(Map<String, Object> map)
    {
        if ((map == null) || (map.isEmpty()))
        {
            return null;
        }

        try
        {
            return OBJECT_MAPPER.writeValueAsString(map);
        }
        catch (Exception error)
        {
            return map.toString();
        }
    }


    /**
     * Add a value to a string map if it is not null.
     *
     * @param map map
     * @param key key
     * @param value value
     */
    private void putIfNotNull(Map<String, String> map,
                              String              key,
                              Object              value)
    {
        if (value != null)
        {
            map.put(key, value.toString());
        }
    }


    /**
     * Add a value to a long map if it is not null.
     *
     * @param map map
     * @param key key
     * @param value value
     */
    private void putIfNotNull(Map<String, Long> map,
                              String            key,
                              Long              value)
    {
        if (value != null)
        {
            map.put(key, value);
        }
    }


    /**
     * Add a value to a double map if it is not null.
     *
     * @param map map
     * @param key key
     * @param value value
     */
    private void putIfNotNull(Map<String, Double> map,
                              String              key,
                              Double              value)
    {
        if (value != null)
        {
            map.put(key, value);
        }
    }


    /**
     * Increment a counter held as a string in a map.
     *
     * @param map map
     * @param key key
     */
    private void incrementCounter(Map<String, String> map,
                                  String              key)
    {
        addToCounter(map, key, 1);
    }


    /**
     * Add to a counter held as a string in a map.
     *
     * @param map map
     * @param key key
     * @param increment amount to add
     */
    private void addToCounter(Map<String, String> map,
                              String              key,
                              long                increment)
    {
        long current = 0;

        if (map.get(key) != null)
        {
            try
            {
                current = Long.parseLong(map.get(key));
            }
            catch (NumberFormatException error)
            {
                current = 0;
            }
        }

        map.put(key, Long.toString(current + increment));
    }


    /* =======================================================================================
     * Logging
     */

    /**
     * Log that a new element has been created.
     *
     * @param typeName open metadata type
     * @param qualifiedName qualified name
     * @param guid unique identifier
     * @param elementKind job, run or dataset
     * @param elementName name from the event
     */
    private void logElementCatalogued(String typeName,
                                      String qualifiedName,
                                      String guid,
                                      String elementKind,
                                      String elementName)
    {
        final String methodName = "logElementCatalogued";

        logRecord(methodName, OpenLineageIntegrationConnectorAuditCode.ELEMENT_CATALOGUED.getMessageDefinition(connectorName,
                                                                                                                typeName,
                                                                                                                qualifiedName,
                                                                                                                guid,
                                                                                                                elementKind,
                                                                                                                elementName));
    }


    /**
     * Log that a new relationship has been created.
     *
     * @param relationshipTypeName type of relationship
     * @param end1 qualified name of end 1
     * @param end2 qualified name of end 2
     */
    private void logLineageCatalogued(String relationshipTypeName,
                                      String end1,
                                      String end2)
    {
        final String methodName = "logLineageCatalogued";

        logRecord(methodName, OpenLineageIntegrationConnectorAuditCode.LINEAGE_CATALOGUED.getMessageDefinition(connectorName,
                                                                                                                relationshipTypeName,
                                                                                                                end1,
                                                                                                                end2));
    }


    /**
     * Log that an event (or part of it) is being ignored.
     *
     * @param eventDescription description of the event
     * @param reason reason
     */
    private void logEventIgnored(String eventDescription,
                                 String reason)
    {
        final String methodName = "logEventIgnored";

        logRecord(methodName, OpenLineageIntegrationConnectorAuditCode.EVENT_IGNORED.getMessageDefinition(connectorName,
                                                                                                           eventDescription,
                                                                                                           reason));
    }


    /**
     * Log that optional metadata could not be recorded.
     *
     * @param methodName calling method
     * @param metadataDescription what could not be recorded
     * @param eventDescription description of the event
     * @param error exception
     */
    private void logOptionalMetadataFailed(String    methodName,
                                           String    metadataDescription,
                                           String    eventDescription,
                                           Exception error)
    {
        logExceptionRecord(methodName,
                           OpenLineageIntegrationConnectorAuditCode.OPTIONAL_METADATA_FAILED.getMessageDefinition(connectorName,
                                                                                                                   metadataDescription,
                                                                                                                   eventDescription,
                                                                                                                   error.getClass().getName(),
                                                                                                                   error.getMessage()),
                           error);
    }


    /**
     * Log an unexpected exception from event processing.
     *
     * @param methodName calling method
     * @param error exception
     * @param rawEvent raw event (may be null)
     * @param event event bean
     */
    private void logUnexpectedException(String    methodName,
                                        Exception error,
                                        String    rawEvent,
                                        Object    event)
    {
        String stringEvent = rawEvent;

        if (stringEvent == null)
        {
            stringEvent = event.toString();
        }

        logExceptionRecord(methodName,
                           OpenLineageIntegrationConnectorAuditCode.UNEXPECTED_EXCEPTION.getMessageDefinition(connectorName,
                                                                                                              error.getClass().getName(),
                                                                                                              methodName,
                                                                                                              error.getMessage()),
                           stringEvent,
                           error);
    }
}
