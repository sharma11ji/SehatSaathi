# Delete Your SehatSaathi Account

To permanently delete your SehatSaathi account and all associated data:

1. Open the **SehatSaathi** Android app.
2. Go to the **Profile** tab.
3. Tap **Delete account**.
4. Confirm your identity using **Google Sign-In**.

## What Gets Deleted
- Your profile document (`users/{uid}`).
- All daily health logs (`users/{uid}/dailyLogs/*`).
- Your family leaderboard entry and group membership (if you are the last member, the group and invite code are deleted; if other members remain, ownership transfers automatically).
- Your Firebase Authentication account.

If you cancel or fail Google re-authentication, **no data is deleted**.
