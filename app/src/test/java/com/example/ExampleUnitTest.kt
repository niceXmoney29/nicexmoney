package com.example

import com.example.data.model.resolvedDailyCollectAmount
import com.example.data.repository.DefaultCatalog
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.ui.components.formatWithdrawTimelineDetails
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ExampleUnitTest {
    @Test
    fun referralUrl_matchesOriginalAppDirectEntryLinks() {
        val expectedUrl = "https://nicexmoney.netlify.app/"
        assertEquals(expectedUrl, DefaultCatalog.PUBLIC_APP_URL)
        assertEquals(
            "https://nicexmoney.nicex.workers.dev/?ref=TM1234",
            DefaultCatalog.buildReferralInviteUrl("tm1234")
        )
        assertEquals(
            "https://custom.example.com/?ref=TM1234",
            DefaultCatalog.buildReferralInviteUrl("tm1234", "https://custom.example.com/")
        )
        assertEquals(
            "nicexmoney://invite?ref=TM1234",
            DefaultCatalog.buildDirectAppInviteLink("tm1234")
        )
    }

    @Test
    fun packages_tenTiersFromFiveHundredToTenThousandWithProfitSchedule() {
        val pkgs = DefaultCatalog.defaultPackages
        assertEquals(10, pkgs.size)
        assertEquals(500L, pkgs.first().price)
        assertEquals(25L, pkgs.first().dailyCollectAmount)
        assertEquals(30L, pkgs.first().durationDays)
        assertEquals("GOLD TRADING", pkgs.first().nameEn)
        assertEquals("USDT TRADING", pkgs[1].nameEn)
        assertEquals(10000L, pkgs.last().price)
        assertEquals(500L, pkgs.last().dailyCollectAmount)
        assertEquals(60L, pkgs.last().durationDays)
        assertTrue(pkgs.all { it.price in 500L..10000L && it.dailyCollectAmount == it.price / 20L })
        assertEquals(25L, resolvedDailyCollectAmount(500L, 0L))
        assertEquals(500L, resolvedDailyCollectAmount(10000L, 0L))

        val bn = stringsFor(AppLanguage.BN)
        assertEquals("প্যাকেজের মূল্য:", bn.packagePriceLabel)
        assertEquals("প্রতিদিনের আয়:", bn.dailyIncomeLabel)
        assertEquals("মেয়াদ:", bn.packageDurationLabel)
        assertEquals("মোট প্রফিট:", bn.totalProfitLabel)
        assertEquals("BUY PACKAGE", bn.buyPackageBtnLabel)
        assertEquals("সকল প্যাকেজ", bn.allPackagesTab)
        assertEquals("সক্রিয় প্যাকেজ", bn.activePackagesTab)
    }

    @Test
    fun strings_includeDepositAndWithdrawSuccessMessages() {
        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("ডিপোজিট সফল", bn.depositSuccessTitle)
        assertEquals("উত্তোলন সফল", bn.withdrawSuccessTitle)
        assertEquals("Deposit Successful", en.depositSuccessTitle)
        assertEquals("Withdraw Successful", en.withdrawSuccessTitle)
    }

    @Test
    fun registration_welcomeBonusIsHundredBdt() {
        assertEquals(100L, DefaultCatalog.WELCOME_BONUS_AMOUNT)
        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertTrue(bn.welcomeBonusBadge.contains("১০০"))
        assertTrue(en.welcomeBonusBadge.contains("100"))
    }

    @Test
    fun officialTelegramUrl_andNavigationLabelsMatchSpec() {
        assertEquals("https://t.me/shopxmoneyn", DefaultCatalog.OFFICIAL_TELEGRAM_URL)
        assertEquals("01954421577", DefaultCatalog.OFFICIAL_HELPLINE_NUMBER)
        val bn = stringsFor(AppLanguage.BN)
        assertEquals("হোম", bn.navDashboard)
        assertEquals("আমার প্রোডাক্ট", bn.navMyProducts)
        assertEquals("পণ্য", bn.navPackages)
        assertEquals("রেফার", bn.navReferrals)
        assertEquals("প্রোফাইল", bn.navProfile)
        assertEquals("চেকিং", bn.checkinFabLabel)
        assertEquals("টেলিগ্রামে জয়েন হোন", bn.menuJoinTelegram)
        assertEquals("হেল্প লাইন", bn.menuHelpline)
        assertEquals("রেফার করুন এবং আয় করুন", bn.referEarnHeadline)
        assertEquals("মোট রেফার", bn.totalReferLabel)
        assertEquals("আপনার ইউনিক রেফারেল লিঙ্ক", bn.uniqueReferralLinkTitle)
        assertEquals("অফিসিয়াল ইমু (imo) সাপোর্ট", bn.helplinePhoneLabel)
        assertEquals("শুধুমাত্র ইমু (imo) • সরাসরি কল বন্ধ", bn.helplineImoOnlyBadge)
        assertEquals("ইমু ওপেন", bn.openImoBtn)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("nice X money", bn.appName)
        assertEquals("nice X money", en.appName)
        assertEquals("Refer", en.navReferrals)
        assertEquals("Helpline", en.menuHelpline)
        assertEquals("Official imo Support", en.helplinePhoneLabel)
        assertEquals("imo Chat Only • No Direct Calls", en.helplineImoOnlyBadge)
        assertEquals("Open imo", en.openImoBtn)
    }

    @Test
    fun separateHistoryCategories_haveDistinctLabelsInBnAndEn() {
        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("উত্তোলন হিস্টোরি", bn.menuWithdrawHistory)
        assertEquals("ডিপোজিট হিস্টোরি", bn.menuDepositHistory)
        assertEquals("মোবাইল রিচার্জ হিস্টোরি", bn.menuMobileRechargeHistory)
        assertEquals("কাজের হিস্টোরি", bn.menuWorkHistory)
        assertEquals("Withdraw History", en.menuWithdrawHistory)
        assertEquals("Deposit History", en.menuDepositHistory)
        assertEquals("Mobile Recharge History", en.menuMobileRechargeHistory)
        assertEquals("Work & Task History", en.menuWorkHistory)
    }

    @Test
    fun historySuccessMessages_andAdminInboxLabels_matchLocalization() {
        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("আপনার উত্তোলন পুনরায় সফল হয়েছে", bn.historySuccessWithdraw)
        assertEquals("আপনার ডিপোজিট পুনরায় সফল হয়েছে", bn.historySuccessDeposit)
        assertEquals("আপনার মোবাইল রিচার্জ পুনরায় সফল হয়েছে", bn.historySuccessRecharge)
        assertEquals("আপনার কাজ পুনরায় সফল হয়েছে", bn.historySuccessWork)
        assertEquals("মেসেজ পাঠান", bn.sendUserMessageBtn)
        assertTrue(bn.welcomeDialogSubtitle.contains("১০০"))
        assertTrue(en.welcomeDialogSubtitle.contains("100"))
        assertEquals("Send Message", en.sendUserMessageBtn)
    }

    @Test
    fun withdrawTimelineDetails_formatsDhakaTimeDateDayAndAmountLabels() {
        // 2026-12-09 14:30:00 Asia/Dhaka = 2026-12-09 08:30:00 UTC = 1796805000000L ms
        val eventMillis = 1796805000000L
        val nowMillis = eventMillis + 5 * 60_000L // 5 minutes later
        val ts = Timestamp(Date(eventMillis))

        val bnDetails = formatWithdrawTimelineDetails(ts, isBn = true, nowMillis = nowMillis)
        assertEquals("02:30 PM", bnDetails.timeText)
        assertEquals("০৯ ডিসেম্বর ২০২৬", bnDetails.dateText)
        assertEquals("বুধবার", bnDetails.dayOfWeekText)
        assertEquals("৫ মিনিট আগে", bnDetails.relativeWhenText)

        val enDetails = formatWithdrawTimelineDetails(ts, isBn = false, nowMillis = nowMillis)
        assertEquals("02:30 PM", enDetails.timeText)
        assertEquals("09 Dec 2026", enDetails.dateText)
        assertEquals("Wednesday", enDetails.dayOfWeekText)
        assertEquals("5m ago", enDetails.relativeWhenText)

        val bn = stringsFor(AppLanguage.BN)
        assertEquals("উত্তোলন সময় ও তারিখ হিস্টোরি", bn.menuWithdrawTimelineHistory)
        assertEquals("কখন উত্তোলন করেছে", bn.withdrawWhenLabel)
        assertEquals("কোন সময়", bn.withdrawTimeLabel)
        assertEquals("কোন তারিখে", bn.withdrawDateLabel)
        assertEquals("কোন দিনে", bn.withdrawDayLabel)
        assertEquals("কত টাকা উত্তোলন", bn.withdrawAmountShortLabel)
    }

    @Test
    fun adminInspectUserApp_stringsExistInBnAndEn() {
        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("অ্যাপের ভিতরে দেখুন", bn.enterUserAppBtn)
        assertEquals("অ্যাডমিন ভিউ", bn.adminInspectBannerBadge)
        assertEquals("অ্যাডমিন প্যানেল", bn.exitUserInspectBtn)
        assertEquals("অ্যাডমিন প্রিভিউ মোড: ইউজারের অ্যাকাউন্ট শুধু দেখার জন্য", bn.adminInspectReadOnlyMsg)

        assertEquals("Enter User App", en.enterUserAppBtn)
        assertEquals("Admin View", en.adminInspectBannerBadge)
        assertEquals("Back to Admin", en.exitUserInspectBtn)
        assertEquals("Admin Inspect Mode: View-Only preview", en.adminInspectReadOnlyMsg)
    }

    @Test
    fun watchAds_usesFiniteQueuedAdsAndAdminManagerStrings() {
        assertEquals(200L, DefaultCatalog.AD_WATCH_REWARD_COINS)
        assertEquals(10, DefaultCatalog.AD_WATCH_DURATION_SECONDS)
        assertEquals(5, DefaultCatalog.defaultSponsoredAds.size)
        assertTrue(DefaultCatalog.defaultSponsoredAds.all { it.rewardCoins in 10L..2000L && it.rewardCoins % 10L == 0L && it.durationSeconds in 5L..60L && it.active })
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), DefaultCatalog.defaultSponsoredAds.map { it.sortOrder })

        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("এড দেখুন", bn.menuWatchAds)
        assertEquals("এড দেখে আয়", bn.watchAdsTitle)
        assertEquals("এড দেখুন (+৳০.২০)", bn.watchAdsStartBtn)
        assertEquals("৳০.২০ সংগ্রহ করুন", bn.watchAdsClaimBtn)
        assertEquals("দেখা সম্পন্ন", bn.watchAdsCompletedBadge)
        assertEquals("লাইনে আছে", bn.watchAdsInQueueBadge)
        assertEquals("এড ম্যানেজমেন্ট", bn.adminAdsTabTitle)
        assertEquals("অ্যাড পাবলিশ করুন", bn.adminPublishAdBtn)
        assertTrue(!bn.watchAdsSubtitle.contains("আনলিমিটেড"))
        assertTrue(!bn.watchAdsBannerSubtitle.contains("আনলিমিটেড"))
        assertTrue(!bn.watchAdsSubtitle.contains("কয়েন"))
        assertTrue(!bn.watchAdsBannerSubtitle.contains("কয়েন"))
        assertTrue(!bn.watchAds.adSuccessSubtitle.contains("কয়েন"))

        assertEquals("Watch Ads", en.menuWatchAds)
        assertEquals("Watch Ads & Earn", en.watchAdsTitle)
        assertEquals("Watch Ad (+৳0.20)", en.watchAdsStartBtn)
        assertEquals("Claim +৳0.20", en.watchAdsClaimBtn)
        assertEquals("Watched", en.watchAdsCompletedBadge)
        assertEquals("In Queue", en.watchAdsInQueueBadge)
        assertEquals("Manage Ads", en.adminAdsTabTitle)
        assertEquals("Publish Ad", en.adminPublishAdBtn)
        assertTrue(!en.watchAdsSubtitle.contains("unlimited", ignoreCase = true))
        assertTrue(!en.watchAdsBannerSubtitle.contains("unlimited", ignoreCase = true))
        assertTrue(!en.watchAdsSubtitle.contains("coin", ignoreCase = true))
        assertTrue(!en.watchAdsBannerSubtitle.contains("coin", ignoreCase = true))
        assertTrue(!en.watchAds.adSuccessSubtitle.contains("coin", ignoreCase = true))
    }

    @Test
    fun poishaWallet_formatsAndRollsOverAccurately() {
        val profile = com.example.data.model.UserProfile(
            balance = 100L,
            balancePoisha = 80L,
            totalIncome = 101L,
            totalIncomePoisha = 40L
        )
        assertEquals(10080L, profile.totalBalancePoisha)
        assertEquals("৳100.80", com.example.ui.components.formatWalletBdt(profile.balance, profile.balancePoisha))
        assertEquals("৳100", com.example.ui.components.formatWalletBdt(100L, 0L))
        assertEquals("৳100.00", com.example.ui.components.formatWalletBdt(100L, 0L, forceDecimals = true))
        assertEquals("৳101.40", com.example.ui.components.formatTotalPoishaAsBdt(profile.totalBalancePoisha + 60L))
        assertEquals("৳0.10", com.example.ui.components.formatWalletBdt(0L, 10L))
    }

    @Test
    fun homeBannerAndAdminBalanceAdjust_stringsMatchBnAndEn() {
        val banner = com.example.data.model.HomeBanner(title = "Top Offer", imageUrl = "https://example.com/1.jpg")
        assertTrue(banner.active)
        assertEquals(1L, banner.sortOrder)

        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("থাম্বনেইল", bn.adminThumbnailsTabTitle)
        assertEquals("হোম পেজ থাম্বনেইল সেটআপ", bn.adminCreateThumbnailTitle)
        assertEquals("টাকা দিন / কাটুন", bn.adminAdjustBalanceBtn)
        assertEquals("+ টাকা প্রদান", bn.adminCreditTab)
        assertEquals("- টাকা কাটুন", bn.adminDeductTab)

        assertEquals("Thumbnails", en.adminThumbnailsTabTitle)
        assertEquals("Home Page Thumbnail Setup", en.adminCreateThumbnailTitle)
        assertEquals("Credit / Deduct", en.adminAdjustBalanceBtn)
        assertEquals("+ Credit Money", en.adminCreditTab)
        assertEquals("- Deduct Money", en.adminDeductTab)
    }

    @Test
    fun microJobs_catalogAndStringsMatchBnAndEn() {
        val jobs = DefaultCatalog.defaultMicroJobs
        assertEquals(4, jobs.size)
        assertTrue(jobs.all { it.rewardPerSpot > 0L && it.totalSpots > 0L && it.totalBudget == it.rewardPerSpot * it.totalSpots })
        assertEquals(com.example.data.model.MicroJobCategory.FACEBOOK, jobs[0].parsedCategory)
        assertEquals(com.example.data.model.MicroJobCategory.TIKTOK, jobs[1].parsedCategory)
        assertEquals(com.example.data.model.MicroJobCategory.YOUTUBE, jobs[2].parsedCategory)
        assertEquals(com.example.data.model.MicroJobCategory.TELEGRAM, jobs[3].parsedCategory)

        val jobSample = com.example.data.model.MicroJob(
            rewardPerSpot = 5L,
            totalSpots = 100L,
            completedSpots = 39L,
            totalBudget = 500L,
            category = "YOUTUBE"
        )
        assertEquals(61L, jobSample.remainingSpots)
        assertEquals(com.example.data.model.MicroJobCategory.YOUTUBE, jobSample.parsedCategory)

        val exhausted = jobSample.copy(completedSpots = 120L)
        assertEquals(0L, exhausted.remainingSpots)

        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("মাই জবস", bn.myJobs.menuMyJobs)
        assertEquals("কাজের হিস্টোরি দেখুন", bn.myJobs.viewWorkHistoryBtn)
        assertEquals("কাজ বা জব খুঁজুন...", bn.myJobs.searchJobsHint)
        assertEquals("সকল ক্যাটাগরি", bn.myJobs.allCategoriesLabel)
        assertEquals("ডিপোজিট করুন", bn.myJobs.postJobGoDepositBtn)

        assertEquals("My Jobs", en.myJobs.menuMyJobs)
        assertEquals("VIEW WORK HISTORY", en.myJobs.viewWorkHistoryBtn)
        assertEquals("Search tasks or jobs...", en.myJobs.searchJobsHint)
        assertEquals("All Categories", en.myJobs.allCategoriesLabel)
        assertEquals("Deposit Now", en.myJobs.postJobGoDepositBtn)
    }

    @Test
    fun urgentTelegramNoticeDialog_stringsMatchBnAndEn() {
        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("জরুরী নোটিশ!", bn.telegramPopupTitle)
        assertEquals("টেলিগ্রামে যুক্ত হোন", bn.telegramJoinBtn)
        assertEquals("Important Notice!", en.telegramPopupTitle)
        assertEquals("Join Telegram", en.telegramJoinBtn)
    }

    @Test
    fun microJobProofSteps_andMultiImageSubmission_workAsExpected() {
        val videoJob = com.example.data.model.MicroJob(category = "YOUTUBE")
        assertEquals(3, videoJob.resolvedProofSteps(isBn = true).size)
        assertEquals("ভিডিও Play করে টাইম সহ স্ক্রিনশট দিন", videoJob.resolvedProofSteps(isBn = true)[0])
        assertEquals("ভিডিও শেষ করে টাইম সহ স্ক্রিনশট দিন", videoJob.resolvedProofSteps(isBn = true)[1])
        assertEquals("কমেন্ট করে স্ক্রিনশট দিন", videoJob.resolvedProofSteps(isBn = true)[2])

        val customJob = com.example.data.model.MicroJob(
            category = "FACEBOOK",
            proofSteps = listOf("  Step A  ", "", "Step B", "Step C", "Step D")
        )
        assertEquals(listOf("Step A", "Step B", "Step C"), customJob.resolvedProofSteps(isBn = false))

        val multiSub = com.example.data.model.MicroJobSubmission(
            proofImageBase64 = "img1",
            proofImagesBase64 = listOf("img1", "img2", "img3")
        )
        assertEquals(listOf("img1", "img2", "img3"), multiSub.allProofImages)

        val legacySub = com.example.data.model.MicroJobSubmission(
            proofImageBase64 = "legacyImg",
            proofImagesBase64 = emptyList()
        )
        assertEquals(listOf("legacyImg"), legacySub.allProofImages)

        val bn = stringsFor(AppLanguage.BN)
        assertEquals("SUBMIT REQUIRED PROOF", bn.myJobs.submitRequiredProofHeader)
        assertEquals("Choose file", bn.myJobs.chooseFileBtn)
        assertEquals("No file chosen", bn.myJobs.noFileChosenLabel)
        assertEquals("SUBMIT MY WORK", bn.myJobs.submitMyWorkBtn)
    }

    @Test
    fun watchAdsMarket_campaignLifecycle_andStringsMatchSpec() {
        val activeCampaign = com.example.data.model.SponsoredAd(
            id = "ad_1",
            title = "৩০ সেকেন্ড সাইটের ভিতর থাকতে হবে",
            rewardCoins = 600L,
            durationSeconds = 30L,
            targetViews = 200L,
            completedViews = 156L,
            active = true,
            status = "ACTIVE",
            creatorRole = "USER"
        )
        assertEquals(200L, activeCampaign.safeTargetViews)
        assertEquals(156L, activeCampaign.safeCompletedViews)
        assertEquals(44L, activeCampaign.remainingViews)
        assertTrue(!activeCampaign.isCompletedCampaign)
        assertEquals("0.60", com.example.ui.user.formatCoinsAsBdt(activeCampaign.rewardCoins))

        val completedByCount = activeCampaign.copy(completedViews = 200L)
        assertEquals(0L, completedByCount.remainingViews)
        assertTrue(completedByCount.isCompletedCampaign)

        val completedByStatus = activeCampaign.copy(status = "COMPLETED")
        assertTrue(completedByStatus.isCompletedCampaign)

        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("অ্যাড দিন", bn.watchAds.postAdBtn)
        assertEquals("আমার অ্যাড", bn.watchAds.myAdsBtn)
        assertEquals("হিস্ট্রি", bn.watchAds.historyBtn)
        assertEquals("এভেইলেবল কাজসমূহ", bn.watchAds.availableTasksPill)
        assertEquals("অ্যাড দেখুন", bn.watchAds.watchAdCardBtn)
        assertEquals("অ্যাডটি ওপেন করুন", bn.watchAds.openAdBtn)
        assertEquals("ফিরে যান", bn.watchAds.backBtnLabel)

        assertEquals("Post Ad", en.watchAds.postAdBtn)
        assertEquals("My Ads", en.watchAds.myAdsBtn)
        assertEquals("History", en.watchAds.historyBtn)
        assertEquals("Available Tasks", en.watchAds.availableTasksPill)
        assertEquals("Watch Ad", en.watchAds.watchAdCardBtn)
        assertEquals("Open This Ad", en.watchAds.openAdBtn)
        assertEquals("Go Back", en.watchAds.backBtnLabel)
    }

    @Test
    fun creatorProofReview_stringsAndSubmissionCreatorUid_matchBnAndEn() {
        val submission = com.example.data.model.MicroJobSubmission(
            id = "sub_1",
            jobId = "job_1",
            jobCreatorUid = "creator_uid_123",
            workerUid = "worker_uid_456",
            status = "PENDING",
            rewardAmount = 15L
        )
        assertEquals("creator_uid_123", submission.jobCreatorUid)
        assertEquals("PENDING", submission.status)

        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("অনুমোদন ✓", bn.myJobs.approveCheckBtn)
        assertEquals("কাজের অনুমোদন দিন (✓)", bn.myJobs.creatorReviewQueueTitle)
        assertTrue(bn.myJobs.workSubmittedToast.contains("পেন্ডিং"))
        assertEquals(
            "পেন্ডিং অনুমোদন: 3টি",
            com.example.ui.user.formatPendingApprovalsBadge(bn.myJobs.pendingApprovalsBadgeFmt, 3)
        )

        assertEquals("Approve ✓", en.myJobs.approveCheckBtn)
        assertEquals("Approve Worker Proofs (✓)", en.myJobs.creatorReviewQueueTitle)
        assertTrue(en.myJobs.workSubmittedToast.contains("pending", ignoreCase = true))
        assertEquals(
            "Pending Approval: 3",
            com.example.ui.user.formatPendingApprovalsBadge(en.myJobs.pendingApprovalsBadgeFmt, 3)
        )
    }
}


