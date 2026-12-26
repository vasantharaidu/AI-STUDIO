# Isolated Database Blueprint — AI Studio Dashboard

This app is configured with **strict database isolation** so creating, testing, or updating it **never affects other apps** or any shared pooled database.

## Isolation Details
- **App Name:** AI Studio Dashboard
- **Stack:** Web App
- **Database Engine:** Separate Firestore Database / Project (FREE SPARK)
- **Unique Database ID / Namespace:** `app_ai_studio_dashboar_8f93`
- **Dedicated Target / Project ID:** *(Configure your own separate project ID or host before launch)*
- **Environment Key:** `FIREBASE_DATABASE_ID`

## Why Separate?
Uses its own Firebase project or named Firestore DB ID so rules, users & data stay completely isolated.

## Safe Rules for This App
1. Never write records to a shared global root collection or pooled default DB.
2. Prefix all local DB files, tables, and cache keys with `app_ai_studio_dashboar_8f93`.
3. Keep separate API keys, `google-services.json`, and security rules per app.
4. When deploying to production, verify `FIREBASE_DATABASE_ID` points only to this app's instance.