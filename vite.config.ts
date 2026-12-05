import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

const env =
  (globalThis as { process?: { env: Record<string, string | undefined> } }).process?.env ?? {};

// Preview hosts are supplied per machine; allow only the ones handed to this process.
const extraHosts = (env.__VITE_ADDITIONAL_SERVER_ALLOWED_HOSTS || env.PREVIEW_HOST || "")
  .split(",")
  .map((h) => h.trim())
  .filter(Boolean);

export default defineConfig({
  // Relative URLs so the same build runs from the Android asset origin.
  base: "./",
  plugins: [react()],
  server: {
    host: "0.0.0.0",
    port: 3000,
    allowedHosts: extraHosts.length ? extraHosts : undefined,
    watch: { ignored: ["**/android/**", "**/dist/**"] },
  },
});
