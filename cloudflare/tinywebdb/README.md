# CapForge TinyWebDB

A TinyWebDB server for Cloudflare Workers. CapForge Studio's TinyWebDB
component talks to it in place of the old MIT demo service. The data is kept in
a Workers KV namespace of your Cloudflare account and is never stored on
GitHub. The free Workers plan is enough for small apps.

## Security

- Every request needs an access key: the component's **ApiKey** property.
- Each key has its own space. Data is stored under a SHA-256 hash of the key,
  so an app can never read another app's data, and the key itself is never
  stored.
- Without `ALLOWED_KEYS`, any key of 20 or more characters gets its own space.
  With `ALLOWED_KEYS` (a secret, keys separated by commas), only those keys work.
  `READONLY_KEYS` lists keys that may only read.
- Requests without a key are refused (`ALLOW_NO_KEY = "false"`).
- Only POST, size limits on tags (512 characters) and values (512 KB), and a
  rate limit of 120 requests a minute per key.
- A key inside an app can be extracted by someone who takes the app apart.
  Use a different long random key for each app, and do not keep secrets of
  other people in TinyWebDB.

## Deploy from GitHub

1. In Cloudflare, create an API token with the **Edit Cloudflare Workers**
   template, and copy your account ID.
2. In this repository's settings, add the secrets `CLOUDFLARE_API_TOKEN` and
   `CLOUDFLARE_ACCOUNT_ID`.
3. Run the **Deploy CapForge TinyWebDB** workflow. Its summary shows the
   address to use as **ServiceURL**.

## Deploy from your computer

```
cd cloudflare/tinywebdb
npx wrangler login
npx wrangler kv namespace create capforge-tinywebdb-data
# put the printed id in wrangler.toml
npx wrangler deploy
```

## Protocol

| Command | Form fields | Answer |
| --- | --- | --- |
| `POST /storeavalue` | `tag`, `value`, `key` | `["STORED", tag, value]` |
| `POST /getvalue` | `tag`, `key` | `["VALUE", tag, value]` (`""` when missing) |
| `POST /deletevalue` | `tag`, `key` | `["DELETED", tag]` |

The key can also be sent in the `X-CapForge-Key` header.
