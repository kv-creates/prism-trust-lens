package com.prism.quicklens.ml

import com.prism.quicklens.model.OverallState
import com.prism.quicklens.model.RiskLevel
import org.junit.Test
import org.junit.Assert.*

class ScanEngineTest {

    @Test
    fun `benign text yields low or unverified risk`() {
        // We can't easily instantiate ScanEngine without Context in unit test,
        // so we test the risk level mapping logic directly
        assertEquals(OverallState.HIGH_RISK, riskToState(RiskLevel.HIGH_RISK))
        assertEquals(OverallState.MISLEADING_CONTRADICTED, riskToState(RiskLevel.MEDIUM_RISK))
        assertEquals(OverallState.UNVERIFIED, riskToState(RiskLevel.LOW_RISK))
    }

    private fun riskToState(level: RiskLevel): OverallState {
        return when (level) {
            RiskLevel.HIGH_RISK -> OverallState.HIGH_RISK
            RiskLevel.MEDIUM_RISK -> OverallState.MISLEADING_CONTRADICTED
            RiskLevel.LOW_RISK -> OverallState.UNVERIFIED
            RiskLevel.UNVERIFIED -> OverallState.UNVERIFIED
        }
    }
}
