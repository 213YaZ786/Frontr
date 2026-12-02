package com.frontr.app.core.network

import com.frontr.app.core.common.AppError
import com.frontr.app.core.common.PageNotFound
import com.frontr.app.core.common.PageUnavailable
import io.ktor.client.plugins.HttpRequestTimeoutException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Turns transport exceptions and HTTP statuses into the named cases in
 * AppError. This is the only place in Frontr that is allowed to look at raw
 * exceptions, everything above it deals in Outcome and AppError.
 */
object ErrorMapper {

    fun fromThrowable(host: String, t: Throwable): AppError = if (t.isTooLarge()) {
        // Over the size cap (ResponseLimit): the service sent too much, as a failing server does.
        AppError.ServerError(host, 0)
    } else when (t) {
        is UnknownHostException -> AppError.DnsFailure(host)
        is SSLException -> AppError.TlsFailure(host, t.message)
        is HttpRequestTimeoutException -> AppError.Timeout(host, HttpClientFactory.REQUEST_TIMEOUT_MS)
        is SocketTimeoutException -> AppError.Timeout(host, HttpClientFactory.REQUEST_TIMEOUT_MS)
        is ConnectException -> AppError.ServerError(host, 0)
        else -> AppError.Unknown("${t::class.java.simpleName}: ${t.message}")
    }

    /**
     * Returns null when the answer is usable.
     *
     * The public API answers a missing or hidden account with a 400 and a
     * JSON error naming it, not with a 404, so [body] is read for that.
     * With no [handle] (a post page, more comments) the error names the page, never the host.
     */
    fun fromStatus(
        host: String,
        code: Int,
        retryAfterSeconds: Long?,
        body: String? = null,
        handle: String? = null
    ): AppError? {
        if (code in 200..299) return null
        if (code == 429) return AppError.RateLimited(host, retryAfterSeconds)
        val lower = body.orEmpty().lowercase()
        if (code == 400 && ("not found" in lower || "could not find" in lower)) {
            return handle?.let { AppError.AccountNotFound(it) } ?: PageNotFound(host)
        }
        if (code == 400 && ("takedown" in lower || "deactivated" in lower || "suspended" in lower)) {
            return handle?.let { AppError.AccountUnavailable(it, "This subreddit is banned or closed") } ?: PageUnavailable(host)
        }
        if (code == 403 && "private" in lower) {
            return handle?.let { AppError.AccountUnavailable(it, "This community is private") } ?: PageUnavailable(host)
        }
        if (code == 403 && "banned" in lower) {
            return handle?.let { AppError.AccountUnavailable(it, "This community is banned") } ?: PageUnavailable(host)
        }
        if (code == 404 || code == 410) return handle?.let { AppError.AccountNotFound(it) } ?: PageNotFound(host)
        if (code >= 500) return AppError.ServerError(host, code)
        return AppError.ClientRefused(host, code)
    }
}
