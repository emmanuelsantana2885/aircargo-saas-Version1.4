package com.aircargo.mobile.shared.wire

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Reads a decimal the backend may emit either as a JSON number (`BigDecimal`
 * default in Jackson) or as a JSON string, and keeps it as a nullable [String]
 * so the tablet never loses precision nor the distinction between "0" and
 * "unknown".
 *
 * Without this, decoding a receipt or ULD whose weights come as numbers throws
 * a `SerializationException` because `String?` does not accept a JSON number.
 */
@OptIn(ExperimentalSerializationApi::class)
object LenientDecimalStringSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor(
        "com.aircargo.mobile.shared.wire.LenientDecimalString",
        PrimitiveKind.STRING,
    )

    override fun deserialize(decoder: Decoder): String? {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeString()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return null
        return element.jsonPrimitive.contentOrNull?.takeIf { it.isNotBlank() }
    }

    override fun serialize(encoder: Encoder, value: String?) {
        val jsonEncoder = encoder as? JsonEncoder
        if (jsonEncoder == null) {
            if (value == null) {
                encoder.encodeNull()
            } else {
                encoder.encodeString(value)
            }
            return
        }
        jsonEncoder.encodeJsonElement(value?.let { JsonPrimitive(it) } ?: JsonNull)
    }
}
