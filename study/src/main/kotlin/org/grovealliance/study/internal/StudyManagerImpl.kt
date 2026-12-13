//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

@file:Suppress("detekt:TooManyFunctions")

package org.grovealliance.study.internal

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.foundation.LocaleProvider
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.scheduler.AllowedCompletionPolicy
import org.grovealliance.scheduler.InstantRange
import org.grovealliance.scheduler.NotificationThread
import org.grovealliance.scheduler.NotificationTime
import org.grovealliance.scheduler.Schedule
import org.grovealliance.scheduler.Scheduler
import org.grovealliance.scheduler.ShadowedOutcomesHandling
import org.grovealliance.scheduler.Task
import org.grovealliance.scheduler.TaskCategory
import org.grovealliance.scheduler.TaskContext
import org.grovealliance.scheduler.TaskDraft
import org.grovealliance.study.ScheduledTaskAction
import org.grovealliance.study.ScheduledTaskActionKey
import org.grovealliance.study.StudyContext
import org.grovealliance.study.StudyContextKey
import org.grovealliance.study.StudyEnrollment
import org.grovealliance.study.StudyEnrollmentException
import org.grovealliance.study.StudyManager
import org.grovealliance.study.StudyTaskCategories
import org.grovealliance.study.StudyTaskId
import org.grovealliance.studydefinition.Component
import org.grovealliance.studydefinition.ComponentSchedule
import org.grovealliance.studydefinition.NotificationsConfig
import org.grovealliance.studydefinition.OneTimeSchedule
import org.grovealliance.studydefinition.ScheduleDefinition
import org.grovealliance.studydefinition.StudyBundle
import org.grovealliance.studydefinition.StudyLifecycleEvent
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Default [StudyManager] implementation.
 *
 * Enrollments are persisted through [enrollmentDao]; each study's component schedules are compiled
 * into [scheduler] tasks tagged with a [StudyContext]. Tasks belonging to a study share a task-id
 * prefix, which drives cleanup on unenrollment and revision changes.
 */
internal class StudyManagerImpl @Suppress("detekt:LongParameterList") constructor(
    private val enrollmentDao: StudyEnrollmentDao,
    private val scheduler: Scheduler,
    private val scheduleCompiler: ScheduleCompiler,
    private val timeProvider: TimeProvider,
    private val bundleStore: BundleStore,
    private val mapper: StudyEnrollmentMapper,
    private val scope: CoroutineScope,
    private val healthCollector: StudyHealthCollector?,
    localeProvider: LocaleProvider,
) : StudyManager {

    private val logger by groveLogger()

    @Volatile
    private var preferredLocale: Locale = localeProvider.getCurrentLocale()
    private val zone: ZoneId = timeProvider.currentZone()
    private val knownBundles = ConcurrentHashMap<UUID, StudyBundle>()
    private val storedBundles = ConcurrentHashMap<UUID, StudyBundle>()
    private val healthConfigurationMutex = Mutex()

    override val enrollments: Flow<List<StudyEnrollment>> =
        enrollmentDao.observeAll().map { entities -> entities.map { mapper.mapModel(it) } }

    override fun configure() {
        scope.launch {
            reconcileStoredEnrollments()
            removeOrphanedTasks()
            removeOrphanedStudyBundles()
            observeCompletedTaskEvents()
        }
    }

    override suspend fun studyEnrollments(): List<StudyEnrollment> =
        enrollmentDao.all().map { mapper.mapModel(it) }

    override suspend fun enrollment(id: UUID): StudyEnrollment? =
        enrollmentDao.byId(id.toString())?.let { mapper.mapModel(it) }

    override suspend fun studyBundle(enrollment: StudyEnrollment): StudyBundle? =
        storedBundle(enrollment.id)?.takeIf { it.studyDefinition.studyRevision == enrollment.studyRevision }

    /**
     * The bundle stored for the enrollment with [enrollmentId], opened once and kept until it is
     * replaced or deleted; `null` when none is stored or it cannot be opened.
     */
    private suspend fun storedBundle(enrollmentId: UUID): StudyBundle? =
        storedBundles[enrollmentId] ?: runCatchingAsync { bundleStore.open(enrollmentId) }
            .onFailure { logger.e(it) { "Unable to open the study bundle stored for an enrollment." } }
            .getOrNull()
            ?.also { storedBundles[enrollmentId] = it }

    override suspend fun enroll(studyBundle: StudyBundle, enrollmentDate: Instant?) {
        val date = enrollmentDate ?: timeProvider.nowInstant()
        val definition = studyBundle.studyDefinition

        val existing = enrollmentDao.byStudyId(definition.id.toString())
        if (existing.isNotEmpty()) {
            resolveReenrollment(existing, definition.studyRevision, studyBundle)
            return
        }

        definition.metadata.studyDependency?.let { dependency ->
            val enrolledInDependency = enrollmentDao.all().any { UUID.fromString(it.studyId) == dependency }
            if (!enrolledInDependency) throw StudyEnrollmentException.MissingStudyDependency()
        }

        val enrollmentId = UUID.randomUUID()
        val storedBundle = bundleStore.store(enrollmentId, studyBundle)
        storedBundles[enrollmentId] = storedBundle
        val enrollment = StudyEnrollment(
            id = enrollmentId,
            enrollmentDate = date,
            studyId = definition.id,
            studyRevision = definition.studyRevision,
        )
        enrollmentDao.upsert(mapper.mapEntity(enrollment))

        registerStudyTasks(enrollment, storedBundle)
        if (isToday(date)) {
            handleLifecycleEvent(StudyLifecycleEvent.Enrollment, enrollment, storedBundle, date)
        }
        // Anchored to the enrollment date rather than the current moment, so that a participant
        // enrolling with an earlier date resumes their existing timeline instead of restarting it.
        handleLifecycleEvent(StudyLifecycleEvent.Activation, enrollment, storedBundle, date)
        updateHealthConfiguration()
    }

    override suspend fun unenroll(enrollment: StudyEnrollment) {
        deleteTasksWithPrefix(StudyTaskId.prefix(enrollment.studyId))
        enrollmentDao.delete(enrollment.id.toString())
        bundleStore.delete(enrollment.id)
        storedBundles.remove(enrollment.id)
        updateHealthConfiguration()
    }

    override suspend fun informAboutStudies(studyBundles: Collection<StudyBundle>) {
        studyBundles.forEach { bundle ->
            knownBundles.merge(bundle.studyDefinition.id, bundle) { known, informed ->
                if (informed.studyDefinition.studyRevision >= known.studyDefinition.studyRevision) informed else known
            }
        }
        updateOutdatedEnrollments(studyBundles)
        updateHealthConfiguration()
    }

    private suspend fun updateOutdatedEnrollments(studyBundles: Collection<StudyBundle>) {
        for (bundle in studyBundles) {
            val definition = bundle.studyDefinition
            val outdated = enrollmentDao.byStudyId(definition.id.toString())
                .filter { it.studyRevision.toUInt() < definition.studyRevision }
            for (entity in outdated) {
                val enrollmentId = UUID.fromString(entity.id)
                val storedBundle = bundleStore.store(enrollmentId, bundle)
                storedBundles[enrollmentId] = storedBundle
                enrollmentDao.updateRevision(entity.id, definition.studyRevision.toLong())
                val updated = mapper.mapModel(entity).copy(studyRevision = definition.studyRevision)
                registerStudyTasks(updated, storedBundle)
            }
        }
    }

    override suspend fun removeOrphanedTasks() {
        val activeStudyIds = enrollmentDao.all().map { UUID.fromString(it.studyId) }.toSet()
        val orphanIds = scheduler.queryTasks(
            range = ALL_TIME,
            predicate = { task ->
                task.id.startsWith(StudyTaskId.PREFIX) &&
                    activeStudyIds.none { task.id.startsWith(StudyTaskId.prefix(it)) }
            },
        ).map { it.id }.toSet()
        orphanIds.forEach { deleteAllVersions(it) }
    }

    override suspend fun removeOrphanedStudyBundles() {
        val activeIds = enrollmentDao.all().map { UUID.fromString(it.id) }.toSet()
        bundleStore.deleteOrphans(activeIds)
        storedBundles.keys.retainAll(activeIds)
    }

    private suspend fun resolveReenrollment(
        existing: List<StudyEnrollmentEntity>,
        incomingRevision: UInt,
        studyBundle: StudyBundle,
    ) {
        val single = existing.singleOrNull()
            ?: throw StudyEnrollmentException.AlreadyEnrolledInNewerRevision()
        when {
            single.studyRevision.toUInt() == incomingRevision ->
                logger.i { "Ignoring enrollment: already enrolled at this revision." }
            single.studyRevision.toUInt() < incomingRevision ->
                informAboutStudies(listOf(studyBundle))
            else -> throw StudyEnrollmentException.AlreadyEnrolledInNewerRevision()
        }
    }

    override fun updatePreferredLocale(locale: Locale) {
        if (locale == preferredLocale) return
        preferredLocale = locale
        scope.launch { registerStoredEnrollmentTasks() }
    }

    private suspend fun reconcileStoredEnrollments() {
        registerStoredEnrollmentTasks()
        updateHealthConfiguration()
    }

    private suspend fun registerStoredEnrollmentTasks() {
        for (enrollment in studyEnrollments()) {
            val bundle = storedBundle(enrollment.id) ?: continue
            registerStudyTasks(enrollment, bundle)
        }
    }

    private suspend fun registerStudyTasks(enrollment: StudyEnrollment, bundle: StudyBundle) {
        val study = bundle.studyDefinition
        val activeTaskIds = mutableSetOf<String>()
        for (schedule in study.componentSchedules) {
            registerScheduleTask(schedule, enrollment, bundle)?.let { activeTaskIds.add(it) }
        }
        cleanupRemovedTasks(study.id, activeTaskIds)
    }

    /**
     * Registers (or refreshes) the task for a single component schedule, returning the id of the task
     * to keep active, or `null` when the schedule produces no task.
     */
    private suspend fun registerScheduleTask(
        schedule: ComponentSchedule,
        enrollment: StudyEnrollment,
        bundle: StudyBundle,
    ): String? {
        val component = bundle.studyDefinition.component(schedule.componentId)
            ?.takeIf { it.kind != Component.Kind.INTERNAL }
            ?: return null

        val eventSchedule = (schedule.scheduleDefinition as? ScheduleDefinition.Once)
            ?.schedule as? OneTimeSchedule.Event
        return if (eventSchedule != null) {
            registerEventPlaceholder(schedule, component, enrollment, bundle)
        } else {
            scheduleCompiler.schedule(schedule.scheduleDefinition, enrollment.enrollmentDate)?.let { taskSchedule ->
                createStudyTask(
                    scheduleId = schedule.id,
                    component = component,
                    enrollment = enrollment,
                    bundle = bundle,
                    taskSchedule = taskSchedule,
                    completionPolicy = schedule.completionPolicy,
                    notifications = schedule.notifications,
                ).id
            }
        }
    }

    /**
     * Marks an event-based schedule's task id as active, refreshing an already-materialized task so
     * its title and locale stay current. The task itself is created when the event fires.
     */
    private suspend fun registerEventPlaceholder(
        schedule: ComponentSchedule,
        component: Component,
        enrollment: StudyEnrollment,
        bundle: StudyBundle,
    ): String {
        val taskId = StudyTaskId.of(bundle.id, schedule.componentId, schedule.id)
        scheduler.latestVersion(taskId)?.let { existing ->
            createStudyTask(
                scheduleId = schedule.id,
                component = component,
                enrollment = enrollment,
                bundle = bundle,
                taskSchedule = existing.schedule,
                completionPolicy = schedule.completionPolicy,
                notifications = schedule.notifications,
            )
        }
        return taskId
    }

    private suspend fun cleanupRemovedTasks(studyId: UUID, activeTaskIds: Set<String>) {
        val prefix = StudyTaskId.prefix(studyId)
        val orphanIds = scheduler
            .queryTasks(ALL_TIME, predicate = { it.id.startsWith(prefix) && it.id !in activeTaskIds })
            .map { it.id }.toSet()
        orphanIds.forEach { deleteAllVersions(it) }
    }

    private suspend fun handleLifecycleEvent(
        event: StudyLifecycleEvent,
        enrollment: StudyEnrollment,
        bundle: StudyBundle,
        date: Instant,
    ) {
        for (schedule in bundle.studyDefinition.componentSchedules) {
            materializeEventTask(schedule, event, enrollment, bundle, date)
        }
    }

    /**
     * Creates the task for [schedule] if it is anchored to [event]; a no-op otherwise.
     */
    private suspend fun materializeEventTask(
        schedule: ComponentSchedule,
        event: StudyLifecycleEvent,
        enrollment: StudyEnrollment,
        bundle: StudyBundle,
        date: Instant,
    ) {
        val eventSchedule = (schedule.scheduleDefinition as? ScheduleDefinition.Once)
            ?.schedule as? OneTimeSchedule.Event ?: return
        val component = bundle.studyDefinition.component(schedule.componentId)
            ?.takeIf { it.kind != Component.Kind.INTERNAL }
        if (eventSchedule.event == event && component != null) {
            createStudyTask(
                scheduleId = schedule.id,
                component = component,
                enrollment = enrollment,
                bundle = bundle,
                taskSchedule = scheduleCompiler.eventOccurrenceSchedule(eventSchedule, date),
                completionPolicy = schedule.completionPolicy,
                notifications = schedule.notifications,
            )
        }
    }

    @Suppress("detekt:LongParameterList")
    private suspend fun createStudyTask(
        scheduleId: UUID,
        component: Component,
        enrollment: StudyEnrollment,
        bundle: StudyBundle,
        taskSchedule: Schedule,
        completionPolicy: AllowedCompletionPolicy,
        notifications: NotificationsConfig,
    ): Task {
        val (category, action) = categoryAndAction(component)
        val enabledNotifications = notifications as? NotificationsConfig.Enabled
        val draft = TaskDraft(
            id = StudyTaskId.of(bundle.id, component.id, scheduleId),
            title = bundle.displayTitle(component, preferredLocale) ?: "",
            instructions = bundle.displaySubtitle(component, preferredLocale) ?: "",
            category = category,
            schedule = taskSchedule,
            completionPolicy = completionPolicy,
            context = TaskContext().apply {
                this[StudyContextKey] = StudyContext(
                    studyId = bundle.id,
                    componentId = component.id,
                    scheduleId = scheduleId,
                    enrollmentId = enrollment.id,
                )
                this[ScheduledTaskActionKey] = action
            },
            scheduleNotifications = enabledNotifications != null,
            notificationThread = enabledNotifications?.thread ?: NotificationThread.None,
            notificationTime = enabledNotifications?.time?.let {
                NotificationTime(hour = it.hour, minute = it.minute, second = it.second)
            },
        )
        return scheduler.createOrUpdateTask(
            draft = draft,
            effectiveFrom = timeProvider.nowInstant(),
            shadowedOutcomesHandling = ShadowedOutcomesHandling.DELETE,
        ).getOrThrow().task
    }

    private fun categoryAndAction(component: Component): Pair<TaskCategory, ScheduledTaskAction> = when (component) {
        is Component.Informational ->
            StudyTaskCategories.informational to ScheduledTaskAction.PresentInformational(component)
        is Component.Questionnaire ->
            StudyTaskCategories.questionnaire to ScheduledTaskAction.AnswerQuestionnaire(component)
        is Component.TimedWalkingTest -> {
            val category = when (component.test.kind) {
                TimedWalkingTestConfiguration.Kind.WALKING -> StudyTaskCategories.timedWalkingTest
                TimedWalkingTestConfiguration.Kind.RUNNING -> StudyTaskCategories.timedRunningTest
            }
            category to ScheduledTaskAction.PromptTimedWalkingTest(component)
        }
        is Component.CustomActiveTask ->
            StudyTaskCategories.customActiveTask(component.activeTask.identifier) to
                ScheduledTaskAction.PerformCustomActiveTask(component)
        is Component.HealthDataCollection ->
            error("Health data collection components are not eligible for task creation.")
    }

    private fun observeCompletedTaskEvents() {
        scope.launch {
            scheduler.newOutcomes.collect { outcome ->
                val task = scheduler.latestVersion(outcome.taskId) ?: return@collect
                val studyContext = task.context[StudyContextKey] ?: return@collect
                val enrollment = studyEnrollments().firstOrNull { it.id == studyContext.enrollmentId }
                    ?: return@collect
                val bundle = storedBundle(enrollment.id) ?: return@collect
                handleLifecycleEvent(
                    StudyLifecycleEvent.CompletedTask(studyContext.componentId),
                    enrollment,
                    bundle,
                    timeProvider.nowInstant(),
                )
            }
        }
    }

    private suspend fun deleteTasksWithPrefix(prefix: String) {
        val ids = scheduler.queryTasks(ALL_TIME, predicate = { it.id.startsWith(prefix) })
            .map { it.id }.toSet()
        ids.forEach { deleteAllVersions(it) }
    }

    private suspend fun deleteAllVersions(taskId: String) {
        scheduler.deleteAllVersions(taskId)
    }

    /**
     * Brings the health configuration in line with the known and enrolled studies, when the manager
     * has a [healthCollector].
     */
    private suspend fun updateHealthConfiguration() {
        val healthCollector = healthCollector ?: return
        healthConfigurationMutex.withLock {
            healthCollector.update(
                knownBundles = knownBundles.values.toList(),
                enrolledBundles = studyEnrollments().mapNotNull { storedBundle(it.id) },
            )
        }
    }

    private fun isToday(instant: Instant): Boolean =
        instant.atZone(zone).toLocalDate() == timeProvider.nowInstant().atZone(zone).toLocalDate()

    private companion object {
        private val ALL_TIME = InstantRange(
            start = Instant.ofEpochMilli(0),
            endExclusive = Instant.ofEpochMilli(Long.MAX_VALUE),
        )
    }
}
