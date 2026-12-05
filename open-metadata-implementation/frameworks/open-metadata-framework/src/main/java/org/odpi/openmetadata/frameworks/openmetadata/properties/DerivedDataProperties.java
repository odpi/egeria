/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.enums.Regenerability;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * DerivedDataProperties provides the bean for the DerivedData classification.  It records whether the content
 * described by an element can be produced again from its inputs.  The recipe is the process that produces the
 * content, found from the lineage.  The inputs to the recipe are counted by whether their real-world resource
 * was looked for and found, is confirmed to have gone, or has not been measured.  The content is regenerable
 * only when the recipe is known and every one of its inputs was found.  The cost hint is the elapsed time of
 * the last successful run of the recipe.  This information helps to decide whether the content needs to be
 * retained, backed up or copied.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class DerivedDataProperties extends ClassificationBeanProperties
{
    private Regenerability regenerable          = null;
    private String         recipeProcessGUID    = null;
    private Integer        inputCount           = null;
    private Integer        inputsPresent        = null;
    private Integer        inputsMissing        = null;
    private Integer        inputsNotMeasured    = null;
    private Long           regenerationCostHint = null;
    private String         costHintBasis        = null;
    private String         basis                = null;


    /**
     * Default constructor
     */
    public DerivedDataProperties()
    {
        super();
        super.typeName = OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public DerivedDataProperties(DerivedDataProperties template)
    {
        super(template);

        if (template != null)
        {
            regenerable          = template.getRegenerable();
            recipeProcessGUID    = template.getRecipeProcessGUID();
            inputCount           = template.getInputCount();
            inputsPresent        = template.getInputsPresent();
            inputsMissing        = template.getInputsMissing();
            inputsNotMeasured    = template.getInputsNotMeasured();
            regenerationCostHint = template.getRegenerationCostHint();
            costHintBasis        = template.getCostHintBasis();
            basis                = template.getBasis();
        }
    }


    /**
     * Return whether the content can be produced again.
     *
     * @return enum
     */
    public Regenerability getRegenerable()
    {
        return regenerable;
    }


    /**
     * Set up whether the content can be produced again.
     *
     * @param regenerable enum
     */
    public void setRegenerable(Regenerability regenerable)
    {
        this.regenerable = regenerable;
    }


    /**
     * Return the unique identifier of the process that produces the content.
     *
     * @return string
     */
    public String getRecipeProcessGUID()
    {
        return recipeProcessGUID;
    }


    /**
     * Set up the unique identifier of the process that produces the content.
     *
     * @param recipeProcessGUID string
     */
    public void setRecipeProcessGUID(String recipeProcessGUID)
    {
        this.recipeProcessGUID = recipeProcessGUID;
    }


    /**
     * Return the number of inputs that the recipe process reads.
     *
     * @return integer
     */
    public Integer getInputCount()
    {
        return inputCount;
    }


    /**
     * Set up the number of inputs that the recipe process reads.
     *
     * @param inputCount integer
     */
    public void setInputCount(Integer inputCount)
    {
        this.inputCount = inputCount;
    }


    /**
     * Return the number of inputs whose real-world resource was looked for and found.
     *
     * @return integer
     */
    public Integer getInputsPresent()
    {
        return inputsPresent;
    }


    /**
     * Set up the number of inputs whose real-world resource was looked for and found.
     *
     * @param inputsPresent integer
     */
    public void setInputsPresent(Integer inputsPresent)
    {
        this.inputsPresent = inputsPresent;
    }


    /**
     * Return the number of inputs whose real-world resource is confirmed to have gone.
     *
     * @return integer
     */
    public Integer getInputsMissing()
    {
        return inputsMissing;
    }


    /**
     * Set up the number of inputs whose real-world resource is confirmed to have gone.
     *
     * @param inputsMissing integer
     */
    public void setInputsMissing(Integer inputsMissing)
    {
        this.inputsMissing = inputsMissing;
    }


    /**
     * Return the number of inputs where it is not known whether the real-world resource is present.
     *
     * @return integer
     */
    public Integer getInputsNotMeasured()
    {
        return inputsNotMeasured;
    }


    /**
     * Set up the number of inputs where it is not known whether the real-world resource is present.
     *
     * @param inputsNotMeasured integer
     */
    public void setInputsNotMeasured(Integer inputsNotMeasured)
    {
        this.inputsNotMeasured = inputsNotMeasured;
    }


    /**
     * Return the elapsed time, in milliseconds, of the last successful run of the recipe process.
     *
     * @return long
     */
    public Long getRegenerationCostHint()
    {
        return regenerationCostHint;
    }


    /**
     * Set up the elapsed time, in milliseconds, of the last successful run of the recipe process.
     *
     * @param regenerationCostHint long
     */
    public void setRegenerationCostHint(Long regenerationCostHint)
    {
        this.regenerationCostHint = regenerationCostHint;
    }


    /**
     * Return where the cost hint came from.
     *
     * @return string
     */
    public String getCostHintBasis()
    {
        return costHintBasis;
    }


    /**
     * Set up where the cost hint came from.
     *
     * @param costHintBasis string
     */
    public void setCostHintBasis(String costHintBasis)
    {
        this.costHintBasis = costHintBasis;
    }


    /**
     * Return the evidence, rule or decision that this assessment is based on.
     *
     * @return string
     */
    public String getBasis()
    {
        return basis;
    }


    /**
     * Set up the evidence, rule or decision that this assessment is based on.
     *
     * @param basis string
     */
    public void setBasis(String basis)
    {
        this.basis = basis;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "DerivedDataProperties{" +
                "regenerable=" + regenerable +
                ", recipeProcessGUID='" + recipeProcessGUID + '\'' +
                ", inputCount=" + inputCount +
                ", inputsPresent=" + inputsPresent +
                ", inputsMissing=" + inputsMissing +
                ", inputsNotMeasured=" + inputsNotMeasured +
                ", regenerationCostHint=" + regenerationCostHint +
                ", costHintBasis='" + costHintBasis + '\'' +
                ", basis='" + basis + '\'' +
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
        if (this == objectToCompare)
        {
            return true;
        }
        if (objectToCompare == null || getClass() != objectToCompare.getClass())
        {
            return false;
        }
        if (! super.equals(objectToCompare))
        {
            return false;
        }
        DerivedDataProperties that = (DerivedDataProperties) objectToCompare;
        return regenerable == that.regenerable &&
                Objects.equals(recipeProcessGUID, that.recipeProcessGUID) &&
                Objects.equals(inputCount, that.inputCount) &&
                Objects.equals(inputsPresent, that.inputsPresent) &&
                Objects.equals(inputsMissing, that.inputsMissing) &&
                Objects.equals(inputsNotMeasured, that.inputsNotMeasured) &&
                Objects.equals(regenerationCostHint, that.regenerationCostHint) &&
                Objects.equals(costHintBasis, that.costHintBasis) &&
                Objects.equals(basis, that.basis);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), regenerable, recipeProcessGUID, inputCount, inputsPresent, inputsMissing, inputsNotMeasured, regenerationCostHint, costHintBasis, basis);
    }
}
