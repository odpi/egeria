/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.mermaid;

import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * CollectionMermaidMindMapBuilderTest checks the text written into each node of a collection mind map.
 * Unlike the graph builders, a mind map node's text is not a markdown string, so brackets in it start a
 * node shape and swallow the text, and a brace cannot be parsed at all.
 */
public class CollectionMermaidMindMapBuilderTest
{
    /**
     * Brackets of every kind become entity codes that mermaid shows as the original characters.
     */
    @Test
    public void bracketsAreReplacedWithEntityCodes()
    {
        assertEquals(CollectionMermaidMindMapBuilder.removeTroublesomeCharacters("Sales (EMEA) [x] {y}"),
                     "Sales #40;EMEA#41; #91;x#93; #123;y#125;");
    }


    /**
     * A backslash escapes the next markdown character and a backtick breaks the node text.
     */
    @Test
    public void backslashesAndBackticksAreReplacedWithEntityCodes()
    {
        assertEquals(CollectionMermaidMindMapBuilder.removeTroublesomeCharacters("C:\\dir\\ `x`"),
                     "C:#92;dir#92; #96;x#96;");
    }


    /**
     * The placeholder markers still become asterisks rather than escaped braces, and the existing rules
     * for quotes and double slashes still apply.
     */
    @Test
    public void placeholdersQuotesAndSlashesAreStillHandled()
    {
        assertEquals(CollectionMermaidMindMapBuilder.removeTroublesomeCharacters("~{name}~ (copy)"),
                     " *name*  #40;copy#41;");
        assertEquals(CollectionMermaidMindMapBuilder.removeTroublesomeCharacters("say \"hi\" http://x"),
                     "say 'hi' http:/ /x");
        assertNull(CollectionMermaidMindMapBuilder.removeTroublesomeCharacters(null));
    }
}
