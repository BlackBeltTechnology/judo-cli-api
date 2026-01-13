package hu.blackbelt.judo.cli.api;

import org.slf4j.Logger;

/**
 * Interface for model validation.
 * <p>
 * Implementations provide model-specific validation logic using
 * Epsilon EVL scripts.
 * <p>
 * This interface is in judo-cli-api to avoid circular dependencies.
 * Model modules implement this interface, and judo-model-cli uses it.
 * <p>
 * Note: Zeta validation support was removed - see JNG-6354.
 */
public interface ModelValidator {

    /**
     * Validates the given model using EVL validation.
     *
     * @param logger the logger for validation messages
     * @param model  the model object to validate (type depends on model kind)
     * @throws CliValidationException if validation fails
     */
    void validate(Logger logger, Object model) throws CliValidationException;

    // Multi-type validation removed - see JNG-6354
    // void validate(Logger logger, Object model, ValidationType type)
    // Set<ValidationType> getSupportedTypes()

    /**
     * Returns the model type identifier (e.g., "esm", "psm", "asm").
     *
     * @return the model type string
     */
    String getModelType();
}
