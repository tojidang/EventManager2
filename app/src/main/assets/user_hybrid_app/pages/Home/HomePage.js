// Home Page Component (Feature g - Realtime Cloud Event Browsing & Search)

window.HomePage = {
  async render(container, searchQuery = '') {
    const events = await window.FirebaseService.fetchEvents();
    const favouriteIds = window.FirebaseService.getFavourites();

    if (!events || events.length === 0) {
      container.innerHTML = `
        <div style="text-align: center; padding: 40px 20px; color: #64748b;">
          <ion-icon name="cloud-offline-outline" style="font-size: 52px; color: #94a3b8;"></ion-icon>
          <h3 style="margin-top: 12px; font-weight: bold; color: #17324d;">No Synced Events Found</h3>
          <p>Please add events in the Admin Manager App and click <strong>"Sync to Cloud"</strong> to upload them.</p>
        </div>
      `;
      return;
    }

    // Filter events by Search Query (Name or Date)
    const filteredEvents = events.filter(event => {
      if (!searchQuery) return true;
      const matchName = (event.name || '').toLowerCase().includes(searchQuery.toLowerCase());
      const matchDate = (event.date || '').includes(searchQuery);
      const matchOrganiser = (event.organiser || '').toLowerCase().includes(searchQuery.toLowerCase());
      return matchName || matchDate || matchOrganiser;
    });

    if (filteredEvents.length === 0) {
      container.innerHTML = `
        <div style="text-align: center; padding: 40px 20px; color: #64748b;">
          <ion-icon name="search-outline" style="font-size: 48px; color: #94a3b8;"></ion-icon>
          <h3 style="margin-top: 12px; font-weight: bold;">No Matching Events</h3>
          <p>Try searching with another event name or date (DD/MM/YYYY).</p>
        </div>
      `;
      return;
    }

    container.innerHTML = '';

    filteredEvents.forEach(event => {
      const isFav = favouriteIds.includes(event.id);
      const card = document.createElement('ion-card');
      card.className = 'event-card';

      const sessionCount = event.sessions ? event.sessions.length : (event.sessionCount || 0);

      card.innerHTML = `
        <ion-card-header>
          <div style="display: flex; justify-content: space-between; align-items: center;">
            <span class="event-date-chip">📅 ${event.date}</span>
            <ion-icon
              name="${isFav ? 'heart' : 'heart-outline'}"
              class="fav-icon-btn"
              style="font-size: 1.6rem; color: ${isFav ? '#e11d48' : '#64748b'}; cursor: pointer;"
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

      // Favourite heart toggle click listener
      const favBtn = card.querySelector('.fav-icon-btn');
      favBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        window.FirebaseService.toggleFavourite(event.id);
        window.HomePage.render(container, searchQuery);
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
