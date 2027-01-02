// nice X money — Full Web App connected to shared Firebase Auth & named Firestore database
import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  setPersistence,
  browserLocalPersistence,
  browserSessionPersistence,
  onAuthStateChanged,
  createUserWithEmailAndPassword,
  signInWithEmailAndPassword,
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
  setDoc,
  deleteDoc,
  increment,
  orderBy,
  limit
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";
import { renderAdminView, bindAdminEvents } from "./admin.js?v=20261231y";

const cfg = window.NICE_X_MONEY_CONFIG || {};
const _acctParam = new URLSearchParams(window.location.search).get("acct");
const ACCT_SLOT = (_acctParam === "2" || _acctParam === "3") ? _acctParam : "1";
const REMEMBER_EMAIL_KEY = ACCT_SLOT === "1" ? "nxm_remember_email" : `nxm_remember_email_slot_${ACCT_SLOT}`;
const firebaseCfg = {
  apiKey: cfg.apiKey,
  authDomain: cfg.authDomain,
  projectId: cfg.projectId,
  storageBucket: cfg.storageBucket,
  messagingSenderId: cfg.messagingSenderId,
  appId: cfg.appId
};
const app = ACCT_SLOT === "1" ? initializeApp(firebaseCfg) : initializeApp(firebaseCfg, `nxm_acct_${ACCT_SLOT}`);
const auth = getAuth(app);
// Slot 1 uses persistent local login; Slots 2 & 3 use isolated per-tab session login
// so up to 3 separate accounts (e.g. Admin + 2 users) work side-by-side on the same phone without overwriting each other.
const authReadyPromise = setPersistence(
  auth,
  ACCT_SLOT === "1" ? browserLocalPersistence : browserSessionPersistence
).catch(() => {});
const db = getFirestore(app, cfg.databaseId);

if ("serviceWorker" in navigator) {
  navigator.serviceWorker
    .register("sw.js?v=20261231y", { updateViaCache: "none" })
    .then((reg) => { try { reg.update(); } catch {} })
    .catch(() => {});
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

const APK_SVG = {
  wallet: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M21 18v1a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v1h-9a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h9zm-9-2h10V8H12v8zm4-2.5a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3z"/></svg>`,
  cash: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M19 14V6c0-1.1-.9-2-2-2H3c-1.1 0-2 .9-2 2v8c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2zm-9-1c-1.66 0-3-1.34-3-3s1.34-3 3-3 3 1.34 3 3-1.34 3-3 3zm13-6v11c0 1.1-.9 2-2 2H4v-2h17V7h2z"/></svg>`,
  tv: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M21 3H3c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h5v2h8v-2h5c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 14H3V5h18v12zm-5-6-7 4V7l7 4z"/></svg>`,
  keyboard: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M20 5H4c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2zm-9 3h2v2h-2V8zm0 3h2v2h-2v-2zM8 8h2v2H8V8zm0 3h2v2H8v-2zm-1 2H5v-2h2v2zm0-3H5V8h2v2zm9 7H8v-2h8v2zm0-4h-2v-2h2v2zm0-3h-2V8h2v2zm3 3h-2v-2h2v2zm0-3h-2V8h2v2z"/></svg>`,
  phone: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M17 1.01 7 1c-1.1 0-2 .9-2 2v18c0 1.1.9 2 2 2h10c1.1 0 2-.9 2-2V3c0-1.1-.9-1.99-2-1.99zM17 19H7V5h10v14z"/></svg>`,
  personAdd: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M15 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm-9-2V7H4v3H1v2h3v3h2v-3h3v-2H6zm9 4c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z"/></svg>`,
  bank: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M4 10h3v7H4zm6.5 0h3v7h-3zM2 19h20v3H2zm15-9h3v7h-3zM12 1 2 6v2h20V6z"/></svg>`,
  arrowUp: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 19V5"/><path d="M5 12l7-7 7 7"/></svg>`,
  arrowDown: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 5v14"/><path d="M19 12l-7 7-7-7"/></svg>`,
  clock: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>`,
  bag: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M18 6h-2c0-2.21-1.79-4-4-4S8 3.79 8 6H6c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2zm-6-2c1.1 0 2 .9 2 2h-4c0-1.1.9-2 2-2zm0 8c-1.66 0-3-1.34-3-3h2c0 .55.45 1 1 1s1-.45 1-1h2c0 1.66-1.34 3-3 3z"/></svg>`,
  box: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M20 2H4c-1 0-2 .9-2 2v3.01c0 .72.43 1.34 1 1.69V20c0 1.1 1.1 2 2 2h14c.9 0 2-.9 2-2V8.7c.57-.35 1-.97 1-1.69V4c0-1.1-1-2-2-2zm-5 12H9v-2h6v2zm5-7H4V4h16v3z"/></svg>`,
  share: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M18 16.08c-.76 0-1.44.3-1.96.77L8.91 12.7c.05-.23.09-.46.09-.7s-.04-.47-.09-.7l7.05-4.11c.54.5 1.25.81 2.04.81 1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3c0 .24.04.47.09.7L8.04 9.81C7.5 9.31 6.79 9 6 9c-1.66 0-3 1.34-3 3s1.34 3 3 3c.79 0 1.5-.31 2.04-.81l7.12 4.16c-.05.21-.08.43-.08.65 0 1.61 1.31 2.92 2.92 2.92s2.92-1.31 2.92-2.92-1.31-2.92-2.92-2.92z"/></svg>`,
  workHist: `<svg width="21" height="21" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M8.2 7.2V5.1C8.2 3.85 9.2 2.85 10.45 2.85H13.55C14.8 2.85 15.8 3.85 15.8 5.1V7.2H14.1V5.25C14.1 4.85 13.78 4.55 13.4 4.55H10.6C10.22 4.55 9.9 4.85 9.9 5.25V7.2H8.2Z"/><path d="M4.6 6.8H19.4C20.84 6.8 22 7.96 22 9.4V10.6L12 14.3L2 10.6V9.4C2 7.96 3.16 6.8 4.6 6.8Z"/><path d="M2 12.1L12 15.8L22 12.1V17.2C22 18.64 20.84 19.8 19.4 19.8H4.6C3.16 19.8 2 18.64 2 17.2V12.1Z"/></svg>`,
  gift: `<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="20 12 20 22 4 22 4 12"/><rect x="2" y="7" width="20" height="5"/><line x1="12" y1="22" x2="12" y2="7"/><path d="M12 7H7.5a2.5 2.5 0 0 1 0-5C11 2 12 7 12 7z"/><path d="M12 7h4.5a2.5 2.5 0 0 0 0-5C13 2 12 7 12 7z"/></svg>`,
  megaphone: `<svg width="26" height="26" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M4.2 9.0H5.6V15.0H4.2C2.9 15.0 2.0 14.1 2.0 12.8V11.2C2.0 9.9 2.9 9.0 4.2 9.0Z"/><path d="M6.8 9.0C10.2 8.7 13.4 7.5 16.0 5.6V18.4C13.4 16.5 10.2 15.3 6.8 15.0V9.0Z"/><rect x="17.2" y="3.6" width="3.6" height="16.8" rx="1.8"/><path d="M5.8 16.2H9.6L9.8 19.2C9.82 20.0 9.18 20.65 8.38 20.65H8.05C7.35 20.65 6.75 20.15 6.58 19.48L5.8 16.2Z"/></svg>`,
  info: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z"/></svg>`,
  download: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>`,
  telegram: `<svg width="19" height="19" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M2.01 21L23 12 2.01 3 2 10l15 2-15 2z"/></svg>`,
  headset: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M5.5 12.2V10.6C5.5 6.95 8.41 4 12 4C15.59 4 18.5 6.95 18.5 10.6V12.2" stroke="currentColor" stroke-width="1.9" stroke-linecap="round"/><rect x="4.1" y="10.8" width="3.1" height="5.8" rx="1.45" fill="currentColor"/><rect x="16.8" y="10.8" width="3.1" height="5.8" rx="1.45" fill="currentColor"/><path d="M18.35 16.2C18.35 18.35 16.65 19.55 13.75 19.6" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/><rect x="10.2" y="18.25" width="4.1" height="2.65" rx="1.32" fill="currentColor"/></svg>`,
  logout: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z"/></svg>`,
  receipt: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M19.5 3.5L18 2l-1.5 1.5L15 2l-1.5 1.5L12 2l-1.5 1.5L9 2 7.5 3.5 6 2 4.5 3.5 3 2v20l1.5-1.5L6 22l1.5-1.5L9 22l1.5-1.5L12 22l1.5-1.5L15 22l1.5-1.5L18 22l1.5-1.5L21 22V2l-1.5 1.5zM19 19.09H5V4.91h14v14.18zM6 15h12v2H6zm0-4h12v2H6zm0-4h12v2H6z"/></svg>`,
  lock: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M18 8h-1V6a5 5 0 0 0-10 0v2H6a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V10a2 2 0 0 0-2-2zm-6 9a2 2 0 1 1 0-4 2 2 0 0 1 0 4zM9 8V6a3 3 0 0 1 6 0v2H9z"/></svg>`,
  moneyPlus: `<svg width="21" height="21" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M21 6H3c-1.1 0-2 .9-2 2v8a2 2 0 0 0 2 2h18a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2zm-10 7H8v3H6v-3H3v-2h3V8h2v3h3v2zm4.5 2a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm4-3a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3z"/></svg>`,
  shield: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 1L3 5v6c0 5.55 3.84 10.74 9 12 5.16-1.26 9-6.45 9-12V5l-9-4zm-2 16-4-4 1.41-1.41L10 14.17l6.59-6.59L18 9l-8 8z"/></svg>`,
  clip: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21.44 11.05l-9.19 9.19a6 6 0 0 1-8.49-8.49l9.19-9.19a4 4 0 0 1 5.66 5.66l-9.2 9.19a2 2 0 0 1-2.83-2.83l8.49-8.48"/></svg>`,
  calendar: `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>`,
  history: `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/><path d="M12 7v5l4 2"/></svg>`,
  copy: `<svg width="15" height="15" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M16 1H4a2 2 0 0 0-2 2v14h2V3h12V1zm3 4H8a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2zm0 16H8V7h11v14z"/></svg>`,
  cart: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M7 18c-1.1 0-1.99.9-1.99 2S5.9 22 7 22s2-.9 2-2-.9-2-2-2zM1 2v2h2l3.6 7.59-1.35 2.45c-.16.28-.25.61-.25.96 0 1.1.9 2 2 2h12v-2H7.42c-.14 0-.25-.11-.25-.25l.03-.12.9-1.63h7.45c.75 0 1.41-.41 1.75-1.03l3.58-6.49A1.003 1.003 0 0 0 20 4H5.21l-.94-2H1zm16 16c-1.1 0-1.99.9-1.99 2s.89 2 1.99 2 2-.9 2-2-.9-2-2-2z"/></svg>`,
  bolt: `<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M13 2L3 14h7l-1 8 10-12h-7l1-8z"/></svg>`,
  group: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z"/></svg>`,
  chart: `<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M5 9.2h3V19H5zM10.6 5h2.8v14h-2.8zm5.6 8H19v6h-2.8z"/></svg>`,
  send: `<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M2.01 21L23 12 2.01 3 2 10l15 2-15 2z"/></svg>`,
  refresh: `<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21 12a9 9 0 1 1-2.64-6.36"/><polyline points="21 3 21 9 15 9"/></svg>`,
  rocket: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 2.5c2.9 1.6 5.2 4.8 5.6 8.6l2.4 2.4v2.3l-3.4-1.1c-.6 1.5-1.4 2.8-2.4 3.8l-2.2-2.2-2.2 2.2c-1-1-1.8-2.3-2.4-3.8L4 15.8v-2.3l2.4-2.4C6.8 7.3 9.1 4.1 12 2.5zm0 5.5a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM9.2 19.5c.6 1 1.6 1.8 2.8 2 1.2-.2 2.2-1 2.8-2L12 18.2l-2.8 1.3z"/></svg>`,
  star: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 2.2l2.9 6.03 6.6.91-4.8 4.62 1.17 6.57L12 17.2l-5.87 3.13 1.17-6.57-4.8-4.62 6.6-.91L12 2.2z"/></svg>`,
  flame: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M13.5 2s.8 3.2-1.2 5.4c-1.5 1.7-1.6 3.5-1.6 3.5S9.2 9.4 9.5 7.2C6.8 9.2 5.5 12.1 5.5 14.5 5.5 18.6 8.6 22 12.6 22c3.8 0 6.9-3.1 6.9-6.9 0-4.2-2.8-6.8-3.7-9.6-.5 1.5-1.3 2.5-2.3 3.2.8-2.4.9-4.7 0-6.7zm-.9 17.2c-1.7 0-3-1.3-3-2.9 0-1.5 1.1-2.5 2.1-3.5.4 1 1.3 1.6 1.3 1.6s1.6-.9 1.6-2.5c.9 1.1 1.4 2.4 1.4 3.8 0 2-1.5 3.5-3.4 3.5z"/></svg>`,
  checkCircle: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z"/></svg>`,
  userCircle: `<svg width="15" height="15" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 4a3 3 0 1 1 0 6 3 3 0 0 1 0-6zm0 13.2a7.2 7.2 0 0 1-6-3.22c.03-1.99 4-3.08 6-3.08 1.99 0 5.97 1.09 6 3.08a7.2 7.2 0 0 1-6 3.22z"/></svg>`,
  chevronDown: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="6 9 12 15 18 9"/></svg>`,
  search: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="11" cy="11" r="7.5"/><path d="M20.5 20.5l-4.2-4.2"/></svg>`,
  clockDashed: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 3a9 9 0 1 1-9 9" /><path d="M3.6 8.5a9 9 0 0 1 1.5-2.3" /><path d="M7.5 3.9A9 9 0 0 1 9.8 3.2" /><path d="M12 7v5l3.2 1.8"/></svg>`,
  quizBadge: `<svg width="28" height="28" viewBox="0 0 24 24" fill="none" aria-hidden="true"><path fill="#ec0f65" d="M12 1.6l2.35 1.82 2.97-.36 1.06 2.79 2.79 1.06-.36 2.97L22.6 12l-1.82 2.35.36 2.97-2.79 1.06-1.06 2.79-2.97-.36L12 22.6l-2.35-1.82-2.97.36-1.06-2.79-2.79-1.06.36-2.97L1.4 12l1.82-2.35-.36-2.97 2.79-1.06 1.06-2.79 2.97.36L12 1.6z"/><path d="M9.75 9.25a2.35 2.35 0 1 1 3.7 1.92c-.76.54-1.45 1.03-1.45 2.08v.25" stroke="#fff" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"/><circle cx="12" cy="16.8" r="1.2" fill="#fff"/></svg>`,
  calendarCheck: `<svg width="26" height="26" viewBox="0 0 24 24" fill="none" aria-hidden="true"><rect x="3" y="5" width="18" height="16" rx="3.2" fill="#ec0f65"/><rect x="7" y="2.5" width="2.2" height="4.2" rx="1.1" fill="#ec0f65"/><rect x="14.8" y="2.5" width="2.2" height="4.2" rx="1.1" fill="#ec0f65"/><path d="M8.5 13.5l2.3 2.3 4.7-4.8" stroke="#fff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
  checkWhite: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="20 6 9 17 4 12"/></svg>`
};

const OPERATORS = [
  { id: "RECHARGE_GP", label: "Grameenphone", labelBn: "গ্রামীণফোন", img: "assets/op_gp.jpg" },
  { id: "RECHARGE_BL", label: "Banglalink", labelBn: "বাংলালিংক", img: "assets/op_bl.jpg" },
  { id: "RECHARGE_ROBI", label: "Robi", labelBn: "রবি", img: "assets/op_robi.jpg" },
  { id: "RECHARGE_CIRKLE", label: "Cirkle", labelBn: "সার্কেল", img: "assets/op_cirkle.jpg" },
  { id: "RECHARGE_AIRTEL", label: "Airtel", labelBn: "এয়ারটেল", img: "assets/op_airtel.jpg" },
  { id: "RECHARGE_TELETALK", label: "Teletalk", labelBn: "টেলিটক", img: "assets/op_teletalk.jpg" }
];

const AD_REWARD_OPTIONS = [
  { label: "৳0.10", coins: 100 },
  { label: "৳0.20", coins: 200 },
  { label: "৳0.50", coins: 500 },
  { label: "৳0.60", coins: 600 },
  { label: "৳1.00", coins: 1000 },
  { label: "৳2.00", coins: 2000 }
];

const DEFAULT_APK_PACKAGES = [
  { id: "pkg_500", nameBn: "GOLD TRADING • গোল্ড ট্রেডিং", nameEn: "GOLD TRADING", price: 500, dailyCollectAmount: 25, durationDays: 30, rewardPerTask: 10 },
  { id: "pkg_1000", nameBn: "USDT TRADING • ইউএসডিটি ট্রেডিং", nameEn: "USDT TRADING", price: 1000, dailyCollectAmount: 50, durationDays: 30, rewardPerTask: 15 },
  { id: "pkg_1500", nameBn: "SILVER TRADING • সিলভার ট্রেডিং", nameEn: "SILVER TRADING", price: 1500, dailyCollectAmount: 75, durationDays: 30, rewardPerTask: 18 },
  { id: "pkg_2000", nameBn: "BITCOIN TRADING • বিটকয়েন ট্রেডিং", nameEn: "BITCOIN TRADING", price: 2000, dailyCollectAmount: 100, durationDays: 30, rewardPerTask: 20 },
  { id: "pkg_3000", nameBn: "ETHEREUM TRADING • ইথেরিয়াম ট্রেডিং", nameEn: "ETHEREUM TRADING", price: 3000, dailyCollectAmount: 150, durationDays: 35, rewardPerTask: 25 },
  { id: "pkg_4000", nameBn: "BNB TRADING • বিএনবি ট্রেডিং", nameEn: "BNB TRADING", price: 4000, dailyCollectAmount: 200, durationDays: 40, rewardPerTask: 30 },
  { id: "pkg_5000", nameBn: "DIAMOND TRADING • ডায়মন্ড ট্রেডিং", nameEn: "DIAMOND TRADING", price: 5000, dailyCollectAmount: 250, durationDays: 45, rewardPerTask: 35 },
  { id: "pkg_6000", nameBn: "PLATINUM TRADING • প্লাটিনাম ট্রেডিং", nameEn: "PLATINUM TRADING", price: 6000, dailyCollectAmount: 300, durationDays: 50, rewardPerTask: 40 },
  { id: "pkg_8000", nameBn: "CROWN VIP TRADING • ক্রাউন ভিআইপি", nameEn: "CROWN VIP TRADING", price: 8000, dailyCollectAmount: 400, durationDays: 55, rewardPerTask: 50 },
  { id: "pkg_10000", nameBn: "ROYAL VIP TRADING • রয়্যাল ভিআইপি", nameEn: "ROYAL VIP TRADING", price: 10000, dailyCollectAmount: 500, durationDays: 60, rewardPerTask: 75 }
];

const PKG_COIN_STYLES = [
  { bg: "radial-gradient(circle,#FFF3B0,#F59E0B,#D97706)", sym: "★" },
  { bg: "radial-gradient(circle,#34D399,#10B981,#059669)", sym: "₮" },
  { bg: "radial-gradient(circle,#F1F5F9,#CBD5E1,#64748B)", sym: "★" },
  { bg: "radial-gradient(circle,#FDE68A,#F59E0B,#D97706)", sym: "₿" },
  { bg: "radial-gradient(circle,#A5B4FC,#6366F1,#4338CA)", sym: "Ξ" },
  { bg: "radial-gradient(circle,#FEF08A,#EAB308,#B45309)", sym: "◆" },
  { bg: "radial-gradient(circle,#BAE6FD,#0EA5E9,#0369A1)", sym: "💎" },
  { bg: "radial-gradient(circle,#93C5FD,#3B82F6,#1D4ED8)", sym: "★" },
  { bg: "radial-gradient(circle,#FDA4AF,#F43F5E,#BE123C)", sym: "♛" },
  { bg: "radial-gradient(circle,#D8B4FE,#9333EA,#6B21A8)", sym: "♛" }
];

// ---------- App State ----------
const state = {
  lang: localStorage.getItem("nxm_lang") || "bn",
  user: null,
  profile: null,
  appConfig: {
    bkashNumber: cfg.helplineNumber || "01324321220",
    nagadNumber: cfg.helplineNumber || "01324321220",
    minDeposit: 500,
    maxDeposit: 100000,
    minWithdraw: 100,
    referralCommissionPercent: 10,
    referralBaseUrl: cfg.inviteUrl || "https://nicexmoney.nicex.workers.dev",
    websiteUrl: cfg.publicUrl || "https://nicexmoney.netlify.app/",
    referNoticeMessage: "",
    gmailNoticeMessage: "",
    gmailInstruction: "জিমেইল জমা দেওয়ার পর অবশ্যই আপনার মোবাইল থেকে জিমেইল অ্যাকাউন্টটি লগআউট করে দিন। লগআউট না করলে অ্যাকাউন্টটি রিজেক্ট হতে পারে।",
    gmailReportTime: "20-24 ঘন্টা",
    gmailReward: 15,
    gmailDailyLimit: 1000,
    themePrimaryColor: "#ec0f65",
    enableGmailSell: true,
    enableSpin: true,
    enableTeam: true,
    enableDailyMonthly: true,
    enableJobPost: true,
    enableRecharge: true,
    enableWithdraw: true,
    enableDeposit: true,
    enableRefer: true,
    enableDailyGift: true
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
  taskSubmissions: [],
  referrals: [],
  userMessages: [],
  homeBanners: [],
  notices: [],
  scratchPlays: [],
  scratchPendingPrize: null,
  scratchClaimedPrize: null,
  isScratching: false,
  bannerIdx: 0,
  packagesTab: "all",
  historyCategory: "WITHDRAW",
  activeTab: "home",
  subView: null,
  jobSearch: "",
  quizAnswers: [null, null, null, null, null],
  checkInBanner: "",
  jobCategory: "ALL",
  jobHistoryTab: "submitted",
  selectedJob: null,
  selectedJobForReview: null,
  selectedAd: null,
  adTimer: {
    adId: null,
    duration: 30,
    opened: false,
    startedAt: 0,
    elapsed: 0,
    ready: false,
    sawHidden: false,
    intervalId: null
  },
  proofFiles: [null, null, null],
  depositMethod: "BKASH",
  withdrawMethod: "BKASH",
  rechargeOp: "RECHARGE_GP",
  rechargeAmount: "20",
  rechargePhone: "",
  depAmountDraft: "",
  depSenderDraft: "",
  depTrxDraft: "",
  wdAmountDraft: "",
  wdPinDraft: "",
  rcPinDraft: "",
  showWdPin: false,
  showRcPin: false,
  depositProofBase64: null,
  captchaCode: "",
  captchaGlyphs: [],
  pendingReferralCode: "",
  isAdmin: false,
  adminTab: "updates",
  adminUserSearch: "",
  adminUsers: [],
  adminDeposits: [],
  adminWithdrawals: [],
  adminJobs: [],
  adminJobSubmissions: [],
  adminJobSubmissionsByRole: [],
  adminJobSubmissionsByCreator: [],
  adminJobSubsError: "",
  adminJobSubFilter: "ALL",
  returnToAdminJobs: false,
  adminTransactions: [],
  adminGmailSubmissions: [],
  adminUnsubscribers: [],
  paymentProofs: [],
  webPublic: {},
  unsubscribers: [],
  telegramShown: false,
  homeTrustOpen: false,
  spinPlays: [],
  spinRotation: 0,
  isSpinning: false,
  gmailSubmissions: [],
  currentGmailPair: null,
  jobPostMode: "list",
  jobPostStep: 1,
  jobPostDraft: {
    mainCat: "",
    subCat: "",
    title: "",
    descHtml: "",
    descText: "",
    specialNote: "",
    actionUrl: "",
    thumbnailB64: "",
    thumbnailName: "",
    proofs: [{ label: "কাজটি সম্পন্ন করে স্ক্রিনশট দিন", type: "image" }],
    workers: 10,
    costPerWorker: 15
  },
  jobDetailId: null,
  jobDetailFilter: "ALL"
};

const CHECK_SVG = `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>`;
const WITHDRAW_FEE_PERCENT = 10;
const WITHDRAW_PRESETS = ["100", "200", "500", "1000", "2000", "5000"];
function calcWithdrawFee(amount) {
  const amt = Math.max(0, Math.floor(Number(amount) || 0));
  const fee = Math.round((amt * WITHDRAW_FEE_PERCENT) / 100);
  const net = Math.max(0, amt - fee);
  return { amt, fee, net };
}
const SPIN_PRICE_BDT = 10;
const SPIN_SLICES = [
  { label: "12 TK", kind: "CASH", amount: 12, color: "#d8ec0a", textColor: "#111827" },
  { label: "30 TK", kind: "CASH", amount: 30, color: "#10d808", textColor: "#0f172a" },
  { label: "2 TK", kind: "CASH", amount: 2, color: "#720264", textColor: "#ffffff" },
  { label: "20 TK", kind: "CASH", amount: 20, color: "#e600df", textColor: "#ffffff" },
  { label: "5 TK", kind: "CASH", amount: 5, color: "#ff0000", textColor: "#ffffff" },
  { label: "15 TK", kind: "CASH", amount: 15, color: "#0a0a0a", textColor: "#ffffff" },
  { label: "FREE SPIN", kind: "FREE_SPIN", amount: 0, color: "#0717f0", textColor: "#ffffff" },
  { label: "50 TK", kind: "CASH", amount: 50, color: "#ffffff", textColor: "#0f172a" }
];

const APK_BN_MONTHS = ["জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"];
const APK_EN_MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
const APK_BN_DAYS = ["রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার"];
const APK_EN_DAYS = ["Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"];

function toBnDigits(s) {
  const map = "০১২৩৪৫৬৭৮৯";
  return String(s).replace(/[0-9]/g, (d) => map[Number(d)]);
}

function formatTimelineDetails(ts) {
  const isBn = state.lang !== "en";
  if (!ts || typeof ts.toDate !== "function") {
    return {
      rel: isBn ? "এইমাত্র / প্রক্রিয়াধীন" : "Just now / Pending",
      time: "—",
      date: "—",
      day: "—"
    };
  }
  const d = ts.toDate();
  const now = new Date();
  const diffMin = Math.max(0, Math.floor((now.getTime() - d.getTime()) / 60000));
  const diffHr = Math.floor(diffMin / 60);
  const dayDiff = Math.max(0, Math.floor((new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime() - new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime()) / 86400000));
  let rel = "";
  if (diffMin < 1) rel = isBn ? "এইমাত্র" : "Just now";
  else if (diffMin < 60) rel = isBn ? `${toBnDigits(diffMin)} মিনিট আগে` : `${diffMin}m ago`;
  else if (dayDiff === 0) rel = isBn ? `আজ • ${toBnDigits(diffHr)} ঘণ্টা আগে` : `Today • ${diffHr}h ago`;
  else if (dayDiff === 1) rel = isBn ? "গতকাল" : "Yesterday";
  else rel = isBn ? `${toBnDigits(dayDiff)} দিন আগে` : `${dayDiff} days ago`;

  let hh = d.getHours();
  const ampm = hh >= 12 ? "PM" : "AM";
  hh = hh % 12 || 12;
  const mm = String(d.getMinutes()).padStart(2, "0");
  const time = `${String(hh).padStart(2, "0")}:${mm} ${ampm}`;
  const dd = String(d.getDate()).padStart(2, "0");
  const date = isBn
    ? `${toBnDigits(dd)} ${APK_BN_MONTHS[d.getMonth()]} ${toBnDigits(d.getFullYear())}`
    : `${dd} ${APK_EN_MONTHS[d.getMonth()]} ${d.getFullYear()}`;
  const day = isBn ? APK_BN_DAYS[d.getDay()] : APK_EN_DAYS[d.getDay()];
  return { rel, time, date, day };
}

function formatCooldown(ms) {
  const sec = Math.max(0, Math.floor(ms / 1000));
  const h = String(Math.floor(sec / 3600)).padStart(2, "0");
  const m = String(Math.floor((sec % 3600) / 60)).padStart(2, "0");
  const s = String(sec % 60).padStart(2, "0");
  return `${h}:${m}:${s}`;
}

function updateApkChromeLabels() {
  const isBn = state.lang !== "en";
  const setText = (id, txt) => { const el = document.getElementById(id); if (el) el.textContent = txt; };
  setText("top-lang-label", isBn ? "English" : "বাংলা");
  setText("landing-lang-label", isBn ? "English" : "বাংলা");
  setText("drawer-user-sub", state.profile?.phone || state.profile?.email || (isBn ? "অনলাইন" : "Online"));
  setText("drawer-user-name", state.profile?.name || "nice X money");
  setText("drawer-verified-label", isBn ? "ভেরিফাইড" : "Verified");
  setText("drawer-balance-label", isBn ? "মোট ব্যালেন্স" : "Total Balance");
  if (state.profile) {
    setText("drawer-balance-val", formatWalletBdt(state.profile.balance, state.profile.balancePoisha || 0, true));
  }
  const topAvatarEl = document.getElementById("top-profile-avatar-wrap");
  if (topAvatarEl) topAvatarEl.innerHTML = avatarInnerHtml(state.profile?.photoBase64, 20);
  const drawerAvatarEl = document.getElementById("drawer-avatar-wrap");
  if (drawerAvatarEl) drawerAvatarEl.innerHTML = avatarInnerHtml(state.profile?.photoBase64, 42);
  const navMap = isBn
    ? { home: "হোম", jobs: "মাইক্রো জব", bonus: "বোনাস", refer: "রেফার", profile: "প্রোফাইল" }
    : { home: "Home", jobs: "Micro Jobs", bonus: "Bonus", refer: "Refer", profile: "Profile" };
  document.querySelectorAll("[data-nav-label]").forEach((el) => {
    const k = el.dataset.navLabel;
    if (navMap[k]) el.textContent = navMap[k];
  });
  document.querySelectorAll(".nx-drawer-pill-btn[data-drawer-tab]").forEach((el) => {
    el.classList.toggle("active", !state.subView && state.activeTab === el.dataset.drawerTab);
  });
  document.querySelectorAll(".nx-drawer-pill-btn[data-drawer-sub]").forEach((el) => {
    el.classList.toggle("active", state.subView === el.dataset.drawerSub);
  });
  const unread = (state.userMessages || []).filter((m) => !m.read).length;
  const inboxBtn = document.getElementById("top-inbox-btn");
  const inboxCnt = document.getElementById("top-inbox-count");
  const drawerInboxBtn = document.getElementById("drawer-inbox-btn");
  const drawerInboxBadge = document.getElementById("drawer-inbox-badge");
  if (inboxBtn) inboxBtn.classList.toggle("hidden", !state.userMessages.length);
  if (inboxCnt) {
    inboxCnt.textContent = String(unread);
    inboxCnt.classList.toggle("hidden", unread <= 0);
  }
  if (drawerInboxBtn) drawerInboxBtn.classList.toggle("hidden", !state.userMessages.length);
  if (drawerInboxBadge) drawerInboxBadge.textContent = String(unread);
}

function toggleLanguage() {
  state.lang = state.lang === "bn" ? "en" : "bn";
  localStorage.setItem("nxm_lang", state.lang);
  updateApkChromeLabels();
  renderApp();
}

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
  if (s.startsWith("data:image/jpeg;base64,") || s.startsWith("data:image/png;base64,") || s.startsWith("data:image/webp;base64,")) return s;
  const compact = s.replace(/\s+/g, "");
  if (/^[A-Za-z0-9+/=]+$/.test(compact) && compact.length > 40) return "data:image/jpeg;base64," + compact;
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
  const tkStr = tk.toLocaleString("en-US");
  return ps > 0 ? `৳${tkStr}.${String(ps).padStart(2, "0")}` : `৳${tkStr}`;
}

function formatPoishaAsBdt(poisha) {
  const p = Math.max(0, Math.round(Number(poisha || 0)));
  const tk = Math.floor(p / 100);
  const ps = p % 100;
  return `৳${tk.toLocaleString("en-US")}.${String(ps).padStart(2, "0")}`;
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
  if (st === "PENDING") return `<span class="status-pill pending">পেন্ডিং</span>`;
  if (st === "APPROVED" || st === "COMPLETED" || st === "ACTIVE") {
    const lbl = st === "ACTIVE" ? "সক্রিয়" : "সফল";
    return `<span class="status-pill done">${lbl}</span>`;
  }
  if (st === "REJECTED") return `<span class="status-pill rejected">বাতিল</span>`;
  return `<span class="status-pill pending">${escapeHtml(st)}</span>`;
}

let toastTimer = null;
function showToast(msg, isError = false) {
  const el = document.getElementById("toast");
  if (!el) return;
  const iconSvg = isError
    ? `<svg width="26" height="26" viewBox="0 0 24 24" aria-hidden="true"><path fill="#DC2626" d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><path stroke="#FFFFFF" stroke-width="2.2" stroke-linecap="round" d="M12 9v4.2"/><circle cx="12" cy="16.8" r="1.2" fill="#FFFFFF"/></svg>`
    : `<svg width="26" height="26" viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="10.5" fill="#169853"/><path fill="none" stroke="#FFFFFF" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" d="M7.6 12.4l3 3 5.8-6"/></svg>`;
  const closeSvg = `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" aria-hidden="true"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>`;
  el.innerHTML = `
    <span class="nx-toast-icon ${isError ? "err" : "ok"}">${iconSvg}</span>
    <span class="nx-toast-msg">${escapeHtml(String(msg ?? ""))}</span>
    <button type="button" class="nx-toast-close" aria-label="বন্ধ করুন">${closeSvg}</button>
  `;
  el.className = "toast-banner hidden";
  void el.offsetWidth;
  el.className = `toast-banner ${isError ? "err" : "ok"}`;
  el.querySelector(".nx-toast-close")?.addEventListener("click", () => {
    clearTimeout(toastTimer);
    el.classList.add("hidden");
  });
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.add("hidden"), isError ? 4200 : 3600);
}

let isRefreshingBalance = false;
async function refreshUserBalance(triggerBtn) {
  const isBn = state.lang !== "en";
  if (isRefreshingBalance) return;
  if (!state.user?.uid) {
    showToast(isBn ? "আগে লগইন করুন।" : "Please log in first.", true);
    return;
  }
  isRefreshingBalance = true;
  const btns = document.querySelectorAll("[data-refresh-balance], [data-nx-refresh]");
  btns.forEach((b) => {
    b.classList.add("spinning");
    b.disabled = true;
  });
  if (triggerBtn) triggerBtn.classList.add("spinning");
  const startedAt = Date.now();
  try {
    const snap = await getDoc(doc(db, "users", state.user.uid));
    if (snap.exists()) {
      state.profile = { ...state.profile, ...snap.data() };
    }
    const elapsed = Date.now() - startedAt;
    if (elapsed < 300) {
      await new Promise((res) => setTimeout(res, 300 - elapsed));
    }
    showToast(isBn ? "রিফ্রেশ সম্পন্ন হয়েছে!" : "Refreshed successfully!");
  } catch (err) {
    console.warn("Balance refresh failed:", err);
    showToast(isBn ? "আপডেট করা যায়নি। আবার চেষ্টা করুন।" : "Could not refresh. Please try again.", true);
  } finally {
    isRefreshingBalance = false;
    renderApp();
  }
}

// ---------- SCREENSHOT 1 & 2 HELPERS (HISTORY & POSTED JOBS) ----------
const NX_SVG = {
  cashHero: `<svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="2" y="6" width="20" height="12" rx="2.5"/><circle cx="12" cy="12" r="2.6"/><path d="M6 12h.01M18 12h.01"/></svg>`,
  bankLine: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 21h18"/><path d="M3 10h18"/><path d="M5 6l7-3 7 3"/><path d="M6 10v8M10 10v8M14 10v8M18 10v8"/></svg>`,
  calendarSm: `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>`,
  trendUp: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="22 7 13.5 15.5 8.5 10.5 2 17"/><polyline points="16 7 22 7 22 13"/></svg>`,
  eye: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M1 12s4-7 11-7 11 7 11 7-4 7-11 7-11-7-11-7z"/><circle cx="12" cy="12" r="3"/></svg>`,
  checkCircleOutline: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M8.5 12.2l2.3 2.3 4.8-4.8"/></svg>`,
  trash: `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="3 6 5 6 21 6"/><path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/><path d="M10 11v6M14 11v6"/><path d="M9 6V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2"/></svg>`,
  plus: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" aria-hidden="true"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>`,
  hourglass: `<svg width="11" height="11" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 22h14M5 2h14M17 22v-4.172a2 2 0 0 0-.586-1.414L12 12l-4.414 4.414A2 2 0 0 0 7 17.828V22M7 2v4.172a2 2 0 0 0 .586 1.414L12 12l4.414-4.414A2 2 0 0 0 17 6.172V2"/></svg>`,
  checkTiny: `<svg width="11" height="11" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 2a10 10 0 1 0 10 10A10 10 0 0 0 12 2zm-1.2 14.3-4.1-4.1 1.4-1.4 2.7 2.7 5.7-5.7 1.4 1.4z"/></svg>`,
  closeTiny: `<svg width="11" height="11" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.8" stroke-linecap="round" aria-hidden="true"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>`,
  briefcase: `<svg width="21" height="21" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M8.2 7.2V5.1C8.2 3.85 9.2 2.85 10.45 2.85H13.55C14.8 2.85 15.8 3.85 15.8 5.1V7.2H14.1V5.25C14.1 4.85 13.78 4.55 13.4 4.55H10.6C10.22 4.55 9.9 4.85 9.9 5.25V7.2H8.2Z"/><path d="M4.6 6.8H19.4C20.84 6.8 22 7.96 22 9.4V10.6L12 14.3L2 10.6V9.4C2 7.96 3.16 6.8 4.6 6.8Z"/><path d="M2 12.1L12 15.8L22 12.1V17.2C22 18.64 20.84 19.8 19.4 19.8H4.6C3.16 19.8 2 18.64 2 17.2V12.1Z"/></svg>`
};

function maskPhoneNumber(raw) {
  const s = String(raw || "").trim();
  if (!s) return "—";
  if (s.length <= 7) return s;
  return `${s.slice(0, 4)}***${s.slice(-4)}`;
}

function formatEnHistoryDate(ts) {
  if (!ts) return "—";
  try {
    const d = typeof ts.toDate === "function" ? ts.toDate() : new Date(ts);
    const day = String(d.getDate()).padStart(2, "0");
    const months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
    const mon = months[d.getMonth()] || "";
    const yr = d.getFullYear();
    let hr = d.getHours();
    const ampm = hr >= 12 ? "PM" : "AM";
    hr = hr % 12 || 12;
    const min = String(d.getMinutes()).padStart(2, "0");
    return `${day} ${mon} ${yr}, ${String(hr).padStart(2, "0")}:${min} ${ampm}`;
  } catch {
    return "";
  }
}

function formatShortJobDate(ts) {
  if (!ts) return "—";
  try {
    const d = typeof ts.toDate === "function" ? ts.toDate() : new Date(ts);
    const day = String(d.getDate()).padStart(2, "0");
    const months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
    return `${day} ${months[d.getMonth()] || ""}, ${d.getFullYear()}`;
  } catch {
    return "";
  }
}

function renderNxHistoryHeroHtml(kind, isBn) {
  const isDep = kind === "DEPOSIT";
  const title = isDep ? "DEPOSIT HISTORY" : "WITHDRAW HISTORY";
  const sub = isDep
    ? (isBn ? "আপনার ডিপোজিটের সকল রেকর্ড ও স্ট্যাটাস" : "All your deposit records & status")
    : (isBn ? "আপনার টাকা উত্তোলনের সকল রেকর্ড ও স্ট্যাটাস" : "All your withdraw records & status");
  return `
    <div class="nx-hist-hero">
      <div class="nx-hist-hero-icon">${NX_SVG.cashHero}</div>
      <h3 class="nx-hist-hero-title">${title}</h3>
      <p class="nx-hist-hero-sub">${sub}</p>
      <div class="nx-hist-hero-actions">
        <button type="button" class="nx-refresh-btn" data-nx-refresh aria-label="${isBn ? "হিস্টোরি রিফ্রেশ করুন" : "Refresh history"}">
          ${APK_SVG.refresh}
          <span>${isBn ? "রিফ্রেশ" : "Refresh"}</span>
        </button>
      </div>
    </div>
  `;
}

function renderNxHistoryCardHtml(item, kind, idx, isBn) {
  const isDep = kind === "DEPOSIT";
  const rawSt = String(item.status || "PENDING").toUpperCase();
  const stGroup = ["APPROVED", "COMPLETED", "VERIFIED"].includes(rawSt)
    ? "approved"
    : rawSt === "REJECTED"
      ? "rejected"
      : "pending";
  const stLabel = stGroup === "approved"
    ? `${NX_SVG.checkTiny}<span>APPROVED</span>`
    : stGroup === "rejected"
      ? `${NX_SVG.closeTiny}<span>REJECTED</span>`
      : `${NX_SVG.hourglass}<span>PENDING</span>`;
  const mRaw = String(item.method || "BKASH").toUpperCase();
  const methodTitle = mRaw.includes("NAGAD") ? "NAGAD PERSONAL" : mRaw.includes("ROCKET") ? "ROCKET PERSONAL" : "BKASH PERSONAL";
  const numLabel = isDep ? (isBn ? "প্রেরক নম্বর:" : "Sender No:") : (isBn ? "রিসিভার নম্বর:" : "Receiver No:");
  const pillText = isDep
    ? (item.senderNumber ? maskPhoneNumber(item.senderNumber) : (item.transactionId || "—"))
    : maskPhoneNumber(item.accountNumber);
  const amtNum = Number(item.amount || 0).toFixed(2);
  const amtText = isDep ? `+ ৳${amtNum}` : `- ৳${amtNum}`;
  const icoTheme = idx % 3 === 2 ? "pink" : "blue";
  const dateStr = formatEnHistoryDate(item.createdAt || item.updatedAt);
  const feeLine = !isDep
    ? (() => {
        const wf = calcWithdrawFee(item.amount || 0);
        return `<div class="nx-hist-fee-note"><span>${isBn ? "কমিশন ১০%:" : "Fee 10%:"} <strong class="fee">-৳${wf.fee.toLocaleString("en-US")}</strong></span><span>${isBn ? "প্রাপ্য:" : "Net:"} <strong class="net">৳${wf.net.toLocaleString("en-US")}</strong></span></div>`;
      })()
    : (item.transactionId ? `<div class="nx-hist-fee-note"><span>TrxID: <strong>${escapeHtml(item.transactionId)}</strong></span></div>` : "");

  return `
    <article class="nx-hist-card status-${stGroup}">
      <div class="nx-hist-left">
        <div class="nx-hist-icon-box ${icoTheme}">${NX_SVG.bankLine}</div>
        <div class="nx-hist-meta">
          <div class="nx-hist-method">${escapeHtml(methodTitle)}</div>
          <div class="nx-hist-lbl">${numLabel}</div>
          <span class="nx-hist-num-pill">${escapeHtml(pillText)}</span>
          <div class="nx-hist-date">${NX_SVG.calendarSm}<span>${escapeHtml(dateStr)}</span></div>
          ${feeLine}
        </div>
      </div>
      <div class="nx-hist-right">
        <div class="nx-hist-amt ${isDep ? "credit" : "debit"}">${amtText}</div>
        <span class="nx-hist-status-pill ${stGroup}">${stLabel}</span>
      </div>
    </article>
  `;
}

function renderNxPostedJobCardHtml(job, isBn) {
  const allSubs = (state.creatorSubmissions || []).filter((s) => s.jobId === job.id);
  const pendingCnt = allSubs.filter((s) => String(s.status || "").toUpperCase() === "PENDING").length;
  const doneCnt = Number(job.completedSpots || 0);
  const limitCnt = Math.max(1, Number(job.totalSpots || 1));
  const budgetAmt = Number(job.totalBudget || (Number(job.rewardPerSpot || 0) * limitCnt)).toFixed(2);
  const rawSt = String(job.status || "ACTIVE").toUpperCase();
  const stGroup = rawSt === "PENDING" ? "pending" : rawSt === "REJECTED" ? "rejected" : "approved";
  const stText = rawSt === "ACTIVE" || rawSt === "APPROVED" ? "APPROVED" : rawSt === "COMPLETED" ? "COMPLETED" : rawSt;
  const dateStr = formatShortJobDate(job.createdAt || job.updatedAt);

  return `
    <article class="nx-pj-card">
      <h3 class="nx-pj-title">${escapeHtml(job.title)}</h3>
      <div class="nx-pj-meta-row">
        <span class="nx-pj-dot ${stGroup}" aria-hidden="true"></span>
        <span class="nx-pj-status-pill ${stGroup}">${escapeHtml(stText)}</span>
        <span class="nx-pj-date">${NX_SVG.calendarSm}<span>${escapeHtml(dateStr)}</span></span>
      </div>
      <div class="nx-pj-actions">
        <button type="button" class="nx-pj-ico-btn analytics" data-pj-analytics="${escapeHtml(job.id)}" aria-label="${isBn ? "জব রিপোর্ট" : "Job analytics"}" title="${isBn ? "রিপোর্ট" : "Analytics"}">
          ${NX_SVG.trendUp}
        </button>
        <button type="button" class="nx-pj-ico-btn view" data-pj-preview="${escapeHtml(job.id)}" aria-label="${isBn ? "কাজটি দেখুন" : "View job"}" title="${isBn ? "বিস্তারিত" : "Preview"}">
          ${NX_SVG.eye}
        </button>
        <button type="button" class="nx-pj-proofs-btn" data-pj-proofs="${escapeHtml(job.id)}">
          ${NX_SVG.checkCircleOutline}
          <span>PROOFS</span>
          ${pendingCnt > 0 ? `<span class="nx-pj-proofs-badge">${pendingCnt}</span>` : ""}
        </button>
        ${job.creatorRole === "USER" && job.creatorUid === state.user?.uid ? `
          <button type="button" class="nx-pj-ico-btn del" data-delete-own-job="${escapeHtml(job.id)}" aria-label="${isBn ? "কাজ ডিলিট করুন" : "Delete job"}" title="${isBn ? "ডিলিট" : "Delete"}">
            ${NX_SVG.trash}
          </button>` : ""}
      </div>
      <div class="nx-pj-stats-box">
        <div class="nx-pj-stat-col">
          <span>BUDGET</span>
          <strong class="budget">৳${budgetAmt}</strong>
        </div>
        <div class="nx-pj-stat-col">
          <span>LIMIT</span>
          <strong>${limitCnt}</strong>
        </div>
        <div class="nx-pj-stat-col">
          <span>PENDING</span>
          <strong class="pending">${pendingCnt}</strong>
        </div>
        <div class="nx-pj-stat-col">
          <span>DONE</span>
          <strong class="done">${doneCnt}</strong>
        </div>
      </div>
    </article>
  `;
}

function mapAuthError(err) {
  const code = err?.code || "";
  if (code === "auth/operation-not-allowed") {
    return "ইমেইল/পাসওয়ার্ড সাইন-ইন Firebase Console-এ চালু করা নেই। অনুগ্রহ করে Firebase Authentication থেকে Email/Password চালু করুন।";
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
  const chars = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
  const glyphs = [];
  for (let i = 0; i < 6; i++) {
    glyphs.push({
      ch: chars[Math.floor(Math.random() * chars.length)],
      angle: Math.random() * 20 - 10,
      yOff: Math.random() * 0.14 - 0.07
    });
  }
  state.captchaGlyphs = glyphs;
  state.captchaCode = glyphs.map((g) => g.ch).join("");
  return state.captchaCode;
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

function avatarInnerHtml(photoBase64, iconSize = 24) {
  const clean = typeof photoBase64 === "string" ? photoBase64.trim() : "";
  if (clean && clean.length <= 120000 && /^[A-Za-z0-9+/=]+$/.test(clean)) {
    return `<img src="data:image/jpeg;base64,${clean}" alt="Profile" class="nx-avatar-photo" />`;
  }
  return `<svg width="${iconSize}" height="${iconSize}" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 12a4.5 4.5 0 1 0-4.5-4.5A4.5 4.5 0 0 0 12 12zm0 2.2c-4.1 0-7.5 2.1-7.5 4.8V20h15v-1c0-2.7-3.4-4.8-7.5-4.8z"/></svg>`;
}

function compressAvatarToBase64(file) {
  return new Promise((resolve, reject) => {
    if (!file) return resolve(null);
    if (!file.type || !file.type.startsWith("image/")) {
      return reject(new Error("শুধু ছবি (JPG/PNG/WebP) সিলেক্ট করুন।"));
    }
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("ছবি পড়া যায়নি।"));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error("ছবি লোড করা যায়নি।"));
      img.onload = () => {
        const size = 200;
        const canvas = document.createElement("canvas");
        canvas.width = size;
        canvas.height = size;
        const ctx = canvas.getContext("2d");
        const side = Math.min(img.width, img.height);
        const sx = Math.max(0, Math.round((img.width - side) / 2));
        const sy = Math.max(0, Math.round((img.height - side) / 2));
        ctx.drawImage(img, sx, sy, side, side, 0, 0, size, size);
        let q = 0.82;
        const attempt = () => {
          const raw = (canvas.toDataURL("image/jpeg", q).split(",")[1]) || "";
          if (raw.length <= 85000 || q <= 0.34) {
            if (raw.length > 115000) return reject(new Error("ছবি অনেক বড়। ছোট ছবি দিন।"));
            return resolve(raw);
          }
          q -= 0.14;
          attempt();
        };
        attempt();
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}

async function handleProfilePhotoFile(file) {
  const isBn = state.lang !== "en";
  if (!file || !state.user) return;
  try {
    showToast(isBn ? "ছবি আপলোড হচ্ছে..." : "Uploading photo...");
    const b64 = await compressAvatarToBase64(file);
    if (!b64) return;
    await updateDoc(doc(db, "users", state.user.uid), {
      photoBase64: b64,
      updatedAt: serverTimestamp()
    });
    if (state.profile) state.profile.photoBase64 = b64;
    updateApkChromeLabels();
    renderApp();
    showToast(isBn ? "প্রোফাইল ছবি সেট হয়েছে!" : "Profile photo updated!");
  } catch (err) {
    showToast(err?.message || (isBn ? "ছবি আপলোড করা যায়নি।" : "Could not upload photo."), true);
  }
}

function makeRefCode(uid) {
  const cleaned = String(uid || "USER").toUpperCase().replace(/[^A-Z0-9]/g, "");
  const uniquePart = (cleaned.slice(0, 8) + cleaned.slice(-1)).padEnd(9, "X");
  return ("TAMIM" + uniquePart).slice(0, 14);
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
    balance: 10,
    balancePoisha: 0,
    totalIncome: 10,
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
    amount: 10,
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
  state.adminJobSubmissions = [];
  state.adminJobSubmissionsByRole = [];
  state.adminJobSubmissionsByCreator = [];
  state.adminJobSubsError = "";
  state.adminTransactions = [];
  state.adminGmailSubmissions = [];
}

function resetUserScopedState() {
  state.transactions = [];
  state.microJobs = [];
  state.myCreatedJobs = [];
  state.mySubmissions = [];
  state.creatorSubmissions = [];
  state.deposits = [];
  state.withdrawals = [];
  state.paymentProofs = [];
  state.userPackages = [];
  state.referrals = [];
  state.taskSubmissions = [];
  state.userMessages = [];
  state.gmailSubmissions = [];
  state.adClaims = [];
  state.selectedJobForReview = null;
  state.jobDetailId = null;
  state.jobDetailFilter = "ALL";
  state.jobPostMode = "list";
  state.subView = null;
  state.activeTab = "home";
}

function clearSubscriptions() {
  state.unsubscribers.forEach((fn) => {
    try { fn(); } catch {}
  });
  state.unsubscribers = [];
  clearAdminSubscriptions();
  stopAdTimer();
}

function applyLiveThemeColor(rawHex) {
  const hex = /^#[0-9a-fA-F]{6}$/.test(String(rawHex || "").trim())
    ? String(rawHex).trim()
    : "#ec0f65";
  const r = parseInt(hex.slice(1, 3), 16);
  const g = parseInt(hex.slice(3, 5), 16);
  const b = parseInt(hex.slice(5, 7), 16);
  const darkHex = `#${[r, g, b].map((c) => Math.max(0, Math.round(c * 0.78)).toString(16).padStart(2, "0")).join("")}`;
  const softHex = `rgba(${r}, ${g}, ${b}, 0.12)`;
  const glowHex = `rgba(${r}, ${g}, ${b}, 0.28)`;
  const root = document.documentElement;
  root.style.setProperty("--brand-primary", hex);
  root.style.setProperty("--brand-primary-dark", darkHex);
  root.style.setProperty("--brand-primary-soft", softHex);
  root.style.setProperty("--brand-primary-glow", glowHex);
  const metaTheme = document.querySelector('meta[name="theme-color"]');
  if (metaTheme) metaTheme.setAttribute("content", hex);
}

function applyWebPublicUi() {
  const wp = { ...state.appConfig, ...state.webPublic };
  applyLiveThemeColor(wp.themePrimaryColor);
  const liveSiteUrl = String(wp.websiteUrl || "").trim();
  if (/^https?:\/\/.+/i.test(liveSiteUrl)) {
    const canon = document.querySelector('link[rel="canonical"]');
    if (canon) canon.setAttribute("href", liveSiteUrl);
    const ogUrl = document.querySelector('meta[property="og:url"]');
    if (ogUrl) ogUrl.setAttribute("content", liveSiteUrl);
  }

  const badge = document.getElementById("hero-eyebrow");
  const title = document.getElementById("hero-title");
  const sub = document.getElementById("hero-subtitle");
  const tickerBar = document.getElementById("live-ticker-bar");
  const tickerText = document.getElementById("live-ticker-text");
  const verBadge = document.getElementById("footer-version-badge");
  const maintOverlay = document.getElementById("maintenance-overlay");
  const maintMsg = document.getElementById("maintenance-message-text");
  const maintTg = document.getElementById("maintenance-telegram-link");

  const shell = document.getElementById("landing-view");
  const curAuthMode = shell?.getAttribute("data-auth-mode") || "login";
  if (curAuthMode === "register") {
    if (badge && wp.webHeroBadge) badge.textContent = wp.webHeroBadge;
    if (title && wp.webHeroTitle) title.textContent = wp.webHeroTitle;
    if (sub && wp.webHeroSubtitle) sub.textContent = wp.webHeroSubtitle;
  }
  if (verBadge && wp.webVersion) verBadge.textContent = wp.webVersion;

  const ticker = String(wp.webTickerMessage || wp.tickerText || "").trim();
  const tickerTextDup = document.getElementById("live-ticker-text-dup");
  if (tickerBar && tickerText) {
    if (ticker) {
      const cleanTicker = ticker.replace(/\s+/g, " ");
      tickerText.textContent = cleanTicker;
      if (tickerTextDup) tickerTextDup.textContent = cleanTicker;
      tickerBar.classList.remove("hidden");
    } else {
      tickerBar.classList.add("hidden");
    }
  }

  const tgUrl = safeUrl(wp.telegramUrl || cfg.telegramUrl || "https://t.me/nicexmoney");
  const waUrl = safeUrl(wp.whatsappUrl || `https://wa.me/88${String(wp.helplineNumber || "01954421577").replace(/\D/g, "")}`);
  const ytUrl = safeUrl(wp.youtubeUrl || "https://www.youtube.com/");
  const ftg = document.getElementById("footer-tg-link");
  const fwa = document.getElementById("footer-wa-link");
  const fyt = document.getElementById("footer-yt-link");
  if (ftg) ftg.href = tgUrl;
  if (fwa && waUrl) fwa.href = waUrl;
  if (fyt) fyt.href = ytUrl;

  if (maintTg) maintTg.href = tgUrl;
  if (maintMsg && wp.maintenanceMessage) maintMsg.textContent = wp.maintenanceMessage;
  if (maintOverlay) {
    const showMaint = wp.maintenanceMode === true && !state.isAdmin;
    maintOverlay.classList.toggle("hidden", !showMaint);
  }

  const adminBtn = document.getElementById("top-admin-btn");
  if (adminBtn) adminBtn.classList.toggle("hidden", !state.isAdmin);
  const drawerAdminBtn = document.getElementById("drawer-admin-btn");
  if (drawerAdminBtn) drawerAdminBtn.classList.toggle("hidden", !state.isAdmin);
}

let __renderRaf = null;
function scheduleRender() {
  if (__renderRaf !== null) return;
  __renderRaf = requestAnimationFrame(() => {
    __renderRaf = null;
    renderApp();
  });
}

function subscribeAdminData() {
  if (state.adminUnsubscribers.length > 0) return;
  clearAdminSubscriptions();
  const sortDesc = (arr) =>
    arr.sort((a, b) => {
      const ta = a.createdAt?.toMillis ? a.createdAt.toMillis() : 0;
      const tb = b.createdAt?.toMillis ? b.createdAt.toMillis() : 0;
      return tb - ta;
    });
  const add = (u) => state.adminUnsubscribers.push(u);

  // Bounded latest-first listeners so Admin Panel stays fast even with 25,000+ users
  add(onSnapshot(query(collection(db, "users"), orderBy("createdAt", "desc"), limit(250)), (snap) => {
    state.adminUsers = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.subView === "admin") scheduleRender();
  }, () => {}));
  add(onSnapshot(query(collection(db, "deposits"), orderBy("createdAt", "desc"), limit(200)), (snap) => {
    state.adminDeposits = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.subView === "admin") scheduleRender();
  }, () => {}));
  add(onSnapshot(query(collection(db, "withdrawals"), orderBy("createdAt", "desc"), limit(200)), (snap) => {
    state.adminWithdrawals = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    syncCompletedWithdrawalsToPaymentProofs();
    if (state.subView === "admin" || state.subView === "payment_proof") scheduleRender();
  }, () => {}));
  add(onSnapshot(query(collection(db, "micro_jobs"), orderBy("createdAt", "desc"), limit(200)), (snap) => {
    state.adminJobs = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.subView === "admin") scheduleRender();
  }, () => {}));
  add(onSnapshot(query(collection(db, "transactions"), orderBy("createdAt", "desc"), limit(250)), (snap) => {
    state.adminTransactions = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.subView === "admin") scheduleRender();
  }, () => {}));
  add(onSnapshot(query(collection(db, "gmail_submissions"), orderBy("createdAt", "desc"), limit(200)), (snap) => {
    state.adminGmailSubmissions = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.subView === "admin") scheduleRender();
  }, () => {}));
  const mergeAdminJobSubs = () => {
    const map = new Map();
    for (const arr of [state.adminJobSubmissionsByRole, state.adminJobSubmissionsByCreator, state.creatorSubmissions]) {
      if (!Array.isArray(arr)) continue;
      for (const s of arr) {
        if (s && s.id) map.set(s.id, s);
      }
    }
    const tsMs = (x) => x?.toMillis ? x.toMillis() : 0;
    state.adminJobSubmissions = Array.from(map.values()).sort((a, b) =>
      (tsMs(b.createdAt) || tsMs(b.updatedAt)) - (tsMs(a.createdAt) || tsMs(a.updatedAt))
    );
    if (state.subView === "admin") scheduleRender();
  };
  const onJobSubErr = (label) => (err) => {
    console.error("[admin_job_subs_error]", label, err?.code || "", err?.message || err);
    state.adminJobSubsError = err?.message || err?.code || "প্রুফ লোড করা যায়নি।";
    if (state.subView === "admin") scheduleRender();
  };
  add(onSnapshot(query(collection(db, "micro_job_submissions"), where("jobCreatorRole", "==", "ADMIN"), limit(500)), (snap) => {
    state.adminJobSubmissionsByRole = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    state.adminJobSubsError = "";
    mergeAdminJobSubs();
  }, onJobSubErr("role_ADMIN")));
  if (state.user?.uid) {
    add(onSnapshot(query(collection(db, "micro_job_submissions"), where("jobCreatorUid", "==", state.user.uid), limit(500)), (snap) => {
      state.adminJobSubmissionsByCreator = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      mergeAdminJobSubs();
    }, onJobSubErr("creator_uid")));
  }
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
  if (isAdm && state.subView === "admin") subscribeAdminData();
  else if (!isAdm) clearAdminSubscriptions();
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
      scheduleRender();
    }
  }, (err) => {
    console.warn("Profile listener error:", err?.code || err?.message);
  }));

  add(onSnapshot(doc(db, "app_config", "settings"), (snap) => {
    if (snap.exists()) {
      state.appConfig = { ...state.appConfig, ...snap.data() };
      scheduleRender();
    }
  }, () => {}));

  add(onSnapshot(query(collection(db, "transactions"), where("userId", "==", uid), limit(150)), (snap) => {
    state.transactions = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "spin_plays"), orderBy("createdAt", "desc"), limit(40)), (snap) => {
    state.spinPlays = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() }))).slice(0, 40);
    if (state.subView === "spin" && !state.isSpinning) scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "scratch_plays"), orderBy("createdAt", "desc"), limit(40)), (snap) => {
    state.scratchPlays = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() }))).slice(0, 40);
    if (state.subView === "scratch_card" && !state.isScratching) scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "micro_jobs"), where("status", "==", "ACTIVE"), limit(150)), (snap) => {
    state.microJobs = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "micro_jobs"), where("creatorUid", "==", uid), limit(100)), (snap) => {
    state.myCreatedJobs = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "micro_job_submissions"), where("workerUid", "==", uid), limit(150)), (snap) => {
    state.mySubmissions = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "micro_job_submissions"), where("jobCreatorUid", "==", uid), limit(300)), (snap) => {
    state.creatorSubmissions = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.isAdmin && state.adminUnsubscribers.length) {
      const map = new Map();
      for (const arr of [state.adminJobSubmissionsByRole, state.adminJobSubmissionsByCreator, state.creatorSubmissions]) {
        if (!Array.isArray(arr)) continue;
        for (const s of arr) { if (s && s.id) map.set(s.id, s); }
      }
      state.adminJobSubmissions = sortDesc(Array.from(map.values()));
    }
    scheduleRender();
  }, (err) => {
    console.warn("Creator job submissions listener error:", err?.code || err?.message);
  }));

  add(onSnapshot(query(collection(db, "sponsored_ads"), orderBy("sortOrder", "asc"), limit(80)), (snap) => {
    state.sponsoredAds = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => (a.sortOrder ?? 999) - (b.sortOrder ?? 999));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "ad_watch_claims"), where("userId", "==", uid), limit(200)), (snap) => {
    state.adClaims = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "deposits"), where("userId", "==", uid), limit(80)), (snap) => {
    state.deposits = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "withdrawals"), where("userId", "==", uid), limit(80)), (snap) => {
    state.withdrawals = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "payment_proofs"), orderBy("paidAt", "desc"), limit(500)), (snap) => {
    state.paymentProofs = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => {
        const ta = a.paidAt?.toMillis ? a.paidAt.toMillis() : 0;
        const tb = b.paidAt?.toMillis ? b.paidAt.toMillis() : 0;
        return tb - ta;
      });
    if (state.isAdmin && (state.adminWithdrawals || []).length) syncCompletedWithdrawalsToPaymentProofs();
    if (state.subView === "payment_proof") scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "packages"), limit(50)), (snap) => {
    state.packages = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .filter((p) => p.active !== false)
      .sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "user_packages"), where("userId", "==", uid), limit(60)), (snap) => {
    state.userPackages = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "notices"), limit(40)), (snap) => {
    state.notices = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .filter((n) => n.active !== false)
      .sort((a, b) => (b.priority ?? 0) - (a.priority ?? 0));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "home_banners"), limit(20)), (snap) => {
    state.homeBanners = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .filter((b) => b.active !== false)
      .sort((a, b) => (a.sortOrder ?? 99) - (b.sortOrder ?? 99));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "referrals"), where("referrerUid", "==", uid), limit(250)), (snap) => {
    state.referrals = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "task_submissions"), where("userId", "==", uid), limit(100)), (snap) => {
    state.taskSubmissions = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "user_messages"), where("userId", "==", uid), limit(50)), (snap) => {
    state.userMessages = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    updateApkChromeLabels();
    scheduleRender();
  }, () => {}));

  add(onSnapshot(query(collection(db, "gmail_submissions"), where("userId", "==", uid), limit(120)), (snap) => {
    state.gmailSubmissions = sortDesc(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
    if (state.subView === "gmail_sell" || state.subView === "gmail_history") scheduleRender();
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

function openApkNoticeModal(forceShow = false) {
  if (!forceShow && state.telegramShown) return;
  state.telegramShown = true;
  const isBn = state.lang !== "en";
  const wp = { ...state.appConfig, ...state.webPublic };
  const tgUrl = safeUrl(wp.telegramUrl || cfg.telegramUrl || "https://t.me/nicexmoney");
  const rawPhone = String(wp.helplineNumber || cfg.helplineNumber || "01954421577").replace(/\D/g, "");
  const waUrl = wp.whatsappUrl
    ? safeUrl(wp.whatsappUrl)
    : `https://wa.me/${rawPhone.startsWith("88") ? rawPhone : `88${rawPhone || "01954421577"}`}`;
  const ytUrl = safeUrl(wp.youtubeUrl || "https://www.youtube.com/");
  const pTitle = wp.popupTitle || (isBn ? "জরুরী নোটিশ!" : "Important Notice!");
  const pMsg = wp.popupMessage || (isBn
    ? "আমাদের ওয়েবসাইটে কাজ করতে চাইলে এবং সকল পেমেন্ট আপডেট সবার আগে পেতে অবশ্যই আমাদের গ্রুপ ও চ্যানেলে যুক্ত হন।"
    : "To work on our website and get all payment updates first, please join our group and channel.");
  const pBtn = isBn ? "টেলিগ্রামে যুক্ত হন" : "Join Telegram";

  modalRoot.innerHTML = `
    <div class="modal-card nx-entry-modal" role="dialog" aria-modal="true" aria-label="${escapeHtml(pTitle)}">
      <div class="nx-entry-grid-bg" aria-hidden="true"></div>
      <div class="nx-entry-inner">
        <div class="nx-entry-top">
          <div class="nx-entry-brand" aria-label="nice X money">
            <span class="nx-entry-brand-dark">nice</span><span class="nx-entry-brand-x">X</span><span class="nx-entry-brand-dark">money</span>
          </div>
          <button type="button" class="nx-entry-close" data-close-modal aria-label="${isBn ? "বন্ধ করুন" : "Close"}">✕</button>
        </div>

        <div class="nx-entry-banner-wrap">
          <img src="assets/notice-update-banner.jpg" alt="${isBn ? "আমাদের সাইটে নতুন আপডেট করা হয়েছে" : "New site update notice"}" class="nx-entry-banner-img" />
          <div class="nx-entry-banner-brand" aria-hidden="true">
            <span>nice</span><span class="x">X</span><span>money</span>
          </div>
        </div>

        <h3 class="nx-entry-title">${escapeHtml(pTitle)}</h3>
        <p class="nx-entry-msg">${escapeHtml(pMsg)}</p>

        <a href="${escapeHtml(tgUrl)}" target="_blank" rel="noopener" class="nx-entry-tg-btn" data-close-modal>
          <span class="nx-entry-tg-ico" aria-hidden="true">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M9.78 18.65l.28-4.23 7.68-6.92c.34-.31-.07-.46-.52-.19L7.74 13.3 3.64 12c-.88-.25-.89-.86.2-1.3l15.97-6.16c.73-.33 1.43.18 1.15 1.3l-2.72 12.81c-.19.91-.74 1.13-1.5.71L12.6 16.3l-1.99 1.93c-.23.23-.42.42-.83.42z"/></svg>
          </span>
          <span class="nx-entry-tg-text">${escapeHtml(pBtn)}</span>
        </a>

        <div class="nx-entry-socials">
          <a href="${escapeHtml(waUrl)}" target="_blank" rel="noopener" class="nx-entry-soc-btn" aria-label="WhatsApp">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M12.04 2a9.94 9.94 0 0 0-8.46 15.16L2 22l4.98-1.3A9.94 9.94 0 1 0 12.04 2zm0 18.14a8.2 8.2 0 0 1-4.18-1.15l-.3-.18-3.09.8.82-3.01-.2-.31a8.2 8.2 0 1 1 6.95 3.85zm4.5-6.13c-.25-.13-1.46-.72-1.69-.8-.22-.08-.39-.13-.55.12-.17.25-.64.8-.79.96-.14.17-.29.19-.54.06a6.77 6.77 0 0 1-1.99-1.23 7.5 7.5 0 0 1-1.38-1.72c-.14-.25-.02-.38.11-.5.11-.11.25-.29.37-.43.13-.15.17-.25.25-.42.08-.16.04-.31-.02-.43-.06-.13-.55-1.33-.76-1.82-.2-.48-.4-.41-.55-.42h-.47c-.16 0-.42.06-.64.31-.22.25-.85.83-.85 2.02s.87 2.34.99 2.5c.12.16 1.71 2.61 4.14 3.66.58.25 1.03.4 1.38.51.58.18 1.11.16 1.53.1.47-.07 1.46-.6 1.66-1.18.21-.58.21-1.07.15-1.18-.06-.1-.22-.16-.47-.29z"/></svg>
          </a>
          <a href="${escapeHtml(ytUrl)}" target="_blank" rel="noopener" class="nx-entry-soc-btn" aria-label="YouTube">
            <svg width="26" height="26" viewBox="0 0 24 24" fill="currentColor"><path d="M21.58 7.19a2.75 2.75 0 0 0-1.94-1.95C17.93 4.8 12 4.8 12 4.8s-5.93 0-7.64.44A2.75 2.75 0 0 0 2.42 7.19C2 8.9 2 12 2 12s0 3.1.42 4.81a2.75 2.75 0 0 0 1.94 1.95c1.71.44 7.64.44 7.64.44s5.93 0 7.64-.44a2.75 2.75 0 0 0 1.94-1.95C22 15.1 22 12 22 12s0-3.1-.42-4.81zM10 15.1V8.9l5.2 3.1-5.2 3.1z"/></svg>
          </a>
        </div>
      </div>
    </div>`;
  modalRoot.classList.remove("hidden");
  modalRoot.onclick = (e) => { if (e.target === modalRoot) closeModal(); };
  modalRoot.querySelectorAll("[data-close-modal]").forEach((btn) => btn.addEventListener("click", closeModal));
}

function showTelegramPopupOnce() {
  openApkNoticeModal(false);
}

function showHelplineModal() {
  const isBn = state.lang !== "en";
  const wp = { ...state.appConfig, ...state.webPublic };
  const tgUrl = safeUrl(wp.telegramUrl || cfg.telegramUrl || "https://t.me/nicexmoney");
  const imoNum = wp.helplineNumber || cfg.helplineNumber || "01954421577";
  const supportEmail = "samimco520@gmail.com";
  modalRoot.innerHTML = `
    <div class="modal-card apk-notice-modal" style="max-width:390px !important;">
      <div class="apk-helpline-head">
        <img src="assets/logo.png" alt="nice X money" class="apk-topbar-logo" style="width:52px;height:52px;" />
        <div style="flex:1;min-width:0;">
          <strong style="display:block;font-size:1.15rem;">${isBn ? "অফিসিয়াল হেল্প লাইন" : "Official Helpline"}</strong>
          <small style="color:#E0F2FE;font-size:0.8rem;">${isBn ? "২৪/৭ সাপোর্ট ও সমাধান" : "24/7 Support & Help"}</small>
        </div>
        <button type="button" class="apk-notice-close" style="position:static;" data-close-modal>✕</button>
      </div>
      <div style="padding:16px;">
        <p style="font-size:0.82rem;color:#475569;margin-bottom:12px;">
          ${isBn ? "ডিপোজিট, উত্তোলন, মাই জবস বা যেকোনো সাহায্যের জন্য নিচের মাধ্যমে যোগাযোগ করুন:" : "Contact us via any official channel below for deposits, withdrawals, or help:"}
        </p>
        <a href="${escapeHtml(tgUrl)}" target="_blank" rel="noopener" class="apk-helpline-row tg">
          <span class="apk-tile-icon-sq apk-bg-telegram" style="width:38px;height:38px;">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M2.01 21L23 12 2.01 3 2 10l15 2-15 2z"/></svg>
          </span>
          <div style="min-width:0;flex:1;">
            <strong style="display:block;font-size:0.88rem;color:#1E293B;">${isBn ? "টেলিগ্রাম সাপোর্ট" : "Telegram Support"}</strong>
            <small style="color:#0088CC;display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${escapeHtml(tgUrl)}</small>
          </div>
          <span style="color:#0088CC;font-weight:800;">↗</span>
        </a>
        <button type="button" id="copy-imo-btn" class="apk-helpline-row imo">
          <span class="apk-tile-icon-sq apk-bg-green" style="width:38px;height:38px;">
            <svg width="19" height="19" viewBox="0 0 24 24" fill="currentColor"><path d="M12 1a9 9 0 0 0-9 9v7c0 1.66 1.34 3 3 3h3v-8H5v-2a7 7 0 0 1 14 0v2h-4v8h3c1.66 0 3-1.34 3-3v-7a9 9 0 0 0-9-9z"/></svg>
          </span>
          <div style="min-width:0;flex:1;">
            <strong style="display:block;font-size:0.88rem;color:#1E293B;">${isBn ? "imo হেল্প লাইন" : "imo Helpline"}</strong>
            <small style="color:#16A34A;font-weight:700;">${escapeHtml(imoNum)} (${isBn ? "কপি করতে ট্যাপ করুন" : "Tap to copy"})</small>
          </div>
          <span style="background:#16A34A;color:#fff;font-size:0.7rem;font-weight:800;padding:5px 9px;border-radius:9px;">imo</span>
        </button>
        <a href="mailto:${supportEmail}" class="apk-helpline-row mail">
          <div style="min-width:0;flex:1;">
            <strong style="display:block;font-size:0.88rem;color:#1E293B;">${isBn ? "সাপোর্ট ইমেইল" : "Support Email"}</strong>
            <small style="color:#7C3AED;">${supportEmail}</small>
          </div>
          <span style="color:#7C3AED;font-weight:800;">↗</span>
        </a>
        <div style="background:#FEF3C7;color:#1E293B;border-radius:10px;padding:8px 10px;font-size:0.78rem;font-weight:700;margin-bottom:12px;">
          ${isBn ? "সাপোর্ট সময়: সকাল ৯টা – রাত ১২টা (প্রতিদিন)" : "Support hours: 9 AM – 12 AM (Daily)"}
        </div>
        <button type="button" class="apk-ref-copy-btn" style="margin-top:0;" data-close-modal>${isBn ? "ঠিক আছে" : "OK"}</button>
      </div>
    </div>`;
  modalRoot.classList.remove("hidden");
  modalRoot.onclick = (e) => { if (e.target === modalRoot) closeModal(); };
  modalRoot.querySelectorAll("[data-close-modal]").forEach((btn) => btn.addEventListener("click", closeModal));
  modalRoot.querySelector("#copy-imo-btn")?.addEventListener("click", () => {
    navigator.clipboard?.writeText(imoNum).catch(() => {});
    showToast(isBn ? "imo নম্বর কপি হয়েছে!" : "imo number copied!");
  });
}

function showCheckInModal() {
  const isBn = state.lang !== "en";
  const readyPkgs = state.userPackages.filter((up) => {
    const lastMs = up.lastCollectedAt?.toDate ? up.lastCollectedAt.toDate().getTime() : 0;
    return up.status === "ACTIVE" && Number(up.collectedDays || 0) < Number(up.durationDays || 1) && (!lastMs || Date.now() >= lastMs + 86400000);
  });
  const activeCount = state.userPackages.filter((u) => u.status === "ACTIVE").length;
  const solvedToday = state.profile?.captchaLastDate === todayDateStr() ? Number(state.profile?.captchaDailyCount || 0) : 0;
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.15rem;font-weight:800;">${isBn ? "ডেইলি চেকিং ও কালেক্ট" : "Daily Check-In & Collect"}</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <p style="font-size:0.86rem;color:#475569;margin-bottom:12px;">
      ${isBn ? "প্রতিদিন আপনার সক্রিয় প্যাকেজ থেকে কালেক্ট করুন এবং ক্যাপচা/অ্যাড দেখে আয় বাড়ান।" : "Collect daily from active packages and boost income with ads & captcha."}
    </p>
    <div class="apk-pastel-strip" style="margin-bottom:14px;">
      <div class="apk-pastel-tile mint"><strong>${readyPkgs.length}</strong><span>${isBn ? "কালেক্ট রেডি" : "Ready"}</span></div>
      <div class="apk-pastel-tile blue"><strong>${activeCount}</strong><span>${isBn ? "সক্রিয় প্রোডাক্ট" : "Active"}</span></div>
      <div class="apk-pastel-tile pink"><strong>${solvedToday}</strong><span>${isBn ? "আজকের ক্যাপচা" : "Captcha"}</span></div>
    </div>
    <button type="button" class="apk-collect-btn" style="width:100%;margin-bottom:8px;" id="checkin-go-products">
      ${isBn ? "আমার প্রোডাক্ট ও কালেক্ট দেখুন" : "Open My Products & Collect"}
    </button>
    <button type="button" class="apk-work-proof-btn" style="width:100%;" id="checkin-go-captcha">
      ${isBn ? "ক্যাপচা টাইপিং বোনাস নিন" : "Open Captcha Bonus"}
    </button>
  `, (root) => {
    root.querySelector("#checkin-go-products")?.addEventListener("click", () => { closeModal(); goTab("my_products"); });
    root.querySelector("#checkin-go-captcha")?.addEventListener("click", () => { closeModal(); openSubView("captcha"); });
  });
}

function showInboxModal() {
  const isBn = state.lang !== "en";
  const rows = state.userMessages.length
    ? state.userMessages.map((m) => `
      <div style="border:1px solid ${m.read ? "#E2E8F0" : "#9333EA"};background:${m.read ? "#F8FAFC" : "#F5F3FF"};border-radius:12px;padding:10px;margin-bottom:8px;">
        <div style="display:flex;justify-content:space-between;gap:8px;align-items:center;">
          <strong style="font-size:0.88rem;color:#1E293B;">${escapeHtml(m.title)}</strong>
          ${!m.read ? `<button type="button" class="btn-sm btn-green-pill" data-read-msg="${escapeHtml(m.id)}">${isBn ? "পড়া হয়েছে" : "Read"}</button>` : `<span class="nx-tx-check-circle" aria-label="Read" style="width:22px;height:22px;">${CHECK_SVG}</span>`}
        </div>
        <p style="font-size:0.8rem;color:#475569;margin-top:4px;">${escapeHtml(m.body)}</p>
        <small style="color:#94A3B8;">${escapeHtml(formatTimestamp(m.createdAt))}</small>
      </div>
    `).join("")
    : `<div class="empty-state">${isBn ? "কোনো মেসেজ নেই।" : "No messages yet."}</div>`;
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.1rem;font-weight:800;">${isBn ? "অ্যাডমিন ইনবক্স" : "Admin Inbox"}</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <div style="max-height:55vh;overflow:auto;">${rows}</div>
  `, (root) => {
    root.querySelectorAll("[data-read-msg]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        try {
          await updateDoc(doc(db, "user_messages", btn.dataset.readMsg), { read: true, updatedAt: serverTimestamp() });
          showToast(isBn ? "মেসেজ পড়া হয়েছে!" : "Marked as read!");
        } catch (err) {
          showToast(err?.message || "Error", true);
        }
      });
    });
  });
}

function showTaskProofModal(up) {
  const isBn = state.lang !== "en";
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.1rem;font-weight:800;">${isBn ? "কাজ জমা দিন" : "Submit Work Proof"}</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <p style="font-size:0.82rem;color:#475569;margin-bottom:8px;"><strong>${escapeHtml(up.packageNameBn || up.packageNameEn)}</strong> • ${isBn ? "রিওয়ার্ড:" : "Reward:"} ৳${Number(up.rewardPerTask || 10)}</p>
    <label class="form-label">${isBn ? "কাজের শিরোনাম" : "Task Title"}</label>
    <input type="text" id="tp-title" class="plain-input" value="${escapeHtml(isBn ? "দৈনিক প্যাকেজ কাজ সম্পন্ন" : "Daily package work completed")}" />
    <label class="form-label">${isBn ? "কাজের বিবরণ / প্রুফ" : "Work Details / Proof"}</label>
    <textarea id="tp-proof" class="plain-textarea" placeholder="${isBn ? "কাজের লিংক বা বিবরণ লিখুন..." : "Enter proof link or details..."}"></textarea>
    <button type="button" id="tp-submit-btn" class="apk-collect-btn" style="width:100%;margin-top:12px;">${isBn ? "সাবমিট করুন" : "Submit Proof"}</button>
  `, (root) => {
    root.querySelector("#tp-submit-btn")?.addEventListener("click", async (e) => {
      const title = root.querySelector("#tp-title").value.trim();
      const proof = root.querySelector("#tp-proof").value.trim();
      if (title.length < 2 || proof.length < 5) return showToast(isBn ? "সঠিক শিরোনাম ও কমপক্ষে ৫ অক্ষরের প্রুফ লিখুন।" : "Enter title and at least 5 chars of proof.", true);
      e.currentTarget.disabled = true;
      try {
        const subId = makeId("tsub");
        await setDoc(doc(db, "task_submissions", subId), {
          userId: state.user.uid,
          userName: String(state.profile.name || "User").slice(0, 80),
          userPackageId: up.id,
          packageId: up.packageId || "",
          packageName: String(up.packageNameBn || up.packageNameEn || "Package").slice(0, 100),
          taskTitle: title.slice(0, 120),
          workProof: proof.slice(0, 600),
          rewardAmount: Math.max(1, Math.round(Number(up.rewardPerTask || 10))),
          status: "PENDING",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        closeModal();
        showToast(isBn ? "কাজ যাচাইয়ের জন্য জমা হয়েছে!" : "Work submitted for verification!");
      } catch (err) {
        showToast(err?.message || "Submit failed", true);
        e.currentTarget.disabled = false;
      }
    });
  });
}

async function hashPinHex(pin) {
  const bytes = new TextEncoder().encode(pin);
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(digest)).map((b) => b.toString(16).padStart(2, "0")).join("");
}

function showBankSetupModal() {
  const isBn = state.lang !== "en";
  const p = state.profile;
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.12rem;font-weight:800;">${isBn ? "ব্যাংক ও প্রোফাইল সেটআপ" : "Bank & Profile Setup"}</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <label class="form-label">${isBn ? "পূর্ণ নাম" : "Full Name"}</label>
    <input type="text" id="bs-name" class="plain-input" value="${escapeHtml(p.name || "")}" />
    <label class="form-label">${isBn ? "মোবাইল নম্বর" : "Mobile Number"}</label>
    <input type="tel" id="bs-phone" class="plain-input" value="${escapeHtml(p.phone || "")}" />
    <label class="form-label">${isBn ? "নতুন ওয়ালেট PIN (ঐচ্ছিক, ৪-৬ সংখ্যা)" : "New Wallet PIN (optional, 4-6 digits)"}</label>
    <input type="password" id="bs-pin" class="plain-input" maxlength="6" placeholder="••••" />
    <button type="button" id="bs-save-btn" class="apk-ref-copy-btn" style="margin-top:12px;">${isBn ? "পরিবর্তন সেভ করুন" : "Save Changes"}</button>
  `, (root) => {
    root.querySelector("#bs-save-btn")?.addEventListener("click", async (e) => {
      const name = root.querySelector("#bs-name").value.trim();
      const phone = root.querySelector("#bs-phone").value.trim();
      const pin = root.querySelector("#bs-pin").value.trim();
      if (!name) return showToast(isBn ? "নাম খালি রাখা যাবে না।" : "Name required.", true);
      if (pin && !/^[0-9]{4,6}$/.test(pin)) return showToast(isBn ? "PIN ৪ থেকে ৬ সংখ্যার হতে হবে।" : "PIN must be 4-6 digits.", true);
      e.currentTarget.disabled = true;
      try {
        const upd = { name: name.slice(0, 80), phone: phone.slice(0, 20), phoneVerified: phone.length >= 6, updatedAt: serverTimestamp() };
        if (/^[0-9]{4,6}$/.test(pin)) upd.pinHash = await hashPinHex(pin);
        await updateDoc(doc(db, "users", state.user.uid), upd);
        closeModal();
        showToast(isBn ? "প্রোফাইল ও সেটআপ আপডেট হয়েছে!" : "Profile updated!");
      } catch (err) {
        showToast(err?.message || "Update failed", true);
        e.currentTarget.disabled = false;
      }
    });
  });
}

function showAboutModal() {
  const isBn = state.lang !== "en";
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.12rem;font-weight:800;">ℹ ${isBn ? "আমাদের সম্পর্কে" : "About nice X money"}</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <div style="text-align:center;margin-bottom:10px;">
      <img src="assets/logo.png" alt="nice X money" style="width:64px;height:64px;border-radius:16px;margin:0 auto 8px;object-fit:cover;" />
      <strong style="font-size:1.15rem;display:block;">nice X money</strong>
      <small style="color:#64748B;">${isBn ? "ডোমেইন:" : "Domain:"} ${escapeHtml(String(state.webPublic?.websiteUrl || state.appConfig?.websiteUrl || cfg.publicUrl || "https://nicexmoney.netlify.app/").trim())}</small>
    </div>
    <p style="font-size:0.86rem;color:#475569;line-height:1.6;">
      ${isBn
        ? "nice X money হলো একটি অনলাইন আর্নিং প্ল্যাটফর্ম যেখানে মাইক্রো জব, সরাসরি টাকায় অ্যাড দেখা, ক্যাপচা টাইপিং, দৈনিক প্রোডাক্ট কালেক্ট, মোবাইল রিচার্জ এবং রেফার কমিশনের মাধ্যমে আয় করা যায়।"
        : "nice X money is an online earning platform offering micro jobs, direct-BDT ad watching, captcha typing, daily package collects, mobile recharge, and referral commissions."}
    </p>
    <button type="button" class="apk-ref-copy-btn" data-close-modal>${isBn ? "ঠিক আছে" : "OK"}</button>
  `);
}

// ---------- Navigation Helpers ----------
function goTab(tab) {
  if (state.adTimer.opened && !state.adTimer.ready && tab !== "ads") {
    cancelAdWatchEarly(state.adTimer.duration || 30);
  }
  if (state.adminUnsubscribers.length) clearAdminSubscriptions();
  state.activeTab = tab;
  state.subView = null;
  state.selectedJob = null;
  state.selectedJobForReview = null;
  if (tab !== "ads") {
    state.selectedAd = null;
    stopAdTimer();
  }
  const highlight = ["ads", "products", "my_products"].includes(tab) ? "home" : tab;
  document.querySelectorAll(".bottom-nav .nav-item").forEach((b) => {
    b.classList.toggle("active", b.dataset.tab === highlight);
  });
  renderApp();
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function openSubView(name) {
  if (name !== "ad_detail" && state.adTimer.opened && !state.adTimer.ready) {
    cancelAdWatchEarly(state.adTimer.duration || 30);
  }
  if ((name === "admin" || name === "payment_proof") && state.isAdmin) subscribeAdminData();
  else if (name !== "admin" && name !== "payment_proof" && state.adminUnsubscribers.length) clearAdminSubscriptions();
  state.subView = name;
  if (name === "captcha" && !state.captchaCode) generateCaptcha();
  const highlight = name === "daily_quiz"
    ? "bonus"
    : (["deposit", "withdraw", "category_history"].includes(name) ? "profile" : "home");
  document.querySelectorAll(".bottom-nav .nav-item").forEach((b) => {
    b.classList.toggle("active", b.dataset.tab === highlight);
  });
  renderApp();
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function openHistoryCategory(cat) {
  state.historyCategory = cat;
  openSubView("category_history");
}

// ---------- Renderers ----------
function renderApp() {
  const container = document.getElementById("app-content");
  if (!container || !state.user) return;
  updateApkChromeLabels();
  if (!state.profile) {
    container.innerHTML = `<div class="empty-state">প্রোফাইল লোড হচ্ছে...</div>`;
    return;
  }

  let html = "";
  if (state.subView === "admin" && state.isAdmin) {
    html = renderAdminView(state, { escapeHtml, statusPillHtml, formatPoishaAsBdt, formatWalletBdt, safeDataImage, formatTimestamp });
    container.innerHTML = html;
    bindAdminEvents(container, { db, state, showToast, renderApp, goTab, openSubView, makeId, safeUrl, escapeHtml, openModal, closeModal, safeDataImage, formatTimestamp, maskPayoutName, formatProofMethod });
    return;
  }
  const wp = { ...state.appConfig, ...state.webPublic };
  if (state.subView === "captcha") html = wp.enableCaptcha === false && !state.isAdmin ? renderSocialOfflineView() : renderCaptchaView();
  else if (state.subView === "spin") html = wp.enableSpin === false && !state.isAdmin ? renderSocialOfflineView() : renderSpinView();
  else if (state.subView === "scratch_card") html = wp.enableDailyGift === false && !state.isAdmin ? renderSocialOfflineView() : renderScratchCardView();
  else if (state.subView === "gmail_sell") html = wp.enableGmailSell === false && !state.isAdmin ? renderSocialOfflineView() : renderGmailSellView();
  else if (state.subView === "gmail_history") html = renderGmailHistoryView();
  else if (state.subView === "social_offline") html = renderSocialOfflineView();
  else if (state.subView === "deposit") html = wp.enableDeposit === false && !state.isAdmin ? renderSocialOfflineView() : renderDepositView();
  else if (state.subView === "withdraw") html = wp.enableWithdraw === false && !state.isAdmin ? renderSocialOfflineView() : renderWithdrawView();
  else if (state.subView === "recharge") html = wp.enableRecharge === false && !state.isAdmin ? renderSocialOfflineView() : renderRechargeView();
  else if (state.subView === "packages") html = wp.enablePackages === false && !state.isAdmin ? renderSocialOfflineView() : renderPackagesView();
  else if (state.subView === "transactions") html = renderTransactionsView();
  else if (state.subView === "payment_proof") html = renderPaymentProofView();
  else if (state.subView === "category_history") html = renderCategoryHistoryView();
  else if (state.subView === "job_history") html = renderJobHistoryView();
  else if (state.subView === "job_post") html = wp.enableJobPost === false && !state.isAdmin ? renderSocialOfflineView() : renderJobPostPage();
  else if (state.subView === "job_detail") html = renderJobDetailView();
  else if (state.subView === "team") html = wp.enableTeam === false && !state.isAdmin ? renderSocialOfflineView() : renderTeamView();
  else if (state.subView === "daily_monthly") html = wp.enableDailyMonthly === false && !state.isAdmin ? renderSocialOfflineView() : renderDailyMonthlyView();
  else if (state.subView === "ad_detail") html = renderAdDetailView();
  else if (state.subView === "my_ads") html = renderMyAdsView();
  else if (state.subView === "ad_history") html = renderAdHistoryView();
  else if (state.subView === "daily_quiz") html = renderDailyQuizView();
  else if (state.activeTab === "home") html = renderHomeView();
  else if (state.activeTab === "my_products") html = renderMyProductsView();
  else if (state.activeTab === "products") html = wp.enablePackages === false && !state.isAdmin ? renderSocialOfflineView() : renderPackagesView();
  else if (state.activeTab === "jobs") html = wp.enableMyJobs === false && !state.isAdmin ? renderSocialOfflineView() : renderJobsView();
  else if (state.activeTab === "bonus") html = renderBonusView();
  else if (state.activeTab === "ads") html = wp.enableWatchAds === false && !state.isAdmin ? renderSocialOfflineView() : renderAdsView();
  else if (state.activeTab === "refer") html = wp.enableRefer === false && !state.isAdmin ? renderSocialOfflineView() : renderReferView();
  else if (state.activeTab === "profile") html = renderProfileView();

  container.innerHTML = html;
  bindAppEvents(container);
  if (state.activeTab === "home" && !state.subView) {
    startBannerAutoSlide();
  } else if (bannerSlideTimer) {
    clearInterval(bannerSlideTimer);
    bannerSlideTimer = null;
  }
  if (state.subView === "daily_monthly") {
    startDailyMonthlyTimer();
  } else if (window.__dmCountdownTimer) {
    clearInterval(window.__dmCountdownTimer);
    window.__dmCountdownTimer = null;
  }
  syncDhakaClock();
  const cCanvas = container.querySelector("#captcha-draw-canvas");
  if (cCanvas) drawCaptchaCanvas(cCanvas);
  const sCanvas = container.querySelector("#sc-scratch-canvas");
  if (sCanvas) initScratchCanvas(sCanvas);
}

function txRowHtml(tx) {
  const isCredit = tx.type === "EARNING" || tx.type === "DEPOSIT" || tx.type === "REFERRAL";
  const sign = isCredit ? "+" : "-";
  const amtStr = formatWalletBdt(tx.amount || 0, tx.amountPoisha || 0);
  const done = ["APPROVED", "COMPLETED", "VERIFIED"].includes(String(tx.status || "").toUpperCase());
  const isBn = state.lang !== "en";
  return `
    <div class="tx-card">
      <div style="min-width:0;flex:1;">
        <div class="tx-title">${escapeHtml(tx.title || tx.method || "Transaction")}</div>
        <div class="tx-desc">${escapeHtml(tx.description || "")}</div>
        <div class="tx-desc">${escapeHtml(formatTimestamp(tx.createdAt))}</div>
        ${done ? `<div class="apk-success-chip-bar">${CHECK_SVG}<span>${isBn ? "আপনার কাজ সফল হয়েছে" : "Completed successfully"}</span></div>` : ""}
      </div>
      <div class="tx-status-col">
        <div class="tx-amount ${isCredit ? "credit" : "debit"}">${sign}${amtStr}</div>
        ${done ? `<div class="nx-tx-check-circle" aria-label="Completed">${CHECK_SVG}</div>` : statusPillHtml(tx.status)}
      </div>
    </div>
  `;
}

// ---------- Live Carousel, Clock, E-Wallet, Success Dialog & Captcha Canvas Helpers ----------
let bannerSlideTimer = null;
let dhakaClockTimer = null;

function getActiveBanners(tgUrl) {
  const mapped = (state.homeBanners || []).map((b) => {
    const b64 = b.imageBase64 ? safeDataImage(b.imageBase64) : "";
    const dataImg = b.imageData ? safeDataImage(b.imageData) : "";
    const imgUrl = b.imageUrl ? safeUrl(b.imageUrl) : "";
    const src = b64 || dataImg || imgUrl || "";
    return {
      id: b.id || makeId("ban"),
      title: String(b.title || "").trim(),
      src,
      href: safeUrl(b.actionUrl || b.linkUrl || tgUrl)
    };
  }).filter((b) => Boolean(b.src));
  if (mapped.length) return mapped;
  return [
    { id: "promo_refer", title: "", src: "assets/promo-refer-banner.jpg", href: tgUrl },
    { id: "default_hero", title: "", src: "assets/hero-banner.jpg", href: tgUrl }
  ];
}

function syncBannerCarouselDom() {
  const track = document.querySelector(".apk-banner-track");
  if (!track) return;
  const slides = track.querySelectorAll(".apk-banner-slide").length;
  if (slides <= 1) return;
  const idx = ((state.bannerIdx % slides) + slides) % slides;
  state.bannerIdx = idx;
  track.style.transform = `translateX(-${idx * 100}%)`;
  document.querySelectorAll(".apk-banner-dot").forEach((dot, i) => {
    dot.classList.toggle("active", i === idx);
  });
}

function startBannerAutoSlide() {
  if (bannerSlideTimer) {
    clearInterval(bannerSlideTimer);
    bannerSlideTimer = null;
  }
  const track = document.querySelector(".apk-banner-track");
  if (!track) return;
  const slides = track.querySelectorAll(".apk-banner-slide").length;
  if (slides <= 1) return;
  bannerSlideTimer = setInterval(() => {
    if (state.activeTab !== "home" || state.subView) return;
    const t = document.querySelector(".apk-banner-track");
    if (!t) return;
    const n = t.querySelectorAll(".apk-banner-slide").length;
    if (n <= 1) return;
    state.bannerIdx = (state.bannerIdx + 1) % n;
    syncBannerCarouselDom();
  }, 4000);
}

function currentDhakaClockStr() {
  try {
    return new Date().toLocaleTimeString("en-US", {
      timeZone: "Asia/Dhaka",
      hour: "2-digit",
      minute: "2-digit",
      second: "2-digit",
      hour12: true
    });
  } catch {
    return new Date().toLocaleTimeString("en-US", { hour12: true });
  }
}

function syncDhakaClock() {
  if (dhakaClockTimer) {
    clearInterval(dhakaClockTimer);
    dhakaClockTimer = null;
  }
  const el = document.getElementById("wallet-live-clock");
  if (!el) return;
  el.textContent = currentDhakaClockStr();
  dhakaClockTimer = setInterval(() => {
    const target = document.getElementById("wallet-live-clock");
    if (!target) {
      clearInterval(dhakaClockTimer);
      dhakaClockTimer = null;
      return;
    }
    target.textContent = currentDhakaClockStr();
  }, 1000);
}

function getLinkedEwallet(method) {
  if (!state.user) return "";
  try {
    return (localStorage.getItem(`nxm_ewallet_${state.user.uid}_${method}`) || "").trim();
  } catch {
    return "";
  }
}

function setLinkedEwallet(method, num) {
  if (!state.user) return;
  try {
    localStorage.setItem(`nxm_ewallet_${state.user.uid}_${method}`, String(num || "").trim());
  } catch {}
}

function showAddEwalletModal(method) {
  const isBn = state.lang !== "en";
  const mLabel = method === "BKASH" ? (isBn ? "বিকাশ" : "bKash") : (isBn ? "নগদ" : "Nagad");
  const current = getLinkedEwallet(method) || state.profile?.phone || "";
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.06rem;font-weight:900;">${isBn ? `ই-ওয়ালেট যোগ করুন (${mLabel})` : `Link E-Wallet (${mLabel})`}</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <p style="font-size:0.84rem;color:#64748B;margin:0 0 10px;">${isBn ? `আপনার ${mLabel} অ্যাকাউন্ট নম্বর লিখুন` : `Enter your ${mLabel} account number`}</p>
    <input type="tel" id="ewallet-modal-input" class="plain-input" value="${escapeHtml(current)}" placeholder="01XXXXXXXXX" maxlength="15" />
    <div class="btn-row" style="margin-top:12px;">
      <button type="button" class="btn-outline" data-close-modal style="flex:1;">${isBn ? "বাতিল" : "Cancel"}</button>
      <button type="button" id="ewallet-modal-save" class="apk-emerald-pill-btn" style="flex:1.4;min-height:46px;">${isBn ? "সেভ করুন" : "Save"}</button>
    </div>
  `, (root) => {
    root.querySelector("#ewallet-modal-save")?.addEventListener("click", () => {
      const cleaned = (root.querySelector("#ewallet-modal-input")?.value || "").replace(/\D/g, "").slice(0, 15);
      if (cleaned.length < 6) {
        showToast(isBn ? "সঠিক মোবাইল নম্বর দিন।" : "Enter a valid mobile number.", true);
        return;
      }
      setLinkedEwallet(method, cleaned);
      closeModal();
      showToast(`${mLabel}: ${cleaned}`);
      renderApp();
    });
  });
}

function showActionSuccessModal(title, subtitle, amountLabel) {
  const isBn = state.lang !== "en";
  openModal(`
    <div class="apk-success-modal">
      <div class="apk-success-circle">${CHECK_SVG}</div>
      <h3 style="font-size:1.2rem;font-weight:900;color:#0F172A;margin:0 0 6px;">${escapeHtml(title)}</h3>
      <p style="font-size:0.88rem;color:#475569;margin:0;line-height:1.45;">${escapeHtml(subtitle)}</p>
      ${amountLabel ? `<div class="apk-success-amt-pill">${escapeHtml(amountLabel)}</div>` : ""}
      <button type="button" class="apk-emerald-pill-btn" data-close-modal style="width:100%;margin-top:6px;">${isBn ? "ঠিক আছে" : "OK"}</button>
    </div>
  `);
}

function showRechargeHistoryModal() {
  const isBn = state.lang !== "en";
  const orders = state.withdrawals.filter((w) => String(w.method || "").startsWith("RECHARGE_")).slice(0, 15);
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.05rem;font-weight:900;">${isBn ? "মোবাইল রিচার্জ • অর্ডার হিস্টোরি" : "Mobile Recharge • Order History"}</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <div style="display:flex;flex-direction:column;gap:8px;max-height:58vh;overflow-y:auto;">
      ${orders.length ? orders.map((order) => {
        const op = OPERATORS.find((o) => o.id === order.method);
        const opName = op ? (isBn ? op.labelBn : op.label) : String(order.method).replace("RECHARGE_", "");
        const done = ["APPROVED", "COMPLETED", "VERIFIED"].includes(String(order.status || "").toUpperCase());
        return `
          <div style="background:#F8FAFC;border:1px solid #E2E8F0;border-radius:12px;padding:10px;display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <div style="min-width:0;flex:1;">
              <strong style="font-size:0.86rem;color:#0F172A;">${escapeHtml(opName)} • ${escapeHtml(order.accountNumber)}</strong>
              <div style="font-size:0.72rem;color:#64748B;">${escapeHtml(formatTimestamp(order.createdAt))}</div>
              ${done ? `<div class="apk-success-chip-bar" style="margin-top:4px;">${CHECK_SVG}<span>${isBn ? "রিচার্জ সফল হয়েছে" : "Recharge successful"}</span></div>` : ""}
            </div>
            <div style="text-align:right;flex-shrink:0;">
              <strong style="color:#E11D48;font-size:0.9rem;">৳${Number(order.amount || 0)}</strong>
              <div style="margin-top:3px;">${statusPillHtml(order.status)}</div>
            </div>
          </div>`;
      }).join("") : `<div class="empty-state">${isBn ? "এখনো কোনো রিচার্জ অর্ডার নেই।" : "No recharge orders yet."}</div>`}
    </div>
    <button type="button" class="btn-outline" data-close-modal style="width:100%;margin-top:12px;">${isBn ? "বন্ধ করুন" : "Close"}</button>
  `);
}

function drawCaptchaCanvas(canvas) {
  if (!canvas) return;
  const ctx = canvas.getContext("2d");
  if (!ctx) return;
  const w = 320;
  const h = 112;
  const dpr = Math.min(window.devicePixelRatio || 1, 2);
  canvas.width = w * dpr;
  canvas.height = h * dpr;
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

  ctx.fillStyle = "#161D2A";
  ctx.fillRect(0, 0, w, h);

  // Diagonal isometric grid
  ctx.strokeStyle = "#283448";
  ctx.lineWidth = 1.2;
  const stepX = w / 6;
  const stepY = h / 3;
  for (let x = -stepX; x <= w + stepX; x += stepX) {
    ctx.beginPath();
    ctx.moveTo(x, 0);
    ctx.lineTo(x - stepX * 0.6, h);
    ctx.stroke();
    ctx.beginPath();
    ctx.moveTo(x - stepX * 0.6, 0);
    ctx.lineTo(x, h);
    ctx.stroke();
  }
  for (let y = stepY; y < h; y += stepY) {
    ctx.beginPath();
    ctx.moveTo(0, y);
    ctx.lineTo(w, y);
    ctx.stroke();
  }

  // Subtle noise line
  ctx.strokeStyle = "#334155";
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(w * 0.08, h * 0.72);
  ctx.lineTo(w * 0.92, h * 0.28);
  ctx.stroke();

  const glyphs = state.captchaGlyphs.length
    ? state.captchaGlyphs
    : String(state.captchaCode || "").split("").map((ch) => ({ ch, angle: 0, yOff: 0 }));
  const count = glyphs.length || 1;
  const margin = w * 0.14;
  const slotW = (w - margin * 2) / Math.max(1, count - 1);
  const baseY = h * 0.66;

  ctx.font = `italic 900 ${Math.round(h * 0.44)}px system-ui, -apple-system, sans-serif`;
  ctx.textAlign = "center";
  glyphs.forEach((g, idx) => {
    const cx = margin + idx * slotW;
    const cy = baseY + (g.yOff || 0) * h;
    ctx.save();
    ctx.translate(cx, cy - h * 0.14);
    ctx.rotate(((g.angle || 0) * Math.PI) / 180);
    ctx.transform(1, 0, -0.22, 1, 0, 0);
    ctx.fillStyle = "#EC4899";
    ctx.fillText(g.ch, 3.5, h * 0.14 + 3.5);
    ctx.fillStyle = "#FACC15";
    ctx.fillText(g.ch, 0, h * 0.14);
    ctx.restore();
  });
}

function renderScrollingNoticeBar(scope = "home") {
  const isBn = state.lang !== "en";
  const latestNotice = state.notices[0];
  const wp = { ...state.appConfig, ...state.webPublic };
  let noticeMsg = "";
  if (scope === "refer") {
    const customRefer = String(wp.referNoticeMessage || "").trim();
    noticeMsg = customRefer || (isBn
      ? "বন্ধুদের রেফার করুন! আপনার বন্ধু ডিপোজিট করলেই পাবেন সরাসরি 10% কমিশন বোনাস। আনলিমিটেড রেফার করে প্রতিদিন আয় বাড়ান!"
      : "Refer friends and earn 10% commission bonus on every deposit! Invite unlimited friends and boost your daily income.");
  } else if (scope === "gmail") {
    const customGmail = String(wp.gmailNoticeMessage || "").trim();
    noticeMsg = customGmail || (isBn
      ? "জরুরি নোটিশ: জিমেইল খুলে জমা দেওয়ার পর অবশ্যই আপনার মোবাইল থেকে জিমেইলটি লগআউট করে দিন। ভুল তথ্য বা ডুপ্লিকেট জিমেইল দিলে রিজেক্ট হবে।"
      : "Important: After creating and submitting a Gmail account, please log it out from your mobile device immediately. Duplicates will be rejected.");
  } else {
    const liveTicker = String(wp.webTickerMessage || wp.tickerText || "").trim();
    noticeMsg = liveTicker
      || (latestNotice ? (isBn ? (latestNotice.messageBn || latestNotice.titleBn || latestNotice.messageEn) : (latestNotice.messageEn || latestNotice.titleEn || latestNotice.messageBn)) : "")
      || (isBn
        ? "স্বাগতম nice X money-এ! বন্ধুদের রেফার করুন এবং জিতে নিন আকর্ষণীয় বোনাস! সকল পেমেন্ট ও আপডেট পেতে অফিসিয়াল টেলিগ্রামে যুক্ত থাকুন।"
        : "Welcome to nice X money! Invite your friends and earn exciting bonuses. Join our official Telegram for payment updates.");
  }
  const safeText = escapeHtml(String(noticeMsg).replace(/\s+/g, " ").trim());
  return `
    <div class="apk-marquee-notice" role="marquee" aria-label="${isBn ? "গুরুত্বপূর্ণ নোটিশ" : "Notice"}">
      <span class="apk-marquee-ico">${APK_SVG.megaphone}</span>
      <div class="apk-marquee-viewport">
        <div class="apk-marquee-track">
          <span>${safeText}</span>
          <span aria-hidden="true">${safeText}</span>
        </div>
      </div>
    </div>
  `;
}

function relativeTimeText(ts, isBn) {
  if (!ts) return isBn ? "এইমাত্র" : "Just now";
  let ms = 0;
  if (typeof ts.toDate === "function") ms = ts.toDate().getTime();
  else if (typeof ts === "number") ms = ts;
  else if (ts.seconds) ms = ts.seconds * 1000;
  else return isBn ? "এইমাত্র" : "Just now";
  const diffMin = Math.max(0, Math.floor((Date.now() - ms) / 60000));
  if (diffMin < 1) return isBn ? "এইমাত্র" : "Just now";
  if (diffMin < 60) return isBn ? `${toBnDigits(diffMin)} মিনিট আগে` : `${diffMin}m ago`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return isBn ? `${toBnDigits(diffHr)} ঘণ্টা আগে` : `${diffHr}h ago`;
  const diffDay = Math.floor(diffHr / 24);
  return isBn ? `${toBnDigits(diffDay)} দিন আগে` : `${diffDay}d ago`;
}

// ---------- HOME DASHBOARD (EXACT MATCH TO SCREENSHOTS 1 & 2) ----------
function renderHomeView() {
  const isBn = state.lang !== "en";
  const p = state.profile;
  const bal = formatWalletBdt(p.balance, p.balancePoisha || 0, true);
  const depBal = `৳${Number(p.totalDeposit || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  const wp = { ...state.appConfig, ...state.webPublic };
  const tgUrl = safeUrl(wp.telegramUrl || cfg.telegramUrl || "https://t.me/nicexmoney");
  const latestNotice = state.notices[0];
  const recent = state.transactions.slice(0, 6);
  const banners = getActiveBanners(tgUrl);
  const bIdx = ((state.bannerIdx % banners.length) + banners.length) % banners.length;
  const greetingName = String(p.name || (isBn ? "বন্ধু" : "User")).trim();

  const tiles = [
    {
      action: "reselling",
      label: isBn ? "রিসেলিং" : "Reselling",
      svg: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path fill="none" stroke="currentColor" stroke-width="2.0" stroke-linecap="round" stroke-linejoin="round" d="M2.3 4.2H5.2L7.2 14.1H18.9"/><path fill-rule="evenodd" d="M5.7 6.5H20.7L18.9 14.1H7.2ZM10.1 10.35L11.05 9.4L12.55 10.9L15.75 7.7L16.7 8.65L12.55 12.8Z"/><circle cx="9.3" cy="17.8" r="1.9" fill="none" stroke="currentColor" stroke-width="1.9"/><circle cx="16.8" cy="17.8" r="1.9" fill="none" stroke="currentColor" stroke-width="1.9"/></svg>`
    },
    {
      action: "gmail",
      label: isBn ? "জিমেইল সেল" : "Gmail Sell",
      svg: `<svg width="26" height="20" viewBox="0 0 52 40" xmlns="http://www.w3.org/2000/svg" aria-hidden="true"><path fill="#4285F4" d="M3.6 40h8.4V19.6L0 10.6V36.4A3.6 3.6 0 0 0 3.6 40z"/><path fill="#34A853" d="M40 40h8.4a3.6 3.6 0 0 0 3.6-3.6V10.6l-12 9V40z"/><path fill="#FBBC05" d="M40 4.6v15l12-9V5.8C52 1.35 46.92-1.19 43.36 1.48L40 4.6z"/><path fill="#EA4335" d="M12 19.6v-15L26 15.1 40 4.6v15L26 30.1 12 19.6z"/><path fill="#C5221F" d="M0 5.8v4.8l12 9v-15L8.64 1.48C5.08-1.19 0 1.35 0 5.8z"/></svg>`
    },
    {
      action: "refer",
      label: isBn ? "রেফার ও আয়" : "Refer & Earn",
      svg: `<svg width="23" height="23" viewBox="0 0 24 24" fill="currentColor"><path d="M18 16.08c-.76 0-1.44.3-1.96.77L8.91 12.7c.05-.23.09-.46.09-.7s-.04-.47-.09-.7l7.05-4.11c.54.5 1.25.81 2.04.81a3 3 0 1 0-3-3c0 .24.04.47.09.7L8.04 9.81A3 3 0 0 0 3 12a3 3 0 0 0 5.04 2.19l7.12 4.16c-.05.21-.08.43-.08.65a2.92 2.92 0 1 0 2.92-2.92z"/></svg>`
    },
    {
      action: "jobs",
      label: isBn ? "মাইক্রো জব" : "Micro Job",
      svg: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M8.2 7.2V5.1C8.2 3.85 9.2 2.85 10.45 2.85H13.55C14.8 2.85 15.8 3.85 15.8 5.1V7.2H14.1V5.25C14.1 4.85 13.78 4.55 13.4 4.55H10.6C10.22 4.55 9.9 4.85 9.9 5.25V7.2H8.2Z"/><path d="M4.6 6.8H19.4C20.84 6.8 22 7.96 22 9.4V10.6L12 14.3L2 10.6V9.4C2 7.96 3.16 6.8 4.6 6.8Z"/><path d="M2 12.1L12 15.8L22 12.1V17.2C22 18.64 20.84 19.8 19.4 19.8H4.6C3.16 19.8 2 18.64 2 17.2V12.1Z"/></svg>`
    },
    {
      action: "post_job",
      label: isBn ? "জব পোস্ট" : "Job Post",
      svg: `<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M6.4 5.5C6.4 4.1 7.5 3.0 8.9 3.0H16.6C18.0 3.0 19.1 4.1 19.1 5.5V18.5C19.1 19.9 18.0 21.0 16.6 21.0H8.9C7.5 21.0 6.4 19.9 6.4 18.5V5.5Z"/><line x1="4.1" y1="8.0" x2="8.2" y2="8.0"/><line x1="4.1" y1="12.0" x2="8.2" y2="12.0"/><line x1="4.1" y1="16.0" x2="8.2" y2="16.0"/><line x1="12.9" y1="9.2" x2="12.9" y2="14.8"/><line x1="10.1" y1="12.0" x2="15.7" y2="12.0"/></svg>`
    },
    {
      action: "support",
      label: isBn ? "সাপোর্ট" : "Support",
      svg: `<svg width="24" height="24" viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M5.5 12.2V10.6C5.5 6.95 8.41 4 12 4C15.59 4 18.5 6.95 18.5 10.6V12.2" stroke="currentColor" stroke-width="1.9" stroke-linecap="round"/><rect x="4.1" y="10.8" width="3.1" height="5.8" rx="1.45" fill="currentColor"/><rect x="16.8" y="10.8" width="3.1" height="5.8" rx="1.45" fill="currentColor"/><path d="M18.35 16.2C18.35 18.35 16.65 19.55 13.75 19.6" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/><rect x="10.2" y="18.25" width="4.1" height="2.65" rx="1.32" fill="currentColor"/></svg>`
    },
    {
      action: "recharge",
      label: isBn ? "রিচার্জ" : "Recharge",
      svg: `<svg width="23" height="23" viewBox="0 0 24 24" fill="currentColor"><path d="M13 2L4 14h7l-1 8 9-12h-7l1-8z"/></svg>`
    },
    {
      action: "team",
      label: isBn ? "টিম" : "Team",
      svg: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M9.5 11.2a3.2 3.2 0 1 0 0-6.4 3.2 3.2 0 0 0 0 6.4zm6.8-.4a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5zM9.5 13.1c-3.1 0-6.8 1.55-6.8 4.4V19h13.6v-1.5c0-2.85-3.7-4.4-6.8-4.4zm7.4.5c-.4 0-.82.03-1.22.09 1.18.88 1.92 2.08 1.92 3.51V19h3.9v-1.3c0-2.4-2.1-4.1-4.6-4.1z"/></svg>`
    },
    {
      action: "typing",
      label: isBn ? "টাইপিং" : "Typing",
      svg: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M20 5H4a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2zM7 9h2v2H7zm0 4h2v2H7zm4-4h2v2h-2zm0 4h2v2h-2zm4-4h2v2h-2zm0 4h2v2h-2z"/></svg>`
    },
    {
      action: "spin",
      label: isBn ? "স্পিন" : "Spin",
      svg: `<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="2.2" fill="currentColor"/><path d="M12 3v6.8M12 14.2V21M3 12h6.8M14.2 12H21M5.6 5.6l4.8 4.8M13.6 13.6l4.8 4.8M18.4 5.6l-4.8 4.8M10.4 13.6l-4.8 4.8"/></svg>`
    },
    {
      action: "investment",
      label: isBn ? "ইনভেস্টমেন্ট" : "Investment",
      svg: `<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19h16"/><path d="M5 15l4-4 4 3 6-7"/><path d="M15 7h4v4"/></svg>`
    },
    {
      action: "ads",
      label: isBn ? "অ্যাডস" : "Ads",
      svg: `<svg width="25" height="25" viewBox="0 0 24 24"><rect x="2.5" y="5" width="19" height="14" rx="3" fill="currentColor"/><text x="12" y="15.2" text-anchor="middle" fill="#fff" font-size="9" font-weight="900" font-family="Plus Jakarta Sans,sans-serif">Ad</text></svg>`
    },
    {
      action: "gift",
      label: isBn ? "গিফট" : "Gift",
      svg: `<svg width="28" height="28" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M8.8 3.2C7.15 3.2 5.9 4.35 5.9 5.8C5.9 6.35 6.08 6.85 6.38 7.2H4.2C3.32 7.2 2.6 7.92 2.6 8.8V10.6C2.6 11.2 3.08 11.65 3.65 11.65H11.05V7.2H9.6C10.55 6.3 11.2 5.3 11.2 4.45C11.2 3.72 10.12 3.2 8.8 3.2ZM8.8 4.8C9.28 4.8 9.52 5.0 9.52 5.25C9.52 5.65 8.95 6.35 8.05 7.05C7.68 6.72 7.52 6.28 7.52 5.85C7.52 5.2 8.08 4.8 8.8 4.8ZM15.2 3.2C13.88 3.2 12.8 3.72 12.8 4.45C12.8 5.3 13.45 6.3 14.4 7.2H12.95V11.65H20.35C20.92 11.65 21.4 11.2 21.4 10.6V8.8C21.4 7.92 20.68 7.2 19.8 7.2H17.62C17.92 6.85 18.1 6.35 18.1 5.8C18.1 4.35 16.85 3.2 15.2 3.2ZM15.2 4.8C15.92 4.8 16.48 5.2 16.48 5.85C16.48 6.28 16.32 6.72 15.95 7.05C15.05 6.35 14.48 5.65 14.48 5.25C14.48 5.0 14.72 4.8 15.2 4.8Z"/><path d="M4.1 13.05H11.05V20.6H5.9C4.9 20.6 4.1 19.8 4.1 18.8V13.05Z"/><path d="M12.95 13.05H19.9V18.8C19.9 19.8 19.1 20.6 18.1 20.6H12.95V13.05Z"/></svg>`
    },
    {
      action: "daily_monthly",
      label: isBn ? "ডেইলি ও মাসিক" : "Daily & Monthly",
      svg: `<svg width="23" height="23" viewBox="0 0 24 24" fill="currentColor"><path d="M19 5h-2V3H7v2H5a2 2 0 0 0-2 2v1a5 5 0 0 0 4.39 4.96A5.01 5.01 0 0 0 11 15.9V19H8v2h8v-2h-3v-3.1a5.01 5.01 0 0 0 3.61-2.94A5 5 0 0 0 21 8V7a2 2 0 0 0-2-2zM5 8V7h2v3.82A3 3 0 0 1 5 8zm14 0a3 3 0 0 1-2 2.82V7h2z"/></svg>`
    },
    {
      action: "facebook",
      label: isBn ? "ফেসবুক সেল" : "Facebook Sell",
      svg: `<svg width="24" height="24" viewBox="0 0 24 24"><rect x="2.5" y="2.5" width="19" height="19" rx="4.5" fill="#1877F2"/><path fill="#fff" d="M13.5 21.5v-7.5h2.5l.4-3h-2.9V9.1c0-.87.24-1.46 1.49-1.46h1.59V4.96c-.28-.04-1.22-.12-2.32-.12-2.3 0-3.87 1.4-3.87 3.98V11H8v3h2.39v7.5h3.11z"/></svg>`
    },
    {
      action: "instagram",
      label: isBn ? "ইনস্টাগ্রাম সেল" : "Instagram Sell",
      svg: `<svg width="24" height="24" viewBox="0 0 24 24"><defs><linearGradient id="nx-ig-g" x1="0" y1="1" x2="1" y2="0"><stop offset="0%" stop-color="#FD5949"/><stop offset="50%" stop-color="#D6249F"/><stop offset="100%" stop-color="#285AEB"/></linearGradient></defs><rect x="2.5" y="2.5" width="19" height="19" rx="5.5" fill="url(#nx-ig-g)"/><circle cx="12" cy="12" r="4" fill="none" stroke="#fff" stroke-width="2"/><circle cx="17.2" cy="6.8" r="1.2" fill="#fff"/></svg>`
    }
  ];

  const trustOpen = Boolean(state.homeTrustOpen);

  return `
    ${renderScrollingNoticeBar()}

    <!-- Greeting Row -->
    <div class="nx-greeting-row">
      <div class="nx-greeting-left">
        <div class="nx-greeting-avatar" aria-hidden="true">
          ${avatarInnerHtml(p.photoBase64, 26)}
        </div>
        <div style="min-width:0;">
          <div class="nx-greeting-title">${isBn ? "হ্যালো," : "Hello,"} ${escapeHtml(greetingName)}</div>
          <div class="nx-greeting-sub">${isBn ? "nice X money তে আবার স্বাগতম ❤️" : "Welcome back to nice X money ❤️"}</div>
        </div>
      </div>
      <button type="button" class="nx-refresh-pill" data-refresh-balance aria-label="${isBn ? "রিফ্রেশ করুন" : "Refresh"}">
        ${APK_SVG.refresh}
        <span>${isBn ? "রিফ্রেশ" : "Refresh"}</span>
      </button>
    </div>

    <!-- Two Glossy Balance Cards (Magenta Income + Royal Blue Deposit) -->
    <div class="nx-bal-grid">
      <button type="button" class="nx-bal-card nx-bal-pink" data-open-sub="withdraw">
        <div class="nx-bal-label-row">
          <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="6" width="20" height="12" rx="2"/><circle cx="12" cy="12" r="2.5"/><path d="M6 12h.01M18 12h.01"/></svg>
          <span>${isBn ? "ইনকাম ব্যালেন্স" : "Income Balance"}</span>
        </div>
        <div class="nx-bal-num">${bal}</div>
      </button>
      <button type="button" class="nx-bal-card nx-bal-blue" data-open-sub="deposit">
        <div class="nx-bal-label-row">
          <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="5" width="20" height="14" rx="2"/><path d="M2 10h20"/></svg>
          <span>${isBn ? "ডিপোজিট ব্যালেন্স" : "Deposit Balance"}</span>
        </div>
        <div class="nx-bal-num">${depBal}</div>
      </button>
    </div>

    <!-- Hero Referral Banner Carousel -->
    <div class="nx-banner-shell">
      <div class="apk-banner-viewport" id="apk-banner-viewport">
        <div class="apk-banner-track" style="transform:translateX(-${bIdx * 100}%);">
          ${banners.map((bn, idx) => `
            <a href="${escapeHtml(bn.href || tgUrl)}" target="_blank" rel="noopener" class="apk-banner-slide" aria-label="${escapeHtml(bn.title || `Banner ${idx + 1}`)}">
              <img src="${escapeHtml(bn.src)}" alt="${escapeHtml(bn.title || "nice X money Banner")}" class="apk-banner-img" />
              ${bn.title ? `<div class="apk-banner-title-overlay">${escapeHtml(bn.title)}</div>` : ""}
            </a>`).join("")}
        </div>
        ${banners.length > 1 ? `
          <button type="button" class="nx-banner-arrow prev" data-banner-nav="-1" aria-label="Previous slide">‹</button>
          <button type="button" class="nx-banner-arrow next" data-banner-nav="1" aria-label="Next slide">›</button>
          <div class="apk-banner-dots">
            ${banners.map((_, i) => `<button type="button" class="apk-banner-dot ${i === bIdx ? "active" : ""}" data-banner-idx="${i}" aria-label="Slide ${i + 1}"></button>`).join("")}
          </div>` : ""}
      </div>
    </div>

    <!-- Exact 4x4 Neumorphic Soft Blue-White Tile Grid (16 Features) -->
    <section class="nx-grid-16" aria-label="${isBn ? "সব ফিচার" : "All Features"}">
      ${tiles.map((t) => `
        <button type="button" class="nx-tile" data-nx-action="${t.action}">
          <span class="nx-tile-circle">${t.svg}</span>
          <span class="nx-tile-label">${t.label}</span>
        </button>
      `).join("")}
    </section>

    <!-- Blush Trust Accordion Card (Reveals Wallet / History Center / Stats / Notice) -->
    <div>
      <button type="button" id="nx-trust-toggle" class="nx-trust-card ${trustOpen ? "open" : ""}" aria-expanded="${trustOpen}">
        <div class="nx-trust-left">
          <span class="nx-trust-badge" aria-hidden="true">
            <svg width="26" height="26" viewBox="0 0 24 24" aria-hidden="true" style="display:block;flex-shrink:0;">
              <path fill="#FFFFFF" d="M23 12l-2.44-2.79.34-3.69-3.61-.82-1.89-3.2L12 2.96 8.6 1.5 6.71 4.69 3.1 5.5l.34 3.7L1 12l2.44 2.79-.34 3.7 3.61.82L8.6 22.5l3.4-1.47 3.4 1.46 1.89-3.19 3.61-.82-.34-3.69L23 12z"/>
              <path fill="#D10053" d="M10.09 16.72l-3.8-3.81 1.48-1.48 2.32 2.33 5.85-5.87 1.48 1.48-7.33 7.35z"/>
            </svg>
          </span>
          <div style="min-width:0;">
            <div class="nx-trust-title">${isBn ? "১০০% আসল প্রোডাক্ট" : "100% Authentic Products"}</div>
            <div class="nx-trust-sub">${isBn ? "বিশ্বাস আপনার, দায়িত্ব আমাদের।" : "Your trust, our responsibility."}</div>
          </div>
        </div>
        <span class="nx-trust-chev" aria-hidden="true">⌄</span>
      </button>

      ${trustOpen ? `
        <div class="nx-trust-body" style="margin-top:10px;">
          <div class="apk-dual-row">
            <button type="button" class="apk-btn-white-action" data-open-sub="deposit">
              ${APK_SVG.wallet}
              <span>${isBn ? "রিচার্জ (ডিপোজিট)" : "Deposit"}</span>
            </button>
            <button type="button" class="apk-btn-red-action" data-open-sub="withdraw">
              ${APK_SVG.cash}
              <span>${isBn ? "উত্তোলন" : "Withdraw"}</span>
            </button>
          </div>

          <div class="apk-glass-card">
            <div class="apk-card-heading">${isBn ? "আলাদা আলাদা হিস্টোরি দেখুন" : "Separate History Center"}</div>
            <div class="apk-hist-grid">
              <button type="button" class="apk-hist-tile orange" data-open-hist="WITHDRAW">
                <span class="apk-hist-icon apk-bg-orange">${APK_SVG.arrowUp}</span>
                <span>${isBn ? "উত্তোলন হিস্টোরি" : "Withdraw History"}</span>
              </button>
              <button type="button" class="apk-hist-tile green" data-open-hist="DEPOSIT">
                <span class="apk-hist-icon apk-bg-green">${APK_SVG.arrowDown}</span>
                <span>${isBn ? "ডিপোজিট হিস্টোরি" : "Deposit History"}</span>
              </button>
              <button type="button" class="apk-hist-tile pink" data-open-hist="MOBILE_RECHARGE">
                <span class="apk-hist-icon apk-bg-pink">${APK_SVG.phone}</span>
                <span>${isBn ? "মোবাইল রিচার্জ হিস্টোরি" : "Recharge History"}</span>
              </button>
              <button type="button" class="apk-hist-tile blue" data-open-hist="WORK">
                <span class="apk-hist-icon apk-bg-blue">${APK_SVG.workHist}</span>
                <span>${isBn ? "কাজের হিস্টোরি" : "Work History"}</span>
              </button>
              <button type="button" class="apk-hist-tile purple full" data-open-hist="WITHDRAW_TIMELINE">
                <span class="apk-hist-icon apk-bg-blue">${APK_SVG.clock}</span>
                <span>${isBn ? "উত্তোলন সময় ও তারিখ হিস্টোরি" : "Withdraw Time & Date History"}</span>
              </button>
            </div>
          </div>

          <div class="apk-dual-row">
            <div class="apk-metric-card">
              <div class="apk-metric-top">
                <span class="apk-metric-icon" style="background:#FFF0E5;color:#EA580C;">${APK_SVG.arrowUp}</span>
                <strong class="apk-metric-val">৳${Number(p.totalWithdraw || 0).toLocaleString("en-US")}</strong>
              </div>
              <div class="apk-metric-label">${isBn ? "মোট উত্তোলন" : "Total Withdraw"}</div>
            </div>
            <div class="apk-metric-card">
              <div class="apk-metric-top">
                <span class="apk-metric-icon" style="background:#FDE4EE;color:#E1005A;">${APK_SVG.group}</span>
                <strong class="apk-metric-val">${Number(p.referralCount || 0)}</strong>
              </div>
              <div class="apk-metric-label">${isBn ? "টিম সদস্য" : "Team Members"}</div>
            </div>
          </div>

          ${latestNotice ? `
            <div class="apk-glass-card">
              <div style="display:flex;align-items:center;gap:10px;margin-bottom:8px;">
                <span class="apk-hist-icon nx-notice-ico-soft">${APK_SVG.megaphone}</span>
                <strong style="font-size:1.02rem;color:#1E293B;">${isBn ? "অফিসিয়াল নোটিশ" : "Official Notice"}</strong>
              </div>
              <div style="font-size:0.9rem;font-weight:800;color:#2563EB;margin-bottom:4px;">
                ${escapeHtml(isBn ? (latestNotice.titleBn || latestNotice.titleEn) : (latestNotice.titleEn || latestNotice.titleBn))}
              </div>
              <div style="font-size:0.84rem;color:#475569;line-height:1.55;">
                ${escapeHtml(isBn ? (latestNotice.messageBn || latestNotice.messageEn) : (latestNotice.messageEn || latestNotice.messageBn))}
              </div>
            </div>
          ` : ""}
        </div>
      ` : ""}
    </div>

    <!-- Recent Activity Section -->
    <div class="nx-activity-head">
      <h2 class="nx-activity-title">${isBn ? "সম্প্রতি কার্যক্রম" : "Recent Activity"}</h2>
      <button type="button" class="nx-viewall-pill" data-open-sub="transactions">${isBn ? "সব দেখুন →" : "View All →"}</button>
    </div>

    <div class="nx-activity-list">
      ${recent.length ? recent.map((tx) => {
        const title = tx.title || tx.method || (isBn ? "লেনদেন" : "Transaction");
        const amtStr = formatWalletBdt(tx.amount || 0, tx.amountPoisha || 0);
        const sub = tx.description ? `${tx.description} • ${amtStr}` : amtStr;
        return `
          <button type="button" class="nx-activity-card" data-open-sub="transactions">
            <span class="nx-act-icon" aria-hidden="true">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M8.2 7.2V5.1C8.2 3.85 9.2 2.85 10.45 2.85H13.55C14.8 2.85 15.8 3.85 15.8 5.1V7.2H14.1V5.25C14.1 4.85 13.78 4.55 13.4 4.55H10.6C10.22 4.55 9.9 4.85 9.9 5.25V7.2H8.2Z"/><path d="M4.6 6.8H19.4C20.84 6.8 22 7.96 22 9.4V10.6L12 14.3L2 10.6V9.4C2 7.96 3.16 6.8 4.6 6.8Z"/><path d="M2 12.1L12 15.8L22 12.1V17.2C22 18.64 20.84 19.8 19.4 19.8H4.6C3.16 19.8 2 18.64 2 17.2V12.1Z"/></svg>
            </span>
            <div class="nx-act-body">
              <div class="nx-act-title">${escapeHtml(title)}</div>
              <div class="nx-act-sub">${escapeHtml(sub)}</div>
            </div>
            <span class="nx-act-time">${escapeHtml(relativeTimeText(tx.createdAt, isBn))}</span>
          </button>
        `;
      }).join("") : `
        <div class="nx-activity-card" style="justify-content:center;color:#64748b;font-weight:700;">
          ${isBn ? "এখনো কোনো কার্যক্রম নেই।" : "No recent activity yet."}
        </div>
      `}
    </div>
  `;
}

// ---------- MY PRODUCTS TAB (EXACT APK SCREENSHOT 4) ----------
function activePkgCardHtml(up) {
  const isBn = state.lang !== "en";
  const daily = Number(up.dailyCollectAmount || (up.price >= 500 ? Math.floor(up.price / 20) : 25));
  const dur = Math.max(1, Number(up.durationDays || 30));
  const col = Number(up.collectedDays || 0);
  const pct = Math.min(100, Math.round((col / dur) * 100));
  const earned = Number(up.earnedAmount || 0);
  const lastMs = up.lastCollectedAt?.toDate ? up.lastCollectedAt.toDate().getTime() : 0;
  const remMs = lastMs ? Math.max(0, lastMs + 86400000 - Date.now()) : 0;
  const canCollect = up.status === "ACTIVE" && col < dur && remMs === 0;
  return `
    <div class="apk-active-pkg-card">
      <div class="apk-active-pkg-head">
        <div style="min-width:0;flex:1;">
          <div class="apk-active-pkg-title">${escapeHtml(up.packageNameBn || up.packageNameEn)}</div>
          <div class="apk-active-pkg-meta">৳${Number(up.price || 0)}.00 • ${dur} ${isBn ? "দিন" : "days"} • ${isBn ? "প্রতিদিন কালেক্ট:" : "Daily:"} ৳${daily}.00</div>
        </div>
        <span class="apk-status-active">${CHECK_SVG}<span>${up.status === "ACTIVE" ? (isBn ? "সক্রিয়" : "Active") : escapeHtml(up.status)}</span></span>
      </div>
      <div class="apk-progress-track"><div class="apk-progress-fill" style="width:${pct}%;"></div></div>
      <div class="apk-active-pkg-stats">
        <span style="color:#16A34A;">${isBn ? "মোট ইনকাম:" : "Earned:"} ৳${earned}.00</span>
        <span style="color:#475569;">${isBn ? "কালেক্ট সম্পন্ন:" : "Collected:"} ${col}/${dur}</span>
      </div>
      <div class="apk-active-pkg-actions">
        <button type="button" class="apk-collect-btn" ${canCollect ? "" : "disabled"} data-collect-pkg="${escapeHtml(up.id)}">
          ${canCollect ? (isBn ? `কালেক্ট করুন (৳${daily})` : `Collect (৳${daily})`) : (remMs > 0 ? formatCooldown(remMs) : (isBn ? "সম্পন্ন" : "Done"))}
        </button>
        <button type="button" class="apk-work-proof-btn" data-open-task-proof="${escapeHtml(up.id)}">
          ${CHECK_SVG}<span>${isBn ? "কাজ জমা দিন" : "Submit Work"}</span>
        </button>
      </div>
    </div>
  `;
}

function renderMyProductsView() {
  const isBn = state.lang !== "en";
  const p = state.profile || {};
  const totalIncPoisha = Math.max(0, Math.round(Number(p.totalIncome || 0)) * 100 + Math.round(Number(p.totalIncomePoisha || 0)));
  const totalIncStr = formatPoishaAsBdt(totalIncPoisha);

  const items = [
    {
      attr: `data-open-sub="gmail_history"`,
      title: isBn ? "জিমেইল হিস্ট্রি" : "Gmail History",
      sub: isBn ? "জিমেইল সেলের ইনকাম" : "Income from Gmail sell",
      tone: "gmail",
      ico: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M20 4H4a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2zm0 4.2l-8 5-8-5V6l8 5 8-5v2.2z"/></svg>`
    },
    {
      attr: `data-open-sub="job_history"`,
      title: isBn ? "মাইক্রোজব হিস্ট্রি" : "Microjob History",
      sub: isBn ? "মাইক্রোজব থেকে ইনকাম" : "Income from microjobs",
      tone: "job",
      highlight: true,
      ico: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M8.2 7.2V5.1C8.2 3.85 9.2 2.85 10.45 2.85H13.55C14.8 2.85 15.8 3.85 15.8 5.1V7.2H14.1V5.25C14.1 4.85 13.78 4.55 13.4 4.55H10.6C10.22 4.55 9.9 4.85 9.9 5.25V7.2H8.2Z"/><path d="M4.6 6.8H19.4C20.84 6.8 22 7.96 22 9.4V10.6L12 14.3L2 10.6V9.4C2 7.96 3.16 6.8 4.6 6.8Z"/><path d="M2 12.1L12 15.8L22 12.1V17.2C22 18.64 20.84 19.8 19.4 19.8H4.6C3.16 19.8 2 18.64 2 17.2V12.1Z"/></svg>`
    },
    {
      attr: `data-open-sub="packages"`,
      title: isBn ? "রিসেলিং হিস্ট্রি" : "Reselling History",
      sub: isBn ? "প্রোডাক্ট রিসেলিং অর্ডার" : "Product reselling orders",
      tone: "resell",
      ico: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path fill="none" stroke="currentColor" stroke-width="2.0" stroke-linecap="round" stroke-linejoin="round" d="M2.3 4.2H5.2L7.2 14.1H18.9"/><path fill-rule="evenodd" d="M5.7 6.5H20.7L18.9 14.1H7.2ZM10.1 10.35L11.05 9.4L12.55 10.9L15.75 7.7L16.7 8.65L12.55 12.8Z"/><circle cx="9.3" cy="17.8" r="1.9" fill="none" stroke="currentColor" stroke-width="1.9"/><circle cx="16.8" cy="17.8" r="1.9" fill="none" stroke="currentColor" stroke-width="1.9"/></svg>`
    },
    {
      attr: `data-nav-tab="refer"`,
      title: isBn ? "রেফার হিস্ট্রি" : "Refer History",
      sub: isBn ? "রেফার কমিশন" : "Referral commission",
      tone: "refer",
      ico: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z"/></svg>`
    }
  ];

  return `
    <div class="nx-inc-page">
      <div class="nx-inc-head">
        <span class="nx-inc-head-ico" aria-hidden="true">
          <svg width="26" height="26" viewBox="0 0 24 24" fill="currentColor"><rect x="3" y="13" width="4.5" height="8" rx="1.6"/><rect x="9.75" y="9" width="4.5" height="12" rx="1.6"/><rect x="16.5" y="4" width="4.5" height="17" rx="1.6"/></svg>
        </span>
        <h1 class="nx-inc-head-title">${isBn ? "ইনকাম হিস্ট্রি" : "Income History"}</h1>
      </div>

      <section class="nx-inc-hero">
        <div class="nx-inc-hero-lbl">${isBn ? "সর্বমোট আয়" : "Total Income"}</div>
        <div class="nx-inc-hero-val nx-num">${totalIncStr}</div>
      </section>

      <div class="nx-inc-list">
        ${items.map((item) => `
          <button type="button" class="nx-inc-card" ${item.attr}>
            <span class="nx-inc-badge is-${item.tone}" aria-hidden="true">${item.ico}</span>
            <span class="nx-inc-meta">
              <strong class="nx-inc-title">${item.title}</strong>
              <span class="nx-inc-sub">${item.sub}</span>
            </span>
            <span class="nx-inc-chevron ${item.highlight ? "is-pink" : ""}" aria-hidden="true">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 6 15 12 9 18"/></svg>
            </span>
          </button>
        `).join("")}
      </div>

      ${state.userPackages.length ? `
        <div class="nx-inc-subsec">
          <h2 class="nx-inc-subsec-title">${isBn ? "আমার সক্রিয় প্রোডাক্ট" : "My Active Products"}</h2>
          ${state.userPackages.map(activePkgCardHtml).join("")}
        </div>
      ` : ""}
    </div>
  `;
}

// ---------- BONUS TAB (Exact Screenshot Match: Hero + Daily Quiz + Refer Bonus) ----------
const DAILY_QUIZ_BANK = [
  { q: "বাংলাদেশের রাজধানী কোনটি?", opts: ["চট্টগ্রাম", "ঢাকা", "সিলেট", "রাজশাহী"], ans: 1 },
  { q: "এক বছরে কতটি মাস থাকে?", opts: ["১০টি", "১১টি", "১২টি", "১৩টি"], ans: 2 },
  { q: "সূর্য কোন দিকে উদিত হয়?", opts: ["পশ্চিম", "উত্তর", "দক্ষিণ", "পূর্ব"], ans: 3 },
  { q: "বাংলাদেশের মুদ্রার নাম কী?", opts: ["রুপি", "টাকা", "ডলার", "দিনার"], ans: 1 },
  { q: "সাত দিনের এক সপ্তাহে প্রথম দিন কোনটি?", opts: ["রবিবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার"], ans: 0 },
  { q: "পানির রাসায়নিক সংকেত কোনটি?", opts: ["CO₂", "H₂O", "O₂", "NaCl"], ans: 1 },
  { q: "বাংলাদেশের জাতীয় ফুল কোনটি?", opts: ["গোলাপ", "জবা", "শাপলা", "কদম"], ans: 2 },
  { q: "৫ × ৬ কত হয়?", opts: ["২৫", "৩০", "৩৫", "৪০"], ans: 1 },
  { q: "বাংলাদেশের জাতীয় ফল কোনটি?", opts: ["আম", "কাঁঠাল", "কলা", "লিচু"], ans: 1 },
  { q: "পৃথিবীতে কয়টি মহাদেশ আছে?", opts: ["৫টি", "৬টি", "৭টি", "৮টি"], ans: 2 },
  { q: "বাংলাদেশের জাতীয় পাখি কোনটি?", opts: ["ময়ূর", "দোয়েল", "কাক", "টিয়া"], ans: 1 },
  { q: "১ ঘণ্টায় কত মিনিট?", opts: ["৩০", "৪৫", "৬০", "৯০"], ans: 2 },
  { q: "রামধনুতে কয়টি রং থাকে?", opts: ["৫টি", "৬টি", "৭টি", "৮টি"], ans: 2 },
  { q: "বাংলাদেশের জাতীয় মাছ কোনটি?", opts: ["রুই", "কাতলা", "ইলিশ", "পাঙ্গাস"], ans: 2 },
  { q: "১০০ পয়সায় কত টাকা?", opts: ["১ টাকা", "২ টাকা", "৫ টাকা", "১০ টাকা"], ans: 0 },
  { q: "মানবদেহে কয়টি চোখ থাকে?", opts: ["১টি", "২টি", "৩টি", "৪টি"], ans: 1 },
  { q: "বাংলাদেশের বিজয় দিবস কবে?", opts: ["২১ ফেব্রুয়ারি", "২৬ মার্চ", "১৬ ডিসেম্বর", "১৪ এপ্রিল"], ans: 2 },
  { q: "আকাশের রং সাধারণত কেমন?", opts: ["লাল", "নীল", "হলুদ", "সবুজ"], ans: 1 },
  { q: "১২ + ১৮ কত হয়?", opts: ["২৮", "৩০", "৩২", "৩৪"], ans: 1 },
  { q: "গাছের পাতার রং সবুজ হয় কিসের জন্য?", opts: ["ক্লোরোফিল", "আয়রন", "ক্যালসিয়াম", "পানি"], ans: 0 }
];

function getTodayQuizQuestions(dateStr) {
  let seed = 0;
  for (let i = 0; i < dateStr.length; i++) seed = (seed * 31 + dateStr.charCodeAt(i)) % 997;
  const picks = [];
  const used = new Set();
  for (let k = 0; k < 5; k++) {
    let idx = (seed + k * 7) % DAILY_QUIZ_BANK.length;
    while (used.has(idx)) idx = (idx + 1) % DAILY_QUIZ_BANK.length;
    used.add(idx);
    picks.push(DAILY_QUIZ_BANK[idx]);
  }
  return picks;
}

function getYesterdayDateStr(dateStr) {
  const [y, m, d] = dateStr.split("-").map((n) => parseInt(n, 10));
  const dt = new Date(Date.UTC(y, m - 1, d));
  dt.setUTCDate(dt.getUTCDate() - 1);
  return dt.toISOString().slice(0, 10);
}

function getCheckInStatus(p, today) {
  const lastDate = String(p?.checkInLastDate || "");
  const streak = Math.max(0, Math.min(7, Number(p?.checkInStreak || 0)));
  const yesterday = getYesterdayDateStr(today);
  if (lastDate === today) {
    const doneCount = Math.max(1, streak || 1);
    return { claimedToday: true, completedCount: doneCount, nextStreak: doneCount >= 7 ? 1 : doneCount + 1, nextRewardPoisha: doneCount === 6 ? 100 : 10 };
  }
  if (lastDate === yesterday && streak >= 1 && streak < 7) {
    const next = streak + 1;
    return { claimedToday: false, completedCount: streak, nextStreak: next, nextRewardPoisha: next === 7 ? 100 : 10 };
  }
  return { claimedToday: false, completedCount: 0, nextStreak: 1, nextRewardPoisha: 10 };
}

function getTotalBonusEarnedPoisha() {
  const p = state.profile || {};
  const quizPoisha = Number(p.quizTotalPoisha || 0);
  const checkInPoisha = Number(p.checkInTotalPoisha || 0);
  const txBonusPoisha = (state.transactions || [])
    .filter((t) => t.status === "COMPLETED" && ["REFERRAL", "SPIN_WIN", "SCRATCH_WIN"].includes(t.method))
    .reduce((sum, t) => sum + Number(t.amount || 0) * 100 + Number(t.amountPoisha || 0), 0);
  return Math.max(0, quizPoisha + checkInPoisha + txBonusPoisha);
}

function renderBonusView() {
  const isBn = state.lang !== "en";
  const p = state.profile || {};
  const wp = { ...state.appConfig, ...state.webPublic };
  const refPct = Number(wp.referralCommissionPercent ?? 10);
  const today = todayDateStr();
  const playedToday = p.quizLastDate === today;
  const bonusPoisha = getTotalBonusEarnedPoisha();
  const bonusBdtStr = (bonusPoisha / 100).toFixed(2);
  const chk = getCheckInStatus(p, today);
  const nextRewardLabel = (chk.nextRewardPoisha / 100).toFixed(2);

  const dayTiles = [1, 2, 3, 4, 5, 6, 7].map((day) => {
    const isDone = day <= chk.completedCount;
    const isDay7 = day === 7;
    const amt = isDay7 ? "৳1.00" : "৳0.10";
    return `
      <div class="nx-chk-tile ${isDone ? "is-done" : (isDay7 ? "is-day7" : "")}">
        <div class="nx-chk-top">${isDone ? APK_SVG.checkWhite : day}</div>
        <div class="nx-chk-amt">${amt}</div>
      </div>
    `;
  }).join("");

  return `
    <div class="nx-bonus-page">
      ${state.checkInBanner ? `
        <div class="nx-chk-alert" role="status">
          <span class="nx-chk-alert-ico" aria-hidden="true">${APK_SVG.checkWhite}</span>
          <span class="nx-chk-alert-txt">${escapeHtml(state.checkInBanner)}</span>
          <button type="button" class="nx-chk-alert-close" id="nx-checkin-banner-close" aria-label="বন্ধ করুন">×</button>
        </div>
      ` : ""}

      <div class="nx-bonus-hero">
        <h1 class="nx-bonus-hero-title">${isBn ? "বোনাস" : "Bonus"}</h1>
        <p class="nx-bonus-hero-sub">${isBn ? "কুইজ খেলুন, বন্ধু আনুন" : "Play quiz, invite friends"}</p>
        <div class="nx-bonus-hero-earned">${isBn ? `এ পর্যন্ত পেয়েছেন ৳${bonusBdtStr}` : `Earned so far ৳${bonusBdtStr}`}</div>
      </div>

      <section class="nx-bonus-card nx-checkin-card">
        <div class="nx-bonus-card-head">
          <span class="nx-bonus-icon-wrap" aria-hidden="true">${APK_SVG.calendarCheck}</span>
          <h2 class="nx-bonus-card-title">${isBn ? "ডেইলি চেক-ইন" : "Daily Check-In"}</h2>
        </div>
        <p class="nx-bonus-card-desc">
          ${isBn
            ? "টানা ৭ দিন এলে ৭ম দিনে ৳1.00। একদিন বাদ গেলে আবার ১ম দিন থেকে শুরু।"
            : "Check in 7 days in a row for ৳1.00 on day 7. Missing a day resets to day 1."}
        </p>
        <div class="nx-checkin-grid">${dayTiles}</div>
        <button type="button" id="claim-daily-checkin-btn" class="nx-checkin-btn ${chk.claimedToday ? "is-done" : ""}" ${chk.claimedToday ? "disabled" : ""}>
          ${chk.claimedToday
            ? (isBn ? "আজকের চেক-ইন নেওয়া হয়েছে" : "Today's Check-In Claimed")
            : (isBn ? `চেক-ইন করুন (+৳${nextRewardLabel})` : `Check In (+৳${nextRewardLabel})`)}
        </button>
      </section>

      <section class="nx-bonus-card">
        <div class="nx-bonus-card-head">
          <span class="nx-bonus-icon-wrap" aria-hidden="true">${APK_SVG.quizBadge}</span>
          <h2 class="nx-bonus-card-title">${isBn ? "ডেইলি কুইজ" : "Daily Quiz"}</h2>
        </div>
        <p class="nx-bonus-card-desc">
          ${isBn
            ? "৫টি সহজ প্রশ্ন, প্রতিটি ঠিক উত্তরে ৳0.05। খেলতে কোনো টাকা লাগে না।"
            : "5 easy questions, ৳0.05 for every correct answer. Completely free to play."}
        </p>
        <button type="button" id="start-daily-quiz-btn" class="nx-bonus-btn nx-bonus-btn-pink ${playedToday ? "is-done" : ""}" ${playedToday ? "disabled" : ""}>
          ${playedToday
            ? (isBn ? "আজকের কুইজ সম্পন্ন ✓" : "Today's Quiz Done ✓")
            : (isBn ? "কুইজ শুরু করুন" : "Start Quiz")}
        </button>
      </section>

      <section class="nx-bonus-card">
        <div class="nx-bonus-card-head">
          <span class="nx-bonus-icon-wrap nx-bonus-share-icon" aria-hidden="true">${APK_SVG.share}</span>
          <h2 class="nx-bonus-card-title">${isBn ? "রেফার বোনাস" : "Refer Bonus"}</h2>
        </div>
        <p class="nx-bonus-card-desc">
          ${isBn
            ? `বন্ধু যতবার ডিপোজিট করবে, আপনি তার ${refPct}% পাবেন।`
            : `Whenever your friend deposits, you earn ${refPct}% commission.`}
        </p>
        <button type="button" class="nx-bonus-btn nx-bonus-btn-blue" data-nav-tab="refer">
          ${isBn ? "বন্ধুকে রেফার করুন" : "Refer a Friend"}
        </button>
      </section>
    </div>
  `;
}

async function handleClaimDailyCheckIn(btn) {
  const isBn = state.lang !== "en";
  const p = state.profile || {};
  const today = todayDateStr();
  const chk = getCheckInStatus(p, today);
  if (chk.claimedToday) return;
  if (btn) btn.disabled = true;
  const rewardPoisha = chk.nextRewardPoisha;
  const rewardStr = (rewardPoisha / 100).toFixed(2);
  const balTotal = Number(p.balance || 0) * 100 + Number(p.balancePoisha || 0) + rewardPoisha;
  const incTotal = Number(p.totalIncome || 0) * 100 + Number(p.totalIncomePoisha || 0) + rewardPoisha;
  const nextTotal = Number(p.checkInTotalPoisha || 0) + rewardPoisha;
  const txId = `checkin_${state.user.uid}_${today}`;

  try {
    const batch = writeBatch(db);
    batch.update(doc(db, "users", state.user.uid), {
      balance: Math.floor(balTotal / 100),
      balancePoisha: balTotal % 100,
      totalIncome: Math.floor(incTotal / 100),
      totalIncomePoisha: incTotal % 100,
      checkInLastDate: today,
      checkInStreak: chk.nextStreak,
      checkInTotalPoisha: nextTotal,
      updatedAt: serverTimestamp()
    });
    batch.set(doc(db, "transactions", txId), {
      userId: state.user.uid,
      type: "EARNING",
      amount: Math.floor(rewardPoisha / 100),
      amountPoisha: rewardPoisha % 100,
      title: isBn ? "ডেইলি চেক-ইন বোনাস" : "Daily Check-In Bonus",
      description: isBn ? `দিন ${chk.nextStreak}/7 চেক-ইন` : `Day ${chk.nextStreak}/7 check-in`,
      method: "DAILY_CHECKIN",
      referenceId: txId,
      status: "COMPLETED",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    await batch.commit();
    state.checkInBanner = isBn
      ? `চেক-ইন হয়েছে! ৳${rewardStr} ব্যালেন্সে যোগ হয়েছে।`
      : `Checked in! ৳${rewardStr} added to your balance.`;
    showToast(state.checkInBanner);
    renderApp();
  } catch (err) {
    if (btn) btn.disabled = false;
    showToast(err?.message || (isBn ? "চেক-ইন করতে সমস্যা হয়েছে।" : "Could not check in."), true);
  }
}

function renderDailyQuizView() {
  const isBn = state.lang !== "en";
  const p = state.profile || {};
  const today = todayDateStr();
  const questions = getTodayQuizQuestions(today);
  const alreadyDone = p.quizLastDate === today;

  if (!Array.isArray(state.quizAnswers) || state.quizAnswers.length !== 5) {
    state.quizAnswers = [null, null, null, null, null];
  }

  return `
    <div class="nx-dq-page">
      <button type="button" class="nx-dq-back-pill" data-nav-tab="bonus">
        <span aria-hidden="true">←</span>
        <span>${isBn ? "বোনাস পেজ" : "Bonus Page"}</span>
      </button>

      <div class="nx-bonus-hero nx-dq-hero">
        <h1 class="nx-bonus-hero-title">${isBn ? "ডেইলি কুইজ" : "Daily Quiz"}</h1>
        <p class="nx-bonus-hero-sub">${isBn ? "সব উত্তর দিয়ে একবারে জমা দিন" : "Answer all and submit together"}</p>
        <div class="nx-bonus-hero-earned">${isBn ? "প্রতি ঠিক উত্তরে ৳0.05" : "৳0.05 per correct answer"}</div>
      </div>

      ${alreadyDone ? `
        <section class="nx-bonus-card" style="text-align:center;">
          <div style="font-size:2.4rem;line-height:1;">✅</div>
          <h2 class="nx-bonus-card-title" style="justify-content:center;">${isBn ? "আজকের কুইজ সম্পন্ন হয়েছে!" : "Today's Quiz Completed!"}</h2>
          <p class="nx-bonus-card-desc">${isBn ? "আগামীকাল আবার নতুন ৫টি প্রশ্ন নিয়ে খেলতে পারবেন।" : "Come back tomorrow for 5 new questions."}</p>
          <button type="button" class="nx-bonus-btn nx-bonus-btn-pink" data-nav-tab="bonus">${isBn ? "বোনাস পেজে ফিরে যান" : "Back to Bonus"}</button>
        </section>
      ` : `
        <div class="nx-dq-list">
          ${questions.map((q, qIdx) => `
            <section class="nx-dq-card" id="nx-dq-card-${qIdx}">
              <h2 class="nx-dq-q">${qIdx + 1}. ${escapeHtml(q.q)}</h2>
              <div class="nx-dq-opts">
                ${q.opts.map((opt, optIdx) => {
                  const selected = state.quizAnswers[qIdx] === optIdx;
                  return `
                    <button type="button" class="nx-dq-opt ${selected ? "is-selected" : ""}" data-dq-q="${qIdx}" data-dq-opt="${optIdx}" aria-pressed="${selected ? "true" : "false"}">
                      <span class="nx-dq-radio" aria-hidden="true"></span>
                      <span class="nx-dq-opt-text">${escapeHtml(opt)}</span>
                    </button>
                  `;
                }).join("")}
              </div>
            </section>
          `).join("")}
        </div>

        <button type="button" id="submit-daily-quiz-btn" class="nx-bonus-btn nx-bonus-btn-pink nx-dq-submit-btn">
          ${isBn ? "উত্তর জমা দিন" : "Submit Answers"}
        </button>
      `}
    </div>
  `;
}

async function handleSubmitDailyQuiz(btn) {
  const isBn = state.lang !== "en";
  const p = state.profile || {};
  const today = todayDateStr();
  if (p.quizLastDate === today) {
    showToast(isBn ? "আজকের কুইজ ইতোমধ্যে শেষ করেছেন!" : "Already completed today!");
    goTab("bonus");
    return;
  }
  const missingIdx = (state.quizAnswers || []).findIndex((v) => v === null || v === undefined);
  if (missingIdx !== -1) {
    showToast(isBn ? `অনুগ্রহ করে ${missingIdx + 1} নম্বর প্রশ্নের উত্তর দিন।` : `Please answer question ${missingIdx + 1}.`, true);
    document.getElementById(`nx-dq-card-${missingIdx}`)?.scrollIntoView({ behavior: "smooth", block: "center" });
    return;
  }
  if (btn) btn.disabled = true;
  const questions = getTodayQuizQuestions(today);
  let correctCount = 0;
  questions.forEach((q, idx) => {
    if (state.quizAnswers[idx] === q.ans) correctCount += 1;
  });
  await finishDailyQuiz(today, correctCount);
  if (btn) btn.disabled = false;
}

async function finishDailyQuiz(today, correctCount) {
  const isBn = state.lang !== "en";
  const p = state.profile || {};
  const rewardPoisha = Math.max(0, Math.min(25, correctCount * 5));
  const rewardStr = (rewardPoisha / 100).toFixed(2);
  const balTotal = Number(p.balance || 0) * 100 + Number(p.balancePoisha || 0) + rewardPoisha;
  const incTotal = Number(p.totalIncome || 0) * 100 + Number(p.totalIncomePoisha || 0) + rewardPoisha;
  const nextQuizTotal = Number(p.quizTotalPoisha || 0) + rewardPoisha;
  const txId = `quiz_${state.user.uid}_${today}`;

  openModal(`
    <div class="nx-quiz-done">
      <div class="nx-quiz-done-badge">${correctCount >= 3 ? "🎉" : "👏"}</div>
      <h3>${isBn ? "কুইজ সম্পন্ন হয়েছে!" : "Quiz Complete!"}</h3>
      <p>${isBn ? `আপনি ৫টির মধ্যে <strong>${correctCount}টি</strong> সঠিক উত্তর দিয়েছেন।` : `You got <strong>${correctCount}</strong> out of 5 right.`}</p>
      <div class="nx-quiz-reward-box">${isBn ? `অর্জিত বোনাস: ৳${rewardStr}` : `Bonus Earned: ৳${rewardStr}`}</div>
      <div id="nx-quiz-save-status" class="nx-quiz-save-status">${isBn ? "ব্যালেন্সে যোগ হচ্ছে..." : "Crediting balance..."}</div>
      <button type="button" class="nx-bonus-btn nx-bonus-btn-pink" id="nx-quiz-ok-btn" disabled>${isBn ? "ঠিক আছে" : "OK"}</button>
    </div>
  `);
  document.getElementById("nx-quiz-ok-btn")?.addEventListener("click", () => {
    closeModal();
    goTab("bonus");
  });

  try {
    const batch = writeBatch(db);
    batch.update(doc(db, "users", state.user.uid), {
      balance: Math.floor(balTotal / 100),
      balancePoisha: balTotal % 100,
      totalIncome: Math.floor(incTotal / 100),
      totalIncomePoisha: incTotal % 100,
      quizLastDate: today,
      quizTotalPoisha: nextQuizTotal,
      updatedAt: serverTimestamp()
    });
    if (rewardPoisha > 0) {
      batch.set(doc(db, "transactions", txId), {
        userId: state.user.uid,
        type: "EARNING",
        amount: 0,
        amountPoisha: rewardPoisha,
        title: isBn ? "ডেইলি কুইজ বোনাস" : "Daily Quiz Bonus",
        description: isBn ? `${correctCount}/5 সঠিক উত্তর` : `${correctCount}/5 correct answers`,
        method: "DAILY_QUIZ",
        referenceId: txId,
        status: "COMPLETED",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    }
    await batch.commit();
    state.quizAnswers = [null, null, null, null, null];
    const stEl = document.getElementById("nx-quiz-save-status");
    if (stEl) stEl.textContent = rewardPoisha > 0
      ? (isBn ? `৳${rewardStr} মূল ব্যালেন্সে যোগ হয়েছে!` : `৳${rewardStr} added to your balance!`)
      : (isBn ? "আগামীকাল আবার চেষ্টা করুন!" : "Try again tomorrow!");
    showToast(rewardPoisha > 0 ? (isBn ? `ডেইলি কুইজ বোনাস ৳${rewardStr} যোগ হয়েছে!` : `Earned ৳${rewardStr}!`) : (isBn ? "আজকের কুইজ সম্পন্ন হয়েছে।" : "Quiz completed."));
  } catch (err) {
    const stEl = document.getElementById("nx-quiz-save-status");
    if (stEl) stEl.textContent = err?.message || (isBn ? "বোনাস সংরক্ষণে সমস্যা হয়েছে।" : "Could not save bonus.");
  } finally {
    const okBtn = document.getElementById("nx-quiz-ok-btn");
    if (okBtn) okBtn.disabled = false;
  }
}

// ---------- MY JOBS (Exact Screenshot-Matched Micro Jobs View) ----------
function renderJobsView() {
  const isBn = state.lang !== "en";
  const q = state.jobSearch.trim().toLowerCase();
  const cat = state.jobCategory;
  const submittedJobIds = new Set((state.mySubmissions || []).map((s) => s.jobId));
  const jobs = state.microJobs.filter((j) => {
    if (cat !== "ALL" && j.category !== cat) return false;
    if (q && !(`${j.title} ${j.description}`.toLowerCase().includes(q))) return false;
    return (j.completedSpots || 0) < (j.totalSpots || 0);
  });

  const catOptions = Object.entries(JOB_CATEGORIES)
    .map(([k, lbl]) => {
      const label = k === "ALL" ? (isBn ? "সব ক্যাটাগরি" : "All Categories") : (k === "OTHER" ? (isBn ? "অন্যান্য" : "Other") : lbl);
      return `<option value="${k}" ${cat === k ? "selected" : ""}>${label}</option>`;
    })
    .join("");

  return `
    <div class="mj-page-sheet">
      <button type="button" class="mj-history-bar" data-open-sub="job_history">
        <span class="mj-history-ico" aria-hidden="true">${APK_SVG.clockDashed}</span>
        <span>${isBn ? "কাজের হিস্ট্রি দেখুন" : "View Job History"}</span>
      </button>

      <div class="mj-filter-card">
        <div class="mj-search-row">
          <input type="search" id="job-search-input" class="mj-search-input" placeholder="${isBn ? "কাজ খুঁজুন..." : "Search jobs..."}" value="${escapeHtml(state.jobSearch)}" autocomplete="off" />
          <button type="button" id="job-search-btn" class="mj-search-btn" aria-label="${isBn ? "খুঁজুন" : "Search"}">
            ${APK_SVG.search}
          </button>
        </div>
        <div class="mj-select-wrap">
          <select id="job-cat-select" class="mj-cat-select" aria-label="${isBn ? "ক্যাটাগরি নির্বাচন করুন" : "Select category"}">${catOptions}</select>
          <span class="mj-select-chevron" aria-hidden="true">${APK_SVG.chevronDown}</span>
        </div>
      </div>

      <div class="mj-job-list">
        ${jobs.length ? jobs.map((job) => {
          const done = Number(job.completedSpots || 0);
          const total = Math.max(1, Number(job.totalSpots || 1));
          const left = Math.max(0, total - done);
          const pct = Math.min(100, Math.round((done / total) * 100));
          const rewardStr = `৳${Number(job.rewardPerSpot || 0).toFixed(2)}`;
          const spotsStr = isBn ? `${left} জন বাকি` : `${left} left`;
          const isSubmitted = submittedJobIds.has(job.id);
          return `
            <button type="button" class="job-card ${isSubmitted ? "is-done" : ""}" data-open-job="${escapeHtml(job.id)}">
              <span class="job-card-icon ${isSubmitted ? "is-done" : ""}" aria-hidden="true">${isSubmitted ? APK_SVG.checkCircle : APK_SVG.bolt}</span>
              <div class="job-card-body">
                <div class="job-card-title">${escapeHtml(job.title)}</div>
                <div class="job-card-meta">
                  <span class="reward-pill">${rewardStr}</span>
                  <span class="spots-text">${APK_SVG.userCircle}<span>${spotsStr}</span></span>
                  ${state.isAdmin && job.creatorRole === "USER"
                    ? `<span style="display:inline-flex;align-items:center;padding:2px 7px;border-radius:999px;background:#eff6ff;color:#1d4ed8;border:1px solid #bfdbfe;font-size:0.66rem;font-weight:800;">${isBn ? "ইউজার জব" : "User Job"}</span>`
                    : ""}
                </div>
              </div>
              <div class="job-card-progress">
                <strong>${done} / ${total}</strong>
                <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
              </div>
            </button>
          `;
        }).join("") : `<div class="empty-state">${isBn ? "এই মুহূর্তে কোনো কাজ পাওয়া যায়নি।" : "No jobs available right now."}</div>`}
      </div>
    </div>
  `;
}

// ---------- Team System View (Exact Screenshot Match) ----------
const TEAM_TIERS = [
  { id: "TEAM_1", name: "TEAM 1", target: 10, pct: 1 },
  { id: "TEAM_2", name: "TEAM 2", target: 25, pct: 2 },
  { id: "TEAM_3", name: "TEAM 3", target: 50, pct: 3 },
  { id: "TEAM_4", name: "TEAM 4", target: 100, pct: 5 }
];

function getSavedActiveTeamId() {
  const uid = state.user?.uid || "guest";
  try { return localStorage.getItem(`nx_active_team_${uid}`) || ""; } catch { return ""; }
}

function setSavedActiveTeamId(teamId) {
  const uid = state.user?.uid || "guest";
  try {
    if (teamId) localStorage.setItem(`nx_active_team_${uid}`, teamId);
    else localStorage.removeItem(`nx_active_team_${uid}`);
  } catch {}
}

function renderTeamView() {
  const p = state.profile || {};
  const totalRefs = Math.max(Number(p.referralCount || 0), (state.referrals || []).length);
  const refCommSum = (state.referrals || []).reduce((acc, r) => acc + Number(r.commissionAmount || 0), 0);
  const txCommSum = (state.transactions || [])
    .filter((t) => t.method === "REFERRAL" && t.status === "COMPLETED")
    .reduce((acc, t) => acc + Number(t.amount || 0), 0);
  const totalComm = Math.max(refCommSum, txCommSum);
  const activeTeamId = getSavedActiveTeamId();
  const activeTeam = TEAM_TIERS.find((t) => t.id === activeTeamId && totalRefs >= t.target) || null;
  const wp = { ...state.appConfig, ...state.webPublic };
  const depCommPct = Number(wp.referralCommissionPercent ?? 10);

  const networkSvg = `<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 2a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5zm0 7v4m0 0-5 3m5-3 5 3m-5-3v0M5 17a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5zm14 0a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5zm-7 0a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5z"/></svg>`;
  const usersSvg = `<svg width="26" height="26" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5s-3 1.34-3 3 1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z"/></svg>`;
  const walletSvg = `<svg width="26" height="26" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M21 7H3a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h18a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2zm-1 7h-4a1.5 1.5 0 1 1 0-3h4v3zm1-9H3V3h18v2z"/></svg>`;
  const rosetteSvg = `<svg width="32" height="32" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 2l2.39 1.65 2.9-.24 1.12 2.68 2.68 1.12-.24 2.9L22.5 12l-1.65 2.39.24 2.9-2.68 1.12-1.12 2.68-2.9-.24L12 22.5l-2.39-1.65-2.9.24-1.12-2.68-2.68-1.12.24-2.9L1.5 12l1.65-2.39-.24-2.9 2.68-1.12 1.12-2.68 2.9.24L12 2zm0 5a5 5 0 1 0 0 10 5 5 0 0 0 0-10z"/></svg>`;
  const lockSvg = `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M18 8h-1V6a5 5 0 0 0-10 0v2H6a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V10a2 2 0 0 0-2-2zm-6 9a2 2 0 1 1 0-4 2 2 0 0 1 0 4zM9 8V6a3 3 0 0 1 6 0v2H9z"/></svg>`;
  const unlockSvg = `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M18 8h-1V6a5 5 0 0 0-9.9-1h2.02a3 3 0 0 1 5.88 1v2H6a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V10a2 2 0 0 0-2-2z"/></svg>`;

  return `
    <div class="tm-page">
      <div class="tm-hero">
        <div class="tm-badge-pill">${networkSvg}<span>টিম নেটওয়ার্ক</span></div>
        <h1>মাই <span>টিম সিস্টেম</span></h1>
        <p>আপনার রেফারেল নেটওয়ার্ক তৈরি করুন এবং লাইফটাইম কমিশন উপভোগ করুন!</p>
      </div>

      <div class="tm-info-card">
        <div class="tm-info-circle">i</div>
        <div>
          <h3>কীভাবে কাজ করে?</h3>
          <p>আপনি যতজনকে রেফার করবেন তার উপর ভিত্তি করে আপনি একটি নির্দিষ্ট টিমে যুক্ত হতে পারবেন। অন্য টিমে পরিবর্তন করলে আগের টিমটি অটোমেটিক রিমুভ হয়ে যাবে। আপনার রেফারে কেউ ডিপোজিট করলে <strong>${depCommPct}% অটোমেটিক বোনাস</strong> পাবেন।</p>
        </div>
      </div>

      <div class="tm-stats-row">
        <div class="tm-stat-card">
          <div class="tm-stat-icon pink">${usersSvg}</div>
          <div class="tm-stat-val">${totalRefs}</div>
          <div class="tm-stat-lbl">মোট রেফারেল</div>
        </div>
        <div class="tm-stat-card">
          <div class="tm-stat-icon green">${walletSvg}</div>
          <div class="tm-stat-val green">৳${totalComm.toFixed(2)}</div>
          <div class="tm-stat-lbl">টিম কমিশন আয়</div>
        </div>
      </div>

      <div class="tm-active-card">
        <div class="tm-active-circle">${rosetteSvg}</div>
        <h2>${activeTeam ? escapeHtml(activeTeam.name) : "কোনো টিমে নেই"}</h2>
        <p>অ্যাক্টিভ টিম${activeTeam ? ` • ⚡ ${activeTeam.pct}% বোনাস` : ""}</p>
      </div>

      <div class="tm-section-title">
        <span class="tm-section-bar"></span>
        <span>টিমসমূহ আনলক করুন</span>
      </div>

      ${TEAM_TIERS.map((tier) => {
        const unlocked = totalRefs >= tier.target;
        const isActive = activeTeam?.id === tier.id;
        const pctWidth = Math.min(100, Math.round((totalRefs / tier.target) * 100));
        const need = Math.max(0, tier.target - totalRefs);
        return `
          <div class="tm-tier-card ${unlocked ? "unlocked" : ""} ${isActive ? "active-tier" : ""}">
            <div class="tm-tier-head">
              <div class="tm-tier-name" style="color:${unlocked ? "#0f172a" : "#64748b"};">
                <span style="color:${unlocked ? "#059669" : "#64748b"};display:inline-flex;">${unlocked ? unlockSvg : lockSvg}</span>
                <span>${tier.name}</span>
              </div>
              <span class="tm-tier-pct">⚡ ${tier.pct}%</span>
            </div>

            <div class="tm-prog-box">
              <div class="tm-prog-labels">
                <span>রেফার: <span class="cur">${totalRefs}</span></span>
                <span>টার্গেট: ${tier.target}</span>
              </div>
              <div class="tm-prog-track"><div class="tm-prog-fill" style="width:${pctWidth}%"></div></div>
            </div>

            <div class="tm-need-pill ${unlocked ? "ok" : ""}">
              ${unlocked ? `অভিনন্দন! ${tier.name} আনলক হয়েছে` : `আরও ${need} জন রেফার প্রয়োজন`}
            </div>

            ${isActive ? `
              <button type="button" class="tm-action-btn joined" disabled>✓ অ্যাক্টিভ টিম</button>
            ` : unlocked ? `
              <button type="button" class="tm-action-btn join" data-tm-join="${tier.id}">${tier.name} এ যুক্ত হন</button>
            ` : `
              <button type="button" class="tm-action-btn locked" disabled>${lockSvg}<span>লক করা আছে</span></button>
            `}
          </div>
        `;
      }).join("")}

      <button type="button" class="jp-primary-btn" data-nav-tab="refer" style="margin-top:4px;">আমার রেফারেল লিংক শেয়ার করুন</button>
    </div>
  `;
}

// ---------- Daily & Monthly Top Referrer Leaderboard (Exact Screenshot Match) ----------
function getMonthlyCountdownParts() {
  const now = new Date();
  const nextMonth = new Date(now.getFullYear(), now.getMonth() + 1, 1, 0, 0, 0, 0);
  const diff = Math.max(0, nextMonth.getTime() - now.getTime());
  const days = Math.floor(diff / 86400000);
  const hours = Math.floor((diff % 86400000) / 3600000);
  const mins = Math.floor((diff % 3600000) / 60000);
  const secs = Math.floor((diff % 60000) / 1000);
  return {
    days: String(days).padStart(2, "0"),
    hours: String(hours).padStart(2, "0"),
    mins: String(mins).padStart(2, "0"),
    secs: String(secs).padStart(2, "0")
  };
}

function startDailyMonthlyTimer() {
  if (window.__dmCountdownTimer) clearInterval(window.__dmCountdownTimer);
  const tick = () => {
    const dEl = document.getElementById("dm-cd-days");
    const hEl = document.getElementById("dm-cd-hours");
    const mEl = document.getElementById("dm-cd-mins");
    const sEl = document.getElementById("dm-cd-secs");
    if (!dEl) {
      if (window.__dmCountdownTimer) {
        clearInterval(window.__dmCountdownTimer);
        window.__dmCountdownTimer = null;
      }
      return;
    }
    const cd = getMonthlyCountdownParts();
    dEl.textContent = cd.days;
    hEl.textContent = cd.hours;
    mEl.textContent = cd.mins;
    sEl.textContent = cd.secs;
  };
  tick();
  window.__dmCountdownTimer = setInterval(tick, 1000);
}

function renderDailyMonthlyView() {
  const cd = getMonthlyCountdownParts();
  const p = state.profile || {};
  const myRefs = Math.max(Number(p.referralCount || 0), (state.referrals || []).length);

  // Build real ranked top 3 list without fabricated users
  let ranked = [];
  if (state.isAdmin && Array.isArray(state.adminUsers) && state.adminUsers.length) {
    ranked = [...state.adminUsers]
      .filter((u) => Number(u.referralCount || 0) > 0)
      .sort((a, b) => Number(b.referralCount || 0) - Number(a.referralCount || 0))
      .slice(0, 3)
      .map((u) => ({ name: String(u.name || "Member"), count: Number(u.referralCount || 0), avatar: safeDataImage(u.photoBase64) || "" }));
  } else if (myRefs > 0) {
    ranked = [{ name: String(p.name || "আপনি"), count: myRefs, avatar: safeDataImage(p.photoBase64) || "" }];
  }

  const slot = (idx, prize) => ranked[idx] || { name: "খালি আছে", count: 0, avatar: "", prize };
  const s1 = { ...slot(0, "৳500"), prize: "৳500" };
  const s2 = { ...slot(1, "৳200"), prize: "৳200" };
  const s3 = { ...slot(2, "৳100"), prize: "৳100" };

  const avatarHtml = (s, cls) => {
    const ch = escapeHtml((s.name || "?").trim().charAt(0).toUpperCase());
    if (s.avatar) {
      return `<div class="dm-pod-avatar ${cls}"><img src="${s.avatar}" alt="${escapeHtml(s.name)}" /></div>`;
    }
    return `<div class="dm-pod-avatar ${cls}">${ch}</div>`;
  };

  return `
    <div class="dm-page">
      <button type="button" class="jd-back-pill" data-nav-tab="profile">← প্রোফাইলে ফিরে যান</button>

      <div class="dm-hero">
        <h1>মাসের সেরা রেফারার 🏆</h1>
        <div class="dm-hero-sub">প্রতি মাসে সেরা ৩ জন পাবেন</div>
        <div class="dm-hero-prize">৳500, ৳200 ও ৳100 বোনাস!</div>

        <div class="dm-countdown">
          <div class="dm-cd-box"><strong id="dm-cd-days">${cd.days}</strong><span>দিন</span></div>
          <div class="dm-cd-box"><strong id="dm-cd-hours">${cd.hours}</strong><span>ঘণ্টা</span></div>
          <div class="dm-cd-box"><strong id="dm-cd-mins">${cd.mins}</strong><span>মিনিট</span></div>
          <div class="dm-cd-box"><strong id="dm-cd-secs">${cd.secs}</strong><span>সেকেন্ড</span></div>
        </div>

        <div class="dm-hero-note">মাসের ১ তারিখে বোনাস নিজে থেকেই বিজয়ীর ব্যালেন্সে চলে যাবে, আর নতুন করে গোনা শুরু হবে।</div>
      </div>

      <div class="dm-podium">
        <div class="dm-pod-col">
          ${avatarHtml(s2, "second")}
          <div class="dm-pod-name">${escapeHtml(s2.name)}</div>
          <div class="dm-pod-pillar second">
            <div class="dm-pod-rank">২য়</div>
            <div class="dm-pod-count">${s2.count}</div>
            <div class="dm-pod-ref-lbl">রেফার</div>
            <div class="dm-pod-prize">${s2.prize}</div>
          </div>
        </div>

        <div class="dm-pod-col">
          ${avatarHtml(s1, "first")}
          <div class="dm-pod-name">${escapeHtml(s1.name)}</div>
          <div class="dm-pod-pillar first">
            <div class="dm-pod-rank">১ম</div>
            <div class="dm-pod-count">${s1.count}</div>
            <div class="dm-pod-ref-lbl">রেফার</div>
            <div class="dm-pod-prize">${s1.prize}</div>
          </div>
        </div>

        <div class="dm-pod-col">
          ${avatarHtml(s3, "third")}
          <div class="dm-pod-name">${escapeHtml(s3.name)}</div>
          <div class="dm-pod-pillar third">
            <div class="dm-pod-rank">৩য়</div>
            <div class="dm-pod-count">${s3.count}</div>
            <div class="dm-pod-ref-lbl">রেফার</div>
            <div class="dm-pod-prize">${s3.prize}</div>
          </div>
        </div>
      </div>

      <div class="dm-my-card">
        <div>
          <div style="font-size:0.82rem;font-weight:700;color:#64748b;">আপনার বর্তমান রেফার</div>
          <strong style="font-size:1.3rem;font-weight:900;color:#ec0f65;">${myRefs} জন</strong>
        </div>
        <button type="button" class="jp-new-btn" data-nav-tab="refer">রেফার করুন</button>
      </div>
    </div>
  `;
}

function renderJobDetailView() {
  const job = state.selectedJob;
  if (!job) return renderJobsView();

  const steps = Array.isArray(job.proofSteps) && job.proofSteps.length
    ? job.proofSteps.slice(0, 5)
    : ["সাবস্ক্রাইব করে স্ক্রিনশট দেন"];
  const proofTypes = Array.isArray(job.proofTypes) ? job.proofTypes : [];
  const alreadySubmitted = state.mySubmissions.find((s) => s.jobId === job.id);
  const isOwnUserJob = job.creatorRole === "USER" && job.creatorUid === state.user.uid;
  const actionUrl = safeUrl(job.actionUrl);
  const sampleImg = safeDataImage(job.sampleImageBase64);

  const totalSpots = Math.max(0, Number(job.totalSpots || 0));
  const doneSpots = Math.max(0, Number(job.completedSpots || 0));
  const reward = Number(job.rewardPerSpot || 0);
  const rawCat = String(job.category || "OTHER").toUpperCase();
  const catLabel = rawCat === "YOUTUBE" ? "Youtube"
    : rawCat === "FACEBOOK" ? "Facebook"
    : rawCat === "TIKTOK" ? "TikTok"
    : rawCat === "TELEGRAM" ? "Telegram"
    : rawCat === "WHATSAPP" ? "WhatsApp"
    : rawCat === "SIGNUP" ? "Sign Up"
    : (JOB_CATEGORIES[rawCat] || job.category || "Other");

  const docIconSvg = `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8l-6-6zm2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z"/></svg>`;
  const cloudUpSvg = `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M19.35 10.04A7.49 7.49 0 0 0 12 4C9.11 4 6.6 5.64 5.35 8.04A5.994 5.994 0 0 0 0 14c0 3.31 2.69 6 6 6h13c2.76 0 5-2.24 5-5 0-2.64-2.05-4.78-4.65-4.96zM14 13v4h-4v-4H7l5-5 5 5h-3z"/></svg>`;
  const sendPlaneSvg = `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M2.01 21 23 12 2.01 3 2 10l15 2-15 2z"/></svg>`;

  return `
    <div class="jd-page">
      ${state.returnToAdminJobs && state.isAdmin
        ? `<button type="button" class="jd-back-pill" data-back-admin-jobs>← অ্যাডমিন জবসে ফিরে যান</button>`
        : `<button type="button" class="jd-back-pill" data-nav-tab="jobs">← জব লিস্টে ফিরে যান</button>`}

      <div class="jd-card">
        <div class="jd-stats-grid">
          <div class="jd-stat-card">
            <div class="jd-stat-val">${totalSpots}</div>
            <div class="jd-stat-lbl">মোট লোক লাগবে</div>
          </div>
          <div class="jd-stat-card">
            <div class="jd-stat-val green">${doneSpots}</div>
            <div class="jd-stat-lbl">কাজ হয়েছে</div>
          </div>
          <div class="jd-stat-card">
            <div class="jd-stat-val">৳${reward % 1 === 0 ? reward : reward.toFixed(2)}</div>
            <div class="jd-stat-lbl">আপনি পাবেন</div>
          </div>
          <div class="jd-stat-card category">
            <div class="jd-stat-val blue">${escapeHtml(catLabel)}</div>
            <div class="jd-stat-lbl">ক্যাটাগরি</div>
          </div>
        </div>

        <div class="jd-title-banner">${escapeHtml(job.title)}</div>

        ${sampleImg ? `
          <div class="jd-sample-wrap">
            <img src="${sampleImg}" alt="${escapeHtml(job.title)}" data-zoom-img="${sampleImg}" />
          </div>` : ""}
      </div>

      <div class="jd-card">
        <div class="jd-sec-head">${docIconSvg}<span>কাজের বিবরণ</span></div>
        <div class="jd-desc-body">${escapeHtml(job.description || "")}</div>
        ${job.specialNote ? `<div class="jp-worker-note">⚠ বিশেষ দ্রষ্টব্য: ${escapeHtml(job.specialNote)}</div>` : ""}
        ${actionUrl ? `<a href="${escapeHtml(actionUrl)}" target="_blank" rel="noopener" class="jd-link-btn">কাজের লিংক ওপেন করুন ↗</a>` : ""}
      </div>

      ${alreadySubmitted ? `
        <div class="jd-card" style="text-align:center;">
          <h3 style="font-size:1.1rem;font-weight:900;color:#0f172a;margin-bottom:10px;">আপনার কাজ জমা আছে</h3>
          ${statusPillHtml(alreadySubmitted.status)}
          <p class="field-hint" style="margin-top:10px;">অনুমোদন হলে ৳${Number(alreadySubmitted.rewardAmount || reward)} আপনার মূল ব্যালেন্সে যোগ হবে।</p>
        </div>
      ` : isOwnUserJob ? `
        <div class="jd-card" style="text-align:center;">
          <p style="font-size:0.95rem;font-weight:700;color:#475569;margin-bottom:14px;">এটি আপনার নিজের দেওয়া কাজ। আপনি এটিতে কাজ জমা দিতে পারবেন না।</p>
          <button type="button" class="btn-danger" data-delete-own-job="${escapeHtml(job.id)}" style="width:100%;">এই কাজটি ডিলিট করুন</button>
        </div>
      ` : `
        <div class="jd-card">
          <div class="jd-sec-head">${cloudUpSvg}<span>কাজের প্রুফ জমা দিন</span></div>
          ${state.isAdmin && job.creatorRole === "USER" ? `
            <div style="margin-bottom:12px;padding:9px 12px;border-radius:12px;background:#eff6ff;border:1px solid #bfdbfe;color:#1e40af;font-size:0.82rem;font-weight:700;line-height:1.45;">
              ইউজার জব • আপনি অ্যাডমিন অ্যাকাউন্ট থেকে কাজটি জমা দিলে প্রুফটি সরাসরি ক্রিয়েটর (<strong>${escapeHtml(job.creatorName || "ইউজার")}</strong>)-এর কাছে যাবে।
            </div>
          ` : ""}
          ${steps.map((step, i) => {
            const pType = proofTypes[i] || "image";
            if (pType === "text" || pType === "link") {
              return `
                <div class="jd-proof-step">
                  <label class="jd-proof-label">${i + 1}. ${escapeHtml(step)} <span>*</span></label>
                  <div class="jd-file-outer">
                    <input type="${pType === "link" ? "url" : "text"}" class="jd-text-input jp-proof-text-input" data-proof-text-idx="${i}" placeholder="${pType === "link" ? "https://..." : "এখানে উত্তর লিখুন..."}" />
                  </div>
                </div>`;
            }
            return `
              <div class="jd-proof-step">
                <label class="jd-proof-label">${i + 1}. ${escapeHtml(step)} <span>*</span></label>
                <div class="jd-file-outer">
                  <input type="file" accept="image/*" class="jd-file-inner" data-proof-idx="${i}" />
                  ${state.proofFiles[i] ? `<img src="data:image/jpeg;base64,${state.proofFiles[i]}" alt="প্রুফ ${i + 1}" class="jd-file-preview" />` : ""}
                </div>
              </div>`;
          }).join("")}
          <button type="button" id="submit-job-work-btn" class="jd-submit-btn"><span>কাজ জমা দিন</span>${sendPlaneSvg}</button>
        </div>
      `}
    </div>
  `;
}

function formatJobHistDate(ts) {
  if (!ts) return "";
  try {
    const d = typeof ts.toDate === "function" ? ts.toDate() : new Date(ts);
    if (Number.isNaN(d.getTime())) return "";
    const months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
    const day = String(d.getDate()).padStart(2, "0");
    return `${day} ${months[d.getMonth()]}, ${d.getFullYear()}`;
  } catch {
    return "";
  }
}

function renderNxJobHistStatusPill(status, isBn) {
  const s = String(status || "PENDING").toUpperCase();
  if (s === "APPROVED" || s === "COMPLETED") {
    return `<span class="nx-jh-status is-approved"><svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="20 6 9 17 4 12"/></svg><span>${isBn ? "অ্যাপ্রুভড" : "Approved"}</span></span>`;
  }
  if (s === "REJECTED") {
    return `<span class="nx-jh-status is-rejected"><svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg><span>${isBn ? "রিজেক্টেড" : "Rejected"}</span></span>`;
  }
  return `<span class="nx-jh-status is-pending"><svg width="13" height="13" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M6 2v6h.01L6 8.01 10 12l-4 4 .01.01H6V22h12v-5.99h-.01L18 16l-4-4 4-3.99-.01-.01H18V2H6zm10 14.5V20H8v-3.5l4-4 4 4z"/></svg><span>${isBn ? "পেন্ডিং" : "Pending"}</span></span>`;
}

function renderNxJobHistCardHtml(item, idx, isBn) {
  const isFeatured = idx === 0;
  const title = item.jobTitle || item.taskTitle || (isBn ? "মাইক্রো জব" : "Micro Job");
  const amt = Number(item.rewardAmount || 0).toFixed(2);
  const dateStr = formatJobHistDate(item.createdAt) || "";
  return `
    <article class="nx-jh-card ${isFeatured ? "is-featured" : ""}">
      <div class="nx-jh-card-top">
        <div class="nx-jh-icon ${isFeatured ? "is-solid" : "is-soft"}" aria-hidden="true">
          <svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M8.2 7.2V5.1C8.2 3.85 9.2 2.85 10.45 2.85H13.55C14.8 2.85 15.8 3.85 15.8 5.1V7.2H14.1V5.25C14.1 4.85 13.78 4.55 13.4 4.55H10.6C10.22 4.55 9.9 4.85 9.9 5.25V7.2H8.2Z"/><path d="M4.6 6.8H19.4C20.84 6.8 22 7.96 22 9.4V10.6L12 14.3L2 10.6V9.4C2 7.96 3.16 6.8 4.6 6.8Z"/><path d="M2 12.1L12 15.8L22 12.1V17.2C22 18.64 20.84 19.8 19.4 19.8H4.6C3.16 19.8 2 18.64 2 17.2V12.1Z"/></svg>
        </div>
        <div class="nx-jh-info">
          <div class="nx-jh-title">${escapeHtml(title)}</div>
          ${dateStr ? `
            <div class="nx-jh-date">
              <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>
              <span class="nx-num">${escapeHtml(dateStr)}</span>
            </div>
          ` : ""}
        </div>
      </div>
      <div class="nx-jh-reward nx-num">৳${amt}</div>
      <div class="nx-jh-status-row">${renderNxJobHistStatusPill(item.status, isBn)}</div>
    </article>
  `;
}

function renderJobHistoryView() {
  const isBn = state.lang !== "en";
  const tab = state.jobHistoryTab;
  const reviewJob = state.selectedJobForReview;
  const showCreatedToggle = (state.myCreatedJobs || []).length > 0 || tab === "created";

  let bodyHtml = "";
  if (reviewJob) {
    const subs = state.creatorSubmissions.filter((s) => s.jobId === reviewJob.id);
    bodyHtml = `
      <div class="section-card">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:10px;flex-wrap:wrap;">
          <button type="button" class="back-btn" id="exit-review-btn">← আমার দেওয়া কাজে ফিরুন</button>
          ${reviewJob.creatorRole === "USER" && reviewJob.creatorUid === state.user.uid ? `<button type="button" class="btn-danger btn-sm" data-delete-own-job="${escapeHtml(reviewJob.id)}">ডিলিট করুন</button>` : ""}
        </div>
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
                <div class="nx-proof-action-bar">
                  <button type="button" class="nx-proof-approve-btn" data-review-sub="${escapeHtml(sub.id)}" data-review-action="APPROVED">✅ অনুমোদন (৳${Number(sub.rewardAmount || 0)})</button>
                  <button type="button" class="nx-proof-reject-btn" data-review-sub="${escapeHtml(sub.id)}" data-review-action="REJECTED">❌ বাতিল</button>
                </div>
              ` : ""}
            </div>
          `;
        }).join("") : `<div class="empty-state" style="margin-top:10px;">এখনো কেউ কাজ জমা দেয়নি।</div>`}
      </div>
    `;
  } else if (tab === "submitted") {
    bodyHtml = `
      <div class="nx-jh-list">
        ${state.mySubmissions.length
          ? state.mySubmissions.map((sub, idx) => renderNxJobHistCardHtml(sub, idx, isBn)).join("")
          : `<div class="empty-state">${isBn ? "আপনি এখনো কোনো কাজ জমা দেননি।" : "No submitted jobs yet."}</div>`}
      </div>
    `;
  } else {
    bodyHtml = `
      <div class="nx-pj-head">
        <div class="nx-pj-head-left">
          <span class="nx-pj-head-icon">${NX_SVG.briefcase}</span>
          <div class="nx-pj-head-title">MY POSTED JOBS<br/>(${state.myCreatedJobs.length})</div>
        </div>
        <button type="button" class="nx-pj-post-btn" id="jh-go-post-new-btn">
          ${NX_SVG.plus}
          <span class="ul">POST<br/>NEW</span>
        </button>
      </div>
      <div style="display:flex;flex-direction:column;gap:14px;">
        ${state.myCreatedJobs.length ? state.myCreatedJobs.map((job) => renderNxPostedJobCardHtml(job, isBn)).join("") : `<div class="empty-state">আপনি এখনো কোনো কাজ পোস্ট করেননি।</div>`}
      </div>
    `;
  }

  return `
    <div class="nx-jh-page">
      <div class="nx-jh-head">
        <span class="nx-jh-head-ico" aria-hidden="true">${APK_SVG.clockDashed}</span>
        <h1 class="nx-jh-head-title">${isBn ? "আমার কাজের হিস্টোরি" : "My Job History"}</h1>
      </div>
      <div class="nx-jh-toolbar">
        <button type="button" class="nx-jh-pill-btn" data-nav-tab="jobs">
          <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="16" rx="2"/><line x1="7" y1="9" x2="8" y2="9"/><line x1="11" y1="9" x2="17" y2="9"/><line x1="7" y1="12.5" x2="8" y2="12.5"/><line x1="11" y1="12.5" x2="17" y2="12.5"/><line x1="7" y1="16" x2="8" y2="16"/><line x1="11" y1="16" x2="17" y2="16"/></svg>
          <span>${isBn ? "কাজের লিস্ট" : "Job List"}</span>
        </button>
        ${showCreatedToggle ? `
          <button type="button" class="nx-jh-pill-btn ${tab === "created" ? "is-active" : ""}" data-jh-tab="${tab === "created" ? "submitted" : "created"}">
            <span>${tab === "created" ? (isBn ? "জমা দেওয়া কাজ" : "Submitted") : (isBn ? "আমার দেওয়া কাজ" : "My Posted")}</span>
          </button>
        ` : ""}
      </div>
      ${bodyHtml}
    </div>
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

function resetAdTimerState() {
  stopAdTimer();
  state.adTimer.adId = null;
  state.adTimer.duration = 30;
  state.adTimer.opened = false;
  state.adTimer.startedAt = 0;
  state.adTimer.elapsed = 0;
  state.adTimer.ready = false;
  state.adTimer.sawHidden = false;
}

function cancelAdWatchEarly(duration) {
  const secs = Math.max(5, Number(duration || state.adTimer.duration || 30));
  const wasActive = state.adTimer.opened && !state.adTimer.ready;
  resetAdTimerState();
  if (wasActive) {
    showToast(`নির্ধারিত ${secs} সেকেন্ড দেখার আগে বের হয়ে যাওয়ায় এই অ্যাডের টাকা যোগ হয়নি।`, true);
  }
}

function checkAdWatchReturn() {
  if (!state.adTimer.opened || state.adTimer.ready || !state.adTimer.startedAt) return;
  const duration = Math.max(5, Number(state.adTimer.duration || 30));
  const realElapsed = Math.floor((Date.now() - state.adTimer.startedAt) / 1000);
  if (realElapsed >= duration) {
    state.adTimer.elapsed = realElapsed;
    state.adTimer.ready = true;
    stopAdTimer();
    const timerText = document.getElementById("ad-timer-status");
    const claimBtn = document.getElementById("claim-ad-reward-btn");
    if (timerText) timerText.textContent = "✅ সময় পূর্ণ হয়েছে! এখন আয় সংগ্রহ করুন।";
    if (claimBtn) {
      claimBtn.disabled = false;
      claimBtn.textContent = "✅ আয় সংগ্রহ করুন";
    }
    return;
  }
  if (state.adTimer.sawHidden) {
    cancelAdWatchEarly(duration);
    if (state.subView === "ad_detail") renderApp();
  }
}

function startAdTimer(ad) {
  resetAdTimerState();
  const duration = Math.max(5, Number(ad.durationSeconds || 30));
  const url = safeUrl(ad.actionUrl) || "https://t.me/nicexmoney";
  state.adTimer.adId = ad.id;
  state.adTimer.duration = duration;
  state.adTimer.opened = true;
  state.adTimer.startedAt = Date.now();
  state.adTimer.elapsed = 0;
  state.adTimer.ready = false;
  state.adTimer.sawHidden = false;
  window.open(url, "_blank", "noopener");

  state.adTimer.intervalId = setInterval(() => {
    if (!state.adTimer.opened || state.adTimer.adId !== ad.id) {
      stopAdTimer();
      return;
    }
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
      <div class="ad-megaphone-circle nx-notice-ico-soft">${APK_SVG.megaphone}</div>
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

// ---------- CAPTCHA TYPING (Matches Screenshot 7) ----------
function renderCaptchaView() {
  const isBn = state.lang !== "en";
  const p = state.profile;
  const coins = Number(p.typingCoins || 0);
  const today = todayDateStr();
  const canBonus = (p.captchaLastBonusDate || "") < today;
  const solvedToday = p.captchaLastDate === today ? Number(p.captchaDailyCount || 0) : 0;
  if (!state.captchaCode || !state.captchaGlyphs.length) generateCaptcha();

  return `
    <div class="apk-captcha-top-row">
      <button type="button" class="apk-back-pill glass" data-nav-tab="home">← ${isBn ? "হোম" : "Home"}</button>
      <span class="apk-captcha-top-title">${isBn ? "ক্যাপচা টাইপিং" : "Captcha Typing"}</span>
    </div>

    <div class="apk-gold-banner">
      <div>
        <div class="apk-gold-label">${isBn ? "মোট টাইপিং কয়েন" : "TOTAL TYPING COINS"}</div>
        <div class="apk-gold-coins">
          <svg width="26" height="26" viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="12" r="10"/><path d="M12 6v12M9.5 9.5c0-1.1 1.1-2 2.5-2s2.5.9 2.5 2-1.1 1.7-2.5 2-2.5.9-2.5 2 1.1 2 2.5 2 2.5-.9 2.5-2" stroke="#F59E0B" stroke-width="1.8" fill="none"/></svg>
          <span>${coins.toLocaleString("en-US")}</span>
        </div>
      </div>
      <button type="button" class="apk-convert-green-btn" id="captcha-convert-btn">
        ⇄ ${isBn ? "কনভার্ট (<span class=\"nx-num\">1,000=৳1</span>)" : "Convert (1,000=৳1)"}
      </button>
    </div>

    <div class="apk-captcha-card">
      <div class="apk-captcha-title">
        ${APK_SVG.keyboard}
        <span>${isBn ? "ক্যাপচা লিখে আয়" : "Type & Earn"}</span>
      </div>
      <p class="apk-captcha-sub">${isBn ? "নিচের বক্সে দেখানো অক্ষরগুলো হুবহু টাইপ করুন এবং সাবমিট করে ১০০ কয়েন জিতে নিন!" : "Type the exact captcha shown below and submit to earn 100 coins!"}</p>

      <div class="apk-captcha-box">
        <canvas id="captcha-draw-canvas" class="apk-captcha-canvas"></canvas>
        <button type="button" class="apk-captcha-refresh" id="captcha-refresh-btn" aria-label="Refresh captcha">↻</button>
      </div>

      <input type="text" id="captcha-input" class="apk-captcha-input" placeholder="${isBn ? "ক্যাপচা টাইপ করুন" : "Enter captcha"}" maxlength="8" autocomplete="off" />

      <div class="apk-captcha-pill">
        ${APK_SVG.chart}
        <span>${isBn ? `আজকের সম্পন্ন: ${solvedToday} • আনলিমিটেড` : `Done today: ${solvedToday} • Unlimited`}</span>
      </div>

      <div class="apk-captcha-btn-row">
        <button type="button" class="apk-captcha-submit-btn" id="captcha-submit-btn">
          ${APK_SVG.send}
          <span>${isBn ? "সাবমিট ও<br/>১০০ কয়েন নিন" : "Submit &<br/>Get 100 Coins"}</span>
        </button>
        <button type="button" class="apk-captcha-bonus-btn" id="captcha-bonus-btn" ${canBonus ? "" : "disabled"}>
          ${APK_SVG.gift}
          <span>${canBonus ? (isBn ? "দৈনিক<br/>বোনাস" : "Daily<br/>Bonus") : (isBn ? "নেওয়া<br/>হয়েছে" : "Claimed")}</span>
        </button>
      </div>
    </div>
  `;
}

// ---------- DEPOSIT / WITHDRAW / RECHARGE (EXACT APK SCREENSHOTS 1–6) ----------
function walletMethodSelectorHtml(selectedMethod, dataAttr) {
  return `
    <div class="apk-method-row">
      <button type="button" class="apk-method-tile ${selectedMethod === "BKASH" ? "selected" : ""}" ${dataAttr}="BKASH" aria-label="bKash">
        <img src="assets/bkash.jpg" alt="bKash" />
        ${selectedMethod === "BKASH" ? `<span class="apk-method-check">${CHECK_SVG}</span>` : `<span class="apk-method-bar bkash"></span>`}
      </button>
      <button type="button" class="apk-method-tile ${selectedMethod === "NAGAD" ? "selected" : ""}" ${dataAttr}="NAGAD" aria-label="Nagad">
        <img src="assets/nagad.jpg" alt="Nagad" />
        ${selectedMethod === "NAGAD" ? `<span class="apk-method-check">${CHECK_SVG}</span>` : `<span class="apk-method-bar nagad"></span>`}
      </button>
    </div>
  `;
}

function renderDepositView() {
  const isBn = state.lang !== "en";
  const m = state.depositMethod;
  const num = m === "BKASH" ? (state.appConfig.bkashNumber || "") : (state.appConfig.nagadNumber || "");
  const minDep = Number(state.appConfig.minDeposit || 500);
  const maxDep = Number(state.appConfig.maxDeposit || 100000);
  const balInt = Math.max(0, Math.floor(Number(state.profile.balance || 0)));
  const senderVal = state.depSenderDraft !== "" ? state.depSenderDraft : (state.profile.phone || "");
  const amountHint = isBn
    ? `${minDep.toLocaleString("en-US")} থেকে ${maxDep.toLocaleString("en-US")} পর্যন্ত`
    : `${minDep.toLocaleString("en-US")} to ${maxDep.toLocaleString("en-US")}`;

  return `
    <div class="apk-wallet-sheet">
      <div class="apk-wallet-arch"></div>
      <div class="apk-wallet-nav-row">
        <button type="button" class="apk-back-pill" data-nav-tab="home">← ${isBn ? "হোম" : "Home"}</button>
        <div class="apk-wallet-seg">
          <button type="button" class="apk-wallet-seg-btn active" data-open-sub="deposit">${isBn ? "রিচার্জ" : "Deposit"}</button>
          <button type="button" class="apk-wallet-seg-btn" data-open-sub="withdraw">${isBn ? "উত্তোলন" : "Withdraw"}</button>
        </div>
      </div>

      <div class="nx-dep-notice">
        <span class="nx-dep-notice-ico" aria-hidden="true">${APK_SVG.megaphone}</span>
        <div style="min-width:0;flex:1;">
          <h4>${isBn ? "জরুরি ডিপোজিট নোটিশ" : "Important Deposit Notice"}</h4>
          <ul>
            <li>${isBn ? "শুধুমাত্র নিচের অফিসিয়াল বিকাশ/নগদ নম্বরে <strong>সেন্ড মানি</strong> করুন।" : "Use <strong>Send Money</strong> to the official bKash/Nagad number below."}</li>
            <li>${isBn ? "সঠিক <strong>TrxID</strong> ও প্রেরক নম্বর দিন; ভুয়া তথ্য দিলে অ্যাকাউন্ট বাতিল হবে।" : "Submit a valid <strong>TrxID</strong> and sender number; fake requests are rejected."}</li>
            <li>${isBn ? `ডিপোজিট সীমা: <strong class="nx-num">৳${minDep.toLocaleString("en-US")} – ৳${maxDep.toLocaleString("en-US")}</strong> • অ্যাডমিন যাচাইয়ের পর ব্যালেন্স যোগ হবে।` : `Limits: <strong class="nx-num">৳${minDep.toLocaleString("en-US")} – ৳${maxDep.toLocaleString("en-US")}</strong> • Credited after admin verification.`}</li>
          </ul>
        </div>
      </div>

      <div class="apk-center-head">
        <h2>${isBn ? "ডিপোজিট মেথড" : "Deposit Method"}</h2>
        <p>${isBn ? "আপনার ওয়ালেট নির্বাচন করুন" : "Select your wallet"}</p>
      </div>

      ${walletMethodSelectorHtml(m, "data-dep-method")}

      <div class="apk-emerald-hero">
        <div class="apk-emerald-hero-label">${isBn ? "প্রধান ওয়ালেট ব্যালেন্স" : "Main Wallet Balance"}</div>
        <div class="apk-hero-bal-row">
          <div class="apk-emerald-hero-amt">৳${balInt.toLocaleString("en-US")}.00</div>
          <button type="button" class="apk-bal-refresh-btn light" data-refresh-balance aria-label="${isBn ? "ব্যালেন্স রিফ্রেশ করুন" : "Refresh balance"}">
            ${APK_SVG.refresh}
            <span>${isBn ? "রিফ্রেশ" : "Refresh"}</span>
          </button>
        </div>
        <div class="apk-emerald-hero-sub">${isBn ? "ডিপোজিটের সময়: ২৪ ঘণ্টা • তাৎক্ষণিক জমা যাচাই" : "Deposit Hours: 24/7 • Verified Send Money"}</div>
        <div class="apk-emerald-hero-clock">${isBn ? "লাইভ সময়:" : "Live Time:"} <strong id="wallet-live-clock">${currentDhakaClockStr()}</strong></div>
      </div>

      <div class="apk-sub-head">${isBn ? "অফিসিয়াল পেমেন্ট নম্বর" : "Official Payment Number"}</div>

      <div class="apk-white-card center">
        <div style="display:flex;align-items:center;justify-content:center;gap:10px;">
          <span class="apk-mini-logo-badge"><img src="assets/${m === "BKASH" ? "bkash.jpg" : "nagad.jpg"}" alt="${m}" /></span>
          <span class="apk-pay-num-text ${m === "BKASH" ? "bkash" : "nagad"}">${escapeHtml(num || (isBn ? "নম্বর সেট করা হয়নি" : "Not set"))}</span>
        </div>
        <div style="font-size:0.82rem;color:#64748B;margin-top:-4px;">${isBn ? "অফিসিয়াল নম্বরে সেন্ড মানি করে নিচে তথ্য দিন" : "Send money to the official number & submit below"}</div>
        <button type="button" class="apk-emerald-pill-btn" id="copy-dep-num-btn">
          <span class="apk-emerald-pill-circle">
            <svg width="13" height="13" viewBox="0 0 24 24" fill="currentColor"><path d="M16 1H4a2 2 0 0 0-2 2v14h2V3h12V1zm3 4H8a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2zm0 16H8V7h11v14z"/></svg>
          </span>
          <span>${isBn ? "নম্বর কপি করুন" : "Copy Number"}</span>
        </button>
      </div>

      <div class="apk-white-card">
        <div class="apk-sky-field">
          <span class="apk-sky-icon-box">${APK_SVG.moneyPlus}</span>
          <input type="number" id="dep-amount" class="apk-sky-input" inputmode="numeric" value="${escapeHtml(state.depAmountDraft)}" placeholder="${escapeHtml(amountHint)}" />
        </div>
        <div class="apk-sky-field">
          <span class="apk-sky-icon-box">${APK_SVG.phone}</span>
          <input type="tel" id="dep-sender" class="apk-sky-input" value="${escapeHtml(senderVal)}" placeholder="${isBn ? "প্রেরক নম্বর (01XXXXXXXXX)" : "Sender Number (01XXXXXXXXX)"}" maxlength="15" />
        </div>
        <div class="apk-sky-field">
          <span class="apk-sky-icon-box">${APK_SVG.receipt}</span>
          <input type="text" id="dep-trx" class="apk-sky-input" value="${escapeHtml(state.depTrxDraft)}" placeholder="${isBn ? "ট্রানজেকশন আইডি (TrxID)" : "Transaction ID (TrxID)"}" maxlength="40" />
        </div>

        <label class="apk-attach-btn ${state.depositProofBase64 ? "attached" : ""}" for="dep-proof-file">
          ${state.depositProofBase64 ? `<span class="nx-check-inline" style="color:#16a34a;">${CHECK_SVG}</span>` : APK_SVG.clip}
          <span>${state.depositProofBase64 ? (isBn ? "স্ক্রিনশট সংযুক্ত হয়েছে" : "Screenshot attached") : (isBn ? "পেমেন্ট স্ক্রিনশট নির্বাচন করুন (ঐচ্ছিক)" : "Attach payment screenshot (optional)")}</span>
        </label>
        <input type="file" id="dep-proof-file" accept="image/*" style="display:none;" />

        <div class="apk-amber-notice">
          <span style="display:inline-flex;flex-shrink:0;color:#D97706;">${APK_SVG.shield}</span>
          <span>${isBn ? "সতর্কতা: অ্যাডমিন পেমেন্ট তথ্য যাচাই করে অনুমোদন না করা পর্যন্ত ব্যালেন্স যোগ হবে না।" : "Security Notice: Balance is never credited until an admin verifies the payment."}</span>
        </div>
      </div>

      <button type="button" id="dep-submit-btn" class="apk-crimson-cta" ${state.profile.status !== "ACTIVE" ? "disabled" : ""}>
        ${isBn ? "রিচার্জ রিকোয়েস্ট জমা দিন" : "Submit Deposit Request"}
      </button>

      ${renderNxHistoryHeroHtml("DEPOSIT", isBn)}
      <div class="nx-hist-list">
        ${state.deposits.length ? state.deposits.map((d, idx) => renderNxHistoryCardHtml(d, "DEPOSIT", idx, isBn)).join("") : `<div class="empty-state">${isBn ? "কোনো ডিপোজিট হিস্টোরি নেই।" : "No deposit history yet."}</div>`}
      </div>
    </div>
  `;
}

function renderWithdrawView() {
  const isBn = state.lang !== "en";
  const m = state.withdrawMethod;
  const mLabel = m === "BKASH" ? (isBn ? "বিকাশ" : "bKash") : (isBn ? "নগদ" : "Nagad");
  const minWd = Math.max(50, Number(state.appConfig.minWithdraw || 100));
  const balInt = Math.max(0, Math.floor(Number(state.profile.balance || 0)));
  const linked = getLinkedEwallet(m);
  const amountHint = isBn
    ? `${minWd.toLocaleString("en-US")} থেকে 500,000 পর্যন্ত`
    : `${minWd.toLocaleString("en-US")} to 500,000`;
  const draftAmt = parseInt(state.wdAmountDraft || "", 10) || 0;
  const isExample = draftAmt <= 0;
  const calc = calcWithdrawFee(isExample ? 100 : draftAmt);
  const cashouts = state.withdrawals.filter((w) => !String(w.method || "").startsWith("RECHARGE_"));

  return `
    <div class="apk-wallet-sheet">
      <div class="apk-wallet-arch"></div>
      <div class="apk-wallet-nav-row">
        <button type="button" class="apk-back-pill" data-nav-tab="home">← ${isBn ? "হোম" : "Home"}</button>
        <div class="apk-wallet-seg">
          <button type="button" class="apk-wallet-seg-btn" data-open-sub="deposit">${isBn ? "রিচার্জ" : "Deposit"}</button>
          <button type="button" class="apk-wallet-seg-btn active" data-open-sub="withdraw">${isBn ? "উত্তোলন" : "Withdraw"}</button>
        </div>
      </div>

      <div class="apk-center-head">
        <h2>${isBn ? "উত্তোলন মেথড" : "Withdraw Method"}</h2>
        <p>${isBn ? "আপনার ওয়ালেট নির্বাচন করুন" : "Select your wallet"}</p>
      </div>

      ${walletMethodSelectorHtml(m, "data-wd-method")}

      <div class="apk-emerald-hero">
        <div class="apk-emerald-hero-label">${isBn ? "প্রধান ওয়ালেট ব্যালেন্স" : "Main Wallet Balance"}</div>
        <div class="apk-hero-bal-row">
          <div class="apk-emerald-hero-amt">৳${balInt.toLocaleString("en-US")}.00</div>
          <button type="button" class="apk-bal-refresh-btn light" data-refresh-balance aria-label="${isBn ? "ব্যালেন্স রিফ্রেশ করুন" : "Refresh balance"}">
            ${APK_SVG.refresh}
            <span>${isBn ? "রিফ্রেশ" : "Refresh"}</span>
          </button>
        </div>
        <div class="apk-emerald-hero-sub">${isBn ? "উত্তোলনের সময়: ২৪ ঘণ্টা • দৈনিক উত্তোলন: ৯৯৯ বার" : "Withdraw Hours: 24/7 • Daily Limit: 999 Times"}</div>
        <div class="apk-emerald-hero-clock">${isBn ? "লাইভ সময়:" : "Live Time:"} <strong id="wallet-live-clock">${currentDhakaClockStr()}</strong></div>
      </div>

      <div class="apk-sub-head">${linked ? (isBn ? "সংযুক্ত ই-ওয়ালেট" : "Connected E-Wallet") : (isBn ? "কোন অ্যাকাউন্ট পাওয়া যায়নি" : "No Account Found")}</div>

      <div class="apk-white-card center">
        <div class="apk-ewallet-status-row ${linked ? "linked" : ""}">
          ${linked
            ? `<span class="apk-mini-logo-badge"><img src="assets/${m === "BKASH" ? "bkash.jpg" : "nagad.jpg"}" alt="${m}" /></span><span>${escapeHtml(mLabel)}: ${escapeHtml(linked)}</span>`
            : `<span style="display:inline-flex;color:#475569;">${APK_SVG.wallet}</span><span>${isBn ? "এই মেথডের কোনো অ্যাকাউন্ট সংযুক্ত নেই" : "No account linked for this method"}</span>`}
        </div>
        <button type="button" class="apk-emerald-pill-btn" id="wd-add-ewallet-btn">
          <span class="apk-emerald-pill-circle">${linked ? "✎" : "+"}</span>
          <span>${linked ? (isBn ? "ই-ওয়ালেট পরিবর্তন করুন" : "Change E-Wallet") : (isBn ? "ই-ওয়ালেট যোগ করুন" : "Add E-Wallet")}</span>
        </button>
      </div>

      <div class="apk-white-card">
        <div class="nx-wd-preset-label">${isBn ? "পরিমাণ নির্বাচন করুন (স্টেপ বাই স্টেপ)" : "Quick Select Amount"}</div>
        <div class="nx-wd-preset-grid">
          ${WITHDRAW_PRESETS.map((amt) => `
            <button type="button" class="nx-wd-preset-btn ${String(state.wdAmountDraft).trim() === amt ? "active" : ""}" data-wd-preset="${amt}">৳${Number(amt).toLocaleString("en-US")}</button>
          `).join("")}
        </div>
        <div class="apk-sky-field">
          <span class="apk-sky-icon-box">${APK_SVG.moneyPlus}</span>
          <input type="number" id="wd-amount" class="apk-sky-input" inputmode="numeric" value="${escapeHtml(state.wdAmountDraft)}" placeholder="${escapeHtml(amountHint)}" />
        </div>
        <div class="nx-wd-summary" id="wd-fee-summary">
          <div class="nx-wd-sum-head">
            <span id="wd-sum-tag">${isExample ? (isBn ? "উদাহরণ হিসাব (১০% কমিশন)" : "Sample Breakdown (10% Fee)") : (isBn ? "উত্তোলন হিসাব (১০% কমিশন)" : "Withdraw Summary (10% Fee)")}</span>
            <span>${isBn ? `কমিশন: ${toBnDigits(WITHDRAW_FEE_PERCENT)}%` : `Fee: ${WITHDRAW_FEE_PERCENT}%`}</span>
          </div>
          <div class="nx-wd-sum-row">
            <span>${isBn ? "উত্তোলনের পরিমাণ" : "Withdraw Amount"}</span>
            <strong id="wd-sum-amt">৳${calc.amt.toLocaleString("en-US")}</strong>
          </div>
          <div class="nx-wd-sum-row fee">
            <span>${isBn ? `কমিশন / চার্জ (${toBnDigits(WITHDRAW_FEE_PERCENT)}%)` : `Commission (${WITHDRAW_FEE_PERCENT}%)`}</span>
            <strong id="wd-sum-fee">-৳${calc.fee.toLocaleString("en-US")}</strong>
          </div>
          <div class="nx-wd-sum-row net">
            <span>${isBn ? "আপনি পাবেন" : "You Will Receive"}</span>
            <strong id="wd-sum-net">৳${calc.net.toLocaleString("en-US")}</strong>
          </div>
        </div>
      </div>

      <button type="button" id="wd-submit-btn" class="apk-crimson-cta" ${state.profile.status !== "ACTIVE" ? "disabled" : ""}>
        ${isBn ? "উত্তোলন রিকোয়েস্ট পাঠান" : "Submit Withdraw Request"}
      </button>

      ${renderNxHistoryHeroHtml("WITHDRAW", isBn)}
      <div class="nx-hist-list">
        ${cashouts.length ? cashouts.map((wd, idx) => renderNxHistoryCardHtml(wd, "WITHDRAW", idx, isBn)).join("") : `<div class="empty-state">${isBn ? "কোনো উত্তোলন হিস্টোরি নেই।" : "No withdraw history yet."}</div>`}
      </div>
    </div>
  `;
}

function renderRechargeView() {
  const isBn = state.lang !== "en";
  const op = state.rechargeOp;
  const selOp = OPERATORS.find((o) => o.id === op) || OPERATORS[0];
  const selOpName = isBn ? selOp.labelBn : selOp.label;
  const balInt = Math.max(0, Math.floor(Number(state.profile.balance || 0)));
  const phoneVal = state.rechargePhone !== "" ? state.rechargePhone : (state.profile.phone || "");
  const presets = ["20", "50", "100", "200", "500"];
  const orders = state.withdrawals.filter((w) => String(w.method || "").startsWith("RECHARGE_"));

  return `
    <div class="apk-recharge-sheet">
      <div class="apk-wallet-nav-row" style="padding-top:2px;">
        <button type="button" class="apk-back-pill" data-nav-tab="home">← ${isBn ? "হোম" : "Home"}</button>
        <span class="apk-recharge-title">${isBn ? "মোবাইল রিচার্জ" : "Mobile Recharge"}</span>
      </div>

      <div class="apk-magenta-hero">
        <div class="apk-magenta-hero-label">${isBn ? "আপনার বর্তমান ব্যালেন্স" : "Your Current Balance"}</div>
        <div class="apk-hero-bal-row">
          <div class="apk-magenta-hero-amt">৳${balInt.toLocaleString("en-US")}.00</div>
          <button type="button" class="apk-bal-refresh-btn light" data-refresh-balance aria-label="${isBn ? "ব্যালেন্স রিফ্রেশ করুন" : "Refresh balance"}">
            ${APK_SVG.refresh}
            <span>${isBn ? "রিফ্রেশ" : "Refresh"}</span>
          </button>
        </div>
      </div>

      <button type="button" class="apk-history-pill" id="rc-open-history-btn">
        <span style="color:#E11D48;font-size:1.15rem;">↺</span>
        <span>${isBn ? "অর্ডার হিস্টোরি দেখুন" : "View Order History"}</span>
        <span style="color:#64748B;font-size:1.1rem;">›</span>
      </button>

      <div class="apk-center-head">
        <h2>${isBn ? `অপারেটর <span style="color:#E11D48;">সিলেক্ট করুন</span>` : `Select <span style="color:#E11D48;">Operator</span>`}</h2>
        <p>${isBn ? "যেকোনো সিমের সেরা অফার বেছে নিন" : "Choose the best offer for any SIM"}</p>
      </div>

      <div class="apk-op-grid">
        ${OPERATORS.map((o) => `
          <button type="button" class="apk-op-tile ${op === o.id ? "selected" : ""}" data-op-id="${o.id}">
            <img src="${o.img}" alt="${escapeHtml(isBn ? o.labelBn : o.label)}" />
            <span class="apk-op-name">${escapeHtml(isBn ? o.labelBn : o.label)}</span>
            ${op === o.id ? `<span class="apk-op-check">${CHECK_SVG}</span>` : ""}
          </button>`).join("")}
      </div>

      <div class="apk-rc-form-card">
        <div class="apk-rc-head">
          <div style="display:flex;align-items:center;gap:9px;">
            <span class="apk-mini-logo-badge"><img src="${selOp.img}" alt="${escapeHtml(selOpName)}" /></span>
            <strong style="font-size:1.02rem;color:#0F172A;">${escapeHtml(selOpName)}</strong>
          </div>
          <span class="apk-rc-range-pill">৳20 – ৳500</span>
        </div>

        <div style="font-size:0.82rem;color:#64748B;margin-top:-4px;">${isBn ? 'সর্বনিম্ন <span class="nx-num">৳20</span> থেকে সর্বোচ্চ <span class="nx-num">৳500</span> পর্যন্ত রিচার্জ করতে পারবেন' : "You can recharge from ৳20 up to ৳500"}</div>

        <div class="apk-rc-float-field">
          <span class="apk-rc-float-label">${isBn ? "রিচার্জ মোবাইল নম্বর (যেমন: 017XXXXXXXX)" : "Recharge Mobile Number"}</span>
          <span style="display:inline-flex;color:#E11D48;flex-shrink:0;">${APK_SVG.phone}</span>
          <input type="tel" id="rc-number" class="apk-sky-input" value="${escapeHtml(phoneVal)}" placeholder="01XXXXXXXXX" maxlength="15" />
        </div>

        <div class="apk-rc-presets">
          ${presets.map((amt) => `
            <button type="button" class="apk-rc-preset ${String(state.rechargeAmount) === amt ? "active" : ""}" data-rc-preset="${amt}">৳${amt}</button>
          `).join("")}
        </div>

        <div class="apk-rc-float-field">
          <span class="apk-rc-float-label">${isBn ? "রিচার্জের পরিমাণ (৳20 – ৳500)" : "Recharge Amount (৳20 – ৳500)"}</span>
          <span style="display:inline-flex;color:#E11D48;flex-shrink:0;">${APK_SVG.cash}</span>
          <input type="number" id="rc-amount" class="apk-sky-input" inputmode="numeric" value="${escapeHtml(state.rechargeAmount)}" placeholder="20" />
        </div>

        <button type="button" id="rc-submit-btn" class="apk-rc-cta" ${state.profile.status !== "ACTIVE" ? "disabled" : ""}>
          ${isBn ? "মোবাইল রিচার্জ করুন" : "Submit Mobile Recharge"}
        </button>
      </div>

      ${orders.length ? `
        <div class="apk-sub-head left">${isBn ? "অর্ডার হিস্টোরি দেখুন" : "Recent Recharge Orders"}</div>
        ${orders.slice(0, 5).map((order) => {
          const ordOp = OPERATORS.find((o) => o.id === order.method);
          const ordName = ordOp ? (isBn ? ordOp.labelBn : ordOp.label) : String(order.method).replace("RECHARGE_", "");
          const ordImg = ordOp ? ordOp.img : "assets/op_gp.jpg";
          const done = ["APPROVED", "COMPLETED", "VERIFIED"].includes(String(order.status || "").toUpperCase());
          return `
            <div class="apk-tl-card">
              <div class="apk-tl-head">
                <div class="apk-tl-head-left">
                  <span class="apk-mini-logo-badge" style="width:40px;height:40px;"><img src="${ordImg}" alt="${escapeHtml(ordName)}" /></span>
                  <div style="min-width:0;">
                    <strong style="font-size:0.9rem;color:#0F172A;display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${escapeHtml(ordName)} • ${escapeHtml(order.accountNumber)}</strong>
                    <div style="font-size:0.74rem;color:#64748B;">${escapeHtml(formatTimestamp(order.createdAt))}</div>
                    ${done ? `<div class="apk-success-chip-bar" style="margin-top:4px;">${CHECK_SVG}<span>${isBn ? "আপনার রিচার্জ সফল হয়েছে" : "Recharge successful"}</span></div>` : ""}
                  </div>
                </div>
                <div style="text-align:right;flex-shrink:0;">
                  <strong style="color:#E11D48;font-size:0.95rem;">৳${Number(order.amount || 0)}</strong>
                  <div style="margin-top:3px;">${statusPillHtml(order.status)}</div>
                </div>
              </div>
            </div>`;
        }).join("")}
      ` : ""}
    </div>
  `;
}

// ---------- PACKAGES TAB (EXACT APK SCREENSHOT 5) ----------
function renderPackagesView() {
  const isBn = state.lang !== "en";
  const catalog = state.packages.length ? state.packages : DEFAULT_APK_PACKAGES;
  const packageEarned = state.userPackages.reduce((s, up) => s + Number(up.earnedAmount || 0), 0);
  const activeCount = state.userPackages.filter((u) => u.status === "ACTIVE").length;
  const isAll = state.packagesTab !== "active";

  return `
    <div class="apk-pkg-hero">
      <div class="apk-pkg-hero-label" style="display:inline-flex;align-items:center;gap:6px;">${APK_SVG.wallet} <span>${isBn ? "প্যাকেজ ব্যালেন্স" : "PACKAGE BALANCE"}</span></div>
      <div class="apk-pkg-hero-amt">৳${packageEarned.toLocaleString("en-US")}.00</div>
      <button type="button" class="apk-pkg-convert-btn" id="pkg-convert-hero-btn">
        ⇄ ${isBn ? "ব্যালেন্স কনভার্ট" : "CONVERT BALANCE"}
      </button>
      <div class="apk-pkg-hero-note">ℹ ${isBn ? "প্যাকেজের মেয়াদ শেষ হলেই ব্যালেন্স কনভার্ট করা যাবে।" : "Balance can be converted once package matures."}</div>
    </div>

    <div class="apk-seg-row">
      <button type="button" class="apk-seg-pill ${isAll ? "active" : ""}" data-pkg-tab="all" style="display:inline-flex;align-items:center;justify-content:center;gap:6px;">
        ${APK_SVG.box} <span>${isBn ? "সকল প্যাকেজ" : "ALL PACKAGES"}</span>
      </button>
      <button type="button" class="apk-seg-pill ${!isAll ? "active" : ""}" data-pkg-tab="active" style="display:inline-flex;align-items:center;justify-content:center;gap:6px;">
        ${APK_SVG.bolt} <span>${isBn ? "সক্রিয় প্যাকেজ" : "ACTIVE"} (${activeCount})</span>
      </button>
    </div>

    ${isAll ? `
      <div class="apk-swipe-divider">⇅ ${isBn ? "আরও অপশন দেখতে সোয়াইপ করুন" : "SCROLL FOR MORE OPTIONS"}</div>
      ${catalog.map((pkg, idx) => {
        const coin = PKG_COIN_STYLES[idx % PKG_COIN_STYLES.length];
        const price = Number(pkg.price || 0);
        const daily = Number(pkg.dailyCollectAmount || (price >= 500 ? Math.floor(price / 20) : 25));
        const dur = Number(pkg.durationDays || 30);
        const totalProfit = daily * dur;
        const title = pkg.nameEn || pkg.nameBn;
        return `
          <div class="apk-pkg-showcase">
            <div class="apk-coin-halo">
              <div class="apk-coin-disc" style="background:${coin.bg};">${coin.sym}</div>
            </div>
            <div class="apk-pkg-title">${escapeHtml(title)}</div>
            <div class="apk-pkg-spec-row"><span>${isBn ? "প্যাকেজের মূল্য:" : "Package Price:"}</span><strong>৳${price.toLocaleString("en-US")}.00</strong></div>
            <div class="apk-pkg-spec-row"><span>${isBn ? "প্রতিদিনের আয়:" : "Daily Income:"}</span><strong>৳${daily.toLocaleString("en-US")}.00</strong></div>
            <div class="apk-pkg-spec-row"><span>${isBn ? "মেয়াদ:" : "Duration:"}</span><strong>${dur} ${isBn ? "দিন" : "days"}</strong></div>
            <div class="apk-pkg-spec-row"><span>${isBn ? "মোট প্রফিট:" : "Total Profit:"}</span><strong class="profit">৳${totalProfit.toLocaleString("en-US")}</strong></div>
            <button type="button" class="apk-pkg-buy-btn" data-buy-pkg="${escapeHtml(pkg.id)}" style="display:inline-flex;align-items:center;justify-content:center;gap:8px;">
              <span>${isBn ? "প্যাকেজ কিনুন" : "BUY PACKAGE"}</span> ${APK_SVG.cart}
            </button>
          </div>
        `;
      }).join("")}
    ` : `
      ${state.userPackages.length
        ? state.userPackages.map(activePkgCardHtml).join("")
        : `<div class="apk-glass-card" style="text-align:center;padding:28px 18px;">
            <p style="color:#475569;margin-bottom:12px;">${isBn ? "কোনো সক্রিয় প্যাকেজ নেই।" : "No active packages yet."}</p>
            <button type="button" class="apk-pkg-buy-btn" style="margin-top:0;" data-pkg-tab="all">${isBn ? "সকল প্যাকেজ দেখুন" : "View All Packages"}</button>
          </div>`}
    `}
  `;
}

// ---------- CATEGORY HISTORY VIEW (EXACT APK 5 CATEGORIES) ----------
function renderCategoryHistoryView() {
  const isBn = state.lang !== "en";
  const cat = state.historyCategory || "WITHDRAW";
  const titles = {
    WITHDRAW: isBn ? "উত্তোলন হিস্টোরি" : "Withdraw History",
    WITHDRAW_TIMELINE: isBn ? "উত্তোলন সময় ও তারিখ হিস্টোরি" : "Withdraw Time & Date History",
    DEPOSIT: isBn ? "ডিপোজিট হিস্টোরি" : "Deposit History",
    MOBILE_RECHARGE: isBn ? "মোবাইল রিচার্জ হিস্টোরি" : "Mobile Recharge History",
    WORK: isBn ? "কাজের হিস্টোরি" : "Work History"
  };

  let bodyHtml = "";
  if (cat === "WITHDRAW_TIMELINE") {
    const wds = state.withdrawals.filter((w) => !String(w.method || "").startsWith("RECHARGE_"));
    bodyHtml = wds.length ? wds.map((wd) => {
      const tl = formatTimelineDetails(wd.createdAt || wd.updatedAt);
      const mLabel = wd.method === "BKASH" ? "bKash" : wd.method === "NAGAD" ? "Nagad" : wd.method;
      return `
        <div class="apk-glass-card">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <div>
              <strong style="font-size:0.94rem;color:#1E293B;">${escapeHtml(mLabel)} • ${escapeHtml(wd.accountNumber)}</strong>
              <div style="font-size:0.76rem;color:#EA580C;font-weight:700;">${escapeHtml(tl.rel)}</div>
            </div>
            <div style="display:flex;align-items:center;gap:6px;">
              <strong style="color:#EA580C;background:#FFF7ED;padding:4px 9px;border-radius:9px;font-size:0.88rem;">৳${Number(wd.amount || 0)}</strong>
              ${statusPillHtml(wd.status)}
            </div>
          </div>
          <div class="apk-tl-grid">
            <div class="apk-tl-cell"><small>${isBn ? "কখন" : "When"}</small><strong>${escapeHtml(tl.rel)}</strong></div>
            <div class="apk-tl-cell"><small>${isBn ? "সময়" : "Time"}</small><strong>${escapeHtml(tl.time)}</strong></div>
            <div class="apk-tl-cell"><small>${isBn ? "তারিখ" : "Date"}</small><strong>${escapeHtml(tl.date)}</strong></div>
            <div class="apk-tl-cell"><small>${isBn ? "বার" : "Day"}</small><strong>${escapeHtml(tl.day)}</strong></div>
          </div>
        </div>`;
    }).join("") : `<div class="empty-state">${isBn ? "কোনো উত্তোলন হিস্টোরি নেই।" : "No withdraw timeline yet."}</div>`;
  } else if (cat === "WITHDRAW") {
    const wds = state.withdrawals.filter((w) => !String(w.method || "").startsWith("RECHARGE_"));
    bodyHtml = `
      ${renderNxHistoryHeroHtml("WITHDRAW", isBn)}
      <div class="nx-hist-list">
        ${wds.length ? wds.map((wd, idx) => renderNxHistoryCardHtml(wd, "WITHDRAW", idx, isBn)).join("") : `<div class="empty-state">${isBn ? "কোনো উত্তোলন হিস্টোরি নেই।" : "No withdrawals yet."}</div>`}
      </div>
    `;
  } else if (cat === "DEPOSIT") {
    bodyHtml = `
      ${renderNxHistoryHeroHtml("DEPOSIT", isBn)}
      <div class="nx-hist-list">
        ${state.deposits.length ? state.deposits.map((dp, idx) => renderNxHistoryCardHtml(dp, "DEPOSIT", idx, isBn)).join("") : `<div class="empty-state">${isBn ? "কোনো ডিপোজিট হিস্টোরি নেই।" : "No deposits yet."}</div>`}
      </div>
    `;
  } else if (cat === "MOBILE_RECHARGE") {
    const rcs = state.withdrawals.filter((w) => String(w.method || "").startsWith("RECHARGE_"));
    bodyHtml = rcs.length ? rcs.map((rc) => `
      <div class="tx-card">
        <div><div class="tx-title">${escapeHtml(String(rc.method).replace("RECHARGE_", ""))} • ${escapeHtml(rc.accountNumber)}</div><div class="tx-desc">${escapeHtml(formatTimestamp(rc.createdAt))}</div></div>
        <div class="tx-status-col"><div class="tx-amount debit">-৳${Number(rc.amount || 0)}</div>${statusPillHtml(rc.status)}</div>
      </div>`).join("") : `<div class="empty-state">${isBn ? "কোনো রিচার্জ হিস্টোরি নেই।" : "No recharge history yet."}</div>`;
  } else {
    const works = [...state.taskSubmissions, ...state.mySubmissions.map((s) => ({ taskTitle: s.jobTitle, workProof: s.workProof, rewardAmount: s.rewardAmount, status: s.status, createdAt: s.createdAt }))];
    return `
      <div class="nx-jh-page">
        <div class="nx-jh-head">
          <span class="nx-jh-head-ico" aria-hidden="true">${APK_SVG.clockDashed}</span>
          <h1 class="nx-jh-head-title">${isBn ? "আমার কাজের হিস্টোরি" : "My Job History"}</h1>
        </div>
        <div class="nx-jh-toolbar">
          <button type="button" class="nx-jh-pill-btn" data-nav-tab="jobs">
            <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="16" rx="2"/><line x1="7" y1="9" x2="8" y2="9"/><line x1="11" y1="9" x2="17" y2="9"/><line x1="7" y1="12.5" x2="8" y2="12.5"/><line x1="11" y1="12.5" x2="17" y2="12.5"/><line x1="7" y1="16" x2="8" y2="16"/><line x1="11" y1="16" x2="17" y2="16"/></svg>
            <span>${isBn ? "কাজের লিস্ট" : "Job List"}</span>
          </button>
        </div>
        <div class="nx-jh-list">
          ${works.length
            ? works.map((wk, idx) => renderNxJobHistCardHtml(wk, idx, isBn)).join("")
            : `<div class="empty-state">${isBn ? "কোনো কাজের হিস্টোরি নেই।" : "No work history yet."}</div>`}
        </div>
      </div>
    `;
  }

  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="home">← ${isBn ? "হোম" : "Home"}</button>
      <strong>${escapeHtml(titles[cat] || titles.WITHDRAW)}</strong>
    </div>
    ${bodyHtml}
  `;
}

// ---------- PAYMENT PROOF (Anonymized public payout showcase + live completed withdrawals) ----------
const PAYMENT_PROOF_BASE_AMOUNT = 23491;
const PAYMENT_PROOF_BASE_COUNT = 74;
const PAYMENT_PROOF_SHOWCASE = [
  { initial: "A", name: "Ar ***", method: "Nagad personal", dateBn: "31 ডিসেম্বর 2026", dateEn: "31 Dec 2026", amount: 300 },
  { initial: "A", name: "Afi***", method: "Bkash personal", dateBn: "30 ডিসেম্বর 2026", dateEn: "30 Dec 2026", amount: 300 },
  { initial: "R", name: "RX ***", method: "Bkash personal", dateBn: "30 ডিসেম্বর 2026", dateEn: "30 Dec 2026", amount: 300 },
  { initial: "R", name: "Rai***", method: "Nagad personal", dateBn: "30 ডিসেম্বর 2026", dateEn: "30 Dec 2026", amount: 700 },
  { initial: "H", name: "Hio***", method: "Bkash personal", dateBn: "30 ডিসেম্বর 2026", dateEn: "30 Dec 2026", amount: 300 },
  { initial: "s", name: "s.m***", method: "Bkash personal", dateBn: "30 ডিসেম্বর 2026", dateEn: "30 Dec 2026", amount: 300 }
];

function maskPayoutName(raw) {
  const clean = String(raw || "User").trim();
  if (!clean) return "Us***";
  if (clean.length <= 2) return `${clean} ***`;
  const prefix = clean.slice(0, 3);
  return prefix.endsWith(" ") ? `${prefix}***` : `${prefix}***`;
}

function formatProofDate(ts, isBn) {
  if (!ts) return isBn ? "সম্প্রতি" : "Recently";
  try {
    const d = typeof ts.toDate === "function" ? ts.toDate() : new Date(ts);
    if (Number.isNaN(d.getTime())) return isBn ? "সম্প্রতি" : "Recently";
    const timeStr = d.toLocaleTimeString("en-US", { hour: "2-digit", minute: "2-digit", hour12: true });
    if (isBn) {
      const bnMonths = ["জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"];
      return `${d.getDate()} ${bnMonths[d.getMonth()]} ${d.getFullYear()} • ${timeStr}`;
    }
    const dateStr = d.toLocaleDateString("en-GB", { day: "2-digit", month: "short", year: "numeric" });
    return `${dateStr} • ${timeStr}`;
  } catch {
    return isBn ? "সম্প্রতি" : "Recently";
  }
}

function formatProofMethod(method) {
  const m = String(method || "").toUpperCase();
  if (m === "NAGAD") return "Nagad personal";
  if (m === "BKASH") return "Bkash personal";
  if (m.startsWith("RECHARGE_")) return `Mobile Recharge (${m.replace("RECHARGE_", "")})`;
  return m || "Bkash personal";
}

const _syncedPaymentProofIds = new Set();
async function syncCompletedWithdrawalsToPaymentProofs() {
  if (!state.isAdmin || !Array.isArray(state.adminWithdrawals) || !state.adminWithdrawals.length) return;
  const proofById = new Map((state.paymentProofs || []).map((p) => [p.id, p]));
  for (const w of state.adminWithdrawals.slice(0, 80)) {
    if (!w || !w.id) continue;
    const wStatus = String(w.status || "PENDING").toUpperCase();
    const existing = proofById.get(w.id);

    if (wStatus === "REJECTED") {
      if (existing && !_syncedPaymentProofIds.has(`del_${w.id}`)) {
        _syncedPaymentProofIds.add(`del_${w.id}`);
        try { await deleteDoc(doc(db, "payment_proofs", w.id)); } catch { _syncedPaymentProofIds.delete(`del_${w.id}`); }
      }
      continue;
    }

    const desiredStatus = wStatus === "COMPLETED" ? "COMPLETED" : "PENDING";
    const existingStatus = existing ? String(existing.status || "COMPLETED").toUpperCase() : "";
    if (existing && existingStatus === desiredStatus) continue;

    const key = `${w.id}_${desiredStatus}`;
    if (_syncedPaymentProofIds.has(key)) continue;
    const amt = Math.max(1, Math.round(Number(w.amount || 0)));
    if (!amt) continue;
    _syncedPaymentProofIds.add(key);
    const rawName = String(w.userName || "User").trim() || "User";
    try {
      await setDoc(doc(db, "payment_proofs", w.id), {
        initial: rawName.charAt(0).slice(0, 4) || "U",
        maskedName: maskPayoutName(rawName).slice(0, 24),
        method: formatProofMethod(w.method).slice(0, 40),
        amount: Math.min(1000000, amt),
        status: desiredStatus,
        paidAt: w.updatedAt || w.createdAt || serverTimestamp()
      });
    } catch (err) {
      _syncedPaymentProofIds.delete(key);
      console.warn("[payment_proof_sync]", w.id, err?.code || err?.message);
    }
  }
}

function renderPaymentProofView() {
  const isBn = state.lang !== "en";
  // Single live public source of truth so EVERY user and Admin ALWAYS sees the exact same totals & payout list.
  const seenIds = new Set();
  const liveRaw = [];
  for (const p of (state.paymentProofs || [])) {
    if (!p) continue;
    if (p.id && seenIds.has(p.id)) continue;
    if (p.id) seenIds.add(p.id);
    liveRaw.push(p);
  }

  liveRaw.sort((a, b) => {
    const ta = a.paidAt?.toMillis ? a.paidAt.toMillis() : 0;
    const tb = b.paidAt?.toMillis ? b.paidAt.toMillis() : 0;
    return tb - ta;
  });

  const liveSum = liveRaw.reduce((acc, p) => acc + Math.max(0, Math.round(Number(p.amount || 0))), 0);
  const totalAmount = PAYMENT_PROOF_BASE_AMOUNT + liveSum;
  const totalCount = PAYMENT_PROOF_BASE_COUNT + liveRaw.length;

  const liveEntries = liveRaw.slice(0, 80).map((p) => {
    const st = String(p.status || "COMPLETED").toUpperCase();
    return {
      initial: String(p.initial || "U").slice(0, 2),
      name: String(p.maskedName || "Us***"),
      method: String(p.method || "Bkash personal"),
      dateLabel: formatProofDate(p.paidAt, isBn),
      amount: Math.max(0, Math.round(Number(p.amount || 0))),
      status: st
    };
  });

  const showcaseEntries = PAYMENT_PROOF_SHOWCASE.map((item) => ({
    initial: item.initial,
    name: item.name,
    method: item.method,
    dateLabel: isBn ? item.dateBn : item.dateEn,
    amount: item.amount,
    status: "COMPLETED"
  }));

  const entries = [...liveEntries, ...showcaseEntries];

  return `
    <div class="nx-pp-page">
      <button type="button" class="nx-dq-back-pill" data-nav-tab="home">
        <span aria-hidden="true">←</span>
        <span>${isBn ? "ফিরে যান" : "Go Back"}</span>
      </button>

      <section class="nx-pp-hero">
        <h1 class="nx-pp-hero-title">${isBn ? "পেমেন্ট প্রুফ" : "Payment Proof"}</h1>
        <p class="nx-pp-hero-sub">${isBn ? "আমাদের ইউজাররা যে টাকা তুলেছেন" : "Withdrawals received by our users"}</p>
        <div class="nx-pp-stats">
          <div class="nx-pp-stat-tile">
            <div class="nx-pp-stat-val nx-num">৳${totalAmount.toLocaleString("en-US")}</div>
            <div class="nx-pp-stat-lbl">${isBn ? "মোট পেমেন্ট" : "Total Paid"}</div>
          </div>
          <div class="nx-pp-stat-tile">
            <div class="nx-pp-stat-val nx-num">${totalCount.toLocaleString("en-US")}</div>
            <div class="nx-pp-stat-lbl">${isBn ? "বার" : "Times"}</div>
          </div>
        </div>
      </section>

      <div class="nx-pp-list">
        ${entries.map((entry) => `
          <article class="nx-pp-card">
            <div class="nx-pp-avatar" aria-hidden="true">${escapeHtml(entry.initial)}</div>
            <div class="nx-pp-meta">
              <div class="nx-pp-name">${escapeHtml(entry.name)}</div>
              <div class="nx-pp-sub">${escapeHtml(entry.method)}, ${escapeHtml(entry.dateLabel)}</div>
            </div>
            <div class="nx-pp-amt-pill nx-num">৳${entry.amount.toLocaleString("en-US")}</div>
          </article>`).join("")}
      </div>
    </div>
  `;
}

// ---------- TRANSACTIONS ----------
function renderTransactionsView() {
  const isBn = state.lang !== "en";
  return `
    <div class="subview-header">
      <button type="button" class="back-btn" data-nav-tab="home">← ${isBn ? "হোম" : "Home"}</button>
      <strong>${isBn ? "সকল লেনদেন" : "All Transactions"}</strong>
    </div>
    ${state.transactions.length ? state.transactions.map(txRowHtml).join("") : `<div class="empty-state">${isBn ? "কোনো লেনদেন নেই।" : "No transactions yet."}</div>`}
  `;
}

// ---------- SPIN & WIN VIEW (EXACT MATCH TO SCREENSHOTS 3, 4 & 5) ----------
function buildSpinWheelSvg() {
  const cx = 150, cy = 150, r = 132, rimR = 141;
  const slices = SPIN_SLICES.map((sl, i) => {
    const startDeg = i * 45 - 90;
    const endDeg = startDeg + 45;
    const rad1 = (startDeg * Math.PI) / 180;
    const rad2 = (endDeg * Math.PI) / 180;
    const x1 = cx + r * Math.cos(rad1);
    const y1 = cy + r * Math.sin(rad1);
    const x2 = cx + r * Math.cos(rad2);
    const y2 = cy + r * Math.sin(rad2);
    const midDeg = startDeg + 22.5;
    const midRad = (midDeg * Math.PI) / 180;
    const tx = cx + 86 * Math.cos(midRad);
    const ty = cy + 86 * Math.sin(midRad);
    return `
      <path d="M${cx},${cy} L${x1.toFixed(2)},${y1.toFixed(2)} A${r},${r} 0 0,1 ${x2.toFixed(2)},${y2.toFixed(2)} Z" fill="${sl.color}" />
      <text x="${tx.toFixed(2)}" y="${ty.toFixed(2)}" fill="${sl.textColor}" font-size="${sl.label.length > 6 ? 12.5 : 14.5}" font-weight="900" font-family="Plus Jakarta Sans,sans-serif" text-anchor="middle" dominant-baseline="central" transform="rotate(${midDeg + 90} ${tx.toFixed(2)} ${ty.toFixed(2)})">${sl.label}</text>
    `;
  }).join("");
  const dots = Array.from({ length: 36 }).map((_, i) => {
    const a = (i * 10 * Math.PI) / 180;
    const dx = cx + rimR * Math.cos(a);
    const dy = cy + rimR * Math.sin(a);
    return `<circle cx="${dx.toFixed(2)}" cy="${dy.toFixed(2)}" r="2.7" fill="#ffffff" />`;
  }).join("");
  return `<svg viewBox="0 0 300 300" aria-label="Spin Wheel">
    <circle cx="150" cy="150" r="149" fill="#0f172a" />
    ${slices}
    <circle cx="150" cy="150" r="${r}" fill="none" stroke="rgba(15,23,42,0.18)" stroke-width="1.5" />
    ${dots}
  </svg>`;
}

function renderSpinView() {
  const isBn = state.lang !== "en";
  const p = state.profile;
  const credits = Number(p.spinCredits || 0);
  const doneCount = Number(p.totalSpinsDone || 0);
  const winners = state.spinPlays || [];

  return `
    ${renderScrollingNoticeBar()}

    <div class="nx-spin-rules">
      <div class="nx-spin-rules-ico" aria-hidden="true">
        <svg width="28" height="28" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M8.8 3.2C7.15 3.2 5.9 4.35 5.9 5.8C5.9 6.35 6.08 6.85 6.38 7.2H4.2C3.32 7.2 2.6 7.92 2.6 8.8V10.6C2.6 11.2 3.08 11.65 3.65 11.65H11.05V7.2H9.6C10.55 6.3 11.2 5.3 11.2 4.45C11.2 3.72 10.12 3.2 8.8 3.2ZM8.8 4.8C9.28 4.8 9.52 5.0 9.52 5.25C9.52 5.65 8.95 6.35 8.05 7.05C7.68 6.72 7.52 6.28 7.52 5.85C7.52 5.2 8.08 4.8 8.8 4.8ZM15.2 3.2C13.88 3.2 12.8 3.72 12.8 4.45C12.8 5.3 13.45 6.3 14.4 7.2H12.95V11.65H20.35C20.92 11.65 21.4 11.2 21.4 10.6V8.8C21.4 7.92 20.68 7.2 19.8 7.2H17.62C17.92 6.85 18.1 6.35 18.1 5.8C18.1 4.35 16.85 3.2 15.2 3.2ZM15.2 4.8C15.92 4.8 16.48 5.2 16.48 5.85C16.48 6.28 16.32 6.72 15.95 7.05C15.05 6.35 14.48 5.65 14.48 5.25C14.48 5.0 14.72 4.8 15.2 4.8Z"/><path d="M4.1 13.05H11.05V20.6H5.9C4.9 20.6 4.1 19.8 4.1 18.8V13.05Z"/><path d="M12.95 13.05H19.9V18.8C19.9 19.8 19.1 20.6 18.1 20.6H12.95V13.05Z"/></svg>
      </div>
      <div>
        <h3>${isBn ? "স্পিন নিয়মাবলী" : "Spin Rules"}</h3>
        <p>${isBn ? `স্পিন ঘুরিয়ে আপনি দারুণ সব প্রাইজ জিততে পারেন। জেতা টাকা সাথে সাথে আপনার মেইন ব্যালেন্সে যোগ হয়ে যাবে! (ব্যালেন্স ছাড়া স্পিন করা যাবে না — প্রতি স্পিন ৳${toBnDigits(SPIN_PRICE_BDT)})` : `Spin to win instant cash prizes added straight to your main balance! (Paid spins only: ৳${SPIN_PRICE_BDT} per spin)`}</p>
      </div>
    </div>

    <div class="nx-spin-card">
      <div class="nx-spin-pill">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="2" fill="currentColor"/><path d="M12 3v7M12 14v7M3 12h7M14 12h7"/></svg>
        <span>${isBn ? "স্পিন করুন ও জিতুন" : "Spin & Win"}</span>
      </div>
      <h2 class="nx-spin-heading">${isBn ? "ভাগ্য পরীক্ষা করুন" : "Try Your Luck"}</h2>

      <div class="nx-spin-wheel-wrap">
        <div class="nx-spin-pointer" aria-hidden="true"></div>
        <div class="nx-spin-outer-glow">
          <div id="nx-spin-rotator" class="nx-spin-rotator" style="transform:rotate(${state.spinRotation || 0}deg);">
            ${buildSpinWheelSvg()}
          </div>
          <div class="nx-spin-cap" aria-hidden="true"></div>
        </div>
      </div>

      <button type="button" id="nx-spin-now-btn" class="nx-spin-cta" ${state.isSpinning ? "disabled" : ""}>
        <svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="12" r="10" fill="#fff"/><polygon points="10,8 16,12 10,16" fill="#e6005c"/></svg>
        <span>${state.isSpinning ? (isBn ? "ঘুরছে..." : "Spinning...") : (isBn ? "ঘুরাতে ক্লিক করুন" : "Click to Spin")}</span>
      </button>
    </div>

    <div class="nx-spin-count-card">
      <div class="nx-spin-count-title">${isBn ? "আপনার স্পিন সংখ্যা" : "Your Spin Count"}</div>
      <div class="nx-spin-count-box">${isBn ? toBnDigits(credits) : credits}</div>
      <div class="nx-spin-done-pill">
        ${isBn ? `আপনি মোট ${toBnDigits(doneCount)} বার স্পিন করেছেন` : `Total spins played: ${doneCount}`}
      </div>
      <div>
        <button type="button" id="nx-buy-spin-btn" class="nx-spin-buy-btn">
          <svg width="19" height="19" viewBox="0 0 24 24" fill="currentColor"><path d="M7 18a2 2 0 1 0 0 4 2 2 0 0 0 0-4zm10 0a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM5.16 5l.94 2H20a1 1 0 0 1 .96 1.27l-1.9 6.65A2 2 0 0 1 17.14 16H8.1a2 2 0 0 1-1.9-1.37L3.1 4H1.5a1 1 0 1 1 0-2H4a1 1 0 0 1 .95.68L5.16 5z"/></svg>
          <span>${isBn ? "আরও স্পিন কিনুন" : "Buy More Spins"}</span>
        </button>
      </div>
    </div>

    <div class="nx-winner-card">
      <div class="nx-winner-head">
        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#2563eb" stroke-width="2"><circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/></svg>
        <span>${isBn ? "গ্লোবাল উইনার লিস্ট" : "Global Winner List"}</span>
      </div>
      ${winners.length ? winners.map((w) => {
        const nm = String(w.userName || "User").trim();
        const ini = nm.charAt(0).toUpperCase();
        const isFree = w.kind === "FREE_SPIN";
        return `
          <div class="nx-winner-row">
            <span class="nx-winner-avatar">${escapeHtml(ini)}</span>
            <div style="min-width:0;flex:1;">
              <div class="nx-winner-name">${escapeHtml(nm)}</div>
              <div class="nx-winner-time">${escapeHtml(relativeTimeText(w.createdAt, isBn))}</div>
            </div>
            <span class="nx-winner-amt ${isFree ? "free" : ""}">${isFree ? (isBn ? "ফ্রি স্পিন" : "FREE SPIN") : `+ ৳${Number(w.prizeAmount || 0).toFixed(2)}`}</span>
          </div>
        `;
      }).join("") : `
        <div style="text-align:center;color:#64748b;font-weight:700;padding:24px 8px;">
          ${isBn ? "এখনো কোনো স্পিন উইনার নেই — প্রথম উইনার হোন আপনিই!" : "No spin winners yet — be the first!"}
        </div>
      `}
    </div>
  `;
}

const SCRATCH_CARD_PRICE_BDT = 10;

function pickWeightedScratchPrize() {
  const pool = [
    { amount: 1, w: 22 },
    { amount: 2, w: 24 },
    { amount: 5, w: 22 },
    { amount: 8, w: 10 },
    { amount: 10, w: 9 },
    { amount: 15, w: 6 },
    { amount: 20, w: 4 },
    { amount: 25, w: 2 },
    { amount: 50, w: 1 }
  ];
  const total = pool.reduce((s, x) => s + x.w, 0);
  let r = Math.random() * total;
  for (const item of pool) {
    r -= item.w;
    if (r <= 0) return item.amount;
  }
  return 2;
}

function renderScratchCardView() {
  const isBn = state.lang !== "en";
  const bal = Number(state.profile?.balance || 0);
  const poisha = Number(state.profile?.balancePoisha || 0);
  const credits = Math.max(0, Math.floor(Number(state.profile?.scratchCredits || 0)));
  const winners = state.scratchPlays || [];

  if (credits > 0 && !state.scratchPendingPrize && !state.scratchClaimedPrize) {
    state.scratchPendingPrize = pickWeightedScratchPrize();
  }
  const activePrize = state.scratchClaimedPrize || state.scratchPendingPrize || 5;
  const walletSvg = `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="2" y="6" width="20" height="13" rx="3"/><path d="M16 12.5h2"/><path d="M5 6V5a2 2 0 0 1 2-2h10"/></svg>`;
  const cartSvg = `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="9" cy="20" r="1.5"/><circle cx="18" cy="20" r="1.5"/><path d="M2 3h3l2.6 11.4a2 2 0 0 0 2 1.6h8.2a2 2 0 0 0 1.9-1.4L22 7H6"/></svg>`;
  const wandSvg = `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 4V2M15 16v-2M8 9h2M20 9h2M17.8 11.8L19 13M17.8 6.2L19 5M3 21l9-9M12.2 6.2L11 5"/></svg>`;
  const globeSvg = `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="#2563eb" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/></svg>`;
  const boxHeartSvg = `<svg width="64" height="64" viewBox="0 0 64 64" fill="none" aria-hidden="true"><path d="M14 26l6-12h24l6 12v22a4 4 0 0 1-4 4H18a4 4 0 0 1-4-4V26z" stroke="#cbd5e1" stroke-width="4" stroke-linejoin="round"/><path d="M14 26h36" stroke="#cbd5e1" stroke-width="4"/><path d="M32 45s-8.5-5.2-8.5-10.2a4.6 4.6 0 0 1 8.5-2.4 4.6 4.6 0 0 1 8.5 2.4C40.5 39.8 32 45 32 45z" fill="#cbd5e1"/></svg>`;
  const avatarColors = ["#ec0f65", "#059669", "#2563eb", "#7c3aed", "#ea580c", "#0f766e"];

  let cardsBody = "";
  if (state.scratchClaimedPrize) {
    cardsBody = `
      <div class="sc-stage-wrap">
        <div class="sc-card-frame">
          <div class="sc-prize-underlay">
            <span class="sc-prize-badge">${isBn ? "🎉 অভিনন্দন! জিতেছেন" : "🎉 Congratulations! You won"}</span>
            <div class="sc-prize-amt">+৳${Number(state.scratchClaimedPrize).toFixed(2)}</div>
            <div class="sc-prize-sub">${isBn ? "সরাসরি আপনার ব্যালেন্সে যোগ হয়েছে" : "Added directly to your balance"}</div>
          </div>
        </div>
        <button type="button" id="sc-next-card-btn" class="sc-buy-now-btn">
          ${credits > 0 ? (isBn ? `আরেকটি কার্ড ঘষুন (${toBnDigits(credits)}টি বাকি)` : `Scratch Next Card (${credits} left)`) : (isBn ? "আরও কার্ড কিনুন" : "Buy More Cards")}
        </button>
      </div>
    `;
  } else if (credits > 0) {
    cardsBody = `
      <div class="sc-stage-wrap">
        <div class="sc-card-frame">
          <div class="sc-prize-underlay">
            <span class="sc-prize-badge">${isBn ? "🎁 আপনার পুরস্কার" : "🎁 Your Reward"}</span>
            <div class="sc-prize-amt">+৳${Number(activePrize).toFixed(2)}</div>
            <div class="sc-prize-sub">${isBn ? "ঘষে সম্পূর্ণ কার্ড খুলুন" : "Keep scratching to claim"}</div>
          </div>
          <canvas id="sc-scratch-canvas" class="sc-scratch-canvas" width="340" height="196" aria-label="${isBn ? "স্ক্র্যাচ কার্ড" : "Scratch Card"}"></canvas>
        </div>
        <div class="sc-helper-row">
          <span id="sc-progress-label">${isBn ? "আঙুল দিয়ে ঘষে কার্ডটি খুলুন" : "Scratch with finger or mouse"}</span>
          <button type="button" id="sc-reveal-now-btn" class="sc-reveal-btn">${isBn ? "পুরস্কার দেখুন" : "Reveal"}</button>
        </div>
      </div>
    `;
  } else {
    cardsBody = `
      <div class="sc-empty-box">
        <div class="sc-empty-ico">${boxHeartSvg}</div>
        <p class="sc-empty-text">${isBn ? "আপনার কাছে কোনো অব্যবহৃত কার্ড নেই!" : "You have no unused scratch cards!"}</p>
        <button type="button" id="sc-empty-buy-btn" class="sc-buy-now-btn">${isBn ? "এখনই কিনুন" : "Buy Now"}</button>
      </div>
    `;
  }

  return `
    <div class="sc-page">
      <div class="sc-balance-card">
        <div class="sc-bal-left">
          <div class="sc-bal-label">${walletSvg}<span>${isBn ? "বর্তমান ব্যালেন্স" : "Current Balance"}</span></div>
          <div class="sc-bal-amount">${formatWalletBdt(bal, poisha)}</div>
        </div>
        <button type="button" id="sc-buy-top-btn" class="sc-buy-pill-btn">
          ${cartSvg}
          <span>${isBn ? "কার্ড কিনুন" : "Buy Card"}</span>
        </button>
      </div>

      <section class="sc-glass-card">
        <div class="sc-section-head">
          <h2 class="sc-section-title">${wandSvg}<span>${isBn ? "আপনার স্ক্র্যাচ কার্ডসমূহ" : "Your Scratch Cards"}</span></h2>
          ${credits > 0 ? `<span class="sc-count-chip">${isBn ? `${toBnDigits(credits)}টি কার্ড` : `${credits} left`}</span>` : ""}
        </div>
        ${cardsBody}
      </section>

      <section class="sc-glass-card">
        <div class="sc-section-head">
          <h2 class="sc-section-title dark">${globeSvg}<span>${isBn ? "গ্লোবাল উইনার লিস্ট" : "Global Winner List"}</span></h2>
        </div>
        <div class="sc-winners-list">
          ${winners.length ? winners.slice(0, 20).map((w, idx) => {
            const name = String(w.userName || "User");
            const init = name.trim().charAt(0).toUpperCase() || "U";
            const bg = avatarColors[idx % avatarColors.length];
            const amt = Number(w.prizeAmount || 0).toFixed(2);
            return `
              <div class="sc-winner-row">
                <div class="sc-winner-avatar" style="background:${bg};">${escapeHtml(init)}</div>
                <div class="sc-winner-info">
                  <div class="sc-winner-name">${escapeHtml(name)}</div>
                  <div class="sc-winner-time">${escapeHtml(relativeTimeText(w.createdAt, isBn))}</div>
                </div>
                <div class="sc-winner-badge">+ ৳${amt}</div>
              </div>
            `;
          }).join("") : `<div class="empty-state" style="padding:18px 8px;">${isBn ? "এখনো কোনো উইনার নেই — প্রথম কার্ড কিনে ঘষে জিতে নিন!" : "No winners yet — buy a scratch card and be the first!"}</div>`}
        </div>
      </section>
    </div>
  `;
}

function openBuyScratchModal() {
  const isBn = state.lang !== "en";
  const bal = Math.floor(Number(state.profile?.balance || 0));
  let qty = 1;
  const presets = [1, 2, 5, 10];
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.12rem;font-weight:900;color:#0f172a;">${isBn ? "🎁 ক্যাশ কার্ড (স্ক্র্যাচ কার্ড) কিনুন" : "🎁 Buy Scratch Cards"}</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <p style="font-size:0.86rem;color:#475569;font-weight:600;margin-bottom:8px;">
      ${isBn ? `বর্তমান ব্যালেন্স: <strong style="color:var(--brand-primary);">৳${bal}</strong> • প্রতি কার্ড <strong>৳${toBnDigits(SCRATCH_CARD_PRICE_BDT)}</strong>` : `Balance: <strong style="color:var(--brand-primary);">৳${bal}</strong> • ৳${SCRATCH_CARD_PRICE_BDT} each`}
    </p>
    <div class="nx-buy-pack-grid">
      ${presets.map((q) => `
        <button type="button" class="nx-buy-pack" data-sc-preset="${q}">
          <strong>${isBn ? `${toBnDigits(q)}টি কার্ড` : `${q} Card${q > 1 ? "s" : ""}`}</strong>
          <span>৳${q * SCRATCH_CARD_PRICE_BDT}</span>
        </button>
      `).join("")}
    </div>
    <div class="sc-qty-stepper">
      <button type="button" id="sc-qty-minus" class="sc-qty-btn" aria-label="কমান">−</button>
      <span id="sc-qty-display" class="sc-qty-val">${isBn ? "১টি কার্ড" : "1 Card"}</span>
      <button type="button" id="sc-qty-plus" class="sc-qty-btn" aria-label="বাড়ান">+</button>
    </div>
    <div class="sc-total-box">
      <span>${isBn ? "মোট খরচ" : "Total Cost"}</span>
      <strong id="sc-total-display">৳${SCRATCH_CARD_PRICE_BDT}</strong>
    </div>
    <button type="button" id="sc-confirm-buy-btn" class="sc-buy-now-btn" style="width:100%;">
      ${isBn ? "কার্ড কিনুন" : "Confirm Purchase"}
    </button>
    <button type="button" class="btn-outline" data-sc-go-deposit style="width:100%;margin-top:8px;">
      ${isBn ? "ব্যালেন্স কম? ডিপোজিট করুন" : "Low balance? Deposit Now"}
    </button>
  `);
  const modal = document.getElementById("modal-root");
  const syncQty = () => {
    const qEl = modal?.querySelector("#sc-qty-display");
    const tEl = modal?.querySelector("#sc-total-display");
    if (qEl) qEl.textContent = isBn ? `${toBnDigits(qty)}টি কার্ড` : `${qty} Card${qty > 1 ? "s" : ""}`;
    if (tEl) tEl.textContent = `৳${qty * SCRATCH_CARD_PRICE_BDT}`;
  };
  modal?.querySelector("#sc-qty-minus")?.addEventListener("click", () => { qty = Math.max(1, qty - 1); syncQty(); });
  modal?.querySelector("#sc-qty-plus")?.addEventListener("click", () => { qty = Math.min(50, qty + 1); syncQty(); });
  modal?.querySelectorAll("[data-sc-preset]").forEach((btn) => {
    btn.addEventListener("click", () => {
      qty = Math.min(50, Math.max(1, parseInt(btn.dataset.scPreset, 10) || 1));
      syncQty();
    });
  });
  modal?.querySelector("[data-sc-go-deposit]")?.addEventListener("click", () => {
    closeModal();
    openSubView("deposit");
  });
  modal?.querySelector("#sc-confirm-buy-btn")?.addEventListener("click", async (ev) => {
    const btn = ev.currentTarget;
    const cost = qty * SCRATCH_CARD_PRICE_BDT;
    const curBal = Math.floor(Number(state.profile?.balance || 0));
    if (cost > curBal) {
      showToast(isBn ? "পর্যাপ্ত ব্যালেন্স নেই! আগে ডিপোজিট করুন।" : "Insufficient balance! Deposit first.", true);
      return;
    }
    btn.disabled = true;
    try {
      const txId = makeId("scbuy");
      const prevCards = Number(state.profile?.scratchCredits || 0);
      const batch = writeBatch(db);
      batch.update(doc(db, "users", state.user.uid), {
        balance: curBal - cost,
        scratchCredits: prevCards + qty,
        lastScratchBuyId: txId,
        updatedAt: serverTimestamp()
      });
      batch.set(doc(db, "transactions", txId), {
        userId: state.user.uid,
        type: "WITHDRAW",
        amount: cost,
        amountPoisha: 0,
        title: isBn ? `স্ক্র্যাচ কার্ড ক্রয় (${toBnDigits(qty)}টি)` : `Bought ${qty} Scratch Cards`,
        description: isBn ? `প্রতি কার্ড ৳${toBnDigits(SCRATCH_CARD_PRICE_BDT)}` : `৳${SCRATCH_CARD_PRICE_BDT} each`,
        method: "SCRATCH_BUY",
        referenceId: state.user.uid,
        status: "COMPLETED",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      await batch.commit();
      state.scratchClaimedPrize = null;
      if (!state.scratchPendingPrize) state.scratchPendingPrize = pickWeightedScratchPrize();
      closeModal();
      showToast(isBn ? `${toBnDigits(qty)}টি স্ক্র্যাচ কার্ড কেনা হয়েছে! এখন ঘষে জিতে নিন।` : `${qty} scratch card(s) added! Scratch now.`);
      renderApp();
    } catch (err) {
      showToast(err?.message || (isBn ? "কার্ড কেনা যায়নি।" : "Could not buy cards."), true);
      btn.disabled = false;
    }
  });
}

async function claimScratchCardPrize() {
  if (state.isScratching) return;
  const credits = Math.max(0, Math.floor(Number(state.profile?.scratchCredits || 0)));
  if (credits < 1) return;
  state.isScratching = true;
  const isBn = state.lang !== "en";
  const prize = state.scratchPendingPrize || pickWeightedScratchPrize();
  try {
    const playId = makeId("scplay");
    const prevBal = Math.floor(Number(state.profile?.balance || 0));
    const prevInc = Math.floor(Number(state.profile?.totalIncome || 0));
    const prevDone = Math.floor(Number(state.profile?.totalScratchDone || 0));
    const batch = writeBatch(db);
    batch.set(doc(db, "scratch_plays", playId), {
      userId: state.user.uid,
      userName: String(state.profile?.name || "User").trim().slice(0, 80) || "User",
      prizeAmount: prize,
      cardCost: SCRATCH_CARD_PRICE_BDT,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    batch.update(doc(db, "users", state.user.uid), {
      balance: prevBal + prize,
      totalIncome: prevInc + prize,
      scratchCredits: credits - 1,
      totalScratchDone: prevDone + 1,
      lastScratchPlayId: playId,
      updatedAt: serverTimestamp()
    });
    batch.set(doc(db, "transactions", `scwin_${playId}`), {
      userId: state.user.uid,
      type: "EARNING",
      amount: prize,
      amountPoisha: 0,
      title: isBn ? `স্ক্র্যাচ কার্ড উইন (+৳${prize})` : `Scratch Card Win (+৳${prize})`,
      description: isBn ? "গিফট স্ক্র্যাচ কার্ড থেকে সরাসরি আয়" : "Won from Gift Scratch Card",
      method: "SCRATCH_WIN",
      referenceId: playId,
      status: "COMPLETED",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    await batch.commit();
    state.scratchClaimedPrize = prize;
    state.scratchPendingPrize = null;
    showToast(isBn ? `🎉 অভিনন্দন! আপনি ৳${prize} জিতেছেন!` : `🎉 Congratulations! You won ৳${prize}!`);
  } catch (err) {
    showToast(err?.message || (isBn ? "পুরস্কার যোগ করা যায়নি।" : "Could not claim prize."), true);
  } finally {
    state.isScratching = false;
    renderApp();
  }
}

function initScratchCanvas(canvas) {
  const ctx = canvas.getContext("2d");
  if (!ctx) return;
  const w = canvas.width;
  const h = canvas.height;
  // Metallic rose-gold holographic scratch foil layer
  const grad = ctx.createLinearGradient(0, 0, w, h);
  grad.addColorStop(0, "#ec0f65");
  grad.addColorStop(0.5, "#f472a8");
  grad.addColorStop(1, "#c4004c");
  ctx.globalCompositeOperation = "source-over";
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, w, h);

  // Subtle decorative sheen circles & sparkle dots
  ctx.fillStyle = "rgba(255,255,255,0.16)";
  ctx.beginPath(); ctx.arc(w * 0.16, h * 0.25, 58, 0, Math.PI * 2); ctx.fill();
  ctx.beginPath(); ctx.arc(w * 0.88, h * 0.82, 72, 0, Math.PI * 2); ctx.fill();

  ctx.fillStyle = "rgba(255,255,255,0.88)";
  ctx.font = "800 18px 'Hind Siliguri', sans-serif";
  ctx.textAlign = "center";
  ctx.fillText("✨ আঙুল দিয়ে ঘষে পুরস্কার দেখুন ✨", w / 2, h / 2 - 4);
  ctx.fillStyle = "rgba(255,255,255,0.78)";
  ctx.font = "700 13px 'Hind Siliguri', sans-serif";
  ctx.fillText("SCRATCH TO WIN CASH", w / 2, h / 2 + 22);

  let drawing = false;
  let claimed = false;
  let moveCount = 0;

  const getPos = (ev) => {
    const rect = canvas.getBoundingClientRect();
    const clientX = ev.touches ? ev.touches[0].clientX : ev.clientX;
    const clientY = ev.touches ? ev.touches[0].clientY : ev.clientY;
    return {
      x: ((clientX - rect.left) / rect.width) * w,
      y: ((clientY - rect.top) / rect.height) * h
    };
  };

  const checkProgress = () => {
    if (claimed) return;
    const data = ctx.getImageData(0, 0, w, h).data;
    let transparent = 0;
    const step = 16;
    let total = 0;
    for (let i = 3; i < data.length; i += 4 * step) {
      total++;
      if (data[i] < 128) transparent++;
    }
    const pct = total ? Math.round((transparent / total) * 100) : 0;
    const lbl = document.getElementById("sc-progress-label");
    if (lbl) lbl.textContent = `${toBnDigits(pct)}% ঘষা হয়েছে`;
    if (pct >= 42) {
      claimed = true;
      claimScratchCardPrize();
    }
  };

  const scratch = (ev) => {
    if (!drawing || claimed) return;
    ev.preventDefault();
    const { x, y } = getPos(ev);
    ctx.globalCompositeOperation = "destination-out";
    ctx.beginPath();
    ctx.arc(x, y, 26, 0, Math.PI * 2);
    ctx.fill();
    moveCount++;
    if (moveCount % 6 === 0) checkProgress();
  };

  const start = (ev) => { drawing = true; scratch(ev); };
  const stop = () => { if (drawing) { drawing = false; checkProgress(); } };

  canvas.addEventListener("mousedown", start);
  canvas.addEventListener("mousemove", scratch);
  window.addEventListener("mouseup", stop);
  canvas.addEventListener("touchstart", start, { passive: false });
  canvas.addEventListener("touchmove", scratch, { passive: false });
  window.addEventListener("touchend", stop);
}

function openBuySpinModal() {
  const isBn = state.lang !== "en";
  const bal = Math.floor(Number(state.profile?.balance || 0));
  const packs = [1, 3, 5, 10];
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.1rem;font-weight:900;color:#0f172a;">${isBn ? "স্পিন কিনুন (ব্যালেন্স দিয়ে)" : "Buy Spins with Balance"}</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <p style="font-size:0.86rem;color:#475569;font-weight:600;margin-bottom:4px;">
      ${isBn ? `বর্তমান ব্যালেন্স: <strong style="color:#e6005c;">৳${bal}</strong> • প্রতি স্পিন <strong>৳${toBnDigits(SPIN_PRICE_BDT)}</strong>` : `Balance: <strong style="color:#e6005c;">৳${bal}</strong> • ৳${SPIN_PRICE_BDT} per spin`}
    </p>
    <div class="nx-buy-pack-grid">
      ${packs.map((q) => `
        <button type="button" class="nx-buy-pack" data-buy-spin-qty="${q}">
          <strong>${isBn ? `${toBnDigits(q)}টি স্পিন` : `${q} Spin${q > 1 ? "s" : ""}`}</strong>
          <span>৳${q * SPIN_PRICE_BDT}</span>
        </button>
      `).join("")}
    </div>
    <button type="button" class="apk-ref-copy-cta" data-open-sub-modal="deposit" style="margin-top:6px;">
      ${isBn ? "ব্যালেন্স কম? ডিপোজিট করুন" : "Low balance? Deposit Now"}
    </button>
  `);
  const modal = document.getElementById("modal-root");
  modal?.querySelector("[data-open-sub-modal='deposit']")?.addEventListener("click", () => {
    closeModal();
    openSubView("deposit");
  });
  modal?.querySelectorAll("[data-buy-spin-qty]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const qty = parseInt(btn.dataset.buySpinQty, 10) || 1;
      const cost = qty * SPIN_PRICE_BDT;
      if (cost > Math.floor(Number(state.profile?.balance || 0))) {
        showToast(isBn ? "পর্যাপ্ত ব্যালেন্স নেই! আগে ডিপোজিট করুন।" : "Insufficient balance! Deposit first.", true);
        return;
      }
      btn.disabled = true;
      try {
        const txId = makeId("sbuy");
        const prevBal = Math.floor(Number(state.profile.balance || 0));
        const prevSpins = Number(state.profile.spinCredits || 0);
        const batch = writeBatch(db);
        batch.update(doc(db, "users", state.user.uid), {
          balance: prevBal - cost,
          spinCredits: prevSpins + qty,
          lastSpinBuyId: txId,
          updatedAt: serverTimestamp()
        });
        batch.set(doc(db, "transactions", txId), {
          userId: state.user.uid,
          type: "WITHDRAW",
          amount: cost,
          amountPoisha: 0,
          title: isBn ? `স্পিন ক্রয় (${toBnDigits(qty)}টি)` : `Bought ${qty} Spins`,
          description: isBn ? `প্রতি স্পিন ৳${toBnDigits(SPIN_PRICE_BDT)}` : `৳${SPIN_PRICE_BDT} each`,
          method: "SPIN_BUY",
          referenceId: state.user.uid,
          status: "COMPLETED",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        await batch.commit();
        closeModal();
        showActionSuccessModal(
          isBn ? "স্পিন ক্রয় সফল!" : "Spins Purchased!",
          isBn ? `আপনার একাউন্টে ${toBnDigits(qty)}টি স্পিন যোগ হয়েছে।` : `${qty} spin(s) added to your account.`,
          `৳${cost} • +${qty} Spin`
        );
      } catch (err) {
        showToast(err?.message || (isBn ? "স্পিন কেনা যায়নি।" : "Could not purchase spins."), true);
        btn.disabled = false;
      }
    });
  });
}

function pickWeightedSpinIndex() {
  // Balanced weighted odds matching real wheel slices
  const weights = [
    { idx: 2, w: 30 }, // 2 TK
    { idx: 4, w: 28 }, // 5 TK
    { idx: 0, w: 16 }, // 12 TK
    { idx: 5, w: 10 }, // 15 TK
    { idx: 6, w: 8 },  // FREE SPIN
    { idx: 3, w: 4 },  // 20 TK
    { idx: 1, w: 3 },  // 30 TK
    { idx: 7, w: 1 }   // 50 TK
  ];
  const total = weights.reduce((s, x) => s + x.w, 0);
  let r = Math.random() * total;
  for (const item of weights) {
    r -= item.w;
    if (r <= 0) return item.idx;
  }
  return 2;
}

async function handleSpinClick() {
  const isBn = state.lang !== "en";
  if (state.isSpinning) return;
  const credits = Number(state.profile?.spinCredits || 0);
  if (credits < 1) {
    showToast(isBn ? "ব্যালেন্স ছাড়া স্পিন করা যাবে না! আগে স্পিন কিনুন।" : "Please buy spins with your balance first!", true);
    openBuySpinModal();
    return;
  }
  state.isSpinning = true;
  const btn = document.getElementById("nx-spin-now-btn");
  if (btn) btn.disabled = true;

  const idx = pickWeightedSpinIndex();
  const prize = SPIN_SLICES[idx];
  const targetOffset = (360 - (idx * 45 + 22.5)) % 360;
  const current = state.spinRotation || 0;
  const currentMod = ((current % 360) + 360) % 360;
  const delta = ((targetOffset - currentMod) + 360) % 360;
  const nextRot = current + 360 * 6 + delta;
  state.spinRotation = nextRot;

  const rotator = document.getElementById("nx-spin-rotator");
  if (rotator) rotator.style.transform = `rotate(${nextRot}deg)`;

  setTimeout(async () => {
    try {
      const playId = makeId("splay");
      const prevBal = Math.floor(Number(state.profile?.balance || 0));
      const prevInc = Math.floor(Number(state.profile?.totalIncome || 0));
      const prevSpins = Number(state.profile?.spinCredits || 0);
      const prevDone = Number(state.profile?.totalSpinsDone || 0);
      const isFree = prize.kind === "FREE_SPIN";
      const cashAmt = isFree ? 0 : prize.amount;

      const batch = writeBatch(db);
      batch.set(doc(db, "spin_plays", playId), {
        userId: state.user.uid,
        userName: String(state.profile?.name || "User").slice(0, 80),
        kind: prize.kind,
        prizeAmount: cashAmt,
        spinCost: 1,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      batch.update(doc(db, "users", state.user.uid), {
        balance: prevBal + cashAmt,
        totalIncome: prevInc + cashAmt,
        spinCredits: isFree ? prevSpins : Math.max(0, prevSpins - 1),
        totalSpinsDone: prevDone + 1,
        lastSpinPlayId: playId,
        updatedAt: serverTimestamp()
      });
      if (!isFree) {
        batch.set(doc(db, "transactions", `swin_${playId}`), {
          userId: state.user.uid,
          type: "EARNING",
          amount: cashAmt,
          amountPoisha: 0,
          title: isBn ? `স্পিন উইন (+৳${cashAmt})` : `Spin Win (+৳${cashAmt})`,
          description: isBn ? "লাকি স্পিন থেকে সরাসরি আয়" : "Won from Lucky Spin",
          method: "SPIN_WIN",
          referenceId: playId,
          status: "COMPLETED",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
      }
      await batch.commit();
      state.isSpinning = false;
      renderApp();
      showActionSuccessModal(
        isFree ? (isBn ? "অভিনন্দন! ফ্রি স্পিন!" : "Free Spin Won!") : (isBn ? "অভিনন্দন! আপনি জিতেছেন!" : "Congratulations!"),
        isFree
          ? (isBn ? "আপনি ১টি ফ্রি স্পিন জিতেছেন! আবার ঘুরান।" : "You won 1 FREE spin! Spin again.")
          : (isBn ? "জেতা টাকা সরাসরি আপনার মেইন ব্যালেন্সে যোগ হয়েছে।" : "Prize credited directly to your main balance."),
        isFree ? "FREE SPIN" : `+ ৳${cashAmt}.00`
      );
    } catch (err) {
      state.isSpinning = false;
      renderApp();
      showToast(err?.message || (isBn ? "স্পিন রেজাল্ট সেভ হয়নি।" : "Could not record spin."), true);
    }
  }, 4350);
}

function copyPlainText(text, okMsg) {
  const str = String(text || "");
  if (navigator.clipboard && typeof navigator.clipboard.writeText === "function") {
    navigator.clipboard.writeText(str)
      .then(() => showToast(okMsg))
      .catch(() => {
        try {
          const ta = document.createElement("textarea");
          ta.value = str;
          ta.style.position = "fixed";
          ta.style.opacity = "0";
          document.body.appendChild(ta);
          ta.select();
          document.execCommand("copy");
          document.body.removeChild(ta);
          showToast(okMsg);
        } catch {
          showToast("কপি করা যায়নি", true);
        }
      });
  } else {
    try {
      const ta = document.createElement("textarea");
      ta.value = str;
      ta.style.position = "fixed";
      ta.style.opacity = "0";
      document.body.appendChild(ta);
      ta.select();
      document.execCommand("copy");
      document.body.removeChild(ta);
      showToast(okMsg);
    } catch {
      showToast("কপি করা যায়নি", true);
    }
  }
}

const GMAIL_FIRST_NAMES = [
  "aaron", "adam", "alex", "andrew", "arjun", "blake", "brian", "caleb", "chris", "daniel",
  "david", "dylan", "elijah", "ethan", "evan", "felix", "gavin", "henry", "isaac", "jacob",
  "james", "jason", "jordan", "joshua", "kevin", "liam", "logan", "lucas", "mason", "matthew",
  "nathan", "noah", "oliver", "owen", "ryan", "samuel", "sophia", "maya", "aria", "chloe",
  "emma", "grace", "hannah", "lily", "nora", "olivia", "rachel", "sara", "zoe", "amina"
];
const GMAIL_LAST_NAMES = [
  "walton", "miller", "carter", "brooks", "parker", "turner", "hayes", "bennett", "foster", "coleman",
  "reed", "bailey", "morgan", "cooper", "hughes", "fisher", "murray", "graham", "ward", "bell",
  "shaw", "stone", "ford", "lane", "hunt", "ross", "webb", "sims", "west", "ellis",
  "grant", "perry", "powell", "long", "price", "wood", "hart", "palmer", "wells", "clark"
];

function secureRandInt(max) {
  if (window.crypto && typeof window.crypto.getRandomValues === "function") {
    const arr = new Uint32Array(1);
    window.crypto.getRandomValues(arr);
    return arr[0] % max;
  }
  return Math.floor(Math.random() * max);
}

function generateUnlimitedGmailPair() {
  const first = GMAIL_FIRST_NAMES[secureRandInt(GMAIL_FIRST_NAMES.length)];
  const last = GMAIL_LAST_NAMES[secureRandInt(GMAIL_LAST_NAMES.length)];
  const num = String(10000 + secureRandInt(90000));
  const email = `${first}${num}${last}@gmail.com`;
  const upper = "ABCDEFGHJKLMNPQRSTUVWXYZ";
  const lower = "abcdefghijkmnpqrstuvwxyz";
  const digits = "23456789";
  let password = "";
  for (let i = 0; i < 4; i++) password += upper[secureRandInt(upper.length)];
  for (let i = 0; i < 4; i++) password += lower[secureRandInt(lower.length)];
  for (let i = 0; i < 2; i++) password += digits[secureRandInt(digits.length)];
  const chars = password.split("");
  for (let i = chars.length - 1; i > 0; i--) {
    const j = secureRandInt(i + 1);
    const tmp = chars[i];
    chars[i] = chars[j];
    chars[j] = tmp;
  }
  return { email, password: chars.join("") };
}

function openGmailHistoryModal() {
  openSubView("gmail_history");
}

function renderGmailHistoryView() {
  const isBn = state.lang !== "en";
  const list = state.gmailSubmissions || [];
  const totalCount = list.length;
  const approvedCount = list.filter((x) => x.status === "APPROVED").length;
  const pendingCount = list.filter((x) => x.status === "PENDING").length;

  const googleGMark = (size, fill) => `<svg width="${size}" height="${size}" viewBox="0 0 24 24" aria-hidden="true"><path fill="${fill}" d="M21.8 10.2h-9.6v3.9h5.5c-.3 1.8-1.9 4.2-5.5 4.2-3.3 0-6-2.8-6-6.3s2.7-6.3 6-6.3c1.9 0 3.2.8 3.9 1.5l2.7-2.6C17.1 3 14.9 2 12.2 2 6.7 2 2.2 6.5 2.2 12s4.5 10 10 10c5.8 0 9.6-4.1 9.6-9.8 0-.7-.1-1.3-.2-2z"/></svg>`;

  const emptyEnvelopeSvg = `<svg width="52" height="52" viewBox="0 0 48 48" fill="none" aria-hidden="true">
    <path d="M8 14.5C8 12.6 9.6 11 11.5 11H34.5C36.4 11 38 12.6 38 14.5V27.5" stroke="#c8004e" stroke-width="2.9" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M8 14.5V31.5C8 33.4 9.6 35 11.5 35H25.5" stroke="#c8004e" stroke-width="2.9" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M9.5 13L23 23.5L36.5 13" stroke="#c8004e" stroke-width="2.9" stroke-linecap="round" stroke-linejoin="round"/>
    <circle cx="34.5" cy="32.5" r="8.2" fill="#d10052"/>
    <path d="M31.6 29.6L37.4 35.4M37.4 29.6L31.6 35.4" stroke="#ffffff" stroke-width="2.6" stroke-linecap="round"/>
  </svg>`;

  const bodyHtml = list.length ? `
    <div class="nx-gmh-stats">
      <div class="nx-gmh-stat">
        <span>${isBn ? "মোট জমা" : "Total"}</span>
        <strong>${isBn ? toBnDigits(totalCount) : totalCount}</strong>
      </div>
      <div class="nx-gmh-stat warn">
        <span>${isBn ? "পেন্ডিং" : "Pending"}</span>
        <strong>${isBn ? toBnDigits(pendingCount) : pendingCount}</strong>
      </div>
      <div class="nx-gmh-stat ok">
        <span>${isBn ? "অনুমোদিত" : "Approved"}</span>
        <strong>${isBn ? toBnDigits(approvedCount) : approvedCount}</strong>
      </div>
    </div>
    <div class="nx-gmh-list">
      ${list.map((item) => `
        <article class="nx-gmh-item">
          <div class="nx-gmh-item-main">
            <div class="nx-gmh-email">${escapeHtml(item.email)}</div>
            <div class="nx-gmh-meta">${isBn ? "পাস:" : "Pass:"} ${escapeHtml(item.password)} • ৳${Number(item.rewardAmount || 0)}</div>
            <div class="nx-gmh-time">${escapeHtml(formatTimestamp(item.createdAt))}</div>
            ${item.adminNote ? `<div class="nx-gmh-note">${isBn ? "নোট:" : "Note:"} ${escapeHtml(item.adminNote)}</div>` : ""}
          </div>
          ${statusPillHtml(item.status || "PENDING")}
        </article>`).join("")}
    </div>
    <div class="nx-gmh-bottom-cta">
      <button type="button" class="nx-gmh-cta-btn" data-open-sub="gmail_sell">
        ${googleGMark(24, "#ffffff")}
        <span>${isBn ? "জিমেইল সেল করুন" : "Sell Gmail"}</span>
      </button>
    </div>
  ` : `
    <section class="nx-gmh-empty-card">
      <div class="nx-gmh-empty-ico" aria-hidden="true">
        ${emptyEnvelopeSvg}
      </div>
      <h2 class="nx-gmh-empty-title">${isBn ? "কোনো রেকর্ড নেই!" : "No Records Found!"}</h2>
      <p class="nx-gmh-empty-sub">${isBn ? "আপনি এখনো কোনো জিমেইল অ্যাকাউন্ট সেল করেননি।" : "You haven't sold any Gmail accounts yet."}</p>
      <button type="button" class="nx-gmh-cta-btn" data-open-sub="gmail_sell">
        ${googleGMark(24, "#ffffff")}
        <span>${isBn ? "জিমেইল সেল করুন" : "Sell Gmail"}</span>
      </button>
    </section>
  `;

  return `
    <div class="nx-gmh-page">
      <button type="button" class="nx-gmh-back-pill" data-open-sub="gmail_sell">
        <span aria-hidden="true">←</span>
        <span>${isBn ? "জিমেইল সেলে ফিরে যান" : "Back to Gmail Sell"}</span>
      </button>

      <header class="nx-gmh-head">
        <div class="nx-gmh-g-logo">${googleGMark(52, "#e04335")}</div>
        <h1 class="nx-gmh-title">${isBn ? "জিমেইল সেল হিস্ট্রি" : "Gmail Sell History"}</h1>
        <p class="nx-gmh-sub">${isBn ? "আপনার সেল করা সকল জিমেইল অ্যাকাউন্টের বিবরণ" : "Details of all your sold Gmail accounts"}</p>
      </header>

      ${bodyHtml}
    </div>
  `;
}

function renderGmailSellView() {
  const isBn = state.lang !== "en";
  const wp = { ...state.appConfig, ...state.webPublic };
  if (!state.currentGmailPair) state.currentGmailPair = generateUnlimitedGmailPair();
  const { email, password } = state.currentGmailPair;
  const reward = Math.max(0, Number(wp.gmailReward ?? 15));
  const dailyLimit = Math.max(1, Math.floor(Number(wp.gmailDailyLimit ?? 1000)));
  const submittedCount = (state.gmailSubmissions || []).length;
  const ytTutorialUrl = safeUrl(wp.youtubeUrl || "https://www.youtube.com/");
  const reportTime = String(wp.gmailReportTime || (isBn ? "20-24 ঘন্টা" : "20-24 hours")).trim();
  const logoutInstruction = String(
    wp.gmailInstruction ||
    (isBn
      ? "জিমেইল জমা দেওয়ার পর অবশ্যই আপনার মোবাইল থেকে জিমেইল অ্যাকাউন্টটি লগআউট করে দিন। লগআউট না করলে অ্যাকাউন্টটি রিজেক্ট হতে পারে।"
      : "After submitting, please log out of this Gmail account from your mobile device immediately.")
  ).trim();
  const gmailMSvg = `<svg width="32" height="24" viewBox="0 0 32 24" aria-hidden="true"><path fill="#4285F4" d="M2 22h5V10.5L0 5.5V20c0 1.1.9 2 2 2z"/><path fill="#34A853" d="M25 22h5c1.1 0 2-.9 2-2V5.5l-7 5V22z"/><path fill="#FBBC05" d="M25 2v8.5l7-5V3c0-1.9-2.2-3-3.7-1.9L25 2z"/><path fill="#EA4335" d="M7 10.5V2l9 6.75L25 2v8.5L16 17.25 7 10.5z"/><path fill="#C5221F" d="M0 3v2.5l7 5V2L3.7 1.1C2.2 0 0 1.1 0 3z"/></svg>`;
  const playSvg = `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><polygon points="7,4 20,12 7,20"/></svg>`;
  const whiteMailSvg = `<svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="5" width="18" height="14" rx="2.5"/><polyline points="3 7 12 13 21 7"/></svg>`;
  const copyIcon = `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>`;
  const skipIcon = `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><polygon points="4,5 12,12 4,19"/><polygon points="11,5 19,12 11,19"/><rect x="19" y="5" width="2.4" height="14" rx="1"/></svg>`;
  const checkCircleIcon = `<svg width="20" height="20" viewBox="0 0 24 24" fill="#ffffff" aria-hidden="true"><circle cx="12" cy="12" r="10"/><path d="M8 12.4l2.7 2.7 5.5-5.8" fill="none" stroke="#d9045a" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/></svg>`;
  const clockIcon = `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-dasharray="2.5 2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2" stroke-dasharray="none"/></svg>`;
  const warnIcon = `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#ea580c" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex-shrink:0;margin-top:2px;"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>`;

  return `
    ${renderScrollingNoticeBar("gmail")}
    <div class="nx-gm-tutorial-card">
      <div class="nx-gm-tut-logo">${gmailMSvg}</div>
      <div class="nx-gm-tut-info">
        <h3>${isBn ? "জিমেইল সেল টিউটোরিয়াল" : "Gmail Sell Tutorial"}</h3>
        <p>${isBn ? "কাজের নিয়মাবলি জেনে নিন" : "Learn how to submit Gmail accounts"}</p>
      </div>
      <a href="${escapeHtml(ytTutorialUrl)}" target="_blank" rel="noopener" class="nx-gm-tut-play" aria-label="${isBn ? "ভিডিও টিউটোরিয়াল দেখুন" : "Watch Tutorial"}">
        ${playSvg}
      </a>
    </div>

    <div class="nx-gm-hero-card">
      <div class="nx-gm-hero-head">
        <div class="nx-gm-hero-mail-ico">${whiteMailSvg}</div>
        <div>
          <h2>${isBn ? "জিমেইল অ্যাকাউন্ট সেল" : "Gmail Account Sell"}</h2>
          <p>${isBn ? "সহজেই জিমেইল সেল করে টাকা আয় করুন" : "Sell Gmail accounts easily and earn money"}</p>
        </div>
      </div>
      <div class="nx-gm-hero-divider"></div>
      <div class="nx-gm-hero-stats">
        <div class="nx-gm-stat-col">
          <span>${isBn ? "রেট" : "Rate"}</span>
          <strong>৳${reward.toFixed(2)}</strong>
        </div>
        <div class="nx-gm-stat-col">
          <span>${isBn ? "লিমিট" : "Limit"}</span>
          <strong>${dailyLimit}</strong>
        </div>
        <div class="nx-gm-stat-col">
          <span>${isBn ? "জমা" : "Submitted"}</span>
          <strong>${submittedCount}</strong>
        </div>
      </div>
    </div>

    <div class="nx-gm-quick-header">
      <span class="nx-gm-quick-ico" aria-hidden="true">⚡</span>
      <div>
        <strong>${isBn ? "দ্রুত জমা দিন" : "Quick Submit"}</strong>
        <span>${isBn ? "নিচের জিমেইলটি হুবহু তৈরি করে সাবমিট করুন" : "Create the exact Gmail below and submit"}</span>
      </div>
    </div>

    <div class="nx-gm-shell">
      <div class="nx-gm-top-bar">
        <button type="button" class="top-pill" data-nav-tab="home" style="padding:7px 13px;font-size:0.84rem;font-weight:800;">
          ← ${isBn ? "ড্যাশবোর্ড" : "Dashboard"}
        </button>
        <span class="nx-gm-rate-chip">${isBn ? `প্রতি জিমেইল: ৳${reward}` : `Rate: ৳${reward}`}</span>
      </div>

      <div class="nx-gm-logout-notice" role="alert">
        ${warnIcon}
        <div>
          <strong>${isBn ? "জরুরি নির্দেশনা (লগআউট বাধ্যতামূলক)" : "Important Notice (Logout Required)"}</strong>
          <span>${escapeHtml(logoutInstruction)}</span>
        </div>
      </div>

      <div class="nx-gm-cred-card">
        <div class="nx-gm-cred-label">${isBn ? "জিমেইল ঠিকানা" : "Gmail Address"}</div>
        <div class="nx-gm-cred-value" id="nx-gm-email-val">${escapeHtml(email)}</div>
        <button type="button" id="nx-gm-copy-email" class="nx-gm-copy-btn">
          ${copyIcon}
          <span>${isBn ? "কপি" : "Copy"}</span>
        </button>
      </div>

      <div class="nx-gm-cred-card">
        <div class="nx-gm-cred-label">${isBn ? "পাসওয়ার্ড" : "Password"}</div>
        <div class="nx-gm-cred-value" id="nx-gm-pass-val">${escapeHtml(password)}</div>
        <button type="button" id="nx-gm-copy-pass" class="nx-gm-copy-btn">
          ${copyIcon}
          <span>${isBn ? "কপি" : "Copy"}</span>
        </button>
      </div>

      <div class="nx-gm-report-box">
        <span class="nx-gm-info-ico" aria-hidden="true">i</span>
        <div>
          <h4>${isBn ? `রিপোর্ট টাইম: ${escapeHtml(reportTime)}` : `Report Time: ${escapeHtml(reportTime)}`}</h4>
          <p>${isBn
            ? "এই সময়ের মধ্যে আপনার একাউন্ট চেক করে ব্যালেন্স যোগ করা হবে।"
            : "Your account will be reviewed and credited within this time window."}</p>
        </div>
      </div>

      <div class="nx-gm-btn-row">
        <button type="button" id="nx-gm-skip-btn" class="nx-gm-skip-btn">
          <span>${isBn ? "বাদ দিন" : "Skip"}</span>
          ${skipIcon}
        </button>
        <button type="button" id="nx-gm-submit-btn" class="nx-gm-submit-btn">
          <span>${isBn ? "জমা দিন" : "Submit"}</span>
          ${checkCircleIcon}
        </button>
      </div>

      <button type="button" id="nx-gm-hist-btn" class="nx-gm-hist-btn">
        ${clockIcon}
        <span>${isBn ? "জিমেইল হিস্ট্রি দেখুন" : "View Gmail History"}</span>
      </button>

      <p class="nx-gm-caution">${isBn
        ? "জিমেইল জমা দেওয়ার আগে ভালো করে মিলিয়ে নিন। রিজেক্ট হলে সেটি আর জমা দেওয়া যাবে না।"
        : "Please double-check the Gmail details before submitting. Rejected accounts cannot be resubmitted."}</p>
    </div>
  `;
}

// ---------- REFER TAB (EXACT MATCH TO SCREENSHOT 2) ----------
function renderSocialOfflineView() {
  const isBn = state.lang !== "en";
  const wp = { ...state.appConfig, ...state.webPublic };
  const tgUrl = safeUrl(wp.telegramUrl || cfg.telegramUrl || "https://t.me/nicexmoney");
  const ytUrl = safeUrl(wp.youtubeUrl || "https://www.youtube.com/");
  return `
    <div class="nx-offline-screen">
      <div class="nx-offline-sphere" aria-hidden="true"></div>
      <div class="nx-offline-grid" aria-hidden="true"></div>
      <div class="nx-offline-card">
        <div class="nx-offline-pill">
          <span class="nx-offline-dot" aria-hidden="true"></span>
          <span>${isBn ? "সিস্টেম অফলাইন" : "System Offline"}</span>
        </div>

        <div class="nx-offline-icon-frame" aria-hidden="true">
          <div class="nx-offline-icon-inner">
            <svg width="46" height="46" viewBox="0 0 48 48" fill="none">
              <rect x="6" y="10" width="36" height="12" rx="4" fill="#e6005c"/>
              <circle cx="13" cy="16" r="2" fill="#ffffff"/>
              <circle cx="20" cy="16" r="2" fill="#ffffff"/>
              <rect x="6" y="26" width="36" height="12" rx="4" fill="#e6005c"/>
              <circle cx="13" cy="32" r="2" fill="#ffffff"/>
              <circle cx="20" cy="32" r="2" fill="#ffffff"/>
            </svg>
          </div>
        </div>

        <h2 class="nx-offline-title">${isBn ? "সাময়িক বিরতি" : "Temporary Pause"}</h2>
        <p class="nx-offline-sub">${isBn
          ? "সিস্টেম আপডেটের কাজ চলছে। খুব শীঘ্রই আমাদের সার্ভিস আবার চালু হবে।"
          : "We are upgrading this service. It will be back online very soon."}</p>

        <button type="button" class="nx-offline-home-btn" data-nav-tab="home">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 3l9 8h-3v9h-5v-6h-2v6H6v-9H3l9-8z"/></svg>
          <span>${isBn ? "ড্যাশবোর্ড" : "Dashboard"}</span>
        </button>

        <div class="nx-offline-help-label">${isBn ? "প্রয়োজনে যোগাযোগ করুন" : "Need help? Contact us"}</div>
        <div class="nx-offline-socials">
          <a href="${escapeHtml(tgUrl)}" target="_blank" rel="noopener" class="nx-offline-soc-btn" aria-label="Telegram">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M9.78 18.65l.28-4.23 7.68-6.92c.34-.31-.07-.46-.52-.19L7.74 13.3 3.64 12c-.88-.25-.89-.86.2-1.3l15.97-6.16c.73-.33 1.43.18 1.15 1.3l-2.72 12.81c-.19.91-.74 1.13-1.5.71L12.6 16.3l-1.99 1.93c-.23.23-.42.42-.83.42z"/></svg>
          </a>
          <a href="${escapeHtml(ytUrl)}" target="_blank" rel="noopener" class="nx-offline-soc-btn" aria-label="YouTube">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M21.58 7.19a2.75 2.75 0 0 0-1.94-1.95C17.93 4.8 12 4.8 12 4.8s-5.93 0-7.64.44A2.75 2.75 0 0 0 2.42 7.19C2 8.9 2 12 2 12s0 3.1.42 4.81a2.75 2.75 0 0 0 1.94 1.95c1.71.44 7.64.44 7.64.44s5.93 0 7.64-.44a2.75 2.75 0 0 0 1.94-1.95C22 15.1 22 12 22 12s0-3.1-.42-4.81zM10 15.1V8.9l5.2 3.1-5.2 3.1z"/></svg>
          </a>
        </div>
      </div>
    </div>
  `;
}

function getReferralLink(code) {
  const liveRaw = String(state.webPublic?.referralBaseUrl || state.appConfig?.referralBaseUrl || cfg.inviteUrl || "https://nicexmoney.nicex.workers.dev").trim().replace(/\/+$/, "");
  const base = /^https?:\/\/.+/i.test(liveRaw) ? liveRaw : "https://nicexmoney.nicex.workers.dev";
  return `${base}/?ref=${encodeURIComponent(code || "")}`;
}

function renderReferView() {
  const isBn = state.lang !== "en";
  const code = state.profile.referralCode || "";
  const link = getReferralLink(code);
  const commPct = Number(state.appConfig.referralCommissionPercent ?? 10);
  const sampleBonus = Math.round((1000 * commPct) / 100);
  const totalRefIncome = state.referrals.reduce((s, r) => s + Number(r.commissionAmount || 0), 0);
  const shareMsg = isBn
    ? `nice X money-তে যোগ দিন এবং আয় করুন! রেফার কোড: ${code} • ${link}`
    : `Join nice X money & earn! Invite Code: ${code} • ${link}`;

  return `
    ${renderScrollingNoticeBar("refer")}

    <div class="nx-ref-card" style="padding:20px 18px;">
      <div class="nx-spin-pill" style="margin-bottom:8px;">
        ${APK_SVG.gift} <span>${isBn ? "রেফার ও আয়" : "REFER & EARN"}</span>
      </div>
      <h2 style="font-size:1.3rem;font-weight:900;color:#0f172a;margin:0 0 6px;">${isBn ? "রেফার করুন এবং আয় করুন" : "Refer Friends & Earn"}</h2>
      <p style="font-size:0.88rem;font-weight:600;color:#475569;line-height:1.5;margin:0;">
        ${isBn
          ? `আপনার বন্ধু ডিপোজিট করলেই পাবেন <strong class="nx-num">${commPct}%</strong> কমিশন (যেমন <strong class="nx-num">৳1,000</strong> ডিপোজিটে সরাসরি <strong class="nx-num">৳${sampleBonus}</strong> বোনাস)!`
          : `Earn <strong class="nx-num">${commPct}%</strong> commission on every friend's deposit (<strong class="nx-num">৳${sampleBonus}</strong> bonus per <strong class="nx-num">৳1,000</strong> deposit)!`}
      </p>
    </div>

    <div class="nx-bal-grid">
      <div class="nx-ref-stat-pink">
        <div class="apk-ref-stat-icon" style="background:rgba(255,255,255,0.22);color:#fff;margin:0 auto 8px;">${APK_SVG.wallet}</div>
        <div style="font-size:0.84rem;opacity:0.94;font-weight:700;">${isBn ? "মোট আয়" : "Total Income"}</div>
        <div class="nx-num" style="font-size:1.58rem;font-weight:800;margin-top:3px;">৳${totalRefIncome.toLocaleString("en-US")}.00</div>
      </div>
      <div class="nx-ref-stat-ice">
        <div class="apk-ref-stat-icon" style="background:#fde4ee;color:#e6005c;margin:0 auto 8px;">${APK_SVG.group}</div>
        <div style="font-size:0.84rem;color:#475569;font-weight:700;">${isBn ? "মোট রেফার" : "Total Refer"}</div>
        <div style="font-size:1.58rem;font-weight:900;color:#0f172a;margin-top:3px;">${Number(state.profile.referralCount || 0)} <span style="font-size:0.88rem;color:#475569;font-weight:700;">${isBn ? "জন" : "users"}</span></div>
      </div>
    </div>

    <!-- Exact Screenshot 2 Referral Link + Official Branded Social Share Buttons -->
    <div class="nx-ref-card">
      <h3>${isBn ? "আপনার ইউনিক রেফারেল লিঙ্ক" : "Your Unique Referral Link"}</h3>
      <div class="nx-ref-link-inner">
        <div class="nx-ref-url-box">${escapeHtml(link)}</div>
        <button type="button" class="nx-ref-copy-cta" id="copy-ref-link-btn">
          <span>${isBn ? "কপি করুন" : "Copy Link"}</span>
          ${APK_SVG.copy}
        </button>
      </div>

      <button type="button" class="apk-ref-code-bar" id="copy-ref-code-btn" style="margin-top:12px;">
        <span style="color:#475569;font-weight:700;">${isBn ? "আপনার ইনভাইট কোড" : "Your Invite Code"}</span>
        <strong style="display:inline-flex;align-items:center;gap:6px;color:#c8004e;">${escapeHtml(code)} ${APK_SVG.copy}</strong>
      </button>

      <div class="nx-social-grid">
        <a href="https://wa.me/?text=${encodeURIComponent(shareMsg)}" target="_blank" rel="noopener" class="nx-soc-btn nx-soc-wa">
          <svg width="21" height="21" viewBox="0 0 24 24" fill="currentColor"><path d="M12.04 2a9.94 9.94 0 0 0-8.46 15.16L2 22l4.98-1.3A9.94 9.94 0 1 0 12.04 2zm0 18.14a8.2 8.2 0 0 1-4.18-1.15l-.3-.18-3.09.8.82-3.01-.2-.31a8.2 8.2 0 1 1 6.95 3.85zm4.5-6.13c-.25-.13-1.46-.72-1.69-.8-.22-.08-.39-.13-.55.12-.17.25-.64.8-.79.96-.14.17-.29.19-.54.06a6.77 6.77 0 0 1-1.99-1.23 7.5 7.5 0 0 1-1.38-1.72c-.14-.25-.02-.38.11-.5.11-.11.25-.29.37-.43.13-.15.17-.25.25-.42.08-.16.04-.31-.02-.43-.06-.13-.55-1.33-.76-1.82-.2-.48-.4-.41-.55-.42h-.47c-.16 0-.42.06-.64.31-.22.25-.85.83-.85 2.02s.87 2.34.99 2.5c.12.16 1.71 2.61 4.14 3.66.58.25 1.03.4 1.38.51.58.18 1.11.16 1.53.1.47-.07 1.46-.6 1.66-1.18.21-.58.21-1.07.15-1.18-.06-.1-.22-.16-.47-.29z"/></svg>
          <span>WhatsApp</span>
        </a>
        <a href="https://www.facebook.com/sharer/sharer.php?u=${encodeURIComponent(link)}" target="_blank" rel="noopener" class="nx-soc-btn nx-soc-fb">
          <svg width="21" height="21" viewBox="0 0 24 24" fill="currentColor"><path d="M12 2.04c-5.5 0-9.96 4.46-9.96 9.96 0 4.99 3.66 9.12 8.44 9.88v-6.99H7.9v-2.89h2.58V9.8c0-2.55 1.52-3.96 3.84-3.96 1.11 0 2.28.2 2.28.2v2.5h-1.29c-1.27 0-1.66.79-1.66 1.6v1.91h2.83l-.45 2.89h-2.38v6.99C18.38 21.16 22 17.03 22 12c0-5.5-4.46-9.96-10-9.96z"/></svg>
          <span>Facebook</span>
        </a>
        <a href="https://t.me/share/url?url=${encodeURIComponent(link)}&text=${encodeURIComponent(shareMsg)}" target="_blank" rel="noopener" class="nx-soc-btn nx-soc-tg">
          <svg width="21" height="21" viewBox="0 0 24 24" fill="currentColor"><path d="M12 2a10 10 0 1 0 10 10A10 10 0 0 0 12 2zm4.64 6.8l-1.56 7.36c-.12.53-.43.66-.86.41l-2.39-1.76-1.15 1.11c-.13.13-.24.24-.48.24l.17-2.43 4.42-4c.19-.17-.04-.27-.3-.1l-5.46 3.44-2.35-.73c-.51-.16-.52-.51.11-.76l9.19-3.54c.43-.16.8.1.66.76z"/></svg>
          <span>Telegram</span>
        </a>
        <button type="button" class="nx-soc-btn nx-soc-more" id="share-native-btn">
          ${APK_SVG.share}
          <span>${isBn ? "আরও" : "More"}</span>
        </button>
      </div>
    </div>

    <!-- Exact Screenshot 2 "কীভাবে কাজ করে?" Card (Steps 1, 2, 3) -->
    <div class="nx-how-card">
      <div class="nx-how-head">
        <span class="nx-how-info-ico" aria-hidden="true">i</span>
        <span>${isBn ? "কীভাবে কাজ করে?" : "How It Works?"}</span>
      </div>

      <div class="nx-how-step">
        <span class="nx-step-num">${isBn ? "১" : "1"}</span>
        <div>
          <h4>${isBn ? "লিঙ্ক শেয়ার করুন" : "Share Your Link"}</h4>
          <p>${isBn ? "আপনার রেফারেল লিঙ্কটি কপি করে বন্ধুদের সাথে হোয়াটসঅ্যাপ, ফেসবুক বা টেলিগ্রামে শেয়ার করুন।" : "Copy your referral link and share it with friends on WhatsApp, Facebook, or Telegram."}</p>
        </div>
      </div>

      <div class="nx-how-step">
        <span class="nx-step-num">${isBn ? "২" : "2"}</span>
        <div>
          <h4>${isBn ? "একাউন্ট তৈরি ও ডিপোজিট" : "Sign Up & Deposit"}</h4>
          <p>${isBn ? "আপনার বন্ধু আপনার পাঠানো লিঙ্ক ব্যবহার করে নতুন একাউন্ট খুলে ডিপোজিট সম্পন্ন করবে।" : "Your friend creates a new account using your referral link and completes a deposit."}</p>
        </div>
      </div>

      <div class="nx-how-step highlight">
        <span class="nx-step-check" aria-hidden="true">${CHECK_SVG}</span>
        <div>
          <h4>${isBn ? "বোনাস বুঝে নিন!" : "Claim Your Bonus!"}</h4>
          <p>${isBn
            ? `আপনার বন্ধু ডিপোজিট করার সাথে সাথেই আপনি পাবেন <strong class="nx-num">${commPct}%</strong> কমিশন — যেমন <strong class="nx-num">৳1,000</strong> ডিপোজিট করলে সরাসরি <strong class="nx-num">৳${sampleBonus}</strong> আপনার ব্যালেন্সে যোগ হবে!`
            : `As soon as your friend deposits, you receive <strong class="nx-num">${commPct}%</strong> commission — for example, <strong class="nx-num">৳${sampleBonus}</strong> bonus for every <strong class="nx-num">৳1,000</strong> deposit!`}</p>
        </div>
      </div>
    </div>

    <div class="nx-activity-head" style="padding-top:4px;">
      <h2 class="nx-activity-title">${isBn ? "নিবন্ধিত রেফারসমূহ" : "Registered Referrals"}</h2>
    </div>
    ${state.referrals.length ? state.referrals.map((r) => `
      <div class="tx-card">
        <div><div class="tx-title">${escapeHtml(r.referredName)}</div><div class="tx-desc">${escapeHtml(formatTimestamp(r.createdAt))}</div></div>
        <div class="tx-status-col"><div class="tx-amount credit">৳${Number(r.commissionAmount || 0)}</div>${statusPillHtml(r.status)}</div>
      </div>`).join("") : `<div class="empty-state">${isBn ? "এখনো কোনো রেফার নেই।" : "No referrals yet."}</div>`}
  `;
}

// ---------- PROFILE TAB (EXACT MATCH TO Screenshot_20261228_170023) ----------
function openEditProfileModal() {
  const isBn = state.lang !== "en";
  const p = state.profile || {};
  let draftPhoto = typeof p.photoBase64 === "string" ? p.photoBase64 : "";
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.12rem;font-weight:900;color:#0f172a;">${isBn ? "প্রোফাইল এডিট করুন" : "Edit Profile"}</h3>
      <button type="button" class="modal-close-btn" data-close-modal>✕</button>
    </div>
    <div class="nx-ep-avatar-row">
      <div id="ep-avatar-preview" class="nx-ep-avatar-preview">${avatarInnerHtml(draftPhoto, 32)}</div>
      <div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;">
        <label for="ep-photo-file" class="nx-ep-pick-btn">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="currentColor"><path d="M9 2L7.17 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2h-3.17L15 2H9zm3 15a5 5 0 1 1 0-10 5 5 0 0 1 0 10z"/></svg>
          <span>${isBn ? "ছবি বেছে নিন" : "Choose Photo"}</span>
        </label>
        <input type="file" id="ep-photo-file" accept="image/*" style="display:none;" />
        ${draftPhoto ? `<button type="button" id="ep-photo-remove" class="nx-ep-remove-btn">${isBn ? "মুছুন" : "Remove"}</button>` : ""}
      </div>
    </div>
    <label class="form-label">${isBn ? "আপনার নাম" : "Full Name"}</label>
    <input type="text" id="ep-name" class="plain-input" maxlength="80" value="${escapeHtml(p.name || "")}" placeholder="${isBn ? "নাম লিখুন" : "Enter name"}" />
    <label class="form-label">${isBn ? "মোবাইল নম্বর" : "Phone Number"}</label>
    <input type="tel" id="ep-phone" class="plain-input" maxlength="20" value="${escapeHtml(p.phone || "")}" placeholder="01XXXXXXXXX" />
    <button type="button" id="ep-save-btn" class="nx-entry-tg-btn" style="margin-top:16px;height:50px;font-size:0.98rem;">
      ${isBn ? "সংরক্ষণ করুন" : "Save Changes"}
    </button>
  `);
  const modal = document.getElementById("modal-root");
  const prevEl = modal?.querySelector("#ep-avatar-preview");
  modal?.querySelector("#ep-photo-file")?.addEventListener("change", async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const b64 = await compressAvatarToBase64(file);
      if (b64) {
        draftPhoto = b64;
        if (prevEl) prevEl.innerHTML = avatarInnerHtml(draftPhoto, 32);
      }
    } catch (err) {
      showToast(err?.message || (isBn ? "ছবি পড়া যায়নি।" : "Could not read photo."), true);
    }
  });
  modal?.querySelector("#ep-photo-remove")?.addEventListener("click", () => {
    draftPhoto = "";
    if (prevEl) prevEl.innerHTML = avatarInnerHtml("", 32);
  });
  modal?.querySelector("#ep-save-btn")?.addEventListener("click", async (e) => {
    const btn = e.currentTarget;
    const newName = modal.querySelector("#ep-name").value.trim();
    const newPhone = modal.querySelector("#ep-phone").value.trim();
    if (!newName) {
      showToast(isBn ? "অনুগ্রহ করে নাম লিখুন।" : "Please enter your name.", true);
      return;
    }
    if (newPhone.length > 20) {
      showToast(isBn ? "সঠিক মোবাইল নম্বর দিন।" : "Please enter a valid phone number.", true);
      return;
    }
    btn.disabled = true;
    try {
      await updateDoc(doc(db, "users", state.user.uid), {
        name: newName.slice(0, 80),
        phone: newPhone,
        photoBase64: draftPhoto,
        updatedAt: serverTimestamp()
      });
      if (state.profile) state.profile.photoBase64 = draftPhoto;
      updateApkChromeLabels();
      closeModal();
      showToast(isBn ? "প্রোফাইল আপডেট হয়েছে!" : "Profile updated!");
    } catch (err) {
      showToast(err?.message || (isBn ? "আপডেট করা যায়নি।" : "Could not update profile."), true);
      btn.disabled = false;
    }
  });
}

function renderProfileView() {
  const isBn = state.lang !== "en";
  const p = state.profile;
  const bal = formatWalletBdt(p.balance, p.balancePoisha || 0, true);
  const inc = formatWalletBdt(p.totalIncome, p.totalIncomePoisha || 0, true);
  const subInfo = [p.email, p.phone].filter(Boolean).join(" • ");

  const tiles = [
    { attr: `data-nav-tab="products"`, label: isBn ? "শপ" : "Shop", svg: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 9l1.5-5h15L21 9"/><path d="M3 9a3 3 0 0 0 6 0 3 3 0 0 0 6 0 3 3 0 0 0 6 0"/><path d="M5 12v8h14v-8"/><path d="M9 20v-5h6v5"/></svg>` },
    { attr: `data-nav-tab="my_products"`, label: isBn ? "আমার অর্ডার" : "My Orders", svg: `<svg viewBox="0 0 24 24" fill="currentColor"><path d="M18 6h-2c0-2.21-1.79-4-4-4S8 3.79 8 6H6a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2zm-6-2a2 2 0 0 1 2 2h-4a2 2 0 0 1 2-2z"/></svg>` },
    { attr: `data-open-sub="deposit"`, label: isBn ? "ডিপোজিট" : "Deposit", svg: APK_SVG.wallet },
    { attr: `data-open-sub="withdraw"`, label: isBn ? "উইথড্র" : "Withdraw", svg: APK_SVG.cash },
    { attr: `data-open-sub="team"`, label: isBn ? "টিম" : "Team", svg: APK_SVG.group },
    { attr: `data-open-sub="daily_monthly"`, label: isBn ? "ডেইলি ও মাসিক" : "Daily & Monthly", svg: `<svg viewBox="0 0 24 24" fill="currentColor"><path d="M19 5h-2V3H7v2H5a2 2 0 0 0-2 2v1a5 5 0 0 0 4.39 4.96A5.01 5.01 0 0 0 11 15.9V19H8v2h8v-2h-3v-3.1a5.01 5.01 0 0 0 3.61-2.94A5 5 0 0 0 21 8V7a2 2 0 0 0-2-2zM5 8V7h2v3.82A3 3 0 0 1 5 8zm14 0a3 3 0 0 1-2 2.82V7h2z"/></svg>` },
    { attr: `data-nav-tab="refer"`, label: isBn ? "রেফার ও টিম" : "Refer & Team", svg: APK_SVG.gift },
    { attr: `data-nav-tab="ads"`, label: isBn ? "এড দেখুন" : "Watch Ads", svg: APK_SVG.tv },
    { attr: `data-open-sub="captcha"`, label: isBn ? "ক্যাপচা টাইপিং" : "Captcha Typing", svg: APK_SVG.keyboard },
    { attr: `data-open-sub="recharge"`, label: isBn ? "মোবাইল রিচার্জ" : "Recharge", svg: APK_SVG.phone },
    { attr: `id="prof-bank-setup-btn"`, label: isBn ? "ব্যাংক সেটআপ" : "Bank Setup", svg: APK_SVG.bank },
    { attr: `data-open-hist="WITHDRAW"`, label: isBn ? "উত্তোলন হিস্টোরি" : "Withdraw Log", svg: APK_SVG.arrowUp },
    { attr: `data-open-hist="WITHDRAW_TIMELINE"`, label: isBn ? "সময় ও তারিখ" : "WD Timeline", svg: APK_SVG.clock },
    { attr: `data-open-hist="DEPOSIT"`, label: isBn ? "ডিপোজিট হিস্টোরি" : "Deposit Log", svg: APK_SVG.arrowDown },
    { attr: `data-open-hist="MOBILE_RECHARGE"`, label: isBn ? "রিচার্জ হিস্টোরি" : "Recharge Log", svg: APK_SVG.receipt },
    { attr: `data-open-hist="WORK"`, label: isBn ? "কাজের হিস্টোরি" : "Work History", svg: APK_SVG.workHist },
    { attr: `id="prof-about-btn"`, label: isBn ? "আমাদের সম্পর্কে" : "About Us", svg: APK_SVG.info },
    { attr: `id="prof-telegram-popup-btn"`, label: isBn ? "টেলিগ্রাম" : "Telegram", svg: APK_SVG.telegram },
    { attr: `id="prof-help-btn"`, label: isBn ? "হেল্প লাইন" : "Helpline", svg: APK_SVG.headset },
    { attr: `id="prof-logout-btn"`, label: isBn ? "লগআউট" : "Logout", svg: APK_SVG.logout, cls: "logout" }
  ];

  return `
    <section class="nx-prof-hero">
      <div class="nx-prof-cover" aria-hidden="true"></div>
      <div class="nx-prof-hero-body">
        <label for="prof-avatar-input" class="nx-prof-avatar-btn" aria-label="${isBn ? "প্রোফাইল ছবি পরিবর্তন করুন" : "Change profile photo"}">
          <div class="nx-prof-avatar-lg">
            ${avatarInnerHtml(p.photoBase64, 48)}
          </div>
        </label>
        <input type="file" id="prof-avatar-input" accept="image/*" style="display:none;" />
        <div class="nx-prof-name-row">
          <span class="nx-prof-name-text">${escapeHtml(p.name)}</span>
          <span class="nx-prof-verified-ico" title="${isBn ? "ভেরিফাইড" : "Verified"}">
            <svg width="21" height="21" viewBox="0 0 24 24" aria-hidden="true" style="display:block;flex-shrink:0;">
              <path fill="#C8004E" d="M23 12l-2.44-2.79.34-3.69-3.61-.82-1.89-3.2L12 2.96 8.6 1.5 6.71 4.69 3.1 5.5l.34 3.7L1 12l2.44 2.79-.34 3.7 3.61.82L8.6 22.5l3.4-1.47 3.4 1.46 1.89-3.19 3.61-.82-.34-3.69L23 12z"/>
              <path fill="#FFFFFF" d="M10.09 16.72l-3.8-3.81 1.48-1.48 2.32 2.33 5.85-5.87 1.48 1.48-7.33 7.35z"/>
            </svg>
          </span>
        </div>
        <div class="nx-prof-sub">${escapeHtml(subInfo || "")}</div>

        <button type="button" id="prof-edit-btn" class="nx-prof-edit-btn">
          <svg width="17" height="17" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1.003 1.003 0 0 0 0-1.42l-2.34-2.34a1.003 1.003 0 0 0-1.42 0l-1.83 1.83 3.75 3.75 1.84-1.82z"/></svg>
          <span>${isBn ? "প্রোফাইল এডিট করুন" : "Edit Profile"}</span>
        </button>

        <div class="nx-prof-bal-bar">
          <div class="nx-prof-bal-col">
            <div class="nx-prof-bal-lbl">${isBn ? "মেইন ব্যালেন্স" : "Main Balance"}</div>
            <div class="nx-prof-bal-val">${bal}</div>
          </div>
          <div class="nx-prof-bal-col">
            <div class="nx-prof-bal-lbl">${isBn ? "মোট ইনকাম" : "Total Income"}</div>
            <div class="nx-prof-bal-val">${inc}</div>
          </div>
        </div>
      </div>
    </section>

    <h2 class="nx-prof-sec-title">${isBn ? "দ্রুত মেনু" : "Quick Menu"}</h2>
    <section class="nx-prof-grid-3" aria-label="${isBn ? "দ্রুত মেনু" : "Quick Menu"}">
      ${tiles.map((t) => `
        <button type="button" class="nx-prof-tile ${t.cls || ""}" ${t.attr}>
          <span class="nx-prof-tile-ico" aria-hidden="true">${t.svg}</span>
          <span class="nx-prof-tile-lbl">${t.label}</span>
        </button>
      `).join("")}
    </section>
  `;
}

// ---------- Dedicated 3-Step Job Post Page (List / Wizard / Detail Analytics) ----------
const JOB_POST_SUBCATS = {
  YOUTUBE: { label: "YouTube", subs: ["চ্যানেল সাবস্ক্রাইব", "ভিডিও দেখা (Watch Time)", "লাইক ও কমেন্ট", "ভিডিও শেয়ার"] },
  FACEBOOK: { label: "Facebook", subs: ["পেজ লাইক / ফলো", "পোস্ট লাইক ও কমেন্ট", "পোস্ট শেয়ার", "গ্রুপ জয়েন", "ভিডিও দেখা"] },
  TIKTOK: { label: "TikTok", subs: ["ফলো করা", "ভিডিও লাইক ও কমেন্ট", "ভিডিও দেখা", "শেয়ার ও ফেভারিট"] },
  TELEGRAM: { label: "Telegram", subs: ["চ্যানেল জয়েন", "গ্রুপ জয়েন", "বট স্টার্ট", "পোস্ট রিয়েক্ট"] },
  WHATSAPP: { label: "WhatsApp", subs: ["চ্যানেল ফলো", "গ্রুপ জয়েন", "পোস্ট শেয়ার"] },
  SIGNUP: { label: "Sign Up / App", subs: ["ওয়েবসাইট সাইন আপ", "অ্যাপ ইনস্টল ও রিভিউ", "জিমেইল / অ্যাকাউন্ট তৈরি"] },
  OTHER: { label: "অন্যান্য (Other)", subs: ["ভোট / রিভিউ", "কমেন্ট করা", "ভিজিট করা", "কাস্টম কাজ"] }
};

function resetJobPostDraft() {
  state.jobPostStep = 1;
  state.jobPostDraft = {
    mainCat: "",
    subCat: "",
    title: "",
    descHtml: "",
    descText: "",
    specialNote: "",
    actionUrl: "",
    thumbnailB64: "",
    thumbnailName: "",
    proofs: [{ label: "কাজটি সম্পন্ন করে স্ক্রিনশট দিন", type: "image" }],
    workers: 10,
    costPerWorker: 15
  };
}

function openJobPostPage(mode = "list") {
  state.jobPostMode = mode;
  if (mode === "wizard") resetJobPostDraft();
  if (mode !== "detail") state.jobDetailId = null;
  openSubView("job_post");
}

function stripHtmlToText(html) {
  const tmp = document.createElement("div");
  tmp.innerHTML = String(html || "");
  return (tmp.innerText || tmp.textContent || "").trim();
}

function renderJobPostPage() {
  const mode = state.jobPostMode || "list";
  const myJobs = state.myCreatedJobs || [];

  const briefcaseSvg = `<svg width="21" height="21" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M8.2 7.2V5.1C8.2 3.85 9.2 2.85 10.45 2.85H13.55C14.8 2.85 15.8 3.85 15.8 5.1V7.2H14.1V5.25C14.1 4.85 13.78 4.55 13.4 4.55H10.6C10.22 4.55 9.9 4.85 9.9 5.25V7.2H8.2Z"/><path d="M4.6 6.8H19.4C20.84 6.8 22 7.96 22 9.4V10.6L12 14.3L2 10.6V9.4C2 7.96 3.16 6.8 4.6 6.8Z"/><path d="M2 12.1L12 15.8L22 12.1V17.2C22 18.64 20.84 19.8 19.4 19.8H4.6C3.16 19.8 2 18.64 2 17.2V12.1Z"/></svg>`;
  const folderXSvg = `<svg width="38" height="38" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 20h16a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.93a2 2 0 0 1-1.66-.9l-.82-1.2A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13c0 1.1.9 2 2 2Z"/><path d="m9.5 10.5 5 5"/><path d="m14.5 10.5-5 5"/></svg>`;
  const mailSvg = `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M20 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 4-8 5-8-5V6l8 5 8-5v2z"/></svg>`;
  const sendSvg = `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M2.01 21 23 12 2.01 3 2 10l15 2-15 2z"/></svg>`;

  if (mode === "list") {
    const isBn = state.lang !== "en";
    return `
      <div class="jp-page">
        <div class="nx-pj-head">
          <div class="nx-pj-head-left">
            <span class="nx-pj-head-icon">${briefcaseSvg}</span>
            <div class="nx-pj-head-title">MY POSTED JOBS<br/>(${myJobs.length})</div>
          </div>
          <button type="button" class="nx-pj-post-btn" id="jp-go-new-btn">
            ${NX_SVG.plus}
            <span class="ul">POST<br/>NEW</span>
          </button>
        </div>
        <div style="display:flex;justify-content:flex-end;margin:-6px 0 4px;">
          <button type="button" class="nx-refresh-btn" data-nx-refresh aria-label="${isBn ? "রিফ্রেশ করুন" : "Refresh"}">
            ${APK_SVG.refresh}
            <span>${isBn ? "রিফ্রেশ" : "Refresh"}</span>
          </button>
        </div>
        ${myJobs.length ? myJobs.map((j) => renderNxPostedJobCardHtml(j, isBn)).join("") : `
          <div class="jp-empty-card">
            <div class="jp-empty-circle">${folderXSvg}</div>
            <h3>এখনো কোনো জব পোস্ট করা হয়নি</h3>
            <p>আপনি এখনো কোনো জব পোস্ট করেননি। শুরু করতে 'POST NEW' চাপুন!</p>
          </div>
        `}
      </div>
    `;
  }

  if (mode === "detail") {
    const job = myJobs.find((j) => j.id === state.jobDetailId);
    if (!job) {
      state.jobPostMode = "list";
      return renderJobPostPage();
    }
    const allSubs = (state.creatorSubmissions || []).filter((s) => s.jobId === job.id);
    const done = Number(job.completedSpots || 0);
    const total = Math.max(1, Number(job.totalSpots || 1));
    const pendingCnt = allSubs.filter((s) => s.status === "PENDING").length;
    const left = Math.max(0, total - done);
    const pct = Math.min(100, Math.round((done / total) * 100));
    const baseCost = Number(job.rewardPerSpot || 0) * total;
    const sysFee = Number(job.systemFee || 0);
    const grandTotal = Number(job.totalBudget || baseCost + sysFee);
    const filter = state.jobDetailFilter || "ALL";
    const filteredSubs = filter === "ALL" ? allSubs : allSubs.filter((s) => s.status === filter);
    const thumb = safeDataImage(job.sampleImageBase64);
    const actionUrl = safeUrl(job.actionUrl);

    return `
      <div class="jp-page">
        <button type="button" class="jp-top-pill" id="jp-back-list-btn">${mailSvg}<span>আগের জবগুলো দেখুন</span></button>

        <div class="section-card" style="margin:0;">
          <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;flex-wrap:wrap;margin-bottom:8px;">
            <span class="jp-cat-pill">${escapeHtml(JOB_CATEGORIES[job.category] || job.category)}${job.subCategory ? ` • ${escapeHtml(job.subCategory)}` : ""}</span>
            <div style="display:flex;gap:6px;align-items:center;">
              ${statusPillHtml(job.status || "ACTIVE")}
              ${job.creatorRole === "USER" && job.creatorUid === state.user.uid ? `<button type="button" class="btn-danger btn-sm" data-delete-own-job="${escapeHtml(job.id)}">ডিলিট</button>` : ""}
            </div>
          </div>
          <h2 style="font-size:1.15rem;font-weight:900;color:#0f172a;margin-bottom:8px;">${escapeHtml(job.title)}</h2>
          ${thumb ? `<img src="${thumb}" alt="${escapeHtml(job.title)}" data-zoom-img="${thumb}" style="width:100%;max-height:220px;object-fit:contain;border-radius:12px;border:1px solid #e2e8f0;background:#f8fafc;margin-bottom:10px;cursor:pointer;" />` : ""}
          <div class="jp-rich-render" style="white-space:pre-line;">${escapeHtml(job.description)}</div>
          ${job.specialNote ? `<div class="jp-worker-note">⚠ বিশেষ দ্রষ্টব্য: ${escapeHtml(job.specialNote)}</div>` : ""}
          ${actionUrl ? `<a href="${escapeHtml(actionUrl)}" target="_blank" rel="noopener" class="btn-blue" style="width:100%;margin-top:12px;">কাজের লিংক দেখুন</a>` : ""}
        </div>

        <div class="jp-stats-grid">
          <div class="jp-stat-box"><span>মোট স্পট</span><strong>${total}</strong></div>
          <div class="jp-stat-box done"><span>সম্পূর্ণ করেছে</span><strong>${done}</strong></div>
          <div class="jp-stat-box pend"><span>পেন্ডিং আছে</span><strong>${pendingCnt}</strong></div>
          <div class="jp-stat-box left"><span>বাকি আছে</span><strong>${left}</strong></div>
        </div>

        <div class="section-card" style="margin:0;">
          <div style="display:flex;justify-content:space-between;font-size:0.85rem;font-weight:800;color:#334155;margin-bottom:6px;">
            <span>কাজের অগ্রগতি</span><span>${pct}%</span>
          </div>
          <div class="progress-track" style="height:10px;margin-bottom:14px;"><div class="progress-fill" style="width:${pct}%"></div></div>
          <div class="jp-budget-box" style="margin:0;">
            <div class="jp-budget-row"><span>মূল খরচ</span><strong>৳${baseCost.toFixed(2)}</strong></div>
            <div class="jp-budget-row"><span>সিস্টেম ফি (10.00%)</span><strong>৳${sysFee.toFixed(2)}</strong></div>
            <div class="jp-budget-divider"></div>
            <div class="jp-budget-row total"><span>সর্বমোট খরচ</span><strong>৳${grandTotal.toFixed(2)}</strong></div>
          </div>
        </div>

        <div class="section-row-head" style="margin:4px 2px 0;">
          <h2 style="font-size:1rem;">জমা পড়া কাজসমূহ (${allSubs.length})</h2>
        </div>
        <div style="background:#eff6ff;border:1px solid #bfdbfe;color:#1e40af;border-radius:12px;padding:9px 12px;font-size:0.82rem;font-weight:700;line-height:1.45;">
          🔒 প্রাইভেট রিভিউ: এই কাজের প্রুফ শুধুমাত্র আপনিই দেখতে এবং কাজ সঠিক হলে অনুমোদন বা ভুল হলে বাতিল করতে পারবেন (অ্যাডমিন প্যানেল থেকে নয়)।
        </div>
        <div class="jp-filter-row">
          ${[
            ["ALL", `সব (${allSubs.length})`],
            ["PENDING", `পেন্ডিং (${pendingCnt})`],
            ["APPROVED", `অনুমোদিত (${allSubs.filter((s) => s.status === "APPROVED").length})`],
            ["REJECTED", `বাতিল (${allSubs.filter((s) => s.status === "REJECTED").length})`]
          ].map(([k, lbl]) => `<button type="button" class="jp-filter-pill ${filter === k ? "active" : ""}" data-jp-filter="${k}">${lbl}</button>`).join("")}
        </div>

        ${filteredSubs.length ? filteredSubs.map((sub) => {
          const imgs = Array.isArray(sub.proofImagesBase64) && sub.proofImagesBase64.length
            ? sub.proofImagesBase64
            : (sub.proofImageBase64 ? [sub.proofImageBase64] : []);
          const dt = sub.createdAt?.toDate ? sub.createdAt.toDate().toLocaleString("bn-BD") : "";
          return `
            <div class="nx-proof-card">
              <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                <div>
                  <strong style="font-size:0.98rem;color:#0f172a;">${escapeHtml(sub.workerName || "Worker")}</strong>
                  ${dt ? `<div class="spots-text" style="margin-top:2px;">${escapeHtml(dt)}</div>` : ""}
                </div>
                ${statusPillHtml(sub.status || "PENDING")}
              </div>
              ${sub.workProof ? `<div class="spots-text" style="color:#334155;background:#f8fafc;padding:10px 12px;border-radius:12px;border:1px solid #e2e8f0;white-space:pre-line;word-break:break-word;">${escapeHtml(sub.workProof)}</div>` : ""}
              ${imgs.length ? `
                <div style="display:flex;gap:8px;flex-wrap:wrap;">
                  ${imgs.map((b64) => {
                    const src = safeDataImage(b64);
                    return src ? `<img src="${src}" alt="প্রুফ" data-zoom-img="${src}" style="width:92px;height:92px;object-fit:cover;border-radius:12px;border:1px solid #cbd5e1;cursor:pointer;" />` : "";
                  }).join("")}
                </div>` : ""}
              ${sub.status === "PENDING" ? `
                <div class="nx-proof-action-bar">
                  <button type="button" class="nx-proof-approve-btn" data-review-sub="${escapeHtml(sub.id)}" data-review-action="APPROVED">✅ অনুমোদন / সম্পন্ন</button>
                  <button type="button" class="nx-proof-reject-btn" data-review-sub="${escapeHtml(sub.id)}" data-review-action="REJECTED">❌ বাতিল</button>
                </div>` : ""}
            </div>
          `;
        }).join("") : `<div class="empty-state">এই ফিল্টারে কোনো জমা পড়া কাজ নেই।</div>`}
      </div>
    `;
  }

  // mode === "wizard"
  const step = state.jobPostStep || 1;
  const d = state.jobPostDraft;
  const mainCats = Object.entries(JOB_POST_SUBCATS);
  const subList = d.mainCat && JOB_POST_SUBCATS[d.mainCat] ? JOB_POST_SUBCATS[d.mainCat].subs : [];
  const workers = Math.max(1, parseInt(d.workers || "1", 10) || 1);
  const cost = Math.max(1, parseFloat(d.costPerWorker || "1") || 1);
  const baseCost = workers * Math.round(cost);
  const sysFee = Math.round(baseCost * 0.1);
  const totalCost = baseCost + sysFee;

  let stepHtml = "";
  if (step === 1) {
    stepHtml = `
      <h2 class="jp-step-heading">জবের ক্যাটাগরি সিলেক্ট করুন</h2>
      <div class="jp-field">
        <label class="jp-label" for="jp-main-cat">মূল ক্যাটাগরি</label>
        <select id="jp-main-cat" class="jp-select">
          <option value="">ক্যাটাগরি সিলেক্ট করুন</option>
          ${mainCats.map(([k, v]) => `<option value="${k}" ${d.mainCat === k ? "selected" : ""}>${escapeHtml(v.label)}</option>`).join("")}
        </select>
      </div>
      <div class="jp-field" style="margin-bottom:26px;">
        <label class="jp-label" for="jp-sub-cat">সাব ক্যাটাগরি</label>
        <select id="jp-sub-cat" class="jp-select" ${!d.mainCat ? "disabled" : ""}>
          <option value="">${d.mainCat ? "সাব ক্যাটাগরি সিলেক্ট করুন" : "আগে মূল ক্যাটাগরি সিলেক্ট করুন"}</option>
          ${subList.map((s) => `<option value="${escapeHtml(s)}" ${d.subCat === s ? "selected" : ""}>${escapeHtml(s)}</option>`).join("")}
        </select>
      </div>
      <button type="button" class="jp-primary-btn" id="jp-step1-next-btn">পরের ধাপে যান →</button>
    `;
  } else if (step === 2) {
    stepHtml = `
      <h2 class="jp-step-heading">জবের বিস্তারিত দিন</h2>
      <div class="jp-field">
        <label class="jp-label" for="jp-title">জবের শিরোনাম <span>(বড় করে আলাদা দেখাবে)</span></label>
        <input type="text" id="jp-title" class="jp-input" placeholder="যেমন: চ্যানেল সাবস্ক্রাইব করুন" value="${escapeHtml(d.title)}" maxlength="120" />
      </div>
      <div class="jp-field">
        <label class="jp-label">কাজের নিয়ম</label>
        <div class="jp-rich-box">
          <div class="jp-rich-toolbar">
            <button type="button" class="jp-tb-btn" data-jp-cmd="bold" title="Bold"><strong>B</strong></button>
            <button type="button" class="jp-tb-btn" data-jp-cmd="italic" title="Italic"><em>I</em></button>
            <button type="button" class="jp-tb-btn" data-jp-cmd="underline" title="Underline"><u>U</u></button>
            <button type="button" class="jp-tb-btn" data-jp-cmd="insertUnorderedList" title="Bullet List">•≡</button>
            <button type="button" class="jp-tb-btn" data-jp-cmd="insertOrderedList" title="Numbered List">1≡</button>
            <button type="button" class="jp-tb-btn" data-jp-cmd="createLink" title="Link">🔗</button>
            <button type="button" class="jp-tb-btn" data-jp-cmd="insertImage" title="Image">🖼</button>
          </div>
          <div id="jp-rich-editor" class="jp-rich-editor" contenteditable="true" data-placeholder="কাজের নিয়ম পরিষ্কার করে লিখুন...">${escapeHtml(d.descText || "")}</div>
        </div>
      </div>
      <div class="jp-field">
        <label class="jp-label" for="jp-action-url">কাজের লিংক <span>(ঐচ্ছিক, https://...)</span></label>
        <input type="url" id="jp-action-url" class="jp-input" placeholder="https://..." value="${escapeHtml(d.actionUrl)}" />
      </div>
      <div class="jp-field">
        <label class="jp-label" for="jp-special-note">বিশেষ দ্রষ্টব্য <span>(ঐচ্ছিক)</span></label>
        <div class="jp-note-box">
          <textarea id="jp-special-note" maxlength="400" placeholder="যেমন: পুরো ভিডিও না দেখলে রিজেক্ট হবে">${escapeHtml(d.specialNote)}</textarea>
          <div class="jp-note-hint">এখানে যা লিখবেন, ওয়ার্কার লাল-হলুদ বাক্সে আলাদা করে দেখবে।</div>
        </div>
      </div>
      <div class="jp-field">
        <label class="jp-label" for="jp-thumb-input">থাম্বনেইল <span>(ঐচ্ছিক)</span></label>
        <input type="file" id="jp-thumb-input" accept="image/*" class="jp-thumb-input" />
        ${d.thumbnailB64 ? `
          <div class="jp-thumb-preview">
            <img src="data:image/jpeg;base64,${d.thumbnailB64}" alt="Thumbnail" />
            <div style="flex:1;min-width:0;font-size:0.8rem;font-weight:700;color:#334155;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escapeHtml(d.thumbnailName || "থাম্বনেইল সংযুক্ত")}</div>
            <button type="button" class="jp-proof-del" id="jp-thumb-remove-btn">মুছুন</button>
          </div>` : ""}
      </div>
      <div class="jp-field">
        <div class="jp-proof-head">
          <label class="jp-label" style="margin:0;">যে প্রুফ লাগবে</label>
          <button type="button" class="jp-add-proof-btn" id="jp-add-proof-btn">+ প্রুফ যোগ করুন</button>
        </div>
        ${(d.proofs || []).map((pf, idx) => `
          <div class="jp-proof-card">
            <input type="text" class="jp-input" style="padding:11px 13px;" data-jp-proof-label="${idx}" placeholder="যেমন: চ্যানেলের স্ক্রিনশট দিন" value="${escapeHtml(pf.label || "")}" maxlength="120" />
            <div class="jp-proof-row">
              <select class="jp-select" style="padding:10px 12px;" data-jp-proof-type="${idx}">
                <option value="image" ${pf.type === "image" ? "selected" : ""}>স্ক্রিনশট ছবি</option>
                <option value="text" ${pf.type === "text" ? "selected" : ""}>লেখা</option>
                <option value="link" ${pf.type === "link" ? "selected" : ""}>লিংক</option>
              </select>
              ${d.proofs.length > 1 ? `<button type="button" class="jp-proof-del" data-jp-proof-del="${idx}">মুছুন</button>` : ""}
            </div>
          </div>
        `).join("")}
      </div>
      <div class="jp-actions-row">
        <button type="button" class="jp-secondary-btn" id="jp-step2-back-btn">← পেছনে</button>
        <button type="button" class="jp-primary-btn" id="jp-step2-next-btn">পরের ধাপ →</button>
      </div>
    `;
  } else {
    stepHtml = `
      <h2 class="jp-step-heading">জবের বাজেট ঠিক করুন</h2>
      <div class="jp-field">
        <label class="jp-label" for="jp-workers">কতজন ওয়ার্কার লাগবে</label>
        <input type="number" id="jp-workers" class="jp-input" min="1" max="50000" value="${workers}" />
      </div>
      <div class="jp-field">
        <label class="jp-label" for="jp-cost-per">প্রতি ওয়ার্কারের খরচ (৳)</label>
        <input type="number" id="jp-cost-per" class="jp-input" min="1" max="10000" step="1" value="${Math.round(cost)}" />
      </div>
      <div class="jp-budget-box">
        <div class="jp-budget-row"><span>মূল খরচ:</span><strong id="jp-base-cost">৳${baseCost.toFixed(2)}</strong></div>
        <div class="jp-budget-row"><span>সিস্টেম ফি (10.00%):</span><strong id="jp-sys-fee">৳${sysFee.toFixed(2)}</strong></div>
        <div class="jp-budget-divider"></div>
        <div class="jp-budget-row total"><span>সর্বমোট খরচ:</span><strong id="jp-total-cost">৳${totalCost.toFixed(2)}</strong></div>
      </div>
      <p class="field-hint" style="text-align:center;margin:-10px 0 14px;">আপনার ব্যালেন্স: <strong>৳${Number(state.profile?.balance || 0).toFixed(2)}</strong></p>
      <div class="jp-actions-row">
        <button type="button" class="jp-secondary-btn" id="jp-step3-back-btn">← পেছনে</button>
        <button type="button" class="jp-primary-btn" id="jp-publish-btn">${sendSvg}<span>জব পাবলিশ করুন</span></button>
      </div>
    `;
  }

  return `
    <div class="jp-page">
      <button type="button" class="jp-top-pill" id="jp-back-list-btn">${mailSvg}<span>আগের জবগুলো দেখুন</span></button>
      <div class="jp-wizard-card">
        <div class="jp-stepper">
          <div class="jp-step ${step === 1 ? "active" : "done"}">
            <div class="jp-step-circle">1</div>
            <div class="jp-step-label">ক্যাটাগরি</div>
          </div>
          <div class="jp-step ${step === 2 ? "active" : (step > 2 ? "done" : "")}">
            <div class="jp-step-circle">2</div>
            <div class="jp-step-label">বিস্তারিত</div>
          </div>
          <div class="jp-step ${step === 3 ? "active" : ""}">
            <div class="jp-step-circle">3</div>
            <div class="jp-step-label">বাজেট</div>
          </div>
        </div>
        ${stepHtml}
      </div>
    </div>
  `;
}

function bindJobPostEvents(root) {
  root.querySelector("#jp-go-new-btn")?.addEventListener("click", () => {
    resetJobPostDraft();
    state.jobPostMode = "wizard";
    renderApp();
  });
  root.querySelector("#jp-back-list-btn")?.addEventListener("click", () => {
    state.jobPostMode = "list";
    state.jobDetailId = null;
    renderApp();
  });
  root.querySelectorAll("[data-jp-open-detail]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.jobDetailId = btn.dataset.jpOpenDetail;
      state.jobDetailFilter = "ALL";
      state.jobPostMode = "detail";
      renderApp();
    });
  });
  root.querySelectorAll("[data-jp-filter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.jobDetailFilter = btn.dataset.jpFilter;
      renderApp();
    });
  });

  // Step 1
  const mainSel = root.querySelector("#jp-main-cat");
  if (mainSel) {
    mainSel.addEventListener("change", () => {
      state.jobPostDraft.mainCat = mainSel.value;
      state.jobPostDraft.subCat = "";
      renderApp();
    });
  }
  root.querySelector("#jp-sub-cat")?.addEventListener("change", (e) => {
    state.jobPostDraft.subCat = e.target.value;
  });
  root.querySelector("#jp-step1-next-btn")?.addEventListener("click", () => {
    if (!state.jobPostDraft.mainCat) return showToast("প্রথমে মূল ক্যাটাগরি সিলেক্ট করুন।", true);
    if (!state.jobPostDraft.subCat) return showToast("একটি সাব ক্যাটাগরি সিলেক্ট করুন।", true);
    state.jobPostStep = 2;
    renderApp();
  });

  // Step 2 sync helpers
  const syncStep2Draft = () => {
    const tEl = root.querySelector("#jp-title");
    const eEl = root.querySelector("#jp-rich-editor");
    const uEl = root.querySelector("#jp-action-url");
    const nEl = root.querySelector("#jp-special-note");
    if (tEl) state.jobPostDraft.title = tEl.value;
    if (eEl) {
      state.jobPostDraft.descHtml = eEl.innerHTML;
      state.jobPostDraft.descText = (eEl.innerText || eEl.textContent || "").trim();
    }
    if (uEl) state.jobPostDraft.actionUrl = uEl.value;
    if (nEl) state.jobPostDraft.specialNote = nEl.value;
    root.querySelectorAll("[data-jp-proof-label]").forEach((inp) => {
      const idx = parseInt(inp.dataset.jpProofLabel, 10);
      if (state.jobPostDraft.proofs[idx]) state.jobPostDraft.proofs[idx].label = inp.value;
    });
    root.querySelectorAll("[data-jp-proof-type]").forEach((sel) => {
      const idx = parseInt(sel.dataset.jpProofType, 10);
      if (state.jobPostDraft.proofs[idx]) state.jobPostDraft.proofs[idx].type = sel.value;
    });
  };

  root.querySelectorAll("[data-jp-cmd]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const cmd = btn.dataset.jpCmd;
      const editor = root.querySelector("#jp-rich-editor");
      if (!editor) return;
      editor.focus();
      if (cmd === "createLink") {
        const url = window.prompt("লিংক লিখুন (https://...):");
        if (url && /^https?:\/\//i.test(url.trim())) {
          document.execCommand("createLink", false, url.trim());
        }
      } else if (cmd === "insertImage") {
        root.querySelector("#jp-thumb-input")?.click();
      } else {
        try { document.execCommand(cmd, false, null); } catch {}
      }
      syncStep2Draft();
    });
  });

  root.querySelector("#jp-thumb-input")?.addEventListener("change", async (e) => {
    syncStep2Draft();
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const b64 = await compressImageToBase64(file, 140000);
      state.jobPostDraft.thumbnailB64 = b64;
      state.jobPostDraft.thumbnailName = file.name || "thumbnail.jpg";
      renderApp();
    } catch (err) {
      showToast(err?.message || "ছবিটি লোড করা যায়নি।", true);
    }
  });
  root.querySelector("#jp-thumb-remove-btn")?.addEventListener("click", () => {
    syncStep2Draft();
    state.jobPostDraft.thumbnailB64 = "";
    state.jobPostDraft.thumbnailName = "";
    renderApp();
  });

  root.querySelector("#jp-add-proof-btn")?.addEventListener("click", () => {
    syncStep2Draft();
    if (state.jobPostDraft.proofs.length >= 5) {
      return showToast("সর্বোচ্চ ৫টি প্রুফ যোগ করা যাবে।", true);
    }
    state.jobPostDraft.proofs.push({ label: "", type: "image" });
    renderApp();
  });
  root.querySelectorAll("[data-jp-proof-del]").forEach((btn) => {
    btn.addEventListener("click", () => {
      syncStep2Draft();
      const idx = parseInt(btn.dataset.jpProofDel, 10);
      if (state.jobPostDraft.proofs.length > 1) {
        state.jobPostDraft.proofs.splice(idx, 1);
        renderApp();
      }
    });
  });
  root.querySelector("#jp-step2-back-btn")?.addEventListener("click", () => {
    syncStep2Draft();
    state.jobPostStep = 1;
    renderApp();
  });
  root.querySelector("#jp-step2-next-btn")?.addEventListener("click", () => {
    syncStep2Draft();
    const d = state.jobPostDraft;
    if (d.title.trim().length < 2) return showToast("জবের শিরোনাম লিখুন।", true);
    if (d.descText.trim().length < 4) return showToast("কাজের নিয়ম পরিষ্কার করে লিখুন।", true);
    const validProofs = (d.proofs || []).filter((p) => (p.label || "").trim().length > 0);
    if (!validProofs.length) return showToast("কমপক্ষে একটি প্রুফ নির্দেশনা লিখুন।", true);
    state.jobPostStep = 3;
    renderApp();
  });

  // Step 3 live budget calculation
  const syncBudget = () => {
    const w = Math.max(1, parseInt(root.querySelector("#jp-workers")?.value || "1", 10) || 1);
    const c = Math.max(1, Math.round(parseFloat(root.querySelector("#jp-cost-per")?.value || "1") || 1));
    state.jobPostDraft.workers = w;
    state.jobPostDraft.costPerWorker = c;
    const base = w * c;
    const fee = Math.round(base * 0.1);
    const total = base + fee;
    const bEl = root.querySelector("#jp-base-cost");
    const fEl = root.querySelector("#jp-sys-fee");
    const tEl = root.querySelector("#jp-total-cost");
    if (bEl) bEl.textContent = `৳${base.toFixed(2)}`;
    if (fEl) fEl.textContent = `৳${fee.toFixed(2)}`;
    if (tEl) tEl.textContent = `৳${total.toFixed(2)}`;
  };
  root.querySelector("#jp-workers")?.addEventListener("input", syncBudget);
  root.querySelector("#jp-cost-per")?.addEventListener("input", syncBudget);
  root.querySelector("#jp-step3-back-btn")?.addEventListener("click", () => {
    syncBudget();
    state.jobPostStep = 2;
    renderApp();
  });

  root.querySelector("#jp-publish-btn")?.addEventListener("click", async (e) => {
    syncBudget();
    const btn = e.currentTarget;
    const d = state.jobPostDraft;
    const workers = Math.max(1, parseInt(d.workers || "1", 10) || 1);
    const reward = Math.max(1, Math.round(parseFloat(d.costPerWorker || "1") || 1));
    const baseCost = workers * reward;
    const sysFee = Math.round(baseCost * 0.1);
    const totalBudget = baseCost + sysFee;
    const bal = Number(state.profile?.balance || 0);
    if (totalBudget > bal) {
      return showToast(`পর্যাপ্ত ব্যালেন্স নেই! প্রয়োজন ৳${totalBudget}, আছে ৳${bal}।`, true);
    }
    const validProofs = (d.proofs || []).filter((p) => (p.label || "").trim().length > 0).slice(0, 5);
    const url = safeUrl((d.actionUrl || "").trim());
    btn.disabled = true;
    try {
      const jobId = makeId("job");
      const batch = writeBatch(db);
      const jobData = {
        creatorUid: state.user.uid,
        creatorName: String(state.profile.name || "User").slice(0, 80),
        creatorRole: "USER",
        category: d.mainCat || "OTHER",
        subCategory: String(d.subCat || "").slice(0, 100),
        title: d.title.trim().slice(0, 120),
        description: (d.descText || stripHtmlToText(d.descHtml)).slice(0, 1500),
        specialNote: String(d.specialNote || "").trim().slice(0, 400),
        rewardPerSpot: reward,
        totalSpots: workers,
        completedSpots: 0,
        systemFee: sysFee,
        totalBudget,
        status: "PENDING",
        proofSteps: validProofs.map((p) => p.label.trim().slice(0, 120)),
        proofTypes: validProofs.map((p) => p.type || "image"),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      };
      if (d.thumbnailB64) jobData.sampleImageBase64 = d.thumbnailB64;
      if (url) jobData.actionUrl = url;
      batch.set(doc(db, "micro_jobs", jobId), jobData);
      batch.update(doc(db, "users", state.user.uid), {
        balance: bal - totalBudget,
        lastJobPostId: jobId,
        updatedAt: serverTimestamp()
      });
      batch.set(doc(db, "transactions", `jobpost_${jobId}`), {
        userId: state.user.uid,
        type: "WITHDRAW",
        amount: totalBudget,
        amountPoisha: 0,
        title: `Job Post: ${jobData.title.slice(0, 60)}`,
        description: `${workers} spots × ৳${reward} + fee ৳${sysFee}`,
        method: "JOB_POST",
        referenceId: jobId,
        status: "COMPLETED",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      await batch.commit();
      showToast("আপনার জব সফলভাবে পাবলিশ হয়েছে!");
      resetJobPostDraft();
      state.jobDetailId = jobId;
      state.jobPostMode = "list";
      renderApp();
    } catch (err) {
      showToast(err?.message || "জব পাবলিশ করা যায়নি।", true);
      btn.disabled = false;
    }
  });
}

// ---------- Action Modals (Post Job / Post Ad) ----------
function openPostJobModal() {
  openJobPostPage("list");
  return;
  openModal(`
    <div class="modal-header">
      <h3 style="font-size:1.15rem;font-weight:800;">নতুন কাজ পোস্ট করুন</h3>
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
    <label class="form-label" style="margin-top:12px;">কাজের স্ক্রিনশট / নমুনা ছবি <span style="color:#DC1C2E;font-weight:800;">(বাধ্যতামূলক *)</span></label>
    <label class="apk-attach-btn" for="pj-sample-file" id="pj-sample-label" style="margin-top:4px;">
      <span>কাজের স্ক্রিনশট নির্বাচন করুন</span>
    </label>
    <input type="file" id="pj-sample-file" accept="image/*" style="display:none;" />
    <div id="pj-sample-preview-wrap" class="hidden" style="margin-top:8px;position:relative;">
      <img id="pj-sample-preview" alt="কাজের স্ক্রিনশট প্রিভিউ" style="width:100%;max-height:190px;object-fit:contain;border-radius:12px;border:1px solid #CBD5E1;background:#F8FAFC;" />
      <button type="button" id="pj-sample-clear" style="position:absolute;top:6px;right:6px;min-width:34px;min-height:34px;border-radius:999px;border:none;background:rgba(220,28,46,0.92);color:#fff;font-weight:800;cursor:pointer;" aria-label="স্ক্রিনশট মুছুন">✕</button>
    </div>
    <p class="field-hint" style="margin-top:4px;">যারা কাজটি করবে তাদের বোঝার জন্য অবশ্যই একটি স্ক্রিনশট দিতে হবে।</p>
    <button type="button" id="pj-submit-btn" class="primary-btn">কাজ পোস্ট করুন</button>
  `, (root) => {
    let sampleImageBase64 = "";
    const rwEl = root.querySelector("#pj-reward");
    const spEl = root.querySelector("#pj-spots");
    const pvEl = root.querySelector("#pj-budget-preview");
    const sampleFileEl = root.querySelector("#pj-sample-file");
    const sampleLblEl = root.querySelector("#pj-sample-label");
    const previewWrapEl = root.querySelector("#pj-sample-preview-wrap");
    const previewImgEl = root.querySelector("#pj-sample-preview");
    const clearBtnEl = root.querySelector("#pj-sample-clear");

    const updateBudget = () => {
      const r = Math.max(0, parseInt(rwEl.value || "0", 10));
      const s = Math.max(0, parseInt(spEl.value || "0", 10));
      pvEl.textContent = `মোট বাজেট: ৳${r * s}`;
    };
    rwEl.addEventListener("input", updateBudget);
    spEl.addEventListener("input", updateBudget);

    sampleFileEl?.addEventListener("change", async (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      try {
        sampleLblEl.innerHTML = `<span>স্ক্রিনশট প্রসেস হচ্ছে...</span>`;
        const b64 = await compressImageToBase64(file, 140000);
        if (!b64) throw new Error("স্ক্রিনশট পড়া যায়নি।");
        sampleImageBase64 = b64;
        previewImgEl.src = `data:image/jpeg;base64,${b64}`;
        previewWrapEl.classList.remove("hidden");
        sampleLblEl.classList.add("attached");
        sampleLblEl.innerHTML = `<span style="display:inline-flex;align-items:center;gap:6px;"><span class="nx-check-inline" style="color:#16a34a;display:inline-flex;">${CHECK_SVG}</span>কাজের স্ক্রিনশট যুক্ত হয়েছে (পরিবর্তন করুন)</span>`;
      } catch (err) {
        sampleImageBase64 = "";
        sampleFileEl.value = "";
        previewWrapEl.classList.add("hidden");
        sampleLblEl.classList.remove("attached");
        sampleLblEl.innerHTML = `<span>কাজের স্ক্রিনশট নির্বাচন করুন</span>`;
        showToast(err?.message || "স্ক্রিনশট আপলোড করা যায়নি।", true);
      }
    });

    clearBtnEl?.addEventListener("click", () => {
      sampleImageBase64 = "";
      sampleFileEl.value = "";
      previewImgEl.removeAttribute("src");
      previewWrapEl.classList.add("hidden");
      sampleLblEl.classList.remove("attached");
      sampleLblEl.innerHTML = `<span>কাজের স্ক্রিনশট নির্বাচন করুন</span>`;
    });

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
      if (!sampleImageBase64 || sampleImageBase64.length < 40) {
        return showToast("কাজ পোস্ট করতে অবশ্যই একটি কাজের স্ক্রিনশট আপলোড করুন।", true);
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
          sampleImageBase64,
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
  root.querySelectorAll("[data-open-hist]").forEach((btn) => {
    btn.addEventListener("click", () => openHistoryCategory(btn.dataset.openHist));
  });
  root.querySelectorAll("[data-open-helpline]").forEach((btn) => {
    btn.addEventListener("click", showHelplineModal);
  });
  root.querySelectorAll("[data-refresh-balance]").forEach((btn) => {
    btn.addEventListener("click", () => refreshUserBalance(btn));
  });
  root.querySelectorAll("[data-banner-idx]").forEach((dot) => {
    dot.addEventListener("click", (ev) => {
      ev.preventDefault();
      ev.stopPropagation();
      state.bannerIdx = parseInt(dot.dataset.bannerIdx, 10) || 0;
      syncBannerCarouselDom();
      startBannerAutoSlide();
    });
  });
  root.querySelectorAll("[data-banner-nav]").forEach((btn) => {
    btn.addEventListener("click", (ev) => {
      ev.preventDefault();
      ev.stopPropagation();
      const viewport = root.querySelector("#apk-banner-viewport");
      const slides = viewport ? viewport.querySelectorAll(".apk-banner-slide").length : 0;
      if (slides > 1) {
        const delta = parseInt(btn.dataset.bannerNav, 10) || 0;
        state.bannerIdx = (state.bannerIdx + delta + slides) % slides;
        syncBannerCarouselDom();
        startBannerAutoSlide();
      }
    });
  });
  root.querySelectorAll("[data-nx-action]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const a = btn.dataset.nxAction;
      if (a === "reselling" || a === "investment") goTab("products");
      else if (a === "gmail") openSubView("gmail_sell");
      else if (a === "facebook" || a === "instagram") openSubView("social_offline");
      else if (a === "jobs") { state.jobCategory = "ALL"; goTab("jobs"); }
      else if (a === "post_job") openJobPostPage("list");
      else if (a === "refer") goTab("refer");
      else if (a === "deposit") openSubView("deposit");
      else if (a === "withdraw") openSubView("withdraw");
      else if (a === "daily_quiz") openSubView("daily_quiz");
      else if (a === "transactions") openSubView("transactions");
      else if (a === "team") openSubView("team");
      else if (a === "support") showHelplineModal();
      else if (a === "recharge") openSubView("recharge");
      else if (a === "typing") openSubView("captcha");
      else if (a === "spin") openSubView("spin");
      else if (a === "gift") {
        const wp = { ...state.appConfig, ...state.webPublic };
        if (wp.enableDailyGift === false && !state.isAdmin) openSubView("social_offline");
        else {
          state.scratchClaimedPrize = null;
          openSubView("scratch_card");
        }
      }
      else if (a === "ads") goTab("ads");
      else if (a === "daily_monthly") openSubView("daily_monthly");
    });
  });
  root.querySelector("#sc-buy-top-btn")?.addEventListener("click", openBuyScratchModal);
  root.querySelector("#sc-empty-buy-btn")?.addEventListener("click", openBuyScratchModal);
  root.querySelector("#sc-reveal-now-btn")?.addEventListener("click", claimScratchCardPrize);
  root.querySelector("#sc-next-card-btn")?.addEventListener("click", () => {
    const credits = Math.max(0, Math.floor(Number(state.profile?.scratchCredits || 0)));
    state.scratchClaimedPrize = null;
    if (credits > 0) {
      state.scratchPendingPrize = pickWeightedScratchPrize();
      renderApp();
    } else {
      openBuyScratchModal();
    }
  });
  root.querySelectorAll("[data-tm-join]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const tid = btn.dataset.tmJoin;
      setSavedActiveTeamId(tid);
      showToast(`${tid.replace("_", " ")} টিমে সফলভাবে যুক্ত হয়েছেন!`);
      renderApp();
    });
  });
  root.querySelector("#nx-spin-now-btn")?.addEventListener("click", handleSpinClick);
  root.querySelector("#nx-buy-spin-btn")?.addEventListener("click", openBuySpinModal);
  root.querySelector("#nx-gm-copy-email")?.addEventListener("click", () => {
    const email = state.currentGmailPair?.email || "";
    copyPlainText(email, state.lang !== "en" ? "জিমেইল কপি হয়েছে!" : "Gmail copied!");
  });
  root.querySelector("#nx-gm-copy-pass")?.addEventListener("click", () => {
    const pass = state.currentGmailPair?.password || "";
    copyPlainText(pass, state.lang !== "en" ? "পাসওয়ার্ড কপি হয়েছে!" : "Password copied!");
  });
  root.querySelector("#nx-gm-skip-btn")?.addEventListener("click", () => {
    state.currentGmailPair = generateUnlimitedGmailPair();
    renderApp();
    showToast(state.lang !== "en" ? "নতুন জিমেইল তৈরি হয়েছে!" : "Generated a new Gmail!");
  });
  root.querySelector("#nx-gm-hist-btn")?.addEventListener("click", openGmailHistoryModal);
  root.querySelector("#nx-gm-submit-btn")?.addEventListener("click", async (ev) => {
    const btn = ev.currentTarget;
    if (!state.user || !state.profile) return;
    if (!state.currentGmailPair) state.currentGmailPair = generateUnlimitedGmailPair();
    const { email, password } = state.currentGmailPair;
    const wp = { ...state.appConfig, ...state.webPublic };
    const reward = Math.max(0, Math.min(10000, Math.floor(Number(wp.gmailReward ?? 15))));
    btn.disabled = true;
    try {
      const subId = makeId("gmsub");
      await setDoc(doc(db, "gmail_submissions", subId), {
        userId: state.user.uid,
        userName: String(state.profile.name || "User").trim().slice(0, 80) || "User",
        email: email.slice(0, 120),
        password: password.slice(0, 80),
        rewardAmount: reward,
        status: "PENDING",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      state.currentGmailPair = generateUnlimitedGmailPair();
      showToast(state.lang !== "en"
        ? "জিমেইল জমা হয়েছে! মোবাইল থেকে লগআউট করতে ভুলবেন না।"
        : "Gmail submitted! Remember to log it out from your phone.");
      renderApp();
    } catch (err) {
      showToast(err?.message || (state.lang !== "en" ? "জমা দেওয়া যায়নি।" : "Could not submit."), true);
      btn.disabled = false;
    }
  });
  root.querySelector("#nx-trust-toggle")?.addEventListener("click", () => {
    state.homeTrustOpen = !state.homeTrustOpen;
    renderApp();
  });
  const bannerViewport = root.querySelector("#apk-banner-viewport");
  if (bannerViewport) {
    let startX = 0;
    bannerViewport.addEventListener("touchstart", (ev) => { startX = ev.touches[0]?.clientX || 0; }, { passive: true });
    bannerViewport.addEventListener("touchend", (ev) => {
      const endX = ev.changedTouches[0]?.clientX || 0;
      const diff = endX - startX;
      if (Math.abs(diff) > 36) {
        const slides = bannerViewport.querySelectorAll(".apk-banner-slide").length;
        if (slides > 1) {
          state.bannerIdx = diff < 0 ? (state.bannerIdx + 1) % slides : (state.bannerIdx - 1 + slides) % slides;
          syncBannerCarouselDom();
          startBannerAutoSlide();
        }
      }
    }, { passive: true });
  }
  root.querySelectorAll("[data-pkg-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.packagesTab = btn.dataset.pkgTab;
      renderApp();
    });
  });
  root.querySelector("#pkg-convert-hero-btn")?.addEventListener("click", () => {
    const readyPkg = state.userPackages.find((up) => {
      const lastMs = up.lastCollectedAt?.toDate ? up.lastCollectedAt.toDate().getTime() : 0;
      return up.status === "ACTIVE" && Number(up.collectedDays || 0) < Number(up.durationDays || 1) && (!lastMs || Date.now() >= lastMs + 86400000);
    });
    if (readyPkg) {
      root.querySelector(`[data-collect-pkg="${readyPkg.id}"]`)?.click();
      goTab("my_products");
    } else if (state.userPackages.length) {
      state.packagesTab = "active";
      showToast("প্যাকেজের মেয়াদ শেষ হলেই ব্যালেন্স কনভার্ট করা যাবে।");
      renderApp();
    } else {
      showToast("এখনো কোনো সক্রিয় প্যাকেজ নেই।", true);
    }
  });
  root.querySelectorAll("[data-open-task-proof]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const up = state.userPackages.find((x) => x.id === btn.dataset.openTaskProof);
      if (up) showTaskProofModal(up);
    });
  });

  // Bonus Check-In & Full-Page Daily Quiz
  root.querySelector("#claim-daily-checkin-btn")?.addEventListener("click", (e) => handleClaimDailyCheckIn(e.currentTarget));
  root.querySelector("#nx-checkin-banner-close")?.addEventListener("click", () => {
    state.checkInBanner = "";
    renderApp();
  });
  root.querySelector("#start-daily-quiz-btn")?.addEventListener("click", () => {
    state.quizAnswers = [null, null, null, null, null];
    openSubView("daily_quiz");
  });
  root.querySelectorAll("[data-dq-q][data-dq-opt]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const qi = parseInt(btn.dataset.dqQ, 10);
      const oi = parseInt(btn.dataset.dqOpt, 10);
      state.quizAnswers[qi] = oi;
      const card = root.querySelector(`#nx-dq-card-${qi}`);
      card?.querySelectorAll(".nx-dq-opt").forEach((b) => {
        const isSel = parseInt(b.dataset.dqOpt, 10) === oi;
        b.classList.toggle("is-selected", isSel);
        b.setAttribute("aria-pressed", isSel ? "true" : "false");
      });
    });
  });
  root.querySelector("#submit-daily-quiz-btn")?.addEventListener("click", (e) => handleSubmitDailyQuiz(e.currentTarget));

  // My Jobs feed
  root.querySelector("#open-post-job-btn")?.addEventListener("click", () => openJobPostPage("list"));
  if (state.subView === "job_post") bindJobPostEvents(root);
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
  root.querySelector("#job-search-btn")?.addEventListener("click", () => {
    const cur = document.getElementById("job-search-input");
    if (cur) state.jobSearch = cur.value;
    renderApp();
  });
  root.querySelector("#job-cat-select")?.addEventListener("change", (e) => {
    state.jobCategory = e.target.value;
    renderApp();
  });
  root.querySelectorAll("[data-open-job]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const jobId = btn.dataset.openJob;
      const job = state.microJobs.find((j) => j.id === jobId)
        || (state.adminJobs || []).find((j) => j.id === jobId);
      if (job) {
        state.selectedJob = job;
        state.returnToAdminJobs = false;
        state.proofFiles = [null, null, null, null, null];
        openSubView("job_detail");
      }
    });
  });
  root.querySelector("[data-back-admin-jobs]")?.addEventListener("click", () => {
    state.returnToAdminJobs = false;
    state.adminTab = "jobs";
    openSubView("admin");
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
    if (job.status && job.status !== "ACTIVE") {
      return showToast("এই কাজটি এখন চালু নেই। আগে কাজটি চালু করুন।", true);
    }
    if (Number(job.completedSpots || 0) >= Number(job.totalSpots || 0)) {
      return showToast("এই কাজের সব স্পট ইতোমধ্যে সম্পূর্ণ হয়েছে।", true);
    }
    if (state.profile?.status === "SUSPENDED") {
      return showToast("আপনার অ্যাকাউন্টটি স্থগিত আছে।", true);
    }
    const steps = Array.isArray(job.proofSteps) && job.proofSteps.length ? job.proofSteps.slice(0, 5) : ["প্রুফ দিন"];
    const pTypes = Array.isArray(job.proofTypes) ? job.proofTypes : [];
    const imgs = [];
    const textProofs = [];
    for (let i = 0; i < steps.length; i++) {
      const pType = pTypes[i] || "image";
      if (pType === "text" || pType === "link") {
        const val = root.querySelector(`[data-proof-text-idx="${i}"]`)?.value.trim() || "";
        if (!val) return showToast(`অনুগ্রহ করে ${i + 1} নম্বর প্রুফটি পূরণ করুন।`, true);
        textProofs.push(`${i + 1}. ${steps[i]}: ${val}`);
      } else {
        if (!state.proofFiles[i]) return showToast(`অনুগ্রহ করে ${i + 1} নম্বর স্ক্রিনশটটি দিন।`, true);
        imgs.push(state.proofFiles[i]);
      }
    }
    const extraNote = root.querySelector("#job-proof-note")?.value.trim() || "";
    const rawNote = [...textProofs, extraNote].filter(Boolean).join("\n") || "Screenshot proof submitted";
    const note = rawNote.length < 2 ? `${rawNote} proof` : rawNote;
    const rewardInt = Math.max(1, Math.round(Number(job.rewardPerSpot || 1)));
    const workerName = String(state.profile?.name || state.user?.displayName || (state.isAdmin ? "Admin" : "User")).trim().slice(0, 80) || "User";
    const btn = e.currentTarget;
    btn.disabled = true;
    try {
      const subId = `${state.user.uid}_${job.id}`;
      const batch = writeBatch(db);
      const validCats = ["FACEBOOK", "TIKTOK", "YOUTUBE", "SIGNUP", "TELEGRAM", "WHATSAPP", "OTHER"];
      const safeCat = validCats.includes(String(job.category || "").toUpperCase())
        ? String(job.category).toUpperCase()
        : "OTHER";
      const safeJobTitle = String(job.title || "Micro Job").trim().slice(0, 120);
      const normalizedTitle = safeJobTitle.length >= 2 ? safeJobTitle : "Micro Job";
      const normalizedRole = String(job.creatorRole || "").toUpperCase() === "ADMIN" ? "ADMIN" : "USER";
      const subData = {
        jobId: job.id,
        jobTitle: normalizedTitle,
        jobCreatorRole: normalizedRole,
        category: safeCat,
        workerUid: state.user.uid,
        workerName,
        workProof: note.slice(0, 800),
        rewardAmount: rewardInt,
        status: "PENDING",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      };
      if (job.creatorUid && typeof job.creatorUid === "string") {
        subData.jobCreatorUid = job.creatorUid;
      }
      if (imgs.length) {
        subData.proofImageBase64 = imgs[0];
        subData.proofImagesBase64 = imgs.slice(0, 3);
      }
      batch.set(doc(db, "micro_job_submissions", subId), subData);
      batch.set(doc(db, "transactions", `mjob_${subId}`), {
        userId: state.user.uid,
        type: "EARNING",
        amount: rewardInt,
        amountPoisha: 0,
        title: `My Jobs: ${String(job.title || "Micro Job").slice(0, 70)}`,
        description: "Submitted for review",
        method: "MICRO_JOB",
        referenceId: subId,
        status: "PENDING",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      await batch.commit();
      state.returnToAdminJobs = false;
      const msg = job.creatorRole === "USER"
        ? `কাজ জমা হয়েছে! প্রুফটি ${job.creatorName || "ইউজার"}-এর কাছে পাঠানো হয়েছে।`
        : "কাজ জমা হয়েছে! অনুমোদনের পর টাকা মূল ব্যালেন্সে যোগ হবে।";
      showToast(msg);
      state.jobHistoryTab = "submitted";
      openSubView("job_history");
    } catch (err) {
      console.error("[job_submit_error]", { uid: state.user?.uid, jobId: job.id, creatorRole: job.creatorRole, code: err?.code, message: err?.message });
      const friendly = err?.code === "permission-denied"
        ? "কাজ জমা দেওয়া যায়নি। আপনি হয়তো আগেই জমা দিয়েছেন অথবা কাজটি এখন বন্ধ আছে।"
        : (err?.message || "কাজ জমা দেওয়া যায়নি।");
      showToast(friendly, true);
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
  root.querySelectorAll("[data-delete-own-job]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const jobId = btn.dataset.deleteOwnJob;
      const job = state.myCreatedJobs.find((j) => j.id === jobId)
        || state.microJobs.find((j) => j.id === jobId)
        || (state.selectedJob?.id === jobId ? state.selectedJob : null);
      if (!job) return;
      if (job.creatorUid !== state.user.uid || job.creatorRole !== "USER") {
        return showToast("আপনি শুধুমাত্র নিজের দেওয়া কাজ ডিলিট করতে পারবেন।", true);
      }
      modalRoot.innerHTML = `
        <div class="modal-card">
          <div class="modal-head">
            <h3 style="color:#DC2626;">কাজটি ডিলিট করবেন?</h3>
            <button type="button" class="modal-close" data-close-modal aria-label="বন্ধ করুন">✕</button>
          </div>
          <p style="font-size:0.92rem;color:#334155;line-height:1.55;margin-bottom:10px;">
            <strong>${escapeHtml(job.title)}</strong> কাজটি ওয়েবসাইট থেকে স্থায়ীভাবে মুছে ফেলা হবে। এটি আর কোনো ইউজার দেখতে বা জমা দিতে পারবে না।
          </p>
          <p class="field-hint" style="margin-bottom:14px;">উল্লেখ্য: আগে কেটে নেওয়া বাজেট স্বয়ংক্রিয়ভাবে রিফান্ড হবে না। প্রয়োজনে হেল্প লাইনে যোগাযোগ করুন।</p>
          <div class="btn-row">
            <button type="button" class="btn-outline" data-close-modal style="flex:1;">বাতিল করুন</button>
            <button type="button" class="btn-danger" id="confirm-delete-own-job-btn" style="flex:1;">হ্যাঁ, ডিলিট করুন</button>
          </div>
        </div>
      `;
      modalRoot.classList.remove("hidden");
      modalRoot.onclick = (e) => { if (e.target === modalRoot) closeModal(); };
      modalRoot.querySelectorAll("[data-close-modal]").forEach((x) => x.addEventListener("click", closeModal));
      modalRoot.querySelector("#confirm-delete-own-job-btn")?.addEventListener("click", async (ev) => {
        const confirmBtn = ev.currentTarget;
        confirmBtn.disabled = true;
        try {
          await deleteDoc(doc(db, "micro_jobs", job.id));
          state.myCreatedJobs = state.myCreatedJobs.filter((j) => j.id !== job.id);
          state.microJobs = state.microJobs.filter((j) => j.id !== job.id);
          const wasDetail = state.subView === "job_detail" && state.selectedJob?.id === job.id;
          if (state.selectedJob?.id === job.id) state.selectedJob = null;
          if (state.selectedJobForReview?.id === job.id) state.selectedJobForReview = null;
          closeModal();
          showToast("আপনার কাজটি সফলভাবে ডিলিট হয়েছে!");
          if (wasDetail) {
            state.jobHistoryTab = "created";
            openSubView("job_history");
          } else {
            renderApp();
          }
        } catch (err) {
          showToast(err?.message || "কাজটি ডিলিট করা যায়নি।", true);
          confirmBtn.disabled = false;
        }
      });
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
      if (!sub || !job || sub.status !== "PENDING") return;
      const activeUid = auth.currentUser?.uid;
      if (!activeUid) {
        showToast("অনুগ্রহ করে আবার লগইন করুন।", true);
        return;
      }
      if (job.creatorUid !== activeUid) {
        showToast("এই ট্যাবে অন্য অ্যাকাউন্ট লগইন আছে। সঠিক কাজদাতা অ্যাকাউন্টে গিয়ে অনুমোদন করুন।", true);
        return;
      }
      const card = btn.closest(".nx-proof-card, .review-sub-card");
      const actionBtns = card ? [...card.querySelectorAll("[data-review-sub]")] : [btn];
      actionBtns.forEach((b) => { b.disabled = true; });
      const buildBatch = (includeTx) => {
        const b = writeBatch(db);
        if (action === "APPROVED") {
          const curSpots = Number(job.completedSpots || 0);
          const totalSpots = Number(job.totalSpots || 1);
          if (curSpots >= totalSpots) {
            throw new Error("এই কাজের সব স্পট ইতোমধ্যে সম্পূর্ণ হয়েছে।");
          }
          const rewardInt = Math.round(Number(sub.rewardAmount || job.rewardPerSpot || 0));
          if (rewardInt < 1) {
            throw new Error("কাজের রিওয়ার্ড পরিমাণ সঠিক নয়।");
          }
          const nextSpots = curSpots + 1;
          const nextJobStatus = nextSpots >= totalSpots ? "COMPLETED" : "ACTIVE";
          b.update(doc(db, "micro_job_submissions", subId), {
            status: "APPROVED",
            adminNote: "Approved by job creator",
            updatedAt: serverTimestamp()
          });
          b.update(doc(db, "micro_jobs", job.id), {
            completedSpots: nextSpots,
            status: nextJobStatus,
            updatedAt: serverTimestamp()
          });
          b.update(doc(db, "users", sub.workerUid), {
            balance: increment(rewardInt),
            totalIncome: increment(rewardInt),
            lastJobEarnId: subId,
            updatedAt: serverTimestamp()
          });
          if (includeTx) {
            b.update(doc(db, "transactions", `mjob_${subId}`), {
              status: "APPROVED",
              description: "Verified My Jobs reward credited",
              updatedAt: serverTimestamp()
            });
          }
        } else {
          b.update(doc(db, "micro_job_submissions", subId), {
            status: "REJECTED",
            adminNote: "Rejected by job creator",
            updatedAt: serverTimestamp()
          });
          if (includeTx) {
            b.update(doc(db, "transactions", `mjob_${subId}`), {
              status: "REJECTED",
              description: "Rejected by job creator",
              updatedAt: serverTimestamp()
            });
          }
        }
        return b;
      };
      try {
        try {
          await buildBatch(true).commit();
        } catch (firstErr) {
          if (firstErr?.code === "not-found") {
            await buildBatch(false).commit();
          } else {
            throw firstErr;
          }
        }
        showToast(action === "APPROVED" ? "কাজ অনুমোদিত হয়েছে ও টাকা ইউজারের অ্যাকাউন্টে পাঠানো হয়েছে!" : "কাজটি বাতিল করা হয়েছে।");
      } catch (err) {
        console.error("[job_approve_error]", { activeUid, jobCreatorUid: job.creatorUid, jobCreatorRole: job.creatorRole, workerUid: sub.workerUid, code: err?.code, message: err?.message });
        const friendly = err?.code === "permission-denied"
          ? "অনুমোদন করা যায়নি: সঠিক কাজদাতা অ্যাকাউন্টে লগইন করে পেজটি রিফ্রেশ করুন।"
          : (err?.message || "আপডেট করা যায়নি।");
        showToast(friendly, true);
        actionBtns.forEach((b) => { b.disabled = false; });
      }
    });
  });

  // Posted Jobs Screenshot-2 Buttons (Analytics / Preview / Proofs / Post New / Refresh)
  root.querySelectorAll("[data-nx-refresh]").forEach((btn) => {
    btn.addEventListener("click", () => refreshUserBalance(btn));
  });
  root.querySelector("#jh-go-post-new-btn")?.addEventListener("click", () => {
    resetJobPostDraft();
    state.jobPostMode = "wizard";
    openSubView("job_post");
  });
  root.querySelectorAll("[data-pj-proofs]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const jobId = btn.dataset.pjProofs;
      state.jobDetailId = jobId;
      state.jobDetailFilter = "ALL";
      state.jobPostMode = "detail";
      openSubView("job_post");
    });
  });
  root.querySelectorAll("[data-pj-analytics]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const job = state.myCreatedJobs.find((j) => j.id === btn.dataset.pjAnalytics);
      if (!job) return;
      const subs = (state.creatorSubmissions || []).filter((s) => s.jobId === job.id);
      const pending = subs.filter((s) => s.status === "PENDING").length;
      const approved = subs.filter((s) => s.status === "APPROVED").length;
      const rejected = subs.filter((s) => s.status === "REJECTED").length;
      const total = Math.max(1, Number(job.totalSpots || 1));
      const done = Number(job.completedSpots || 0);
      const pct = Math.min(100, Math.round((done / total) * 100));
      const base = Number(job.rewardPerSpot || 0) * total;
      const fee = Number(job.systemFee || Math.round(base * 0.1));
      const budget = Number(job.totalBudget || (base + fee));
      openModal(`
        <div class="modal-header"><strong>জব রিপোর্ট</strong><button type="button" class="modal-close-btn" data-close-modal>✕</button></div>
        <h3 style="font-size:1rem;font-weight:900;color:#0f172a;margin-bottom:10px;">${escapeHtml(job.title)}</h3>
        <div class="jp-stats-grid" style="margin-bottom:12px;">
          <div class="jp-stat-box"><span>লিমিট</span><strong>${total}</strong></div>
          <div class="jp-stat-box done"><span>সম্পন্ন</span><strong>${done}</strong></div>
          <div class="jp-stat-box pend"><span>পেন্ডিং</span><strong>${pending}</strong></div>
          <div class="jp-stat-box left"><span>বাতিল</span><strong>${rejected}</strong></div>
        </div>
        <div style="font-size:0.84rem;font-weight:800;color:#334155;display:flex;justify-content:space-between;margin-bottom:5px;">
          <span>কাজের অগ্রগতি</span><span>${pct}%</span>
        </div>
        <div class="progress-track" style="height:10px;margin-bottom:12px;"><div class="progress-fill" style="width:${pct}%"></div></div>
        <div class="jp-budget-box" style="margin:0;">
          <div class="jp-budget-row"><span>অনুমোদিত জমা</span><strong>${approved}</strong></div>
          <div class="jp-budget-row"><span>মূল খরচ</span><strong>৳${base.toFixed(2)}</strong></div>
          <div class="jp-budget-row"><span>সিস্টেম ফি</span><strong>৳${fee.toFixed(2)}</strong></div>
          <div class="jp-budget-divider"></div>
          <div class="jp-budget-row total"><span>মোট বাজেট</span><strong>৳${budget.toFixed(2)}</strong></div>
        </div>
      `);
    });
  });
  root.querySelectorAll("[data-pj-preview]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const job = state.myCreatedJobs.find((j) => j.id === btn.dataset.pjPreview);
      if (!job) return;
      const thumb = safeDataImage(job.sampleImageBase64);
      openModal(`
        <div class="modal-header"><strong>জব প্রিভিউ</strong><button type="button" class="modal-close-btn" data-close-modal>✕</button></div>
        <h3 style="font-size:1.05rem;font-weight:900;color:#0f172a;margin-bottom:6px;">${escapeHtml(job.title)}</h3>
        <div class="spots-text" style="margin-bottom:10px;">পুরস্কার: <strong style="color:#ec0f65;">৳${Number(job.rewardPerSpot || 0)}</strong> • মোট স্পট: <strong>${Number(job.totalSpots || 0)}</strong></div>
        ${thumb ? `<img src="${thumb}" alt="Preview" style="width:100%;max-height:200px;object-fit:contain;border-radius:12px;border:1px solid #e2e8f0;margin-bottom:10px;" />` : ""}
        <div style="font-size:0.9rem;color:#334155;line-height:1.55;background:#f8fafc;border:1px solid #e2e8f0;border-radius:12px;padding:11px;white-space:pre-line;margin-bottom:12px;">${escapeHtml(job.description || "")}</div>
        <button type="button" class="nx-pj-proofs-btn" style="width:100%;" id="modal-open-proofs-btn">
          ${NX_SVG.checkCircleOutline}<span>PROOFS ও অনুমোদন দেখুন</span>
        </button>
      `);
      document.getElementById("modal-open-proofs-btn")?.addEventListener("click", () => {
        closeModal();
        state.jobDetailId = job.id;
        state.jobDetailFilter = "ALL";
        state.jobPostMode = "detail";
        openSubView("job_post");
      });
    });
  });

  // Watch Ads
  root.querySelector("#open-post-ad-btn")?.addEventListener("click", openPostAdModal);
  root.querySelectorAll("[data-open-ad]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const ad = state.sponsoredAds.find((a) => a.id === btn.dataset.openAd);
      if (ad) {
        state.selectedAd = ad;
        resetAdTimerState();
        openSubView("ad_detail");
      }
    });
  });
  root.querySelector("#back-from-ad-btn")?.addEventListener("click", () => {
    if (state.adTimer.opened && !state.adTimer.ready) {
      cancelAdWatchEarly(state.adTimer.duration || state.selectedAd?.durationSeconds || 30);
    } else {
      resetAdTimerState();
    }
    state.selectedAd = null;
    goTab("ads");
  });
  root.querySelector("#open-ad-link-btn")?.addEventListener("click", () => {
    if (state.selectedAd) startAdTimer(state.selectedAd);
  });
  root.querySelector("#claim-ad-reward-btn")?.addEventListener("click", async (e) => {
    const ad = state.selectedAd;
    const duration = Math.max(5, Number(ad?.durationSeconds || 30));
    const realElapsed = Math.floor((Date.now() - Number(state.adTimer.startedAt || 0)) / 1000);
    if (!ad || !state.adTimer.opened || state.adTimer.adId !== ad.id || !state.adTimer.ready || realElapsed < duration) {
      cancelAdWatchEarly(duration);
      renderApp();
      return;
    }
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
      showActionSuccessModal(
        state.lang !== "en" ? "দৈনিক বোনাস সফল" : "Daily Bonus Claimed",
        state.lang !== "en" ? "আপনার টাইপিং কয়েনে বোনাস যোগ হয়েছে।" : "Bonus coins added to your typing wallet.",
        "+200 Coins"
      );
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
      showToast(
        state.lang !== "en"
          ? `কনভার্ট হয়েছে! ৳${bdt.toFixed(2)} ব্যালেন্সে যোগ হয়েছে।`
          : `Converted! ৳${bdt.toFixed(2)} added to your balance.`
      );
      showActionSuccessModal(
        state.lang !== "en" ? "কনভার্ট সফল" : "Convert Successful",
        state.lang !== "en" ? "কয়েন কনভার্ট হয়ে মূল ব্যালেন্সে যোগ হয়েছে।" : "Coins converted to your main wallet.",
        `+৳${bdt}`
      );
    } catch (err) {
      showToast(err?.message || (state.lang !== "en" ? "কনভার্ট করা যায়নি। পরে আবার চেষ্টা করুন।" : "Conversion failed. Please try again."), true);
    }
  });

  // Deposit
  root.querySelector("#dep-amount")?.addEventListener("input", (e) => { state.depAmountDraft = e.target.value; });
  root.querySelector("#dep-sender")?.addEventListener("input", (e) => { state.depSenderDraft = e.target.value; });
  root.querySelector("#dep-trx")?.addEventListener("input", (e) => { state.depTrxDraft = e.target.value.toUpperCase(); });
  root.querySelectorAll("[data-dep-method]").forEach((btn) => {
    btn.addEventListener("click", () => { state.depositMethod = btn.dataset.depMethod; renderApp(); });
  });
  root.querySelector("#copy-dep-num-btn")?.addEventListener("click", () => {
    const num = state.depositMethod === "BKASH" ? state.appConfig.bkashNumber : state.appConfig.nagadNumber;
    if (!num) return showToast(state.lang !== "en" ? "নম্বর সেট করা হয়নি।" : "No number configured.", true);
    navigator.clipboard?.writeText(num).catch(() => {});
    showToast(state.lang !== "en" ? "নম্বর কপি হয়েছে!" : "Number copied!");
  });
  root.querySelector("#dep-proof-file")?.addEventListener("change", async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      state.depositProofBase64 = await compressImageToBase64(file, 85000);
      showToast(state.lang !== "en" ? "পেমেন্ট স্ক্রিনশট সংযুক্ত হয়েছে।" : "Screenshot attached.");
      renderApp();
    } catch (err) {
      showToast(err.message, true);
    }
  });
  root.querySelector("#dep-submit-btn")?.addEventListener("click", async (e) => {
    const isBn = state.lang !== "en";
    const minDep = Math.max(50, Number(state.appConfig.minDeposit || 500));
    const maxDep = Math.max(minDep, Number(state.appConfig.maxDeposit || 100000));
    const amount = parseInt(root.querySelector("#dep-amount")?.value || "", 10);
    const sender = (root.querySelector("#dep-sender")?.value || "").trim();
    const trx = (root.querySelector("#dep-trx")?.value || "").trim().toUpperCase();
    if (!Number.isInteger(amount) || amount < minDep || amount > maxDep) {
      return showToast(isBn ? `সঠিক পরিমাণ লিখুন (৳${minDep}–৳${maxDep})।` : `Enter amount between ৳${minDep}–৳${maxDep}.`, true);
    }
    if (sender.length < 6) return showToast(isBn ? "সঠিক প্রেরক নম্বর দিন।" : "Enter valid sender number.", true);
    if (trx.length < 4) return showToast(isBn ? "সঠিক TrxID দিন।" : "Enter valid TrxID.", true);
    const payNum = state.depositMethod === "BKASH" ? state.appConfig.bkashNumber : state.appConfig.nagadNumber;
    if (!payNum || payNum.length < 6) return showToast(isBn ? "অফিসিয়াল পেমেন্ট নম্বর বর্তমানে বন্ধ আছে।" : "Official payment number is unavailable.", true);
    const btn = e.currentTarget;
    btn.disabled = true;
    try {
      const depId = makeId("dep");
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
      state.depAmountDraft = "";
      state.depTrxDraft = "";
      const mLabel = state.depositMethod === "BKASH" ? (isBn ? "বিকাশ" : "bKash") : (isBn ? "নগদ" : "Nagad");
      showActionSuccessModal(
        isBn ? "ডিপোজিট সফল" : "Deposit Requested",
        isBn ? "অ্যাডমিন যাচাই করে অনুমোদন দিলে ব্যালেন্স যোগ হবে।" : "Balance will be credited once verified by admin.",
        `${mLabel} • ৳${amount}`
      );
      renderApp();
    } catch (err) {
      showToast(err?.message || "ডিপোজিট ব্যর্থ হয়েছে।", true);
      btn.disabled = false;
    }
  });

  // Withdraw
  const syncWithdrawSummary = (rawVal) => {
    const isBn = state.lang !== "en";
    const parsed = parseInt(String(rawVal || "").trim(), 10) || 0;
    const isEx = parsed <= 0;
    const c = calcWithdrawFee(isEx ? 100 : parsed);
    const tagEl = root.querySelector("#wd-sum-tag");
    const amtEl = root.querySelector("#wd-sum-amt");
    const feeEl = root.querySelector("#wd-sum-fee");
    const netEl = root.querySelector("#wd-sum-net");
    if (tagEl) {
      tagEl.textContent = isEx
        ? (isBn ? "উদাহরণ হিসাব (১০% কমিশন)" : "Sample Breakdown (10% Fee)")
        : (isBn ? "উত্তোলন হিসাব (১০% কমিশন)" : "Withdraw Summary (10% Fee)");
    }
    if (amtEl) amtEl.textContent = `৳${c.amt.toLocaleString("en-US")}`;
    if (feeEl) feeEl.textContent = `-৳${c.fee.toLocaleString("en-US")}`;
    if (netEl) netEl.textContent = `৳${c.net.toLocaleString("en-US")}`;
    root.querySelectorAll("[data-wd-preset]").forEach((pBtn) => {
      pBtn.classList.toggle("active", pBtn.dataset.wdPreset === String(rawVal || "").trim());
    });
  };
  root.querySelector("#wd-amount")?.addEventListener("input", (e) => {
    state.wdAmountDraft = e.target.value;
    syncWithdrawSummary(e.target.value);
  });
  root.querySelectorAll("[data-wd-preset]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.wdAmountDraft = btn.dataset.wdPreset;
      const inp = root.querySelector("#wd-amount");
      if (inp) inp.value = state.wdAmountDraft;
      syncWithdrawSummary(state.wdAmountDraft);
    });
  });
  root.querySelector("#wd-add-ewallet-btn")?.addEventListener("click", () => showAddEwalletModal(state.withdrawMethod));
  root.querySelectorAll("[data-wd-method]").forEach((btn) => {
    btn.addEventListener("click", () => { state.withdrawMethod = btn.dataset.wdMethod; renderApp(); });
  });
  root.querySelector("#wd-submit-btn")?.addEventListener("click", async (e) => {
    const isBn = state.lang !== "en";
    const linked = getLinkedEwallet(state.withdrawMethod);
    if (linked.length < 6) {
      showToast(isBn ? "আগে আপনার ই-ওয়ালেট নম্বর যোগ করুন।" : "Please link your e-wallet number first.", true);
      showAddEwalletModal(state.withdrawMethod);
      return;
    }
    const amount = parseInt(root.querySelector("#wd-amount")?.value || "", 10);
    const minWd = Math.max(50, Number(state.appConfig.minWithdraw || 100));
    if (!Number.isInteger(amount) || amount < minWd) return showToast(isBn ? `ন্যূনতম ৳${minWd} উত্তোলন করুন।` : `Minimum withdraw is ৳${minWd}.`, true);
    if (amount > Number(state.profile.balance || 0)) return showToast(isBn ? "পর্যাপ্ত ব্যালেন্স নেই।" : "Insufficient balance.", true);
    const ok = await submitWithdrawal(e.currentTarget, state.withdrawMethod, linked, amount);
    if (ok) {
      state.wdAmountDraft = "";
      state.wdPinDraft = "";
      const mLabel = state.withdrawMethod === "BKASH" ? (isBn ? "বিকাশ" : "bKash") : (isBn ? "নগদ" : "Nagad");
      const wf = calcWithdrawFee(amount);
      showActionSuccessModal(
        isBn ? "উত্তোলন সফল" : "Withdraw Requested",
        isBn
          ? `আপনার উত্তোলন রিকোয়েস্ট যাচাইয়ের জন্য পাঠানো হয়েছে। ১০% কমিশন (৳${wf.fee}) কেটে আপনাকে ৳${wf.net} পাঠানো হবে।`
          : `Your request has been submitted. After 10% fee (৳${wf.fee}), you will receive ৳${wf.net}.`,
        `${mLabel} • ৳${amount} → ${isBn ? "পাবেন" : "Net"} ৳${wf.net}`
      );
      renderApp();
    }
  });

  // Mobile Recharge
  root.querySelector("#rc-open-history-btn")?.addEventListener("click", showRechargeHistoryModal);
  root.querySelector("#rc-number")?.addEventListener("input", (e) => { state.rechargePhone = e.target.value; });
  root.querySelector("#rc-amount")?.addEventListener("input", (e) => { state.rechargeAmount = e.target.value; });
  root.querySelectorAll("[data-rc-preset]").forEach((btn) => {
    btn.addEventListener("click", () => { state.rechargeAmount = btn.dataset.rcPreset; renderApp(); });
  });
  root.querySelectorAll("[data-op-id]").forEach((btn) => {
    btn.addEventListener("click", () => { state.rechargeOp = btn.dataset.opId; renderApp(); });
  });
  root.querySelector("#rc-submit-btn")?.addEventListener("click", async (e) => {
    const isBn = state.lang !== "en";
    const num = (root.querySelector("#rc-number")?.value || "").replace(/\D/g, "");
    const amount = parseInt(root.querySelector("#rc-amount")?.value || "", 10);
    if (num.length < 10) return showToast(isBn ? "সঠিক মোবাইল নম্বর দিন।" : "Enter valid mobile number.", true);
    if (!Number.isInteger(amount) || amount < 20 || amount > 500) return showToast(isBn ? "৳20 থেকে ৳500 এর মধ্যে রিচার্জ করুন।" : "Recharge between ৳20 and ৳500.", true);
    if (amount > Number(state.profile.balance || 0)) return showToast(isBn ? "পর্যাপ্ত ব্যালেন্স নেই।" : "Insufficient balance.", true);
    const ok = await submitWithdrawal(e.currentTarget, state.rechargeOp, num, amount);
    if (ok) {
      state.rcPinDraft = "";
      const opObj = OPERATORS.find((o) => o.id === state.rechargeOp);
      const opLabel = opObj ? (isBn ? opObj.labelBn : opObj.label) : state.rechargeOp.replace("RECHARGE_", "");
      showActionSuccessModal(
        isBn ? "রিচার্জ সফল" : "Recharge Requested",
        isBn ? "আপনার রিচার্জ অর্ডার প্রক্রিয়াধীন রয়েছে।" : "Your recharge order is being processed.",
        `${opLabel} • ${num} • ৳${amount}`
      );
      renderApp();
    }
  });

  // Packages
  root.querySelectorAll("[data-buy-pkg]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const catalog = state.packages.length ? state.packages : DEFAULT_APK_PACKAGES;
      const pkg = catalog.find((p) => p.id === btn.dataset.buyPkg);
      if (!pkg) return;
      const price = Number(pkg.price || 0);
      if (price > Number(state.profile.balance || 0)) {
        showToast("পর্যাপ্ত ব্যালেন্স নেই। রিচার্জ করুন।", true);
        return openSubView("deposit");
      }
      if (!state.packages.length) {
        return showToast("প্যাকেজগুলো অ্যাডমিন প্যানেল থেকে প্রকাশিত হওয়া প্রয়োজন।", true);
      }
      btn.disabled = true;
      try {
        const upId = makeId("upkg");
        const daily = Number(pkg.dailyCollectAmount || (price >= 500 ? Math.floor(price / 20) : 25));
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
        showToast("প্যাকেজ সফলভাবে সক্রিয় হয়েছে!");
        goTab("my_products");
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
        const reward = Number(up.dailyCollectAmount || (up.price >= 500 ? Math.floor(up.price / 20) : 25));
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
    showToast("ইনভাইট কোড কপি হয়েছে!");
  });
  root.querySelector("#copy-ref-link-btn")?.addEventListener("click", () => {
    const code = state.profile.referralCode || "";
    const link = getReferralLink(code);
    navigator.clipboard?.writeText(link).catch(() => {});
    showToast("রেফারেল লিংক কপি হয়েছে!");
  });
  root.querySelector("#share-native-btn")?.addEventListener("click", () => {
    const code = state.profile.referralCode || "";
    const link = getReferralLink(code);
    const text = `nice X money — রেফার কোড: ${code} — ${link}`;
    if (navigator.share) navigator.share({ title: "nice X money", text, url: link }).catch(() => {});
    else { navigator.clipboard?.writeText(text).catch(() => {}); showToast("শেয়ার টেক্সট কপি হয়েছে!"); }
  });
  root.querySelector("#prof-avatar-input")?.addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (file) handleProfilePhotoFile(file);
    e.target.value = "";
  });
  root.querySelector("#prof-edit-btn")?.addEventListener("click", openEditProfileModal);
  root.querySelector("#prof-bank-setup-btn")?.addEventListener("click", showBankSetupModal);
  root.querySelector("#prof-about-btn")?.addEventListener("click", showAboutModal);
  root.querySelector("#prof-telegram-popup-btn")?.addEventListener("click", () => openApkNoticeModal(true));
  root.querySelector("#prof-help-btn")?.addEventListener("click", showHelplineModal);
  root.querySelector("#prof-logout-btn")?.addEventListener("click", () => signOut(auth));
}

async function submitWithdrawal(btn, method, account, amount) {
  btn.disabled = true;
  try {
    const wdId = makeId("wd");
    const isRecharge = String(method || "").startsWith("RECHARGE_");
    const wf = calcWithdrawFee(amount);
    const wdDoc = {
      userId: state.user.uid,
      userName: String(state.profile.name || "User").slice(0, 80),
      method,
      accountNumber: account.slice(0, 20),
      amount,
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    };
    if (!isRecharge) {
      wdDoc.adminNote = `কমিশন ${WITHDRAW_FEE_PERCENT}%: ৳${wf.fee} • পাঠাতে হবে: ৳${wf.net}`;
    }
    const batch = writeBatch(db);
    batch.set(doc(db, "withdrawals", wdId), wdDoc);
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
      title: `${method.replace("RECHARGE_", "")} ${isRecharge ? "Recharge" : "Withdraw"}`,
      description: isRecharge
        ? `To: ${account}`
        : `To: ${account} • চার্জ ${WITHDRAW_FEE_PERCENT}% (৳${wf.fee}) • প্রাপ্য ৳${wf.net}`,
      method,
      referenceId: wdId,
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    const rawProofName = String(state.profile.name || "User").trim() || "User";
    batch.set(doc(db, "payment_proofs", wdId), {
      initial: rawProofName.charAt(0).slice(0, 4) || "U",
      maskedName: maskPayoutName(rawProofName).slice(0, 24),
      method: formatProofMethod(method).slice(0, 40),
      amount: Math.min(1000000, Math.max(1, Math.round(Number(amount || 0)))),
      status: "PENDING",
      paidAt: serverTimestamp()
    });
    await batch.commit();
    return true;
  } catch (err) {
    showToast(err?.message || "রিকোয়েস্ট ব্যর্থ হয়েছে।", true);
    btn.disabled = false;
    return false;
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

  const shell = document.getElementById("landing-view");
  const eyebrow = document.getElementById("hero-eyebrow");
  const heroTitle = document.getElementById("hero-title");
  const heroSub = document.getElementById("hero-subtitle");
  const promoCard = document.getElementById("features");
  const loginFeatures = document.getElementById("auth-login-features");
  const regTrust = document.getElementById("auth-reg-trust");

  let authMode = "login";
  const setMode = (mode) => {
    authMode = mode;
    showErr("");
    shell?.setAttribute("data-auth-mode", mode);
    if (mode === "register") {
      tabReg?.classList.add("active");
      tabLog?.classList.remove("active");
      regForm?.classList.remove("hidden");
      logForm?.classList.add("hidden");
      promoCard?.classList.add("hidden");
      loginFeatures?.classList.add("hidden");
      regTrust?.classList.remove("hidden");
      if (eyebrow) eyebrow.textContent = "আজই যোগ দিন";
      if (heroTitle) heroTitle.textContent = "একটি অ্যাকাউন্ট খুলে শুরু করুন আপনার ইনকামের যাত্রা!";
      if (heroSub) heroSub.textContent = "রিসেল, মাইক্রো জব, জিমেইল সেল, রেফার এবং আরও অনেক সুযোগ — সবকিছু এক জায়গায়।";
      if (heading) heading.textContent = "রেজিস্ট্রেশন করুন";
      if (sub) sub.textContent = "নিচের তথ্যগুলো দিয়ে একটি অ্যাকাউন্ট তৈরি করুন";
      if (switchPrompt) switchPrompt.textContent = "ইতিমধ্যে অ্যাকাউন্ট আছে?";
      if (switchBtn) switchBtn.textContent = "এখনই লগইন করুন →";
    } else {
      tabLog?.classList.add("active");
      tabReg?.classList.remove("active");
      logForm?.classList.remove("hidden");
      regForm?.classList.add("hidden");
      promoCard?.classList.remove("hidden");
      loginFeatures?.classList.remove("hidden");
      regTrust?.classList.add("hidden");
      if (eyebrow) eyebrow.textContent = "আবার স্বাগতম";
      if (heroTitle) heroTitle.textContent = "আপনার অ্যাকাউন্টে লগইন করুন";
      if (heroSub) heroSub.textContent = "আপনার অ্যাকাউন্টে লগইন করে আবার শুরু করুন আপনার ইনকামের যাত্রা।";
      if (heading) heading.textContent = "লগইন করুন";
      if (sub) sub.textContent = "আপনার তথ্য দিয়ে লগইন করুন";
      if (switchPrompt) switchPrompt.textContent = "নতুন এখানে?";
      if (switchBtn) switchBtn.textContent = "এখনই রেজিস্ট্রেশন করুন →";
    }
  };
  setMode("login");

  const savedEmail = localStorage.getItem(REMEMBER_EMAIL_KEY);
  const loginEmailInput = document.getElementById("login-email");
  if (savedEmail && loginEmailInput) loginEmailInput.value = savedEmail;

  // Bind 3-slot multi-account switcher pills (works on both Login & Drawer)
  document.querySelectorAll("[data-acct-slot]").forEach((pill) => {
    const slot = pill.dataset.acctSlot;
    pill.classList.toggle("active", slot === ACCT_SLOT);
    pill.addEventListener("click", () => {
      if (slot === ACCT_SLOT) return;
      const url = new URL(window.location.href);
      if (slot === "1") url.searchParams.delete("acct");
      else url.searchParams.set("acct", slot);
      if (state.user) {
        window.open(url.toString(), "_blank", "noopener");
      } else {
        window.location.href = url.toString();
      }
    });
  });

  tabReg?.addEventListener("click", () => setMode("register"));
  tabLog?.addEventListener("click", () => setMode("login"));
  switchBtn?.addEventListener("click", () => setMode(authMode === "register" ? "login" : "register"));

  document.getElementById("landing-lang-btn")?.addEventListener("click", toggleLanguage);
  document.getElementById("footer-go-login")?.addEventListener("click", () => {
    setMode("login"); document.getElementById("auth-card")?.scrollIntoView({ behavior: "smooth" });
  });
  document.getElementById("footer-go-register")?.addEventListener("click", () => {
    setMode("register"); document.getElementById("auth-card")?.scrollIntoView({ behavior: "smooth" });
  });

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
      await authReadyPromise;
      const cred = await createUserWithEmailAndPassword(auth, email, pass);
      await updateProfile(cred.user, { displayName: name }).catch(() => {});
      await ensureUserProfile(cred.user, { name, phone, referralCode: refCode });
      showToast("অ্যাকাউন্ট তৈরি সফল! ৳10 ওয়েলকাম বোনাস যোগ হয়েছে।");
    } catch (err) {
      showErr(mapAuthError(err));
    } finally {
      btn.disabled = false;
      btn.innerHTML = `<span>রেজিস্ট্রেশন করুন</span><span aria-hidden="true" class="nx-btn-arrow">→</span>`;
    }
  });

  // Login Submit
  logForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    showErr("");
    const email = document.getElementById("login-email").value.trim();
    const pass = document.getElementById("login-password").value;
    const remember = document.getElementById("login-remember")?.checked ?? true;
    if (!email || !pass) return showErr("ইমেইল ও পাসওয়ার্ড লিখুন।");
    const btn = document.getElementById("login-submit-btn");
    btn.disabled = true;
    btn.textContent = "প্রবেশ করছে...";
    try {
      await authReadyPromise;
      await signInWithEmailAndPassword(auth, email, pass);
      if (remember) localStorage.setItem(REMEMBER_EMAIL_KEY, email);
      else localStorage.removeItem(REMEMBER_EMAIL_KEY);
    } catch (err) {
      showErr(mapAuthError(err));
    } finally {
      btn.disabled = false;
      btn.innerHTML = `<span>লগইন করুন</span><span aria-hidden="true" class="nx-btn-arrow">→</span>`;
    }
  });

  // App Shell global buttons (New Pastel Dashboard Topbar + Slide Drawer + Floating FAB + Bottom Nav)
  const closeAppDrawer = () => {
    document.getElementById("app-drawer-backdrop")?.classList.add("hidden");
    document.getElementById("app-drawer-panel")?.classList.add("hidden");
  };
  const openAppDrawer = () => {
    document.getElementById("app-drawer-backdrop")?.classList.remove("hidden");
    document.getElementById("app-drawer-panel")?.classList.remove("hidden");
  };
  document.getElementById("open-app-drawer-btn")?.addEventListener("click", openAppDrawer);
  document.getElementById("close-app-drawer-btn")?.addEventListener("click", closeAppDrawer);
  document.getElementById("app-drawer-backdrop")?.addEventListener("click", closeAppDrawer);
  document.querySelectorAll("[data-drawer-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      closeAppDrawer();
      goTab(btn.dataset.drawerTab);
    });
  });
  document.querySelectorAll("[data-drawer-sub]").forEach((btn) => {
    btn.addEventListener("click", () => {
      closeAppDrawer();
      openSubView(btn.dataset.drawerSub);
    });
  });
  document.getElementById("drawer-post-job-btn")?.addEventListener("click", () => {
    closeAppDrawer();
    openJobPostPage("list");
  });
  document.getElementById("drawer-inbox-btn")?.addEventListener("click", () => {
    closeAppDrawer();
    showInboxModal();
  });
  document.getElementById("drawer-helpline-btn")?.addEventListener("click", () => {
    closeAppDrawer();
    showHelplineModal();
  });
  document.getElementById("drawer-admin-btn")?.addEventListener("click", () => {
    closeAppDrawer();
    if (state.isAdmin) openSubView("admin");
  });
  document.getElementById("drawer-logout-btn")?.addEventListener("click", () => {
    closeAppDrawer();
    signOut(auth);
  });
  document.querySelectorAll("[data-app-go-home]").forEach((btn) => {
    btn.addEventListener("click", () => goTab("home"));
  });
  document.getElementById("top-profile-btn")?.addEventListener("click", () => goTab("profile"));
  document.getElementById("top-admin-btn")?.addEventListener("click", () => {
    if (state.isAdmin) openSubView("admin");
  });
  document.getElementById("top-helpline-btn")?.addEventListener("click", showHelplineModal);
  document.getElementById("top-inbox-btn")?.addEventListener("click", showInboxModal);
  document.getElementById("top-lang-btn")?.addEventListener("click", toggleLanguage);
  document.getElementById("fab-checkin-btn")?.addEventListener("click", showCheckInModal);
  document.querySelectorAll(".bottom-nav .nav-item").forEach((btn) => {
    btn.addEventListener("click", () => goTab(btn.dataset.tab));
  });
  updateApkChromeLabels();
}

// ---------- Boot & Splash Loader ----------
const splashStartedAt = Date.now();
const SPLASH_MIN_MS = 1150;
let splashHidden = false;
function hideAppSplash(forceImmediate = false) {
  if (splashHidden) return;
  const el = document.getElementById("app-splash");
  if (!el) { splashHidden = true; return; }
  const runHide = () => {
    if (splashHidden) return;
    splashHidden = true;
    el.classList.add("fade-out");
    setTimeout(() => { el.style.display = "none"; }, 450);
  };
  const elapsed = Date.now() - splashStartedAt;
  const wait = forceImmediate ? 0 : Math.max(0, SPLASH_MIN_MS - elapsed);
  setTimeout(runHide, wait);
}
setTimeout(() => hideAppSplash(true), 3200);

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
    if (state.user && state.user.uid !== user.uid) {
      clearSubscriptions();
      resetUserScopedState();
      state.isAdmin = false;
    }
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
    hideAppSplash();
    const popupDelay = Math.max(450, SPLASH_MIN_MS - (Date.now() - splashStartedAt) + 450);
    setTimeout(showTelegramPopupOnce, popupDelay);
  } else {
    clearSubscriptions();
    resetUserScopedState();
    state.isAdmin = false;
    state.user = null;
    state.profile = null;
    state.telegramShown = false;
    applyWebPublicUi();
    appView?.classList.add("hidden");
    landing?.classList.remove("hidden");
    document.body.classList.remove("app-mode");
    hideAppSplash();
  }
});

// ---------- Strict Ad Return Check (early exit = no reward) ----------
document.addEventListener("visibilitychange", () => {
  if (document.visibilityState === "hidden") {
    if (state.adTimer.opened && !state.adTimer.ready) {
      state.adTimer.sawHidden = true;
    }
  } else if (document.visibilityState === "visible") {
    checkAdWatchReturn();
  }
});
window.addEventListener("focus", checkAdWatchReturn);

// ---------- Disable Pinch / Double-Tap / Gesture / Ctrl+Wheel Zoom ----------
["gesturestart", "gesturechange", "gestureend"].forEach((evt) => {
  document.addEventListener(evt, (e) => e.preventDefault(), { passive: false });
});
document.addEventListener("touchmove", (e) => {
  if (e.touches && e.touches.length > 1) {
    e.preventDefault();
  }
}, { passive: false });
document.addEventListener("wheel", (e) => {
  if (e.ctrlKey || e.metaKey) {
    e.preventDefault();
  }
}, { passive: false });
let _lastTouchEndMs = 0;
document.addEventListener("touchend", (e) => {
  const now = Date.now();
  const isInteractive = e.target && e.target.closest && e.target.closest("button, a, input, textarea, select, label");
  if (!isInteractive && now - _lastTouchEndMs <= 300) {
    e.preventDefault();
  }
  _lastTouchEndMs = now;
}, { passive: false });

// ---------- Fast Button Tactile & Spin Feedback ----------
document.addEventListener("click", (e) => {
  const btn = e.target && e.target.closest ? e.target.closest("button") : null;
  if (!btn || btn.disabled) return;
  btn.classList.add("nx-btn-clicking");
  setTimeout(() => btn.classList.remove("nx-btn-clicking"), 130);
  if (btn.matches("[data-refresh-balance], [data-nx-refresh], #captcha-refresh-btn, .nx-refresh-btn, .nx-pj-ico-btn.analytics, .nx-pj-post-btn")) {
    btn.classList.remove("nx-btn-spin-once");
    void btn.offsetWidth;
    btn.classList.add("nx-btn-spin-once");
    setTimeout(() => btn.classList.remove("nx-btn-spin-once"), 560);
  }
}, { passive: true });


