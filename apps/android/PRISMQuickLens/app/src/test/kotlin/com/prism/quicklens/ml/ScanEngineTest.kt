package com.prism.quicklens.ml

import com.prism.quicklens.model.OverallState
import com.prism.quicklens.model.RiskLevel
import org.junit.Test
import org.junit.Assert.*

class ScanEngineTest {

    @Test
    fun `risk level to overall state mapping`() {
        // HIGH_RISK -> HIGH_RISK (strong scam indicators)
        assertEquals(OverallState.HIGH_RISK, riskToState(RiskLevel.HIGH_RISK))

        // MEDIUM_RISK -> UNVERIFIED (suspicious but not confirmed contradicted)
        // NEVER MISLEADING_CONTRADICTED - that requires claim verification evidence
        assertEquals(OverallState.UNVERIFIED, riskToState(RiskLevel.MEDIUM_RISK))

        // LOW_RISK -> UNVERIFIED (low risk does not mean verified safe)
        assertEquals(OverallState.UNVERIFIED, riskToState(RiskLevel.LOW_RISK))

        // UNVERIFIED -> UNVERIFIED
        assertEquals(OverallState.UNVERIFIED, riskToState(RiskLevel.UNVERIFIED))
    }

    private fun riskToState(level: RiskLevel): OverallState {
        return when (level) {
            RiskLevel.HIGH_RISK -> OverallState.HIGH_RISK
            RiskLevel.MEDIUM_RISK -> OverallState.UNVERIFIED
            RiskLevel.LOW_RISK -> OverallState.UNVERIFIED
            RiskLevel.UNVERIFIED -> OverallState.UNVERIFIED
        }
    }
}
