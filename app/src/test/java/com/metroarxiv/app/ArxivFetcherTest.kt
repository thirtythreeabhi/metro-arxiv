package com.metroarxiv.app

import com.metroarxiv.app.network.ArxivFetcher
import org.junit.Assert.assertEquals
import org.junit.Test

class ArxivFetcherTest {

    @Test
    fun normalizeBaseArxivId_stripsVersionAndUrls() {
        assertEquals("2612.37726", ArxivFetcher.normalizeBaseArxivId("https://arxiv.org/abs/2612.37726v2"))
        assertEquals("2612.37726", ArxivFetcher.normalizeBaseArxivId("https://arxiv.org/pdf/2612.37726v1.pdf"))
        assertEquals("2612.37726", ArxivFetcher.normalizeBaseArxivId("https://arxiv.org/html/2612.37726"))
        assertEquals("cs/0601001", ArxivFetcher.normalizeBaseArxivId("http://arxiv.org/abs/cs/0601001v3"))
    }

    @Test
    fun normalizeWhitespace_collapsesNewlinesAndSpaces() {
        assertEquals("Hello world paper", ArxivFetcher.normalizeWhitespace("  Hello\n  world\t\tpaper  "))
    }

    @Test
    fun buildQueryUrl_defaultUsesAiAndLgWithPagination() {
        val url = ArxivFetcher.buildQueryUrl(category = null, start = 30, maxResults = 30)
        assertEquals(
            "https://export.arxiv.org/api/query?search_query=cat:cs.AI+OR+cat:cs.LG&sortBy=submittedDate&sortOrder=descending&start=30&max_results=30",
            url
        )
    }

    @Test
    fun buildQueryUrl_specificCategoryFiltersAndEncodes() {
        val url = ArxivFetcher.buildQueryUrl(category = "cs.CL", start = 60, maxResults = 25)
        assertEquals(
            "https://export.arxiv.org/api/query?search_query=cat:cs.CL&sortBy=submittedDate&sortOrder=descending&start=60&max_results=25",
            url
        )
    }
}
