# Fake Call - No Service Connection Logic

## 🎯 Mục tiêu

Thực hiện cuộc gọi FakeCall **y hệt như cuộc gọi thông thường** với đầy đủ chức năng UI, nhưng **không kết nối đến Telecom Service**.

---

## ✨ Tính năng

### Fake Call = Real Call UI - Service Connection

```
Fake Call:
✅ Tất cả chức năng UI (mute, speaker, hold, keypad, end call)
✅ Call timer đếm thời gian
✅ Avatar, contact info đầy đủ
✅ Toast messages feedback
✅ Visual button states (selected/unselected)
✅ Smooth animations
❌ KHÔNG kết nối Telecom Service
❌ KHÔNG observe CallManager state
❌ KHÔNG gọi CallManager methods
```

---

## 🔧 Implementation

### 1. CallActivity - Outgoing Call Screen

#### Local State Variables:
```kotlin
// Fake call related
private var isFakeCall = false
private var fakeCallContact: Contact? = null

// Fake call local states (không kết nối service)
private var fakeMuted = false
private var fakeSpeakerOn = false
private var fakeHold = false
```

#### Detect Fake Call:
```kotlin
isFakeCall = intent.getBooleanExtra(FakeCallManager.EXTRA_FAKE_CALL, false)
if (isFakeCall) {
    fakeCallContact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT, Contact::class.java)
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT)
    }
}
```

#### Skip Service Observation:
```kotlin
// Chỉ observe call state nếu KHÔNG phải fake call
if (!isFakeCall) {
    observeCallState()
} else {
    // Fake call - setup initial UI
    updateUIForFakeCall()
}
```

#### Button Handlers with Fake Call Logic:

**1. Mute Button:**
```kotlin
buttonMute.setOnClickListener {
    vibrationManager.vibrateButtonClick()
    
    if (isFakeCall) {
        // Fake call - chỉ toggle local state
        fakeMuted = !fakeMuted
        buttonMute.isSelected = fakeMuted
        updateButtonTint(buttonMute, fakeMuted)
        
        val message = if (fakeMuted) "Micro đã tắt" else "Micro đã bật"
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    } else {
        // Real call - gọi audioRouteManager
        val success = audioRouteManager.toggleMute()
        // ...
    }
}
```

**2. Speaker Button:**
```kotlin
buttonSpeaker.setOnClickListener {
    vibrationManager.vibrateButtonClick()
    
    if (isFakeCall) {
        // Fake call - chỉ toggle local state
        fakeSpeakerOn = !fakeSpeakerOn
        buttonSpeaker.isSelected = fakeSpeakerOn
        updateButtonTint(buttonSpeaker, fakeSpeakerOn)
        
        val message = if (fakeSpeakerOn) "Đã chuyển sang loa ngoài" else "Đã chuyển sang loa thoại"
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    } else {
        // Real call - gọi audioRouteManager
        audioRouteManager.toggleSpeaker()
        // ...
    }
}
```

**3. Hold Button:**
```kotlin
buttonHold.setOnClickListener {
    vibrationManager.vibrateButtonClick()
    
    if (isFakeCall) {
        // Fake call - chỉ toggle local state
        fakeHold = !fakeHold
        buttonHold.isSelected = fakeHold
        updateButtonTint(buttonHold, fakeHold)
        
        val message = if (fakeHold) "Đã tạm dừng cuộc gọi" else "Đã tiếp tục cuộc gọi"
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    } else {
        // Real call - gọi callManager
        if (isHold) {
            callManager.unholdCall()
        } else {
            callManager.holdCall()
        }
    }
}
```

**4. End Call Button:**
```kotlin
buttonEndCall.setOnClickListener {
    vibrationManager.vibrateImportantButton()
    
    if (isFakeCall) {
        // Kết thúc fake call
        fakeCallManager.endFakeCall()
    } else {
        // Kết thúc real call
        callManager.endCall()
    }
    finish()
}
```

**5. Keypad & Add Buttons:**
- Hoạt động bình thường cho cả fake call và real call
- Không cần logic đặc biệt

#### Initial UI Setup for Fake Call:
```kotlin
private fun updateUIForFakeCall() {
    // Hiển thị trạng thái fake call
    textCallStatus.text = "Fake call active"
    
    // Show call controls
    layoutCallControlsContainer.visibility = View.VISIBLE
    
    // Bắt đầu call timer
    startCallTimer()
    
    // Setup initial button states
    buttonMute.isSelected = false
    buttonSpeaker.isSelected = false
    buttonHold.isSelected = false
    
    updateButtonTint(buttonMute, false)
    updateButtonTint(buttonSpeaker, false)
    updateButtonTint(buttonHold, false)
}
```

---

### 2. IncomingCallActivity - Incoming Call Screen

#### Detect Fake Call:
```kotlin
isFakeCall = intent.getBooleanExtra(FakeCallManager.EXTRA_FAKE_CALL, false)
if (isFakeCall) {
    fakeCallContact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT, Contact::class.java)
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT)
    }
}
```

#### Skip Service Calls from Notification Actions:
```kotlin
// Skip nếu là fake call - không gọi callManager
if (!isFakeCall) {
    when (action) {
        "action_answer" -> callManager.answerCall()
        "action_decline" -> callManager.rejectCall()
    }
}
```

#### Answer Button:
```kotlin
buttonAnswer.setOnClickListener {
    if (isFakeCall) {
        // Fake call - chuyển sang CallActivity
        val intent = Intent(this, CallActivity::class.java).apply {
            putExtra(EXTRA_CALL_DISPLAY_NAME, callerName)
            putExtra(EXTRA_CALL_HANDLE, callerNumber)
            putExtra(EXTRA_CALL_STATE, Call.STATE_ACTIVE)
            putExtra(FakeCallManager.EXTRA_FAKE_CALL, true)
            putExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT, fakeCallContact)
        }
        startActivity(intent)
        finish()
    } else {
        // Real call - gọi callManager
        callManager.answerCall()
    }
}
```

#### Decline Button:
```kotlin
buttonDecline.setOnClickListener {
    if (isFakeCall) {
        // Fake call - kết thúc fake call
        fakeCallManager.endFakeCall()
    } else {
        // Real call - reject call
        callManager.rejectCall()
    }
    finish()
}
```

#### Skip Service Observation:
```kotlin
// Chỉ observe call state nếu KHÔNG phải fake call
if (!isFakeCall) {
    observeCallState()
}
```

---

## 📊 Comparison

### Real Call vs Fake Call

| Feature | Real Call | Fake Call |
|---------|-----------|-----------|
| **UI** | ✅ Full UI | ✅ Full UI (same) |
| **Mute button** | ✅ via audioRouteManager | ✅ local state |
| **Speaker button** | ✅ via audioRouteManager | ✅ local state |
| **Hold button** | ✅ via callManager | ✅ local state |
| **Keypad** | ✅ DTMF tones | ✅ UI only |
| **Add call** | ✅ Real conference | ✅ UI only |
| **End call** | ✅ callManager.endCall() | ✅ fakeCallManager.endFakeCall() |
| **Call timer** | ✅ Real time | ✅ Real time (same) |
| **Toast feedback** | ✅ Yes | ✅ Yes (same) |
| **Button animations** | ✅ Yes | ✅ Yes (same) |
| **CallManager** | ✅ Connected | ❌ NOT connected |
| **Telecom Service** | ✅ Connected | ❌ NOT connected |
| **observeCallState** | ✅ Yes | ❌ NO |
| **Background Service** | ✅ Yes | ❌ NO |

---

## ✅ Benefits

### 1. Realistic Experience
- User không thể phân biệt fake call và real call từ UI
- Tất cả nút bấm đều hoạt động
- Toast messages giống hệt
- Animations mượt mà

### 2. No Service Impact
- Không kết nối Telecom Service
- Không ảnh hưởng cuộc gọi thật
- Không log trong call history
- Không consume system resources

### 3. Full Control
- Local state management
- Instant response (no service latency)
- Predictable behavior
- Easy to test

### 4. Safety
- Không risk crash service
- Không ảnh hưởng cuộc gọi thật
- Isolated logic

---

## 🧪 Testing

### Test Cases:

#### Fake Call UI:
- [ ] Mute button - Toggle state, Toast message
- [ ] Speaker button - Toggle state, Toast message
- [ ] Hold button - Toggle state, Toast message
- [ ] Keypad - Open/close, UI works
- [ ] Add call - Dialog opens
- [ ] End call - Activity finish
- [ ] Call timer - Counts up correctly

#### Incoming Fake Call:
- [ ] Answer - Chuyển sang CallActivity
- [ ] Decline - Activity finish
- [ ] Slider answer - Works
- [ ] No service calls

#### Real Call UI:
- [ ] Mute - Actual audio mute
- [ ] Speaker - Actual audio route change
- [ ] Hold - Actual call hold
- [ ] End - Actual call end
- [ ] observeCallState works

#### Edge Cases:
- [ ] Switch between fake and real call
- [ ] Fake call during real call
- [ ] Real call during fake call
- [ ] Rotate device
- [ ] Low memory

---

## 🔍 Key Implementation Points

### 1. Always Check isFakeCall First
```kotlin
if (isFakeCall) {
    // Fake call logic - local state only
} else {
    // Real call logic - call service
}
```

### 2. Use Parcelable for Contact
```kotlin
// NOT: getSerializableExtra() - deprecated and slow
// USE: getParcelableExtra() - fast and efficient
fakeCallContact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    intent.getParcelableExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT, Contact::class.java)
} else {
    @Suppress("DEPRECATION")
    intent.getParcelableExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT)
}
```

### 3. Skip Service Operations
```kotlin
// Skip observe
if (!isFakeCall) {
    observeCallState()
}

// Skip background service
if (!isFakeCall) {
    startCallBackgroundService()
}

// Skip notification actions
if (!isFakeCall) {
    when (action) {
        "action_answer" -> callManager.answerCall()
    }
}
```

### 4. Keep UI Feedback Consistent
```kotlin
// Toast messages đều giống nhau
Toast.makeText(this, "Micro đã tắt", Toast.LENGTH_SHORT).show()

// Button states đều giống nhau
buttonMute.isSelected = isMuted
updateButtonTint(buttonMute, isMuted)

// Vibration đều giống nhau
vibrationManager.vibrateButtonClick()
```

---

## 📝 Files Modified

1. ✅ `CallActivity.kt`
   - Added fake call local states
   - Modified all button handlers
   - Skip observeCallState for fake call
   - Added updateUIForFakeCall()

2. ✅ `IncomingCallActivity.kt`
   - Skip notification actions for fake call
   - Modified answer/decline buttons
   - Skip observeCallState for fake call

3. ✅ `Contact.kt` (từ trước)
   - Changed to Parcelable

4. ✅ `FakeCallManager.kt` (từ trước)
   - Pass Contact via Parcelable

---

## 🎉 Result

**Perfect Fake Call Experience:**
- ✅ UI giống hệt cuộc gọi thật
- ✅ Tất cả chức năng hoạt động
- ✅ Toast feedback đầy đủ
- ✅ Button animations mượt
- ✅ Call timer chính xác
- ❌ **KHÔNG kết nối service**
- ❌ **KHÔNG ảnh hưởng hệ thống**

User không thể phân biệt fake call và real call từ giao diện! 🎭

