package top.crazying.forum.core.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiErrorsTest {

    @Test
    fun `requireSuccess passes for success`() {
        requireSuccess(true, null)
    }

    @Test
    fun `requireSuccess throws with code and message`() {
        val error = assertThrows(ApiException::class.java) {
            requireSuccess(false, "请先登录", "AUTH_REQUIRED")
        }
        assertEquals("AUTH_REQUIRED", error.code)
        assertEquals("请先登录", error.message)
        assertTrue(error.isUnauthorized)
    }

    @Test
    fun `captcha failures are recognized by message or code`() {
        assertTrue(ApiException(message = "请先完成人机验证").isCaptchaRequired)
        assertTrue(ApiException(message = "CAPTCHA_REQUIRED").isCaptchaRequired)
        assertTrue(ApiException(code = "CAPTCHA_REQUIRED", message = "x").isCaptchaRequired)
        assertFalse(ApiException(message = "网络错误").isCaptchaRequired)
    }

    @Test
    fun `rate limit is recognized by http status`() {
        assertTrue(ApiException(httpStatus = 429, message = "太频繁").isRateLimited)
        assertFalse(ApiException(httpStatus = 400, message = "参数错误").isRateLimited)
    }

    @Test
    fun `unauthorized also recognizes anonymous me response`() {
        assertTrue(ApiException(httpStatus = 200, message = "未登录").isUnauthorized)
    }
}
