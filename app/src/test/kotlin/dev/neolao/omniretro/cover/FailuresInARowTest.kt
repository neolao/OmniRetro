package dev.neolao.omniretro.cover

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FailuresInARowTest {
    @Test
    fun `the third failure in a row is unreachable`() {
        val failures = FailuresInARow()
        assertNull(failures.failed())
        assertNull(failures.failed())
        assertEquals(FetchProblem.Unreachable, failures.failed())
    }

    @Test
    fun `the count starts again after the problem`() {
        val failures = FailuresInARow()
        repeat(3) { failures.failed() }
        assertNull(failures.failed())
    }

    @Test
    fun `a reset forgets the failures`() {
        val failures = FailuresInARow()
        failures.failed()
        failures.failed()
        failures.reset()
        assertNull(failures.failed())
    }

    @Test
    fun `an answer between failures resets the count`() {
        val failures = FailuresInARow()
        failures.problemAfter(Asked.NoAnswer)
        failures.problemAfter(Asked.NoAnswer)
        assertNull(failures.problemAfter(Asked.NotStored))
        assertNull(failures.problemAfter(Asked.NoAnswer))
    }

    @Test
    fun `three games without an answer in a row are unreachable`() {
        val failures = FailuresInARow()
        failures.problemAfter(Asked.NoAnswer)
        failures.problemAfter(Asked.NoAnswer)
        assertEquals(FetchProblem.Unreachable, failures.problemAfter(Asked.NoAnswer))
    }

    @Test
    fun `a problem is returned as it is and resets the count`() {
        val failures = FailuresInARow()
        failures.problemAfter(Asked.NoAnswer)
        assertEquals(FetchProblem.TooFast, failures.problemAfter(Asked.Problem(FetchProblem.TooFast)))
        failures.problemAfter(Asked.NoAnswer)
        assertNull(failures.problemAfter(Asked.NoAnswer))
    }

    @Test
    fun `a stored cover or a missing access is no failure`() {
        val failures = FailuresInARow()
        assertNull(failures.problemAfter(Asked.Stored))
        assertNull(failures.problemAfter(Asked.NoAccess))
    }
}
