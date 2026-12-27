<div align="center">

<img src="screenshots/banner.png" width="100%" alt="U Copy Banner" />

# U Copy

<p align="center">
  <a href="https://github.com/umarninja13-pro/UCopy/releases">
    <img src="https://img.shields.io/badge/Release-v1.3.0-blue?style=for-the-badge&logo=github" alt="Release" />
  </a>
  <br />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-Apache%202.0-blue?style=for-the-badge" alt="License" />
  </a>
  <br />
  <a href="#">
    <img src="https://img.shields.io/badge/Platform-Android%207.0%2B-green?style=for-the-badge&logo=android" alt="Platform" />
  </a>
</p>

**A fast, beautiful and completely private offline notes, to-do and clipboard manager for Android, now with a PIN and fingerprint protected Vault.**

> ⚠️ **Note:** This project is actively maintained. If you find any bugs or have feature requests, please report them in the [Issues](https://github.com/umarninja13-pro/UCopy/issues) section.

<div align="center">
  <br />
  <a href="https://github.com/umarninja13-pro/UCopy/releases/latest">
    <img src="https://img.shields.io/badge/Download-APK-brightgreen?style=for-the-badge&logo=github" alt="Download APK" />
  </a>
</div>

</div>

---

## 📖 About U Copy

U Copy is your daily driver for notes, to-do lists and clipboard history. It is built to be **100% offline, private and fast**. Your data never leaves your device: no servers, no tracking, no internet required.

The app is designed with **Material 3 Expressive**: rounded panels, cookie-shaped icon badges, smooth motion and a clean Midnight colour palette. Write in Markdown with a live Preview, attach images and files, keep private notes in the **Vault**, and manage tasks from a dedicated tab or from your home screen.

## ✨ Key Features

### 🧭 Navigation and Home
- **Bottom navigation:** Notes, Tasks, Vault, Labels and Settings, with a simple slide transition between tabs.
- **Collapsing large titles** and a rounded content panel on every screen.
- **Expressive FAB menu:** tap the + button to get Quick note, Paste from clipboard and Blank note.
- **Multi-select:** long-press any note to select several and share, export, pin or delete them.
- **Four view densities:** Compact, Comfortable, Grid and Detailed.

### 🔒 Vault (private notes)
- **Locked notes** are encrypted on your device with **AES-GCM**, using a key derived from your PIN with **PBKDF2**.
- **Simple PIN screen** with a numeric keypad, shaped to match your chosen icon badge.
- **Fingerprint unlock** using `androidx.biometric`. If the phone has no fingerprint hardware, the option is not shown. If you skipped it the first time, tap the fingerprint icon in the Vault tab to turn it on later.
- **Change PIN** at any time. All locked notes are re-encrypted with the new PIN.
- The Vault stays unlocked while you use the app and **locks again when you close it**.
- Lock any note from its ⋮ menu, or create a private note directly from the Vault tab.

### 📝 Notes and Editor
- **Edit and Preview** with rich **Markdown** (bold, italics, lists, checklists, quotes, code blocks, headings).
- **Image attachments** that fill the screen width in Preview.
- **File attachments** shown as simple links.
- **Note links:** link one note to another.
- **Templates** to start new notes faster.
- **Undo / Redo** while editing long notes.
- **Full-text search** across all notes (Room FTS), plus in-note search.
- **Auto-save** while you type.

### ✨ AI Co-Pilot (offline)
- Paste text and organize it with tools such as **Summary**, **Clean up** and **Bullets**.
- Works **entirely on your device**: no internet needed.

### ☑️ Tasks
- A dedicated **Tasks** tab with interactive checklists, drag-and-drop reordering and a progress indicator.
- To-do **home screen widget** to tick off tasks without opening the app.

### 🎨 Design and Themes
- **Four design modes:** Default, Notebooks, Simple and Sticky.
- **Card options:** turn Markdown preview, HTML preview and animations on or off.
- **Midnight colour palette** by default, with optional **Dynamic Color** (Material You) on Android 12+.
- **Light, Dark, AMOLED, System** and **Time-based** themes.
- **Icon badge shapes:** choose a cookie shape in Settings and every icon background in the app follows it.
- **English and Urdu (اردو)** with RTL support.

### 📱 Widgets
- **Note widget:** pin any note to your home screen with live Markdown rendering.
- **Todo widget:** tick tasks directly from the home screen.
- **Sticker widget:** custom text stickers with fonts, colours and outlines.

### 📥 Import, 📤 Export and Backup
- **Import** from Google Keep, Notion, Evernote (ENEX), Apple Notes, TXT, HTML, Markdown, CSV, JSON, XML and ZIP.
- **Export** notes as JSON, ZIP, TXT, HTML, PDF, Markdown, CSV or an **Image (PNG)**. Images in notes are included in PDF, HTML, Markdown and PNG exports.
- **JSON backup** includes attached images and files (up to 16 MB of embedded files).
- **Auto backup** and a **Recycle Bin** with an auto-delete timer.

### 📋 Clipboard
- **Smart clipboard listener:** detects text you copy in the background and offers to save it.
- **Paste as note** from the FAB menu.

---

## 📸 Screenshots

### 🎨 Design Modes
<p align="center"><img src="screenshots/design-modes.png" width="100%" alt="Default, Notebooks, Simple and Sticky designs" /></p>

### 📝 Editor and AI Co-Pilot
<p align="center"><img src="screenshots/editor.png" width="100%" alt="Markdown editing, preview and AI Co-Pilot" /></p>

### 🔒 Vault
<p align="center"><img src="screenshots/vault.png" width="100%" alt="Vault setup, PIN unlock and private notes" /></p>

### ☑️ Tasks and Widgets
<p align="center"><img src="screenshots/tasks-widgets.png" width="100%" alt="Tasks tab and note widget" /></p>

### 🛠️ Data Management
<p align="center"><img src="screenshots/data.png" width="100%" alt="Import, backup and clipboard listener" /></p>

### 🌈 Customization
<p align="center"><img src="screenshots/personalize.png" width="100%" alt="Design picker, labels, themes and icon shapes" /></p>

---

## 🛠️ Tech Stack

- **Language:** Kotlin
- **UI Toolkit:** Jetpack Compose with Material 3 Expressive
- **Architecture:** MVVM (Model-View-ViewModel)
- **Asynchronous Programming:** Kotlin Coroutines and Flow
- **Data Persistence:** Room (with FTS full-text search), DataStore (Preferences), Kotlinx.serialization (JSON)
- **Security:** AES-GCM, PBKDF2, Android Keystore, `androidx.biometric`
- **Markdown Parsing:** Markwon
- **Build System:** Gradle (Kotlin DSL) with a version catalog
- **Min SDK:** 24 (Android 7.0)

## 🚀 Getting Started

To build this project locally, you need Android Studio or AndroidIDE.

1. Clone the repository:
   git clone https://github.com/umarninja13-pro/UCopy.git
2. Open the project in Android Studio.
3. Sync the Gradle files.
4. Build and run on your emulator or physical device.

## 👨‍💻 Meet the Developer

**Umar Khatab**
I love building clean, fast, and offline-first Android apps. U Copy is my personal project to make clipboard and note management effortless, secure, and beautiful.

- 📧 Email: [umarninja13@gmail.com](mailto:umarninja13@gmail.com)
- 📱 Need a custom app? Reach out for a quote!

## ☕ Support Development

If you find U Copy useful and want to support its development, consider donating!

[![Donate](https://img.shields.io/badge/Donate-Support%20Us-blue.svg?style=for-the-badge&logo=ko-fi)](https://umarninja13-pro.github.io/donation-page/)

## 📄 License

This project is licensed under the Apache License 2.0. See the [LICENSE](LICENSE) file for more details.

---
<div align="center">
Made with ❤️ by Umar Khatab
</div>
