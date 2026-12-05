/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfile;

import org.odpi.openmetadata.adapters.connectors.datastore.basicfile.BasicFileStore;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.FormatExtractionRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format.FormatAnnotationBuilder;
import org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format.FormatExtractors;
import org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format.FormatMetadata;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyFileAnnotationType;
import org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.FileStatsExtractor;
import org.odpi.openmetadata.adapters.connectors.surveyaction.seal.SealProcessor;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.RequestForActionTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.AnnotationStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnalysisStep;

import java.io.File;


/**
 * FileSurveyService is a survey action service implementation for extracting properties about a file.
 */
public class FileSurveyService extends SurveyActionServiceConnector
{
    /**
     * Indicates that the survey action service is completely configured and can begin processing.
     *
     * @throws ConnectorCheckedException a problem within the discovery service.
     * @throws UserNotAuthorizedException the service was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        final String  methodName = "start";

        super.start();

        try
        {
            AnnotationStore          annotationStore   = surveyContext.getAnnotationStore();

            /*
             * The asset should have a special connector for files.  If the connector is wrong,
             * the cast will fail.
             */
            connector = performCheckAssetAnalysisStep(BasicFileStore.class, OpenMetadataType.DATA_FILE.typeName);

            if (super.isFinalAnalysisStep())
            {
                return;
            }

            BasicFileStore assetConnector = (BasicFileStore)connector;

            File file = assetConnector.getFile();

            annotationStore.setAnalysisStep(AnalysisStep.MEASURE_RESOURCE.getName());

            FileStatsExtractor fileStatsExtractor = new FileStatsExtractor(file,
                                                                           surveyContext.getFileClassifier(null, null, null),
                                                                           this);

            AnnotationProperties measurementAnnotation = fileStatsExtractor.getAnnotation();

            if (measurementAnnotation != null)
            {
                annotationStore.addAnnotation(measurementAnnotation, surveyContext.getAssetGUID());
            }

            /*
             * If the file is a manifest, or is in a scientific format that describes itself, report what it says.
             */
            if (FormatExtractionRequestParameter.isExtractionRequested(surveyContext.getRequestParameters()))
            {
                FormatMetadata formatMetadata = FormatExtractors.extract(file, FormatExtractionRequestParameter.getByteBudget(surveyContext.getRequestParameters()));

                for (AnnotationProperties formatAnnotation : FormatAnnotationBuilder.getAnnotations(this,
                                                                                                    formatMetadata,
                                                                                                    file.getName(),
                                                                                                    null,
                                                                                                    null,
                                                                                                    SurveyFileAnnotationType.FORMAT_METADATA,
                                                                                                    SurveyFileAnnotationType.DECLARED_SCHEMA))
                {
                    annotationStore.addAnnotation(formatAnnotation, surveyContext.getAssetGUID());
                }
            }

            /*
             * Seal the file if that is asked for.  If it is sealed, compare it with its manifest.  A seal that
             * is not intact is an integrity finding.
             */
            OpenMetadataRootElement assetElement = surveyContext.getAssetStore().getAssetProperties();
            String                  pathName     = SealProcessor.getPathName(assetElement);

            if ((pathName == null) || (pathName.isBlank()))
            {
                pathName = file.getCanonicalPath();
            }

            SealProcessor sealProcessor = new SealProcessor(this,
                                                            surveyContext,
                                                            auditLog,
                                                            surveyActionServiceName,
                                                            SurveyFileAnnotationType.SEAL_VERIFICATION,
                                                            SurveyFileAnnotationType.BROKEN_SEAL);

            sealProcessor.process(assetElement, file, pathName, false);

            for (SealProcessor.SealAnnotation sealAnnotation : sealProcessor.getProfileAnnotations())
            {
                annotationStore.addAnnotation(sealAnnotation.annotationProperties(), sealAnnotation.sealedElementGUID());
            }

            if (sealProcessor.getActionAnnotations().isEmpty() || super.isFinalAnalysisStep())
            {
                return;
            }

            annotationStore.setAnalysisStep(AnalysisStep.PRODUCE_ACTIONS.getName());

            for (SealProcessor.SealAnnotation sealAnnotation : sealProcessor.getActionAnnotations())
            {
                String annotationGUID = annotationStore.addAnnotation(sealAnnotation.annotationProperties(), sealAnnotation.sealedElementGUID());

                RequestForActionTargetProperties requestForActionTargetProperties = new RequestForActionTargetProperties();

                requestForActionTargetProperties.setActionTargetName(sealAnnotation.actionTargetName());

                annotationStore.linkRequestForActionTarget(annotationGUID,
                                                           sealAnnotation.sealedElementGUID(),
                                                           requestForActionTargetProperties);
            }
        }
        catch (ConnectorCheckedException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            super.handleUnexpectedException(methodName, error);
        }
    }


    /**
     * Free up any resources held since the connector is no longer needed.
     *
     * @throws ConnectorCheckedException the connector detected a problem.
     */
    @Override
    public void disconnect() throws ConnectorCheckedException
    {
        if (connector != null)
        {
            connector.disconnect();
        }

        super.disconnect();
    }
}
