/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.viewservicesfvt;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adminservices.configuration.registration.ViewServiceDescription;
import org.odpi.openmetadata.commonservices.ffdc.rest.DeleteElementRequestBody;
import org.odpi.openmetadata.commonservices.ffdc.rest.NewRelationshipRequestBody;
import org.odpi.openmetadata.commonservices.ffdc.rest.VoidResponse;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.SoftwareServerPlatformProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.ConnectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.EndpointProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.ResourceConnectionProperties;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.odpi.openmetadata.viewservicesfvt.AssetMakerFvtSupport.named;
import static org.odpi.openmetadata.viewservicesfvt.AssetMakerFvtSupport.newElement;

/**
 * ViewServiceConnectionNameFVT checks that every view service request with a connectionName parameter uses it to
 * choose the connection to the asset it works with.
 * <br>
 * The requests are found from the platform's request mappings.  Each is sent to an asset with two connections:
 * one with a connector the request can use, and one with the wrong type of connector.  A request that opens the
 * wrong one is refused with a message naming the connector's class, which shows which connection was chosen.  Each
 * request must also have a strictConnectionName parameter, which refuses a name that neither connection has.  The
 * usable connections name servers and files that do not exist, so no request changes anything.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class ViewServiceConnectionNameFVT
{
    private static final ViewServiceClient connectionMaker = new ViewServiceClient(ViewServiceDescription.CONNECTION_MAKER);

    private static final String VIEW_SERVICE_PACKAGE = "org.odpi.openmetadata.viewservices";
    private static final String CSV_PROVIDER         = "org.odpi.openmetadata.adapters.connectors.datastore.csvfile.CSVTabularDataSetProvider";
    private static final String YAML_PROVIDER        = "org.odpi.openmetadata.adapters.connectors.secretsstore.yaml.YAMLSecretsStoreProvider";
    private static final String USABLE               = "usable";
    private static final String WRONG_TYPE           = "wrong-type";
    private static final String NO_SUCH_SERVER       = "viewServicesFvtNoSuchServer";
    private static final File   SECRETS_FILE         = new File("build/view-services-fvt-data/connection-name.omsecrets").getAbsoluteFile();

    /*
     * With two connections, a request that ignores the name has a one in 1024 chance of going unnoticed.
     */
    private static final int ATTEMPTS = 5;

    private static final Map<String, String> assetGUIDs      = new HashMap<>();
    private static final List<String>        connectionGUIDs = new ArrayList<>();
    private static final List<String>        endpointGUIDs   = new ArrayList<>();


    /**
     * Create an asset for each type of resource.  The key is the part of the request's URL that names the type.
     */
    @BeforeAll
    static void createAssets()
    {
        String platformURL = OMAGPlatformExtension.getPlatformURLRoot();

        createAsset("platforms", RuntimeManagerFvtSupport.PLATFORM_PROVIDER, platformURL, CSV_PROVIDER);
        createAsset("omag-servers", RuntimeManagerFvtSupport.METADATA_ACCESS_SERVER_PROVIDER, platformURL, RuntimeManagerFvtSupport.PLATFORM_PROVIDER);
        createAsset("metadata-access-stores", RuntimeManagerFvtSupport.METADATA_ACCESS_SERVER_PROVIDER, platformURL, RuntimeManagerFvtSupport.PLATFORM_PROVIDER);
        createAsset("cohort-members", RuntimeManagerFvtSupport.METADATA_ACCESS_SERVER_PROVIDER, platformURL, RuntimeManagerFvtSupport.PLATFORM_PROVIDER);
        createAsset("engine-hosts", RuntimeManagerFvtSupport.ENGINE_HOST_PROVIDER, platformURL, RuntimeManagerFvtSupport.PLATFORM_PROVIDER);
        createAsset("integration-daemons", RuntimeManagerFvtSupport.INTEGRATION_DAEMON_PROVIDER, platformURL, RuntimeManagerFvtSupport.PLATFORM_PROVIDER);
        createAsset("secrets-stores", YAML_PROVIDER, SECRETS_FILE.getPath(), RuntimeManagerFvtSupport.PLATFORM_PROVIDER);
        createAsset("tabular-data-sets", CSV_PROVIDER, "build/view-services-fvt-data/no-such-directory", RuntimeManagerFvtSupport.PLATFORM_PROVIDER);
    }


    @AfterAll
    static void cleanUp()
    {
        assetGUIDs.values().forEach(AssetMakerFvtSupport::delete);
        connectionGUIDs.forEach(guid -> connectionMaker.postUnchecked("/connections/" + guid + "/delete", new DeleteElementRequestBody(), VoidResponse.class));
        endpointGUIDs.forEach(guid -> connectionMaker.postUnchecked("/endpoints/" + guid + "/delete", new DeleteElementRequestBody(), VoidResponse.class));

        SECRETS_FILE.delete();
    }


    /**
     * Create a test for each request that has a connectionName parameter.
     *
     * @return tests
     */
    @TestFactory
    List<DynamicTest> connectionIsSelectedByName()
    {
        Map<String, DynamicTest> tests = new TreeMap<>();

        for (RequestMappingHandlerMapping mapping : OMAGPlatformExtension.getPlatformContext().getBeansOfType(RequestMappingHandlerMapping.class).values())
        {
            for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : mapping.getHandlerMethods().entrySet())
            {
                if ((entry.getValue().getBeanType().getPackageName().startsWith(VIEW_SERVICE_PACKAGE)) && (hasConnectionName(entry.getValue())))
                {
                    for (String pattern : entry.getKey().getPatternValues())
                    {
                        for (var method : entry.getKey().getMethodsCondition().getMethods())
                        {
                            String request = method.name() + " " + pattern;

                            tests.put(request, DynamicTest.dynamicTest(request, () -> checkRequest(HttpMethod.valueOf(method.name()), pattern)));
                        }
                    }
                }
            }
        }

        assertFalse(tests.isEmpty(), "no view service request has a connectionName parameter");

        return new ArrayList<>(tests.values());
    }


    private static boolean hasConnectionName(HandlerMethod handlerMethod)
    {
        for (MethodParameter parameter : handlerMethod.getMethodParameters())
        {
            if ((parameter.hasParameterAnnotation(RequestParam.class)) &&
                ("connectionName".equals(parameter.getParameter().getName())))
            {
                return true;
            }
        }

        return false;
    }


    /**
     * Send the request with each connection name.
     *
     * @param method HTTP method
     * @param pattern URL pattern from the request mapping
     */
    private static void checkRequest(HttpMethod method,
                                     String     pattern)
    {
        String resourceType = pattern.replaceFirst("^.*/([^/]+)/\\{(server|platform|secretsStore|tabularDataSet)GUID}.*$", "$1");
        String assetGUID    = assetGUIDs.get(resourceType);

        assertNotNull(assetGUID, "add an asset for " + resourceType);

        String url = OMAGPlatformExtension.getPlatformURLRoot() +
                pattern.replace("{serverName}", OMAGPlatformExtension.VIEW_SERVER_NAME)
                       .replace("{urlMarker}", ViewServiceDescription.AUTOMATED_CURATION.getViewServiceURLMarker())
                       .replaceFirst("\\{(server|platform|secretsStore|tabularDataSet)GUID}", assetGUID)
                       .replace("{connectorProviderClassName}", CSV_PROVIDER)
                       .replaceAll("\\{[^}]+}", "fvtUnknownName") +
                "?connectionName=";

        Object body           = (HttpMethod.POST.equals(method)) ? requestBody(pattern) : null;
        String wrongConnector = "platforms".equals(resourceType) ? "CSVTabularDataSetConnector" : "OMAGServerPlatformConnector";

        for (int i = 0; i < ATTEMPTS; i++)
        {
            JsonNode wrongType = send(method, url + WRONG_TYPE, body);

            assertEquals(400, wrongType.path("relatedHTTPCode").asInt(), "the connection with the wrong type of connector was not used: " + wrongType);
            assertTrue(wrongType.path("exceptionErrorMessage").asText().contains(wrongConnector), "unexpected refusal: " + wrongType);

            JsonNode usable = send(method, url + USABLE, body);

            assertFalse(usable.path("exceptionErrorMessage").asText().contains(wrongConnector), "the usable connection was not used: " + usable);
        }

        /*
         * A strict request is refused if the name does not match, and works as before if it does.
         */
        JsonNode unknown = send(method, url + "unknown&strictConnectionName=true", body);

        assertEquals("OMAG-GENERIC-HANDLERS-404-005", unknown.path("exceptionErrorMessageId").asText(), "the unknown name was not refused: " + unknown);

        JsonNode wrongType = send(method, url + WRONG_TYPE + "&strictConnectionName=true", body);

        assertTrue(wrongType.path("exceptionErrorMessage").asText().contains(wrongConnector), "unexpected refusal: " + wrongType);
    }


    private static JsonNode send(HttpMethod method,
                                 String     url,
                                 Object     requestBody)
    {
        HttpHeaders headers = new HttpHeaders();

        if (requestBody != null)
        {
            headers.setContentType((requestBody instanceof String) ? MediaType.TEXT_PLAIN : MediaType.APPLICATION_JSON);
        }

        JsonNode response = new RestTemplate().exchange(url, method, new HttpEntity<>(requestBody, headers), JsonNode.class).getBody();

        assertNotNull(response, method + " " + url + " returned no response");

        return response;
    }


    /**
     * Return a valid request body.  Requests that are not listed accept an empty one.
     *
     * @param pattern URL pattern from the request mapping
     * @return string, or map to send as JSON
     */
    private static Object requestBody(String pattern)
    {
        String request = pattern.substring(pattern.indexOf("GUID}") + 5);

        return switch (request)
        {
            case "/client-side-secret/save" -> Map.of("class", "SecretsCollectionRequestBody",
                                                      "secretsCollection", Map.of("collectionName", "fvtCollection"));
            case "/client-side-secret/delete" -> Map.of("class", "NameRequestBody", "name", "fvtCollection");
            case "/integration-connectors/refresh",
                 "/integration-connectors/restart" -> Map.of("class", "NameRequestBody", "name", "fvtUnknownName");
            case "/integration-connectors/configuration-properties" -> Map.of("class", "ConnectorConfigPropertiesRequestBody",
                                                                              "connectorName", "fvtUnknownName",
                                                                              "configurationProperties", Map.of("fvtProperty", "fvtValue"));
            case "/integration-connectors/{connectorName}/endpoint-network-address" -> Map.of("class", "StringRequestBody",
                                                                                              "string", "https://localhost:9443");
            case "/integration-connectors/{connectorName}/connection" -> Map.of("class", "Connection", "displayName", "fvtConnection");
            case "/open-lineage-events/publish-event" -> Map.of("eventType", "START",
                                                                "eventTime", "2026-12-22T10:00:00.000Z",
                                                                "producer", "https://github.com/odpi/egeria/view-services-fvt",
                                                                "run", Map.of("runId", UUID.randomUUID().toString()),
                                                                "job", Map.of("namespace", "view-services-fvt", "name", "connection-name-fvt"));
            case "/instance/load/open-metadata-archives/archive-content" -> Map.of("class", "OpenMetadataArchive");
            case "/user-accounts" -> Map.of("class", "UserAccountRequestBody",
                                            "userAccount", Map.of("userId", "fvtUnknownName"));
            case "/security-access-control" -> Map.of("class", "SecurityAccessControlRequestBody",
                                                      "securityAccessControl", Map.of("controlName", "fvtUnknownName"));
            case "/data-contracts/publish-document" -> Map.of("apiVersion", "v3.1.0", "kind", "DataContract", "id", "fvt", "version", "1.0.0", "status", "active");
            case "/data-products/publish-document" -> Map.of("apiVersion", "v1.0.0", "kind", "DataProduct", "id", "fvt", "version", "1.0.0", "status", "active");
            case "/data-contracts/publish-document-string",
                 "/data-products/publish-document-string",
                 "/dcat/publish-document",
                 "/open-lineage-events/publish-event-string",
                 "/instance/load/open-metadata-archives/file" -> "fvt";
            case "/cohorts/{cohortName}/connect",
                 "/cohorts/{cohortName}/disconnect",
                 "/cohorts/{cohortName}/unregister" -> Map.of("class", "NullRequestBody");
            default -> null;
        };
    }


    /**
     * Create an asset with a usable connection and one with the wrong type of connector.
     */
    private static void createAsset(String resourceType,
                                    String usableProvider,
                                    String usableNetworkAddress,
                                    String wrongTypeProvider)
    {
        String identifier = "connection-name-" + resourceType;
        String assetGUID;

        /*
         * Only the platform requests check the type of the asset.
         */
        if ("platforms".equals(resourceType))
        {
            assetGUID = AssetMakerFvtSupport.createAsset(named(new SoftwareServerPlatformProperties(), "SoftwareServerPlatform", identifier));
        }
        else
        {
            assetGUID = AssetMakerFvtSupport.createAsset(named(new DataFileProperties(), "DataFile", identifier));
        }

        assetGUIDs.put(resourceType, assetGUID);

        attachConnection(assetGUID, resourceType, USABLE, usableProvider, usableNetworkAddress);
        attachConnection(assetGUID, resourceType, WRONG_TYPE, wrongTypeProvider, OMAGPlatformExtension.getPlatformURLRoot());
    }


    private static void attachConnection(String assetGUID,
                                         String resourceType,
                                         String connectionName,
                                         String providerClassName,
                                         String networkAddress)
    {
        String identifier = "connection-name-" + resourceType + "-" + connectionName;

        EndpointProperties endpointProperties = named(new EndpointProperties(), "Endpoint", identifier);

        endpointProperties.setNetworkAddress(networkAddress);

        String endpointGUID = connectionMaker.create("/endpoints", newElement(endpointProperties));

        endpointGUIDs.add(endpointGUID);

        ConnectionProperties connectionProperties = named(new ConnectionProperties(), "Connection", identifier);

        connectionProperties.setConfigurationProperties(Map.of("serverName", NO_SUCH_SERVER));

        String connectionGUID = connectionMaker.create("/connections", newElement(connectionProperties));

        connectionGUIDs.add(connectionGUID);

        connectionMaker.call("/connections/" + connectionGUID + "/connector-types/" + RuntimeManagerFvtSupport.connectorTypeGUID(providerClassName) + "/attach",
                             new NewRelationshipRequestBody());
        connectionMaker.call("/connections/" + connectionGUID + "/endpoints/" + endpointGUID + "/attach", new NewRelationshipRequestBody());

        ResourceConnectionProperties properties = new ResourceConnectionProperties();

        properties.setConnectionName(connectionName);

        NewRelationshipRequestBody requestBody = new NewRelationshipRequestBody();

        requestBody.setProperties(properties);

        connectionMaker.call("/elements/" + assetGUID + "/connections/" + connectionGUID + "/attach", requestBody);
    }
}
