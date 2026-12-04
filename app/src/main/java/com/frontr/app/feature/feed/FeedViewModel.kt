package com.frontr.app.feature.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frontr.app.core.common.AppError
import com.frontr.app.core.common.Outcome
import com.frontr.app.core.common.valueOrNull
import com.frontr.app.core.model.Feed
import com.frontr.app.core.model.FollowedAccount
import com.frontr.app.core.model.Post
import com.frontr.app.data.accounts.AccountStore
import com.frontr.app.data.cache.FeedCache
import com.frontr.app.data.read.ReadMarks
import com.frontr.app.data.repository.FeedRepository
import com.frontr.app.data.settings.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FeedUiState(
    val handle: String = "",
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val feed: Feed? = null,
    val error: AppError? = null,
    val pagingFailed: Boolean = false
) {
    val canLoadMore: Boolean get() = feed?.nextCursor != null
}

class FeedViewModel(
    private val repository: FeedRepository,
    private val accounts: AccountStore,
    private val cache: FeedCache,
    private val readMarks: ReadMarks,
    /** Settings' Sensitive communities (point 88): on, a community Reddit marks can be followed. */
    private val settings: SettingsStore
) : ViewModel() {

    private val _state = MutableStateFlow(FeedUiState())
    val state: StateFlow<FeedUiState> = _state.asStateFlow()

    /** Followed accounts, so the screen can show Follow or Following. */
    val followed: StateFlow<List<FollowedAccount>> = accounts.accounts

    /**
     * Follows or unfollows the account on screen. A feed can now be opened
     * from the Accounts search without following it, so this is where following happens.
     */
    fun toggleFollow() {
        val handle = _state.value.handle
        if (handle.isBlank()) return
        if (accounts.accounts.value.any { it.handle.equals(handle, ignoreCase = true) }) {
            accounts.remove(handle)
        } else if (_state.value.feed?.sensitive == true && !settings.current.showSensitive) {
            // A community marked sensitive is never followed (FeedRepository shows nothing of it): only unfollowed,
            // unless Settings' Sensitive communities is on.
            return
        } else if (accounts.add(handle)) {
            _state.value.feed?.displayName
                ?.takeIf { it.isNotBlank() && it != handle }
                ?.let { accounts.updateDisplayName(handle, it) }
        }
    }

    fun load(handle: String) {
        if (_state.value.handle == handle && _state.value.feed != null) return
        _state.value = FeedUiState(handle = handle, loading = true)

        viewModelScope.launch {
            // Show what is on disk first. Opening an account you have read
            // before should be instant, even with no network.
            cache.read(handle)?.let { cached ->
                _state.value = _state.value.copy(feed = cached)
            }
            refresh()
        }
    }

    fun refresh() {
        val handle = _state.value.handle
        if (handle.isBlank()) return

        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)

            when (val outcome = repository.loadFeed(handle)) {
                is Outcome.Success -> {
                    val merged = cache.append(outcome.value)
                    // The pages a refresh read further: what was published before the previous visit is not new.
                    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/timeline/TimelineViewModel.kt#fetch
                    readMarks.markReadIfOld(merged.posts.map { it.id to it.publishedAtMillis })
                    accounts.updateDisplayName(handle, outcome.value.displayName)
                    _state.value = _state.value.copy(
                        loading = false,
                        loadingMore = false,
                        feed = merged,
                        error = null,
                        pagingFailed = false
                    )
                }
                is Outcome.Failure -> _state.value = _state.value.copy(
                    loading = false,
                    error = outcome.error
                )
            }
        }
    }

    fun loadMore(manual: Boolean = false) {
        val current = _state.value
        val cursor = current.feed?.nextCursor ?: return
        if (current.loadingMore || current.loading) return
        if (current.pagingFailed && !manual) return

        viewModelScope.launch {
            _state.value = _state.value.copy(loadingMore = true, pagingFailed = false)
            val before = current.feed?.posts?.size ?: 0
            when (val outcome = repository.loadFeed(current.handle, cursor)) {
                is Outcome.Success -> {
                    val merged = cache.append(outcome.value, isPagedFetch = true)
                    // An older page: what was published before the previous visit is not new.
                    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/timeline/TimelineViewModel.kt#loadMore
                    readMarks.markReadIfOld(merged.posts.map { it.id to it.publishedAtMillis })
                    _state.value = _state.value.copy(
                        feed = merged,
                        loadingMore = false,
                        pagingFailed = merged.posts.size <= before
                    )
                }
                is Outcome.Failure -> _state.value = _state.value.copy(
                    loadingMore = false,
                    pagingFailed = true,
                    error = outcome.error
                )
            }
        }
    }
}
