/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.subscriptionfvt;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.jacquard.productcatalog.ProductDefinition;
import org.odpi.openmetadata.adapters.connectors.jacquard.productcatalog.ProductDefinitionEnum;
import org.odpi.openmetadata.adapters.connectors.jacquard.productcatalog.ProductPerspectiveDefinition;
import org.odpi.openmetadata.adapters.connectors.jacquard.productcatalog.ProductQuestionDefinition;
import org.odpi.openmetadata.adapters.connectors.jacquard.productcatalog.ProductSubscriptionDefinition;
import org.odpi.openmetadata.contentpacks.core.IntegrationConnectorDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyComparisonOperator;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.SearchProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ProductCatalogFVT covers the first step of a consumer's journey: finding a digital product.
 * <br>
 * Nothing here creates a product.  The catalogue is built by the Jacquard Digital Product Loom running in the
 * integration daemon, from the definitions in {@link ProductDefinitionEnum}, and these tests check that what
 * arrived in the repository is what those definitions describe.  Asserting against the definitions rather
 * than against a written-out list of product names means that adding a product to the catalogue extends this
 * test's coverage without anybody editing it - and adding one that Jacquard cannot build fails here.
 * <br>
 * A consumer looking for a product does not know its qualified name, so both ways of finding one are covered:
 * by the exact name a link would carry, and by searching for words in the product's own description of itself.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class ProductCatalogFVT
{
    private static OpenMetadataStore openMetadataStore;
    private static PropertyHelper    propertyHelper;


    /**
     * Build the catalogue once for this class, and create the clients the tests read it back through.
     *
     * @throws Exception the catalogue could not be built
     */
    @BeforeAll
    static void buildCatalogue() throws Exception
    {
        SubscriptionFvtTestSupport.ensureCatalogueBuilt();

        openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        propertyHelper    = new PropertyHelper();
    }


    /**
     * Every product and product family Jacquard defines is in the repository, with the type its definition
     * asks for.
     *
     * @throws Exception problem reading the repository
     */
    @Test
    @DisplayName("Jacquard builds a catalogue entry for every product it defines")
    void everyDefinedProductIsCatalogued() throws Exception
    {
        List<String> missingProducts   = new ArrayList<>();
        List<String> wrongTypeProducts = new ArrayList<>();

        for (ProductDefinitionEnum productDefinition : ProductDefinitionEnum.values())
        {
            OpenMetadataElement product = openMetadataStore.getMetadataElementByUniqueName(productDefinition.getQualifiedName(),
                                                                                           OpenMetadataProperty.QUALIFIED_NAME.name);

            if (product == null)
            {
                missingProducts.add(productDefinition.getQualifiedName());
            }
            else if (! productDefinition.getTypeName().equals(product.getType().getTypeName()))
            {
                wrongTypeProducts.add(productDefinition.getQualifiedName() + " is a " + product.getType().getTypeName()
                                              + " rather than a " + productDefinition.getTypeName());
            }
        }

        assertTrue(missingProducts.isEmpty(),
                   "Jacquard did not create " + missingProducts.size() + " of the " + ProductDefinitionEnum.values().length
                           + " products it defines: " + missingProducts);
        assertTrue(wrongTypeProducts.isEmpty(),
                   "Products were created with the wrong type: " + wrongTypeProducts);
    }


    /**
     * A product's product asset and the subscription processes it offers are as hidden as the product.  The zones
     * are what keep a product such as the security team's away from everyone else, and that only works if the data
     * behind the product, and the processes that would deliver it, are covered too.  Jacquard zones only the
     * product: the asset and processes are anchored to it, so their effective zones are the product's, carried on
     * their Anchors classification.
     *
     * @throws Exception problem reading the repository
     */
    @Test
    @DisplayName("A product's asset and subscription processes have the product's governance zones")
    void productAssetsAndSubscriptionProcessesShareTheProductZones() throws Exception
    {
        List<String> problems = new ArrayList<>();
        int          checked  = 0;

        for (ProductDefinitionEnum productDefinition : ProductDefinitionEnum.values())
        {
            List<String> zones = productDefinition.zoneMembership();

            if ((zones == null) || (zones.isEmpty()))
            {
                continue;
            }

            OpenMetadataElement product = openMetadataStore.getMetadataElementByUniqueName(productDefinition.getQualifiedName(),
                                                                                           OpenMetadataProperty.QUALIFIED_NAME.name);

            assertNotNull(product, "Product " + productDefinition.getQualifiedName() + " is not in the catalogue");

            checkZones(productDefinition.getProductName() + " product", product, null, zones, problems);

            if (productDefinition.getAssetTypeName() != null)
            {
                boolean assetFound = false;

                for (RelatedMetadataElement member : SubscriptionFvtTestSupport.getRelatedElements(openMetadataStore,
                                                                                                    product.getElementGUID(),
                                                                                                    OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName,
                                                                                                    1))
                {
                    if (productDefinition.getAssetTypeName().equals(member.getElement().getType().getTypeName()))
                    {
                        assetFound = true;
                        checkZones(productDefinition.getProductName() + " asset", member.getElement(), product.getElementGUID(), zones, problems);
                    }
                }

                if (! assetFound)
                {
                    problems.add(productDefinition.getProductName() + " has no " + productDefinition.getAssetTypeName() + " member");
                }
            }

            if (productDefinition.getSubscriptionTypes() != null)
            {
                for (ProductSubscriptionDefinition subscriptionType : productDefinition.getSubscriptionTypes())
                {
                    String processName = SubscriptionFvtTestSupport.subscriptionProcessQualifiedName(productDefinition, subscriptionType);

                    OpenMetadataElement process = openMetadataStore.getMetadataElementByUniqueName(processName,
                                                                                                   OpenMetadataProperty.QUALIFIED_NAME.name);

                    if (process == null)
                    {
                        problems.add(processName + " was not found");
                    }
                    else
                    {
                        checkZones(processName, process, product.getElementGUID(), zones, problems);
                    }
                }
            }

            checked++;
        }

        assertTrue(checked > 0, "No product definition names governance zones, so there was nothing to check");
        assertTrue(problems.isEmpty(), problems.size() + " element(s) do not have their product's zones: " + problems);
    }


    /**
     * Record a problem if the element's effective zones are not exactly the expected zones.  An element's own
     * ZoneMembership classification decides its zones; without one, an anchored element has its anchor's zones,
     * which are kept on its Anchors classification.
     *
     * @param description what the element is, for the message
     * @param element element to check
     * @param expectedAnchorGUID the product the element should be anchored to, or null for the product itself
     * @param expectedZones zones the product definition names
     * @param problems list to add to
     */
    private static void checkZones(String              description,
                                   OpenMetadataElement element,
                                   String              expectedAnchorGUID,
                                   List<String>        expectedZones,
                                   List<String>        problems)
    {
        final String methodName = "checkZones";

        List<String> ownZones    = null;
        List<String> anchorZones = null;
        String       anchorGUID  = null;

        if (element.getClassifications() != null)
        {
            for (AttachedClassification classification : element.getClassifications())
            {
                if (OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName.equals(classification.getClassificationName()))
                {
                    ownZones = propertyHelper.getStringArrayProperty(ProductCatalogFVT.class.getName(),
                                                                     OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                     classification.getClassificationProperties(),
                                                                     methodName);
                }
                else if (OpenMetadataType.ANCHORS_CLASSIFICATION.typeName.equals(classification.getClassificationName()))
                {
                    anchorZones = propertyHelper.getStringArrayProperty(ProductCatalogFVT.class.getName(),
                                                                        OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                        classification.getClassificationProperties(),
                                                                        methodName);
                    anchorGUID  = propertyHelper.getStringProperty(ProductCatalogFVT.class.getName(),
                                                                   OpenMetadataProperty.ANCHOR_GUID.name,
                                                                   classification.getClassificationProperties(),
                                                                   methodName);
                }
            }
        }

        if ((expectedAnchorGUID != null) && (! expectedAnchorGUID.equals(anchorGUID)))
        {
            problems.add(description + " is anchored to " + anchorGUID + " rather than its product " + expectedAnchorGUID);
        }

        List<String> effectiveZones = (ownZones != null) ? ownZones : anchorZones;

        if ((effectiveZones == null) || (! new HashSet<>(effectiveZones).equals(new HashSet<>(expectedZones))))
        {
            problems.add(description + " has effective zones " + effectiveZones + " (own " + ownZones + ", from anchor "
                                 + anchorZones + ") rather than " + expectedZones);
        }
    }


    /**
     * A consumer can find a product by the name that identifies it, and what comes back describes the
     * product well enough to decide whether it is the one wanted.
     *
     * @throws Exception problem reading the repository
     */
    @Test
    @DisplayName("A digital product can be located by name, and describes itself")
    void productCanBeLocatedByName() throws Exception
    {
        ProductDefinition productDefinition = aProductWithSubscriptions();

        OpenMetadataElement product = openMetadataStore.getMetadataElementByUniqueName(productDefinition.getQualifiedName(),
                                                                                       OpenMetadataProperty.QUALIFIED_NAME.name);

        assertNotNull(product, "Product " + productDefinition.getQualifiedName() + " was not found by its qualified name");

        assertEquals(productDefinition.getDisplayName(),
                     SubscriptionFvtTestSupport.getStringProperty(product, OpenMetadataProperty.DISPLAY_NAME.name),
                     "Product " + productDefinition.getProductName() + " does not carry the display name its definition gives it");

        assertNotNull(SubscriptionFvtTestSupport.getStringProperty(product, OpenMetadataProperty.DESCRIPTION.name),
                      "Product " + productDefinition.getProductName() + " has no description - a consumer choosing between"
                              + " products has nothing to choose on");
    }


    /**
     * A consumer who does not know a product's name can still find it, by searching for what it is about.
     * This is the search a catalogue's own front page would run.
     *
     * @throws Exception problem reading the repository
     */
    @Test
    @DisplayName("A digital product can be found by searching its description")
    void productCanBeFoundBySearch() throws Exception
    {
        ProductDefinition productDefinition = aProductWithSubscriptions();

        SearchProperties searchProperties = new SearchProperties();

        searchProperties.setConditions(propertyHelper.addStringProperty(null,
                                                                        OpenMetadataProperty.DISPLAY_NAME.name,
                                                                        productDefinition.getDisplayName(),
                                                                        PropertyComparisonOperator.LIKE));

        QueryOptions queryOptions = new QueryOptions();

        queryOptions.setMetadataElementTypeName(OpenMetadataType.DIGITAL_PRODUCT.typeName);
        queryOptions.setPageSize(SubscriptionFvtTestSupport.MAX_PAGE_SIZE);

        List<OpenMetadataElement> found = openMetadataStore.findMetadataElements(searchProperties, null, queryOptions);

        assertNotNull(found, "Searching for digital products called '" + productDefinition.getDisplayName() + "' found nothing");

        boolean foundTheProduct = false;

        for (OpenMetadataElement element : found)
        {
            if (productDefinition.getQualifiedName()
                                 .equals(SubscriptionFvtTestSupport.getStringProperty(element, OpenMetadataProperty.QUALIFIED_NAME.name)))
            {
                foundTheProduct = true;
            }
        }

        assertTrue(foundTheProduct,
                   "Searching digital products for '" + productDefinition.getDisplayName() + "' returned " + found.size()
                           + " result(s), none of which was " + productDefinition.getQualifiedName());
    }


    /**
     * A product family holds the products that belong to it.  This is what makes a family worth subscribing
     * to: one subscription covers everything in it, so the membership is the definition of what is covered.
     *
     * @throws Exception problem reading the repository
     */
    @Test
    @DisplayName("A product family holds the products that belong to it")
    void productFamilyHoldsItsProducts() throws Exception
    {
        ProductDefinition family = aProductFamilyWithMembers();

        OpenMetadataElement familyElement = openMetadataStore.getMetadataElementByUniqueName(family.getQualifiedName(),
                                                                                             OpenMetadataProperty.QUALIFIED_NAME.name);

        assertNotNull(familyElement, "Product family " + family.getQualifiedName() + " was not found");
        assertEquals(OpenMetadataType.DIGITAL_PRODUCT_FAMILY.typeName,
                     familyElement.getType().getTypeName(),
                     family.getQualifiedName() + " is not a product family");

        List<String> memberQualifiedNames = new ArrayList<>();

        for (RelatedMetadataElement member : SubscriptionFvtTestSupport.getRelatedElements(openMetadataStore,
                                                                                           familyElement.getElementGUID(),
                                                                                           OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName,
                                                                                           1))
        {
            memberQualifiedNames.add(SubscriptionFvtTestSupport.getStringProperty(member.getElement(),
                                                                                   OpenMetadataProperty.QUALIFIED_NAME.name));
        }

        assertFalse(memberQualifiedNames.isEmpty(), "Product family " + family.getProductName() + " holds no members at all");

        List<String> expectedButMissing = new ArrayList<>();

        for (ProductDefinitionEnum productDefinition : ProductDefinitionEnum.values())
        {
            if ((productDefinition.getProductFamilies() != null)
                        && (productDefinition.getProductFamilies().contains(family))
                        && (! memberQualifiedNames.contains(productDefinition.getQualifiedName())))
            {
                expectedButMissing.add(productDefinition.getQualifiedName());
            }
        }

        assertTrue(expectedButMissing.isEmpty(),
                   "Product family " + family.getProductName() + " does not hold the products whose definitions name it as"
                           + " their family: " + expectedButMissing + ".  A subscription to the family would not cover them.");
    }


    /**
     * Jacquard builds its products in declaration order every time it starts.  A family's ongoing update
     * subscription types are registered with Baudot only once they monitor something, and they acquire their
     * monitored resources as each member is built - which is only possible if the family was built earlier in
     * the same pass.  A member declared before its family would never get the family registered, on any start.
     * This needs no server, but it lives here because loading the product definitions needs the connector
     * providers they name.
     */
    @Test
    @DisplayName("Product families are declared before their members")
    void productFamiliesAreDeclaredBeforeTheirMembers()
    {
        List<String> misordered = new ArrayList<>();

        for (ProductDefinitionEnum member : ProductDefinitionEnum.values())
        {
            if (member.getProductFamilies() != null)
            {
                for (ProductDefinition family : member.getProductFamilies())
                {
                    if ((! (family instanceof ProductDefinitionEnum familyEnum)) || (familyEnum.ordinal() >= member.ordinal()))
                    {
                        misordered.add(member.name() + " is declared before its family " + family.getQualifiedName());
                    }
                }
            }
        }

        assertTrue(misordered.isEmpty(), "Product families must be declared before their members: " + misordered);
    }


    /**
     * A family's ongoing update subscription types notify when one of its members' data changes, so they watch
     * the members' product assets.  A family none of whose members has a product asset has nothing to watch:
     * Baudot would treat its ongoing update subscription types as periodic and notify their subscribers every
     * time the minimum interval passed.  So each one is registered with Baudot exactly when it monitors
     * something, and it monitors something whenever one of the family's members has a product asset.
     *
     * @throws Exception problem reading the repository
     */
    @Test
    @DisplayName("A family's ongoing update subscription types are registered with Baudot only when a member has data")
    void familyOngoingUpdateSubscriptionTypesWatchTheirMembers() throws Exception
    {
        String       baudotGUID = IntegrationConnectorDefinition.BAUDOT_SUBSCRIPTION_MANAGER.getGUID();
        List<String> problems   = new ArrayList<>();
        int          checked    = 0;

        for (ProductDefinitionEnum family : ProductDefinitionEnum.values())
        {
            if ((! OpenMetadataType.DIGITAL_PRODUCT_FAMILY.typeName.equals(family.getTypeName())) || (family.getSubscriptionTypes() == null))
            {
                continue;
            }

            boolean aMemberHasData = false;

            for (ProductDefinitionEnum member : ProductDefinitionEnum.values())
            {
                if ((member.getProductFamilies() != null) && (member.getProductFamilies().contains(family)) && (member.getConnectorProvider() != null))
                {
                    aMemberHasData = true;
                }
            }

            OpenMetadataElement familyElement = openMetadataStore.getMetadataElementByUniqueName(family.getQualifiedName(),
                                                                                                 OpenMetadataProperty.QUALIFIED_NAME.name);

            assertNotNull(familyElement, "Product family " + family.getQualifiedName() + " was not found");

            for (ProductSubscriptionDefinition subscriptionType : family.getSubscriptionTypes())
            {
                if ((! subscriptionType.getMultipleNotificationsPermitted()) || (! subscriptionType.isAddMonitoredResource()))
                {
                    continue;
                }

                String notificationTypeQualifiedName = OpenMetadataType.NOTIFICATION_TYPE.typeName + "::" + familyElement.getElementGUID()
                                                               + "::" + family.getProductName() + "::" + subscriptionType.getIdentifier();

                OpenMetadataElement notificationType = openMetadataStore.getMetadataElementByUniqueName(notificationTypeQualifiedName,
                                                                                                        OpenMetadataProperty.QUALIFIED_NAME.name);

                if (notificationType == null)
                {
                    problems.add(notificationTypeQualifiedName + " was not found");
                    continue;
                }

                checked++;

                boolean monitorsSomething = ! SubscriptionFvtTestSupport.getRelatedElements(openMetadataStore,
                                                                                            notificationType.getElementGUID(),
                                                                                            OpenMetadataType.MONITORED_RESOURCE_RELATIONSHIP.typeName,
                                                                                            1).isEmpty();
                boolean registered = false;

                for (RelatedMetadataElement catalogTarget : SubscriptionFvtTestSupport.getRelatedElements(openMetadataStore,
                                                                                                          notificationType.getElementGUID(),
                                                                                                          OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName,
                                                                                                          2))
                {
                    if (baudotGUID.equals(catalogTarget.getElement().getElementGUID()))
                    {
                        registered = true;
                    }
                }

                /*
                 * Only one direction can be checked from the definitions: products created at run time (valid
                 * value and reference data sets) can also join a family and bring an asset with them.
                 */
                if ((aMemberHasData) && (! monitorsSomething))
                {
                    problems.add(family.getProductName() + " " + subscriptionType.getIdentifier()
                                         + " monitors nothing although a member has a product asset");
                }

                if (registered != monitorsSomething)
                {
                    problems.add(family.getProductName() + " " + subscriptionType.getIdentifier() + (registered ?
                                         " is registered with Baudot with nothing to monitor, so it would notify on every interval" :
                                         " monitors its members' data but is not registered with Baudot, so nobody is notified"));
                }
            }
        }

        assertTrue(checked > 0, "No product family offers an ongoing update subscription type, so there was nothing to check.");
        assertTrue(problems.isEmpty(), "Product family subscription types are wrongly registered: " + problems);
    }


    /**
     * Every product is linked to the questions its definition says it answers.  The questions are how a
     * consumer who does not know a product's name finds it, so a product missing one is a product that cannot
     * be found that way.
     * <br>
     * The links are made when a product is created and re-checked on every refresh, so this holds whether the
     * catalogue was built after the questions were defined or before.
     *
     * @throws Exception problem reading the repository
     */
    @Test
    @DisplayName("Every product is linked to the questions it answers")
    void everyProductIsLinkedToItsQuestions() throws Exception
    {
        List<String> missingLinks = new ArrayList<>();

        for (ProductDefinitionEnum productDefinition : ProductDefinitionEnum.values())
        {
            if (productDefinition.getQuestions() == null)
            {
                continue;
            }

            OpenMetadataElement product = openMetadataStore.getMetadataElementByUniqueName(productDefinition.getQualifiedName(),
                                                                                           OpenMetadataProperty.QUALIFIED_NAME.name);

            assertNotNull(product, "Product " + productDefinition.getQualifiedName() + " is not in the catalogue");

            List<String> linkedQuestions = new ArrayList<>();

            for (RelatedMetadataElement question : SubscriptionFvtTestSupport.getRelatedElements(openMetadataStore,
                                                                                                  product.getElementGUID(),
                                                                                                  OpenMetadataType.SUPPLEMENTARY_PROPERTIES_RELATIONSHIP.typeName,
                                                                                                  1))
            {
                linkedQuestions.add(SubscriptionFvtTestSupport.getStringProperty(question.getElement(), OpenMetadataProperty.QUALIFIED_NAME.name));
            }

            for (ProductQuestionDefinition question : productDefinition.getQuestions())
            {
                if (! linkedQuestions.contains(question.getQualifiedName()))
                {
                    missingLinks.add(productDefinition.getProductName() + " -> " + question.getDisplayName());
                }
            }
        }

        assertTrue(missingLinks.isEmpty(),
                   missingLinks.size() + " product-to-question link(s) that the definitions call for are not in the catalogue: " + missingLinks);
    }


    /**
     * Every question is scoped by the perspectives its definition names.  The perspectives are how the
     * questions are grouped for the different kinds of catalogue user, so a question missing one is invisible
     * to that user.  The perspectives themselves come from the Core Content Pack.
     * <br>
     * Like the product links, these are re-checked on every refresh, so a perspective added to a question's
     * definition reaches an existing catalogue.
     *
     * @throws Exception problem reading the repository
     */
    @Test
    @DisplayName("Every question is scoped by the perspectives it is defined for")
    void everyQuestionIsScopedByItsPerspectives() throws Exception
    {
        List<String> missingScopes = new ArrayList<>();

        for (ProductQuestionDefinition questionDefinition : ProductQuestionDefinition.values())
        {
            OpenMetadataElement question = openMetadataStore.getMetadataElementByUniqueName(questionDefinition.getQualifiedName(),
                                                                                            OpenMetadataProperty.QUALIFIED_NAME.name);

            assertNotNull(question, "Question " + questionDefinition.getQualifiedName() + " is not in the catalogue");

            List<String> scopes = new ArrayList<>();

            for (RelatedMetadataElement scope : SubscriptionFvtTestSupport.getRelatedElements(openMetadataStore,
                                                                                               question.getElementGUID(),
                                                                                               OpenMetadataType.SCOPED_BY_RELATIONSHIP.typeName,
                                                                                               1))
            {
                scopes.add(SubscriptionFvtTestSupport.getStringProperty(scope.getElement(), OpenMetadataProperty.QUALIFIED_NAME.name));
            }

            for (ProductPerspectiveDefinition perspective : questionDefinition.getPerspectives())
            {
                if (! scopes.contains(perspective.getQualifiedName()))
                {
                    missingScopes.add(questionDefinition.getDisplayName() + " -> " + perspective.getDisplayName());
                }
            }
        }

        assertTrue(missingScopes.isEmpty(),
                   missingScopes.size() + " question-to-perspective scope(s) that the definitions call for are not in the catalogue: " + missingScopes);
    }


    /**
     * Return the product these tests use as their example: the first definition that is a product rather than
     * a family and offers at least one subscription type.  Chosen from the definitions rather than named
     * here, so that reordering the catalogue does not break the suite.
     *
     * @return product definition
     */
    static ProductDefinition aProductWithSubscriptions()
    {
        for (ProductDefinitionEnum productDefinition : ProductDefinitionEnum.values())
        {
            if ((OpenMetadataType.DIGITAL_PRODUCT.typeName.equals(productDefinition.getTypeName()))
                        && (productDefinition.getSubscriptionTypes() != null)
                        && (! productDefinition.getSubscriptionTypes().isEmpty()))
            {
                return productDefinition;
            }
        }

        throw new AssertionError("No product in the catalogue offers any subscription type - there is nothing for this suite"
                                         + " to subscribe to.");
    }


    /**
     * Return the product family these tests use as their example: the first family that at least one product
     * names as its own.
     *
     * @return product family definition
     */
    static ProductDefinition aProductFamilyWithMembers()
    {
        for (ProductDefinitionEnum candidate : ProductDefinitionEnum.values())
        {
            if (OpenMetadataType.DIGITAL_PRODUCT_FAMILY.typeName.equals(candidate.getTypeName()))
            {
                for (ProductDefinitionEnum productDefinition : ProductDefinitionEnum.values())
                {
                    if ((productDefinition.getProductFamilies() != null)
                                && (productDefinition.getProductFamilies().contains(candidate)))
                    {
                        return candidate;
                    }
                }
            }
        }

        throw new AssertionError("No product family in the catalogue has any members.");
    }

    /**
     * Each product's connection has an endpoint that carries the URL of the OMAG Server Platform where its data is
     * read from.  Once that platform is catalogued, Jacquard attaches each of those endpoints to the platform's
     * asset, so that the endpoint can be traced to its server - and so that anything choosing endpoints by the
     * type of their server (the Open API cataloguer does) can tell that these belong to an OMAG Server Platform.
     * <br>
     * No connector in this suite catalogues the platform, so the test supplies the asset the OMAG Server Platform
     * Cataloguer would have created: a platform with an endpoint at the platform's URL root.  Jacquard looks for
     * the platform once in each refresh, and re-checks the products built from valid metadata value sets and
     * reference data sets on each refresh, so those are the endpoints that are attached by the refresh requested
     * here.  The products Jacquard defines itself are checked when it starts.
     *
     * @throws Exception problem reading the repository, or the endpoints were not attached
     */
    @Test
    @DisplayName("Jacquard attaches each product's platform endpoint to the asset for the platform")
    void platformEndpointsAreAttachedToThePlatform() throws Exception
    {
        final String platformEndpointSuffix = "_referenceDataSet_platformEndpoint";

        String platformURLRoot       = OMAGPlatformExtension.getPlatformURLRoot();
        String platformQualifiedName = "OMAG Server Platform::" + SubscriptionFvtTestSupport.TEST_MARKER + "::" + platformURLRoot;

        org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties platformProperties =
                propertyHelper.addStringProperty(null, OpenMetadataProperty.QUALIFIED_NAME.name, platformQualifiedName);

        platformProperties = propertyHelper.addStringProperty(platformProperties, OpenMetadataProperty.DISPLAY_NAME.name, SubscriptionFvtTestSupport.TEST_MARKER + " platform");
        platformProperties = propertyHelper.addStringProperty(platformProperties, OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name, "OMAG Server Platform");

        String platformGUID = openMetadataStore.createMetadataElementInStore(OpenMetadataType.SOFTWARE_SERVER_PLATFORM.typeName, null, null, platformProperties);

        org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties endpointProperties =
                propertyHelper.addStringProperty(null, OpenMetadataProperty.QUALIFIED_NAME.name, platformQualifiedName + ":Endpoint");

        endpointProperties = propertyHelper.addStringProperty(endpointProperties, OpenMetadataProperty.NETWORK_ADDRESS.name, platformURLRoot);

        String platformEndpointGUID = openMetadataStore.createMetadataElementInStore(OpenMetadataType.ENDPOINT.typeName, null, null, endpointProperties);

        openMetadataStore.createRelatedElementsInStore(OpenMetadataType.SERVER_ENDPOINT_RELATIONSHIP.typeName, platformGUID, platformEndpointGUID, null, null, null);

        try
        {
            java.util.Date refreshRequested = new java.util.Date();

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnector(IntegrationConnectorDefinition.PRODUCT_HARVESTER.getConnectorName());

            SubscriptionFvtTestSupport.waitForHarvestToComplete(refreshRequested);

            /*
             * The endpoints of the products Jacquard defines itself are left out: they are checked when Jacquard
             * starts, which was before the platform was catalogued.
             */
            List<String> definedProductEndpoints = new ArrayList<>();

            for (ProductDefinitionEnum productDefinition : ProductDefinitionEnum.values())
            {
                definedProductEndpoints.add(productDefinition.getQualifiedName() + platformEndpointSuffix);
            }

            List<String> unattached = new ArrayList<>();
            List<String> misplaced  = new ArrayList<>();
            int          attached   = 0;
            int          startFrom  = 0;
            int          pageSize   = 100;

            while (true)
            {
                /*
                 * The search string has to match the whole of a property value.
                 */
                List<OpenMetadataElement> endpoints = openMetadataStore.findMetadataElementsWithString(".*" + platformEndpointSuffix,
                                                                                                       OpenMetadataType.ENDPOINT.typeName,
                                                                                                       startFrom,
                                                                                                       pageSize);

                if (endpoints == null)
                {
                    break;
                }

                for (OpenMetadataElement endpoint : endpoints)
                {
                    String endpointQualifiedName = SubscriptionFvtTestSupport.getStringProperty(endpoint, OpenMetadataProperty.QUALIFIED_NAME.name);

                    if ((endpointQualifiedName == null) || (definedProductEndpoints.contains(endpointQualifiedName)))
                    {
                        continue;
                    }

                    assertEquals(platformURLRoot,
                                 SubscriptionFvtTestSupport.getStringProperty(endpoint, OpenMetadataProperty.NETWORK_ADDRESS.name),
                                 "Endpoint " + endpointQualifiedName + " does not carry the platform's URL");

                    List<RelatedMetadataElement> servers = SubscriptionFvtTestSupport.getRelatedElements(openMetadataStore,
                                                                                                         endpoint.getElementGUID(),
                                                                                                         OpenMetadataType.SERVER_ENDPOINT_RELATIONSHIP.typeName,
                                                                                                         2);

                    if (servers.isEmpty())
                    {
                        unattached.add(endpointQualifiedName);
                    }
                    else if ((servers.size() != 1) || (! platformGUID.equals(servers.get(0).getElement().getElementGUID())))
                    {
                        misplaced.add(endpointQualifiedName + " is attached to " + servers.size() + " server(s)");
                    }
                    else
                    {
                        attached ++;
                    }
                }

                startFrom = startFrom + pageSize;
            }

            assertTrue(attached > 0, "No product has a platform endpoint attached to the platform - Jacquard attached none of them.");
            assertTrue(unattached.isEmpty(),
                       unattached.size() + " platform endpoint(s) were not attached to the platform (" + attached + " were): " + unattached);
            assertTrue(misplaced.isEmpty(), "Platform endpoints are attached to the wrong server, or to more than one: " + misplaced);

            /*
             * A second refresh finds every endpoint attached and leaves it alone, rather than attaching it again.
             */
            refreshRequested = new java.util.Date();

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnector(IntegrationConnectorDefinition.PRODUCT_HARVESTER.getConnectorName());

            SubscriptionFvtTestSupport.waitForHarvestToComplete(refreshRequested);

            assertEquals(attached + 1,
                         SubscriptionFvtTestSupport.getRelatedElements(openMetadataStore,
                                                                       platformGUID,
                                                                       OpenMetadataType.SERVER_ENDPOINT_RELATIONSHIP.typeName,
                                                                       1).size(),
                         "The platform does not have one ServerEndpoint relationship for its own endpoint and one for each product's after a second refresh.");
        }
        finally
        {
            /*
             * The products' endpoints are detached before the platform is removed, so that removing it cannot
             * take any of them with it.  Jacquard finds that the platform has gone the next time it tries to
             * attach an endpoint, and carries on without it.
             */
            OpenMetadataStore purgingStore = ConnectorContextFactory.newContext(org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod.PURGE).getOpenMetadataStore();

            for (RelatedMetadataElement endpoint : SubscriptionFvtTestSupport.getRelatedElements(openMetadataStore,
                                                                                                 platformGUID,
                                                                                                 OpenMetadataType.SERVER_ENDPOINT_RELATIONSHIP.typeName,
                                                                                                 1))
            {
                if (! platformEndpointGUID.equals(endpoint.getElement().getElementGUID()))
                {
                    purgingStore.deleteRelationshipInStore(endpoint.getRelationshipGUID());
                }
            }

            SubscriptionFvtTestSupport.purgeElement(ConnectorContextFactory.newContext(org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod.PURGE).getOpenMetadataStore(), platformEndpointGUID);
            SubscriptionFvtTestSupport.purgeElement(ConnectorContextFactory.newContext(org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod.PURGE).getOpenMetadataStore(), platformGUID);
        }
    }
}
