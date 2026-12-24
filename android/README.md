# Actify Android

Open this directory in Android Studio. See the project-level `../README.md` for setup, permission onboarding, architecture, feature scope and verification status.

## Build APK from Termux through GitHub Actions

The Android project uses Gradle, Android SDK 35, NDK 27.2.12479018, CMake 3.22.1 and JDK 17. The included GitHub Actions workflow installs these build dependencies and publishes a downloadable debug APK.

1. Extract the source ZIP, create an empty GitHub repository, then from the extracted project root in Termux run:

```sh
pkg update -y
pkg install -y git gh
cd Actify_v1.0.0
git init
git add .
git commit -m "Actify v1.0.3 update"
gh auth login
gh repo create Actify --public --source=. --remote=origin --push
```

If the repository already exists, use `git remote add origin https://github.com/USERNAME/Actify.git` and `git push -u origin main` instead of `gh repo create`.

2. On GitHub, open **Actions → Build Actify Android APK → Run workflow**. A push to `main` or `master` also starts a build automatically.
3. Open the completed workflow run, find **Artifacts**, and download `actify-debug-apk`. The APK is `app-debug.apk` inside the downloaded artifact ZIP.

The build requires the GitHub Actions runner to download Android/Gradle dependencies. A local Termux build is not guaranteed by this project configuration.
