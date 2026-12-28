# Personal profiles and time-of-day Home mixes

All three editions keep their existing layouts. The existing Home hero becomes a
playlist for the device's local time: Midnight 00:00–05:00, Morning 05:00–11:00,
Noon 11:00–16:00, Evening 16:00–20:00 and Night 20:00–00:00. It refreshes within
15 seconds of a boundary, including date/time-zone changes, while Home is open.
The card names the selection from actual song/playlist metadata and shows the
next refresh time. Tap the cover to open a read-only playlist snapshot; Play mix,
Shuffle or selecting a track explicitly starts playback. Closing the view leaves
the existing queue untouched. Genre and language labels are metadata inference, not audio
analysis. A new account uses its connected feed and available library until
listening signals accumulate.

Ranking uses likes, recent listens, repeated early skips, artist affinity and
previous listening in the same time period. It creates at most 30 distinct
tracks, preferring different consecutive artists. Selection is deterministic
within the date/time period and profile for unchanged input data, with stronger
period-specific metadata scores and a better shuffled tie-breaker. In addition to
the bounded personalized source playlist (first page, up to 100 tracks), ECHO
searches once per local period for a playlist whose title matches that period's
mood, and reads at most 40 candidates from its first page. It includes up to 10
new-to-you themed songs when enough familiar tracks are available, and can fill
a smaller library from discovery. Explicit conflicting titles and unrelated
discovery playlists are filtered; this is metadata inference, not a guarantee of
audio mood. If no matching catalog source is available, the personalized mix
remains usable. No music is downloaded and no playback is changed by mix creation. Existing
Spotify playlist matching remains the existing provider integration.

Fresh installations offer YouTube Music sign-in or an optional local profile.
Account names and account photos are used when available. Profile → Edit
profile changes the nickname; leaving it blank restores the account name.
Login remains managed by the existing native/desktop session stores.

Local libraries, listening history, recent searches and listening/appearance
preferences belong to their account/channel on each device. This is local
ownership, not a new cloud-sync service. Native re-login restores an existing
local profile when its account email/channel becomes known. Guest data stays
in the guest profile. An older install's data is claimed once by its current
profile and its original documents are retained. Device-specific update and
installation permissions remain device-wide. Update in place; do not uninstall.

Validation includes local-time boundaries and midnight rollover, stable ranking,
skip penalties, likes, artist diversity, unavailable tracks, profile isolation,
legacy migration and desktop layout/player checks. The release pipeline tests
and builds Windows, phone and TV before publishing a common version.
