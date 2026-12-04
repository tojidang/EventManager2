// EventManager - Attendee Hybrid App main entry point (classic script, no ES modules)
// Pages (HomePage, FavoritesPage, EventDetailPage) and FirebaseService are loaded
// by index.html before this file and are available on the window object.
(function () {
  const POLL_INTERVAL_MS = 5000; // how often the cloud is checked for new data

  let activeTab = 'home';
  let searchQuery = '';

  document.addEventListener('DOMContentLoaded', async () => {
    const eventsContainer = document.getElementById('eventsContainer');
    const searchBar = document.getElementById('searchBar');
    const filterSegment = document.getElementById('filterSegment');
    const btnCloseModal = document.getElementById('btnCloseModal');
    const btnRefresh = document.getElementById('btnRefresh');
    const eventModal = document.getElementById('eventModal');
    const syncStatus = document.getElementById('syncStatus');

    // Draw the page of the active tab from the cached cloud data
    function renderActivePage() {
      if (!eventsContainer) return Promise.resolve();
      if (activeTab === 'home') {
        return window.HomePage.render(eventsContainer, searchQuery);
      }
      return window.FavoritesPage.render(eventsContainer, searchQuery);
    }

    // Small status line so the user can see the data is live
    function updateSyncStatus() {
      if (!syncStatus) return;
      const status = window.FirebaseService.getStatus();
      if (status.online && status.lastSyncedAt) {
        syncStatus.textContent = '🟢 Live from cloud • updated ' + status.lastSyncedAt.toLocaleTimeString();
      } else {
        syncStatus.textContent = '🔴 Cloud unreachable • showing last saved data';
      }
    }

    // Ask the cloud for new data and redraw only if something changed
    async function syncNow() {
      const result = await window.FirebaseService.refresh();
      updateSyncStatus();
      if (result.changed) await renderActivePage();
    }

    // Initial load: fetch from cloud first, then draw
    await window.FirebaseService.refresh();
    updateSyncStatus();
    await renderActivePage();

    // Background auto-sync: Admin presses "Sync to Cloud" -> appears here within seconds
    window.FirebaseService.startAutoSync(async (result) => {
      updateSyncStatus();
      if (result.changed) await renderActivePage();
    }, POLL_INTERVAL_MS);

    // Sync immediately when the user comes back to the app
    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) syncNow();
    });

    // Realtime search input listener (Feature g)
    if (searchBar) {
      searchBar.addEventListener('ionInput', (e) => {
        searchQuery = (e.detail.value || '').trim();
        renderActivePage();
      });
    }

    // Segment tab switcher listener (Feature h)
    if (filterSegment) {
      filterSegment.addEventListener('ionChange', (e) => {
        activeTab = e.detail.value;
        renderActivePage();
      });
    }

    // Manual refresh button: reset filters and force a cloud download
    if (btnRefresh) {
      btnRefresh.addEventListener('click', async () => {
        if (searchBar) searchBar.value = '';
        searchQuery = '';
        activeTab = 'home';
        if (filterSegment) filterSegment.value = 'home';
        await window.FirebaseService.refresh();
        updateSyncStatus();
        await renderActivePage();
      });
    }

    // Close event detail modal listener
    if (btnCloseModal && eventModal) {
      btnCloseModal.addEventListener('click', () => {
        eventModal.dismiss();
      });
    }
  });
})();
