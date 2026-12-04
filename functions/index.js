const { initializeApp } = require("firebase-admin/app");
const { getFirestore, Timestamp, FieldValue } = require("firebase-admin/firestore");
const { getStorage } = require("firebase-admin/storage");
const { onDocumentCreated, onDocumentDeleted } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const logger = require("firebase-functions/logger");

initializeApp();

const DATABASE_ID = "ai-studio-android-meromaya-8007eefe-5c12-4d68-9ad9-2f9a4054ec4d";
const db = getFirestore(DATABASE_ID);
const bucket = getStorage().bucket();

async function deleteStorageObjectSafe(storagePath) {
  if (!storagePath || typeof storagePath !== "string") return;
  try {
    await bucket.file(storagePath).delete({ ignoreNotFound: true });
  } catch (err) {
    logger.warn("Storage delete failed", { storagePath, error: err?.message });
  }
}

async function deleteMessageMediaChunks(msgRef) {
  if (!msgRef) return;
  try {
    const chunksSnap = await msgRef.collection("mediaChunks").limit(100).get();
    if (chunksSnap.empty) return;
    const batch = db.batch();
    chunksSnap.docs.forEach((doc) => batch.delete(doc.ref));
    await batch.commit();
  } catch (err) {
    logger.warn("Media chunk cleanup skipped", { path: msgRef.path, error: err?.message });
  }
}

async function deleteMessageMediaAssets(data, msgRef) {
  await Promise.all([
    data ? deleteStorageObjectSafe(data.mediaStoragePath) : Promise.resolve(),
    data ? deleteStorageObjectSafe(data.thumbnailStoragePath) : Promise.resolve(),
    deleteMessageMediaChunks(msgRef),
  ]);
}

/**
 * Anchors disappearing media expiresAt strictly to authoritative server-side createdAt
 * so client clock tampering cannot extend or shorten server-truth expiration.
 */
exports.onChatMessageCreated = onDocumentCreated(
  {
    document: "conversations/{conversationId}/messages/{messageId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const data = snap.data();
    if (!data) return;

    const durationSec = Number(data.disappearingDurationSec || 0);
    if (!Number.isFinite(durationSec) || durationSec <= 0) return;

    const createdAt = data.createdAt instanceof Timestamp ? data.createdAt : Timestamp.now();
    const authoritativeExpiresAt = Timestamp.fromMillis(
      createdAt.toMillis() + Math.round(durationSec * 1000)
    );

    const existingExpiresMs =
      data.expiresAt instanceof Timestamp ? data.expiresAt.toMillis() : null;
    if (existingExpiresMs === null || Math.abs(existingExpiresMs - authoritativeExpiresAt.toMillis()) > 2000) {
      await snap.ref.update({ expiresAt: authoritativeExpiresAt });
    }
  }
);

/**
 * Ensures orphaned Storage files, thumbnails, and media chunks are always deleted when a message
 * document is removed by sender, participant cleanup, or scheduled purge.
 */
exports.onChatMessageDeleted = onDocumentDeleted(
  {
    document: "conversations/{conversationId}/messages/{messageId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    await deleteMessageMediaAssets(snap.data(), snap.ref);
  }
);

/**
 * Scheduled server-side cleanup every 1 minute to purge expired disappearing media
 * across all conversations and update conversation summaries atomically.
 */
exports.cleanupExpiredMediaScheduled = onSchedule(
  {
    schedule: "every 1 minutes",
    region: "asia-south1",
    timeoutSeconds: 120,
  },
  async () => {
    const now = Timestamp.now();
    const expiredSnap = await db
      .collectionGroup("messages")
      .where("expiresAt", "<=", now)
      .limit(150)
      .get();

    if (expiredSnap.empty) return;

    const touchedConversations = new Set();

    for (const docSnap of expiredSnap.docs) {
      const data = docSnap.data();
      const convRef = docSnap.ref.parent.parent;
      if (convRef) touchedConversations.add(convRef);

      try {
        await db.runTransaction(async (tx) => {
          const fresh = await tx.get(docSnap.ref);
          if (!fresh.exists) return;
          const freshData = fresh.data();
          const exp = freshData?.expiresAt;
          if (!(exp instanceof Timestamp) || exp.toMillis() > Timestamp.now().toMillis()) {
            return;
          }
          tx.delete(docSnap.ref);
        });
        await deleteMessageMediaAssets(data, docSnap.ref);
      } catch (err) {
        logger.error("Failed expiring message", { path: docSnap.ref.path, error: err?.message });
      }
    }

    for (const convRef of touchedConversations) {
      try {
        const remaining = await convRef
          .collection("messages")
          .orderBy("createdAt", "desc")
          .limit(1)
          .get();
        const latest = remaining.docs[0]?.data();
        let nextPreview = "";
        if (latest) {
          switch (latest.type) {
            case "IMAGE":
              nextPreview = "📷 Photo";
              break;
            case "VIDEO":
              nextPreview = `🎬 Video (${latest.audioDurationSec || 0}s)`;
              break;
            case "VOICE":
              nextPreview = `🎤 Voice note (${latest.audioDurationSec || 0}s)`;
              break;
            default:
              nextPreview = String(latest.text || "").trim().slice(0, 200);
          }
        }
        await convRef.update({
          lastMessageText: nextPreview,
          updatedAt: FieldValue.serverTimestamp(),
        });
      } catch (err) {
        logger.warn("Conversation summary refresh skipped", { path: convRef.path, error: err?.message });
      }
    }
  }
);
