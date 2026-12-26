package com.frontr.app.ui.component

import androidx.compose.foundation.combinedClickable
import com.frontr.app.ui.theme.innerZone
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import com.frontr.app.ui.theme.LocalDisplayPrefs
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import coil3.compose.AsyncImage
import com.frontr.app.core.media.rememberMediaSource
import com.frontr.app.core.model.LinkCard
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import androidx.compose.ui.graphics.vector.ImageVector
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.icon.FrontrIcons
import java.util.concurrent.TimeUnit

/**
 * A post, laid out the way a reader expects one: who, when, what, then the
 * media, then the numbers. Media carries its own download control, since
 * saving a picture is the single most common thing people want from a client
 * like this and burying it in a long press is hostile.
 */
@Composable
fun PostCard(
    post: Post,
    onClick: () -> Unit,
    onOpenLink: (String) -> Unit,
    onDownload: (MediaItem) -> Unit,
    onOpenMedia: (index: Int) -> Unit = {},
    showStats: Boolean = true,
    /** Arrived since the last visit and not yet scrolled past. */
    unread: Boolean = false,
    /** Already read (ReadMarks): in a feed the title and the body are dimmed; the post's own page leaves it false. */
    read: Boolean = false,
    /** Opens the sub of a post when its header is tapped; null leaves the header without a tap. */
    onOpenProfile: ((String) -> Unit)? = null,
    /** Opens the user whose name "u/author," shows on a post's header; null leaves the name without a tap. */
    onOpenUser: ((String) -> Unit)? = null,
    /** The words typed in Search, marked in the title and the text; empty marks nothing. */
    marks: String = "",
    /** In a feed a body longer than [MAX_POST_LINES] is cut there with Show more; the post's own page passes false. */
    limitLines: Boolean = true,
    modifier: Modifier = Modifier
) {
    val compact = LocalDisplayPrefs.current.compact
    // A post is an object, so it gets a container of its own with air around
    // it, the same rounded zone the settings sections use. The hairline that
    // used to separate two posts is gone with it: two zones with a gap read as
    // two things without needing a line drawn between them.
    val shape = ShapeDefaults.ExtraLarge
    val tap = rememberHaptics()
    // A tap opens the post, a long press the suite's long press menu, see PostActions.
    val actions = rememberPostActions(post, onDownload)
    // A spoiler's Show, for as long as the screen lives (rememberSaveable by the post's id, so a list that scrolls it
    // away keeps it), never across launches. Held here so the long press's copy of the card shows what the card shows.
    var override by rememberSaveable(post.id) { mutableStateOf(false) }
    // A long body opened by Show more, kept per post as the spoiler's Show is, and shared with the long press's copy:
    // Magisk's `var expanded by rememberSaveable(item.module.base.name)` (ModuleScreen.kt#ModuleItem, below).
    var expanded by rememberSaveable(post.id) { mutableStateOf(false) }
    // Ported from https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/ui/component/PostCard.kt#PostCard
    // (local checkout, commit 6f8bbce and after) and MTGA's PostCard: the zone is drawn twice, itself as SMS's
    // ThreadScreen.kt draws its bubble: in place, and again as the held copy without click handlers. [outer] places
    // it, [clicks] is what the column answers to. The copy flies no avatar to the opened post (one shared key, one
    // element) and plays no film of its own.
    val zone: @Composable (Modifier, Modifier, Boolean) -> Unit = { outer, clicks, copy ->
    ZoneSurface(
        modifier = outer,
        shape = shape
    ) {
        Column(
            clicks.padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
        ) {
            post.contextLine()?.let { ContextLine(it, icon = if (post.isPinned) FrontrIcons.Pin else null) }

            // LinkedIn's post: the avatar and the author in a header, then the content on the whole width of the card
            // (the layout validated on a mockup, 2026-11-07).
            // Ported from https://github.com/tuskyapp/Tusky/blob/develop/app/src/main/java/com/keylesspalace/tusky/adapter/StatusBaseViewHolder.java#setupWithStatus
            // (the avatar and the name open the account) and PostDetailScreen.kt#PostBody; combinedClickable keeps the long press.
            val headerTap = if (onOpenProfile != null && !copy && post.id.startsWith("t3_")) {
                Modifier
                    .clip(ShapeDefaults.Large)
                    .combinedClickable(onClick = { tap.tick(); onOpenProfile(post.authorHandle) }, onLongClick = actions::open)
            } else Modifier
            Row(
                modifier = headerTap,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // A post Reddit marks (Settings' Sensitive communities on, point 88) wears its community's letter: the
                // icon of a marked community is never fetched.
                Avatar(
                    post.avatarUrl.takeUnless { post.sensitive },
                    post.authorName,
                    size = if (compact) 36.dp else 44.dp,
                    sharedKey = if (copy) null else post.id
                )

                NameRow(
                    post,
                    unread,
                    Modifier.weight(1f),
                    onOpenUser = if (!copy && onOpenUser != null) {
                        { name -> tap.tick(); onOpenUser(name) }
                    } else null,
                    onLongClick = actions::open
                )
            }

            // Reddit's title on its own line, full width, above the content, as Infinity's item_post_text.xml
            // (https://raw.githubusercontent.com/Docile-Alligator/Infinity-For-Reddit/master/app/src/main/res/layout/item_post_text.xml,
            // title_text_view_item_post_text_type, then content_text_view_item_post_text_type). The parser puts
            // the title as the first paragraph of a post's text (RedditParser.post: title, a blank line, body);
            // a comment's text stays whole.
            val isPost = post.id.startsWith("t3_")
            val title = if (isPost) post.text.substringBefore("\n\n").trim() else ""
            val body = if (isPost) post.text.substringAfter("\n\n", "").trim() else post.text
            // A read post's title, as Infinity's onBindViewHolder (AGPL-3.0, this part stays under it):
            // https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/adapters/PostRecyclerViewAdapter.java#L678-L690
            // `if (mHandleReadPost && post.isRead()) titleTextView.setTextColor(mReadPostTitleColor)`: here the theme's
            // onSurfaceVariant on the title and the body; the name line, the media and the counts keep their colours.
            // not ported: setItemViewBackgroundColor (the card's ground stays the zone's), mDisplaySubredditName's icon
            // load through Glide (the card's Avatar draws the sub's icon already), getItem and currentPosition (a list row)
            val readPostTitleColor = if (read) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified
            if (title.isNotBlank()) {
                // Ported from https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui-text/samples/src/main/java/androidx/compose/ui/text/samples/AnnotatedStringBuilderSamples.kt#AnnotatedStringBuilderWithStyleSample
                // The title's first strong letter sets its direction (point 85, MTGA's 80), as a TextView's firstStrong does:
                // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
                // Unspecified resolves to the layout's direction (TextStyle.kt resolveTextDirection). The whole width lets
                // the paragraph's Start put a short Arabic line on the right, as a match_parent TextView does.
                // not ported: Ltr, Rtl, ContentOrLtr, ContentOrRtl, Unspecified, valueOf, isSpecified, takeOrElse (the
                // app needs Content only; Compose resolves the rest itself)
                Text(
                    rememberMarkedText(title, marks),
                    color = readPostTitleColor,
                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // A spoiler keeps its title; its body, media and link card wait under ContentHider's pane until Show. Hidden,
            // none of them is composed, so Coil and the player request nothing. A post Reddit marks sensitive reaches a
            // card only with Settings' Sensitive communities on (point 88), and waits the same way.
            ContentHider(
                // Bluesky's blurs, in order: "Sensitive", then "Spoiler", when there is something under the title to hide.
                modui = if ((post.sensitive || post.spoiler) && (body.isNotBlank() || post.media.isNotEmpty() || post.card != null)) {
                    ModerationUI(listOfNotNull("Sensitive".takeIf { post.sensitive }, "Spoiler".takeIf { post.spoiler }))
                } else null,
                override = override,
                setOverride = { override = it },
                testID = "spoiler_${post.id}",
                childContainerStyle = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
            ) {
                if (body.isNotBlank()) {
                    // A long text folded, as Magisk's module card folds its description (GPL-3.0, this part stays under
                    // it): `maxLines = if (expanded) Int.MAX_VALUE else 3` in a box of animateContentSize, a tap toggling
                    // `expanded = !expanded`.
                    // https://github.com/topjohnwu/Magisk/blob/70d233cae2f0/app/apk/src/main/java/com/topjohnwu/magisk/ui/module/ModuleScreen.kt#L286-L365
                    // The limit is Bluesky's feed's (MAX_POST_LINES, 25 lines), the spring the theme's motion scheme.
                    // https://github.com/bluesky-social/social-app/blob/main/src/lib/constants.ts#MAX_POST_LINES
                    // not ported: FEEDBACK_FORM_URL, GIF_KLIPY_FEATURED, GIF_KLIPY_SEARCH (Bluesky's own services)
                    // not ported: IS_PROD_SERVICE, IS_TEST_USER (Bluesky's own accounts)
                    // not ported: LINK_FAVICON_PROXY, LINK_META_PROXY (Bluesky's own proxies)
                    // not ported: PROD_DEFAULT_FEED, STAGING_DEFAULT_FEED (Bluesky's own feeds)
                    // The action shows only once the text overflows, as Thunderbird's BannerInlineItem shows its Learn
                    // more from onSupportingTextOverflow (Apache-2.0); open, Show less folds it back.
                    // https://github.com/thunderbird/thunderbird-android/blob/main/feature/notification/api/src/androidMain/kotlin/net/thunderbird/feature/notification/api/ui/BannerInlineNotificationListHost.kt#BannerInlineItem
                    // not ported: BannerInlineItem (its overflow flag and its conditional action are taken here, inline)
                    // not ported: Thunderbird's banner actions and test tags; Magisk's Card, its Switch, infoAlpha,
                    // strikeThrough, the notice and the version line (ModuleItem's own rows)
                    val colorScheme = MaterialTheme.colorScheme
                    var lineCount by remember(body) { mutableIntStateOf(0) }
                    var hasSupportingTextOverflowed by remember(body) { mutableStateOf(false) }
                    val showMore = limitLines && showsMoreAction(expanded, lineCount, hasSupportingTextOverflowed)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // The body takes its own direction on the card's width, as the title (point 85, TextDirection.kt#Content).
                        Text(
                            text = rememberMarkedText(body, marks),
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                            color = if (read) colorScheme.onSurfaceVariant else Color.Unspecified,
                            overflow = TextOverflow.Clip,
                            maxLines = if (expanded || !limitLines) Int.MAX_VALUE else MAX_POST_LINES,
                            onTextLayout = {
                                lineCount = it.lineCount
                                hasSupportingTextOverflowed = it.hasVisualOverflow
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (showMore) {
                            QuietButton(onClick = { if (!copy) expanded = !expanded }) {
                                Text(if (expanded) "Show less" else "Show more")
                            }
                        }
                    }
                }

                if (post.media.isNotEmpty()) {
                    MediaBlock(post = post, onDownload = onDownload, onOpen = onOpenMedia)
                }

                post.card?.let { card ->
                    LinkCardBlock(card = card, onClick = { card.url?.let(onOpenLink) })
                }
            }

            post.quoted?.let { quote ->
                QuoteBlock(
                    handle = quote.handle,
                    name = quote.name,
                    text = quote.text,
                    onClick = { onOpenLink(quote.permalink) }
                )
            }

            if (showStats) post.stats?.let { StatsRow(it) }
        }
    }
    }
    Box(modifier) {
        // The tracker sits on the zone itself, after the padding, so its bounds are the zone HoldMenu lifts.
        zone(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (compact) 3.dp else 5.dp)
                .then(actions.tracker),
            // TalkBack says "Read" in the card's state, as the title's colour shows it.
            Modifier
                .combinedClickable(onClick = { tap.tick(); onClick() }, onLongClick = actions::open)
                .then(if (read) Modifier.semantics { stateDescription = "Read" } else Modifier),
            false
        )
        // The copy plays no film of its own: the inline player stays in the card below it.
        PostActionsOverlay(actions) {
            CompositionLocalProvider(LocalInlinePlaying provides null) { zone(Modifier.fillMaxWidth(), Modifier, true) }
        }
    }
}

// Ported from https://github.com/bluesky-social/social-app/blob/main/src/components/moderation/ContentHider.tsx#ContentHider
// ContentHider draws its children as they are when modui has no blur, else ContentHiderActive: a Button naming the
// blur with Show, the children only once overridden, faded in (Animated.View entering FadeIn). Frontr's blurs are
// Reddit's marks: sensitive (Settings' Sensitive communities on) and spoiler, the first named. The override is the caller's (PostCard and PostBody keep it per post id with rememberSaveable,
// so the long press's copy of a card shows what the card shows), and the children of an active hider are composed only
// once overridden, so nothing of them is requested before.
// The pane is drawn as https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/EmptyZone.kt#EmptyZone
// draws its centred column (a title in the theme's colour over the kit's BoldButton), on the held media's ground of
// MediaBlock (surfaceContainerHigh, clipped, the whole pane a tap).
// not ported: EmptyZone's icon, its message and its widthIn (the pane is the card's width), PostCard.kt#MediaBlock
// itself (only its held pane's ground and tap are taken)
// not ported: ignoreMute and isJustAMute (muted words fold a post in FoldedPost), useLabelInfo, useGlobalLabelStrings,
// ADULT_CONTENT_LABELS and the label definitions behind labelName (one blur, named by modui), ModerationDetailsDialog,
// its control and the "Learn more" Button (no labeler to explain), gtMobile's wider padding (the card sets the width),
// the Hide toggle once shown (the pane gives way to the content). noOverride is kept and never set: what Reddit marks
// NSFW reaches a card only when the reader turned Sensitive communities on, and then Show opens it.
/** What a hider is told, as Bluesky's ModerationUI: the names of its blurs ("Sensitive", "Spoiler"), and noOverride. */
internal class ModerationUI(val blurs: List<String>, val noOverride: Boolean = false)

@Composable
internal fun ContentHider(
    modui: ModerationUI?,
    override: Boolean,
    setOverride: (Boolean) -> Unit,
    testID: String? = null,
    style: Modifier = Modifier,
    childContainerStyle: Arrangement.Vertical = Arrangement.spacedBy(8.dp),
    children: @Composable () -> Unit
) {
    val blur = modui?.blurs?.firstOrNull()
    if (blur == null) {
        children()
        return
    }
    ContentHiderActive(testID, modui, style, childContainerStyle, override, setOverride, children)
}

@Composable
private fun ContentHiderActive(
    testID: String?,
    modui: ModerationUI,
    style: Modifier,
    childContainerStyle: Arrangement.Vertical,
    override: Boolean,
    setOverride: (Boolean) -> Unit,
    children: @Composable () -> Unit
) {
    val t = MaterialTheme.colorScheme
    val labelName = modui.blurs.first()
    val onPress = { if (!modui.noOverride) setOverride(!override) }
    if (override) {
        // Animated.View entering FadeIn, on the theme's expressive effects spring as FeedScreen's footer.
        val entering = remember { MutableTransitionState(false).apply { targetState = true } }
        val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        AnimatedVisibility(visibleState = entering, enter = fadeIn(fade), exit = fadeOut(fade), modifier = style) {
            Column(verticalArrangement = childContainerStyle) { children() }
        }
        return
    }
    // The whole pane is the Button, as Bluesky's, centred; its Show is the kit's BoldButton. Nothing under it is drawn.
    Column(
        modifier = style
            .then(if (testID != null) Modifier.testTag(testID) else Modifier)
            .fillMaxWidth()
            .clip(ShapeDefaults.Large)
            .background(t.surfaceContainerHigh)
            .clickable(onClickLabel = "Show ${labelName.lowercase()}", role = Role.Button, onClick = onPress)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            labelName,
            style = MaterialTheme.typography.titleMedium,
            color = t.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics { contentDescription = "$labelName, hidden" }
        )
        if (!modui.noOverride) {
            // The name is on the word, inside the button's own click: on the kit's pane around it the button said nothing.
            BoldButton(onClick = onPress) {
                Text("Show", modifier = Modifier.clearAndSetSemantics { contentDescription = "Show ${labelName.lowercase()}" })
            }
        }
    }
}

@Composable
internal fun Avatar(
    url: String?,
    name: String,
    size: Dp = 44.dp,
    /** Post id when this avatar should fly to the opened post, null otherwise. */
    sharedKey: String? = null
) {
    val shape = if (LocalDisplayPrefs.current.squareAvatars) RoundedCornerShape(size * 0.22f) else CircleShape
    // Ported from https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/tokens/ListTokens.kt#ItemLeadingAvatarColor
    // A letter disc takes Material's avatar roles (ItemLeadingAvatarColor primaryContainer, ItemLeadingAvatarLabelColor
    // onPrimaryContainer), so it stands out on a card where a neutral disc was lost. Under a picture the disc stays
    // neutral, so a transparent icon is not tinted by the accent.
    // not ported: ItemLeadingAvatarLabelFont (the letter keeps titleMedium sized from the tile, see below),
    // ItemLeadingAvatarShape (the shape follows the square avatars setting), ItemLeadingAvatarSize (callers give theirs).
    val itemLeadingAvatarColor = if (url != null) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primaryContainer
    val itemLeadingAvatarLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    Box(
        modifier = Modifier
            .size(size)
            .let { if (sharedKey != null) it.sharedPostElement("avatar-$sharedKey") else it }
            .clip(shape)
            .background(itemLeadingAvatarColor),
        contentAlignment = Alignment.Center
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size)
            )
        } else {
            // The letter's size comes from the tile, never from the font scale: LetterTileDrawable's
            // textSize = letter_to_tile_ratio (67 %, Contacts' res/values/dimens.xml) * the tile's smaller side,
            // https://android.googlesource.com/platform/packages/apps/Contacts/+/refs/heads/main/src/com/android/contacts/lettertiles/LetterTileDrawable.java#draw
            // so at 200 % text the letter stays inside its circle. Here the dp are given back as sp by dividing by the
            // font scale. not ported: drawLetterTile's centring on the glyph's exact bounds (sRect.exactCenterY), the
            // line box centres the letter. The letter is the name's own, past its "r/" or "u/" (avatarLetter).
            val letter = (size.value * 0.67f / LocalDensity.current.fontScale).sp
            avatarLetter(name)?.let { mLetter ->
                Text(
                    mLetter.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = letter, lineHeight = letter),
                    color = itemLeadingAvatarLabelColor
                )
            }
        }
    }
}

// Ported from https://android.googlesource.com/platform/packages/apps/Contacts/+/refs/heads/main/src/com/android/contacts/lettertiles/LetterTileDrawable.java#setLetterAndColorFromContactDetails
// with the same file's isEnglishLetter. Contacts draws the display name's first character, upper case, when it is a
// letter, else no letter. Every Reddit name starts with its kind ("r/", "u/"), the same on every row, so that prefix
// is skipped; past it the first letter or digit is taken, since a name may start with an underscore or a digit
// (r/3Dprinting). Null draws no letter.
// not ported: setLetterAndColorFromContactDetails's colour half, pickColor, getColor, setColor (the disc takes the theme's avatar role, one colour for every name), draw, drawBitmap, drawLetterTile, getBitmapForContactType, setAlpha, setColorFilter, getOpacity, setScale, setOffset, setLetter, setContactType, setIsCircular, getAdaptiveIconScale (Avatar draws the tile in Compose)
internal fun avatarLetter(displayName: String?): Char? {
    var mLetter: Char? = null
    if (displayName != null && displayName.length > 0) {
        val kind = displayName.length > 1 && displayName[1] == '/' && (displayName[0] == 'r' || displayName[0] == 'u')
        for (i in (if (kind) 2 else 0) until displayName.length) {
            val c = displayName[i]
            if (isEnglishLetter(c) || Character.isDigit(c)) {
                mLetter = Character.toUpperCase(c)
                break
            }
        }
    }
    return mLetter
}

private fun isEnglishLetter(c: Char): Boolean = ('A' <= c && c <= 'Z') || ('a' <= c && c <= 'z')

@Composable
private fun NameRow(
    post: Post,
    unread: Boolean,
    modifier: Modifier = Modifier,
    onOpenUser: ((String) -> Unit)? = null,
    onLongClick: () -> Unit = {}
) {
    // Ported from https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/ui/component/PostCard.kt#NameRow
    // The header's text column, name over author. The sub is the name, u/author and the time sit under it. A comment
    // names its author alone, so only the time stays.
    // A comment's name line is its author, "u/name": that line is the tap target there.
    val commentUser = post.authorName.takeIf { post.id.startsWith("t1_") && it.startsWith("u/") }?.removePrefix("u/")
    // The names are small tap targets inside the header's own: Compose would widen them to 48 dp
    // (ViewConfiguration.minimumTouchTargetSize) and they would take the taps meant for the sub's name next to them.
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui/src/commonMain/kotlin/androidx/compose/ui/platform/ViewConfiguration.kt#minimumTouchTargetSize
    val viewConfiguration = LocalViewConfiguration.current
    val exactTouch = remember(viewConfiguration) {
        object : ViewConfiguration by viewConfiguration {
            override val minimumTouchTargetSize: DpSize = DpSize.Zero
        }
    }
    CompositionLocalProvider(LocalViewConfiguration provides exactTouch) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // A name from the network takes its own direction (point 85, TextDirection.kt#Content as the body): a comment's
            // "u/name" stays whole in a right-to-left layout.
            Text(
                post.authorName,
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).then(
                    if (onOpenUser != null && commentUser != null) {
                        Modifier
                            .clip(ShapeDefaults.Small)
                            .semantics { contentDescription = "Open u/$commentUser" }
                            .combinedClickable(role = Role.Button, onClick = { onOpenUser(commentUser) }, onLongClick = onLongClick)
                    } else Modifier
                )
            )
            // Arrived since the last visit and not yet scrolled past. The dot sits on
            // the line it marks, centred on it, as Fossify Messages' unread_count_badge (https://github.com/FossifyOrg/Messages/blob/main/app/src/main/res/layout/item_conversation.xml).
            NewDot(unread, Modifier.padding(start = 8.dp))
        }
        // Author and time joined with a comma, as AOSP Dialer's CallLogEntryText.java (https://android.googlesource.com/platform/packages/apps/Dialer/+/refs/heads/main/java/com/android/dialer/calllogutils/CallLogEntryText.java).
        val time = relativeTime(post.publishedAtMillis)
        // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#PostCard
        // with the idea of Bluesky's PostMeta (https://raw.githubusercontent.com/bluesky-social/social-app/main/src/view/com/util/PostMeta.tsx#PostMeta):
        // the handle shrinks to one line, the time after it never does.
        val style = MaterialTheme.typography.bodyMedium
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        val author = post.relatedHandle
        if (author != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The name is its own tap target, a button for TalkBack, wherever the header's own tap is absent too.
                val open = if (onOpenUser != null) {
                    Modifier
                        .clip(ShapeDefaults.Small)
                        .semantics { contentDescription = "Open u/$author" }
                        .combinedClickable(
                            role = Role.Button,
                            onClick = { onOpenUser(author) },
                            onLongClick = onLongClick
                        )
                } else Modifier
                // The handle takes its own direction (point 85, TextDirection.kt#Content): its first strong letter is the
                // "u", so it reads "u/name" in a right-to-left layout too, never "name/u".
                Text(
                    "u/$author",
                    style = style.copy(textDirection = TextDirection.Content),
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).then(open)
                )
                // The comma starts the time, outside the clipped tap target, which cut its tail
                // (as PostDetailScreen's header, https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt).
                Text(", $time", style = style, color = color, maxLines = 1, softWrap = false)
            }
        } else {
            Text(time, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    }
}

@Composable
internal fun ContextLine(text: String, icon: ImageVector? = null) {
    // On the post's page it stands on the bare ground: the ink read over the halos.
    val ink = LocalGlass.current?.headingTint ?: MaterialTheme.colorScheme.primary
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon?.let {
            Icon(
                it,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = ink
            )
        }
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = ink
        )
    }
}

/** Stands in for a picture or video that waits for a tap on mobile data. */
@Composable
private fun HeldMedia(type: MediaType, modifier: Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            if (type == MediaType.PHOTO) FrontrIcons.Download else FrontrIcons.Play,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            when (type) {
                MediaType.PHOTO -> "Photo, tap to load"
                MediaType.GIF -> "GIF, tap to load"
                MediaType.VIDEO -> "Video, tap to load"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "Mobile data, Wi-Fi only is on",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun MediaBlock(post: Post, onDownload: (MediaItem) -> Unit, onOpen: (Int) -> Unit) {
    // Compact trades some picture for a list that moves faster.
    val ratio = if (LocalDisplayPrefs.current.compact) 2f else 16f / 9f
    val hold = rememberMediaPolicy().hold
    // Only the first video or GIF of the post chosen by the list plays inline.
    val inlineIndex = if (LocalInlinePlaying.current == post.id) {
        post.media.indexOfFirst { it.type != MediaType.PHOTO }
    } else {
        -1
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        post.media.forEachIndexed { index, item ->
            // Wi-Fi only on a metered network: nothing is fetched until the
            // reader taps. One tap loads the preview, the next opens it.
            var revealed by remember(item.previewUrl) { mutableStateOf(false) }
            val waiting = hold && !revealed
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { if (waiting) revealed = true else onOpen(index) }
            ) {
                if (waiting) {
                    HeldMedia(item.type, Modifier.fillMaxWidth().aspectRatio(ratio))
                } else {
                    // A saved copy wins over the network, which is the whole
                    // point of saving it.
                    val source = rememberMediaSource(post.id, index, item)
                    AsyncImage(
                        model = source.preview,
                        // A film is named by its own label under it.
                        contentDescription = "Photo".takeIf { item.type == MediaType.PHOTO },
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().aspectRatio(ratio)
                    )
                    if (index == inlineIndex) {
                        InlineVideo(
                            url = source.playback,
                            onClick = { onOpen(index) },
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }

                if (item.type != MediaType.PHOTO) {
                    Text(
                        if (item.type == MediaType.GIF) "GIF" else "Video",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .background(
                                MaterialTheme.colorScheme.surface,
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                val tap = rememberHaptics()
                IconButton(
                    onClick = {
                        // The file will land somewhere the reader cannot see,
                        // so the phone says it has been asked for.
                        tap.done()
                        onDownload(item)
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                        .size(32.dp)
                ) {
                    Icon(
                        FrontrIcons.Download,
                        contentDescription = "Save to Downloads",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuoteBlock(
    handle: String,
    name: String,
    text: String,
    onClick: () -> Unit
) {
    val tap = rememberHaptics()
    Surface(
        onClick = { tap.tick(); onClick() },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.innerZone,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PostMeta(handle = handle, displayName = name)
            if (text.isNotBlank()) {
                // The quoted text takes its own direction on the quote's width (point 85, TextDirection.kt#Content).
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// The quote's header as Bluesky's PostMeta lays out a post's author (point 86, MTGA's point 81, LinkedOut's 72): the name
// and the handle are two Texts in a row (a.flex_row, a.align_end), so each takes the direction of its own first strong
// letter: an Arabic name reads from the right and "r/name" stays whole beside it, where one Text of the two turned the
// whole line right to left. Reddit's quote names the thread's title in the name's place and its sub or profile as
// the handle (RedditParser.profileComment). The name is measured first and never shrinks (a.flex_shrink_0) up to 70 % of
// the row (maxWidth: '70%'), the handle takes the rest and shrinks first (flexShrink: 10), each on one line
// (numberOfLines={1}) with an ellipsis. PostMeta writes the handle as the display name when there is none
// (author.displayName || author.handle), then the handle again; here a blank name shows the handle alone.
// NON_BREAKING_SPACE before the handle becomes a start padding, which turns with the layout's direction (a space inside
// a left-to-right handle would sit on its far side in a right-to-left layout).
// https://github.com/bluesky-social/social-app/blob/main/src/view/com/util/PostMeta.tsx#PostMeta
// https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
// In Compose, the row is the card's NameRow (a Text then the one that shrinks, weight(1f, fill = false), each
// maxLines = 1 with TextOverflow.Ellipsis, the style copied with its textDirection), and the 70 % is read from the
// incoming constraints as androidx's sample reads maxHeight inside BoxWithConstraints.
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#NameRow
// https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation-layout/samples/src/main/java/androidx/compose/foundation/layout/samples/BoxWithConstraintsSample.kt#BoxWithConstraintsSample
// The style stays the quote's own (labelLarge in onSurfaceVariant, smaller than the card's): PostMeta's text_md,
// font_semi_bold and t.atoms.text are what the card's own NameRow draws for its author.
// Ported from LinkedOut's PostMeta (its local commit b8d21a0), itself MTGA's (f56fa62).
// not ported: onBeforePressAuthor (the whole quote is one tap that opens it, no profile cache to warm), onBeforePressPost
// (same), PreviewableUserAvatar (showAvatar: Frontr's quote draws no face), ProfileBadges (Reddit's pages give the quote
// no badge), TimeElapsed (a quote carries no date), forceLTR (bidi.ts wraps the name in U+202A and U+202C, each Text
// takes TextDirection.Content instead), sanitizeDisplayName (no moderation labels on Reddit's pages read logged out),
// sanitizeHandle (the handle comes plain), ProfileHoverCard (no hover on a phone), MaybeLinkText (linkDisabled: not a
// link of its own), memo (Compose skips an unchanged call itself)
// not ported: Ltr, Rtl, ContentOrLtr, ContentOrRtl, Unspecified, valueOf, isSpecified, takeOrElse (the app needs Content
// only; Compose resolves the rest itself)
// not ported: NameRow (this file keeps its own, only its row of two Texts is taken), BoxWithConstraintsSample (its boxes;
// only maxHeight read inside BoxWithConstraints is taken, as maxWidth)
@Composable
private fun PostMeta(handle: String, displayName: String, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Content)
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    // Written as the card's own header writes a community or an author, "r/name" or "u/name" (point 103). A saved post's
    // quote holds the community's name alone.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#NameRow
    // not ported: NameRow (in app/src/main/java/com/frontr/app/ui/component/PostCard.kt#NameRow)
    val author = if (handle.isBlank() || handle.startsWith("r/") || handle.startsWith("u/")) handle else "r/$handle"
    if (displayName.isBlank()) {
        Text(author, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier)
        return
    }
    BoxWithConstraints(modifier) {
        val maxNameWidth = maxWidth * 0.7f
        // a.align_end meets the two on their baseline: an Arabic name's font is taller than the Latin handle's, so their
        // bottoms would leave the handle lower than the name.
        Row {
            Text(
                displayName,
                style = style,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alignByBaseline().widthIn(max = maxNameWidth)
            )
            Text(
                author,
                style = style,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alignByBaseline().weight(1f, fill = false).padding(start = 4.dp)
            )
        }
    }
}

/**
 * A link preview, its picture on top. The picture follows the media policy: on a
 * metered network with Wi-Fi only on, nothing is fetched until the reader
 * taps the placeholder, and a tap on the text still opens the link.
 */
@Composable
internal fun LinkCardBlock(card: LinkCard, onClick: () -> Unit) {
    val hold = rememberMediaPolicy().hold
    var revealed by remember(card.imageUrl) { mutableStateOf(false) }
    val image = card.imageUrl
    val waiting = hold && !revealed

    val tap = rememberHaptics()
    Surface(
        onClick = { tap.tick(); onClick() },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.innerZone,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Reddit's own preview of an article is small: drawn at its size
        // beside the text it stays sharp, stretched across the card it blurs.
        if (image != null && isSmallPreview(image)) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(width = 112.dp, height = 63.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    if (waiting) {
                        Icon(
                            FrontrIcons.Download,
                            contentDescription = "Load the preview image",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp).clickable { revealed = true }
                        )
                    } else {
                        AsyncImage(
                            model = image,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }
                LinkCardText(card, Modifier.weight(1f).padding(start = 12.dp))
            }
            return@Surface
        }
        Column {
            if (image != null) {
                val ratio = if (LocalDisplayPrefs.current.compact) 2.4f else 1.91f
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    if (waiting) {
                        HeldCardImage(Modifier.matchParentSize().clickable { revealed = true })
                    } else {
                        AsyncImage(
                            model = image,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }
            }
            LinkCardText(card, Modifier.padding(12.dp))
        }
    }
}

/** A preview Reddit made at thumbnail size, which a larger size would only blur. */
private fun isSmallPreview(url: String): Boolean {
    if (url.startsWith("https://b.thumbs.redditmedia.com/")) return true
    val width = Regex("[?&]width=(\\d+)").find(url)?.groupValues?.get(1)?.toIntOrNull() ?: return false
    return width <= 320
}

@Composable
private fun LinkCardText(card: LinkCard, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // A link to a site's home has the host for its title too: the host is then said once, as the title.
        card.destination?.takeIf { it != card.title }?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        // The page's title and text take their own direction on the card's width (point 85, TextDirection.kt#Content).
        Text(
            card.title,
            style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        card.description?.takeIf { it.isNotBlank() }?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HeldCardImage(modifier: Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            FrontrIcons.Download,
            contentDescription = "Load the preview image",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            "Preview, tap to load",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun StatsRow(stats: com.frontr.app.core.model.PostStats) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.padding(top = 2.dp)
    ) {
        stats.replies?.let { Stat(FrontrIcons.Comment, it) }
        stats.reposts?.let { Stat(FrontrIcons.Repost, it) }
        stats.likes?.let { Stat(FrontrIcons.Heart, it) }
    }
}

@Composable
private fun Stat(icon: androidx.compose.ui.graphics.vector.ImageVector, value: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            compactCount(value),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

internal fun Post.contextLine(): String? = when {
    isPinned -> "Pinned"
    kind == PostKind.REPOST -> relatedHandle?.let { "Reposted by $it" } ?: "Repost"
    kind == PostKind.REPLY -> relatedHandle?.let { "Replying to u/$it" } ?: "Reply"
    else -> null
}

internal fun compactCount(value: Int): String = when {
    value >= 1_000_000 -> "${value / 100_000 / 10.0}M"
    value >= 1_000 -> "${value / 100 / 10.0}K"
    else -> value.toString()
}

/** Compact relative time. Absolute weeks take over past a week. */
internal fun relativeTime(millis: Long): String {
    if (millis <= 0L) return ""
    val delta = System.currentTimeMillis() - millis
    if (delta < 0) return "now"

    val minutes = TimeUnit.MILLISECONDS.toMinutes(delta)
    val hours = TimeUnit.MILLISECONDS.toHours(delta)
    val days = TimeUnit.MILLISECONDS.toDays(delta)

    return when {
        minutes < 1 -> "now"
        minutes < 60 -> "${minutes}m"
        hours < 24 -> "${hours}h"
        days < 7 -> "${days}d"
        else -> "${days / 7}w"
    }
}

/** Bluesky's MAX_POST_LINES: a feed's card shows at most this many lines of a post's text before Show more. */
// https://github.com/bluesky-social/social-app/blob/main/src/lib/constants.ts#MAX_POST_LINES
// not ported: FEEDBACK_FORM_URL, GIF_KLIPY_FEATURED, GIF_KLIPY_SEARCH (Bluesky's own services)
// not ported: IS_PROD_SERVICE, IS_TEST_USER (Bluesky's own accounts)
// not ported: LINK_FAVICON_PROXY, LINK_META_PROXY (Bluesky's own proxies)
// not ported: PROD_DEFAULT_FEED, STAGING_DEFAULT_FEED (Bluesky's own feeds)
const val MAX_POST_LINES = 25

/**
 * Whether a card's text carries its action: folded ([expanded] false, Magisk's flag, GPL-3.0) only when the text
 * overflows its [MAX_POST_LINES], as Thunderbird's BannerInlineItem shows Learn more only once
 * hasSupportingTextOverflowed (Show more); opened, while the whole text is longer than the limit (Show less).
 * https://github.com/topjohnwu/Magisk/blob/70d233cae2f0/app/apk/src/main/java/com/topjohnwu/magisk/ui/module/ModuleScreen.kt#L286-L365
 * https://github.com/thunderbird/thunderbird-android/blob/main/feature/notification/api/src/androidMain/kotlin/net/thunderbird/feature/notification/api/ui/BannerInlineNotificationListHost.kt#BannerInlineItem
 * not ported: BannerInlineItem (its banner, actions and test tags; only its overflow test is taken)
 */
internal fun showsMoreAction(expanded: Boolean, lineCount: Int, hasSupportingTextOverflowed: Boolean): Boolean =
    if (expanded) lineCount > MAX_POST_LINES else hasSupportingTextOverflowed
