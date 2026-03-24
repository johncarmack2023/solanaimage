package com.t8rin.imagetoolbox.core.ui.utils.wallet

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class UploadFunding(
    val transactionBase64: String,
    val minContextSlot: Int?
)

data class PreparedMint(
    val transactionBase64: String,
    val mintAddress: String,
    val minContextSlot: Int?
)

class NftBackendClient(
    baseUrl: String,
    private val client: OkHttpClient = defaultClient()
) {
    private val base = baseUrl.trimEnd('/')
    private val pngMediaType = "image/png".toMediaType()
    private val jsonMediaType = "application/json".toMediaType()

    fun buildMetadataPayload(
        title: String,
        symbol: String,
        description: String,
        imageUrl: String,
        sellerFeeBps: Int
    ): String = JSONObject()
        .put("name", title)
        .put("symbol", symbol)
        .put("description", description)
        .put("image", imageUrl)
        .put("seller_fee_basis_points", sellerFeeBps)
        .put("attributes", JSONArray())
        .put(
            "properties",
            JSONObject()
                .put("category", "image")
                .put(
                    "files",
                    JSONArray().put(
                        JSONObject()
                            .put("uri", imageUrl)
                            .put("type", "image/png")
                    )
                )
        )
        .toString()

    fun prepareUploadFunding(ownerWallet: String, bytesLength: Long): UploadFunding {
        val request = Request.Builder()
            .url("$base/nft/prepare-upload-funding")
            .post(
                JSONObject()
                    .put("owner_wallet", ownerWallet)
                    .put("bytes_length", bytesLength)
                    .toString()
                    .toRequestBody(jsonMediaType)
            )
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            check(response.isSuccessful) { body.ifBlank { "Upload funding preparation failed" } }
            val data = JSONObject(body)
            return UploadFunding(
                transactionBase64 = data.getString("transaction"),
                minContextSlot = data.optIntOrNull("min_context_slot")
            )
        }
    }

    fun uploadImage(file: File, ownerWallet: String, fundingSignature: String): String {
        val request = Request.Builder()
            .url("$base/nft/upload-image")
            .header("X-Owner-Wallet", ownerWallet)
            .header("X-Funding-Signature", fundingSignature)
            .post(file.asRequestBody(pngMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            check(response.isSuccessful) { body.ifBlank { "Image upload failed" } }
            return JSONObject(body).getString("image_url")
        }
    }

    fun uploadMetadata(metadataPayload: String, ownerWallet: String, fundingSignature: String): String {
        val request = Request.Builder()
            .url("$base/nft/upload-metadata")
            .header("X-Owner-Wallet", ownerWallet)
            .header("X-Funding-Signature", fundingSignature)
            .post(metadataPayload.toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            check(response.isSuccessful) { body.ifBlank { "Metadata upload failed" } }
            return JSONObject(body).getString("metadata_url")
        }
    }

    fun prepareMint(
        metadataUrl: String,
        title: String,
        symbol: String,
        sellerFeeBps: Int,
        ownerWallet: String
    ): PreparedMint {
        val request = Request.Builder()
            .url("$base/nft/prepare-mint")
            .post(
                JSONObject()
                    .put("metadata_url", metadataUrl)
                    .put("name", title)
                    .put("symbol", symbol)
                    .put("seller_fee_basis_points", sellerFeeBps)
                    .put("owner_wallet", ownerWallet)
                    .toString()
                    .toRequestBody(jsonMediaType)
            )
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            check(response.isSuccessful) { body.ifBlank { "Mint preparation failed" } }
            val data = JSONObject(body)
            return PreparedMint(
                transactionBase64 = data.getString("transaction"),
                mintAddress = data.optString("mint_address"),
                minContextSlot = data.optIntOrNull("min_context_slot")
            )
        }
    }

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key) else null

    companion object {
        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .callTimeout(150, TimeUnit.SECONDS)
            .build()
    }
}
