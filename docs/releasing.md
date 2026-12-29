# Releasing

## Version number

The version is set in **one place**, `version` in `build.gradle.kts`. The window, the project files, the installers and the
log take it from there. It has three numbers, such as `1.4.2`:

| Number | Raise it when |
|---|---|
| Third (`1.4.3`) | Only errors were fixed. The project file has not changed |
| Second (`1.5.0`) | Something new was added, or the project file changed |
| First (`2.0.0`) | Something users rely on was removed, such as an old operating system or project format |

`CHANGELOG.md` lists what changed, in the words of users. Add a line with every change that they notice.

## Staying compatible

Once people have the app, these must keep working after every update.

### The project file

The format has a version of its own, `Project.CURRENT_VERSION`.

| Case | What the app does |
|---|---|
| File from an older format | Opens it, converted by `ProjectManager.upgrade` |
| File from the same format | Opens it |
| File from a newer format | Refuses, and asks the user to update the app |

**Raise it by one if you add, remove or change anything that is saved**: a property, a style, a setting of a style, or an
enum value such as a codec. An older app would lose it when it saves, or could not read it at all. Once for each release is
enough. Then:

1. If old files need more than the default of the new property, convert them in `ProjectManager.upgrade`. Keep the older
   steps, so that every version can still be opened.
2. Add a test to `ProjectStoreTest` that opens a file as the old version wrote it.

### Everything else

| What | Rule |
|---|---|
| Settings and recent projects | Never change `AppPreferences.PATH` or a key |
| Style ids and property keys | Never rename. The name shown to users can change |
| Files in `widgets` | Never change or delete one, see [Publish a widget](how-to.md#publish-a-widget) |
| Folder `widgets` and the format of its `index.json` | Never move or change, because installed apps read them |
| Windows upgrade id in `build.gradle.kts` | Never change, or the new version is installed beside the old one |
| macOS package identifier, Linux package name | Never change, for the same reason |

## Installers

`./gradlew installer` uses `jpackage`, which is part of Java. The installer contains the app, FFmpeg and a small Java, so
users need to install nothing else. The result is about 60 MB.

**An installer can only be built on the system it is for.** GitHub does this for all of them, in
`.github/workflows/release.yml`. It also installs each one and runs `src/packaging/smoke-test.sh`, which starts the app and
fails if no window opens or the log has an error:

| Download | Built on | Note |
|---|---|---|
| `x64.deb` | Ubuntu 22.04 | For Debian 12, Ubuntu 22.04 and newer. Built on the oldest system, because a package does not run on systems older than that |
| `arm64.deb` | Ubuntu 24.04 on ARM | For Debian 13, Ubuntu 24.04 and newer, such as a Raspberry Pi with a 64-bit system. JavaFX for ARM does not run on older ones |
| `x64.exe` | Windows | Installs for one user, without administrator rights. Needs WiX 3 to build, which GitHub has. Java 21 cannot use WiX 4 or newer |
| `mac-apple-silicon.dmg` | macOS on Apple Silicon | |
| `mac-intel.dmg` | macOS on Intel | GitHub plans to end these machines in 2027 |

Only publish installers from GitHub. A `.deb` built on another computer depends on the libraries of that computer. With the
Java of Ubuntu, for example, it needs packages that Debian does not have.

`src/packaging` contains the icons, the Linux menu entry and install scripts, and the test that starts the installed app.

## Making a release

1. Go through [the release list](testing.md#before-a-release) with installers from a trial run: on GitHub, choose
   **Actions > Release > Run workflow**. This does not publish anything.
2. Set `version` in `build.gradle.kts`. In `CHANGELOG.md`, put the version and the date above the changes.
3. Merge this into `main`. Choose **Actions > Build > Run workflow**, and wait until it is green on all three systems.
4. Create and push the tag. This starts nothing yet:

   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```

5. Choose **Actions > Release > Run workflow**, and select the **tag** instead of the branch. It must match the version, or
   the workflow stops. GitHub builds the installers and creates a **draft** release. It must have five files: two `.deb`, one
   `.exe` and two `.dmg`. Check them, replace the text with the changelog, and
   publish it.
6. Publish the documentation: **Actions > Documentation > Run workflow**.

If a release is broken, do not replace its files. Fix the error and release the next version.

## Signing

Without a signature the installers work, but the systems warn users.

| System | Without a signature | With one |
|---|---|---|
| Linux | No warning when installing a downloaded `.deb` | Not needed |
| Windows | SmartScreen says "Windows protected your PC". Users choose **More info > Run anyway** | [SignPath Foundation](https://signpath.org) signs open-source projects for free. It asks for a public project that already has releases. Paid certificates are the alternative |
| macOS | macOS refuses to open it. Users allow it in **System Settings > Privacy & Security** | Needs the Apple Developer Program, 99 USD a year, for a certificate and for having Apple check the app ("notarization") |

It is fine to start without signatures, explain the warnings on the download page, and add signatures later. Signing would
become a step in `release.yml` after `installer`, with the certificates stored as GitHub secrets. Never put them into the
repository.

## Updates

The app asks GitHub for the latest release each time it starts, and shows a notice if its tag has a higher number than the
app. So the notice appears as soon as a release is published. Drafts and pre-releases are not shown. The tag must look like
`v1.2.0`, and the repository must keep its name, because installed apps ask at this address.

The app only opens the download page. Users install a newer version over the old one and keep their settings and projects.

Widgets need no release. Apps read the list in the folder `widgets` of the branch `main`. A widget with a higher `format`
than the app knows is not offered, so publish the release first that can read it.

The SHA-256 in the list finds damaged files. It does not protect users if somebody takes over the GitHub account, so
protect the account with two-factor authentication.
