/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.filesfvt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.contentpacks.core.DataAssetTemplateDefinition;
import org.odpi.openmetadata.contentpacks.core.RequestTypeDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.controls.RequestParameter;
import org.odpi.openmetadata.frameworks.opengovernance.properties.EngineActionElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.UpdateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.AnnotationStore;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * NamedConnectionSurveyFVT surveys a file whose asset has two connections: one that works and one whose connector
 * does not exist.  Whether the survey completes therefore shows which connection it used.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class NamedConnectionSurveyFVT
{
    private static final String WORKING = "working";
    private static final String BROKEN  = "broken";

    /*
     * A random choice between the two connections would have to be right every time to go unnoticed.
     */
    private static final int ATTEMPTS = 4;

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private String lastEngineActionGUID  = null;
    private String lastCompletionMessage = null;


    /**
     * The survey uses the connection named on its action target, unless the request parameter names another.
     *
     * @throws Exception the test failed
     */
    @Test
    void surveyUsesTheNamedConnection() throws Exception
    {
        File              file              = new File(FilesFvtTestSupport.folderUnderTest("template"), "notes.txt");
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext(DeleteMethod.PURGE).getOpenMetadataStore();
        String            fileAssetGUID     = null;
        String            connectorTypeGUID = null;
        String            connectionGUID    = null;

        try
        {
            TemplateOptions templateOptions = new TemplateOptions();

            templateOptions.setIsOwnAnchor(true);

            fileAssetGUID = openMetadataStore.createMetadataElementFromTemplate(null,
                                                                                templateOptions,
                                                                                DataAssetTemplateDefinition.DATA_FILE_TEMPLATE.getTemplateGUID(),
                                                                                null,
                                                                                null,
                                                                                FilesFvtTestSupport.fileTemplatePlaceholders(file),
                                                                                null);

            /*
             * Name the connection that came from the template ...
             */
            RelatedMetadataElementList connections = openMetadataStore.getRelatedMetadataElements(fileAssetGUID,
                                                                                                   1,
                                                                                                   OpenMetadataType.RESOURCE_CONNECTION_RELATIONSHIP.typeName,
                                                                                                   0,
                                                                                                   0);

            assertNotNull(connections.getElementList(), "The file asset has no connection");
            assertEquals(1, connections.getElementList().size(), "The file asset should start with one connection");

            RelatedMetadataElement workingConnection = connections.getElementList().get(0);
            UpdateOptions          updateOptions     = new UpdateOptions();

            updateOptions.setMergeUpdate(true);

            openMetadataStore.updateRelatedElementsInStore(workingConnection.getRelationshipGUID(), updateOptions, connectionName(WORKING));

            /*
             * ... and add one that cannot be opened.
             */
            ElementProperties connectorTypeProperties = propertyHelper.addStringProperty(qualifiedName("ConnectorType"),
                                                                                         OpenMetadataProperty.CONNECTOR_PROVIDER_CLASS_NAME.name,
                                                                                         "org.odpi.openmetadata.filesfvt.NoSuchConnectorProvider");

            connectorTypeGUID = openMetadataStore.createMetadataElementInStore(OpenMetadataType.CONNECTOR_TYPE.typeName, new NewElementProperties(connectorTypeProperties));
            connectionGUID    = openMetadataStore.createMetadataElementInStore(OpenMetadataType.CONNECTION.typeName, new NewElementProperties(qualifiedName("Connection")));

            openMetadataStore.createRelatedElementsInStore(OpenMetadataType.CONNECTION_CONNECTOR_TYPE_RELATIONSHIP.typeName, connectionGUID, connectorTypeGUID, null, null, null);
            openMetadataStore.createRelatedElementsInStore(OpenMetadataType.RESOURCE_CONNECTION_RELATIONSHIP.typeName, fileAssetGUID, connectionGUID, null, null, connectionName(BROKEN));

            for (int i = 0; i < ATTEMPTS; i++)
            {
                assertEquals(ActivityStatus.COMPLETED, survey(fileAssetGUID, WORKING, null), "The action target's connection was not used");
                assertEquals(ActivityStatus.COMPLETED, survey(fileAssetGUID, BROKEN, WORKING), "The request parameter did not override the action target");
            }

            assertEquals(ActivityStatus.FAILED, survey(fileAssetGUID, BROKEN, null), "The action target's connection was not used");
            assertEquals(ActivityStatus.FAILED, survey(fileAssetGUID, WORKING, BROKEN), "The request parameter did not override the action target");

            /*
             * A name that does not match only stops the survey if it is strict.  Naming the broken connection on the
             * action target would fail anyway, so the strict failures are checked by their message.
             */
            assertEquals(ActivityStatus.COMPLETED, survey(fileAssetGUID, WORKING, null, true), "A strict survey did not use the matching connection");

            assertConnectionIsReported(openMetadataStore, lastEngineActionGUID, workingConnection);

            for (String[] names : new String[][]{{"unknown", null}, {WORKING, "unknown"}})
            {
                assertEquals(ActivityStatus.FAILED, survey(fileAssetGUID, names[0], names[1], true), "A strict survey used a connection with a different name");
                assertTrue(lastCompletionMessage.contains("OMAG-GENERIC-HANDLERS-404-005"), "Unexpected failure: " + lastCompletionMessage);
            }
        }
        finally
        {
            for (String guid : new String[]{fileAssetGUID, connectionGUID, connectorTypeGUID})
            {
                if (guid != null)
                {
                    FilesFvtTestSupport.purgeElement(openMetadataStore, guid);
                }
            }
        }
    }


    /**
     * Survey the file.
     *
     * @param fileAssetGUID file to survey
     * @param actionTargetConnectionName connection name for the action target
     * @param requestedConnectionName value of the connectionName request parameter, or null to leave it out
     * @return how the survey ended
     * @throws Exception the survey did not finish
     */
    private ActivityStatus survey(String fileAssetGUID,
                                  String actionTargetConnectionName,
                                  String requestedConnectionName) throws Exception
    {
        return this.survey(fileAssetGUID, actionTargetConnectionName, requestedConnectionName, false);
    }


    /**
     * Survey the file.
     *
     * @param fileAssetGUID file to survey
     * @param actionTargetConnectionName connection name for the action target
     * @param requestedConnectionName value of the connectionName request parameter, or null to leave it out
     * @param strict should the survey be told to fail if the name does not match?
     * @return how the survey ended
     * @throws Exception the survey did not finish
     */
    private ActivityStatus survey(String fileAssetGUID,
                                  String actionTargetConnectionName,
                                  String requestedConnectionName,
                                  boolean strict) throws Exception
    {
        String              requestTypeName   = FilesFvtTestSupport.governanceActionTypeQualifiedName(RequestTypeDefinition.SURVEY_DATA_FILE);
        NewActionTarget     actionTarget      = FilesFvtTestSupport.newActionTarget(ActionTarget.ANY_ASSET.getName(), fileAssetGUID);
        Map<String, String> requestParameters = new HashMap<>();

        actionTarget.setConnectionName(actionTargetConnectionName);

        if (requestedConnectionName != null)
        {
            requestParameters.put(RequestParameter.CONNECTION_NAME.getName(), requestedConnectionName);
        }

        if (strict)
        {
            requestParameters.put(RequestParameter.STRICT_CONNECTION_NAME.getName(), "true");
        }

        lastEngineActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(requestTypeName, requestParameters, List.of(actionTarget));

        EngineActionElement engineAction = new EngineActionWaiter().waitForTerminalStatus(lastEngineActionGUID, requestTypeName);

        lastCompletionMessage = String.valueOf(engineAction.getCompletionMessage());

        return engineAction.getActionStatus();
    }


    /**
     * The survey report identifies the connection that the survey used.
     *
     * @param openMetadataStore open metadata store
     * @param engineActionGUID engine action that ran the survey
     * @param connection the connection that it should have used
     * @throws Exception problem reading the report
     */
    private void assertConnectionIsReported(OpenMetadataStore      openMetadataStore,
                                            String                 engineActionGUID,
                                            RelatedMetadataElement connection) throws Exception
    {
        String surveyReportGUID = FilesFvtTestSupport.getRelatedGUID(openMetadataStore, engineActionGUID, OpenMetadataType.REPORT_ORIGINATOR_RELATIONSHIP.typeName);

        assertNotNull(surveyReportGUID, "The survey has no report");

        Map<String, String> additionalProperties = propertyHelper.getStringMapFromProperty("FVT",
                                                                                           OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                                           openMetadataStore.getMetadataElementByGUID(surveyReportGUID).getElementProperties(),
                                                                                           "assertConnectionIsReported");

        assertNotNull(additionalProperties, "The survey report does not identify the connection");
        assertEquals(connection.getElement().getElementGUID(), additionalProperties.get(AnnotationStore.CONNECTION_GUID_PROPERTY));
        assertEquals(propertyHelper.getStringProperty("FVT",
                                                      OpenMetadataProperty.QUALIFIED_NAME.name,
                                                      connection.getElement().getElementProperties(),
                                                      "assertConnectionIsReported"),
                     additionalProperties.get(AnnotationStore.CONNECTION_QUALIFIED_NAME_PROPERTY));
    }


    private ElementProperties connectionName(String connectionName)
    {
        return propertyHelper.addStringProperty(null, OpenMetadataProperty.CONNECTION_NAME.name, connectionName);
    }


    private ElementProperties qualifiedName(String typeName)
    {
        return propertyHelper.addStringProperty(null,
                                                OpenMetadataProperty.QUALIFIED_NAME.name,
                                                FilesFvtTestSupport.TEST_MARKER + "::NamedConnectionSurvey::" + typeName);
    }
}
