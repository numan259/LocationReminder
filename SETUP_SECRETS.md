# Setup: Sensitive Information

This project requires API keys that should NOT be committed to version control. Follow these steps to set them up locally.

## Google Places API Key

The app uses Google Places API for the map search functionality.

### Steps:

1. **Create `local.properties` file** in the project root (if it doesn't exist):
   ```
   GOOGLE_PLACES_API_KEY=YOUR_API_KEY_HERE
   ```

2. **Get your API key** from [Google Cloud Console](https://console.cloud.google.com/):
   - Select your project: `home-reminder-473622`
   - Go to **APIs & Services** → **Credentials**
   - Copy your Android API key (starts with `AIzaSy...`)
   - Paste it into `local.properties`

3. **Build the app**:
   ```bash
   ./gradlew clean assembleDebug
   ```

## Firebase Configuration

`google-services.json` is already in `.gitignore` and should not be committed.

If needed, download it from [Firebase Console](https://console.firebase.google.com/) and place it in `app/google-services.json`.

## Security Checklist

✅ API keys are NOT in source code  
✅ `local.properties` is in `.gitignore`  
✅ `google-services.json` is in `.gitignore`  
✅ `.keystore` files are in `.gitignore`  

**Never commit sensitive files!**
