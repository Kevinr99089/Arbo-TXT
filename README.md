<div align="center">

<img src="docs/icon.png" alt="Arbo TXT icon" width="140">

# Arbo TXT

**List every folder and file of a drive in a single `.txt`, straight from your Android phone.**

*"Arbo" is short for "arborescence", the French word for a folder tree.*

⬇️ **[Download the latest version](https://github.com/Kevinr99089/Arbo-TXT/releases/latest)**

</div>

---

## 🌍 Choose your language

<details>
<summary><b>🇬🇧 English</b></summary>

Arbo TXT scans a storage and writes its whole content as a tree in a text file, with the details you choose for each item. It only reads: nothing is ever changed on the scanned drives. No root, no ads, no internet access. The app itself is in French only for now.

<img src="docs/screenshot.png" alt="Screenshot of the app after a scan" width="320"> <img src="docs/columns.png" alt="Window for choosing and ordering the details" width="320">

### How to use it

1. [Download the APK](https://github.com/Kevinr99089/Arbo-TXT/releases/latest) and install it.
2. Choose what to scan:
   - **Stockage interne (tout)**: the whole internal storage
   - **Disque externe (OTG, SD, USB)**: an external drive, SD card or USB stick
   - **Choisir un dossier**: a single folder
3. Tick **Inclure les fichiers cachés** if you also want hidden files (names starting with a dot).
4. Tap **Infos affichées** to choose the details to show and their order: date, size, exact size in bytes, share of the total, type, folder contents and full path. You can change them after a scan, without scanning again.
5. When the scan is done, tap **Enregistrer .txt** to save the file, or **Copier tout** to copy the text.

### Good to know

- You need Android 11 or later.
- To scan the internal storage, Android asks you to allow access to all files.
- The details are lined up in columns: open the file with a fixed-width font, as in Windows Notepad, to keep them straight.
- A folder's size is the total of the files listed inside it.
- The app only sees drives that Android has mounted. If yours does not show up, your phone may not support its format.
- The on-screen preview stops at 300 lines, but the saved file is complete.
- Very long lists are too big for the Android clipboard: save the file instead.
- Something wrong? Please report it in the [Issues](https://github.com/Kevinr99089/Arbo-TXT/issues).

</details>

<details>
<summary><b>🇫🇷 Français</b></summary>

Arbo TXT parcourt un stockage et écrit tout son contenu sous forme d'arborescence dans un fichier texte, avec les informations de votre choix pour chaque élément. L'application ne fait que lire : rien n'est jamais modifié sur les disques scannés. Sans root, sans publicité, sans accès à Internet.

<img src="docs/screenshot.png" alt="Capture de l'application après un scan" width="320"> <img src="docs/columns.png" alt="Fenêtre de choix et d'ordre des informations" width="320">

### Utilisation

1. [Téléchargez l'APK](https://github.com/Kevinr99089/Arbo-TXT/releases/latest) et installez-le.
2. Choisissez ce que vous voulez scanner : **Stockage interne (tout)**, **Disque externe (OTG, SD, USB)** ou **Choisir un dossier**.
3. Cochez **Inclure les fichiers cachés** si vous voulez aussi ceux dont le nom commence par un point.
4. Touchez **Infos affichées** pour choisir les informations à afficher et leur ordre : date, poids, poids exact en octets, part du total, type, contenu des dossiers et chemin complet. Vous pouvez les changer après un scan, sans le relancer.
5. Une fois le scan terminé, touchez **Enregistrer .txt** pour créer le fichier, ou **Copier tout** pour copier le texte.

### Bon à savoir

- Il faut Android 11 ou plus récent.
- Pour scanner le stockage interne, Android vous demande d'autoriser l'accès à tous les fichiers.
- Les informations sont alignées en colonnes : ouvrez le fichier avec une police à largeur fixe, comme dans le Bloc-notes de Windows, pour qu'elles restent droites.
- Le poids d'un dossier est le total des fichiers listés à l'intérieur.
- L'application ne voit que les disques montés par Android. Si le vôtre n'apparaît pas, votre téléphone ne prend peut-être pas en charge son format.
- L'aperçu à l'écran s'arrête à 300 lignes, mais le fichier enregistré est complet.
- Les très longues listes sont trop grosses pour le presse-papiers d'Android : enregistrez plutôt le fichier.
- Un problème ? Signalez-le dans les [Issues](https://github.com/Kevinr99089/Arbo-TXT/issues).

</details>

## For developers

- **Build**: with Java 17 or later and the Android SDK 35, run `./gradlew assembleRelease`. The APK is created in `app/build/outputs/apk/release/`.
- **Signing**: the APK is unsigned unless you add your own `keystore.properties` at the root, with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Git ignores this file and the key: never publish them.

## License

[MIT](LICENSE). AI-assisted (Claude).
