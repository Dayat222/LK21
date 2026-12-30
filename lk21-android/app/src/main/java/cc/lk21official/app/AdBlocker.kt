package cc.lk21official.app

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL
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
        "notifpush.com",
        "yellowishgather.com"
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
        "nontondrama.vip",
        "nontondrama.my",
        "nontondrama.cc",
        "dramamu.lk21.de",
        "drama.mu",
        "d21.team",
        "d21.page",
        "dadadidi.de",
        "videonode.de",
        "playcdn.de",
        "dafton.de"
    )

    private val DRAMA_REDIRECT_HOSTS = listOf(
        "dramamu.lk21.de",
        "drama.mu"
    )

    private val MOVIE_REDIRECT_HOSTS = listOf(
        "d21.team",
        "lk21.de",
        "d21.page"
    )

    private val EXTERNAL_INTENT_HOSTS = listOf(
        "youtube.com",
        "youtu.be",
        "m.youtube.com"
    )

    fun isDramaHost(host: String?, dramaMirrorHost: String): Boolean {
        val h = host?.lowercase(Locale.ROOT) ?: return false
        return h == dramaMirrorHost ||
            h.endsWith(".$dramaMirrorHost") ||
            h.contains("nontondrama") ||
            matchesAnySuffix(h, DRAMA_REDIRECT_HOSTS)
    }

    /**
     * Rewrites LK21 <-> Nontondrama interstitial & cross-domain jump URLs directly
     * to the configured Movie/Drama base URL so the user never sees a redirect page.
     */
    fun rewriteUnifiedUrl(
        uri: Uri,
        movieBaseUrl: String,
        dramaBaseUrl: String
    ): String? {
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        val path = uri.encodedPath ?: ""
        val trimmedPath = path.trimStart('/')
        val query = uri.encodedQuery

        // 1. Bypass /nontondrama countdown interstitial -> direct Drama mirror URL
        val cleanPath = path.trimEnd('/').lowercase(Locale.ROOT)
        if (cleanPath == "/nontondrama") {
            val pageParam = uri.getQueryParameter("page")?.trim()?.trimStart('/').orEmpty()
            return if (pageParam.isNotEmpty()) {
                "$dramaBaseUrl$pageParam"
            } else {
                dramaBaseUrl
            }
        }

        // 2. Rewrite dramamu.lk21.de / drama.mu -> configured Drama mirror
        if (matchesAnySuffix(host, DRAMA_REDIRECT_HOSTS)) {
            val suffix = if (!query.isNullOrEmpty()) "$trimmedPath?$query" else trimmedPath
            return "$dramaBaseUrl$suffix"
        }

        // 3. Rewrite d21.team / lk21.de / d21.page -> configured Movie mirror
        if (matchesAnySuffix(host, MOVIE_REDIRECT_HOSTS)) {
            val suffix = if (!query.isNullOrEmpty()) "$trimmedPath?$query" else trimmedPath
            return "$movieBaseUrl$suffix"
        }

        return null
    }

    fun shouldBlockSubresource(
        uri: Uri,
        movieMirrorHost: String,
        dramaMirrorHost: String
    ): Boolean {
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        val path = (uri.encodedPath ?: "").lowercase(Locale.ROOT)

        // Never break Cloudflare JSD/RUM/speculation endpoints.
        if (path.contains("/cdn-cgi/")) return false

        // Block videonode.de click-gate ad overlay script ("THIS PLAYER CONTAINS ADS")
        // while keeping videonode.de iframe/api.php functional.
        if ((host == "videonode.de" || host.endsWith(".videonode.de")) &&
            (path.contains("/script.min.js") || path.contains("/play1"))
        ) {
            return true
        }

        // Never block active mirror hosts or essential CDN/player/search hosts.
        if (host == movieMirrorHost || host.endsWith(".$movieMirrorHost")) return false
        if (host == dramaMirrorHost || host.endsWith(".$dramaMirrorHost")) return false
        if (matchesAnyExactOrSubdomain(host, ESSENTIAL_HOSTS)) return false

        if (matchesAnyExactOrSubdomain(host, BLOCKED_HOSTS)) return true
        return BLOCKED_PATH_SUBSTRINGS.any { path.contains(it) }
    }

    fun classifyMainFrameNavigation(
        uri: Uri,
        movieMirrorHost: String,
        dramaMirrorHost: String,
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

        if (isHostOrBaseMatch(host, movieMirrorHost) || isHostOrBaseMatch(host, dramaMirrorHost)) {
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

    /**
     * Patches playcdn.de/style.min.css to force-hide the inner player click-gate
     * ad overlay (#uyeouyeo / .message-box). Fail-open on any network error.
     */
    fun interceptPlaycdnCss(
        uri: Uri,
        headers: Map<String, String>
    ): WebResourceResponse? {
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        val path = (uri.encodedPath ?: "").lowercase(Locale.ROOT)
        if ((host != "playcdn.de" && !host.endsWith(".playcdn.de")) || !path.endsWith("/style.min.css")) {
            return null
        }

        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 8000
                requestMethod = "GET"
                headers.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                    ?.value?.let { setRequestProperty("User-Agent", it) }
                headers.entries.firstOrNull { it.key.equals("Referer", ignoreCase = true) }
                    ?.value?.let { setRequestProperty("Referer", it) }
            }
            if (conn.responseCode !in 200..299) {
                null
            } else {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val patched = body +
                    "\na#uyeouyeo,a#uyeouyeo.visible,.message-box{display:none!important;visibility:hidden!important;pointer-events:none!important;opacity:0!important;}\n"
                WebResourceResponse(
                    "text/css",
                    "utf-8",
                    ByteArrayInputStream(patched.toByteArray(Charsets.UTF_8))
                )
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun isHostOrBaseMatch(host: String, mirrorHost: String): Boolean {
        if (host == mirrorHost || host.endsWith(".$mirrorHost")) return true
        val base = extractBaseDomain(mirrorHost) ?: return false
        return host == base || host.endsWith(".$base")
    }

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

    val UNIFIED_APP_CSS_JS: String = """
        (function() {
            var STYLE_ID = 'lk21-apk-unified';
            if (!document.getElementById(STYLE_ID)) {
                var style = document.createElement('style');
                style.id = STYLE_ID;
                style.textContent = [
                    'nav.mobile-bottom-bar { display: none !important; }',
                    'nav.mobile-nav { background: #141418 !important; border-bottom: 1px solid #24242E !important; box-shadow: none !important; }',
                    'body { padding-bottom: 16px !important; }',
                    'a[href*="lk21-apk"], a[href*="chordyes.com"], a[href*="tele.lk21.de"] { display: none !important; }'
                ].join('\n');
                (document.head || document.documentElement).appendChild(style);
            }

            function normalizeAnchor(a) {
                if (!a || !a.getAttribute) return;
                var href = (a.getAttribute('href') || '').toLowerCase();
                if (href.indexOf('/nontondrama') !== -1 ||
                    href.indexOf('nontondrama') !== -1 ||
                    href.indexOf('lk21') !== -1 ||
                    href.indexOf('d21.team') !== -1 ||
                    href.indexOf('drama.mu') !== -1 ||
                    href.indexOf('dadadidi.de') !== -1 ||
                    href.startsWith('/')) {
                    a.setAttribute('target', '_self');
                }
            }

            function normalizeInternalLinks(root) {
                var scope = root && root.querySelectorAll ? root : document;
                if (scope !== document && scope.matches && scope.matches('a[target="_blank"]')) {
                    normalizeAnchor(scope);
                }
                var anchors = scope.querySelectorAll('a[target="_blank"]');
                for (var i = 0; i < anchors.length; i++) {
                    normalizeAnchor(anchors[i]);
                }
            }

            normalizeInternalLinks(document);

            if (!window.__lk21LinkObserver && window.MutationObserver && document.documentElement) {
                var linkQueue = [];
                var linkTimer = null;
                function flushLinks() {
                    linkTimer = null;
                    var batch = linkQueue;
                    linkQueue = [];
                    for (var k = 0; k < batch.length; k++) {
                        var node = batch[k];
                        if (node && node.isConnected) {
                            normalizeInternalLinks(node);
                        }
                    }
                }
                window.__lk21LinkObserver = new MutationObserver(function(mutations) {
                    var queued = false;
                    for (var i = 0; i < mutations.length; i++) {
                        var added = mutations[i].addedNodes;
                        for (var j = 0; j < added.length; j++) {
                            var el = added[j];
                            if (!el || el.nodeType !== 1) continue;
                            var tag = el.tagName;
                            if (tag === 'IMG' || tag === 'PICTURE' || tag === 'SOURCE') continue;
                            linkQueue.push(el);
                            queued = true;
                        }
                    }
                    if (queued && !linkTimer) {
                        linkTimer = setTimeout(flushLinks, 300);
                    }
                });
                window.__lk21LinkObserver.observe(document.documentElement, { childList: true, subtree: true });
            }
        })();
    """.trimIndent()

    val ADBLOCK_INJECT_JS: String = """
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

            var BLOCK_SELECTORS = 'a[href*="bersamastopjudol"], video[src*="donasi.assetsy.de"], iframe[src*="donasi.assetsy.de"], [id*="seiklasnya"], [class*="seiklasnya"]';

            function shouldRemoveNode(node) {
                if (!node || !node.parentNode) return false;
                if (node.closest && node.closest('#mdl-series, #mdl-pages, #mdl-share')) return false;
                if (node.tagName === 'IFRAME') {
                    var src = (node.getAttribute('src') || '').toLowerCase();
                    if (src.indexOf('videonode.de') !== -1 || src.indexOf('playcdn.de') !== -1) return false;
                }
                return true;
            }

            function removeBlockedNodes(root) {
                var scope = root && root.querySelectorAll ? root : document;
                var nodes = scope.querySelectorAll(BLOCK_SELECTORS);
                for (var i = 0; i < nodes.length; i++) {
                    var node = nodes[i];
                    if (shouldRemoveNode(node)) node.parentNode.removeChild(node);
                }
            }

            removeBlockedNodes(document);

            if (!window.__lk21CleanObserver && window.MutationObserver && document.documentElement) {
                window.__lk21CleanObserver = new MutationObserver(function(mutations) {
                    for (var i = 0; i < mutations.length; i++) {
                        var added = mutations[i].addedNodes;
                        for (var j = 0; j < added.length; j++) {
                            var el = added[j];
                            if (!el || el.nodeType !== 1) continue;
                            var tag = el.tagName;
                            if (tag !== 'DIV' && tag !== 'SECTION' && tag !== 'IFRAME' && tag !== 'VIDEO' && tag !== 'A') continue;
                            if (el.matches && el.matches(BLOCK_SELECTORS) && shouldRemoveNode(el)) {
                                el.parentNode.removeChild(el);
                                continue;
                            }
                            if (el.querySelectorAll) {
                                removeBlockedNodes(el);
                            }
                        }
                    }
                });
                window.__lk21CleanObserver.observe(document.documentElement, { childList: true, subtree: true });
            }
        })();
    """.trimIndent()
}
