/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.utilities;

import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChange;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChangeList;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefCategory;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * A caller follows the change feed by passing each page's watermark to the next request.  These tests walk
 * a set of changes page by page and check that every change is returned exactly once.
 */
public class InstanceChangeWindowTest
{
    private InstanceChange getChange(String guid, long version, long time)
    {
        InstanceChange change = new InstanceChange();

        change.setInstanceCategory(TypeDefCategory.ENTITY_DEF);
        change.setInstanceGUID(guid);
        change.setVersion(version);
        change.setChangeTime(new Date(time));

        return change;
    }


    /**
     * A reader over a fixed list that behaves like a database: oldest first, with a limit.
     */
    private InstanceChangeWindow.ChangeReader getReader(List<InstanceChange> stored)
    {
        return (fromTime, toTime, maxChanges) ->
        {
            List<InstanceChange> results = new ArrayList<>();

            for (InstanceChange change : stored)
            {
                if (((fromTime == null) || (! change.getChangeTime().before(fromTime))) && (change.getChangeTime().before(toTime)))
                {
                    results.add(change);
                }
            }

            results.sort(InstanceChangeWindow.CHANGE_ORDER);

            return ((maxChanges > 0) && (results.size() > maxChanges)) ? new ArrayList<>(results.subList(0, maxChanges)) : results;
        };
    }


    private List<String> walk(List<InstanceChange> stored, int maxChanges, Date endTime) throws Exception
    {
        List<String> seen      = new ArrayList<>();
        Date         watermark = null;

        for (int page = 0; page < 100; page++)
        {
            InstanceChangeList changeList = InstanceChangeWindow.getChanges(watermark, endTime, maxChanges, getReader(stored));

            if (changeList.getChanges() != null)
            {
                for (InstanceChange change : changeList.getChanges())
                {
                    seen.add(change.getInstanceGUID() + ":" + change.getVersion());
                }
            }

            watermark = changeList.getNextWatermark();

            if (! watermark.before(endTime))
            {
                return seen;
            }
        }

        throw new AssertionError("The watermark never reached the end time");
    }


    /**
     * A request for Integer.MAX_VALUE changes is a request for all of them.  Reading one more than that wrapped
     * round to a negative limit, which a store could reject or misread.
     */
    @Test
    public void largestPageSizeReadsEverything() throws Exception
    {
        List<InstanceChange> stored = List.of(getChange("a", 1, 1000L),
                                              getChange("b", 1, 2000L));
        List<Integer>        limits = new ArrayList<>();

        InstanceChangeWindow.ChangeReader reader = getReader(stored);

        InstanceChangeList changeList = InstanceChangeWindow.getChanges(null,
                                                                        new Date(10000L),
                                                                        Integer.MAX_VALUE,
                                                                        (fromTime, toTime, maxChanges) ->
                                                                        {
                                                                            limits.add(maxChanges);
                                                                            return reader.getChanges(fromTime, toTime, maxChanges);
                                                                        });

        assertEquals(limits, List.of(0));
        assertEquals(changeList.getChanges().size(), 2);
    }


    @Test
    public void everyChangeIsReturnedOnceInOrder() throws Exception
    {
        List<InstanceChange> stored = List.of(getChange("c", 1, 3000L),
                                              getChange("a", 1, 1000L),
                                              getChange("b", 1, 2000L),
                                              getChange("a", 2, 4000L),
                                              getChange("d", 1, 5000L));

        assertEquals(walk(stored, 2, new Date(10000L)), List.of("a:1", "b:1", "c:1", "a:2", "d:1"));
    }


    @Test
    public void changesMadeAtTheSameTimeAreNeverSplitAcrossPages() throws Exception
    {
        List<InstanceChange> stored = List.of(getChange("a", 1, 1000L),
                                              getChange("b", 1, 2000L),
                                              getChange("c", 1, 2000L),
                                              getChange("d", 1, 2000L),
                                              getChange("e", 1, 3000L));

        InstanceChangeList firstPage = InstanceChangeWindow.getChanges(null, new Date(10000L), 2, getReader(stored));

        assertEquals(firstPage.getChanges().size(), 1);
        assertEquals(firstPage.getNextWatermark(), new Date(2000L));

        /*
         * Three changes share a time and only two were asked for.  All three are returned.
         */
        InstanceChangeList secondPage = InstanceChangeWindow.getChanges(firstPage.getNextWatermark(), new Date(10000L), 2, getReader(stored));

        assertEquals(secondPage.getChanges().size(), 3);
        assertEquals(secondPage.getNextWatermark(), new Date(2001L));

        assertEquals(walk(stored, 2, new Date(10000L)), List.of("a:1", "b:1", "c:1", "d:1", "e:1"));
    }


    @Test
    public void aPeriodWithNoChangesMovesTheWatermarkToItsEnd() throws Exception
    {
        InstanceChangeList changeList = InstanceChangeWindow.getChanges(new Date(1000L), new Date(2000L), 10, getReader(new ArrayList<>()));

        assertNull(changeList.getChanges());
        assertEquals(changeList.getFromTime(), new Date(1000L));
        assertEquals(changeList.getNextWatermark(), new Date(2000L));
    }


    @Test
    public void mergedPagesEndAtTheEarliestWatermarkAndDropDuplicates() throws Exception
    {
        InstanceChangeList local = new InstanceChangeList();
        local.setNextWatermark(new Date(3000L));
        local.setChanges(List.of(getChange("a", 1, 1000L), getChange("b", 1, 2000L)));

        InstanceChangeList remote = new InstanceChangeList();
        remote.setNextWatermark(new Date(5000L));
        remote.setChanges(List.of(getChange("b", 1, 2000L), getChange("c", 1, 2500L), getChange("d", 1, 4000L)));

        List<InstanceChangeList> pages = new ArrayList<>();
        pages.add(local);
        pages.add(null);
        pages.add(remote);

        InstanceChangeList merged = InstanceChangeWindow.mergeChanges(null, pages);

        assertEquals(merged.getNextWatermark(), new Date(3000L));
        assertEquals(merged.getChanges().size(), 3);
        assertEquals(merged.getChanges().get(2).getInstanceGUID(), "c");

        assertNull(InstanceChangeWindow.mergeChanges(null, new ArrayList<>()));
    }
}
