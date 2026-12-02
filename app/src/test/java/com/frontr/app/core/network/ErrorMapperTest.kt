package com.frontr.app.core.network

import com.frontr.app.core.common.AppError
import com.frontr.app.core.common.ErrorPresentation
import com.frontr.app.core.common.PageNotFound
import com.frontr.app.core.common.PageUnavailable
import com.frontr.app.core.common.present
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * ErrorMapper.fromStatus with and without a handle, and what present() then shows: the subreddit when the call named
 * one, the page alone when it did not (a post page, more comments), never the host or the status code. Each branch of
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/core/network/ErrorMapper.kt#fromStatus
 * read through
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/core/common/ErrorMessages.kt#present
 */
class ErrorMapperTest {

    private val host = "www.reddit.com"

    private fun assertNothingTechnical(shown: ErrorPresentation, code: Int) {
        val words = shown.headline + " " + shown.explanation
        assertFalse(words, "reddit.com" in words)
        assertFalse(words, code.toString() in words)
    }

    @Test
    fun `a usable answer is no error`() {
        assertNull(ErrorMapper.fromStatus(host, 200, null))
        assertNull(ErrorMapper.fromStatus(host, 204, null, handle = "Android"))
    }

    @Test
    fun `a page gone with a handle names the subreddit`() {
        listOf(404, 410).forEach { code ->
            val error = ErrorMapper.fromStatus(host, code, null, handle = "Android")
            assertEquals(AppError.AccountNotFound("Android"), error)
            assertEquals("r/Android doesn't exist", error!!.present().headline)
        }
        val fromBody = ErrorMapper.fromStatus(host, 400, null, body = "{\"message\": \"Not Found\"}", handle = "Android")
        assertEquals(AppError.AccountNotFound("Android"), fromBody)
    }

    @Test
    fun `a page gone without a handle names the page, never the host`() {
        listOf(404, 410).forEach { code ->
            val error = ErrorMapper.fromStatus(host, code, null)
            assertEquals(PageNotFound(host), error)
            val shown = error!!.present()
            assertEquals("This page can't be found", shown.headline)
            assertEquals("", shown.explanation)
            assertNothingTechnical(shown, code)
        }
        assertEquals(PageNotFound(host), ErrorMapper.fromStatus(host, 400, null, body = "could not find it"))
    }

    @Test
    fun `banned, private and closed with a handle keep the handle and the reason`() {
        val closed = ErrorMapper.fromStatus(host, 400, null, body = "takedown", handle = "Android")
        assertEquals(AppError.AccountUnavailable("Android", "This subreddit is banned or closed"), closed)
        val private = ErrorMapper.fromStatus(host, 403, null, body = "This community is private", handle = "Android")
        assertEquals(AppError.AccountUnavailable("Android", "This community is private"), private)
        val banned = ErrorMapper.fromStatus(host, 403, null, body = "banned", handle = "Android")
        assertEquals(AppError.AccountUnavailable("Android", "This community is banned"), banned)
        assertEquals("Can't show r/Android", banned!!.present().headline)
        assertEquals("This community is banned", banned.present().explanation)
    }

    @Test
    fun `banned, private and closed without a handle name the page, never the host`() {
        listOf(400 to "suspended", 400 to "deactivated", 403 to "private", 403 to "banned").forEach { (code, body) ->
            val error = ErrorMapper.fromStatus(host, code, null, body = body)
            assertEquals(PageUnavailable(host), error)
            val shown = error!!.present()
            assertEquals("This page can't be shown", shown.headline)
            assertEquals("", shown.explanation)
            assertNothingTechnical(shown, code)
        }
    }

    @Test
    fun `other refusals stay the service's, with or without a handle`() {
        assertEquals(AppError.RateLimited(host, 30), ErrorMapper.fromStatus(host, 429, 30, handle = "Android"))
        assertEquals(AppError.ServerError(host, 503), ErrorMapper.fromStatus(host, 503, null))
        assertEquals(AppError.ClientRefused(host, 403), ErrorMapper.fromStatus(host, 403, null, body = "blocked"))
    }
}
