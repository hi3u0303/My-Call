# Avatar Helper Implementation

## Tổng quan

Đã tạo `AvatarHelper` class để xử lý logic hiển thị avatar cho contacts với các tính năng:

1. **Hiển thị avatar mặc định** - 1 hoặc 2 chữ cái đầu của contact_name (không tính ký tự đặc biệt)
2. **Lấy kích thước thực của ImageView** - Theo dp và chuyển đổi sang pixels
3. **Sử dụng đúng context** - Để avatar không bị vỡ ảnh
4. **Tự động tạo avatar với màu sắc** - Dựa trên tên contact

## Các class đã tạo/cập nhật

### 1. AvatarHelper.kt (mới)
- Class chính để xử lý avatar
- Method `setupAvatar()` - Thiết lập avatar cho ImageView
- Method `createInitialAvatar()` - Tạo avatar với chữ cái đầu
- Method `getImageViewSizeInPixels()` - Lấy kích thước thực của ImageView
- Method `createCustomSizeAvatar()` - Tạo avatar với kích thước tùy chỉnh

### 2. Contact.kt (đã có sẵn)
- Method `getInitials()` - Lấy 1-2 chữ cái đầu từ tên
- Xử lý các trường hợp đặc biệt: tên rỗng, 1 từ, nhiều từ

### 3. CallActivity.kt (cập nhật)
- Thêm `AvatarHelper` instance
- Cập nhật `setupAvatarWithContactInfo()` để sử dụng AvatarHelper
- Loại bỏ logic avatar cũ

### 4. ContactAdapter.kt (cập nhật)
- Thêm `AvatarHelper` instance
- Thêm `imageContactAvatar` trong ViewHolder
- Cập nhật `onBindViewHolder()` để hiển thị avatar

### 5. item_contact.xml (cập nhật)
- Thêm `ImageView` cho avatar
- Kích thước 40dp x 40dp
- Background tròn với `avatar_circle.xml`

### 6. avatar_circle.xml (mới)
- Drawable tròn cho avatar background
- Màu sắc mặc định và viền trắng

## Cách sử dụng

### 1. Thiết lập avatar cho contact
```kotlin
val avatarHelper = AvatarHelper(context)

// Với Contact object
avatarHelper.setupAvatar(imageView, contact)

// Với tên và photo URI
avatarHelper.setupAvatar(imageView, name, photoUri)
```

### 2. Tạo avatar với kích thước tùy chỉnh
```kotlin
// Tạo avatar 64dp
val avatar = avatarHelper.createCustomSizeAvatar("AB", 64)

// Tạo avatar 32dp
val smallAvatar = avatarHelper.createCustomSizeAvatar("CD", 32)
```

### 3. Sử dụng trong Adapter
```kotlin
class ContactAdapter(...) {
    private lateinit var avatarHelper: AvatarHelper
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        if (!::avatarHelper.isInitialized) {
            avatarHelper = AvatarHelper(parent.context)
        }
        // ...
    }
    
    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        val contact = contactList[position]
        avatarHelper.setupAvatar(holder.imageContactAvatar, contact)
    }
}
```

## Tính năng chính

### 1. Logic hiển thị avatar
- **Có ảnh**: Hiển thị ảnh từ `photoUri`
- **Không có ảnh, có tên**: Tạo avatar với chữ cái đầu
- **Không có ảnh, không có tên**: Hiển thị icon mặc định

### 2. Tạo avatar với chữ cái đầu
- Sử dụng `Contact.getInitials()` để lấy 1-2 chữ cái đầu
- **Chỉ lấy chữ cái thường (a-z, A-Z) và số (0-9)**
- **Loại bỏ tất cả ký tự đặc biệt** như: . , / ) ( $ # @ % ^ & *
- Màu nền ngẫu nhiên dựa trên hash của tên
- Kích thước text = 40% của avatar size
- Font: DEFAULT_BOLD, màu trắng

### 3. Kích thước avatar
- **Tự động**: Lấy kích thước thực của ImageView
- **Fallback**: 48dp nếu không lấy được kích thước
- **Tùy chỉnh**: Có thể tạo avatar với kích thước bất kỳ

### 4. Màu sắc avatar
- 10 màu sắc khác nhau
- Màu được chọn dựa trên hash của initials
- Màu sắc nhất quán cho cùng một tên

## Xử lý các trường hợp đặc biệt

### 1. Tên rỗng hoặc null
- Hiển thị icon mặc định `ic_person`

### 2. Tên có ký tự đặc biệt
- `Contact.getInitials()` tự động loại bỏ ký tự đặc biệt
- **Chỉ giữ lại chữ cái thường (a-z, A-Z) và số (0-9)**
- **Loại bỏ**: . , / ) ( $ # @ % ^ & * và các ký tự đặc biệt khác
- Ví dụ: "John.Doe" → "JD", "User@Name" → "UN"

### 3. Tên có nhiều từ
- Lấy chữ cái đầu của từ đầu tiên và từ cuối cùng
- Ví dụ: "Nguyễn Văn A" -> "NA"

### 4. Tên có 1 từ
- Lấy chữ cái đầu của từ đó
- Ví dụ: "Nguyễn" -> "N"

### 5. Tên có khoảng trắng thừa
- `Contact.getInitials()` tự động trim và xử lý

## Performance

### 1. Caching
- Avatar được tạo mỗi lần (không cache)
- Có thể thêm caching nếu cần

### 2. Memory
- Bitmap được tạo với `ARGB_8888` config
- Kích thước tối ưu dựa trên ImageView size

### 3. Context
- Sử dụng đúng context để tránh memory leak
- Context được truyền vào constructor

## Ví dụ cụ thể

### Lọc ký tự đặc biệt:
```
"John.Doe" → "JD"
"Mary-Jane" → "MJ" 
"Bob@Smith" → "BS"
"Alice#123" → "A1"
"Tom$Wilson" → "TW"
"Jane%Brown" → "JB"
"Mike^Davis" → "MD"
"Lisa&Jones" → "LJ"
"Dave*Miller" → "DM"
"Test.User" → "TU"
"User/Name" → "UN"
"Name(Test)" → "NT"
"!@#$%" → "?"
"A.B.C.D" → "AD"
"Test123" → "T1"
"User123Name" → "UN"
```

### Xử lý tiếng Việt và ký tự Unicode:
```
"Nguyễn Văn A" → "NA"
"Trần Thị B" → "TB"
"Lê Văn C" → "LC"
"中文名字" → "?" (không có chữ cái Latin)
"한국이름" → "?" (không có chữ cái Latin)
"日本語名前" → "?" (không có chữ cái Latin)
```

## Example Usage

Xem file `AvatarUsageExample.kt` để biết cách sử dụng chi tiết.

## Lưu ý

- Avatar được tạo với kích thước thực của ImageView
- Sử dụng đúng context để tránh vỡ ảnh
- Màu sắc avatar nhất quán cho cùng một tên
- Tự động xử lý các trường hợp đặc biệt
- Performance tốt với RecyclerView
