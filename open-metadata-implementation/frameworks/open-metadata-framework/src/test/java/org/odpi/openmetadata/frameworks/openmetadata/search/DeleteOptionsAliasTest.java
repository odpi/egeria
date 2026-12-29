/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.search;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.testng.annotations.Test;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertTrue;

/**
 * DeleteOptions ignores unknown properties, so a caller that misspells the cascade flag gets a delete that does
 * not cascade and no error.  "cascadeDelete" is the spelling pyegeria used, and it is accepted as an alias.
 */
public class DeleteOptionsAliasTest
{
    @Test
    public void cascadeDeleteIsAcceptedForCascadedDelete() throws Exception
    {
        ObjectMapper objectMapper = new ObjectMapper();

        assertTrue(objectMapper.readValue("{\"cascadedDelete\":true}", DeleteOptions.class).getCascadedDelete());
        assertTrue(objectMapper.readValue("{\"cascadeDelete\":true}", DeleteOptions.class).getCascadedDelete());
    }


    /**
     * The strictDelete option is off unless the caller asks for it, and is kept when the options are copied.
     *
     * @throws Exception not expected
     */
    @Test
    public void strictDeleteDefaultsToFalse() throws Exception
    {
        ObjectMapper  objectMapper = new ObjectMapper();
        DeleteOptions defaults     = objectMapper.readValue("{}", DeleteOptions.class);
        DeleteOptions strict       = objectMapper.readValue("{\"strictDelete\":true}", DeleteOptions.class);

        assertFalse(defaults.getStrictDelete());
        assertTrue(strict.getStrictDelete());
        assertTrue(new DeleteOptions(strict).getStrictDelete());
        assertTrue(objectMapper.readValue(objectMapper.writeValueAsString(strict), DeleteOptions.class).getStrictDelete());
        assertNotEquals(strict, defaults);
    }
}
