// nice X money — Full Website Admin Panel module
import {
  doc,
  getDoc,
  getDocs,
  collection,
  query,
  where,
  writeBatch,
  updateDoc,
  deleteDoc,
  setDoc,
  serverTimestamp,
  increment
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";

const JOB_CATS = ["FACEBOOK", "TIKTOK", "YOUTUBE", "SIGNUP", "TELEGRAM", "WHATSAPP", "OTHER"];
const AD_REWARDS = [
  { label: "৳0.10", coins: 100 },
  { label: "৳0.20", coins: 200 },
  { label: "৳0.50", coins: 500 },
  { label: "৳0.60", coins: 600 },
  { label: "৳1.00", coins: 1000 },
  { label: "৳2.00", coins: 2000 }
];

function isAdminOwnedJobSub(sub, state) {
  if (!sub) return false;
  const role = String(sub.jobCreatorRole || "").toUpperCase();
  if (role === "ADMIN") return true;
  const parentJob = (state.adminJobs || []).find((j) => j.id === sub.jobId);
  const parentRole = String(parentJob?.creatorRole || "").toUpperCase();
  if (parentRole === "ADMIN") return true;
  if (role === "USER" || parentRole === "USER") return false;
  if (sub.jobCreatorUid && state.user?.uid && sub.jobCreatorUid === state.user.uid) return true;
  return !role;
}

export function renderAdminView(state, helpers) {
  const { escapeHtml, statusPillHtml, formatPoishaAsBdt, formatWalletBdt, safeDataImage, formatTimestamp } = helpers;
  const tab = state.adminTab || "updates";
  const wp = state.webPublic || {};
  const ac = state.appConfig || {};

  const pendingDeposits = (state.adminDeposits || []).filter((d) => d.status === "PENDING");
  const pendingWithdraws = (state.adminWithdrawals || []).filter((w) => w.status === "PENDING");
  const pendingJobs = (state.adminJobs || []).filter((j) => j.status === "PENDING");
  const adminJobSubs = (state.adminJobSubmissions || []).filter((s) => isAdminOwnedJobSub(s, state));
  const pendingAdminSubs = adminJobSubs.filter((s) => s.status === "PENDING");
  const pendingGmail = (state.adminGmailSubmissions || []).filter((g) => g.status === "PENDING");
  const activeAds = (state.sponsoredAds || []).filter((a) => a.active !== false);

  const tabs = [
    { id: "updates", label: "🌐 ওয়েবসাইট আপডেট" },
    { id: "overview", label: "📊 ওভারভিউ" },
    { id: "gmail", label: `📧 জিমেইল (${pendingGmail.length})` },
    { id: "finance", label: `💰 লেনদেন (${pendingDeposits.length + pendingWithdraws.length})` },
    { id: "jobs", label: `💼 জবস (${pendingJobs.length + pendingAdminSubs.length})` },
    { id: "content", label: "📢 নোটিশ ও অ্যাড" },
    { id: "users", label: `👥 ইউজার (${(state.adminUsers || []).length})` }
  ];

  let body = "";
  if (tab === "updates") {
    body = `
      <div class="section-card">
        <h3 style="font-size:1.05rem;font-weight:800;margin-bottom:4px;">🌐 লাইভ ওয়েবসাইট আপডেট (রিয়েল-টাইম)</h3>
        <p class="field-hint" style="margin-bottom:8px;">এখান থেকে সেভ করলেই Google/Chrome থেকে আসা সব ভিজিটরের কাছে সাথে সাথে আপডেট পৌঁছে যাবে — আলাদা করে হোস্টিংয়ে আপলোড করতে হবে না।</p>

        <label class="form-label">উপরের বোনাস ব্যাজ (Hero Badge)</label>
        <input type="text" id="adm-hero-badge" class="plain-input" value="${escapeHtml(wp.webHeroBadge || ac.webHeroBadge || "🎁 নতুন অ্যাকাউন্টে ৳10 ওয়েলকাম বোনাস")}" />

        <label class="form-label">প্রধান শিরোনাম (Hero Title)</label>
        <input type="text" id="adm-hero-title" class="plain-input" value="${escapeHtml(wp.webHeroTitle || ac.webHeroTitle || "আপনার ইনকামের যাত্রা!")}" />

        <label class="form-label">বর্ণনা (Hero Subtitle)</label>
        <textarea id="adm-hero-subtitle" class="plain-textarea">${escapeHtml(wp.webHeroSubtitle || ac.webHeroSubtitle || "মাইক্রো জব, সরাসরি টাকায় অ্যাড দেখা, ক্যাপচা টাইপিং, মোবাইল রিচার্জ, রেফার এবং আরও অনেক সুযোগ — সবকিছু এক জায়গায়।")}</textarea>

        <label class="form-label">১) হোম পেজের স্ক্রলিং নোটিশ বার</label>
        <textarea id="adm-ticker" class="plain-textarea" maxlength="400" placeholder="যেমন: স্বাগতম! আজ নতুন মাইক্রো জব ও অ্যাড যোগ হয়েছে — এখনই কাজ শুরু করুন!">${escapeHtml(wp.webTickerMessage ?? ac.webTickerMessage ?? "")}</textarea>
        <div class="field-hint" style="margin-top:2px;">হোম পেজের একেবারে উপরের চলমান নোটিশ বারে দেখাবে (সর্বোচ্চ ৪০০ অক্ষর)।</div>

        <label class="form-label">২) রেফার পেজের স্ক্রলিং নোটিশ বার</label>
        <textarea id="adm-refer-notice" class="plain-textarea" maxlength="400" placeholder="যেমন: বন্ধুদের রেফার করুন এবং প্রতিটি ডিপোজিটে 10% কমিশন বোনাস নিন!">${escapeHtml(wp.referNoticeMessage ?? ac.referNoticeMessage ?? "")}</textarea>
        <div class="field-hint" style="margin-top:2px;">রেফার ও আয় পেজের উপরের চলমান নোটিশ বারে দেখাবে।</div>

        <label class="form-label">৩) জিমেইল সেল পেজের স্ক্রলিং নোটিশ বার</label>
        <textarea id="adm-gmail-notice" class="plain-textarea" maxlength="400" placeholder="যেমন: জিমেইল জমা দেওয়ার পর অবশ্যই মোবাইল থেকে লগআউট করে দিন!">${escapeHtml(wp.gmailNoticeMessage ?? ac.gmailNoticeMessage ?? "")}</textarea>
        <div class="field-hint" style="margin-top:2px;">জিমেইল সেল পেজের উপরের চলমান নোটিশ বারে দেখাবে।</div>

        <label class="form-label">ওয়েবসাইট ভার্সন ট্যাগ</label>
        <input type="text" id="adm-version" class="plain-input" value="${escapeHtml(wp.webVersion || ac.webVersion || "v1.0.0")}" />
      </div>

      <div class="section-card">
        <h3 style="font-size:1.05rem;font-weight:800;margin-bottom:4px;">📧 জিমেইল সেল সেটিংস</h3>
        <div style="display:grid;grid-template-columns:1fr 1fr 1fr;gap:8px;">
          <div>
            <label class="form-label">প্রতি জিমেইল রেট (৳)</label>
            <input type="number" id="adm-gmail-reward" class="plain-input" min="0" max="10000" value="${Number(wp.gmailReward ?? ac.gmailReward ?? 15)}" />
          </div>
          <div>
            <label class="form-label">ডেইলি লিমিট</label>
            <input type="number" id="adm-gmail-limit" class="plain-input" min="1" max="100000" value="${Number(wp.gmailDailyLimit ?? ac.gmailDailyLimit ?? 1000)}" />
          </div>
          <div>
            <label class="form-label">রিপোর্ট টাইম</label>
            <input type="text" id="adm-gmail-report-time" class="plain-input" maxlength="80" value="${escapeHtml(wp.gmailReportTime || ac.gmailReportTime || "20-24 ঘন্টা")}" />
          </div>
        </div>
        <label class="form-label">জিমেইল লগআউট নির্দেশনা (নোটিশ বক্স)</label>
        <textarea id="adm-gmail-instruction" class="plain-textarea" maxlength="500">${escapeHtml(wp.gmailInstruction || ac.gmailInstruction || "জিমেইল জমা দেওয়ার পর অবশ্যই আপনার মোবাইল থেকে জিমেইল অ্যাকাউন্টটি লগআউট করে দিন। লগআউট না করলে অ্যাকাউন্টটি রিজেক্ট হতে পারে।")}</textarea>
      </div>

      <div class="section-card">
        <h3 style="font-size:1.05rem;font-weight:800;margin-bottom:4px;">🔔 টেলিগ্রাম পপআপ ও সাপোর্ট</h3>
        <label class="form-label">পপআপ শিরোনাম</label>
        <input type="text" id="adm-popup-title" class="plain-input" value="${escapeHtml(wp.popupTitle || ac.popupTitle || "জরুরী নোটিশ")}" />
        <label class="form-label">পপআপ মেসেজ</label>
        <textarea id="adm-popup-msg" class="plain-textarea">${escapeHtml(wp.popupMessage || ac.popupMessage || "সব নতুন কাজ, আপডেট এবং পেমেন্ট প্রুফ সবার আগে পেতে আমাদের অফিসিয়াল টেলিগ্রাম চ্যানেলে জয়েন হন!")}</textarea>
        <label class="form-label">পপআপ বাটনের লেখা</label>
        <input type="text" id="adm-popup-btn" class="plain-input" value="${escapeHtml(String(wp.popupButtonText || ac.popupButtonText || "টেলিগ্রামে যুক্ত হন").replace(/[\u{2708}\u{FE0F}]/gu, "").trim())}" />
        <label class="form-label">টেলিগ্রাম লিংক</label>
        <input type="url" id="adm-tg-url" class="plain-input" value="${escapeHtml(wp.telegramUrl || ac.telegramUrl || "https://t.me/nicexmoney")}" />
        <label class="form-label">হোয়াটসঅ্যাপ লিংক (ঐচ্ছিক)</label>
        <input type="url" id="adm-wa-url" class="plain-input" placeholder="https://wa.me/8801..." value="${escapeHtml(wp.whatsappUrl || ac.whatsappUrl || "")}" />
        <label class="form-label">ইউটিউব লিংক</label>
        <input type="url" id="adm-yt-url" class="plain-input" value="${escapeHtml(wp.youtubeUrl || ac.youtubeUrl || "https://www.youtube.com/")}" />
        <label class="form-label">imo হেল্প লাইন নম্বর</label>
        <input type="tel" id="adm-helpline" class="plain-input" value="${escapeHtml(wp.helplineNumber || ac.helplineNumber || "01954421577")}" />
      </div>

      <div class="section-card">
        <h3 style="font-size:1.05rem;font-weight:800;margin-bottom:4px;">🛠️ মেইনটেন্যান্স ও ফিচার কন্ট্রোল</h3>
        <label class="toggle-row">
          <span>মেইনটেন্যান্স মোড (চালু করলে সাধারণ ইউজাররা আপডেট স্ক্রিন দেখবে)</span>
          <input type="checkbox" id="adm-maint-mode" ${(wp.maintenanceMode || ac.maintenanceMode) ? "checked" : ""} />
        </label>
        <label class="form-label">মেইনটেন্যান্স মেসেজ</label>
        <textarea id="adm-maint-msg" class="plain-textarea">${escapeHtml(wp.maintenanceMessage || ac.maintenanceMessage || "আমরা নতুন ফিচার যোগ করছি। কিছুক্ষণ পর আবার চেষ্টা করুন।")}</textarea>

        <label class="toggle-row">
          <span>মাই জবস (My Jobs) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-jobs" ${(wp.enableMyJobs ?? ac.enableMyJobs ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>অ্যাড দেখা (Watch Ads) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-ads" ${(wp.enableWatchAds ?? ac.enableWatchAds ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>ক্যাপচা টাইপিং (Captcha) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-captcha" ${(wp.enableCaptcha ?? ac.enableCaptcha ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>প্যাকেজ সমূহ (Packages) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-pkgs" ${(wp.enablePackages ?? ac.enablePackages ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>জিমেইল সেল (Gmail Sell) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-gmail" ${(wp.enableGmailSell ?? ac.enableGmailSell ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>স্পিন হুইল (Spin & Win) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-spin" ${(wp.enableSpin ?? ac.enableSpin ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>টিম সিস্টেম (Team) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-team" ${(wp.enableTeam ?? ac.enableTeam ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>ডেইলি/মান্থলি লিডারবোর্ড চালু রাখুন</span>
          <input type="checkbox" id="adm-en-dm" ${(wp.enableDailyMonthly ?? ac.enableDailyMonthly ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>জব পোস্ট (Job Post) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-jobpost" ${(wp.enableJobPost ?? ac.enableJobPost ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>মোবাইল রিচার্জ (Recharge) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-recharge" ${(wp.enableRecharge ?? ac.enableRecharge ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>উত্তোলন (Withdraw) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-withdraw" ${(wp.enableWithdraw ?? ac.enableWithdraw ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>ডিপোজিট (Deposit) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-deposit" ${(wp.enableDeposit ?? ac.enableDeposit ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>রেফার (Refer) চালু রাখুন</span>
          <input type="checkbox" id="adm-en-refer" ${(wp.enableRefer ?? ac.enableRefer ?? true) ? "checked" : ""} />
        </label>
        <label class="toggle-row">
          <span>ডেইলি গিফট / চেক-ইন চালু রাখুন</span>
          <input type="checkbox" id="adm-en-gift" ${(wp.enableDailyGift ?? ac.enableDailyGift ?? true) ? "checked" : ""} />
        </label>
      </div>

      <div class="section-card">
        <h3 style="font-size:1.05rem;font-weight:800;margin-bottom:4px;">🎨 লাইভ ওয়েবসাইট থিম কালার</h3>
        <p class="field-hint" style="margin-bottom:6px;">যেকোনো একটি রঙ বেছে নিন অথবা কাস্টম কালার পিকার থেকে পরিবর্তন করে সেভ করুন।</p>
        <div style="display:flex;align-items:center;gap:10px;margin-bottom:8px;">
          <input type="color" id="adm-theme-color" value="${escapeHtml(/^#[0-9a-fA-F]{6}$/.test(wp.themePrimaryColor || ac.themePrimaryColor || "") ? (wp.themePrimaryColor || ac.themePrimaryColor) : "#ec0f65")}" style="width:52px;height:48px;border:none;border-radius:12px;cursor:pointer;background:transparent;" />
          <input type="text" id="adm-theme-hex" class="plain-input" maxlength="20" value="${escapeHtml(wp.themePrimaryColor || ac.themePrimaryColor || "#ec0f65")}" style="max-width:140px;" />
        </div>
        <div class="adm-swatch-row">
          ${[
            { hex: "#ec0f65", label: "পিঙ্ক" },
            { hex: "#7c3aed", label: "পার্পল" },
            { hex: "#0ea5e9", label: "নীল" },
            { hex: "#059669", label: "সবুজ" },
            { hex: "#ea580c", label: "কমলা" }
          ].map((sw) => {
            const active = (wp.themePrimaryColor || ac.themePrimaryColor || "#ec0f65").toLowerCase() === sw.hex;
            return `<button type="button" class="adm-color-swatch ${active ? "active" : ""}" data-adm-swatch="${sw.hex}" style="background:${sw.hex};">${sw.label}</button>`;
          }).join("")}
        </div>
      </div>

      <div class="section-card">
        <h3 style="font-size:1.05rem;font-weight:800;margin-bottom:4px;">💳 পেমেন্ট ও অ্যাপ সেটিংস</h3>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <div>
            <label class="form-label">bKash নম্বর</label>
            <input type="tel" id="adm-bkash" class="plain-input" value="${escapeHtml(ac.bkashNumber || "01954421577")}" />
          </div>
          <div>
            <label class="form-label">Nagad নম্বর</label>
            <input type="tel" id="adm-nagad" class="plain-input" value="${escapeHtml(ac.nagadNumber || "01954421577")}" />
          </div>
          <div>
            <label class="form-label">মিনিমাম ডিপোজিট</label>
            <input type="number" id="adm-min-dep" class="plain-input" value="${Number(ac.minDeposit || 100)}" />
          </div>
          <div>
            <label class="form-label">মিনিমাম উত্তোলন</label>
            <input type="number" id="adm-min-wd" class="plain-input" value="${Number(ac.minWithdraw || 50)}" />
          </div>
          <div>
            <label class="form-label">রেফার কমিশন (%)</label>
            <input type="number" id="adm-ref-pct" class="plain-input" min="0" max="50" value="${Number(ac.referralCommissionPercent ?? 10)}" />
          </div>
          <div>
            <label class="form-label">ম্যাক্স ডিপোজিট</label>
            <input type="number" id="adm-max-dep" class="plain-input" value="${Number(ac.maxDeposit || 100000)}" />
          </div>
        </div>

        <div class="admin-section-divider" style="margin:14px 0 8px;border-top:1px dashed #cbd5e1;padding-top:12px;">
          <h4 style="font-size:0.96rem;font-weight:800;color:#0f172a;margin:0 0 8px;">🔗 রেফারেল ও ওয়েবসাইট লিংক কন্ট্রোল</h4>
          <label class="form-label" for="adm-ref-url">রেফারেল লিংক (বেস URL — শেষে <code>/?ref=কোড</code> অটো যুক্ত হবে)</label>
          <input type="url" id="adm-ref-url" class="plain-input" placeholder="https://nicexmoney.nicex.workers.dev" value="${escapeHtml(wp.referralBaseUrl || ac.referralBaseUrl || (window.NICE_X_MONEY_CONFIG?.inviteUrl || "https://nicexmoney.nicex.workers.dev"))}" />
          <div id="adm-ref-url-preview" style="font-size:0.78rem;font-weight:700;color:#047857;background:#ecfdf5;border:1px solid #a7f3d0;border-radius:10px;padding:7px 10px;margin:6px 0 12px;word-break:break-all;">
            প্রিভিউ: ${escapeHtml(String(wp.referralBaseUrl || ac.referralBaseUrl || window.NICE_X_MONEY_CONFIG?.inviteUrl || "https://nicexmoney.nicex.workers.dev").trim().replace(/\/$/, ""))}/?ref=${escapeHtml(state.profile?.referralCode || "TAMIM12345")}
          </div>

          <label class="form-label" for="adm-website-url">ওয়েবসাইট লিংক (Website URL)</label>
          <input type="url" id="adm-website-url" class="plain-input" placeholder="https://nicexmoney.nicex.workers.dev" value="${escapeHtml(wp.websiteUrl || ac.websiteUrl || (window.NICE_X_MONEY_CONFIG?.publicUrl || "https://nicexmoney.netlify.app/"))}" />
          <small style="display:block;color:#64748b;font-size:0.75rem;margin:4px 0 12px;">এখানে পরিবর্তন করে সেভ করলেই সব ইউজারের রেফারেল লিংক ও ওয়েবসাইট লিংক রিয়েল-টাইমে আপডেট হয়ে যাবে।</small>
        </div>

        <button type="button" id="adm-save-live-btn" class="primary-btn">🚀 লাইভ আপডেট প্রকাশ করুন</button>
      </div>
    `;
  } else if (tab === "overview") {
    body = `
      <div class="admin-kpi-grid">
        <div class="admin-kpi"><span>মোট ইউজার</span><strong>${(state.adminUsers || []).length}</strong></div>
        <div class="admin-kpi warn"><span>পেন্ডিং ডিপোজিট</span><strong>${pendingDeposits.length}</strong></div>
        <div class="admin-kpi rose"><span>পেন্ডিং উত্তোলন/রিচার্জ</span><strong>${pendingWithdraws.length}</strong></div>
        <div class="admin-kpi warn"><span>পেন্ডিং মাই জবস</span><strong>${pendingJobs.length}</strong></div>
        <div class="admin-kpi warn"><span>পেন্ডিং জিমেইল</span><strong>${pendingGmail.length}</strong></div>
        <div class="admin-kpi green"><span>অ্যাক্টিভ অ্যাড</span><strong>${activeAds.length}</strong></div>
        <div class="admin-kpi"><span>মোট নোটিশ</span><strong>${(state.notices || []).length}</strong></div>
      </div>
      <div class="section-card">
        <p style="font-size:0.9rem;color:#334155;line-height:1.55;">
          <strong>টিপস:</strong> "ওয়েবসাইট আপডেট" ট্যাব থেকে যেকোনো লেখা, ৩টি চলমান নোটিশ, জিমেইল রেট, ভার্সন, টেলিগ্রাম পপআপ, মেইনটেন্যান্স মোড বা পেমেন্ট নম্বর সেভ করলে সেটি একই সাথে <strong>ওয়েবসাইট এবং অ্যান্ড্রয়েড অ্যাপ</strong> দুটোতেই রিয়েল-টাইমে আপডেট হয়ে যাবে।
        </p>
      </div>
    `;
  } else if (tab === "gmail") {
    const gmList = state.adminGmailSubmissions || [];
    body = `
      <div class="section-row-head"><h2>জিমেইল সাবমিশন (${gmList.length} • পেন্ডিং ${pendingGmail.length})</h2></div>
      ${gmList.length ? gmList.slice(0, 80).map((g) => `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
            <div style="min-width:0;flex:1;">
              <strong style="word-break:break-all;font-size:0.92rem;">${escapeHtml(g.email)}</strong>
              <div class="spots-text" style="margin-top:2px;word-break:break-all;">পাসওয়ার্ড: <strong>${escapeHtml(g.password)}</strong></div>
              <div class="spots-text" style="margin-top:2px;">ইউজার: ${escapeHtml(g.userName)} • রেট: <strong>৳${Number(g.rewardAmount || 0)}</strong></div>
            </div>
            ${statusPillHtml(g.status || "PENDING")}
          </div>
          <div class="btn-row" style="flex-wrap:wrap;margin-top:8px;">
            <button type="button" class="btn-outline btn-sm" data-adm-gm-copy="${escapeHtml(g.email)}">ইমেইল কপি</button>
            <button type="button" class="btn-outline btn-sm" data-adm-gm-copy="${escapeHtml(g.password)}">পাস কপি</button>
            ${g.status === "PENDING" ? `
              <button type="button" class="btn-success btn-sm" data-adm-gm="${escapeHtml(g.id)}" data-adm-gm-act="APPROVED">✅ অনুমোদন (+৳${Number(g.rewardAmount || 0)})</button>
              <button type="button" class="btn-danger btn-sm" data-adm-gm="${escapeHtml(g.id)}" data-adm-gm-act="REJECTED">❌ বাতিল</button>
            ` : ""}
            <button type="button" class="btn-danger btn-sm" data-adm-gm-del="${escapeHtml(g.id)}">মুছুন</button>
          </div>
        </div>
      `).join("") : `<div class="empty-state">কোনো জিমেইল সাবমিশন নেই।</div>`}
    `;
  } else if (tab === "finance") {
    const historyDeposits = (state.adminDeposits || []).filter((d) => d.status !== "PENDING");
    const historyWithdraws = (state.adminWithdrawals || []).filter((w) => w.status !== "PENDING");
    const dwTransactions = (state.adminTransactions || []).filter((t) =>
      t.type === "DEPOSIT" || t.type === "WITHDRAW" || String(t.method || "").startsWith("RECHARGE_")
    );
    body = `
      <div class="section-row-head"><h2>পেন্ডিং ডিপোজিট (${pendingDeposits.length})</h2></div>
      ${pendingDeposits.length ? pendingDeposits.map((d) => `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <strong>${escapeHtml(d.userName)} • ${escapeHtml(d.method)}</strong>
            <span class="reward-pill">৳${Number(d.amount || 0)}</span>
          </div>
          <div class="spots-text" style="margin-top:4px;">Sender: ${escapeHtml(d.senderNumber)} • TrxID: ${escapeHtml(d.transactionId)}</div>
          <div class="btn-row" style="flex-wrap:wrap;">
            <button type="button" class="btn-success btn-sm" data-adm-dep="${escapeHtml(d.id)}" data-adm-act="APPROVED">✅ অনুমোদন</button>
            <button type="button" class="btn-danger btn-sm" data-adm-dep="${escapeHtml(d.id)}" data-adm-act="REJECTED">❌ বাতিল</button>
            <button type="button" class="btn-outline btn-sm" style="color:#dc2626;border-color:#fca5a5;" data-adm-dep-del="${escapeHtml(d.id)}">🗑 মুছুন</button>
          </div>
        </div>
      `).join("") : `<div class="empty-state">কোনো পেন্ডিং ডিপোজিট নেই।</div>`}

      <div class="section-row-head"><h2>পেন্ডিং উত্তোলন ও রিচার্জ (${pendingWithdraws.length})</h2></div>
      ${pendingWithdraws.length ? pendingWithdraws.map((w) => {
        const isRc = String(w.method || "").startsWith("RECHARGE_");
        const amt = Number(w.amount || 0);
        const fee = isRc ? 0 : Math.round((amt * 10) / 100);
        const net = Math.max(0, amt - fee);
        return `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <strong>${escapeHtml(w.userName)} • ${escapeHtml(String(w.method || "").replace("RECHARGE_", "রিচার্জ "))}</strong>
            <span class="reward-pill">৳${amt}</span>
          </div>
          <div class="spots-text" style="margin-top:4px;">নম্বর: ${escapeHtml(w.accountNumber)}</div>
          ${!isRc ? `<div class="spots-text" style="margin-top:3px;color:#c8004e;font-weight:800;">কমিশন (১০%): -৳${fee} • পাঠাতে হবে: ৳${net}</div>` : ""}
          <div class="btn-row" style="flex-wrap:wrap;">
            <button type="button" class="btn-success btn-sm" data-adm-wd="${escapeHtml(w.id)}" data-adm-act="COMPLETED">✅ পেমেন্ট সম্পন্ন</button>
            <button type="button" class="btn-danger btn-sm" data-adm-wd="${escapeHtml(w.id)}" data-adm-act="REJECTED">❌ বাতিল ও রিফান্ড</button>
            <button type="button" class="btn-outline btn-sm" style="color:#dc2626;border-color:#fca5a5;" data-adm-wd-del="${escapeHtml(w.id)}">🗑 মুছুন</button>
          </div>
        </div>
      `; }).join("") : `<div class="empty-state">কোনো পেন্ডিং উত্তোলন বা রিচার্জ নেই।</div>`}

      <div class="section-row-head"><h2>সম্পন্ন ও বাতিল ডিপোজিট হিস্ট্রি (${historyDeposits.length})</h2></div>
      ${historyDeposits.length ? historyDeposits.slice(0, 80).map((d) => `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
            <div style="min-width:0;flex:1;">
              <strong>${escapeHtml(d.userName)} • ${escapeHtml(d.method)}</strong>
              <div class="spots-text" style="margin-top:2px;">পরিমাণ: <strong>৳${Number(d.amount || 0)}</strong> • Sender: ${escapeHtml(d.senderNumber)}</div>
              <div class="spots-text" style="margin-top:2px;">TrxID: ${escapeHtml(d.transactionId)}</div>
            </div>
            ${statusPillHtml(d.status || "APPROVED")}
          </div>
          <div class="btn-row" style="margin-top:8px;">
            <button type="button" class="btn-danger btn-sm" data-adm-dep-del="${escapeHtml(d.id)}">🗑 হিস্ট্রি মুছুন</button>
          </div>
        </div>
      `).join("") : `<div class="empty-state">কোনো ডিপোজিট হিস্ট্রি নেই।</div>`}

      <div class="section-row-head"><h2>সম্পন্ন ও বাতিল উত্তোলন / রিচার্জ হিস্ট্রি (${historyWithdraws.length})</h2></div>
      ${historyWithdraws.length ? historyWithdraws.slice(0, 80).map((w) => {
        const isRc = String(w.method || "").startsWith("RECHARGE_");
        const amt = Number(w.amount || 0);
        const fee = isRc ? 0 : Math.round((amt * 10) / 100);
        const net = Math.max(0, amt - fee);
        return `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
            <div style="min-width:0;flex:1;">
              <strong>${escapeHtml(w.userName)} • ${escapeHtml(String(w.method || "").replace("RECHARGE_", "রিচার্জ "))}</strong>
              <div class="spots-text" style="margin-top:2px;">পরিমাণ: <strong>৳${amt}</strong> • নম্বর: ${escapeHtml(w.accountNumber)}</div>
              ${!isRc ? `<div class="spots-text" style="margin-top:2px;color:#c8004e;font-weight:700;">ফি (১০%): -৳${fee} • নেট: ৳${net}</div>` : ""}
            </div>
            ${statusPillHtml(w.status || "COMPLETED")}
          </div>
          <div class="btn-row" style="margin-top:8px;">
            <button type="button" class="btn-danger btn-sm" data-adm-wd-del="${escapeHtml(w.id)}">🗑 হিস্ট্রি মুছুন</button>
          </div>
        </div>
      `; }).join("") : `<div class="empty-state">কোনো উত্তোলন বা রিচার্জ হিস্ট্রি নেই।</div>`}

      <div class="section-row-head"><h2>লেনদেন হিস্ট্রি (ডিপোজিট ও উত্তোলন) (${dwTransactions.length})</h2></div>
      ${dwTransactions.length ? dwTransactions.slice(0, 80).map((t) => `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
            <div style="min-width:0;flex:1;">
              <strong>${escapeHtml(t.title || t.type || "লেনদেন")}</strong>
              <div class="spots-text" style="margin-top:2px;">${escapeHtml(t.type)} • <strong>৳${Number(t.amount || 0)}</strong> • ${escapeHtml(t.method || "")}</div>
              ${t.description ? `<div class="spots-text" style="margin-top:2px;">${escapeHtml(t.description)}</div>` : ""}
            </div>
            ${statusPillHtml(t.status || "PENDING")}
          </div>
          <div class="btn-row" style="margin-top:8px;">
            <button type="button" class="btn-danger btn-sm" data-adm-tx-del="${escapeHtml(t.id)}">🗑 মুছুন</button>
          </div>
        </div>
      `).join("") : `<div class="empty-state">কোনো ডিপোজিট বা উত্তোলন লেনদেন হিস্ট্রি নেই।</div>`}
    `;
  } else if (tab === "jobs") {
    const subFilter = state.adminJobSubFilter || "ALL";
    const safeImgFn = typeof safeDataImage === "function" ? safeDataImage : (s) => (String(s || "").startsWith("data:image/") ? String(s) : "");
    const fmtTsFn = typeof formatTimestamp === "function" ? formatTimestamp : () => "";
    const filteredAdminSubs = subFilter === "ALL"
      ? adminJobSubs
      : adminJobSubs.filter((s) => s.status === subFilter);
    const pendingCountByJob = {};
    pendingAdminSubs.forEach((s) => {
      pendingCountByJob[s.jobId] = (pendingCountByJob[s.jobId] || 0) + 1;
    });

    body = `
      <div class="section-card">
        <h3 style="font-size:1.02rem;font-weight:800;margin-bottom:6px;">➕ নতুন অ্যাডমিন মাই জব তৈরি করুন</h3>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <select id="adm-job-cat" class="plain-select">${JOB_CATS.map((c) => `<option value="${c}">${c}</option>`).join("")}</select>
          <input type="number" id="adm-job-reward" class="plain-input" placeholder="রেট (৳)" min="1" value="5" />
        </div>
        <input type="text" id="adm-job-title" class="plain-input" style="margin-top:8px;" placeholder="কাজের শিরোনাম" />
        <textarea id="adm-job-desc" class="plain-textarea" style="margin-top:8px;" placeholder="কাজের নিয়মাবলি..."></textarea>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:8px;">
          <input type="number" id="adm-job-spots" class="plain-input" placeholder="মোট স্পট" min="1" value="100" />
          <input type="url" id="adm-job-url" class="plain-input" placeholder="https:// লিংক (ঐচ্ছিক)" />
        </div>
        <button type="button" id="adm-job-create-btn" class="primary-btn">কাজ প্রকাশ করুন</button>
      </div>

      <div class="section-row-head" style="margin-top:14px;">
        <h2>📥 অ্যাডমিন জবের প্রাপ্ত প্রুফ (${adminJobSubs.length})</h2>
      </div>
      <div class="notice-strip" style="margin-bottom:10px;background:#fdf2f8;border:1px solid #fbcfe8;color:#9d174d;border-radius:12px;padding:10px 12px;font-size:0.84rem;font-weight:700;line-height:1.45;">
        ✅ অ্যাডমিন প্যানেল থেকে দেওয়া কাজের প্রুফ এখানে আসবে — আপনি দেখে <strong>অনুমোদন (টাকা প্রদান)</strong>, <strong>বাতিল</strong> বা <strong>ডিলিট</strong> করতে পারবেন।<br/>
        🔒 ইউজারদের নিজের আইডি থেকে দেওয়া কাজের প্রুফ শুধুমাত্র সেই ইউজারের নিজের আইডিতেই যাবে।
      </div>
      ${state.adminJobSubsError ? `<div class="notice-strip" style="margin-bottom:10px;background:#fef2f2;border:1px solid #fecaca;color:#b91c1c;border-radius:12px;padding:10px 12px;font-size:0.84rem;font-weight:700;">⚠️ প্রুফ লোড করতে সমস্যা হয়েছে: ${escapeHtml(state.adminJobSubsError)}</div>` : ""}
      <div class="chip-tabs" style="margin-bottom:10px;">
        <button type="button" class="chip-tab ${subFilter === "ALL" ? "active" : ""}" data-adm-msub-filter="ALL">সব (${adminJobSubs.length})</button>
        <button type="button" class="chip-tab ${subFilter === "PENDING" ? "active" : ""}" data-adm-msub-filter="PENDING">পেন্ডিং (${pendingAdminSubs.length})</button>
        <button type="button" class="chip-tab ${subFilter === "APPROVED" ? "active" : ""}" data-adm-msub-filter="APPROVED">অ্যাপ্রুভড (${adminJobSubs.filter((s) => s.status === "APPROVED").length})</button>
        <button type="button" class="chip-tab ${subFilter === "REJECTED" ? "active" : ""}" data-adm-msub-filter="REJECTED">বাতিল (${adminJobSubs.filter((s) => s.status === "REJECTED").length})</button>
      </div>
      ${filteredAdminSubs.length ? filteredAdminSubs.slice(0, 200).map((sub) => {
        const imgs = [];
        if (Array.isArray(sub.proofImagesBase64)) sub.proofImagesBase64.forEach((b) => { const s = safeImgFn(b); if (s) imgs.push(s); });
        if (!imgs.length && sub.proofImageBase64) { const s = safeImgFn(sub.proofImageBase64); if (s) imgs.push(s); }
        const tsStr = fmtTsFn(sub.createdAt);
        return `
          <div class="pkg-card">
            <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
              <div style="min-width:0;flex:1;">
                <strong style="display:block;font-size:0.96rem;">${escapeHtml(sub.jobTitle || "অ্যাডমিন জব")}</strong>
                <div class="spots-text" style="margin-top:2px;">👤 ${escapeHtml(sub.workerName || "User")} • <strong style="color:#db2777;">৳${Number(sub.rewardAmount || 0)}</strong>${tsStr ? ` • ${escapeHtml(tsStr)}` : ""}</div>
              </div>
              ${statusPillHtml(sub.status)}
            </div>
            ${sub.workProof ? `<div class="tx-desc" style="margin-top:6px;white-space:pre-wrap;background:#f8fafc;border:1px solid #e2e8f0;border-radius:10px;padding:8px 10px;">${escapeHtml(sub.workProof)}</div>` : ""}
            ${imgs.length ? `
              <div class="review-proof-grid" style="margin-top:8px;">
                ${imgs.map((src) => `<img src="${src}" alt="Proof" data-adm-zoom-img="${src}" style="cursor:zoom-in;" />`).join("")}
              </div>
            ` : ""}
            <div class="btn-row" style="flex-wrap:wrap;margin-top:10px;">
              ${sub.status === "PENDING" ? `
                <button type="button" class="btn-success btn-sm" data-adm-msub="${escapeHtml(sub.id)}" data-adm-msub-act="APPROVED">✅ অনুমোদন (৳${Number(sub.rewardAmount || 0)})</button>
                <button type="button" class="btn-outline btn-sm" data-adm-msub="${escapeHtml(sub.id)}" data-adm-msub-act="REJECTED">❌ বাতিল</button>
              ` : ""}
              <button type="button" class="btn-danger btn-sm" data-adm-msub-del="${escapeHtml(sub.id)}">🗑 ডিলিট</button>
            </div>
          </div>
        `;
      }).join("") : `<div class="empty-state" style="margin-bottom:12px;">${subFilter === "ALL" ? "এখনো অ্যাডমিন জবে কোনো কাজের প্রুফ জমা পড়েনি।" : "এই ফিল্টারে কোনো প্রুফ নেই।"}</div>`}

      <div class="section-row-head" style="margin-top:16px;"><h2>সকল মাই জবস (${(state.adminJobs || []).length})</h2></div>
      ${(() => {
        const mySubJobIds = new Set((state.mySubmissions || []).map((s) => s.jobId));
        return (state.adminJobs || []).slice(0, 60).map((j) => {
        const pendCnt = pendingCountByJob[j.id] || 0;
        const canDo = j.status === "ACTIVE" && Number(j.completedSpots || 0) < Number(j.totalSpots || 0);
        const alreadyDone = mySubJobIds.has(j.id);
        return `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
            <div>
              <strong>${escapeHtml(j.title)}</strong>
              <div class="spots-text">${escapeHtml(j.creatorName)} • ৳${Number(j.rewardPerSpot || 0)} • ${Number(j.completedSpots || 0)}/${Number(j.totalSpots || 0)}</div>
              ${j.creatorRole === "USER"
                ? `<div style="margin-top:4px;display:inline-flex;align-items:center;gap:4px;padding:2px 8px;border-radius:999px;background:#eff6ff;color:#1d4ed8;border:1px solid #bfdbfe;font-size:0.72rem;font-weight:800;">🔒 প্রুফ রিভিউ: শুধুমাত্র ক্রিয়েটর</div>`
                : `<div style="margin-top:4px;display:inline-flex;align-items:center;gap:4px;padding:2px 8px;border-radius:999px;background:#fdf2f8;color:#be185d;border:1px solid #fbcfe8;font-size:0.72rem;font-weight:800;">📥 প্রুফ: অ্যাডমিন প্যানেলে${pendCnt > 0 ? ` (${pendCnt} পেন্ডিং)` : ""}</div>`}
            </div>
            ${statusPillHtml(j.status)}
          </div>
          <div class="btn-row" style="flex-wrap:wrap;">
            ${alreadyDone
              ? `<span style="display:inline-flex;align-items:center;gap:4px;padding:6px 10px;border-radius:10px;background:#ecfdf5;color:#047857;border:1px solid #a7f3d0;font-size:0.78rem;font-weight:800;">✓ জমা দেওয়া আছে</span>`
              : (canDo ? `<button type="button" class="primary-btn btn-sm" data-adm-do-job="${escapeHtml(j.id)}">⚡ কাজ করুন / জমা দিন</button>` : "")}
            ${j.status !== "ACTIVE" ? `<button type="button" class="btn-success btn-sm" data-adm-job="${escapeHtml(j.id)}" data-adm-jstat="ACTIVE">✅ চালু</button>` : `<button type="button" class="btn-outline btn-sm" data-adm-job="${escapeHtml(j.id)}" data-adm-jstat="PAUSED">⏸ পজ</button>`}
            ${j.status === "PENDING" ? `<button type="button" class="btn-danger btn-sm" data-adm-job="${escapeHtml(j.id)}" data-adm-jstat="REJECTED">❌ বাতিল</button>` : ""}
            <button type="button" class="btn-danger btn-sm" data-adm-job-del="${escapeHtml(j.id)}">🗑 মুছুন</button>
          </div>
        </div>
      `; }).join("") || `<div class="empty-state">কোনো জব নেই।</div>`;
      })()}
    `;
  } else if (tab === "content") {
    body = `
      <div class="section-card">
        <h3 style="font-size:1.02rem;font-weight:800;margin-bottom:6px;">🔔 উপরের নোটিফিকেশন বার (যেকোনো লেখা সেট করুন)</h3>
        <p class="field-hint" style="margin-bottom:6px;">ওয়েবসাইটের উপরে যে স্ক্রলিং নোটিফিকেশন লাইনটি চলে, সেখানে যেকোনো লেখা লিখতে নিচে লিখে সেভ করুন।</p>
        <textarea id="adm-top-notice-input" class="plain-textarea" maxlength="400" placeholder="এখানে আপনার পছন্দমতো যেকোনো নোটিফিকেশন বা ঘোষণা লিখুন...">${escapeHtml(wp.webTickerMessage ?? ac.webTickerMessage ?? "")}</textarea>
        <button type="button" id="adm-top-notice-save-btn" class="primary-btn" style="margin-top:8px;">উপরের নোটিফিকেশন সেভ করুন</button>
      </div>
      <div class="section-card">
        <h3 style="font-size:1.02rem;font-weight:800;margin-bottom:6px;">📢 নতুন নোটিশ প্রকাশ করুন</h3>
        <input type="text" id="adm-nt-title" class="plain-input" placeholder="নোটিশের শিরোনাম (বাংলা)" />
        <textarea id="adm-nt-msg" class="plain-textarea" style="margin-top:8px;" placeholder="নোটিশের মেসেজ (বাংলা)..."></textarea>
        <button type="button" id="adm-nt-publish-btn" class="primary-btn">নোটিশ প্রকাশ করুন</button>
      </div>
      ${(state.notices || []).map((n) => `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <strong>${escapeHtml(n.titleBn || n.titleEn)}</strong>
            ${statusPillHtml(n.active ? "ACTIVE" : "REJECTED")}
          </div>
          <p class="tx-desc" style="margin-top:4px;">${escapeHtml(n.messageBn || n.messageEn)}</p>
          <div class="btn-row">
            <button type="button" class="btn-outline btn-sm" data-adm-nt-toggle="${escapeHtml(n.id)}">${n.active ? "লুকান" : "চালু করুন"}</button>
            <button type="button" class="btn-danger btn-sm" data-adm-nt-del="${escapeHtml(n.id)}">মুছুন</button>
          </div>
        </div>
      `).join("")}

      <div class="section-card" style="margin-top:14px;">
        <h3 style="font-size:1.02rem;font-weight:800;margin-bottom:6px;">📺 নতুন অ্যাড প্রকাশ করুন (সরাসরি টাকায়)</h3>
        <input type="text" id="adm-ad-title" class="plain-input" placeholder="অ্যাডের শিরোনাম" />
        <textarea id="adm-ad-desc" class="plain-textarea" style="margin-top:8px;" placeholder="বিবরণ..."></textarea>
        <input type="url" id="adm-ad-url" class="plain-input" style="margin-top:8px;" placeholder="https://..." />
        <div style="display:grid;grid-template-columns:1fr 1fr 1fr;gap:6px;margin-top:8px;">
          <select id="adm-ad-reward" class="plain-select">${AD_REWARDS.map((o) => `<option value="${o.coins}">${o.label}</option>`).join("")}</select>
          <input type="number" id="adm-ad-dur" class="plain-input" min="5" max="60" value="30" placeholder="সেঃ" />
          <input type="number" id="adm-ad-views" class="plain-input" min="1" value="200" placeholder="ভিউ" />
        </div>
        <button type="button" id="adm-ad-create-btn" class="primary-btn">অ্যাড প্রকাশ করুন</button>
      </div>
      ${(state.sponsoredAds || []).map((a) => `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <strong>${escapeHtml(a.title)}</strong>
            ${statusPillHtml(a.active !== false ? "ACTIVE" : "PAUSED")}
          </div>
          <div class="spots-text">রেট: ${formatPoishaAsBdt(Math.floor(Number(a.rewardCoins || 100) / 10))} • ভিউ: ${Number(a.completedViews || 0)}/${Number(a.targetViews || 200)}</div>
          <div class="btn-row">
            <button type="button" class="btn-danger btn-sm" data-adm-ad-del="${escapeHtml(a.id)}">মুছুন</button>
          </div>
        </div>
      `).join("")}
    `;
  } else if (tab === "users") {
    const q = (state.adminUserSearch || "").trim().toLowerCase();
    const users = (state.adminUsers || []).filter((u) =>
      !q || `${u.name || ""} ${u.email || ""} ${u.phone || ""} ${u.referralCode || ""}`.toLowerCase().includes(q)
    );
    body = `
      <div style="display:flex;gap:8px;margin-bottom:10px;align-items:center;">
        <input type="search" id="adm-user-search" class="plain-input" style="flex:1;margin:0;" placeholder="নাম, ইমেইল, ফোন বা রেফার কোড..." value="${escapeHtml(state.adminUserSearch || "")}" />
        <button type="button" id="adm-user-db-search-btn" class="btn-outline btn-sm" style="white-space:nowrap;min-height:44px;">খুঁজুন</button>
      </div>
      <div style="font-size:0.75rem;color:#64748b;margin:-4px 0 8px;">সর্বশেষ ${(state.adminUsers || []).length} জন ইউজার লোড আছে। পুরোনো ইউজার পেতে পুরো ইমেইল/ফোন/কোড লিখে 'খুঁজুন' চাপুন।</div>
      ${users.slice(0, 50).map((u) => `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <div style="min-width:0;">
              <strong>${escapeHtml(u.name || "User")}</strong>
              <div class="tx-desc">${escapeHtml(u.email || "")} • ${escapeHtml(u.phone || "")}</div>
            </div>
            <div class="tx-status-col">
              <strong style="color:var(--blue);">${formatWalletBdt(u.balance || 0, u.balancePoisha || 0)}</strong>
              ${statusPillHtml(u.status || "ACTIVE")}
            </div>
          </div>
          <div class="btn-row">
            <button type="button" class="btn-outline btn-sm" data-adm-utoggle="${escapeHtml(u.id)}">${u.status === "ACTIVE" ? "সাসপেন্ড" : "সক্রিয় করুন"}</button>
            <button type="button" class="btn-success btn-sm" data-adm-uadd="${escapeHtml(u.id)}">+৳ ব্যালেন্স</button>
            ${(u.id !== state.user?.uid && u.role !== "ADMIN") ? `<button type="button" class="btn-danger btn-sm" data-adm-udel="${escapeHtml(u.id)}">ডিলিট</button>` : ""}
          </div>
        </div>
      `).join("") || `<div class="empty-state">কোনো ইউজার পাওয়া যায়নি।</div>`}
    `;
  }

  return `
    <div class="admin-hero">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
        <div>
          <h2 style="font-size:1.2rem;font-weight:800;">🛡️ nice X money অ্যাডমিন প্যানেল</h2>
          <div style="font-size:0.82rem;opacity:0.85;">এখান থেকে ওয়েবসাইট ও অ্যাপের সব লাইভ আপডেট দিন</div>
        </div>
        <button type="button" class="top-pill" id="adm-exit-btn">← ফিরে যান</button>
      </div>
    </div>
    <div class="admin-tabs-scroll">
      ${tabs.map((t) => `<button type="button" class="admin-tab-btn ${tab === t.id ? "active" : ""}" data-adm-tab="${t.id}">${t.label}</button>`).join("")}
    </div>
    ${body}
  `;
}

export function bindAdminEvents(root, ctx) {
  const { db, state, showToast, renderApp, goTab, openSubView, makeId, safeUrl, openModal, closeModal, maskPayoutName, formatProofMethod } = ctx;

  root.querySelector("#adm-exit-btn")?.addEventListener("click", () => goTab("home"));
  root.querySelectorAll("[data-adm-tab]").forEach((b) => {
    b.addEventListener("click", () => {
      state.adminTab = b.dataset.admTab;
      renderApp();
    });
  });

  // Live theme color picker & swatch sync
  const colorPicker = root.querySelector("#adm-theme-color");
  const colorHex = root.querySelector("#adm-theme-hex");
  const previewTheme = (hex) => {
    if (!/^#[0-9a-fA-F]{6}$/.test(hex)) return;
    if (colorPicker) colorPicker.value = hex;
    if (colorHex) colorHex.value = hex;
    document.documentElement.style.setProperty("--brand-primary", hex);
    root.querySelectorAll("[data-adm-swatch]").forEach((s) => {
      s.classList.toggle("active", s.dataset.admSwatch.toLowerCase() === hex.toLowerCase());
    });
  };
  colorPicker?.addEventListener("input", () => previewTheme(colorPicker.value));
  colorHex?.addEventListener("input", () => previewTheme(colorHex.value.trim()));
  root.querySelectorAll("[data-adm-swatch]").forEach((btn) => {
    btn.addEventListener("click", () => previewTheme(btn.dataset.admSwatch));
  });

  // Live preview for referral link input
  root.querySelector("#adm-ref-url")?.addEventListener("input", (ev) => {
    const pv = root.querySelector("#adm-ref-url-preview");
    if (!pv) return;
    const raw = String(ev.target.value || "").trim().replace(/\/$/, "");
    const demoCode = state.profile?.referralCode || "TAMIM12345";
    pv.textContent = raw ? `প্রিভিউ: ${raw}/?ref=${demoCode}` : "প্রিভিউ: একটি সঠিক https:// লিংক লিখুন";
  });

  // Save live website & payment updates atomically to BOTH app_config/settings and web_public/live
  root.querySelector("#adm-save-live-btn")?.addEventListener("click", async (e) => {
    const btn = e.currentTarget;
    const minDep = Math.max(10, parseInt(root.querySelector("#adm-min-dep").value || "100", 10));
    const maxDep = Math.max(minDep, parseInt(root.querySelector("#adm-max-dep").value || "100000", 10));
    const minWd = Math.max(10, parseInt(root.querySelector("#adm-min-wd").value || "50", 10));
    const refPct = Math.min(50, Math.max(0, parseInt(root.querySelector("#adm-ref-pct").value || "5", 10)));
    const gmailReward = Math.min(10000, Math.max(0, parseInt(root.querySelector("#adm-gmail-reward")?.value || "15", 10)));
    const gmailDailyLimit = Math.min(100000, Math.max(1, parseInt(root.querySelector("#adm-gmail-limit")?.value || "1000", 10)));
    const rawColor = (root.querySelector("#adm-theme-hex")?.value || root.querySelector("#adm-theme-color")?.value || "#ec0f65").trim();
    const themePrimaryColor = /^#[0-9a-fA-F]{6}$/.test(rawColor) ? rawColor : "#ec0f65";
    const refBaseRaw = (root.querySelector("#adm-ref-url")?.value || "").trim().replace(/\/+$/, "");
    if (refBaseRaw && !/^https?:\/\/.+/i.test(refBaseRaw)) {
      return showToast("সঠিক রেফারেল লিংক লিখুন (https:// দিয়ে শুরু করুন)।", true);
    }
    const referralBaseUrl = refBaseRaw ? safeUrl(refBaseRaw).replace(/\/+$/, "").slice(0, 300) : "";
    const websiteRaw = (root.querySelector("#adm-website-url")?.value || "").trim();
    if (websiteRaw && !/^https?:\/\/.+/i.test(websiteRaw)) {
      return showToast("সঠিক ওয়েবসাইট লিংক লিখুন (https:// দিয়ে শুরু করুন)।", true);
    }
    const websiteUrl = websiteRaw ? safeUrl(websiteRaw).slice(0, 300) : "";
    const bkash = root.querySelector("#adm-bkash").value.trim();
    const nagad = root.querySelector("#adm-nagad").value.trim();
    if (bkash.length < 6 || nagad.length < 6) {
      return showToast("সঠিক bKash ও Nagad নম্বর দিন।", true);
    }

    const waRaw = root.querySelector("#adm-wa-url")?.value.trim() || "";
    const ytRaw = root.querySelector("#adm-yt-url")?.value.trim() || "";
    const waSafe = waRaw ? safeUrl(waRaw) : "";
    const ytSafe = ytRaw ? safeUrl(ytRaw) : "https://www.youtube.com/";

    const webFields = {
      webHeroBadge: root.querySelector("#adm-hero-badge").value.trim().slice(0, 160),
      webHeroTitle: root.querySelector("#adm-hero-title").value.trim().slice(0, 160),
      webHeroSubtitle: root.querySelector("#adm-hero-subtitle").value.trim().slice(0, 400),
      webTickerMessage: root.querySelector("#adm-ticker").value.trim().slice(0, 400),
      referNoticeMessage: (root.querySelector("#adm-refer-notice")?.value || "").trim().slice(0, 400),
      gmailNoticeMessage: (root.querySelector("#adm-gmail-notice")?.value || "").trim().slice(0, 400),
      gmailInstruction: (root.querySelector("#adm-gmail-instruction")?.value || "").trim().slice(0, 500),
      gmailReportTime: (root.querySelector("#adm-gmail-report-time")?.value || "20-24 ঘন্টা").trim().slice(0, 80),
      gmailReward,
      gmailDailyLimit,
      themePrimaryColor,
      webVersion: root.querySelector("#adm-version").value.trim().slice(0, 40) || "v1.0.0",
      popupTitle: root.querySelector("#adm-popup-title").value.trim().slice(0, 120),
      popupMessage: root.querySelector("#adm-popup-msg").value.trim().slice(0, 500),
      popupButtonText: root.querySelector("#adm-popup-btn").value.trim().slice(0, 100),
      telegramUrl: safeUrl(root.querySelector("#adm-tg-url").value.trim()) || "https://t.me/nicexmoney",
      whatsappUrl: waSafe,
      youtubeUrl: ytSafe || "https://www.youtube.com/",
      helplineNumber: root.querySelector("#adm-helpline").value.trim().slice(0, 30) || "01954421577",
      referralBaseUrl,
      websiteUrl,
      maintenanceMode: root.querySelector("#adm-maint-mode").checked,
      maintenanceMessage: root.querySelector("#adm-maint-msg").value.trim().slice(0, 400),
      enableMyJobs: root.querySelector("#adm-en-jobs").checked,
      enableWatchAds: root.querySelector("#adm-en-ads").checked,
      enableCaptcha: root.querySelector("#adm-en-captcha").checked,
      enablePackages: root.querySelector("#adm-en-pkgs").checked,
      enableGmailSell: root.querySelector("#adm-en-gmail")?.checked ?? true,
      enableSpin: root.querySelector("#adm-en-spin")?.checked ?? true,
      enableTeam: root.querySelector("#adm-en-team")?.checked ?? true,
      enableDailyMonthly: root.querySelector("#adm-en-dm")?.checked ?? true,
      enableJobPost: root.querySelector("#adm-en-jobpost")?.checked ?? true,
      enableRecharge: root.querySelector("#adm-en-recharge")?.checked ?? true,
      enableWithdraw: root.querySelector("#adm-en-withdraw")?.checked ?? true,
      enableDeposit: root.querySelector("#adm-en-deposit")?.checked ?? true,
      enableRefer: root.querySelector("#adm-en-refer")?.checked ?? true,
      enableDailyGift: root.querySelector("#adm-en-gift")?.checked ?? true,
      updatedAt: serverTimestamp()
    };

    const appConfigData = {
      ...webFields,
      bkashNumber: bkash.slice(0, 20),
      nagadNumber: nagad.slice(0, 20),
      minDeposit: minDep,
      maxDeposit: maxDep,
      minWithdraw: minWd,
      referralCommissionPercent: refPct
    };

    btn.disabled = true;
    try {
      const batch = writeBatch(db);
      batch.set(doc(db, "app_config", "settings"), appConfigData, { merge: true });
      batch.set(doc(db, "web_public", "live"), webFields, { merge: true });
      await batch.commit();
      showToast("🚀 লাইভ আপডেট সফলভাবে ওয়েবসাইট ও অ্যাপে প্রকাশ হয়েছে!");
    } catch (err) {
      showToast(err?.message || "আপডেট সেভ করা যায়নি।", true);
    } finally {
      btn.disabled = false;
    }
  });

  // Copy Gmail email/password
  root.querySelectorAll("[data-adm-gm-copy]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const val = btn.dataset.admGmCopy || "";
      navigator.clipboard?.writeText(val).then(() => showToast("কপি হয়েছে!")).catch(() => showToast("কপি করা যায়নি", true));
    });
  });

  // Approve / Reject Gmail submission
  root.querySelectorAll("[data-adm-gm]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const subId = btn.dataset.admGm;
      const act = btn.dataset.admGmAct;
      const sub = (state.adminGmailSubmissions || []).find((x) => x.id === subId);
      if (!sub || sub.status !== "PENDING") return;
      btn.disabled = true;
      try {
        const reward = Math.max(0, Math.floor(Number(sub.rewardAmount || 0)));
        const batch = writeBatch(db);
        batch.update(doc(db, "gmail_submissions", subId), {
          status: act,
          adminNote: act === "APPROVED" ? "অ্যাডমিন অনুমোদন করেছে" : "ভুল তথ্য বা লগআউট না করায় বাতিল",
          updatedAt: serverTimestamp()
        });
        if (act === "APPROVED" && reward > 0) {
          const usnap = await getDoc(doc(db, "users", sub.userId));
          if (usnap.exists()) {
            const u = usnap.data();
            batch.update(doc(db, "users", sub.userId), {
              balance: Number(u.balance || 0) + reward,
              totalIncome: Number(u.totalIncome || 0) + reward,
              updatedAt: serverTimestamp()
            });
          }
          batch.set(doc(db, "transactions", `gmsub_${subId}`), {
            userId: sub.userId,
            type: "EARNING",
            amount: reward,
            amountPoisha: 0,
            title: "জিমেইল সেল আয়",
            description: String(sub.email || "").slice(0, 120),
            method: "GMAIL_SELL",
            referenceId: subId,
            status: "COMPLETED",
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
          });
        }
        await batch.commit();
        showToast(act === "APPROVED" ? `জিমেইল অনুমোদিত ও +৳${reward} যোগ হয়েছে!` : "জিমেইল বাতিল করা হয়েছে।");
      } catch (err) {
        showToast(err?.message || "ব্যর্থ হয়েছে।", true);
        btn.disabled = false;
      }
    });
  });

  // Delete Gmail submission
  root.querySelectorAll("[data-adm-gm-del]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const subId = btn.dataset.admGmDel;
      try {
        await deleteDoc(doc(db, "gmail_submissions", subId));
        showToast("জিমেইল রেকর্ড মুছে ফেলা হয়েছে।");
      } catch (err) {
        showToast(err?.message || "মুছে ফেলা যায়নি।", true);
      }
    });
  });

  // Approve / Reject Deposit (with Automatic Referral Deposit Bonus!)
  root.querySelectorAll("[data-adm-dep]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const depId = btn.dataset.admDep;
      const act = btn.dataset.admAct;
      const dep = (state.adminDeposits || []).find((d) => d.id === depId);
      if (!dep || dep.status !== "PENDING") return;
      btn.disabled = true;
      try {
        const batch = writeBatch(db);
        let autoBonusMsg = "";
        batch.update(doc(db, "deposits", depId), { status: act, updatedAt: serverTimestamp() });
        if (act === "APPROVED") {
          const usnap = await getDoc(doc(db, "users", dep.userId));
          if (usnap.exists()) {
            const u = usnap.data();
            const depAmt = Math.round(Number(dep.amount || 0));
            batch.update(doc(db, "users", dep.userId), {
              balance: increment(depAmt),
              totalDeposit: increment(depAmt),
              updatedAt: serverTimestamp()
            });

            // Automatic Referral Commission Bonus on Deposit Approval (atomic increment, O(1) referral doc lookup)
            const refUid = String(u.referredByUid || "").trim();
            const pctRaw = Number(state.appConfig?.referralCommissionPercent ?? state.webPublic?.referralCommissionPercent ?? 10);
            const pct = Math.max(0, Math.min(50, Number.isFinite(pctRaw) ? pctRaw : 10));
            const commAmt = Math.floor((depAmt * pct) / 100);
            if (refUid && refUid !== dep.userId && commAmt >= 1) {
              const refSnap = await getDoc(doc(db, "users", refUid));
              if (refSnap.exists()) {
                batch.update(doc(db, "users", refUid), {
                  balance: increment(commAmt),
                  totalIncome: increment(commAmt),
                  updatedAt: serverTimestamp()
                });
                batch.set(doc(db, "transactions", `refcomm_${depId}`), {
                  userId: refUid,
                  type: "EARNING",
                  amount: commAmt,
                  amountPoisha: 0,
                  title: `রেফারেল ডিপোজিট বোনাস (${pct}%)`,
                  description: `${String(u.name || dep.userName || "User").slice(0, 50)} এর ৳${depAmt} ডিপোজিট থেকে অটো কমিশন`,
                  method: "REFERRAL",
                  referenceId: depId,
                  status: "COMPLETED",
                  createdAt: serverTimestamp(),
                  updatedAt: serverTimestamp()
                }, { merge: true });
                try {
                  const refRecRef = doc(db, "referrals", `ref_${dep.userId}`);
                  const refRecSnap = await getDoc(refRecRef);
                  if (refRecSnap.exists()) {
                    batch.update(refRecRef, {
                      commissionAmount: increment(commAmt),
                      status: "VERIFIED",
                      updatedAt: serverTimestamp()
                    });
                  }
                } catch {}
                autoBonusMsg = ` রেফারারকে ৳${commAmt} (${pct}%) অটো বোনাস দেওয়া হয়েছে!`;
              }
            }
          }
        }
        batch.set(doc(db, "transactions", `dep_${depId}`), {
          status: act,
          description: act === "APPROVED" ? "Approved by admin" : "Rejected by admin",
          updatedAt: serverTimestamp()
        }, { merge: true });
        await batch.commit();
        showToast(act === "APPROVED" ? `ডিপোজিট অনুমোদিত হয়েছে!${autoBonusMsg}` : "ডিপোজিট বাতিল করা হয়েছে।");
      } catch (err) {
        showToast(err?.message || "ব্যর্থ হয়েছে।", true);
        btn.disabled = false;
      }
    });
  });

  // Complete / Reject Withdrawal or Recharge
  root.querySelectorAll("[data-adm-wd]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const wdId = btn.dataset.admWd;
      const act = btn.dataset.admAct;
      const wd = (state.adminWithdrawals || []).find((w) => w.id === wdId);
      if (!wd || wd.status !== "PENDING") return;
      btn.disabled = true;
      try {
        const batch = writeBatch(db);
        batch.update(doc(db, "withdrawals", wdId), { status: act, updatedAt: serverTimestamp() });
        if (act === "COMPLETED") {
          const wdAmt = Math.min(1000000, Math.max(1, Math.round(Number(wd.amount || 0))));
          const rawName = String(wd.userName || "User").trim() || "User";
          const masked = typeof maskPayoutName === "function"
            ? maskPayoutName(rawName)
            : (rawName.length <= 2 ? `${rawName} ***` : `${rawName.slice(0, 3)}***`);
          const mLabel = typeof formatProofMethod === "function"
            ? formatProofMethod(wd.method)
            : (String(wd.method || "").toUpperCase() === "NAGAD" ? "Nagad personal" : "Bkash personal");
          batch.set(doc(db, "payment_proofs", wdId), {
            initial: rawName.charAt(0).slice(0, 4) || "U",
            maskedName: String(masked).slice(0, 24),
            method: String(mLabel).slice(0, 40),
            amount: wdAmt,
            status: "COMPLETED",
            paidAt: serverTimestamp()
          });
        } else if (act === "REJECTED") {
          const wdAmt = Math.round(Number(wd.amount || 0));
          const usnap = await getDoc(doc(db, "users", wd.userId));
          if (usnap.exists()) {
            const u = usnap.data();
            batch.update(doc(db, "users", wd.userId), {
              balance: increment(wdAmt),
              totalWithdraw: Math.max(0, Number(u.totalWithdraw || 0) - wdAmt),
              updatedAt: serverTimestamp()
            });
          }
          batch.delete(doc(db, "payment_proofs", wdId));
        }
        const txMatch = (state.adminTransactions || []).find((t) => t.referenceId === wdId);
        if (txMatch) {
          batch.update(doc(db, "transactions", txMatch.id), {
            status: act,
            description: act === "COMPLETED" ? "Payment completed" : "Refunded by admin",
            updatedAt: serverTimestamp()
          });
        }
        await batch.commit();
        showToast(act === "COMPLETED" ? "পেমেন্ট সম্পন্ন!" : "বাতিল ও টাকা রিফান্ড হয়েছে।");
      } catch (err) {
        showToast(err?.message || "ব্যর্থ হয়েছে।", true);
        btn.disabled = false;
      }
    });
  });

  // Delete Deposit + linked transaction history
  const confirmAdminDelete = (title, message, onConfirm) => {
    openModal(`
      <div class="modal-header">
        <strong style="color:#DC2626;">${escapeHtml(title)}</strong>
        <button type="button" class="modal-close-btn" data-close-modal>✕</button>
      </div>
      <p style="font-size:0.9rem;color:#334155;line-height:1.55;margin-bottom:14px;">${message}</p>
      <div class="btn-row">
        <button type="button" class="btn-outline" data-close-modal style="flex:1;">বাতিল</button>
        <button type="button" class="btn-danger" id="adm-confirm-del-btn" style="flex:1;">হ্যাঁ, মুছুন</button>
      </div>
    `);
    document.getElementById("adm-confirm-del-btn")?.addEventListener("click", async (ev) => {
      ev.currentTarget.disabled = true;
      try {
        await onConfirm();
        closeModal();
      } catch (err) {
        showToast(err?.message || "মুছে ফেলা যায়নি।", true);
        ev.currentTarget.disabled = false;
      }
    });
  };

  root.querySelectorAll("[data-adm-dep-del]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const depId = btn.dataset.admDepDel;
      const dep = (state.adminDeposits || []).find((d) => d.id === depId);
      confirmAdminDelete(
        "ডিপোজিট রেকর্ড মুছবেন?",
        `<strong>${escapeHtml(dep?.userName || "")}</strong> এর ৳${Number(dep?.amount || 0)} ডিপোজিট রিকোয়েস্ট ও সংশ্লিষ্ট হিস্ট্রি স্থায়ীভাবে মুছে ফেলা হবে।`,
        async () => {
          await deleteDoc(doc(db, "deposits", depId));
          const txIds = new Set([`dep_${depId}`]);
          (state.adminTransactions || []).forEach((t) => {
            if (t.referenceId === depId) txIds.add(t.id);
          });
          for (const tid of txIds) {
            try { await deleteDoc(doc(db, "transactions", tid)); } catch {}
          }
          state.adminDeposits = (state.adminDeposits || []).filter((d) => d.id !== depId);
          state.adminTransactions = (state.adminTransactions || []).filter((t) => !txIds.has(t.id));
          showToast("ডিপোজিট রেকর্ড মুছে ফেলা হয়েছে।");
          renderApp();
        }
      );
    });
  });

  // Delete Withdrawal/Recharge + linked transaction history
  root.querySelectorAll("[data-adm-wd-del]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const wdId = btn.dataset.admWdDel;
      const wd = (state.adminWithdrawals || []).find((w) => w.id === wdId);
      confirmAdminDelete(
        "উত্তোলন / রিচার্জ রেকর্ড মুছবেন?",
        `<strong>${escapeHtml(wd?.userName || "")}</strong> এর ৳${Number(wd?.amount || 0)} উত্তোলন/রিচার্জ রিকোয়েস্ট ও সংশ্লিষ্ট হিস্ট্রি স্থায়ীভাবে মুছে ফেলা হবে।`,
        async () => {
          await deleteDoc(doc(db, "withdrawals", wdId));
          const txIds = new Set();
          (state.adminTransactions || []).forEach((t) => {
            if (t.referenceId === wdId) txIds.add(t.id);
          });
          for (const tid of txIds) {
            try { await deleteDoc(doc(db, "transactions", tid)); } catch {}
          }
          try { await deleteDoc(doc(db, "payment_proofs", wdId)); } catch {}
          state.adminWithdrawals = (state.adminWithdrawals || []).filter((w) => w.id !== wdId);
          state.paymentProofs = (state.paymentProofs || []).filter((p) => p.id !== wdId);
          state.adminTransactions = (state.adminTransactions || []).filter((t) => !txIds.has(t.id));
          showToast("উত্তোলন রেকর্ড মুছে ফেলা হয়েছে।");
          renderApp();
        }
      );
    });
  });

  // Delete orphan deposit/withdraw transaction history item
  root.querySelectorAll("[data-adm-tx-del]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const txId = btn.dataset.admTxDel;
      const tx = (state.adminTransactions || []).find((t) => t.id === txId);
      confirmAdminDelete(
        "লেনদেন হিস্ট্রি মুছবেন?",
        `<strong>${escapeHtml(tx?.title || tx?.type || "লেনদেন")}</strong> (৳${Number(tx?.amount || 0)}) রেকর্ডটি স্থায়ীভাবে মুছে ফেলা হবে।`,
        async () => {
          await deleteDoc(doc(db, "transactions", txId));
          state.adminTransactions = (state.adminTransactions || []).filter((t) => t.id !== txId);
          showToast("লেনদেন হিস্ট্রি মুছে ফেলা হয়েছে।");
          renderApp();
        }
      );
    });
  });

  // Create Admin Micro Job
  root.querySelector("#adm-job-create-btn")?.addEventListener("click", async (e) => {
    const title = root.querySelector("#adm-job-title").value.trim();
    const desc = root.querySelector("#adm-job-desc").value.trim();
    const cat = root.querySelector("#adm-job-cat").value;
    const reward = parseInt(root.querySelector("#adm-job-reward").value || "0", 10);
    const spots = parseInt(root.querySelector("#adm-job-spots").value || "0", 10);
    const url = safeUrl(root.querySelector("#adm-job-url").value.trim());
    if (title.length < 2 || desc.length < 4 || reward < 1 || spots < 1) {
      return showToast("সব তথ্য সঠিকভাবে দিন।", true);
    }
    e.currentTarget.disabled = true;
    try {
      const jobId = makeId("ajob");
      const data = {
        creatorUid: state.user.uid,
        creatorName: "Admin",
        creatorRole: "ADMIN",
        category: cat,
        title: title.slice(0, 120),
        description: desc.slice(0, 800),
        rewardPerSpot: reward,
        totalSpots: spots,
        completedSpots: 0,
        totalBudget: reward * spots,
        status: "ACTIVE",
        proofSteps: ["কাজটি সম্পন্ন করে স্ক্রিনশট দিন"],
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      };
      if (url) data.actionUrl = url;
      await setDoc(doc(db, "micro_jobs", jobId), data);
      showToast("নতুন অ্যাডমিন জব চালু হয়েছে!");
      renderApp();
    } catch (err) {
      showToast(err?.message || "জব তৈরি করা যায়নি।", true);
      e.currentTarget.disabled = false;
    }
  });

  // Toggle / Approve / Reject Micro Job
  root.querySelectorAll("[data-adm-job]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        await updateDoc(doc(db, "micro_jobs", btn.dataset.admJob), {
          status: btn.dataset.admJstat,
          updatedAt: serverTimestamp()
        });
        showToast("জবের স্ট্যাটাস আপডেট হয়েছে!");
      } catch (err) {
        showToast(err?.message || "আপডেট ব্যর্থ।", true);
      }
    });
  });

  // Open any ACTIVE job from Admin Panel to complete & submit proof directly to its creator
  root.querySelectorAll("[data-adm-do-job]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const jobId = btn.dataset.admDoJob;
      const job = (state.adminJobs || []).find((j) => j.id === jobId)
        || (state.microJobs || []).find((j) => j.id === jobId);
      if (!job) return showToast("জবটি পাওয়া যায়নি।", true);
      state.selectedJob = job;
      state.returnToAdminJobs = true;
      state.proofFiles = [null, null, null, null, null];
      if (typeof openSubView === "function") openSubView("job_detail");
      else {
        state.subView = "job_detail";
        renderApp();
      }
    });
  });

  // Delete Micro Job
  root.querySelectorAll("[data-adm-job-del]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const jobId = btn.dataset.admJobDel;
      const job = (state.adminJobs || []).find((j) => j.id === jobId);
      confirmAdminDelete(
        "জব মুছে ফেলবেন?",
        `<strong>${escapeHtml(job?.title || "জব")}</strong> স্থায়ীভাবে মুছে ফেলা হবে।`,
        async () => {
          await deleteDoc(doc(db, "micro_jobs", jobId));
          state.adminJobs = (state.adminJobs || []).filter((j) => j.id !== jobId);
          showToast("জবটি মুছে ফেলা হয়েছে।");
          renderApp();
        }
      );
    });
  });

  // Admin Micro Job Submissions: Filter / Zoom Screenshot / Approve / Reject / Delete
  root.querySelectorAll("[data-adm-msub-filter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.adminJobSubFilter = btn.dataset.admMsubFilter || "ALL";
      renderApp();
    });
  });

  root.querySelectorAll("[data-adm-zoom-img]").forEach((img) => {
    img.addEventListener("click", () => {
      openModal(`
        <div class="modal-header"><strong>প্রুফ স্ক্রিনশট</strong><button type="button" class="modal-close-btn" data-close-modal>✕</button></div>
        <img src="${img.dataset.admZoomImg}" alt="Proof" style="width:100%;border-radius:12px;display:block;" />
      `);
    });
  });

  root.querySelectorAll("[data-adm-msub]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const subId = btn.dataset.admMsub;
      const act = btn.dataset.admMsubAct;
      const sub = (state.adminJobSubmissions || []).find((s) => s.id === subId);
      if (!sub || sub.status !== "PENDING") return;
      if (!isAdminOwnedJobSub(sub, state)) {
        return showToast("ইউজার-জবের প্রুফ শুধুমাত্র সেই কাজের ক্রিয়েটর অনুমোদন করতে পারবে।", true);
      }
      const card = btn.closest(".pkg-card");
      const actionBtns = card ? [...card.querySelectorAll("[data-adm-msub]")] : [btn];
      actionBtns.forEach((b) => { b.disabled = true; });

      try {
        const job = (state.adminJobs || []).find((j) => j.id === sub.jobId) || null;
        const jobSnap = await getDoc(doc(db, "micro_jobs", sub.jobId));
        const liveJob = jobSnap.exists() ? { id: jobSnap.id, ...jobSnap.data() } : job;
        const rewardInt = Math.max(0, Math.round(Number(sub.rewardAmount || liveJob?.rewardPerSpot || 0)));

        const buildBatch = (includeTx, includeJob) => {
          const b = writeBatch(db);
          if (act === "APPROVED") {
            if (rewardInt < 1) throw new Error("কাজের রিওয়ার্ড পরিমাণ সঠিক নয়।");
            b.update(doc(db, "micro_job_submissions", subId), {
              status: "APPROVED",
              adminNote: "Approved by admin",
              updatedAt: serverTimestamp()
            });
            if (includeJob && liveJob) {
              const curSpots = Number(liveJob.completedSpots || 0);
              const totalSpots = Math.max(1, Number(liveJob.totalSpots || 1));
              const nextSpots = Math.min(totalSpots, curSpots + 1);
              b.update(doc(db, "micro_jobs", sub.jobId), {
                completedSpots: nextSpots,
                status: nextSpots >= totalSpots ? "COMPLETED" : (liveJob.status || "ACTIVE"),
                updatedAt: serverTimestamp()
              });
            }
            b.update(doc(db, "users", sub.workerUid), {
              balance: increment(rewardInt),
              totalIncome: increment(rewardInt),
              updatedAt: serverTimestamp()
            });
            if (includeTx) {
              b.update(doc(db, "transactions", `mjob_${subId}`), {
                status: "APPROVED",
                description: "Verified Admin My Jobs reward credited",
                updatedAt: serverTimestamp()
              });
            }
          } else {
            b.update(doc(db, "micro_job_submissions", subId), {
              status: "REJECTED",
              adminNote: "Rejected by admin",
              updatedAt: serverTimestamp()
            });
            if (includeTx) {
              b.update(doc(db, "transactions", `mjob_${subId}`), {
                status: "REJECTED",
                description: "Rejected by admin",
                updatedAt: serverTimestamp()
              });
            }
          }
          return b;
        };

        const hasJobDoc = jobSnap.exists();
        try {
          await buildBatch(true, hasJobDoc).commit();
        } catch (firstErr) {
          if (firstErr?.code === "not-found") {
            await buildBatch(false, hasJobDoc).commit();
          } else {
            throw firstErr;
          }
        }
        showToast(act === "APPROVED" ? `অনুমোদিত হয়েছে ও ৳${rewardInt} ইউজারের ব্যালেন্সে যোগ হয়েছে!` : "প্রুফটি বাতিল করা হয়েছে।");
      } catch (err) {
        showToast(err?.message || "আপডেট করা যায়নি।", true);
        actionBtns.forEach((b) => { b.disabled = false; });
      }
    });
  });

  root.querySelectorAll("[data-adm-msub-del]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const subId = btn.dataset.admMsubDel;
      const sub = (state.adminJobSubmissions || []).find((s) => s.id === subId);
      if (!sub) return;
      confirmAdminDelete(
        "প্রুফটি ডিলিট করবেন?",
        `<strong>${escapeHtml(sub.workerName || "User")}</strong>-এর জমা দেওয়া <strong>${escapeHtml(sub.jobTitle || "কাজের প্রুফ")}</strong> স্থায়ীভাবে মুছে ফেলা হবে।`,
        async () => {
          await deleteDoc(doc(db, "micro_job_submissions", subId));
          state.adminJobSubmissions = (state.adminJobSubmissions || []).filter((s) => s.id !== subId);
          state.adminJobSubmissionsByRole = (state.adminJobSubmissionsByRole || []).filter((s) => s.id !== subId);
          state.adminJobSubmissionsByCreator = (state.adminJobSubmissionsByCreator || []).filter((s) => s.id !== subId);
          showToast("প্রুফটি ডিলিট করা হয়েছে।");
          renderApp();
        }
      );
    });
  });

  // Quick-save Top Scrolling Notification Bar from Notice & Ads tab
  root.querySelector("#adm-top-notice-save-btn")?.addEventListener("click", async (e) => {
    const btn = e.currentTarget;
    const text = (root.querySelector("#adm-top-notice-input")?.value || "").trim().slice(0, 400);
    btn.disabled = true;
    try {
      await setDoc(doc(db, "web_public", "live"), {
        webTickerMessage: text,
        updatedAt: serverTimestamp()
      }, { merge: true });
      state.webPublic = { ...(state.webPublic || {}), webTickerMessage: text };
      showToast(text ? "উপরের নোটিফিকেশন বার আপডেট হয়েছে!" : "উপরের নোটিফিকেশন বার খালি করা হয়েছে।");
      renderApp();
    } catch (err) {
      showToast(err?.message || "নোটিফিকেশন সেভ করা যায়নি।", true);
      btn.disabled = false;
    }
  });

  // Publish / Toggle / Delete Notice
  root.querySelector("#adm-nt-publish-btn")?.addEventListener("click", async (e) => {
    const title = root.querySelector("#adm-nt-title").value.trim();
    const msg = root.querySelector("#adm-nt-msg").value.trim();
    if (!title || !msg) return showToast("শিরোনাম ও মেসেজ লিখুন।", true);
    e.currentTarget.disabled = true;
    try {
      await setDoc(doc(db, "notices", makeId("nt")), {
        titleBn: title.slice(0, 150),
        titleEn: title.slice(0, 150),
        messageBn: msg.slice(0, 600),
        messageEn: msg.slice(0, 600),
        active: true,
        priority: 10,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      showToast("নোটিশ প্রকাশিত হয়েছে!");
      renderApp();
    } catch (err) {
      showToast(err?.message || "ব্যর্থ।", true);
      e.currentTarget.disabled = false;
    }
  });
  root.querySelectorAll("[data-adm-nt-toggle]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const n = (state.notices || []).find((x) => x.id === btn.dataset.admNtToggle);
      if (!n) return;
      try {
        await updateDoc(doc(db, "notices", n.id), { active: !n.active, updatedAt: serverTimestamp() });
        showToast("নোটিশ আপডেট হয়েছে!");
      } catch (err) { showToast(err?.message || "ব্যর্থ।", true); }
    });
  });
  root.querySelectorAll("[data-adm-nt-del]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try { await deleteDoc(doc(db, "notices", btn.dataset.admNtDel)); showToast("নোটিশ মুছে ফেলা হয়েছে।"); }
      catch (err) { showToast(err?.message || "ব্যর্থ।", true); }
    });
  });

  // Create / Delete Admin Sponsored Ad
  root.querySelector("#adm-ad-create-btn")?.addEventListener("click", async (e) => {
    const title = root.querySelector("#adm-ad-title").value.trim();
    const desc = root.querySelector("#adm-ad-desc").value.trim();
    const url = safeUrl(root.querySelector("#adm-ad-url").value.trim());
    const rc = parseInt(root.querySelector("#adm-ad-reward").value, 10);
    const dur = Math.min(60, Math.max(5, parseInt(root.querySelector("#adm-ad-dur").value || "30", 10)));
    const views = Math.max(1, parseInt(root.querySelector("#adm-ad-views").value || "200", 10));
    if (!title || !desc) return showToast("শিরোনাম ও বিবরণ লিখুন।", true);
    e.currentTarget.disabled = true;
    try {
      const data = {
        creatorUid: state.user.uid,
        creatorName: "Admin",
        creatorRole: "ADMIN",
        title: title.slice(0, 120),
        description: desc.slice(0, 400),
        rewardCoins: rc,
        durationSeconds: dur,
        targetViews: views,
        completedViews: 0,
        totalBudget: Math.ceil((rc * views) / 1000),
        status: "ACTIVE",
        sortOrder: 10,
        active: true,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      };
      if (url) data.actionUrl = url;
      await setDoc(doc(db, "sponsored_ads", makeId("ad")), data);
      showToast("নতুন অ্যাড প্রকাশিত হয়েছে!");
      renderApp();
    } catch (err) {
      showToast(err?.message || "ব্যর্থ।", true);
      e.currentTarget.disabled = false;
    }
  });
  root.querySelectorAll("[data-adm-ad-del]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try { await deleteDoc(doc(db, "sponsored_ads", btn.dataset.admAdDel)); showToast("অ্যাড মুছে ফেলা হয়েছে।"); }
      catch (err) { showToast(err?.message || "ব্যর্থ।", true); }
    });
  });

  // Users search / toggle / adjust balance
  const uSearch = root.querySelector("#adm-user-search");
  if (uSearch) {
    uSearch.addEventListener("input", (e) => {
      state.adminUserSearch = e.target.value;
      const pos = e.target.selectionStart;
      renderApp();
      const next = document.getElementById("adm-user-search");
      if (next) { next.focus(); try { next.setSelectionRange(pos, pos); } catch {} }
    });
  }
  root.querySelector("#adm-user-db-search-btn")?.addEventListener("click", async (e) => {
    const raw = (state.adminUserSearch || "").trim();
    if (!raw) return showToast("ইমেইল, ফোন নম্বর অথবা রেফার কোড লিখুন।", true);
    const btn = e.currentTarget;
    btn.disabled = true;
    try {
      const found = [];
      const seen = new Set();
      const pushSnap = (s) => s.forEach((d) => { if (!seen.has(d.id)) { seen.add(d.id); found.push({ id: d.id, ...d.data() }); } });
      if (raw.includes("@")) {
        pushSnap(await getDocs(query(collection(db, "users"), where("email", "==", raw))));
        pushSnap(await getDocs(query(collection(db, "users"), where("email", "==", raw.toLowerCase()))));
      } else {
        pushSnap(await getDocs(query(collection(db, "users"), where("phone", "==", raw))));
        pushSnap(await getDocs(query(collection(db, "users"), where("referralCode", "==", raw.toUpperCase()))));
      }
      if (!found.length) {
        const direct = await getDoc(doc(db, "users", raw)).catch(() => null);
        if (direct?.exists()) found.push({ id: direct.id, ...direct.data() });
      }
      if (!found.length) return showToast("ডাটাবেসে এই তথ্যে কোনো ইউজার পাওয়া যায়নি।", true);
      const existingIds = new Set((state.adminUsers || []).map((u) => u.id));
      state.adminUsers = [...found.filter((u) => !existingIds.has(u.id)), ...(state.adminUsers || [])];
      showToast(`${found.length} জন ইউজার পাওয়া গেছে!`);
      renderApp();
    } catch (err) {
      showToast(err?.message || "খুঁজতে সমস্যা হয়েছে।", true);
    } finally {
      btn.disabled = false;
    }
  });
  root.querySelectorAll("[data-adm-utoggle]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const u = (state.adminUsers || []).find((x) => x.id === btn.dataset.admUtoggle);
      if (!u) return;
      try {
        await updateDoc(doc(db, "users", u.id), {
          status: u.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE",
          updatedAt: serverTimestamp()
        });
        showToast("ইউজার স্ট্যাটাস আপডেট হয়েছে!");
      } catch (err) { showToast(err?.message || "ব্যর্থ।", true); }
    });
  });
  root.querySelectorAll("[data-adm-udel]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const u = (state.adminUsers || []).find((x) => x.id === btn.dataset.admUdel);
      if (!u) return;
      if (u.id === state.user?.uid || u.role === "ADMIN") {
        return showToast("অ্যাডমিন অ্যাকাউন্ট ডিলিট করা যাবে না।", true);
      }
      openModal(`
        <h3 style="margin-bottom:8px;color:#DC2626;">ইউজার ডিলিট করবেন?</h3>
        <p style="font-size:0.9rem;color:#334155;line-height:1.5;margin-bottom:12px;">
          <strong>${escapeHtml(u.name || "User")}</strong> (${escapeHtml(u.email || u.phone || u.id)}) অ্যাকাউন্টটি স্থায়ীভাবে অ্যাডমিন প্যানেলের তালিকা ও ডাটাবেস থেকে মুছে ফেলা হবে।
        </p>
        <div class="btn-row">
          <button type="button" class="btn-outline" data-close-modal style="flex:1;">বাতিল</button>
          <button type="button" id="adm-udel-confirm" class="btn-danger" style="flex:1;">হ্যাঁ, ডিলিট করুন</button>
        </div>
      `, (m) => {
        m.querySelector("#adm-udel-confirm")?.addEventListener("click", async (ev) => {
          const cBtn = ev.currentTarget;
          cBtn.disabled = true;
          try {
            await deleteDoc(doc(db, "users", u.id));
            state.adminUsers = (state.adminUsers || []).filter((x) => x.id !== u.id);
            closeModal();
            showToast("ইউজার সফলভাবে ডিলিট হয়েছে!");
            renderApp();
          } catch (err) {
            showToast(err?.message || "ইউজার ডিলিট করা যায়নি।", true);
            cBtn.disabled = false;
          }
        });
      });
    });
  });
  root.querySelectorAll("[data-adm-uadd]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const u = (state.adminUsers || []).find((x) => x.id === btn.dataset.admUadd);
      if (!u) return;
      openModal(`
        <div class="modal-header"><strong>ব্যালেন্স অ্যাড: ${ctx.escapeHtml(u.name)}</strong><button type="button" class="modal-close-btn" data-close-modal>✕</button></div>
        <label class="form-label">যোগ করার পরিমাণ (৳)</label>
        <input type="number" id="adm-bal-delta" class="plain-input" value="100" min="1" />
        <button type="button" id="adm-bal-confirm" class="primary-btn">যোগ করুন</button>
      `, (m) => {
        m.querySelector("#adm-bal-confirm").addEventListener("click", async () => {
          const add = parseInt(m.querySelector("#adm-bal-delta").value || "0", 10);
          if (!Number.isInteger(add) || add < 1) return showToast("সঠিক পরিমাণ দিন।", true);
          try {
            await updateDoc(doc(db, "users", u.id), {
              balance: increment(add),
              totalIncome: increment(add),
              updatedAt: serverTimestamp()
            });
            closeModal();
            showToast(`৳${add} যোগ করা হয়েছে!`);
          } catch (err) { showToast(err?.message || "ব্যর্থ।", true); }
        });
      });
    });
  });
}
