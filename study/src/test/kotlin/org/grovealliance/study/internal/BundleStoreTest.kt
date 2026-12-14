//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.study.internal

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.grovealliance.foundation.fixtures.UUIDFixtures
import org.grovealliance.studydefinition.StudyBundle
import org.grovealliance.studydefinition.fixtures.StudyBundleFixtures
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BundleStoreTest {

    private val enrollmentId = UUIDFixtures.repeating('e')
    private lateinit var baseDir: File
    private lateinit var store: BundleStore

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Before
    fun setup() {
        baseDir = tempFolder.newFolder("study-bundles")
        store = BundleStore(
            baseDir = baseDir,
            ioDispatcher = Dispatchers.IO,
        )
    }

    @Test
    fun `replacing a stored bundle leaves the newer bundle complete`() = runTest {
        // given
        store.store(enrollmentId = enrollmentId, source = bundle(revision = 1))

        // when
        store.store(enrollmentId = enrollmentId, source = bundle(revision = 2))

        // then
        val stored = store.open(enrollmentId = enrollmentId)
        assertThat(stored?.studyDefinition?.studyRevision).isEqualTo(2u)
        assertThat(File(stored?.bundleDir, "consent").list()).isNotEmpty()
        assertThat(baseDir.list()).asList().containsExactly("$enrollmentId.studybundle", ".staging")
    }

    @Test
    fun `a failed copy keeps the stored bundle`() = runTest {
        // given
        store.store(enrollmentId = enrollmentId, source = bundle(revision = 1))
        val missing = StudyBundle(
            bundleDir = tempFolder.root.resolve("missing.studybundle"),
            studyDefinition = bundle(revision = 2).studyDefinition,
        )

        // when
        val result = runCatching { store.store(enrollmentId = enrollmentId, source = missing) }

        // then
        assertThat(result.isFailure).isTrue()
        assertThat(store.open(enrollmentId = enrollmentId)?.studyDefinition?.studyRevision).isEqualTo(1u)
    }

    @Test
    fun `deleting orphans while storing keeps the bundle being stored`() = runTest {
        // given
        val source = bundle(revision = 1)

        // when
        listOf(
            async { store.store(enrollmentId = enrollmentId, source = source) },
            async { store.deleteOrphans(activeEnrollmentIds = setOf(enrollmentId)) },
        ).awaitAll()

        // then
        assertThat(store.open(enrollmentId = enrollmentId)?.studyDefinition?.studyRevision).isEqualTo(1u)
    }

    @Test
    fun `deleting orphans removes bundles of other enrollments only`() = runTest {
        // given
        val other = UUIDFixtures.repeating('f')
        store.store(enrollmentId = enrollmentId, source = bundle(revision = 1))
        store.store(enrollmentId = other, source = bundle(revision = 1))
        baseDir.resolve("unrelated").mkdirs()

        // when
        store.deleteOrphans(activeEnrollmentIds = setOf(enrollmentId))

        // then
        assertThat(store.open(enrollmentId = enrollmentId)).isNotNull()
        assertThat(store.open(enrollmentId = other)).isNull()
        assertThat(baseDir.resolve("unrelated").exists()).isTrue()
    }

    @Test
    fun `concurrent stores of one enrollment end with one complete bundle`() = runTest {
        // given
        val sources = (1..4).map { bundle(revision = it) }

        // when
        sources.map { source -> async { store.store(enrollmentId = enrollmentId, source = source) } }.awaitAll()

        // then
        assertThat(store.open(enrollmentId = enrollmentId)?.studyDefinition?.studyRevision).isEqualTo(4u)
        assertThat(baseDir.listFiles()?.count { it.extension == StudyBundle.FILE_EXTENSION }).isEqualTo(1)
    }

    private fun bundle(revision: Int): StudyBundle {
        val copy = tempFolder.newFolder()
            .resolve("example.studybundle")
            .also { StudyBundleFixtures.exampleBundleDir().copyRecursively(it, overwrite = true) }
        val definition = File(copy, "definition.json")
        definition.writeText(definition.readText().replace("\"studyRevision\": 1", "\"studyRevision\": $revision"))
        return StudyBundle.open(copy)
    }
}
