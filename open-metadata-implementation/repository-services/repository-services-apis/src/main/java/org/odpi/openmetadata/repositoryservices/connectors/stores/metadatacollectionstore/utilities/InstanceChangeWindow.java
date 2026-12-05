/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.utilities;

import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChange;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChangeList;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.RepositoryErrorException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * InstanceChangeWindow builds the pages of a change feed.  A page covers a period of time.  It always ends
 * between two change times - never part way through the changes made at the same time - so that the next
 * page can start at the next watermark without missing, or repeating, a change.
 */
public class InstanceChangeWindow
{
    /**
     * The order of the changes in a feed: change time, then the unique identifier of the instance, then
     * entity before relationship before classification, then classification name and finally version.
     */
    public static final Comparator<InstanceChange> CHANGE_ORDER =
            Comparator.comparing(InstanceChange::getChangeTime, Comparator.nullsFirst(Comparator.naturalOrder()))
                      .thenComparing(InstanceChange::getInstanceGUID, Comparator.nullsFirst(Comparator.naturalOrder()))
                      .thenComparing(change -> (change.getInstanceCategory() == null) ? -1 : change.getInstanceCategory().getOrdinal())
                      .thenComparing(InstanceChange::getClassificationName, Comparator.nullsFirst(Comparator.naturalOrder()))
                      .thenComparingLong(InstanceChange::getVersion);


    /**
     * ChangeReader retrieves changes from a repository's store.
     */
    public interface ChangeReader
    {
        /**
         * Return the changes made in a period.
         *
         * @param fromTime start of the period (inclusive) - null means from the earliest change
         * @param toTime end of the period (exclusive)
         * @param maxChanges maximum number of changes to return, taking the oldest first - 0 for no limit
         * @return list of changes in any order - null or empty if there are none
         * @throws RepositoryErrorException problem accessing the store
         */
        List<InstanceChange> getChanges(Date fromTime,
                                        Date toTime,
                                        int  maxChanges) throws RepositoryErrorException;
    }


    /**
     * Private constructor - the methods are static.
     */
    private InstanceChangeWindow()
    {
    }


    /**
     * Return a page of changes.
     *
     * @param fromTime start of the period (inclusive) - null means from the earliest change
     * @param toTime end of the period (exclusive)
     * @param maxChanges the number of changes wanted - 0 for all changes in the period.  More are returned if
     *                   more than this number of changes were made at the same time.
     * @param changeReader reader of the repository's store
     * @return page of changes
     * @throws RepositoryErrorException problem accessing the store
     */
    public static InstanceChangeList getChanges(Date         fromTime,
                                                Date         toTime,
                                                int          maxChanges,
                                                ChangeReader changeReader) throws RepositoryErrorException
    {
        /*
         * One more change than requested is read, to discover whether there are more changes in the period.
         * A request for Integer.MAX_VALUE changes can not have one more, so it is a request for all of them
         * (maxChanges + 1 would wrap round to a negative number).
         */
        int readLimit = ((maxChanges > 0) && (maxChanges < Integer.MAX_VALUE)) ? maxChanges + 1 : 0;

        List<InstanceChange> changes = getSortedChanges(changeReader.getChanges(fromTime, toTime, readLimit));

        if ((maxChanges <= 0) || (changes.size() <= maxChanges))
        {
            return getChangeList(fromTime, toTime, changes);
        }

        /*
         * The page ends just before the first change that does not fit.
         */
        Date                 cutTime = changes.get(maxChanges).getChangeTime();
        List<InstanceChange> page    = new ArrayList<>();

        for (InstanceChange change : changes)
        {
            if (change.getChangeTime().before(cutTime))
            {
                page.add(change);
            }
        }

        if (! page.isEmpty())
        {
            return getChangeList(fromTime, cutTime, page);
        }

        /*
         * More changes were made at the same time than fit in the page.  They are all returned, because the
         * watermark can not point part way through them.
         */
        Date nextWatermark = new Date(cutTime.getTime() + 1);

        return getChangeList(fromTime, nextWatermark, getSortedChanges(changeReader.getChanges(fromTime, nextWatermark, 0)));
    }


    /**
     * Combine the pages returned by a number of repositories for the same period.  The combined page ends at
     * the earliest of the pages' watermarks.  A change that is reported by more than one repository - because
     * one has a reference copy of the other's instance - is returned once.
     *
     * @param fromTime start of the period (inclusive) - null means from the earliest change
     * @param pages pages from the repositories
     * @return combined page - null if there are no pages
     */
    public static InstanceChangeList mergeChanges(Date                     fromTime,
                                                  List<InstanceChangeList> pages)
    {
        Date nextWatermark = null;

        for (InstanceChangeList page : pages)
        {
            if ((page != null) && (page.getNextWatermark() != null) &&
                    ((nextWatermark == null) || (page.getNextWatermark().before(nextWatermark))))
            {
                nextWatermark = page.getNextWatermark();
            }
        }

        if (nextWatermark == null)
        {
            return null;
        }

        List<InstanceChange> changes = new ArrayList<>();
        Set<String>          known   = new HashSet<>();

        for (InstanceChangeList page : pages)
        {
            if ((page != null) && (page.getChanges() != null))
            {
                for (InstanceChange change : page.getChanges())
                {
                    if ((change != null) && (change.getChangeTime() != null) && (change.getChangeTime().before(nextWatermark)))
                    {
                        String key = change.getInstanceCategory() + ":" + change.getInstanceGUID() + ":" + change.getClassificationName() + ":" + change.getVersion();

                        if (known.add(key))
                        {
                            changes.add(change);
                        }
                    }
                }
            }
        }

        return getChangeList(fromTime, nextWatermark, getSortedChanges(changes));
    }


    /**
     * Sort the changes into the order of the feed.
     *
     * @param changes changes from the store
     * @return sorted list - empty if there are no changes
     */
    private static List<InstanceChange> getSortedChanges(List<InstanceChange> changes)
    {
        List<InstanceChange> sortedChanges = new ArrayList<>();

        if (changes != null)
        {
            for (InstanceChange change : changes)
            {
                if ((change != null) && (change.getChangeTime() != null))
                {
                    sortedChanges.add(change);
                }
            }
        }

        sortedChanges.sort(CHANGE_ORDER);

        return sortedChanges;
    }


    /**
     * Set up the page.
     *
     * @param fromTime start of the period
     * @param nextWatermark end of the period
     * @param changes changes made in the period
     * @return page
     */
    private static InstanceChangeList getChangeList(Date                 fromTime,
                                                    Date                 nextWatermark,
                                                    List<InstanceChange> changes)
    {
        InstanceChangeList changeList = new InstanceChangeList();

        changeList.setFromTime(fromTime);
        changeList.setNextWatermark(nextWatermark);
        changeList.setChanges(changes.isEmpty() ? null : changes);

        return changeList;
    }
}
