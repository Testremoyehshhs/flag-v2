# Flag Studio 1.2 (experimental transfer)
Independent, ad-free Android JSON editor. Adds Shizuku UserService transfer to /data/local/tmp/ClientAppSettings.json, a literal found in the provided Masterstrap 2.749.1427 Roblox APK. No private Roblox data access, license bridge emulation or APK modification. Transfer is verified by byte readback; actual Roblox consumption is untested. The path is shared and may be readable by other processes: do not store secrets. Existing staged file is replaced only after confirmation; clear it manually after closing Roblox.

## Build
Upload all extracted files, including .github/workflows/build.yml, replacing the old project files. Run Build Flag Studio APK V3 on GitHub Actions. Download FlagStudio-APK from Artifacts. Java 17, AGP 8.7.3, Gradle 8.9, Android SDK 35. The workflow builds a debug-signed APK. If the previous APK was signed with another key, export presets/config before uninstalling it.

## Test
1. Install modified Roblox separately. Start Shizuku using its normal wireless debugging setup.
2. Fully close Roblox (Settings > Apps > Roblox > Force stop).
3. Open Flag Studio, enter valid JSON (use only settings you know this client supports), tap Check Shizuku service.
4. Tap Apply & Launch Roblox and grant Shizuku permission. A successful readback is reported before launch; it is not proof Roblox consumed flags.
5. To remove the staged file, close Roblox and choose Clear transferred configuration.

## Limitations
No device or Android compiler was available during creation. Build and runtime tests are outstanding. Shizuku service access and SELinux file readability depend on the device and client. No promise of arbitrary flag support or signed bridge compatibility. Local backup/restore is editor-only.
