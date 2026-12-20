package com.easycutpro.editor.engine

enum class AccessTier { FREE, PRO }

class AccessGate(
    private val isProSubscribed: () -> Boolean,
    private val rewardedUnlockedIds: MutableSet<String> = mutableSetOf()
) {
    fun canUse(assetId: String, tier: AccessTier): Boolean {
        if (tier == AccessTier.FREE) return true
        if (isProSubscribed()) return true
        return rewardedUnlockedIds.contains(assetId)
    }

    fun unlockByRewardedAd(assetId: String) {
        rewardedUnlockedIds.add(assetId)
    }

    fun resetAfterExport() {
        if (!isProSubscribed()) rewardedUnlockedIds.clear()
    }

    companion object {
        const val PRO_MONTHLY_INR = 149
        const val PRO_YEARLY_INR = 999
    }
}
