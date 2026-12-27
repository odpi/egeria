/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.duckdb.utilities;

import org.odpi.openmetadata.adapters.connectors.duckdb.survey.DuckDBFederationExtractor;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceMeasureAnnotationProperties;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;


/**
 * Verify that secrets are removed from ATTACH statements before they are logged or added to a survey report, and
 * that a data source that cannot be attached is reported.
 */
public class DuckDBUtilsTest
{
    /**
     * No form of secret survives, and the rest of the statement does.
     */
    @Test public void testSecretsAreRedacted()
    {
        String[] statements = new String[]{
                "ATTACH 'host=h dbname=d user=u password=TOPSECRET' AS sales (TYPE postgres)",
                "ATTACH 'host=h password = TOPSECRET,more;x&y)z dbname=d' AS sales (TYPE postgres)",
                "ATTACH 'host=h password=''TOP SECRET'' dbname=d' AS sales (TYPE postgres)",
                "ATTACH 'postgres://u:TOPSECRET@h:5432/d' AS sales (TYPE postgres)",
                "ATTACH 'enc.db' AS sales (ENCRYPTION_KEY 'TOPSECRET')",
                "CREATE SECRET sales (TYPE postgres, HOST 'h', PASSWORD 'TOP''SECRET')",
                "ATTACH 'md:sales?motherduck_token=TOPSECRET' AS sales"};

        for (String statement : statements)
        {
            String redactedStatement = DuckDBUtils.redactSecrets(statement);

            assertFalse(redactedStatement.contains("SECRET'"), redactedStatement);
            assertFalse(redactedStatement.contains("TOP"), redactedStatement);
            assertFalse(redactedStatement.contains("more"), redactedStatement);
            assertTrue(redactedStatement.contains("sales"), redactedStatement);
            assertTrue(redactedStatement.contains("*****"), redactedStatement);
        }

        assertEquals(DuckDBUtils.redactSecrets("ATTACH 'sales.db' AS sales (READ_ONLY)"), "ATTACH 'sales.db' AS sales (READ_ONLY)");
        assertNull(DuckDBUtils.redactSecrets(null));
    }


    /**
     * Each data source that could not be attached has an annotation with its location, less any password, and
     * a status of Failed.  Statements that do not describe a data source are not reported.
     */
    @Test public void testFailedAttachmentsAreReported()
    {
        Connection connection = (Connection) Proxy.newProxyInstance(DuckDBUtilsTest.class.getClassLoader(),
                                                                    new Class<?>[]{Connection.class},
                                                                    (proxy, method, args) ->
        {
            throw new SQLException("unable to connect with password=TOPSECRET");
        });

        List<String> failedStatements = DuckDBUtils.runAttachStatements(connection,
                                                                        List.of("INSTALL postgres",
                                                                                "ATTACH IF NOT EXISTS 'host=h password=TOPSECRET' AS \"sales\" (TYPE postgres)",
                                                                                "attach 'other.db'"),
                                                                        null,
                                                                        "TestSurvey",
                                                                        "db");

        assertEquals(failedStatements.size(), 3);

        DuckDBFederationExtractor federationExtractor = new DuckDBFederationExtractor(null, null, "TestSurvey");

        federationExtractor.addFailedAttachments(failedStatements);

        List<AnnotationProperties> annotations = federationExtractor.getAnnotations();

        assertEquals(annotations.size(), 2);
        assertEquals(annotations.get(0).getAnnotationSubject(), "sales");
        assertEquals(annotations.get(1).getAnnotationSubject(), "other.db");
        assertEquals(((ResourceMeasureAnnotationProperties)annotations.get(0)).getResourceProperties().get("Location"), "host=h password=*****");
        assertEquals(((ResourceMeasureAnnotationProperties)annotations.get(0)).getResourceProperties().get("Access Status"), "Failed");
    }
}
