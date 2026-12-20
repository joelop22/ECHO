### TV 0.6.1 stability patch

The TV package now ships as an R8-optimized release, signed with the retained TV key so it installs over 0.6.0. Phone and Windows stay on 0.6.0. TV artwork cache and audio buffers have bounded heap budgets; audio is capped at 4–24 MB according to the process heap, with a smaller back buffer and a separately bounded quality-upgrade player. Lazy shelves restore only mounted focus targets, without pinning recycled cards. Existing page/Back focus restoration remains in place.

Appearance → Performance mode is enabled automatically on low-RAM / small-heap TVs and can be changed manually. It uses smaller decoded covers and static, sharp surrounding lyrics while preserving the Cinema layout and all Night views. Settings → About → Diagnostics now shows heap usage, Android's most recent process-exit reason where available, and a sanitized last Java crash (exception type and source frames only). No report is uploaded automatically.

The navigation churn regression checks and build checks do not establish a cause for the reported physical-TV crash. Real-device browsing while music plays, memory-pressure recovery, network stalls and vendor graphics behavior still require verification on the affected custom Android 13 board.

The TV build pins R8 9.1.29 to read Kotlin 2.4 metadata, following https://developer.android.com/build/kotlin-support. Shelf history retains only live attached controls and drops disposed requesters.
