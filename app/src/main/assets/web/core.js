// Dipakai bersama oleh layar TV, halaman admin, dan tes. Sengaja tanpa sintaks baru demi WebView lama.
var PRAYERS = ['subuh', 'terbit', 'dzuhur', 'ashar', 'maghrib', 'isya'];

var DEFAULTS = {
  name: 'Nama Masjid',
  address: 'Atur dari HP',
  lat: -6.2, lng: 106.8167, tz: 7,
  runningText: 'Mohon matikan atau senyapkan ponsel saat berada di masjid.',
  corr: { subuh: 2, terbit: -2, dzuhur: 2, ashar: 2, maghrib: 2, isya: 2 },
  iqomah: { subuh: 10, dzuhur: 10, ashar: 10, maghrib: 7, isya: 10 },
  slides: [],
  syncUrl: '',     // alamat server online, hanya diatur dari admin di TV
  syncVersion: ''  // penanda simpanan server yang terakhir diterapkan
};

function normalize(c) {
  c = c || {};
  var out = Object.assign({}, DEFAULTS, c);
  out.corr = Object.assign({}, DEFAULTS.corr, c.corr);
  out.iqomah = Object.assign({}, DEFAULTS.iqomah, c.iqomah);
  out.slides = (Array.isArray(c.slides) ? c.slides : []).filter(function (s) {
    return s && typeof s.value === 'string' &&
      (s.type === 'text' || (s.type === 'image' && s.value.indexOf('data:image/') === 0));
  });
  return out;
}

// Hisab metode Kemenag: Subuh -20°, Isya -18°, Ashar bayangan 1x. Hasil: menit sejak 00:00 waktu setempat.
function prayerTimes(year, month, day, c) {
  var rad = Math.PI / 180;
  var sin = function (d) { return Math.sin(d * rad); };
  var cos = function (d) { return Math.cos(d * rad); };
  var lat = Number(c.lat), lng = Number(c.lng), tz = Number(c.tz);
  var d = Date.UTC(year, month - 1, day, 12) / 86400000 + 2440587.5 - 2451545 - lng / 360;
  var g = 357.529 + 0.98560028 * d;
  var q = 280.459 + 0.98564736 * d;
  var L = q + 1.915 * sin(g) + 0.020 * sin(2 * g);
  var e = 23.439 - 0.00000036 * d;
  var ra = Math.atan2(cos(e) * sin(L), cos(L)) / rad / 15;
  var decl = Math.asin(sin(e) * sin(L)) / rad;
  var eqt = ((q / 15 - ra) % 24 + 36) % 24 - 12;
  var noon = 12 + tz - lng / 15 - eqt;
  var hourAngle = function (alt) {
    return Math.acos((sin(alt) - sin(lat) * sin(decl)) / (cos(lat) * cos(decl))) / rad / 15;
  };
  var asrAlt = Math.atan(1 / (1 + Math.tan(Math.abs(lat - decl) * rad))) / rad;
  var hours = {
    subuh: noon - hourAngle(-20),
    terbit: noon - hourAngle(-0.833),
    dzuhur: noon,
    ashar: noon + hourAngle(asrAlt),
    maghrib: noon + hourAngle(-0.833),
    isya: noon + hourAngle(-18)
  };
  var out = {};
  PRAYERS.forEach(function (p) {
    var round = p === 'terbit' ? Math.floor : Math.ceil;
    out[p] = round(hours[p] * 60) + Number(c.corr[p] || 0);
  });
  return out;
}

// local: Date yang field UTC-nya sudah berisi waktu setempat.
function countdown(local, c) {
  var y = local.getUTCFullYear(), m = local.getUTCMonth() + 1, d = local.getUTCDate();
  var sec = local.getUTCHours() * 3600 + local.getUTCMinutes() * 60 + local.getUTCSeconds();
  var friday = local.getUTCDay() === 5;
  var today = prayerTimes(y, m, d, c);
  var list = PRAYERS.filter(function (p) { return p !== 'terbit'; });
  for (var i = 0; i < list.length; i++) {
    var p = list[i], at = today[p] * 60;
    var label = p === 'dzuhur' && friday ? 'jumat' : p;
    if (sec < at) return { kind: 'adzan', prayer: label, seconds: at - sec };
    var end = at + (label === 'jumat' ? 0 : Number(c.iqomah[p] || 0) * 60);
    if (sec < end) return { kind: 'iqomah', prayer: label, seconds: end - sec };
  }
  var next = new Date(Date.UTC(y, m - 1, d + 1));
  var t = prayerTimes(next.getUTCFullYear(), next.getUTCMonth() + 1, next.getUTCDate(), c);
  return { kind: 'adzan', prayer: 'subuh', seconds: 86400 - sec + t.subuh * 60 };
}

function pad(n) { return (n < 10 ? '0' : '') + n; }
function hhmm(min) { return pad(Math.floor(min / 60) % 24) + ':' + pad(min % 60); }

if (typeof module !== 'undefined') module.exports = { DEFAULTS: DEFAULTS, normalize: normalize, prayerTimes: prayerTimes, countdown: countdown, hhmm: hhmm };
