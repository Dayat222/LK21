package cc.lk21official.app

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.util.Locale

enum class NavAction {
    ALLOW_IN_WEBVIEW,
    OPEN_EXTERNAL,
    BLOCK_REDIRECT
}

object AdBlocker {

    private val BLOCKED_HOSTS = setOf(
        "donasi.assetsy.de",
        "histats.com",
        "sstatic1.histats.com",
        "s.id",
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "exoclick.com",
        "juicyads.com",
        "adsterra.com",
        "highperformanceformat.com",
        "profitablegatecpm.com",
        "onclickalgo.com",
        "acscdn.com",
        "mgid.com",
        "taboola.com",
        "outbrain.com",
        "adskeeper.com",
        "realsrv.com",
        "alwingulla.com",
        "tsyndicate.com",
        "trafficjunky.net",
        "betteradsystem.com",
        "plugrush.com",
        "clickadu.com",
        "hilltopads.net",
        "monetag.com",
        "adtng.com",
        "ad-maven.com",
        "admaven.com",
        "pushground.com",
        "richpush.co",
        "notifpush.com"
    )

    private val BLOCKED_PATH_SUBSTRINGS = listOf(
        "/seiklasnya",
        "/stopjudi",
        "/popunder",
        "/pop.js",
        "/popads"
    )

    private val ESSENTIAL_HOSTS = setOf(
        "assets.assetsy.de",
        "poster.assetsy.de",
        "videonode.de",
        "playcdn.de",
        "cdnjs.cloudflare.com",
        "social.santai.lol",
        "gudangvape.com",
        "youlike.dadadidi.de"
    )

    private val ALLOWED_MAIN_HOST_SUFFIXES = listOf(
        "lk21official.cc",
        "lk21official.dev",
        "lk21.de",
        "nontondrama.my",
        "nontondrama.cc",
        "dadadidi.de",
        "videonode.de",
        "playcdn.de",
        "d21.page",
        "dafton.de"
    )

    private val EXTERNAL_INTENT_HOSTS = listOf(
        "youtube.com",
        "youtu.be",
        "m.youtube.com"
    )

    fun shouldBlockSubresource(uri: Uri, currentMirrorHost: String): Boolean {
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        val path = (uri.encodedPath ?: "").lowercase(Locale.ROOT)

        // Never break Cloudflare JSD/RUM/speculation endpoints.
        if (path.contains("/cdn-cgi/")) return false

        // Never block the active mirror host or essential CDN/player/search hosts.
        if (host == currentMirrorHost || host.endsWith(".$currentMirrorHost")) return false
        if (matchesAnyExactOrSubdomain(host, ESSENTIAL_HOSTS)) return false

        if (matchesAnyExactOrSubdomain(host, BLOCKED_HOSTS)) return true
        return BLOCKED_PATH_SUBSTRINGS.any { path.contains(it) }
    }

    fun classifyMainFrameNavigation(
        uri: Uri,
        currentMirrorHost: String,
        adblockEnabled: Boolean
    ): NavAction {
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return NavAction.BLOCK_REDIRECT
        if (scheme != "http" && scheme != "https") {
            return if (adblockEnabled) NavAction.BLOCK_REDIRECT else NavAction.OPEN_EXTERNAL
        }

        val host = uri.host?.lowercase(Locale.ROOT) ?: return NavAction.BLOCK_REDIRECT

        if (matchesAnySuffix(host, EXTERNAL_INTENT_HOSTS)) {
            return NavAction.OPEN_EXTERNAL
        }

        if (matchesAnyExactOrSubdomain(host, BLOCKED_HOSTS)) {
            return if (adblockEnabled) NavAction.BLOCK_REDIRECT else NavAction.OPEN_EXTERNAL
        }

        if (host == currentMirrorHost || host.endsWith(".$currentMirrorHost")) {
            return NavAction.ALLOW_IN_WEBVIEW
        }

        val mirrorBase = extractBaseDomain(currentMirrorHost)
        if (mirrorBase != null && (host == mirrorBase || host.endsWith(".$mirrorBase"))) {
            return NavAction.ALLOW_IN_WEBVIEW
        }

        if (matchesAnySuffix(host, ALLOWED_MAIN_HOST_SUFFIXES) ||
            host.contains("lk21") ||
            host.contains("nontondrama")
        ) {
            return NavAction.ALLOW_IN_WEBVIEW
        }

        return if (adblockEnabled) NavAction.BLOCK_REDIRECT else NavAction.OPEN_EXTERNAL
    }

    fun emptyResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

    private fun matchesAnyExactOrSubdomain(host: String, targets: Set<String>): Boolean {
        return targets.any { target -> host == target || host.endsWith(".$target") }
    }

    private fun matchesAnySuffix(host: String, suffixes: List<String>): Boolean {
        return suffixes.any { suffix -> host == suffix || host.endsWith(".$suffix") }
    }

    private fun extractBaseDomain(host: String): String? {
        val parts = host.split('.')
        return if (parts.size >= 2) parts.takeLast(2).joinToString(".") else null
    }

    val COSMETIC_INJECT_JS: String = """
        (function() {
            try {
                window.open = function() { return null; };
            } catch (e) {}

            var STYLE_ID = 'lk21-apk-clean';
            if (!document.getElementById(STYLE_ID)) {
                var style = document.createElement('style');
                style.id = STYLE_ID;
                style.textContent = [
                    'a[href*="bersamastopjudol"]',
                    'a[href*="donasi.assetsy.de"]',
                    'img[src*="donasi.assetsy.de"]',
                    'video[src*="donasi.assetsy.de"]',
                    'iframe[src*="donasi.assetsy.de"]',
                    'iframe[src*="s.id"]',
                    '[id*="seiklasnya"]',
                    '[class*="seiklasnya"]',
                    '.donasi-box',
                    '.banner-iklan',
                    '.iklan-overlay',
                    '.popup-iklan',
                    '.ads-wrapper',
                    '.ad-banner'
                ].join(',') + ' { display: none !important; visibility: hidden !important; pointer-events: none !important; }';
                (document.head || document.documentElement).appendChild(style);
            }

            function removeBlockedNodes(root) {
                var scope = root && root.querySelectorAll ? root : document;
                var selectors = 'a[href*="bersamastopjudol"], video[src*="donasi.assetsy.de"], iframe[src*="donasi.assetsy.de"], [id*="seiklasnya"], [class*="seiklasnya"]';
                var nodes = scope.querySelectorAll(selectors);
                for (var i = 0; i < nodes.length; i++) {
                    var node = nodes[i];
                    if (node.closest && node.closest('#mdl-series, #mdl-pages, #mdl-share')) continue;
                    if (node.tagName === 'IFRAME') {
                        var src = (node.getAttribute('src') || '').toLowerCase();
                        if (src.indexOf('videonode.de') !== -1 || src.indexOf('playcdn.de') !== -1) continue;
                    }
                    if (node.parentNode) node.parentNode.removeChild(node);
                }
            }

            removeBlockedNodes(document);

            if (!window.__lk21CleanObserver && window.MutationObserver && document.documentElement) {
                window.__lk21CleanObserver = new MutationObserver(function(mutations) {
                    for (var i = 0; i < mutations.length; i++) {
                        var added = mutations[i].addedNodes;
                        for (var j = 0; j < added.length; j++) {
                            var el = added[j];
                            if (el && el.nodeType === 1) {
                                removeBlockedNodes(el.parentNode || document);
                            }
                        }
                    }
                });
                window.__lk21CleanObserver.observe(document.documentElement, { childList: true, subtree: true });
            }
        })();
    """.trimIndent()
}
