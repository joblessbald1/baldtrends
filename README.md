# BALDTRENDS

Track what is trending worldwide, viral discussions, news headlines, and public figures across **10 languages** (`English`, `हिन्दी`, `മലയാളം`, `தமிழ்`, `Español`, `Français`, `中文`, `العربية`, `Português`, `日本語`) — with **no social media login required**.

Built by **BaldToaster** · Contact: `joblessbald1@gmail.com`

---

## 📱 How to Download & Install on Your Android Phone

Follow these steps to install **BALDTRENDS** from GitHub:

1. **Open this repository** in your phone's browser (Chrome, Brave, Firefox, etc.).
2. **Download the APK file:**
   - **From Releases (easiest):** Tap **Releases** on the repo page, pick the latest version, and tap the `.apk` file to download it.
   - **From Actions (latest build):** Tap the **Actions** tab → open the latest green **Build BALDTRENDS Debug APK** run → scroll down to **Artifacts** → tap **baldtrends-debug-apk** to download the `.zip`, then unzip it to get `app-debug.apk`. *(Note: GitHub requires you to be signed into a free GitHub account to download Actions artifacts.)*
3. **Allow unknown apps:**
   - Tap the downloaded `.apk` file in your notification shade or **Files / Downloads** app.
   - If Android asks *"For your security, your phone is not allowed to install unknown apps from this source"*, tap **Settings** → turn **Allow from this source** **ON** → go back.
4. **Install the app:**
   - Tap **Install**.
   - If **Google Play Protect** shows *"Unrecognized app"* or *"App scan recommended"*, tap **More details** → **Install anyway**.
5. **Open BALDTRENDS:**
   - Pick your preferred language on the first screen — the UI and live feeds adapt to the language you choose.

> **Tip for future updates:** If you later switch from a debug build to a release build signed with a different key, uninstall the old app once before installing the new APK.

---

## 🌐 HTML / Web Version

A standalone single-file HTML version of BALDTRENDS is included in **`web/index.html`**.

- **Open online (GitHub Pages):** In your GitHub repo, go to **Settings → Pages → Build and deployment → Source: GitHub Actions**. Once the **Deploy BALDTRENDS Web (HTML)** workflow runs, your live HTML version will be available at `https://<your-username>.github.io/<your-repo-name>/`.
- **Open directly on your phone or PC:** Download `web/index.html` and open it in any modern browser.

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

## 🛠 GitHub Actions Workflows

- **`.github/workflows/build-apk.yml`** — Automatically builds `app-debug.apk` on pushes to `main`/`master` (or manually via **Run workflow**).
- **`.github/workflows/deploy-web.yml`** — Automatically publishes `web/index.html` to GitHub Pages on pushes to `main`/`master` (or manually via **Run workflow**).

> **Note for public APK distribution:** A debug APK uses Firebase Debug App Check and a generated debug keystore unless you preserve one. For a fully public release APK where **Google Sign-In** and **live Firebase AI translation** work on everyone's phone out of the box, build a signed **release** APK using a private upload keystore stored in GitHub Secrets and register that keystore's SHA-1 and SHA-256 fingerprints in Firebase.

---

## 📄 Disclaimer

BALDTRENDS aggregates publicly available RSS/JSON feeds and Wikipedia summaries for informational purposes only. Restricted social platforms without unrestricted public APIs are clearly labeled as inferred from news coverage.
