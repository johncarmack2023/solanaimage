/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the Apache License
 * along with this program.  If not, see <http://www.apache.org/licenses/LICENSE-2.0>.
 */

package com.t8rin.imagetoolbox.feature.root.presentation

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.wallet.LocalSolanaWalletManager
import com.t8rin.imagetoolbox.core.ui.utils.wallet.SolanaWalletManager
import com.t8rin.imagetoolbox.core.ui.utils.provider.ImageToolboxCompositionLocals
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.feature.root.presentation.components.RootDialogs
import com.t8rin.imagetoolbox.feature.root.presentation.components.ScreenSelector
import com.t8rin.imagetoolbox.feature.root.presentation.components.utils.uiSettingsState
import com.t8rin.imagetoolbox.feature.root.presentation.screenLogic.RootComponent
import kotlinx.coroutines.launch

@Composable
fun RootContent(
    component: RootComponent
) {
    val stack by component.childStack.subscribeAsState()
    val activity = LocalActivity.current as? androidx.activity.ComponentActivity
    val walletManager = remember(activity) {
        activity?.let(::SolanaWalletManager)
    }
    val scope = rememberCoroutineScope()

    ImageToolboxCompositionLocals(
        settingsState = component.uiSettingsState(),
        filterPreviewModel = component.filterPreviewModel,
        canSetDynamicFilterPreview = component.canSetDynamicFilterPreview,
        currentScreen = stack.items.lastOrNull()?.configuration
    ) {
        CompositionLocalProvider(
            LocalSolanaWalletManager provides walletManager
        ) {
            ScreenSelector(component)

            RootDialogs(component)

            if (walletManager != null && !walletManager.isSignedIn) {
                EnhancedAlertDialog(
                    visible = true,
                    onDismissRequest = {},
                    title = { Text(text = stringResource(R.string.wallet_required_title)) },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = stringResource(R.string.wallet_required_sub))
                            walletManager.session?.ownerWallet?.takeIf { it.isNotBlank() }?.let {
                                Text(text = stringResource(R.string.wallet_connected_as, it))
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                scope.launch {
                                    walletManager.ensureSignedIn()
                                }
                            },
                            enabled = !walletManager.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (walletManager.session == null) R.string.wallet_connect else R.string.wallet_sign_in
                                )
                            )
                        }
                    }
                )
            }
        }
    }
}
