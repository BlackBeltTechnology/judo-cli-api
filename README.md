# JUDO CLI API

[![Build Status](https://github.com/BlackBeltTechnology/judo-cli-api/actions/workflows/build.yml/badge.svg)](https://github.com/BlackBeltTechnology/judo-cli-api/actions/workflows/build.yml)

API interfaces for the JUDO Model CLI tool. This module defines the contracts that connect the CLI framework to JUDO metamodels (ESM, PSM, ASM, RDBMS, UI), enabling unified querying, validation, and FQN resolution across all model types.

## Overview

`judo-cli-api` provides the bridge between `judo-model-cli` and metamodel implementations:

- **FQN Resolution** - Resolve elements by Fully Qualified Name across all metamodels
- **Model Validation** - Invoke Epsilon (EVL) or Zeta (Java) validators through a common interface
- **Validation Type Selection** - Choose between EPSILON, ZETA, or BOTH validation engines
- **Runtime Model Inspection** - Access metamodel structure and instances at runtime

## Architecture

```
                    ┌───────────────────────────────────────────────────┐
                    │           judo-model-cli (Core)                   │
                    │  (runtime/judo-tatami/judo-model-cli)             │
                    │                                                   │
                    │  ┌─────────────────┐  ┌────────────────────────┐  │
                    │  │ GenericModel    │  │ ModelSchemaRegistry    │  │
                    │  │ Schema          │  │                        │  │
                    │  │                 │  │ • register(schema)     │  │
                    │  │ Wraps:          │  │ • get(modelType)       │  │
                    │  │ • FqnResolver   │  │ • validate(modelType)  │  │
                    │  │ • ModelValidator│  │ • resolve(fqn)         │  │
                    │  └────────┬────────┘  └────────────────────────┘  │
                    │           │                                       │
                    │  Commands: validate, query, graphql, etc.         │
                    └───────────┼───────────────────────────────────────┘
                                │
                    ┌───────────▼───────────┐
                    │    judo-cli-api       │
                    │    (this module)      │
                    │                       │
                    │  ┌─────────────────┐  │
                    │  │ FqnResolver     │  │  Interface for FQN resolution
                    │  └─────────────────┘  │
                    │  ┌─────────────────┐  │
                    │  │ ModelValidator  │  │  Interface for validation
                    │  └─────────────────┘  │
                    │  ┌─────────────────┐  │
                    │  │ ValidationType  │  │  EPSILON | ZETA | BOTH
                    │  └─────────────────┘  │
                    │  ┌─────────────────┐  │
                    │  │ CliValidation   │  │  Exception for errors
                    │  │ Exception       │  │
                    │  └─────────────────┘  │
                    └───────────┬───────────┘
                                │
        ┌───────────┬───────────┼───────────┬───────────┬───────────┐
        ▼           ▼           ▼           ▼           ▼           ▼
┌─────────────┐┌─────────────┐┌─────────────┐┌─────────────┐┌─────────────┐┌─────────────┐
│ judo-meta-  ││ judo-meta-  ││ judo-meta-  ││ judo-meta-  ││ judo-meta-  ││ judo-meta-  │
│ esm         ││ psm         ││ asm         ││ rdbms       ││ ui          ││ asm (Ecore) │
│             ││             ││             ││             ││             ││             │
│ EsmFqn      ││ PsmFqn      ││ AsmFqn      ││ RdbmsFqn    ││ UiFqn       ││ EcoreFqn    │
│ ResolverImpl││ ResolverImpl││ ResolverImpl││ ResolverImpl││ ResolverImpl││ ResolverImpl│
│             ││             ││             ││             ││             ││             │
│ EsmValidator││ PsmValidator││ AsmValidator││ RdbmsValid- ││ UiValidator ││ EcoreValid- │
│ Impl        ││ Impl        ││ Impl        ││ atorImpl    ││ Impl        ││ atorImpl    │
└─────────────┘└─────────────┘└─────────────┘└─────────────┘└─────────────┘└─────────────┘
```

## Module Structure

```
judo-cli-api/
└── src/main/java/hu/blackbelt/judo/cli/api/
    ├── FqnResolver.java           # FQN resolution interface
    ├── ModelValidator.java        # Validation interface
    ├── ValidationType.java        # Enum: EPSILON, ZETA, BOTH
    └── CliValidationException.java # Validation error container
```

## Core Interfaces

### FqnResolver - Element Location

Each metamodel implements this interface to provide FQN resolution for its elements.

```java
public interface FqnResolver {
    // Binding
    void bind(ResourceSet resourceSet);
    void unbind();
    boolean isBound();

    // Identity
    String getModelType();  // "esm", "psm", "asm", "rdbms", "ui"

    // Resolution
    Optional<EObject> resolve(String fqn);
    Optional<String> getFqn(EObject eObject);
    Stream<String> getFqnCollection();
    Stream<String> findByPattern(String pattern);  // Regex matching

    // XMI ID support (for transformation tracing)
    Optional<EObject> resolveByXmiId(String xmiId);
}
```

### ModelValidator - Validation Invocation

Each metamodel implements this interface to provide validation capabilities.

```java
public interface ModelValidator {
    // Identity
    String getModelType();  // "esm", "psm", "asm", "rdbms", "ui"

    // Supported validation engines
    Set<ValidationType> getSupportedTypes();  // {EPSILON, ZETA, BOTH}

    // Validation
    void validate(Logger logger, Object model) throws CliValidationException;
    void validate(Logger logger, Object model, ValidationType type) throws CliValidationException;
}
```

### ValidationType - Validation Engine Selection

```java
public enum ValidationType {
    EPSILON,  // Epsilon Validation Language (.evl) scripts
    ZETA,     // Java-based validation (Zeta framework)
    BOTH      // Run both and collect all errors
}
```

### CliValidationException - Error Container

```java
public class CliValidationException extends Exception {
    String getModelType();           // Which model failed
    ValidationType getValidationType(); // Which validator failed (may be null)
    List<String> getErrors();        // All error messages
}
```

## Metamodel Implementations

Each metamodel provides implementations in their `cli` package:

| Metamodel | FqnResolver Implementation | Validator Implementation |
|-----------|---------------------------|-------------------------|
| judo-meta-esm | `EsmFqnResolverImpl` | `EsmValidatorImpl` |
| judo-meta-psm | `PsmFqnResolverImpl` | `PsmValidatorImpl` |
| judo-meta-asm | `AsmFqnResolverImpl` | `AsmValidatorImpl` |
| judo-meta-asm (Ecore) | `EcoreFqnResolverImpl` | `EcoreValidatorImpl` |
| judo-meta-rdbms | `RdbmsFqnResolverImpl` | `RdbmsValidatorImpl` |
| judo-meta-ui | `UiFqnResolverImpl` | `UiValidatorImpl` |

### Validator Architecture

Each `ValidatorImpl` orchestrates between two validation engines:

```
┌─────────────────────────────────────────────────────────────┐
│                     EsmValidatorImpl                         │
│                  (implements ModelValidator)                 │
│                                                             │
│   validate(logger, model, ValidationType.EPSILON)           │
│        │                                                    │
│        └──► EsmEpsilonValidator.validateEsm(...)           │
│                    │                                        │
│                    └──► Executes esm.evl script            │
│                                                             │
│   validate(logger, model, ValidationType.ZETA)             │
│        │                                                    │
│        └──► EsmValidator.validateEsm(...)                  │
│                    │                                        │
│                    └──► Runs Java validation rules         │
│                                                             │
│   validate(logger, model, ValidationType.BOTH)             │
│        │                                                    │
│        ├──► EsmEpsilonValidator (collects errors)          │
│        └──► EsmValidator (collects errors)                 │
│                    │                                        │
│                    └──► Combines all errors                │
└─────────────────────────────────────────────────────────────┘
```

## Integration with judo-model-cli

The CLI tool (`judo-model-cli`) uses this API through `GenericModelSchema`:

```java
// In judo-model-cli: GenericModelSchema wraps the API interfaces
GenericModelSchema esmSchema = GenericModelSchema.builder()
    .modelType("esm")
    .namespaceUriPrefix("http://blackbelt.hu/judo/meta/esm")
    .fqnResolver(new EsmFqnResolverImpl())
    .validator(new EsmValidatorImpl())
    .supportsMutations(true)
    .build();

// Register with the schema registry
ModelSchemaRegistry registry = new ModelSchemaRegistry();
registry.register(esmSchema);

// Use via CLI commands
// validate --model esm --type zeta
registry.get("esm").ifPresent(schema ->
    schema.validate(logger, ValidationType.ZETA));
```

## CLI Usage Examples

### Validation with Type Selection

```bash
# Validate ESM with Epsilon (default)
judo-model-cli validate --model esm

# Validate ESM with Zeta (Java-based)
judo-model-cli validate --model esm --type zeta

# Validate ESM with both engines
judo-model-cli validate --model esm --type both

# Validate all models
judo-model-cli validate --all --type zeta
```

### FQN Resolution

```bash
# Resolve an element by FQN
judo-model-cli query 'resolve(fqn: "demo::entities::Customer")'

# List all FQNs matching a pattern
judo-model-cli query 'fqns(pattern: ".*Customer.*")'
```

## Dependencies

| Dependency | Version | Purpose |
|-----------|---------|---------|
| EMF Ecore | 2.38.0 | EObject, EClass, ResourceSet |
| EMF Common | 2.41.0 | EMF utilities |
| SLF4J API | 2.0.16 | Logging interface |

## Building

```bash
mvn clean install
```

## Maven Dependency

```xml
<dependency>
    <groupId>hu.blackbelt.judo.cli</groupId>
    <artifactId>judo-cli-api</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

## Why This API Exists

The `judo-cli-api` module exists to **break circular dependencies**:

```
                    ┌──────────────────┐
                    │  judo-model-cli  │
                    │    (Core CLI)    │
                    └────────┬─────────┘
                             │
                             │ depends on API only
                             ▼
                    ┌──────────────────┐
                    │   judo-cli-api   │◄─────────────────┐
                    │  (Interfaces)    │                  │
                    └──────────────────┘                  │
                             ▲                            │
                             │ implements                 │ depends on
                             │                            │
        ┌────────────────────┼────────────────────┐       │
        │                    │                    │       │
        ▼                    ▼                    ▼       │
┌─────────────┐      ┌─────────────┐      ┌─────────────┐│
│ judo-meta-  │      │ judo-meta-  │      │ judo-meta-  ││
│ esm         │      │ psm         │      │ ui          ││
│             │      │             │      │             ││
│ Implements: │      │ Implements: │      │ Implements: ││
│ FqnResolver │      │ FqnResolver │      │ FqnResolver ││
│ ModelValid- │      │ ModelValid- │      │ ModelValid- ││
│ ator        │      │ ator        │      │ ator        ││
└─────────────┘      └─────────────┘      └─────────────┘│
        │                    │                    │       │
        └────────────────────┴────────────────────┴───────┘
```

Without this API layer:
- `judo-model-cli` would need to depend on all metamodels
- Each metamodel would need to depend on CLI types
- This creates a circular dependency

With the API layer:
- `judo-model-cli` depends only on `judo-cli-api`
- Metamodels implement `judo-cli-api` interfaces
- Metamodels can depend on `judo-cli-api` without depending on CLI

## License

Eclipse Public License 2.0 (EPL-2.0)

Copyright (c) 2018-2025 BlackBelt Technology

## Related Projects

- [judo-model-cli](https://github.com/BlackBeltTechnology/judo-tatami) - CLI tool (submodule of judo-tatami)
- [judo-meta-esm](https://github.com/BlackBeltTechnology/judo-meta-esm) - ESM metamodel
- [judo-meta-psm](https://github.com/BlackBeltTechnology/judo-meta-psm) - PSM metamodel
- [judo-meta-asm](https://github.com/BlackBeltTechnology/judo-meta-asm) - ASM metamodel
- [judo-meta-rdbms](https://github.com/BlackBeltTechnology/judo-meta-rdbms) - RDBMS metamodel
- [judo-meta-ui](https://github.com/BlackBeltTechnology/judo-meta-ui) - UI metamodel
