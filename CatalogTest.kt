package com.easycutpro.editor

import com.easycutpro.editor.engine.AccessGate
import com.easycutpro.editor.engine.AccessTier
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    @Test
    fun accessGateWorks() {
        val gate = AccessGate(isProSubscribed = { false })
        assertTrue(gate.canUse("fx_001", AccessTier.FREE))
        assertFalse(gate.canUse("fx_002", AccessTier.PRO))
        gate.unlockByRewardedAd("fx_002")
        assertTrue(gate.canUse("fx_002", AccessTier.PRO))
        gate.resetAfterExport()
        assertFalse(gate.canUse("fx_002", AccessTier.PRO))
    }
}
