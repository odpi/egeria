/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports;

import com.fasterxml.jackson.annotation.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AuthoredReferenceableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Date;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * AnnotationProperties is used to record information gleaned from a survey action service.  The subtypes contain more detail.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "class")
@JsonSubTypes(
        {
                @JsonSubTypes.Type(value = SchemaAnalysisAnnotationProperties.class, name = "SchemaAnalysisAnnotationProperties"),
                @JsonSubTypes.Type(value = DirectoryStructureAnnotationProperties.class, name = "DirectoryStructureAnnotationProperties"),
                @JsonSubTypes.Type(value = ResourceMeasureAnnotationProperties.class, name = "ResourceMeasureAnnotationProperties"),
                @JsonSubTypes.Type(value = DataFieldAnnotationProperties.class, name = "DataFieldAnnotationProperties"),
                @JsonSubTypes.Type(value = ContributorAnalysisAnnotationProperties.class, name = "ContributorAnalysisAnnotationProperties"),
                @JsonSubTypes.Type(value = CodeAnalysisAnnotationProperties.class, name = "CodeAnalysisAnnotationProperties"),
                @JsonSubTypes.Type(value = SecurityFindingAnnotationProperties.class, name = "SecurityFindingAnnotationProperties"),
        })
public class AnnotationProperties extends AuthoredReferenceableProperties
{
    private String annotationType      = null;
    private String annotationSubject   = null;
    private String measurementScope    = null;
    private String measurementState    = null;
    private Date   measurementTime     = null;
    private String summary             = null;
    private Long   sampleSize          = null;
    private Integer samplePercent       = null;
    private String samplingMethod      = null;
    private Integer confidence          = null;
    private String units               = null;
    private Long   absoluteUncertainty = null;
    private Long   relativeUncertainty = null;
    private String expression          = null;
    private String explanation         = null;
    private String analysisStep        = null;
    private String jsonProperties      = null;


    /**
     * Default constructor used by subclasses
     */
    public AnnotationProperties()
    {
        super();
        super.typeName = OpenMetadataType.ANNOTATION.typeName;
    }


    /**
     * Copy/clone Constructor
     *
     * @param template template object to copy.
     */
    public AnnotationProperties(AnnotationProperties template)
    {
        super(template);

        if (template != null)
        {
            this.annotationType      = template.getAnnotationType();
            this.annotationSubject   = template.getAnnotationSubject();
            this.measurementScope    = template.getMeasurementScope();
            this.measurementState    = template.getMeasurementState();
            this.measurementTime     = template.getMeasurementTime();
            this.summary             = template.getSummary();
            this.sampleSize          = template.getSampleSize();
            this.samplePercent       = template.getSamplePercent();
            this.samplingMethod      = template.getSamplingMethod();
            this.units               = template.getUnits();
            this.absoluteUncertainty = template.getAbsoluteUncertainty();
            this.relativeUncertainty = template.getRelativeUncertainty();
            this.confidence          = template.getConfidence();
            this.expression          = template.getExpression();
            this.explanation         = template.getExplanation();
            this.analysisStep        = template.getAnalysisStep();
            this.jsonProperties      = template.getJsonProperties();
        }
    }


    /**
     * Return the informal name for the type of annotation.
     *
     * @return String annotation type
     */
    public String getAnnotationType()
    {
        return annotationType;
    }


    /**
     * Set up the informal name for the type of annotation.
     *
     * @param annotationType String annotation type
     */
    public void setAnnotationType(String annotationType)
    {
        this.annotationType = annotationType;
    }


    /**
     * Return the identifying information for what was measured, or the value being proposed.  With the
     * annotation type and the element that the annotation describes, it identifies the finding, so a later
     * survey that makes the same finding updates this annotation rather than creating a new one.
     *
     * @return string
     */
    public String getAnnotationSubject()
    {
        return annotationSubject;
    }


    /**
     * Set up the identifying information for what was measured, or the value being proposed.  With the
     * annotation type and the element that the annotation describes, it identifies the finding, so a later
     * survey that makes the same finding updates this annotation rather than creating a new one.
     *
     * @param annotationSubject string
     */
    public void setAnnotationSubject(String annotationSubject)
    {
        this.annotationSubject = annotationSubject;
    }


    /**
     * Return how much of the data was measured, for example, a 10% sample or a full survey.
     *
     * @return string
     */
    public String getMeasurementScope()
    {
        return measurementScope;
    }


    /**
     * Set up how much of the data was measured, for example, a 10% sample or a full survey.
     *
     * @param measurementScope string
     */
    public void setMeasurementScope(String measurementScope)
    {
        this.measurementScope = measurementScope;
    }


    /**
     * Return whether the measurement was made.  The standard values are defined in MeasurementState:
     * measured, nothing found, not measured, not applicable and failed.
     *
     * @return string
     */
    public String getMeasurementState()
    {
        return measurementState;
    }


    /**
     * Set up whether the measurement was made.  The standard values are defined in MeasurementState:
     * measured, nothing found, not measured, not applicable and failed.
     *
     * @param measurementState string
     */
    public void setMeasurementState(String measurementState)
    {
        this.measurementState = measurementState;
    }


    /**
     * Return the time that the measurement was last made.
     *
     * @return date
     */
    public Date getMeasurementTime()
    {
        return measurementTime;
    }


    /**
     * Set up the time that the measurement was last made.
     *
     * @param measurementTime date
     */
    public void setMeasurementTime(Date measurementTime)
    {
        this.measurementTime = measurementTime;
    }


    /**
     * Return the summary description for the annotation.
     *
     * @return String summary of annotation
     */
    public String getSummary()
    {
        return summary;
    }


    /**
     * Set up the summary description for the annotation.
     *
     * @param summary String summary of annotation
     */
    public void setSummary(String summary)
    {
        this.summary = summary;
    }


    /**
     * Retrieve the sample size associated with the annotation.
     *
     * @return long
     */
    public Long getSampleSize()
    {
        return sampleSize;
    }


    /**
     * Set up the sample size associated with the annotation.
     *
     * @param sampleSize long
     */
    public void setSampleSize(Long sampleSize)
    {
        this.sampleSize = sampleSize;
    }


    /**
     * Retrieve the sample percent associated with the annotation.
     *
     * @return int
     */
    public Integer getSamplePercent()
    {
        return samplePercent;
    }


    /**
     * Set up the sample percent associated with the annotation.
     *
     * @param samplePercent int
     */
    public void setSamplePercent(Integer samplePercent)
    {
        this.samplePercent = samplePercent;
    }


    /**
     * Retrieve the sampling method associated with the annotation.
     *
     * @return string
     */
    public String getSamplingMethod()
    {
        return samplingMethod;
    }


    /**
     * Set up the sampling method associated with the annotation.
     *
     * @param samplingMethod string
     */
    public void setSamplingMethod(String samplingMethod)
    {
        this.samplingMethod = samplingMethod;
    }


    /**
     * Return the confidence level of the survey action service that the annotation is correct.
     *
     * @return int confidence level
     */
    public Integer getConfidence()
    {
        return confidence;
    }


    /**
     * Set up the confidence level of the survey action service that the annotation is correct.
     *
     * @param confidence int confidence level
     */
    public void setConfidence(Integer confidence)
    {
        this.confidence = confidence;
    }


    /**
     * Return the units used to describe the granularity.
     *
     * @return string description
     */
    public String getUnits()
    {
        return units;
    }


    /**
     * Set up the units used to describe the granularity.
     *
     * @param units string description
     */
    public void setUnits(String units)
    {
        this.units = units;
    }


    /**
     * Return the absolute uncertainty.
     *
     * @return long
     */
    public Long getAbsoluteUncertainty()
    {
        return absoluteUncertainty;
    }


    /**
     * Set up the absolute uncertainty.
     *
     * @param absoluteUncertainty long
     */
    public void setAbsoluteUncertainty(Long absoluteUncertainty)
    {
        this.absoluteUncertainty = absoluteUncertainty;
    }


    /**
     * Return the relative uncertainty.
     *
     * @return long
     */
    public Long getRelativeUncertainty()
    {
        return relativeUncertainty;
    }


    /**
     * Set up the relative uncertainty.
     *
     * @param relativeUncertainty long
     */
    public void setRelativeUncertainty(Long relativeUncertainty)
    {
        this.relativeUncertainty = relativeUncertainty;
    }


    /**
     * Return the expression that represent the relationship between the annotation and the asset.
     *
     * @return String expression
     */
    public String getExpression()
    {
        return expression;
    }


    /**
     * Set up the expression that represent the relationship between the annotation and the asset.
     *
     * @param expression String expression
     */
    public void setExpression(String expression)
    {
        this.expression = expression;
    }


    /**
     * Return the explanation for the annotation.
     *
     * @return String explanation
     */
    public String getExplanation() {
        return explanation;
    }


    /**
     * Set up the explanation for the annotation.
     *
     * @param explanation explanation
     */
    public void setExplanation(String explanation)
    {
        this.explanation = explanation;
    }


    /**
     * Return a description of the analysis step that the survey action service was in when it created the annotation.
     *
     * @return String analysis step
     */
    public String getAnalysisStep()
    {
        return analysisStep;
    }


    /**
     * Set up a description of the analysis step that the survey action service was in when it created the annotation.
     *
     * @param analysisStep analysis step
     */
    public void setAnalysisStep(String analysisStep)
    {
        this.analysisStep = analysisStep;
    }


    /**
     * Return the JSON properties associated with the annotation.
     *
     * @return String JSON properties of annotation
     */
    public String getJsonProperties()
    {
        return jsonProperties;
    }


    /**
     * Set up the JSON properties associated with the annotation.
     *
     * @param jsonProperties JSON properties of annotation
     */
    public void setJsonProperties(String jsonProperties)
    {
        this.jsonProperties = jsonProperties;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "AnnotationProperties{" +
                "annotationType='" + annotationType + '\'' +
                ", annotationSubject='" + annotationSubject + '\'' +
                ", measurementScope='" + measurementScope + '\'' +
                ", measurementState='" + measurementState + '\'' +
                ", measurementTime=" + measurementTime +
                ", summary='" + summary + '\'' +
                ", sampleSize=" + sampleSize +
                ", samplePercent=" + samplePercent +
                ", samplingMethod='" + samplingMethod + '\'' +
                ", confidence=" + confidence +
                ", units='" + units + '\'' +
                ", absoluteUncertainty=" + absoluteUncertainty +
                ", relativeUncertainty=" + relativeUncertainty +
                ", expression='" + expression + '\'' +
                ", explanation='" + explanation + '\'' +
                ", analysisStep='" + analysisStep + '\'' +
                ", jsonProperties='" + jsonProperties + '\'' +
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
        if (objectToCompare == null || getClass() != objectToCompare.getClass()) return false;
        if (!super.equals(objectToCompare)) return false;
        AnnotationProperties that = (AnnotationProperties) objectToCompare;
        return Objects.equals(sampleSize, that.sampleSize) &&
                Objects.equals(samplePercent, that.samplePercent) &&
                Objects.equals(confidence, that.confidence) &&
                Objects.equals(absoluteUncertainty, that.absoluteUncertainty) &&
                Objects.equals(relativeUncertainty, that.relativeUncertainty) &&
                Objects.equals(annotationType, that.annotationType) &&
                Objects.equals(annotationSubject, that.annotationSubject) &&
                Objects.equals(measurementScope, that.measurementScope) &&
                Objects.equals(measurementState, that.measurementState) &&
                Objects.equals(measurementTime, that.measurementTime) &&
                Objects.equals(summary, that.summary) &&
                Objects.equals(samplingMethod, that.samplingMethod) &&
                Objects.equals(units, that.units) &&
                Objects.equals(expression, that.expression) &&
                Objects.equals(explanation, that.explanation) &&
                Objects.equals(analysisStep, that.analysisStep) &&
                Objects.equals(jsonProperties, that.jsonProperties);
    }


    /**
     * Create a hash code for this element type.
     *
     * @return int hash code
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), annotationType, annotationSubject, measurementScope, measurementState, measurementTime, summary, sampleSize, samplePercent, samplingMethod, confidence, units, absoluteUncertainty, relativeUncertainty, expression, explanation, analysisStep, jsonProperties);
    }
}
