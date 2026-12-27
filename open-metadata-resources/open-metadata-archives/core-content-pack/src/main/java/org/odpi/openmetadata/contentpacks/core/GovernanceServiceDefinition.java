/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.contentpacks.core;


import org.odpi.openmetadata.adapters.connectors.apacheatlas.survey.SurveyApacheAtlasProvider;
import org.odpi.openmetadata.adapters.connectors.apachekafka.survey.SurveyApacheKafkaServerProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.provisioning.MoveCopyFileGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.provisioning.ProvisionTabularDataSetGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.remediation.OriginSeekerGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.remediation.OriginSetterGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.remediation.OwnerSetterGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.remediation.QualifiedNamePeerDuplicateGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.remediation.RetentionClassifierGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.remediation.AnchorsZoneResynchronizerGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.remediation.ZonePublisherGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship.*;
import org.odpi.openmetadata.adapters.connectors.lineageinsight.openlineage.LovelaceOpenLineageDataQualitySummaryServiceProvider;
import org.odpi.openmetadata.adapters.connectors.lineageinsight.openlineage.LovelaceOpenLineageDataScopeServiceProvider;
import org.odpi.openmetadata.adapters.connectors.lineageinsight.openlineage.LovelaceOpenLineageRunProfilerServiceProvider;
import org.odpi.openmetadata.adapters.connectors.securityinsight.zoneprofile.LovelaceZoneMembershipProfilerServiceProvider;
import org.odpi.openmetadata.adapters.connectors.usageinsight.popularity.LovelacePopularityProfilerServiceProvider;
import org.odpi.openmetadata.adapters.connectors.subscriptions.CancelSubscriptionGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.subscriptions.CreateSubscriptionGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship.DecisionRecorderGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship.MissingResourceResolverGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship.RegenerabilityAssessorGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.verification.TypeCasterGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator.ODCSContractEvaluatorGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.verification.TypeDetectorGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.verification.VerifyAssetGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.watchdog.GenericElementWatchdogGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.governanceactions.watchdog.GenericFolderWatchdogGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.db2luw.survey.DB2LUWDatabaseSurveyActionProvider;
import org.odpi.openmetadata.adapters.connectors.db2luw.survey.DB2LUWServerSurveyActionProvider;
import org.odpi.openmetadata.adapters.connectors.duckdb.survey.DuckDBDatabaseSurveyActionProvider;
import org.odpi.openmetadata.adapters.connectors.mssql.survey.MSSQLDatabaseSurveyActionProvider;
import org.odpi.openmetadata.adapters.connectors.mssql.survey.MSSQLServerSurveyActionProvider;
import org.odpi.openmetadata.adapters.connectors.oracle.survey.OracleDatabaseSurveyActionProvider;
import org.odpi.openmetadata.adapters.connectors.oracle.survey.OracleServerSurveyActionProvider;
import org.odpi.openmetadata.adapters.connectors.postgres.survey.PostgresDatabaseSurveyActionProvider;
import org.odpi.openmetadata.adapters.connectors.postgres.survey.PostgresServerSurveyActionProvider;
import org.odpi.openmetadata.adapters.connectors.reports.surveyreport.SurveyReportProvider;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveycsv.CSVSurveyServiceProvider;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyparquet.ParquetSurveyServiceProvider;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfile.FileSurveyServiceProvider;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.AdoptDirectoryLayoutGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.FolderSurveyServiceProvider;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.provision.ProvisionUnityCatalogGovernanceActionProvider;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.survey.OSSUnityCatalogInsideCatalogSurveyProvider;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.survey.OSSUnityCatalogInsideSchemaSurveyProvider;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.survey.OSSUnityCatalogServerSurveyProvider;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.survey.OSSUnityCatalogInsideVolumeSurveyProvider;
import org.odpi.openmetadata.adapters.connectors.wedgwood.WedgwoodProvisionSubscriptionGovernanceActionProvider;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceServiceProviderBase;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.definitions.DeployedImplementationTypeDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ResourceUse;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceProvider;
import org.odpi.openmetadata.samples.archiveutilities.GovernanceActionDescription;

/**
 * Define the Governance Action Services configuration shipped with Egeria.
 */
public enum GovernanceServiceDefinition
{
    /**
     * File {move, copy, delete} Governance Action Service
     */
    FILE_PROVISIONER("bc302284-d423-47fa-86f3-0c6fd9892535",
                     "file-provisioning-governance-action-service",
                     "File {move, copy, delete} Governance Action Service",
                     new MoveCopyFileGovernanceActionProvider(),
                     ResourceUse.PROVISION_RESOURCE,
                     DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                     ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Adopt Directory Layout Governance Action Service
     */
    ADOPT_DIRECTORY_LAYOUT("f81d1cc3-732d-4744-a31e-61abfce23502",
                           "adopt-directory-layout-governance-action-service",
                           "Adopt Directory Layout Governance Action Service",
                           new AdoptDirectoryLayoutGovernanceActionProvider(),
                           ResourceUse.IMPROVE_METADATA,
                           DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                           ContentPackDefinition.CORE_CONTENT_PACK),

    TABULAR_DATA_PROVISIONER("862c5534-2d07-4ccb-947e-5d58a99b50b0",
                             "tabular-data-provisioning-governance-action-service",
                             "Tabular Data Provisioning Pipeline Governance Action Service",
                             new ProvisionTabularDataSetGovernanceActionProvider(),
                             ResourceUse.PROVISION_RESOURCE,
                             DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                             ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * New Files Watchdog Action Service
     */
    NEW_FILES_WATCHDOG("16ba9235-ae9f-4754-8430-5ffbce7da6a0",
                       "new-files-watchdog-governance-action-service",
                       "New Files Watchdog Action Service",
                       new GenericFolderWatchdogGovernanceActionProvider(),
                       ResourceUse.WATCH_DOG,
                       DeployedImplementationType.WATCHDOG_ACTION_SERVICE_CONNECTOR,
                       ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Generic Element Watchdog Action Service
     */
    ELEMENT_WATCHDOG("4c56c690-84b5-4ac6-b9b1-d16e0f7157b9",
                     "generic-element-watchdog-action-service",
                     "Generic Element Watchdog Action Service",
                     new GenericElementWatchdogGovernanceActionProvider(),
                     ResourceUse.WATCH_DOG,
                     DeployedImplementationType.WATCHDOG_ACTION_SERVICE_CONNECTOR,
                     ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Wait For Steward Watchdog Action Service
     */
    WAIT_FOR_STEWARD("749b149f-1d65-4184-a883-b6b67269f96b",
                     "wait-for-steward-watchdog-action-service",
                     "Wait For Steward Watchdog Action Service",
                     new WaitForStewardGovernanceActionProvider(),
                     ResourceUse.WATCH_DOG,
                     DeployedImplementationType.WATCHDOG_ACTION_SERVICE_CONNECTOR,
                     ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Locate and Set Origin Governance Action Service -
     * Navigates back through the lineage relationships to locate the origin classification(s) from the source(s) and sets it on the requested asset if the origin is unique.
     */
    ORIGIN_SEEKER("e1044fa8-18c7-44bf-ac19-65945f3d2333",
                  "origin-seeker-governance-action-service",
                  "Locate and Set Origin Governance Action Service",
                  new OriginSeekerGovernanceActionProvider(),
                  ResourceUse.IMPROVE_METADATA,
                  DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                  ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Set the origin of an element from the supplied values.
     */
    ORIGIN_SETTER("51315096-a2fc-40a3-aa5c-1b75dae261aa",
                  "origin-setter-governance-action-service",
                  "Set Origin Governance Action Service",
                  new OriginSetterGovernanceActionProvider(),
                  ResourceUse.IMPROVE_METADATA,
                  DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                  ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Set the owner of an element from the supplied values.
     */
    OWNER_SETTER("fecd44d5-6a07-4060-b3d2-a71a4410e78a",
                 "owner-setter-governance-action-service",
                 "Set Owner Governance Action Service",
                 new OwnerSetterGovernanceActionProvider(),
                 ResourceUse.IMPROVE_METADATA,
                 DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                 ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Add a Retention classification to an Asset Governance Action Service
     */
    RETENTION_CLASSIFIER("613dd0b5-5ced-4ad1-9269-51f5138aaf7c",
                         "retention-classifier-governance-action-service",
                         "Add a Retention classification to an Asset Governance Action Service",
                         new RetentionClassifierGovernanceActionProvider(),
                         ResourceUse.IMPROVE_METADATA,
                         DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                         ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Update Asset's Zone Membership Governance Action Service
     */
    ZONE_PUBLISHER("4718325b-ae49-4378-97d7-8b283309c3ce",
                   "zone-publisher-governance-action-service",
                   "Update Asset's Zone Membership Governance Action Service",
                   new ZonePublisherGovernanceActionProvider(),
                   ResourceUse.IMPROVE_METADATA,
                   DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                   ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Detect elements with the same qualified names.
     */
    QUALIFIED_NAME_DEDUP("3023fa37-89eb-42d2-a637-d600b408dcf3",
                         "qualified-name-deduplication-governance-action-service",
                         "Qualified Name De-duplicator Governance Action Service",
                         new QualifiedNamePeerDuplicateGovernanceActionProvider(),
                         ResourceUse.IMPROVE_METADATA,
                         DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                         ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Correct the governance zones and ownership held in Anchors classifications.
     */
    ANCHORS_ZONE_RESYNCHRONIZER("b0ac511c-ac37-41df-9c3d-5572ce1b4de7",
                                "anchors-zone-resynchronizer-governance-action-service",
                                "Anchors Zone Resynchronizer Governance Action Service",
                                new AnchorsZoneResynchronizerGovernanceActionProvider(),
                                ResourceUse.IMPROVE_METADATA,
                                DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                                ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Verify annotations in a Survey Report.
     */
    EVALUATE_ANNOTATIONS("16026ffb-2147-42c5-9dbd-362ff7aa58af",
                         "evaluate-annotations-governance-action-service",
                         "Verify annotations in a Survey Report",
                         new EvaluateAnnotationsGovernanceActionProvider(),
                         ResourceUse.IMPROVE_METADATA,
                         DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                         ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Print a Survey Report as a markdown document.
     */
    PRINT_SURVEY_REPORT("fac65c1a-ef30-4995-b962-28fc070f40f8",
                         "print-survey-report-governance-action-service",
                         "Print a Survey Report as a markdown document",
                         new SurveyReportProvider(),
                         ResourceUse.INFORM_STEWARD,
                         DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                         ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Create an incident report from a template.
     */
    INCIDENT_REPORTER("cfe3234b-2d38-4a80-8427-fc48c8bec4cb",
                      "incident-reporter-governance-action-service",
                      "Report an Incident Governance Action Service",
                      new IncidentReporterGovernanceActionProvider(),
                      ResourceUse.INFORM_STEWARD,
                      DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                      ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Write an Audit Log Message
     */
    WRITE_AUDIT_LOG("6898b138-9ab0-4465-9ee8-ed9607dcc4f8",
                    "write-audit-log-governance-action-service",
                    "Write an Audit Log Message",
                    new WriteAuditLogMessageGovernanceActionProvider(),
                    ResourceUse.INFORM_STEWARD,
                    DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                    ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Create a to do for a steward from a template.
     */
    STEWARD_INFORMER("a09e529c-103a-4ad5-ba6c-84180275ce6f",
                     "steward-informer-governance-action-service",
                     "Inform a Steward Governance Action Service",
                     new StewardInformerGovernanceActionProvider(),
                     ResourceUse.INFORM_STEWARD,
                     DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                     ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Detect the day of the week
     */
    DAY_OF_WEEK("a4837c75-aa3f-49c6-a903-ef0da0017546",
                "get-day-of-week-governance-action-service",
                "Detect the day of the week",
                new DaysOfWeekGovernanceActionProvider(),
                ResourceUse.CHOOSE_PATH,
                DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                ContentPackDefinition.CORE_CONTENT_PACK),


    /**
     * Verify an Asset Governance Action Service
     */
    VERIFY_ASSET("9c5b74a0-148b-4623-9c50-8a2f6072bb0a",
                 "verify-asset-governance-action-service",
                 "Verify an Asset Governance Action Service",
                 new VerifyAssetGovernanceActionProvider(),
                 ResourceUse.IMPROVE_METADATA,
                 DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                 ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Check that the action targets are of an acceptable type.
     */
    TYPE_DETECTOR("68d75125-d2e7-4ebe-ba92-f6c85706abf5",
                  "type-detector-governance-action-service",
                  "Detect the Type of an Element Governance Action Service",
                  new TypeDetectorGovernanceActionProvider(),
                  ResourceUse.CHOOSE_PATH,
                  DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                  ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Work out whether derived content can be produced again from its inputs.
     */
    REGENERABILITY_ASSESSOR("f0677309-48f2-4be9-93ef-84b9baec04bf",
                            "regenerability-assessor-governance-action-service",
                            "Assess Regenerability Governance Action Service",
                            new RegenerabilityAssessorGovernanceActionProvider(),
                            ResourceUse.IMPROVE_METADATA,
                            DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                            ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Record a steward's decision about a resource that the files monitor has reported as missing.
     */
    MISSING_RESOURCE_RESOLVER("8584c66d-0081-4768-b0b9-85b9d5d5d545",
                              "missing-resource-resolver-governance-action-service",
                              "Resolve a Missing Resource Governance Action Service",
                              new MissingResourceResolverGovernanceActionProvider(),
                              ResourceUse.IMPROVE_METADATA,
                              DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                              ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Record a decision about the action targets.
     */
    DECISION_RECORDER("9168ac1f-0de6-4d5c-bfed-8fc6efeb8462",
                      "decision-recorder-governance-action-service",
                      "Record a Decision Governance Action Service",
                      new DecisionRecorderGovernanceActionProvider(),
                      ResourceUse.IMPROVE_METADATA,
                      DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                      ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Check an asset against its Bitol data contract.
     */
    ODCS_CONTRACT_EVALUATOR("8a7b428d-1a3b-47af-bbb1-493466e77b25",
                            "odcs-contract-evaluator-governance-action-service",
                            "ODCS Contract Evaluator Governance Action Service",
                            new ODCSContractEvaluatorGovernanceActionProvider(),
                            ResourceUse.VALIDATE_RESOURCE,
                            DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                            ContentPackDefinition.BITOL_CONTENT_PACK),

    /**
     * Output the type of the action target as a guard.
     */
    TYPE_CASTER("f230fdfa-d909-42b1-847c-0eb737866c76",
                "type-caster-governance-action-service",
                "Cast the Type of an Element Governance Action Service",
                new TypeCasterGovernanceActionProvider(),
                ResourceUse.CHOOSE_PATH,
                DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Discovers columns within a CSV File.
     */
    CSV_FILE_SURVEY("e8edf32a-ec39-437a-8deb-1e32355fea38",
                    "csv-file-survey-service",
                    "CSV File Survey Service",
                    new CSVSurveyServiceProvider(),
                    ResourceUse.SURVEY_RESOURCE,
                    DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                    ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Discovers the columns within a Parquet File, how they are stored and the range of values in them.
     */
    PARQUET_FILE_SURVEY("ef947e82-a6e2-4e22-8fc8-2f381c322d0b",
                        "parquet-file-survey-service",
                        "Parquet File Survey Service",
                        new ParquetSurveyServiceProvider(),
                        ResourceUse.SURVEY_RESOURCE,
                        DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                        ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Discovers the name, extension, file type and other characteristics of a file.
     */
    DATA_FILE_SURVEY("8e27e53b-a827-487e-b444-719545c93be5",
                     "data-file-survey-service",
                     "Data File Survey Service",
                     new FileSurveyServiceProvider(),
                     ResourceUse.SURVEY_RESOURCE,
                     DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                     ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Discovers the types of files located within a file system directory (and its sub-directories).
     */
    FOLDER_SURVEY("0f89211c-15bf-4c69-9d29-0dac3be1fa8b",
                  "folder-survey-service",
                  "Folder (directory) Survey Service",
                  new FolderSurveyServiceProvider(),
                  ResourceUse.SURVEY_RESOURCE,
                  DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                  ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Apache Atlas Survey Service
     */
    APACHE_ATLAS_SURVEY("ff973b80-d7aa-4c07-a318-be848d4d0b91",
                        "apache-atlas-survey-service",
                        "Apache Atlas Survey Service",
                        new SurveyApacheAtlasProvider(),
                        ResourceUse.SURVEY_RESOURCE,
                        DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                        ContentPackDefinition.APACHE_ATLAS_CONTENT_PACK),

    /**
     * OSS Unity Catalog Server Survey Service
     */
    UC_SERVER_SURVEY("8285b149-5419-4cee-94d2-12eae983c605",
                     "oss-unity-catalog-server-survey-service",
                     "OSS Unity Catalog Server Survey Service",
                     new OSSUnityCatalogServerSurveyProvider(),
                     ResourceUse.SURVEY_RESOURCE,
                     DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                     ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK),

    /**
     * OSS Unity Catalog Inside Catalog Survey Service
     */
    UC_CATALOG_SURVEY("6f15ffd6-1cbb-4764-a868-7186a92f4b3e",
                      "oss-unity-catalog-inside-catalog-survey-service",
                      "OSS Unity Catalog Inside Catalog Survey Service",
                      new OSSUnityCatalogInsideCatalogSurveyProvider(),
                      ResourceUse.SURVEY_RESOURCE,
                      DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                      ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK),

    /**
     * OSS Unity Catalog Inside Schema Survey Service
     */
    UC_SCHEMA_SURVEY("4227dd15-272e-4be9-8918-33df80d5c271",
                     "oss-unity-catalog-inside-schema-survey-service",
                     "OSS Unity Catalog Inside Schema Survey Service",
                     new OSSUnityCatalogInsideSchemaSurveyProvider(),
                     ResourceUse.SURVEY_RESOURCE,
                     DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                     ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK),

    /**
     * Discovers the types of files located within a Unity Catalog Volume system directory (and its sub-directories).
     */
    UC_VOLUME_SURVEY("a73554b3-c661-4065-a15e-a31f54d0f1a9",
                     "oss-unity-catalog-volume-survey-service",
                     "Unity Catalog Volume Folder (directory) Survey Service",
                     new OSSUnityCatalogInsideVolumeSurveyProvider(),
                     ResourceUse.SURVEY_RESOURCE,
                     DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                     ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK),

    /**
     * Creates unity catalog elements in the appropriate metadata collection so that they are provisioned into Unity Catalog (UC).
     */
    PROVISION_UC("73ed7824-2bd6-4f7c-922d-d4e3bb985502",
                 "provision-unity-catalog",
                 "Provision Unity Catalog Resources",
                 new ProvisionUnityCatalogGovernanceActionProvider(),
                 ResourceUse.PROVISION_RESOURCE,
                 DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                 ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK),

    /**
     * PostgreSQL Server Survey Service
     */
    POSTGRES_SERVER_SURVEY("7ca400d7-ff64-42b0-981e-2a5422818cfc",
                           "postgres-server-survey-service",
                           "PostgreSQL Server Survey Service",
                           new PostgresServerSurveyActionProvider(),
                           ResourceUse.SURVEY_RESOURCE,
                           DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                           ContentPackDefinition.POSTGRES_CONTENT_PACK),

    /**
     * PostgreSQL Database Survey Service
     */
    POSTGRES_DATABASE_SURVEY("08542267-97ec-4bdb-a15a-f5045af758e0",
                             "postgres-database-survey-service",
                             "PostgreSQL Database Survey Service",
                             new PostgresDatabaseSurveyActionProvider(),
                             ResourceUse.SURVEY_RESOURCE,
                             DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                             ContentPackDefinition.POSTGRES_CONTENT_PACK),


    /**
     * Microsoft SQL Server Survey Service
     */
    MSSQL_SERVER_SURVEY("8434da81-fec6-4cf1-87b1-a50de0d5a634",
                        "mssql-server-survey-service",
                        "Microsoft SQL Server Survey Service",
                        new MSSQLServerSurveyActionProvider(),
                        ResourceUse.SURVEY_RESOURCE,
                        DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                        ContentPackDefinition.MSSQL_CONTENT_PACK),

    /**
     * Microsoft SQL Server Database Survey Service
     */
    MSSQL_DATABASE_SURVEY("e06490fc-590c-4b47-96e1-413dca1e2f2a",
                          "mssql-database-survey-service",
                          "Microsoft SQL Server Database Survey Service",
                          new MSSQLDatabaseSurveyActionProvider(),
                          ResourceUse.SURVEY_RESOURCE,
                          DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                          ContentPackDefinition.MSSQL_CONTENT_PACK),


    /**
     * Oracle Database Server Survey Service
     */
    ORACLE_SERVER_SURVEY("ac28e9cc-2861-4a14-a988-db2391668d95",
                         "oracle-server-survey-service",
                         "Oracle Database Server Survey Service",
                         new OracleServerSurveyActionProvider(),
                         ResourceUse.SURVEY_RESOURCE,
                         DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                         ContentPackDefinition.ORACLE_CONTENT_PACK),

    /**
     * Oracle Pluggable Database Survey Service
     */
    ORACLE_DATABASE_SURVEY("7ef66429-02a7-444c-8da2-6e1a17c98b69",
                           "oracle-database-survey-service",
                           "Oracle Pluggable Database Survey Service",
                           new OracleDatabaseSurveyActionProvider(),
                           ResourceUse.SURVEY_RESOURCE,
                           DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                           ContentPackDefinition.ORACLE_CONTENT_PACK),


    /**
     * Db2 for Linux, UNIX and Windows Server Survey Service
     */
    DB2LUW_SERVER_SURVEY("2e88b091-cf61-4fd2-9daf-90847f82bc7e",
                         "db2luw-server-survey-service",
                         "Db2 for Linux, UNIX and Windows Server Survey Service",
                         new DB2LUWServerSurveyActionProvider(),
                         ResourceUse.SURVEY_RESOURCE,
                         DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                         ContentPackDefinition.DB2LUW_CONTENT_PACK),

    /**
     * Db2 for Linux, UNIX and Windows Database Survey Service
     */
    DB2LUW_DATABASE_SURVEY("6f43d06e-3c06-4f22-b09f-95203c248a10",
                           "db2luw-database-survey-service",
                           "Db2 for Linux, UNIX and Windows Database Survey Service",
                           new DB2LUWDatabaseSurveyActionProvider(),
                           ResourceUse.SURVEY_RESOURCE,
                           DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                           ContentPackDefinition.DB2LUW_CONTENT_PACK),


    /**
     * DuckDB Database Survey Service
     */
    DUCKDB_DATABASE_SURVEY("8b9d31b8-73a5-42a8-9b44-4b2e3545547d",
                           "duckdb-database-survey-service",
                           "DuckDB Database Survey Service",
                           new DuckDBDatabaseSurveyActionProvider(),
                           ResourceUse.SURVEY_RESOURCE,
                           DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                           ContentPackDefinition.DUCKDB_CONTENT_PACK),


    /**
     * Apache Kafka Server Survey Service
     */
    KAFKA_SERVER_SURVEY("540c7db1-20ce-4c4c-a98c-de3e41390c1e",
                        "kafka-server-survey-service",
                        "Apache Kafka Server Survey Service",
                        new SurveyApacheKafkaServerProvider(),
                        ResourceUse.SURVEY_RESOURCE,
                        DeployedImplementationType.SURVEY_ACTION_SERVICE_CONNECTOR,
                        ContentPackDefinition.APACHE_KAFKA_CONTENT_PACK),


    /**
     * Create Asset Governance Service
     */
    CREATE_ASSET("e971749f-4b0e-4c46-b4dd-ca0cf8df3900",
                 "create-asset-governance-service",
                 "Create Asset Governance Service",
                 new CreateAssetGovernanceActionProvider(),
                 ResourceUse.CATALOG_RESOURCE,
                 DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                 ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Delete Asset Governance Service
     */
    DELETE_ASSET("bb47c767-afd7-41c5-96e8-b237b2278821",
                 "delete-asset-governance-service",
                 "Delete Asset Governance Service",
                 new DeleteAssetGovernanceActionProvider(),
                 ResourceUse.UNCATALOG_RESOURCE,
                 DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                 ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Catalog Target Asset Governance Service
     */
    CATALOG_TARGET_ASSET("96a01919-a361-404d-bcb7-3855fbbc8cd5",
                         "add-catalog-target-to-asset-governance-service",
                         "Add Catalog Target to Asset Governance Service",
                         new CatalogTargetAssetGovernanceActionProvider(),
                         ResourceUse.CATALOG_RESOURCE,
                         DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                         ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * Create Open Metadata Digital Product Subscription Governance Action Service
     */
    CREATE_SUBSCRIPTION("a7ea66bf-c77e-44d5-af3a-087c6e179321",
                         "create-subscription-governance-service",
                         "Create Open Metadata Digital Product Subscription Governance Action Service",
                         new CreateSubscriptionGovernanceActionProvider(),
                         ResourceUse.CREATE_SUBSCRIPTION,
                         DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                         ContentPackDefinition.PRODUCTS_CONTENT_PACK),

    /**
     * Cance Open Metadata Digital Product Subscription Governance Action Service
     */
    CANCEL_SUBSCRIPTION("2663ca74-a3cb-4ad8-9043-4c35a9f5ba47",
                        "cancel-subscription-governance-service",
                        "Cancel Open Metadata Digital Product Subscription Governance Action Service",
                        new CancelSubscriptionGovernanceActionProvider(),
                        ResourceUse.CANCEL_SUBSCRIPTION,
                        DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                        ContentPackDefinition.PRODUCTS_CONTENT_PACK),

    /**
     * Wedgwood Open Metadata Digital Product Provisioning Pipeline Governance Action Service
     */
    SUBSCRIPTION_PROVISIONER("2efbd7d9-402e-44af-953b-65b27c18f492",
                             "wedgwood-subscription-provisioning-governance-action-service",
                             "Wedgwood Open Metadata Digital Product Provisioning Pipeline Governance Action Service",
                             new WedgwoodProvisionSubscriptionGovernanceActionProvider(),
                             ResourceUse.PROVISION_RESOURCE,
                             DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                             ContentPackDefinition.PRODUCTS_CONTENT_PACK),

    /**
     * Lovelace Zone Membership Profiler Governance Action Service
     */
    BUILD_ZONE_MEMBERSHIP_PROFILE("d16b5da8-3a76-499c-9cb0-c7184dd2dfb3",
                       "zone-membership-profile-governance-service",
                       "Lovelace Zone Membership Profiler Governance Action Service",
                       new LovelaceZoneMembershipProfilerServiceProvider(),
                       ResourceUse.GENERATE_INSIGHT,
                       DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                       ContentPackDefinition.ORGANIZATION_INSIGHT_CONTENT_PACK),


    /**
     * Lovelace Popularity Profiler Governance Action Service
     */
    BUILD_MEMBER_POPULARITY_PROFILE("dc22cf5b-1ac2-4ad1-9f27-b5d206e94724",
                                    "member-popularity-profile-governance-service",
                                    "Lovelace Popularity Profiler Governance Action Service",
                                    new LovelacePopularityProfilerServiceProvider(),
                                    ResourceUse.GENERATE_INSIGHT,
                                    DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                                    ContentPackDefinition.CORE_CONTENT_PACK),


    /**
     * Lovelace OpenLineage Run Profiler Governance Action Service
     */
    OPEN_LINEAGE_RUN_PROFILER("6b664a08-6045-4381-8a1e-fc2c36c913e9",
                              "open-lineage-run-profiler-governance-service",
                              "Lovelace OpenLineage Run Profiler Governance Action Service",
                              new LovelaceOpenLineageRunProfilerServiceProvider(),
                              ResourceUse.GENERATE_INSIGHT,
                              DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                              ContentPackDefinition.OPEN_LINEAGE_CONTENT_PACK),

    /**
     * Lovelace OpenLineage Data Scope Governance Action Service
     */
    OPEN_LINEAGE_DATA_SCOPE("0980a97e-d1d2-4e2f-bab9-84f9b5ab6e9a",
                            "open-lineage-data-scope-governance-service",
                            "Lovelace OpenLineage Data Scope Governance Action Service",
                            new LovelaceOpenLineageDataScopeServiceProvider(),
                            ResourceUse.GENERATE_INSIGHT,
                            DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                            ContentPackDefinition.OPEN_LINEAGE_CONTENT_PACK),

    /**
     * Lovelace OpenLineage Data Quality Summary Governance Action Service
     */
    OPEN_LINEAGE_DATA_QUALITY_SUMMARY("6f981877-25ca-47ec-9646-a98feff4f404",
                                      "open-lineage-data-quality-summary-governance-service",
                                      "Lovelace OpenLineage Data Quality Summary Governance Action Service",
                                      new LovelaceOpenLineageDataQualitySummaryServiceProvider(),
                                      ResourceUse.GENERATE_INSIGHT,
                                      DeployedImplementationType.GOVERNANCE_ACTION_SERVICE_CONNECTOR,
                                      ContentPackDefinition.OPEN_LINEAGE_CONTENT_PACK),

    ;

    private final String                               guid;
    private final String                               name;
    private final String                               displayName;
    private final GovernanceServiceProviderBase        connectorProvider;
    private final ResourceUse                          resourceUse;
    private final DeployedImplementationTypeDefinition deployedImplementationType;
    private final ContentPackDefinition                contentPackDefinition;


    GovernanceServiceDefinition(String                               guid,
                                String                               name,
                                String                               displayName,
                                GovernanceServiceProviderBase        connectorProvider,
                                ResourceUse                          resourceUse,
                                DeployedImplementationTypeDefinition deployedImplementationType,
                                ContentPackDefinition                contentPackDefinition)
    {
        this.guid                       = guid;
        this.name                       = name;
        this.displayName                = displayName;
        this.connectorProvider          = connectorProvider;
        this.resourceUse                = resourceUse;
        this.deployedImplementationType = deployedImplementationType;
        this.contentPackDefinition      = contentPackDefinition;
    }


    /**
     * Return the unique identifier of the governance service.
     *
     * @return string
     */
    public String getGUID()
    {
        return guid;
    }


    /**
     * Return the unique name of the governance service.
     *
     * @return string
     */
    public String getName()
    {
        return name;
    }


    /**
     * Return the display name of the governance service.
     *
     * @return string
     */
    public String getDisplayName()
    {
        return displayName;
    }


    /**
     * Return the description of the governance service.
     *
     * @return string
     */
    public String getDescription()
    {
        return connectorProvider.getConnectorType().getDescription();
    }


    /**
     * Return the name of the governance service provider implementation class.
     *
     * @return string
     */
    public String getConnectorProviderClassName()
    {
        return connectorProvider.getClass().getName();
    }


    /**
     * Return the deployed implementation type for the service.
     *
     * @return DeployedImplementationType enum
     */
    public String getDeployedImplementationType()
    {
        return deployedImplementationType.getDeployedImplementationType();
    }


    /**
     * Return the deployed implementation type for the service.
     *
     * @return DeployedImplementationType enum
     */
    public String getOpenMetadataTypeName()
    {
        return deployedImplementationType.getAssociatedTypeName();
    }


    /**
     * Create a governance action description from the governance service's provider.
     *
     * @return governance action description
     */
    public GovernanceActionDescription getGovernanceActionDescription()
    {
        GovernanceActionDescription governanceActionDescription = new GovernanceActionDescription();

        governanceActionDescription.governanceServiceGUID        = guid;
        governanceActionDescription.resourceUse                  = resourceUse;
        governanceActionDescription.supportedTechnologies        = connectorProvider.getSupportedTechnologyTypes();
        governanceActionDescription.supportedRequestTypes        = connectorProvider.getSupportedRequestTypes();
        governanceActionDescription.supportedRequestParameters   = connectorProvider.getSupportedRequestParameters();
        governanceActionDescription.supportedActionTargets       = connectorProvider.getSupportedActionTargetTypes();
        governanceActionDescription.producedRequestParameters    = connectorProvider.getProducedRequestParameters();
        governanceActionDescription.producedActionTargets        = connectorProvider.getProducedActionTargetTypes();
        governanceActionDescription.producedGuards               = connectorProvider.getProducedGuards();

        if (connectorProvider instanceof SurveyActionServiceProvider surveyActionServiceProvider)
        {
            governanceActionDescription.supportedAnalysisSteps = surveyActionServiceProvider.getSupportedAnalysisSteps();
            governanceActionDescription.supportedAnnotationTypes = surveyActionServiceProvider.getProducedAnnotationTypes();
        }

        governanceActionDescription.governanceServiceDescription = this.getDescription();

        return governanceActionDescription;
    }


    /**
     * Get identifier of content pack where this template should be located.
     *
     * @return content pack definition
     */
    public ContentPackDefinition getContentPackDefinition()
    {
        return contentPackDefinition;
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "GovernanceServiceDefinition{" + "name='" + name + '\'' + "}";
    }
}
