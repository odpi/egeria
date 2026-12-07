/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.seal;

import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.SealRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.ffdc.SurveyServiceAuditCode;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecorder;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ClassificationExplorerClient;
import org.odpi.openmetadata.frameworks.openmetadata.enums.SealStatus;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementClassification;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.SealedProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataStoreProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.RequestForActionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceMeasureAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.MeasurementState;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyContext;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnnotationType;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

/**
 * SealProcessor seals content, and verifies sealed content, on behalf of the file and folder survey services.
 * <ul>
 *     <li>Sealing reads every member of the content, writes the manifest and attaches the Sealed
 *     classification.  It happens when the sealAction request parameter is SEAL.</li>
 *     <li>Verification compares each piece of sealed content that the survey covers with its manifest, records
 *     the result in the Sealed classification, and describes it in a Seal Verification annotation.  If the
 *     seal is not intact, it adds a Broken Seal request for action.</li>
 * </ul>
 * The surveyed asset is always covered.  A folder survey also covers the sealed files, directories and compound
 * assets that are catalogued beneath the surveyed directory.
 */
public class SealProcessor
{
    /**
     * The name of the action target that links a Broken Seal request for action to the sealed element.
     */
    public static final String SEALED_ELEMENT_ACTION_TARGET = "sealedElement";

    /**
     * The most members of each kind (changed, missing, added, unreadable) that are named in an annotation.
     * All of them are counted.
     */
    static final int MAX_MEMBERS_NAMED = 100;

    private static final PropertyHelper propertyHelper = new PropertyHelper();

    private final SurveyActionServiceConnector surveyService;
    private final SurveyContext                surveyContext;
    private final AuditLog                     auditLog;
    private final String                       surveyServiceName;
    private final AnnotationType               verificationAnnotationType;
    private final AnnotationType               brokenSealAnnotationType;

    private final List<SealAnnotation> profileAnnotations = new ArrayList<>();
    private final List<SealAnnotation> actionAnnotations  = new ArrayList<>();


    /**
     * An annotation produced by the processor.
     *
     * @param annotationProperties the annotation
     * @param sealedElementGUID the element whose seal the annotation describes
     * @param actionTargetName name of the action target to link to the sealed element (null for none)
     */
    public record SealAnnotation(AnnotationProperties annotationProperties,
                                 String               sealedElementGUID,
                                 String               actionTargetName)
    {
    }


    /**
     * A piece of content that may be sealed.
     *
     * @param elementGUID unique identifier of its catalog entry
     * @param pathName its path name, as it is catalogued
     * @param localFile where it is on this machine
     * @param sealedProperties its Sealed classification (null if it is not sealed)
     */
    private record SealTarget(String           elementGUID,
                              String           pathName,
                              File             localFile,
                              SealedProperties sealedProperties)
    {
    }


    /**
     * Constructor.
     *
     * @param surveyService the survey action service
     * @param surveyContext the survey's context
     * @param auditLog destination for audit log messages
     * @param surveyServiceName name of the survey action service
     * @param verificationAnnotationType the annotation type for a Seal Verification annotation
     * @param brokenSealAnnotationType the annotation type for a Broken Seal request for action
     */
    public SealProcessor(SurveyActionServiceConnector surveyService,
                         SurveyContext                surveyContext,
                         AuditLog                     auditLog,
                         String                       surveyServiceName,
                         AnnotationType               verificationAnnotationType,
                         AnnotationType               brokenSealAnnotationType)
    {
        this.surveyService              = surveyService;
        this.surveyContext              = surveyContext;
        this.auditLog                   = auditLog;
        this.surveyServiceName          = surveyServiceName;
        this.verificationAnnotationType = verificationAnnotationType;
        this.brokenSealAnnotationType   = brokenSealAnnotationType;
    }


    /**
     * Return the Seal Verification annotations.
     *
     * @return list
     */
    public List<SealAnnotation> getProfileAnnotations()
    {
        return profileAnnotations;
    }


    /**
     * Return the Broken Seal requests for action.
     *
     * @return list
     */
    public List<SealAnnotation> getActionAnnotations()
    {
        return actionAnnotations;
    }


    /**
     * Seal the content if that is requested, and verify the sealed content that the survey covers.  A failure
     * to seal or verify one piece of content is logged and does not stop the survey.
     *
     * @param assetElement the surveyed asset
     * @param localRoot the surveyed file or directory on this machine
     * @param canonicalRootPathName the path name of the surveyed file or directory, as it is catalogued
     * @param lookBeneath also verify the sealed content catalogued beneath the surveyed directory
     * @throws UserNotAuthorizedException the survey action service has been disconnected
     */
    public void process(OpenMetadataRootElement assetElement,
                        File                    localRoot,
                        String                  canonicalRootPathName,
                        boolean                 lookBeneath) throws UserNotAuthorizedException
    {
        final String methodName = "process";

        Map<String, String>   requestParameters = surveyContext.getRequestParameters();
        SealVerificationLevel verificationLevel = SealVerificationLevel.fromRequestParameter(SealRequestParameter.SEAL_VERIFICATION.getValue(requestParameters));
        boolean               sealRequested     = SealRequestParameter.SEAL.equalsIgnoreCase(SealRequestParameter.SEAL_ACTION.getValue(requestParameters));
        Set<String>           processedGUIDs    = new HashSet<>();
        String                surveyedGUID      = assetElement.getElementHeader().getGUID();

        /*
         * Sealing comes first, so that content that is sealed by this survey is not verified again by it.
         */
        if (sealRequested)
        {
            SealTarget sealTarget = this.getSealTarget(assetElement,
                                                       localRoot,
                                                       canonicalRootPathName,
                                                       SealRequestParameter.SEAL_ELEMENT_GUID.getValue(requestParameters));

            if (sealTarget != null)
            {
                processedGUIDs.add(sealTarget.elementGUID());

                if (sealTarget.sealedProperties() == null)
                {
                    this.seal(sealTarget, requestParameters);
                }
                else
                {
                    AuditLogRecorder.logRecord(auditLog,
                                               methodName,
                                               SurveyServiceAuditCode.ALREADY_SEALED.getMessageDefinition(surveyServiceName,
                                                                                                          sealTarget.pathName(),
                                                                                                          sealTarget.elementGUID(),
                                                                                                          sealTarget.sealedProperties().getManifestReference()));

                    this.verify(sealTarget, SealVerificationLevel.FULL);
                }
            }
        }

        if (verificationLevel == SealVerificationLevel.NONE)
        {
            return;
        }

        if (! processedGUIDs.contains(surveyedGUID))
        {
            SealedProperties sealedProperties = this.getSealedProperties(assetElement);

            processedGUIDs.add(surveyedGUID);

            if (sealedProperties != null)
            {
                this.verify(new SealTarget(surveyedGUID, canonicalRootPathName, localRoot, sealedProperties), verificationLevel);
            }
        }

        if (lookBeneath)
        {
            for (OpenMetadataRootElement sealedElement : this.getSealedElements())
            {
                String sealedElementGUID = sealedElement.getElementHeader().getGUID();

                if (! processedGUIDs.contains(sealedElementGUID))
                {
                    processedGUIDs.add(sealedElementGUID);

                    String pathName  = getPathName(sealedElement);
                    File   localFile = getLocalFile(pathName, localRoot, canonicalRootPathName);

                    /*
                     * Sealed content that is somewhere else is left to the surveys of the directories it is in.
                     */
                    if (localFile != null)
                    {
                        this.verify(new SealTarget(sealedElementGUID, pathName, localFile, this.getSealedProperties(sealedElement)),
                                    verificationLevel);
                    }
                }
            }
        }
    }


    /**
     * Return the Sealed classification of an element.
     *
     * @param element element
     * @return properties or null if the element is not sealed
     */
    private SealedProperties getSealedProperties(OpenMetadataRootElement element)
    {
        ElementClassification classification = propertyHelper.getClassification(element.getElementHeader(),
                                                                                OpenMetadataType.SEALED_CLASSIFICATION.typeName);

        if ((classification != null) && (classification.getClassificationProperties() instanceof SealedProperties sealedProperties))
        {
            return sealedProperties;
        }

        return null;
    }


    /**
     * Return the path name that an element is catalogued with.
     *
     * @param element catalogued file, directory or compound asset
     * @return path name or null
     */
    public static String getPathName(OpenMetadataRootElement element)
    {
        if (element.getProperties() instanceof DataStoreProperties dataStoreProperties)
        {
            if ((dataStoreProperties.getPathName() != null) && (! dataStoreProperties.getPathName().isBlank()))
            {
                return dataStoreProperties.getPathName();
            }
        }

        if (element.getProperties() instanceof AssetProperties assetProperties)
        {
            return assetProperties.getResourceName();
        }

        return null;
    }


    /**
     * Return where catalogued content is on this machine, if it is the surveyed directory or beneath it.
     *
     * @param pathName the path name that the content is catalogued with
     * @param localRoot the surveyed directory on this machine
     * @param canonicalRootPathName the path name that the surveyed directory is catalogued with
     * @return file, or null if the content is not in the surveyed directory
     */
    static File getLocalFile(String pathName,
                             File   localRoot,
                             String canonicalRootPathName)
    {
        if ((pathName == null) || (canonicalRootPathName == null) || (localRoot == null))
        {
            return null;
        }

        String root = canonicalRootPathName;

        while ((root.length() > 1) && (root.endsWith("/")))
        {
            root = root.substring(0, root.length() - 1);
        }

        if (pathName.equals(root))
        {
            return localRoot;
        }

        String prefix = root.endsWith("/") ? root : root + "/";

        if (pathName.startsWith(prefix))
        {
            String remainder = pathName.substring(prefix.length());

            /*
             * A path name that climbs out of the surveyed directory is not beneath it.
             */
            for (String segment : remainder.split("/"))
            {
                if ("..".equals(segment))
                {
                    return null;
                }
            }

            return new File(localRoot, remainder.replace('/', File.separatorChar));
        }

        return null;
    }


    /**
     * Work out what is to be sealed: the surveyed asset or, if a sealElementGUID is supplied, the element it
     * identifies, which must be catalogued beneath the surveyed directory.
     *
     * @param assetElement the surveyed asset
     * @param localRoot the surveyed file or directory on this machine
     * @param canonicalRootPathName the path name of the surveyed file or directory, as it is catalogued
     * @param sealElementGUID unique identifier of the element to seal (null for the surveyed asset)
     * @return what to seal, or null if it can not be located
     */
    private SealTarget getSealTarget(OpenMetadataRootElement assetElement,
                                     File                    localRoot,
                                     String                  canonicalRootPathName,
                                     String                  sealElementGUID)
    {
        final String methodName = "getSealTarget";

        if ((sealElementGUID == null) || (sealElementGUID.equals(assetElement.getElementHeader().getGUID())))
        {
            return new SealTarget(assetElement.getElementHeader().getGUID(),
                                  canonicalRootPathName,
                                  localRoot,
                                  this.getSealedProperties(assetElement));
        }

        String problem;

        try
        {
            ClassificationExplorerClient client  = surveyContext.getClassificationExplorerClient();
            OpenMetadataRootElement      element = client.getRootElementByGUID(sealElementGUID, client.getGetOptions());

            if (element == null)
            {
                problem = "the element is not known";
            }
            else
            {
                String pathName  = getPathName(element);
                File   localFile = getLocalFile(pathName, localRoot, canonicalRootPathName);

                if (localFile != null)
                {
                    return new SealTarget(sealElementGUID, pathName, localFile, this.getSealedProperties(element));
                }

                problem = "its path name is " + pathName;
            }
        }
        catch (Exception error)
        {
            problem = error.getClass().getName() + " " + error.getMessage();
        }

        AuditLogRecorder.logRecord(auditLog,
                                   methodName,
                                   SurveyServiceAuditCode.SEALED_CONTENT_NOT_LOCATED.getMessageDefinition(surveyServiceName,
                                                                                                          sealElementGUID,
                                                                                                          canonicalRootPathName,
                                                                                                          problem));

        return null;
    }


    /**
     * Return the sealed assets in the catalog.  A failure to retrieve them is logged by the verification of
     * nothing: the survey continues with the surveyed asset alone.
     *
     * @return list of elements
     */
    private List<OpenMetadataRootElement> getSealedElements()
    {
        final String methodName = "getSealedElements";

        List<OpenMetadataRootElement> sealedElements = new ArrayList<>();

        try
        {
            ClassificationExplorerClient client    = surveyContext.getClassificationExplorerClient();
            int                          startFrom = 0;
            int                          pageSize  = surveyContext.getMaxPageSize();

            if (pageSize <= 0)
            {
                pageSize = 100;
            }

            while (true)
            {
                QueryOptions queryOptions = client.getQueryOptions(startFrom, pageSize);

                queryOptions.setMetadataElementTypeName(OpenMetadataType.ASSET.typeName);
                queryOptions.setIncludeOnlyClassifiedElements(List.of(OpenMetadataType.SEALED_CLASSIFICATION.typeName));

                List<OpenMetadataRootElement> page = client.getRootElementsByType(queryOptions);

                /*
                 * An empty page is one whose elements were all filtered out; a null page is the end.
                 */
                if (page == null)
                {
                    break;
                }

                sealedElements.addAll(page);

                startFrom = startFrom + pageSize;
            }
        }
        catch (Exception error)
        {
            AuditLogRecorder.logExceptionRecord(auditLog,
                                                methodName,
                                                SurveyServiceAuditCode.SEAL_NOT_VERIFIED.getMessageDefinition(surveyServiceName,
                                                                                                              "the sealed content beneath the surveyed directory",
                                                                                                              "*",
                                                                                                              error.getClass().getName() + " " + error.getMessage()),
                                                error);
        }

        return sealedElements;
    }


    /**
     * Return who is asking for the survey.
     *
     * @return name
     */
    private String getRequester()
    {
        String requester = surveyContext.getRequesterUserId();

        if ((requester == null) || (requester.isBlank()))
        {
            return surveyServiceName;
        }

        return requester;
    }


    /**
     * Seal a piece of content.
     *
     * @param sealTarget what to seal
     * @param requestParameters request parameters for the survey
     */
    private void seal(SealTarget          sealTarget,
                      Map<String, String> requestParameters)
    {
        final String methodName = "seal";

        File manifestFile = null;

        try
        {
            String manifestDirectory = SealRequestParameter.SEAL_MANIFEST_DIRECTORY.getValue(requestParameters);

            if (manifestDirectory == null)
            {
                manifestDirectory = SealRequestParameter.DEFAULT_MANIFEST_DIRECTORY;
            }

            Date             sealedTime = new Date();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'");

            dateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));

            manifestFile = new File(manifestDirectory, sealTarget.elementGUID() + "-" + dateFormat.format(sealedTime) + ".seal.json").getCanonicalFile();

            if (! sealTarget.localFile().exists())
            {
                throw new IOException("there is nothing at " + sealTarget.localFile());
            }

            if (ContentSeal.isInside(manifestFile, sealTarget.localFile()))
            {
                throw new IOException("the manifest directory " + manifestDirectory + " is inside the content to seal");
            }

            SealManifest manifest = ContentSeal.createManifest(sealTarget.localFile(),
                                                               sealTarget.elementGUID(),
                                                               sealTarget.pathName(),
                                                               this.getRequester(),
                                                               sealedTime);

            if (manifest.memberCount() == 0)
            {
                throw new IOException("there are no files in " + sealTarget.localFile());
            }

            String manifestFingerprint = ContentSeal.writeManifest(manifest, manifestFile, sealTarget.localFile());

            SealedProperties sealedProperties = new SealedProperties();

            sealedProperties.setSealedTime(sealedTime);
            sealedProperties.setSealedBy(this.getRequester());
            sealedProperties.setManifestReference(manifestFile.getPath());
            sealedProperties.setManifestFingerprint(manifestFingerprint);
            sealedProperties.setFingerprintAlgorithm(ContentSeal.ALGORITHM);
            sealedProperties.setLastVerifiedTime(sealedTime);
            sealedProperties.setLastVerifiedBy(this.getRequester());
            sealedProperties.setVerificationLevel(SealVerificationLevel.FULL.name());
            sealedProperties.setSealStatus(SealStatus.INTACT);

            ClassificationExplorerClient client = surveyContext.getClassificationExplorerClient();

            client.addSealedClassification(sealTarget.elementGUID(), sealedProperties, client.getMetadataSourceOptions());

            AuditLogRecorder.logRecord(auditLog,
                                       methodName,
                                       SurveyServiceAuditCode.CONTENT_SEALED.getMessageDefinition(surveyServiceName,
                                                                                                  sealTarget.pathName(),
                                                                                                  sealTarget.elementGUID(),
                                                                                                  Long.toString(manifest.memberCount()),
                                                                                                  Long.toString(manifest.totalSize()),
                                                                                                  manifestFile.getPath()));

            SealVerification verification = new SealVerification(SealVerificationLevel.FULL);

            for (long i = 0; i < manifest.memberCount(); i++)
            {
                verification.incrementCheckedCount();
            }

            this.addVerificationAnnotation(sealTarget, sealedProperties, verification);
        }
        catch (Exception error)
        {
            /*
             * A manifest that the catalog does not refer to is not evidence of anything, so it is removed.
             */
            if (manifestFile != null)
            {
                try
                {
                    Files.deleteIfExists(manifestFile.toPath());
                }
                catch (IOException notDeleted)
                {
                    /*
                     * The message below says that the manifest is not referred to.
                     */
                }
            }

            AuditLogRecorder.logExceptionRecord(auditLog,
                                                methodName,
                                                SurveyServiceAuditCode.CONTENT_NOT_SEALED.getMessageDefinition(surveyServiceName,
                                                                                                               sealTarget.pathName(),
                                                                                                               sealTarget.elementGUID(),
                                                                                                               error.getClass().getSimpleName() + ": " + error.getMessage()),
                                                error);
        }
    }


    /**
     * Compare a piece of sealed content with its manifest and record what is found.
     *
     * @param sealTarget the sealed content
     * @param verificationLevel how thorough to be
     * @throws UserNotAuthorizedException the survey action service has been disconnected
     */
    private void verify(SealTarget            sealTarget,
                        SealVerificationLevel verificationLevel) throws UserNotAuthorizedException
    {
        final String methodName = "verify";

        SealedProperties sealedProperties = sealTarget.sealedProperties();
        SealVerification verification;

        if ((sealedProperties.getManifestReference() == null) || (sealedProperties.getManifestReference().isBlank()))
        {
            verification = new SealVerification(verificationLevel);

            verification.setManifestUnavailable("The Sealed classification does not have a manifestReference");
        }
        else
        {
            verification = ContentSeal.verify(sealTarget.localFile(),
                                              new File(sealedProperties.getManifestReference()),
                                              sealedProperties.getManifestFingerprint(),
                                              verificationLevel);
        }

        SealStatus sealStatus = verification.getStatus();

        if (sealStatus == SealStatus.INTACT)
        {
            AuditLogRecorder.logRecord(auditLog,
                                       methodName,
                                       SurveyServiceAuditCode.SEAL_INTACT.getMessageDefinition(surveyServiceName,
                                                                                               sealTarget.pathName(),
                                                                                               sealTarget.elementGUID(),
                                                                                               verificationLevel.name(),
                                                                                               Long.toString(verification.getCheckedCount())));
        }
        else if (verification.isBroken())
        {
            AuditLogRecorder.logRecord(auditLog,
                                       methodName,
                                       SurveyServiceAuditCode.SEAL_BROKEN.getMessageDefinition(surveyServiceName,
                                                                                               sealTarget.pathName(),
                                                                                               sealTarget.elementGUID(),
                                                                                               sealStatus.name(),
                                                                                               verificationLevel.name(),
                                                                                               Integer.toString(verification.getChangedMembers().size()),
                                                                                               Integer.toString(verification.getMissingMembers().size()),
                                                                                               Integer.toString(verification.getAddedMembers().size()),
                                                                                               (verification.getManifestProblem() == null) ? "" : verification.getManifestProblem()));
        }
        else
        {
            AuditLogRecorder.logRecord(auditLog,
                                       methodName,
                                       SurveyServiceAuditCode.SEAL_NOT_VERIFIED.getMessageDefinition(surveyServiceName,
                                                                                                     sealTarget.pathName(),
                                                                                                     sealTarget.elementGUID(),
                                                                                                     getProblemDescription(verification)));
        }

        /*
         * The classification is the standing record of the seal, so it is updated whatever was found.
         */
        SealedProperties updatedProperties = new SealedProperties(sealedProperties);

        updatedProperties.setSealStatus(sealStatus);
        updatedProperties.setLastVerifiedTime(new Date());
        updatedProperties.setLastVerifiedBy(this.getRequester());
        updatedProperties.setVerificationLevel(verificationLevel.name());

        try
        {
            ClassificationExplorerClient client = surveyContext.getClassificationExplorerClient();

            client.updateSealedClassification(sealTarget.elementGUID(), updatedProperties, client.getUpdateOptions(true));
        }
        catch (Exception error)
        {
            AuditLogRecorder.logExceptionRecord(auditLog,
                                                methodName,
                                                SurveyServiceAuditCode.SEAL_NOT_RECORDED.getMessageDefinition(surveyServiceName,
                                                                                                              sealTarget.pathName(),
                                                                                                              sealTarget.elementGUID(),
                                                                                                              error.getClass().getName(),
                                                                                                              error.getMessage()),
                                                error);
        }

        this.addVerificationAnnotation(sealTarget, sealedProperties, verification);

        if (sealStatus != SealStatus.INTACT)
        {
            this.addBrokenSealAnnotation(sealTarget, sealedProperties, verification);
        }
    }


    /**
     * Describe why a seal could not be verified.
     *
     * @param verification result of the verification
     * @return description
     */
    private static String getProblemDescription(SealVerification verification)
    {
        if (verification.getManifestProblem() != null)
        {
            return verification.getManifestProblem();
        }

        return verification.getUnreadableMembers().size() + " members could not be read";
    }


    /**
     * Return the values that describe a verification.  They do not include any time, so that the annotation
     * for a seal that is found in the same state by successive surveys is the same annotation.
     *
     * @param sealTarget the sealed content
     * @param sealedProperties its Sealed classification
     * @param verification what was found
     * @return map of values
     */
    private Map<String, String> getVerificationProperties(SealTarget       sealTarget,
                                                          SealedProperties sealedProperties,
                                                          SealVerification verification)
    {
        Map<String, String> properties = new HashMap<>();

        properties.put("sealStatus", verification.getStatus().name());
        properties.put("verificationLevel", verification.getLevel().name());
        properties.put("pathName", sealTarget.pathName());
        properties.put("manifestReference", sealedProperties.getManifestReference());
        properties.put("manifestFingerprint", sealedProperties.getManifestFingerprint());
        properties.put("checkedMemberCount", Long.toString(verification.getCheckedCount()));
        properties.put("changedMemberCount", Integer.toString(verification.getChangedMembers().size()));
        properties.put("missingMemberCount", Integer.toString(verification.getMissingMembers().size()));
        properties.put("addedMemberCount", Integer.toString(verification.getAddedMembers().size()));
        properties.put("unreadableMemberCount", Integer.toString(verification.getUnreadableMembers().size()));

        if (verification.getManifestProblem() != null)
        {
            properties.put("manifestProblem", verification.getManifestProblem());
        }

        properties.values().removeIf(java.util.Objects::isNull);

        return properties;
    }


    /**
     * Return the subject of the annotations that describe the sealed content: its path name, or its unique
     * identifier if it has no path name.
     *
     * @param sealTarget the sealed content
     * @return subject
     */
    private static String getSubject(SealTarget sealTarget)
    {
        if ((sealTarget.pathName() != null) && (! sealTarget.pathName().isBlank()))
        {
            return sealTarget.pathName();
        }

        return sealTarget.elementGUID();
    }


    /**
     * Add the annotation that records a verification.
     *
     * @param sealTarget the sealed content
     * @param sealedProperties its Sealed classification
     * @param verification what was found
     * @throws UserNotAuthorizedException the survey action service has been disconnected
     */
    private void addVerificationAnnotation(SealTarget       sealTarget,
                                           SealedProperties sealedProperties,
                                           SealVerification verification) throws UserNotAuthorizedException
    {
        ResourceMeasureAnnotationProperties annotation = new ResourceMeasureAnnotationProperties();

        surveyService.setUpAnnotation(annotation, verificationAnnotationType, sealTarget.elementGUID());

        /*
         * The annotation describes the sealed element, which is named by its path name.  A seal that could
         * not be compared with its manifest is a measurement that failed.
         */
        annotation.setAnnotationSubject(getSubject(sealTarget));

        if (verification.getStatus() == SealStatus.NOT_VERIFIED)
        {
            annotation.setMeasurementState(MeasurementState.FAILED.getName());
        }

        annotation.setResourceProperties(this.getVerificationProperties(sealTarget, sealedProperties, verification));

        profileAnnotations.add(new SealAnnotation(annotation, sealTarget.elementGUID(), null));
    }


    /**
     * Add the request for action that reports a seal that is not intact.
     *
     * @param sealTarget the sealed content
     * @param sealedProperties its Sealed classification
     * @param verification what was found
     * @throws UserNotAuthorizedException the survey action service has been disconnected
     */
    private void addBrokenSealAnnotation(SealTarget       sealTarget,
                                         SealedProperties sealedProperties,
                                         SealVerification verification) throws UserNotAuthorizedException
    {
        RequestForActionProperties annotation = new RequestForActionProperties();

        surveyService.setUpAnnotation(annotation, brokenSealAnnotationType, sealTarget.elementGUID());

        /*
         * The sealed element is the element to act on.
         */
        annotation.setAnnotationSubject(getSubject(sealTarget));

        Map<String, String> actionProperties = this.getVerificationProperties(sealTarget, sealedProperties, verification);

        actionProperties.put("severity", "high");
        actionProperties.put("findingType", "integrity");

        annotation.setActionSourceName(surveyServiceName);
        annotation.setActionProperties(actionProperties);

        if (verification.isBroken())
        {
            annotation.setActionRequested("Investigate broken seal");
            annotation.setSummary("Sealed content " + sealTarget.pathName() + " is not as it was sealed: " + verification.getStatus().name());
        }
        else
        {
            annotation.setActionRequested("Restore access so that the seal can be verified");
            annotation.setSummary("The seal on " + sealTarget.pathName() + " could not be verified: " + getProblemDescription(verification));
        }

        StringBuilder jsonProperties = new StringBuilder();

        jsonProperties.append("{\"sealStatus\":\"").append(verification.getStatus().name()).append("\"");
        jsonProperties.append(",\"verificationLevel\":\"").append(verification.getLevel().name()).append("\"");

        appendMembers(jsonProperties, "changedMembers", verification.getChangedMembers());
        appendMembers(jsonProperties, "missingMembers", verification.getMissingMembers());
        appendMembers(jsonProperties, "addedMembers", verification.getAddedMembers());
        appendMembers(jsonProperties, "unreadableMembers", verification.getUnreadableMembers());

        jsonProperties.append("}");

        annotation.setJsonProperties(jsonProperties.toString());

        actionAnnotations.add(new SealAnnotation(annotation, sealTarget.elementGUID(), SEALED_ELEMENT_ACTION_TARGET));
    }


    /**
     * Add a list of member paths to a JSON object, naming no more than MAX_MEMBERS_NAMED of them.
     *
     * @param json JSON being built
     * @param name name of the list
     * @param members relative paths
     */
    static void appendMembers(StringBuilder json,
                              String        name,
                              List<String>  members)
    {
        json.append(",\"").append(name).append("\":[");

        for (int i = 0; (i < members.size()) && (i < MAX_MEMBERS_NAMED); i++)
        {
            if (i > 0)
            {
                json.append(",");
            }

            json.append("\"").append(members.get(i).replace("\\", "\\\\").replace("\"", "\\\"")).append("\"");
        }

        json.append("]");
    }
}
