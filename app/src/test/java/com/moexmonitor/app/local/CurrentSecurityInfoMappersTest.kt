package com.moexmonitor.app.local

import com.moexmonitor.app.data.api.moex.dto.BondResponse
import com.moexmonitor.app.data.api.moex.dto.ShareResponse
import com.moexmonitor.app.data.api.moex.mapper.RawCurrentSecurityResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToCurrentBondMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToCurrentShareMapper
import com.moexmonitor.app.testing.MoexMockWebServerTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrentSecurityInfoMappersTest : MoexMockWebServerTest() {

    @Test
    fun mapCurrentShareInfo_returnsCurrentShareResponse_forSber() = runBlocking {
        enqueueFixture("current_share_sber.json")

        val result = fetchCurrentShareResponse(boardId = "TQBR", secId = "SBER")

        assertEquals("SBER", result.secid)
        assertEquals("TQBR", result.boardId)
        assertEquals("RU0009029540", result.isin)
        assertNotNull(result.last)
        assertEquals(
            "/iss/engines/stock/markets/shares/boards/TQBR/securities/SBER.json?iss.meta=off",
            takeRequestPath(),
        )
    }

    @Test
    fun mapCurrentBondInfo_returnsCurrentBondResponse_forOfz() = runBlocking {
        enqueueFixture("current_bond_ofz.json")

        val result = fetchCurrentBondResponse(boardId = "TQOB", secId = "SU26248RMFS3")

        assertEquals("SU26248RMFS3", result.secid)
        assertEquals("TQOB", result.boardId)
        assertEquals("RU000A108EH4", result.isin)
        assertNotNull(result.effectiveYield)
        assertEquals(
            "/iss/engines/stock/markets/bonds/boards/TQOB/securities/SU26248RMFS3.json?iss.meta=off",
            takeRequestPath(),
        )
    }

    @Test
    fun mapCurrentBondInfo_returnsCurrentBondResponse_forCorporateBond() = runBlocking {
        enqueueFixture("current_bond_corporate.json")

        val result = fetchCurrentBondResponse(boardId = "TQCB", secId = "RU000A10DS74")

        assertEquals("RU000A10DS74", result.secid)
        assertEquals("TQCB", result.boardId)
        assertEquals("RU000A10DS74", result.isin)
        assertNotNull(result.effectiveYield)
        assertEquals(
            "/iss/engines/stock/markets/bonds/boards/TQCB/securities/RU000A10DS74.json?iss.meta=off",
            takeRequestPath(),
        )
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
