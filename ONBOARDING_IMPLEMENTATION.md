# Onboarding Implementation

## Overview
This document describes the implementation of a 3-page onboarding screen that appears after the PermissionActivity and before the MainActivity.

## Features
- **3 Swipeable Pages**: Users can swipe left/right to navigate between pages
- **Page Indicators**: Tab dots showing current page position
- **Skip Button**: Allows users to skip onboarding (visible on pages 1-2)
- **Next Button**: Navigate to next page (visible on pages 1-2)
- **Get Started Button**: Complete onboarding and go to MainActivity (visible on page 3)
- **One-Time Display**: Onboarding only shows once per user

## Implementation Details

### Files Created

#### 1. OnboardingActivity.kt
Location: `app/src/main/java/com/example/mycall/ui/onboarding/OnboardingActivity.kt`

Main activity that hosts the ViewPager2 and manages navigation.

**Key Features:**
- ViewPager2 for swipeable pages
- Custom LinearLayout with ImageView for page indicators
- Dynamic button visibility based on current page
- SharedPreferences to track completion status

**Methods:**
- `setupViewPager()`: Configure ViewPager2 và callback
- `setupIndicators(count: Int)`: Tạo indicator dots trong LinearLayout
- `setCurrentIndicator(index: Int)`: Cập nhật trạng thái selected của indicators
- `setupClickListeners()`: Handle button clicks (Next, Back, Get started)
- `updateButtonsVisibility(position: Int)`: Show/hide buttons based on page
- `completeOnboarding()`: Save status and navigate to MainActivity
- `isOnboardingCompleted(context: Context)`: Check if onboarding was completed
- `resetOnboardingStatus(context: Context)`: Reset status (for testing)

#### 2. OnboardingAdapter.kt
Location: `app/src/main/java/com/example/mycall/ui/onboarding/OnboardingAdapter.kt`

FragmentStateAdapter that provides fragments for each page.

**Key Features:**
- Returns 3 pages (getItemCount = 3)
- Creates OnboardingFragment instances with position parameter

#### 3. OnboardingFragment.kt
Location: `app/src/main/java/com/example/mycall/ui/onboarding/OnboardingFragment.kt`

Fragment for individual onboarding pages.

**Key Features:**
- Displays page-specific content (icon, title, description)
- Uses ViewBinding for layout access
- Configures content based on page position:
  - Page 0: Welcome screen with phone icon
  - Page 1: Contact management with contacts icon
  - Page 2: Call history with history icon

#### 4. activity_onboarding.xml
Location: `app/src/main/res/layout/activity_onboarding.xml`

Main layout for OnboardingActivity.

**Key Components:**
- ViewPager2 (center, takes most space)
- LinearLayout indicatorLayout (bottom, custom page indicators, constrained to guideline for fixed position)
- Guideline (136dp from bottom, fixed position for indicators)
- LinearLayout buttonContainer (for Back and Next buttons)
- Back button (outlined, visible on pages 2-3)
- Next button (filled, visible on pages 1-2)
- Get Started button (filled, full width, visible on page 3)

#### 5. fragment_onboarding.xml
Location: `app/src/main/res/layout/fragment_onboarding.xml`

Layout for individual onboarding pages.

**Key Components:**
- ImageView (280dp x 280dp, centered icon)
- Title TextView (28sp, bold)
- Description TextView (16sp, centered)

#### 6. Indicator Drawables
Location: `app/src/main/res/drawable/`

**indicator_inactive.xml** - Chấm chưa chọn:
- Shape: Oval (tròn)
- Size: 6dp x 6dp
- Color: Gray (#757575)

**indicator_active.xml** - Chấm đang chọn:
- Shape: Rectangle (capsule)
- Size: 24dp x 6dp
- Corners: 3dp radius
- Color: Black

**indicator_selector.xml** - Selector cho state:
- Selected state → indicator_active
- Default state → indicator_inactive

### Files Modified

#### 1. PermissionActivity.kt
**Changes:**
- Added import for OnboardingActivity
- Modified `navigateToMain()` to check onboarding status
- If onboarding not completed → navigate to OnboardingActivity
- If onboarding completed → navigate to MainActivity

#### 2. AndroidManifest.xml
**Changes:**
- Added OnboardingActivity declaration
- Set as not exported (internal navigation only)
- Uses Theme.MyCall

#### 3. strings.xml
**Added Strings:**
- `onboarding_image`: Content description
- `skip`: Skip button text
- `next`: Next button text
- `get_started`: Get Started button text
- `onboarding_title_1/2/3`: Page titles
- `onboarding_description_1/2/3`: Page descriptions

## Navigation Flow

```
PermissionActivity
       ↓
   [Check onboarding status]
       ↓
   OnboardingActivity (if not completed)
       ↓
   MainActivity
```

## User Experience

### Page 1: Wellcome (Welcome Screen)
- **Background**: Orange rounded card (#FF9F5F)
- **Icon**: Phone icon
- **Title**: "Wellcome"
- **Description**: "Explore excited and easy to use feature today"
- **Actions**: Next button only

### Page 2: Fast Dialing
- **Background**: Brown rounded card (#8B6F5F)
- **Icon**: Contacts icon
- **Title**: "Fast Dialing"
- **Description**: "Quickly dial numbers with a clean and responsive keypad design."
- **Actions**: Back, Next buttons

### Page 3: Custom Wallpapers
- **Background**: Blue rounded card (#9BB8C4)
- **Icon**: Wallpaper icon
- **Title**: "Custom Wallpapers"
- **Description**: "Personalize your call screen with beautiful wallpapers to match your style."
- **Actions**: Get started button only

## SharedPreferences

**File**: MyCallPrefs
**Keys:**
- `onboarding_completed` (Boolean): Tracks if user completed onboarding

## Testing

To test the onboarding flow again:
1. Use `OnboardingActivity.resetOnboardingStatus(context)` in code
2. Or clear app data from device settings
3. Restart the app

## Design Considerations

1. **Modern UI Design**: Clean white background with rounded card images
2. **Rounded Image Cards**: CardView with 200dp corner radius for circular effect
3. **Colored Backgrounds**: Each page has unique background color in the image card
4. **Material Design**: Material Buttons with 8dp corner radius
5. **Responsive Layout**: ConstraintLayout for flexible positioning
6. **Back Button**: Visible on pages 2-3, hidden on page 1
7. **Progressive Navigation**: 
   - Page 1: Only "Next" button
   - Page 2: "Back" and "Next" buttons side by side
   - Page 3: Only "Get started" button (full width)
8. **Custom Indicators**: 
   - LinearLayout với ImageView thay vì TabLayout
   - Indicator chưa chọn: tròn 6dp màu xám
   - Indicator đang chọn: capsule 24x6dp màu đen
   - Chuyển đổi mượt mà khi swipe trang
9. **Clean Architecture**: Separate activity, adapter, and fragment
10. **Memory Management**: Proper ViewBinding cleanup in onDestroyView()

## Build Status

✅ Successfully compiled
✅ No linter errors
✅ All resources properly linked
✅ Navigation flow working correctly

## Bug Fixes

### Theme Attribute Resolution Error (Fixed)
**Issue**: The app crashed with `InflateException` due to unresolved theme attributes (`colorOnSurfaceVariant`).

**Root Cause**: The app uses Material Components 2 theme (`Theme.MaterialComponents.DayNight.NoActionBar`) which doesn't have Material 3 color attributes like `colorOnSurfaceVariant`.

**Solution**:
1. Changed `?attr/colorOnSurfaceVariant` to `?android:textColorSecondary` in `fragment_onboarding.xml`
2. Used direct color references instead of theme attributes

### UI Design Update
**Updated to match modern onboarding design:**
1. **Rounded Image Cards**: Added CardView with circular appearance using 200dp corner radius
2. **Colored Backgrounds**: Each page has unique background color:
   - Page 1: Orange (#FF9F5F)
   - Page 2: Brown (#8B6F5F) 
   - Page 3: Blue (#9BB8C4)
3. **Removed Skip Button**: Cleaner UI without skip option
4. **Added Back Button**: Allows users to navigate backward (pages 2-3)
5. **Updated Tab Indicators**: Changed from circles to small rectangles for modern look
6. **Button Layout**: 
   - Page 1: Single "Next" button
   - Page 2: "Back" and "Next" side by side
   - Page 3: Full-width "Get started" button
7. **Updated Content**: Text matches the design specifications exactly
8. **Custom Indicators Implementation**: Replaced TabLayout with LinearLayout + ImageView approach for better control and animation

## Future Enhancements

Potential improvements:
1. Add animations between pages
2. Add more pages for additional features
3. Add progress bar at the top
4. Add "Do not show again" checkbox
5. Add video or animated illustrations
6. Localization for multiple languages

