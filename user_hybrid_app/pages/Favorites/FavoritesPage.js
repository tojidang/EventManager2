// Favorites Page Component (Feature h - Filter & Manage Favourite Events)

window.FavoritesPage = {
  async render(container, searchQuery = '') {
    const events = await window.FirebaseService.fetchEvents();
    const favouriteIds = window.FirebaseService.getFavourites();

    // Filter only favourite events
    const favEvents = events.filter(event => favouriteIds.includes(event.id));

    // Filter by search query if present
    const filteredFavs = favEvents.filter(event => {
      if (!searchQuery) return true;
      const matchName = (event.name || '').toLowerCase().includes(searchQuery.toLowerCase());
      const matchDate = (event.date || '').includes(searchQuery);
      return matchName || matchDate;
    });

    if (filteredFavs.length === 0) {
      container.innerHTML = `
        <div style="text-align: center; padding: 40px 20px; color: #64748b;">
          <ion-icon name="heart-dislike-outline" style="font-size: 48px; color: #e11d48;"></ion-icon>
          <h3 style="margin-top: 12px; font-weight: bold;">No Favourite Events Saved</h3>
          <p>Click the heart icon on any event card to mark it as favourite.</p>
        </div>
      `;
      return;
    }

    container.innerHTML = '';

    filteredFavs.forEach(event => {
      const card = document.createElement('ion-card');
      card.className = 'event-card';

      const sessionCount = event.sessions ? event.sessions.length : (event.sessionCount || 0);

      card.innerHTML = `
        <ion-card-header>
          <div style="display: flex; justify-content: space-between; align-items: center;">
            <span class="event-date-chip">📅 ${event.date}</span>
            <ion-icon
              name="heart"
              class="fav-icon-btn"
              style="font-size: 1.6rem; color: #e11d48; cursor: pointer;"
              data-id="${event.id}"
            ></ion-icon>
          </div>
          <ion-card-title class="event-title" style="margin-top: 6px;">${escapeHtml(event.name)}</ion-card-title>
          <ion-card-subtitle style="color: #64748b;">📍 ${escapeHtml(event.location)} • ${escapeHtml(event.organiser)}</ion-card-subtitle>
        </ion-card-header>
        <ion-card-content>
          <p style="color: #334155; margin-bottom: 8px;">${escapeHtml(event.description || '')}</p>
          <span style="background: #eeedfa; color: #5b55d9; font-weight: bold; padding: 4px 10px; border-radius: 12px; font-size: 0.8rem; display: inline-block;">🕒 ${sessionCount} Session${sessionCount === 1 ? '' : 's'} Scheduled</span>
        </ion-card-content>
      `;

      // Favourite button listener to un-favourite
      const favBtn = card.querySelector('.fav-icon-btn');
      favBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        window.FirebaseService.toggleFavourite(event.id);
        window.FavoritesPage.render(container, searchQuery);
      });

      // Card click opens EventDetail modal
      card.addEventListener('click', () => {
        window.EventDetailPage.openModal(event);
      });

      container.appendChild(card);
    });
  }
};

function escapeHtml(str) {
  if (!str) return '';
  return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}
