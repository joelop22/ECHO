# ECHO PC 0.6.3

The home page uses the full window height behind the floating playback dock. Scroll-end padding follows the dock's measured size, so the last feed items remain reachable. Browsing pages retain capsule navigation; the full player uses its top Back button and keeps only Night, Lyrics, playback-device and Queue controls.

The full player fits long titles and square artwork into short windows. Active lyrics are centered in the lyric box, including wrapped and non-Latin lines, while retaining the existing timing, word highlighting, blur, provider picker and click-to-seek. Positioning animations continue while playback is paused. Device layout, account protocols, Night views, search clear/undo and library data remain shared.

The Windows package is now an assisted per-user NSIS installer, ECHO-Setup-0.6.3-x64.exe, with install-directory selection, Start menu and desktop shortcuts, and an uninstaller. Uninstall preserves application data. It retains the existing desktop application identity. The executable is unsigned.

Validation: app and desktop type checks, 100 app tests, 73 desktop tests, and browser integration checks at 1920×1080, 1366×768, 1280×800 and 900×650. Layout checks cover the full-height page, reachable last feed items, dock alignment, queue clearance, wrapped active lyrics, long titles, square artwork, absence of full-player main navigation, device controls, search, Night views and sign-in. CI installs and uninstalls the package on an isolated Windows runner and checks its version, application resources and Start menu shortcut. Actual playback/rendering on the user's PC still needs confirmation there.

0.6.3 fixes the top-right profile link inheriting pointer-events:none from the floating footer. The profile link now accepts pointer input, stays outside window drag handling and remains keyboard accessible. Browser checks click Profile → Account & connections at three window sizes after scrolling, and confirm that footer gaps still pass clicks through.
