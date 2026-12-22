# BALDTRENDS

Track what is trending worldwide, viral discussions, news headlines, and public figures across **10 languages** (`English`, `हिन्दी`, `മലയാളം`, `தமிழ்`, `Español`, `Français`, `中文`, `العربية`, `Português`, `日本語`) — with **no social media login required**.

Built by **BaldToaster** · Contact: `joblessbald1@gmail.com`

---

## ⬇️ Download Now (Easy)

- **📱 Android APK (no login needed):** Go to the **Releases** tab on the right (or top on mobile) → tap **BALDTRENDS Latest APK** → tap **`BALDTRENDS.apk`** to download directly!
- **🌐 HTML Web Version:** Open [`web/index.html`](./web/index.html) or visit the live GitHub Pages site once enabled in **Settings → Pages → Source: GitHub Actions**.

---

## 📱 How to Install on Your Android Phone (1 Minute)

1. Tap the **Releases** tab on this repository page.
2. Under **BALDTRENDS Latest APK**, tap **`BALDTRENDS.apk`** to download it directly *(no zip file, no GitHub account needed)*.
3. Open your downloaded **`BALDTRENDS.apk`** file from notifications or your **Downloads / Files** app.
4. If Android says *"not allowed to install unknown apps"*, tap **Settings** → turn **Allow from this source** **ON** → go back.
5. Tap **Install**. If **Google Play Protect** shows *"Unrecognized app"*, tap **More details** → **Install anyway**.
6. Open **BALDTRENDS** and pick your language on the first screen — everything adapts to the language you choose!

> **Note:** If you ever switch between a debug APK and a separately signed release APK later, uninstall the old one first before installing the new one.

---

## 🌐 HTML / Web Version

A standalone single-file HTML version of BALDTRENDS is included in **`web/index.html`**.

- **Host online for free (GitHub Pages):** Go to **Settings → Pages → Build and deployment → Source: GitHub Actions**. Once the **Deploy BALDTRENDS Web (HTML)** workflow runs, your live link will be `https://<your-username>.github.io/<your-repo-name>/`.
- **Use offline:** Download `web/index.html` and open it in any phone or desktop browser.

---

## ✨ Features

- **10 Full Languages** with live translation across trends, news, discussions, briefings, and saved items (including RTL layout for Arabic).
- **Live Public Sources:** Google Trends RSS, Google News RSS, Hacker News API, Reddit JSON feeds, and Wikipedia summaries.
- **World Explorer:** Compare trends across countries and platforms side by side.
- **Cross-Platform Compare & Search:** Track topics across Reddit, YouTube, Instagram, TikTok, X, Tech, Gaming, Memes, and more.
- **Daily Briefing & Notifications:** Optional local daily briefing alerts.
- **Bring Your Own Gemini Key (Optional):** Add your own Gemini API key (encrypted locally on-device with Android Keystore) for grounded trend explanations.
- **Custom RSS / JSON Feeds:** Add your own extra public feeds.

---

## 🛠 GitHub Actions (Automatic Builds)

- **`.github/workflows/build-apk.yml`** — Automatically builds **`BALDTRENDS.apk`** and publishes it directly to the **Releases** tab on every push to `main`/`master`.
- **`.github/workflows/deploy-web.yml`** — Automatically publishes `web/index.html` to GitHub Pages.

> **Tip for public distribution:** A debug APK uses Firebase Debug App Check and a debug keystore. For a fully public release APK where **Google Sign-In** and **live Firebase AI translation** work on everyone's phone out of the box, build a signed **release** APK with a private upload keystore stored in GitHub Secrets and register its SHA-1/SHA-256 fingerprints in Firebase.

---

## 📄 Disclaimer

BALDTRENDS aggregates publicly available RSS/JSON feeds and Wikipedia summaries for informational purposes only. Restricted social platforms without unrestricted public APIs are clearly labeled as inferred from news coverage.
