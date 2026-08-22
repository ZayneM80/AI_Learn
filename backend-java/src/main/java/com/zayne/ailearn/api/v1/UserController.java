package com.zayne.ailearn.api.v1;

import com.zayne.ailearn.common.ApiResponse;
import com.zayne.ailearn.dto.quiz.QuizDetailResponse;
import com.zayne.ailearn.dto.quiz.QuizHistoryList;
import com.zayne.ailearn.dto.user.LoginRequest;
import com.zayne.ailearn.dto.user.LoginResponse;
import com.zayne.ailearn.dto.user.RegisterRequest;
import com.zayne.ailearn.dto.user.UpdateProfileRequest;
import com.zayne.ailearn.dto.user.UserProfile;
import com.zayne.ailearn.security.CurrentUser;
import com.zayne.ailearn.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 用户接口。
 *
 * <p>登录方式为账号密码（网页化），提供 /register 注册。
 */
@Tag(name = "user")
@RestController
@RequestMapping("/api/v1/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ApiResponse<LoginResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ApiResponse.success(userService.register(req));
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.success(userService.login(req));
    }

    @GetMapping("/profile")
    public ApiResponse<UserProfile> profile(@CurrentUser Long userId) {
        return ApiResponse.success(userService.getProfile(userId));
    }

    @PutMapping("/profile")
    public ApiResponse<UserProfile> updateProfile(@CurrentUser Long userId,
                                                   @RequestBody UpdateProfileRequest req) {
        userService.updateProfile(userId, req);
        return ApiResponse.success(userService.getProfile(userId));
    }

    /**
     * 自定义头像上传：接收图片文件，保存到本地 /uploads/avatars/ 下，返回 avatar_url。
     */
    @PostMapping("/avatar")
    public ApiResponse<Map<String, String>> uploadAvatar(@CurrentUser Long userId,
                                                         @RequestParam("file") MultipartFile file) {
        return ApiResponse.success(userService.uploadAvatar(userId, file));
    }

    @GetMapping("/quizzes")
    public ApiResponse<QuizHistoryList> quizzes(@CurrentUser Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "10") int pageSize) {
        return ApiResponse.success(userService.getQuizHistory(userId, page, pageSize));
    }

    @GetMapping("/quizzes/{quizId}")
    public ApiResponse<QuizDetailResponse> quizDetail(@CurrentUser Long userId,
                                                      @PathVariable String quizId) {
        return ApiResponse.success(userService.getQuizDetail(userId, quizId));
    }
}
