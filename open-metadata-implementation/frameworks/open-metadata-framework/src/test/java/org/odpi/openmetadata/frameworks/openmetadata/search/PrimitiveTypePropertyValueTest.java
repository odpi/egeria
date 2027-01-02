/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.search;

import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFRuntimeException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertThrows;

public class PrimitiveTypePropertyValueTest
{
    @DataProvider
    public Object[][] deserializedValues()
    {
        return new Object[][] {
                {PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_BYTE, -128, Byte.MIN_VALUE},
                {PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_SHORT, 32767, Short.MAX_VALUE},
                {PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_LONG, 42, 42L},
                {PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_FLOAT, 1.5d, 1.5f}
        };
    }

    @Test(dataProvider = "deserializedValues")
    public void restoresDeclaredTypeRegardlessOfSetterOrder(PrimitiveTypeCategory category, Object input, Object expected)
    {
        PrimitiveTypePropertyValue property = new PrimitiveTypePropertyValue();
        property.setPrimitiveTypeCategory(category);
        property.setPrimitiveValue(input);
        assertEquals(property.getPrimitiveValue().getClass(), expected.getClass());
        assertEquals(property.getPrimitiveValue(), expected);

        PrimitiveTypePropertyValue valueFirst = new PrimitiveTypePropertyValue();
        valueFirst.setPrimitiveValue(input);
        valueFirst.setPrimitiveTypeCategory(category);
        assertEquals(valueFirst.getPrimitiveValue().getClass(), expected.getClass());
        assertEquals(valueFirst.getPrimitiveValue(), expected);
    }

    @DataProvider
    public Object[][] outOfRangeValues()
    {
        return new Object[][] {
                {PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_BYTE, -129},
                {PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_BYTE, 128},
                {PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_SHORT, -32769},
                {PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_SHORT, 32768},
                {PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_FLOAT, Double.MAX_VALUE},
                {PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_FLOAT, -Double.MIN_VALUE}
        };
    }

    @Test(dataProvider = "outOfRangeValues")
    public void rejectsValuesThatWouldWrapOrLoseTheirMagnitude(PrimitiveTypeCategory category, Object input)
    {
        PrimitiveTypePropertyValue property = new PrimitiveTypePropertyValue();
        property.setPrimitiveTypeCategory(category);
        assertThrows(OMFRuntimeException.class, () -> property.setPrimitiveValue(input));
    }
}
