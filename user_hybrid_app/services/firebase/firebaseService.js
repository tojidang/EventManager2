// Firebase Cloud Service Module for EventManager Hybrid App
const LOCAL_REST_API = "http://localhost:3000/api/events";
const FIREBASE_REST_URL = "https://eventmanager2-cloud-default-rtdb.firebaseio.com/events.json";

window.FirebaseService = {
  // Fetch live events dynamically synced from Admin Cloud Service
  async fetchEvents() {
    // 1. AndroidBridge (if embedded inside Android App WebView)
    if (window.AndroidBridge && typeof window.AndroidBridge.getEventsJson === 'function') {
      try {
        const events = JSON.parse(window.AndroidBridge.getEventsJson());
        console.log('[FirebaseService] Live events fetched via AndroidBridge:', events);
        return Array.isArray(events) ? events : [];
      } catch (e) {
        console.error('[FirebaseService] Error parsing AndroidBridge JSON:', e);
      }
    }

    // 2. Fetch from Active Local Cloud REST Web Service
    try {
      const res = await fetch(LOCAL_REST_API + '?t=' + Date.now());
      if (res.ok) {
        const data = await res.json();
        if (Array.isArray(data) && data.length > 0) {
          console.log('[FirebaseService] Live events fetched from Local Cloud REST API:', data);
          return data;
        }
      }
    } catch (e) {
      console.warn('[FirebaseService] Local Cloud REST API server not responding, trying Firebase REST API...');
    }

    // 3. Fetch from Firebase Realtime Database REST API
    try {
      const res = await fetch(FIREBASE_REST_URL + '?t=' + Date.now());
      if (res.ok) {
        const firebaseData = await res.json();
        if (Array.isArray(firebaseData) && firebaseData.length > 0) {
          console.log('[FirebaseService] Live events fetched from Firebase Cloud DB:', firebaseData);
          return firebaseData;
        } else if (firebaseData && typeof firebaseData === 'object') {
          const parsed = Object.values(firebaseData);
          if (parsed.length > 0) {
            console.log('[FirebaseService] Parsed object events from Firebase Cloud DB:', parsed);
            return parsed;
          }
        }
      }
    } catch (e) {
      console.warn('[FirebaseService] Firebase REST API fetch failed:', e);
    }

    return [];
  },

  // Get favourite event IDs
  getFavourites() {
    if (window.AndroidBridge && typeof window.AndroidBridge.getFavouriteIdsJson === 'function') {
      try {
        return JSON.parse(window.AndroidBridge.getFavouriteIdsJson());
      } catch (e) {
        console.error('[FirebaseService] Error parsing favourite IDs:', e);
      }
    }
    return JSON.parse(localStorage.getItem('favourite_events') || '[]');
  },

  // Toggle favourite status
  toggleFavourite(eventId) {
    if (window.AndroidBridge && typeof window.AndroidBridge.toggleFavourite === 'function') {
      window.AndroidBridge.toggleFavourite(eventId);
    } else {
      const favs = this.getFavourites();
      const idx = favs.indexOf(eventId);
      if (idx > -1) {
        favs.splice(idx, 1);
      } else {
        favs.push(eventId);
      }
      localStorage.setItem('favourite_events', JSON.stringify(favs));
    }
  }
};
