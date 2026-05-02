// 认证资源集成测试类
// 测试用户注册、登录等认证相关API功能
package org.acme.resource;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

/**
 * 认证资源集成测试
 * 覆盖注册和登录的正常流程和异常流程
 * 使用 @QuarkusTest 注解启动完整的 Quarkus 应用进行测试
 */
@QuarkusTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class AuthResourceTest {

    // 测试用唯一用户名（使用时间戳避免冲突）
    private static final String TEST_USERNAME = "testuser_" + System.currentTimeMillis();
    private static final String TEST_PASSWORD = "password123";
    private static final String TEST_NICKNAME = "测试用户001";
    private static final String TEST_USERNAME_2 = "testuser2_" + System.currentTimeMillis();
    private static String userToken;
    private static Long userId;

    // ========================================
    // 第一组：注册测试
    // ========================================

    @Test
    @Order(1)
    @DisplayName("正常注册 - 包含昵称")
    public void testRegisterWithNickname() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"" + TEST_USERNAME + "\", \"password\": \"" + TEST_PASSWORD + "\", \"nickname\": \"" + TEST_NICKNAME + "\" }")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(200)
            .body("token", notNullValue())
            .body("token", not(emptyString()))
            .body("username", equalTo(TEST_USERNAME))
            .body("nickname", equalTo(TEST_NICKNAME))
            .body("userId", notNullValue());

        // 保存 token 供后续测试使用
        userToken = given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"" + TEST_USERNAME + "\", \"password\": \"" + TEST_PASSWORD + "\", \"nickname\": \"" + TEST_NICKNAME + "\" }")
        .when()
            .post("/auth/register")
        .then()
            .extract().path("token");
    }

    @Test
    @Order(2)
    @DisplayName("正常注册 - 不包含昵称")
    public void testRegisterWithoutNickname() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"" + TEST_USERNAME_2 + "\", \"password\": \"password456\" }")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(200)
            .body("token", notNullValue())
            .body("username", equalTo(TEST_USERNAME_2));
    }

    @Test
    @Order(3)
    @DisplayName("重复注册已存在的用户名")
    public void testRegisterDuplicateUsername() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"" + TEST_USERNAME + "\", \"password\": \"newpassword\", \"nickname\": \"新昵称\" }")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(400)
            .body("message", equalTo("用户名已存在"));
    }

    @Test
    @Order(4)
    @DisplayName("注册空用户名")
    public void testRegisterEmptyUsername() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"\", \"password\": \"password123\" }")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(400)
            .body("message", equalTo("用户名不能为空"));
    }

    @Test
    @Order(5)
    @DisplayName("注册密码过短（少于6位）")
    public void testRegisterShortPassword() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"testuser_short\", \"password\": \"123\" }")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(400)
            .body("message", equalTo("密码长度不能少于 6 位"));
    }

    @Test
    @Order(6)
    @DisplayName("注册空密码")
    public void testRegisterEmptyPassword() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"testuser_nopass\", \"password\": \"\" }")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(400)
            .body("message", equalTo("密码长度不能少于 6 位"));
    }

    @Test
    @Order(7)
    @DisplayName("注册请求体格式错误")
    public void testRegisterInvalidJson() {
        given()
            .contentType(ContentType.JSON)
            .body("invalid json")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(anyOf(is(400), is(500)));
    }

    @Test
    @Order(8)
    @DisplayName("注册特殊字符用户名")
    public void testRegisterSpecialCharsUsername() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"test@user#003\", \"password\": \"password123\" }")
        .when()
            .post("/auth/register")
        .then()
            // 特殊字符用户名可能成功或被拒绝，只要不崩溃就算通过
            .statusCode(anyOf(is(200), is(400)));
    }

    @Test
    @Order(9)
    @DisplayName("注册中文用户名和昵称")
    public void testRegisterChineseUsername() {
        String chineseUsername = "中文用户_" + System.currentTimeMillis();
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"" + chineseUsername + "\", \"password\": \"password123\", \"nickname\": \"中文昵称\" }")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(anyOf(is(200), is(400)));
    }

    @Test
    @Order(10)
    @DisplayName("注册请求缺失必填字段")
    public void testRegisterMissingFields() {
        given()
            .contentType(ContentType.JSON)
            .body("{ }")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(anyOf(is(400), is(500)));
    }

    // ========================================
    // 第二组：登录测试
    // ========================================

    @Test
    @Order(11)
    @DisplayName("正常登录 - 验证返回字段")
    public void testLoginSuccess() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"" + TEST_USERNAME + "\", \"password\": \"" + TEST_PASSWORD + "\" }")
        .when()
            .post("/auth/login")
        .then()
            .statusCode(200)
            .body("token", notNullValue())
            .body("token", not(emptyString()))
            .body("username", equalTo(TEST_USERNAME))
            .body("nickname", equalTo(TEST_NICKNAME))
            .body("userId", notNullValue())
            .body("userId", instanceOf(Integer.class));
    }

    @Test
    @Order(12)
    @DisplayName("登录密码错误")
    public void testLoginWrongPassword() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"" + TEST_USERNAME + "\", \"password\": \"wrongpassword\" }")
        .when()
            .post("/auth/login")
        .then()
            .statusCode(401)
            .body("message", equalTo("用户名或密码错误"));
    }

    @Test
    @Order(13)
    @DisplayName("登录不存在的用户")
    public void testLoginNonExistentUser() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"nonexistentuser\", \"password\": \"password123\" }")
        .when()
            .post("/auth/login")
        .then()
            .statusCode(401)
            .body("message", equalTo("用户名或密码错误"));
    }

    @Test
    @Order(14)
    @DisplayName("登录空用户名")
    public void testLoginEmptyUsername() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"\", \"password\": \"password123\" }")
        .when()
            .post("/auth/login")
        .then()
            .statusCode(400)
            .body("message", equalTo("用户名和密码不能为空"));
    }

    @Test
    @Order(15)
    @DisplayName("登录空密码")
    public void testLoginEmptyPassword() {
        given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"" + TEST_USERNAME + "\", \"password\": \"\" }")
        .when()
            .post("/auth/login")
        .then()
            .statusCode(401)
            .body("message", equalTo("用户名或密码错误"));
    }

    @Test
    @Order(16)
    @DisplayName("登录请求体格式错误")
    public void testLoginInvalidJson() {
        given()
            .contentType(ContentType.JSON)
            .body("not json")
        .when()
            .post("/auth/login")
        .then()
            .statusCode(anyOf(is(400), is(500)));
    }

    @Test
    @Order(17)
    @DisplayName("登录使用错误的HTTP方法")
    public void testLoginWrongMethod() {
        given()
        .when()
            .get("/auth/login")
        .then()
            .statusCode(anyOf(is(405), is(500)));
    }

    @Test
    @Order(18)
    @DisplayName("注册接口使用错误的HTTP方法")
    public void testRegisterWrongMethod() {
        given()
        .when()
            .get("/auth/register")
        .then()
            .statusCode(anyOf(is(405), is(500)));
    }

    @Test
    @Order(19)
    @DisplayName("JWT token 结构验证")
    public void testJwtTokenStructure() {
        // 登录获取 token
        String token = given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"" + TEST_USERNAME + "\", \"password\": \"" + TEST_PASSWORD + "\" }")
        .when()
            .post("/auth/login")
        .then()
            .extract().path("token");

        // JWT token 应该包含三个部分，用点号分隔
        Assertions.assertNotNull(token);
        String[] parts = token.split("\\.");
        Assertions.assertEquals(3, parts.length, "JWT token 应包含 header.payload.signature 三部分");
    }

    @Test
    @Order(20)
    @DisplayName("登录返回的 token 可用于认证")
    public void testLoginTokenUsable() {
        // 登录获取 token
        String token = given()
            .contentType(ContentType.JSON)
            .body("{ \"username\": \"" + TEST_USERNAME + "\", \"password\": \"" + TEST_PASSWORD + "\" }")
        .when()
            .post("/auth/login")
        .then()
            .extract().path("token");

        // 使用 token 访问受保护资源（清除历史）
        given()
            .auth().oauth2(token)
        .when()
            .post("/chat/clear")
        .then()
            .statusCode(200)
            .body("message", equalTo("对话历史已清除"));
    }
}
