# Maia Framework

Maia is a framework for building full-stack web applications or microservices 
based on a Kotlin, Angular, Spring Boot and PostgreSQL tech stack.

## Why?

Spring Boot is a fantastic framework. It saves us so much time by doing so 
much of the generic stuff that is not specific to the business functionality
of our applications. But even so, we still have a lot of generic work
to do.

Maia adds on top of what Spring Boot provides. It aims to get you closer to
the point where you don't have to write generic code and can focus more of
your effort on the business logic of your application.

## How?

At the heart of Maia is a code generator. That's already going to put a lot of 
people off because code generators are unloved. Even the Spring 
Boot documentation proudly states that their framework contains "Absolutely 
no code generation". But this framework embraces it. To understand
why we think the good outweighs the bad, see 
[Generate source code instead of using runtime proxies](adr/0002-generate-code-instead-of-runtime-proxies.md).

See the [Getting Started](getting_started.md) section to begin creating your first application.



## Entity validators in a batch Job

A generated Entity validator (for example `ValidationSampleValidator`) is a plain class. It takes its lookups through
its constructor: one interface per unique index and per foreign key, all in the domain layer. REST uses the repo-backed
defaults (`ValidationSampleUniqueLookups`, `ValidationSampleForeignKeyLookups`). A Job builds the same validator with
its own lookups, for example wrapping the repo-backed ones in a cache that lives for one run:

```kotlin
val caching = CachingValidationSampleForeignKeyLookups(foreignKeyLookups, foreignKeyLookups)
val validator = ValidationSampleValidator(
    groupCodeAndItemCodeLookup = uniqueLookups, uniqueCodeLookup = uniqueLookups,
    refExistsLookup = caching, optionalRefExistsLookup = caching
)
rows.map { validator.validate(it) }   // a ValidationResult per row; validate() never throws
```

Cache only for the length of one run, and do not cache unique lookups (earlier rows of the run can change the answer).
`validate()` returns a `ValidationResult`, so the Job records each row's Violations and carries on; call
`throwIfInvalid()` only if a failure should stop the run. The worked, tested example is `ValidationSampleBatchValidation`
in `maia-showcase/service`.
