package com.example.data.model

enum class AppLanguage(val code: String, val displayLabel: String) {
    EN("en", "English"),
    BN("bn", "বাংলা"),
}

enum class NetworkMode(
    val id: String,
    val badge: String,
    val titleEn: String,
    val titleBn: String,
    val radioInfoOption: String,
    val fallbackOption: String,
    val summaryEn: String,
    val summaryBn: String,
    val hasCallDropRisk: Boolean,
    val batteryFriendly: Boolean,
) {
    ONLY_4G(
        id = "ONLY_4G",
        badge = "4G",
        titleEn = "Only 4G",
        titleBn = "শুধু 4G",
        radioInfoOption = "LTE only",
        fallbackOption = "LTE/UMTS auto (PRL)",
        summaryEn = "Locks data on LTE to stop 3G/2G drops",
        summaryBn = "3G/2G ড্রপ বন্ধ করে শুধু LTE রাখে",
        hasCallDropRisk = true,
        batteryFriendly = false,
    ),
    ONLY_5G(
        id = "ONLY_5G",
        badge = "5G",
        titleEn = "Only 5G",
        titleBn = "শুধু 5G",
        radioInfoOption = "NR only",
        fallbackOption = "NR/LTE",
        summaryEn = "Forces 5G Standalone NR when available",
        summaryBn = "উপলব্ধ থাকলে শুধু 5G NR লক করে",
        hasCallDropRisk = true,
        batteryFriendly = false,
    ),
    ONLY_3G(
        id = "ONLY_3G",
        badge = "3G",
        titleEn = "Only 3G",
        titleBn = "শুধু 3G",
        radioInfoOption = "WCDMA only",
        fallbackOption = "WCDMA preferred",
        summaryEn = "Stable voice & fallback data saving",
        summaryBn = "ভয়েস কল ও মাঝারি ব্যাটারি সেভিং",
        hasCallDropRisk = false,
        batteryFriendly = true,
    ),
    ONLY_2G(
        id = "ONLY_2G",
        badge = "2G",
        titleEn = "Only 2G",
        titleBn = "শুধু 2G",
        radioInfoOption = "GSM only",
        fallbackOption = "GSM/WCDMA auto",
        summaryEn = "Maximum battery life for calls & standby",
        summaryBn = "কল ও স্ট্যান্ডবাইয়ে সর্বোচ্চ ব্যাটারি সেভ",
        hasCallDropRisk = false,
        batteryFriendly = true,
    ),
    AUTO_2G_3G_4G(
        id = "AUTO_2G_3G_4G",
        badge = "2-4G",
        titleEn = "2G-3G-4G",
        titleBn = "2G-3G-4G অটো",
        radioInfoOption = "LTE/WCDMA/GSM (PRL)",
        fallbackOption = "LTE/WCDMA",
        summaryEn = "Balanced normal mode with reliable calls",
        summaryBn = "স্বাভাবিক কল ও ডেটার জন্য সেরা মোড",
        hasCallDropRisk = false,
        batteryFriendly = false,
    ),
    AUTO_5G_ALL(
        id = "AUTO_5G_ALL",
        badge = "5G+",
        titleEn = "5G Auto",
        titleBn = "5G অটো",
        radioInfoOption = "NR/LTE/GSM/WCDMA",
        fallbackOption = "NR/LTE/TDSCDMA/GSM/WCDMA",
        summaryEn = "Full auto switching across 5G, 4G, 3G & 2G",
        summaryBn = "5G, 4G, 3G ও 2G তে অটো সুইচ",
        hasCallDropRisk = false,
        batteryFriendly = false,
    );

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.BN) titleBn else titleEn
    fun summary(lang: AppLanguage): String = if (lang == AppLanguage.BN) summaryBn else summaryEn

    companion object {
        fun fromId(id: String?): NetworkMode =
            entries.firstOrNull { it.id == id } ?: AUTO_2G_3G_4G
    }
}

data class InstalledAppItem(
    val packageName: String,
    val label: String,
)
