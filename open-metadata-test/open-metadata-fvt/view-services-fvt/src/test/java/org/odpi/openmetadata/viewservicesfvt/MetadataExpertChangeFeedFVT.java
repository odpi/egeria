/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.viewservicesfvt;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adminservices.configuration.registration.ViewServiceDescription;
import org.odpi.openmetadata.commonservices.ffdc.rest.MetadataSourceRequestBody;
import org.odpi.openmetadata.frameworks.openmetadata.enums.OpenMetadataChangeCategory;
import org.odpi.openmetadata.frameworks.openmetadata.enums.OpenMetadataChangeType;
import org.odpi.openmetadata.frameworks.openmetadata.enums.RestatementReason;
import org.odpi.openmetadata.frameworks.openmetadata.governancecontext.GovernanceContextBundle;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataChange;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataChangeList;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworkservices.omf.rest.GovernanceContextBundleRequestBody;
import org.odpi.openmetadata.frameworkservices.omf.rest.GovernanceContextBundlesResponse;
import org.odpi.openmetadata.frameworkservices.omf.rest.MetadataChangesRequestBody;
import org.odpi.openmetadata.frameworkservices.omf.rest.MetadataChangesResponse;
import org.odpi.openmetadata.frameworkservices.omf.rest.NewOpenMetadataClassificationRequestBody;
import org.odpi.openmetadata.frameworkservices.omf.rest.NewOpenMetadataElementRequestBody;
import org.odpi.openmetadata.frameworkservices.omf.rest.NewRelatedElementsRequestBody;
import org.odpi.openmetadata.frameworkservices.omf.rest.OpenMetadataDeleteRequestBody;
import org.odpi.openmetadata.frameworkservices.omf.rest.UpdateEffectivityDatesRequestBody;
import org.odpi.openmetadata.frameworkservices.omf.rest.UpdatePropertiesRequestBody;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MetadataExpertChangeFeedFVT covers the two requests that let a caller pin down, and then follow, the
 * governance context of its data: the governance context bundle, whose fingerprint must be the same every
 * time the same moment is read, and the change feed, which must return each change once and mark the
 * changes that restate the past.
 */
@ExtendWith(OMAGPlatformExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MetadataExpertChangeFeedFVT
{
    private static final ViewServiceClient metadataExpert = new ViewServiceClient(ViewServiceDescription.METADATA_EXPERT);
    private static final PropertyHelper    propertyHelper = new PropertyHelper();

    private static final String QUALIFIED_NAME  = OpenMetadataProperty.QUALIFIED_NAME.name;
    private static final String DESCRIPTION     = OpenMetadataProperty.DESCRIPTION.name;
    private static final String CONFIDENTIALITY = OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION.typeName;
    private static final String SUPERSEDED      = OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName;

    /*
     * The feed holds back the changes made in the last two seconds.
     */
    private static final long SETTLING_TIME = 3000L;


    /**
     * The bundle for a moment in the past is byte-identical however often it is requested, and whatever has
     * happened since.  The bundle for now changes when the governance context changes.
     */
    @Test
    @Order(1)
    void governanceContextBundleIsReproducible() throws Exception
    {
        String siteName = ViewServicesFvtTestSupport.qualifiedName("Location", "bundle-site");
        String termName = ViewServicesFvtTestSupport.qualifiedName("GlossaryTerm", "bundle-term");
        String siteGUID = createElement(OpenMetadataType.LOCATION.typeName, siteName, "site");
        String termGUID = createElement(OpenMetadataType.GLOSSARY_TERM.typeName, termName, "term");

        addClassification(siteGUID, CONFIDENTIALITY, propertyHelper.addIntProperty(null, OpenMetadataProperty.CONFIDENTIALITY_LEVEL.name, 1));

        NewRelatedElementsRequestBody semanticAssignment = new NewRelatedElementsRequestBody();

        semanticAssignment.setTypeName(OpenMetadataType.SEMANTIC_ASSIGNMENT_RELATIONSHIP.typeName);
        semanticAssignment.setMetadataElement1GUID(siteGUID);
        semanticAssignment.setMetadataElement2GUID(termGUID);

        metadataExpert.create("/related-elements", semanticAssignment);

        Thread.sleep(50);
        Date beforeChange = new Date();
        Thread.sleep(50);

        GovernanceContextBundle original = getBundle(siteGUID, beforeChange);

        assertEquals(siteGUID, original.getElementGUID());
        assertEquals(beforeChange, original.getAsOfTime());
        assertEquals("SHA-256", original.getFingerprintAlgorithm());
        assertEquals(sha256(original.getCanonicalBundle()), original.getFingerprint(), "the fingerprint is not the SHA-256 of the canonical bundle");
        assertTrue(original.getCanonicalBundle().startsWith("{\"bundleFormat\":\"egeria-governance-context/1\""), original.getCanonicalBundle());
        assertTrue(original.getCanonicalBundle().contains("\"name\":\"" + CONFIDENTIALITY + "\""), original.getCanonicalBundle());
        assertTrue(original.getCanonicalBundle().contains("\"" + OpenMetadataProperty.CONFIDENTIALITY_LEVEL.name + "\":1"), original.getCanonicalBundle());
        assertTrue(original.getCanonicalBundle().contains("\"relationshipType\":\"SemanticAssignment\""), original.getCanonicalBundle());
        assertTrue(original.getCanonicalBundle().contains(termName), "the assigned glossary term is missing: " + original.getCanonicalBundle());

        /*
         * Change the governance context: the site becomes more confidential.
         */
        UpdatePropertiesRequestBody updateRequestBody = new UpdatePropertiesRequestBody();

        updateRequestBody.setMergeUpdate(true);
        updateRequestBody.setProperties(propertyHelper.addIntProperty(null, OpenMetadataProperty.CONFIDENTIALITY_LEVEL.name, 3));

        metadataExpert.call("/metadata-elements/" + siteGUID + "/classifications/" + CONFIDENTIALITY + "/update-properties", updateRequestBody);

        GovernanceContextBundle current = getBundle(siteGUID, null);

        assertNotNull(current.getAsOfTime(), "a bundle for now should say when it was read");
        assertTrue(current.getCanonicalBundle().contains("\"" + OpenMetadataProperty.CONFIDENTIALITY_LEVEL.name + "\":3"), current.getCanonicalBundle());
        assertNotEquals(original.getFingerprint(), current.getFingerprint(), "a change to the governance context did not change the fingerprint");

        /*
         * Replay the earlier moment: the bytes are the same.
         */
        GovernanceContextBundle replay = getBundle(siteGUID, beforeChange);

        assertEquals(original.getCanonicalBundle(), replay.getCanonicalBundle(), "the replayed bundle is not byte-identical");
        assertEquals(original.getFingerprint(), replay.getFingerprint());

        /*
         * A change that is not about governance leaves the fingerprint alone.
         */
        UpdatePropertiesRequestBody descriptionRequestBody = new UpdatePropertiesRequestBody();

        descriptionRequestBody.setMergeUpdate(true);
        descriptionRequestBody.setProperties(propertyHelper.addStringProperty(null, DESCRIPTION, "site with a new description"));

        metadataExpert.post("/metadata-elements/" + siteGUID + "/update-properties", descriptionRequestBody, org.odpi.openmetadata.commonservices.ffdc.rest.BooleanResponse.class);

        assertEquals(current.getFingerprint(), getBundle(siteGUID, null).getFingerprint(), "the element's description is not part of its governance context");

        /*
         * Bundles for a list of elements come back in the order of their unique identifiers.
         */
        GovernanceContextBundleRequestBody listRequestBody = new GovernanceContextBundleRequestBody();

        listRequestBody.setElementGUIDs(List.of(siteGUID, termGUID, siteGUID));

        List<GovernanceContextBundle> bundles = metadataExpert.post("/metadata-elements/governance-context-bundles",
                                                                    listRequestBody,
                                                                    GovernanceContextBundlesResponse.class).getBundles();

        assertEquals(2, bundles.size());
        assertTrue(bundles.get(0).getElementGUID().compareTo(bundles.get(1).getElementGUID()) < 0);
        assertEquals(bundles.get(0).getAsOfTime(), bundles.get(1).getAsOfTime(), "the bundles in a list should describe the same moment");
    }


    /**
     * Each change appears once, in the order it was made, and the changes that restate the past say why.
     */
    @Test
    @Order(2)
    void changeFeedReturnsEachChangeOnceAndMarksRestatements() throws Exception
    {
        Date startTime = new Date();

        String elementGUID = createElement(OpenMetadataType.LOCATION.typeName, ViewServicesFvtTestSupport.qualifiedName("Location", "feed-site"), "first");

        Thread.sleep(20);

        UpdatePropertiesRequestBody updateRequestBody = new UpdatePropertiesRequestBody();

        updateRequestBody.setMergeUpdate(true);
        updateRequestBody.setProperties(propertyHelper.addStringProperty(null, DESCRIPTION, "second"));

        metadataExpert.post("/metadata-elements/" + elementGUID + "/update-properties", updateRequestBody, org.odpi.openmetadata.commonservices.ffdc.rest.BooleanResponse.class);

        Thread.sleep(20);
        metadataExpert.call("/metadata-elements/" + elementGUID + "/delete", new OpenMetadataDeleteRequestBody());
        Thread.sleep(20);
        metadataExpert.call("/metadata-elements/" + elementGUID + "/restore", new MetadataSourceRequestBody());
        Thread.sleep(20);

        addClassification(elementGUID, SUPERSEDED, null);

        Thread.sleep(20);

        UpdateEffectivityDatesRequestBody effectivityRequestBody = new UpdateEffectivityDatesRequestBody();

        effectivityRequestBody.setEffectiveFrom(new Date(startTime.getTime() - 86_400_000L));

        metadataExpert.call("/metadata-elements/" + elementGUID + "/update-effectivity", effectivityRequestBody);

        Thread.sleep(SETTLING_TIME);

        /*
         * Follow the feed in small pages from the start of the test.
         */
        List<OpenMetadataChange> changes   = new ArrayList<>();
        Set<String>              seen      = new HashSet<>();
        Date                     watermark = startTime;
        Date                     lastTime  = null;

        for (int page = 0; page < 1000; page++)
        {
            OpenMetadataChangeList changeList = getChanges(watermark, 3);

            assertNotNull(changeList.getNextWatermark());
            assertFalse(changeList.getNextWatermark().before(watermark), "the watermark went backwards");

            for (OpenMetadataChange change : (changeList.getChanges() == null) ? new ArrayList<OpenMetadataChange>() : changeList.getChanges())
            {
                String key = change.getChangeCategory() + ":" + change.getElementGUID() + ":" + change.getRelationshipGUID() + ":" + change.getClassificationName() + ":" + change.getVersion();

                assertTrue(seen.add(key), "a change was returned twice: " + key);
                assertFalse(change.getChangeTime().before(watermark), "a change is earlier than the watermark it was requested from");
                assertTrue(change.getChangeTime().before(changeList.getNextWatermark()), "a change is not earlier than the next watermark");
                assertTrue((lastTime == null) || (! change.getChangeTime().before(lastTime)), "the changes are out of order");

                lastTime = change.getChangeTime();

                if (elementGUID.equals(change.getElementGUID()))
                {
                    changes.add(change);
                }
            }

            watermark = changeList.getNextWatermark();

            /*
             * A page can be empty when the caller may not see what changed, so the feed says when it is finished.
             */
            if (changeList.isCaughtUp())
            {
                break;
            }
        }

        List<OpenMetadataChange> elementChanges = new ArrayList<>();
        OpenMetadataChange       superseded     = null;

        for (OpenMetadataChange change : changes)
        {
            if (change.getChangeCategory() == OpenMetadataChangeCategory.ELEMENT)
            {
                elementChanges.add(change);
            }
            else if ((change.getChangeCategory() == OpenMetadataChangeCategory.CLASSIFICATION) && (SUPERSEDED.equals(change.getClassificationName())))
            {
                superseded = change;
            }
        }

        assertTrue(elementChanges.size() >= 5, "expected the create, update, delete, restore and effectivity changes: " + elementChanges);

        assertEquals(OpenMetadataChangeType.CREATED, elementChanges.get(0).getChangeType());
        assertEquals(1L, elementChanges.get(0).getVersion());
        assertEquals(OpenMetadataType.LOCATION.typeName, elementChanges.get(0).getTypeName());
        assertFalse(elementChanges.get(0).isRestatement());
        assertNotNull(elementChanges.get(0).getUpdatedBy());

        assertEquals(1, count(elementChanges, OpenMetadataChangeType.DELETED), "the soft-delete should appear once: " + elementChanges);
        assertEquals(1, count(elementChanges, OpenMetadataChangeType.RESTORED), "the restore should appear once: " + elementChanges);

        for (OpenMetadataChange change : elementChanges)
        {
            if (change.getChangeType() == OpenMetadataChangeType.RESTORED)
            {
                assertTrue(change.isRestatement());
                assertTrue(change.getRestatementReasons().contains(RestatementReason.RESTORED));
            }
            else if (change.getChangeType() == OpenMetadataChangeType.DELETED)
            {
                assertFalse(change.isRestatement(), "a soft-delete is not a restatement");
            }
        }

        OpenMetadataChange lastChange = elementChanges.get(elementChanges.size() - 1);

        assertTrue(lastChange.isRestatement(), "back-dating the effectivity dates should be a restatement: " + lastChange);
        assertTrue(lastChange.getRestatementReasons().contains(RestatementReason.BACK_DATED_EFFECTIVITY));
        assertNotNull(lastChange.getEffectiveFromTime());

        assertNotNull(superseded, "the Superseded classification should appear in the feed: " + changes);
        assertEquals(OpenMetadataChangeType.CREATED, superseded.getChangeType());
        assertTrue(superseded.isRestatement());
        assertTrue(superseded.getRestatementReasons().contains(RestatementReason.SUPERSEDED));

        /*
         * Nothing more has happened to the element, so carrying on from the watermark returns nothing for it.
         */
        OpenMetadataChangeList next = getChanges(watermark, 0);

        if (next.getChanges() != null)
        {
            for (OpenMetadataChange change : next.getChanges())
            {
                assertFalse(elementGUID.equals(change.getElementGUID()), "a change was returned again after the watermark: " + change);
            }
        }
    }


    private static int count(List<OpenMetadataChange> changes,
                             OpenMetadataChangeType   changeType)
    {
        int count = 0;

        for (OpenMetadataChange change : changes)
        {
            if (change.getChangeType() == changeType)
            {
                count++;
            }
        }

        return count;
    }


    private static OpenMetadataChangeList getChanges(Date watermark,
                                                     int  maxChanges)
    {
        MetadataChangesRequestBody requestBody = new MetadataChangesRequestBody();

        requestBody.setWatermark(watermark);
        requestBody.setMaxChanges(maxChanges);

        OpenMetadataChangeList changeList = metadataExpert.post("/metadata-changes/since-watermark", requestBody, MetadataChangesResponse.class).getChangeList();

        assertNotNull(changeList);

        return changeList;
    }


    private static GovernanceContextBundle getBundle(String elementGUID,
                                                     Date   asOfTime)
    {
        GovernanceContextBundleRequestBody requestBody = new GovernanceContextBundleRequestBody();

        requestBody.setAsOfTime(asOfTime);

        List<GovernanceContextBundle> bundles = metadataExpert.post("/metadata-elements/" + elementGUID + "/governance-context-bundle",
                                                                    requestBody,
                                                                    GovernanceContextBundlesResponse.class).getBundles();

        assertNotNull(bundles);
        assertEquals(1, bundles.size());

        return bundles.get(0);
    }


    private static void addClassification(String            elementGUID,
                                          String            classificationName,
                                          ElementProperties properties)
    {
        NewOpenMetadataClassificationRequestBody requestBody = new NewOpenMetadataClassificationRequestBody();

        if (properties != null)
        {
            requestBody.setProperties(new NewElementProperties(properties));
        }

        metadataExpert.call("/metadata-elements/" + elementGUID + "/classifications/" + classificationName, requestBody);
    }


    private static String createElement(String typeName,
                                        String qualifiedName,
                                        String description)
    {
        ElementProperties properties = propertyHelper.addStringProperty(null, QUALIFIED_NAME, qualifiedName);

        properties = propertyHelper.addStringProperty(properties, DESCRIPTION, description);

        NewOpenMetadataElementRequestBody requestBody = new NewOpenMetadataElementRequestBody();

        requestBody.setTypeName(typeName);
        requestBody.setIsOwnAnchor(true);
        requestBody.setProperties(new NewElementProperties(properties));

        return metadataExpert.create("/metadata-elements", requestBody);
    }


    private static String sha256(String text) throws Exception
    {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    }
}
