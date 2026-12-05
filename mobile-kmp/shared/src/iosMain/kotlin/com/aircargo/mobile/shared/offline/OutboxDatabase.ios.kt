package com.aircargo.mobile.shared.offline

import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.aircargo.mobile.shared.db.AirCargoDatabase

fun createOutboxRepository(nowEpochMillis: () -> Long): OutboxRepository {
    val driver = NativeSqliteDriver(AirCargoDatabase.Schema, DATABASE_NAME)
    return OutboxRepository(
        database = AirCargoDatabase(driver),
        payloadCipher = createPlatformPayloadCipher(),
        nowEpochMillis = nowEpochMillis,
    )
}

private const val DATABASE_NAME = "aircargo_mobile_outbox.db"