/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * XDMFExtractor reads an XDMF file (.xdmf or .xmf), the XML description of a mesh and its fields whose values
 * are held in a companion HDF5 file.  It reports each grid with its topology and geometry, each attribute
 * (field) with its type and where it is centred, and the files that the data items refer to.
 */
public class XDMFExtractor extends XMLFormatExtractor
{
    /**
     * Default constructor
     */
    public XDMFExtractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "XDMF";
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isManifest()
    {
        return false;
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public boolean accepts(File file)
    {
        String name = lowerCaseName(file);

        return (name.endsWith(".xdmf")) || (name.endsWith(".xmf"));
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public FormatMetadata extract(File file,
                                  long byteBudget) throws IOException
    {
        FormatMetadata metadata = newMetadata(file);
        Document       document = readXML(file, byteBudget, metadata);

        if (document == null)
        {
            return metadata;
        }

        Element xdmf = document.getDocumentElement();

        if ((xdmf == null) || (! "Xdmf".equalsIgnoreCase(xdmf.getTagName())))
        {
            return null;
        }

        metadata.formatVersion = attribute(xdmf, "Version");

        NodeList grids     = xdmf.getElementsByTagName("Grid");
        int      gridCount = 0;

        for (int i = 0; i < grids.getLength(); i++)
        {
            Element grid     = (Element) grids.item(i);
            String  gridName = attribute(grid, "Name");
            String  gridType = attribute(grid, "GridType");

            gridCount++;

            if (metadata.title == null)
            {
                metadata.title = gridName;
            }

            if ((gridType != null) && (! "Uniform".equalsIgnoreCase(gridType)))
            {
                /*
                 * A collection (for example a time series) is described by the grids inside it.
                 */
                metadata.addProperty("grid." + gridName + ".gridType", gridType);
                metadata.addProperty("grid." + gridName + ".collectionType", attribute(grid, "CollectionType"));
                continue;
            }

            Element topology = child(grid, "Topology");
            Element geometry = child(grid, "Geometry");

            if (topology != null)
            {
                String elements = (attribute(topology, "NumberOfElements") != null) ? attribute(topology, "NumberOfElements") : attribute(topology, "Dimensions");

                metadata.addField(gridName, "topology", attribute(topology, "TopologyType"), (elements == null) ? null : "elements=" + elements, null);
            }

            if (geometry != null)
            {
                metadata.addField(gridName, "geometry", attribute(geometry, "GeometryType"), null, null);
            }

            NodeList children = grid.getChildNodes();

            for (int j = 0; j < children.getLength(); j++)
            {
                if ((children.item(j) instanceof Element attribute) && ("Attribute".equals(attribute.getTagName())))
                {
                    Element dataItem = child(attribute, "DataItem");

                    metadata.addField(gridName,
                                      attribute(attribute, "Name"),
                                      attribute(attribute, "AttributeType"),
                                      (attribute(dataItem, "Dimensions") == null) ? null : "dimensions=" + attribute(dataItem, "Dimensions"),
                                      (attribute(attribute, "Center") == null) ? null : "center=" + attribute(attribute, "Center"));
                }
            }
        }

        metadata.addProperty("gridCount", gridCount);

        /*
         * The values are held in other files, named as file:/path/in/file.
         */
        Set<String> dataFiles = new LinkedHashSet<>();
        NodeList    dataItems = xdmf.getElementsByTagName("DataItem");

        for (int i = 0; i < dataItems.getLength(); i++)
        {
            Element dataItem = (Element) dataItems.item(i);
            String  format   = attribute(dataItem, "Format");
            String  content  = dataItem.getTextContent().trim();

            if ((! "XML".equalsIgnoreCase(format)) && (! content.isEmpty()) && (! content.contains("\n")))
            {
                int separator = content.indexOf(":/");

                dataFiles.add(((separator > 0) ? content.substring(0, separator) : content) + "|" + ((format == null) ? "HDF" : format));
            }
        }

        for (String dataFile : dataFiles)
        {
            int separator = dataFile.lastIndexOf('|');

            metadata.addMember(dataFile.substring(0, separator), dataFile.substring(separator + 1), "values for the data items");
        }

        return metadata;
    }
}
