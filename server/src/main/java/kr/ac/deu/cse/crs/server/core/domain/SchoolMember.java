package kr.ac.deu.cse.crs.server.core.domain;

public class SchoolMember {
    private String id;         // 학번 또는 교번/직번
    private String name;       // 이름
    private String department; // 학과 (예: 컴퓨터소프트웨어공학과)
    private Role role;         // 자동으로 부여할 권한 (STUDENT, PROFESSOR, TA)

    public SchoolMember() {}

    public SchoolMember(String id, String name, String department, Role role) {
        this.id = id;
        this.name = name;
        this.department = department;
        this.role = role;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDepartment() {
        return department;
    }

    public Role getRole() {
        return role;
    }
}
