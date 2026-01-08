package hu.blackbelt.judo.cli.api;

import java.util.Set;
import org.slf4j.Logger;

/**
 * Interface for model validation.
 * <p>
 * Implementations provide model-specific validation logic using
 * Epsilon EVL scripts or Zeta Java-based validation.
 * <p>
 * This interface is in model-cli-api to avoid circular dependencies.
 * Model modules implement this interface, and model-cli-core uses it.
 */
public interface ModelValidator {

    /**
     * Validates the given model using the default validation type (EPSILON).
     *
     * @param logger the logger for validation messages
     * @param model  the model object to validate (type depends on model kind)
     * @throws CliValidationException if validation fails
     */
    void validate(Logger logger, Object model) throws CliValidationException;

    /**
     * Validates the given model using the specified validation type.
     * <p>
     * If {@link ValidationType#BOTH} is specified, both EPSILON and ZETA
     * validators will run and all errors will be collected.
     *
     * @param logger the logger for validation messages
     * @param model  the model object to validate (type depends on model kind)
     * @param type   the validation type to use (EPSILON, ZETA, or BOTH)
     * @throws CliValidationException if validation fails
     */
    default void validate(Logger logger, Object model, ValidationType type) throws CliValidationException {
        // Default implementation delegates to the basic validate method
        // Subclasses should override to support multiple validation types
        validate(logger, model);
    }

    /**
     * Returns the set of validation types supported by this validator.
     * <p>
     * Used by the CLI to display available options and validate user input.
     *
     * @return set of supported validation types
     */
    default Set<ValidationType> getSupportedTypes() {
        return Set.of(ValidationType.EPSILON);
    }

    /**
     * Returns the model type identifier (e.g., "esm", "psm", "asm").
     *
     * @return the model type string
     */
    String getModelType();
}
