# Quy Tắc Nghiệp Vụ (Business Rules) — PolyCoffee

## 1. Phân Quyền & Quản Lý Phiên (Auth & Role)
* **Vai trò người dùng:** `user.isRole() == true` tương ứng với **Manager (Quản lý)**; `user.isRole() == false` tương ứng với **Employee (Nhân viên)**.
* **Lưu & xóa session:** `AuthUtil.setUser` lưu đối tượng `User` vào session với key `"user"`; `AuthUtil.clear` chỉ xóa attribute `"user"` (không hủy toàn bộ session).
* **Điều hướng sau đăng nhập (`POST /auth/login`):**
    * Nếu có `REDIRECT_URL` trong session: chuyển hướng tới `REDIRECT_URL` và xóa attribute `REDIRECT_URL`.
    * Nếu không có `REDIRECT_URL`: `role == true` chuyển hướng tới `/employee/pos?tab=stats`; `role == false` chuyển hướng tới `/employee/pos`.
* **Truy cập trang cá nhân (`GET /auth/profile`):** Chưa đăng nhập (`AuthUtil.getUser(req) == null`) thì chuyển hướng về `/auth/login`; đã đăng nhập thì mở `/views/auth/profile.jsp`.
* **Kiểm tra quyền trên các route `/manager/*`:**
    * `BillController.doPost` kiểm tra `!user.isRole()` và trả về `403 SC_FORBIDDEN`.
    * `BillController.doGet` phân tách dữ liệu theo `user.isRole()` (`searchBills` / `getBillById` cho Manager; `searchUserBills` / `getBill` theo `userId` cho Employee).
    * `CategoryController` và `DrinkController` hiện không kiểm tra `user.isRole()` trực tiếp trong code Servlet (nếu có chặn route/role thì nằm ở Filter cấu hình ngoài, nếu không có Filter thì mọi request tới URL đều đi thẳng vào Servlet).

## 2. Xác Thực & Kiểm Tra Dữ Liệu Đầu Vào (Validation & ParamUtil)
* **Quy tắc chuẩn hóa tham số (`ParamUtil`):**
    * `getString`: trả về chuỗi đã `.trim()`, hoặc `""` nếu param `null`.
    * `getInt`: parse số nguyên; nếu lỗi định dạng hoặc rỗng/null thì trả về `0`.
    * `getDate`: parse theo pattern truyền vào; rỗng/null hoặc sai định dạng thì trả về `null`.
* **Đăng nhập (`AuthService.login(email, password)`):**
    * Tìm user qua `userRepository.findByEmail(email)`.
    * Chỉ trả về `User` khi `user != null`, `user.isActive() == true` (tài khoản đang hoạt động), và `user.getPassword().equals(password)` (so khớp chuỗi có phân biệt chữ hoa/thường và không hash ở tầng `AuthService`). Ngược lại trả về `null`.
* **Danh mục (`CategoryController` / `CategoryService`):**
    * `id > 0` thực hiện `updateCategory(id, name)` (chỉ cập nhật `name` nếu `category != null`, giữ nguyên trạng thái `active` hiện tại).
    * `id <= 0` thực hiện `createCategory(name)` và mặc định đặt `active = true`.
    * Tầng `CategoryService` hiện không tự validate độ dài chuỗi, trùng tên hay chặn `name` rỗng (nếu có ràng buộc DB/Entity hoặc `CategoryRepository` thì kiểm tra thêm ở lớp đó).
* **Đồ uống (`DrinkController` / `DrinkService`):**
    * `id > 0` cập nhật đồ uống hiện có (`drinkService.updateDrink(drink)`); `id <= 0` tạo đồ uống mới (`drinkService.createDrink(drink)`).
    * `active`: nhận giá trị `1` tương ứng `true`, các giá trị khác `1` (bao gồm cả khi `ParamUtil.getInt` lỗi/rỗng trả về `0`) cho `active = false`.
    * `price`: đọc qua `ParamUtil.getInt(req, "price")`; tầng `DrinkService` hiện chuyển thẳng entity sang `DrinkRepository` mà chưa chặn `price <= 0` tại service.
    * `categoryId`: tìm qua `categoryService.getCategoryById(ParamUtil.getInt(req, "categoryId"))`; nếu `categoryId` không tồn tại hoặc không hợp lệ thì phụ thuộc kết quả `findById` / ràng buộc khóa ngoại khi lưu.

## 3. Ràng Buộc Nghiệp Vụ & Trạng Thái Dữ Liệu
* **Hóa đơn (`BillController` / `BillService`):**
    * Các trạng thái hóa đơn trong `BillService`: `BillStatus.WAITING`, `BillStatus.FINISHED`, `BillStatus.CANCELLED`.
    * Xem danh sách (`GET /manager/bills`): `role == true` gọi `billService.searchBills(query, status)`; `role == false` gọi `billService.searchUserBills(userId, query, status)`.
    * Xem chi tiết (`id > 0`): `role == true` gọi `billService.getBillById(detailId)`; `role == false` gọi `billService.getBill(detailId, userId)`.
    * Cập nhật trạng thái (`POST /manager/bills`): chỉ gọi `billService.updateStatus(billId, status)` khi `billId > 0` và `status != null && !status.isEmpty()`; trong `BillService.updateStatus`, dùng `BillStatus.valueOf(status)` (sẽ ném `IllegalArgumentException` nếu chuỗi `status` không khớp tên enum) và cập nhật trực tiếp trạng thái hóa đơn nếu tìm thấy.
    * Thao tác trên hóa đơn POS / Guest (`BillService`):
        * `addDrinkToBill`: nếu `billId == null || billId == 0` thì tạo hóa đơn mới trạng thái `BillStatus.WAITING` với mã `BILL-<timestamp>`, `quantity = 1`, tính lại `total` và persist; nếu thêm vào hóa đơn có sẵn thì chỉ thao tác khi `bill != null && bill.getStatus() == BillStatus.WAITING` (ngược lại trả về `0`), cộng dồn `quantity` nếu trùng `drinkId` hoặc thêm `BillDetail` mới, rồi cập nhật lại `total`.
        * `updateQuantity` và `updateNote`: chỉ áp dụng khi hóa đơn tồn tại và đang ở trạng thái `BillStatus.WAITING`; với `updateQuantity`, nếu `quantity <= 0` thì xóa `BillDetail` và cập nhật lại `total`.
        * `checkout` và `acceptBill`: chuyển hóa đơn từ `BillStatus.WAITING` sang `BillStatus.FINISHED`.
        * `cancel`: chuyển hóa đơn từ `BillStatus.WAITING` sang `BillStatus.CANCELLED`.
        * `checkoutGuestBill`: tạo hóa đơn `GUEST-<timestamp>` trạng thái `BillStatus.WAITING`, tính tổng tiền theo danh sách `items`, áp dụng `GuestVoucher` nếu chưa dùng (`!gv.getIsUsed()`) và thuộc về đúng `guest`, tính `total = Math.max(0, total - discountAmount)`, và cộng điểm cho `guest` theo công thức `total / 1000` (`1000 VND = 1 Point`) nếu `guest != null`.
* **Xóa Danh mục & Đồ uống:**
    * `CategoryService.deleteCategory(id)`: kiểm tra `categoryRepo.countDrinksInCategory(id)`; nếu `drinkCount > 0` thì **soft delete** (`category.setActive(false)` và `update`), nếu `drinkCount == 0` (hoặc `<= 0`) thì **hard delete** (`categoryRepo.delete(id)`).
    * `DrinkService.deleteDrink(id)`: gọi trực tiếp `drinkRepo.delete(id)` (nếu đồ uống đang được tham chiếu ở bảng chi tiết hóa đơn thì phụ thuộc cấu hình cascade/foreign key của DB/Entity).
* **Upload & xóa file ảnh (`FileUtil` / MinIO):**
    * Bucket sử dụng: `"polycoffee"` trên MinIO (`http://127.0.0.1:9000`); tên file được làm sạch ký tự không phải chữ/số thành `_` và ghép prefix `System.currentTimeMillis() + "_"`.
    * Khi cập nhật đồ uống (`DrinkController.doPost` với `id > 0`) và `FileUtil.upload` trả về tên file khác rỗng (`!image.isEmpty()`), hệ thống xóa ảnh cũ qua `FileUtil.delete` và gán tên ảnh mới; nếu không có ảnh mới hoặc upload lỗi thì `FileUtil.upload` trả về `""` và giữ nguyên ảnh cũ.

## 4. Kết Nối Cơ Sở Dữ Liệu & Ngoại Lệ
* **Quản lý `EntityManager` & Transaction (`JpaUtil` / `BillService`):** Dùng singleton `EntityManagerFactory` (`"default"`), mỗi thao tác lấy `EntityManager` mới qua `JpaUtil.getEntityManager()`. Các phương thức ghi dữ liệu phức tạp trong `BillService` (`addDrinkToBill`, `updateQuantity`, `updateNote`, `checkoutGuestBill`, `updateStatus`, `acceptBill`) đều mở transaction, `commit()` khi thành công, `rollback()` nếu transaction đang active khi có exception, đóng `EntityManager` ở `finally`, và ném lại (`throw e`) exception gốc.
* **Xử lý lỗi tại Controller (`DrinkController.doPost`):** Khi `DrinkService` ném exception, bắt lỗi và lưu thông báo vào session attribute `"error"` (`"Error saving product: " + e.getMessage()`); khi thành công lưu session attribute `"message"` (`"Product saved successfully!"`), sau đó redirect về `/employee/pos?tab=drinks`.
* **Các ngoại lệ khác:** `AuthService.login` không ném exception khi sai thông tin mà trả về `null`; `BillService.updateStatus` có thể ném `IllegalArgumentException` nếu `status` không hợp lệ; các lỗi DB/ràng buộc khác sẽ nổi lên tầng gọi nếu không được catch.[cite: 5, 6, 7, 8, 9, 10]
# AuthUtil
public final class AuthUtil {
public static final String SESSION_USER = "user";

    public static void setUser(HttpServletRequest request, User user) {
        HttpSession session = request.getSession();
        session.setAttribute(SESSION_USER, user);
    }

    public static User getUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return (session != null) ? (User) session.getAttribute(SESSION_USER) : null;
    }

    public static boolean isAuthenticated(HttpServletRequest request) {
        return getUser(request) != null;
    }

    public static boolean isManager(HttpServletRequest request) {
        User u = getUser(request);
        return u != null && u.isRole();
    }

    public static void clear(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(SESSION_USER);
        }
    }
}
# FileUtil
public final class FileUtil {
private static final String BUCKET_NAME = "polycoffee";
private static final String MINIO_URL = "http://127.0.0.1:9000";
private static final String ACCESS_KEY = "admin";
private static final String SECRET_KEY = "123456789";

    private static MinioClient minioClient;

    static {
        try {
            minioClient = MinioClient.builder()
                    .endpoint(MINIO_URL)
                    .credentials(ACCESS_KEY, SECRET_KEY)
                    .build();

            boolean isExist = minioClient.bucketExists(BucketExistsArgs.builder().bucket(BUCKET_NAME).build());
            if (!isExist) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(BUCKET_NAME).build());
            }
            
            // Always set bucket policy to public for read-only access to ensure images are visible
            String policy = "{\n" +
                    "  \"Version\": \"2012-10-17\",\n" +
                    "  \"Statement\": [\n" +
                    "    {\n" +
                    "      \"Effect\": \"Allow\",\n" +
                    "      \"Principal\": { \"AWS\": [ \"*\" ] },\n" +
                    "      \"Action\": [ \"s3:GetBucketLocation\", \"s3:ListBucket\" ],\n" +
                    "      \"Resource\": [ \"arn:aws:s3:::" + BUCKET_NAME + "\" ]\n" +
                    "    },\n" +
                    "    {\n" +
                    "      \"Effect\": \"Allow\",\n" +
                    "      \"Principal\": { \"AWS\": [ \"*\" ] },\n" +
                    "      \"Action\": [ \"s3:GetObject\" ],\n" +
                    "      \"Resource\": [ \"arn:aws:s3:::" + BUCKET_NAME + "/*\" ]\n" +
                    "    }\n" +
                    "  ]\n" +
                    "}";
            minioClient.setBucketPolicy(
                io.minio.SetBucketPolicyArgs.builder().bucket(BUCKET_NAME).config(policy).build());
        } catch (Exception e) {
            System.err.println("Error initializing MinIO: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static String upload(HttpServletRequest request, String name) {
        if (minioClient == null) {
            System.err.println("MinIO Client not initialized!");
            return "";
        }
        try {
            Part part = request.getPart(name);
            if (part == null || part.getSize() <= 0)
                return "";

            String fileName = part.getSubmittedFileName();
            if (fileName == null || fileName.isEmpty())
                return "";

            String ext = "";
            int dotIdx = fileName.lastIndexOf(".");
            if (dotIdx >= 0) {
                ext = fileName.substring(dotIdx);
            }
            
            // Sanitize filename to be alphanumeric
            String safeBaseName = fileName.substring(0, dotIdx >= 0 ? dotIdx : fileName.length())
                                         .replaceAll("[^a-zA-Z0-9]", "_");
            
            String uniqueName = System.currentTimeMillis() + "_" + safeBaseName + ext;

            try (InputStream is = part.getInputStream()) {
                minioClient.putObject(
                        PutObjectArgs.builder()
                                .bucket(BUCKET_NAME)
                                .object(uniqueName)
                                .stream(is, part.getSize(), -1)
                                .contentType(part.getContentType())
                                .build());
            }

            // Return only the object name, the ImageServlet will handle proxying
            return uniqueName;
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    public static boolean delete(HttpServletRequest request, String fileName) {
        if (fileName == null || fileName.isEmpty())
            return false;
        try {
            // If fileName is full url, extract just the object name
            if (fileName.startsWith(MINIO_URL)) {
                fileName = fileName.substring(fileName.lastIndexOf("/") + 1);
            }
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(BUCKET_NAME)
                            .object(fileName)
                            .build());
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static InputStream getFile(String fileName) {
        if (minioClient == null || fileName == null || fileName.isEmpty())
            return null;
        try {
            // If fileName is full url, extract just the object name
            if (fileName.startsWith(MINIO_URL)) {
                fileName = fileName.substring(fileName.lastIndexOf("/") + 1);
            }
            return minioClient.getObject(
                    io.minio.GetObjectArgs.builder()
                            .bucket(BUCKET_NAME)
                            .object(fileName)
                            .build());
        } catch (Exception e) {
            return null;
        }
    }
}
# JpaUtil

* JPA Utility — singleton EntityManagerFactory.
* Call {@link #getEntityManager()} to obtain a new EntityManager per request/operation.
  
public final class JpaUtil {

    private static volatile EntityManagerFactory EMF;

    private JpaUtil() {}

    private static EntityManagerFactory getFactory() {
        EntityManagerFactory local = EMF;
        if (local == null) {
            synchronized (JpaUtil.class) {
                local = EMF;
                if (local == null) {
                    local = Persistence.createEntityManagerFactory("default");
                    EMF = local;
                }
            }
        }
        return local;
    }

    public static EntityManager getEntityManager() {
        return getFactory().createEntityManager();
    }

    public static void close() {
        EntityManagerFactory local = EMF;
        if (local != null && local.isOpen()) {
            local.close();
        }
    }
}
# ParamUtil

public final class ParamUtil 
public static String getString(HttpServletRequest request, String name) {
String val = request.getParameter(name);
return (val != null) ? val.trim() : "";
}

    public static int getInt(HttpServletRequest request, String name) {
        try {
            return Integer.parseInt(request.getParameter(name));
        } catch (Exception e) {
            return 0;
        }
    }

    public static Date getDate(HttpServletRequest request, String name, String pattern) {
        try {
            String value = request.getParameter(name);
            if (value == null || value.isEmpty()) return null;
            return new SimpleDateFormat(pattern).parse(value);
        } catch (Exception e) {
            return null;
        }
    }
}
