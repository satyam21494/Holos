(function () {
  'use strict';
  // Where the replay files live. Same-origin by default; set <meta name="holos-replay-base" content="https://cdn.example.com/voice-replays/"> to serve them from object storage/CDN.
  const replayBase = () => (document.querySelector('meta[name="holos-replay-base"]')?.content || '/assets/voice-replays/').replace(/\/?$/, '/');
  const video = document.getElementById('industry-replay');
  const select = document.getElementById('replay-industry');
  if (!video || !select) return;
  const descriptions = {
    banking: 'Card block + verification', insurance: 'Claim update + survey scheduling',
    healthcare: 'Follow-up appointment', dental: 'Cleaning reschedule',
    ecommerce: 'Damaged order + return', travel: 'Flight change + itinerary',
    'real-estate': 'Project enquiry + site visit', education: 'Course enquiry + callback',
    logistics: 'Delivery change', utilities: 'Bill query + payment options'
  };
  const status = document.getElementById('replay-state');
  const error = document.getElementById('replay-error');
  let theme;
  let pending = null;
  function load(preserve) {
    theme = document.documentElement.getAttribute('data-theme') === 'light' ? 'light' : 'dark';
    // Preserve the original position even through rapid successive theme changes.
    const position = preserve ? (pending || { time: video.currentTime, playing: !video.paused && !video.ended }) : { time: 0, playing: false };
    pending = position;
    video.pause();
    error.hidden = true;
    status.textContent = 'Loading recording...';
    const src = replayBase() + select.value + '-' + theme + '.mp4';
    document.getElementById('replay-description').textContent = descriptions[select.value];
    video.setAttribute('aria-label', select.selectedOptions[0].textContent + ' demo recording');
    document.getElementById('replay-download').href = src;
    video.src = src;
    video.load();
  }
  video.addEventListener('loadedmetadata', function () {
    if (!pending) return;
    const restore = pending;
    pending = null;
    video.currentTime = Math.min(restore.time, video.duration || restore.time);
    status.textContent = '';
    if (restore.playing) video.play().catch(function () { status.textContent = 'Press play to continue'; });
  });
  video.addEventListener('error', function () { error.hidden = false; status.textContent = ''; });
  select.addEventListener('change', function () { load(false); });
  document.getElementById('replay-retry').addEventListener('click', function () { load(true); });
  new MutationObserver(function () {
    const next = document.documentElement.getAttribute('data-theme') === 'light' ? 'light' : 'dark';
    if (next !== theme) load(true);
  }).observe(document.documentElement, { attributes: true, attributeFilter: ['data-theme'] });
  document.getElementById('connect').addEventListener('click', function () { video.pause(); if (pending) pending.playing = false; });
  load(false);
}());
