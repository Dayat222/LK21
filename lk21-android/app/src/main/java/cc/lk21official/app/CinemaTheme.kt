package cc.lk21official.app

object CinemaTheme {

    val UNSLOP_THEME_JS: String = """
        (function() {
            var STYLE_ID = 'lk21-unslop-theme';
            var css = [
                '/* Hide redundant web chrome, banners & desktop clutter */',
                'nav.mobile-nav, header, .main-header, .sub-header, nav.mobile-bottom-bar, footer,',
                '#adHomeTop, .chordyes, #webInfo, .alert, #adContainer, #nativeAds, .mobile-social-nav,',
                '.watch-bar, .player-section-wrapper details, .main-section details,',
                'a[href*="lk21-apk"], a[href*="chordyes.com"], a[href*="tele.lk21.de"] {',
                '  display: none !important;',
                '}',

                '/* Graphite Dark neutral ramp — surfaces stay quiet so posters carry color */',
                'html, body, main, .site-content, .main-section, .container, .container2,',
                '.content-wrapper, .content-left, .content-right, .player-right, .related-content,',
                '.video-list-wrapper, .gallery-wrapper {',
                '  background: #141415 !important;',
                '  color: #EDEDED !important;',
                '  border-color: rgba(237,237,237,0.08) !important;',
                '}',
                'html, body {',
                '  overflow-x: hidden !important;',
                '  font-family: -apple-system, BlinkMacSystemFont, "Roboto", "Inter", sans-serif !important;',
                '  font-size: 14px !important;',
                '  line-height: 1.5 !important;',
                '  -webkit-font-smoothing: antialiased !important;',
                '}',
                'main.site-content {',
                '  padding-top: 8px !important;',
                '  padding-bottom: 24px !important;',
                '}',
                '.container, .container2 {',
                '  padding-left: 16px !important;',
                '  padding-right: 16px !important;',
                '}',
                'a { color: #EDEDED; }',

                '/* Section headings & quiet links (sentence case, no pink boxes) */',
                'h1, h2, h3, h4, .section-title, .widget-title, .related-video-heading {',
                '  color: #EDEDED !important;',
                '  font-weight: 500 !important;',
                '  letter-spacing: 0 !important;',
                '  text-transform: none !important;',
                '  font-style: normal !important;',
                '}',
                'h2, .section-title, .related-video-heading {',
                '  font-size: 17px !important;',
                '  line-height: 1.25 !important;',
                '  margin: 0 !important;',
                '  background: transparent !important;',
                '  border: none !important;',
                '  padding: 0 !important;',
                '}',
                '.widget-header, .section-header, .title-wrap, .header-title {',
                '  display: flex !important;',
                '  align-items: center !important;',
                '  justify-content: space-between !important;',
                '  margin: 24px 0 12px !important;',
                '  padding: 0 !important;',
                '  border: none !important;',
                '  background: transparent !important;',
                '}',
                '.widget-header a, .section-header a, a.btn-more, .more-link,',
                '.featured .btn, a[href="/top-movie-today"].btn, a[href="/top-series-today"].btn {',
                '  background: transparent !important;',
                '  border: none !important;',
                '  box-shadow: none !important;',
                '  color: #A1A1A6 !important;',
                '  font-size: 13px !important;',
                '  font-weight: 500 !important;',
                '  text-transform: none !important;',
                '  letter-spacing: 0 !important;',
                '  padding: 4px 0 !important;',
                '  border-radius: 6px !important;',
                '}',
                '.featured .container > a.btn, .featured .btn {',
                '  display: inline-flex !important;',
                '  margin-top: 12px !important;',
                '  color: #A1A1A6 !important;',
                '}',

                '/* Featured & horizontal poster rails */',
                '.featured { padding: 12px 0 8px !important; background: #0F0F10 !important; }',
                '.sliders {',
                '  gap: 12px !important;',
                '  padding: 4px 0 8px !important;',
                '  scroll-snap-type: x proximity !important;',
                '}',
                '.slider, article { background: transparent !important; border: none !important; box-shadow: none !important; }',
                '.slider figure, article figure { margin: 0 !important; }',
                '.poster {',
                '  border-radius: 12px !important;',
                '  overflow: hidden !important;',
                '  background: #19191B !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  box-shadow: none !important;',
                '}',
                '.poster img {',
                '  border-radius: 0 !important;',
                '  object-fit: cover !important;',
                '}',
                '.poster-overlay {',
                '  background: linear-gradient(to top, rgba(15,15,16,0.92) 0%, rgba(15,15,16,0.22) 48%, transparent 100%) !important;',
                '}',

                '/* Signature: quiet tabular mono metadata badges on poster corners */',
                '.poster .rating, .poster .label, .poster .episode, .poster .year, .poster .duration {',
                '  font-family: ui-monospace, "Roboto Mono", monospace !important;',
                '  font-variant-numeric: tabular-nums !important;',
                '  font-size: 10.5px !important;',
                '  font-weight: 500 !important;',
                '  letter-spacing: 0.01em !important;',
                '  line-height: 1.2 !important;',
                '  text-shadow: none !important;',
                '  box-shadow: none !important;',
                '}',
                '.poster .rating, .poster .label, .poster .label-HD, .poster .label-CAM, .poster .episode {',
                '  background: rgba(15,15,16,0.82) !important;',
                '  color: #EDEDED !important;',
                '  border: 1px solid rgba(237,237,237,0.14) !important;',
                '  border-radius: 6px !important;',
                '  padding: 2px 6px !important;',
                '}',
                '.poster .rating i, .poster .fa-star { color: #E5A93C !important; }',
                '.poster .episode strong { color: #EDEDED !important; font-weight: 500 !important; }',
                '.poster .year, .poster .duration {',
                '  color: #D4D4DC !important;',
                '  background: transparent !important;',
                '  border: none !important;',
                '}',
                '.poster-title, figcaption h3, article h3 {',
                '  font-size: 13px !important;',
                '  font-weight: 500 !important;',
                '  line-height: 1.3 !important;',
                '  color: #EDEDED !important;',
                '  margin-top: 8px !important;',
                '  margin-bottom: 2px !important;',
                '}',
                'figcaption .genre, .poster-genre, .meta-genre {',
                '  font-size: 11.5px !important;',
                '  color: #85858B !important;',
                '  line-height: 1.3 !important;',
                '}',
                '.scroll-btn {',
                '  background: rgba(25,25,27,0.92) !important;',
                '  color: #EDEDED !important;',
                '  border: 1px solid rgba(237,237,237,0.12) !important;',
                '  box-shadow: none !important;',
                '}',

                '/* Quick filter pager chips */',
                '.pager { margin: 16px 0 8px !important; background: transparent !important; border: none !important; }',
                '.pager .nav { display: flex !important; gap: 8px !important; overflow-x: auto !important; padding: 2px 0 !important; border: none !important; }',
                '.pager .nav li a, .pager .nav li button, .filter-toggle {',
                '  background: #19191B !important;',
                '  color: #A1A1A6 !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 8px !important;',
                '  font-size: 12.5px !important;',
                '  font-weight: 500 !important;',
                '  text-transform: none !important;',
                '  letter-spacing: 0 !important;',
                '  padding: 6px 12px !important;',
                '  white-space: nowrap !important;',
                '  box-shadow: none !important;',
                '}',
                '.pager .nav li a.active {',
                '  background: #232325 !important;',
                '  color: #EDEDED !important;',
                '  border-color: rgba(237,237,237,0.22) !important;',
                '}',

                '/* Grid catalog cards */',
                '.gallery-grid, .movie-list, .grid-archive {',
                '  gap: 12px !important;',
                '}',

                '/* Player & Detail page */',
                '.player-section-wrapper {',
                '  background: #0F0F10 !important;',
                '  padding: 0 !important;',
                '}',
                '.player-section-wrapper > .container {',
                '  padding-left: 0 !important;',
                '  padding-right: 0 !important;',
                '}',
                '.main-player { background: #000000 !important; border-radius: 0 !important; }',
                '.player-action, .player-options {',
                '  background: #19191B !important;',
                '  border-top: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-bottom: 1px solid rgba(237,237,237,0.08) !important;',
                '  color: #A1A1A6 !important;',
                '  padding: 10px 16px !important;',
                '}',
                '.player-action a, .player-options span, .player-options i { color: #A1A1A6 !important; font-size: 13px !important; }',
                '#player-list a {',
                '  background: #232325 !important;',
                '  color: #A1A1A6 !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 8px !important;',
                '  padding: 6px 12px !important;',
                '  font-size: 12.5px !important;',
                '  font-weight: 500 !important;',
                '  font-family: ui-monospace, "Roboto Mono", monospace !important;',
                '}',
                '#player-list a.active {',
                '  background: rgba(225,29,72,0.16) !important;',
                '  color: #EDEDED !important;',
                '  border-color: rgba(225,29,72,0.5) !important;',
                '}',
                '#player-select {',
                '  background: #232325 !important;',
                '  color: #EDEDED !important;',
                '  border: 1px solid rgba(237,237,237,0.12) !important;',
                '  border-radius: 8px !important;',
                '  padding: 8px 12px !important;',
                '  font-size: 13px !important;',
                '}',

                '/* Detail info cards */',
                '.movie-info {',
                '  background: #19191B !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 16px !important;',
                '  padding: 16px !important;',
                '  margin: 12px 0 !important;',
                '  box-shadow: none !important;',
                '}',
                '.movie-info h1 {',
                '  font-size: 20px !important;',
                '  font-weight: 500 !important;',
                '  line-height: 1.25 !important;',
                '  color: #EDEDED !important;',
                '  margin: 0 0 8px !important;',
                '}',
                '.info-tag {',
                '  color: #A1A1A6 !important;',
                '  font-family: ui-monospace, "Roboto Mono", monospace !important;',
                '  font-variant-numeric: tabular-nums !important;',
                '  font-size: 12px !important;',
                '}',
                '.info-tag .broken-line { background: rgba(237,237,237,0.14) !important; }',
                '.tag-list { gap: 6px !important; margin-top: 12px !important; }',
                '.tag-list .tag, .tag-list .tag a {',
                '  background: #232325 !important;',
                '  color: #D4D4DC !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 6px !important;',
                '  font-size: 12px !important;',
                '  padding: 4px 10px !important;',
                '}',
                '.movie-action { gap: 8px !important; margin-top: 16px !important; }',
                '.movie-action .btn, .movie-action a {',
                '  border-radius: 10px !important;',
                '  font-size: 13px !important;',
                '  font-weight: 500 !important;',
                '  text-transform: none !important;',
                '  letter-spacing: 0 !important;',
                '  padding: 9px 14px !important;',
                '  box-shadow: none !important;',
                '  background: #232325 !important;',
                '  color: #EDEDED !important;',
                '  border: 1px solid rgba(237,237,237,0.10) !important;',
                '}',
                '.movie-action a[href*="dadadidi"], .movie-action a.btn:first-child {',
                '  background: #EDEDED !important;',
                '  color: #0F0F10 !important;',
                '  border-color: #EDEDED !important;',
                '}',

                '/* Ratings & synopsis */',
                '.rating-box, .rating-average, .rating-input {',
                '  background: transparent !important;',
                '  border-color: rgba(237,237,237,0.08) !important;',
                '  color: #A1A1A6 !important;',
                '}',
                '.rating-number {',
                '  color: #EDEDED !important;',
                '  font-family: ui-monospace, "Roboto Mono", monospace !important;',
                '  font-variant-numeric: tabular-nums !important;',
                '  font-weight: 500 !important;',
                '}',
                '.rating-stars .fa-star.filled, .rating-stars .filled { color: #E5A93C !important; }',
                '.rating-stars .fa-star-empty { color: #3A3A40 !important; }',
                '.rating-users, .rating-input-label { color: #A1A1A6 !important; font-size: 12.5px !important; }',
                '.meta-info, .synopsis, .meta-info p { color: #A1A1A6 !important; font-size: 14px !important; line-height: 1.6 !important; }',
                '.meta-info .detail span { color: #85858B !important; }',
                '.meta-info .detail a { color: #EDEDED !important; }',
                '.btn-toggle-expand {',
                '  background: transparent !important;',
                '  color: #EDEDED !important;',
                '  border: none !important;',
                '  padding: 6px 0 !important;',
                '  font-size: 13px !important;',
                '  font-weight: 500 !important;',
                '}',

                '/* Related movies list */',
                '.related-video-heading { padding: 16px 16px 8px !important; }',
                '.video-list { padding: 0 16px 12px !important; gap: 10px !important; }',
                '.video-list li a {',
                '  background: #19191B !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 12px !important;',
                '  overflow: hidden !important;',
                '}',
                '.video-info .video-title { color: #EDEDED !important; font-weight: 500 !important; font-size: 13px !important; }',
                '.video-info .video-year { color: #85858B !important; font-family: ui-monospace, monospace !important; font-size: 11.5px !important; }',

                '/* Comments, reactions, filter modal & pagination */',
                '.reaction-section, .comment-section, .comments-wrapper, .artalk, .atk-main-editor, .atk-comment, .atk-list,',
                '.modal, .filter-box, .filter-menu, .pagination a, .pagination span {',
                '  background: #19191B !important;',
                '  color: #EDEDED !important;',
                '  border-color: rgba(237,237,237,0.08) !important;',
                '}',
                '.reaction-item, .atk-textarea, .atk-input, .filter-box select, .filter-box input {',
                '  background: #232325 !important;',
                '  color: #EDEDED !important;',
                '  border: 1px solid rgba(237,237,237,0.10) !important;',
                '  border-radius: 8px !important;',
                '}',
                '.pagination .current, .pagination .active { background: #E11D48 !important; color: #FFFFFF !important; border-color: #E11D48 !important; }',
                '.btn-primary, button[type="submit"], .filter-box .btn {',
                '  background: #EDEDED !important;',
                '  color: #0F0F10 !important;',
                '  border: none !important;',
                '  border-radius: 10px !important;',
                '  font-weight: 500 !important;',
                '  text-transform: none !important;',
                '}',
                'button#btn-load-comments, .btn-show-comments {',
                '  background: #232325 !important;',
                '  color: #EDEDED !important;',
                '  border: 1px solid rgba(237,237,237,0.10) !important;',
                '  border-radius: 10px !important;',
                '}'
            ].join('\n');

            var existing = document.getElementById(STYLE_ID);
            if (!existing) {
                var style = document.createElement('style');
                style.id = STYLE_ID;
                style.textContent = css;
                (document.head || document.documentElement).appendChild(style);
            }

            var labelMap = {
                'SEMUA': 'Semua ›',
                'LIHAT SEMUA': 'Semua ›',
                'LIHAT SEMUA FILM UNGGULAN': 'Lihat semua film unggulan ›',
                'LIHAT SEMUA SERIES UNGGULAN': 'Lihat semua series unggulan ›',
                'SERIES UNGGULAN': 'Series unggulan',
                'SERIES UPDATE': 'Series update',
                'TOP BULAN INI': 'Top bulan ini',
                'LK21 TERBARU': 'Film terbaru',
                'MOVIE TERKAIT': 'Terkait',
                'TERPOPULER': 'Terpopuler',
                'TERBARU': 'Terbaru',
                'REKOMENDASI': 'Rekomendasi',
                'SERIES WEST': 'Series barat',
                'SERIES ASIAN': 'Series Asia',
                'GANTI PLAYER': 'Server player',
                'DOWNLOAD': 'Unduh',
                'FOLLOW US': 'Ikuti'
            };

            function polishText(root) {
                var scope = root && root.querySelectorAll ? root : document;
                var nodes = scope.querySelectorAll('h2, h3, .related-video-heading, .player-options > span, .pager a, a.btn, .widget-header a, .section-header a, .movie-action a');
                for (var i = 0; i < nodes.length; i++) {
                    var el = nodes[i];
                    if (el.children.length === 0) {
                        var t = (el.textContent || '').trim();
                        if (labelMap[t]) el.textContent = labelMap[t];
                    } else if (el.classList && el.classList.contains('btn')) {
                        for (var k = 0; k < el.childNodes.length; k++) {
                            var cn = el.childNodes[k];
                            if (cn.nodeType === 3) {
                                var ct = (cn.nodeValue || '').trim();
                                if (labelMap[ct]) cn.nodeValue = ' ' + labelMap[ct];
                            }
                        }
                    }
                }
            }

            function removeClutter(root) {
                var scope = root && root.querySelectorAll ? root : document;
                var ad = document.getElementById('adContainer');
                if (ad && ad.parentNode) ad.parentNode.removeChild(ad);

                var anchors = scope.querySelectorAll('a[target="_blank"]');
                for (var i = 0; i < anchors.length; i++) {
                    var a = anchors[i];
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
            }

            polishText(document);
            removeClutter(document);

            if (!window.__lk21UnslopObserver && window.MutationObserver && document.documentElement) {
                window.__lk21UnslopObserver = new MutationObserver(function() {
                    removeClutter(document);
                });
                window.__lk21UnslopObserver.observe(document.documentElement, { childList: true, subtree: true });
            }
        })();
    """.trimIndent()
}
