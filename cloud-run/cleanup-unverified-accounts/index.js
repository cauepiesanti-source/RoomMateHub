const functions = require("@google-cloud/functions-framework");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { isExpired } = require("./expiry");

initializeApp();
const auth = getAuth();
const db = getFirestore();
const queue = db.collection("pendingAccountCleanup");
const TOMBSTONE_MS = 2 * 60 * 60 * 1000;

async function getUserOrNull(uid) {
  try {
    return await auth.getUser(uid);
  } catch (error) {
    if (error.code === "auth/user-not-found") return null;
    throw error;
  }
}

async function finishCleanup(ref) {
  const marker = await ref.get();
  if (!marker.exists) return;
  const uid = ref.id;

  // Revalidação imediatamente antes da exclusão. Auth não possui
  // delete condicional atômico baseado em emailVerified.
  const user = await getUserOrNull(uid);
  if (user && !isExpired(user)) {
    await ref.delete();
    return;
  }

  if (user) {
    try {
      await auth.deleteUser(uid);
    } catch (error) {
      if (error.code !== "auth/user-not-found") throw error;
    }
  }

  // Retém o marcador para bloquear recriação com tokens antigos.
  // Se esta etapa falhar, a próxima execução retoma a exclusão.
  const deletedAt = marker.get("deletedAt");
  const batch = db.batch();
  batch.delete(db.collection("users").doc(uid));
  if (deletedAt && Date.now() - deletedAt.toMillis() >= TOMBSTONE_MS) {
    batch.delete(ref);
  } else if (!deletedAt) {
    batch.set(ref, { deletedAt: FieldValue.serverTimestamp() }, { merge: true });
  }
  await batch.commit();
}

functions.http("cleanupUnverifiedAccounts", async (req, res) => {
  if (req.method !== "POST") {
    return res.status(405).send("Method Not Allowed");
  }

  // Invocação privada (IAM). Sem opt-in explícito, apenas simulação.
  const dryRun = req.body?.dryRun !== false;
  let scanned = 0;
  let selected = 0;
  let failures = 0;

  async function attempt(fn) {
    try {
      await fn();
    } catch (error) {
      failures++;
      console.error("Falha na limpeza:", error.code || error.name);
    }
  }

  try {
    if (!dryRun) {
      const previous = await queue.get();
      for (const marker of previous.docs) {
        await attempt(() => finishCleanup(marker.ref));
      }
    }

    let pageToken;
    do {
      const page = await auth.listUsers(1000, pageToken);
      for (const user of page.users) {
        scanned++;
        if (!isExpired(user)) continue;
        selected++;
        if (dryRun) continue;

        await attempt(async () => {
          const ref = queue.doc(user.uid);
          await ref.set({ queuedAt: FieldValue.serverTimestamp() }, { merge: true });
          await finishCleanup(ref);
        });
      }
      pageToken = page.pageToken;
    } while (pageToken);

    const result = { dryRun, scanned, selected, failures };
    console.info("Limpeza concluída", result);
    return res.status(failures > 0 ? 500 : 200).json(result);
  } catch (error) {
    console.error("Falha geral:", error.code || error.name);
    return res.status(500).json({ error: "Falha durante a limpeza" });
  }
});
