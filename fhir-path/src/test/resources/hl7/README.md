# HL7 FHIRPath test suite

`tests-fhir-r4.xml` is the R4 FHIRPath test suite from
[fhir-test-cases](https://github.com/FHIR/fhir-test-cases) (`r4/fhirpath/tests-fhir-r4.xml`, commit
`feda18337454adfeddc510d5e1afb6c3b9cb0dd9`), unchanged. `input/` holds the resources its tests read: the suite's
JSON examples as published, and its XML examples converted once to JSON with HAPI FHIR 6.8.0, which keeps every
element and the text of every decimal.

`known-failures.txt` lists the cases the engine does not pass and why. `HL7ConformanceTest` fails when a case
leaves or joins that list; to rewrite it after a deliberate change, run

```
./gradlew :fhir-path:test --tests '*HL7ConformanceTest' -Phl7.record=true
```
