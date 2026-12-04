package com.jayveerraj.tv.app.utils

import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.dark_mode
import com.jayveerraj.tv.resources.light_mode
import com.jayveerraj.tv.resources.system_default
import org.jetbrains.compose.resources.StringResource

enum class Theme(val title: StringResource) {
    SYSTEM_DEFAULT(Res.string.system_default),
    LIGHT_MODE(Res.string.light_mode),
    DARK_MODE(Res.string.dark_mode)
}

const val DATA_STORE_FILE_NAME = "setting.preferences_pb"
