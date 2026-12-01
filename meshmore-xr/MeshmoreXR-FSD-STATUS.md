# MeshmoreXR — FSD STATUS

**Against `MeshmoreXR-design-brief.md`, as of 2026-08-25 · 0.3.0-debug.143 ·
686 unit tests, 0 failures.**

The design brief is the FSD. Its own status header said *"no production Android
code exists yet"* until today, which was true on 2 August and has been wrong for
three weeks. This file is the running answer to "what is built, what is not, and
what is deliberately not".

Status vocabulary, used exactly:

| Mark | Means |
|---|---|
| **BUILT** | In the app, exercised on the Aura or on a live mesh |
| **BUILT — UNWORN** | In the app and unit-tested; never confirmed by a wearer |
| **PARKED** | Deliberately not built. The reason is stated and still holds |
| **NOT BUILT** | Owed, no decision against it |

---

## 1. The thirteen surfaces

| | Surface | Status | Where |
|---|---|---|---|
| S0 | FIRST LIGHT | **BUILT** | `spatial/FirstLight.kt`, `spatial/Beckon.kt` |
| S1 | HORIZON | **BUILT** | `spatial/Horizon.kt`, `MeshNodes.kt`, `Hud.kt` |
| S2 | LINK | **BUILT** | `MeshLink.kt`, `spatial/Advice.kt` |
| S3 | NODE FOCUS | **BUILT** | `spatial/Focus.kt`, `spatial/RadialMenu.kt` |
| S4 | SPEAK | **BUILT** | `spatial/Crown.kt`, `Dictation.kt`, `Autopen.kt` |
| S5 | CHANNELS | **BUILT** | `spatial/Bands.kt`, `Channels.kt`, `spatial/TagPad.kt` |
| S6 | TERRAIN | **PARKED** | `MeshmoreXR-map-views-TODO.md` |
| S7 | WAYFIND | **PARKED** | — |
| S8 | PINS & TRIGGERS | **PARKED** | — |
| S9 | TELEMETRY | **BUILT** | `spatial/Rack.kt`, `TelemetryPerms.kt`, `TelemetryAsk.kt` |
| S10 | UPLINK | **NOT BUILT** | — |
| S11 | THEME & VOICE | **BUILT** | `spatial/ThemePicker.kt`, `Synth.kt`, `Motifs.kt` |
| S12 | ABOUT · TERMS · SAFETY | **BUILT** | `aboutRows`, `PRIVACY.md` |

**Ten of thirteen are built.** The three parked ones share one cause and it is
worth stating plainly rather than thirteen times: **S6, S7 and S8 all need a
terrain substrate and world-locked anchors that do not exist on this hardware
yet.** Two of the platform's three geospatial modes SIGSEGV the Aura, so there
is no true north and no earth-fixed frame to hang a map, a route or a dropped
pin on. They are not late; they are blocked on the device.

S10 UPLINK is the "online superpowers" tier. It is out of scope for a beta whose
entire pitch is offline-first, and nothing else depends on it.

---

## 2. Built beyond the brief

Things the FSD did not ask for, which the work produced anyway. Every one came
from a measurement or an operator report, and each is load-bearing now:

| What | Why it exists |
|---|---|
| **Delivery ledger** (`TxLog.kt`) | The app said "sent" for messages that never arrived. 1-in-10 loss proved real, over the air |
| **Meshbook** (`Meshbook.kt`) | What kind of day the mesh had, from messages already on the device. Now with topics |
| **WX from chat** (`Wx.kt`) | Every radio ships telemetry DENY, so measured weather returns nothing. People say it is raining instead |
| **Signal reports** (`SignalReport.kt`) | Other people's bots measure our transmitter for free, and the app was discarding it as text |
| **Node identity** (`NodeTags`, `Search`) | Favourites, tags and search over 350 peers |
| **Alerts** (`Alerts.kt`) | Things worth recording that are not worth a card in your face |
| **Audio** (`Synth`/`Motifs`/`Audio`) | 14 motifs, 9 timbre packs, generated — no shipped assets |
| **Japanese** (`values-ja`) | Full second locale, cell-width aware, parity enforced by a failing build |
| **Hands / ASL** (`Hands.kt`, `HandSign.kt`) | A dead tracker presented as five different surfaces being broken |

---

## 3. What remains — refreshed 2026-10-01, after launch

**The beta shipped.** 0.4.1 is published on Google Play. Everything §3.1 and
§3.2 listed as blocking is done: Play App Signing decided at first upload,
Japanese shipped (§2.3 of the playbook), `targetSdk` 36, all store assets, and
the privacy policy live at `meshmore-xr-www.pages.dev/privacy/`.

### 3.1 Settled during the release, worth not relitigating

| Was open | Outcome |
|---|---|
| Transmit allow-list | Resolved build 143 — claimed-node rule, §5 |
| Play App Signing | Decided at first upload |
| Japanese at beta | **Shipped.** The terminology has no Japanese authority to appeal to; consistency is the standard now (`docs/l10n-glossary-ja.md`) |
| `targetSdk` | 36 |
| Store assets | Icon, feature graphic, 8 screenshots at 16:9, promo cut |
| Privacy policy URL | Live, Cloudflare Pages |

### 3.2 Carried forward — real, none blocking

1. **214 of 339 Japanese strings have never been read** by a native speaker.
   The largest single quality debt in the app.
2. **`altM`** is implemented and has still never been observed carrying a value.
   This matters more than it looks — see §3.4.
3. **Direct-vs-flood** still needs a third listening radio to settle.
4. **The delivery bay** goes stale if left open.
5. **`MeshLink`'s documented worst-case round trip** says 1.6 s; the soak
   measured 3,558 ms. The doc is wrong, not the radio.
6. **R8 retry** on AGP 9 or when `androidx.xr` leaves beta — the stub approach
   works today, but it is pinned to three interface signatures read out of one
   dex (playbook §5.5).

### 3.3 Open questions still genuinely open

- Silent theme (VOID is the candidate; `Cue.enabled` is the seam)
- Boot cover on a half-loaded horizon
- Theme differentiation — waiting on the operator, not on work

### 3.4 The map suite — blocked on hardware, not on design

S6 TERRAIN, S7 WAYFIND and S8 PINS share one cause: **two of the platform's
three geospatial modes SIGSEGV the Aura**, so there is no true north and no
earth-fixed frame to hang a map on. The MAP bay says so to the wearer today —
`TERRAIN — NOT ON THIS DEVICE` — which is the honest placeholder, not a stub.

`MeshmoreXR-map-views-TODO.md` is an inventory, deliberately not a design. What
it already establishes, and what it leaves open, is in §6 below.

---

## 4. The brief's own open questions (§9), answered

| Question | Answer |
|---|---|
| Telemetry reciprocity gate | **Ruled out.** Asking is fine without sharing; the app offers to turn sharing on |
| Channel transmit | **On**, operator-authorised. PUBLIC can never be soaked |
| Silent theme | **Still open.** VOID is the candidate; `Cue.enabled` is the seam |
| Boot cover on a half-loaded horizon | **Still open** |
| Theme differentiation | **Still open** — waiting on the operator, not on work |
| Distribution channel | **Being answered now:** Google Play open beta |

---

## 5. The transmit rule, as it now stands

The hardcoded allow-list is removed. What replaced it is not a longer list — it
is a different question. The old rule asked *which peer is this*; the new one
asks **who is doing the asking**.

| | May transmit to | Gate |
|---|---|---|
| **A person** — picked a node, typed a message | anyone the radio can address | the crown's arm/confirm step |
| **The app** — soak, path probe, anything unattended | only **claimed** nodes | `MeshLink.isOwnNode`, a pinned 32-byte key |

The protection the operator originally asked for is intact and in fact
stricter. A four-character suffix is something a stranger's key can collide
with — and did: a contact called `7182`, 12,486 km away, was messageable
because its key ended in `d563`. A full-key pin cannot collide.

**Claiming** is a new spoke on the node menu (`MINE`), reversible, transmits
nothing, and requires a full key — a claim on an advert prefix would claim
whatever else shares it. The operator's own `ab60`/`d563` radios were already
pinned by the old code and stay claimed; nothing needs redoing on this device.

`AllowListTest` was deleted rather than adapted. It held a private copy of the
old rule and therefore **kept passing after the rule was deleted** — the most
dangerous shape a green test can have. `OwnNodeTest` replaces it and is written
against the requirement rather than the implementation.

---

## 6. The map suite, as it actually stands

SNS ships ten "map views". Counting them as ten is a phone-shaped way to count.

**Already built, under other names — 4 of 10**

| SNS view | Here |
|---|---|
| `radar` | **is the HORIZON.** The default view, already the whole app |
| `wx` | **is the WX surface** — and better: chat-mined, so it works where telemetry is off |
| `mbk` | **is Meshbook** |
| `tree` | topology belongs on the HORIZON, not in a picker |

**Already declined — 2 of 10**

- `cells` (`equalGrid`): §S6.0 ruled on it. Equal-area cells exist because a
  phone screen is small; at floor scale there is a real map and the abstraction
  buys nothing. *Port the purpose, not the workaround.*
- `fuji` (`elevation`): an altitude profile whose own header says it is meant to
  be interesting rather than useful — **and `altM` has never once carried a
  value** (§3.2). It is a chart with no data. Two independent reasons to drop it.

**The actual remaining work — 4 of 10, and it is one surface, not four**

- `mesh` and `sns` are the same map with different data: coverage-ever and
  chatter-lately. On a floor-scale terrain they are **layers**, not views.
- `roads` needs an offline basemap. OSM tiles cannot be prefetched under the
  usage policy; **PMTiles is the answer** and is the single largest piece of
  engineering in the suite.
- `globe` is the one genuinely different thing — a macro view, and the only one
  that does not need an earth-fixed frame, because a globe you hold is not
  aligned to the room.

So the honest shape is: **one terrain surface with two layers, plus a globe** —
not a ten-item picker.

### The three decisions that have to be made before any of it is built

1. **Is manual north good enough?** The hardware blocker is automatic
   earth-alignment. The app already ships `HEADING: RELATIVE — SET NORTH FIRST`,
   so a wearer can align the world by hand once. If a one-time calibration is
   acceptable, **S6 is not actually blocked** — it is merely unglamorous. This is
   the highest-leverage question on the list and nobody has answered it.
2. **Which of `cells` and `sns` survives**, given the short names do not
   distinguish two different cell views.
3. **Does `globe` go first?** It needs no terrain, no PMTiles and no north — it
   could ship long before the rest, and it is the view that best answers "where
   is this mesh in the world".

### What I would do, in order

1. **Answer question 1.** It is free and it decides whether the other nine
   months of this are blocked or not.
2. **`globe`**, if the answer is "wait" — it routes around the blocker entirely.
3. **PMTiles basemap**, then terrain, then the two layers.

---
