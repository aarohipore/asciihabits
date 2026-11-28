# ASCII Habits

A habit tracker with an animated ASCII background, plus a real Android
home-screen widget.

- `docs/` is the web app (also served by GitHub Pages).
- `app/` is the Android app: the same tracker plus the widget.
- `.github/workflows/build.yml` makes GitHub build the Android app for you.

## 1. Put it on GitHub

1. Create a new repository on github.com (for example `ascii-habits`).
   It can be public or private.
2. Click **uploading an existing file**, drag in **everything inside this
   folder**, and click **Commit changes**.
3. Check that the file `.github/workflows/build.yml` made it. Folders that
   start with a dot are often hidden on Mac and Windows, so they can get left
   out. If it's missing: **Add file > Create new file**, type
   `.github/workflows/build.yml` as the name, paste in the contents of that
   file, and commit.

## 2. Get the Android app (with the widget)

1. Open the **Actions** tab. A build named *Build Android app* starts by
   itself and takes about 3 to 5 minutes. A green tick means it worked.
2. Open the **Releases** page (right side of the repo's main page) on your
   phone and download `ascii-habits.apk`.
3. Open the downloaded file. Android will ask you to allow installs from
   Chrome (or your browser) once. Allow it, then tap **Install**.
   If Play Protect warns about an unknown app, choose **Install anyway**.
   It's warning because the app isn't from the Play Store.
4. Add widgets: touch and hold an empty spot on your home screen, tap
   **Widgets**, find **ASCII Habits**, and drag any of these onto the screen.
   Add as many as you like, and touch and hold one to resize it.

| Widget | What it shows | Tap it to |
|---|---|---|
| **Habits checklist** | Today's habits, streaks, last 7 days (`#` done, `·` missed) | Check off a habit (tap a row) |
| **Daily habits chart** | Share of habits done each day this month | Open progress, month view |
| **Monthly stats** | Completion %, perfect days, best run this month | Open progress, month view |
| **Year heatmap** | Every day of the year, brighter = more done | Open progress, year view |

All widgets show the ASCII background with the orange level at your
progress. They update the moment you check something, in the app or on the
checklist widget, and roll over to the new day at midnight.

Android widgets can't play continuous animation, so the background
doesn't move on its own. Each update draws a new frame of the pattern.

**Updating:** whenever you change files and commit, GitHub builds a new APK.
Install it the same way. It updates the app and keeps your habits.

## 3. The web version (optional)

**Settings > Pages > Build and deployment**: pick **Deploy from a branch**,
branch **main**, folder **/docs**, then **Save**. About a minute later it's live at
`https://<your-username>.github.io/<repo-name>/`.

Note: the web version and the Android app keep separate data. Use the app
if you want the widget.

## If the build fails

Open the failed run in the **Actions** tab, click the red step, and copy
the error text. Send it to Claude to get it fixed.
