const crypto = require("node:crypto");
const { onRequest } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-nowglide-cca7f251-1882-4a88-bccb-e6ca493a0c58";

exports.activatePremiumMembership = onRequest({ cors: false }, async (req, res) => {
  if (req.method !== "POST") {
    res.status(405).json({ error: "Method not allowed" });
    return;
  }

  const authHeader = req.headers.authorization || "";
  if (!authHeader.startsWith("Bearer ")) {
    res.status(401).json({ error: "Missing Firebase ID token" });
    return;
  }

  const expectedCode = (process.env.PREMIUM_ACTIVATION_CODE || "").trim();
  if (!expectedCode) {
    res.status(503).json({ error: "Activation service not configured" });
    return;
  }

  try {
    const idToken = authHeader.slice("Bearer ".length).trim();
    const decoded = await admin.auth().verifyIdToken(idToken);
    const uid = decoded.uid;

    const submittedCode = typeof req.body?.code === "string" ? req.body.code.trim() : "";
    const expectedDigest = crypto.createHash("sha256").update(expectedCode).digest();
    const submittedDigest = crypto.createHash("sha256").update(submittedCode).digest();

    if (!crypto.timingSafeEqual(expectedDigest, submittedDigest)) {
      res.status(403).json({ error: "Invalid activation code" });
      return;
    }

    const db = getFirestore(DATABASE_ID);
    await db.collection("users").doc(uid).set(
      {
        userId: uid,
        membershipTier: "PREMIUM",
        activationToken: expectedDigest.toString("hex"),
        uiThemeMode: "PREMIUM_ROYAL_GOLD",
        onboardingCompleted: true,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );

    res.status(200).json({ status: "activated", membershipTier: "PREMIUM" });
  } catch (err) {
    console.error("Activation error:", err.message);
    res.status(500).json({ error: "Activation verification failed" });
  }
});
