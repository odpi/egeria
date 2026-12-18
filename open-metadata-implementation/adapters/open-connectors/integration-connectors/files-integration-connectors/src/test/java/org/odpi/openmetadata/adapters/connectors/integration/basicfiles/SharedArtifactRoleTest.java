/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.testng.annotations.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * Checks the artifact role that is given to a group of files that are catalogued as a single element.
 */
public class SharedArtifactRoleTest
{
    private static final File FIRST_FILE  = new File("results/part-0000.parquet");
    private static final File SECOND_FILE = new File("results/part-0001.parquet");


    /**
     * The group has the role when every one of its files has it.
     */
    @Test
    public void testSameRole()
    {
        Map<File, String> artifactRoles = new HashMap<>();

        artifactRoles.put(FIRST_FILE, "results");
        artifactRoles.put(SECOND_FILE, "results");

        assertEquals(FolderLayoutRecorder.getSharedArtifactRole(List.of(FIRST_FILE, SECOND_FILE), artifactRoles), "results");
    }


    /**
     * The group has no role when its files have different roles, or one of them has no role.
     */
    @Test
    public void testDifferentRoles()
    {
        Map<File, String> artifactRoles = new HashMap<>();

        artifactRoles.put(FIRST_FILE, "results");

        assertNull(FolderLayoutRecorder.getSharedArtifactRole(List.of(FIRST_FILE, SECOND_FILE), artifactRoles));

        artifactRoles.put(SECOND_FILE, "summary");

        assertNull(FolderLayoutRecorder.getSharedArtifactRole(List.of(FIRST_FILE, SECOND_FILE), artifactRoles));
    }


    /**
     * A group with no files, or files that the layout does not describe, has no role.
     */
    @Test
    public void testNoRole()
    {
        assertNull(FolderLayoutRecorder.getSharedArtifactRole(null, new HashMap<>()));
        assertNull(FolderLayoutRecorder.getSharedArtifactRole(new ArrayList<>(), new HashMap<>()));
        assertNull(FolderLayoutRecorder.getSharedArtifactRole(List.of(FIRST_FILE), new HashMap<>()));
    }
}
