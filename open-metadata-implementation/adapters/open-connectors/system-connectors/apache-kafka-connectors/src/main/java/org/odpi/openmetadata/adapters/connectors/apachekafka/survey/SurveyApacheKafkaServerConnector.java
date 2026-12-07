/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.apachekafka.survey;


import org.odpi.openmetadata.adapters.connectors.controls.KafkaDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.apachekafka.resource.ApacheKafkaAdminConnector;
import org.odpi.openmetadata.adapters.connectors.apachekafka.survey.controls.KafkaAnnotationType;
import org.odpi.openmetadata.adapters.connectors.apachekafka.survey.ffdc.KafkaSurveyErrorCode;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceProfileAnnotationProperties;
import org.odpi.openmetadata.frameworks.opensurvey.AnnotationStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnalysisStep;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceProfileLogAnnotationProperties;

import java.util.ArrayList;
import java.util.Map;
import java.util.Set;

/**
 * This connector builds a profile of the types and instances in an Apache Kafka server.
 */
public class SurveyApacheKafkaServerConnector extends SurveyActionServiceConnector
{
    /**
     * Indicates that the discovery service is completely configured and can begin processing.
     * This is where the function of the discovery service is implemented.
     * This is a standard method from the Open Connector Framework (OCF) so
     * be sure to call super.start() in your version.
     *
     * @throws ConnectorCheckedException a problem within the discovery service.
     * @throws UserNotAuthorizedException the service was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        super.start();

        final String methodName = "start";

        try
        {
            connector = super.performCheckAssetAnalysisStep(ApacheKafkaAdminConnector.class,
                                                            KafkaDeployedImplementationType.APACHE_KAFKA_SERVER.getAssociatedTypeName());

            if (super.isFinalAnalysisStep())
            {
                return;
            }

            ApacheKafkaAdminConnector kafkaConnector = (ApacheKafkaAdminConnector) connector;

            AnnotationStore   annotationStore   = surveyContext.getAnnotationStore();

            annotationStore.setAnalysisStep(AnalysisStep.PROFILING_ASSOCIATED_RESOURCES.getName());

            Set<String>                         topicNames                = kafkaConnector.getTopicList();
            ResourceProfileAnnotationProperties resourceProfileAnnotation = new ResourceProfileAnnotationProperties();

            /*
             * The annotations describe the Kafka server itself, so its qualified name is their annotationSubject.
             */
            String serverName = surveyContext.getAssetStore().getQualifiedName();

            super.setUpAnnotation(resourceProfileAnnotation, KafkaAnnotationType.TOPIC_LIST);
            resourceProfileAnnotation.setAnnotationSubject(serverName);

            resourceProfileAnnotation.setValueList(new ArrayList<>(topicNames));

            annotationStore.addAnnotation(resourceProfileAnnotation, surveyContext.getAssetGUID());

            /*
             * Stopping here records the list of topics without writing the topic inventory.
             */
            if (super.isFinalAnalysisStep())
            {
                return;
            }

            annotationStore.setAnalysisStep(AnalysisStep.PRODUCE_INVENTORY.getName());

            ResourceProfileLogAnnotationProperties inventoryAnnotation = super.writeNameListInventory(KafkaAnnotationType.TOPIC_INVENTORY,
                                                                                                      "topicList",
                                                                                                      new ArrayList<>(topicNames),
                                                                                                      annotationStore.getSurveyReportGUID());

            inventoryAnnotation.setAnnotationSubject(serverName);

            annotationStore.addAnnotation(inventoryAnnotation, surveyContext.getAssetGUID());
        }
        catch (ConnectorCheckedException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            throw new ConnectorCheckedException(KafkaSurveyErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(surveyActionServiceName,
                                                                                                               error.getClass().getName(),
                                                                                                               methodName,
                                                                                                               error.getMessage()),
                                                this.getClass().getName(),
                                                methodName);
        }
    }


    /**
     * Add a map of metrics to the consolidated metrics.
     *
     * @param namedMetrics raw metrics map
     * @param metricNamePrefix name of the group of metrics
     * @param consolidatedMetrics consolidated metrics map
     */
    private void addMapMetrics(Map<String, Integer> namedMetrics,
                               String               metricNamePrefix,
                               Map<String, String>  consolidatedMetrics)
    {
        int elementCount = 0;

        for (String elementName : namedMetrics.keySet())
        {
            elementCount ++;
            consolidatedMetrics.put(metricNamePrefix + ": " + elementName, Integer.toString(namedMetrics.get(elementName)));
        }

        consolidatedMetrics.put(metricNamePrefix, Integer.toString(elementCount));
    }
}
