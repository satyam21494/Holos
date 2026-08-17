import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
import { resolve } from "node:path";

// Builds a single fixed-name IIFE bundle straight into the same static/assets directory the
// marketing site's esbuild bundles already live in (see the root package.json's build:web
// script), rather than a standalone Vite app with its own generated index.html — every other
// page on this site is a hand-authored static HTML file loading one <script> tag, and the graph
// editor's page (graph-editor.html) follows that same convention rather than inventing a second
// one just because this bundle happens to be built with a different tool.
export default defineConfig({
  plugins: [react()],
  // Library mode does not get Vite's usual process.env.NODE_ENV replacement (that's an app-mode
  // default), and React reads it directly — without this define, the bundle throws
  // "process is not defined" the instant it loads in a browser with no Node process global.
  define: {
    "process.env.NODE_ENV": JSON.stringify("production"),
  },
  build: {
    outDir: resolve(__dirname, "../src/main/resources/static/assets"),
    emptyOutDir: false,
    cssCodeSplit: false,
    lib: {
      entry: resolve(__dirname, "src/main.tsx"),
      formats: ["iife"],
      name: "HolosGraphEditor",
      fileName: () => "graph-editor.js",
    },
    rollupOptions: {
      output: {
        assetFileNames: "graph-editor.[ext]",
      },
    },
  },
});
