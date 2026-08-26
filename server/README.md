# AI search endpoint

The AI tab sends a phrase here and gets a YouTube link back. The Groq keys
live on this server and never reach the phone.

## Why not put the keys in the app

An APK is a zip file. Anything shipped inside it — a constant, a `BuildConfig`
field, an obfuscated string — can be read by unzipping the file and running
`strings` on it. Public repos get scraped by bots that look for exactly this,
so an embedded key is usually spent within a day and the bill lands on
whoever owns the account.

Keeping the key server-side also means it can be rotated without shipping a
new APK.

## Install

1. Copy `ai-search/route.ts` into the landing-page repo (`Albis0/yt2mp`) at:

   ```
   app/api/ai-search/route.ts
   ```

2. In the Render dashboard for that service, add an environment variable:

   ```
   GROQ_API_KEYS = gsk_first...,gsk_second...
   ```

   Comma-separated, no quotes, no spaces needed. Two or more keys are used in
   order — when one hits its quota the next is tried, so the feature stays up.

   **Do not commit this value.** It belongs in the dashboard only.

3. Deploy. Check it with:

   ```
   curl -X POST https://<your-domain>/api/ai-search \
     -H 'content-type: application/json' \
     -d '{"query":"never gonna give you up"}'
   ```

   Expected:

   ```json
   {"url":"https://www.youtube.com/watch?v=dQw4w9WgXcQ","query":"..."}
   ```

4. In the app: Settings → AI search → paste `https://<your-domain>`
   (just the origin — the app appends `/ai-search` itself).

   Leave it empty and the AI tab stays switched off with a plain notice
   rather than an error.

## Contract

The app depends on exactly this shape, so keep it if you rewrite the server.

**Request**

```
POST {endpoint}/ai-search
{ "query": "the words the user typed" }
```

**Success**

```
200 { "url": "https://www.youtube.com/watch?v=..." }
```

**Failure** — the message is shown to the user as-is, so keep it plain and
free of jargon.

```
4xx/5xx { "error": "short sentence a non-technical person understands" }
```

The app only reads `url` and `error`. Anything else is ignored, so extra
fields are safe to add.

## Notes

- Model IDs get retired. The route asks Groq which models it currently serves
  and picks the first one it recognises, so a deprecation doesn't take the
  feature down.
- The YouTube lookup uses the public results page, so it needs no second API
  key. If that ever breaks, swapping in the YouTube Data API only changes
  `firstYouTubeHit`.
- Runs on the edge runtime — no cold-start penalty worth worrying about.

## If a key leaks anyway

Rotate it in the Groq console immediately; a leaked key cannot be un-leaked.
Any key that has been pasted into a chat, a screenshot, or a commit should be
treated as already public.
