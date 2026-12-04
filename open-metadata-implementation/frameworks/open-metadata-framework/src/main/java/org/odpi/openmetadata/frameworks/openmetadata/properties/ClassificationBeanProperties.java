/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.properties;

import org.odpi.openmetadata.frameworks.openmetadata.properties.softwaredevelopment.BranchProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwaredevelopment.ReusableTechniqueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwaredevelopment.GeneratedTargetProperties;
import com.fasterxml.jackson.annotation.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.RunMetricsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataAssetEncodingProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataScopeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.ListenerInterfaceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.PublisherInterfaceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.RequestResponseInterfaceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.UserAccountProfileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.referencedata.ReferenceDataProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.ObjectIdentifierProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.AccountingCodesProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.BusinessSignificantProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.glossaries.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.SoftwarePackageManifestProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.locations.CyberLocationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.locations.FixedLocationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.locations.MobileResourceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.locations.SecureLocationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.operatingplatforms.CloudPlatformProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.operatingplatforms.CloudProviderProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.operatingplatforms.CloudServiceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.operatingplatforms.CloudTenantProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.projects.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.CalculatedValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.PrimaryKeyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.TypeEmbeddedAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.SecurityListMembershipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.SecurityTagsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.ZoneMembershipProfileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.ZoneMembershipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.templates.TemplateProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.templates.TemplateSubstituteProperties;

import java.util.Map;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * ClassificationProperties provides the base class for classification beans.
 * This provides extended properties to allow the existing classification types to be extended.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "class")
@JsonSubTypes(
        {
                @JsonSubTypes.Type(value = AbstractConceptProperties.class, name = "AbstractConceptProperties"),
                @JsonSubTypes.Type(value = AccountingCodesProperties.class, name = "AccountingCodesProperties"),
                @JsonSubTypes.Type(value = ActivityDescriptionProperties.class, name = "ActivityDescriptionProperties"),
                @JsonSubTypes.Type(value = AnchorsProperties.class, name = "AnchorsProperties"),
                @JsonSubTypes.Type(value = AuditLogProperties.class, name = "AuditLogProperties"),
                @JsonSubTypes.Type(value = BusinessSignificantProperties.class, name = "BusinessSignificantProperties"),
                @JsonSubTypes.Type(value = CalculatedValueProperties.class, name = "CalculatedValueProperties"),
                @JsonSubTypes.Type(value = ClassWordProperties.class, name = "ClassWordProperties"),
                @JsonSubTypes.Type(value = CloudPlatformProperties.class, name = "CloudPlatformProperties"),
                @JsonSubTypes.Type(value = CloudProviderProperties.class, name = "CloudProviderProperties"),
                @JsonSubTypes.Type(value = CloudServiceProperties.class, name = "CloudServiceProperties"),
                @JsonSubTypes.Type(value = CloudTenantProperties.class, name = "CloudTenantProperties"),
                @JsonSubTypes.Type(value = CollectionKindProperties.class, name = "CollectionKindProperties"),
                @JsonSubTypes.Type(value = ConsolidatedDuplicateProperties.class, name = "ConsolidatedDuplicateProperties"),
                @JsonSubTypes.Type(value = ContextDefinitionProperties.class, name = "ContextDefinitionProperties"),
                @JsonSubTypes.Type(value = CyberLocationProperties.class, name = "CyberLocationProperties"),
                @JsonSubTypes.Type(value = DataAssetEncodingProperties.class, name = "DataAssetEncodingProperties"),
                @JsonSubTypes.Type(value = DataScopeProperties.class, name = "DataScopeProperties"),
                @JsonSubTypes.Type(value = RunMetricsProperties.class, name = "RunMetricsProperties"),
                @JsonSubTypes.Type(value = DataValueMeaningProperties.class, name = "DataValueMeaningProperties"),
                @JsonSubTypes.Type(value = DigitalResourceOriginProperties.class, name = "DigitalResourceOriginProperties"),
                @JsonSubTypes.Type(value = ElementSupplementProperties.class, name = "ElementSupplementProperties"),
                @JsonSubTypes.Type(value = ExceptionBacklogProperties.class, name = "ExceptionBacklogProperties"),
                @JsonSubTypes.Type(value = ExecutionPointProperties.class, name = "ExecutionPointProperties"),
                @JsonSubTypes.Type(value = ExperimentProperties.class, name = "ExperimentProperties"),
                @JsonSubTypes.Type(value = FixedLocationProperties.class, name = "FixedLocationProperties"),
                @JsonSubTypes.Type(value = GlossaryProjectProperties.class, name = "GlossaryProjectProperties"),
                @JsonSubTypes.Type(value = GovernedDataClassificationBase.class, name = "GovernedDataClassificationBase", names = {"GovernanceClassificationBase"}),
                @JsonSubTypes.Type(value = GovernanceExpectationsProperties.class, name = "GovernanceExpectationsProperties"),
                @JsonSubTypes.Type(value = GovernanceMeasurementsProperties.class, name = "GovernanceMeasurementsProperties"),
                @JsonSubTypes.Type(value = GovernanceProjectProperties.class, name = "GovernanceProjectProperties"),
                @JsonSubTypes.Type(value = IncompleteProperties.class, name = "IncompleteProperties"),
                @JsonSubTypes.Type(value = InstanceMetadataProperties.class, name = "InstanceMetadataProperties"),
                @JsonSubTypes.Type(value = KnownDuplicateProperties.class, name = "KnownDuplicateProperties"),
                @JsonSubTypes.Type(value = LineageLogProperties.class, name = "LineageLogProperties"),
                @JsonSubTypes.Type(value = ListenerInterfaceProperties.class, name = "ListenerInterfaceProperties"),
                @JsonSubTypes.Type(value = LogAnalysisProperties.class, name = "LogAnalysisProperties"),
                @JsonSubTypes.Type(value = MemberPopularityProfileProperties.class, name = "MemberPopularityProfileProperties"),
                @JsonSubTypes.Type(value = MementoProperties.class, name = "MementoProperties"),
                @JsonSubTypes.Type(value = SupersededProperties.class, name = "SupersededProperties"),
                @JsonSubTypes.Type(value = SealedProperties.class, name = "SealedProperties"),
                @JsonSubTypes.Type(value = DerivedDataProperties.class, name = "DerivedDataProperties"),
                @JsonSubTypes.Type(value = ContentRelevanceProperties.class, name = "ContentRelevanceProperties"),
                @JsonSubTypes.Type(value = MetamodelInstanceProperties.class, name = "MetamodelInstanceProperties"),
                @JsonSubTypes.Type(value = MeteringLogProperties.class, name = "MeteringLogProperties"),
                @JsonSubTypes.Type(value = MobileResourceProperties.class, name = "MobileResourceProperties"),
                @JsonSubTypes.Type(value = ModifierProperties.class, name = "ModifierProperties"),
                @JsonSubTypes.Type(value = ObjectIdentifierProperties.class, name = "ObjectIdentifierProperties"),
                @JsonSubTypes.Type(value = OwnershipProperties.class, name = "OwnershipProperties"),
                @JsonSubTypes.Type(value = PolicyManagementPointProperties.class, name = "PolicyManagementPointProperties"),
                @JsonSubTypes.Type(value = PrimaryKeyProperties.class, name = "PrimaryKeyProperties"),
                @JsonSubTypes.Type(value = PrimeWordProperties.class, name = "PrimeWordProperties"),
                @JsonSubTypes.Type(value = PromiseProperties.class, name = "PromiseProperties"),
                @JsonSubTypes.Type(value = ProjectClassificationProperties.class, name = "ProjectClassificationProperties"),
                @JsonSubTypes.Type(value = ProjectKindProperties.class, name = "ProjectKindProperties"),
                @JsonSubTypes.Type(value = PublisherInterfaceProperties.class, name = "PublisherInterfaceProperties"),
                @JsonSubTypes.Type(value = QuestionProperties.class, name = "QuestionProperties"),
                @JsonSubTypes.Type(value = ReferenceDataProperties.class, name = "ReferenceDataProperties"),
                @JsonSubTypes.Type(value = ReferenceListProperties.class, name = "ReferenceListProperties"),
                @JsonSubTypes.Type(value = RequestResponseInterfaceProperties.class, name = "RequestResponseInterfaceProperties"),
                @JsonSubTypes.Type(value = SecureLocationProperties.class, name = "SecureLocationProperties"),
                @JsonSubTypes.Type(value = SecurityListMembershipProperties.class, name = "SecurityListMembershipProperties", names = {"SecurityGroupMembershipProperties"}),
                @JsonSubTypes.Type(value = SecurityLogProperties.class, name = "SecurityLogProperties"),
                @JsonSubTypes.Type(value = SecurityTagsProperties.class, name = "SecurityTagsProperties"),
                @JsonSubTypes.Type(value = BranchProperties.class, name = "BranchProperties"),
                @JsonSubTypes.Type(value = GeneratedTargetProperties.class, name = "GeneratedTargetProperties"),
                @JsonSubTypes.Type(value = ReusableTechniqueProperties.class, name = "ReusableTechniqueProperties"),
                @JsonSubTypes.Type(value = SoftwarePackageManifestProperties.class, name = "SoftwarePackageManifestProperties"),
                @JsonSubTypes.Type(value = TemplateProperties.class, name = "TemplateProperties"),
                @JsonSubTypes.Type(value = TemplateSubstituteProperties.class, name = "TemplateSubstituteProperties"),
                @JsonSubTypes.Type(value = TypeEmbeddedAttributeProperties.class, name = "TypeEmbeddedAttributeProperties"),
                @JsonSubTypes.Type(value = UsageActivityProperties.class, name = "UsageActivityProperties"),
                @JsonSubTypes.Type(value = UserAccountProfileProperties.class, name = "UserAccountProfileProperties"),
                @JsonSubTypes.Type(value = ZoneMembershipProperties.class, name = "ZoneMembershipProperties"),
                @JsonSubTypes.Type(value = ZoneMembershipProfileProperties.class, name = "ZoneMembershipProfileProperties"),
        })
public class ClassificationBeanProperties extends ClassificationProperties
{
    protected String               typeName             = null;
    private   Map<String, Object>  extendedProperties   = null;


    /**
     * Default constructor
     */
    public ClassificationBeanProperties()
    {
        super();
    }


    /**
     * Copy/clone constructor.  Retrieve values from the supplied template
     *
     * @param template element to copy
     */
    public ClassificationBeanProperties(ClassificationBeanProperties template)
    {
        super(template);

        if (template != null)
        {
            typeName           = template.getTypeName();
            extendedProperties = template.getExtendedProperties();
        }
    }


    /**
     * Return the name of the open metadata type for this classification.
     *
     * @return string name
     */
    public String getTypeName()
    {
        return typeName;
    }


    /**
     * Set up the name of the open metadata type for this classification.
     *
     * @param typeName string name
     */
    public void setTypeName(String typeName)
    {
        this.typeName = typeName;
    }


    /**
     * Return the properties that have been defined for a subtype of this object that are not supported explicitly
     * by this bean.
     *
     * @return property map
     */
    public Map<String, Object> getExtendedProperties()
    {
        return extendedProperties;
    }


    /**
     * Set up the properties that have been defined for a subtype of this object that are not supported explicitly
     * by this bean.
     *
     * @param extendedProperties property map
     */
    public void setExtendedProperties(Map<String, Object> extendedProperties)
    {
        this.extendedProperties = extendedProperties;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "ClassificationBeanProperties{" +
                "typeName='" + typeName + '\'' +
                ", extendedProperties=" + extendedProperties +
                "} " + super.toString();
    }


    /**
     * Compare the values of the supplied object with those stored in the current object.
     *
     * @param objectToCompare supplied object
     * @return boolean result of comparison
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare) return true;
        if (objectToCompare == null || getClass() != objectToCompare.getClass()) return false;
        if (!super.equals(objectToCompare)) return false;
        ClassificationBeanProperties that = (ClassificationBeanProperties) objectToCompare;
        return Objects.equals(typeName, that.typeName) && Objects.equals(extendedProperties, that.extendedProperties);
    }

    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), typeName, extendedProperties);
    }
}