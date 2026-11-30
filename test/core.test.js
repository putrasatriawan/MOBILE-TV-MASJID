// Jalankan: node test/core.test.js
const assert = require('assert');
const { normalize, prayerTimes, countdown, hhmm } = require('../app/src/main/assets/web/core.js');

const jakarta = normalize({ lat: -6.2, lng: 106.8167, tz: 7 });
const noCorrection = normalize({ ...jakarta, corr: { subuh: 0, terbit: 0, dzuhur: 0, ashar: 0, maghrib: 0, isya: 0 } });

// Pembanding: api.aladhan.com, metode 20 (Kemenag), Jakarta, 30-11-2026.
const REFERENCE = { subuh: '04:04', terbit: '05:28', dzuhur: '11:41', ashar: '15:07', maghrib: '17:55', isya: '19:10' };
const times = prayerTimes(2026, 11, 30, noCorrection);
for (const [prayer, expected] of Object.entries(REFERENCE)) {
  const [h, m] = expected.split(':').map(Number);
  assert(Math.abs(times[prayer] - (h * 60 + m)) <= 1, `${prayer}: ${hhmm(times[prayer])} vs ${expected}`);
}

const day = prayerTimes(2026, 11, 30, jakarta);
const at = (d, min, sec = 0) => new Date(Date.UTC(2026, 11 - 1, d, 0, min, sec));
assert.deepStrictEqual(countdown(at(30, day.subuh - 1), jakarta), { kind: 'adzan', prayer: 'subuh', seconds: 60 });
assert.deepStrictEqual(countdown(at(30, day.subuh), jakarta), { kind: 'iqomah', prayer: 'subuh', seconds: 600 });
assert.strictEqual(countdown(at(30, day.subuh + 10), jakarta).prayer, 'dzuhur');
assert.strictEqual(countdown(at(30, day.isya + 30), jakarta).prayer, 'subuh'); // lanjut ke besok
// 4 Des 2026 hari Jumat: tidak ada hitung mundur iqomah.
const friday = prayerTimes(2026, 12, 4, jakarta);
const jumat = countdown(new Date(Date.UTC(2026, 11, 4, 0, friday.dzuhur - 1)), jakarta);
assert.strictEqual(jumat.prayer, 'jumat');
assert.strictEqual(countdown(new Date(Date.UTC(2026, 11, 4, 0, friday.dzuhur)), jakarta).prayer, 'ashar');

assert.strictEqual(normalize({ slides: [{ type: 'image', value: 'http://x/y.jpg' }, { type: 'text', value: 'a' }, null] }).slides.length, 1);
assert.strictEqual(normalize(null).corr.subuh, 2);

console.log('OK', Object.fromEntries(Object.entries(times).map(([p, v]) => [p, hhmm(v)])));
