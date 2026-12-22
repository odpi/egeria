/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.samples.governanceactions.clinicaltrials;

import org.mockito.ArgumentCaptor;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionContext;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataRelationship;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataRelationshipList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

/**
 * A hospital may be nominated and certified for the same clinical trial more than once, for example because the
 * clinical trials workbook is run again.  Each nomination ends the active certification and starts a new one.
 */
public class CocoClinicalTrialHospitalCertificationTest
{
    private static final String PROJECT_GUID            = "project-guid";
    private static final String HOSPITAL_GUID           = "hospital-guid";
    private static final String CERTIFICATION_TYPE_GUID = "certification-type-guid";
    private static final String PERSON_GUID             = "person-guid";

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private final List<OpenMetadataRelationship> certifications = new ArrayList<>();

    private GovernanceActionContext governanceContext;
    private OpenMetadataStore       openMetadataStore;
    private AuditLog                auditLog;


    /**
     * Set up a clinical trial whose certification type is valid, and a hospital with no certifications.
     *
     * @throws Exception not expected
     */
    @BeforeMethod public void setUpContext() throws Exception
    {
        governanceContext = mock(GovernanceActionContext.class);
        openMetadataStore = mock(OpenMetadataStore.class);
        auditLog          = mock(AuditLog.class);

        certifications.clear();

        when(governanceContext.getOpenMetadataStore()).thenReturn(openMetadataStore);
        when(governanceContext.getMaxPageSize()).thenReturn(100);

        List<ActionTargetElement> actionTargets = new ArrayList<>();

        actionTargets.add(this.actionTarget(CocoClinicalTrialActionTarget.PROJECT, PROJECT_GUID));
        actionTargets.add(this.actionTarget(CocoClinicalTrialActionTarget.HOSPITAL, HOSPITAL_GUID));
        actionTargets.add(this.actionTarget(CocoClinicalTrialActionTarget.HOSPITAL_CERTIFICATION_TYPE, CERTIFICATION_TYPE_GUID));
        actionTargets.add(this.actionTarget(CocoClinicalTrialActionTarget.CLINICAL_TRIAL_MANAGER, PERSON_GUID));
        actionTargets.add(this.actionTarget(CocoClinicalTrialActionTarget.CLINICAL_TRIAL_OWNER, PERSON_GUID));
        actionTargets.add(this.actionTarget(CocoClinicalTrialActionTarget.CONTACT_PERSON, PERSON_GUID));

        when(governanceContext.getActionTargetElements()).thenReturn(actionTargets);

        RelatedMetadataElement     project  = new RelatedMetadataElement();
        RelatedMetadataElementList projects = new RelatedMetadataElementList();

        project.setElement(this.element(PROJECT_GUID));
        projects.setElementList(List.of(project));

        when(openMetadataStore.getRelatedMetadataElements(eq(CERTIFICATION_TYPE_GUID), anyInt(), eq(OpenMetadataType.SCOPED_BY_RELATIONSHIP.typeName), eq(0), anyInt())).thenReturn(projects);

        OpenMetadataElement person = this.element(PERSON_GUID);

        when(openMetadataStore.getMetadataElementByGUID(PERSON_GUID)).thenReturn(person);

        OpenMetadataRelationshipList certificationList = new OpenMetadataRelationshipList();

        certificationList.setRelationships(certifications);

        when(openMetadataStore.getMetadataElementRelationships(eq(HOSPITAL_GUID), eq(CERTIFICATION_TYPE_GUID), eq(OpenMetadataType.CERTIFICATION_RELATIONSHIP.typeName), eq(0), anyInt())).thenReturn(certificationList);
    }


    /**
     * The second nomination ends the active certification and creates a new one.  A certification that ended earlier
     * keeps its end date.
     *
     * @throws Exception not expected
     */
    @Test public void testSecondNominationCreatesNewCertification() throws Exception
    {
        this.addCertification("ended", new Date(1000), new Date(2000));
        this.addCertification("active", new Date(3000), null);

        this.run(new CocoClinicalTrialNominateHospitalService());

        this.verifyUpdates("ended", OpenMetadataProperty.COVERAGE_END, 0);
        this.verifyUpdates("active", OpenMetadataProperty.COVERAGE_END, 1);

        verify(openMetadataStore, times(1)).createRelatedElementsInStore(eq(OpenMetadataType.CERTIFICATION_RELATIONSHIP.typeName), eq(HOSPITAL_GUID), eq(CERTIFICATION_TYPE_GUID), any(), any(), any(ElementProperties.class));
    }


    /**
     * Only the certification from the latest nomination is given a start date.
     *
     * @throws Exception not expected
     */
    @Test public void testCertifyStartsNewCertification() throws Exception
    {
        this.addCertification("ended", new Date(1000), new Date(2000));
        this.addCertification("nominated", null, null);

        this.run(new CocoClinicalTrialCertifyHospitalService());

        this.verifyUpdates("ended", OpenMetadataProperty.COVERAGE_START, 0);
        this.verifyUpdates("nominated", OpenMetadataProperty.COVERAGE_START, 1);
        this.verifyCompleted();
        this.verifyAlreadyCertifiedMessages(0);
    }


    /**
     * Certifying a hospital that is already certified succeeds, but reports that nothing has changed.
     *
     * @throws Exception not expected
     */
    @Test public void testCertifyReportsNoChange() throws Exception
    {
        this.addCertification("active", new Date(3000), null);

        this.run(new CocoClinicalTrialCertifyHospitalService());

        this.verifyUpdates("active", OpenMetadataProperty.COVERAGE_START, 0);
        this.verifyCompleted();
        this.verifyAlreadyCertifiedMessages(1);
    }


    /**
     * A hospital whose certifications have all ended is not nominated, so certifying it fails.
     *
     * @throws Exception not expected
     */
    @Test public void testCertifyFailsWhenAllCertificationsEnded() throws Exception
    {
        this.addCertification("ended", new Date(1000), new Date(2000));

        ConnectorCheckedException error = expectThrows(ConnectorCheckedException.class, () -> this.run(new CocoClinicalTrialCertifyHospitalService()));

        assertTrue(error.getReportedErrorMessage().contains("nominated"), error.getReportedErrorMessage());

        this.verifyUpdates("ended", OpenMetadataProperty.COVERAGE_START, 0);
        verify(governanceContext, never()).recordCompletionStatus(any(), any(), any(), any(), any(AuditLogMessageDefinition.class));
    }


    private void run(CocoClinicalTrialBaseService service) throws Exception
    {
        service.setAuditLog(auditLog);
        service.setGovernanceContext(governanceContext);
        service.setGovernanceServiceName("test-service");
        service.start();
    }


    private void addCertification(String guid, Date startDate, Date endDate)
    {
        OpenMetadataRelationship certification = new OpenMetadataRelationship();
        ElementProperties        properties    = null;

        if (startDate != null)
        {
            properties = propertyHelper.addDateProperty(properties, OpenMetadataProperty.COVERAGE_START.name, startDate);
        }

        if (endDate != null)
        {
            properties = propertyHelper.addDateProperty(properties, OpenMetadataProperty.COVERAGE_END.name, endDate);
        }

        certification.setRelationshipGUID(guid);
        certification.setRelationshipProperties(properties);
        certifications.add(certification);
    }


    private ActionTargetElement actionTarget(CocoClinicalTrialActionTarget actionTarget, String elementGUID)
    {
        ActionTargetElement actionTargetElement = new ActionTargetElement();

        actionTargetElement.setActionTargetName(actionTarget.getName());
        actionTargetElement.setTargetElement(this.element(elementGUID));

        return actionTargetElement;
    }


    private OpenMetadataElement element(String guid)
    {
        OpenMetadataElement element = new OpenMetadataElement();
        ElementType         type    = new ElementType();

        type.setTypeName(OpenMetadataType.REFERENCEABLE.typeName);
        element.setElementGUID(guid);
        element.setType(type);
        element.setElementProperties(propertyHelper.addStringProperty(null, OpenMetadataProperty.DISPLAY_NAME.name, guid));

        return element;
    }


    private void verifyUpdates(String certificationGUID, OpenMetadataProperty property, int count) throws Exception
    {
        ArgumentCaptor<ElementProperties> properties = ArgumentCaptor.forClass(ElementProperties.class);

        verify(openMetadataStore, times(count)).updateRelatedElementsInStore(eq(certificationGUID), any(), properties.capture());

        for (ElementProperties updatedProperties : properties.getAllValues())
        {
            assertTrue(updatedProperties.getPropertyValueMap().containsKey(property.name));
        }
    }


    private void verifyCompleted() throws Exception
    {
        verify(governanceContext).recordCompletionStatus(eq(CocoClinicalTrialGuard.SET_UP_COMPLETE.getCompletionStatus()),
                                                         eq(List.of(CocoClinicalTrialGuard.SET_UP_COMPLETE.getName())),
                                                         any(),
                                                         any(),
                                                         (AuditLogMessageDefinition) any());
    }


    private void verifyAlreadyCertifiedMessages(int count)
    {
        verify(auditLog, times(count)).logMessage(anyString(), argThat(message -> (message != null) && ("GOVERNANCE-ACTION-SAMPLES-0006".equals(message.getMessageId()))));
    }
}
