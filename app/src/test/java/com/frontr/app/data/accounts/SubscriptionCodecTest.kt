package com.frontr.app.data.accounts

import com.frontr.app.core.model.FeedSort
import com.frontr.app.core.model.FollowedAccount
import com.frontr.app.core.model.FollowedAccount.Companion.MAIN
import com.frontr.app.core.model.LinkCard
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostStats
import com.frontr.app.core.model.QuotedPost
import com.frontr.app.core.model.TextRange
import com.frontr.app.core.update.UpdateMode
import com.frontr.app.data.marks.Marks
import com.frontr.app.data.mute.MutedWord
import com.frontr.app.data.settings.AutoDownload
import com.frontr.app.data.settings.Settings
import com.frontr.app.data.settings.StartTab
import com.frontr.app.data.settings.ThemeMode
import com.frontr.app.ui.component.SyncFrequency
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionCodecTest {

    @Test
    fun `folders survive an export and an import`() {
        val accounts = listOf(
            FollowedAccount("space", folder = "Science"),
            FollowedAccount("astronomy", folder = "Science"),
            FollowedAccount("worldnews", folder = "News"),
            FollowedAccount("android")
        )
        val file = SubscriptionCodec.export(accounts, listOf(MAIN, "News", "Science", "Empty"), nowMillis = 0)

        assertEquals(
            listOf(
                SubscriptionCodec.Entry("space", "Science"),
                SubscriptionCodec.Entry("astronomy", "Science"),
                SubscriptionCodec.Entry("worldnews", "News"),
                SubscriptionCodec.Entry("android", null)
            ),
            SubscriptionCodec.import(file)
        )
        assertTrue("\"name\":\"Empty\"" in file)
        assertTrue("\"name\":\"Main\"" !in file)
    }

    @Test
    fun `order and country survive an export and an import`() {
        val accounts = listOf(
            FollowedAccount("worldnews", sort = FeedSort.TOP_WEEK),
            FollowedAccount("popular", sort = FeedSort.HOT, country = "fr")
        )
        assertEquals(
            listOf(
                SubscriptionCodec.Entry("worldnews", sort = FeedSort.TOP_WEEK),
                SubscriptionCodec.Entry("popular", sort = FeedSort.HOT, country = "fr")
            ),
            SubscriptionCodec.import(SubscriptionCodec.export(accounts, listOf(MAIN), nowMillis = 0))
        )
    }

    @Test
    fun `plain text takes sub names and reddit links, a post link gives its sub`() {
        assertEquals(
            listOf(SubscriptionCodec.Entry("android"), SubscriptionCodec.Entry("space"), SubscriptionCodec.Entry("worldnews")),
            SubscriptionCodec.import("https://www.reddit.com/r/Android/comments/abc123/a_title/\nspace, r/worldnews")
        )
    }

    // Point 102, the whole backup. The protocol is QuaX's own test of its backup: every section written comes back, an
    // older file is still read, a file of the other shape too.
    // https://raw.githubusercontent.com/Teskann/QuaX/master/test/settings/settings_data_test.dart

    private fun post(id: String) = Post(
        id = "t3_$id", authorHandle = "android", authorName = "r/Android", text = "A phone that lasts \uD83D\uDE80\n\nTen years of updates.",
        publishedAtMillis = 1_750_000_000_000, permalink = "https://www.reddit.com/r/Android/comments/$id/",
        avatarUrl = "https://styles.redditmedia.com/a.png", relatedHandle = "someone",
        media = listOf(MediaItem("https://preview.redd.it/b.jpg?s=1", "https://i.redd.it/b.jpg", MediaType.PHOTO)),
        quoted = QuotedPost("linux", "r/linux", "Ready", "https://www.reddit.com/r/linux/comments/1klmno/"),
        card = LinkCard("The article", "Its first lines", "example.org", "https://external-preview.redd.it/c.jpg", "https://example.org/a"),
        stats = PostStats(replies = 12, likes = 340), spoiler = true, spoilerRuns = listOf(TextRange(2, 7))
    )

    private val accounts = listOf(
        FollowedAccount("space", folder = "Science", sort = FeedSort.TOP_YEAR),
        FollowedAccount("popular", country = "global"),
        FollowedAccount("android")
    )
    private val marks = Marks(liked = listOf(post("1bbbbb"), post("1aaaaa")), archived = listOf(post("1ccccc")))
    private val words = listOf(MutedWord("election", expiresAt = 1_999_000_000_000), MutedWord("vote", targets = listOf("tag")))
    private val chosen = Settings(
        themeMode = ThemeMode.DARK, startMuted = true, textScale = 1.3f, startTab = StartTab.ACCOUNTS,
        launchRefresh = SyncFrequency.NEVER, leftHanded = true, autoDownloadMedia = AutoDownload.UNMETERED,
        // Of the phone, never in the file.
        backgroundSync = true, notifyNewPosts = true, recentSearches = listOf("private search"), homeFolder = "Science",
        keepPostsDays = 7, updates = UpdateMode.OFF, showSensitive = true
    )
    private val full = SubscriptionCodec.export(accounts, listOf(MAIN, "Empty", "Science"), 0, marks, words, chosen)

    @Test
    fun `every section written comes back`() {
        val data = SubscriptionCodec.importFromFile(full)
        assertEquals(
            listOf(
                SubscriptionCodec.Entry("space", "Science", FeedSort.TOP_YEAR),
                SubscriptionCodec.Entry("popular", country = "global"),
                SubscriptionCodec.Entry("android")
            ),
            data.userSubscriptions
        )
        assertEquals(listOf("Empty", "Science"), data.subscriptionGroups)
        assertEquals(marks, data.tweets)
        assertEquals(words, data.mutedWords)
        assertEquals(
            chosen.copy(
                backgroundSync = false, notifyNewPosts = false, recentSearches = emptyList(), homeFolder = null,
                keepPostsDays = 0, updates = Settings().updates, showSensitive = false
            ),
            SubscriptionCodec.fromMap(Settings(), data.settings)
        )
        assertTrue("\"version\":1" in full)
    }

    @Test
    fun `the phone's own state is never written`() {
        listOf(
            "private search", "backgroundSync", "notify", "recentSearches", "homeFolder", "welcomeSeen", "Millis\":0", "/data/",
            "showSensitive", "keepPostsDays"
        ).forEach { assertTrue(it, it !in full) }
    }

    // Points 60 and 88: a marked post is on this phone by the reader's own setting, no file carries it away or brings it.
    @Test
    fun `a post marked sensitive is neither written nor read`() {
        val file = SubscriptionCodec.export(emptyList(), emptyList(), 0, Marks(liked = listOf(post("1ddddd").copy(sensitive = true))))
        assertTrue("1ddddd" !in file)
        val marked = file.replace("\"liked\":[]", "\"liked\":[${good("1eeeee").replaceFirst("{", "{\"sensitive\":true,")},${good("1fffff")}]")
        assertEquals(listOf("t3_1fffff"), SubscriptionCodec.importFromFile(marked).tweets.liked.map { it.id })
    }

    @Test
    fun `a subreddits file of an older version is read, nothing else in it`() {
        val old = """{"exported_by":"Frontr","subscriptions":[{"id":"android","screen_name":"android","name":"r/Android",
            "profile_image_url_https":null,"verified":0,"in_feed":1,"created_at":"2026-09-11 10:12:00","sort":"hot","geo_filter":"FR"}],
            "subscriptionGroups":[{"id":"g","name":"Tech","icon":"","color":null,"created_at":"2026-09-11T10:12:00Z"}],
            "subscriptionGroupMembers":[{"group_id":"g","profile_id":"android"}]}"""
        assertEquals(
            SubscriptionCodec.SettingsData(
                userSubscriptions = listOf(SubscriptionCodec.Entry("android", "Tech", FeedSort.HOT, "fr")),
                subscriptionGroups = listOf("Tech")
            ),
            SubscriptionCodec.importFromFile(old)
        )
        assertEquals(1, SubscriptionCodec.import("\uFEFF$old").size)
    }

    @Test
    fun `a file of another app is told apart, its names never become subreddits`() {
        listOf(
            """{"exported_by":"MTGA","subscriptions":[{"id":"nasa","screen_name":"nasa"}]}""",
            """{"subscriptions":[{"id":"1","screen_name":"nasa","name":"NASA"}],"tweets":[]}""",
            """{"version":3,"tasks":[{"title":"Milk"}]}"""
        ).forEach { assertEquals(it, SubscriptionCodec.SettingsData(exportedByAnother = true), SubscriptionCodec.importFromFile(it)) }
    }

    @Test
    fun `a broken file and a deep one give nothing`() {
        listOf(full.dropLast(40), "{", "[", "{}", "[]", "", "[".repeat(200_000), """{"exported_by":"Frontr","frontr":[],"subscriptions":"x"}""")
            .forEach { assertEquals(it.take(20), SubscriptionCodec.SettingsData(), SubscriptionCodec.importFromFile(it)) }
    }

    @Test
    fun `a wrong type or a value out of bounds is left out, the rest is kept`() {
        val file = """{"exported_by":"Frontr","subscriptions":[{"screen_name":"../../evil"},{"screen_name":["a"]},
            {"screen_name":"space","id":"1","sort":"evil","geo_filter":"../fr"}],
            "subscriptionGroups":[{"id":"g","name":"${"x".repeat(5_000)}\u0000\n"},{"id":"h"},4],
            "subscriptionGroupMembers":[{"group_id":"g","profile_id":"1"}],
            "frontr":{"version":"99","unknown":{"a":1},
            "liked":[{"id":"1"},7,${good("1aaaaa")},${good("../5")},
              ${good("1bbbbb").replace("https://preview.redd.it/b", "file:///data/data/com.frontr.app/files/settings.json")},
              ${good("1ccccc").replace("\"android\"", "\"../evil\"")}],
            "archived":{"a":1},
            "mutedWords":[{"value":7},{"value":"${"w".repeat(101)}"},{"value":"ok","targets":["content","evil"]},{"value":"none","targets":["evil"]}],
            "settings":{"glass":"false","textScale":90.0,"startTab":"NOWHERE","themeMode":3,"compactPosts":true,
              "backgroundSync":true,"updates":"OFF","recentSearches":["x"],"keepPostsDays":1,"showSensitive":true}}}"""
        val data = SubscriptionCodec.importFromFile(file)
        assertEquals(listOf(SubscriptionCodec.Entry("space", "x".repeat(100))), data.userSubscriptions)
        assertEquals(listOf("x".repeat(100)), data.subscriptionGroups)
        // The picture kept in a file of the phone is out, its post stays.
        assertEquals(listOf("t3_1aaaaa" to 1, "t3_1bbbbb" to 0), data.tweets.liked.map { it.id to it.media.size })
        assertEquals(emptyList<Post>(), data.tweets.archived)
        assertEquals(listOf(MutedWord("ok", listOf("content"))), data.mutedWords)
        assertEquals(Settings(compactPosts = true), SubscriptionCodec.fromMap(Settings(), data.settings))
    }

    // A post of a file is rebuilt: its address from its own id and community, https alone for what is drawn, lengths capped.
    @Test
    fun `a post's link is made again and nothing of it opens a site in Reddit's place`() {
        val evil = post("1aaaaa").copy(
            permalink = "https://evil.example/r/Android/comments/1aaaaa/", text = "a".repeat(200_000), relatedHandle = "../../evil",
            avatarUrl = "http://evil.example/a.png", links = listOf("javascript:alert(1)", "intent://x", "https://example.org"),
            card = LinkCard("t", null, null, "file:///a.png", "content://x"), spoilerRuns = listOf(TextRange(5, 2), TextRange(-1, 4), TextRange(0, 3)),
            quoted = QuotedPost("linux", "r/linux", "", "https://evil.example/r/linux/comments/1klmno/")
        )
        val post = SavedPost.checked(evil)!!
        assertEquals("https://www.reddit.com/r/Android/comments/1aaaaa/", post.permalink)
        assertEquals(100_000, post.text.length)
        assertNull(post.relatedHandle)
        assertNull(post.avatarUrl)
        assertEquals(listOf("https://example.org"), post.links)
        assertEquals(LinkCard("t", null, null, null, null), post.card)
        assertEquals(listOf(TextRange(0, 3)), post.spoilerRuns)
        assertNull(post.quoted)
        assertNull(SavedPost.checked(evil.copy(publishedAtMillis = Long.MAX_VALUE)))
        assertNull(SavedPost.checked(evil.copy(id = "1aaaaa")))
    }

    @Test
    fun `counts are bounded`() {
        val handles = (1..6_000).joinToString(",") { "{\"screen_name\":\"a$it\"}" }
        val groups = (1..300).joinToString(",") { "{\"id\":\"$it\",\"name\":\"f$it\"}" }
        val data = SubscriptionCodec.importFromFile("""{"exported_by":"Frontr","subscriptions":[$handles],"subscriptionGroups":[$groups]}""")
        assertEquals(5_000 to 200, data.userSubscriptions.size to data.subscriptionGroups.size)
    }

    // A post as the file holds it, found in a backup of that one post.
    private fun good(id: String): String =
        Json.parseToJsonElement(SubscriptionCodec.export(emptyList(), emptyList(), 0, Marks(archived = listOf(post(id)))))
            .jsonObject["frontr"]!!.jsonObject["archived"]!!.jsonArray.single().toString()
}
