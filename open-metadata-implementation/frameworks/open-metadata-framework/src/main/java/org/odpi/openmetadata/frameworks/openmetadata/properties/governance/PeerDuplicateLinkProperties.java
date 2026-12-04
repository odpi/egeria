/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties.governance;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentMatch;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelationshipBeanProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * PeerDuplicateLinkProperties provides a structure for passing the properties associated with a consolidated
 * duplicate.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class PeerDuplicateLinkProperties extends RelationshipBeanProperties
{
    private Integer statusIdentifier    = null;
    private String steward             = null;
    private String stewardTypeName     = null;
    private String stewardPropertyName = null;
    private String source              = null;
    private String notes               = null;
    private ContentMatch contentMatch        = null;
    private String       likelySourceGUID    = null;
    private Integer      membersMatched      = null;
    private Integer      membersDiffering    = null;
    private Integer      membersOnlyAtEnd1   = null;
    private Integer      membersOnlyAtEnd2   = null;


    /**
     * Default constructor
     */
    public PeerDuplicateLinkProperties()
    {
        super();
        super.typeName = OpenMetadataType.PEER_DUPLICATE_LINK.typeName;
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public PeerDuplicateLinkProperties(PeerDuplicateLinkProperties template)
    {
        super(template);

        if (template != null)
        {
            statusIdentifier = template.getStatusIdentifier();
            steward = template.getSteward();
            stewardTypeName = template.getStewardTypeName();
            stewardPropertyName = template.getStewardPropertyName();
            source = template.getSource();
            notes = template.getNotes();
            contentMatch = template.getContentMatch();
            likelySourceGUID = template.getLikelySourceGUID();
            membersMatched = template.getMembersMatched();
            membersDiffering = template.getMembersDiffering();
            membersOnlyAtEnd1 = template.getMembersOnlyAtEnd1();
            membersOnlyAtEnd2 = template.getMembersOnlyAtEnd2();
        }
    }


    /**
     * Return the status of this duplicate - usable if greater than 0, 0=proposed, negative means invalid
     *
     * @return int
     */
    public Integer getStatusIdentifier()
    {
        return statusIdentifier;
    }


    /**
     * Set up the status of this duplicate - usable if greater than 0, 0=proposed, negative means invalid
     *
     * @param statusIdentifier int
     */
    public void setStatusIdentifier(Integer statusIdentifier)
    {
        this.statusIdentifier = statusIdentifier;
    }


    /**
     * Return the identifier of the steward that added this duplicate.
     *
     * @return identifier
     */
    public String getSteward()
    {
        return steward;
    }


    /**
     * Set up the identifier of the steward that added this duplicate.
     *
     * @param steward identifier
     */
    public void setSteward(String steward)
    {
        this.steward = steward;
    }


    /**
     * Return the type name of the element used to identify the steward.
     *
     * @return type name
     */
    public String getStewardTypeName()
    {
        return stewardTypeName;
    }


    /**
     * Set up the type name of the element used to identify the steward.
     *
     * @param stewardTypeName type name
     */
    public void setStewardTypeName(String stewardTypeName)
    {
        this.stewardTypeName = stewardTypeName;
    }


    /**
     * Return the name of the property used to identify the steward.
     *
     * @return property name
     */
    public String getStewardPropertyName()
    {
        return stewardPropertyName;
    }


    /**
     * Return the name of the property used to identify the steward.
     *
     * @param stewardPropertyName property name
     */
    public void setStewardPropertyName(String stewardPropertyName)
    {
        this.stewardPropertyName = stewardPropertyName;
    }


    /**
     * Return the details of the source that detected the duplicate.
     *
     * @return name
     */
    public String getSource()
    {
        return source;
    }


    /**
     * Set up the details of the source that detected the duplicate.
     *
     * @param source name
     */
    public void setSource(String source)
    {
        this.source = source;
    }


    /**
     * Return any notes for the steward.
     *
     * @return text
     */
    public String getNotes()
    {
        return notes;
    }


    /**
     * Set up any notes for the steward.
     *
     * @param notes text
     */
    public void setNotes(String notes)
    {
        this.notes = notes;
    }


    /**
     * Return how the content of the two elements compares.
     *
     * @return enum
     */
    public ContentMatch getContentMatch()
    {
        return contentMatch;
    }


    /**
     * Set up how the content of the two elements compares.
     *
     * @param contentMatch enum
     */
    public void setContentMatch(ContentMatch contentMatch)
    {
        this.contentMatch = contentMatch;
    }


    /**
     * Return the unique identifier of the element that is likely to be the original.
     *
     * @return string
     */
    public String getLikelySourceGUID()
    {
        return likelySourceGUID;
    }


    /**
     * Set up the unique identifier of the element that is likely to be the original.
     *
     * @param likelySourceGUID string
     */
    public void setLikelySourceGUID(String likelySourceGUID)
    {
        this.likelySourceGUID = likelySourceGUID;
    }


    /**
     * Return the number of members that are in both elements with the same content.
     *
     * @return integer
     */
    public Integer getMembersMatched()
    {
        return membersMatched;
    }


    /**
     * Set up the number of members that are in both elements with the same content.
     *
     * @param membersMatched integer
     */
    public void setMembersMatched(Integer membersMatched)
    {
        this.membersMatched = membersMatched;
    }


    /**
     * Return the number of members that are in both elements with different content.
     *
     * @return integer
     */
    public Integer getMembersDiffering()
    {
        return membersDiffering;
    }


    /**
     * Set up the number of members that are in both elements with different content.
     *
     * @param membersDiffering integer
     */
    public void setMembersDiffering(Integer membersDiffering)
    {
        this.membersDiffering = membersDiffering;
    }


    /**
     * Return the number of members that are only in the element at end 1.
     *
     * @return integer
     */
    public Integer getMembersOnlyAtEnd1()
    {
        return membersOnlyAtEnd1;
    }


    /**
     * Set up the number of members that are only in the element at end 1.
     *
     * @param membersOnlyAtEnd1 integer
     */
    public void setMembersOnlyAtEnd1(Integer membersOnlyAtEnd1)
    {
        this.membersOnlyAtEnd1 = membersOnlyAtEnd1;
    }


    /**
     * Return the number of members that are only in the element at end 2.
     *
     * @return integer
     */
    public Integer getMembersOnlyAtEnd2()
    {
        return membersOnlyAtEnd2;
    }


    /**
     * Set up the number of members that are only in the element at end 2.
     *
     * @param membersOnlyAtEnd2 integer
     */
    public void setMembersOnlyAtEnd2(Integer membersOnlyAtEnd2)
    {
        this.membersOnlyAtEnd2 = membersOnlyAtEnd2;
    }


    /**
     * JSON-style toString.
     *
     * @return list of properties and their values.
     */
    @Override
    public String toString()
    {
        return "PeerDuplicateLinkProperties{" +
                "statusIdentifier=" + statusIdentifier +
                ", steward='" + steward + '\'' +
                ", stewardTypeName='" + stewardTypeName + '\'' +
                ", stewardPropertyName='" + stewardPropertyName + '\'' +
                ", source='" + source + '\'' +
                ", notes='" + notes + '\'' +
                ", contentMatch=" + contentMatch +
                ", likelySourceGUID=" + likelySourceGUID +
                ", membersMatched=" + membersMatched +
                ", membersDiffering=" + membersDiffering +
                ", membersOnlyAtEnd1=" + membersOnlyAtEnd1 +
                ", membersOnlyAtEnd2=" + membersOnlyAtEnd2 +
                "} " + super.toString();
    }


    /**
     * Equals method that returns true if containing properties are the same.
     *
     * @param objectToCompare object to compare
     * @return boolean result of comparison
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare) return true;
        if (objectToCompare == null || getClass() != objectToCompare.getClass()) return false;
        if (!super.equals(objectToCompare)) return false;
        PeerDuplicateLinkProperties that = (PeerDuplicateLinkProperties) objectToCompare;
        return Objects.equals(statusIdentifier, that.statusIdentifier) &&
                Objects.equals(steward, that.steward) &&
                Objects.equals(stewardTypeName, that.stewardTypeName) &&
                Objects.equals(stewardPropertyName, that.stewardPropertyName) &&
                Objects.equals(source, that.source) &&
                Objects.equals(notes, that.notes) &&
                contentMatch == that.contentMatch &&
                Objects.equals(likelySourceGUID, that.likelySourceGUID) &&
                Objects.equals(membersMatched, that.membersMatched) &&
                Objects.equals(membersDiffering, that.membersDiffering) &&
                Objects.equals(membersOnlyAtEnd1, that.membersOnlyAtEnd1) &&
                Objects.equals(membersOnlyAtEnd2, that.membersOnlyAtEnd2);
    }

    /**
     * Return hash code for this object
     *
     * @return int hash code
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), statusIdentifier, steward, stewardTypeName, stewardPropertyName, source, notes,
                            contentMatch, likelySourceGUID, membersMatched, membersDiffering, membersOnlyAtEnd1, membersOnlyAtEnd2);
    }
}
