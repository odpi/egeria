/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.testng.annotations.Test;

import java.io.File;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * The folder survey records path names beneath the catalogued path name of the surveyed directory, so that
 * surveys run on machines that mount the files in different places describe the same files.
 */
public class CanonicalPathNameTest
{
    private static final String LOCAL_ROOT = File.separator + "srv" + File.separator + "hpc" + File.separator + "campaigns";


    private String local(String... names)
    {
        return LOCAL_ROOT + File.separator + String.join(File.separator, names);
    }


    @Test
    public void aLocalPathNameIsRecordedBeneathTheCanonicalRoot()
    {
        assertEquals(FolderSurveyService.mapPathName(LOCAL_ROOT, LOCAL_ROOT, "/shared/cae/campaigns"), "/shared/cae/campaigns");
        assertEquals(FolderSurveyService.mapPathName(local("v0", "dp=001", "kpi.csv"), LOCAL_ROOT, "/shared/cae/campaigns"), "/shared/cae/campaigns/v0/dp=001/kpi.csv");
        assertEquals(FolderSurveyService.mapPathName(local("v0"), LOCAL_ROOT, "/"), "/v0");
    }


    @Test
    public void aPathNameThatIsNotBeneathTheSurveyedDirectoryIsUnchanged()
    {
        assertEquals(FolderSurveyService.mapPathName(LOCAL_ROOT + "-old" + File.separator + "kpi.csv", LOCAL_ROOT, "/shared"), LOCAL_ROOT + "-old" + File.separator + "kpi.csv");
        assertEquals(FolderSurveyService.mapPathName("/tmp/kpi.csv", LOCAL_ROOT, "/shared"), "/tmp/kpi.csv");
    }


    @Test
    public void pathNamesAreUnchangedWhenThereIsNoMapping()
    {
        assertEquals(FolderSurveyService.mapPathName(local("kpi.csv"), LOCAL_ROOT, LOCAL_ROOT), local("kpi.csv"));
        assertEquals(FolderSurveyService.mapPathName(local("kpi.csv"), LOCAL_ROOT, null), local("kpi.csv"));
        assertEquals(FolderSurveyService.mapPathName(local("kpi.csv"), null, "/shared"), local("kpi.csv"));
        assertNull(FolderSurveyService.mapPathName(null, LOCAL_ROOT, "/shared"));
    }
}
