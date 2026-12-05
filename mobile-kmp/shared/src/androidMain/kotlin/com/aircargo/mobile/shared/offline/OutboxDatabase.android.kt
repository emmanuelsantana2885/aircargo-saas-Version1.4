package com.aircargo.mobile.shared.offline

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.aircargo.mobile.shared.db.AirCargoDatabase

fun createOutboxRepository(context: Context, nowEpochMillis: () -> Long): OutboxRepository {
    val driver = AndroidSqliteDriver(
        schema = AirCargoDatabase.Schema,
        context = context.applicationContext,
        name = DATABASE_NAME,
    )
    return OutboxRepository(
        database = AirCargoDatabase(driver),
        payloadCipher = createPlatformPayloadCipher(),
        nowEpochMillis = nowEpochMillis,
    )
}

private const val DATABASE_NAME = "aircargo_mobile_outbox.db"