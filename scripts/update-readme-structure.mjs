import { execFileSync } from "node:child_process";
import fs from "node:fs";
import path from "node:path";

const START_MARKER = "<!-- PROJECT_STRUCTURE_START -->";
const END_MARKER = "<!-- PROJECT_STRUCTURE_END -->";

const IGNORED_PREFIXES = [".idea/"];

const DESCRIPTIONS = new Map([
  [".github", "GitHub Actions workflows"],
  [".github/workflows/update-readme.yml", "Auto-updates this tree on push"],
  ["configserver", "Spring Cloud Config Server + service configs"],
  ["eureka", "Eureka Discovery Server"],
  ["order", "Order & Cart microservice (MySQL)"],
  ["product", "Product microservice (MySQL)"],
  ["user", "User microservice (MongoDB)"],
  ["evaluate-prometheus", "Prometheus + Loki (read/write/backend) + Alloy + Grafana + Silo + Zipkin"],
  ["evaluate-loki", "Loki (monolithic) + Alloy + Grafana + Silo"],
  ["scripts", "Project automation scripts"],
  ["scripts/update-readme-structure.mjs", "Generates the README project structure tree"],
  ["docker-compose.yml", "Application stack + databases + RabbitMQ"],
  ["README.md", "Project documentation (structure auto-updated on push)"],
]);

function getRepoRoot() {
  return execFileSync("git", ["rev-parse", "--show-toplevel"], {
    encoding: "utf8",
  }).trim();
}

function getTrackedFiles(repoRoot) {
  const output = execFileSync("git", ["ls-files", "-z"], {
    cwd: repoRoot,
    encoding: "utf8",
  });

  return output
    .split("\0")
    .filter((filePath) => {
      if (!filePath) return false;
      return !IGNORED_PREFIXES.some(
        (prefix) => filePath === prefix.slice(0, -1) || filePath.startsWith(prefix),
      );
    });
}

function buildTree(files) {
  const root = new Map();

  for (const filePath of files) {
    const parts = filePath.split("/");
    let node = root;

    for (let i = 0; i < parts.length; i += 1) {
      const part = parts[i];
      const isFile = i === parts.length - 1;

      if (isFile) {
        if (!node.has(part)) {
          node.set(part, null);
        }
      } else {
        if (!node.has(part) || node.get(part) === null) {
          node.set(part, new Map());
        }
        node = node.get(part);
      }
    }
  }

  return root;
}

function compareEntries([nameA, valueA], [nameB, valueB]) {
  const isDirA = valueA !== null;
  const isDirB = valueB !== null;

  if (isDirA !== isDirB) {
    return isDirA ? -1 : 1;
  }

  const lowerA = nameA.toLowerCase();
  const lowerB = nameB.toLowerCase();
  if (lowerA !== lowerB) {
    return lowerA.localeCompare(lowerB);
  }
  return nameA.localeCompare(nameB);
}

function collectTreeEntries(node, prefix = "", parentPath = "", rows = []) {
  const entries = [...node.entries()].sort(compareEntries);

  entries.forEach(([name, child], index) => {
    const isLast = index === entries.length - 1;
    const isDir = child !== null;
    const connector = isLast ? "└── " : "├── ";
    const relPath = parentPath ? `${parentPath}/${name}` : name;
    const label = `${prefix}${connector}${name}${isDir ? "/" : ""}`;
    const description = DESCRIPTIONS.get(relPath) ?? null;

    rows.push({ label, description });

    if (isDir) {
      const nextPrefix = `${prefix}${isLast ? "    " : "│   "}`;
      collectTreeEntries(child, nextPrefix, relPath, rows);
    }
  });

  return rows;
}

function renderTree(files) {
  const tree = buildTree(files);
  const rows = collectTreeEntries(tree);

  const annotatedRows = rows.filter((row) => row.description);
  const commentColumn = annotatedRows.reduce(
    (max, row) => Math.max(max, row.label.length + 2),
    30,
  );

  const lines = ["."];
  for (const { label, description } of rows) {
    if (description) {
      lines.push(`${label.padEnd(commentColumn)}# ${description}`);
    } else {
      lines.push(label);
    }
  }

  return lines.join("\n");
}

function updateReadme(repoRoot) {
  const readmePath = path.join(repoRoot, "README.md");
  const current = fs.readFileSync(readmePath, "utf8");

  const startIndex = current.indexOf(START_MARKER);
  const endIndex = current.indexOf(END_MARKER);

  if (startIndex === -1 || endIndex === -1 || endIndex < startIndex) {
    throw new Error(
      `README.md must contain ${START_MARKER} followed by ${END_MARKER}.`,
    );
  }

  const eol = current.includes("\r\n") ? "\r\n" : "\n";
  const files = getTrackedFiles(repoRoot);
  const treeBlock = renderTree(files).replace(/\n/g, eol);

  const replacement = [
    START_MARKER,
    "```text",
    treeBlock,
    "```",
    END_MARKER,
  ].join(eol);

  const updated =
    current.slice(0, startIndex) +
    replacement +
    current.slice(endIndex + END_MARKER.length);

  if (updated === current) {
    console.log("README.md project structure is already up to date.");
    return;
  }

  fs.writeFileSync(readmePath, updated, "utf8");
  console.log(`Updated README.md project structure (${files.length} tracked files).`);
}

updateReadme(getRepoRoot());
