package com.project.lol.webview.injections

/*
 * Calls from the native UI layer: search, artist data, play and navigation run
 * inside the page, which already holds the login token, and the JSON answer is
 * sent back through AndBridge.nativeResult.
 */

object NativeApi {
    const val CONTENT = """
        (function () {
            if (window.splNative) return;

            window.splNativeNav = function(path){
                try {
                    history.pushState({}, '', path);
                    window.dispatchEvent(new PopStateEvent('popstate', { state: null }));
                } catch(e){ location.href = path; }
            };

            function sleep(ms){ return new Promise(function(r){ setTimeout(r, ms); }); }

            function src(o){
                var a = o && o.sources;
                if (!a || !a.length) return '';
                // Largest cover; the app scales it down when it decodes.
                var best = a.slice().sort(function(x, y){ return (y.width || 0) - (x.width || 0); })[0];
                var url = best.url || a[0].url || '';
                // Album covers: 00004851 = 64 px, 00001e02 = 300 px, 0000b273 = 640 px.
                return url.replace(/ab67616d(00004851|00001e02)/, 'ab67616d0000b273');
            }

            function mapRelease(r){
                if (!r) return null;
                var id = r.id || String(r.uri || '').split(':').pop();
                if (!id) return null;
                return {
                    id: id, uri: r.uri || ('spotify:album:' + id), name: r.name || '',
                    image: src(r.coverArt), year: String((r.date && r.date.year) || ''),
                    type: String(r.type || 'ALBUM').toLowerCase()
                };
            }

            window.splNativeArtist = async function(uri){
                var id = String(uri).split(':').pop();
                window.__splArtistOv = window.__splArtistOv || {};
                var u = window.__splArtistOv[id];
                if (!u) {
                    try {
                        var ad = await window.splGql('queryArtistOverview', { uri: 'spotify:artist:' + id, locale: navigator.language || 'en', preReleaseV2: false, includeMusicVideoPreviews: false });
                        if (ad && ad.artistUnion) u = window.__splArtistOv[id] = ad.artistUnion;
                    } catch(e) { try { AndBridge.dbg('s', 'artist direct failed, using the page: ' + e.message); } catch(_){} }
                }
                if (!u) {
                    window.splNativeNav('/artist/' + id);
                    for (var n = 0; n < 50 && !window.__splArtistOv[id]; n++) await sleep(300);
                    u = window.__splArtistOv[id];
                }
                if (!u) throw new Error('the web page did not load the artist');
                // The direct query can come back without play counts; the web page's own copy has them.
                var hasPlays = function(x){ return (((x.discography || {}).topTracks || {}).items || []).some(function(i){ return (i.track || i).playcount; }); };
                window.__splNoPlays = window.__splNoPlays || {};
                if (!hasPlays(u) && !window.__splNoPlays[id]) {
                    window.__splNoPlays[id] = 1;
                    var direct = u;
                    delete window.__splArtistOv[id];
                    window.splNativeNav('/artist/' + id);
                    for (var w = 0; w < 40 && !window.__splArtistOv[id]; w++) await sleep(300);
                    u = window.__splArtistOv[id] || direct;
                    window.__splArtistOv[id] = u;
                }
                var d = u.discography || {};
                var top = ((d.topTracks && d.topTracks.items) || []).map(function(x){
                    var t = x.track || x;
                    var al = t.albumOfTrack || {};
                    return {
                        uri: t.uri, name: t.name, album: al.name || '', image: src(al.coverArt),
                        duration: (t.duration && t.duration.totalMilliseconds) || 0,
                        plays: String(t.playcount || (window.__splPlays || {})[String(t.uri).split(':').pop()] || '')
                    };
                }).filter(function(t){ return t.uri; });
                var rel = [];
                var add = function(r){ var m = mapRelease(r); if (m && !rel.some(function(q){ return q.id === m.id; })) rel.push(m); };
                ((d.popularReleasesAlbums && d.popularReleasesAlbums.items) || []).forEach(add);
                ['albums', 'singles', 'compilations'].forEach(function(k){
                    ((d[k] && d[k].items) || []).forEach(function(g){
                        ((g.releases && g.releases.items) || [g]).forEach(add);
                    });
                });
                var vis = u.visuals || {};
                var hdr = (vis.headerImage && vis.headerImage.data) || vis.headerImage || null;
                var errs = [];
                if (!top.length) errs.push('no top tracks (keys: ' + Object.keys(d).join(',') + ')');
                return {
                    name: (u.profile && u.profile.name) || '',
                    image: src(hdr) || src(vis.avatarImage),
                    followers: (u.stats && u.stats.followers) || 0,
                    monthly: (u.stats && u.stats.monthlyListeners) || 0,
                    tracks: top, albums: rel, errors: errs,
                    bio: textOf(u.profile && u.profile.biography && u.profile.biography.text),
                    playlists: artistPlaylists(u),
                    gallery: ((vis.gallery && vis.gallery.items) || []).map(function(g){ return src(g); }).filter(Boolean)
                };
            };

            /* Playlists shown on an artist page: by the artist, featuring them, and where fans found them. */
            function artistPlaylists(u){
                var rc = u.relatedContent || {}, p = u.profile || {}, out = [], seen = {};
                [p.playlistsV2, rc.featuringV2, rc.discoveredOnV2].forEach(function(g){
                    ((g && g.items) || []).forEach(function(x){
                        var d = x.data || x;
                        if (!d || !d.uri || seen[d.uri] || d.uri.indexOf(':playlist:') === -1) return;
                        seen[d.uri] = 1;
                        out.push({ uri: d.uri, name: d.name || '', image: src(d.images && d.images.items && d.images.items[0]) });
                    });
                });
                if (!out.length) try { AndBridge.dbg('s', 'artist playlists none; related keys: ' + Object.keys(rc).join(',')); } catch(_){}
                return out;
            }

            function textOf(v){ return String(v || '').replace(/<[^>]*>/g, '').replace(/&amp;/g, '&').replace(/&#x27;|&#39;/g, "'").replace(/&quot;/g, '"').trim(); }

            function homeItem(it){
                var c = (it && it.content) || it || {};
                var d = c.data || c;
                var uri = (it && it.uri) || d.uri || c.uri || '';
                var kind = String(d.__typename || c.__typename || '').replace(/ResponseWrapper$/, '');
                var pre = d.preReleaseContent;
                if (pre) {
                    if (!uri) return null;
                    var pa = ((pre.artists && pre.artists.items) || []).map(function(a){ var x = a.data || a; return x.profile && x.profile.name; }).filter(Boolean).join(', ');
                    return { uri: uri, name: pre.name || '', image: src(pre.coverArt), subtitle: pa, kind: 'prerelease' };
                }
                var name = d.name || (d.profile && d.profile.name) || '';
                if (!uri || !name) return null;
                var image = src(d.coverArt) || src(d.images && d.images.items && d.images.items[0]) ||
                    src(d.visuals && d.visuals.avatarImage) || src(d.podcastV2 && d.podcastV2.data && d.podcastV2.data.coverArt);
                var sub = '';
                if (d.artists && d.artists.items) sub = d.artists.items.map(function(a){ return a.profile && a.profile.name; }).filter(Boolean).join(', ');
                else if (d.ownerV2 && d.ownerV2.data) sub = d.ownerV2.data.name || '';
                else if (d.publisher) sub = d.publisher.name || '';
                if (!sub && d.description) sub = textOf(d.description);
                return { uri: uri, name: name, image: image, subtitle: sub, kind: kind.toLowerCase() };
            }

            function parseHome(h){
                var sections = (h && h.sectionContainer && h.sectionContainer.sections && h.sectionContainer.sections.items) || [];
                var out = [];
                sections.forEach(function(sec){
                    var sd = sec.data || {};
                    var items = ((sec.sectionItems && sec.sectionItems.items) || []).map(homeItem).filter(Boolean);
                    if (!items.length) return;
                    var t = sd.title || {};
                    out.push({
                        title: textOf(t.transformedLabel || t.text || ''),
                        style: /short/i.test(sd.__typename || '') ? 'grid' : 'row',
                        items: items
                    });
                });
                try{ AndBridge.dbg('i', 'home sections: ' + sections.map(function(sec){ return ((sec.data && sec.data.__typename) || '?') + ':' + (((sec.sectionItems && sec.sectionItems.items) || []).length); }).join(', ')); }catch(_){}
                return { greeting: textOf(h && h.greeting && (h.greeting.transformedLabel || h.greeting.text)), sections: out };
            }

            /* Home comes from the web player's own home query, captured in FetchOverride.
               If none was captured yet (or a refresh is asked), the page is sent home so it fetches one. */
            /* Query ids for any GraphQL operation, read from the web player's own JS bundles
               (they carry entries like "home","query","<sha256>"). Learned once per id,
               remembered in localStorage, so any screen can ask for its data directly. */
            var bundleText = null;
            async function bundles(){
                if (bundleText) return bundleText;
                var urls = performance.getEntriesByType('resource').map(function(e){ return e.name; })
                    .concat(Array.prototype.map.call(document.scripts, function(s){ return s.src; }))
                    .filter(function(u){ return u && /spotifycdn\.com\/cdn\/build\/web-player\/.*\.js(\?|$)/.test(u); });
                urls = urls.filter(function(u, i){ return urls.indexOf(u) === i; });
                var texts = await Promise.all(urls.map(function(u){ return window.oriFetch(u).then(function(r){ return r.text(); }).catch(function(){ return ''; }); }));
                bundleText = texts.join('\n');
                try { AndBridge.dbg('s', 'gql bundles read: ' + urls.length + ' files, ' + bundleText.length + ' chars'); } catch(e){}
                return bundleText;
            }
            /* All query ids the bundles hold for an operation (a bundle may carry more than one version). */
            async function hashesFor(op){
                var out = [];
                var known = window.getGqlHash ? window.getGqlHash(op, null) : (window.splOpHashes || {})[op];
                if (known) out.push(known);
                var txt = await bundles();
                var re = new RegExp('"' + op + '"\\s*,\\s*"(?:query|mutation)"\\s*,\\s*"([0-9a-f]{64})"', 'g'), m;
                while ((m = re.exec(txt))) if (out.indexOf(m[1]) === -1) out.push(m[1]);
                return out;
            }
            function post(op, hash, variables){
                return window.oriFetch('https://api-partner.spotify.com/pathfinder/v2/query', {
                    method: 'POST',
                    headers: { 'Authorization': window.spotAuthToken, 'Client-Token': window.spotCliToken || '', 'Content-Type': 'application/json;charset=UTF-8', 'App-Platform': 'WebPlayer' },
                    body: JSON.stringify({ variables: variables, operationName: op, extensions: { persistedQuery: { version: 1, sha256Hash: hash } } })
                }).then(function(r){ return r.text().then(function(t){ var j = null; try { j = JSON.parse(t); } catch(e){} return { status: r.status, text: t, json: j }; }); });
            }
            /* Runs a GraphQL operation itself and publishes the answer on the bus. Each known
               query id is tried; when the server names a missing or unexpected variable, the
               variables are fixed and the call is repeated. */
            window.splGql = async function(op, variables){
                await window.ensureAuthToken();
                if (!window.spotAuthToken) throw new Error('not signed in');
                // The saved query id is tried alone first; the 7 MB bundle scan only runs when it is missing or rejected.
                var known = window.getGqlHash ? window.getGqlHash(op, null) : (window.splOpHashes || {})[op];
                var hashes = known ? [known] : await hashesFor(op);
                if (!hashes.length) throw new Error('no query id for ' + op);
                var scanned = !known;
                var last = '', lastMsg = '';
                for (var h = 0; h < hashes.length; h++) {
                    var vars = Object.assign({}, variables || {});
                    for (var attempt = 0; attempt < 4; attempt++) {
                        var r = await post(op, hashes[h], vars);
                        if (r.json && r.json.data) {
                            window.splOpHashes[op] = hashes[h];
                            try { localStorage.setItem('sp_hash_' + op, hashes[h]); } catch(e){}
                            window.splGqlPublish(op, r.json);
                            return r.json.data;
                        }
                        last = 'http ' + r.status + ' ' + String(r.text || '').slice(0, 300);
                        try { AndBridge.dbg('s', 'gql ' + op + ' #' + h + ' vars=' + JSON.stringify(vars) + ' -> ' + last); } catch(e){}
                        var msg = (r.json && r.json.errors && r.json.errors[0] && r.json.errors[0].message) || r.text || '';
                        lastMsg = msg;
                        var miss = /missing variable [`'"]?\$?([A-Za-z_]+)[`'"]?(?:.*?type [`'"]?([A-Za-z_]+))?/i.exec(msg) ||
                                   /[Vv]ariable [`'"]?\$?([A-Za-z_]+)[`'"]?[^.]*(?:not provided|required|was not)/.exec(msg);
                        var extra = /[Vv]ariable [`'"]?\$?([A-Za-z_]+)[`'"]?[^.]*(not (defined|used|declared)|unknown|unexpected)/.exec(msg);
                        var bad = /invalid variable [`'"]?\$?([A-Za-z_]+)[`'"]?.*?type [`'"]?([A-Za-z_]+)/i.exec(msg);
                        if (miss && !(miss[1] in vars)) { vars[miss[1]] = await defaultFor(miss[1], miss[2] || ''); continue; }
                        if (bad && !vars['__tried_' + bad[1]]) { vars['__tried_' + bad[1]] = 1; vars[bad[1]] = await defaultFor(bad[1], bad[2], true); delete vars['__tried_' + bad[1]]; continue; }
                        if (extra && (extra[1] in vars)) { delete vars[extra[1]]; continue; }
                        break;
                    }
                }
                try { localStorage.removeItem('sp_hash_' + op); } catch(e){}
                delete window.splOpHashes[op];
                if (!scanned) return window.splGql(op, variables);
                var err = new Error(op + ' failed: ' + String(lastMsg || last).slice(0, 200));
                err.gqlMessage = lastMsg;
                throw err;
            };
            /* A value for a variable the server says is missing. Enum-like values are read from
               the web player's bundles, where the page passes them (e.g. name:"SOME_VALUE"). */
            async function defaultFor(name, type, wasInvalid){
                if (/limit/i.test(name)) return 10;
                if (/offset/i.test(name)) return 0;
                if (/locale/i.test(name)) return navigator.language || 'en';
                if (/time.?zone/i.test(name)) { try { return Intl.DateTimeFormat().resolvedOptions().timeZone; } catch(e){ return 'UTC'; } }
                if (/^Boolean/.test(type) || /^(include|is|enable)/i.test(name)) return false;
                if (/^(Int|Float)/.test(type)) return 0;
                if (type && !/^(String|ID)/.test(type)) {
                    /* Enum: its values are UPPER_SNAKE strings in the bundles that share a word
                       with the type name (HomeEndUserIntegration -> INTEGRATION_*); the web
                       player's own value is preferred. */
                    var txt = await bundles();
                    var words = type.replace(/([a-z])([A-Z])/g, '$1 $2').toUpperCase().split(' ').filter(function(w){ return w.length > 3; });
                    var re = /"([A-Z][A-Z0-9]*(?:_[A-Z0-9]+)+)"/g, m, seen = {};
                    while ((m = re.exec(txt))) { var v = m[1]; if (!seen[v] && words.some(function(w){ return v.indexOf(w + '_') === 0; })) seen[v] = 1; }
                    var vals = Object.keys(seen);
                    var pick = vals.filter(function(v){ return /WEB_PLAYER$/.test(v); })[0] || vals.filter(function(v){ return /WEB/.test(v); })[0] || vals[0];
                    try { AndBridge.dbg('s', 'gql var ' + name + ' (' + type + ') -> ' + (pick || 'none') + ' of ' + vals.length + ' values'); } catch(e){}
                    if (pick) return pick;
                }
                return '';
            }

            function firstArtist(a){ var x = a && a.items && a.items[0]; x = x && (x.data || x); return (x && x.uri) || ''; }
            function artistsOf(a){ return ((a && a.items) || []).map(function(x){ var y = x.data || x; return (y.profile && y.profile.name) || y.name; }).filter(Boolean).join(', '); }
            function ms(v){ return (v && (v.totalMilliseconds || v.totalMilliSeconds)) || 0; }
            /* Album or playlist page: header plus every track, from the same queries the web player uses. */
            window.splNativeCollection = async function(arg){
                var uri = typeof arg === 'string' ? arg : arg.uri;
                var start = (arg && arg.offset) || 0;
                var loc = navigator.language || 'en';
                if (uri.indexOf(':album:') !== -1) {
                    var ad = await window.splGql('getAlbum', { uri: uri, locale: loc, offset: 0, limit: 300 });
                    var al = ad.albumUnion || {};
                    var cover = src(al.coverArt);
                    var tl = (al.tracksV2 && al.tracksV2.items) || (al.tracks && al.tracks.items) || [];
                    return {
                        uri: uri, kind: 'album', name: al.name || '', image: cover, artistUri: firstArtist(al.artists),
                        subtitle: artistsOf(al.artists) + (al.date && al.date.isoString ? ' · ' + al.date.isoString.slice(0, 4) : ''),
                        tracks: tl.map(function(x){ var t = x.track || x; return { uri: t.uri, name: t.name, artist: artistsOf(t.artists), artistUri: firstArtist(t.artists), image: cover, duration: ms(t.duration) }; }).filter(function(t){ return t.uri; })
                    };
                }
                // One page of 100 per call; the screen asks for the next page while scrolling.
                var out = [], meta = null, total = 0;
                for (var off = start; off < start + 100; off += 100) {
                    var pd = await window.splGql('fetchPlaylist', { uri: uri, offset: off, limit: 100, enableWatchFeedEntrypoint: false, includeEpisodeContentRatingsV2: false });
                    var pl = pd.playlistV2 || {};
                    if (!meta) meta = pl;
                    var items = (pl.content && pl.content.items) || [];
                    items.forEach(function(it){
                        var t = (it.itemV2 && it.itemV2.data) || {};
                        if (!t.uri) return;
                        out.push({ uri: t.uri, name: t.name || '', artistUri: firstArtist(t.artists), artist: artistsOf(t.artists) || (t.podcastV2 && t.podcastV2.data && t.podcastV2.data.name) || '',
                            image: src(t.albumOfTrack && t.albumOfTrack.coverArt) || src(t.coverArt), duration: ms(t.trackDuration || t.duration) });
                    });
                    total = (pl.content && pl.content.totalCount) || 0;
                }
                meta = meta || {};
                return {
                    uri: uri, kind: 'playlist', name: meta.name || '', image: src(meta.images && meta.images.items && meta.images.items[0]),
                    subtitle: textOf((meta.ownerV2 && meta.ownerV2.data && meta.ownerV2.data.name) || '') + (meta.description ? ' · ' + textOf(meta.description) : ''),
                    tracks: out, offset: start, total: total
                };
            };
            /* Track page: title, artists, album, cover. */
            window.splNativeTrackInfo = async function(uri){
                var td;
                try {
                    td = await Promise.race([
                        window.splGql('getTrack', { uri: uri }),
                        sleep(8000).then(function(){ throw new Error('getTrack timed out'); })
                    ]);
                } catch(e) {
                    // Fallback: the track metadata endpoint the downloader already uses.
                    try { AndBridge.dbg('s', 'track page via metadata: ' + e.message); } catch(_){}
                    var m = await trackInfo(String(uri).split(':').pop());
                    return { uri: uri, name: m.name || '', image: m.image || '', album: '', albumUri: '', year: '',
                        artists: m.artist ? [{ name: m.artist, uri: '' }] : [], duration: 0, plays: '' };
                }
                var t = td.trackUnion || td.track || {};
                var al = t.albumOfTrack || {};
                var arts = [];
                [t.firstArtist, t.otherArtists, t.artists].forEach(function(g){
                    ((g && g.items) || []).forEach(function(a){
                        var x = a.data || a;
                        var n = (x.profile && x.profile.name) || x.name;
                        if (x.uri && n && !arts.some(function(q){ return q.uri === x.uri; })) arts.push({ name: n, uri: x.uri });
                    });
                });
                return {
                    uri: uri, name: t.name || '', image: src(al.coverArt), album: al.name || '', albumUri: al.uri || '',
                    year: (al.date && al.date.year) || (al.date && al.date.isoString && al.date.isoString.slice(0, 4)) || '',
                    artists: arts, duration: ms(t.duration) || ms(t.trackDuration), plays: String(t.playcount || '')
                };
            };
            /* The user's library, every kind, with pre-saves. */
            window.splNativeLibrary = async function(){
                await window.ensureAuthToken();
                var raw = await window.fetchAllLibrary();
                var out = [];
                raw.forEach(function(e){
                    var it = e.item || e, d = it.data || it;
                    var tn = String(d.__typename || '');
                    var uri = d.uri || d._uri || it._uri || '';
                    if (!uri) return;
                    var pre = d.preReleaseContent;
                    var kind = pre ? 'prerelease' : /Playlist/.test(tn) || uri.indexOf(':playlist:') !== -1 || uri.indexOf(':collection') !== -1 ? 'playlist'
                        : /Album/.test(tn) || uri.indexOf(':album:') !== -1 ? 'album'
                        : /Artist/.test(tn) || uri.indexOf(':artist:') !== -1 ? 'artist'
                        : /Podcast|Show/.test(tn) || uri.indexOf(':show:') !== -1 ? 'podcast' : '';
                    if (!kind) return;
                    var name = (pre && pre.name) || d.name || (d.profile && d.profile.name) || '';
                    if (uri.indexOf(':collection') !== -1 && !name) name = 'Liked Songs';
                    var image = src(pre && pre.coverArt) || src(d.images && d.images.items && d.images.items[0]) || src(d.coverArt) || src(d.visuals && d.visuals.avatarImage);
                    if (uri.indexOf(':collection') !== -1 && !image) image = 'https://misc.scdn.co/liked-songs/liked-songs-640.png';
                    var sub = artistsOf(pre ? pre.artists : d.artists) || (d.ownerV2 && d.ownerV2.data && d.ownerV2.data.name) || (d.publisher && d.publisher.name) || '';
                    out.push({ uri: uri, name: name || 'Unknown', image: image, subtitle: sub, kind: kind });
                });
                return { items: out };
            };
            /* Saved / followed state for any entity (artists are followed through the library). */
            /* Playlists: Spotify's library query and the v1 web api both refuse them, so the web
               player's own "Add to Your Library" button on the playlist page does the work. */
            async function libraryHas(uri, fresh){
                var c = window.__splLibUris;
                if (!c || fresh || Date.now() - c.at > 60000) {
                    var lib = await window.splNativeLibrary();
                    c = window.__splLibUris = { at: Date.now(), set: {} };
                    ((lib && lib.items) || []).forEach(function(i){ c.set[i.uri] = 1; });
                }
                return !!c.set[uri];
            }
            function libraryButton(){
                var bs = document.querySelectorAll('main button[aria-label], [data-testid="action-bar-row"] button[aria-label]');
                for (var i = 0; i < bs.length; i++) {
                    if (/library/i.test(bs[i].getAttribute('aria-label') || '') && !/^(your library|collapse|expand)/i.test(bs[i].getAttribute('aria-label'))) return bs[i];
                }
                return null;
            }
            async function pageToggle(uri, on){
                var id = uri.split(':')[2];
                if (location.pathname.indexOf('/playlist/' + id) !== 0) window.splNativeNav('/playlist/' + id);
                var b = null;
                for (var i = 0; i < 40 && !(b = libraryButton()); i++) await sleep(400);
                if (!b) throw new Error('the web page has no save button for this playlist');
                var isSaved = function(x){ return /remove|saved/i.test(x.getAttribute('aria-label') || ''); };
                try { AndBridge.dbg('i', 'playlist button: ' + b.getAttribute('aria-label')); } catch(e){}
                if (isSaved(b) !== on) {
                    b.click();
                    for (var j = 0; j < 15; j++) { await sleep(300); b = libraryButton() || b; if (isSaved(b) === on) break; }
                }
                if (isSaved(b) !== on) throw new Error('Spotify did not ' + (on ? 'save' : 'remove') + ' the playlist');
                window.__splLibUris = null;
            }
            async function lookupSaved(uri){
                if (uri.indexOf(':playlist:') !== -1) return libraryHas(uri, false);
                var d = await window.splGql('areEntitiesInLibrary', { uris: [uri] });
                var l = d && d.lookup && d.lookup[0];
                try { AndBridge.dbg('i', 'saved? ' + uri + ' -> ' + JSON.stringify(l)); } catch(e){}
                return !!(l && l.data && (l.data.saved || l.data.isSaved || l.data.inLibrary));
            }
            window.splNativeSaved = async function(uri){
                return { saved: await lookupSaved(uri) };
            };
            window.splNativeSetSaved = async function(arg){
                var on = !!arg.on, uri = arg.uri;
                if (uri.indexOf(':playlist:') !== -1) { await pageToggle(uri, on); return { saved: on }; }
                var res = await window.splGql(on ? 'addToLibrary' : 'removeFromLibrary', { libraryItemUris: [uri] });
                try { AndBridge.dbg('i', (on ? 'save ' : 'unsave ') + uri + ' -> ' + JSON.stringify(res).slice(0, 300)); } catch(e){}
                // Check what the server really stored, so a silent no-op is reported instead of ignored.
                var now = await lookupSaved(uri);
                if (now !== on) throw new Error('Spotify did not ' + (on ? 'save' : 'remove') + ' it');
                return { saved: now };
            };
            window.splNativePresave = async function(uri){
                await window.splGql('addToLibrary', { libraryItemUris: [uri] });
                return { ok: true };
            };

            window.splNativeHome = async function(refresh){
                if (window.__splHome && !refresh) return parseHome(window.__splHome);
                var tz = 'UTC'; try { tz = Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC'; } catch(e){}
                var spt = ''; try { spt = (document.cookie.match(/(?:^|; )sp_t=([^;]+)/) || [])[1] || ''; } catch(e){}
                try {
                    await window.splGql('home', { timeZone: tz, sp_t: spt, facet: '', sectionItemsLimit: 10, homeEndUserIntegration: 'INTEGRATION_WEB_PLAYER', includeHomeChapterVideoCards: false, includeEpisodeContentRatingsV2: false });
                } catch(e) {
                    try { AndBridge.dbg('s', 'home request failed: ' + e.message); } catch(_){}
                    if (!window.__splHome) throw e;
                }
                if (!window.__splHome) throw new Error('home answer had no sections');
                return parseHome(window.__splHome);
            };

            /* Opens the album/playlist in the (hidden) web page and runs the same collection
               download the page's own download button runs, once the tracklist is on screen. */
            window.splNativeDownloadCollection = async function(path){
                window.splNativeNav(path);
                for (var n = 0; n < 50; n++) {
                    await sleep(300);
                    if (location.pathname.indexOf(path) !== -1 && typeof window.splColDownloadNow === 'function' &&
                        document.querySelector('[data-testid="track-list"],[role=grid]') &&
                        document.querySelector('a[data-testid="internal-track-link"]')) {
                        await sleep(600);
                        window.splColDownloadNow();
                        return { ok: true };
                    }
                }
                throw new Error('the tracklist did not load');
            };

            var B62 = '0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ';
            function gidOf(id){
                var n = 0n;
                for (var k = 0; k < id.length; k++) n = n * 62n + BigInt(B62.indexOf(id[k]));
                return n.toString(16).padStart(32, '0');
            }

            async function trackInfo(id){
                var m = window.__splTrackMeta && window.__splTrackMeta[id];
                if (m && m.name) return { name: m.name, artist: m.artist || '', image: m.cover || '' };
                window.__splInfo = window.__splInfo || {};
                if (window.__splInfo[id]) return window.__splInfo[id];
                try {
                    var f = window.mngFetch || window.oriFetch || window.fetch;
                    var r = await f('https://spclient.wg.spotify.com/metadata/4/track/' + gidOf(id) + '?market=from_token', {
                        headers: { 'Authorization': window.spotAuthToken, 'Client-Token': window.spotCliToken, 'Accept': 'application/json' }
                    });
                    if (!r.ok) { try{ AndBridge.dbg('w', 'queue meta http ' + r.status + ' ' + id); }catch(_){} return { name: '', artist: '', image: '' }; }
                    var j = await r.json();
                    var cg = j.album && j.album.cover_group && j.album.cover_group.image;
                    var res = {
                        name: j.name || '',
                        artist: (j.artist || []).map(function(a){ return a.name; }).join(', '),
                        image: (cg && cg.length) ? 'https://i.scdn.co/image/' + cg[0].file_id : ''
                    };
                    if (res.name) window.__splInfo[id] = res;
                    return res;
                } catch(e){ try{ AndBridge.dbg('w', 'queue meta failed ' + id + ' ' + (e && e.message || e)); }catch(_){} return { name: '', artist: '', image: '' }; }
            }

            window.splNativeQueue = async function(){
                await window.ensureAuthToken();
                var sm = window.__splSM;
                if (!sm || !sm.tracks) throw new Error('no queue data yet, play or skip a track first');
                var cur = 'spotify:track:' + (window.splTrackId || '');
                var uris = [];
                sm.tracks.forEach(function(t){
                    var u = t && t.metadata && t.metadata.uri;
                    if (u && u.indexOf('spotify:track:') === 0) uris.push(u);
                });
                var ctx = window.__splCtxUri || null;
                (function scan(o, d){
                    if (ctx || !o || d > 6) return;
                    if (typeof o === 'string') { if (/^spotify:(playlist|album):[A-Za-z0-9]{22}$/.test(o)) ctx = o; return; }
                    if (typeof o === 'object') for (var k in o) scan(o[k], d + 1);
                })(sm, 0);
                var qc = window.__splQCtx;
                var qcHit = false;
                if (ctx && qc && qc.ctx === ctx && Date.now() - qc.at < 600000 && qc.uris.indexOf(cur) !== -1) { uris = qc.uris; qcHit = true; }
                if (ctx && !qcHit) {
                    try {
                        var f = window.mngFetch || window.oriFetch || window.fetch;
                        var hdr = { headers: { 'Authorization': window.spotAuthToken, 'Client-Token': window.spotCliToken } };
                        var full = [];
                        var url = 'https://spclient.wg.spotify.com/context-resolve/v1/' + ctx;
                        var seen = {};
                        var ctxMeta = 0;
                        for (var pg = 0; pg < 40 && url && !seen[url]; pg++) {
                            seen[url] = 1;
                            var r = await f(url, hdr);
                            try{ AndBridge.dbg('i', 'queue page ' + pg + ' status ' + r.status + ' ' + url.slice(0, 120)); }catch(_){}
                            if (!r.ok) break;
                            var cj = await r.json();
                            var nx = null;
                            (function walk(o, d){
                                if (!o || d > 8) return;
                                if (Array.isArray(o)) { o.forEach(function(x){ walk(x, d + 1); }); return; }
                                if (typeof o === 'object') {
                                    if (typeof o.uri === 'string' && o.uri.indexOf('spotify:track:') === 0) {
                                        full.push(o.uri);
                                        var md = o.metadata;
                                        if (md && md.title) {
                                            var im = md.image_url || md.image_large_url || '';
                                            if (im.indexOf('spotify:image:') === 0) im = 'https://i.scdn.co/image/' + im.slice(14);
                                            window.__splInfo = window.__splInfo || {};
                                            window.__splInfo[o.uri.split(':').pop()] = { name: md.title, artist: md.artist_name || '', image: im };
                                            ctxMeta++;
                                        }
                                        return;
                                    }
                                    if (typeof o.next_page_url === 'string' && o.next_page_url) nx = o.next_page_url;
                                    for (var k in o) walk(o[k], d + 1);
                                }
                            })(cj.pages || cj, 0);
                            if (pg === 0) { try{ AndBridge.dbg('i', 'queue first page keys ' + Object.keys(cj).join(',') + ' next=' + nx); }catch(_){} }
                            url = nx ? (nx.indexOf('hm://') === 0 ? 'https://spclient.wg.spotify.com/' + nx.slice(5) : nx) : null;
                        }
                        try{ AndBridge.dbg('i', 'queue ctx tracks ' + full.length + ' with metadata ' + ctxMeta); }catch(_){}
                        if (full.length > uris.length) uris = full;
                    } catch(e){ try{ AndBridge.dbg('e', 'queue ctx failed ' + (e && e.message || e)); }catch(_){} }
                }
                if (ctx && !qcHit && ctx.indexOf('spotify:playlist:') === 0) {
                    try {
                        var pl = [];
                        for (var off = 0; off < 600; off += 100) {
                            var pr = await (window.mngFetch || window.oriFetch || window.fetch)('https://api-partner.spotify.com/pathfinder/v2/query', {
                                method: 'POST',
                                headers: {
                                    'Authorization': window.spotAuthToken,
                                    'Client-Token': window.spotCliToken,
                                    'Content-Type': 'application/json;charset=UTF-8',
                                    'app-platform': 'WebPlayer',
                                    'spotify-app-version': '1.2.40.0'
                                },
                                body: JSON.stringify({
                                    variables: { uri: ctx, offset: off, limit: 100, enableWatchFeedEntrypoint: false },
                                    operationName: 'fetchPlaylist',
                                    extensions: { persistedQuery: { version: 1, sha256Hash: window.getGqlHash('fetchPlaylist', '346811f856fb0b7e4f6c59f8ebea78dd081c6e2fb01b77c954b26259d5fc6763') } }
                                })
                            });
                            if (!pr.ok) { try{ AndBridge.dbg('i', 'queue gql playlist status ' + pr.status); }catch(_){} break; }
                            var pj = await pr.json();
                            var po = pj.data && (pj.data.playlistV2 || pj.data.playlist);
                            var its = (po && po.content && po.content.items) || [];
                            its.forEach(function(el){
                                var d = (el.itemV2 && el.itemV2.data) || {};
                                var u = d.uri || '';
                                if (u.indexOf('spotify:track:') === 0) pl.push(u);
                            });
                            if (its.length < 100) break;
                        }
                        try{ AndBridge.dbg('i', 'queue gql playlist tracks ' + pl.length); }catch(_){}
                        if (pl.indexOf(cur) !== -1 && pl.length > uris.length) uris = pl;
                    } catch(e){ try{ AndBridge.dbg('e', 'queue gql playlist failed ' + (e && e.message || e)); }catch(_){} }
                }
                if (ctx && !qcHit && uris.indexOf(cur) !== -1 && uris.length > 8) window.__splQCtx = { ctx: ctx, uris: uris, at: Date.now() };
                function after(list){
                    var at = [];
                    list.forEach(function(u, i){ if (u === cur) at.push(i); });
                    if (!at.length) return list.slice();
                    var k = at[0];
                    if (at.length > 1) {
                        var nxs = (window.__splNext && window.__splNext.uris) || [];
                        var best = -1;
                        at.forEach(function(i){
                            var m = 0;
                            while (m < 3 && m < nxs.length && list[i + 1 + m] === nxs[m]) m++;
                            if (m > best) { best = m; k = i; }
                        });
                    }
                    return list.slice(k + 1);
                }
                var rows = [];
                document.querySelectorAll('div[data-testid="tracklist-row"] a[href*="/track/"]').forEach(function(a){
                    var m = (a.getAttribute('href') || '').match(/\/track\/([A-Za-z0-9]{22})/);
                    if (m) rows.push('spotify:track:' + m[1]);
                });
                var nx = window.__splNext;
                var nxl = [];
                if (nx && nx.uris && (!ctx || !nx.ctx || nx.ctx === ctx)) {
                    for (var ni = 0; ni < nx.uris.length; ni++) {
                        if (nx.uris[ni] === cur) break;
                        nxl.push(nx.uris[ni]);
                    }
                }
                var cands = [after(uris), rows.indexOf(cur) !== -1 ? after(rows) : [], nxl];
                try{ AndBridge.dbg('i', 'queue sources ctx/sm ' + cands[0].length + ' dom ' + cands[1].length + ' state ' + cands[2].length); }catch(_){}
                var next = (cands[1].length > cands[0].length ? cands[1] : cands[0]);
                if (!next.length) next = cands[2];
                next = next.slice(0, 100);
                var out = new Array(next.length);
                var idx = 0;
                async function worker(){
                    while (idx < next.length) {
                        var k = idx++;
                        var info = await trackInfo(next[k].split(':').pop());
                        out[k] = { uri: next[k], name: info.name, artist: info.artist, image: info.image };
                    }
                }
                await Promise.all([worker(), worker(), worker(), worker(), worker()]);
                var good = out.filter(function(t){ return t && t.name; });
                try{ AndBridge.dbg('i', 'queue resolved ' + good.length + ' of ' + next.length); }catch(_){}
                return { items: good };
            };

            /* One entry per Material UI call: op -> function(arg) returning a value or a promise. */
            var OPS = {
                search: function(q){ return window.ensureAuthToken().then(function(){ return window.searchMediaItems(q); }); },
                artist: function(uri){ return window.splNativeArtist(uri); },
                canvas: function(){ var same = window.__splCanvasFor && window.__splCanvasFor === window.splTrackId; return { url: same ? (window.__splCanvasUrl || '') : '' }; },
                video: function(){ var vi = window.__splVfsInfo ? window.__splVfsInfo() : null; return vi ? { ok: true, cur: vi.cur, dur: vi.dur, paused: vi.paused, fs: vi.fs } : { ok: false }; },
                track: function(){ return { id: (typeof window.splPlayingTrackId === 'function' && window.splPlayingTrackId()) || window.splTrackId || window.__curTrackId || '' }; },
                downloadCollection: function(path){ return window.splNativeDownloadCollection(path); },
                collection: function(a){ return window.splNativeCollection(a); },
                trackInfo: function(uri){ return window.splNativeTrackInfo(uri); },
                library: function(){ return window.splNativeLibrary(); },
                saved: function(uri){ return window.splNativeSaved(uri); },
                setSaved: function(a){ return window.splNativeSetSaved(a); },
                presave: function(uri){ return window.splNativePresave(uri); },
                home: function(refresh){ return window.splNativeHome(!!refresh); },
                queue: function(){ return window.splNativeQueue(); }
            };
            function userButton(){ return document.querySelector('[data-testid="user-widget-link"]'); }
            OPS.profile = async function(){
                for (var i = 0; i < 40 && !userButton(); i++) await sleep(500);
                var b = userButton();
                if (!b) throw new Error('no user button');
                var img = b.querySelector('img') || (b.parentElement && b.parentElement.querySelector('img'));
                return { name: b.getAttribute('aria-label') || (b.textContent || '').trim(), image: (img && img.src) || '' };
            };
            window.splOpenUserMenu = function(){
                var b = userButton();
                if (b) b.click(); else try { AndBridge.dbg('w', 'user menu: button not found'); } catch(e){}
            };
            window.splNative = function(reqId, op, argStr){
                var arg = null;
                try { arg = JSON.parse(argStr); } catch(e){ arg = argStr; }
                var done = function(v){ try { AndBridge.nativeResult(reqId, JSON.stringify(v)); } catch(e){} };
                var fail = function(e){ done({ error: String((e && e.message) || e) }); };
                var fn = OPS[op];
                if (!fn) return fail('unknown op ' + op);
                try { Promise.resolve(fn(arg)).then(done, fail); } catch(e){ fail(e); }
            };
            try { AndBridge.nativeReady(); } catch(e){}
        })();
    """
}
