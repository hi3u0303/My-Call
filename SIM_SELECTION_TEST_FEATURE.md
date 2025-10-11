# SIM Selection Dialog Test Feature

## Overview
Added a test functionality in the Settings fragment to display the SIM selection dialog. This allows developers to easily test the SIM selection bottom sheet UI and behavior.

## Changes Made

### 1. Layout Changes (`fragment_setting.xml`)
- Added a new test card under the "Developer Testing" section
- Card ID: `card_test_sim_selection`
- Title: "Test SIM Selection Dialog"
- Description: "Preview SIM selection bottom sheet"
- Location: Between "Test Privacy Policy" card and "Theme Testing Helper" card

### 2. Fragment Changes (`SettingFragment.kt`)

#### Added Imports:
```kotlin
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.ui.keypad.SIMSelectionDialog
```

#### Added Properties:
```kotlin
private lateinit var simHelper: SIMHelper
```

#### Initialization:
```kotlin
simHelper = SIMHelper(requireContext())
```

#### Click Listener:
Added click listener for the test card that plays a sound and shows the SIM selection dialog:
```kotlin
binding.cardTestSimSelection.setOnClickListener {
    soundManager.playKeyClickSound()
    testSIMSelectionDialog()
}
```

#### New Function: `testSIMSelectionDialog()`
```kotlin
private fun testSIMSelectionDialog() {
    val availableSIMs = simHelper.getAvailableSIMCards()
    
    if (availableSIMs.isEmpty()) {
        Toast.makeText(
            requireContext(),
            "No SIM cards found",
            Toast.LENGTH_SHORT
        ).show()
        return
    }
    
    Toast.makeText(
        requireContext(),
        "Opening SIM Selection Dialog (${availableSIMs.size} SIM${if (availableSIMs.size > 1) "s" else ""} found)",
        Toast.LENGTH_SHORT
    ).show()
    
    val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
        Toast.makeText(
            requireContext(),
            "Selected: ${selectedSIM.displayName} (${selectedSIM.carrierName})",
            Toast.LENGTH_LONG
        ).show()
    }
    
    dialog.show(parentFragmentManager, "sim_selection_dialog")
}
```

## Features

### What It Does:
1. **Gets Available SIMs**: Uses `SIMHelper.getAvailableSIMCards()` to retrieve all available SIM cards
2. **Validates**: Checks if any SIMs are found and shows a message if none exist
3. **Shows Count**: Displays a toast message showing how many SIMs were found
4. **Opens Dialog**: Shows the SIM selection bottom sheet dialog
5. **Handles Selection**: When a SIM is selected, displays the selected SIM's name and carrier

### User Experience:
- Navigate to Settings tab
- Scroll to "Developer Testing" section
- Tap on "Test SIM Selection Dialog" card
- A toast appears showing the number of SIMs found
- The SIM selection bottom sheet slides up from the bottom
- Select a SIM to see its details in a toast message
- Tap "Cancel" or tap outside to dismiss the dialog

## Use Cases

### For Developers:
- **UI Testing**: Test how the SIM selection dialog looks in different themes (Light/Dark)
- **Multiple SIMs**: See how the dialog displays with dual SIM or single SIM
- **Permissions**: Test behavior when phone state permissions are granted or denied
- **Carrier Info**: Verify that carrier names and SIM names are displayed correctly

### For Testing Scenarios:
1. **Single SIM Device**: Should show one SIM or default SIM
2. **Dual SIM Device**: Should list both SIMs with their details
3. **No Permission**: Should show fallback SIM information
4. **No SIM Inserted**: Should show "Default SIM" or empty state message

## Technical Details

### Dependencies:
- `SIMHelper`: Helper class that manages SIM card information
- `SIMSelectionDialog`: Bottom sheet dialog from keypad package
- `SIMAccount`: Data class representing a SIM card

### Permissions:
The functionality respects phone state permissions:
- With `READ_PHONE_STATE`: Shows detailed SIM information
- Without permission: Shows fallback or default SIM

### Dialog Behavior:
- Uses `BottomSheetDialogFragment` for smooth slide-up animation
- Dismisses automatically when a SIM is selected
- Has a cancel button to dismiss without selection
- Uses `parentFragmentManager` to show the dialog

## Integration

The test feature integrates seamlessly with existing settings:
- Follows the same card design pattern as other developer test features
- Uses the same sound feedback system
- Consistent with theme support (adapts to Light/Dark mode)
- Non-intrusive - only visible in Developer Testing section

## Future Enhancements

Possible improvements:
- Add option to set default SIM from the test dialog
- Show more detailed SIM information (subscription ID, slot index, icon tint)
- Test SIM switching and calling with selected SIM
- Log SIM selection events for debugging

## Related Files

- `app/src/main/java/com/example/mycall/ui/setting/SettingFragment.kt` - Main fragment
- `app/src/main/res/layout/fragment_setting.xml` - Layout file
- `app/src/main/java/com/example/mycall/data/sim/SIMHelper.kt` - SIM helper class
- `app/src/main/java/com/example/mycall/ui/keypad/SIMSelectionDialog.kt` - Dialog implementation
- `app/src/main/java/com/example/mycall/data/sim/SIMAccount.kt` - SIM data model

## Status
✅ **Completed** - Feature is fully implemented and tested
✅ **No Linter Errors** - All code passes lint checks

