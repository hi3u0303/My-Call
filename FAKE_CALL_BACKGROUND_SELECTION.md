# Fake Call Background Selection Feature

## Overview
Implemented a comprehensive background selection feature for fake calls, allowing users to choose custom backgrounds from their gallery or select from 13 predefined backgrounds.

## Features Implemented

### 1. Background Selection Dialog
- **Location**: `dialog_background_method_selection.xml`
- Displays two options when user clicks on background selection card:
  - Choose from Gallery: Select any image from phone's gallery
  - Predefined Backgrounds: Choose from built-in backgrounds

### 2. Predefined Backgrounds Grid
- **Location**: `dialog_predefined_backgrounds.xml`
- Shows a 2-column grid of 13 predefined backgrounds:
  - `bg_call1.png` through `bg_call13.png`
  - Visual selection indicator with checkmark
  - Preview of each background in grid format

### 3. Background Item Layout
- **Location**: `item_background.xml`
- RecyclerView item for displaying background thumbnails
- Shows selected state with green overlay and checkmark

### 4. Background Adapter
- **Location**: `BackgroundAdapter.kt`
- Manages the grid of predefined backgrounds
- Handles selection state and user interactions
- Displays backgrounds in a 2-column GridLayoutManager

### 5. Updated FakeCallActivity
- **Location**: `FakeCallActivity.kt`
- Added click listener for `card_background_selection`
- Implemented permission handling for gallery access
- Background preview in the selection card
- Saves selected background to SharedPreferences
- Passes background info to call activities via Intent extras

### 6. Updated Call Activities
- **Locations**: `IncomingCallActivity.kt`, `CallActivity.kt`
- Modified `loadWallpaperBackground()` method
- Checks for fake call background before loading regular wallpaper
- Supports both URI-based (gallery) and resource-based (predefined) backgrounds
- Uses Glide for efficient image loading

### 7. Updated Layout
- **Location**: `activity_fake_call.xml`
- Added `image_background_preview` ImageView
- Shows preview of selected background (120dp height)
- Updated description text

### 8. New Icons
- **ic_grid.xml**: Grid icon for predefined backgrounds option
- **ic_arrow_forward.xml**: Arrow icon for navigation indication

## How It Works

### User Flow:
1. User clicks on "Select Background" card in FakeCallActivity
2. Dialog shows two options: Gallery or Predefined Backgrounds
3. **Gallery Option**:
   - Checks for READ_MEDIA_IMAGES permission (Android 13+) or READ_EXTERNAL_STORAGE (older versions)
   - Opens image picker
   - User selects image
   - Image URI is saved and preview is shown
4. **Predefined Option**:
   - Shows grid of 13 backgrounds
   - User clicks on desired background
   - Selected background is highlighted
   - User confirms selection
   - Background resource ID is saved and preview is shown
5. When fake call starts:
   - Background info is passed via Intent extras
   - Call activity loads the selected background
   - Falls back to regular wallpaper if loading fails

### Data Storage:
- **SharedPreferences**: `selected_background`
  - `background_type`: "uri" or "resource"
  - `background_uri`: URI string (for gallery images)
  - `background_res`: Resource ID (for predefined backgrounds)

### Intent Extras:
- `background_type`: Type of background selected
- `background_uri`: URI string if from gallery
- `background_res`: Resource ID if predefined

## Technical Details

### Permission Handling
- Android 13+ (API 33+): `READ_MEDIA_IMAGES`
- Android 12 and below: `READ_EXTERNAL_STORAGE`
- Separate permission request codes for avatar and background selection

### Image Loading
- Uses Glide library for efficient image loading
- Proper error handling with fallback to default background
- CenterCrop scaling for optimal display

### UI/UX Features
- Sound and vibration feedback on selections
- Preview of selected background in setup screen
- Visual selection indicators in grid
- Material Design 3 components
- Responsive dialogs with 90% screen width

## Files Modified/Created

### New Files:
1. `dialog_background_method_selection.xml`
2. `dialog_predefined_backgrounds.xml`
3. `item_background.xml`
4. `BackgroundAdapter.kt`
5. `ic_grid.xml`
6. `ic_arrow_forward.xml`
7. `FAKE_CALL_BACKGROUND_SELECTION.md` (this file)

### Modified Files:
1. `FakeCallActivity.kt`
2. `IncomingCallActivity.kt`
3. `CallActivity.kt`
4. `activity_fake_call.xml`

## Background Resources Used
The feature uses the following predefined backgrounds from `drawable-xxxhdpi`:
- bg_call1.png
- bg_call2.png
- bg_call3.png
- bg_call4.png
- bg_call5.png
- bg_call6.png
- bg_call7.png
- bg_call8.png
- bg_call9.png
- bg_call10.png
- bg_call11.png
- bg_call12.png
- bg_call13.png

## Testing Recommendations
1. Test background selection from gallery with different image formats
2. Test predefined background selection and preview
3. Verify background applies correctly on incoming fake calls
4. Verify background applies correctly on outgoing fake calls
5. Test permission handling on different Android versions
6. Verify fallback behavior when image loading fails
7. Test with and without existing wallpaper settings

## Notes
- Background selection is specific to fake calls and doesn't affect regular call backgrounds
- Regular calls continue to use the wallpaper selected in WallpaperManager
- If no background is selected, fake calls use the default `bg_call` drawable
- The implementation is fully compatible with existing fake call functionality

