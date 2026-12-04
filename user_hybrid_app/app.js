// EventManager - Attendee Hybrid App Main Entry Point
let activeTab = 'home';
let searchQuery = '';

document.addEventListener('DOMContentLoaded', () => {
  const eventsContainer = document.getElementById('eventsContainer');
  const searchBar = document.getElementById('searchBar');
  const filterSegment = document.getElementById('filterSegment');
  const btnCloseModal = document.getElementById('btnCloseModal');
  const btnRefresh = document.getElementById('btnRefresh');
  const eventModal = document.getElementById('eventModal');

  // Initial Page Render
  renderActivePage();

  // Realtime Search Input Listener (Feature g)
  if (searchBar) {
    searchBar.addEventListener('ionInput', (e) => {
      searchQuery = (e.detail.value || '').trim();
      renderActivePage();
    });
  }

  // Segment Tab Switcher Listener (Feature h)
  if (filterSegment) {
    filterSegment.addEventListener('ionChange', (e) => {
      activeTab = e.detail.value;
      renderActivePage();
    });
  }

  // Refresh Button Listener
  if (btnRefresh) {
    btnRefresh.addEventListener('click', () => {
      if (searchBar) searchBar.value = '';
      searchQuery = '';
      activeTab = 'home';
      if (filterSegment) filterSegment.value = 'home';
      renderActivePage();
    });
  }

  // Close Event Detail Modal Listener
  if (btnCloseModal && eventModal) {
    btnCloseModal.addEventListener('click', () => {
      eventModal.dismiss();
    });
  }

  function renderActivePage() {
    if (!eventsContainer) return;
    if (activeTab === 'home' && window.HomePage) {
      window.HomePage.render(eventsContainer, searchQuery);
    } else if (activeTab === 'favorites' && window.FavoritesPage) {
      window.FavoritesPage.render(eventsContainer, searchQuery);
    }
  }
});
