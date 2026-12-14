import { cert, initializeApp, App } from "firebase-admin/app";
import { getAppCheck } from "firebase-admin/app-check";
import { getAuth } from "firebase-admin/auth";
import { getFirestore, Timestamp } from "firebase-admin/firestore";
import express, {
  ErrorRequestHandler,
  Request,
  RequestHandler,
  Response,
} from "express";
import {
  GeminiRequest,
  validateGeminiRequest,
  validateReceiptUrl,
} from "./validation";

const projectId = process.env.FIREBASE_PROJECT_ID;
const firebaseAppId = process.env.FIREBASE_APP_ID;
const serviceAccountJson = process.env.FIREBASE_SERVICE_ACCOUNT_JSON;
const allowEphemeralQuotas = process.env.ALLOW_EPHEMERAL_QUOTAS === "true";

if (!projectId || !firebaseAppId) {
  throw new Error(
    "FIREBASE_PROJECT_ID and FIREBASE_APP_ID must be configured.",
  );
}

if (!serviceAccountJson && !allowEphemeralQuotas) {
  throw new Error(
    "Configure FIREBASE_SERVICE_ACCOUNT_JSON or explicitly enable ALLOW_EPHEMERAL_QUOTAS.",
  );
}

let firebaseApp: App;
if (serviceAccountJson) {
  let serviceAccount: unknown;
  try {
    serviceAccount = JSON.parse(serviceAccountJson);
  } catch {
    throw new Error("FIREBASE_SERVICE_ACCOUNT_JSON must contain valid JSON.");
  }
  firebaseApp = initializeApp({
    credential: cert(serviceAccount as Parameters<typeof cert>[0]),
    projectId,
  });
} else {
  firebaseApp = initializeApp({ projectId });
}
const firebaseAuth = getAuth(firebaseApp);
const firebaseAppCheck = getAppCheck(firebaseApp);
const firestore = serviceAccountJson ? getFirestore(firebaseApp) : null;
const app = express();

const GEMINI_MODEL = "gemini-3.6-flash";
const GEMINI_URL =
  `https://generativelanguage.googleapis.com/v1beta/models/${GEMINI_MODEL}:generateContent`;
const LINKS_ET_VERIFY_URL = "https://links.et/api/verify";
const MAX_UPSTREAM_RESPONSE_BYTES = 1_048_576;
const QUOTA_COLLECTION = "_serverFunctionQuotas";
const memoryQuotas = new Map<string, { count: number; expiresAt: number }>();

if (!firestore) {
  console.warn(
    "Using process-local test quotas. Limits reset when the service restarts and are not suitable for production.",
  );
}

interface AuthenticatedRequest extends Request {
  firebaseUid: string;
}

class ApiError extends Error {
  constructor(
    readonly statusCode: number,
    message: string,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

app.disable("x-powered-by");
app.use(express.json({ limit: "64kb", strict: true }));

app.get("/health", (_request, response) => {
  response.status(200).json({ status: "ok" });
});

const requireFirebaseIdentity: RequestHandler = async (request, response, next) => {
  const authorization = request.header("authorization");
  const idToken = authorization?.match(/^Bearer (.+)$/i)?.[1];
  const appCheckToken = request.header("x-firebase-appcheck");

  if (!idToken || !appCheckToken) {
    response.status(401).json({ error: "Authentication and app verification are required." });
    return;
  }

  try {
    const [decodedToken, verifiedAppCheck] = await Promise.all([
      firebaseAuth.verifyIdToken(idToken),
      firebaseAppCheck.verifyToken(appCheckToken),
    ]);

    if (verifiedAppCheck.appId !== firebaseAppId) {
      response.status(401).json({ error: "App verification failed." });
      return;
    }

    (request as AuthenticatedRequest).firebaseUid = decodedToken.uid;
    next();
  } catch {
    response.status(401).json({ error: "Authentication or app verification failed." });
  }
};

function asyncRoute(handler: RequestHandler): RequestHandler {
  return (request, response, next) => {
    Promise.resolve(handler(request, response, next)).catch(next);
  };
}

async function consumeDailyQuota(
  uid: string,
  operation: "gemini" | "receipt",
  limit: number,
): Promise<void> {
  const day = new Date().toISOString().slice(0, 10);
  if (!firestore) {
    const key = `${uid}_${day}_${operation}`;
    const existing = memoryQuotas.get(key);
    const count = existing && existing.expiresAt > Date.now() ? existing.count : 0;
    if (count >= limit) {
      throw new ApiError(429, "Daily usage limit reached. Try again tomorrow.");
    }

    memoryQuotas.set(key, {
      count: count + 1,
      expiresAt: Date.now() + 30 * 24 * 60 * 60 * 1_000,
    });
    if (memoryQuotas.size > 10_000) {
      const now = Date.now();
      for (const [quotaKey, quota] of memoryQuotas) {
        if (quota.expiresAt <= now) {
          memoryQuotas.delete(quotaKey);
        }
      }
    }
    return;
  }

  const encodedUid = Buffer.from(uid).toString("base64url");
  const quotaRef = firestore.collection(QUOTA_COLLECTION)
    .doc(`${encodedUid}_${day}_${operation}`);

  await firestore.runTransaction(async (transaction) => {
    const snapshot = await transaction.get(quotaRef);
    const currentCount = snapshot.get("count");
    const count = typeof currentCount === "number" ? currentCount : 0;

    if (count >= limit) {
      throw new ApiError(429, "Daily usage limit reached. Try again tomorrow.");
    }

    transaction.set(quotaRef, {
      count: count + 1,
      expiresAt: Timestamp.fromMillis(Date.now() + 30 * 24 * 60 * 60 * 1_000),
    });
  });
}

async function readLimitedBody(response: globalThis.Response, maxBytes: number): Promise<string> {
  const contentLength = Number(response.headers.get("content-length"));
  if (Number.isFinite(contentLength) && contentLength > maxBytes) {
    await response.body?.cancel();
    throw new ApiError(502, "The provider response was too large.");
  }

  if (!response.body) {
    return "";
  }

  const reader = response.body.getReader();
  const chunks: Uint8Array[] = [];
  let totalBytes = 0;

  while (true) {
    const { done, value } = await reader.read();
    if (done) {
      break;
    }

    totalBytes += value.byteLength;
    if (totalBytes > maxBytes) {
      await reader.cancel();
      throw new ApiError(502, "The provider response was too large.");
    }
    chunks.push(value);
  }

  return Buffer.concat(chunks).toString("utf8");
}

function getProviderText(payload: unknown): string | null {
  if (typeof payload !== "object" || payload === null) {
    return null;
  }

  const candidates = (payload as { candidates?: unknown }).candidates;
  if (!Array.isArray(candidates) || candidates.length === 0) {
    return null;
  }

  const candidate = candidates[0];
  if (typeof candidate !== "object" || candidate === null) {
    return null;
  }
  const content = (candidate as { content?: unknown }).content;
  if (typeof content !== "object" || content === null) {
    return null;
  }

  const parts = (content as { parts?: unknown }).parts;
  if (!Array.isArray(parts)) {
    return null;
  }

  const text = parts
    .filter((part) =>
      typeof part === "object" &&
      part !== null &&
      (part as { thought?: unknown }).thought !== true &&
      typeof (part as { text?: unknown }).text === "string",
    )
    .map((part) => (part as { text: string }).text)
    .join("")
    .trim();

  return text.length > 0 ? text : null;
}

app.post(
  "/v1/cfo/answer",
  requireFirebaseIdentity,
  asyncRoute(async (request, response) => {
    const uid = (request as AuthenticatedRequest).firebaseUid;
    let input: GeminiRequest;
    try {
      input = validateGeminiRequest(request.body);
    } catch (error) {
      throw new ApiError(
        400,
        error instanceof Error ? error.message : "Invalid AI request.",
      );
    }

    await consumeDailyQuota(uid, "gemini", 100);
    const apiKey = process.env.GEMINI_API_KEY;
    if (!apiKey) {
      throw new ApiError(503, "AI service is not configured.");
    }

    let providerResponse: globalThis.Response;
    try {
      providerResponse = await fetch(GEMINI_URL, {
        method: "POST",
        headers: {
          "content-type": "application/json",
          "x-goog-api-key": apiKey,
        },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: input.systemInstruction }] },
          contents: input.contents,
          generationConfig: {
            temperature: input.temperature,
            maxOutputTokens: 2_048,
          },
        }),
        signal: AbortSignal.timeout(50_000),
      });
    } catch {
      throw new ApiError(503, "The AI service could not be reached.");
    }

    if (!providerResponse.ok) {
      console.warn("Gemini provider returned an error", {
        status: providerResponse.status,
      });
      if (providerResponse.status === 429) {
        throw new ApiError(429, "The AI service is busy. Try again soon.");
      }
      if (providerResponse.status === 401 || providerResponse.status === 403) {
        throw new ApiError(503, "The AI service is not configured.");
      }
      throw new ApiError(503, "The AI service could not complete the request.");
    }

    const body = await readLimitedBody(providerResponse, MAX_UPSTREAM_RESPONSE_BYTES);
    let payload: unknown;
    try {
      payload = JSON.parse(body);
    } catch {
      throw new ApiError(502, "The AI service returned an invalid response.");
    }

    const text = getProviderText(payload);
    if (!text) {
      throw new ApiError(503, "The AI service returned no answer.");
    }

    response.status(200).json({ text });
  }),
);

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function findProviderValue(
  payload: Record<string, unknown>,
  keys: string[],
): string | null {
  const nestedNames = ["data", "result", "receipt", "payload", "transaction", "details"];
  const sources = [
    payload,
    ...nestedNames.map((name) => payload[name]).filter(isRecord),
  ];

  for (const key of keys) {
    for (const source of sources) {
      const value = source[key];
      if (typeof value === "string" || typeof value === "number") {
        const text = String(value).trim();
        if (text.length > 0 && text !== "null") {
          return text.slice(0, 500);
        }
      }
    }
  }
  return null;
}

function parseAmount(value: string | null): number | null {
  if (!value) {
    return null;
  }
  const match = value.match(/[0-9][0-9,]*\.?[0-9]*/);
  if (!match) {
    return null;
  }
  const amount = Number(match[0].replaceAll(",", ""));
  return Number.isFinite(amount) ? amount : null;
}

app.post(
  "/v1/receipt/verify",
  requireFirebaseIdentity,
  asyncRoute(async (request, response) => {
    const uid = (request as AuthenticatedRequest).firebaseUid;
    let receiptUrl: URL;
    try {
      receiptUrl = validateReceiptUrl(request.body?.url);
    } catch (error) {
      throw new ApiError(
        400,
        error instanceof Error ? error.message : "Invalid receipt URL.",
      );
    }

    await consumeDailyQuota(uid, "receipt", 25);
    const apiKey = process.env.LINKS_ET_API_KEY;
    if (!apiKey) {
      throw new ApiError(503, "Receipt verification is not configured.");
    }

    let providerResponse: globalThis.Response;
    try {
      providerResponse = await fetch(LINKS_ET_VERIFY_URL, {
        method: "POST",
        headers: {
          "content-type": "application/json",
          "x-api-key": apiKey,
        },
        body: JSON.stringify({ url: receiptUrl.toString() }),
        signal: AbortSignal.timeout(30_000),
      });
    } catch {
      throw new ApiError(503, "Receipt verification could not be reached.");
    }

    if (!providerResponse.ok) {
      console.warn("Links.et provider returned an error", {
        status: providerResponse.status,
      });
      throw new ApiError(503, "Receipt verification could not be completed.");
    }

    const body = await readLimitedBody(providerResponse, MAX_UPSTREAM_RESPONSE_BYTES);
    let payload: unknown;
    try {
      payload = JSON.parse(body);
    } catch {
      throw new ApiError(502, "Receipt verification returned an invalid response.");
    }
    if (!isRecord(payload)) {
      throw new ApiError(502, "Receipt verification returned an invalid response.");
    }

    const referenceId = findProviderValue(payload, [
      "reference", "receiptNo", "referenceId", "ref", "ft", "txnId", "transactionId", "id",
    ]);
    const status = findProviderValue(payload, ["transactionStatus", "status", "state"]);
    const isFailed = status !== null && /fail|reject|revers/i.test(status);
    const isVerified = referenceId !== null && !isFailed;

    response.status(200).json({
      isVerified,
      referenceId,
      narrativeReason: findProviderValue(payload, [
        "paymentReason", "reason", "narrativeReason", "purpose", "description",
        "remark", "narrative", "paymentFor", "details",
      ]),
      senderFullName: findProviderValue(payload, [
        "payerName", "senderName", "senderFullName", "debitedFrom",
        "sender", "payer", "fromAccount",
      ]),
      receiverFullName: findProviderValue(payload, [
        "receiverName", "creditedPartyName", "recipientName", "receiverFullName",
        "beneficiaryName", "recipient", "receiver", "toAccount",
      ]),
      amount: parseAmount(findProviderValue(payload, [
        "transferredAmount", "settledAmount", "amount", "transactionAmount", "totalAmount",
      ])),
      transactionDate: findProviderValue(payload, [
        "paymentDate", "transactionDate", "date", "paymentTime",
      ]),
      status,
      verificationMethod: isVerified ? "links_et_api" : "links_et_unverified",
    });
  }),
);

app.use((_request, response) => {
  response.status(404).json({ error: "Not found." });
});

const errorHandler: ErrorRequestHandler = (error: unknown, _request, response: Response, _next) => {
  if (error instanceof ApiError) {
    response.status(error.statusCode).json({ error: error.message });
    return;
  }

  if (isRecord(error) && error.type === "entity.too.large") {
    response.status(413).json({ error: "Request body is too large." });
    return;
  }
  if (error instanceof SyntaxError) {
    response.status(400).json({ error: "Request body must be valid JSON." });
    return;
  }

  console.error("Unhandled API request error", {
    message: error instanceof Error ? error.message : "Unknown error",
  });
  response.status(500).json({ error: "The request could not be completed." });
};

app.use(errorHandler);

if (require.main === module) {
  const port = Number(process.env.PORT ?? 3000);
  app.listen(port, "0.0.0.0", () => {
    console.info("Dinar API listening", { port });
  });
}

export { app };
