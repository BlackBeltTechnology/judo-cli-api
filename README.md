# JUDO CLI API

[![Build Status](https://github.com/BlackBeltTechnology/judo-cli-api/actions/workflows/build.yml/badge.svg)](https://github.com/BlackBeltTechnology/judo-cli-api/actions/workflows/build.yml)

API interfaces for the JUDO CLI tool. This module defines the contracts that connect the CLI framework to JUDO metamodels (ESM, PSM, ASM, RDBMS, UI), enabling unified querying, validation, and FQN resolution across all model types.

## Overview

`judo-cli-api` provides the bridge between the JUDO CLI and metamodel implementations:

- **Unified Model Integration** - Connect ESM, PSM, ASM, RDBMS, and UI metamodels to the CLI
- **Cross-Model GraphQL API** - Query all models through a unified GraphQL schema
- **FQN-Based Element Lookup** - Resolve elements by Fully Qualified Name across all metamodels
- **Model-Specific Validation** - Invoke each metamodel's validators through a common interface
- **Runtime Model Inspection** - Access metamodel structure and instances at runtime

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                      JUDO CLI Tool                          │
│  • GraphQL Query Engine                                      │
│  • Model Mutation Handler (ESM only)                         │
│  • Transformation Pipeline                                   │
│  • Daemon Server Process                                     │
│                                                              │
│  Depends on: judo-cli-api                                   │
└─────────────────────────────────────────────────────────────┘
                              ▲
                              │
                ┌─────────────┴─────────────┐
                │                           │
┌───────────────▼─────────────┐  ┌─────────▼───────────────┐
│   ModelSchema               │  │  FqnResolver            │
│   (judo-cli-api)            │  │  (judo-cli-api)         │
│                             │  │                         │
│   Implemented by:           │  │  Implemented by:        │
│   • judo-meta-esm           │  │  • judo-meta-esm        │
│   • judo-meta-psm           │  │  • judo-meta-psm        │
│   • judo-meta-asm           │  │  • judo-meta-asm        │
│   • judo-meta-rdbms         │  │  • judo-meta-rdbms      │
│   • judo-meta-ui            │  │  • judo-meta-ui         │
└─────────────────────────────┘  └─────────────────────────┘
        Provides:                      Provides:
        • EPackage/EClass access       • FQN → EObject lookup
        • Element streaming            • EObject → FQN reverse
        • Validation invocation        • XMI ID resolution
        • GraphQL schema info          • FQN collection
```

## How the CLI Connects to Metamodels

### Model Discovery and Binding

When the CLI loads a JUDO project:

```
myproject/
├── model/
│   └── myproject.model                 ← Source ESM
└── application/model/target/generated-resources/model/
    ├── myproject-psm.model             ← Generated PSM
    ├── myproject-asm.model             ← Generated ASM
    ├── myproject-rdbms_postgresql.model ← Generated RDBMS
    └── myproject-ui.model              ← Generated UI
```

The CLI:

1. **Discovers Implementations** via `ServiceLoader`
   - Each metamodel registers its `ModelSchema` in `META-INF/services/`
   
2. **Loads Models** into EMF `ResourceSet`
   
3. **Binds Schemas and Resolvers**
   ```java
   schema.bind(resourceSet);
   resolver.bind(resourceSet);
   ```

4. **Registers for Querying**
   - GraphQL engine uses `schema.getEPackages()` to build query schema
   - CLI caches validators for `validate` command

### FQN Resolution at Runtime

The **FqnResolver** locates elements when users query or mutate them:

```
User Query: resolve(fqn: "demo::entities::Customer")
        │
        ▼
    CLI FqnResolver Registry
        │
        ▼
    Select resolver for model type (ESM)
        │
        ▼
    EsmFqnResolver.resolve("demo::entities::Customer")
        │
        ▼
    Parse FQN: namespace="demo::entities", name="Customer"
        │
        ▼
    Traverse namespace hierarchy → Find EntityType
        │
        ▼
    Return EObject instance
```

### Per-Metamodel Runtime Information

Each `ModelSchema` provides runtime access to its metamodel:

#### **ESM (Entity Structure Model)**
```
getModelType()       → "esm"
getEPackages()       → StructurePackage, NamespacePackage, TypePackage
resolve(fqn)         → Finds EntityType, AttributeType by FQN
validate()           → Checks entity uniqueness, valid types, no cycles
supportsMutations()  → true (ESM is mutable)
```

#### **PSM (Platform Specific Model)**
```
getModelType()       → "psm"
getEPackages()       → PsmStructurePackage, PsmServicePackage
resolve(fqn)         → Mirrors ESM FQNs after transformation
validate()           → Checks service mappings, operation signatures
supportsMutations()  → false (read-only)
```

#### **ASM (Abstract Syntax Model)**
```
getModelType()       → "asm"
resolve(fqn)         → Maps to PSM elements
validate()           → Checks extensions, constraint expressions
supportsMutations()  → false (read-only)
```

#### **RDBMS**
```
getModelType()       → "rdbms"
resolve(fqn)         → Finds RdbmsTable by SQL name
validate()           → Checks SQL identifiers, column types, keys
supportsMutations()  → false (read-only)
```

#### **UI**
```
getModelType()       → "ui"
resolve(fqn)         → Finds Pages, Forms, Tables
validate()           → Checks page bindings, action references
supportsMutations()  → false (read-only)
```

## Core Interfaces

### ModelSchema - Data Access and Querying

```java
public interface ModelSchema {
    // Identity
    String getModelType();  // "esm", "psm", "asm", "rdbms", "ui"

    // Resource Binding
    void bind(ResourceSet resourceSet);
    void unbind();
    boolean isBound();
    ResourceSet getResourceSet();

    // EPackage/EClass Access (for GraphQL schema generation)
    Stream<EPackage> getEPackages();
    Stream<EClass> getConcreteEClasses();
    Stream<EObject> streamInstances(EClass eClass);

    // FQN Resolution
    Optional<EObject> resolve(String fqn);
    Optional<String> getFqn(EObject eObject);
    Stream<String> getFqnCollection();

    // Validation (invokes metamodel-specific validator)
    ValidationResult validate(Logger logger);

    // GraphQL Support
    boolean isAvailable();
    boolean supportsMutations();  // Only ESM returns true
}
```

### FqnResolver - Element Location

```java
public interface FqnResolver {
    void bind(ResourceSet resourceSet);
    boolean isBound();
    String getModelType();

    // FQN to EObject
    Optional<EObject> resolve(String fqn);
    
    // EObject to FQN
    Optional<String> getFqn(EObject eObject);
    
    // All FQNs in model
    Stream<String> getFqnCollection();

    // XMI ID resolution (for transformation tracing)
    Optional<EObject> resolveByXmiId(String xmiId);
}
```

### ModelValidator - Validation Invocation

```java
public interface ModelValidator {
    String getModelType();
    ValidationResult validate(Logger logger, EObject model);
}
```

## Validation Rules by Metamodel

### ESM Validator
- Entity names unique within namespace
- Attributes reference valid types
- Relations reference existing entities
- No circular inheritance chains
- Attribute modifiers are valid

### PSM Validator
- Mapped elements reference valid ESM types
- Services properly mapped
- Operations have valid signatures
- No orphaned mappings

### RDBMS Validator
- Table names valid SQL identifiers
- Column types supported by database
- Primary keys defined
- Foreign keys reference valid tables

### UI Validator
- Pages reference valid entities
- Form bindings are valid
- Actions reference valid operations
- Layout constraints satisfied

## CLI Usage Examples

### Query Flow
```
judo-cli graphql '{ esm { entitytypes { fqn name } } }'

CLI:
1. Route to EsmModelSchema
2. Call schema.streamInstances(ENTITY_TYPE)
3. For each entity: schema.getFqn(entity)
4. Return JSON results
```

### Validation Flow
```
judo-cli validate

CLI for each model:
1. Get ModelValidator for type
2. Call validator.validate(logger, model)
3. Collect ValidationResult
4. Print summary:
   ✓ ESM: Valid
   ✓ PSM: Valid
   ✗ RDBMS: 2 errors
```

## Module Structure

```
judo-cli-api/
├── src/main/java/hu/blackbelt/judo/cli/api/
│   ├── ModelSchema.java          # Data access interface
│   ├── FqnResolver.java          # FQN resolution interface
│   └── ModelValidator.java       # Validation interface
├── pom.xml
└── README.md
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

## OSGi Service Discovery

Each metamodel registers implementations in `META-INF/services/`:

```
# judo-meta-esm registers:
META-INF/services/hu.blackbelt.judo.cli.api.ModelSchema
  hu.blackbelt.judo.meta.esm.cli.EsmModelSchema

# judo-meta-psm registers:
META-INF/services/hu.blackbelt.judo.cli.api.ModelSchema
  hu.blackbelt.judo.meta.psm.cli.PsmModelSchema
```

## License

Eclipse Public License 2.0 (EPL-2.0)

Copyright (c) 2018-2025 BlackBelt Technology

## Related Projects

- [judo-cli](https://github.com/BlackBeltTechnology/judo-cli) - CLI tool
- [judo-meta-esm](https://github.com/BlackBeltTechnology/judo-meta-esm) - ESM metamodel
- [judo-meta-psm](https://github.com/BlackBeltTechnology/judo-meta-psm) - PSM metamodel
- [judo-meta-asm](https://github.com/BlackBeltTechnology/judo-meta-asm) - ASM metamodel
- [judo-meta-rdbms](https://github.com/BlackBeltTechnology/judo-meta-rdbms) - RDBMS metamodel
- [judo-meta-ui](https://github.com/BlackBeltTechnology/judo-meta-ui) - UI metamodel
