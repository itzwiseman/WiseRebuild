package com.wiserebuild.app

/**
 * Single source of truth for every outward-facing identity string.
 *
 * The updater, the About card, and the store listing all read from here, so a fork only has
 * to change this one file instead of hunting string literals across the UI and the network
 * client.
 *
 * FILL: point [REPO_OWNER] and [REPO_NAME] at the fork that actually publishes releases.
 * The updater refuses any download whose host is not GitHub, and it validates the APK's
 * SHA-256, package id, versionCode, and signing certificate — but it still trusts whichever
 * repository is named here to publish the right file. That is why it is one constant and
 * not a parameter.
 */
object AppIdentity {
    const val APP_NAME = "Wise Rebuild"

    const val REPO_OWNER = "biplov13b"
    const val REPO_NAME = "WiseRebuild"

    const val REPO_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
    const val RELEASES_URL = "$REPO_URL/releases"
    const val TELEGRAM_URL = "https://t.me/WiseRebuild"
    const val KOFI_URL = "https://ko-fi.com/biplov13b"
    const val CONTACT_EMAIL = "biplovbiswas13@gmail.com"

    /** Upstream project this app's extraction model is derived from. Not affiliated. */
    const val UPSTREAM_NAME = "HatchZip"
    const val UPSTREAM_URL = "https://github.com/Fabiannez/HatchZip"
    const val UPSTREAM_AUTHOR = "xevrion"

    const val APACHE_2_LICENSE_URL = "https://www.apache.org/licenses/LICENSE-2.0"
}
