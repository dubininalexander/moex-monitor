package com.moexmonitor.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "security_entities",
    indices = [
        Index(value = ["isin"], unique = true),
        Index(value = ["secid"]),
        Index(value = ["market"]),
    ]
)
data class SavedSecurityEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "isin")
    val isin: String,
    @ColumnInfo(name = "secid")
    val secid: String,
    @ColumnInfo(name = "short_name")
    val shortName: String,
    @ColumnInfo(name = "full_name")
    val fullName: String,
    @ColumnInfo(name = "type")
    val type: String,
    @ColumnInfo(name = "group_name")
    val group: String,
    @ColumnInfo(name = "market")
    val market: String,
    @ColumnInfo(name = "primary_board_id")
    val primaryBoardId: String?,
    @ColumnInfo(name = "market_price_board_id")
    val marketPriceBoardId: String?,
    @ColumnInfo(name = "effective_board_id")
    val effectiveBoardId: String,
    @ColumnInfo(name = "added_at")
    val addedAt: Long,
    @ColumnInfo(name = "last_resolved_at")
    val lastResolvedAt: Long,
)