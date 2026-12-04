// ============================================================================
// Cloud data service for the Hybrid User App (Feature g & h)
//
// - The CLOUD is the single source of truth (local REST service first,
//   Firebase Realtime Database REST API as fallback). The Admin app's local
//   SQLite database is never read directly, so users only see synced data.
// - Data is cached in memory (and in localStorage for offline display).
// - startAutoSync() polls the cloud and tells the UI when something changed,
//   so a "Sync to Cloud" on the Admin app shows up here within a few seconds.
//
// This is a CLASSIC script (not an ES module): it exposes window.FirebaseService.
// ============================================================================
(function () {
  // 10.0.2.2 = the host machine as seen from the Android emulator
  const HOST = window.location.protocol === 'file:' ? '10.0.2.2' : 'localhost';
  const LOCAL_REST_API = 'http://' + HOST + ':3000/api/events';
  const FIREBASE_REST_URL = 'https://eventmanager2-cloud-default-rtdb.firebaseio.com/events.json';

  const REQUEST_TIMEOUT_MS = 4000;
  const CACHE_KEY = 'cached_events';
  const FAVOURITES_KEY = 'favourite_events';

  let cache = loadCache();          // last known list of events
  let signature = JSON.stringify(cache); // used to detect changes cheaply
  let hasFetched = false;           // true after the first refresh attempt
  let inFlight = null;              // prevents overlapping refresh calls
  let online = false;
  let lastSyncedAt = null;
  let pollTimer = null;

  // ---------------------------------------------------------------- helpers

  function loadCache() {
    try {
      const parsed = JSON.parse(localStorage.getItem(CACHE_KEY) || '[]');
      return Array.isArray(parsed) ? parsed : [];
    } catch (e) {
      return [];
    }
  }

  function saveCache(events) {
    try {
      localStorage.setItem(CACHE_KEY, JSON.stringify(events));
    } catch (e) {
      console.warn('[CloudService] Cannot save cache:', e);
    }
  }

  // Firebase may return an array, an object keyed by index / push-id, or null
  function toArray(value) {
    if (!value) return [];
    if (Array.isArray(value)) return value.filter(Boolean);
    if (typeof value === 'object') return Object.values(value).filter(Boolean);
    return [];
  }

  // Normalise any cloud response into: [{ ...event, sessions: [...] }]
  function normaliseEvents(raw) {
    // Older uploads created { "-NpushId": [ev, ev] } -> flatten nested arrays
    const flat = toArray(raw).flatMap(item => (Array.isArray(item) ? item : [item]));
    const byId = new Map();
    flat.forEach(item => {
      if (item && typeof item === 'object' && item.name) {
        const key = item.id != null ? item.id : item.name + '|' + item.date;
        byId.set(key, Object.assign({}, item, { sessions: toArray(item.sessions) }));
      }
    });
    return Array.from(byId.values());
  }

  async function fetchJson(url) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);
    try {
      const separator = url.indexOf('?') === -1 ? '?' : '&';
      const res = await fetch(url + separator + 't=' + Date.now(), {
        cache: 'no-store',
        signal: controller.signal
      });
      if (!res.ok) throw new Error('HTTP ' + res.status);
      return await res.json();
    } finally {
      clearTimeout(timer);
    }
  }

  // Same order as the Admin app uploads: local REST service, then Firebase
  async function pullFromCloud() {
    try {
      const local = normaliseEvents(await fetchJson(LOCAL_REST_API));
      if (local.length > 0) return local;
    } catch (e) {
      console.warn('[CloudService] Local REST API not reachable, trying Firebase...', e.message);
    }
    // Throws when Firebase is unreachable too -> handled by doRefresh()
    return normaliseEvents(await fetchJson(FIREBASE_REST_URL));
  }

  async function doRefresh() {
    try {
      const events = await pullFromCloud();
      const newSignature = JSON.stringify(events);
      const changed = newSignature !== signature;
      cache = events;
      signature = newSignature;
      if (changed) saveCache(events);
      online = true;
      lastSyncedAt = new Date();
      return { events: cache, changed: changed, online: true };
    } catch (e) {
      console.warn('[CloudService] Cloud unreachable, keeping last known data:', e.message);
      online = false;
      return { events: cache, changed: false, online: false };
    } finally {
      hasFetched = true;
    }
  }

  // ------------------------------------------------------------- public API

  // Download the latest events from the cloud (never runs twice at once)
  function refresh() {
    if (!inFlight) {
      inFlight = doRefresh().finally(() => { inFlight = null; });
    }
    return inFlight;
  }

  // Cached events (fetches once on first use) - cheap to call on every render
  async function getEvents() {
    if (!hasFetched) await refresh();
    return cache;
  }

  // Poll the cloud; onUpdate({ events, changed, online }) is called after each check
  function startAutoSync(onUpdate, intervalMs) {
    stopAutoSync();
    pollTimer = setInterval(async () => {
      if (document.hidden) return; // do not poll while the app is in background
      const result = await refresh();
      if (typeof onUpdate === 'function') onUpdate(result);
    }, intervalMs || 5000);
  }

  function stopAutoSync() {
    if (pollTimer) {
      clearInterval(pollTimer);
      pollTimer = null;
    }
  }

  function getStatus() {
    return { online: online, lastSyncedAt: lastSyncedAt };
  }

  // Favourites are a per-user preference, so they live in the app's own storage
  function getFavourites() {
    try {
      const parsed = JSON.parse(localStorage.getItem(FAVOURITES_KEY) || '[]');
      return Array.isArray(parsed) ? parsed : [];
    } catch (e) {
      return [];
    }
  }

  function toggleFavourite(eventId) {
    const favs = getFavourites();
    const idx = favs.indexOf(eventId);
    if (idx > -1) {
      favs.splice(idx, 1);
    } else {
      favs.push(eventId);
    }
    localStorage.setItem(FAVOURITES_KEY, JSON.stringify(favs));
  }

  window.FirebaseService = {
    refresh: refresh,
    getEvents: getEvents,
    // Kept so HomePage.js / FavoritesPage.js work unchanged: returns cached data
    fetchEvents: getEvents,
    startAutoSync: startAutoSync,
    stopAutoSync: stopAutoSync,
    getStatus: getStatus,
    getFavourites: getFavourites,
    toggleFavourite: toggleFavourite
  };
})();
