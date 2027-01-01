# AGENTS.md — `src/main/java/hu/blackbelt/judo/cli/api`

Public API of the judo CLI validation layer: exception type, validator and FQN resolver interfaces, and a FQN cache (`FqnCache`; its `getCache` lookups never hit).

| File | Purpose |
| --- | --- |
| `CliValidationException.java` | Checked exception with `modelType`, `validationType` and `errors`. Single-message constructors use `List.of`, which rejects null. One error gives the bare message. Several errors give a header with the upper-cased model type, the validation type in brackets when set and the error count. Javadoc still mentions ZETA, which was removed. |
| `FqnCache.java` | Guava cache of FQN to `EObject` and back. `getCache` is meant to give one instance per `ResourceSet`, but its outer cache is `weakKeys()` on a new `CacheKey` per call, so lookups compare by identity and never hit. `invalidate` drops entries for a `ResourceSet`. `findByPattern` and `getFqnCollection` see only FQNs indexed by `getFqn`. |
| `FqnResolver.java` | Interface for model-specific FQN lookup: `bind`, `unbind`, `isBound`, `getModelType`, `resolve`, `getFqn`, `getFqnCollection`, `resolveByXmiId`. Default `findByPattern` filters `getFqnCollection()` with `String.matches` and returns all FQNs for a null or empty pattern. |
| `ModelValidator.java` | Interface for EVL-based model validation. `validate(Logger, Object)` throws `CliValidationException`; `getModelType` returns an identifier such as `esm`. Multi-type overloads are commented out (JNG-6354). |
| `ValidationType.java` | Enum with one constant, `EPSILON`. ZETA and BOTH were removed (JNG-6354). Code that names them will not compile. |
