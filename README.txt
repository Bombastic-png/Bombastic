Bombastic for Android (.apk)
TikTok: hseb.ali | WhatsApp: +923049350069

You do NOT need Android Studio. GitHub builds the APK for you, free, in the cloud.

STEP 1 - Make a GitHub account (free)
  Open github.com on your laptop and sign up (or sign in).

STEP 2 - Create a repository
  Click the "+" at the top right > New repository.
  Name it:  bombastic     Choose "Private"     Click "Create repository".

STEP 3 - Upload this project
  Unzip bombastic-android.zip on your laptop.
  On the new repository page click the link "uploading an existing file".
  Open the unzipped folder, select EVERYTHING inside it (including the hidden-looking
  ".github" folder and the "app" folder) and drag it into the GitHub page.
  Wait until all files finish uploading, then click "Commit changes".

  If the ".github" folder did not upload: click Add file > Create new file, type this as the name
      .github/workflows/build-apk.yml
  open BUILD-APK-WORKFLOW.txt from this folder, copy everything into the big box, and Commit.

STEP 4 - Wait for the build (about 5 minutes)
  Click the "Actions" tab. You will see "Build Bombastic APK" running (yellow dot).
  When it turns into a green check mark, the APK is ready.

STEP 5 - Download the APK
  Easiest: on the repository main page, on the right side click "Releases",
  open the newest one, and download  Bombastic.apk
  Other way: Actions > click the finished run > Artifacts > Bombastic-APK (it comes inside a zip).

STEP 6 - Install on the phone
  Send Bombastic.apk to the phone (WhatsApp to yourself, USB cable, or open GitHub on the phone and download it there).
  Tap the file. If Android asks, allow "Install unknown apps" for the app you opened it from.
  Tap Install. Done!

IF THE BUILD TURNS RED (X)
  Click the failed run, take a screenshot of the red error, and send it to me.

USING THE APP
- "Add website": name, address, then choose a category or create a new one.
- "Import list": paste many sites at once, one per line:   Name | address | Category
- Tap a website to open it. Use the menu button (top left) to come back to your list.
- Phone Back button: goes back inside the website, then closes the app.
- Tap your WhatsApp number to open your chat. Tap hseb.ali to open your TikTok page.
- Your list is saved on the phone.

LIMITS
- Some sites (for example Google login pages) refuse to sign you in inside any app.
- Uploading files from inside a website is not supported; downloads open in your browser.

CHANGING THINGS
- App name, tagline, TikTok and WhatsApp: app/src/main/assets/config.js
  (the name under the icon is in app/src/main/res/values/strings.xml)
