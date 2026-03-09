# cli-api Specification

## Purpose
Defines interface contracts for FQN resolution and model validation that bridge `judo-model-cli` to JUDO metamodel implementations, and provides a high-performance bidirectional caching layer for FQN lookups.

## Architecture
- **`FqnResolver`** — Interface with `bind`/`unbind` lifecycle, bidirectional `resolve(fqn)`/`getFqn(eObject)` methods, pattern matching, and XMI ID resolution
- **`FqnCache`** — Guava `LoadingCache`-based dual cache (forward: FQN→EObject, reverse: EObject→FQN) keyed per `ResourceSet` via identity-based `CacheKey`
- **`ModelValidator`** — Interface accepting a model object and `Logger`, throwing `CliValidationException` on failure
- **`ValidationType`** — Enum with single value `EPSILON`
- **`CliValidationException`** — Exception carrying `modelType`, `validationType`, and immutable `List<String> errors`

## Requirements

### Requirement: FqnResolver lifecycle management
FqnResolver implementations SHALL support binding to and unbinding from an EMF ResourceSet.

#### Scenario: Bind resolver to ResourceSet
- **GIVEN** an unbound FqnResolver instance
- **WHEN** `bind(resourceSet)` is called with a valid ResourceSet
- **THEN** `isBound()` returns `true` and FQN resolution operations become available

#### Scenario: Unbind resolver
- **GIVEN** a bound FqnResolver instance
- **WHEN** `unbind()` is called
- **THEN** `isBound()` returns `false`

### Requirement: Forward FQN resolution
FqnResolver implementations SHALL resolve a Fully Qualified Name string to an Optional EObject.

#### Scenario: Resolve existing FQN
- **GIVEN** a bound FqnResolver with a ResourceSet containing an element with FQN `demo::entities::Customer`
- **WHEN** `resolve("demo::entities::Customer")` is called
- **THEN** an `Optional` containing the corresponding EObject is returned

#### Scenario: Resolve non-existent FQN
- **GIVEN** a bound FqnResolver
- **WHEN** `resolve("nonexistent::Fqn")` is called
- **THEN** `Optional.empty()` is returned

### Requirement: Reverse FQN resolution
FqnResolver implementations SHALL resolve an EObject to its Optional FQN string.

#### Scenario: Get FQN for known element
- **GIVEN** a bound FqnResolver and an EObject that exists in the ResourceSet
- **WHEN** `getFqn(eObject)` is called
- **THEN** an `Optional` containing the FQN string is returned

### Requirement: Pattern-based FQN search
FqnResolver SHALL provide a default method `findByPattern(String pattern)` that filters all FQNs by regex.

#### Scenario: Search FQNs by regex
- **GIVEN** a bound FqnResolver with FQNs including `demo::entities::Customer` and `demo::entities::Order`
- **WHEN** `findByPattern(".*Customer.*")` is called
- **THEN** a Stream containing `demo::entities::Customer` is returned

### Requirement: XMI ID resolution
FqnResolver implementations SHALL support resolving elements by their XMI ID for transformation tracing.

#### Scenario: Resolve by XMI ID
- **GIVEN** a bound FqnResolver and an element with XMI ID `_abc123`
- **WHEN** `resolveByXmiId("_abc123")` is called
- **THEN** an `Optional` containing the corresponding EObject is returned

### Requirement: FqnCache bidirectional caching
FqnCache SHALL provide O(1) lookups for both FQN→EObject and EObject→FQN after initial population.

#### Scenario: Cache hit on forward lookup
- **GIVEN** an FqnCache instance with a previously resolved FQN `demo::entities::Customer`
- **WHEN** `resolve("demo::entities::Customer")` is called again
- **THEN** the cached EObject is returned without scanning the ResourceSet

#### Scenario: Cache miss triggers ResourceSet scan
- **GIVEN** an FqnCache instance with no cached entry for `demo::entities::Order`
- **WHEN** `resolve("demo::entities::Order")` is called
- **THEN** an O(n) scan through the ResourceSet is performed, the result is cached, and the EObject is returned

### Requirement: FqnCache per-ResourceSet isolation
FqnCache SHALL maintain separate cache instances per ResourceSet, identified by identity-based CacheKey.

#### Scenario: Different ResourceSets get different caches
- **GIVEN** two distinct ResourceSet instances
- **WHEN** `FqnCache.getCache(rs1, fqnComputer)` and `FqnCache.getCache(rs2, fqnComputer)` are called
- **THEN** two separate FqnCache instances are returned

### Requirement: FqnCache expiration
FqnCache entries SHALL expire after a configurable time period, defaulting to 300 seconds.

#### Scenario: Default expiration
- **WHEN** no `FqnCacheExpiration` system property is set
- **THEN** cache entries expire after 300 seconds of no access

#### Scenario: Custom expiration
- **GIVEN** system property `FqnCacheExpiration` set to `600`
- **WHEN** FqnCache is initialized
- **THEN** cache entries expire after 600 seconds of no access

### Requirement: FqnCache invalidation
FqnCache SHALL support explicit invalidation of all cached data for a given ResourceSet.

#### Scenario: Invalidate cache
- **GIVEN** a populated FqnCache for a ResourceSet
- **WHEN** `FqnCache.invalidate(resourceSet)` is called
- **THEN** all cached FQN mappings for that ResourceSet are cleared

### Requirement: Model validation via Epsilon
ModelValidator implementations SHALL validate a model using Epsilon Validation Language (EVL) scripts.

#### Scenario: Valid model
- **GIVEN** a ModelValidator implementation and a valid model
- **WHEN** `validate(logger, model)` is called
- **THEN** no exception is thrown

#### Scenario: Invalid model
- **GIVEN** a ModelValidator implementation and a model with validation errors
- **WHEN** `validate(logger, model)` is called
- **THEN** a `CliValidationException` is thrown containing the error messages

### Requirement: CliValidationException error aggregation
CliValidationException SHALL carry an immutable list of error messages along with model type and validation type metadata.

#### Scenario: Single error
- **WHEN** `new CliValidationException("esm", ValidationType.EPSILON, "Missing required field")` is created
- **THEN** `getModelType()` returns `"esm"`, `getValidationType()` returns `EPSILON`, and `getErrors()` returns a single-element list

#### Scenario: Multiple errors
- **WHEN** `new CliValidationException("psm", ValidationType.EPSILON, List.of("Error 1", "Error 2"))` is created
- **THEN** `getErrors()` returns an unmodifiable list with both errors

### Requirement: Model type identification
Both FqnResolver and ModelValidator SHALL expose a `getModelType()` method returning a string identifier (e.g., `"esm"`, `"psm"`, `"asm"`, `"rdbms"`, `"ui"`).

#### Scenario: Model type consistency
- **GIVEN** an ESM FqnResolver and ESM ModelValidator
- **WHEN** `getModelType()` is called on both
- **THEN** both return `"esm"`
