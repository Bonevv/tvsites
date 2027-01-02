// Плеърът на сайта за канал: казва на приложението дали картината върви, пуска звука и разпъва плеъра на цял екран.
// Потокът не се пипа: страницата си го взима сама, както в браузъра на компютъра.
(function () {
    if (window.__tvsitesLive) return;
    window.__tvsitesLive = true;
    var PREFIX = 'TVSITES_LIVE:', id = 'f' + Math.random().toString(36).slice(2), root = window === window.top;
    var state = '', still = 0, lastTime = -1, lastVideo = null, beat = 0, sound = false, full = false;

    function send(value) { value.frame = id; try { console.log(PREFIX + JSON.stringify(value)); } catch (e) {} }

    // Документите, до които този скрипт има достъп и в които няма друг такъв.
    function documents() {
        var all = [document];
        for (var i = 0; i < all.length && i < 12; i++) {
            var frames = all[i].querySelectorAll('iframe');
            for (var j = 0; j < frames.length; j++) try {
                var inner = frames[j].contentWindow;
                if (!inner.__tvsitesLive && inner.document && inner.document.body) all.push(inner.document);
            } catch (e) {}
        }
        return all;
    }
    function area(element) { var r = element.getBoundingClientRect(); return Math.max(0, r.width) * Math.max(0, r.height); }
    function videos() {
        var out = [], docs = documents();
        for (var i = 0; i < docs.length; i++) { var v = docs[i].querySelectorAll('video'); for (var j = 0; j < v.length; j++) out.push(v[j]); }
        return out;
    }
    function mainVideo() {
        var all = videos(), best = null, size = -1;
        for (var i = 0; i < all.length; i++) { var a = area(all[i]); if (a > size) { size = a; best = all[i]; } }
        return best;
    }

    function applySound(video) {
        var all = videos();
        for (var i = 0; i < all.length; i++) try {
            if (!sound || all[i] !== video) { if (!all[i].muted) all[i].muted = true; }
            else if (all[i].muted || all[i].volume < 0.05) { all[i].muted = false; all[i].volume = 1; }
        } catch (e) {}
        if (sound) try { if (typeof window.jwplayer === 'function') { var p = window.jwplayer(); if (p.getMute && p.getMute()) p.setMute(false); } } catch (e) {}
    }

    // Вместо плеър някои страници показват само кратко съобщение: „каналът е премахнат“, „изключи AdBlock“.
    var said = '';
    function message() {
        if (innerWidth < 320 || innerHeight < 170 || document.readyState === 'loading' || !document.body || document.querySelector('iframe,object,embed')) return;
        var words = (document.body.innerText || '').replace(/\s+/g, ' ').trim();
        if (words.length > 3 && words.length < 200 && words !== said) { said = words; send({state: 'text', text: words}); }
    }

    function watch() {
        var video = mainVideo();
        if (!video) { message(); return; }
        var moving = video === lastVideo && !video.paused && !video.ended && video.currentTime > lastTime + 0.1;
        lastVideo = video; lastTime = video.currentTime;
        still = moving ? 0 : still + 1;
        // Едно закъснение от секунда не е спиране.
        var now = video.error ? 'error' : moving ? 'playing' : video.paused ? 'paused' : still < 3 && state === 'playing' ? 'playing' : 'waiting';
        if (now !== state || ++beat >= 3) {
            var size = video.getBoundingClientRect(); beat = 0; state = now;
            send({state: now, width: Math.round(size.width), height: Math.round(size.height), full: full, error: video.error ? video.error.code : 0,
                file: /^https?:/.test(video.currentSrc || '') && !/m3u8|\.mpd/i.test(video.currentSrc)});
        }
        applySound(video);
    }

    // Плеърът заедно с бутоните му: най-голямото видео или рамка и обвивката със същия размер.
    function playerBox() {
        var all = document.querySelectorAll('video,iframe,object,embed'), node = null, size = 0;
        for (var i = 0; i < all.length; i++) { var a = area(all[i]); if (a > size) { size = a; node = all[i]; } }
        if (!node || size < 200 * 110) return null;
        for (var box = node.parentElement; box && box !== document.body && area(box) <= size * 1.35; box = box.parentElement) node = box;
        return node;
    }
    function style(element, values) { for (var k in values) element.style.setProperty(k, values[k], 'important'); }
    function fits(element) { var r = element.getBoundingClientRect(); return r.left <= 1 && r.top <= 1 && r.width >= innerWidth - 2 && r.height >= innerHeight - 2; }
    var shown = null;
    function fit() {
        if (!full) return;
        var node = shown && document.contains(shown) ? shown : playerBox();
        if (!node || fits(node)) return; // плеърът вече е на цялата рамка: останалото е работа на сайта
        shown = node;
        for (var inner = node; inner && inner !== document.body; inner = inner.parentElement) {
            var outer = inner.parentElement; if (!outer) break;
            for (var j = 0; j < outer.children.length; j++) { var other = outer.children[j]; if (other !== inner && !/^(SCRIPT|STYLE|LINK|TEMPLATE)$/.test(other.tagName)) style(other, {display: 'none'}); }
            style(outer, {transform: 'none', filter: 'none', perspective: 'none', contain: 'none', 'clip-path': 'none', 'will-change': 'auto', overflow: 'visible', margin: '0', padding: '0', opacity: '1'});
        }
        style(document.documentElement, {overflow: 'hidden', background: '#000'});
        style(document.body, {overflow: 'hidden', background: '#000'});
        style(node, {position: 'fixed', left: '0', top: '0', right: '0', bottom: '0', width: '100vw', height: '100vh', 'max-width': 'none', 'max-height': 'none', 'min-width': '0', 'min-height': '0', margin: '0', padding: '0', border: '0', transform: 'none', 'z-index': '2147483000', background: '#000'});
        var media = node.querySelectorAll('video,iframe');
        for (var i = 0; i < media.length; i++) if (area(media[i]) > 200 * 110) {
            for (var step = media[i]; step && step !== node; step = step.parentElement) style(step, {width: '100%', height: '100%', 'max-width': 'none', 'max-height': 'none', 'padding-top': '0', 'padding-bottom': '0'});
        }
    }

    // Командите минават през всички рамки: show = звук и цял екран, pause и play = само за рамката с картината.
    function pass(command, target) { for (var i = 0; i < window.frames.length; i++) try { window.frames[i].postMessage({tvsitesLive: command, target: target}, '*'); } catch (e) {} }
    window.__tvsitesLiveCommand = function (command, target) {
        var video = mainVideo();
        if (command === 'show') { window.__tvsitesSound = sound = full = true; applySound(video); fit(); }
        else if (target === id && video) {
            if (command === 'pause') video.pause();
            else if (command === 'play') { var started = video.play(); if (started && started.catch) started.catch(function () {}); }
        }
        pass(command, target);
    };
    window.addEventListener('message', function (event) { var data = event.data; if (data && typeof data.tvsitesLive === 'string') window.__tvsitesLiveCommand(data.tvsitesLive, data.target); });
    var ticks = 0;
    setInterval(function () {
        try { watch(); fit(); } catch (e) {}
        if (full && ++ticks % 5 === 0) pass('show'); // рамка, която сайтът е заредил наново
    }, 1000);
})();
