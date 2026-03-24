package com.t8rin.imagetoolbox.core.ui.utils.wallet

import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.solana.mobilewalletadapter.clientlib.protocol.JsonRpc20Client
import com.solana.mobilewalletadapter.clientlib.protocol.MobileWalletAdapterClient
import com.solana.mobilewalletadapter.clientlib.scenario.LocalAssociationIntentCreator
import com.solana.mobilewalletadapter.clientlib.scenario.LocalAssociationScenario
import com.solana.mobilewalletadapter.clientlib.scenario.Scenario
import com.t8rin.imagetoolbox.core.resources.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigInteger

data class WalletSession(
    val ownerWallet: String,
    val authToken: String?,
    val signedInPayload: String?,
    val publicKey: ByteArray
)

class SolanaWalletManager(
    private val activity: ComponentActivity
) {
    var session: WalletSession? by mutableStateOf(null)
        private set

    var isBusy: Boolean by mutableStateOf(false)
        private set

    val isSignedIn: Boolean get() = session?.signedInPayload?.isNotBlank() == true

    suspend fun ensureAuthorized(): WalletSession {
        session?.takeIf { it.ownerWallet.isNotBlank() }?.let { return it }
        return withAuthorizedWalletClient(session) { _, authorization -> authorization }
    }

    suspend fun ensureSignedIn(): WalletSession {
        val signedPayload = activity.getString(R.string.wallet_sign_in_message)
        return withAuthorizedWalletClient(session) { client, authorization ->
            val signed = withContext(Dispatchers.IO) {
                client.signMessages(
                    arrayOf(signedPayload.toByteArray()),
                    arrayOf(authorization.publicKey)
                ).get()
            }
            val payload = signed.signedPayloads.firstOrNull()?.let(::encodeBase58).orEmpty()
            authorization.copy(signedInPayload = payload).also { session = it }
        }
    }

    suspend fun signAndSendTransaction(
        transactionBase64: String,
        minContextSlot: Int?
    ): String {
        val authorization = ensureAuthorized()
        return withAuthorizedWalletClient(authorization) { client, nextAuthorization ->
            val signResult = withContext(Dispatchers.IO) {
                client.signAndSendTransactions(
                    arrayOf(Base64.decode(transactionBase64, Base64.DEFAULT)),
                    minContextSlot
                ).get()
            }
            session = nextAuthorization
            signResult.signatures.firstOrNull()?.let(::encodeBase58).orEmpty()
        }
    }

    fun openPayment(recipient: String, amount: String, splToken: String? = null) {
        val uri = buildString {
            append("solana:")
            append(recipient)
            append("?amount=")
            append(amount)
            if (!splToken.isNullOrBlank()) {
                append("&spl-token=")
                append(splToken)
            }
            append("&label=Solana%20Image")
        }
        activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
    }

    private suspend fun <T> withAuthorizedWalletClient(
        existingAuthorization: WalletSession?,
        action: suspend (MobileWalletAdapterClient, WalletSession) -> T
    ): T {
        if (!LocalAssociationIntentCreator.isWalletEndpointAvailable(activity.packageManager)) {
            throw IllegalStateException(activity.getString(R.string.wallet_not_available))
        }

        var scenario: LocalAssociationScenario? = null
        isBusy = true
        try {
            scenario = LocalAssociationScenario(Scenario.DEFAULT_CLIENT_TIMEOUT_MS)
            val clientFuture = scenario.start()

            withContext(Dispatchers.Main) {
                val intent = LocalAssociationIntentCreator.createAssociationIntent(
                    null,
                    scenario.getPort(),
                    scenario.getSession()
                )
                activity.startActivity(intent)
            }

            val client = withContext(Dispatchers.IO) { clientFuture.get() }
            val authorization = withContext(Dispatchers.IO) {
                val walletIdentityUri = Uri.parse(activity.getString(R.string.wallet_identity_uri))
                val walletIconUri = Uri.parse("icon.png")
                val authResult = if (existingAuthorization?.authToken.isNullOrBlank()) {
                    client.authorize(
                        walletIdentityUri,
                        walletIconUri,
                        activity.getString(R.string.app_name),
                        "mainnet-beta"
                    ).get()
                } else {
                    client.reauthorize(
                        walletIdentityUri,
                        walletIconUri,
                        activity.getString(R.string.app_name),
                        existingAuthorization!!.authToken!!
                    ).get()
                }
                val ownerWallet = authResult.accounts?.firstOrNull()?.publicKey?.let(::encodeBase58)
                    ?: authResult.publicKey?.let(::encodeBase58)
                    ?: existingAuthorization?.ownerWallet
                    ?: ""
                val publicKey = authResult.accounts?.firstOrNull()?.publicKey
                    ?: authResult.publicKey
                    ?: existingAuthorization?.publicKey
                    ?: byteArrayOf()
                if (ownerWallet.isBlank()) {
                    throw IllegalStateException(activity.getString(R.string.something_went_wrong))
                }
                WalletSession(
                    ownerWallet = ownerWallet,
                    authToken = authResult.authToken ?: existingAuthorization?.authToken,
                    signedInPayload = existingAuthorization?.signedInPayload,
                    publicKey = publicKey
                )
            }
            session = authorization
            return action(client, authorization)
        } catch (e: JsonRpc20Client.JsonRpc20RemoteException) {
            throw IllegalStateException(e.message ?: activity.getString(R.string.something_went_wrong))
        } finally {
            isBusy = false
            withContext(Dispatchers.IO) {
                scenario?.close()?.get()
            }
        }
    }

    private fun encodeBase58(input: ByteArray): String {
        if (input.isEmpty()) return ""
        var value = BigInteger(1, input)
        val result = StringBuilder()
        val alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
        while (value > BigInteger.ZERO) {
            val divRem = value.divideAndRemainder(BigInteger.valueOf(58L))
            result.append(alphabet[divRem[1].toInt()])
            value = divRem[0]
        }
        for (b in input) {
            if (b.toInt() == 0) {
                result.append(alphabet[0])
            } else {
                break
            }
        }
        return result.reverse().toString()
    }
}
