// Event Detail Modal Page Component (Feature g - Event & Session Schedule View)

window.EventDetailPage = {
  openModal(event) {
    const modalTitle = document.getElementById('modalTitle');
    const modalBody = document.getElementById('modalBody');
    const eventModal = document.getElementById('eventModal');

    if (!modalTitle || !modalBody || !eventModal) return;

    modalTitle.textContent = event.name;

    const sessions = event.sessions || [];
    let sessionsHtml = '';

    if (sessions.length === 0) {
      sessionsHtml = '<p style="color: #64748b;">No sessions scheduled for this event yet.</p>';
    } else {
      sessionsHtml = sessions.map(s => `
        <ion-item lines="full" style="--padding-start: 0;">
          <ion-label>
            <div style="display: flex; justify-content: space-between; align-items: center;">
              <h3 style="font-weight: bold; color: #17324d;">${escapeHtml(s.name)}</h3>
              <span class="session-item-type">${escapeHtml(s.type)}</span>
            </div>
            <p style="color: #168c86; font-weight: 600;">🕒 ${escapeHtml(s.time)} ${s.room ? '• 📍 ' + escapeHtml(s.room) : ''}</p>
            ${s.speaker ? `<p style="color: #64748b;">🗣️ Speaker: ${escapeHtml(s.speaker)}</p>` : ''}
            <p style="color: #475569; font-size: 0.85rem; margin-top: 4px;">${escapeHtml(s.description || '')}</p>
          </ion-label>
        </ion-item>
      `).join('');
    }

    modalBody.innerHTML = `
      <div style="margin-bottom: 16px;">
        <h3 style="color: #168c86; font-weight: bold; margin-bottom: 4px;">📅 ${escapeHtml(event.date)}</h3>
        <p style="color: #64748b; margin-top: 0;">📍 ${escapeHtml(event.location)}</p>
        <p style="color: #64748b;">🏢 Organiser: <strong>${escapeHtml(event.organiser)}</strong></p>
        ${event.email ? `<p style="color: #64748b;">📧 Email: ${escapeHtml(event.email)}</p>` : ''}
        ${event.phone ? `<p style="color: #64748b;">📞 Phone: ${escapeHtml(event.phone)}</p>` : ''}
        <p style="color: #1e293b; margin-top: 10px; line-height: 1.5;">${escapeHtml(event.description || '')}</p>
      </div>
      <hr style="border: none; border-top: 1px solid #e2e8f0; margin: 16px 0;" />
      <h4 style="font-weight: bold; color: #17324d; margin-bottom: 12px;">Event Sessions (${sessions.length})</h4>
      <ion-list>
        ${sessionsHtml}
      </ion-list>
    `;

    eventModal.present();
  }
};

function escapeHtml(str) {
  if (!str) return '';
  return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}
