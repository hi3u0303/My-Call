# Responsive Bottom Navigation Margins

## Tổng quan
Hệ thống responsive bottom navigation margins được thiết kế để đảm bảo nội dung của các fragment không bị che khuất bởi bottom navigation trên các thiết bị có kích thước màn hình khác nhau.

## Cấu trúc Dimensions

### 1. Dimensions cho các kích thước màn hình khác nhau:

#### Small Screens (sw320dp)
- `bottom_nav_height`: 48dp
- `fragment_bottom_margin`: 48dp
- `fragment_bottom_margin_with_padding`: 56dp

#### Medium Screens (sw360dp)
- `bottom_nav_height`: 56dp
- `fragment_bottom_margin`: 56dp
- `fragment_bottom_margin_with_padding`: 64dp

#### Large Medium Screens (sw480dp)
- `bottom_nav_height`: 60dp
- `fragment_bottom_margin`: 60dp
- `fragment_bottom_margin_with_padding`: 68dp

#### Large Screens (sw600dp)
- `bottom_nav_height`: 64dp
- `fragment_bottom_margin`: 64dp
- `fragment_bottom_margin_with_padding`: 72dp

#### Tall Screens (h820dp)
- `fragment_bottom_margin`: 60dp
- `fragment_bottom_margin_with_padding`: 68dp

#### Android 8.1+ với Gesture Navigation (v27)
- `fragment_bottom_margin`: 60dp
- `fragment_bottom_margin_with_padding`: 72dp

## Xử lý System Navigation Bar

### Vấn đề
Điện thoại có system navigation bar (bottom status bar) mặc định cần thêm khoảng cách để tránh bị che khuất nội dung.

### Giải pháp
Hệ thống tự động phát hiện và điều chỉnh:
1. **WindowInsetsCompat.Type.systemBars()**: Phát hiện system bars
2. **WindowInsetsCompat.Type.navigationBars()**: Phát hiện navigation bars
3. **Dynamic calculation**: Tính toán tổng khoảng cách cần thiết

### BaseFragment Class
Tất cả fragments kế thừa từ `BaseFragment` để tự động xử lý system navigation bar:

```kotlin
abstract class BaseFragment : Fragment() {
    // Tự động setup system window insets
    // Tự động điều chỉnh bottom margin
    protected abstract fun getMainContentView(): View?
}
```

## Cách sử dụng

### 1. Trong Layout XML (Static)
```xml
android:layout_marginBottom="@dimen/fragment_bottom_margin"
```

### 2. Trong Code (Dynamic - Recommended)
```kotlin
// Fragments tự động kế thừa BaseFragment
class MyFragment : BaseFragment() {
    override fun getMainContentView(): View? {
        return binding.mainContentView
    }
}

// Sử dụng utility class cho custom views
val bottomMargin = BottomNavigationUtils.getFragmentBottomMargin(context)
val totalSpacing = BottomNavigationUtils.getTotalBottomSpacing(context, rootView)

// Áp dụng dynamic margin (tự động tính system nav bar)
BottomNavigationUtils.applyDynamicBottomMargin(view, context)
```

## BottomNavigationUtils Class

### Các phương thức chính:

1. **getFragmentBottomMargin(context)**: Lấy margin cơ bản cho fragment
2. **getBottomNavHeight(context)**: Lấy chiều cao bottom navigation
3. **getTotalBottomSpacing(context, rootView)**: Tính tổng khoảng cách (bao gồm system nav bar)
4. **applyDynamicBottomMargin(view, context)**: Áp dụng margin động (recommended)
5. **applyBottomMargin(view, context)**: Áp dụng margin cơ bản
6. **getActualBottomNavHeight(bottomNavView)**: Lấy chiều cao thực tế của bottom navigation
7. **handleSystemWindowInsets(view, bottomNavView)**: Xử lý system window insets
8. **getScreenWidthCategory(context)**: Xác định loại màn hình

### Screen Width Categories:
- **SMALL**: < 360dp
- **MEDIUM**: 360dp - 479dp  
- **LARGE_MEDIUM**: 480dp - 599dp
- **LARGE**: >= 600dp

## Fragments được cập nhật

### 1. RecentsFragment extends BaseFragment
- RecyclerView sử dụng `@dimen/fragment_bottom_margin` (static)
- Tự động điều chỉnh cho system navigation bar (dynamic)
- `getMainContentView()` returns RecyclerView

### 2. ContactsFragment extends BaseFragment
- FrameLayout container sử dụng `@dimen/fragment_bottom_margin` (static)
- Tự động điều chỉnh cho system navigation bar (dynamic)
- `getMainContentView()` returns FrameLayout container

### 3. FavoritesFragment extends BaseFragment
- FrameLayout container sử dụng `@dimen/fragment_bottom_margin` (static)
- Tự động điều chỉnh cho system navigation bar (dynamic)
- `getMainContentView()` returns FrameLayout container

## Lợi ích

1. **Responsive Design**: Tự động điều chỉnh theo kích thước màn hình
2. **System Navigation Bar Support**: Tự động xử lý điện thoại có/không có navigation bar
3. **Consistency**: Đảm bảo trải nghiệm nhất quán trên mọi thiết bị
4. **Maintainability**: Dễ dàng cập nhật và bảo trì
5. **Flexibility**: Hỗ trợ cả static dimensions và dynamic handling
6. **Future-proof**: Dễ dàng thêm hỗ trợ cho các kích thước màn hình mới
7. **Automatic**: BaseFragment tự động xử lý, không cần code thêm

## Cách thêm hỗ trợ cho kích thước màn hình mới

1. Tạo file `values-swXXXdp/dimens.xml` mới
2. Định nghĩa các dimensions phù hợp:
```xml
<dimen name="fragment_bottom_margin">XXdp</dimen>
<dimen name="fragment_bottom_margin_with_padding">XXdp</dimen>
```
3. Cập nhật `ScreenWidthCategory` enum nếu cần thiết

## Testing

Để test trên các kích thước màn hình khác nhau:
1. Sử dụng Android Studio Device Manager
2. Tạo AVD với các kích thước màn hình khác nhau
3. Kiểm tra margin bottom của các fragment
4. Đảm bảo nội dung không bị che khuất bởi bottom navigation
