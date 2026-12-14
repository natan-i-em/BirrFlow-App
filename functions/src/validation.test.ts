import { describe, expect, it } from "vitest";
import { validateGeminiRequest, validateReceiptUrl } from "./validation";

const validGeminiRequest = {
  systemInstruction: "Use only the supplied financial data.",
  contents: [
    { role: "user", parts: [{ text: "Can I afford this?" }] },
    { role: "model", parts: [{ text: "What is the amount?" }] },
    { role: "user", parts: [{ text: "500 ETB" }] },
  ],
  temperature: 0.5,
};

describe("validateGeminiRequest", () => {
  it("accepts a bounded, alternating chat request", () => {
    expect(validateGeminiRequest(validGeminiRequest)).toEqual(validGeminiRequest);
  });

  it("rejects malformed or oversized conversation data", () => {
    expect(() => validateGeminiRequest({ ...validGeminiRequest, temperature: 1 })).toThrow();
    expect(() =>
      validateGeminiRequest({
        ...validGeminiRequest,
        contents: [
          validGeminiRequest.contents[0],
          validGeminiRequest.contents[0],
        ],
      }),
    ).toThrow();
    expect(() =>
      validateGeminiRequest({
        ...validGeminiRequest,
        systemInstruction: "x".repeat(22_001),
      }),
    ).toThrow();
  });
});

describe("validateReceiptUrl", () => {
  it("allows HTTPS receipt URLs on supported banking domains", () => {
    expect(validateReceiptUrl("https://apps.cbe.com.et:100/BranchReceipt/abc").hostname)
      .toBe("apps.cbe.com.et");
  });

  it("rejects non-HTTPS, untrusted, and credential-bearing URLs", () => {
    expect(() => validateReceiptUrl("http://cbe.com.et/receipt/abc")).toThrow();
    expect(() => validateReceiptUrl("https://example.com/receipt/abc")).toThrow();
    expect(() => validateReceiptUrl("https://user:pass@cbe.com.et/receipt/abc")).toThrow();
  });
});
