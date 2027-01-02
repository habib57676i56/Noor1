const { test, before, after, beforeEach } = require("node:test");
const { readFileSync } = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const serverTimestamp = () => new Date();

const PROJECT_ID = "gen-lang-client-0317365617";
const DATABASE_ID = "ai-studio-android-remixrem-d70656a4-b6c8-4c3a-83b9-1874a64ccc31";
const OWNER_EMAIL = "mustafa20090520@gmail.com";

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: "127.0.0.1",
      port: 8085,
      rules: readFileSync("firestore.rules", "utf8"),
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

function dbFor(context) {
  return context.firestore(DATABASE_ID);
}

test("unauthenticated users can read public app_config/global lock state but cannot read or write any protected collection", async () => {
  const unauth = dbFor(testEnv.unauthenticatedContext());
  await assertSucceeds(unauth.collection("app_config").doc("global").get());
  await assertFails(unauth.collection("app_config").doc("secret_other").get());
  await assertFails(unauth.collection("app_config").get());
  await assertFails(unauth.collection("users").doc("u1").get());
  await assertFails(unauth.collection("cms_content").doc("c1").get());
  await assertFails(unauth.collection("announcements").doc("a1").get());
  await assertFails(
    unauth.collection("support_tickets").doc("t1").set({
      userId: "u1",
      ticketType: "SUPPORT",
      subject: "Help",
      message: "Cannot sign in",
      status: "OPEN",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("regular user can create own profile as USER, cannot escalate role, and cannot list all users", async () => {
  const userCtx = testEnv.authenticatedContext("user-1", {
    email: "muslim@example.com",
    email_verified: true,
  });
  const db = dbFor(userCtx);

  await assertSucceeds(
    db.collection("users").doc("user-1").set({
      uid: "user-1",
      email: "muslim@example.com",
      displayName: "Ahmad",
      role: "USER",
      status: "ACTIVE",
      verified: false,
      preferredLanguage: "ar",
      cityName: "Makkah",
      adhkarCompleted: 0,
      quranVersesRead: 0,
      audioPlays: 0,
      tasbihCount: 0,
      lastActiveAt: serverTimestamp(),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Cannot create profile with SUPER_ADMIN role
  await assertFails(
    db.collection("users").doc("user-2").set({
      uid: "user-2",
      email: "attacker@example.com",
      displayName: "Attacker",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      verified: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // User can update own displayName & counters
  await assertSucceeds(
    db.collection("users").doc("user-1").update({
      displayName: "Ahmad Al-Mansoor",
      adhkarCompleted: 12,
      updatedAt: serverTimestamp(),
    })
  );

  // User CANNOT self-promote role or self-verify
  await assertFails(
    db.collection("users").doc("user-1").update({
      role: "ADMIN",
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    db.collection("users").doc("user-1").update({
      verified: true,
      updatedAt: serverTimestamp(),
    })
  );

  // User CANNOT list all users (PII protection)
  await assertFails(db.collection("users").get());
});

test("bootstrapped verified owner can manage admins, users, app_config, and cannot be locked out", async () => {
  const ownerCtx = testEnv.authenticatedContext("owner-uid", {
    email: OWNER_EMAIL,
    email_verified: true,
  });
  const ownerDb = dbFor(ownerCtx);

  await assertSucceeds(
    ownerDb.collection("users").doc("owner-uid").set({
      uid: "owner-uid",
      email: OWNER_EMAIL,
      displayName: "Osama",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      verified: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Owner grants CONTENT_MODERATOR role to another user
  await assertSucceeds(
    ownerDb.collection("admins").doc("mod-uid").set({
      uid: "mod-uid",
      email: "mod@example.com",
      role: "CONTENT_MODERATOR",
      permissions: ["CMS_EDIT", "CMS_PUBLISH"],
      active: true,
      grantedBy: "owner-uid",
      updatedAt: serverTimestamp(),
    })
  );

  // Owner writes global live app_config including maintenanceMode, forceUpdate & studio design fields
  await assertSucceeds(
    ownerDb.collection("app_config").doc("global").set({
      appNameAr: "نور",
      appNameEn: "NOOR",
      themePreset: "emerald_gold",
      defaultLanguage: "ar",
      maintenanceMode: true,
      minSupportedVersion: "99.0.0",
      forceUpdateEnabled: true,
      launcherIconPreset: "classic_emerald",
      uiShapeStyle: "liquid_glass",
      icon3dShapeStyle: "emerald_gold_pack_3d",
      adminThemePreset: "celestial_glass",
      adminCardStyle: "glass_pill",
      founderName: "Osama",
      supportEmail: "habiybullohy@gmail.com",
      supportWhatsApp: "+963 984 215 420",
      supportTelegram: "+963 984 215 420",
      updatedBy: "owner-uid",
      updatedAt: serverTimestamp(),
    })
  );

  // Unauthenticated devices can get app_config/global (for maintenance/app lock before sign-in),
  // but cannot list app_config or read arbitrary docs or write anything
  const guestDb = dbFor(testEnv.unauthenticatedContext());
  await assertSucceeds(guestDb.collection("app_config").doc("global").get());
  await assertFails(guestDb.collection("app_config").get());
  await assertFails(
    guestDb.collection("app_config").doc("global").update({
      maintenanceMode: false,
      updatedAt: serverTimestamp(),
    })
  );

  // Owner CANNOT delete own account (lockout protection)
  await assertFails(ownerDb.collection("users").doc("owner-uid").delete());

  // Regular user can read app_config/global, CANNOT list app_config or modify global config
  const userDb = dbFor(
    testEnv.authenticatedContext("user-1", { email: "u@example.com", email_verified: true })
  );
  await assertSucceeds(userDb.collection("app_config").doc("global").get());
  await assertFails(userDb.collection("app_config").get());
  await assertFails(
    userDb.collection("app_config").doc("global").update({
      maintenanceMode: true,
      updatedBy: "user-1",
      updatedAt: serverTimestamp(),
    })
  );
});

test("CMS content workflow enforces admin write and published-only reads for regular users", async () => {
  const ownerDb = dbFor(
    testEnv.authenticatedContext("owner-uid", { email: OWNER_EMAIL, email_verified: true })
  );
  const userDb = dbFor(
    testEnv.authenticatedContext("user-1", { email: "u@example.com", email_verified: true })
  );

  await assertSucceeds(
    ownerDb.collection("cms_content").doc("dhikr_draft_1").set({
      category: "morning_adhkar",
      titleAr: "مسودة ذكر",
      bodyAr: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
      sourceAr: "صحيح مسلم",
      repetitionCount: 100,
      status: "DRAFT",
      version: 1,
      updatedBy: "owner-uid",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    ownerDb.collection("cms_content").doc("dhikr_pub_1").set({
      category: "morning_adhkar",
      titleAr: "سيد الاستغفار",
      bodyAr: "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ",
      sourceAr: "صحيح البخاري (٦٣٠٦)",
      repetitionCount: 1,
      status: "PUBLISHED",
      version: 1,
      updatedBy: "owner-uid",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(userDb.collection("cms_content").doc("dhikr_pub_1").get());
  await assertSucceeds(
    userDb.collection("cms_content").where("status", "==", "PUBLISHED").get()
  );

  // Regular user CANNOT read DRAFT item or write CMS content
  await assertFails(userDb.collection("cms_content").doc("dhikr_draft_1").get());
  await assertFails(
    userDb.collection("cms_content").doc("hack_1").set({
      category: "morning_adhkar",
      titleAr: "Hack",
      bodyAr: "Fake",
      sourceAr: "None",
      status: "PUBLISHED",
      version: 1,
      updatedBy: "user-1",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Immutable revision creation works for admin, delete denied
  await assertSucceeds(
    ownerDb.collection("cms_revisions").doc("rev_1").set({
      contentId: "dhikr_pub_1",
      version: 1,
      status: "PUBLISHED",
      bodyAr: "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ",
      editorUid: "owner-uid",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(ownerDb.collection("cms_revisions").doc("rev_1").delete());
});

test("support tickets are user-scoped on create/read and admin-managed on update; audit logs immutable", async () => {
  const user1Db = dbFor(
    testEnv.authenticatedContext("user-1", { email: "u1@example.com", email_verified: true })
  );
  const user2Db = dbFor(
    testEnv.authenticatedContext("user-2", { email: "u2@example.com", email_verified: true })
  );
  const ownerDb = dbFor(
    testEnv.authenticatedContext("owner-uid", { email: OWNER_EMAIL, email_verified: true })
  );

  await assertSucceeds(
    user1Db.collection("support_tickets").doc("t_100").set({
      userId: "user-1",
      userEmail: "u1@example.com",
      userName: "Ahmad",
      ticketType: "FEATURE",
      subject: "Widget support",
      message: "Please add prayer times widget.",
      status: "OPEN",
      adminReply: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(user1Db.collection("support_tickets").doc("t_100").get());
  await assertFails(user2Db.collection("support_tickets").doc("t_100").get());

  await assertSucceeds(
    ownerDb.collection("support_tickets").doc("t_100").update({
      status: "RESOLVED",
      adminReply: "Thank you for the suggestion! Added to our roadmap.",
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    ownerDb.collection("audit_logs").doc("log_1").set({
      actorUid: "owner-uid",
      actorEmail: OWNER_EMAIL,
      action: "RESOLVE_TICKET",
      category: "SYSTEM",
      severity: "INFO",
      details: "Resolved t_100",
      createdAt: serverTimestamp(),
    })
  );
  // Regular user CANNOT forge audit_logs entries
  await assertFails(
    user1Db.collection("audit_logs").doc("log_user_fake").set({
      actorUid: "user-1",
      actorEmail: "u1@example.com",
      action: "FAKE_ADMIN_ACTION",
      category: "SECURITY",
      severity: "INFO",
      details: "Spoofed log",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(ownerDb.collection("audit_logs").doc("log_1").delete());
  await assertFails(
    ownerDb.collection("audit_logs").doc("log_1").update({
      details: "Tampered",
    })
  );
});

test("ad_cards are Super Admin exclusive for CRUD, enforce allowed placements & HTTPS, and allow safe telemetry", async () => {
  const ownerDb = dbFor(
    testEnv.authenticatedContext("owner-uid", { email: OWNER_EMAIL, email_verified: true })
  );
  const adminDb = dbFor(
    testEnv.authenticatedContext("admin-1", { email: "admin1@example.com", email_verified: true })
  );
  const userDb = dbFor(
    testEnv.authenticatedContext("user-1", { email: "u1@example.com", email_verified: true })
  );
  const unauthDb = dbFor(testEnv.unauthenticatedContext());

  // Seed ordinary ADMIN role
  await assertSucceeds(
    ownerDb.collection("admins").doc("admin-1").set({
      uid: "admin-1",
      email: "admin1@example.com",
      role: "ADMIN",
      permissions: ["CMS_EDIT"],
      active: true,
      grantedBy: "owner-uid",
      updatedAt: serverTimestamp(),
    })
  );

  // Super Admin creates valid HOME ad card
  await assertSucceeds(
    ownerDb.collection("ad_cards").doc("ad_ramadan_1").set({
      titleAr: "دورة تجويد مجانية",
      titleEn: "Free Tajweed Course",
      descriptionAr: "انضم إلى حلقات نور التعليمية",
      descriptionEn: "Join NOOR learning circles",
      imageUrl: "https://example.com/banner.png",
      destinationUrl: "https://noor.example.com/tajweed",
      placement: "HOME",
      enabled: true,
      startAtMillis: 0,
      endAtMillis: 0,
      displayOrder: 1,
      impressionsCount: 0,
      clicksCount: 0,
      createdBy: "owner-uid",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Forbidden placement (QURAN_READER) MUST be rejected even for Super Admin
  await assertFails(
    ownerDb.collection("ad_cards").doc("ad_bad_place").set({
      titleAr: "إعلان ممنوع",
      placement: "QURAN_READER",
      enabled: true,
      displayOrder: 1,
      createdBy: "owner-uid",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Unsafe javascript: or http:// destinationUrl MUST be rejected
  await assertFails(
    ownerDb.collection("ad_cards").doc("ad_bad_url").set({
      titleAr: "رابط غير آمن",
      destinationUrl: "javascript:alert(1)",
      placement: "HOME",
      enabled: true,
      displayOrder: 1,
      createdBy: "owner-uid",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Ordinary ADMIN CANNOT create or delete ad cards (Super Admin exclusive)
  await assertFails(
    adminDb.collection("ad_cards").doc("ad_by_admin").set({
      titleAr: "محاولة مشرف عادي",
      placement: "HOME",
      enabled: true,
      displayOrder: 2,
      createdBy: "admin-1",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(adminDb.collection("ad_cards").doc("ad_ramadan_1").delete());

  // Unauthenticated cannot read ad cards
  await assertFails(unauthDb.collection("ad_cards").doc("ad_ramadan_1").get());

  // Regular authenticated user can read enabled ad card & increment impression/click by 1
  await assertSucceeds(userDb.collection("ad_cards").doc("ad_ramadan_1").get());
  await assertSucceeds(
    userDb.collection("ad_cards").where("enabled", "==", true).get()
  );
  await assertSucceeds(
    userDb.collection("ad_cards").doc("ad_ramadan_1").update({
      impressionsCount: 1,
      updatedAt: serverTimestamp(),
    })
  );

  // Regular user CANNOT tamper with ad card title or destinationUrl
  await assertFails(
    userDb.collection("ad_cards").doc("ad_ramadan_1").update({
      titleAr: "Tampered",
      updatedAt: serverTimestamp(),
    })
  );
});

test("admin_messages enforce direct-message privacy, admin-only creation, and user read-receipt updates", async () => {
  const ownerDb = dbFor(
    testEnv.authenticatedContext("owner-uid", { email: OWNER_EMAIL, email_verified: true })
  );
  const user1Db = dbFor(
    testEnv.authenticatedContext("user-1", { email: "u1@example.com", email_verified: true })
  );
  const user2Db = dbFor(
    testEnv.authenticatedContext("user-2", { email: "u2@example.com", email_verified: true })
  );

  // Admin sends broadcast message to ALL
  await assertSucceeds(
    ownerDb.collection("admin_messages").doc("msg_all_1").set({
      targetType: "ALL",
      targetGroup: "ALL",
      targetUserUid: "",
      targetUserEmail: "",
      titleAr: "تحديث مصحف المدينة",
      titleEn: "Madinah Mushaf Update",
      bodyAr: "تمت إضافة صفحات مصحف المدينة الكاملة.",
      bodyEn: "Full 604 Madinah Mushaf pages added.",
      messageType: "FEATURE_UPDATE",
      priority: "HIGH",
      imageUrl: "",
      scheduledAtMillis: 0,
      active: true,
      readByUids: [],
      createdBy: "owner-uid",
      createdByEmail: OWNER_EMAIL,
      createdAt: serverTimestamp(),
    })
  );

  // Admin sends DIRECT message to user-1 only
  await assertSucceeds(
    ownerDb.collection("admin_messages").doc("msg_direct_u1").set({
      targetType: "USER",
      targetGroup: "",
      targetUserUid: "user-1",
      targetUserEmail: "u1@example.com",
      titleAr: "رسالة خاصة",
      titleEn: "Private Notice",
      bodyAr: "مرحباً بك في نور",
      bodyEn: "Welcome to NOOR",
      messageType: "DIRECT",
      priority: "NORMAL",
      imageUrl: "",
      scheduledAtMillis: 0,
      active: true,
      readByUids: [],
      createdBy: "owner-uid",
      createdByEmail: OWNER_EMAIL,
      createdAt: serverTimestamp(),
    })
  );

  // user-1 can read both active broadcast and own active direct message
  await assertSucceeds(user1Db.collection("admin_messages").doc("msg_all_1").get());
  await assertSucceeds(user1Db.collection("admin_messages").doc("msg_direct_u1").get());
  await assertSucceeds(
    user1Db.collection("admin_messages")
      .where("active", "==", true)
      .where("targetUserUid", "==", "user-1")
      .get()
  );
  // Unfiltered query without active == true must fail because inactive drafts could match
  await assertFails(
    user1Db.collection("admin_messages").where("targetUserUid", "==", "user-1").get()
  );

  // Admin draft (active: false) is hidden from users
  await assertSucceeds(
    ownerDb.collection("admin_messages").doc("msg_draft_u1").set({
      targetType: "USER",
      targetGroup: "",
      targetUserUid: "user-1",
      targetUserEmail: "u1@example.com",
      titleAr: "مسودة خاصة",
      titleEn: "Draft",
      bodyAr: "مسودة غير منشورة",
      bodyEn: "Draft",
      messageType: "DIRECT",
      priority: "NORMAL",
      imageUrl: "",
      scheduledAtMillis: 0,
      active: false,
      readByUids: [],
      createdBy: "owner-uid",
      createdByEmail: OWNER_EMAIL,
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(user1Db.collection("admin_messages").doc("msg_draft_u1").get());

  // user-2 can read broadcast, CANNOT read user-1's direct message
  await assertSucceeds(user2Db.collection("admin_messages").doc("msg_all_1").get());
  await assertFails(user2Db.collection("admin_messages").doc("msg_direct_u1").get());

  // user-1 can mark own message read (only readByUids)
  await assertSucceeds(
    user1Db.collection("admin_messages").doc("msg_direct_u1").update({
      readByUids: ["user-1"],
    })
  );

  // user-1 CANNOT modify message body or create admin messages
  await assertFails(
    user1Db.collection("admin_messages").doc("msg_direct_u1").update({
      bodyAr: "Tampered",
    })
  );
  await assertFails(
    user1Db.collection("admin_messages").doc("msg_fake").set({
      targetType: "ALL",
      titleAr: "Fake",
      bodyAr: "Fake",
      messageType: "SYSTEM",
      priority: "URGENT",
      active: true,
      readByUids: [],
      createdBy: "user-1",
      createdAt: serverTimestamp(),
    })
  );
});

test("1M-user sharded analytics_daily accepts valid shard keys, rejects invalid keys, and restricts reads to admins", async () => {
  const ownerDb = dbFor(
    testEnv.authenticatedContext("owner-uid", { email: OWNER_EMAIL, email_verified: true })
  );
  const userDb = dbFor(
    testEnv.authenticatedContext("user-1", { email: "u1@example.com", email_verified: true })
  );

  // Authenticated user can write batched delta to a distributed shard (yyyy-MM-dd_s07)
  await assertSucceeds(
    userDb.collection("analytics_daily").doc("2026-11-29_s07").set({
      dateKey: "2026-11-29_s07",
      activeUsers: 1,
      quranVersesRead: 12,
      adhkarCompleted: 3,
      updatedAt: serverTimestamp(),
    })
  );

  // Invalid shard key format must be rejected
  await assertFails(
    userDb.collection("analytics_daily").doc("2026-11-29_bad").set({
      dateKey: "2026-11-29_bad",
      activeUsers: 1,
      updatedAt: serverTimestamp(),
    })
  );

  // Regular user cannot read analytics_daily; Owner/Admin can query sharded analytics
  await assertFails(userDb.collection("analytics_daily").doc("2026-11-29_s07").get());
  await assertSucceeds(ownerDb.collection("analytics_daily").doc("2026-11-29_s07").get());
});

test("1M-user sampled ad_cards telemetry permits +20 sampled impression increment and rejects oversized spikes", async () => {
  const ownerDb = dbFor(
    testEnv.authenticatedContext("owner-uid", { email: OWNER_EMAIL, email_verified: true })
  );
  const userDb = dbFor(
    testEnv.authenticatedContext("user-1", { email: "u1@example.com", email_verified: true })
  );

  await assertSucceeds(
    ownerDb.collection("ad_cards").doc("ad_scale_1").set({
      titleAr: "إعلان نور",
      placement: "HOME",
      enabled: true,
      displayOrder: 1,
      impressionsCount: 0,
      clicksCount: 0,
      createdBy: "owner-uid",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // 1-in-20 sampled increment (+20) succeeds
  await assertSucceeds(
    userDb.collection("ad_cards").doc("ad_scale_1").update({
      impressionsCount: 20,
      updatedAt: serverTimestamp(),
    })
  );

  // Oversized increment (+50 -> 70) must be rejected
  await assertFails(
    userDb.collection("ad_cards").doc("ad_scale_1").update({
      impressionsCount: 70,
      updatedAt: serverTimestamp(),
    })
  );
});

test("competitions are admin-managed and competition_entries enforce phone+email registration, winner ranks/rewards, and Super Admin award review", async () => {
  const ownerDb = dbFor(
    testEnv.authenticatedContext("owner-uid", { email: OWNER_EMAIL, email_verified: true })
  );
  const user1Db = dbFor(
    testEnv.authenticatedContext("user-1", { email: "u1@example.com", email_verified: true })
  );
  const user2Db = dbFor(
    testEnv.authenticatedContext("user-2", { email: "u2@example.com", email_verified: true })
  );
  const unauthDb = dbFor(testEnv.unauthenticatedContext());

  // Super Admin publishes an official competition with winner ranks & custom rewards
  await assertSucceeds(
    ownerDb.collection("competitions").doc("comp_ramadan_2026").set({
      titleAr: "مسابقة نور الكبرى في القرآن والحديث",
      titleEn: "NOOR Grand Quran & Hadith Championship",
      subtitleAr: "أسئلة علمية دقيقة ونظام نجاح ورسوب صارم",
      subtitleEn: "Rigorous scholarly questions with Pass/Fail grading",
      prizeAr: "جوائز قيّمة للمراكز الثلاثة الأولى",
      prizeEn: "Valuable awards for Top 3 winners",
      category: "MIXED_SCHOLARS",
      difficulty: "SCHOLAR",
      questionCount: 12,
      passThreshold: 80,
      secondsPerQuestion: 20,
      maxHearts: 2,
      winnersCount: 3,
      rankRewards: [
        "مكافأة المركز الأول 100$ + شهادة شرف",
        "مكافأة المركز الثاني 50$ + وسام التميز",
        "مكافأة المركز الثالث 25$ + شهادة تقدير"
      ],
      active: true,
      createdBy: "owner-uid",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Regular user CANNOT create or delete competitions
  await assertFails(
    user1Db.collection("competitions").doc("comp_fake").set({
      titleAr: "مسابقة مزيفة",
      category: "QURAN",
      difficulty: "HARD",
      questionCount: 10,
      passThreshold: 75,
      secondsPerQuestion: 20,
      maxHearts: 3,
      winnersCount: 3,
      rankRewards: [],
      active: true,
      createdBy: "user-1",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(user1Db.collection("competitions").doc("comp_ramadan_2026").delete());

  // Unauthenticated cannot read competitions or entries
  await assertFails(unauthDb.collection("competitions").doc("comp_ramadan_2026").get());

  // Entry WITHOUT phoneNumber MUST be rejected
  await assertFails(
    user1Db.collection("competition_entries").doc("entry_no_phone").set({
      userId: "user-1",
      contestantName: "أحمد عبد الله",
      contestantEmail: "u1@example.com",
      city: "مكة المكرمة",
      competitionId: "comp_ramadan_2026",
      competitionTitleAr: "مسابقة نور الكبرى",
      category: "MIXED_SCHOLARS",
      difficulty: "SCHOLAR",
      scorePercent: 92,
      correctCount: 11,
      totalQuestions: 12,
      passThreshold: 80,
      resultStatus: "PASSED",
      gradeLabelAr: "ممتاز",
      durationSeconds: 145,
      pointsEarned: 1380,
      adminAwardStatus: "PENDING",
      adminNote: "",
      submittedAt: serverTimestamp(),
    })
  );

  // Authenticated user submits valid PASSED entry with phoneNumber + contestantEmail
  await assertSucceeds(user1Db.collection("competitions").doc("comp_ramadan_2026").get());
  await assertSucceeds(
    user1Db.collection("competition_entries").doc("entry_u1_1").set({
      userId: "user-1",
      contestantName: "أحمد عبد الله",
      contestantEmail: "u1@example.com",
      phoneNumber: "+963984215420",
      city: "مكة المكرمة",
      competitionId: "comp_ramadan_2026",
      competitionTitleAr: "مسابقة نور الكبرى في القرآن والحديث",
      category: "MIXED_SCHOLARS",
      difficulty: "SCHOLAR",
      scorePercent: 92,
      correctCount: 11,
      totalQuestions: 12,
      passThreshold: 80,
      resultStatus: "PASSED",
      gradeLabelAr: "ممتاز",
      durationSeconds: 145,
      pointsEarned: 1380,
      adminAwardStatus: "PENDING",
      awardRank: 0,
      awardRewardText: "",
      adminNote: "",
      submittedAt: serverTimestamp(),
    })
  );

  // User CANNOT self-approve as WINNER or self-assign awardRank on create
  await assertFails(
    user1Db.collection("competition_entries").doc("entry_cheat").set({
      userId: "user-1",
      contestantName: "أحمد",
      contestantEmail: "u1@example.com",
      phoneNumber: "+963984215420",
      city: "المدينة",
      competitionId: "comp_ramadan_2026",
      competitionTitleAr: "مسابقة نور الكبرى",
      category: "QURAN",
      difficulty: "HARD",
      scorePercent: 100,
      correctCount: 12,
      totalQuestions: 12,
      passThreshold: 80,
      resultStatus: "PASSED",
      gradeLabelAr: "ممتاز مع مرتبة الشرف",
      durationSeconds: 90,
      pointsEarned: 1500,
      adminAwardStatus: "WINNER",
      awardRank: 1,
      awardRewardText: "100$",
      adminNote: "",
      submittedAt: serverTimestamp(),
    })
  );

  // User CANNOT forge another user's entry or modify their own score after submission
  await assertFails(
    user2Db.collection("competition_entries").doc("entry_forged").set({
      userId: "user-1",
      contestantName: "محتال",
      contestantEmail: "u2@example.com",
      phoneNumber: "+966500000000",
      competitionId: "comp_ramadan_2026",
      competitionTitleAr: "مسابقة",
      category: "QURAN",
      difficulty: "HARD",
      scorePercent: 100,
      correctCount: 10,
      totalQuestions: 10,
      passThreshold: 80,
      resultStatus: "PASSED",
      gradeLabelAr: "ممتاز",
      durationSeconds: 60,
      pointsEarned: 1000,
      adminAwardStatus: "PENDING",
      awardRank: 0,
      awardRewardText: "",
      adminNote: "",
      submittedAt: serverTimestamp(),
    })
  );
  await assertFails(
    user1Db.collection("competition_entries").doc("entry_u1_1").update({
      adminAwardStatus: "WINNER",
      awardRank: 1,
      awardRewardText: "Self-awarded",
      adminNote: "Self-approved",
      reviewedAt: serverTimestamp(),
    })
  );

  // Competition entries are strictly owner-private; public honor roll uses PII-free competition_leaderboard synced atomically
  await assertSucceeds(user1Db.collection("competition_entries").doc("entry_u1_1").get());
  await assertSucceeds(user1Db.collection("competition_entries").where("userId", "==", "user-1").get());
  await assertFails(user2Db.collection("competition_entries").doc("entry_u1_1").get());
  await assertFails(user2Db.collection("competition_entries").get());
  await assertFails(unauthDb.collection("competition_entries").doc("entry_u1_1").get());

  // Forging a standalone competition_leaderboard doc without an atomic PASSED entry MUST fail
  await assertFails(
    user2Db.collection("competition_leaderboard").doc("fake_lb_1").set({
      competitionId: "comp_ramadan_2026",
      competitionTitleAr: "مسابقة نور الكبرى في القرآن والحديث",
      category: "MIXED_SCHOLARS",
      difficulty: "SCHOLAR",
      contestantName: "متسابق وهمي",
      city: "مكة",
      scorePercent: 100,
      pointsEarned: 9999,
      durationSeconds: 10,
      gradeLabelAr: "ممتاز",
      resultStatus: "PASSED",
      adminAwardStatus: "PENDING",
      awardRank: 0,
      awardRewardText: "",
      submittedAt: serverTimestamp(),
    })
  );

  // Atomic WriteBatch submitting PASSED competition_entries + PII-free competition_leaderboard succeeds
  const batchU2 = user2Db.batch();
  const entryU2Ref = user2Db.collection("competition_entries").doc("entry_u2_batch");
  const lbU2Ref = user2Db.collection("competition_leaderboard").doc("entry_u2_batch");
  batchU2.set(entryU2Ref, {
    userId: "user-2",
    contestantName: "فاطمة الزهراء",
    contestantEmail: "u2@example.com",
    phoneNumber: "+966501112233",
    city: "المدينة المنورة",
    competitionId: "comp_ramadan_2026",
    competitionTitleAr: "مسابقة نور الكبرى في القرآن والحديث",
    category: "MIXED_SCHOLARS",
    difficulty: "SCHOLAR",
    scorePercent: 95,
    correctCount: 11,
    totalQuestions: 12,
    passThreshold: 80,
    resultStatus: "PASSED",
    gradeLabelAr: "ممتاز",
    durationSeconds: 120,
    pointsEarned: 1450,
    adminAwardStatus: "PENDING",
    awardRank: 0,
    awardRewardText: "",
    adminNote: "",
    submittedAt: serverTimestamp(),
  });
  batchU2.set(lbU2Ref, {
    competitionId: "comp_ramadan_2026",
    competitionTitleAr: "مسابقة نور الكبرى في القرآن والحديث",
    category: "MIXED_SCHOLARS",
    difficulty: "SCHOLAR",
    contestantName: "فاطمة الزهراء",
    city: "المدينة المنورة",
    scorePercent: 95,
    pointsEarned: 1450,
    durationSeconds: 120,
    gradeLabelAr: "ممتاز",
    resultStatus: "PASSED",
    adminAwardStatus: "PENDING",
    awardRank: 0,
    awardRewardText: "",
    submittedAt: serverTimestamp(),
  });
  await assertSucceeds(batchU2.commit());

  // User-1 can read User-2's PII-free leaderboard entry, while User-2's phone/email remain unreachable
  await assertSucceeds(user1Db.collection("competition_leaderboard").doc("entry_u2_batch").get());
  await assertFails(user1Db.collection("competition_entries").doc("entry_u2_batch").get());

  // Super Admin crowns contestant as Rank #1 WINNER with rank reward + official note
  await assertSucceeds(
    ownerDb.collection("competition_entries").doc("entry_u1_1").update({
      adminAwardStatus: "WINNER",
      awardRank: 1,
      awardRewardText: "مكافأة المركز الأول 100$ + شهادة شرف",
      adminNote: "مبارك الفوز بالمركز الأول في مسابقة نور الكبرى!",
      reviewedAt: serverTimestamp(),
    })
  );

  // Super Admin CANNOT tamper with contestant's scorePercent during review update
  await assertFails(
    ownerDb.collection("competition_entries").doc("entry_u1_1").update({
      scorePercent: 50,
      adminAwardStatus: "APPROVED",
      awardRank: 0,
      awardRewardText: "",
      reviewedAt: serverTimestamp(),
    })
  );

  // Regular user cannot delete entries, Super Admin can
  await assertFails(user1Db.collection("competition_entries").doc("entry_u1_1").delete());
  await assertSucceeds(ownerDb.collection("competition_entries").doc("entry_u1_1").delete());
  await assertSucceeds(ownerDb.collection("competition_leaderboard").doc("entry_u2_batch").delete());
});

test("WorshipStreakState: private owner-only Duolingo prayer & Sunnah flame backup", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const user1Db = testEnv.authenticatedContext("user_1", {
    email: "user1@example.com",
    email_verified: true,
  }).firestore();
  const user2Db = testEnv.authenticatedContext("user_2", {
    email: "user2@example.com",
    email_verified: true,
  }).firestore();
  const ownerDb = testEnv.authenticatedContext("owner_uid", {
    email: "mustafa20090520@gmail.com",
    email_verified: true,
  }).firestore();

  const validPayload = {
    userId: "user_1",
    currentPrayerStreak: 12,
    bestPrayerStreak: 21,
    lastPrayerActiveDay: "2027-01-01",
    sunnahDayKey: "2027-01-01",
    sunnahCompletedMask: 31,
    sunnahStreakDays: 7,
    sunnahBestStreakDays: 14,
    sunnahLifetimeActs: 95,
    sunnahLastFullDay: "2027-01-01",
    recentPrayerDays: { "2026-12-31": 31, "2027-01-01": 15 },
    updatedAt: serverTimestamp(),
  };

  // Owner can create, read, and update docId == 'state'
  await assertSucceeds(
    user1Db.collection("users").doc("user_1").collection("worship_streak").doc("state").set(validPayload)
  );
  await assertSucceeds(
    user1Db.collection("users").doc("user_1").collection("worship_streak").doc("state").get()
  );
  await assertSucceeds(
    user1Db.collection("users").doc("user_1").collection("worship_streak").doc("state").update({
      currentPrayerStreak: 13,
      updatedAt: serverTimestamp(),
    })
  );

  // Unauthenticated & cross-user reads/writes/lists are strictly denied
  await assertFails(
    unauthDb.collection("users").doc("user_1").collection("worship_streak").doc("state").get()
  );
  await assertFails(
    user2Db.collection("users").doc("user_1").collection("worship_streak").doc("state").get()
  );
  await assertFails(
    user2Db.collection("users").doc("user_1").collection("worship_streak").doc("state").set({
      ...validPayload,
      userId: "user_2",
    })
  );
  await assertFails(
    user1Db.collection("users").doc("user_1").collection("worship_streak").get()
  );

  // Invalid docId, spoofed userId, and out-of-range fields are denied
  await assertFails(
    user1Db.collection("users").doc("user_1").collection("worship_streak").doc("other").set(validPayload)
  );
  await assertFails(
    user1Db.collection("users").doc("user_1").collection("worship_streak").doc("state").set({
      ...validPayload,
      userId: "user_2",
    })
  );
  await assertFails(
    user1Db.collection("users").doc("user_1").collection("worship_streak").doc("state").set({
      ...validPayload,
      sunnahCompletedMask: 99,
    })
  );
  await assertFails(
    user1Db.collection("users").doc("user_1").collection("worship_streak").doc("state").set({
      ...validPayload,
      currentPrayerStreak: -1,
    })
  );

  // Regular user cannot delete; super admin can
  await assertFails(
    user1Db.collection("users").doc("user_1").collection("worship_streak").doc("state").delete()
  );
  await assertSucceeds(
    ownerDb.collection("users").doc("user_1").collection("worship_streak").doc("state").delete()
  );
});





