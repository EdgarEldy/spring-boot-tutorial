package com.edgareldy.springboottutorial.dto.auth;

import com.edgareldy.springboottutorial.validation.password.PasswordsMatch;
import com.edgareldy.springboottutorial.validation.password.ValidPassword;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Request body finalizing the mobile password reset: the OTP is only accepted
 * together with the email of the account it was sent to.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
@PasswordsMatch(passwordField = "newPassword", confirmPasswordField = "confirmPassword",
        message = "Passwords must match")
public record ResetPasswordOtpRequest(

        @NotBlank(message = "Email must not be blank")
        @Email(message = "Email must be a valid email address")
        @JsonProperty("email")
        String email,

        @NotBlank(message = "OTP must not be blank")
        @JsonProperty("otp")
        String otp,

        @NotBlank(message = "New password must not be blank")
        @ValidPassword
        @JsonProperty("new_password")
        String newPassword,

        @NotBlank(message = "Password confirmation must not be blank")
        @JsonProperty("confirm_password")
        String confirmPassword
) {
    @Override
    public String toString() {
        return "ResetPasswordOtpRequest[email=" + email + ", otp=***, newPassword=***, confirmPassword=***]";
    }
}
