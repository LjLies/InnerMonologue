// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import io.github.ljlies.innerspeech.ai.Model
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowStatFs
import java.io.File

/** The model cache must never fill the phone (LjL, 2026-12-10: 0 bytes left, app closed). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ModelCacheTest {
    private val context = RuntimeEnvironment.getApplication()
    private val model = Model.WRITER
    private val dir get() = Model.cacheDir(context)

    /** Fakes [bytes] free (in 4096-byte blocks, rounded up). */
    private fun free(bytes: Long) {
        val blocks = ((bytes + 4095) / 4096).toInt()
        ShadowStatFs.reset()
        ShadowStatFs.registerStats(dir, blocks + 1_000_000, blocks, blocks)
    }

    /** What LiteRT-LM writes when it makes the cache. */
    private fun liteRtWritesCache() = File(dir, "${model.fileName}_1796945389_${model.size}.xnnpack_cache").writeBytes(ByteArray(1000))

    @Before
    fun clean() {
        model.deleteCache(context)
        Settings(context).processor = Settings.PROCESSOR_CPU // XNNPACK, which uses the cache
    }

    @Test
    fun ynnpackNeedsNoRoomForACache() {
        free(0)
        assertFalse(model.cacheFits(context))
        Settings(context).processor = Settings.PROCESSOR_AUTO // untested: YNNPACK
        assertTrue(model.cacheFits(context))
        assertEquals(0L, model.cacheRoom(context))
        assertEquals(Model.SEARCH.cacheBytes, Model.SEARCH.cacheRoom(context))
    }

    @Test
    fun cachesOnlyWhenItLeavesRoom() {
        free(model.cacheBytes + Model.RESERVE_BYTES)
        assertEquals(dir.path, model.cacheSetting(context))
        free(model.cacheBytes + Model.RESERVE_BYTES - 3 * 4096)
        assertEquals(Model.NO_CACHE, model.cacheSetting(context))
        assertFalse(model.cacheFits(context))
    }

    @Test
    fun aCompleteCacheIsKeptAndUsedEvenWhenSpaceIsLow() {
        free(10_000_000_000)
        val setting = model.cacheSetting(context)
        liteRtWritesCache()
        model.cacheOk(context, setting)
        free(0)
        assertEquals(dir.path, model.cacheSetting(context))
        model.deleteIncompleteCache(context)
        assertEquals(1000L, model.cacheSize(context))
        assertTrue(model.cacheFits(context))
    }

    @Test
    fun aCacheCutShortIsDeleted() {
        free(10_000_000_000)
        model.cacheSetting(context)
        liteRtWritesCache() // and the app is killed before cacheOk
        model.deleteIncompleteCache(context)
        assertEquals(0L, model.cacheSize(context))
    }

    @Test
    fun noCacheMeansNoMarker() {
        free(0)
        val setting = model.cacheSetting(context)
        model.cacheOk(context, setting)
        liteRtWritesCache() // (it shouldn't, with ":nocache")
        model.deleteIncompleteCache(context)
        assertEquals(0L, model.cacheSize(context))
    }

    @Test
    fun theFirstVersionsCacheIsDeleted() {
        val old = File(context.cacheDir, "${model.fileName}_1796945389_${model.size}.xnnpack_cache").apply { writeBytes(ByteArray(10)) }
        val other = File(context.cacheDir, "engine-test.wav").apply { writeBytes(ByteArray(10)) }
        model.deleteIncompleteCache(context)
        assertFalse(old.exists())
        assertTrue(other.exists())
    }
}
