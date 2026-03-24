package com.t8rin.imagetoolbox.feature.settings.presentation.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem

@Composable
fun AppWebSettingItem(
    shape: Shape = ShapeDefaults.center,
    modifier: Modifier = Modifier.padding(horizontal = 8.dp)
) {
    val linkHandler = LocalUriHandler.current
    val url = stringResource(R.string.app_web_url)
    val notConfiguredMessage = stringResource(R.string.app_web_not_configured)

    PreferenceItem(
        shape = shape,
        modifier = modifier,
        title = stringResource(R.string.app_web),
        subtitle = stringResource(R.string.app_web_sub),
        startIcon = Icons.Outlined.Language,
        onClick = {
            if (url.isBlank()) {
                AppToastHost.showToast(notConfiguredMessage)
            } else {
                linkHandler.openUri(url)
            }
        }
    )
}
