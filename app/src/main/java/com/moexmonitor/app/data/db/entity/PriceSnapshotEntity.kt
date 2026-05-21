package com.moexmonitor.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "price_snapshot",
    foreignKeys = [
        ForeignKey(
            entity = SavedSecurityEntity::class,
            parentColumns = ["id"],
            childColumns = ["security_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["security_id"]),
        Index(value = ["updated_at"]),
    ]
)
data class PriceSnapshotEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "security_id")
    val securityId: Long,
    @ColumnInfo(name = "last_price")
    val lastPrice: Double?,
    @ColumnInfo(name = "open_price")
    val openPrice: Double?,
    @ColumnInfo(name = "low_price")
    val lowPrice: Double?,
    @ColumnInfo(name = "high_price")
    val highPrice: Double?,
    @ColumnInfo(name = "change_percent")
    val changePercent: Double?,
    @ColumnInfo(name = "volume_today")
    val volumeToday: Long?,
    @ColumnInfo(name = "yield_value")
    val yield: Double?,
    @ColumnInfo(name = "effective_yield")
    val effectiveYield: Double?,
    @ColumnInfo(name = "coupon_value")
    val couponValue: Double?,
    @ColumnInfo(name = "next_coupon_date")
    val nextCouponDate: String?,
    @ColumnInfo(name = "accrued_interest")
    val accruedInterest: Double?,
    @ColumnInfo(name = "maturity_date")
    val maturityDate: String?,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
