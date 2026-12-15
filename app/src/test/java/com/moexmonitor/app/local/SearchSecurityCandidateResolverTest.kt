package com.moexmonitor.app.local

import com.moexmonitor.app.data.api.moex.dto.SearchSecurityCandidate
import com.moexmonitor.app.data.api.moex.mapper.RawSecurityResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToSearchSecurityMapper
import com.moexmonitor.app.data.api.moex.mapper.SearchSecurityCandidateResolver
import com.moexmonitor.app.testing.MoexMockWebServerTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchSecurityCandidateResolverTest : MoexMockWebServerTest() {

    @Test
    fun findBestCandidate_returnsCandidate_forShareIsin() = runBlocking {
        enqueueFixture("securities_share_sber.json")

        val candidate = fetchBestCandidate("RU0009029540")

        assertNotNull(candidate)
        assertEquals("RU0009029540", candidate?.isin)
        assertEquals("SBER", candidate?.secid)
        assertEquals("TQBR", candidate?.primaryBoardId)
        assertEquals(
            "/iss/securities.json?q=RU0009029540&iss.meta=off",
            takeRequestPath(),
        )
    }

    @Test
    fun findBestCandidate_returnsCandidate_forOfzBondIsin() = runBlocking {
        enqueueFixture("securities_bond_ofz.json")

        val candidate = fetchBestCandidate("RU000A108EH4")

        assertNotNull(candidate)
        assertEquals("RU000A108EH4", candidate?.isin)
        assertEquals("SU26248RMFS3", candidate?.secid)
        assertEquals("TQOB", candidate?.primaryBoardId)
        assertEquals(
            "/iss/securities.json?q=RU000A108EH4&iss.meta=off",
            takeRequestPath(),
        )
    }

    @Test
    fun findBestCandidate_returnsCandidate_forCorporateBondIsin() = runBlocking {
        enqueueFixture("securities_bond_corporate.json")

        val candidate = fetchBestCandidate("RU000A10DS74")

        assertNotNull(candidate)
        assertEquals("RU000A10DS74", candidate?.isin)
        assertEquals("RU000A10DS74", candidate?.secid)
        assertEquals("TQCB", candidate?.primaryBoardId)
        assertEquals(
            "/iss/securities.json?q=RU000A10DS74&iss.meta=off",
            takeRequestPath(),
        )
    }

    private suspend fun fetchBestCandidate(isin: String): SearchSecurityCandidate? {
        val response = apiService.getBaseInfoByIsin(isin = isin)

        assertTrue("Expected successful MOEX response for $isin, got ${response.code()}", response.isSuccessful)
        val body = requireNotNull(response.body()) { "MOEX response body is null for $isin" }

        val raw = RawSecurityResponseMapper.bodyResponseToRaw(body)
        val candidates = RawToSearchSecurityMapper.rawToSearch(raw)

        assertTrue("Expected non-empty search candidates for $isin", candidates.isNotEmpty())

        return SearchSecurityCandidateResolver.findBestCandidate(isin, candidates)
    }
}
