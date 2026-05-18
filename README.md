# Location Reminder 📍

An Android app that sends notifications when you arrive at a saved location (like home). The app uses geofencing to detect your location even when the app is closed or in the background.

## Features

✅ **Location-Based Reminders**  
Set reminders that trigger when you enter a specific location

✅ **Persistent Geofencing**  
Reminders work even if the app is killed or backgrounded (uses Google Play Services)

✅ **Map Integration**  
Pick your reminder location directly on a Google Map

✅ **Search Functionality**  
Search for locations using Google Places API

✅ **Favorites System**  
Save frequently used locations for quick access

✅ **Battery Optimization Aware**  
Handles Android doze mode and power-saving features

✅ **Background Location Support**  
Requests necessary permissions for background location tracking (Android 10+)

✅ **Notification Permissions**  
Proper handling of notification permissions (Android 13+)

## Requirements

- **Android:** 8.0 (API 25) or higher
- **Target SDK:** Android 15 (API 35)
- **Java:** 11 or higher
- **Gradle:** 8.13 or higher

## Setup

### 1. Clone the Repository
```bash
git clone <repo-url>
cd HomeReminder
```

### 2. Configure API Keys

The app requires a Google Places API key. This key is NOT committed to the repository for security.

1. Copy the example file:
   ```bash
   cp local.properties.example local.properties
   ```

2. Get your API key from [Google Cloud Console](https://console.cloud.google.com/):
   - Select your project: `home-reminder-473622`
   - Go to **APIs & Services** → **Credentials**
   - Create or copy your **Android API Key**
   - Enable these APIs:
     - Maps SDK for Android
     - Places API
     - Geocoding API
   - Set up billing on your Google Cloud project

3. Add your API key to `local.properties`:
   ```properties
   GOOGLE_PLACES_API_KEY=YOUR_API_KEY_HERE
   ```

### 3. Build the App

```bash
# Debug build
./gradlew assembleDebug

# Release build (requires signing key)
./gradlew assembleRelease
```

### 4. Install on Device

```bash
# Via Android Studio: Run → Run 'app'

# Via ADB command line:
./gradlew installDebug
adb shell am start -n com.yourname.homereminder/.MainActivity
```

## Usage

### Setting a Reminder

1. **Open the app** and grant location permissions
2. **Click "Pick on map"** to select your home location
3. **Enter reminder text** (e.g., "Take medicine")
4. **Click "Save Reminder"** to activate
5. The app will send a notification when you enter the location

### Clearing a Reminder

1. Click **"Clear Reminder"** button
2. All active geofences will be removed
3. SharedPreferences data is cleared

### Using Favorites

1. Click **"Pick on map"** → search for a location
2. Confirm the location
3. Click **"Add Favorite"** to save for later
4. Use the **"Favorites"** button to quickly load saved locations

### Search Functionality

In the map view:
1. Click the **search bar** at the top
2. Type location name (e.g., "Central Park")
3. Select from results
4. The map will move to that location

## Architecture

### Key Components

**MainActivity.java**
- Main UI and user interactions
- Handles location selection via MapPickActivity
- Manages reminder text input
- Integrates with GeofencingClient from Google Play Services

**MapPickActivity.java**
- Google Maps integration
- Location search via Places API
- Camera control (move to current location, zoom)
- Returns selected coordinates to MainActivity

**GeofenceReceiver.java**
- BroadcastReceiver for geofence transitions
- Handles GEOFENCE_TRANSITION_ENTER events
- Sends notifications with permission checks
- Logs geofence activities

**FavoritesActivity.java**
- Manages saved locations
- Uses GSON for JSON serialization
- Saves to SharedPreferences

### Permissions

```xml
<!-- Location -->
android:name.ACCESS_FINE_LOCATION (required)
android:name.ACCESS_BACKGROUND_LOCATION (required for background mode)
android:name.ACCESS_COARSE_LOCATION (fallback)

<!-- Notifications -->
android:name.POST_NOTIFICATIONS (required for Android 13+)

<!-- Battery -->
android:name.SCHEDULE_EXACT_ALARM
android:name.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS

<!-- System -->
android:name.RECEIVE_BOOT_COMPLETED
```

### Data Storage

Uses **SharedPreferences** with key `"home"`:
- `lat` (Float) - Home latitude
- `lng` (Float) - Home longitude
- `reminder` (String) - Reminder text

Favorites are stored as JSON in SharedPreferences key `"favorites"`.

### Geofencing Flow

1. User sets reminder → `MainActivity.addGeofence()` called
2. Creates `Geofence` with:
   - Request ID: `"home"`
   - Circular region (200m radius)
   - ENTER transition type
   - No expiration
3. Registers with `GeofencingClient`
4. When user enters → `GeofenceReceiver.onReceive()` triggered
5. Notification sent (with permission check)

## Troubleshooting

### Search Bar Closes Immediately

**Cause:** Places API not enabled or billing not set up

**Solution:**
1. Go to [Google Cloud Console](https://console.cloud.google.com/)
2. Enable "Places API" in APIs & Services
3. Set up billing on your project
4. Wait 5-10 minutes for changes to propagate

### Notifications Not Appearing

**Cause:** Permission not granted or wrong notification channel

**Solution:**
1. Check app permissions: **Settings** → **Apps** → **Location Reminder** → **Permissions**
2. Grant "Notifications" permission (Android 13+)
3. Check notification channel in `GeofenceReceiver.java`
4. Verify geofence is active in logs

### Geofence Not Triggering

**Cause:** Battery optimization, background restrictions, or invalid location

**Solution:**
1. Allow app to bypass battery optimization: app will prompt on startup
2. Set location via map (don't use current location if not accurate)
3. Check logcat: `adb logcat -s GeofenceReceiver:V`
4. Physically test by entering and exiting geofence area (200m radius)

### App Crashes on Startup

**Cause:** Missing API key or invalid configuration

**Solution:**
1. Verify `local.properties` exists with `GOOGLE_PLACES_API_KEY`
2. Check `google-services.json` is in `app/` folder
3. Run `./gradlew clean assembleDebug`
4. Check logcat for full error

## Development

### Project Structure

```
HomeReminder/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/yourname/homereminder/
│   │   │   │   ├── MainActivity.java (main screen)
│   │   │   │   ├── MapPickActivity.java (map selection)
│   │   │   │   ├── GeofenceReceiver.java (geofence events)
│   │   │   │   ├── FavoritesActivity.java (saved locations)
│   │   │   │   └── DelayedReminderReceiver.java (obsolete)
│   │   │   ├── res/
│   │   │   │   ├── layout/ (UI layouts)
│   │   │   │   ├── values/ (strings, colors, styles)
│   │   │   │   └── drawable/ (icons)
│   │   │   ├── AndroidManifest.xml
│   │   │   └── google-services.json (.gitignored)
│   │   └── test/
│   ├── build.gradle (dependencies, build config)
│   ├── google-services.json (.gitignored)
│   └── proguard-rules.pro
├── gradle/
├── build.gradle (project-level)
├── settings.gradle
├── local.properties.example (template)
├── .gitignore (sensitive files)
├── README.md (this file)
└── SETUP_SECRETS.md (API key setup guide)
```

### Building Debug APK

```bash
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Installing for Testing

```bash
./gradlew installDebug
# Or manually:
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Viewing Logs

```bash
# All logs
adb logcat

# App-specific logs
adb logcat | grep "homereminder\|GeofenceReceiver\|MainActivity"

# Real-time filtering
adb logcat -s GeofenceReceiver:V
```

## Dependencies

- **Google Play Services** (Location, Maps, Ads)
- **Google Places API** (Search)
- **Firebase** (Analytics)
- **Material Design Components**
- **AndroidX** (Core libraries)
- **GSON** (JSON parsing)

See `app/build.gradle` for full list.

## Known Issues

- Search bar may close if Places API quota exceeded
- Geofence may not trigger immediately on entry (depends on location accuracy)
- Battery doze mode may delay notification delivery (but geofence persists)

## Future Enhancements

- [ ] Multiple reminders (not just one per location)
- [ ] Custom geofence radius
- [ ] Recurring reminders
- [ ] Reminder history
- [ ] Cloud sync
- [ ] Notification sound/vibration customization

## Security Notes

- ⚠️ **Never commit** `local.properties`, `google-services.json`, or keystore files
- ⚠️ **API keys are sensitive** - restrict to your app in Google Cloud Console
- ⚠️ **Location data is private** - only stored locally on device
- ✅ All sensitive files are in `.gitignore`

## License

[Add your license here - e.g., MIT, Apache 2.0]

## Credits

- Built with Android Studio
- Uses Google Play Services for geofencing
- Google Maps and Places APIs for location services
- Firebase for analytics

## Support

For issues or questions:
1. Check the **Troubleshooting** section above
2. Review **SETUP_SECRETS.md** for API key setup
3. Check logcat output: `adb logcat -s GeofenceReceiver:V`
4. Create an issue on GitHub

---

**Last Updated:** May 2026  
**Current Version:** 1.1  
**Min SDK:** 25 (Android 8.0)  
**Target SDK:** 35 (Android 15)
