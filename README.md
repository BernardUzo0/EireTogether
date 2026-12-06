# ÉireTogether

ÉireTogether is an Android app for finding community events and scheduled services in the Liberties, Dublin 8. Residents can start with a name, category, date or location and open the same listing from each view. Administrators publish listings and collect feedback. The project was developed for the Ubiquitous Computing module at TU Dublin.

## Run the project

Follow the [setup guide](SETUP.md) to connect Firebase, build the app in Android Studio and create a test administrator. From the repository root on Windows, run:

```powershell
.\gradlew.bat assembleDebug
```

## What residents and administrators can do

| Task | Where to go |
|---|---|
| Find an event or service | Sign in and search the home list by title or description, select a category, open the map, or pick a day in the calendar. |
| Find something nearby | Open **Near me**, allow location access and choose 5, 10, 20 or 50 km. Results are ordered nearest first. |
| Keep track of a listing | Open its details, subscribe, then find it under **My Subscriptions**. Subscribers can request a local notification 30 minutes before the start. |
| Publish a listing | Administrators open **Add Event or Service** to enter dates, venue coordinates, organiser details, capacity, cost status and accessibility information. |
| Collect feedback | Administrators open **Manage Surveys** and publish three questions for a listing. Subscribed residents answer from its details. Administrators review the responses in **Manage Surveys**. |

## Design

The app uses Java and XML layouts. Its 11 activities cover sign-in, registration, administration, listing creation, the community list, details, calendar, map, nearby search, subscriptions and surveys. Portrait opens a separate detail screen. Landscape puts the selected listing beside the list. MapLibre displays OpenFreeMap tiles using OpenStreetMap data.

Firebase Authentication handles email/password accounts. The [Realtime Database rules](database.rules.json) define access to five branches.

| Database path | Purpose |
|---|---|
| `users/{uid}` | Stores the account email and its `user` or `admin` role. |
| `events/{eventId}` | Stores shared event and service details, including schedule, location and organiser. Older records without a type display as events. |
| `subscriptions/{uid}/{eventId}` | Stores `true` when a resident saves a listing. |
| `surveys/{eventId}` | Stores the three questions published for a listing. |
| `survey_responses/{eventId}/{uid}` | Stores a subscriber’s three answers for that listing. |

## Testing and limitations

The debug build passed on the developer’s Windows machine. End-to-end phone testing is pending. The calendar uses the original start date and reminders use the original start time. The form stores recurrence, but later occurrences are not generated. **Near me** reports straight-line distance. The setup guide includes a walkthrough for checking these features on a device.