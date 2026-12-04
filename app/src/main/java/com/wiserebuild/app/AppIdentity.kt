package com.wiserebuild.app

/**
 * Single source of truth for every outward-facing identity string.
 *
 * The updater, the About card, and the store listing all read from here, so a rebrand only has
 * to change this one file instead of hunting string literals across the UI and the network
 * client.
 *
 * The updater refuses any download whose host is not GitHub, and it validates the APK's
 * SHA-256, package id, versionCode, and signing certificate — but it still trusts whichever
 * repository is named here to publish the right file. That is why it is one constant and
 * not a parameter.
 */
object AppIdentity {
    const val APP_NAME = "Wise Rebuild"

    const val REPO_OWNER = "itzwiseman"
    const val REPO_NAME = "WiseRebuild"

    const val REPO_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
    const val RELEASES_URL = "$REPO_URL/releases"
    const val ISSUES_URL = "$REPO_URL/issues"

    /** Prior art for progressive in-place extraction. Credit only, not affiliation. */
    const val UPSTREAM_NAME = "HatchZip"
    const val UPSTREAM_URL = "https://github.com/Fabiannez/HatchZip"

    const val APACHE_2_LICENSE_URL = "https://www.apache.org/licenses/LICENSE-2.0"
}
