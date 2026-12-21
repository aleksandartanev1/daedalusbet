package daedalus.daedalusbet.web.forms;

import lombok.Data;

@Data
public class PasswordForm {
    private String currentPassword;
    private String newPassword;
    private String confirmPassword;
}
