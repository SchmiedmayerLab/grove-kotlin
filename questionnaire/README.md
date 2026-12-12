# Module questionnaire

Shows a FHIR R4 `Questionnaire` for the participant to answer and hands over the completed
`QuestionnaireResponse`. It renders one page per top-level group, evaluates enable conditions,
calculated values, constraints and other FHIRPath expressions as the participant answers, blocks
Continue until the page is complete, and asks before discarding entered answers. The rows and page
layout come from `ui-questionnaire`.

## Setup

Register the module with the `QuestionnaireConfigSource` that supplies each questionnaire's
configuration; the module registers it in the dependency graph. The writer context is optional;
when given, every response records the app and device that wrote it:

```kotlin
questionnaire {
    configSource { AppQuestionnaireConfigSource(questionnaires = dependency()) }
    writerContext {
        QuestionnaireWriterContext(
            applicationIdentifierSystem = "https://example.org/fhir/applications",
            applicationIdentifier = BuildConfig.APPLICATION_ID,
            applicationName = "Example",
            applicationVersion = BuildConfig.VERSION_NAME,
        )
    }
}
```

The config source answers an id with the questionnaire, who the response is about, and what to do
with the completed response. `onSubmit` returns a `Result<Unit>`; a failure keeps the screen open:

```kotlin
class AppQuestionnaireConfigSource(
    private val questionnaires: QuestionnaireStore,
) : QuestionnaireConfigSource {
    override suspend fun load(id: String): Result<QuestionnaireConfig> =
        questionnaires.find(id).map { questionnaire ->
            QuestionnaireConfig(
                questionnaire = questionnaire,
                // Optional: who and what the response is about.
                responseContext = QuestionnaireConfig.ResponseContext(subject = Reference("Patient/123")),
                onSubmit = { response -> questionnaires.upload(response) },
            )
        }
}
```

Questions are shown in the language of the registered `LocaleProvider` (`core-foundation`) when the
questionnaire translates them, else in its own language; without one, the device's.

## Usage

Show the screen for a questionnaire id, for example as a navigation entry. It keeps only the id
across process death and loads the configuration again from the config source. The screen waits
for `onSubmit`, closes on success and stays open with a message on failure. `onDismiss` is called
once the screen closes, whether submitted or not.

```kotlin
QuestionnaireScreen(
    questionnaireId = "weekly-check-in",
    onDismiss = { backStack.removeLastOrNull() },
)
```

## Validation

`QuestionnaireValidator` reports what keeps a questionnaire from being shown and answered:
unsupported items, failing expressions, nothing to show, or a response that can't be written (such
as without a url, a semantic version or a language). It is registered with the module, and
`QuestionnaireValidator.create()` works without it, for example in a unit test over the
questionnaires an app ships:

```kotlin
val validation = QuestionnaireValidator.create().validate(questionnaire)
assertThat(validation.issues).isEmpty()
```
