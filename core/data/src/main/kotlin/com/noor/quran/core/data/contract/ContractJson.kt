package com.noor.quran.core.data.contract

import kotlinx.serialization.json.Json

/**
 * How every contract file is decoded. Unknown fields are ignored and missing
 * optional fields take their defaults, because the web may add fields at any
 * time (docs/api/mobile-contract.md rule 2: additive changes only).
 */
internal val ContractJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}
