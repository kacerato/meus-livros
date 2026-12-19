'use strict';
if ('serviceWorker' in navigator && location.hostname !== 'appassets.androidplatform.net') {
  navigator.serviceWorker.register('./sw.js').catch(() => {
    // The library still works when a browser disables service workers.
  });
}
