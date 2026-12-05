/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.viewservicesfvt;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.commonservices.ffdc.rest.FilterRequestBody;
import org.odpi.openmetadata.commonservices.ffdc.rest.ResultsRequestBody;
import org.odpi.openmetadata.commonservices.ffdc.rest.TemplateRequestBody;
import org.odpi.openmetadata.commonservices.ffdc.rest.UpdateWithTemplateRequestBody;
import org.odpi.openmetadata.frameworks.openmetadata.controls.GenericAssetTemplateType;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataStoreProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.SoftwareServerProperties;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.PlaceholderPropertyType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.viewservices.automatedcuration.properties.CatalogTemplate;
import org.odpi.openmetadata.viewservices.automatedcuration.properties.TechnologyTypeReport;
import org.odpi.openmetadata.frameworkservices.omf.rest.RelatedMetadataElementListResponse;
import org.odpi.openmetadata.viewservices.automatedcuration.rest.TechnologyTypeReportResponse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.odpi.openmetadata.viewservicesfvt.OptionsWriteSupport.automatedCuration;
import static org.odpi.openmetadata.viewservicesfvt.OptionsWriteSupport.classificationNames;
import static org.odpi.openmetadata.viewservicesfvt.OptionsWriteSupport.metadataExpert;
import static org.odpi.openmetadata.viewservicesfvt.OptionsWriteSupport.purgeAll;
import static org.odpi.openmetadata.viewservicesfvt.OptionsWriteSupport.raw;
import static org.odpi.openmetadata.viewservicesfvt.OptionsWriteSupport.refusal;
import static org.odpi.openmetadata.viewservicesfvt.OptionsWriteSupport.string;

/**
 * AutomatedCurationGenericTemplatesFVT covers the Core Content Pack's catalog templates for generic assets
 * (Software Server, Data Set, Deployed API and so on - see GenericAssetTemplateType) and updating an element
 * through a template with Automated Curation's updateElementFromTemplate request.
 * <br>
 * Dr.Egeria finds a technology type's template from the technology type report and creates elements from it
 * with createElementFromTemplate, so the first test checks every generic template that way - including the
 * software capability, endpoint and connection that come with it, and that every placeholder the template uses is
 * declared, so nothing is left unresolved when a caller supplies them all.  The rest check the
 * update: placeholder values are substituted, a template property whose placeholder has no value leaves the
 * element's own value alone, properties in the request body win over the template's, the element keeps its
 * qualified name, the template's Template classification is not copied, mergeUpdate=false replaces the
 * element's properties, and a placeholder supplied with a null value clears its property.
 */
@ExtendWith(OMAGPlatformExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class AutomatedCurationGenericTemplatesFVT
{
    private static final List<String> created = new ArrayList<>();

    /**
     * The network address supplied for the templates that create an endpoint.
     */
    private static final String networkAddress = "https://fvt.example.com:9443";


    /**
     * Remove everything the tests created.
     */
    @AfterAll
    static void cleanUp()
    {
        purgeAll(created);
    }


    /**
     * Every generic technology type lists its template, and an element created from the template has the
     * template's open metadata type, the technology type as its deployed implementation type and the placeholder
     * values in its properties.
     */
    @Test
    @Order(1)
    void everyGenericTemplateCreatesItsAsset()
    {
        List<String> failures = new ArrayList<>();

        for (GenericAssetTemplateType templateType : GenericAssetTemplateType.values())
        {
            String technologyType = templateType.getDeployedImplementationType().getDeployedImplementationType();

            TechnologyTypeReport report = automatedCuration.post("/technology-types/by-name",
                                                                 filter(technologyType),
                                                                 TechnologyTypeReportResponse.class).getElement();

            if (report == null)
            {
                failures.add(technologyType + ": no technology type report");
                continue;
            }

            if (! listsTemplate(report, templateType.getTemplateGUID()))
            {
                failures.add(technologyType + ": the technology type report does not list template " + templateType.getTemplateGUID());
            }

            String displayName = name(templateType.name());
            String guid        = createFromTemplate(templateType, displayName, "Created from the " + technologyType + " template", "V1.0");

            OpenMetadataElement element = raw(guid);

            checkResolved(failures, technologyType, "the asset", element);
            checkRelatedElements(failures, templateType, element);

            check(failures, technologyType, "type", templateType.getTypeName(), element.getType().getTypeName());
            check(failures, technologyType, "qualifiedName", technologyType + "::" + displayName, string(element, OpenMetadataProperty.QUALIFIED_NAME.name));
            check(failures, technologyType, "displayName", displayName, string(element, OpenMetadataProperty.DISPLAY_NAME.name));
            check(failures, technologyType, "description", "Created from the " + technologyType + " template", string(element, OpenMetadataProperty.DESCRIPTION.name));
            check(failures, technologyType, "versionIdentifier", "V1.0", string(element, OpenMetadataProperty.VERSION_IDENTIFIER.name));
            check(failures, technologyType, "deployedImplementationType", technologyType, string(element, OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name));

            if (classificationNames(element).contains(OpenMetadataType.TEMPLATE_CLASSIFICATION.typeName))
            {
                failures.add(technologyType + ": the new element is classified as a Template");
            }
        }

        assertTrue(failures.isEmpty(), "generic catalog templates: " + failures);
    }


    /**
     * Check the elements that come with an asset created from a generic template.  A server or platform has a
     * software capability and an endpoint, and every template that declares a network address has a connection
     * whose endpoint holds it.
     *
     * @param failures list of failures
     * @param templateType template
     * @param element new asset
     */
    private static void checkRelatedElements(List<String>             failures,
                                             GenericAssetTemplateType templateType,
                                             OpenMetadataElement      element)
    {
        String technologyType = templateType.getDeployedImplementationType().getDeployedImplementationType();
        String guid           = element.getElementGUID();

        boolean isServer    = declares(templateType, PlaceholderProperty.SERVER_NAME);
        boolean isConnected = declares(templateType, PlaceholderProperty.NETWORK_ADDRESS);

        if (isServer)
        {
            List<OpenMetadataElement> capabilities = related(guid, OpenMetadataType.SUPPORTED_SOFTWARE_CAPABILITY_RELATIONSHIP.typeName);
            List<OpenMetadataElement> endpoints    = related(guid, OpenMetadataType.SERVER_ENDPOINT_RELATIONSHIP.typeName);

            if (capabilities.size() != 1)
            {
                failures.add(technologyType + ": " + capabilities.size() + " software capabilities rather than 1");
            }

            for (OpenMetadataElement capability : capabilities)
            {
                checkResolved(failures, technologyType, "the software capability", capability);
            }

            if (endpoints.size() != 1)
            {
                failures.add(technologyType + ": " + endpoints.size() + " server endpoints rather than 1");
            }
        }

        List<OpenMetadataElement> connections = related(guid, OpenMetadataType.RESOURCE_CONNECTION_RELATIONSHIP.typeName);

        if (! isConnected)
        {
            if (! connections.isEmpty())
            {
                failures.add(technologyType + ": has a connection but the template does not declare a network address");
            }

            return;
        }

        if (connections.size() != 1)
        {
            failures.add(technologyType + ": " + connections.size() + " connections rather than 1");
            return;
        }

        OpenMetadataElement connection = connections.get(0);

        checkResolved(failures, technologyType, "the connection", connection);

        List<OpenMetadataElement> endpoints = related(connection.getElementGUID(), OpenMetadataType.CONNECT_TO_ENDPOINT_RELATIONSHIP.typeName);

        if (endpoints.size() != 1)
        {
            failures.add(technologyType + ": the connection has " + endpoints.size() + " endpoints rather than 1");
        }
        else
        {
            checkResolved(failures, technologyType, "the endpoint", endpoints.get(0));
            check(failures, technologyType, "endpoint networkAddress", networkAddress,
                  string(endpoints.get(0), OpenMetadataProperty.NETWORK_ADDRESS.name));
        }

        List<OpenMetadataElement> secretsStores = related(connection.getElementGUID(), OpenMetadataType.EMBEDDED_CONNECTION_RELATIONSHIP.typeName);

        if (secretsStores.size() != 1)
        {
            failures.add(technologyType + ": the connection has " + secretsStores.size() + " embedded secrets store connections rather than 1");
        }
        else
        {
            checkResolved(failures, technologyType, "the secrets store connection", secretsStores.get(0));
        }
    }


    /**
     * Return whether a template declares a placeholder.
     *
     * @param templateType template
     * @param placeholderProperty placeholder
     * @return boolean
     */
    private static boolean declares(GenericAssetTemplateType templateType,
                                    PlaceholderProperty      placeholderProperty)
    {
        for (PlaceholderPropertyType placeholderPropertyType : templateType.getPlaceholders())
        {
            if (placeholderProperty.getName().equals(placeholderPropertyType.getName()))
            {
                return true;
            }
        }

        return false;
    }


    /**
     * Record a failure if an element still has an unresolved placeholder in its properties.  The test supplies a
     * value for every placeholder that the template declares, so one left behind is a placeholder that the
     * template uses without declaring it.
     *
     * @param failures list of failures
     * @param technologyType technology type being checked
     * @param elementDescription which element is being checked
     * @param element element to check
     */
    private static void checkResolved(List<String>        failures,
                                      String              technologyType,
                                      String              elementDescription,
                                      OpenMetadataElement element)
    {
        String properties = String.valueOf(element.getElementProperties());

        if (properties.contains("~{"))
        {
            failures.add(technologyType + ": " + elementDescription + " has an unresolved placeholder: " + properties);
        }
    }


    /**
     * Return the elements linked to an element by a relationship type.
     *
     * @param elementGUID starting element
     * @param relationshipTypeName relationship type
     * @return related elements
     */
    private static List<OpenMetadataElement> related(String elementGUID,
                                                     String relationshipTypeName)
    {
        RelatedMetadataElementListResponse response = metadataExpert.post("/related-elements/" + elementGUID + "/type/" + relationshipTypeName,
                                                                          new ResultsRequestBody(),
                                                                          RelatedMetadataElementListResponse.class);
        List<OpenMetadataElement> elements = new ArrayList<>();

        if ((response.getRelatedElementList() != null) && (response.getRelatedElementList().getElementList() != null))
        {
            for (RelatedMetadataElement relatedMetadataElement : response.getRelatedElementList().getElementList())
            {
                elements.add(relatedMetadataElement.getElement());
            }
        }

        return elements;
    }


    /**
     * Updating an element through its template substitutes the new placeholder values.  The element keeps its
     * qualified name, a property whose placeholder has no value (versionIdentifier) keeps the element's value,
     * and the template's Template classification is not copied.
     */
    @Test
    @Order(2)
    void updateThroughTemplateSubstitutesPlaceholders()
    {
        GenericAssetTemplateType templateType  = GenericAssetTemplateType.SOFTWARE_SERVER_TEMPLATE;
        String                   displayName   = name("update-server");
        String                   guid          = createFromTemplate(templateType, displayName, "Original description", "V1.0");
        String                   qualifiedName = string(raw(guid), OpenMetadataProperty.QUALIFIED_NAME.name);

        UpdateWithTemplateRequestBody requestBody = new UpdateWithTemplateRequestBody();

        requestBody.setMergeUpdate(true);
        requestBody.setPlaceholderPropertyValues(Map.of("serverName", "Renamed server",
                                                        "description", "Updated through the template"));

        automatedCuration.call(updatePath(templateType, guid), requestBody);

        OpenMetadataElement element = raw(guid);

        assertEquals(qualifiedName, string(element, OpenMetadataProperty.QUALIFIED_NAME.name), "the update changed the element's qualified name");
        assertEquals("Renamed server", string(element, OpenMetadataProperty.DISPLAY_NAME.name));
        assertEquals("Updated through the template", string(element, OpenMetadataProperty.DESCRIPTION.name));
        assertEquals("V1.0", string(element, OpenMetadataProperty.VERSION_IDENTIFIER.name),
                     "a template property with no placeholder value overwrote the element's value");
        assertEquals(templateType.getDeployedImplementationType().getDeployedImplementationType(),
                     string(element, OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name));
        assertFalse(classificationNames(element).contains(OpenMetadataType.TEMPLATE_CLASSIFICATION.typeName),
                    "the update copied the template's Template classification");
    }


    /**
     * Properties in the request body take precedence over the template's resolved values.
     */
    @Test
    @Order(3)
    void requestPropertiesWinOverTheTemplate()
    {
        GenericAssetTemplateType templateType = GenericAssetTemplateType.SOFTWARE_SERVER_TEMPLATE;
        String                   guid         = createFromTemplate(templateType, name("override-server"), "Original description", "V1.0");

        SoftwareServerProperties properties = new SoftwareServerProperties();

        properties.setDescription("Description from the request");

        UpdateWithTemplateRequestBody requestBody = new UpdateWithTemplateRequestBody();

        requestBody.setMergeUpdate(true);
        requestBody.setPlaceholderPropertyValues(Map.of("description", "Description from the placeholder",
                                                        "versionIdentifier", "V2.0"));
        requestBody.setProperties(properties);

        automatedCuration.call(updatePath(templateType, guid), requestBody);

        OpenMetadataElement element = raw(guid);

        assertEquals("Description from the request", string(element, OpenMetadataProperty.DESCRIPTION.name));
        assertEquals("V2.0", string(element, OpenMetadataProperty.VERSION_IDENTIFIER.name));
    }


    /**
     * With mergeUpdate=false the element's properties are replaced by the template's: a property the template
     * leaves unresolved is removed, but the element keeps its qualified name.
     */
    @Test
    @Order(4)
    void replaceUpdateThroughTemplate()
    {
        GenericAssetTemplateType templateType  = GenericAssetTemplateType.DATA_SET_TEMPLATE;
        String                   guid          = createFromTemplate(templateType, name("replace-data-set"), "Original description", "V1.0");
        String                   qualifiedName = string(raw(guid), OpenMetadataProperty.QUALIFIED_NAME.name);

        UpdateWithTemplateRequestBody requestBody = new UpdateWithTemplateRequestBody();

        requestBody.setMergeUpdate(false);
        requestBody.setPlaceholderPropertyValues(Map.of("displayName", "Replaced data set"));

        automatedCuration.call(updatePath(templateType, guid), requestBody);

        OpenMetadataElement element = raw(guid);

        assertEquals(qualifiedName, string(element, OpenMetadataProperty.QUALIFIED_NAME.name), "the replace changed the element's qualified name");
        assertEquals("Replaced data set", string(element, OpenMetadataProperty.DISPLAY_NAME.name));
        assertNull(string(element, OpenMetadataProperty.DESCRIPTION.name), "the replace kept a property the template did not resolve");
        assertNull(string(element, OpenMetadataProperty.VERSION_IDENTIFIER.name), "the replace kept a property the template did not resolve");
    }


    /**
     * A placeholder supplied with a null value clears the property on a merge update.  The properties whose
     * placeholders are not supplied keep their values.
     */
    @Test
    @Order(5)
    void nullPlaceholderClearsThePropertyOnAMergeUpdate()
    {
        GenericAssetTemplateType templateType  = GenericAssetTemplateType.SOFTWARE_SERVER_TEMPLATE;
        String                   guid          = createFromTemplate(templateType, name("clear-server"), "Original description", "V1.0");
        String                   qualifiedName = string(raw(guid), OpenMetadataProperty.QUALIFIED_NAME.name);

        SoftwareServerProperties resourceNameProperties = new SoftwareServerProperties();

        resourceNameProperties.setResourceName("server-resource");

        UpdateWithTemplateRequestBody setUpRequestBody = new UpdateWithTemplateRequestBody();

        setUpRequestBody.setMergeUpdate(true);
        setUpRequestBody.setProperties(resourceNameProperties);

        automatedCuration.call(updatePath(templateType, guid), setUpRequestBody);

        Map<String, String> placeholders = new HashMap<>();

        placeholders.put("description", null);

        UpdateWithTemplateRequestBody requestBody = new UpdateWithTemplateRequestBody();

        requestBody.setMergeUpdate(true);
        requestBody.setPlaceholderPropertyValues(placeholders);

        automatedCuration.call(updatePath(templateType, guid), requestBody);

        OpenMetadataElement element = raw(guid);

        assertNull(string(element, OpenMetadataProperty.DESCRIPTION.name), "a null placeholder value did not clear the description");
        assertEquals(qualifiedName, string(element, OpenMetadataProperty.QUALIFIED_NAME.name));
        assertEquals("V1.0", string(element, OpenMetadataProperty.VERSION_IDENTIFIER.name),
                     "a placeholder that was not supplied changed the element's value");
        assertEquals("server-resource", string(element, OpenMetadataProperty.RESOURCE_NAME.name),
                     "clearing one property removed another whose placeholder was not supplied");
        assertEquals(templateType.getDeployedImplementationType().getDeployedImplementationType(),
                     string(element, OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name));
    }


    /**
     * A null placeholder value clears the property on a replace too, and a property in the request body still
     * wins over it.
     */
    @Test
    @Order(6)
    void nullPlaceholderOnAReplaceAndRequestOverride()
    {
        GenericAssetTemplateType templateType  = GenericAssetTemplateType.DATA_STORE_TEMPLATE;
        String                   guid          = createFromTemplate(templateType, name("clear-data-store"), "Original description", "V1.0");
        String                   qualifiedName = string(raw(guid), OpenMetadataProperty.QUALIFIED_NAME.name);

        Map<String, String> placeholders = new HashMap<>();

        placeholders.put("displayName", "Replaced data store");
        placeholders.put("versionIdentifier", null);
        placeholders.put("description", null);

        DataStoreProperties properties = new DataStoreProperties();

        properties.setDescription("Description from the request");

        UpdateWithTemplateRequestBody requestBody = new UpdateWithTemplateRequestBody();

        requestBody.setMergeUpdate(false);
        requestBody.setPlaceholderPropertyValues(placeholders);
        requestBody.setProperties(properties);

        automatedCuration.call(updatePath(templateType, guid), requestBody);

        OpenMetadataElement element = raw(guid);

        assertEquals(qualifiedName, string(element, OpenMetadataProperty.QUALIFIED_NAME.name));
        assertEquals("Replaced data store", string(element, OpenMetadataProperty.DISPLAY_NAME.name));
        assertNull(string(element, OpenMetadataProperty.VERSION_IDENTIFIER.name), "a null placeholder value did not clear the version identifier");
        assertEquals("Description from the request", string(element, OpenMetadataProperty.DESCRIPTION.name),
                     "a null placeholder value won over the request's property");
    }


    /**
     * An update from an unknown template is refused and leaves the element unchanged.
     */
    @Test
    @Order(7)
    void updateFromUnknownTemplateIsRefused()
    {
        String guid = createFromTemplate(GenericAssetTemplateType.DATA_VALUE_TEMPLATE, name("refused-data-value"), "Original description", "V1.0");

        UpdateWithTemplateRequestBody requestBody = new UpdateWithTemplateRequestBody();

        requestBody.setPlaceholderPropertyValues(Map.of("description", "Should not be applied"));

        String reason = refusal(automatedCuration, "/catalog-templates/00000000-0000-0000-0000-000000000000/update-element/" + guid, requestBody);

        assertFalse(reason.isEmpty(), "the update from an unknown template was refused without a reason");
        assertEquals("Original description", string(raw(guid), OpenMetadataProperty.DESCRIPTION.name));
    }


    /**
     * Create an element from a generic template, supplying a value for every placeholder it declares.  The
     * server and platform templates are named by their server name, so it is given the display name.
     *
     * @param templateType template
     * @param displayName display name placeholder value
     * @param description description placeholder value
     * @param versionIdentifier version identifier placeholder value
     * @return guid of the new element
     */
    private static String createFromTemplate(GenericAssetTemplateType templateType,
                                             String                   displayName,
                                             String                   description,
                                             String                   versionIdentifier)
    {
        Map<String, String> placeholders = new HashMap<>();

        for (PlaceholderPropertyType placeholderPropertyType : templateType.getPlaceholders())
        {
            placeholders.put(placeholderPropertyType.getName(), "fvt-" + placeholderPropertyType.getName());
        }

        placeholders.put(PlaceholderProperty.DISPLAY_NAME.getName(), displayName);
        placeholders.put(PlaceholderProperty.SERVER_NAME.getName(), displayName);
        placeholders.put(PlaceholderProperty.DESCRIPTION.getName(), description);
        placeholders.put(PlaceholderProperty.VERSION_IDENTIFIER.getName(), versionIdentifier);
        placeholders.put(PlaceholderProperty.NETWORK_ADDRESS.getName(), networkAddress);

        TemplateRequestBody requestBody = new TemplateRequestBody();

        requestBody.setTemplateGUID(templateType.getTemplateGUID());
        requestBody.setIsOwnAnchor(true);
        requestBody.setPlaceholderPropertyValues(placeholders);

        String guid = automatedCuration.create("/catalog-templates/new-element", requestBody);

        created.add(guid);

        return guid;
    }


    /**
     * Return the path of the update-from-template request.
     *
     * @param templateType template
     * @param elementGUID element to update
     * @return path
     */
    private static String updatePath(GenericAssetTemplateType templateType,
                                     String                   elementGUID)
    {
        return "/catalog-templates/" + templateType.getTemplateGUID() + "/update-element/" + elementGUID;
    }


    /**
     * Return a display name that is unique to this run.
     *
     * @param name base name
     * @return display name
     */
    private static String name(String name)
    {
        return ViewServicesFvtTestSupport.runSearchString() + "::" + name;
    }


    /**
     * Return whether a technology type report lists a template.
     *
     * @param report technology type report
     * @param templateGUID template
     * @return boolean
     */
    private static boolean listsTemplate(TechnologyTypeReport report,
                                         String               templateGUID)
    {
        if (report.getCatalogTemplates() != null)
        {
            for (CatalogTemplate catalogTemplate : report.getCatalogTemplates())
            {
                if (templateGUID.equals(catalogTemplate.getTemplateGUID()) ||
                        ((catalogTemplate.getRelatedElement() != null) && (catalogTemplate.getRelatedElement().getElementHeader() != null) &&
                                 templateGUID.equals(catalogTemplate.getRelatedElement().getElementHeader().getGUID())))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Record a failure if a value is not as expected.
     *
     * @param failures list of failures
     * @param technologyType technology type being checked
     * @param propertyName property being checked
     * @param expected expected value
     * @param actual actual value
     */
    private static void check(List<String> failures,
                              String       technologyType,
                              String       propertyName,
                              String       expected,
                              String       actual)
    {
        if (! expected.equals(actual))
        {
            failures.add(technologyType + ": " + propertyName + " is " + actual + " not " + expected);
        }
    }


    /**
     * Return a filter request body.
     *
     * @param filter filter string
     * @return request body
     */
    private static FilterRequestBody filter(String filter)
    {
        FilterRequestBody requestBody = new FilterRequestBody();

        requestBody.setFilter(filter);

        return requestBody;
    }
}
