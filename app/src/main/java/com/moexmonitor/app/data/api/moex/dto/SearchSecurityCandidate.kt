package com.moexmonitor.app.data.api.moex.dto

data class SearchSecurityCandidate(
    var secid: String?,
    var shortname: String?,
    var name: String?,
    var isin: String?,
    var isTraded: Int?,
    var type: String?,
    var group: String?,
    var primaryBoardId: String?,
    var marketPriceBoardId: String?,
)
