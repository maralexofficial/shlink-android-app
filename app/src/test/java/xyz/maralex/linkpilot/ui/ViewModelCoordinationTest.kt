package xyz.maralex.linkpilot.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewModelCoordinationTest {
    @Test
    fun requestGenerationOnlyAcceptsNewestToken() {
        val requests = RequestGeneration()
        val first = requests.next()
        val second = requests.next()

        assertFalse(requests.isCurrent(first))
        assertTrue(requests.isCurrent(second))
    }

    @Test
    fun operationGateAllowsOnlyOneReservationUntilReleased() {
        val gate = ViewModelOperationGate()

        assertTrue(gate.tryAcquire())
        assertFalse(gate.tryAcquire())
        gate.release()
        assertTrue(gate.tryAcquire())
        gate.release()
    }
}
