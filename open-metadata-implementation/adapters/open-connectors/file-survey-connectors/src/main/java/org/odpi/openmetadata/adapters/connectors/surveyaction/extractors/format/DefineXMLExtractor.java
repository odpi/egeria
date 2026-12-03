/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * DefineXMLExtractor reads a CDISC Define-XML file (define.xml), which describes the data sets of a clinical
 * study submission.  It reports the study, the standard that the data follows, each data set (item group) with
 * the file that holds it, and the variables (items) of each data set.
 */
public class DefineXMLExtractor extends XMLFormatExtractor
{
    /**
     * Default constructor
     */
    public DefineXMLExtractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "CDISC Define-XML";
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isManifest()
    {
        return true;
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public boolean accepts(File file)
    {
        String name = lowerCaseName(file);

        return (name.startsWith("define")) && (name.endsWith(".xml"));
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

        Element odm = document.getDocumentElement();

        if ((odm == null) || (! "ODM".equals(odm.getTagName())))
        {
            return null;
        }

        metadata.addProperty("ODMVersion", attribute(odm, "ODMVersion"));
        metadata.addProperty("fileOID", attribute(odm, "FileOID"));
        metadata.addProperty("creationDateTime", attribute(odm, "CreationDateTime"));
        metadata.addProperty("originator", attribute(odm, "Originator"));

        Element study           = child(odm, "Study");
        Element globalVariables = child(study, "GlobalVariables");

        metadata.title       = childText(globalVariables, "StudyName");
        metadata.description = FormatMetadata.shorten(childText(globalVariables, "StudyDescription"));

        metadata.addProperty("protocolName", childText(globalVariables, "ProtocolName"));

        Element metaDataVersion = child(study, "MetaDataVersion");

        if (metaDataVersion == null)
        {
            metadata.addNote("The file has no MetaDataVersion, so it declares no data sets.");
            return metadata;
        }

        metadata.formatVersion = attribute(metaDataVersion, "def:DefineVersion");

        metadata.addProperty("standardName", attribute(metaDataVersion, "def:StandardName"));
        metadata.addProperty("standardVersion", attribute(metaDataVersion, "def:StandardVersion"));
        metadata.addProperty("metaDataVersionName", attribute(metaDataVersion, "Name"));

        /*
         * The variables are defined once and referred to from each data set that uses them.
         */
        Map<String, Element> itemDefs  = new HashMap<>();
        NodeList             itemNodes = metaDataVersion.getElementsByTagName("ItemDef");

        for (int i = 0; i < itemNodes.getLength(); i++)
        {
            Element itemDef = (Element) itemNodes.item(i);

            if (attribute(itemDef, "OID") != null)
            {
                itemDefs.put(attribute(itemDef, "OID"), itemDef);
            }
        }

        NodeList itemGroups = metaDataVersion.getElementsByTagName("ItemGroupDef");

        for (int i = 0; i < itemGroups.getLength(); i++)
        {
            Element itemGroup = (Element) itemGroups.item(i);
            String  groupName = attribute(itemGroup, "Name");
            Element leaf      = child(itemGroup, "def:leaf");

            String type = (attribute(itemGroup, "Domain") != null) ? attribute(itemGroup, "Domain") : attribute(itemGroup, "def:Class");

            metadata.addMember((attribute(leaf, "xlink:href") != null) ? attribute(leaf, "xlink:href") : groupName,
                               type,
                               getDescription(itemGroup, groupName));

            NodeList itemRefs = itemGroup.getElementsByTagName("ItemRef");

            for (int j = 0; j < itemRefs.getLength(); j++)
            {
                Element itemRef = (Element) itemRefs.item(j);
                Element itemDef = itemDefs.get(attribute(itemRef, "ItemOID"));

                if (itemDef != null)
                {
                    metadata.addField(groupName,
                                      attribute(itemDef, "Name"),
                                      attribute(itemDef, "DataType"),
                                      attribute(itemDef, "Length"),
                                      getDescription(itemDef, null));
                }
            }
        }

        return metadata;
    }


    /**
     * Return the description of an item group or item.
     *
     * @param element element
     * @param defaultDescription value to use if there is no description
     * @return description
     */
    private String getDescription(Element element,
                                  String  defaultDescription)
    {
        String description = childText(child(element, "Description"), "TranslatedText");

        return (description == null) ? defaultDescription : description;
    }
}
