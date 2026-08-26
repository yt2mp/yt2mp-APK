/**
 * POST /api/ai-search
 *
 * Turns a phrase like "that song from the shrek intro" into a YouTube link.
 *
 * This lives on the server for one reason: the Groq keys stay here. An APK is
 * a zip file, so anything shipped inside the app is public — a key embedded
 * there gets scraped and the quota is gone in a day, billed to whoever owns it.
 *
 * Drop this file into the landing-page repo at:
 *     app/api/ai-search/route.ts
 *
 * and set GROQ_API_KEYS in the Render dashboard (comma-separated, no quotes):
 *     GROQ_API_KEYS=gsk_first...,gsk_second...
 *
 * Never commit the keys — they belong in the dashboard, not in git.
 */

export const runtime = "edge";

const GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
const GROQ_MODELS_URL = "https://api.groq.com/openai/v1/models";

/** Preference order. The first one Groq still serves is used. */
const PREFERRED_MODELS = [
  "llama-3.1-8b-instant",
  "openai/gpt-oss-20b",
  "llama-3.3-70b-versatile",
  "gemma2-9b-it",
];

const SYSTEM_PROMPT =
  "You turn a description of a song or video into a short YouTube search query. " +
  "Reply with the query only — no quotes, no explanation, no punctuation at the end. " +
  "Keep it under 12 words. If the description already names a song and artist, " +
  "just return those.";

function keys(): string[] {
  return (process.env.GROQ_API_KEYS ?? "")
    .split(",")
    .map((k) => k.trim())
    .filter(Boolean);
}

function json(body: unknown, status: number) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "content-type": "application/json",
      // The app is not a browser origin, but keep this permissive so a web
      // build could call it too.
      "access-control-allow-origin": "*",
    },
  });
}

export async function OPTIONS() {
  return new Response(null, {
    status: 204,
    headers: {
      "access-control-allow-origin": "*",
      "access-control-allow-methods": "POST, OPTIONS",
      "access-control-allow-headers": "content-type",
    },
  });
}

/**
 * Model IDs get retired, so the list above is a preference rather than a
 * promise. Ask Groq what it actually serves and take the first match.
 */
let cachedModel: { id: string; at: number } | null = null;

async function pickModel(key: string): Promise<string> {
  if (cachedModel && Date.now() - cachedModel.at < 3_600_000) {
    return cachedModel.id;
  }
  try {
    const res = await fetch(GROQ_MODELS_URL, {
      headers: { authorization: `Bearer ${key}` },
    });
    if (res.ok) {
      const body = (await res.json()) as { data?: Array<{ id: string }> };
      const available = new Set((body.data ?? []).map((m) => m.id));
      const found = PREFERRED_MODELS.find((m) => available.has(m));
      if (found) {
        cachedModel = { id: found, at: Date.now() };
        return found;
      }
    }
  } catch {
    // fall through to the default
  }
  return PREFERRED_MODELS[0];
}

async function askGroq(key: string, query: string): Promise<string | null> {
  const model = await pickModel(key);

  const res = await fetch(GROQ_URL, {
    method: "POST",
    headers: {
      authorization: `Bearer ${key}`,
      "content-type": "application/json",
    },
    body: JSON.stringify({
      model,
      temperature: 0.2,
      max_tokens: 40,
      messages: [
        { role: "system", content: SYSTEM_PROMPT },
        { role: "user", content: query },
      ],
    }),
  });

  // 429 is a spent quota and 401 a dead key — both mean "try the next one".
  if (res.status === 429 || res.status === 401 || res.status === 403) {
    return null;
  }
  if (!res.ok) {
    throw new Error(`groq ${res.status}`);
  }

  const body = (await res.json()) as {
    choices?: Array<{ message?: { content?: string } }>;
  };
  const text = body.choices?.[0]?.message?.content?.trim();
  return text && text.length > 0 ? text : null;
}

/**
 * Resolves a search phrase to a watch URL without an API key, using the same
 * public endpoint the site itself calls.
 */
async function firstYouTubeHit(searchQuery: string): Promise<string | null> {
  const res = await fetch(
    `https://www.youtube.com/results?search_query=${encodeURIComponent(searchQuery)}`,
    {
      headers: {
        // Without a normal UA YouTube serves a consent wall instead of results.
        "user-agent":
          "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
          "(KHTML, like Gecko) Chrome/122.0 Safari/537.36",
        "accept-language": "en-US,en;q=0.9",
      },
    },
  );
  if (!res.ok) return null;

  const html = await res.text();
  const match = html.match(/"videoId":"([A-Za-z0-9_-]{11})"/);
  return match ? `https://www.youtube.com/watch?v=${match[1]}` : null;
}

export async function POST(request: Request) {
  const available = keys();
  if (available.length === 0) {
    return json({ error: "Search isn't set up yet." }, 503);
  }

  let query: string;
  try {
    const body = (await request.json()) as { query?: unknown };
    query = typeof body.query === "string" ? body.query.trim() : "";
  } catch {
    return json({ error: "Couldn't read that request." }, 400);
  }

  if (!query) {
    return json({ error: "Type what you're looking for first." }, 400);
  }
  if (query.length > 300) {
    return json({ error: "That's a bit long — try a shorter description." }, 400);
  }

  // Walk the keys so one exhausted quota doesn't take the feature down.
  let searchQuery: string | null = null;
  let lastFailure: unknown = null;

  for (const key of available) {
    try {
      searchQuery = await askGroq(key, query);
      if (searchQuery) break;
    } catch (e) {
      lastFailure = e;
    }
  }

  if (!searchQuery) {
    if (lastFailure) {
      return json({ error: "Search isn't working right now. Try again in a bit." }, 502);
    }
    return json({ error: "Search is busy right now. Try again in a few minutes." }, 429);
  }

  let url: string | null = null;
  try {
    url = await firstYouTubeHit(searchQuery);
  } catch {
    url = null;
  }

  if (!url) {
    return json({ error: "Couldn't find anything for that. Try different words." }, 404);
  }

  return json({ url, query: searchQuery }, 200);
}
