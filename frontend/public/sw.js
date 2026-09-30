self.addEventListener('install', (event) => {
  event.waitUntil(self.skipWaiting());
});

self.addEventListener('activate', (event) => {
  event.waitUntil(self.clients.claim());
});

self.addEventListener('push', (event) => {
  let title = 'Hora do medicamento';
  let body = 'Está na hora da sua dose.';
  let doseId = '';
  if (event.data) {
    try {
      const data = event.data.json();
      if (data.title) title = data.title;
      if (data.body) body = data.body;
      if (data.doseId) doseId = data.doseId;
    } catch {
      const text = event.data.text();
      if (text) body = text;
    }
  }
  event.waitUntil(self.registration.showNotification(title, {
    body,
    icon: '/favicon.ico',
    data: { url: '/doses' },
    tag: doseId || 'dose',
    renotify: true
  }));
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const url = event.notification.data?.url || '/doses';
  event.waitUntil(self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windows) => {
    for (const client of windows) {
      if ('focus' in client) return client.focus();
    }
    return self.clients.openWindow(url);
  }));
});
