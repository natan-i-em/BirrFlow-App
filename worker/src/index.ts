import { createRemoteJWKSet, jwtVerify, type JWTPayload } from "jose";
import {
  validateGeminiRequest,
  validateReceiptUrl,
  type GeminiRequest,
} from "../../functions/src/validation";

interface Env {
  DB: D1Database;
  FIREBASE_PROJECT_ID: string;
  FIREBASE_APP_ID: string;
  GEMINI_API_KEY: string;
  LINKS_ET_API_KEY: string;
}

interface ApiIdentity {
  uid: string;
  appId: string;
}

interface ApiError {
  status: number;
  message: string;
}

const GEMINI_MODEL = "gemini-3.6-flash";
const GEMINI_URL =
  `https://generativelanguage.googleapis.com/v1beta/models/${GEMINI_MODEL}:generateContent`;
const LINKS_ET_VERIFY_URL = "https://links.et/api/verify";
const MAX_BODY_BYTES = 64 * 1024;
const MAX_UPSTREAM_RESPONSE_BYTES = 1024 * 1024;
const firebaseAuthKeys = createRemoteJWKSet(
  new URL("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com"),
);
const firebaseAppCheckKeys = createRemoteJWKSet(
  new URL("https://firebaseappcheck.googleapis.com/v1/jwks"),
);

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "x-content-type-options": "nosniff",
    },
  });
}

async function readJson(request: Request): Promise<unknown> {
  const contentLength = Number(request.headers.get("content-length"));
  if (Number.isFinite(contentLength) && contentLength > MAX_BODY_BYTES) {
    throw { status: 413, message: "Request body is too large." } satisfies ApiError;
  }

  if (!request.body) {
    throw { status: 400, message: "Request body must be valid JSON." } satisfies ApiError;
  }

  const reader = request.body.getReader();
  const chunks: Uint8Array[] = [];
  let total = 0;
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    total += value.byteLength;
    if (total > MAX_BODY_BYTES) {
      await reader.cancel();
      throw { status: 413, message: "Request body is too large." } satisfies ApiError;
    }
    chunks.push(value);
  }

  const bytes = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) {
    bytes.set(chunk, offset);
    offset += chunk.byteLength;
  }
  try {
    return JSON.parse(new TextDecoder().decode(bytes));
  } catch {
    throw { status: 400, message: "Request body must be valid JSON." } satisfies ApiError;
  }
}

async function verifyIdentity(request: Request, env: Env): Promise<ApiIdentity> {
  const authorization = request.headers.get("authorization");
  const idToken = authorization?.match(/^Bearer (.+)$/i)?.[1];
  const appCheckToken = request.headers.get("x-firebase-appcheck");
  if (!idToken || !appCheckToken) {
    throw { status: 401, message: "Authentication and app verification are required." } satisfies ApiError;
  }

  try {
    const [authResult, appCheckResult] = await Promise.all([
      jwtVerify(idToken, firebaseAuthKeys, {
        algorithms: ["RS256"],
        issuer: `https://securetoken.google.com/${env.FIREBASE_PROJECT_ID}`,
        audience: env.FIREBASE_PROJECT_ID,
        requiredClaims: ["exp", "iat", "auth_time", "sub"],
      }),
      jwtVerify(appCheckToken, firebaseAppCheckKeys, {
        algorithms: ["RS256"],
        issuer: "https://firebaseappcheck.googleapis.com/",
        audience: `projects/${env.FIREBASE_PROJECT_ID}`,
        requiredClaims: ["exp", "sub"],
      }),
    ]);

    const now = Math.floor(Date.now() / 1000);
    const uid = authResult.payload.sub;
    const appId = appCheckResult.payload.sub;
    const issuedAt = authResult.payload.iat;
    const authTime = authResult.payload.auth_time;
    if (
      !uid ||
      uid.length > 128 ||
      appId !== env.FIREBASE_APP_ID ||
      typeof issuedAt !== "number" ||
      typeof authTime !== "number" ||
      issuedAt > now + 30 ||
      authTime > now + 30
    ) {
      throw new Error("Token subject is invalid.");
    }
    return { uid, appId };
  } catch {
    throw { status: 401, message: "Authentication or app verification failed." } satisfies ApiError;
  }
}

async function hashUid(uid: string): Promise<string> {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(uid));
  return Array.from(new Uint8Array(digest), (byte) => byte.toString(16).padStart(2, "0")).join("");
}

async function consumeDailyQuota(
  env: Env,
  uid: string,
  operation: "gemini" | "receipt",
  limit: number,
): Promise<void> {
  const usageDate = new Date().toISOString().slice(0, 10);
  const result = await env.DB.prepare(
    `INSERT INTO api_usage (user_hash, operation, usage_date, count)
     VALUES (?, ?, ?, 1)
     ON CONFLICT (user_hash, operation, usage_date)
     DO UPDATE SET count = count + 1
     WHERE count < ?
     RETURNING count`,
  ).bind(await hashUid(uid), operation, usageDate, limit).first<{ count: number }>();

  if (!result) {
    throw { status: 429, message: "Daily usage limit reached. Try again tomorrow." } satisfies ApiError;
  }
}

async function readLimitedResponse(response: Response): Promise<string> {
  const contentLength = Number(response.headers.get("content-length"));
  if (Number.isFinite(contentLength) && contentLength > MAX_UPSTREAM_RESPONSE_BYTES) {
    await response.body?.cancel();
    throw { status: 502, message: "The provider response was too large." } satisfies ApiError;
  }
  if (!response.body) return "";

  const reader = response.body.getReader();
  const chunks: Uint8Array[] = [];
  let total = 0;
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    total += value.byteLength;
    if (total > MAX_UPSTREAM_RESPONSE_BYTES) {
      await reader.cancel();
      throw { status: 502, message: "The provider response was too large." } satisfies ApiError;
    }
    chunks.push(value);
  }
  const bytes = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) {
    bytes.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return new TextDecoder().decode(bytes);
}

function parseJsonResponse(body: string, provider: string): Record<string, unknown> {
  try {
    const value: unknown = JSON.parse(body);
    if (typeof value !== "object" || value === null || Array.isArray(value)) {
      throw new Error("Expected an object");
    }
    return value as Record<string, unknown>;
  } catch {
    throw { status: 502, message: `${provider} returned an invalid response.` } satisfies ApiError;
  }
}

function getProviderText(payload: Record<string, unknown>): string | null {
  const candidates = payload.candidates;
  if (!Array.isArray(candidates) || candidates.length === 0) return null;
  const candidate = candidates[0] as { content?: { parts?: unknown } } | undefined;
  const parts = candidate?.content?.parts;
  if (!Array.isArray(parts)) return null;
  const text = parts
    .filter((part): part is { text: string; thought?: boolean } =>
      typeof part === "object" && part !== null &&
      typeof (part as { text?: unknown }).text === "string",
    )
    .filter((part) => part.thought !== true)
    .map((part) => part.text)
    .join("")
    .trim();
  return text || null;
}

async function generateCfoAnswer(request: Request, env: Env): Promise<Response> {
  const identity = await verifyIdentity(request, env);
  let input: GeminiRequest;
  try {
    input = validateGeminiRequest(await readJson(request));
  } catch (error) {
    if (isApiError(error)) throw error;
    throw { status: 400, message: error instanceof Error ? error.message : "Invalid AI request." } satisfies ApiError;
  }
  if (!env.GEMINI_API_KEY) {
    throw { status: 503, message: "AI service is not configured." } satisfies ApiError;
  }

  await consumeDailyQuota(env, identity.uid, "gemini", 100);
  let providerResponse: Response;
  try {
    providerResponse = await fetch(GEMINI_URL, {
      method: "POST",
      headers: {
        "content-type": "application/json",
        "x-goog-api-key": env.GEMINI_API_KEY,
      },
      body: JSON.stringify({
        systemInstruction: { parts: [{ text: input.systemInstruction }] },
        contents: input.contents,
        generationConfig: { temperature: input.temperature, maxOutputTokens: 2_048 },
      }),
      signal: AbortSignal.timeout(50_000),
    });
  } catch {
    throw { status: 503, message: "The AI service could not be reached." } satisfies ApiError;
  }

  if (!providerResponse.ok) {
    console.warn("Gemini provider returned an error", { status: providerResponse.status });
    if (providerResponse.status === 429) {
      throw { status: 429, message: "The AI service is busy. Try again soon." } satisfies ApiError;
    }
    if (providerResponse.status === 401 || providerResponse.status === 403) {
      throw { status: 503, message: "The AI service is not configured." } satisfies ApiError;
    }
    throw { status: 503, message: "The AI service could not complete the request." } satisfies ApiError;
  }

  const payload = parseJsonResponse(await readLimitedResponse(providerResponse), "The AI service");
  const text = getProviderText(payload);
  if (!text) {
    throw { status: 503, message: "The AI service returned no answer." } satisfies ApiError;
  }
  return jsonResponse({ text });
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function findProviderValue(payload: Record<string, unknown>, keys: string[]): string | null {
  const sources = [
    payload,
    ...["data", "result", "receipt", "payload", "transaction", "details"]
      .map((name) => payload[name])
      .filter(isRecord),
  ];
  for (const key of keys) {
    for (const source of sources) {
      const value = source[key];
      if (typeof value === "string" || typeof value === "number") {
        const text = String(value).trim();
        if (text && text !== "null") return text.slice(0, 500);
      }
    }
  }
  return null;
}

function parseAmount(value: string | null): number | null {
  if (!value) return null;
  const match = value.match(/[0-9][0-9,]*\.?[0-9]*/);
  if (!match) return null;
  const amount = Number(match[0].replaceAll(",", ""));
  return Number.isFinite(amount) ? amount : null;
}

async function verifyReceipt(request: Request, env: Env): Promise<Response> {
  const identity = await verifyIdentity(request, env);
  let receiptUrl: URL;
  try {
    const data = await readJson(request);
    receiptUrl = validateReceiptUrl(isRecord(data) ? data.url : undefined);
  } catch (error) {
    if (isApiError(error)) throw error;
    throw { status: 400, message: error instanceof Error ? error.message : "Invalid receipt URL." } satisfies ApiError;
  }
  if (!env.LINKS_ET_API_KEY) {
    throw { status: 503, message: "Receipt verification is not configured." } satisfies ApiError;
  }

  await consumeDailyQuota(env, identity.uid, "receipt", 25);
  let providerResponse: Response;
  try {
    providerResponse = await fetch(LINKS_ET_VERIFY_URL, {
      method: "POST",
      headers: {
        "content-type": "application/json",
        "x-api-key": env.LINKS_ET_API_KEY,
      },
      body: JSON.stringify({ url: receiptUrl.toString() }),
      signal: AbortSignal.timeout(30_000),
    });
  } catch {
    throw { status: 503, message: "Receipt verification could not be reached." } satisfies ApiError;
  }
  if (!providerResponse.ok) {
    console.warn("Links.et provider returned an error", { status: providerResponse.status });
    throw { status: 503, message: "Receipt verification could not be completed." } satisfies ApiError;
  }

  const payload = parseJsonResponse(await readLimitedResponse(providerResponse), "Receipt verification");
  const referenceId = findProviderValue(payload, [
    "reference", "receiptNo", "referenceId", "ref", "ft", "txnId", "transactionId", "id",
  ]);
  const status = findProviderValue(payload, ["transactionStatus", "status", "state"]);
  const isVerified = referenceId !== null && !(status !== null && /fail|reject|revers/i.test(status));
  return jsonResponse({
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
}

function isApiError(error: unknown): error is ApiError {
  return typeof error === "object" && error !== null &&
    typeof (error as ApiError).status === "number" &&
    typeof (error as ApiError).message === "string";
}

async function handleRequest(request: Request, env: Env): Promise<Response> {
  const url = new URL(request.url);
  if (request.method === "GET" && url.pathname === "/health") {
    return jsonResponse({ status: "ok" });
  }
  if (request.method !== "POST") {
    return jsonResponse({ error: "Not found." }, 404);
  }
  if (url.pathname === "/v1/cfo/answer") {
    return generateCfoAnswer(request, env);
  }
  if (url.pathname === "/v1/receipt/verify") {
    return verifyReceipt(request, env);
  }
  return jsonResponse({ error: "Not found." }, 404);
}

export default {
  fetch: async (request: Request, env: Env): Promise<Response> => {
    try {
      return await handleRequest(request, env);
    } catch (error) {
      if (isApiError(error)) return jsonResponse({ error: error.message }, error.status);
      console.error("Unhandled API request error", {
        message: error instanceof Error ? error.message : "Unknown error",
      });
      return jsonResponse({ error: "The request could not be completed." }, 500);
    }
  },
  scheduled: async (_controller: ScheduledController, env: Env): Promise<void> => {
    await env.DB.prepare(
      "DELETE FROM api_usage WHERE usage_date < date('now', '-30 days')",
    ).run();
  },
};

export { consumeDailyQuota, handleRequest, verifyIdentity };
