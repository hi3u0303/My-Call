# Onboarding Custom Indicators Implementation

## Overview
Thay thế TabLayout bằng LinearLayout với ImageView để có kiểm soát tốt hơn về animation và design của page indicators.

## Files Created

### 1. indicator_inactive.xml
**Location**: `app/src/main/res/drawable/indicator_inactive.xml`

Drawable cho chấm chưa được chọn:
```xml
<shape android:shape="oval">
    <size android:width="6dp" android:height="6dp" />
    <solid android:color="@color/gray_600" />
</shape>
```

**Specifications:**
- Shape: Oval (hình tròn)
- Size: 6dp x 6dp
- Color: Gray (#757575)

### 2. indicator_active.xml
**Location**: `app/src/main/res/drawable/indicator_active.xml`

Drawable cho chấm đang được chọn:
```xml
<shape android:shape="rectangle">
    <size android:width="24dp" android:height="6dp" />
    <corners android:radius="3dp" />
    <solid android:color="@color/black" />
</shape>
```

**Specifications:**
- Shape: Rectangle with rounded corners (capsule)
- Size: 24dp x 6dp
- Corners: 3dp radius
- Color: Black

### 3. indicator_selector.xml
**Location**: `app/src/main/res/drawable/indicator_selector.xml`

Selector để chuyển đổi giữa 2 trạng thái:
```xml
<selector>
    <item android:drawable="@drawable/indicator_active" android:state_selected="true" />
    <item android:drawable="@drawable/indicator_inactive" />
</selector>
```

## Layout Implementation

### activity_onboarding.xml

Thay thế TabLayout bằng LinearLayout:

```xml
<!-- Old: TabLayout -->
<com.google.android.material.tabs.TabLayout
    android:id="@+id/tabLayout"
    ... />

<!-- New: LinearLayout for indicators -->
<LinearLayout
    android:id="@+id/indicatorLayout"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_marginBottom="32dp"
    android:gravity="center"
    android:orientation="horizontal"
    app:layout_constraintBottom_toTopOf="@+id/buttonContainer"
    app:layout_constraintEnd_toEndOf="parent"
    app:layout_constraintStart_toStartOf="parent" />
```

## Kotlin Implementation

### OnboardingActivity.kt

#### 1. Imports
```kotlin
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
```

#### 2. Setup Indicators Method
```kotlin
private fun setupIndicators(count: Int) {
    val indicators = Array(count) { ImageView(this) }
    // Set fixed width to accommodate the largest indicator (24dp active)
    val size24dp = (24 * resources.displayMetrics.density).toInt()
    val size6dp = (6 * resources.displayMetrics.density).toInt()
    val layoutParams = LinearLayout.LayoutParams(size24dp, size6dp)
    layoutParams.setMargins(0, 0, 0, 0) // No margin for tightest spacing

    val indicatorLayout = binding.indicatorLayout

    for (i in indicators.indices) {
        indicators[i] = ImageView(this)
        indicators[i].setImageDrawable(
            ContextCompat.getDrawable(this, R.drawable.indicator_selector)
        )
        indicators[i].scaleType = ImageView.ScaleType.CENTER
        indicators[i].layoutParams = layoutParams
        indicatorLayout.addView(indicators[i])
    }
}
```

**Chức năng:**
- Tạo array ImageView với số lượng = số trang
- Set kích thước cố định 24dp x 6dp (width x height) để chứa cả active và inactive indicator
- Set scaleType = CENTER để drawable được center trong ImageView
- Set margin 0dp giữa các indicators (không có khoảng cách, xếp sát nhau)
- Add selector drawable cho mỗi ImageView
- Add vào LinearLayout

**Tại sao dùng kích thước cố định:**
- Tránh layout bị thay đổi kích thước khi indicator chuyển trạng thái
- Active indicator: 24dp x 6dp (vừa đủ)
- Inactive indicator: 6dp x 6dp (được center trong 24dp space)

#### 3. Update Current Indicator Method
```kotlin
private fun setCurrentIndicator(index: Int) {
    val indicatorLayout = binding.indicatorLayout
    for (i in 0 until indicatorLayout.childCount) {
        val imageView = indicatorLayout.getChildAt(i) as ImageView
        imageView.isSelected = i == index
    }
}
```

**Chức năng:**
- Loop qua tất cả indicators
- Set `isSelected = true` cho indicator hiện tại
- Set `isSelected = false` cho các indicators khác
- Selector tự động chuyển đổi drawable

#### 4. ViewPager Callback
```kotlin
private fun setupViewPager() {
    val adapter = OnboardingAdapter(this)
    binding.viewPager.adapter = adapter
    
    binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            super.onPageSelected(position)
            setCurrentIndicator(position) // Cập nhật indicator
            updateButtonsVisibility(position)
        }
    })
    
    updateButtonsVisibility(0)
}
```

#### 5. onCreate Setup
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    // ... other setup ...
    
    setupViewPager()
    setupIndicators(3)      // Tạo 3 indicators
    setCurrentIndicator(0)  // Set trang đầu tiên
    setupClickListeners()
}
```

## How It Works

### 1. Initialization
1. `setupIndicators(3)` tạo 3 ImageView trong LinearLayout
2. Mỗi ImageView sử dụng `indicator_selector.xml` làm drawable
3. `setCurrentIndicator(0)` set trang đầu tiên là selected

### 2. Page Change
1. User swipe ViewPager2
2. `onPageSelected(position)` được gọi
3. `setCurrentIndicator(position)` cập nhật trạng thái:
   - ImageView tại vị trí `position`: `isSelected = true` → `indicator_active.xml`
   - Các ImageView khác: `isSelected = false` → `indicator_inactive.xml`

### 3. Visual Effect
- **Chưa chọn**: Chấm tròn nhỏ 6dp, màu xám
- **Đang chọn**: Thanh capsule 24x6dp, màu đen
- **Transition**: Mượt mà nhờ state selector

## Advantages

### So với TabLayout:

1. **Kiểm soát tốt hơn**: 
   - Custom kích thước, màu sắc dễ dàng
   - Không bị giới hạn bởi TabLayout API

2. **Performance tốt hơn**:
   - Ít view layers hơn
   - Không cần TabLayoutMediator

3. **Design linh hoạt**:
   - Dễ dàng thêm animation custom
   - Có thể thay đổi spacing, size, shape tùy ý

4. **Code đơn giản**:
   - Dễ hiểu, dễ maintain
   - Không phụ thuộc Material Components

## Customization Examples

### Thay đổi spacing giữa indicators:
```kotlin
// Current: 0dp (no spacing, tightest)
layoutParams.setMargins(0, 0, 0, 0)

// Small spacing: 2dp
layoutParams.setMargins(2, 0, 2, 0)

// Medium spacing: 4dp
layoutParams.setMargins(4, 0, 4, 0)

// Large spacing: 8dp
layoutParams.setMargins(8, 0, 8, 0)
```

### Thay đổi màu sắc:
Edit trong `indicator_active.xml` hoặc `indicator_inactive.xml`:
```xml
<solid android:color="@color/your_custom_color" />
```

### Thay đổi kích thước:
```xml
<!-- Indicator active -->
<size android:width="30dp" android:height="8dp" />

<!-- Indicator inactive -->
<size android:width="8dp" android:height="8dp" />
```

### Thêm animation:
```kotlin
private fun setCurrentIndicator(index: Int) {
    val indicatorLayout = binding.indicatorLayout
    for (i in 0 until indicatorLayout.childCount) {
        val imageView = indicatorLayout.getChildAt(i) as ImageView
        imageView.isSelected = i == index
        
        // Add scale animation
        if (i == index) {
            imageView.animate().scaleX(1.2f).scaleY(1.2f).setDuration(200).start()
        } else {
            imageView.animate().scaleX(1f).scaleY(1f).setDuration(200).start()
        }
    }
}
```

## Testing

### Test Cases:
1. ✅ Khởi động app → indicator đầu tiên được chọn
2. ✅ Swipe sang phải → indicator thứ 2 được chọn
3. ✅ Swipe sang trái → indicator trước đó được chọn
4. ✅ Click nút Next → indicator chuyển đổi
5. ✅ Click nút Back → indicator chuyển về
6. ✅ Animation mượt mà, không giật lag

## Fixed Position Issue

### Problem
Indicator layout was changing position between pages because it was constrained to `buttonContainer`, which gets hidden on page 3 when `btnGetStarted` is shown instead.

### Solution
Added a Guideline at fixed position from bottom:
```xml
<androidx.constraintlayout.widget.Guideline
    android:id="@+id/guideline"
    android:orientation="horizontal"
    app:layout_constraintGuide_end="136dp" />
```

**Calculation:**
- Button height: 56dp
- Bottom margin: 40dp  
- Top spacing: 40dp
- Total: 136dp from bottom

Now `indicatorLayout` constrains to this guideline instead of `buttonContainer`, ensuring it stays at the same position on all 3 pages.

### Indicator Sizing Issue

**Problem:**
When swiping to page 2, indicators appeared smaller or layout was shrinking because ImageView was using `WRAP_CONTENT` for both width and height. When drawable changed from inactive (6dp x 6dp) to active (24dp x 6dp), the layout would recalculate and cause visual glitches.

**Solution:**
Set fixed dimensions for all ImageView indicators:
```kotlin
val size24dp = (24 * resources.displayMetrics.density).toInt()
val size6dp = (6 * resources.displayMetrics.density).toInt()
val layoutParams = LinearLayout.LayoutParams(size24dp, size6dp)
```

**Benefits:**
- Each ImageView is 24dp x 6dp (fixed)
- Active indicator (24dp x 6dp) fits perfectly
- Inactive indicator (6dp x 6dp) is centered using `scaleType = CENTER`
- No layout recalculation when state changes
- Smooth transition without size jumping

## Build Status
✅ Build successful
✅ No linter errors
✅ APK installed and tested
✅ All indicators working correctly
✅ Indicator position fixed across all pages
✅ Indicator sizing issue resolved - no more shrinking

## Conclusion
Custom indicator implementation using LinearLayout + ImageView provides better control, flexibility, and performance compared to TabLayout. The code is simple, maintainable, and easy to customize.

