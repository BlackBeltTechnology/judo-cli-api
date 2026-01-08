package hu.blackbelt.judo.cli.api;

/**
 * Enum for selecting which validation engine to use.
 * <p>
 * JUDO models support two validation approaches:
 * <ul>
 *   <li><b>EPSILON</b> - Epsilon Validation Language (.evl) script-based validation</li>
 *   <li><b>ZETA</b> - Java-based validation using the Zeta validation framework</li>
 * </ul>
 * <p>
 * Use {@link #BOTH} to run both validators and collect all errors/warnings.
 */
public enum ValidationType {
    /**
     * Use Epsilon Validation Language (.evl) based validation.
     * Scripts are executed via model-specific EpsilonValidator classes.
     */
    EPSILON,

    /**
     * Use Java-based validation via the Zeta validation framework.
     * Validation rules are defined in Java classes.
     */
    ZETA,

    /**
     * Run both EPSILON and ZETA validators.
     * Errors and warnings from both are collected and reported.
     */
    BOTH
}
