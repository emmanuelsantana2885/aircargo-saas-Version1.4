package com.aircargo.mobile.shared.scanning

interface ScanningService {
    suspend fun flights(accessToken: String): ScanApiResult<List<FlightSummary>>
    suspend fun createUld(accessToken: String, command: UldCreateCommand, idempotencyKey: String): ScanApiResult<UldRecord>
    suspend fun updateSeal(accessToken: String, command: UldSealUpdateCommand): ScanApiResult<UldRecord>
    suspend fun lookup(accessToken: String, code: String, uldId: String?): ScanApiResult<ScanLookup>
    suspend fun scanPiece(accessToken: String, command: ScanPieceCommand, idempotencyKey: String): ScanApiResult<ScanPieceResponse>
    suspend fun undoLastPiece(accessToken: String, uldId: String, mawbId: String): ScanApiResult<Boolean>
}