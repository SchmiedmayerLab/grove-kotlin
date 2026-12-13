//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.study.internal

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.grovealliance.studydefinition.StudyBundle
import java.io.File
import java.util.UUID

/**
 * Stores a private, per-enrollment copy of each study bundle.
 *
 * The manager reads from these copies (rather than a transient download location) so an enrollment
 * keeps working across launches even if the original source is gone.
 *
 * Operations run one at a time. A copy is first written to a staging folder and only then swapped
 * in, so a failed copy keeps the previous one, and cleaning up orphans never removes a copy that is
 * still being written.
 */
internal class BundleStore(
    private val baseDir: File,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val mutex = Mutex()
    private val stagingDir get() = File(baseDir, STAGING_DIRECTORY)

    private fun bundleDir(enrollmentId: UUID): File =
        File(baseDir, "$enrollmentId.${StudyBundle.FILE_EXTENSION}")

    /**
     * Copies [source] into this enrollment's storage location, replacing any existing copy, and
     * returns a bundle handle opened from the stored copy.
     */
    suspend fun store(enrollmentId: UUID, source: StudyBundle): StudyBundle = locked {
        val destination = bundleDir(enrollmentId)
        val staged = File(stagingDir, "${UUID.randomUUID()}.${StudyBundle.FILE_EXTENSION}")
        try {
            source.bundleDir.copyRecursively(staged, overwrite = true)
            val previous = File(stagingDir, "previous-${UUID.randomUUID()}")
            if (destination.exists()) check(destination.renameTo(previous)) { "Unable to move aside $destination" }
            check(staged.renameTo(destination)) { "Unable to move the stored bundle into place" }
            previous.deleteRecursively()
        } finally {
            staged.deleteRecursively()
        }
        StudyBundle.open(destination)
    }

    /**
     * Opens the stored bundle for [enrollmentId], or `null` when none is stored.
     *
     * @throws IllegalArgumentException when the stored copy is not a valid bundle.
     */
    suspend fun open(enrollmentId: UUID): StudyBundle? = locked {
        val dir = bundleDir(enrollmentId)
        if (dir.isDirectory) StudyBundle.open(dir) else null
    }

    /**
     * Deletes the stored bundle for [enrollmentId], if any.
     */
    suspend fun delete(enrollmentId: UUID) {
        locked { bundleDir(enrollmentId).deleteRecursively() }
    }

    /**
     * Deletes any stored bundle whose enrollment id is not in [activeEnrollmentIds], and any
     * leftovers of interrupted copies.
     */
    suspend fun deleteOrphans(activeEnrollmentIds: Set<UUID>) {
        locked {
            val activeDirNames = activeEnrollmentIds.map { "$it.${StudyBundle.FILE_EXTENSION}" }.toSet()
            baseDir.listFiles()?.forEach { dir ->
                val isBundle = dir.isDirectory && dir.extension == StudyBundle.FILE_EXTENSION
                if (isBundle && dir.name !in activeDirNames) dir.deleteRecursively()
            }
            stagingDir.deleteRecursively()
        }
    }

    private suspend fun <T> locked(block: () -> T): T = mutex.withLock {
        withContext(ioDispatcher) { block() }
    }

    private companion object {
        const val STAGING_DIRECTORY = ".staging"
    }
}
