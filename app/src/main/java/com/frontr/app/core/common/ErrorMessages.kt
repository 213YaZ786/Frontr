package com.frontr.app.core.common

/**
 * Turns an AppError into something a human reads, plus the action that
 * actually helps. Kept out of the UI so it can be unit tested and localised.
 * The explanation is one short fact, or empty when the headline says it all (then nothing is drawn for it).
 */
data class ErrorPresentation(
    val headline: String,
    val explanation: String,
    val action: ErrorAction
)

enum class ErrorAction { RETRY, OPEN_LOG, NONE }

/**
 * AppError's AccountNotFound and AccountUnavailable for a call made with no handle (a post page, more comments): the
 * page is named, never the host. Subtypes of the sealed AppError, declared beside their words (same package and module).
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/core/common/AppError.kt#AccountNotFound
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/core/common/ErrorMessages.kt#present
 */
data class PageNotFound(val host: String) : AppError {
    override val blame = Blame.SERVICE
    override val retryable = false
}

/** Banned, private or closed, asked with no handle. */
data class PageUnavailable(val host: String) : AppError {
    override val blame = Blame.SERVICE
    override val retryable = false
}

fun AppError.present(): ErrorPresentation = when (this) {
    AppError.Offline -> ErrorPresentation(
        headline = "You are offline",
        explanation = "",
        action = ErrorAction.RETRY
    )
    is AppError.DnsFailure -> ErrorPresentation(
        headline = "Can't reach Reddit",
        explanation = "",
        action = ErrorAction.RETRY
    )
    // No status code, host, number of seconds, exception text or pointer to the activity log in what a reader sees
    // (the user, 2026-12-02): the headline alone, or a line only when it is something the reader can do.
    is AppError.TlsFailure -> ErrorPresentation(
        headline = "The connection is not secure",
        explanation = "",
        action = ErrorAction.OPEN_LOG
    )
    is AppError.Timeout -> ErrorPresentation(
        headline = "Reddit is slow to answer",
        explanation = "",
        action = ErrorAction.RETRY
    )
    is AppError.ClientRefused -> ErrorPresentation(
        headline = if (status == 200) "Reddit's page couldn't be read" else "Reddit refused the request",
        explanation = "",
        action = ErrorAction.OPEN_LOG
    )
    is AppError.RateLimited -> ErrorPresentation(
        headline = "Asked to slow down",
        explanation = "Trying again shortly",
        action = ErrorAction.NONE
    )
    is AppError.ServerError -> ErrorPresentation(
        headline = "Reddit is having trouble",
        explanation = "",
        action = ErrorAction.RETRY
    )
    is AppError.AccountNotFound -> ErrorPresentation(
        headline = "r/$handle doesn't exist",
        explanation = "Check its spelling",
        action = ErrorAction.NONE
    )
    is AppError.AccountUnavailable -> ErrorPresentation(
        headline = "Can't show r/$handle",
        explanation = reason ?: "Hidden from logged out readers",
        action = ErrorAction.NONE
    )
    is PageNotFound -> ErrorPresentation(
        headline = "This page can't be found",
        explanation = "",
        action = ErrorAction.NONE
    )
    is PageUnavailable -> ErrorPresentation(
        headline = "This page can't be shown",
        explanation = "",
        action = ErrorAction.NONE
    )
    is AppError.PostUnavailable -> ErrorPresentation(
        headline = "This post can't be shown",
        explanation = reason ?: "Deleted, removed or hidden from logged out readers",
        action = ErrorAction.NONE
    )
    is AppError.StorageFailure -> ErrorPresentation(
        headline = "Saved posts couldn't be used",
        explanation = "Check the phone's free space",
        action = ErrorAction.NONE
    )
    is AppError.Unknown -> ErrorPresentation(
        headline = "Something unexpected happened",
        explanation = "",
        action = ErrorAction.OPEN_LOG
    )
}
