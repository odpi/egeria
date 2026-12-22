/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.integration.context.IntegrationContext;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassification;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.util.Date;
import java.util.HashMap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;


/**
 * A file may already have been catalogued by another process under a different style of qualified name.  These tests
 * check that such a file is recognized by its path name rather than being catalogued a second time.
 */
public class CatalogFileByPathNameTest
{
    private static final String PATH_NAME      = "/data-lake/week1.csv";
    private static final String QUALIFIED_NAME = "CSVFile::" + PATH_NAME;

    private AssetClient               fileClient;
    private DataFilesMonitorForTarget monitor;


    /**
     * Default constructor
     */
    public CatalogFileByPathNameTest()
    {
    }


    /**
     * Set up a monitor over mocked clients.
     *
     * @throws Exception not expected
     */
    @BeforeMethod
    public void setUpMonitor() throws Exception
    {
        DataFilesMonitorIntegrationConnector connector          = mock(DataFilesMonitorIntegrationConnector.class);
        IntegrationContext                   integrationContext = mock(IntegrationContext.class);
        FileClassifier                       fileClassifier     = mock(FileClassifier.class);
        FileClassification                   classification     = mock(FileClassification.class);

        fileClient = mock(AssetClient.class);

        connector.integrationContext = integrationContext;

        when(connector.isActive()).thenReturn(true);
        when(integrationContext.getAssetClient(any())).thenReturn(fileClient);
        when(integrationContext.getFileClassifier(any(), any(), any())).thenReturn(fileClassifier);
        when(fileClassifier.classifyFile(any(File.class))).thenReturn(classification);
        when(classification.getQualifiedName()).thenReturn(QUALIFIED_NAME);
        when(classification.getCanonicalPathName()).thenReturn(PATH_NAME);
        when(classification.getAssetTypeName()).thenReturn("CSVFile");
        when(fileClient.getGetOptions()).thenReturn(new GetOptions());

        monitor = spy(new DataFilesMonitorForTarget("test", "test", "/data-lake", null, null, DeleteMethod.SOFT_DELETE, new HashMap<>(), null, null, connector, mock(AuditLog.class)));

        doReturn("new-file-guid").when(monitor).addDataFileToCatalog(any(), any(), any(), any(), any());
    }


    private OpenMetadataRootElement file(String guid)
    {
        ElementHeader           header     = new ElementHeader();
        DataFileProperties      properties = new DataFileProperties();
        OpenMetadataRootElement element    = new OpenMetadataRootElement();

        header.setGUID(guid);
        properties.setPathName(PATH_NAME);
        properties.setStoreUpdateTime(new Date());
        element.setElementHeader(header);
        element.setProperties(properties);

        return element;
    }


    /**
     * The entry created by another process is used.
     *
     * @throws Exception not expected
     */
    @Test
    public void testFileFoundByPathNameIsNotCataloguedAgain() throws Exception
    {
        OpenMetadataRootElement pipelineFile = this.file("pipeline-file-guid");

        when(fileClient.getAssetByUniqueName(eq(PATH_NAME), eq(OpenMetadataProperty.PATH_NAME.name), any())).thenReturn(pipelineFile);

        assertEquals(monitor.catalogFile(new File(PATH_NAME), "test"), "pipeline-file-guid");
        verify(monitor, never()).addDataFileToCatalog(any(), any(), any(), any(), any());
    }


    /**
     * The path name is only needed if the qualified name is not known.
     *
     * @throws Exception not expected
     */
    @Test
    public void testQualifiedNameIsUsedFirst() throws Exception
    {
        OpenMetadataRootElement ownFile = this.file("own-file-guid");

        when(fileClient.getAssetByUniqueName(eq(QUALIFIED_NAME), eq(OpenMetadataProperty.QUALIFIED_NAME.name), any())).thenReturn(ownFile);

        assertEquals(monitor.catalogFile(new File(PATH_NAME), "test"), "own-file-guid");
        verify(fileClient, never()).getAssetByUniqueName(any(), eq(OpenMetadataProperty.PATH_NAME.name), any());
    }


    /**
     * A file that is not known by either name is catalogued.
     *
     * @throws Exception not expected
     */
    @Test
    public void testUnknownFileIsCatalogued() throws Exception
    {
        assertEquals(monitor.catalogFile(new File(PATH_NAME), "test"), "new-file-guid");
    }


    /**
     * If the path name matches more than one entry, another is not added.
     *
     * @throws Exception not expected
     */
    @Test
    public void testAmbiguousPathNameDoesNotAddAnotherEntry() throws Exception
    {
        when(fileClient.getAssetByUniqueName(eq(PATH_NAME), eq(OpenMetadataProperty.PATH_NAME.name), any())).thenThrow(new RuntimeException("Multiple DataFile entities"));

        assertNull(monitor.catalogFile(new File(PATH_NAME), "test"));
        verify(monitor, never()).addDataFileToCatalog(any(), any(), any(), any(), any());
    }
}
