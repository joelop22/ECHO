package com.opentune.ui.components

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser

/** ECHO's three capsule bars, shared by the launcher, splash and in-app mark. */
internal const val MARK_VIEWPORT = 108f
internal val MARK_PATH_DATA: String = "M27.35,36H80.65A5.35,5.35 0,0 1,80.65 46.7H27.35A5.35,5.35 0,0 1,27.35 36Z M27.35,49H59.65A5.35,5.35 0,0 1,59.65 59.7H27.35A5.35,5.35 0,0 1,27.35 49Z M27.35,62H80.65A5.35,5.35 0,0 1,80.65 72.7H27.35A5.35,5.35 0,0 1,27.35 62Z"
internal fun markPath(): Path = PathParser().parsePathString(MARK_PATH_DATA).toPath()
