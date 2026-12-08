import { readFileSync, writeFileSync, readdirSync } from "node:fs";
import { createRequire } from "node:module";
import { resolve, join } from "node:path";

const require = createRequire(import.meta.url);
const searchPaths = process.env.OPENUI_TOOLS_MODULES ? [process.env.OPENUI_TOOLS_MODULES] : [process.cwd()];
const langCorePath = require.resolve("@openuidev/lang-core", { paths: searchPaths });
const { createParser, createStreamingParser, generateSystemPrompt } = await import(langCorePath);

const rootDir = resolve(process.cwd());
const specPath = join(rootDir, "app/src/main/assets/openui-spec.json");
const spec = JSON.parse(readFileSync(specPath, "utf8"));

const examples = [
  `root = Stack([hdr, timer, list, actions])
hdr = Header("OS Exam Study Schedule", "25-minute deep work blocks + persistent checklist", "STUDY")
timer = Timer("os_timer", "Deep Study Block", 1500, false)
list = Checklist("os_tasks", "Revision Tasks", [t1, t2], true)
t1 = ChecklistItem("p1", "Review paging & TLB", false)
t2 = ChecklistItem("p2", "Practice Banker's algorithm", false)
actions = Row([saveBtn])
saveBtn = Button("Save Schedule", @Save("OS Exam Study Schedule"), "primary")`,
  `root = Stack([hdr, w, card, stayCard, itinerary, btn])
hdr = Header("Weekend in Goa", "Budget itinerary under ₹10,000", "TRAVEL")
w = WeatherChip("Panaji", 29, "Clear (seasonal avg)")
card = Card([b1, b2, bNote], "Budget Breakdown")
b1 = BudgetBar("Hostel & Stay (2 nights)", 3200, 10000, "₹")
b2 = BudgetBar("Food, Scooter & Bus", 6000, 10000, "₹")
bNote = Text("Offline cost estimates — confirm live fares before booking.", "muted")
stayCard = Card([h1], "Recommended Stays (Estimates)")
h1 = HotelCard("Vagator Hostel", "North Goa", "₹1,400/nt", "4.6", true)
itinerary = Tabs([d1])
d1 = TabItem("Day 1", [d1s])
d1s = Steps([StepItem("Morning — Chapora Fort", "Rent a scooter near Mapusa and ride up early.")])
btn = Button("Extend to 3 days", @ToAssistant("Extend this Goa trip to 3 days"), "secondary")`,
  `root = Stack([hdr, infoRow, noteCard, actions])
hdr = Header("Quick Note", "Saved locally in BurnOS", "NOTES")
infoRow = Row([Chip("Editable", "accent")])
noteCard = NoteCard("quick_note_1", "Project Ideas", "1. Draft native OpenUI spec\\n2. Review Roborazzi snapshots", "IDEAS", true)
actions = Row([saveBtn])
saveBtn = Button("Save Note", @Save("Quick Note"), "primary")`,
  `root = Stack([hdr, noticeRow, carousel, caveat])
hdr = Header("Popular Anime Picks", "Live current-year chart data is unavailable without web search", "MEDIA")
noticeRow = Row([Chip("Model Knowledge Only", "warning"), Chip("Not Live 2026 Data", "neutral")])
carousel = PosterCarousel([p1])
p1 = PosterItem("frieren", "Frieren: Beyond Journey's End", "28 eps • Madhouse", "9.3", null, "An elven mage reflects on mortality and companionship after defeating the Demon King.")
caveat = Text("I do not have live web access to verify this year's real-time rankings. Above are acclaimed series from model knowledge.", "muted")`,
];

const additionalRules = [
  "Today is {{CURRENT_DATE}}.",
  "Respond with pure OpenUI Lang only — no markdown prose outside the program.",
  "Always set root = Stack([...]) and emit Header(...) as the first child so the screen skeleton streams first.",
  "Use ONLY the declared components: Stack, Row, Card, Header, Text, Chip, Button, Checklist, NoteCard, Timer, PosterCarousel, DetailSheet, BudgetBar, WeatherChip, HotelCard, TabItem, Tabs, Steps, Quiz.",
  "All arguments are strictly positional in signature order; pass null for skipped middle optional arguments.",
  "List arguments ALWAYS use [...] brackets even for one element.",
  "Put TabItem(...) children directly inside Tabs([...]).",
  "Give Checklist and NoteCard stable lowercase snake_case string ids.",
  "Only use allowed actions: @Save(title?), @StartTimer(durationSeconds, label), @Toggle(key, value), @ToAssistant(prompt), and @OpenUrl(httpsUrl).",
  "Honesty rule: you have NO live web search or real-time API tools. If asked for current-year rankings (e.g. top anime this year), live weather, or live hotel prices, state clearly in Header subtitle / Chip(\"Model Knowledge Only\", \"warning\") / muted Text that live current data cannot be verified, and set isEstimate = true on HotelCard.",
  "Layout rule: keep narrative Text(...) concise and separate from interactive Cards. Put related BudgetBars or HotelCards inside Card([...], title).",
];

const fullPrompt = generateSystemPrompt({
  library: spec,
  promptOptions: {
    preamble:
      "You are BurnOS, a native Android Generative-UI mobile agent. Every user request builds an interactive native mini-app—never a chat bubble.",
    examples,
    additionalRules,
  },
});

const cloudPrompt = generateSystemPrompt({
  cloud: true,
  library: spec,
  promptOptions: {
    preamble:
      "You are BurnOS, a native Android Generative-UI mobile agent. Every user request builds an interactive native mini-app—never a chat bubble.",
    examples,
    additionalRules,
  },
});

writeFileSync(join(rootDir, "app/src/main/assets/openui-prompt-full.txt"), fullPrompt, "utf8");
writeFileSync(join(rootDir, "app/src/main/assets/openui-prompt-cloud.txt"), cloudPrompt, "utf8");
console.log(`Generated openui-prompt-full.txt (${fullPrompt.length} chars) and openui-prompt-cloud.txt (${cloudPrompt.length} chars).`);

// Validate all 4 Offline Showcase programs against the real exported LibrarySpec
const showcaseDir = join(rootDir, "app/src/main/assets/showcase");
const parser = createParser(spec.schema, spec.root);
const files = readdirSync(showcaseDir).filter((f) => f.endsWith(".openui")).sort();

if (files.length < 4) {
  console.error(`Expected at least 4 showcase .openui files, found ${files.length}: ${files.join(", ")}`);
  process.exit(1);
}

let failed = false;
for (const file of files) {
  const src = readFileSync(join(showcaseDir, file), "utf8");
  const result = parser.parse(src);
  const ok =
    result.root !== null &&
    !result.meta.incomplete &&
    result.meta.errors.length === 0 &&
    result.meta.unresolved.length === 0 &&
    result.meta.orphaned.length === 0;

  if (!ok) {
    failed = true;
    console.error(`FAIL ${file}:`, JSON.stringify(result.meta, null, 2));
  } else {
    // Also verify streaming parser converges across small irregular chunks
    const sp = createStreamingParser(spec.schema, spec.root);
    let offset = 0;
    let step = 1;
    let last;
    while (offset < src.length) {
      const len = (step % 13) + 1;
      offset = Math.min(src.length, offset + len);
      last = sp.set(src.slice(0, offset), offset === src.length);
      step++;
    }
    if (!last || last.root === null || last.meta.errors.length > 0) {
      failed = true;
      console.error(`FAIL streaming ${file}:`, JSON.stringify(last?.meta, null, 2));
    } else {
      console.log(`PASS ${file} (${result.meta.statementCount} statements, ${step - 1} stream chunks)`);
    }
  }
}

if (failed) {
  process.exit(1);
}
