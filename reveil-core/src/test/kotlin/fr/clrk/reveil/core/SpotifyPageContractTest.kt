package fr.clrk.reveil.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** A real Spotify embed page (2026-11-29, trimmed to two titles): the parser must keep reading it. */
class SpotifyPageContractTest {
    private val page = checkNotNull(javaClass.getResource("/spotify/embed-playlist.html")).readText()

    @Test
    fun `reads the name, cover and titles of a real Spotify page`() {
        val playlist = checkNotNull(SpotifyPage.parse(page))
        assertEquals("Today’s Top Hits", playlist.title)
        assertEquals("Spotify", playlist.owner)
        assertEquals("https://i.scdn.co/image/ab67706f00000002e348e0feea8739b7d101c3d2", playlist.cover)
        assertEquals(
            listOf(
                Track("sp_1o9mAOmNm3wT2NdyGV1Ard", "Babydoll · Jamie Miller"),
                Track("sp_3h5T5JypYU7huFiVYhv1dr", "BbY WOW · KAROL G, Judeline, rusowsky"),
            ),
            playlist.tracks,
        )
    }
}
