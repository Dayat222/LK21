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
                'a[href*="lk21-apk"], a[href*="chordyes.com"], a[href*="tele.lk21.de"],',
                '#btn-subscribe, .btn-telegram, #cinema, .player-action a#cinema {',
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
                '  overflow-x: clip !important;',
                '  font-family: -apple-system, BlinkMacSystemFont, "Roboto", "Inter", sans-serif !important;',
                '  font-size: 14px !important;',
                '  line-height: 1.5 !important;',
                '  -webkit-font-smoothing: antialiased !important;',
                '}',
                'body { overflow-y: visible !important; }',
                'main.site-content {',
                '  padding-top: 8px !important;',
                '  padding-bottom: 24px !important;',
                '}',
                '.container, .container2 {',
                '  padding-left: 16px !important;',
                '  padding-right: 16px !important;',
                '  box-sizing: border-box !important;',
                '}',
                '.container, .container2, .player-area, .player-wrapper, .player-left,',
                '.player-action, .player-options, .movie-info, .slider-wrapper, .sliders {',
                '  box-sizing: border-box !important;',
                '}',
                '.content-wrapper, .columns {',
                '  margin-left: 0 !important;',
                '  margin-right: 0 !important;',
                '}',
                '.content-left {',
                '  width: 100% !important;',
                '  padding-left: 0 !important;',
                '  padding-right: 0 !important;',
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
                '.widget-header a, .section-header a, .widget .header a, .header a.btn, .header .btn, a.btn-more, .more-link,',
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
                '.slider-wrapper { margin: 0 -16px !important; }',
                '.sliders {',
                '  display: flex !important;',
                '  gap: 12px !important;',
                '  padding: 4px 16px 8px !important;',
                '  overflow-x: auto !important;',
                '  overflow-y: hidden !important;',
                '  scroll-behavior: auto !important;',
                '  scroll-snap-type: none !important;',
                '  -webkit-overflow-scrolling: touch !important;',
                '  overscroll-behavior-x: contain !important;',
                '  touch-action: pan-x pan-y !important;',
                '  will-change: scroll-position !important;',
                '  transform: translateZ(0) !important;',
                '  scrollbar-width: none !important;',
                '}',
                '.sliders::-webkit-scrollbar { display: none !important; }',
                '.sliders li:first-child { margin-left: 0 !important; }',
                '.sliders::after { display: none !important; content: none !important; }',
                '.slider-wrapper::before, .slider-wrapper::after,',
                '.mob-related-series .slider-wrapper::before, .mob-related-series .slider-wrapper::after,',
                '.mob-related-video .slider-wrapper::before, .mob-related-video .slider-wrapper::after,',
                '.simple-box .slider-wrapper::before, .simple-box .slider-wrapper::after,',
                '.featured .slider-wrapper::before, .featured .slider-wrapper::after {',
                '  display: none !important;',
                '  content: none !important;',
                '  background: none !important;',
                '}',
                '.slider { scroll-snap-align: none !important; margin-right: 0 !important; contain: layout style !important; }',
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
                '.scroll-buttons, .scroll-btn { display: none !important; }',

                '/* Quick filter pager chips */',
                '.pager { margin: 16px 0 8px !important; background: transparent !important; border: none !important; }',
                '.pager .nav {',
                '  display: flex !important;',
                '  gap: 8px !important;',
                '  overflow-x: auto !important;',
                '  padding: 2px 0 !important;',
                '  border: none !important;',
                '  scroll-behavior: auto !important;',
                '  scroll-snap-type: none !important;',
                '  -webkit-overflow-scrolling: touch !important;',
                '  overscroll-behavior-x: contain !important;',
                '  touch-action: pan-x pan-y !important;',
                '  scrollbar-width: none !important;',
                '}',
                '.pager .nav::-webkit-scrollbar { display: none !important; }',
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

                '/* Grid catalog cards (force clean 3-col grid on phones, 5-col on tablets) */',
                '.simple-box, .page-content, .side-widget {',
                '  background: transparent !important;',
                '  border: none !important;',
                '  padding: 8px 0 !important;',
                '  margin: 0 0 12px !important;',
                '  color: #EDEDED !important;',
                '}',
                '#titleHeader, .simple-box > h3 {',
                '  color: #A1A1A6 !important;',
                '  font-size: 13px !important;',
                '  font-weight: 500 !important;',
                '  margin: 0 0 12px !important;',
                '}',
                '#empty {',
                '  color: #A1A1A6 !important;',
                '  background: #19191B !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 12px !important;',
                '  padding: 16px !important;',
                '}',
                '.filter-overlay {',
                '  background: #141415 !important;',
                '  color: #EDEDED !important;',
                '}',
                '.form-group input, .form-group textarea, .form-group select {',
                '  background-color: #232325 !important;',
                '  color: #EDEDED !important;',
                '  border: 1px solid rgba(237,237,237,0.12) !important;',
                '  border-radius: 8px !important;',
                '}',
                'body.filter-open .filter-toggle {',
                '  background: #232325 !important;',
                '  color: #EDEDED !important;',
                '}',
                '.awesomplete > ul, .awesomplete > ul:before {',
                '  background: #19191B !important;',
                '  color: #EDEDED !important;',
                '  border-color: rgba(237,237,237,0.10) !important;',
                '}',
                '.header-content, .bread-with-button, .breadcrumbs, .widget {',
                '  background: transparent !important;',
                '  border-color: rgba(237,237,237,0.08) !important;',
                '}',
                '.breadcrumbs a, .breadcrumbs li, .breadcrumbs span { color: #A1A1A6 !important; font-size: 13px !important; }',
                '.breadcrumbs h1 { color: #EDEDED !important; font-size: 17px !important; font-weight: 500 !important; }',
                '.dropdown-filter .filter-toggle {',
                '  background: #19191B !important;',
                '  color: #EDEDED !important;',
                '  border: 1px solid rgba(237,237,237,0.10) !important;',
                '  border-radius: 8px !important;',
                '  padding: 6px 12px !important;',
                '  font-size: 12.5px !important;',
                '  text-transform: none !important;',
                '}',
                '.widget > h3, .main-section .container > h3 {',
                '  font-size: 12px !important;',
                '  font-weight: 400 !important;',
                '  color: #85858B !important;',
                '  font-family: ui-monospace, "Roboto Mono", monospace !important;',
                '  font-variant-numeric: tabular-nums !important;',
                '  margin: 4px 0 12px !important;',
                '}',
                '.gallery-grid, .movie-list, .grid-archive {',
                '  display: grid !important;',
                '  grid-template-columns: repeat(3, minmax(0, 1fr)) !important;',
                '  gap: 12px !important;',
                '  width: 100% !important;',
                '  margin: 0 !important;',
                '  padding: 0 !important;',
                '}',
                '@media (min-width: 600px) {',
                '  .gallery-grid, .movie-list, .grid-archive {',
                '    grid-template-columns: repeat(5, minmax(0, 1fr)) !important;',
                '  }',
                '}',
                '.gallery-grid > article, .movie-list > article, .grid-archive > article {',
                '  width: 100% !important;',
                '  max-width: 100% !important;',
                '  min-width: 0 !important;',
                '  flex: none !important;',
                '  margin: 0 !important;',
                '  padding: 0 !important;',
                '}',
                '.gallery-grid .poster, .movie-list .poster, .grid-archive .poster {',
                '  width: 100% !important;',
                '  aspect-ratio: 2 / 3 !important;',
                '}',
                '.gallery-grid .poster img, .movie-list .poster img, .grid-archive .poster img {',
                '  width: 100% !important;',
                '  height: 100% !important;',
                '  object-fit: cover !important;',
                '  display: block !important;',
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
                '.player-area {',
                '  margin: 0 !important;',
                '  padding: 0 !important;',
                '  width: 100% !important;',
                '}',
                '.player-wrapper {',
                '  margin: 0 !important;',
                '  padding: 0 !important;',
                '  width: 100% !important;',
                '}',
                '.player-left {',
                '  width: 100% !important;',
                '  max-width: 100% !important;',
                '  min-width: 0 !important;',
                '}',
                '.main-player { background: #000000 !important; border-radius: 0 !important; }',
                '.iframe-loader { background: #0F0F10 !important; color: #85858B !important; }',
                '.player-action {',
                '  display: flex !important;',
                '  flex-wrap: wrap !important;',
                '  justify-content: space-between !important;',
                '  align-items: center !important;',
                '  width: 100% !important;',
                '  background: #141415 !important;',
                '  border-top: 1px solid rgba(237,237,237,0.06) !important;',
                '  border-bottom: 1px solid rgba(237,237,237,0.06) !important;',
                '  color: #85858B !important;',
                '  padding: 10px 16px !important;',
                '  gap: 12px !important;',
                '  border-radius: 0 !important;',
                '}',
                '.player-action ul {',
                '  display: flex !important;',
                '  align-items: center !important;',
                '  gap: 8px !important;',
                '  margin: 0 !important;',
                '  padding: 0 !important;',
                '  list-style: none !important;',
                '}',
                '.player-action ul li {',
                '  margin: 0 !important;',
                '  padding: 0 !important;',
                '  font-size: 12px !important;',
                '  color: #85858B !important;',
                '}',
                '.player-action li a {',
                '  display: inline-flex !important;',
                '  align-items: center !important;',
                '  gap: 6px !important;',
                '  background: #19191B !important;',
                '  color: #D4D4DC !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 8px !important;',
                '  padding: 6px 10px !important;',
                '  font-size: 12px !important;',
                '  font-weight: 500 !important;',
                '  opacity: 1 !important;',
                '  text-decoration: none !important;',
                '}',
                '.player-action a[data-target="#mdl-reports"] { display: none !important; }',
                '.player-options {',
                '  display: flex !important;',
                '  align-items: center !important;',
                '  justify-content: flex-start !important;',
                '  width: 100% !important;',
                '  gap: 10px !important;',
                '  background: #141415 !important;',
                '  border-top: none !important;',
                '  border-bottom: 1px solid rgba(237,237,237,0.08) !important;',
                '  color: #85858B !important;',
                '  padding: 10px 16px !important;',
                '  border-radius: 0 !important;',
                '}',
                '.player-options > i, #player-select { display: none !important; }',
                '.player-options > span {',
                '  display: inline-block !important;',
                '  flex-shrink: 0 !important;',
                '  color: #85858B !important;',
                '  font-size: 12px !important;',
                '  font-weight: 500 !important;',
                '  white-space: nowrap !important;',
                '}',
                '#player-list {',
                '  display: flex !important;',
                '  flex: 1 !important;',
                '  min-width: 0 !important;',
                '  flex-wrap: nowrap !important;',
                '  align-items: center !important;',
                '  gap: 8px !important;',
                '  padding: 2px 0 !important;',
                '  margin: 0 !important;',
                '  overflow-x: auto !important;',
                '  scrollbar-width: none !important;',
                '}',
                '#player-list::-webkit-scrollbar { display: none !important; }',
                '#player-list li { margin: 0 !important; padding: 0 !important; }',
                '#player-list li::after { display: none !important; content: none !important; }',
                '#player-list a {',
                '  display: inline-flex !important;',
                '  align-items: center !important;',
                '  justify-content: center !important;',
                '  height: 30px !important;',
                '  padding: 0 12px !important;',
                '  background: #19191B !important;',
                '  color: #A1A1A6 !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 8px !important;',
                '  font-size: 12px !important;',
                '  font-weight: 500 !important;',
                '  font-family: ui-monospace, "Roboto Mono", monospace !important;',
                '  opacity: 1 !important;',
                '  text-decoration: none !important;',
                '}',
                '#player-list a.active {',
                '  background: rgba(225,29,72,0.16) !important;',
                '  color: #EDEDED !important;',
                '  border-color: rgba(225,29,72,0.5) !important;',
                '}',

                '/* Detail info cards */',
                '.movie-info {',
                '  background: #19191B !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 14px !important;',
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
                '  display: flex !important;',
                '  flex-wrap: wrap !important;',
                '  align-items: center !important;',
                '  gap: 8px !important;',
                '  color: #A1A1A6 !important;',
                '  font-family: ui-monospace, "Roboto Mono", monospace !important;',
                '  font-variant-numeric: tabular-nums !important;',
                '  font-size: 12px !important;',
                '}',
                '.info-tag .broken-line { background: rgba(237,237,237,0.16) !important; height: 11px !important; width: 1px !important; }',
                '.tag-list {',
                '  display: flex !important;',
                '  flex-wrap: wrap !important;',
                '  gap: 6px !important;',
                '  margin: 12px 0 0 !important;',
                '  padding: 0 !important;',
                '}',
                '.tag-list .tag {',
                '  background: transparent !important;',
                '  border: none !important;',
                '  padding: 0 !important;',
                '  margin: 0 !important;',
                '  box-shadow: none !important;',
                '}',
                '.tag-list .tag a {',
                '  display: inline-flex !important;',
                '  align-items: center !important;',
                '  background: #232325 !important;',
                '  color: #D4D4DC !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 6px !important;',
                '  font-size: 12px !important;',
                '  line-height: 1.3 !important;',
                '  padding: 5px 10px !important;',
                '  text-decoration: none !important;',
                '}',
                '.movie-action {',
                '  display: flex !important;',
                '  flex-wrap: wrap !important;',
                '  align-items: center !important;',
                '  gap: 8px !important;',
                '  margin: 16px 0 0 !important;',
                '  padding: 0 !important;',
                '}',
                '.movie-action .btn, .movie-action a {',
                '  display: inline-flex !important;',
                '  align-items: center !important;',
                '  justify-content: center !important;',
                '  gap: 6px !important;',
                '  height: 38px !important;',
                '  margin: 0 !important;',
                '  padding: 0 14px !important;',
                '  border-radius: 10px !important;',
                '  font-size: 13px !important;',
                '  font-weight: 500 !important;',
                '  text-transform: none !important;',
                '  letter-spacing: 0 !important;',
                '  text-decoration: none !important;',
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
                '.movie-action a[href*="dadadidi"] i, .movie-action a.btn:first-child i {',
                '  color: #0F0F10 !important;',
                '}',

                '/* Ratings & synopsis */',
                '.rating-box::before { display: none !important; }',
                '.rating-box {',
                '  display: flex !important;',
                '  flex-direction: column !important;',
                '  gap: 14px !important;',
                '  margin: 0 0 14px !important;',
                '  padding: 0 0 14px !important;',
                '  border-bottom: 1px solid rgba(237,237,237,0.08) !important;',
                '  background: transparent !important;',
                '  font-size: 14px !important;',
                '  color: #A1A1A6 !important;',
                '}',
                '.rating-average {',
                '  float: none !important;',
                '  width: 100% !important;',
                '  margin: 0 !important;',
                '  display: flex !important;',
                '  align-items: center !important;',
                '  gap: 14px !important;',
                '  background: transparent !important;',
                '}',
                '.rating-score {',
                '  display: flex !important;',
                '  align-items: baseline !important;',
                '  width: auto !important;',
                '  min-width: 0 !important;',
                '  margin: 0 !important;',
                '  flex-shrink: 0 !important;',
                '}',
                '.rating-number {',
                '  display: inline-block !important;',
                '  font-family: -apple-system, BlinkMacSystemFont, "Roboto", "Inter", sans-serif !important;',
                '  font-variant-numeric: tabular-nums !important;',
                '  font-size: 34px !important;',
                '  font-weight: 600 !important;',
                '  letter-spacing: -0.02em !important;',
                '  line-height: 1 !important;',
                '  color: #EDEDED !important;',
                '  text-align: left !important;',
                '}',
                '.rating-stars-wrap {',
                '  display: flex !important;',
                '  flex-direction: column !important;',
                '  gap: 4px !important;',
                '  margin: 0 !important;',
                '  min-width: 0 !important;',
                '}',
                '.rating-stars {',
                '  display: flex !important;',
                '  align-items: center !important;',
                '  gap: 2px !important;',
                '  line-height: 1 !important;',
                '}',
                '.rating-stars i { font-size: 13px !important; color: #3A3A40 !important; margin: 0 !important; }',
                '.rating-stars .star-half { width: 13px !important; height: 13px !important; margin: 0 !important; }',
                '.rating-stars .fa-star.filled, .rating-stars .filled { color: #E5A93C !important; }',
                '.rating-stars .fa-star-empty { color: #3A3A40 !important; }',
                '.rating-users {',
                '  margin: 0 !important;',
                '  color: #85858B !important;',
                '  font-size: 12px !important;',
                '  font-weight: 400 !important;',
                '  font-variant-numeric: tabular-nums !important;',
                '}',
                '.rating-input { margin: 0 !important; padding: 0 !important; background: transparent !important; }',
                '.rating-input-label {',
                '  margin: 0 0 6px !important;',
                '  color: #85858B !important;',
                '  font-size: 12.5px !important;',
                '  font-weight: 500 !important;',
                '}',
                '.rating-input-stars { display: flex !important; align-items: center !important; gap: 4px !important; }',
                '.rating-input-stars i { font-size: 18px !important; margin: 0 !important; color: #3A3A40 !important; }',
                '.rating-input-stars i.selected { color: #E5A93C !important; }',
                '.rating-your-vote { margin: 6px 0 0 !important; font-size: 12px !important; color: #A1A1A6 !important; }',
                '.rating-your-vote-value { color: #E5A93C !important; font-weight: 600 !important; }',
                '.rating-edit-link {',
                '  background: #232325 !important;',
                '  border: 1px solid rgba(237,237,237,0.12) !important;',
                '  color: #EDEDED !important;',
                '  border-radius: 6px !important;',
                '  padding: 2px 8px !important;',
                '  font-size: 11.5px !important;',
                '}',
                '.player-right, .mob-list-eps, .mob-list-eps.second {',
                '  background: #19191B !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 14px !important;',
                '  padding: 14px 16px !important;',
                '  margin: 12px 16px 0 !important;',
                '  width: auto !important;',
                '  color: #EDEDED !important;',
                '}',
                '.mob-list-eps, .mob-list-eps.second { margin: 12px 0 !important; }',
                '.season-list, .mob-list-eps .season-list {',
                '  padding: 0 0 12px !important;',
                '  margin: 0 !important;',
                '  color: #EDEDED !important;',
                '  background: transparent !important;',
                '}',
                '.season-list select, .mob-list-eps .season-list select, .mob-list-eps.second .season-list select {',
                '  background: #232325 !important;',
                '  color: #EDEDED !important;',
                '  border: 1px solid rgba(237,237,237,0.12) !important;',
                '  border-radius: 8px !important;',
                '  padding: 8px 12px !important;',
                '  font-size: 13px !important;',
                '  font-weight: 500 !important;',
                '  width: 100% !important;',
                '}',
                '.episode-list {',
                '  display: grid !important;',
                '  grid-template-columns: repeat(auto-fill, minmax(52px, 1fr)) !important;',
                '  gap: 8px !important;',
                '}',
                '.episode-list li a {',
                '  background: #232325 !important;',
                '  color: #D4D4DC !important;',
                '  border: 1px solid rgba(237,237,237,0.08) !important;',
                '  border-radius: 8px !important;',
                '  padding: 8px 4px !important;',
                '  font-family: ui-monospace, "Roboto Mono", monospace !important;',
                '  font-size: 12.5px !important;',
                '  font-weight: 500 !important;',
                '}',
                '.episode-list li a.active {',
                '  background: rgba(225,29,72,0.18) !important;',
                '  color: #EDEDED !important;',
                '  border-color: rgba(225,29,72,0.55) !important;',
                '}',
                '.toast {',
                '  background: #232325 !important;',
                '  color: #EDEDED !important;',
                '  border: 1px solid rgba(237,237,237,0.12) !important;',
                '  border-radius: 10px !important;',
                '}',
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
                '.mob-related-series, .mob-related-video {',
                '  background: transparent !important;',
                '  border: none !important;',
                '  padding: 4px 0 8px !important;',
                '  margin: 8px 0 12px !important;',
                '}',
                '.mob-related-series .header, .mob-related-video .header {',
                '  margin: 0 0 12px !important;',
                '  padding: 0 !important;',
                '  background: transparent !important;',
                '  border: none !important;',
                '}',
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
                '.pagination-wrapper, nav.pagination-wrapper, ul.pagination {',
                '  display: none !important;',
                '}',
                '#lk21-infinite-status {',
                '  display: flex;',
                '  align-items: center;',
                '  justify-content: center;',
                '  gap: 8px;',
                '  width: 100%;',
                '  min-height: 24px;',
                '  padding: 20px 0 8px;',
                '  color: #85858B;',
                '  font-size: 12.5px;',
                '  box-sizing: border-box;',
                '}',
                '.lk21-inf-spinner {',
                '  width: 18px;',
                '  height: 18px;',
                '  border: 2px solid rgba(237,237,237,0.14);',
                '  border-top-color: #E11D48;',
                '  border-radius: 50%;',
                '  animation: lk21Spin 0.75s linear infinite;',
                '  flex-shrink: 0;',
                '}',
                '@keyframes lk21Spin { to { transform: rotate(360deg); } }',
                '.lk21-inf-retry {',
                '  background: #232325;',
                '  color: #EDEDED;',
                '  border: 1px solid rgba(237,237,237,0.12);',
                '  border-radius: 999px;',
                '  padding: 8px 16px;',
                '  font-size: 12.5px;',
                '  font-weight: 500;',
                '  cursor: pointer;',
                '}',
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
                '}',

                '/* Native Android Picture-in-Picture (PiP) video focus */',
                'html.lk21-pip-mode, html.lk21-pip-mode body {',
                '  overflow: hidden !important;',
                '  background: #000000 !important;',
                '}',
                'html.lk21-pip-mode .main-player {',
                '  position: fixed !important;',
                '  inset: 0 !important;',
                '  width: 100vw !important;',
                '  height: 100vh !important;',
                '  max-width: none !important;',
                '  max-height: none !important;',
                '  margin: 0 !important;',
                '  padding: 0 !important;',
                '  z-index: 2147483647 !important;',
                '  background: #000000 !important;',
                '}',
                'html.lk21-pip-mode .main-player iframe#main-player {',
                '  position: absolute !important;',
                '  inset: 0 !important;',
                '  width: 100% !important;',
                '  height: 100% !important;',
                '}'
            ].join('\n');

            var existing = document.getElementById(STYLE_ID);
            if (!existing) {
                var style = document.createElement('style');
                style.id = STYLE_ID;
                style.textContent = css;
                (document.head || document.documentElement).appendChild(style);
            } else if (document.head && document.head.lastElementChild !== existing) {
                document.head.appendChild(existing);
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
                'GANTI PLAYER': 'Server',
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

            function removeClutter(root) {
                var scope = root && root.querySelectorAll ? root : document;
                if (scope === document) {
                    var ad = document.getElementById('adContainer');
                    if (ad && ad.parentNode) ad.parentNode.removeChild(ad);
                } else {
                    if (scope.id === 'adContainer' && scope.parentNode) {
                        scope.parentNode.removeChild(scope);
                        return;
                    }
                    var nestedAd = scope.querySelector('#adContainer');
                    if (nestedAd && nestedAd.parentNode) nestedAd.parentNode.removeChild(nestedAd);
                    if (scope.matches && scope.matches('a[target="_blank"]')) {
                        normalizeAnchor(scope);
                    }
                }

                var anchors = scope.querySelectorAll('a[target="_blank"]');
                for (var i = 0; i < anchors.length; i++) {
                    normalizeAnchor(anchors[i]);
                }

                var reportLinks = scope.querySelectorAll('a[data-target="#mdl-reports"], a#cinema');
                for (var r = 0; r < reportLinks.length; r++) {
                    var li = reportLinks[r].parentElement;
                    if (li && li.tagName === 'LI') {
                        li.style.display = 'none';
                    }
                }
            }

            polishText(document);
            removeClutter(document);

            if (!window.__lk21UnslopObserver && window.MutationObserver && document.documentElement) {
                var pendingNodes = [];
                var debounceTimer = null;
                function flushPending() {
                    debounceTimer = null;
                    var batch = pendingNodes;
                    pendingNodes = [];
                    for (var k = 0; k < batch.length; k++) {
                        var node = batch[k];
                        if (node && node.isConnected) {
                            removeClutter(node);
                        }
                    }
                }
                window.__lk21UnslopObserver = new MutationObserver(function(mutations) {
                    var queued = false;
                    for (var i = 0; i < mutations.length; i++) {
                        var added = mutations[i].addedNodes;
                        for (var j = 0; j < added.length; j++) {
                            var el = added[j];
                            if (!el || el.nodeType !== 1) continue;
                            var tag = el.tagName;
                            if (tag === 'IMG' || tag === 'PICTURE' || tag === 'SOURCE') continue;
                            pendingNodes.push(el);
                            queued = true;
                        }
                    }
                    if (queued && !debounceTimer) {
                        debounceTimer = setTimeout(flushPending, 300);
                    }
                });
                window.__lk21UnslopObserver.observe(document.documentElement, { childList: true, subtree: true });
            }
            if (!window.__lk21PopupBound) {
                window.__lk21PopupBound = true;
                document.addEventListener('click', function(ev) {
                    var target = ev.target && ev.target.closest ? ev.target.closest('#openPopup') : null;
                    if (!target) return;
                    ev.preventDefault();
                    ev.stopImmediatePropagation();
                    if (window.Lk21Player && typeof window.Lk21Player.enterPip === 'function') {
                        try { window.Lk21Player.enterPip(); } catch (e) {}
                    }
                }, true);
            }

            if (window.Lk21Library) {
                function extractDetailMeta() {
                    var h1 = document.querySelector('.movie-info h1');
                    if (!h1) return null;
                    var title = (h1.textContent || '').trim();
                    if (!title) return null;
                    var posterUrl = '';
                    var ldScripts = document.querySelectorAll('script[type="application/ld+json"]');
                    for (var i = 0; i < ldScripts.length; i++) {
                        try {
                            var obj = JSON.parse(ldScripts[i].textContent || '{}');
                            if (obj && typeof obj.image === 'string' && obj.image.indexOf('http') === 0) {
                                posterUrl = obj.image;
                                break;
                            }
                        } catch (e) {}
                    }
                    if (!posterUrl) {
                        var wh = document.getElementById('watch-history-data');
                        if (wh) {
                            try {
                                var wd = JSON.parse(wh.textContent || '{}');
                                if (wd && typeof wd.poster === 'string') posterUrl = wd.poster;
                            } catch (e) {}
                        }
                    }
                    if (!posterUrl) {
                        var adVideo = document.getElementById('videoAd');
                        if (adVideo && adVideo.getAttribute('poster')) {
                            posterUrl = adVideo.getAttribute('poster');
                        }
                    }
                    var metaParts = [];
                    var spans = document.querySelectorAll('.movie-info .info-tag span');
                    for (var s = 0; s < spans.length; s++) {
                        var st = (spans[s].textContent || '').trim();
                        if (st) metaParts.push(st);
                    }
                    return {
                        path: window.location.pathname || '/',
                        title: title,
                        posterUrl: posterUrl || '',
                        meta: metaParts.slice(0, 3).join(' · ')
                    };
                }

                function updateSaveBtnLabel(btn, saved) {
                    if (!btn) return;
                    btn.innerHTML = '<i class="fa-bookmark"></i> ' + (saved ? 'Tersimpan' : 'Save');
                    if (saved) {
                        btn.style.borderColor = 'rgba(225,29,72,0.55)';
                        btn.style.color = '#EDEDED';
                    } else {
                        btn.style.borderColor = '';
                        btn.style.color = '';
                    }
                }

                var detail = extractDetailMeta();
                if (detail) {
                    if (window.__lk21DetailSentPath !== detail.path) {
                        window.__lk21DetailSentPath = detail.path;
                        try {
                            window.Lk21Library.onDetailPage(detail.path, detail.title, detail.posterUrl, detail.meta);
                        } catch (e) {}
                    }
                    var saveBtn = document.getElementById('btn-save');
                    if (saveBtn) {
                        try {
                            updateSaveBtnLabel(saveBtn, !!window.Lk21Library.isSaved(detail.path));
                        } catch (e) {}
                    }
                }

                if (!window.__lk21SaveBound) {
                    window.__lk21SaveBound = true;
                    document.addEventListener('click', function(ev) {
                        var btn = ev.target && ev.target.closest ? ev.target.closest('#btn-save') : null;
                        if (!btn) return;
                        var d = extractDetailMeta();
                        if (!d || !window.Lk21Library) return;
                        ev.preventDefault();
                        ev.stopImmediatePropagation();
                        try {
                            var nowSaved = !!window.Lk21Library.toggleSave(d.path, d.title, d.posterUrl, d.meta);
                            updateSaveBtnLabel(btn, nowSaved);
                        } catch (e) {}
                    }, true);
                }
            }

            if (!window.__lk21ScrollTrack && window.Lk21Scroll) {
                window.__lk21ScrollTrack = true;
                var lastTop = null;
                function syncTopState() {
                    var y = window.scrollY || window.pageYOffset ||
                        (document.documentElement ? document.documentElement.scrollTop : 0) ||
                        (document.body ? document.body.scrollTop : 0) || 0;
                    var atTop = y <= 2;
                    if (atTop !== lastTop) {
                        lastTop = atTop;
                        try { window.Lk21Scroll.setAtTop(atTop); } catch (e) {}
                    }
                }
                window.addEventListener('scroll', syncTopState, { passive: true, capture: true });
                document.addEventListener('scroll', syncTopState, { passive: true, capture: true });
                syncTopState();
            }
            function promoteLazyImages(el) {
                if (!el || !el.querySelectorAll) return;
                var sources = el.querySelectorAll('source[data-srcset]');
                for (var i = 0; i < sources.length; i++) {
                    var ds = sources[i].getAttribute('data-srcset');
                    if (ds) {
                        sources[i].setAttribute('srcset', ds);
                        sources[i].removeAttribute('data-srcset');
                    }
                }
                var imgs = el.querySelectorAll('img');
                for (var j = 0; j < imgs.length; j++) {
                    var img = imgs[j];
                    var ids = img.getAttribute('data-srcset');
                    if (ids) {
                        img.setAttribute('srcset', ids);
                        img.removeAttribute('data-srcset');
                    }
                    var id = img.getAttribute('data-src');
                    if (id) {
                        img.setAttribute('src', id);
                        img.removeAttribute('data-src');
                    }
                    img.setAttribute('loading', 'lazy');
                    img.setAttribute('decoding', 'async');
                    if (img.classList) img.classList.remove('lazyload');
                }
            }

            function createInfiniteStatus(afterEl) {
                var existingBar = document.getElementById('lk21-infinite-status');
                if (existingBar && existingBar.parentNode) {
                    existingBar.parentNode.removeChild(existingBar);
                }
                var bar = document.createElement('div');
                bar.id = 'lk21-infinite-status';
                afterEl.parentNode.insertBefore(bar, afterEl.nextSibling);
                return {
                    el: bar,
                    setIdle: function() {
                        bar.innerHTML = '';
                    },
                    setLoading: function(label) {
                        bar.innerHTML = '';
                        var sp = document.createElement('span');
                        sp.className = 'lk21-inf-spinner';
                        var tx = document.createElement('span');
                        tx.textContent = label || 'Memuat halaman berikutnya...';
                        bar.appendChild(sp);
                        bar.appendChild(tx);
                    },
                    setDone: function(label) {
                        bar.innerHTML = '';
                        var tx = document.createElement('span');
                        tx.textContent = label || 'Semua film ditampilkan';
                        bar.appendChild(tx);
                    },
                    setError: function(retryFn) {
                        bar.innerHTML = '';
                        var btn = document.createElement('button');
                        btn.type = 'button';
                        btn.className = 'lk21-inf-retry';
                        btn.textContent = 'Gagal memuat · Coba lagi';
                        btn.addEventListener('click', function() {
                            if (typeof retryFn === 'function') retryFn();
                        });
                        bar.appendChild(btn);
                    }
                };
            }

            function normalizeSameOriginUrl(rawHref) {
                if (!rawHref) return null;
                try {
                    var u = new URL(rawHref, window.location.href);
                    return window.location.origin + u.pathname + u.search;
                } catch (e) {
                    return null;
                }
            }

            function findNextPageUrl(doc) {
                var ul = doc.querySelector('.pagination-wrapper ul.pagination') || doc.querySelector('ul.pagination');
                if (!ul) return null;
                var activeLi = ul.querySelector('li.active');
                var activePage = activeLi ? parseInt((activeLi.textContent || '').trim(), 10) : 1;
                if (isNaN(activePage) || activePage < 1) activePage = 1;
                var target = String(activePage + 1);
                var links = ul.querySelectorAll('a[href]');
                for (var i = 0; i < links.length; i++) {
                    var txt = (links[i].textContent || '').trim();
                    if (txt === target) {
                        return normalizeSameOriginUrl(links[i].getAttribute('href'));
                    }
                }
                return null;
            }

            function buildSearchCard(item, thumbBase) {
                var article = document.createElement('article');
                article.setAttribute('itemscope', '');
                article.setAttribute('itemtype', 'https://schema.org/Movie');

                var slug = item && typeof item.slug === 'string' ? item.slug : '';
                var safeHref = (!slug || /^\s*javascript:/i.test(slug)) ? '#' : '/' + slug.replace(/^\//, '');
                var link = document.createElement('a');
                link.setAttribute('href', safeHref);
                link.setAttribute('itemprop', 'url');

                var fig = document.createElement('figure');
                var poster = document.createElement('div');
                poster.className = 'poster';

                if (Number(item.rating) > 0) {
                    var r = document.createElement('span');
                    r.className = 'rating';
                    var star = document.createElement('i');
                    star.className = 'fa fa-star';
                    star.setAttribute('aria-hidden', 'true');
                    var rv = document.createElement('span');
                    rv.textContent = String(item.rating);
                    r.appendChild(star);
                    r.appendChild(rv);
                    poster.appendChild(r);
                }
                if (item.year) {
                    var y = document.createElement('span');
                    y.className = 'year';
                    y.textContent = String(item.year);
                    poster.appendChild(y);
                }
                if (item.quality) {
                    var q = document.createElement('span');
                    q.className = 'label label-' + String(item.quality);
                    q.textContent = String(item.quality);
                    poster.appendChild(q);
                }
                if (item.episode) {
                    var ep = document.createElement('span');
                    ep.className = 'episode';
                    if (String(item.is_complete) === '1') ep.classList.add('complete');
                    ep.appendChild(document.createTextNode('EPS'));
                    var st = document.createElement('strong');
                    st.textContent = String(item.episode);
                    ep.appendChild(st);
                    poster.appendChild(ep);
                }
                if (item.season) {
                    var sn = document.createElement('span');
                    sn.className = 'duration';
                    sn.textContent = 'S.' + String(item.season);
                    poster.appendChild(sn);
                } else if (item.runtime) {
                    var rt = document.createElement('span');
                    rt.className = 'duration';
                    rt.textContent = String(item.runtime);
                    poster.appendChild(rt);
                }

                var imgUrl = 'data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw==';
                if (item.poster && typeof item.poster === 'string') {
                    var low = item.poster.trim().toLowerCase();
                    if (low.indexOf('javascript:') !== 0 && low.indexOf('data:') !== 0) {
                        try {
                            imgUrl = thumbBase ? new URL(item.poster, thumbBase).toString() : item.poster;
                        } catch (e) {}
                    }
                }
                var cleanTitle = String(item.title || '').replace(/\(\d{4}\)$/, '');
                var img = document.createElement('img');
                img.setAttribute('src', imgUrl);
                img.setAttribute('alt', cleanTitle);
                img.setAttribute('loading', 'lazy');
                img.setAttribute('decoding', 'async');
                poster.appendChild(img);

                var ov = document.createElement('div');
                ov.className = 'poster-overlay';
                poster.appendChild(ov);
                fig.appendChild(poster);

                var cap = document.createElement('figcaption');
                var h3 = document.createElement('h3');
                h3.className = 'poster-title';
                h3.textContent = cleanTitle;
                cap.appendChild(h3);
                fig.appendChild(cap);

                link.appendChild(fig);
                article.appendChild(link);
                return article;
            }

            function startSearchInfinite(resultsEl, paginationEl) {
                var mainEl = document.querySelector('main.site-content');
                var query = mainEl && mainEl.dataset ? (mainEl.dataset.query || '') : '';
                var searchBase = document.body && document.body.dataset ? (document.body.dataset.search_url || '') : '';
                var thumbBase = document.body && document.body.dataset ? (document.body.dataset.thumbnail_url || '') : '';
                if (!query || !searchBase) return;

                var pageLinks = paginationEl.querySelectorAll('a[data-page]');
                if (!pageLinks.length) return;

                window.__lk21InfiniteInit = true;
                var totalPages = 1;
                var currentPage = 1;
                for (var i = 0; i < pageLinks.length; i++) {
                    var n = parseInt(pageLinks[i].getAttribute('data-page') || '1', 10);
                    if (!isNaN(n) && n > totalPages) totalPages = n;
                    if (pageLinks[i].parentElement && pageLinks[i].parentElement.classList.contains('active')) {
                        var c = parseInt(pageLinks[i].getAttribute('data-page') || '1', 10);
                        if (!isNaN(c)) currentPage = c;
                    }
                }
                if (totalPages <= currentPage) return;

                var seenSlugs = {};
                var existingLinks = resultsEl.querySelectorAll('article a[href]');
                for (var s = 0; s < existingLinks.length; s++) {
                    seenSlugs[existingLinks[s].getAttribute('href')] = true;
                }

                var status = createInfiniteStatus(resultsEl);
                var loading = false;
                var done = false;
                var observer = null;

                function loadNextSearch() {
                    if (loading || done) return;
                    if (currentPage >= totalPages) {
                        done = true;
                        if (observer) observer.disconnect();
                        status.setDone('Semua hasil ditampilkan');
                        return;
                    }
                    loading = true;
                    status.setLoading('Memuat hasil berikutnya...');
                    var nextPage = currentPage + 1;
                    var url = searchBase + 'search.php?s=' + encodeURIComponent(query) + '&page=' + encodeURIComponent(nextPage);

                    fetch(url)
                        .then(function(resp) {
                            if (!resp.ok) throw new Error('HTTP ' + resp.status);
                            return resp.json();
                        })
                        .then(function(json) {
                            var items = (json && (json.data || json.items)) || [];
                            if (json && (json.totalPages || json.total_pages)) {
                                var tp = Number(json.totalPages || json.total_pages);
                                if (!isNaN(tp) && tp > totalPages) totalPages = tp;
                            }
                            var frag = document.createDocumentFragment();
                            var addedCount = 0;
                            for (var k = 0; k < items.length; k++) {
                                var card = buildSearchCard(items[k], thumbBase);
                                var a = card.querySelector('a[href]');
                                var key = a ? a.getAttribute('href') : null;
                                if (key && seenSlugs[key]) continue;
                                if (key) seenSlugs[key] = true;
                                if (a) normalizeAnchor(a);
                                frag.appendChild(card);
                                addedCount++;
                            }
                            if (addedCount > 0) resultsEl.appendChild(frag);
                            currentPage = nextPage;
                            loading = false;
                            if (currentPage >= totalPages || addedCount === 0) {
                                done = true;
                                if (observer) observer.disconnect();
                                status.setDone('Semua hasil ditampilkan');
                            } else {
                                status.setIdle();
                                setTimeout(function() {
                                    if (!done && !loading && status.el.getBoundingClientRect().top < window.innerHeight + 500) {
                                        loadNextSearch();
                                    }
                                }, 120);
                            }
                        })
                        .catch(function() {
                            loading = false;
                            status.setError(loadNextSearch);
                        });
                }

                if (window.IntersectionObserver) {
                    observer = new IntersectionObserver(function(entries) {
                        for (var e = 0; e < entries.length; e++) {
                            if (entries[e].isIntersecting) {
                                loadNextSearch();
                                break;
                            }
                        }
                    }, { rootMargin: '500px 0px' });
                    observer.observe(status.el);
                }
            }

            function initInfiniteScroll() {
                if (window.__lk21InfiniteInit) return;

                var resultsEl = document.getElementById('results');
                var searchPagination = document.getElementById('pagination');
                if (resultsEl && searchPagination) {
                    if (searchPagination.querySelector('a[data-page]')) {
                        startSearchInfinite(resultsEl, searchPagination);
                    } else if (!window.__lk21SearchWaitObs && window.MutationObserver) {
                        window.__lk21SearchWaitObs = new MutationObserver(function() {
                            if (searchPagination.querySelector('a[data-page]')) {
                                window.__lk21SearchWaitObs.disconnect();
                                window.__lk21SearchWaitObs = null;
                                startSearchInfinite(resultsEl, searchPagination);
                            }
                        });
                        window.__lk21SearchWaitObs.observe(searchPagination, { childList: true, subtree: true });
                    }
                    return;
                }

                var grid = document.querySelector('.gallery-grid, .movie-list, .grid-archive');
                var pagination = document.querySelector('.pagination-wrapper ul.pagination') || document.querySelector('ul.pagination');
                if (!grid || !pagination || !grid.parentNode) return;

                var nextUrl = findNextPageUrl(document);
                if (!nextUrl) {
                    window.__lk21InfiniteInit = true;
                    return;
                }

                window.__lk21InfiniteInit = true;
                var seenHrefs = {};
                var initialLinks = grid.querySelectorAll('article a[href]');
                for (var i = 0; i < initialLinks.length; i++) {
                    var ih = normalizeSameOriginUrl(initialLinks[i].getAttribute('href'));
                    if (ih) seenHrefs[ih] = true;
                }

                var status = createInfiniteStatus(grid);
                var loading = false;
                var done = false;
                var observer = null;

                function loadNextCatalog() {
                    if (loading || done) return;
                    if (!nextUrl) {
                        done = true;
                        if (observer) observer.disconnect();
                        status.setDone('Semua film ditampilkan');
                        return;
                    }
                    loading = true;
                    status.setLoading('Memuat film berikutnya...');
                    var targetUrl = nextUrl;

                    fetch(targetUrl, { credentials: 'same-origin' })
                        .then(function(resp) {
                            if (!resp.ok) throw new Error('HTTP ' + resp.status);
                            return resp.text();
                        })
                        .then(function(html) {
                            var parser = new DOMParser();
                            var doc = parser.parseFromString(html, 'text/html');
                            var nextGrid = doc.querySelector('.gallery-grid, .movie-list, .grid-archive');
                            var cards = nextGrid ? nextGrid.querySelectorAll('article') : [];
                            var frag = document.createDocumentFragment();
                            var addedCount = 0;

                            for (var c = 0; c < cards.length; c++) {
                                var imported = document.importNode(cards[c], true);
                                var cardLink = imported.querySelector('a[href]');
                                var key = cardLink ? normalizeSameOriginUrl(cardLink.getAttribute('href')) : null;
                                if (key && seenHrefs[key]) continue;
                                if (key) seenHrefs[key] = true;

                                promoteLazyImages(imported);
                                var allLinks = imported.querySelectorAll('a[target="_blank"]');
                                for (var l = 0; l < allLinks.length; l++) {
                                    normalizeAnchor(allLinks[l]);
                                }
                                frag.appendChild(imported);
                                addedCount++;
                            }

                            if (addedCount > 0) grid.appendChild(frag);
                            nextUrl = findNextPageUrl(doc);
                            loading = false;

                            if (!nextUrl || addedCount === 0) {
                                done = true;
                                if (observer) observer.disconnect();
                                status.setDone('Semua film ditampilkan');
                            } else {
                                status.setIdle();
                                setTimeout(function() {
                                    if (!done && !loading && status.el.getBoundingClientRect().top < window.innerHeight + 500) {
                                        loadNextCatalog();
                                    }
                                }, 120);
                            }
                        })
                        .catch(function() {
                            loading = false;
                            status.setError(loadNextCatalog);
                        });
                }

                if (window.IntersectionObserver) {
                    observer = new IntersectionObserver(function(entries) {
                        for (var e = 0; e < entries.length; e++) {
                            if (entries[e].isIntersecting) {
                                loadNextCatalog();
                                break;
                            }
                        }
                    }, { rootMargin: '500px 0px' });
                    observer.observe(status.el);
                }
            }

            if (document.readyState === 'loading') {
                if (!window.__lk21InfDomBound) {
                    window.__lk21InfDomBound = true;
                    document.addEventListener('DOMContentLoaded', initInfiniteScroll);
                }
            } else {
                initInfiniteScroll();
            }

            return 'ok';
        })();
    """.trimIndent()
}
