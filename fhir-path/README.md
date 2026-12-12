# Module fhir-path

A [FHIRPath](https://hl7.org/fhirpath/) engine for FHIR resources held as JSON. It is a plain JVM module with no
Android dependency and no FHIR model dependency: callers encode their resource to JSON and evaluate expressions
against it.
