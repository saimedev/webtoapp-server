// Regenerates the template's default launcher icons (letter "W" on the default theme colour).
import path from "node:path";
import { fileURLToPath } from "node:url";
import { letterIcon, writeLauncherIcons } from "../src/icons.js";

const here = path.dirname(fileURLToPath(import.meta.url));
const res = path.resolve(here, "..", "..", "template", "app", "src", "main", "res");
const icon = await letterIcon("WebToApp", "#3F51B5");
await writeLauncherIcons(icon, res);
console.log("template icons written to", res);
