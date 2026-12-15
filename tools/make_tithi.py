#!/usr/bin/env python3
"""Generates app/src/main/assets/tithi.tsv  (date|tithi 1..30|lunar month index).
Tithi = floor((moon_long - sun_long)/12)+1 at local sunrise (Aurangabad, IST).
1-14 Shukla, 15 Purnima, 16-29 Krishna 1-14, 30 Amavasya.
Lunar month index (0=Chaitra .. 11=Phalguna), amavasyant (Maharashtra) style.
Usage: python3 tools/make_tithi.py [--check]"""
import math, sys, datetime as dt
LAT, LON = 19.8762, 75.3433
R = math.radians
def jd_of(d, minutes_utc):
    return d.toordinal() + 1721424.5 + minutes_utc / 1440.0
def sun_long(T):
    L0 = 280.46646 + 36000.76983 * T
    M = R(357.52911 + 35999.05029 * T)
    C = (1.914602 - 0.004817 * T) * math.sin(M) + 0.019993 * math.sin(2 * M) + 0.000289 * math.sin(3 * M)
    om = R(125.04 - 1934.136 * T)
    return (L0 + C - 0.00569 - 0.00478 * math.sin(om)) % 360
def moon_long(T):
    Lp = 218.3164477 + 481267.88123421 * T
    D = R(297.8501921 + 445267.1114034 * T)
    M = R(357.5291092 + 35999.0502909 * T)
    Mp = R(134.9633964 + 477198.8675055 * T)
    F = R(93.2720950 + 483202.0175233 * T)
    s = math.sin
    l = (6.288774 * s(Mp) + 1.274027 * s(2*D - Mp) + 0.658314 * s(2*D) + 0.213618 * s(2*Mp)
         - 0.185116 * s(M) - 0.114332 * s(2*F) + 0.058793 * s(2*D - 2*Mp) + 0.057066 * s(2*D - M - Mp)
         + 0.053322 * s(2*D + Mp) + 0.045758 * s(2*D - M) - 0.040923 * s(M - Mp) - 0.034720 * s(D)
         - 0.030383 * s(M + Mp) + 0.015327 * s(2*D - 2*F) - 0.012528 * s(Mp + 2*F) + 0.010980 * s(Mp - 2*F)
         + 0.010675 * s(4*D - Mp) + 0.010034 * s(3*Mp) + 0.008548 * s(4*D - 2*Mp) - 0.007888 * s(2*D + M - Mp)
         - 0.006766 * s(2*D + M) - 0.005163 * s(D - Mp) + 0.004987 * s(D + M) + 0.004036 * s(2*D - M + Mp)
         + 0.003994 * s(2*D + 2*Mp) + 0.003861 * s(4*D) + 0.003665 * s(2*D - 3*Mp))
    return (Lp + l) % 360
def sunrise_min_utc(d):
    n = d.timetuple().tm_yday
    g = 2 * math.pi / 365 * (n - 1)
    eot = 229.18 * (0.000075 + 0.001868*math.cos(g) - 0.032077*math.sin(g) - 0.014615*math.cos(2*g) - 0.040849*math.sin(2*g))
    dec = (0.006918 - 0.399912*math.cos(g) + 0.070257*math.sin(g) - 0.006758*math.cos(2*g)
           + 0.000907*math.sin(2*g) - 0.002697*math.cos(3*g) + 0.00148*math.sin(3*g))
    ha = math.degrees(math.acos(math.cos(R(90.833)) / (math.cos(R(LAT)) * math.cos(dec)) - math.tan(R(LAT)) * math.tan(dec)))
    return 720 - 4 * (LON + ha) - eot
def tithi_on(d):
    jd = jd_of(d, sunrise_min_utc(d))
    T = (jd - 2451545.0) / 36525.0
    el = (moon_long(T) - sun_long(T)) % 360
    return int(el // 12) + 1
START, END = dt.date(2026, 11, 28), dt.date(2027, 12, 31)
rows, prev, month = [], None, 7   # 28 Nov 2026 is Kartik (idx 7)
d = START
while d <= END:
    t = tithi_on(d)
    if prev is not None and prev >= 16 and t <= 15:
        month = (month + 1) % 12
    rows.append((d, t, month)); prev = t; d += dt.timedelta(days=1)
if '--check' in sys.argv:
    got = {r[0]: r[1] for r in rows}
    def D(s): return dt.date.fromisoformat(s)
    ek = """2026-12-04 2026-12-20 2027-01-03 2027-01-18 2027-02-02 2027-02-17 2027-03-04 2027-03-18 2027-04-02 2027-04-17
2027-05-02 2027-05-16 2027-06-01 2027-06-14 2027-06-30 2027-07-14 2027-07-29 2027-08-12 2027-08-28 2027-09-11 2027-09-26
2027-10-11 2027-10-25 2027-11-10 2027-11-24 2027-12-09 2027-12-23""".split()
    bad = [(e, got[D(e)]) for e in ek if got[D(e)] not in (11, 26)]
    print("Ekadashi anchors:", len(ek), "mismatch:", bad)
    ama = "2026-12-08 2027-01-07 2027-02-06 2027-03-08 2027-04-06 2027-05-06 2027-06-04 2027-07-04 2027-08-02 2027-08-31 2027-09-29 2027-10-29 2027-11-28 2027-12-27".split()
    print("Amavasya anchors (expect 30, 29/1 = off by one):", [(a, got[D(a)]) for a in ama if got[D(a)] != 30])
    pur = "2026-12-23 2027-01-22 2027-02-20 2027-03-22 2027-04-20 2027-05-20 2027-06-18 2027-07-18 2027-08-17 2027-09-15 2027-10-14 2027-11-14 2027-12-13".split()
    print("Purnima anchors (expect 15):", [(a, got[D(a)]) for a in pur if got[D(a)] != 15])
    cells = {"2026-11-28": 20, "2026-12-04": 26, "2027-01-01": 24, "2027-01-25": 19, "2027-01-26": 20, "2027-01-08": 1, "2027-02-07": 1}
    print("Kalnirnay cells:", [(k, v, got[D(k)]) for k, v in cells.items() if got[D(k)] != v])
    sk = [(r[0].isoformat(), prev_t, r[1]) for prev_t, r in zip([x[1] for x in rows], rows[1:]) if (r[1] - prev_t) % 30 not in (1,)]
    print("Days where tithi did not advance by exactly 1 (kshaya/vriddhi):", len(sk))
    print("Month starts:", [(r[0].isoformat(), r[2]) for i, r in enumerate(rows) if i and rows[i-1][1] >= 16 and r[1] <= 15])
    sys.exit()
with open("app/src/main/assets/tithi.tsv", "w", encoding="utf-8") as f:
    for d, t, m in rows:
        f.write(f"{d.isoformat()}|{t}|{m}\n")
print("wrote", len(rows), "days")
