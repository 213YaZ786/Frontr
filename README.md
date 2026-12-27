<img src="fastlane/metadata/android/en-US/images/icon.png" width="96" alt="">

# Frontr

Read public Reddit communities on Android, with no account, no tracking and no ads.

<img src="fastlane/metadata/android/en-US/images/demo.webp" width="270" alt="Frontr filmed on a phone">

## What it does

- **Follow subreddits** without a Reddit account. Your list stays on your phone.
- **Add a subreddit** by typing its name, with or without r/, or by pasting a reddit.com link, even one copied from a Google search.
- **Read everything in one place.** Home is your own front page: the newest posts of every subreddit you follow, and it goes back as far as you scroll. Pull down to refresh.
- **Choose which posts each subreddit brings**: Best, Hot, New, Rising or Top (today to all time), when you follow it and on its card in Subreddits.
- **Follow Popular** (type popular) for what is popular in your country, or another one, or everywhere.
- **Sort subreddits into folders** and switch Home between them from the folder menu at the top.
- **Look at a subreddit's pictures and videos** in a grid, and search its saved posts from its page.
- **Open a post** to read it with its first comments, copy its text, share it or open it on Reddit.
- **Translate a post or a comment** with [Language](https://github.com/213YaZ786/Language), our translation app, from a long press.
- **Read long threads easily**: tap a comment to fold it with its replies, jump to the next comment, find a word in the comments, and see at a glance the post's author and the comments that came since your last visit.
- **Put a subreddit on your home screen**, and find your recent searches again.
- **Mute words**: a post or a comment that holds one is folded until you show it.
- **Nothing sensitive**: posts and communities Reddit marks NSFW are not shown. A setting, off by default, shows them, each covered until you tap Show, as a spoiler always is.
- **View pictures and videos** full screen, zoom in, share them and save them to your phone.
- **Read offline.** Posts you have seen are saved on the phone and stay readable without a connection. Their pictures and videos can be saved automatically too.
- **Get notified** of new posts, with an optional check in the background.
- **Back up everything in one file**: subreddits with their folder, order and country, likes, archives, muted words and settings. A file from an older Frontr can still be restored.
- **Choose your look**: light, dark, pure black, text size, colours that follow your wallpaper, buttons on the left for the left-handed, and liquid glass zones you can turn off.

## Privacy

- No account, no sign in, no ads, no analytics, no crash reporting.
- A link copied from a search engine or another site is cleaned on your phone, so it leads straight to the page. Google's own result links hide the address: for those only, the app asks Google once where the link leads, without cookies, and opens nothing there.
- The subreddits you follow and the posts you saved never leave your phone, unless you share them or back them up yourself.
- Frontr reads the same public pages Reddit shows anyone without an account, as a mobile browser: it uses your phone's web engine, which also passes the browser check Reddit makes on new visitors, and keeps the cookies Reddit sets for a logged out visitor. Reddit sees which subreddits and posts the app reads, as it would from a browser.
- Few permissions: internet access and network status, notifications only if you turn on new post alerts or automatic saving, one that lets a batch of saves show a single progress line instead of one per file, and one that asks Android, when you turn on background checks, to leave Frontr out of battery optimisation so the checks are not postponed.

## Install

Download the latest APK from [Releases](https://github.com/213YaZ786/Frontr/releases) and install it. Android 12 or newer is required. [Store](https://github.com/213YaZ786/Store), our installer, then keeps it up to date.

## Check the file

Each release gives the file's SHA-256 and the SHA-256 of the certificate that signed it.

- The file: `sha256sum Frontr-<version>.apk` must give the release's line.
- The certificate: `apksigner verify --print-certs Frontr-<version>.apk` must give `56853fe216b763a7e63b83b2881db9502117960388a041236d54ac6e62b6ea1b`.
- Where it was built: `gh attestation verify Frontr-<version>.apk -R 213YaZ786/Frontr`.

## Having a problem?

Open **Settings > Activity log**, tap "Save to Downloads", and attach the file to an issue. It lists what the app asked Reddit and what came back. It contains no personal data beyond the subreddits you opened.

## Thanks

Links are checked before they open, after [URLCheck](https://github.com/TrianguloY/URLCheck) (CC BY 4.0). The tracking rules are [ClearURLs](https://github.com/ClearURLs/Rules) (LGPL-3.0), the site names come from the [Public Suffix List](https://publicsuffix.org) (MPL-2.0), the names written in look-alike letters are found by the rules of [Chromium](https://github.com/chromium/chromium) (BSD-3-Clause, Copyright 2017 The Chromium Authors), the shorteners that Expand opens come from the [URL shorteners list](https://github.com/PeterDaveHello/url-shorteners) by PeterDaveHello (CC BY-SA 4.0). The parser's fuzz test (a test, not part of the app) follows the PduFuzzTest of [vibb-launcher](https://github.com/palchrb/vibb-launcher) (GPL-3.0).

Code is ported from [DoubleTapPlayerView](https://github.com/vkay94/DoubleTapPlayerView) (MIT, the player's double tap), [mpv-android](https://github.com/mpv-android/mpv-android) (MIT, the player's brightness and volume drags), [Bluesky](https://github.com/bluesky-social/social-app) (MIT, Share in the viewer, the search inside a community), [Fritter](https://github.com/jonjomckay/fritter) (MIT, the shape of the backup), [QuaX](https://github.com/Teskann/QuaX) (MIT, the Media grid), [Glide](https://github.com/bumptech/glide) (BSD-2-Clause and Apache-2.0, a picture's type read from its bytes), the [Android Open Source Project](https://source.android.com) (Apache-2.0, sending a text to a translator) and [Chucker](https://github.com/ChuckerTeam/chucker) (Apache-2.0, the id of each entry in the activity log).

MIT licensed, except what is taken from [Jerboa](https://github.com/LemmyNet/jerboa) and [Infinity for Reddit](https://github.com/Docile-Alligator/Infinity-For-Reddit) (the comment thread: the fold, the colour of each depth, the jump to the next comment, the author's mark, the search in comments; a read post's tint; the tab tapped again; a community's shortcut on the home screen; the Sensitive communities setting and where it is read, from its NsfwAndSpoilerFragment, PostFragment, PostFilter, SubredditListingFragment and ViewPostDetailFragment), which stays under AGPL-3.0, and the folding of a long text, from [Magisk](https://github.com/topjohnwu/Magisk), under GPL-3.0. The terms of AGPL-3.0 apply to the app as built.
