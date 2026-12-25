import assert from "node:assert/strict";
import { createServer } from "vite";
import { chromium } from "playwright-core";
const server = await createServer({
  server: { port: 5197, host: "127.0.0.1", strictPort: true },
  plugins: [
    {
      name: "mock-auth",
      enforce: "pre",
      resolveId(id) {
        if (id === "keycloak-js") return "\0mockauth";
      },
      load(id) {
        if (id === "\0mockauth")
          return 'export default class Auth {tokenParsed={customerId:9};token="test";async init(){} async updateToken(){} }';
      },
    },
  ],
});
await server.listen();
let browser;
try {
  browser = await chromium.launch({ channel: "chrome", headless: true });
  const page = await browser.newPage();
  page.setDefaultTimeout(8000);
  page.on("pageerror", (e) => console.log(e.message));
  let rows = [];
  await page.route("**/api/bookings**", async (route) => {
    const r = route.request();
    if (r.headers().authorization !== "Bearer test") throw Error("Token");
    if (r.method() === "POST")
      rows.unshift({
        ...r.postDataJSON(),
        id: rows.length + 1,
        totalPrice: 50,
        status: "PENDING_PAYMENT",
      });
    if (r.method() === "PATCH")
      rows[0].status = r.url().endsWith("/pay") ? "CONFIRMED" : "CANCELLED";
    await route.fulfill({ json: r.method() === "GET" ? rows : rows[0] });
  });
  await page.goto("http://127.0.0.1:5197/bookings");
  await page.locator("[name=eventId]").fill("42");
  for (const action of ["Annuler", "Simuler le paiement"]) {
    await page.locator("form button").click();
    await page.locator("article button").filter({ hasText: action }).click();
    await page.locator("article button").first().waitFor({ state: "detached" });
  }
  await page.locator("main > div button").click();
  await page.locator("article").nth(1).waitFor();
  assert.deepEqual(await page.locator("article strong").allTextContents(), ["Confirmée", "Annulée"]);
} finally {
  await browser?.close();
  await server.close();
}
