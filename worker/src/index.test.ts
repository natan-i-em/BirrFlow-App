import { describe, expect, it } from "vitest";
import worker from "./index";

describe("Cloudflare API routing", () => {
  const env = {
    FIREBASE_PROJECT_ID: "birrflow-cfo",
    FIREBASE_APP_ID: "1:580706321557:android:0fcf587d7a33f287dcc79c",
  } as never;

  it("reports healthy without touching Firebase or D1", async () => {
    const response = await worker.fetch(
      new Request("https://dinar-api.example.workers.dev/health"),
      env,
    );

    expect(response.status).toBe(200);
    await expect(response.json()).resolves.toEqual({ status: "ok" });
  });

  it("protects the AI endpoint with Firebase ID and App Check tokens", async () => {
    const response = await worker.fetch(
      new Request("https://dinar-api.example.workers.dev/v1/cfo/answer", {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({}),
      }),
      env,
    );

    expect(response.status).toBe(401);
    await expect(response.json()).resolves.toEqual({
      error: "Authentication and app verification are required.",
    });
  });

  it("does not expose unknown routes", async () => {
    const response = await worker.fetch(
      new Request("https://dinar-api.example.workers.dev/unknown"),
      env,
    );

    expect(response.status).toBe(404);
  });
});
