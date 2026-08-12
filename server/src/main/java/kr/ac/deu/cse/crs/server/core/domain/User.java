package kr.ac.deu.cse.crs.server.core.domain;
import static kr.ac.deu.cse.crs.common.constants.ErrorMessage.*;

public class User {
    private final String id; // 학번 또는 교번
    private String password; // 비밀번호
    private String name;     // 이름
    private final Role role; // 권한 정보

    public User(String id, String password, String name, Role role) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException(USER_ID_REQUIRED);
        if (password == null || password.isBlank()) throw new IllegalArgumentException(PASSWORD_REQUIRED);
        if (name == null || name.isBlank()) throw new IllegalArgumentException(NAME_REQUIRED);
        if (role == null) throw new IllegalArgumentException(ROLE_REQUIRED);

        this.id = id;
        this.password = password;
        this.name = name;
        this.role = role;
    }

    // Getter
    public String getId() {
        return id;
    }
    public String getPassword() {
        return password;
    }
    public String getName() {
        return name;
    }
    public Role getRole() {
        return role;
    }
}