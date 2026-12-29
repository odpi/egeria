/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.generichandlers;

import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * DeleteScope keeps track of the elements that a single delete, archive or purge request covers as it passes from the requested element
 * to the elements anchored to it, and to the elements nested in it.
 * <br><br>
 * An element that the user is not permitted to delete fails the request if strictDelete is set.  Otherwise, it is retained and the
 * request carries on with the rest.
 */
class DeleteScope
{
    private final String      userId;
    private final boolean     strictDelete;
    private final boolean     checkOnly;
    private final Set<String> includedGUIDs = new LinkedHashSet<>();
    private final Set<String> retainedGUIDs = new HashSet<>();

    private EntityDetail authorizedEntity = null;


    /**
     * Constructor.
     *
     * @param userId user that made the request, whose permissions are checked (null if permissions are not checked)
     * @param strictDelete should the request fail if the user is not permitted to delete one of the elements?
     */
    DeleteScope(String  userId,
                boolean strictDelete)
    {
        this(userId, strictDelete, false);
    }


    /**
     * Constructor for checking a request before it is made.
     *
     * @param userId user that made the request, whose permissions are checked (null if permissions are not checked)
     * @param strictDelete should the request fail if the user is not permitted to delete one of the elements?
     * @param checkOnly is this just a check?  If so, nothing is logged or changed for the elements that are to be left in place
     */
    DeleteScope(String  userId,
                boolean strictDelete,
                boolean checkOnly)
    {
        this.userId       = userId;
        this.strictDelete = strictDelete;
        this.checkOnly    = checkOnly;
    }


    /**
     * Return whether the request is just being checked, and is yet to be made.
     *
     * @return boolean
     */
    boolean isCheckOnly()
    {
        return checkOnly;
    }


    /**
     * Return the user that made the request.
     *
     * @return userId or null if permissions are not checked
     */
    String getUserId()
    {
        return userId;
    }


    /**
     * Return whether the request fails if the user is not permitted to delete one of the elements.
     *
     * @return boolean
     */
    boolean isStrictDelete()
    {
        return strictDelete;
    }


    /**
     * Return the element that the user has most recently been checked to be able to delete.  Its members do not need to be checked if they
     * are governed by the same zones and ownership.
     *
     * @return entity
     */
    EntityDetail getAuthorizedEntity()
    {
        return authorizedEntity;
    }


    /**
     * Set up the element that the user has most recently been checked to be able to delete.
     *
     * @param authorizedEntity entity
     */
    void setAuthorizedEntity(EntityDetail authorizedEntity)
    {
        this.authorizedEntity = authorizedEntity;
    }


    /**
     * Return the unique identifiers of the elements that have been deleted, or claimed for deletion, by this request.
     *
     * @return live set of guids
     */
    Set<String> getIncludedGUIDs()
    {
        return includedGUIDs;
    }


    /**
     * Claim an element for this request.
     *
     * @param guid unique identifier of the element
     * @return false if it was already claimed
     */
    boolean include(String guid)
    {
        return includedGUIDs.add(guid);
    }


    /**
     * Is this element deleted, or claimed for deletion, by this request?
     *
     * @param guid unique identifier of the element
     * @return boolean
     */
    boolean isIncluded(String guid)
    {
        return includedGUIDs.contains(guid);
    }


    /**
     * Record that an element is to be left in place because the user is not permitted to delete it.
     *
     * @param guid unique identifier of the element
     */
    void retain(String guid)
    {
        retainedGUIDs.add(guid);
    }


    /**
     * Is this element to be left in place because the user is not permitted to delete it?
     *
     * @param guid unique identifier of the element
     * @return boolean
     */
    boolean isRetained(String guid)
    {
        return retainedGUIDs.contains(guid);
    }


    /**
     * Has a decision already been made on this element?
     *
     * @param guid unique identifier of the element
     * @return boolean
     */
    boolean isKnown(String guid)
    {
        return (this.isIncluded(guid)) || (this.isRetained(guid));
    }
}
