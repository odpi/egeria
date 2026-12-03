/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.IOException;

/**
 * XMLFormatExtractor is the base class for the extractors that read XML files.  The parser does not read
 * document type definitions or external entities, and a file that is larger than the byte budget is not read.
 */
public abstract class XMLFormatExtractor extends FormatExtractor
{
    /**
     * Default constructor
     */
    protected XMLFormatExtractor()
    {
    }


    /**
     * Read a whole XML file.
     *
     * @param file file to read
     * @param byteBudget the most bytes to read
     * @param metadata description of the file, updated with the bytes read and any problem
     * @return document, or null if it was not read
     * @throws IOException the file could not be read
     */
    protected Document readXML(File           file,
                               long           byteBudget,
                               FormatMetadata metadata) throws IOException
    {
        if (file.length() > byteBudget)
        {
            metadata.truncated = true;
            metadata.addNote(file.getName() + " is " + file.length() + " bytes, which is more than the byte budget of " + byteBudget + ", so it was not read.");

            return null;
        }

        try
        {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();

            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", false);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            factory.setNamespaceAware(false);

            Document document = factory.newDocumentBuilder().parse(file);

            metadata.bytesRead = metadata.bytesRead + file.length();

            return document;
        }
        catch (ParserConfigurationException | SAXException notXML)
        {
            metadata.addNote(file.getName() + " could not be read as XML: " + firstLine(notXML.getMessage()));

            return null;
        }
    }


    /**
     * Return an attribute of an element, or null if it is not set.
     *
     * @param element element
     * @param name name of the attribute, with its prefix
     * @return value
     */
    protected static String attribute(Element element,
                                      String  name)
    {
        if ((element == null) || (! element.hasAttribute(name)))
        {
            return null;
        }

        String value = element.getAttribute(name).trim();

        return value.isEmpty() ? null : value;
    }


    /**
     * Return the first child element with a name.
     *
     * @param parent parent element
     * @param name name of the child, with its prefix
     * @return element or null
     */
    protected static Element child(Element parent,
                                   String  name)
    {
        if (parent == null)
        {
            return null;
        }

        NodeList children = parent.getChildNodes();

        for (int i = 0; i < children.getLength(); i++)
        {
            Node node = children.item(i);

            if ((node instanceof Element element) && (name.equals(element.getTagName())))
            {
                return element;
            }
        }

        return null;
    }


    /**
     * Return the text of the first child element with a name.
     *
     * @param parent parent element
     * @param name name of the child, with its prefix
     * @return text or null
     */
    protected static String childText(Element parent,
                                      String  name)
    {
        Element element = child(parent, name);

        if (element == null)
        {
            return null;
        }

        String value = element.getTextContent().trim();

        return value.isEmpty() ? null : value;
    }
}
