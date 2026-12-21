// nice X money — Full Web App connected to shared Firebase Auth & named Firestore database
import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  onAuthStateChanged,
  createUserWithEmailAndPassword,
  signInWithEmailAndPassword,
  signInWithPopup,
  GoogleAuthProvider,
  updateProfile,
  signOut
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore,
  doc,
  getDoc,
  collection,
  query,
  where,
  onSnapshot,
  writeBatch,
  serverTimestamp,
  updateDoc,
  setDoc
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";
import { renderAdminView, bindAdminEvents } from "./admin.js";

const cfg = window.NICE_X_MONEY_CONFIG || {};
const app = initializeApp({
  apiKey: cfg.apiKey,
  authDomain: cfg.authDomain,
  projectId: cfg.projectId,
  storageBucket: cfg.storageBucket,
  messagingSenderId: cfg.messagingSenderId,
  appId: cfg.appId
});
const auth = getAuth(app);
const db = getFirestore(app, cfg.databaseId);

if ("serviceWorker" in navigator) {
  navigator.serviceWorker.register("sw.js").catch(() => {});
}

// ---------- Constants ----------
const JOB_CATEGORIES = {
  ALL: "সকল ক্যাটাগরি",
  FACEBOOK: "Facebook",
  TIKTOK: "TikTok",
  YOUTUBE: "YouTube",
  SIGNUP: "Sign Up",
  TELEGRAM: "Telegram",
  WHATSAPP: "WhatsApp",
  OTHER: "অন্যান্য"
};

const JOB_ICONS = {
  FACEBOOK: "👍",
  TIKTOK: "🚀",
  YOUTUBE: "▶",
  SIGNUP: "✍",
  TELEGRAM: "✈",
  WHATSAPP: "💬",
  OTHER: "💼"
};

const OPERATORS = [
  { id: "RECHARGE_GP", label: "Grameenphone", img: "assets/op_gp.jpg" },
  { id: "RECHARGE_BL", label: "Banglalink", img: "assets/op_bl.jpg" },
  { id: "RECHARGE_ROBI", label: "Robi", img: "assets/op_robi.jpg" },
  { id: "RECHARGE_CIRKLE", label: "Skitto", img: "assets/op_cirkle.jpg" },
  { id: "RECHARGE_AIRTEL", label: "Airtel", img: "assets/op_airtel.jpg" },
  { id: "RECHARGE_TELETALK", label: "Teletalk", img: "assets/op_teletalk.jpg" }
];

const AD_REWARD_OPTIONS = [
  { label: "৳0.10", coins: 100 },
  { label: "৳0.20", coins: 200 },
  { label: "৳0.50", coins: 500 },
  { label: "৳0.60", coins: 600 },
  { label: "৳1.00", coins: 1000 },
  { label: "৳2.00", coins: 2000 }
];

// ---------- App State ----------
const state = {
  user: null,
  profile: null,
  appConfig: {
    bkashNumber: cfg.helplineNumber || "01954421577",
    nagadNumber: cfg.helplineNumber || "01954421577",
    minDeposit: 100,
    maxDeposit: 50000,
    minWithdraw: 50,
    referralCommissionPercent: 10,
    appDownloadUrl: ""
  },
  transactions: [],
  microJobs: [],
  myCreatedJobs: [],
  mySubmissions: [],
  creatorSubmissions: [],
  sponsoredAds: [],
  adClaims: [],
  deposits: [],
  withdrawals: [],
  packages: [],
  userPackages: [],
  notices: [],
  activeTab: "home",
  subView: null,
  jobSearch: "",
  jobCategory: "ALL",
  jobHistoryTab: "submitted",
  selectedJob: null,
  selectedJobForReview: null,
  selectedAd: null,
  adTimer: {
    adId: null,
    opened: false,
    startedAt: 0,
    elapsed: 0,
    ready: false,
    intervalId: null
  },
  proofFiles: [null, null, null],
  depositMethod: "BKASH",
  withdrawMethod: "BKASH",
  rechargeOp: "RECHARGE_GP",
  depositProofBase64: null,
  captchaCode: "",
  pendingReferralCode: "",
  isAdmin: false,
  adminTab: "updates",
  adminUserSearch: "",
  adminUsers: [],
  adminDeposits: [],
  adminWithdrawals: [],
  adminJobs: [],
  adminTransactions: [],
  adminUnsubscribers: [],
  webPublic: {},
  unsubscribers: [],
  telegramShown: false
};

// ---------- Helpers ----------
function escapeHtml(val) {
  return String(val ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function safeUrl(u) {
  const s = String(u || "").trim();
  if (!s) return "";
  try {
    const parsed = new URL(s);
    return parsed.protocol === "https:" || parsed.protocol === "http:" ? parsed.href : "";
  } catch {
    return "";
  }
}

function safeDataImage(src) {
  const s = String(src || "").trim();
  if (s.startsWith("data:image/jpeg;base64,") || s.startsWith("data:image/png;base64,")) return s;
  if (/^[A-Za-z0-9+/=]+$/.test(s) && s.length > 40) return "data:image/jpeg;base64," + s;
  return "";
}

function makeId(prefix) {
  const rand = Math.random().toString(36).slice(2, 8);
  return `${prefix}_${Date.now()}_${rand}`.replace(/[^a-zA-Z0-9_-]/g, "");
}

function todayDateStr() {
  return new Date().toISOString().slice(0, 10);
}

function formatWalletBdt(bdt, poisha = 0) {
  const total = Math.max(0, Math.round(Number(bdt || 0)) * 100 + Math.round(Number(poisha || 0)));
  const tk = Math.floor(total / 100);
  const ps = total % 100;
  return ps > 0 ? `৳${tk}.${String(ps).padStart(2, "0")}` : `৳${tk}`;
}

function formatPoishaAsBdt(poisha) {
  const p = Math.max(0, Math.round(Number(poisha || 0)));
  const tk = Math.floor(p / 100);
  const ps = p % 100;
  return `৳${tk}.${String(ps).padStart(2, "0")}`;
}

function formatTimestamp(ts) {
  if (!ts) return "";
  try {
    const d = typeof ts.toDate === "function" ? ts.toDate() : new Date(ts);
    return d.toLocaleString("bn-BD", {
      day: "2-digit",
      month: "short",
      hour: "2-digit",
      minute: "2-digit"
    });
  } catch {
    return "";
  }
}

function statusPillHtml(status) {
  const st = String(status || "").toUpperCase();
  if (st === "PENDING") return `<span class="status-pill pending">⏳ পেন্ডিং</span>`;
  if (st === "APPROVED" || st === "COMPLETED" || st === "ACTIVE") {
    const lbl = st === "ACTIVE" ? "সক্রিয়" : "সফল";
    return `<span class="status-pill done">✅ ${lbl}</span>`;
  }
  if (st === "REJECTED") return `<span class="status-pill rejected">❌ বাতিল</span>`;
  return `<span class="status-pill pending">${escapeHtml(st)}</span>`;
}

let toastTimer = null;
function showToast(msg, isError = false) {
  const el = document.getElementById("toast");
  if (!el) return;
  el.textContent = msg;
  el.className = `toast-banner ${isError ? "err" : "ok"}`;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.add("hidden"), 3400);
}

function mapAuthError(err) {
  const code = err?.code || "";
  if (code === "auth/operation-not-allowed") {
    return "ইমেইল/পাসওয়ার্ড সাইন-ইন Firebase Console-এ চালু করা নেই। অনুগ্রহ করে Firebase Authentication থেকে Email/Password চালু করুন অথবা 'গুগল দিয়ে চালিয়ে যান' বাটনে ক্লিক করুন।";
  }
  if (code === "auth/email-already-in-use") return "এই ইমেইল দিয়ে আগেই অ্যাকাউন্ট খোলা হয়েছে। লগইন ট্যাব থেকে লগইন করুন।";
  if (code === "auth/invalid-email") return "সঠিক ইমেইল ঠিকানা লিখুন।";
  if (code === "auth/weak-password") return "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।";
  if (code === "auth/invalid-credential" || code === "auth/wrong-password" || code === "auth/user-not-found") {
    return "ইমেইল বা পাসওয়ার্ড সঠিক নয়।";
  }
  if (code === "auth/popup-closed-by-user") return "গুগল সাইন-ইন বাতিল করা হয়েছে।";
  if (code === "auth/unauthorized-domain") {
    return "এই ডোমেইনটি Firebase Authentication > Authorized domains-এ যোগ করতে হবে।";
  }
  if (code === "auth/network-request-failed") return "ইন্টারনেট সংযোগ পরীক্ষা করুন।";
  return err?.message || "কিছু একটা সমস্যা হয়েছে। আবার চেষ্টা করুন।";
}

function generateCaptcha() {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  let out = "";
  for (let i = 0; i < 6; i++) {
    out += chars[Math.floor(Math.random() * chars.length)];
  }
  state.captchaCode = out;
  return out;
}

function compressImageToBase64(file, maxBase64Len = 85000) {
  return new Promise((resolve, reject) => {
    if (!file) return resolve(null);
    if (!file.type.startsWith("image/")) {
      return reject(new Error("শুধু ছবি (JPG/PNG) সিলেক্ট করুন।"));
    }
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("ছবি পড়া যায়নি।"));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error("ছবি লোড করা যায়নি।"));
      img.onload = () => {
        const canvas = document.createElement("canvas");
        let maxW = 900;
        let q = 0.72;
        const attempt = () => {
          const scale = Math.min(1, maxW / img.width);
          canvas.width = Math.max(1, Math.round(img.width * scale));
          canvas.height = Math.max(1, Math.round(img.height * scale));
          const ctx = canvas.getContext("2d");
          ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
          const dataUrl = canvas.toDataURL("image/jpeg", q);
          const raw = dataUrl.split(",")[1] || "";
          if (raw.length <= maxBase64Len || q <= 0.32) {
            if (raw.length > 155000) return reject(new Error("ছবি অনেক বড়। ছোট ছবি দিন।"));
            return resolve(raw);
          }
          q -= 0.14;
          maxW = Math.round(maxW * 0.8);
          attempt();
        };
        attempt();
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}

function makeRefCode(uid) {
  const cleaned = String(uid || "USER").toUpperCase().replace(/[^A-Z0-9]/g, "");
  return ("TAMIM" + cleaned.slice(0, 6)).padEnd(8, "X").slice(0, 12);
}

// ---------- Profile Creation & Firestore Sync ----------
async function ensureUserProfile(user, extra = {}) {
  const userRef = doc(db, "users", user.uid);
  const snap = await getDoc(userRef);
  if (snap.exists()) return snap.data();

  const refCode = makeRefCode(user.uid);
  const name = String(extra.name || user.displayName || "User").trim().slice(0, 80) || "User";
  const phone = String(extra.phone || "").trim().slice(0, 20);
  const email = String(user.email || "").trim().slice(0, 120);
  const inputRef = String(extra.referralCode || state.pendingReferralCode || "")
    .trim()
    .toUpperCase()
    .replace(/[^A-Z0-9]/g, "");

  let referredByCode = "";
  let referredByUid = "";
  if (inputRef && inputRef.length >= 4 && inputRef !== refCode) {
    try {
      const refDoc = await getDoc(doc(db, "referral_codes", inputRef));
      if (refDoc.exists()) {
        const d = refDoc.data();
        if (d?.uid && d.uid !== user.uid) {
          referredByUid = d.uid;
          referredByCode = inputRef;
        }
      }
    } catch {
      // ignore invalid referral lookup
    }
  }

  const profileData = {
    userId: user.uid,
    name,
    email,
    phone,
    phoneVerified: phone.length > 0,
    referralCode: refCode,
    role: "USER",
    status: "ACTIVE",
    balance: 100,
    balancePoisha: 0,
    totalIncome: 100,
    totalIncomePoisha: 0,
    totalDeposit: 0,
    totalWithdraw: 0,
    referralCount: 0,
    activePackagesCount: 0,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
  if (referredByUid) {
    profileData.referredByCode = referredByCode;
    profileData.referredByUid = referredByUid;
  }

  const batch = writeBatch(db);
  batch.set(userRef, profileData);
  batch.set(doc(db, "referral_codes", refCode), {
    uid: user.uid,
    displayName: name,
    code: refCode,
    createdAt: serverTimestamp()
  });
  batch.set(doc(db, "transactions", `welcome_${user.uid}`), {
    userId: user.uid,
    type: "EARNING",
    amount: 100,
    amountPoisha: 0,
    title: "Welcome Bonus",
    description: "Registration welcome bonus",
    method: "WELCOME_BONUS",
    referenceId: user.uid,
    status: "COMPLETED",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
  if (referredByUid) {
    batch.set(doc(db, "referrals", `ref_${user.uid}`), {
      referrerUid: referredByUid,
      referrerCode: referredByCode,
      referredUid: user.uid,
      referredName: name,
      commissionAmount: 0,
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  }
  await batch.commit();
  return profileData;
}

function clearAdminSubscriptions() {
  state.adminUnsubscribers.forEach((fn) => {
    try { fn(); } catch {}
  });
  state.adminUnsubscribers = [];
  state.adminUsers = [];
  state.adminDeposits = [];
  state.adminWithdrawals = [];
  state.adminJobs = [];
  state.adminTransactions = [];
}

function clearSubscriptions() {
  state.unsubscribers.forEach((fn) => {
    try { fn(); } catch {}
  });
  state.unsubscribers = [];
  clearAdminSubscriptions();
  stopAdTimer();
}

function applyWebPublicUi() {
  const wp = { ...state.appConfig, ...state.webPublic };
  const badge = document.getElementById("hero-eyebrow");
  const title = document.getElementById("hero-title");
  const sub = document.getElementById("hero-subtitle");
  const tickerBar = document.getElementById("live-ticker-bar");
  const tickerText = document.getElementById("live-ticker-text");
  const verBadge = document.getElementById("footer-version-badge");
  const maintOverlay = document.getElementById("maintenance-overlay");
  const maintMsg = document.getElementById("maintenance-message-text");
  const maintTg = document.getElementById("maintenance-telegram-link");

  if (badge && wp.webHeroBadge) badge.textContent = wp.webHeroBadge;
  if (title && wp.webHeroTitle) title.textContent = wp.webHeroTitle;
  if (sub && wp.webHeroSubtitle) sub.textContent = wp.webHeroSubtitle;
  if (verBadge && wp.webVersion) verBadge.textContent = wp.webVersion;

  const ticker = String(wp.webTickerMessage || "").trim();
  if (tickerBar && tickerText) {
    if (ticker) {
      tickerText.textContent = ticker;
      tickerBar.classList.remove("hidden");
    } else {
      tickerBar.classList.add("hidden");
    }
  }

  const tgUrl = safeUrl(wp.telegramUrl || cfg.telegramUrl || "https://t.me/shopxmoneyn");
  if (maintTg) maintTg.href = tgUrl;
  if (maintMsg && wp.maintenanceMessage) maintMsg.textContent = wp.maintenanceMessage;
  if (maintOverlay) {
    const showMaint = wp.maintenanceMode === true && !state.isAdmin;
    maintOverlay.classList.toggle("hidden", !showMaint);
  }

  const adminBtn = document.getElementById("top-admin-btn");
  if (adminBtn) adminBtn.classList.toggle("hidden", !state.isAdmin);
}

function subscribeAdminData() {
  clearAdminSubscriptions();
  const sortDesc = (arr) =>
    arr.sort((a, b) => {
      const ta = a.createdAt?.toMillis ? a.createdAt.toMillis() : 0;
      const tb = b.createdAt?.toMillis ? b.createdAt.toMillis() : 0;
      return tb - ta;
    });
  const add = (u) => state.adminUnsubscribers.push(u);

  add(onSnapshot(collection(db, "users"), (snap) => {
    state.adminUsers = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.subView === "admin") renderApp();
  }, () => {}));
  add(onSnapshot(collection(db, "deposits"), (snap) => {
    state.adminDeposits = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.subView === "admin") renderApp();
  }, () => {}));
  add(onSnapshot(collection(db, "withdrawals"), (snap) => {
    state.adminWithdrawals = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.subView === "admin") renderApp();
  }, () => {}));
  add(onSnapshot(collection(db, "micro_jobs"), (snap) => {
    state.adminJobs = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.subView === "admin") renderApp();
  }, () => {}));
  add(onSnapshot(collection(db, "transactions"), (snap) => {
    state.adminTransactions = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.subView === "admin") renderApp();
  }, () => {}));
}

async function detectAndBindAdmin(user) {
  let isAdm = user.email === "samimco520@gmail.com" && user.emailVerified;
  if (!isAdm) {
    try {
      const snap = await getDoc(doc(db, "admins", user.uid));
      if (snap.exists()) isAdm = true;
    } catch {
      // not admin
    }
  }
  state.isAdmin = isAdm;
  applyWebPublicUi();
  if (isAdm) subscribeAdminData();
  else clearAdminSubscriptions();
}

function subscribeUserData(uid) {
  clearSubscriptions();

  const sortDesc = (arr) =>
    arr.sort((a, b) => {
      const ta = a.createdAt?.toMillis ? a.createdAt.toMillis() : 0;
      const tb = b.createdAt?.toMillis ? b.createdAt.toMillis() : 0;
      return tb - ta;
    });

  const add = (unsub) => state.unsubscribers.push(unsub);

  add(onSnapshot(doc(db, "users", uid), (snap) => {
    if (snap.exists()) {
      state.profile = { id: snap.id, ...snap.data() };
      renderApp();
    }
  }));

  add(onSnapshot(doc(db, "app_config", "settings"), (snap) => {
    if (snap.exists()) {
      state.appConfig = { ...state.appConfig, ...snap.data() };
      renderApp();
    }
  }, () => {}));

  add(onSnapshot(query(collection(db, "transactions"), where("userId", "==", uid)), (snap) => {
    state.transactions = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    renderApp();
  }, () => {}));

  add(onSnapshot(query(collection(db, "micro_jobs"), where("status", "==", "ACTIVE")), (snap) => {
    state.microJobs = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    renderApp();
  }, () => {}));

  add(onSnapshot(query(collection(db, "micro_jobs"), where("creatorUid", "==", uid)), (snap) => {
    state.myCreatedJobs = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    renderApp();
  }, () => {}));

  add(onSnapshot(query(collection(db, "micro_job_submissions"), where("workerUid", "==", uid)), (snap) => {
    state.mySubmissions = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    renderApp();
  }, () => {}));

  add(onSnapshot(query(collection(db, "micro_job_submissions"), where("jobCreatorUid", "==", uid)), (snap) => {
    state.creatorSubmissions = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    renderApp();
  }, () => {}));

  add(onSnapshot(collection(db, "sponsored_ads"), (snap) => {
    state.sponsoredAds = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => (a.sortOrder ?? 999) - (b.sortOrder ?? 999));
    renderApp();
  }, () => {}));

  add(onSnapshot(query(collection(db, "ad_watch_claims"), where("userId", "==", uid)), (snap) => {
    state.adClaims = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    renderApp();
  }, () => {}));

  add(onSnapshot(query(collection(db, "deposits"), where("userId", "==", uid)), (snap) => {
    state.deposits = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    renderApp();
  }, () => {}));

  add(onSnapshot(query(collection(db, "withdrawals"), where("userId", "==", uid)), (snap) => {
    state.withdrawals = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    renderApp();
  }, () => {}));

  add(onSnapshot(collection(db, "packages"), (snap) => {
    state.packages = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .filter((p) => p.active !== false)
      .sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0));
    renderApp();
  }, () => {}));

  add(onSnapshot(query(collection(db, "user_packages"), where("userId", "==", uid)), (snap) => {
    state.userPackages = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    renderApp();
  }, () => {}));

  add(onSnapshot(collection(db, "notices"), (snap) => {
    state.notices = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .filter((n) => n.active !== false)
      .sort((a, b) => (b.priority ?? 0) - (a.priority ?? 0));
    renderApp();
  }, () => {}));
}

// ---------- Modal Helpers ----------
const modalRoot = document.getElementById("modal-root");
function openModal(html, onBind) {
  modalRoot.innerHTML = `<div class="modal-card">${html}</div>`;
  modalRoot.classList.remove("hidden");
  modalRoot.onclick = (e) => {
    if (e.target === modalRoot) closeModal();
  };
  modalRoot.querySelectorAll("[data-close-modal]").forEach((btn) => {
    btn.addEventListener("click", closeModal);
  });
  if (typeof onBind === "function") onBind(modalRoot);
}

function closeModal() {
  modalRoot.classList.add("hidden");
  modalRoot.innerHTML = "";
}

function showTelegramPopupOnce() {
  if (state.telegramShown || sessionStorage.getItem("nxm_tg_seen") === "1") return;
  state.telegramShown = true;
  sessionStorage.setItem("nxm_tg_seen", "1");
  const wp = { ...state.appConfig, ...state.webPublic };
  const tgUrl = safeUrl(wp.telegramUrl || cfg.telegramUrl || "https://t.me/shopxmoneyn");
  const pTitle = wp.popupTitle || "জরুরী নোটিশ";
  const pMsg = wp.popupMessage || "সব নতুন কাজ, আপডেট এবং পেমেন্ট প্রুফ সবার আগে পেতে আমাদের অফিসিয়াল টেলিগ্রাম চ্যানেলে জয়েন হন!";
  const pBtn = wp.popupButtonText || "✈️ আমাদের অফিসিয়াল টেলিগ্রামে জয়েন হন";
  openModal(`
    <div class="popup-bell-wrap">
      <div class="bell-ring">🔔</div>
    </div>
    <h3 style="text-align:center;font-size:1.3rem;font-weight:800;margin-bottom:8px;">${escapeHtml(pTitle)}</h3>
    <p style="text-align:center;color:#475569;font-size:0.95rem;line-height:1.55;margin-bottom:16px;">
      ${escapeHtml(pMsg)}
    </p>
    <a href="${escapeHtml(tgUrl)}" target="_blank" rel="noopener" class="btn-blue" style="width:100%;margin-bottom:10px;">
      ${escapeHtml(pBtn)}
    </a>
    <button type="button" class="btn-outline" style="width:100%;" data-close-modal>পরে দেখবো</button>
  `);
}

function showHelplineModal() {
  const wp = { ...state.appConfig, ...state.webPublic };
  const tgUrl = safeUrl(wp.telegramUrl || cfg.telegramUrl || "https://t.me/shopxmoneyn");
  const imoNum = wp.helplineNumber || cfg.helplineNumber || "01954421577";
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.15rem;font-weight:800;">🎧 হেল্প লাইন ও সাপোর্ট</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <p style="color:#475569;font-size:0.92rem;margin-bottom:12px;">
      যেকোনো সমস্যা, ডিপোজিট, উত্তোলন বা কাজের বিষয়ে আমাদের সাথে যোগাযোগ করুন:
    </p>
    <div class="copy-box">
      <span>imo নম্বর: ${escapeHtml(imoNum)}</span>
      <button type="button" class="btn-sm btn-outline" id="copy-imo-btn">কপি</button>
    </div>
    <div class="support-pill-row">
      <a href="${escapeHtml(tgUrl)}" target="_blank" rel="noopener" class="btn-blue" style="flex:1;">✈️ টেলিগ্রাম</a>
      <a href="tel:${escapeHtml(imoNum)}" class="btn-green-pill" style="flex:1;">📞 কল করুন</a>
    </div>
  `, (root) => {
    root.querySelector("#copy-imo-btn")?.addEventListener("click", () => {
      navigator.clipboard?.writeText(imoNum).catch(() => {});
      showToast("imo নম্বর কপি হয়েছে!");
    });
  });
}

// ---------- Navigation Helpers ----------
function goTab(tab) {
  state.activeTab = tab;
  state.subView = null;
  state.selectedJob = null;
  state.selectedJobForReview = null;
  if (tab !== "ads") {
    state.selectedAd = null;
    stopAdTimer();
  }
  document.querySelectorAll(".bottom-nav .nav-item").forEach((b) => {
    b.classList.toggle("active", b.dataset.tab === tab);
  });
  renderApp();
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function openSubView(name) {
  state.subView = name;
  if (name === "captcha" && !state.captchaCode) generateCaptcha();
  renderApp();
  window.scrollTo({ top: 0, behavior: "smooth" });
}

// ---------- Renderers ----------
function renderApp() {
  const container = document.getElementById("app-content");
  if (!container || !state.user) return;
  if (!state.profile) {
    container.innerHTML = `<div class="empty-state">প্রোফাইল লোড হচ্ছে...</div>`;
    return;
  }

  let html = "";
  if (state.subView === "admin" && state.isAdmin) {
    html = renderAdminView(state, { escapeHtml, statusPillHtml, formatPoishaAsBdt, formatWalletBdt });
    container.innerHTML = html;
    bindAdminEvents(container, { db, state, showToast, renderApp, goTab, makeId, safeUrl, escapeHtml, openModal, closeModal });
    return;
  }
  const wp = { ...state.appConfig, ...state.webPublic };
  if (state.subView === "captcha") html = wp.enableCaptcha === false && !state.isAdmin ? `<div class="empty-state">ক্যাপচা টাইপিং সাময়িকভাবে বন্ধ আছে।</div>` : renderCaptchaView();
  else if (state.subView === "deposit") html = renderDepositView();
  else if (state.subView === "withdraw") html = renderWithdrawView();
  else if (state.subView === "recharge") html = renderRechargeView();
  else if (state.subView === "packages") html = wp.enablePackages === false && !state.isAdmin ? `<div class="empty-state">প্যাকেজ সমূহ সাময়িকভাবে বন্ধ আছে।</div>` : renderPackagesView();
  else if (state.subView === "transactions") html = renderTransactionsView();
  else if (state.subView === "job_history") html = renderJobHistoryView();
  else if (state.subView === "job_detail") html = renderJobDetailView();
  else if (state.subView === "ad_detail") html = renderAdDetailView();
  else if (state.subView === "my_ads") html = renderMyAdsView();
  else if (state.subView === "ad_history") html = renderAdHistoryView();
  else if (state.activeTab === "home") html = renderHomeView();
  else if (state.activeTab === "jobs") html = wp.enableMyJobs === false && !state.isAdmin ? `<div class="empty-state">মাই জবস সাময়িকভাবে বন্ধ আছে।</div>` : renderJobsView();
  else if (state.activeTab === "ads") html = wp.enableWatchAds === false && !state.isAdmin ? `<div class="empty-state">অ্যাড দেখা সাময়িকভাবে বন্ধ আছে।</div>` : renderAdsView();
  else if (state.activeTab === "refer") html = renderReferView();
  else if (state.activeTab === "profile") html = renderProfileView();

  container.innerHTML = html;
  bindAppEvents(container);
}

function txRowHtml(tx) {
  const isCredit = tx.type === "EARNING" || tx.type === "DEPOSIT" || tx.type === "REFERRAL";
  const sign = isCredit ? "+" : "-";
  const amtStr = formatWalletBdt(tx.amount || 0, tx.amountPoisha || 0);
  return `
    <div class="tx-card">
      <div style="min-width:0;flex:1;">
        <div class="tx-title">${escapeHtml(tx.title || tx.method || "Transaction")}</div>
        <div class="tx-desc">${escapeHtml(tx.description || "")}</div>
        <div class="tx-desc">${escapeHtml(formatTimestamp(tx.createdAt))}</div>
      </div>
      <div class="tx-status-col">
        <div class="tx-amount ${isCredit ? "credit" : "debit"}">${sign}${amtStr}</div>
        ${statusPillHtml(tx.status)}
      </div>
    </div>
  `;
}

function renderHomeView() {
  const p = state.profile;
  const bal = formatWalletBdt(p.balance, p.balancePoisha || 0);
  const inc = formatWalletBdt(p.totalIncome, p.totalIncomePoisha || 0);
  const latestNotice = state.notices[0];
  const recent = state.transactions.slice(0, 6);

  return `
    <section class="wallet-hero">
      <div class="wallet-hero-head">
        <div class="wallet-user-info">
          <div class="wallet-avatar">${escapeHtml((p.name || "U")[0].toUpperCase())}</div>
          <div style="min-width:0;">
            <div class="wallet-name">${escapeHtml(p.name)}</div>
            <div class="wallet-meta">রেফার কোড: ${escapeHtml(p.referralCode)}</div>
          </div>
        </div>
        <span class="status-pill done">${p.status === "ACTIVE" ? "সক্রিয়" : escapeHtml(p.status)}</span>
      </div>
      <div class="balance-label">বর্তমান মূল ব্যালেন্স</div>
      <div class="balance-value">${bal}</div>
      <div class="mini-stats-row">
        <div class="mini-stat pink"><span>মোট আয়</span><strong>${inc}</strong></div>
        <div class="mini-stat blue"><span>ডিপোজিট</span><strong>৳${Number(p.totalDeposit || 0)}</strong></div>
        <div class="mini-stat mint"><span>উত্তোলন</span><strong>৳${Number(p.totalWithdraw || 0)}</strong></div>
      </div>
    </section>

    ${latestNotice ? `
      <div class="notice-card">
        <strong>📢 ${escapeHtml(latestNotice.titleBn || latestNotice.titleEn || "নোটিশ")}</strong><br />
        <span>${escapeHtml(latestNotice.messageBn || latestNotice.messageEn || "")}</span>
      </div>
    ` : ""}

    <div class="quick-grid-2">
      <button type="button" class="tile-btn" data-nav-tab="jobs">
        <span class="tile-icon rose">💼</span>
        <div><div class="tile-title">মাই জবস</div><div class="tile-sub">কাজ করে আয় / পোস্ট</div></div>
      </button>
      <button type="button" class="tile-btn" data-nav-tab="ads">
        <span class="tile-icon pink">📺</span>
        <div><div class="tile-title">অ্যাড দেখুন</div><div class="tile-sub">সরাসরি টাকায় আয়</div></div>
      </button>
      <button type="button" class="tile-btn" data-open-sub="captcha">
        <span class="tile-icon purple">⌨</span>
        <div><div class="tile-title">ক্যাপচা টাইপিং</div><div class="tile-sub">আনলিমিটেড কয়েন</div></div>
      </button>
      <button type="button" class="tile-btn" data-open-sub="recharge">
        <span class="tile-icon blue">📱</span>
        <div><div class="tile-title">মোবাইল রিচার্জ</div><div class="tile-sub">৳২০ – ৳৫০০</div></div>
      </button>
      <button type="button" class="tile-btn" data-open-sub="deposit">
        <span class="tile-icon green">➕</span>
        <div><div class="tile-title">ডিপোজিট</div><div class="tile-sub">বিকাশ / নগদ</div></div>
      </button>
      <button type="button" class="tile-btn" data-open-sub="withdraw">
        <span class="tile-icon orange">💸</span>
        <div><div class="tile-title">উত্তোলন</div><div class="tile-sub">ন্যূনতম ৳৫০</div></div>
      </button>
      <button type="button" class="tile-btn" data-open-sub="packages">
        <span class="tile-icon blue">📦</span>
        <div><div class="tile-title">প্যাকেজ</div><div class="tile-sub">ডেইলি কালেক্ট</div></div>
      </button>
      <button type="button" class="tile-btn" data-open-sub="job_history">
        <span class="tile-icon rose">🕒</span>
        <div><div class="tile-title">কাজের হিস্টোরি</div><div class="tile-sub">পেন্ডিং ও অনুমোদন</div></div>
      </button>
    </div>

    <div class="section-row-head">
      <h2>সাম্প্রতিক লেনদেন</h2>
      <button type="button" class="top-pill" data-open-sub="transactions">সব দেখুন</button>
    </div>
    ${recent.length ? recent.map(txRowHtml).join("") : `<div class="empty-state">এখনো কোনো লেনদেন নেই।</div>`}
  `;
}

// ---------- MY JOBS (NO pending badge on feed cards!) ----------
function renderJobsView() {
  const q = state.jobSearch.trim().toLowerCase();
  const cat = state.jobCategory;
  const jobs = state.microJobs.filter((j) => {
    if (cat !== "ALL" && j.category !== cat) return false;
    if (q && !(`${j.title} ${j.description}`.toLowerCase().includes(q))) return false;
    return (j.completedSpots || 0) < (j.totalSpots || 0);
  });

  const catOptions = Object.entries(JOB_CATEGORIES)
    .map(([k, lbl]) => `<option value="${k}" ${cat === k ? "selected" : ""}>${lbl}</option>`)
    .join("");

  return `
    <div class="subview-header">
      <div style="display:flex;align-items:center;gap:8px;">
        <button type="button" class="back-btn" data-nav-tab="home">← হোম</button>
        <strong style="font-size:1.05rem;">মাই জবস</strong>
      </div>
      <div style="display:flex;gap:6px;">
        <button type="button" class="back-btn" data-open-sub="job_history">হিস্টোরি</button>
        <button type="button" class="pill-cta" id="open-post-job-btn">+ কাজ দিন</button>
      </div>
    </div>

    <div class="search-row">
      <input type="search" id="job-search-input" class="plain-input" placeholder="কাজ খুঁজুন..." value="${escapeHtml(state.jobSearch)}" />
      <select id="job-cat-select" class="plain-select">${catOptions}</select>
    </div>

    ${jobs.length ? jobs.map((job) => {
      const done = Number(job.completedSpots || 0);
      const total = Math.max(1, Number(job.totalSpots || 1));
      const left = Math.max(0, total - done);
      const pct = Math.min(100, Math.round((done / total) * 100));
      return `
        <button type="button" class="job-card" data-open-job="${escapeHtml(job.id)}">
          <span class="job-card-icon">${JOB_ICONS[job.category] || "💼"}</span>
          <div class="job-card-body">
            <div class="job-card-title">${escapeHtml(job.title)}</div>
            <div class="job-card-meta">
              <span class="reward-pill">৳${Number(job.rewardPerSpot || 0)}</span>
              <span class="spots-text">👤 ${left} টি স্পট বাকি</span>
            </div>
          </div>
          <div class="job-card-progress">
            <strong>${done}/${total}</strong>
            <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
          </div>
        </button>
      `;
    }).join("") : `<div class="empty-state">এই মুহূর্তে কোনো কাজ পাওয়া যায়নি।</div>`}
  `;
}

function renderJobDetailView() {
  const job = state.selectedJob;
  if (!job) return renderJobsView();

  const steps = Array.isArray(job.proofSteps) && job.proofSteps.length
    ? job.proofSteps.slice(0, 3)
    : ["কাজটি সম্পন্ন করে স্ক্রিনশট দিন"];
  const alreadySubmitted = state.mySubmissions.find((s) => s.jobId === job.id);
  const isOwnUserJob = job.creatorRole === "USER" && job.creatorUid === state.user.uid;
  const actionUrl = safeUrl(job.actionUrl);
  const sampleImg = safeDataImage(job.sampleImageBase64);

  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="jobs">← ফিরে যান</button>
      <span class="reward-pill">৳${Number(job.rewardPerSpot || 0)}</span>
    </div>

    <div class="section-card">
      <div style="display:flex;gap:10px;align-items:center;margin-bottom:10px;">
        <span class="job-card-icon">${JOB_ICONS[job.category] || "💼"}</span>
        <div style="min-width:0;">
          <h2 style="font-size:1.1rem;font-weight:800;">${escapeHtml(job.title)}</h2>
          <div class="spots-text">${escapeHtml(JOB_CATEGORIES[job.category] || job.category)} • পোস্ট: ${escapeHtml(job.creatorName || "Admin")}</div>
        </div>
      </div>
      <p style="font-size:0.94rem;color:#334155;line-height:1.6;white-space:pre-line;">${escapeHtml(job.description)}</p>
      ${sampleImg ? `<img src="${sampleImg}" alt="নমুনা স্ক্রিনশট" class="proof-preview" style="max-height:220px;margin-top:12px;" />` : ""}
      ${actionUrl ? `<a href="${escapeHtml(actionUrl)}" target="_blank" rel="noopener" class="btn-blue" style="width:100%;margin-top:12px;">🔗 কাজের লিংক ওপেন করুন</a>` : ""}
    </div>

    ${alreadySubmitted ? `
      <div class="section-card" style="text-align:center;">
        <h3 style="margin-bottom:8px;">আপনার কাজ জমা আছে</h3>
        ${statusPillHtml(alreadySubmitted.status)}
        <p class="field-hint" style="margin-top:8px;">অনুমোদন হলে ৳${Number(alreadySubmitted.rewardAmount || job.rewardPerSpot)} আপনার মূল ব্যালেন্সে যোগ হবে।</p>
      </div>
    ` : isOwnUserJob ? `
      <div class="empty-state">এটি আপনার নিজের দেওয়া কাজ। আপনি এটিতে কাজ জমা দিতে পারবেন না।</div>
    ` : `
      <div class="section-card">
        <div class="proof-section-head">☁ SUBMIT REQUIRED PROOF</div>
        ${steps.map((step, i) => `
          <div class="proof-step-box">
            <label class="proof-step-label">${i + 1}. ${escapeHtml(step)} <span>*</span></label>
            <input type="file" accept="image/*" class="proof-file-input" data-proof-idx="${i}" />
            ${state.proofFiles[i] ? `<img src="data:image/jpeg;base64,${state.proofFiles[i]}" alt="প্রুফ ${i + 1}" class="proof-preview" />` : ""}
          </div>
        `).join("")}
        <label class="form-label" for="job-proof-note">প্রুফ নোট / ইউজারনেম (ঐচ্ছিক)</label>
        <textarea id="job-proof-note" class="plain-textarea" placeholder="কাজের বিবরণ বা আপনার আইডি নাম লিখুন..."></textarea>
        <button type="button" id="submit-job-work-btn" class="primary-btn">SUBMIT MY WORK ➤</button>
      </div>
    `}
  `;
}

function renderJobHistoryView() {
  const tab = state.jobHistoryTab;
  const reviewJob = state.selectedJobForReview;

  let bodyHtml = "";
  if (reviewJob) {
    const subs = state.creatorSubmissions.filter((s) => s.jobId === reviewJob.id);
    bodyHtml = `
      <div class="section-card">
        <button type="button" class="back-btn" id="exit-review-btn" style="margin-bottom:10px;">← আমার দেওয়া কাজে ফিরুন</button>
        <h3 style="font-size:1.05rem;font-weight:800;">${escapeHtml(reviewJob.title)}</h3>
        <div class="spots-text">সম্পন্ন: ${Number(reviewJob.completedSpots || 0)}/${Number(reviewJob.totalSpots || 0)} • ৳${Number(reviewJob.rewardPerSpot || 0)}/স্পট</div>
        ${subs.length ? subs.map((sub) => {
          const imgs = [];
          if (Array.isArray(sub.proofImagesBase64)) sub.proofImagesBase64.forEach((b) => { const s = safeDataImage(b); if (s) imgs.push(s); });
          if (!imgs.length && sub.proofImageBase64) { const s = safeDataImage(sub.proofImageBase64); if (s) imgs.push(s); }
          return `
            <div class="review-sub-card">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                <strong>${escapeHtml(sub.workerName)}</strong>
                ${statusPillHtml(sub.status)}
              </div>
              <div class="tx-desc">${escapeHtml(sub.workProof)}</div>
              ${imgs.length ? `<div class="review-proof-grid">${imgs.map((src) => `<img src="${src}" alt="Proof" data-zoom-img="${src}" />`).join("")}</div>` : ""}
              ${sub.status === "PENDING" ? `
                <div class="btn-row">
                  <button type="button" class="btn-success" data-review-sub="${escapeHtml(sub.id)}" data-review-action="APPROVED">✅ অনুমোদন (৳${Number(sub.rewardAmount || 0)})</button>
                  <button type="button" class="btn-danger" data-review-sub="${escapeHtml(sub.id)}" data-review-action="REJECTED">❌ বাতিল</button>
                </div>
              ` : ""}
            </div>
          `;
        }).join("") : `<div class="empty-state" style="margin-top:10px;">এখনো কেউ কাজ জমা দেয়নি।</div>`}
      </div>
    `;
  } else if (tab === "submitted") {
    bodyHtml = state.mySubmissions.length ? state.mySubmissions.map((sub) => `
      <div class="tx-card">
        <div style="min-width:0;flex:1;">
          <div class="tx-title">${escapeHtml(sub.jobTitle)}</div>
          <div class="tx-desc">${escapeHtml(sub.workProof)}</div>
          <div class="tx-desc">${escapeHtml(formatTimestamp(sub.createdAt))}</div>
        </div>
        <div class="tx-status-col">
          <div class="tx-amount credit">৳${Number(sub.rewardAmount || 0)}</div>
          ${statusPillHtml(sub.status)}
        </div>
      </div>
    `).join("") : `<div class="empty-state">আপনি এখনো কোনো কাজ জমা দেননি।</div>`;
  } else {
    bodyHtml = state.myCreatedJobs.length ? state.myCreatedJobs.map((job) => {
      const pendingCnt = state.creatorSubmissions.filter((s) => s.jobId === job.id && s.status === "PENDING").length;
      return `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
            <strong style="font-size:0.98rem;">${escapeHtml(job.title)}</strong>
            ${statusPillHtml(job.status)}
          </div>
          <div class="spots-text" style="margin-top:4px;">সম্পন্ন: ${Number(job.completedSpots || 0)}/${Number(job.totalSpots || 0)} • বাজেট: ৳${Number(job.totalBudget || 0)}</div>
          <div class="btn-row">
            <button type="button" class="pill-cta" data-open-review="${escapeHtml(job.id)}">
              জমা দেখুন ${pendingCnt > 0 ? `(${pendingCnt} পেন্ডিং)` : ""}
            </button>
          </div>
        </div>
      `;
    }).join("") : `<div class="empty-state">আপনি এখনো কোনো কাজ পোস্ট করেননি।</div>`;
  }

  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="jobs">← মাই জবস</button>
      <strong>কাজের হিস্টোরি</strong>
    </div>
    <div class="chip-tabs">
      <button type="button" class="chip-tab ${tab === "submitted" ? "active" : ""}" data-jh-tab="submitted">জমা দেওয়া কাজ</button>
      <button type="button" class="chip-tab ${tab === "created" ? "active" : ""}" data-jh-tab="created">আমার দেওয়া কাজ</button>
    </div>
    ${bodyHtml}
  `;
}

// ---------- WATCH ADS (PURE BDT / POISHA — ZERO COINS!) ----------
function renderAdsView() {
  const p = state.profile;
  const claimedIds = new Set(state.adClaims.map((c) => c.adId));
  const available = state.sponsoredAds.filter((ad) => {
    const target = Number(ad.targetViews || 200);
    const done = Number(ad.completedViews || 0);
    const active = ad.active !== false && (ad.status || "ACTIVE") === "ACTIVE";
    if (!active || done >= target) return false;
    if (claimedIds.has(ad.id)) return false;
    if (ad.creatorRole === "USER" && ad.creatorUid === state.user.uid) return false;
    return true;
  });

  return `
    <section class="ads-hero">
      <div style="font-size:0.9rem;font-weight:700;opacity:0.95;">👛 বর্তমান ব্যালেন্স</div>
      <div class="ads-hero-balance">${formatWalletBdt(p.balance, p.balancePoisha || 0)}</div>
      <div class="ads-hero-actions">
        <button type="button" class="hero-pill-btn" id="open-post-ad-btn">⊕ অ্যাড দিন</button>
        <button type="button" class="hero-pill-btn" data-open-sub="my_ads">☰ আমার অ্যাড</button>
        <button type="button" class="hero-pill-btn" data-open-sub="ad_history">🕒 হিস্ট্রি</button>
      </div>
    </section>

    <div class="ad-inline-badge">⚡ অ্যাভেইলেবল কাজসমূহ (${available.length})</div>

    ${available.length ? available.map((ad) => {
      const target = Number(ad.targetViews || 200);
      const done = Number(ad.completedViews || 0);
      const left = Math.max(0, target - done);
      const rewardPoisha = Math.floor(Number(ad.rewardCoins || 100) / 10);
      return `
        <article class="ad-card-item">
          <h3 style="font-size:1.05rem;font-weight:800;">${escapeHtml(ad.title)}</h3>
          <div class="ad-meta-strip">
            <span class="ad-meta-chip time">⏱ ${Number(ad.durationSeconds || 30)} সেঃ</span>
            <span class="ad-meta-chip reward">🎁 ${formatPoishaAsBdt(rewardPoisha)}</span>
          </div>
          <div class="ad-stats-row">
            <span>👥 টার্গেট: ${target}</span>
            <span>✅ সম্পন্ন: ${done}</span>
            <span>⏳ বাকি: ${left}</span>
          </div>
          <button type="button" class="primary-btn" style="margin-top:0;" data-open-ad="${escapeHtml(ad.id)}">অ্যাড দেখুন ▶</button>
        </article>
      `;
    }).join("") : `<div class="empty-state">এই মুহূর্তে দেখার মতো কোনো অ্যাড নেই।</div>`}
  `;
}

function stopAdTimer() {
  if (state.adTimer.intervalId) {
    clearInterval(state.adTimer.intervalId);
    state.adTimer.intervalId = null;
  }
}

function startAdTimer(ad) {
  stopAdTimer();
  const url = safeUrl(ad.actionUrl) || "https://t.me/shopxmoneyn";
  window.open(url, "_blank", "noopener");
  state.adTimer.adId = ad.id;
  state.adTimer.opened = true;
  state.adTimer.startedAt = Date.now();
  state.adTimer.elapsed = 0;
  state.adTimer.ready = false;

  const duration = Math.max(5, Number(ad.durationSeconds || 30));
  state.adTimer.intervalId = setInterval(() => {
    const secs = Math.floor((Date.now() - state.adTimer.startedAt) / 1000);
    state.adTimer.elapsed = secs;
    if (secs >= duration) {
      state.adTimer.ready = true;
      stopAdTimer();
    }
    const timerText = document.getElementById("ad-timer-status");
    const claimBtn = document.getElementById("claim-ad-reward-btn");
    if (timerText) {
      timerText.textContent = state.adTimer.ready
        ? "✅ সময় পূর্ণ হয়েছে! এখন আয় সংগ্রহ করুন।"
        : `⏳ অপেক্ষা করুন: ${Math.max(0, duration - secs)} সেকেন্ড বাকি...`;
    }
    if (claimBtn && state.adTimer.ready) {
      claimBtn.disabled = false;
      claimBtn.textContent = "✅ আয় সংগ্রহ করুন";
    }
  }, 500);
  renderApp();
}

function renderAdDetailView() {
  const ad = state.selectedAd;
  if (!ad) return renderAdsView();
  const duration = Math.max(5, Number(ad.durationSeconds || 30));
  const rewardPoisha = Math.floor(Number(ad.rewardCoins || 100) / 10);
  const timerActive = state.adTimer.adId === ad.id && state.adTimer.opened;

  return `
    <div style="text-align:center;margin-bottom:14px;">
      <button type="button" class="back-btn" id="back-from-ad-btn">← ফিরে যান</button>
    </div>

    <div class="ad-detail-card">
      <div class="ad-megaphone-circle">📢</div>
      <h2 style="font-size:1.25rem;font-weight:800;">${escapeHtml(ad.title)}</h2>
      <p style="margin-top:4px;color:var(--success);font-weight:800;">পুরস্কার: ${formatPoishaAsBdt(rewardPoisha)} (সরাসরি মূল ব্যালেন্সে)</p>

      <div class="ad-warning-box">
        নিচের বাটনে ক্লিক করলে অ্যাডটি একটি <strong>নতুন ট্যাবে</strong> ওপেন হবে। আপনাকে সেই পেজে <strong>${duration} সেকেন্ড</strong> অপেক্ষা করতে হবে। এর আগে ফিরে এলে কাজ বাতিল বলে গণ্য হবে!
      </div>

      ${!timerActive ? `
        <button type="button" id="open-ad-link-btn" class="primary-btn">↗ অ্যাডটি ওপেন করুন</button>
      ` : `
        <div id="ad-timer-status" style="font-weight:800;color:var(--brand-crimson);margin-bottom:12px;">
          ${state.adTimer.ready
            ? "✅ সময় পূর্ণ হয়েছে! এখন আয় সংগ্রহ করুন।"
            : `⏳ অপেক্ষা করুন: ${Math.max(0, duration - state.adTimer.elapsed)} সেকেন্ড বাকি...`}
        </div>
        <button type="button" id="claim-ad-reward-btn" class="primary-btn" ${state.adTimer.ready ? "" : "disabled"}>
          ${state.adTimer.ready ? "✅ আয় সংগ্রহ করুন" : `অপেক্ষা করুন (${duration} সেঃ)`}
        </button>
      `}
    </div>
  `;
}

function renderMyAdsView() {
  const mine = state.sponsoredAds.filter((a) => a.creatorUid === state.user.uid);
  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="ads">← অ্যাড দেখুন</button>
      <strong>আমার দেওয়া অ্যাড</strong>
    </div>
    ${mine.length ? mine.map((ad) => {
      const target = Number(ad.targetViews || 0);
      const done = Number(ad.completedViews || 0);
      const rewardPoisha = Math.floor(Number(ad.rewardCoins || 100) / 10);
      return `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <strong>${escapeHtml(ad.title)}</strong>
            ${statusPillHtml(ad.status || "ACTIVE")}
          </div>
          <div class="spots-text" style="margin-top:6px;">
            প্রতি ভিউ: ${formatPoishaAsBdt(rewardPoisha)} • ভিউ: ${done}/${target} • বাজেট: ৳${Number(ad.totalBudget || 0)}
          </div>
        </div>
      `;
    }).join("") : `<div class="empty-state">আপনি এখনো কোনো অ্যাড দেননি।</div>`}
  `;
}

function renderAdHistoryView() {
  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="ads">← অ্যাড দেখুন</button>
      <strong>অ্যাড দেখার হিস্টোরি</strong>
    </div>
    ${state.adClaims.length ? state.adClaims.map((c) => {
      const ps = Math.floor(Number(c.rewardCoins || 0) / 10);
      return `
        <div class="tx-card">
          <div style="min-width:0;flex:1;">
            <div class="tx-title">${escapeHtml(c.adTitle)}</div>
            <div class="tx-desc">${escapeHtml(c.watchDate || formatTimestamp(c.createdAt))}</div>
          </div>
          <div class="tx-status-col">
            <div class="tx-amount credit">+${formatPoishaAsBdt(ps)}</div>
            <span class="status-pill done">✅ সম্পন্ন</span>
          </div>
        </div>
      `;
    }).join("") : `<div class="empty-state">আপনি এখনো কোনো অ্যাড দেখেননি।</div>`}
  `;
}

// ---------- CAPTCHA TYPING (Coins stay strictly here!) ----------
function renderCaptchaView() {
  const p = state.profile;
  const coins = Number(p.typingCoins || 0);
  const today = todayDateStr();
  const canBonus = (p.captchaLastBonusDate || "") < today;
  const canConvertBdt = Math.floor(coins / 1000);
  if (!state.captchaCode) generateCaptcha();

  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="home">← হোম</button>
      <strong>ক্যাপচা টাইপিং</strong>
    </div>

    <div class="section-card" style="text-align:center;">
      <div class="spots-text">মোট ক্যাপচা কয়েন</div>
      <div style="font-size:2rem;font-weight:800;color:var(--purple);">${coins} কয়েন</div>
      <div class="spots-text">১০০০ কয়েন = ৳১.০০</div>
      <div class="btn-row" style="justify-content:center;">
        <button type="button" class="btn-blue" id="captcha-bonus-btn" ${canBonus ? "" : "disabled"}>
          ${canBonus ? "🎁 ডেইলি বোনাস (+২০০)" : "✅ আজকের বোনাস নেওয়া হয়েছে"}
        </button>
        <button type="button" class="btn-green-pill" id="captcha-convert-btn" ${canConvertBdt >= 1 ? "" : "disabled"}>
          💱 কনভার্ট (${canConvertBdt >= 1 ? `৳${canConvertBdt}` : "৳০"})
        </button>
      </div>
    </div>

    <div class="section-card">
      <div class="spots-text">নিচের ক্যাপচাটি হুবহু লিখুন (+১০০ কয়েন):</div>
      <div class="captcha-box">${escapeHtml(state.captchaCode)}</div>
      <input type="text" id="captcha-input" class="plain-input" placeholder="ক্যাপচা কোড লিখুন..." autocomplete="off" />
      <div class="btn-row">
        <button type="button" class="primary-btn" id="captcha-submit-btn" style="flex:1;margin-top:0;">যাচাই করুন</button>
        <button type="button" class="btn-outline" id="captcha-refresh-btn">🔄 নতুন</button>
      </div>
    </div>
  `;
}

// ---------- DEPOSIT / WITHDRAW / RECHARGE ----------
function renderDepositView() {
  const m = state.depositMethod;
  const num = m === "BKASH" ? state.appConfig.bkashNumber : state.appConfig.nagadNumber;
  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="home">← হোম</button>
      <strong>ডিপোজিট করুন</strong>
    </div>
    <div class="section-card">
      <div class="logo-grid" style="grid-template-columns:1fr 1fr;">
        <button type="button" class="logo-choice ${m === "BKASH" ? "active" : ""}" data-dep-method="BKASH">
          <img src="assets/bkash.jpg" alt="bKash" /><span>bKash</span>
        </button>
        <button type="button" class="logo-choice ${m === "NAGAD" ? "active" : ""}" data-dep-method="NAGAD">
          <img src="assets/nagad.jpg" alt="Nagad" /><span>Nagad</span>
        </button>
      </div>
      <div class="copy-box">
        <span>Send Money: ${escapeHtml(num)}</span>
        <button type="button" class="btn-sm btn-outline" id="copy-dep-num-btn">কপি</button>
      </div>
      <label class="form-label">পরিমাণ (ন্যূনতম ৳${Number(state.appConfig.minDeposit || 100)})</label>
      <input type="number" id="dep-amount" class="plain-input" placeholder="যেমন: 500" />
      <label class="form-label">যে নম্বর থেকে পাঠিয়েছেন</label>
      <input type="tel" id="dep-sender" class="plain-input" placeholder="01XXXXXXXXX" />
      <label class="form-label">Transaction ID (TrxID)</label>
      <input type="text" id="dep-trx" class="plain-input" placeholder="যেমন: 9X7AB123CD" />
      <label class="form-label">পেমেন্ট স্ক্রিনশট (ঐচ্ছিক)</label>
      <input type="file" id="dep-proof-file" accept="image/*" class="proof-file-input" />
      <button type="button" id="dep-submit-btn" class="primary-btn">ডিপোজিট রিকোয়েস্ট পাঠান</button>
    </div>
    <div class="section-row-head"><h2>আমার ডিপোজিট</h2></div>
    ${state.deposits.length ? state.deposits.map((d) => `
      <div class="tx-card">
        <div>
          <div class="tx-title">${escapeHtml(d.method)} ডিপোজিট</div>
          <div class="tx-desc">TrxID: ${escapeHtml(d.transactionId)} • ${escapeHtml(d.senderNumber)}</div>
        </div>
        <div class="tx-status-col">
          <div class="tx-amount credit">৳${Number(d.amount || 0)}</div>
          ${statusPillHtml(d.status)}
        </div>
      </div>
    `).join("") : `<div class="empty-state">কোনো ডিপোজিট হিস্টোরি নেই।</div>`}
  `;
}

function renderWithdrawView() {
  const m = state.withdrawMethod;
  const minWd = Math.max(50, Number(state.appConfig.minWithdraw || 50));
  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="home">← হোম</button>
      <strong>টাকা উত্তোলন</strong>
    </div>
    <div class="section-card">
      <div class="spots-text">উত্তোলনযোগ্য ব্যালেন্স: <strong>${formatWalletBdt(state.profile.balance, state.profile.balancePoisha || 0)}</strong></div>
      <div class="logo-grid" style="grid-template-columns:1fr 1fr;">
        <button type="button" class="logo-choice ${m === "BKASH" ? "active" : ""}" data-wd-method="BKASH">
          <img src="assets/bkash.jpg" alt="bKash" /><span>bKash</span>
        </button>
        <button type="button" class="logo-choice ${m === "NAGAD" ? "active" : ""}" data-wd-method="NAGAD">
          <img src="assets/nagad.jpg" alt="Nagad" /><span>Nagad</span>
        </button>
      </div>
      <label class="form-label">আপনার ${m === "BKASH" ? "bKash" : "Nagad"} নম্বর</label>
      <input type="tel" id="wd-account" class="plain-input" placeholder="01XXXXXXXXX" />
      <label class="form-label">পরিমাণ (ন্যূনতম ৳${minWd})</label>
      <input type="number" id="wd-amount" class="plain-input" placeholder="যেমন: 200" />
      <button type="button" id="wd-submit-btn" class="primary-btn">উত্তোলন রিকোয়েস্ট পাঠান</button>
    </div>
    <div class="section-row-head"><h2>উত্তোলন হিস্টোরি</h2></div>
    ${state.withdrawals.filter((w) => !String(w.method).startsWith("RECHARGE_")).map((w) => `
      <div class="tx-card">
        <div>
          <div class="tx-title">${escapeHtml(w.method)} Withdraw</div>
          <div class="tx-desc">To: ${escapeHtml(w.accountNumber)}</div>
        </div>
        <div class="tx-status-col">
          <div class="tx-amount debit">-৳${Number(w.amount || 0)}</div>
          ${statusPillHtml(w.status)}
        </div>
      </div>
    `).join("") || `<div class="empty-state">কোনো উত্তোলন হিস্টোরি নেই।</div>`}
  `;
}

function renderRechargeView() {
  const op = state.rechargeOp;
  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="home">← হোম</button>
      <strong>মোবাইল রিচার্জ</strong>
    </div>
    <div class="section-card">
      <div class="spots-text">ব্যালেন্স: <strong>${formatWalletBdt(state.profile.balance, state.profile.balancePoisha || 0)}</strong></div>
      <div class="logo-grid">
        ${OPERATORS.map((o) => `
          <button type="button" class="logo-choice ${op === o.id ? "active" : ""}" data-op-id="${o.id}">
            <img src="${o.img}" alt="${escapeHtml(o.label)}" />
            <span>${escapeHtml(o.label)}</span>
          </button>
        `).join("")}
      </div>
      <label class="form-label">মোবাইল নম্বর (১১ ডিজিট)</label>
      <input type="tel" id="rc-number" class="plain-input" placeholder="01XXXXXXXXX" />
      <label class="form-label">রিচার্জ পরিমাণ (৳২০ – ৳৫০০)</label>
      <input type="number" id="rc-amount" class="plain-input" placeholder="যেমন: 50" />
      <button type="button" id="rc-submit-btn" class="primary-btn">রিচার্জ রিকোয়েস্ট পাঠান</button>
    </div>
    <div class="section-row-head"><h2>রিচার্জ হিস্টোরি</h2></div>
    ${state.withdrawals.filter((w) => String(w.method).startsWith("RECHARGE_")).map((w) => `
      <div class="tx-card">
        <div>
          <div class="tx-title">${escapeHtml(w.method.replace("RECHARGE_", ""))} রিচার্জ</div>
          <div class="tx-desc">To: ${escapeHtml(w.accountNumber)}</div>
        </div>
        <div class="tx-status-col">
          <div class="tx-amount debit">-৳${Number(w.amount || 0)}</div>
          ${statusPillHtml(w.status)}
        </div>
      </div>
    `).join("") || `<div class="empty-state">কোনো রিচার্জ হিস্টোরি নেই।</div>`}
  `;
}

// ---------- PACKAGES ----------
function renderPackagesView() {
  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="home">← হোম</button>
      <strong>প্যাকেজ সমূহ</strong>
    </div>
    ${state.userPackages.length ? `
      <div class="section-row-head"><h2>আমার সক্রিয় প্যাকেজ</h2></div>
      ${state.userPackages.map((up) => {
        const reward = Number(up.dailyCollectAmount || (up.price >= 500 ? Math.floor(up.price / 10) : 50));
        return `
          <div class="pkg-card">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <strong>${escapeHtml(up.packageNameBn || up.packageNameEn)}</strong>
              ${statusPillHtml(up.status)}
            </div>
            <div class="spots-text" style="margin-top:4px;">দিন: ${Number(up.collectedDays || 0)}/${Number(up.durationDays || 1)} • দৈনিক: ৳${reward}</div>
            ${up.status === "ACTIVE" ? `<button type="button" class="btn-green-pill" style="margin-top:10px;width:100%;" data-collect-pkg="${escapeHtml(up.id)}">🎁 আজকের আয় সংগ্রহ (৳${reward})</button>` : ""}
          </div>
        `;
      }).join("")}
    ` : ""}

    <div class="section-row-head"><h2>নতুন প্যাকেজ কিনুন</h2></div>
    ${state.packages.length ? state.packages.map((pkg) => {
      const daily = Number(pkg.dailyCollectAmount || (pkg.price >= 500 ? Math.floor(pkg.price / 10) : 50));
      return `
        <div class="pkg-card">
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <strong>${escapeHtml(pkg.nameBn || pkg.nameEn)}</strong>
            <span class="reward-pill">৳${Number(pkg.price || 0)}</span>
          </div>
          <p class="tx-desc" style="margin-top:6px;">${escapeHtml(pkg.descriptionBn || pkg.descriptionEn || "")}</p>
          <div class="spots-text" style="margin-top:6px;">মেয়াদ: ${Number(pkg.durationDays || 30)} দিন • দৈনিক আয়: ৳${daily}</div>
          <button type="button" class="primary-btn" data-buy-pkg="${escapeHtml(pkg.id)}">প্যাকেজ কিনুন</button>
        </div>
      `;
    }).join("") : `<div class="empty-state">এই মুহূর্তে কোনো প্যাকেজ নেই।</div>`}
  `;
}

// ---------- TRANSACTIONS / REFER / PROFILE ----------
function renderTransactionsView() {
  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="home">← হোম</button>
      <strong>সকল লেনদেন</strong>
    </div>
    ${state.transactions.length ? state.transactions.map(txRowHtml).join("") : `<div class="empty-state">কোনো লেনদেন নেই।</div>`}
  `;
}

function renderReferView() {
  const code = state.profile.referralCode || "";
  const link = `${cfg.publicUrl || "https://nicexmoney.netlify.app/"}?ref=${encodeURIComponent(code)}`;
  return `
    <div class="section-card" style="text-align:center;">
      <div style="font-size:2.5rem;">🎁</div>
      <h2 style="font-size:1.3rem;font-weight:800;margin-top:4px;">বন্ধুদের রেফার করুন</h2>
      <p class="tx-desc" style="margin-top:6px;">আপনার লিংক দিয়ে কেউ রেজিস্ট্রেশন ও ডিপোজিট করলে ${Number(state.appConfig.referralCommissionPercent || 10)}% কমিশন পাবেন।</p>
      <div style="margin-top:14px;" class="copy-box">
        <span>কোড: ${escapeHtml(code)}</span>
        <button type="button" class="btn-sm btn-outline" id="copy-ref-code-btn">কপি</button>
      </div>
      <div class="copy-box">
        <span style="font-size:0.8rem;">${escapeHtml(link)}</span>
        <button type="button" class="btn-sm btn-outline" id="copy-ref-link-btn">লিংক কপি</button>
      </div>
      <div class="mini-stat pink" style="margin-top:12px;">
        <span>মোট সফল রেফার</span>
        <strong>${Number(state.profile.referralCount || 0)} জন</strong>
      </div>
    </div>
  `;
}

function renderProfileView() {
  const p = state.profile;
  const tgUrl = safeUrl(cfg.telegramUrl || "https://t.me/shopxmoneyn");
  const apkUrl = safeUrl(state.appConfig.appDownloadUrl || "");
  return `
    <div class="section-card" style="text-align:center;">
      <div class="wallet-avatar" style="width:62px;height:62px;font-size:1.6rem;margin:0 auto 10px;">
        ${escapeHtml((p.name || "U")[0].toUpperCase())}
      </div>
      <h2 style="font-size:1.25rem;font-weight:800;">${escapeHtml(p.name)}</h2>
      <div class="tx-desc">${escapeHtml(p.email || "")}</div>
      <div class="tx-desc">${escapeHtml(p.phone || "ফোন নম্বর যোগ করা হয়নি")}</div>
      <div style="margin-top:10px;" class="spots-text">ব্যালেন্স: <strong>${formatWalletBdt(p.balance, p.balancePoisha || 0)}</strong></div>
    </div>

    <div class="section-card">
      <h3 style="font-size:1rem;font-weight:800;margin-bottom:8px;">প্রোফাইল আপডেট করুন</h3>
      <label class="form-label">পূর্ণ নাম</label>
      <input type="text" id="prof-name" class="plain-input" value="${escapeHtml(p.name)}" />
      <label class="form-label">মোবাইল নম্বর</label>
      <input type="tel" id="prof-phone" class="plain-input" value="${escapeHtml(p.phone || "")}" />
      <button type="button" id="prof-save-btn" class="primary-btn">পরিবর্তন সেভ করুন</button>
    </div>

    <div class="section-card">
      <div class="support-pill-row" style="margin-top:0;">
        <a href="${escapeHtml(tgUrl)}" target="_blank" rel="noopener" class="btn-blue" style="flex:1;">✈️ টেলিগ্রাম</a>
        <button type="button" class="btn-green-pill" id="prof-help-btn" style="flex:1;">🎧 imo হেল্প</button>
      </div>
      ${apkUrl ? `<a href="${escapeHtml(apkUrl)}" target="_blank" rel="noopener" class="btn-outline" style="width:100%;margin-top:10px;">📲 Android অ্যাপ ডাউনলোড</a>` : ""}
      <button type="button" class="btn-danger" id="prof-logout-btn" style="width:100%;margin-top:10px;">লগআউট করুন</button>
    </div>
  `;
}

// ---------- Action Modals (Post Job / Post Ad) ----------
function openPostJobModal() {
  const catOpts = Object.entries(JOB_CATEGORIES)
    .filter(([k]) => k !== "ALL")
    .map(([k, lbl]) => `<option value="${k}">${lbl}</option>`)
    .join("");
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.15rem;font-weight:800;">➕ নতুন কাজ পোস্ট করুন</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <p class="field-hint">আপনার মূল ব্যালেন্স: <strong>৳${Number(state.profile.balance || 0)}</strong> (পুরো বাজেট ব্যালেন্স থেকে কাটা হবে)</p>
    <label class="form-label">ক্যাটাগরি</label>
    <select id="pj-cat" class="plain-select">${catOpts}</select>
    <label class="form-label">কাজের শিরোনাম</label>
    <input type="text" id="pj-title" class="plain-input" placeholder="যেমন: Facebook পেজ ফলো করুন" />
    <label class="form-label">কাজের বিস্তারিত নিয়ম</label>
    <textarea id="pj-desc" class="plain-textarea" placeholder="কীভাবে কাজটি করতে হবে লিখুন..."></textarea>
    <label class="form-label">কাজের লিংক (ঐচ্ছিক, https://...)</label>
    <input type="url" id="pj-url" class="plain-input" placeholder="https://..." />
    <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
      <div>
        <label class="form-label">প্রতি কাজের রেট (৳)</label>
        <input type="number" id="pj-reward" class="plain-input" min="1" value="5" />
      </div>
      <div>
        <label class="form-label">মোট স্পট</label>
        <input type="number" id="pj-spots" class="plain-input" min="1" value="10" />
      </div>
    </div>
    <div id="pj-budget-preview" class="ad-inline-badge" style="margin-top:10px;">মোট বাজেট: ৳50</div>
    <label class="form-label">প্রুফ নির্দেশনা ১</label>
    <input type="text" id="pj-step1" class="plain-input" value="কাজটি সম্পন্ন করে স্ক্রিনশট দিন" />
    <label class="form-label">প্রুফ নির্দেশনা ২ (ঐচ্ছিক)</label>
    <input type="text" id="pj-step2" class="plain-input" placeholder="ঐচ্ছিক" />
    <button type="button" id="pj-submit-btn" class="primary-btn">কাজ পোস্ট করুন</button>
  `, (root) => {
    const rwEl = root.querySelector("#pj-reward");
    const spEl = root.querySelector("#pj-spots");
    const pvEl = root.querySelector("#pj-budget-preview");
    const updateBudget = () => {
      const r = Math.max(0, parseInt(rwEl.value || "0", 10));
      const s = Math.max(0, parseInt(spEl.value || "0", 10));
      pvEl.textContent = `মোট বাজেট: ৳${r * s}`;
    };
    rwEl.addEventListener("input", updateBudget);
    spEl.addEventListener("input", updateBudget);

    root.querySelector("#pj-submit-btn").addEventListener("click", async (e) => {
      const btn = e.currentTarget;
      const cat = root.querySelector("#pj-cat").value;
      const title = root.querySelector("#pj-title").value.trim();
      const desc = root.querySelector("#pj-desc").value.trim();
      const urlRaw = root.querySelector("#pj-url").value.trim();
      const reward = parseInt(rwEl.value, 10);
      const spots = parseInt(spEl.value, 10);
      const step1 = root.querySelector("#pj-step1").value.trim();
      const step2 = root.querySelector("#pj-step2").value.trim();

      if (title.length < 2 || desc.length < 4) return showToast("শিরোনাম ও বিস্তারিত সঠিকভাবে লিখুন।", true);
      if (!Number.isInteger(reward) || reward < 1 || !Number.isInteger(spots) || spots < 1) {
        return showToast("রেট ও স্পট কমপক্ষে ১ হতে হবে।", true);
      }
      const totalBudget = reward * spots;
      if (totalBudget > Number(state.profile.balance || 0)) {
        return showToast("আপনার মূল ব্যালেন্সে পর্যাপ্ত টাকা নেই।", true);
      }
      const actionUrl = urlRaw ? safeUrl(urlRaw) : "";
      if (urlRaw && !actionUrl) return showToast("সঠিক https:// লিংক দিন।", true);

      btn.disabled = true;
      try {
        const jobId = makeId("job");
        const proofSteps = [step1, step2].filter((s) => s.length > 0);
        const data = {
          creatorUid: state.user.uid,
          creatorName: String(state.profile.name || "User").slice(0, 80),
          creatorRole: "USER",
          category: cat,
          title: title.slice(0, 120),
          description: desc.slice(0, 800),
          rewardPerSpot: reward,
          totalSpots: spots,
          completedSpots: 0,
          totalBudget,
          status: "PENDING",
          proofSteps: proofSteps.length ? proofSteps : ["কাজ সম্পন্ন করে স্ক্রিনশট দিন"],
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        };
        if (actionUrl) data.actionUrl = actionUrl;

        const batch = writeBatch(db);
        batch.set(doc(db, "micro_jobs", jobId), data);
        batch.update(doc(db, "users", state.user.uid), {
          balance: Number(state.profile.balance) - totalBudget,
          lastJobPostId: jobId,
          updatedAt: serverTimestamp()
        });
        batch.set(doc(db, "transactions", `jobpost_${jobId}`), {
          userId: state.user.uid,
          type: "WITHDRAW",
          amount: totalBudget,
          amountPoisha: 0,
          title: `Job Post: ${title.slice(0, 60)}`,
          description: `${spots} spots × ৳${reward}`,
          method: "JOB_POST",
          referenceId: jobId,
          status: "COMPLETED",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        await batch.commit();
        closeModal();
        showToast("কাজটি সফলভাবে পোস্ট হয়েছে! অ্যাডমিন অনুমোদনের পর সবাই দেখতে পাবে।");
      } catch (err) {
        showToast(err?.message || "কাজ পোস্ট করা যায়নি।", true);
        btn.disabled = false;
      }
    });
  });
}

function openPostAdModal() {
  const opts = AD_REWARD_OPTIONS.map((o) => `<option value="${o.coins}">${o.label}</option>`).join("");
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.15rem;font-weight:800;">⊕ নতুন অ্যাড দিন</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <p class="field-hint">আপনার মূল ব্যালেন্স: <strong>৳${Number(state.profile.balance || 0)}</strong> (মোট বাজেট পূর্ণ টাকায় হতে হবে)</p>
    <label class="form-label">অ্যাডের শিরোনাম</label>
    <input type="text" id="pa-title" class="plain-input" placeholder="যেমন: ৩০ সেকেন্ড সাইটের ভিতর থাকতে হবে" />
    <label class="form-label">বিবরণ</label>
    <textarea id="pa-desc" class="plain-textarea" placeholder="অ্যাড সম্পর্কে সংক্ষিপ্ত বিবরণ..."></textarea>
    <label class="form-label">ওয়েবসাইট / ভিডিও লিংক (https://...)</label>
    <input type="url" id="pa-url" class="plain-input" placeholder="https://..." />
    <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
      <div>
        <label class="form-label">প্রতি ভিউ রেট</label>
        <select id="pa-reward" class="plain-select">${opts}</select>
      </div>
      <div>
        <label class="form-label">টার্গেট ভিউ</label>
        <input type="number" id="pa-views" class="plain-input" min="10" step="10" value="50" />
      </div>
    </div>
    <label class="form-label">অপেক্ষার সময় (সেকেন্ড, ৫–৬০)</label>
    <input type="number" id="pa-dur" class="plain-input" min="5" max="60" value="30" />
    <div id="pa-budget-preview" class="ad-inline-badge" style="margin-top:10px;">মোট বাজেট: ৳5</div>
    <button type="button" id="pa-submit-btn" class="primary-btn">অ্যাড চালু করুন</button>
  `, (root) => {
    const rwEl = root.querySelector("#pa-reward");
    const vwEl = root.querySelector("#pa-views");
    const pvEl = root.querySelector("#pa-budget-preview");
    const calc = () => {
      const rc = parseInt(rwEl.value, 10);
      const tv = parseInt(vwEl.value || "0", 10);
      const prod = rc * tv;
      if (prod > 0 && prod % 1000 === 0) {
        pvEl.textContent = `মোট বাজেট: ৳${prod / 1000}`;
      } else {
        pvEl.textContent = `মোট বাজেট: ৳${(prod / 1000).toFixed(2)} (পূর্ণ টাকা করতে ভিউ সংখ্যা পরিবর্তন করুন)`;
      }
    };
    rwEl.value = "600";
    calc();
    rwEl.addEventListener("change", calc);
    vwEl.addEventListener("input", calc);

    root.querySelector("#pa-submit-btn").addEventListener("click", async (e) => {
      const btn = e.currentTarget;
      const title = root.querySelector("#pa-title").value.trim();
      const desc = root.querySelector("#pa-desc").value.trim();
      const url = safeUrl(root.querySelector("#pa-url").value.trim());
      const rewardCoins = parseInt(rwEl.value, 10);
      const targetViews = parseInt(vwEl.value, 10);
      const dur = Math.min(60, Math.max(5, parseInt(root.querySelector("#pa-dur").value || "30", 10)));

      if (!title || !desc) return showToast("শিরোনাম ও বিবরণ লিখুন।", true);
      if (!url) return showToast("সঠিক https:// লিংক দিন।", true);
      if (!Number.isInteger(targetViews) || targetViews < 1 || (rewardCoins * targetViews) % 1000 !== 0) {
        return showToast("মোট বাজেট পূর্ণ টাকায় হতে হবে (যেমন: ৳0.60 × 50 = ৳30)।", true);
      }
      const totalBudget = (rewardCoins * targetViews) / 1000;
      if (totalBudget > Number(state.profile.balance || 0)) {
        return showToast("আপনার মূল ব্যালেন্সে পর্যাপ্ত টাকা নেই।", true);
      }

      btn.disabled = true;
      try {
        const adId = makeId("ad");
        const batch = writeBatch(db);
        batch.set(doc(db, "sponsored_ads", adId), {
          creatorUid: state.user.uid,
          creatorName: String(state.profile.name || "User").slice(0, 80),
          creatorRole: "USER",
          title: title.slice(0, 120),
          description: desc.slice(0, 400),
          actionUrl: url,
          rewardCoins,
          durationSeconds: dur,
          targetViews,
          completedViews: 0,
          totalBudget,
          status: "ACTIVE",
          sortOrder: 500,
          active: true,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "users", state.user.uid), {
          balance: Number(state.profile.balance) - totalBudget,
          lastAdPostId: adId,
          updatedAt: serverTimestamp()
        });
        batch.set(doc(db, "transactions", `adpost_${adId}`), {
          userId: state.user.uid,
          type: "WITHDRAW",
          amount: totalBudget,
          amountPoisha: 0,
          title: `Ad Campaign • ${title.slice(0, 50)}`,
          description: `${targetViews} views × ${formatPoishaAsBdt(rewardCoins / 10)}`,
          method: "AD_POST",
          referenceId: adId,
          status: "COMPLETED",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        await batch.commit();
        closeModal();
        showToast("আপনার অ্যাড ক্যাম্পেইন চালু হয়েছে!");
      } catch (err) {
        showToast(err?.message || "অ্যাড পোস্ট করা যায়নি।", true);
        btn.disabled = false;
      }
    });
  });
}

// ---------- Bind Events inside #app-content ----------
function bindAppEvents(root) {
  root.querySelectorAll("[data-nav-tab]").forEach((btn) => {
    btn.addEventListener("click", () => goTab(btn.dataset.navTab));
  });
  root.querySelectorAll("[data-open-sub]").forEach((btn) => {
    btn.addEventListener("click", () => openSubView(btn.dataset.openSub));
  });

  // My Jobs feed
  root.querySelector("#open-post-job-btn")?.addEventListener("click", openPostJobModal);
  const searchEl = root.querySelector("#job-search-input");
  if (searchEl) {
    searchEl.addEventListener("input", (e) => {
      state.jobSearch = e.target.value;
      const pos = e.target.selectionStart;
      renderApp();
      const next = document.getElementById("job-search-input");
      if (next) { next.focus(); try { next.setSelectionRange(pos, pos); } catch {} }
    });
  }
  root.querySelector("#job-cat-select")?.addEventListener("change", (e) => {
    state.jobCategory = e.target.value;
    renderApp();
  });
  root.querySelectorAll("[data-open-job]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const job = state.microJobs.find((j) => j.id === btn.dataset.openJob);
      if (job) {
        state.selectedJob = job;
        state.proofFiles = [null, null, null];
        openSubView("job_detail");
      }
    });
  });

  // Job proof uploads & submission
  root.querySelectorAll("[data-proof-idx]").forEach((input) => {
    input.addEventListener("change", async (e) => {
      const idx = parseInt(e.target.dataset.proofIdx, 10);
      const file = e.target.files?.[0];
      if (!file) return;
      try {
        const b64 = await compressImageToBase64(file);
        state.proofFiles[idx] = b64;
        renderApp();
      } catch (err) {
        showToast(err.message, true);
      }
    });
  });
  root.querySelector("#submit-job-work-btn")?.addEventListener("click", async (e) => {
    const job = state.selectedJob;
    if (!job) return;
    const steps = Array.isArray(job.proofSteps) && job.proofSteps.length ? job.proofSteps.slice(0, 3) : ["প্রুফ দিন"];
    const imgs = [];
    for (let i = 0; i < steps.length; i++) {
      if (!state.proofFiles[i]) return showToast(`অনুগ্রহ করে ${i + 1} নম্বর স্ক্রিনশটটি দিন।`, true);
      imgs.push(state.proofFiles[i]);
    }
    const note = root.querySelector("#job-proof-note")?.value.trim() || "Screenshot proof submitted";
    const btn = e.currentTarget;
    btn.disabled = true;
    try {
      const subId = `${state.user.uid}_${job.id}`;
      const batch = writeBatch(db);
      batch.set(doc(db, "micro_job_submissions", subId), {
        jobId: job.id,
        jobTitle: String(job.title).slice(0, 120),
        jobCreatorUid: job.creatorUid,
        category: job.category || "OTHER",
        workerUid: state.user.uid,
        workerName: String(state.profile.name || "User").slice(0, 80),
        workProof: note.slice(0, 800),
        proofImageBase64: imgs[0],
        proofImagesBase64: imgs,
        rewardAmount: Number(job.rewardPerSpot || 1),
        status: "PENDING",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      batch.set(doc(db, "transactions", `mjob_${subId}`), {
        userId: state.user.uid,
        type: "EARNING",
        amount: Number(job.rewardPerSpot || 1),
        amountPoisha: 0,
        title: `My Jobs: ${String(job.title).slice(0, 70)}`,
        description: "Submitted for review",
        method: "MICRO_JOB",
        referenceId: subId,
        status: "PENDING",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      await batch.commit();
      showToast("কাজ জমা হয়েছে! অনুমোদনের পর টাকা মূল ব্যালেন্সে যোগ হবে।");
      state.jobHistoryTab = "submitted";
      openSubView("job_history");
    } catch (err) {
      showToast(err?.message || "কাজ জমা দেওয়া যায়নি।", true);
      btn.disabled = false;
    }
  });

  // Job history & creator review
  root.querySelectorAll("[data-jh-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.jobHistoryTab = btn.dataset.jhTab;
      state.selectedJobForReview = null;
      renderApp();
    });
  });
  root.querySelectorAll("[data-open-review]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.selectedJobForReview = state.myCreatedJobs.find((j) => j.id === btn.dataset.openReview) || null;
      renderApp();
    });
  });
  root.querySelector("#exit-review-btn")?.addEventListener("click", () => {
    state.selectedJobForReview = null;
    renderApp();
  });
  root.querySelectorAll("[data-zoom-img]").forEach((img) => {
    img.addEventListener("click", () => {
      openModal(`
        <div class="modal-header"><strong>প্রুফ স্ক্রিনশট</strong><button type="button" class="modal-close-btn" data-close-modal>✕</button></div>
        <img src="${img.dataset.zoomImg}" alt="Proof" style="width:100%;border-radius:12px;" />
      `);
    });
  });
  root.querySelectorAll("[data-review-sub]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const subId = btn.dataset.reviewSub;
      const action = btn.dataset.reviewAction;
      const sub = state.creatorSubmissions.find((s) => s.id === subId);
      const job = state.myCreatedJobs.find((j) => j.id === sub?.jobId);
      if (!sub || !job) return;
      btn.disabled = true;
      try {
        const batch = writeBatch(db);
        if (action === "APPROVED") {
          const workerSnap = await getDoc(doc(db, "users", sub.workerUid));
          if (!workerSnap.exists()) throw new Error("ওয়ার্কার অ্যাকাউন্ট পাওয়া যায়নি।");
          const wd = workerSnap.data();
          const nextSpots = Number(job.completedSpots || 0) + 1;
          const nextJobStatus = nextSpots >= Number(job.totalSpots || 1) ? "COMPLETED" : "ACTIVE";
          batch.update(doc(db, "micro_job_submissions", subId), {
            status: "APPROVED",
            adminNote: "Approved by job creator",
            updatedAt: serverTimestamp()
          });
          batch.update(doc(db, "micro_jobs", job.id), {
            completedSpots: nextSpots,
            status: nextJobStatus,
            updatedAt: serverTimestamp()
          });
          batch.update(doc(db, "users", sub.workerUid), {
            balance: Number(wd.balance || 0) + Number(sub.rewardAmount || 0),
            totalIncome: Number(wd.totalIncome || 0) + Number(sub.rewardAmount || 0),
            lastJobEarnId: subId,
            updatedAt: serverTimestamp()
          });
          batch.update(doc(db, "transactions", `mjob_${subId}`), {
            status: "APPROVED",
            description: "Verified My Jobs reward credited",
            updatedAt: serverTimestamp()
          });
        } else {
          batch.update(doc(db, "micro_job_submissions", subId), {
            status: "REJECTED",
            adminNote: "Rejected by job creator",
            updatedAt: serverTimestamp()
          });
          batch.update(doc(db, "transactions", `mjob_${subId}`), {
            status: "REJECTED",
            description: "Rejected by job creator",
            updatedAt: serverTimestamp()
          });
        }
        await batch.commit();
        showToast(action === "APPROVED" ? "কাজ অনুমোদিত হয়েছে ও টাকা পাঠানো হয়েছে!" : "কাজটি বাতিল করা হয়েছে।");
      } catch (err) {
        showToast(err?.message || "আপডেট করা যায়নি।", true);
        btn.disabled = false;
      }
    });
  });

  // Watch Ads
  root.querySelector("#open-post-ad-btn")?.addEventListener("click", openPostAdModal);
  root.querySelectorAll("[data-open-ad]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const ad = state.sponsoredAds.find((a) => a.id === btn.dataset.openAd);
      if (ad) {
        state.selectedAd = ad;
        stopAdTimer();
        state.adTimer.opened = false;
        state.adTimer.ready = false;
        openSubView("ad_detail");
      }
    });
  });
  root.querySelector("#back-from-ad-btn")?.addEventListener("click", () => {
    stopAdTimer();
    state.selectedAd = null;
    goTab("ads");
  });
  root.querySelector("#open-ad-link-btn")?.addEventListener("click", () => {
    if (state.selectedAd) startAdTimer(state.selectedAd);
  });
  root.querySelector("#claim-ad-reward-btn")?.addEventListener("click", async (e) => {
    const ad = state.selectedAd;
    if (!ad || !state.adTimer.ready) return;
    const btn = e.currentTarget;
    btn.disabled = true;
    try {
      const rewardCoins = Number(ad.rewardCoins || 100);
      const rewardPoisha = Math.floor(rewardCoins / 10);
      const p = state.profile;
      const newBalTotal = Number(p.balance || 0) * 100 + Number(p.balancePoisha || 0) + rewardPoisha;
      const newIncTotal = Number(p.totalIncome || 0) * 100 + Number(p.totalIncomePoisha || 0) + rewardPoisha;
      const today = todayDateStr();
      const nextDaily = p.adWatchLastDate === today ? Number(p.adWatchDailyCount || 0) + 1 : 1;
      const claimId = `${state.user.uid}_${ad.id}`;
      const txId = makeId("adw");
      const nextViews = Number(ad.completedViews || 0) + 1;
      const isDone = nextViews >= Number(ad.targetViews || 200);

      const batch = writeBatch(db);
      batch.set(doc(db, "ad_watch_claims", claimId), {
        userId: state.user.uid,
        adId: ad.id,
        adTitle: String(ad.title).slice(0, 120),
        rewardCoins,
        watchDate: today,
        createdAt: serverTimestamp()
      });
      batch.update(doc(db, "sponsored_ads", ad.id), {
        completedViews: nextViews,
        active: !isDone,
        status: isDone ? "COMPLETED" : "ACTIVE",
        updatedAt: serverTimestamp()
      });
      batch.update(doc(db, "users", state.user.uid), {
        balance: Math.floor(newBalTotal / 100),
        balancePoisha: newBalTotal % 100,
        totalIncome: Math.floor(newIncTotal / 100),
        totalIncomePoisha: newIncTotal % 100,
        adWatchDailyCount: nextDaily,
        adWatchLastDate: today,
        lastAdWatchClaimId: claimId,
        updatedAt: serverTimestamp()
      });
      batch.set(doc(db, "transactions", txId), {
        userId: state.user.uid,
        type: "EARNING",
        amount: Math.floor(rewardPoisha / 100),
        amountPoisha: rewardPoisha % 100,
        title: `Ad Watch: ${String(ad.title).slice(0, 60)}`,
        description: `Direct reward ${formatPoishaAsBdt(rewardPoisha)}`,
        method: "AD_WATCH",
        referenceId: claimId,
        status: "COMPLETED",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      await batch.commit();
      showToast(`অভিনন্দন! ${formatPoishaAsBdt(rewardPoisha)} মূল ব্যালেন্সে যোগ হয়েছে।`);
      state.selectedAd = null;
      goTab("ads");
    } catch (err) {
      showToast(err?.message || "পুরস্কার সংগ্রহ করা যায়নি।", true);
      btn.disabled = false;
    }
  });

  // Captcha
  root.querySelector("#captcha-refresh-btn")?.addEventListener("click", () => {
    generateCaptcha();
    renderApp();
  });
  root.querySelector("#captcha-submit-btn")?.addEventListener("click", async () => {
    const val = (root.querySelector("#captcha-input")?.value || "").trim().toUpperCase();
    if (val !== state.captchaCode) {
      generateCaptcha();
      showToast("ক্যাপচা মিলেনি! আবার চেষ্টা করুন।", true);
      renderApp();
      return;
    }
    try {
      const today = todayDateStr();
      const p = state.profile;
      const nextCnt = p.captchaLastDate === today ? Number(p.captchaDailyCount || 0) + 1 : 1;
      await updateDoc(doc(db, "users", state.user.uid), {
        typingCoins: Number(p.typingCoins || 0) + 100,
        captchaDailyCount: nextCnt,
        captchaLastDate: today,
        updatedAt: serverTimestamp()
      });
      generateCaptcha();
      showToast("+১০০ ক্যাপচা কয়েন যোগ হয়েছে!");
    } catch (err) {
      showToast(err?.message || "কয়েন যোগ করা যায়নি।", true);
    }
  });
  root.querySelector("#captcha-bonus-btn")?.addEventListener("click", async () => {
    try {
      const today = todayDateStr();
      await updateDoc(doc(db, "users", state.user.uid), {
        typingCoins: Number(state.profile.typingCoins || 0) + 200,
        captchaLastBonusDate: today,
        updatedAt: serverTimestamp()
      });
      showToast("ডেইলি বোনাস +২০০ কয়েন যোগ হয়েছে!");
    } catch (err) {
      showToast(err?.message || "বোনাস নেওয়া যায়নি।", true);
    }
  });
  root.querySelector("#captcha-convert-btn")?.addEventListener("click", async () => {
    const coins = Number(state.profile.typingCoins || 0);
    const bdt = Math.floor(coins / 1000);
    if (bdt < 1) return showToast("কমপক্ষে ১০০০ কয়েন প্রয়োজন।", true);
    try {
      const txId = makeId("conv");
      const batch = writeBatch(db);
      batch.set(doc(db, "transactions", txId), {
        userId: state.user.uid,
        type: "EARNING",
        amount: bdt,
        amountPoisha: 0,
        title: "ক্যাপচা কয়েন কনভার্ট",
        description: `Converted ${bdt * 1000} coins to ৳${bdt}`,
        method: "CAPTCHA_CONVERT",
        referenceId: state.user.uid,
        status: "COMPLETED",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      batch.update(doc(db, "users", state.user.uid), {
        typingCoins: coins - bdt * 1000,
        balance: Number(state.profile.balance || 0) + bdt,
        totalIncome: Number(state.profile.totalIncome || 0) + bdt,
        lastCoinConvertId: txId,
        updatedAt: serverTimestamp()
      });
      await batch.commit();
      showToast(`৳${bdt} মূল ব্যালেন্সে যোগ হয়েছে!`);
    } catch (err) {
      showToast(err?.message || "কনভার্ট করা যায়নি।", true);
    }
  });

  // Deposit
  root.querySelectorAll("[data-dep-method]").forEach((btn) => {
    btn.addEventListener("click", () => { state.depositMethod = btn.dataset.depMethod; renderApp(); });
  });
  root.querySelector("#copy-dep-num-btn")?.addEventListener("click", () => {
    const num = state.depositMethod === "BKASH" ? state.appConfig.bkashNumber : state.appConfig.nagadNumber;
    navigator.clipboard?.writeText(num).catch(() => {});
    showToast("নম্বর কপি হয়েছে!");
  });
  root.querySelector("#dep-proof-file")?.addEventListener("change", async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      state.depositProofBase64 = await compressImageToBase64(file, 95000);
      showToast("পেমেন্ট স্ক্রিনশট সংযুক্ত হয়েছে।");
    } catch (err) {
      showToast(err.message, true);
    }
  });
  root.querySelector("#dep-submit-btn")?.addEventListener("click", async (e) => {
    const amount = parseInt(root.querySelector("#dep-amount").value, 10);
    const sender = root.querySelector("#dep-sender").value.trim();
    const trx = root.querySelector("#dep-trx").value.trim();
    if (!Number.isInteger(amount) || amount < 100) return showToast("ন্যূনতম ৳১০০ ডিপোজিট করুন।", true);
    if (sender.length < 6) return showToast("সঠিক প্রেরক নম্বর দিন।", true);
    if (trx.length < 4) return showToast("সঠিক TrxID দিন।", true);
    const btn = e.currentTarget;
    btn.disabled = true;
    try {
      const depId = makeId("dep");
      const payNum = state.depositMethod === "BKASH" ? state.appConfig.bkashNumber : state.appConfig.nagadNumber;
      const depData = {
        userId: state.user.uid,
        userName: String(state.profile.name || "User").slice(0, 80),
        userPhone: String(state.profile.phone || sender).slice(0, 20),
        method: state.depositMethod,
        paymentNumber: payNum,
        senderNumber: sender.slice(0, 20),
        amount,
        transactionId: trx.slice(0, 64),
        proofNote: `Web deposit via ${state.depositMethod}`,
        status: "PENDING",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      };
      if (state.depositProofBase64) depData.proofImageBase64 = state.depositProofBase64;
      const batch = writeBatch(db);
      batch.set(doc(db, "deposits", depId), depData);
      batch.set(doc(db, "transactions", `dep_${depId}`), {
        userId: state.user.uid,
        type: "DEPOSIT",
        amount,
        amountPoisha: 0,
        title: `${state.depositMethod} Deposit`,
        description: `TrxID: ${trx}`,
        method: state.depositMethod,
        referenceId: depId,
        status: "PENDING",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      await batch.commit();
      state.depositProofBase64 = null;
      showToast("ডিপোজিট রিকোয়েস্ট পাঠানো হয়েছে!");
      renderApp();
    } catch (err) {
      showToast(err?.message || "ডিপোজিট ব্যর্থ হয়েছে।", true);
      btn.disabled = false;
    }
  });

  // Withdraw & Recharge
  root.querySelectorAll("[data-wd-method]").forEach((btn) => {
    btn.addEventListener("click", () => { state.withdrawMethod = btn.dataset.wdMethod; renderApp(); });
  });
  root.querySelector("#wd-submit-btn")?.addEventListener("click", async (e) => {
    const account = root.querySelector("#wd-account").value.trim();
    const amount = parseInt(root.querySelector("#wd-amount").value, 10);
    const minWd = Math.max(50, Number(state.appConfig.minWithdraw || 50));
    if (account.length < 6) return showToast("সঠিক নম্বর দিন।", true);
    if (!Number.isInteger(amount) || amount < minWd) return showToast(`ন্যূনতম ৳${minWd} উত্তোলন করুন।`, true);
    if (amount > Number(state.profile.balance || 0)) return showToast("পর্যাপ্ত ব্যালেন্স নেই।", true);
    await submitWithdrawal(e.currentTarget, state.withdrawMethod, account, amount);
  });

  root.querySelectorAll("[data-op-id]").forEach((btn) => {
    btn.addEventListener("click", () => { state.rechargeOp = btn.dataset.opId; renderApp(); });
  });
  root.querySelector("#rc-submit-btn")?.addEventListener("click", async (e) => {
    const num = root.querySelector("#rc-number").value.trim();
    const amount = parseInt(root.querySelector("#rc-amount").value, 10);
    if (num.length < 10) return showToast("সঠিক মোবাইল নম্বর দিন।", true);
    if (!Number.isInteger(amount) || amount < 20 || amount > 500) return showToast("৳২০ থেকে ৳৫০০ এর মধ্যে রিচার্জ করুন।", true);
    if (amount > Number(state.profile.balance || 0)) return showToast("পর্যাপ্ত ব্যালেন্স নেই।", true);
    await submitWithdrawal(e.currentTarget, state.rechargeOp, num, amount);
  });

  // Packages
  root.querySelectorAll("[data-buy-pkg]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const pkg = state.packages.find((p) => p.id === btn.dataset.buyPkg);
      if (!pkg) return;
      const price = Number(pkg.price || 0);
      if (price > Number(state.profile.balance || 0)) return showToast("পর্যাপ্ত ব্যালেন্স নেই।", true);
      btn.disabled = true;
      try {
        const upId = makeId("upkg");
        const daily = Number(pkg.dailyCollectAmount || (price >= 500 ? Math.floor(price / 10) : 50));
        const batch = writeBatch(db);
        batch.set(doc(db, "user_packages", upId), {
          userId: state.user.uid,
          packageId: pkg.id,
          packageNameBn: pkg.nameBn || pkg.nameEn,
          packageNameEn: pkg.nameEn || pkg.nameBn,
          price,
          durationDays: Number(pkg.durationDays || 30),
          dailyTaskLimit: Number(pkg.dailyTaskLimit || 1),
          rewardPerTask: Number(pkg.rewardPerTask || daily),
          dailyCollectAmount: daily,
          tasksCompleted: 0,
          collectedDays: 0,
          earnedAmount: 0,
          status: "ACTIVE",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "users", state.user.uid), {
          balance: Number(state.profile.balance) - price,
          activePackagesCount: Number(state.profile.activePackagesCount || 0) + 1,
          lastPurchaseId: upId,
          updatedAt: serverTimestamp()
        });
        batch.set(doc(db, "transactions", `pkg_${upId}`), {
          userId: state.user.uid,
          type: "PACKAGE",
          amount: price,
          amountPoisha: 0,
          title: `Package: ${pkg.nameBn || pkg.nameEn}`,
          description: `${pkg.durationDays} days`,
          method: "WALLET",
          referenceId: upId,
          status: "COMPLETED",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        await batch.commit();
        showToast("প্যাকেজ কেনা সফল হয়েছে!");
      } catch (err) {
        showToast(err?.message || "প্যাকেজ কেনা যায়নি।", true);
        btn.disabled = false;
      }
    });
  });

  root.querySelectorAll("[data-collect-pkg]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const up = state.userPackages.find((x) => x.id === btn.dataset.collectPkg);
      if (!up) return;
      btn.disabled = true;
      try {
        const reward = Number(up.dailyCollectAmount || (up.price >= 500 ? Math.floor(up.price / 10) : 50));
        const nextDays = Number(up.collectedDays || 0) + 1;
        const txId = makeId("col");
        const batch = writeBatch(db);
        batch.set(doc(db, "transactions", txId), {
          userId: state.user.uid,
          type: "EARNING",
          amount: reward,
          amountPoisha: 0,
          title: `Daily Collect: ${up.packageNameBn || up.packageNameEn}`,
          description: `Day ${nextDays}/${up.durationDays}`,
          method: "DAILY_COLLECT",
          referenceId: up.id,
          status: "COMPLETED",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "user_packages", up.id), {
          collectedDays: nextDays,
          earnedAmount: Number(up.earnedAmount || 0) + reward,
          lastCollectedAt: serverTimestamp(),
          status: nextDays >= Number(up.durationDays || 1) ? "COMPLETED" : "ACTIVE",
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "users", state.user.uid), {
          balance: Number(state.profile.balance || 0) + reward,
          totalIncome: Number(state.profile.totalIncome || 0) + reward,
          lastCollectId: txId,
          updatedAt: serverTimestamp()
        });
        await batch.commit();
        showToast(`৳${reward} দৈনিক আয় সংগ্রহ হয়েছে!`);
      } catch (err) {
        showToast("২৪ ঘণ্টা পূর্ণ হয়নি বা সংগ্রহ করা যায়নি।", true);
        btn.disabled = false;
      }
    });
  });

  // Refer & Profile
  root.querySelector("#copy-ref-code-btn")?.addEventListener("click", () => {
    navigator.clipboard?.writeText(state.profile.referralCode || "").catch(() => {});
    showToast("রেফার কোড কপি হয়েছে!");
  });
  root.querySelector("#copy-ref-link-btn")?.addEventListener("click", () => {
    const link = `${cfg.publicUrl || "https://nicexmoney.netlify.app/"}?ref=${encodeURIComponent(state.profile.referralCode || "")}`;
    navigator.clipboard?.writeText(link).catch(() => {});
    showToast("রেফার লিংক কপি হয়েছে!");
  });
  root.querySelector("#prof-save-btn")?.addEventListener("click", async () => {
    const name = root.querySelector("#prof-name").value.trim();
    const phone = root.querySelector("#prof-phone").value.trim();
    if (!name) return showToast("নাম খালি রাখা যাবে না।", true);
    try {
      await updateDoc(doc(db, "users", state.user.uid), {
        name: name.slice(0, 80),
        phone: phone.slice(0, 20),
        phoneVerified: phone.length >= 6,
        updatedAt: serverTimestamp()
      });
      showToast("প্রোফাইল আপডেট হয়েছে!");
    } catch (err) {
      showToast(err?.message || "আপডেট ব্যর্থ হয়েছে।", true);
    }
  });
  root.querySelector("#prof-help-btn")?.addEventListener("click", showHelplineModal);
  root.querySelector("#prof-logout-btn")?.addEventListener("click", () => signOut(auth));
}

async function submitWithdrawal(btn, method, account, amount) {
  btn.disabled = true;
  try {
    const wdId = makeId("wd");
    const batch = writeBatch(db);
    batch.set(doc(db, "withdrawals", wdId), {
      userId: state.user.uid,
      userName: String(state.profile.name || "User").slice(0, 80),
      method,
      accountNumber: account.slice(0, 20),
      amount,
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    batch.update(doc(db, "users", state.user.uid), {
      balance: Number(state.profile.balance) - amount,
      totalWithdraw: Number(state.profile.totalWithdraw || 0) + amount,
      lastWithdrawId: wdId,
      updatedAt: serverTimestamp()
    });
    batch.set(doc(db, "transactions", `tx_${wdId}`), {
      userId: state.user.uid,
      type: "WITHDRAW",
      amount,
      amountPoisha: 0,
      title: `${method.replace("RECHARGE_", "")} ${method.startsWith("RECHARGE_") ? "Recharge" : "Withdraw"}`,
      description: `To: ${account}`,
      method,
      referenceId: wdId,
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    await batch.commit();
    showToast("রিকোয়েস্ট সফলভাবে পাঠানো হয়েছে!");
    renderApp();
  } catch (err) {
    showToast(err?.message || "রিকোয়েস্ট ব্যর্থ হয়েছে।", true);
    btn.disabled = false;
  }
}

// ---------- Landing Page & Auth UI Wiring ----------
function initLandingUi() {
  const params = new URLSearchParams(window.location.search);
  const refParam = (params.get("ref") || "").trim().toUpperCase();
  if (refParam) {
    state.pendingReferralCode = refParam;
    const refInput = document.getElementById("reg-ref");
    if (refInput) refInput.value = refParam;
  }

  const drawerBackdrop = document.getElementById("drawer-backdrop");
  const drawerPanel = document.getElementById("drawer-panel");
  const closeDrawer = () => {
    drawerBackdrop?.classList.add("hidden");
    drawerPanel?.classList.add("hidden");
  };
  document.getElementById("open-drawer-btn")?.addEventListener("click", () => {
    drawerBackdrop?.classList.remove("hidden");
    drawerPanel?.classList.remove("hidden");
  });
  document.getElementById("close-drawer-btn")?.addEventListener("click", closeDrawer);
  drawerBackdrop?.addEventListener("click", closeDrawer);
  document.querySelectorAll("[data-drawer-close]").forEach((el) => el.addEventListener("click", closeDrawer));

  const tabReg = document.getElementById("tab-register");
  const tabLog = document.getElementById("tab-login");
  const regForm = document.getElementById("register-form");
  const logForm = document.getElementById("login-form");
  const heading = document.getElementById("auth-card-heading");
  const sub = document.getElementById("auth-card-sub");
  const switchPrompt = document.getElementById("auth-switch-prompt");
  const switchBtn = document.getElementById("auth-switch-btn");
  const errBox = document.getElementById("auth-error");

  const showErr = (msg) => {
    if (!errBox) return;
    if (!msg) { errBox.classList.add("hidden"); errBox.textContent = ""; }
    else { errBox.textContent = msg; errBox.classList.remove("hidden"); }
  };

  let authMode = "register";
  const setMode = (mode) => {
    authMode = mode;
    showErr("");
    if (mode === "register") {
      tabReg?.classList.add("active");
      tabLog?.classList.remove("active");
      regForm?.classList.remove("hidden");
      logForm?.classList.add("hidden");
      if (heading) heading.textContent = "রেজিস্ট্রেশন করুন";
      if (sub) sub.textContent = "নিচের তথ্যগুলো দিয়ে একটি অ্যাকাউন্ট তৈরি করুন";
      if (switchPrompt) switchPrompt.textContent = "ইতিমধ্যে অ্যাকাউন্ট আছে?";
      if (switchBtn) switchBtn.textContent = "লগইন করুন";
    } else {
      tabLog?.classList.add("active");
      tabReg?.classList.remove("active");
      logForm?.classList.remove("hidden");
      regForm?.classList.add("hidden");
      if (heading) heading.textContent = "লগইন করুন";
      if (sub) sub.textContent = "আপনার অ্যাকাউন্টে প্রবেশ করতে ইমেইল ও পাসওয়ার্ড দিন";
      if (switchPrompt) switchPrompt.textContent = "নতুন ব্যবহারকারী?";
      if (switchBtn) switchBtn.textContent = "রেজিস্ট্রেশন করুন";
    }
  };

  tabReg?.addEventListener("click", () => setMode("register"));
  tabLog?.addEventListener("click", () => setMode("login"));
  switchBtn?.addEventListener("click", () => setMode(authMode === "register" ? "login" : "register"));

  document.getElementById("drawer-go-register")?.addEventListener("click", () => {
    closeDrawer(); setMode("register"); document.getElementById("auth-card")?.scrollIntoView({ behavior: "smooth" });
  });
  document.getElementById("drawer-go-login")?.addEventListener("click", () => {
    closeDrawer(); setMode("login"); document.getElementById("auth-card")?.scrollIntoView({ behavior: "smooth" });
  });
  document.getElementById("drawer-start-now")?.addEventListener("click", () => {
    closeDrawer(); setMode("register"); document.getElementById("auth-card")?.scrollIntoView({ behavior: "smooth" });
  });

  document.querySelectorAll("[data-toggle-pass]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const target = document.getElementById(btn.dataset.togglePass);
      if (target) target.type = target.type === "password" ? "text" : "password";
    });
  });

  // Register Submit
  regForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    showErr("");
    const name = document.getElementById("reg-name").value.trim();
    const phone = document.getElementById("reg-phone").value.trim();
    const email = document.getElementById("reg-email").value.trim();
    const pass = document.getElementById("reg-password").value;
    const pass2 = document.getElementById("reg-password-confirm").value;
    const refCode = document.getElementById("reg-ref").value.trim();

    if (name.length < 2) return showErr("আপনার পূর্ণ নাম লিখুন।");
    if (phone.length < 8) return showErr("সঠিক মোবাইল নম্বর লিখুন।");
    if (!email.includes("@")) return showErr("সঠিক ইমেইল ঠিকানা লিখুন।");
    if (pass.length < 6) return showErr("পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।");
    if (pass !== pass2) return showErr("পাসওয়ার্ড দুটি মেলেনি।");

    const btn = document.getElementById("register-submit-btn");
    btn.disabled = true;
    btn.textContent = "তৈরি হচ্ছে...";
    try {
      const cred = await createUserWithEmailAndPassword(auth, email, pass);
      await updateProfile(cred.user, { displayName: name }).catch(() => {});
      await ensureUserProfile(cred.user, { name, phone, referralCode: refCode });
      showToast("অ্যাকাউন্ট তৈরি সফল! ৳১০০ ওয়েলকাম বোনাস যোগ হয়েছে।");
    } catch (err) {
      showErr(mapAuthError(err));
    } finally {
      btn.disabled = false;
      btn.textContent = "রেজিস্ট্রেশন করুন";
    }
  });

  // Login Submit
  logForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    showErr("");
    const email = document.getElementById("login-email").value.trim();
    const pass = document.getElementById("login-password").value;
    if (!email || !pass) return showErr("ইমেইল ও পাসওয়ার্ড লিখুন।");
    const btn = document.getElementById("login-submit-btn");
    btn.disabled = true;
    btn.textContent = "প্রবেশ করছে...";
    try {
      await signInWithEmailAndPassword(auth, email, pass);
    } catch (err) {
      showErr(mapAuthError(err));
    } finally {
      btn.disabled = false;
      btn.textContent = "লগইন করুন";
    }
  });

  // Google Sign-In
  document.getElementById("google-signin-btn")?.addEventListener("click", async () => {
    showErr("");
    const refCode = document.getElementById("reg-ref")?.value.trim() || "";
    const provider = new GoogleAuthProvider();
    try {
      const cred = await signInWithPopup(auth, provider);
      await ensureUserProfile(cred.user, { referralCode: refCode });
    } catch (err) {
      showErr(mapAuthError(err));
    }
  });

  // App Shell global buttons
  document.getElementById("top-admin-btn")?.addEventListener("click", () => {
    if (state.isAdmin) openSubView("admin");
  });
  document.getElementById("top-helpline-btn")?.addEventListener("click", showHelplineModal);
  document.getElementById("logout-btn")?.addEventListener("click", () => signOut(auth));
  document.querySelectorAll(".bottom-nav .nav-item").forEach((btn) => {
    btn.addEventListener("click", () => goTab(btn.dataset.tab));
  });
}

// ---------- Boot ----------
initLandingUi();

// Public live website updates listener (works before login so Google visitors see live updates immediately!)
onSnapshot(doc(db, "web_public", "live"), (snap) => {
  if (snap.exists()) {
    state.webPublic = snap.data() || {};
    applyWebPublicUi();
    if (state.user) renderApp();
  }
}, () => {});

onAuthStateChanged(auth, async (user) => {
  const landing = document.getElementById("landing-view");
  const appView = document.getElementById("app-view");

  if (user) {
    state.user = user;
    landing?.classList.add("hidden");
    appView?.classList.remove("hidden");
    document.body.classList.add("app-mode");
    try {
      const prof = await ensureUserProfile(user);
      state.profile = prof;
    } catch (err) {
      showToast(mapAuthError(err), true);
    }
    subscribeUserData(user.uid);
    await detectAndBindAdmin(user);
    renderApp();
    setTimeout(showTelegramPopupOnce, 450);
  } else {
    clearSubscriptions();
    state.isAdmin = false;
    state.user = null;
    state.profile = null;
    state.telegramShown = false;
    applyWebPublicUi();
    appView?.classList.add("hidden");
    landing?.classList.remove("hidden");
    document.body.classList.remove("app-mode");
  }
});
