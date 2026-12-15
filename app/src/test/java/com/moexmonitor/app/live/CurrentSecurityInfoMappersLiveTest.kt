package com.moexmonitor.app.live

import com.moexmonitor.app.data.api.moex.dto.BondResponse
import com.moexmonitor.app.data.api.moex.dto.ShareResponse
import com.moexmonitor.app.data.api.moex.mapper.RawCurrentSecurityResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToCurrentBondMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToCurrentShareMapper
import com.moexmonitor.app.testing.MoexTestApiFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrentSecurityInfoMappersLiveTest {
    private val apiService = MoexTestApiFactory.apiService

    @Test
    fun mapCurrentShareInfo_returnsCurrentShareResponse_forSber() = runBlocking {
        val result = fetchCurrentShareResponse(boardId = "TQBR", secId = "SBER")

        assertEquals("SBER", result.secid)
        assertEquals("TQBR", result.boardId)
        assertEquals("RU0009029540", result.isin)
        assertNotNull(result.last)
    }

    @Test
    fun mapCurrentBondInfo_returnsCurrentBondResponse_forOfz() = runBlocking {
        val result = fetchCurrentBondResponse(boardId = "TQOB", secId = "SU26248RMFS3")

        assertEquals("SU26248RMFS3", result.secid)
        assertEquals("TQOB", result.boardId)
        assertEquals("RU000A108EH4", result.isin)
        assertNotNull(result.effectiveYield)
    }

    @Test
    fun mapCurrentBondInfo_returnsCurrentBondResponse_forCorporateBond() = runBlocking {
        val result = fetchCurrentBondResponse(boardId = "TQCB", secId = "RU000A10DS74")

        assertEquals("RU000A10DS74", result.secid)
        assertEquals("TQCB", result.boardId)
        assertEquals("RU000A10DS74", result.isin)
        assertNotNull(result.effectiveYield)
    }

    private suspend fun fetchCurrentShareResponse(boardId: String, secId: String): ShareResponse {
        val response = apiService.getCurrentShareInfo(boardId = boardId, secId = secId)

        assertTrue(
            "Expected successful MOEX share response for $secId/$boardId, got ${response.code()}",
            response.isSuccessful,
        )
        val body = requireNotNull(response.body()) { "MOEX share response body is null for $secId/$boardId" }

        val raw = RawCurrentSecurityResponseMapper.bodyResponseToRaw(body)
        return RawToCurrentShareMapper.rawToCurrentShare(raw)
    }

    private suspend fun fetchCurrentBondResponse(boardId: String, secId: String): BondResponse {
        val response = apiService.getCurrentBondInfo(boardId = boardId, secId = secId)

        assertTrue(
            "Expected successful MOEX bond response for $secId/$boardId, got ${response.code()}",
            response.isSuccessful,
        )
        val body = requireNotNull(response.body()) { "MOEX bond response body is null for $secId/$boardId" }

        val raw = RawCurrentSecurityResponseMapper.bodyResponseToRaw(body)
        return RawToCurrentBondMapper.rawToCurrentBond(raw)
    }
}

