package com.example.data.repository

import com.example.data.model.AppConfig
import com.example.data.model.EarningPackage
import com.example.data.model.MicroJob
import com.example.data.model.NoticeItem
import com.example.data.model.SponsoredAd

object DefaultCatalog {
    const val OFFICIAL_PAYMENT_NUMBER = "01324321220"
    const val OFFICIAL_HELPLINE_NUMBER = "01954421577"
    const val PUBLIC_APP_URL = "https://nicexmoney.netlify.app/"
    const val DEFAULT_REFERRAL_BASE_URL = "https://nicexmoney.nicex.workers.dev"
    const val DEEP_LINK_INVITE_BASE = "nicexmoney://invite"
    const val OFFICIAL_TELEGRAM_URL = "https://t.me/shopxmoneyn"
    const val ADMIN_EMAIL = "samimco520@gmail.com"
    const val WELCOME_BONUS_AMOUNT = 10L
    const val CAPTCHA_REWARD_COINS = 100L
    const val CAPTCHA_BONUS_COINS = 200L
    const val AD_WATCH_REWARD_COINS = 200L
    const val AD_WATCH_DURATION_SECONDS = 10
    const val COINS_PER_BDT = 1000L
    const val MOBILE_RECHARGE_MIN = 20L
    const val MOBILE_RECHARGE_MAX = 500L

    fun buildReferralInviteUrl(
        referralCode: String,
        baseUrl: String = DEFAULT_REFERRAL_BASE_URL
    ): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        val cleanBase = if (trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true)) {
            trimmed
        } else {
            DEFAULT_REFERRAL_BASE_URL
        }
        val cleanCode = referralCode.trim().uppercase().filter { it.isLetterOrDigit() }
        return if (cleanCode.isEmpty()) cleanBase else "$cleanBase/?ref=$cleanCode"
    }

    fun buildDirectAppInviteLink(referralCode: String): String {
        val cleanCode = referralCode.trim().uppercase().filter { it.isLetterOrDigit() }
        return if (cleanCode.isEmpty()) DEEP_LINK_INVITE_BASE else "$DEEP_LINK_INVITE_BASE?ref=$cleanCode"
    }

    val defaultConfig = AppConfig(
        id = "settings",
        bkashNumber = OFFICIAL_PAYMENT_NUMBER,
        nagadNumber = OFFICIAL_PAYMENT_NUMBER,
        minDeposit = 500L,
        maxDeposit = 100000L,
        minWithdraw = 100L,
        referralCommissionPercent = 5L,
        appDownloadUrl = PUBLIC_APP_URL,
        referralBaseUrl = DEFAULT_REFERRAL_BASE_URL,
        websiteUrl = PUBLIC_APP_URL
    )

    val defaultNotice = NoticeItem(
        id = "welcome_notice",
        titleBn = "স্বাগতম nice X money-এ",
        titleEn = "Welcome to nice X money",
        messageBn = "সকল আয় বাস্তব কাজ, দৈনিক অ্যাক্টিভিটি কালেক্ট ও যাচাইকৃত ব্যবসায়িক কার্যক্রমের ভিত্তিতে হিসাব করা হয়। ডিপোজিট ও উত্তোলনের জন্য শুধুমাত্র অফিসিয়াল বিকাশ/নগদ নম্বর $OFFICIAL_PAYMENT_NUMBER ব্যবহার করুন।",
        messageEn = "All earnings are calculated from real verified tasks, daily package collects, and business activity. Always use official bKash/Nagad number $OFFICIAL_PAYMENT_NUMBER for deposits.",
        active = true,
        priority = 1L
    )

    // 10 Official Packages (৳500 GOLD TRADING up to ৳10,000 ROYAL VIP TRADING)
    val defaultPackages = listOf(
        EarningPackage(
            id = "pkg_500",
            nameBn = "GOLD TRADING • গোল্ড ট্রেডিং",
            nameEn = "GOLD TRADING",
            descriptionBn = "দৈনিক ৳২৫ আয় • মেয়াদ ৩০ দিন • মোট প্রফিট ৳৭৫০।",
            descriptionEn = "Starter GOLD tier • ৳25/day • 30 days • Total profit ৳750.",
            workDetailsBn = "কাজের বিবরণ: প্যাকেজ সক্রিয় করে প্রতিদিন ৳২৫ কালেক্ট করুন। মেয়াদ ৩০ দিনে মোট ৳৭৫০ প্রফিট।",
            workDetailsEn = "Work Details: Collect ৳25 daily upon activation for 30 days (Total profit ৳750).",
            price = 500L,
            durationDays = 30L,
            dailyTaskLimit = 5L,
            rewardPerTask = 10L,
            dailyCollectAmount = 25L,
            active = true,
            sortOrder = 1L
        ),
        EarningPackage(
            id = "pkg_1000",
            nameBn = "USDT TRADING • ইউএসডিটি ট্রেডিং",
            nameEn = "USDT TRADING",
            descriptionBn = "দৈনিক ৳৫০ আয় • মেয়াদ ৩০ দিন • মোট প্রফিট ৳১,৫০০।",
            descriptionEn = "USDT tier • ৳50/day • 30 days • Total profit ৳1,500.",
            workDetailsBn = "কাজের বিবরণ: প্যাকেজ সক্রিয় করে প্রতিদিন ৳৫০ কালেক্ট করুন। মেয়াদ ৩০ দিনে মোট ৳১,৫০০ প্রফিট।",
            workDetailsEn = "Work Details: Collect ৳50 daily upon activation for 30 days (Total profit ৳1,500).",
            price = 1000L,
            durationDays = 30L,
            dailyTaskLimit = 6L,
            rewardPerTask = 15L,
            dailyCollectAmount = 50L,
            active = true,
            sortOrder = 2L
        ),
        EarningPackage(
            id = "pkg_1500",
            nameBn = "SILVER TRADING • সিলভার ট্রেডিং",
            nameEn = "SILVER TRADING",
            descriptionBn = "দৈনিক ৳৭৫ আয় • মেয়াদ ৩০ দিন • মোট প্রফিট ৳২,২৫০।",
            descriptionEn = "Silver tier • ৳75/day • 30 days • Total profit ৳2,250.",
            workDetailsBn = "কাজের বিবরণ: প্যাকেজ সক্রিয় করে প্রতিদিন ৳৭৫ কালেক্ট করুন। মেয়াদ ৩০ দিনে মোট ৳২,২৫০ প্রফিট।",
            workDetailsEn = "Work Details: Collect ৳75 daily upon activation for 30 days (Total profit ৳2,250).",
            price = 1500L,
            durationDays = 30L,
            dailyTaskLimit = 7L,
            rewardPerTask = 18L,
            dailyCollectAmount = 75L,
            active = true,
            sortOrder = 3L
        ),
        EarningPackage(
            id = "pkg_2000",
            nameBn = "BITCOIN TRADING • বিটকয়েন ট্রেডিং",
            nameEn = "BITCOIN TRADING",
            descriptionBn = "দৈনিক ৳১০০ আয় • মেয়াদ ৩০ দিন • মোট প্রফিট ৳৩,০০০।",
            descriptionEn = "Bitcoin tier • ৳100/day • 30 days • Total profit ৳3,000.",
            workDetailsBn = "কাজের বিবরণ: প্যাকেজ সক্রিয় করে প্রতিদিন ৳১০০ কালেক্ট করুন। মেয়াদ ৩০ দিনে মোট ৳৩,০০০ প্রফিট।",
            workDetailsEn = "Work Details: Collect ৳100 daily upon activation for 30 days (Total profit ৳3,000).",
            price = 2000L,
            durationDays = 30L,
            dailyTaskLimit = 8L,
            rewardPerTask = 20L,
            dailyCollectAmount = 100L,
            active = true,
            sortOrder = 4L
        ),
        EarningPackage(
            id = "pkg_3000",
            nameBn = "ETHEREUM TRADING • ইথেরিয়াম ট্রেডিং",
            nameEn = "ETHEREUM TRADING",
            descriptionBn = "দৈনিক ৳১৫০ আয় • মেয়াদ ৩৫ দিন • মোট প্রফিট ৳৫,২৫০।",
            descriptionEn = "Ethereum tier • ৳150/day • 35 days • Total profit ৳5,250.",
            workDetailsBn = "কাজের বিবরণ: প্যাকেজ সক্রিয় করে প্রতিদিন ৳১৫০ কালেক্ট করুন। মেয়াদ ৩৫ দিনে মোট ৳৫,২৫০ প্রফিট।",
            workDetailsEn = "Work Details: Collect ৳150 daily upon activation for 35 days (Total profit ৳5,250).",
            price = 3000L,
            durationDays = 35L,
            dailyTaskLimit = 9L,
            rewardPerTask = 25L,
            dailyCollectAmount = 150L,
            active = true,
            sortOrder = 5L
        ),
        EarningPackage(
            id = "pkg_4000",
            nameBn = "BNB TRADING • বিএনবি ট্রেডিং",
            nameEn = "BNB TRADING",
            descriptionBn = "দৈনিক ৳২০০ আয় • মেয়াদ ৪০ দিন • মোট প্রফিট ৳৮,০০০।",
            descriptionEn = "BNB tier • ৳200/day • 40 days • Total profit ৳8,000.",
            workDetailsBn = "কাজের বিবরণ: প্যাকেজ সক্রিয় করে প্রতিদিন ৳২০০ কালেক্ট করুন। মেয়াদ ৪০ দিনে মোট ৳৮,০০০ প্রফিট।",
            workDetailsEn = "Work Details: Collect ৳200 daily upon activation for 40 days (Total profit ৳8,000).",
            price = 4000L,
            durationDays = 40L,
            dailyTaskLimit = 10L,
            rewardPerTask = 30L,
            dailyCollectAmount = 200L,
            active = true,
            sortOrder = 6L
        ),
        EarningPackage(
            id = "pkg_5000",
            nameBn = "DIAMOND TRADING • ডায়মন্ড ট্রেডিং",
            nameEn = "DIAMOND TRADING",
            descriptionBn = "দৈনিক ৳২৫০ আয় • মেয়াদ ৪৫ দিন • মোট প্রফিট ৳১১,২৫০।",
            descriptionEn = "Diamond tier • ৳250/day • 45 days • Total profit ৳11,250.",
            workDetailsBn = "কাজের বিবরণ: প্যাকেজ সক্রিয় করে প্রতিদিন ৳২৫০ কালেক্ট করুন। মেয়াদ ৪৫ দিনে মোট ৳১১,২৫০ প্রফিট।",
            workDetailsEn = "Work Details: Collect ৳250 daily upon activation for 45 days (Total profit ৳11,250).",
            price = 5000L,
            durationDays = 45L,
            dailyTaskLimit = 10L,
            rewardPerTask = 35L,
            dailyCollectAmount = 250L,
            active = true,
            sortOrder = 7L
        ),
        EarningPackage(
            id = "pkg_6000",
            nameBn = "PLATINUM TRADING • প্লাটিনাম ট্রেডিং",
            nameEn = "PLATINUM TRADING",
            descriptionBn = "দৈনিক ৳৩০০ আয় • মেয়াদ ৫০ দিন • মোট প্রফিট ৳১৫,০০০।",
            descriptionEn = "Platinum tier • ৳300/day • 50 days • Total profit ৳15,000.",
            workDetailsBn = "কাজের বিবরণ: প্যাকেজ সক্রিয় করে প্রতিদিন ৳৩০০ কালেক্ট করুন। মেয়াদ ৫০ দিনে মোট ৳১৫,০০০ প্রফিট।",
            workDetailsEn = "Work Details: Collect ৳300 daily upon activation for 50 days (Total profit ৳15,000).",
            price = 6000L,
            durationDays = 50L,
            dailyTaskLimit = 12L,
            rewardPerTask = 40L,
            dailyCollectAmount = 300L,
            active = true,
            sortOrder = 8L
        ),
        EarningPackage(
            id = "pkg_8000",
            nameBn = "CROWN VIP TRADING • ক্রাউন ভিআইপি",
            nameEn = "CROWN VIP TRADING",
            descriptionBn = "দৈনিক ৳৪০০ আয় • মেয়াদ ৫৫ দিন • মোট প্রফিট ৳২২,০০০।",
            descriptionEn = "Crown VIP tier • ৳400/day • 55 days • Total profit ৳22,000.",
            workDetailsBn = "কাজের বিবরণ: প্যাকেজ সক্রিয় করে প্রতিদিন ৳৪০০ কালেক্ট করুন। মেয়াদ ৫৫ দিনে মোট ৳২২,০০০ প্রফিট।",
            workDetailsEn = "Work Details: Collect ৳400 daily upon activation for 55 days (Total profit ৳22,000).",
            price = 8000L,
            durationDays = 55L,
            dailyTaskLimit = 14L,
            rewardPerTask = 50L,
            dailyCollectAmount = 400L,
            active = true,
            sortOrder = 9L
        ),
        EarningPackage(
            id = "pkg_10000",
            nameBn = "ROYAL VIP TRADING • রয়্যাল ভিআইপি",
            nameEn = "ROYAL VIP TRADING",
            descriptionBn = "দৈনিক ৳৫০০ আয় • মেয়াদ ৬০ দিন • মোট প্রফিট ৳৩০,০০০।",
            descriptionEn = "Royal VIP tier • ৳500/day • 60 days • Total profit ৳30,000.",
            workDetailsBn = "কাজের বিবরণ: প্যাকেজ সক্রিয় করে প্রতিদিন ৳৫০০ কালেক্ট করুন। মেয়াদ ৬০ দিনে মোট ৳৩০,০০০ প্রফিট।",
            workDetailsEn = "Work Details: Collect ৳500 daily upon activation for 60 days (Total profit ৳30,000).",
            price = 10000L,
            durationDays = 60L,
            dailyTaskLimit = 16L,
            rewardPerTask = 75L,
            dailyCollectAmount = 500L,
            active = true,
            sortOrder = 10L
        )
    )

    val defaultSponsoredAds = listOf(
        SponsoredAd(
            id = "ad_slot_1",
            creatorRole = "ADMIN",
            title = "তাৎক্ষণিক বিকাশ ও নগদ পেমেন্ট",
            description = "২৪ ঘণ্টা দ্রুত যাচাইকরণ এবং নিরাপদ ওয়ালেট উত্তোলন সুবিধা উপভোগ করুন।",
            rewardCoins = AD_WATCH_REWARD_COINS,
            durationSeconds = AD_WATCH_DURATION_SECONDS.toLong(),
            actionUrl = PUBLIC_APP_URL,
            targetViews = 200L,
            completedViews = 0L,
            status = "ACTIVE",
            sortOrder = 1L,
            active = true
        ),
        SponsoredAd(
            id = "ad_slot_2",
            creatorRole = "ADMIN",
            title = "দৈনিক প্যাকেজ কালেক্ট বোনাস",
            description = "ট্রেডিং প্যাকেজ সক্রিয় করে প্রতিদিন নিশ্চিতভাবে দৈনিক কালেক্ট সংগ্রহ করুন।",
            rewardCoins = AD_WATCH_REWARD_COINS,
            durationSeconds = AD_WATCH_DURATION_SECONDS.toLong(),
            actionUrl = PUBLIC_APP_URL,
            targetViews = 200L,
            completedViews = 0L,
            status = "ACTIVE",
            sortOrder = 2L,
            active = true
        ),
        SponsoredAd(
            id = "ad_slot_3",
            creatorRole = "ADMIN",
            title = "বন্ধুদের রেফার করে ১০% কমিশন",
            description = "আপনার রেফারেল লিংক শেয়ার করে আজীবন টিম বোনাস উপার্জন করুন।",
            rewardCoins = AD_WATCH_REWARD_COINS,
            durationSeconds = AD_WATCH_DURATION_SECONDS.toLong(),
            actionUrl = PUBLIC_APP_URL,
            targetViews = 200L,
            completedViews = 0L,
            status = "ACTIVE",
            sortOrder = 3L,
            active = true
        ),
        SponsoredAd(
            id = "ad_slot_4",
            creatorRole = "ADMIN",
            title = "যেকোনো সিমে দ্রুত মোবাইল রিচার্জ",
            description = "সরাসরি আপনার আয় করা ব্যালেন্স থেকে জিপি, রবি, বাংলালিংক ও এয়ারটেলে রিচার্জ।",
            rewardCoins = AD_WATCH_REWARD_COINS,
            durationSeconds = AD_WATCH_DURATION_SECONDS.toLong(),
            actionUrl = PUBLIC_APP_URL,
            targetViews = 200L,
            completedViews = 0L,
            status = "ACTIVE",
            sortOrder = 4L,
            active = true
        ),
        SponsoredAd(
            id = "ad_slot_5",
            creatorRole = "ADMIN",
            title = "অফিসিয়াল টেলিগ্রাম সাপোর্ট চ্যানেল",
            description = "সকল লাইভ পেমেন্ট আপডেট, বোনাস ও নোটিশ পেতে আমাদের টেলিগ্রামে যুক্ত থাকুন।",
            rewardCoins = AD_WATCH_REWARD_COINS,
            durationSeconds = AD_WATCH_DURATION_SECONDS.toLong(),
            actionUrl = OFFICIAL_TELEGRAM_URL,
            targetViews = 200L,
            completedViews = 0L,
            status = "ACTIVE",
            sortOrder = 5L,
            active = true
        )
    )

    val defaultMicroJobs = listOf(
        MicroJob(
            id = "mjob_fb_follow",
            creatorName = "Admin",
            creatorRole = "ADMIN",
            category = "FACEBOOK",
            title = "Facebook পেজ ফলো ও লাইক করুন",
            description = "আমাদের অফিসিয়াল ফেসবুক পেজটি ফলো করুন ও সর্বশেষ পোস্টে লাইক দিন। প্রুফ হিসেবে স্ক্রিনশট জমা দিন।",
            actionUrl = PUBLIC_APP_URL,
            rewardPerSpot = 5L,
            totalSpots = 100L,
            completedSpots = 0L,
            totalBudget = 500L,
            status = "ACTIVE",
            proofSteps = listOf(
                "ফেসবুক পেজ ফলো করে স্ক্রিনশট দিন",
                "সর্বশেষ পোস্টে লাইক ও কমেন্ট করে স্ক্রিনশট দিন"
            )
        ),
        MicroJob(
            id = "mjob_tiktok_like",
            creatorName = "Admin",
            creatorRole = "ADMIN",
            category = "TIKTOK",
            title = "TikTok ভিডিও লাইক ও ফলো",
            description = "টিকটক ভিডিওটি সম্পূর্ণ দেখুন, একটি লাইক দিন ও অ্যাকাউন্ট ফলো করে স্ক্রিনশট জমা দিন।",
            actionUrl = PUBLIC_APP_URL,
            rewardPerSpot = 4L,
            totalSpots = 100L,
            completedSpots = 0L,
            totalBudget = 400L,
            status = "ACTIVE",
            proofSteps = listOf(
                "ভিডিও Play করে টাইম সহ স্ক্রিনশট দিন",
                "ভিডিও শেষ করে টাইম সহ স্ক্রিনশট দিন",
                "কমেন্ট করে স্ক্রিনশট দিন"
            )
        ),
        MicroJob(
            id = "mjob_yt_watch",
            creatorName = "Admin",
            creatorRole = "ADMIN",
            category = "YOUTUBE",
            title = "YouTube ভিডিওটি দেখুন ও সাবস্ক্রাইব",
            description = "ভিডিওটি শুরু থেকে শেষ পর্যন্ত দেখে লাইক, কমেন্ট ও সাবস্ক্রাইব করে টাইমসহ স্ক্রিনশট দিন।",
            actionUrl = PUBLIC_APP_URL,
            rewardPerSpot = 6L,
            totalSpots = 100L,
            completedSpots = 0L,
            totalBudget = 600L,
            status = "ACTIVE",
            proofSteps = listOf(
                "ভিডিও Play করে টাইম সহ স্ক্রিনশট দিন",
                "ভিডিও শেষ করে টাইম সহ স্ক্রিনশট দিন",
                "কমেন্ট করে স্ক্রিনশট দিন"
            )
        ),
        MicroJob(
            id = "mjob_wa_talk",
            creatorName = "Admin",
            creatorRole = "ADMIN",
            category = "TELEGRAM",
            title = "Telegram চ্যানেল জয়েন ও ভিজিট",
            description = "অফিসিয়াল টেলিগ্রাম চ্যানেলে জয়েন হয়ে প্রুফ হিসেবে জয়েন করার স্ক্রিনশট জমা দিন।",
            actionUrl = OFFICIAL_TELEGRAM_URL,
            rewardPerSpot = 9L,
            totalSpots = 50L,
            completedSpots = 0L,
            totalBudget = 450L,
            status = "ACTIVE",
            proofSteps = listOf(
                "টেলিগ্রাম চ্যানেলে জয়েন করে স্ক্রিনশট দিন"
            )
        )
    )
}
