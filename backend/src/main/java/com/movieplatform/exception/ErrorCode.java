package com.movieplatform.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    UNCATEGORIZED_EXCEPTION(9999, "Lỗi hệ thống không xác định", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_KEY(1001, "Dữ liệu đầu vào không hợp lệ", HttpStatus.BAD_REQUEST),
    UNAUTHENTICATED(1002, "Chưa đăng nhập hoặc phiên đăng nhập đã hết hạn", HttpStatus.UNAUTHORIZED),
    UNAUTHORIZED(1003, "Bạn không có quyền thực hiện thao tác này", HttpStatus.FORBIDDEN),
    ACCOUNT_LOCKED(1004, "Tài khoản của bạn đã bị khóa bởi quản trị viên", HttpStatus.FORBIDDEN),
    RATE_LIMIT_EXCEEDED(1005, "Bạn thao tác quá nhanh, vui lòng thử lại sau", HttpStatus.TOO_MANY_REQUESTS),
    EMAIL_EXISTED(1006, "Email này đã được đăng ký trong hệ thống", HttpStatus.CONFLICT),
    INVALID_CREDENTIALS(1007, "Email hoặc mật khẩu không đúng", HttpStatus.UNAUTHORIZED),
    USER_NOT_FOUND(1008, "Không tìm thấy người dùng", HttpStatus.NOT_FOUND),
    USER_MUTED(1009, "Tài khoản của bạn đang bị hạn chế bình luận", HttpStatus.FORBIDDEN),
    CANNOT_MODIFY_STAFF(1010, "Không thể khóa hoặc xóa tài khoản quản trị viên khác", HttpStatus.FORBIDDEN),
    INVALID_PASSWORD(1011, "Mật khẩu hiện tại không đúng hoặc mật khẩu mới không đạt chính sách", HttpStatus.BAD_REQUEST),

    FILM_NOT_FOUND(2001, "Không tìm thấy phim yêu cầu", HttpStatus.NOT_FOUND),
    SLUG_CONFLICT(2002, "Đường dẫn (slug) đã tồn tại, vui lòng chọn slug khác", HttpStatus.CONFLICT),
    SEASON_NOT_FOUND(2003, "Không tìm thấy mùa phim", HttpStatus.NOT_FOUND),
    DUPLICATE_SEASON_NUMBER(2004, "Số mùa đã tồn tại trong bộ phim này", HttpStatus.CONFLICT),
    EPISODE_NOT_FOUND(2005, "Không tìm thấy tập phim", HttpStatus.NOT_FOUND),
    DUPLICATE_EPISODE_NUMBER(2006, "Số tập đã tồn tại trong mùa phim này", HttpStatus.CONFLICT),
    INVALID_STREAM_URL(2007, "URL nguồn phát phải là HTTPS hợp lệ (.m3u8, .mp4 hoặc tên miền cho phép)", HttpStatus.BAD_REQUEST),
    STREAM_SOURCE_NOT_FOUND(2008, "Không tìm thấy nguồn phát", HttpStatus.NOT_FOUND),
    INVALID_SUBTITLE_FILE(2009, "Tệp phụ đề phải có định dạng .vtt hoặc .srt UTF-8 và tối đa 5 MB", HttpStatus.BAD_REQUEST),
    SUBTITLE_NOT_FOUND(2010, "Không tìm thấy phụ đề", HttpStatus.NOT_FOUND),
    TAXONOMY_IN_USE(2011, "Danh mục đang gắn với phim đã xuất bản, vui lòng ẩn hoặc chuyển phim trước khi xóa", HttpStatus.CONFLICT),
    TAXONOMY_DUPLICATE(2012, "Tên hoặc slug danh mục đã tồn tại", HttpStatus.CONFLICT),
    TAXONOMY_NOT_FOUND(2013, "Không tìm thấy danh mục", HttpStatus.NOT_FOUND),
    PERSON_NOT_FOUND(2014, "Không tìm thấy thông tin diễn viên / đạo diễn", HttpStatus.NOT_FOUND),
    BANNER_NOT_FOUND(2015, "Không tìm thấy banner trang chủ", HttpStatus.NOT_FOUND),

    WATCHLIST_LIMIT_REACHED(3001, "Bạn đã đạt giới hạn tối đa số lượng danh sách phát", HttpStatus.BAD_REQUEST),
    WATCHLIST_DUPLICATE_NAME(3002, "Tên danh sách đã tồn tại trong tài khoản của bạn", HttpStatus.CONFLICT),
    WATCHLIST_NOT_FOUND(3003, "Không tìm thấy danh sách phát", HttpStatus.NOT_FOUND),
    COMMENT_NOT_FOUND(3004, "Không tìm thấy bình luận", HttpStatus.NOT_FOUND),
    COMMENT_RATE_LIMITED(3005, "Bạn đang gửi bình luận quá nhanh, vui lòng đợi trong giây lát", HttpStatus.TOO_MANY_REQUESTS),
    ISSUE_NOT_FOUND(4001, "Không tìm thấy phiếu báo lỗi", HttpStatus.NOT_FOUND),
    INVALID_ISSUE_TRANSITION(4002, "Phiếu báo lỗi đã được đóng hoặc trạng thái chuyển đổi không hợp lệ", HttpStatus.BAD_REQUEST),
    REASON_REQUIRED(4003, "Vui lòng nhập lý do thao tác từ 5 đến 1.000 ký tự", HttpStatus.BAD_REQUEST),
    UPLOAD_FAILED(5001, "Không thể tải tệp lên hệ thống lưu trữ", HttpStatus.INTERNAL_SERVER_ERROR),
    IDENTITY_PROVIDER_ERROR(5002, "Không thể đồng bộ với Keycloak IAM", HttpStatus.BAD_GATEWAY);

    private final int code;
    private final String message;
    private final HttpStatus statusCode;

    ErrorCode(int code, String message, HttpStatus statusCode) {
        this.code = code;
        this.message = message;
        this.statusCode = statusCode;
    }
}
