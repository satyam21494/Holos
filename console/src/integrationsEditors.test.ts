/// <reference types="vite/client" />
import { describe, expect, it, vi } from "vitest";
import source from "../../src/main/resources/static/assets/integrations-editors.js?raw";

// A narrow DOM double keeps tenant/data tests independent of browser dependencies.
class ElementDouble {
  innerHTML = "";
  textContent = "";
  value = "";
  disabled = false;
  dataset: Record<string, string> = {};
  children: ElementDouble[] = [];
  slots = new Map<string, ElementDouble>();
  listeners = new Map<string, (event: unknown) => unknown>();
  setAttribute() {}
  appendChild(element: ElementDouble) { this.children.push(element); }
  contains() { return true; }
  querySelector(selector: string): ElementDouble {
    if (!this.slots.has(selector)) this.slots.set(selector, new ElementDouble());
    return this.slots.get(selector)!;
  }
  querySelectorAll(selector: string) { return selector.split(", ").map((part) => this.querySelector(part)); }
  addEventListener(name: string, listener: (event: unknown) => unknown) { this.listeners.set(name, listener); }
}

function harness(api: (path: string, body?: unknown, method?: string) => Promise<unknown>) {
  const panels = new Map(["integration-tools", "integration-credentials", "integration-analysis"].map((name) => [name, new ElementDouble()]));
  const esc = (value: unknown) => String(value ?? "").replace(/[&<>"']/g, (character) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[character]!);
  let pending: Promise<unknown> | undefined;
  const ui = {
    api: vi.fn(api), esc, icon: () => "", when: (date: unknown) => date || "-", status: esc,
    empty: esc, refreshIcons: vi.fn(), closeDialog: vi.fn(), detail: vi.fn(), flash: vi.fn(),
    button: (action: string, label: string, _icon: string, attrs = "") => `<button data-action="${action}" ${attrs}>${esc(label)}</button>`,
    table: (_headers: string[], rows: string[][], empty: string) => rows.length ? rows.map((row) => row.join("|")).join("\n") : esc(empty),
    task: (_button: unknown, task: () => Promise<unknown>) => { pending = Promise.resolve(task()); return pending; }
  };
  const windowDouble: { HolosIntegrationEditors?: (ui: unknown) => { load(): Promise<void>; reset(): void } } = {};
  const documentDouble = { getElementById: (id: string) => panels.get(id), createElement: () => new ElementDouble(), querySelector: () => null };
  new Function("window", "document", source)(windowDouble, documentDouble);
  const editors = windowDouble.HolosIntegrationEditors!(ui);
  const section = (key: string) => Array.from(panels.values()).flatMap((panel) => panel.children).find((element) => element.dataset.ieSection === key)!;
  const content = (key: string) => section(key).querySelector("[data-ie-content]").innerHTML;
  const click = async (key: string, action: string, id: string) => {
    const button = { dataset: { action: `ie-${action}`, ieKey: id } };
    section(key).listeners.get("click")!({ target: { closest: () => button }, preventDefault() {}, stopPropagation() {} });
    await pending;
  };
  return { editors, ui, section, content, click };
}

const tool = { toolName: "lookup", description: "Lookup", endpointUrl: "https://example.com", enabled: true, authLevel: "NONE" };

describe("integration editors", () => {
  it("loads only the four tenant-relative editor resources", async () => {
    const h = harness(async () => []);
    expect(h.content("tools")).toContain("Select a tenant");
    await h.editors.load();
    expect(h.ui.api.mock.calls.map(([path]) => path).sort()).toEqual(["/custom-tools", "/custom-tools/credentials", "/post-call-analysis/results", "/post-call-analysis/schemas"]);
    expect(h.content("tools")).toContain("No custom tools yet");
  });

  it("escapes names, endpoints, descriptions, and button attributes", async () => {
    const h = harness(async (path) => path === "/custom-tools" ? [{ ...tool, toolName: '\"><img src=x>', description: "<script>bad()</script>", endpointUrl: 'https://x/?q="<svg>' }] : []);
    await h.editors.load();
    expect(h.content("tools")).not.toContain("<img");
    expect(h.content("tools")).not.toContain("<script");
    expect(h.content("tools")).toContain("&lt;script&gt;");
    expect(h.content("tools")).toContain("&quot;&gt;&lt;img");
  });

  it("stores and displays only whitelisted credential metadata", async () => {
    const h = harness(async (path) => path === "/custom-tools/credentials" ? [{ credentialId: "credential", name: "Vault", enabled: true, secret: "never-store-this", rawResponse: { password: "also-secret" }, allowedToolNames: ["lookup"] }] : []);
    await h.editors.load();
    await h.click("credentials", "detail", "credential");
    const metadata = h.ui.detail.mock.calls[0][1];
    expect(metadata).not.toHaveProperty("secret");
    expect(metadata).not.toHaveProperty("rawResponse");
    expect(JSON.stringify(metadata)).not.toContain("never-store-this");
  });

  it("paginates and filters loaded rows without losing the search input", async () => {
    const h = harness(async (path) => path === "/custom-tools" ? Array.from({ length: 12 }, (_, index) => ({ ...tool, toolName: `lookup-${index}` })) : []);
    await h.editors.load();
    expect(h.content("tools")).not.toContain("lookup-11");
    await h.click("tools", "next", "tools");
    expect(h.content("tools")).toContain("lookup-11");
    expect(h.section("tools").querySelector("[data-ie-count]").textContent).toBe("12 total | Page 2 of 2");
    h.section("tools").listeners.get("input")!({ target: { matches: () => true, value: "lookup-11" } });
    expect(h.section("tools").querySelector("[data-ie-count]").textContent).toBe("1 total | Page 1 of 1");
  });

  it("reports malformed and failed responses instead of fake empty data", async () => {
    const h = harness(async (path) => {
      if (path === "/custom-tools") throw new Error("Access denied");
      return { content: [] };
    });
    await h.editors.load();
    expect(h.content("tools")).toContain("Access denied");
    expect(h.content("tools")).not.toContain("No custom tools");
    expect(h.content("schemas")).toContain("unexpected");
  });

  it("drops outstanding responses and clears search and rows on tenant reset", async () => {
    const finish: Array<(value: unknown) => void> = [];
    const h = harness(() => new Promise((resolve) => finish.push(resolve)));
    const loading = h.editors.load();
    h.editors.reset();
    finish.forEach((resolve) => resolve([tool]));
    await loading;
    expect(h.content("tools")).toContain("Select a tenant");
    expect(h.content("tools")).not.toContain("lookup");
    expect(h.section("tools").querySelector("[data-ie-search]").value).toBe("");
  });

  it("does not let an older refresh replace a newer response", async () => {
    const finish: Array<(value: unknown) => void> = [];
    const h = harness((path) => path === "/custom-tools" ? new Promise((resolve) => finish.push(resolve)) : Promise.resolve([]));
    const older = h.editors.load();
    const newer = h.editors.load();
    finish[1]([{ ...tool, toolName: "new-tool" }]);
    await newer;
    finish[0]([{ ...tool, toolName: "old-tool" }]);
    await older;
    expect(h.content("tools")).toContain("new-tool");
    expect(h.content("tools")).not.toContain("old-tool");
  });
});
