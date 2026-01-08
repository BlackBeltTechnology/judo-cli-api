package hu.blackbelt.judo.cli.api;

import java.util.List;

/**
 * Exception thrown when CLI model validation fails.
 * <p>
 * This exception provides a unified way to report validation errors
 * across all model types (ESM, PSM, ASM, RDBMS, UI). Each ValidatorImpl
 * catches model-specific exceptions and converts them to this format.
 * <p>
 * The exception message is pre-formatted for CLI output with all
 * validation errors listed.
 */
public class CliValidationException extends Exception {

    private final String modelType;
    private final ValidationType validationType;
    private final List<String> errors;

    /**
     * Creates a validation exception with a single error message.
     *
     * @param modelType the model type (e.g., "esm", "psm")
     * @param message   the error message
     */
    public CliValidationException(String modelType, String message) {
        this(modelType, null, message);
    }

    /**
     * Creates a validation exception with a single error message and validation type.
     *
     * @param modelType      the model type (e.g., "esm", "psm")
     * @param validationType the validation type that produced this error (EPSILON or ZETA)
     * @param message        the error message
     */
    public CliValidationException(String modelType, ValidationType validationType, String message) {
        super(message);
        this.modelType = modelType;
        this.validationType = validationType;
        this.errors = List.of(message);
    }

    /**
     * Creates a validation exception with a single error message and cause.
     *
     * @param modelType the model type (e.g., "esm", "psm")
     * @param message   the error message
     * @param cause     the underlying exception
     */
    public CliValidationException(String modelType, String message, Throwable cause) {
        this(modelType, null, message, cause);
    }

    /**
     * Creates a validation exception with a single error message, validation type, and cause.
     *
     * @param modelType      the model type (e.g., "esm", "psm")
     * @param validationType the validation type that produced this error (EPSILON or ZETA)
     * @param message        the error message
     * @param cause          the underlying exception
     */
    public CliValidationException(String modelType, ValidationType validationType, String message, Throwable cause) {
        super(message, cause);
        this.modelType = modelType;
        this.validationType = validationType;
        this.errors = List.of(message);
    }

    /**
     * Creates a validation exception with multiple error messages.
     *
     * @param modelType the model type (e.g., "esm", "psm")
     * @param errors    list of error messages
     */
    public CliValidationException(String modelType, List<String> errors) {
        this(modelType, null, errors);
    }

    /**
     * Creates a validation exception with multiple error messages and validation type.
     *
     * @param modelType      the model type (e.g., "esm", "psm")
     * @param validationType the validation type that produced this error (EPSILON or ZETA)
     * @param errors         list of error messages
     */
    public CliValidationException(String modelType, ValidationType validationType, List<String> errors) {
        super(formatMessage(modelType, validationType, errors));
        this.modelType = modelType;
        this.validationType = validationType;
        this.errors = List.copyOf(errors);
    }

    /**
     * Creates a validation exception with multiple error messages and a cause.
     *
     * @param modelType the model type (e.g., "esm", "psm")
     * @param errors    list of error messages
     * @param cause     the underlying exception
     */
    public CliValidationException(String modelType, List<String> errors, Throwable cause) {
        this(modelType, null, errors, cause);
    }

    /**
     * Creates a validation exception with multiple error messages, validation type, and a cause.
     *
     * @param modelType      the model type (e.g., "esm", "psm")
     * @param validationType the validation type that produced this error (EPSILON or ZETA)
     * @param errors         list of error messages
     * @param cause          the underlying exception
     */
    public CliValidationException(String modelType, ValidationType validationType, List<String> errors, Throwable cause) {
        super(formatMessage(modelType, validationType, errors), cause);
        this.modelType = modelType;
        this.validationType = validationType;
        this.errors = List.copyOf(errors);
    }

    /**
     * Returns the model type that failed validation.
     *
     * @return the model type identifier
     */
    public String getModelType() {
        return modelType;
    }

    /**
     * Returns the validation type that produced this error.
     *
     * @return the validation type (EPSILON or ZETA), or null if not specified
     */
    public ValidationType getValidationType() {
        return validationType;
    }

    /**
     * Returns the list of validation errors.
     *
     * @return unmodifiable list of error messages
     */
    public List<String> getErrors() {
        return errors;
    }

    private static String formatMessage(String modelType, ValidationType validationType, List<String> errors) {
        if (errors == null || errors.isEmpty()) {
            return formatPrefix(modelType, validationType) + " validation failed";
        }
        if (errors.size() == 1) {
            return errors.get(0);
        }
        StringBuilder sb = new StringBuilder();
        sb.append(formatPrefix(modelType, validationType))
          .append(" validation failed with ")
          .append(errors.size())
          .append(" errors:");
        for (String error : errors) {
            sb.append("\n  - ").append(error);
        }
        return sb.toString();
    }

    private static String formatPrefix(String modelType, ValidationType validationType) {
        if (validationType != null) {
            return modelType.toUpperCase() + " [" + validationType.name() + "]";
        }
        return modelType.toUpperCase();
    }
}
