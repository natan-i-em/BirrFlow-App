export interface GeminiTurn {
  role: "user" | "model";
  parts: [{ text: string }];
}

export interface GeminiRequest {
  systemInstruction: string;
  contents: GeminiTurn[];
  temperature: number;
}

const TRUSTED_RECEIPT_HOSTS = [
  "cbe.com.et",
  "ethiotelecom.et",
  "telebirr.com",
  "awashbank.com",
];

const MAX_SYSTEM_INSTRUCTION_CHARS = 22_000;
const MAX_TURN_CHARS = 8_000;
const MAX_TOTAL_TURN_CHARS = 24_000;

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

export function validateGeminiRequest(data: unknown): GeminiRequest {
  if (!isRecord(data)) {
    throw new TypeError("Request must be an object.");
  }

  const systemInstruction = data.systemInstruction;
  if (
    typeof systemInstruction !== "string" ||
    systemInstruction.trim().length === 0 ||
    systemInstruction.length > MAX_SYSTEM_INSTRUCTION_CHARS
  ) {
    throw new TypeError("Invalid system instruction.");
  }

  const rawContents = data.contents;
  if (!Array.isArray(rawContents) || rawContents.length < 1 || rawContents.length > 13) {
    throw new TypeError("Invalid conversation contents.");
  }

  let totalTurnChars = 0;
  let previousRole: GeminiTurn["role"] | undefined;
  const contents: GeminiTurn[] = rawContents.map((rawTurn, index) => {
    if (!isRecord(rawTurn)) {
      throw new TypeError("Invalid conversation turn.");
    }

    const role = rawTurn.role;
    if (role !== "user" && role !== "model") {
      throw new TypeError("Invalid conversation role.");
    }
    if (index === 0 && role !== "user") {
      throw new TypeError("Conversation must start with a user turn.");
    }
    if (role === previousRole) {
      throw new TypeError("Conversation turns must alternate.");
    }
    previousRole = role;

    const parts = rawTurn.parts;
    if (!Array.isArray(parts) || parts.length !== 1 || !isRecord(parts[0])) {
      throw new TypeError("Invalid conversation text.");
    }

    const text = parts[0].text;
    if (
      typeof text !== "string" ||
      text.trim().length === 0 ||
      text.length > MAX_TURN_CHARS
    ) {
      throw new TypeError("Invalid conversation text.");
    }
    totalTurnChars += text.length;
    if (totalTurnChars > MAX_TOTAL_TURN_CHARS) {
      throw new TypeError("Conversation is too long.");
    }

    return { role, parts: [{ text }] };
  });

  if (contents[contents.length - 1].role !== "user") {
    throw new TypeError("Conversation must end with a user turn.");
  }

  const temperature = data.temperature;
  if (
    typeof temperature !== "number" ||
    !Number.isFinite(temperature) ||
    temperature < 0 ||
    temperature > 0.8
  ) {
    throw new TypeError("Invalid generation temperature.");
  }

  return { systemInstruction, contents, temperature };
}

export function validateReceiptUrl(value: unknown): URL {
  if (typeof value !== "string" || value.length > 2_048) {
    throw new TypeError("Invalid receipt URL.");
  }

  let url: URL;
  try {
    url = new URL(value);
  } catch {
    throw new TypeError("Invalid receipt URL.");
  }

  const host = url.hostname.toLowerCase();
  const isTrustedHost = TRUSTED_RECEIPT_HOSTS.some(
    (trustedHost) => host === trustedHost || host.endsWith(`.${trustedHost}`),
  );
  const portAllowed = url.port === "" || url.port === "443" ||
    (url.port === "100" && (host === "cbe.com.et" || host.endsWith(".cbe.com.et")));

  if (
    url.protocol !== "https:" ||
    !isTrustedHost ||
    !portAllowed ||
    url.username.length > 0 ||
    url.password.length > 0
  ) {
    throw new TypeError("Receipt URL host or scheme is not allowed.");
  }

  return url;
}
