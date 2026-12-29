package com.divitrack.app.data.repository

import androidx.room.withTransaction
import com.divitrack.app.data.local.DiviTrackDatabase
import com.divitrack.app.data.local.entity.DividendEntity
import com.divitrack.app.data.local.entity.HoldingEntity
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.domain.model.Holding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DividendRepository(
    private val database: DiviTrackDatabase
) {
    private val holdingDao = database.holdingDao()
    private val dividendDao = database.dividendDao()

    val holdingsFlow: Flow<List<Holding>> =
        holdingDao.observeAll().map { list -> list.map { it.toDomain() } }

    val dividendsFlow: Flow<List<DividendRecord>> =
        dividendDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getHoldingsOnce(): List<Holding> =
        holdingDao.getAllOnce().map { it.toDomain() }

    suspend fun getDividendsOnce(): List<DividendRecord> =
        dividendDao.getAllOnce().map { it.toDomain() }

    suspend fun getUpcomingRemindableOnce(): List<DividendRecord> =
        dividendDao.getUpcomingRemindableOnce().map { it.toDomain() }

    suspend fun upsertHolding(holding: Holding): Long {
        val now = System.currentTimeMillis()
        val entity = HoldingEntity.fromDomain(
            holding.copy(
                createdAt = if (holding.id == 0L) now else holding.createdAt,
                updatedAt = now
            )
        )
        return holdingDao.insert(entity)
    }

    suspend fun deleteHolding(id: Long) {
        holdingDao.deleteById(id)
    }

    suspend fun upsertDividend(record: DividendRecord): Long {
        val now = System.currentTimeMillis()
        val entity = DividendEntity.fromDomain(
            record.copy(
                createdAt = if (record.id == 0L) now else record.createdAt,
                updatedAt = now
            )
        )
        return dividendDao.insert(entity)
    }

    suspend fun deleteDividend(id: Long) {
        dividendDao.deleteById(id)
    }

    suspend fun replaceAllData(holdings: List<Holding>, dividends: List<DividendRecord>) {
        database.withTransaction {
            dividendDao.deleteAll()
            holdingDao.deleteAll()

            // Re-insert holdings and maintain ID mapping for linked dividend records
            val oldToNewHoldingId = mutableMapOf<Long, Long>()
            holdings.forEach { holding ->
                val insertedId = holdingDao.insert(
                    HoldingEntity.fromDomain(holding.copy(id = 0L))
                )
                if (holding.id != 0L) {
                    oldToNewHoldingId[holding.id] = insertedId
                }
            }

            val remappedDividends = dividends.map { rec ->
                val mappedHoldingId = rec.holdingId?.let { oldToNewHoldingId[it] }
                DividendEntity.fromDomain(
                    rec.copy(
                        id = 0L,
                        holdingId = mappedHoldingId
                    )
                )
            }
            if (remappedDividends.isNotEmpty()) {
                dividendDao.insertAll(remappedDividends)
            }
        }
    }

    suspend fun appendDividends(dividends: List<DividendRecord>) {
        if (dividends.isEmpty()) return
        val existingHoldings = holdingDao.getAllOnce()
        val holdingByKey = existingHoldings.associateBy { "${it.ticker.uppercase()}|${it.market.code}" }
        val entities = dividends.map { rec ->
            val matchedHoldingId = rec.holdingId
                ?: holdingByKey["${rec.ticker.uppercase()}|${rec.market.code}"]?.id
            DividendEntity.fromDomain(
                rec.copy(
                    id = 0L,
                    holdingId = matchedHoldingId
                )
            )
        }
        dividendDao.insertAll(entities)
    }

    suspend fun clearAllData() {
        database.withTransaction {
            dividendDao.deleteAll()
            holdingDao.deleteAll()
        }
    }
}
