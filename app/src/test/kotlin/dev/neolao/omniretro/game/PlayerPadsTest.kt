package dev.neolao.omniretro.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPadsTest {
    @Test
    fun `gives the ports 0 and 1 to pads numbered 1 and 2`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2))

        assertEquals(0, pads.portOf(10))
        assertEquals(1, pads.portOf(11))
    }

    @Test
    fun `the remaining pad becomes port 0 when pad 1 is removed`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2))
        pads.sync(mapOf(11 to 2))

        assertEquals(0, pads.portOf(11))
    }

    @Test
    fun `a handheld lets only the first of pads 2 and 3 play`() {
        val pads = PlayerPads(1)
        pads.sync(mapOf(10 to 2, 11 to 3))

        assertEquals(0, pads.portOf(10))
        assertNull(pads.portOf(11))
    }

    @Test
    fun `a third pad of a home console has no port`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2, 12 to 3))

        assertNull(pads.portOf(12))
    }

    @Test
    fun `an unnumbered or unknown device has no port`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 0, 11 to -1))

        assertNull(pads.portOf(10))
        assertNull(pads.portOf(11))
        assertNull(pads.portOf(99))
    }

    @Test
    fun `a pad no longer numbered loses its port`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1))
        pads.sync(mapOf(10 to 0))

        assertNull(pads.portOf(10))
    }

    @Test
    fun `a pad gone is dropped by the next sync`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2))
        pads.sync(mapOf(11 to 2))

        assertNull(pads.portOf(10))
        assertEquals(0, pads.portOf(11))
    }

    @Test
    fun `a pad back under a new id keeps the ranks`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2))
        pads.sync(mapOf(11 to 2))
        pads.sync(mapOf(11 to 2, 20 to 1))

        assertEquals(0, pads.portOf(20))
        assertEquals(1, pads.portOf(11))
    }

    @Test
    fun `sync tells when a connected pad changed port`() {
        val pads = PlayerPads(2)
        assertFalse(pads.sync(mapOf(11 to 2)).portChanged)
        assertTrue(pads.sync(mapOf(10 to 1, 11 to 2)).portChanged)
    }

    @Test
    fun `sync tells a pad leaving moved the other ones`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2))

        assertTrue(pads.sync(mapOf(11 to 2)).portChanged)
    }

    @Test
    fun `sync tells nothing changed for the same pads or a pad beyond the players`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2))

        assertFalse(pads.sync(mapOf(10 to 1, 11 to 2)).portChanged)
        assertFalse(pads.sync(mapOf(10 to 1, 11 to 2, 12 to 3)).portChanged)
    }

    @Test
    fun `sync names the player whose pad left`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2))

        assertEquals(listOf(2), pads.sync(mapOf(10 to 1)).lostPlayers)
    }

    @Test
    fun `sync names the players of every pad that left in rank order`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2))

        assertEquals(listOf(1, 2), pads.sync(emptyMap()).lostPlayers)
    }

    @Test
    fun `sync names nobody for a pad without a port leaving`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2, 12 to 3, 13 to 0))

        assertEquals(emptyList<Int>(), pads.sync(mapOf(10 to 1, 11 to 2)).lostPlayers)
    }

    @Test
    fun `sync names nobody for the same pads`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2))

        assertEquals(emptyList<Int>(), pads.sync(mapOf(10 to 1, 11 to 2)).lostPlayers)
    }
}

class PlayerPadsDeviceOfTest {
    @Test
    fun `gives the device of the port`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2))

        assertEquals(10, pads.deviceOf(0))
        assertEquals(11, pads.deviceOf(1))
    }

    @Test
    fun `gives no device beyond the players`() {
        val pads = PlayerPads(1)
        pads.sync(mapOf(10 to 1, 11 to 2))

        assertNull(pads.deviceOf(1))
    }

    @Test
    fun `gives no device for a port without pad`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1))

        assertNull(pads.deviceOf(1))
        assertNull(pads.deviceOf(-1))
    }
}

class PlayerPadsPlayersTest {
    @Test
    fun `four pads play the four ports`() {
        val pads = PlayerPads(4)
        pads.sync(mapOf(10 to 1, 11 to 2, 12 to 3, 13 to 4))

        assertEquals(listOf(0, 1, 2, 3), listOf(10, 11, 12, 13).map { pads.portOf(it) })
    }

    @Test
    fun `a fifth pad has no port`() {
        val pads = PlayerPads(4)
        pads.sync(mapOf(10 to 1, 11 to 2, 12 to 3, 13 to 4, 14 to 5))

        assertNull(pads.portOf(14))
        assertNull(pads.deviceOf(4))
    }

    @Test
    fun `raising the players gives the third pad a port without telling a change`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2, 12 to 3))

        val portLost = pads.changePlayers(4)

        assertEquals(2, pads.portOf(12))
        assertFalse(portLost)
    }

    @Test
    fun `lowering the players takes the port of the pads beyond and tells it`() {
        val pads = PlayerPads(4)
        pads.sync(mapOf(10 to 1, 11 to 2, 12 to 3, 13 to 4))

        val portLost = pads.changePlayers(2)

        assertNull(pads.portOf(12))
        assertNull(pads.portOf(13))
        assertEquals(1, pads.portOf(11))
        assertTrue(portLost)
    }

    @Test
    fun `keeping the players tells no change`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2))

        assertFalse(pads.changePlayers(2))
    }

    @Test
    fun `a third pad leaving with two players loses nothing`() {
        val pads = PlayerPads(2)
        pads.sync(mapOf(10 to 1, 11 to 2, 12 to 3))

        val change = pads.sync(mapOf(10 to 1, 11 to 2))

        assertEquals(emptyList<Int>(), change.lostPlayers)
        assertFalse(change.portChanged)
    }

    @Test
    fun `a third pad leaving with four players loses player 3`() {
        val pads = PlayerPads(4)
        pads.sync(mapOf(10 to 1, 11 to 2, 12 to 3))

        assertEquals(listOf(3), pads.sync(mapOf(10 to 1, 11 to 2)).lostPlayers)
    }
}
