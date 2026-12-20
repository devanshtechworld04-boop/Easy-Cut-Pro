package com.easycutpro.editor

import com.easycutpro.editor.engine.AccessGate
import com.easycutpro.editor.engine.AccessTier
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    @Test
    fun accessGateUnlocksViaRewardedAdAndResetsAfterExport() {
        var pro = false
        val gate = AccessGate(isProSubscribed = { pro })

        assertTrue(gate.canUse("fx_1", AccessTier.FREE))
        assertFalse(gate.canUse("fx_2", AccessTier.PRO))

        gate.unlockByRewardedAd("fx_2")
        assertTrue(gate.canUse("fx_2", AccessTier.PRO))

        gate.resetAfterExport()
        assertFalse(gate.canUse("fx_2", AccessTier.PRO))

        pro = true
        assertTrue(gate.canUse("fx_2", AccessTier.PRO))
    }
}
