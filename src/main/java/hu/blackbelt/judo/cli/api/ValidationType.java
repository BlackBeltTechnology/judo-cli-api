package hu.blackbelt.judo.cli.api;

/**
 * Enum for selecting which validation engine to use.
 * <p>
 * Currently only EPSILON (EVL) validation is available.
 * Zeta validation support was removed - see JNG-6354.
 */
public enum ValidationType {
    /**
     * Use Epsilon Validation Language (.evl) based validation.
     * Scripts are executed via model-specific EpsilonValidator classes.
     */
    EPSILON

    // ZETA and BOTH removed - see JNG-6354
    // Zeta validation framework is not currently available
}
