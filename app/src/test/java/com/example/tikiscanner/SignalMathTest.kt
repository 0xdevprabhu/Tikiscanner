package com.example.tikiscanner

import com.example.tikiscanner.data.model.SignalMath
import com.example.tikiscanner.data.model.SignalQualityTier
import org.junit.Assert.assertEquals
import org.junit.Test

class SignalMathTest {

    @Test
    fun wifiRssiQualityAndTiersAreAccurate() {
        assertEquals(0, SignalMath.rssiToQualityPercent(null))
        assertEquals(100, SignalMath.rssiToQualityPercent(-45))
        assertEquals(0, SignalMath.rssiToQualityPercent(-100))

        assertEquals(SignalQualityTier.EXCELLENT, SignalMath.tierForDbm(-48, isCellular = false))
        assertEquals(SignalQualityTier.GOOD, SignalMath.tierForDbm(-62, isCellular = false))
        assertEquals(SignalQualityTier.FAIR, SignalMath.tierForDbm(-74, isCellular = false))
        assertEquals(SignalQualityTier.WEAK, SignalMath.tierForDbm(-88, isCellular = false))
        assertEquals(SignalQualityTier.OFFLINE, SignalMath.tierForDbm(null, isCellular = false))
    }

    @Test
    fun cellularQualityAndFrequencyMappingAreAccurate() {
        assertEquals(100, SignalMath.cellularDbmToQualityPercent(-70))
        assertEquals(0, SignalMath.cellularDbmToQualityPercent(-125))
        assertEquals(SignalQualityTier.EXCELLENT, SignalMath.tierForDbm(-80, isCellular = true))
        assertEquals(SignalQualityTier.WEAK, SignalMath.tierForDbm(-118, isCellular = true))

        assertEquals(1, SignalMath.frequencyToChannel(2412))
        assertEquals(36, SignalMath.frequencyToChannel(5180))
        assertEquals("2.4 GHz", SignalMath.frequencyToBandLabel(2437))
        assertEquals("5 GHz", SignalMath.frequencyToBandLabel(5200))
        assertEquals("6 GHz", SignalMath.frequencyToBandLabel(6115))
    }
}
